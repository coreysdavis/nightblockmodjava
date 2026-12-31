package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The structure guardians that have a body of their own (0.140.0, see Arena). Every move has a wind-up and a mark on
 * the ground before it lands, so it can be seen coming and stepped out of. The moves are run here on the server; the
 * client only hears which one began (an entity event) and plays its pose.
 *
 * The Tollkeeper keeps the Toll Bridge: a tall, gaunt toll-taker in a long coat and an iron hat, a tarnished coin for
 * a face with a slot for a mouth, an iron toll box on his chest, a striped toll pole in one hand and a chain with a
 * padlock on the other arm. The chain sweep (an arc in front of him), the pole slam (a ring where it will come down)
 * and the charge (a lane along the bridge). Ringing a toll bell makes him turn and stamp towards it, and while he does
 * his back is open (he takes more harm). At half health he roars, and from then on he is quicker and sweeps twice.
 *
 * The Sexton (0.141.0) keeps the Sunken Nave: hunched and long-armed in a ragged black cassock, a pale long face in a
 * hood, candle stubs burning on his shoulders, a grave-digger's spade in one hand and a lantern in the other. The spade
 * sweep (an arc), the grave light (a lane on the floor, then a cold light rolls slowly along it) and the raising (he
 * drives his spade into the floor and the graves he calls glow, then his dead climb out). When all four candles burn
 * he cowers from the light (hits count for more). At half health he cuts the nave's bell down; after that he is
 * quicker and his grave light comes in pairs.
 *
 * The Old Gardener (0.141.0) keeps the Root Hall: stooped and tall under a rotten straw hat, a face of old bark with
 * two pale green lights deep under the brim, a long coat gone to moss, roots for fingers and a rusted rake. The rake
 * sweep (an arc), sinking into the roots and coming up under someone (a ripple shows where), spore clouds (marked first,
 * then they hang there and sting), and the grabbing roots (a ring under someone; stay in it and the roots hold you until
 * a friend tears them away). When all three of the hall's valves run at once he is soaked (hits count for more). At
 * half health the hall's tree wakes; after that he is quicker, and his spores and roots go after more of you at once.
 *
 * The Furnace Master (0.141.0) keeps the Crucible: huge and broad in a scorched leather apron, an iron smith's mask
 * with a glowing slit, forearms like anvils and a great sledgehammer. The hammer slam (a ring where it comes down),
 * thrown slag (rings where the gobs land, a little molten iron left there) and kicking the crane so the ladle pours
 * (Crucible). When both valves are shut he staggers in the steam (hits count for more). At half health the crane's
 * chain snaps; after that he is quicker, throws more slag, and every so often glows white-hot: hits count for more
 * then, but he scorches anyone close.
 *
 * The Bellringer (0.141.0) keeps the Belfry: tall and gaunt in a ragged grey robe, his head a great cracked bronze bell
 * with two pale lights deep in its mouth and the clapper hanging out like a tongue, bell ropes wound round his long arms.
 * The toll (he strikes his own head: a ring round him), the rope lash (a lane: whoever it catches is pulled in to him)
 * and the falling bells (rings where small bells will crash down; they stay a while, in the way). When the four corner
 * bells are wrapped at once the silence makes him stagger (hits count for more). At half health the great bell starts to
 * toll by itself (Belfry); he is quicker, and brings down more bells at once.
 *
 * The Grave Warden (0.141.0) keeps the Grave Pit: a hulking gaoler in a heavy mourning cloak and a rusted iron cage of a
 * helm, two cold lights inside it, a whole tombstone strapped to one arm as a shield and a long iron grave hook in the
 * other. The hook sweep (an arc), the shield bash (a lane, then he charges a few steps along it) and the stamp (a lane,
 * then headstones burst up out of the floor along it, one after another, and stay a while). When the hanging cage is
 * dropped on him he is caught (hits count for more). At half health the graves start to open (GravePit); he is quicker,
 * and his headstones come in two lanes.
 */
final class Guardians {
    private Guardians() {}

    public static final RegistryObject<EntityType<Tollkeeper>> TOLLKEEPER = ModMobs.ENTITIES.register("tollkeeper",
            () -> EntityType.Builder.<Tollkeeper>of(Tollkeeper::new, MobCategory.MONSTER).sized(1.2F, 3.1F).clientTrackingRange(12).build("nightblock:tollkeeper"));
    public static final RegistryObject<EntityType<Sexton>> SEXTON = ModMobs.ENTITIES.register("sexton",
            () -> EntityType.Builder.<Sexton>of(Sexton::new, MobCategory.MONSTER).sized(1.2F, 3.0F).clientTrackingRange(12).build("nightblock:sexton"));
    public static final RegistryObject<EntityType<Gardener>> GARDENER = ModMobs.ENTITIES.register("old_gardener",
            () -> EntityType.Builder.<Gardener>of(Gardener::new, MobCategory.MONSTER).sized(1.2F, 3.1F).clientTrackingRange(12).build("nightblock:old_gardener"));
    public static final RegistryObject<EntityType<FurnaceMaster>> FURNACE_MASTER = ModMobs.ENTITIES.register("furnace_master",
            () -> EntityType.Builder.<FurnaceMaster>of(FurnaceMaster::new, MobCategory.MONSTER).sized(1.5F, 3.3F).fireImmune().clientTrackingRange(12).build("nightblock:furnace_master"));
    public static final RegistryObject<EntityType<Bellringer>> BELLRINGER = ModMobs.ENTITIES.register("bellringer",
            () -> EntityType.Builder.<Bellringer>of(Bellringer::new, MobCategory.MONSTER).sized(1.2F, 3.4F).clientTrackingRange(12).build("nightblock:bellringer"));
    public static final RegistryObject<EntityType<GraveWarden>> GRAVE_WARDEN = ModMobs.ENTITIES.register("grave_warden",
            () -> EntityType.Builder.<GraveWarden>of(GraveWarden::new, MobCategory.MONSTER).sized(1.5F, 3.3F).clientTrackingRange(12).build("nightblock:grave_warden"));

    static {
        ModMobs.egg("tollkeeper", TOLLKEEPER, 0x2A2C36, 0xB89A4A);
        ModMobs.egg("sexton", SEXTON, 0x17151A, 0xD8CFAE);
        ModMobs.egg("old_gardener", GARDENER, 0x3B4A22, 0xC9B26A);
        ModMobs.egg("furnace_master", FURNACE_MASTER, 0x2B211C, 0xFF7A1E);
        ModMobs.egg("bellringer", BELLRINGER, 0x5A5650, 0xB07A3A);
        ModMobs.egg("grave_warden", GRAVE_WARDEN, 0x26282A, 0x7FA0A8);
    }

    /** Loads the class, which registers the entities: called from ModMobs while the registers are being filled. */
    static void init() {}

    static void attributes(EntityAttributeCreationEvent e) {
        e.put(TOLLKEEPER.get(), Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400.0).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ARMOR, 6.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.FOLLOW_RANGE, 48.0).build());
        e.put(SEXTON.get(), Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400.0).add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ARMOR, 4.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 48.0).build());
        e.put(GARDENER.get(), Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400.0).add(Attributes.MOVEMENT_SPEED, 0.24)
                .add(Attributes.ARMOR, 5.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 48.0).build());
        e.put(FURNACE_MASTER.get(), Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400.0).add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ARMOR, 8.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.FOLLOW_RANGE, 48.0).build());
        e.put(BELLRINGER.get(), Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400.0).add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.ARMOR, 4.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.FOLLOW_RANGE, 48.0).build());
        e.put(GRAVE_WARDEN.get(), Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 400.0).add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ARMOR, 8.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ATTACK_DAMAGE, 7.0)
                .add(Attributes.FOLLOW_RANGE, 48.0).build());
    }

    // Entity events: which pose to play. The roar is everyone's; the rest are each guardian's own.
    static final byte ROAR = 73;
    static final byte SWEEP = 70, SLAM = 71, CHARGE = 72, STAMP = 74;
    static final byte SPADE = 75, BEAM = 76, RAISE = 77, COWER = 78, REST = 79;
    static final byte RAKE = 80, SINK = 81, EMERGE = 82, SPORES = 83, GRAB = 84, SOAK = 85, DRY = 86;
    static final byte HAMMER = 87, SLAG = 88, KICK = 89, STEAM = 90, STEADY = 91;
    static final byte TOLL = 93, LASH = 94, DROP = 95, DEAF = 96, HEAR = 97;
    static final byte HOOK = 98, BASH = 99, STONES = 100, CAGED = 101, FREED = 102;
    // 0.181.0, the Tollkeeper: the leap over a gap (it plays the slam's pose) and the toll due (the stamp's).
    static final byte LEAP = 103, DUE = 104;
    // 0.188.0, the Sexton: his lantern swung like a censer, and the tether.
    static final byte SWING = 105, TETHER = 106;
    // Any guardian's: a gold ring on someone, its hit shared out among everyone in it.
    static final byte SHARE = 107;
    /** The Bellringer, 0.188.0: the skipping rope, and ringing the fallen great bell. */
    static final byte ROPE = 110, RING = 111;
    /** The Grave Warden, 0.188.0: his charge, and dazed after it. */
    static final byte RUSH = 112, DAZED = 113;
    private static final DustParticleOptions ROPE_DUST = new DustParticleOptions(new org.joml.Vector3f(0.78F, 0.62F, 0.38F), 1.3F);
    // 0.188.0, the Furnace Master: three blows on the beat, and coming for someone white-hot.
    static final byte FORGE = 108, CHASE = 109;

    // 0.181.0, one telegraph language for every guardian: red marks = get out; gold = get together (the hit is shared
    // out among everyone inside); violet over your head = he is coming for you.
    private static final DustParticleOptions WARN = new DustParticleOptions(new Vector3f(0.9F, 0.1F, 0.06F), 1.6F);
    private static final DustParticleOptions WARN_HOT = new DustParticleOptions(new Vector3f(1.0F, 0.38F, 0.3F), 2.0F);
    static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.78F, 0.18F), 1.7F);
    static final DustParticleOptions GOLD_HOT = new DustParticleOptions(new Vector3f(1.0F, 0.95F, 0.6F), 2.1F);
    static final DustParticleOptions EYE = new DustParticleOptions(new Vector3f(0.72F, 0.3F, 1.0F), 1.3F);
    /** The Sexton's grave light gets a cold blue lane: it is a different danger (it rolls along), and it shows on the nave's red runner. */
    private static final DustParticleOptions COLD = new DustParticleOptions(new Vector3f(0.45F, 0.8F, 1.0F), 1.6F);
    private static final DustParticleOptions COLD_HOT = new DustParticleOptions(new Vector3f(0.85F, 0.97F, 1.0F), 2.0F);

    /** 0.188.0: the tether's line. */
    private static final DustParticleOptions LINE = new DustParticleOptions(new Vector3f(0.45F, 1.0F, 1.0F), 0.6F);
    private static final DustParticleOptions LINE_HOT = new DustParticleOptions(new Vector3f(1.0F, 1.0F, 1.0F), 0.8F);

    static DustParticleOptions warn() {
        return WARN;
    }

    /**
     * What every guardian shares: asleep in its place until the fight, nothing hurts it then or while it roars, its
     * attention passed round everyone in turn, one move at a time (with a pose for the client), and the marks on the
     * ground that warn of a move.
     */
    public abstract static class Guardian extends Monster {
        /** Not yet woken: it stands still in its place and nothing hurts it (Arena). */
        boolean asleep = true;
        boolean phaseTwo;
        // 0.181.0, guard breaks (Arena): the bar comes in thirds. At each break he guards (no hits get through) until the
        // arena's job is done, which breaks the guard and staggers him. tier: how many guardians the team beat before
        // this fight (the order they are fought in sets how hard each is). stage: 0, 1 or 2, the third of the bar.
        int tier, stage, guardBreaks, staggerTicks;
        boolean guarded;
        private boolean guardPending, bypass, chained;
        private float floorHp;
        private int clangCd;
        /** Synced: he is guarding (each guardian's model can take a guarded pose). */
        static final EntityDataAccessor<Boolean> GUARD = SynchedEntityData.defineId(Guardian.class, EntityDataSerializers.BOOLEAN);
        /** Synced, 0.188.0: his weak point is open (each guardian's own: a lantern, a chimney, a clapper). */
        static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(Guardian.class, EntityDataSerializers.BOOLEAN);
        private int weakCd;
        /** Who he has just picked to go after, and how much longer the eye over their head shows. */
        @Nullable
        private UUID eyeOn;
        private int eyeTicks;
        /**
         * The game holds no creature above 1024 health, so a guardian with more is given its health divided by this, and
         * every hit on it is divided the same: it takes as long to beat as if it had it all.
         */
        float hpScale = 1F;
        // The move under way (one of the entity events above, 0 for none), how far into it, and its aim.
        protected byte move;
        protected int moveTick, cooldown = 40, retarget;
        protected Vec3 aim = Vec3.ZERO, dir = Vec3.ZERO;
        protected final Set<UUID> struck = new HashSet<>();
        // On the client: the pose playing and how long it has left.
        private byte anim;
        private int animTicks;

        protected Guardian(EntityType<? extends Monster> type, Level level) {
            super(type, level);
            setPersistenceRequired();
            xpReward = 0;
            setMaxUpStep(1.0F);
        }

        @Override
        protected void registerGoals() {}

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(GUARD, false);
            entityData.define(OPEN, false);
        }

        /** On the client too: his weak point is open. */
        public boolean open() {
            return entityData.get(OPEN);
        }

        protected void open(boolean on) {
            if (open() != on) entityData.set(OPEN, on);
        }

        /** A hit on his open weak point: it rings, whoever hears it, and sparks fly from it. */
        protected void weakHit(Vec3 c) {
            if (weakCd > 0 || !(level() instanceof ServerLevel level)) return;
            weakCd = 5;
            playSound(SoundEvents.ANVIL_PLACE, 1.2F, 1.8F);
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.7F);
            level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 12, 0.25, 0.25, 0.25, 0.3);
            level.sendParticles(GOLD_HOT, c.x, c.y, c.z, 6, 0.2, 0.2, 0.2, 0);
        }

        /** No marks on the ground in the last third, from the fifth guardian on: only the world warns of what is coming. */
        protected boolean marks() {
            return !(guards() && tier >= 4 && stage >= 2);
        }

        /** True while a move must not be cut short (in the air over a gap). */
        protected boolean unstoppable() {
            return false;
        }

        /**
         * Something in the arena came down on him (the toll pole, burning wax, a ladle): hurt a share of his health and
         * staggered, unless he guards. True if it hurt him.
         */
        boolean propHit(double share, int stagger) {
            if (asleep || move == ROAR) return false;
            if (guarded) {
                playSound(SoundEvents.SHIELD_BLOCK, 2.0F, 0.5F);
                return false;
            }
            setHealth(getHealth() - (float) (getMaxHealth() * share));
            staggerTicks = Math.max(staggerTicks, stagger);
            if (move != 0 && !unstoppable()) endMove(30);
            cooldown = Math.max(cooldown, stagger);
            getNavigation().stop();
            flinch();
            playSound(SoundEvents.IRON_GOLEM_DAMAGE, 2.0F, 0.5F);
            return true;
        }

        /** The pose for being struck by the arena. */
        protected void flinch() {}

        /** On the client too: guarding. */
        public boolean guarding() {
            return entityData.get(GUARD);
        }

        private void setGuarded(boolean on) {
            guarded = on;
            entityData.set(GUARD, on);
        }

        /** /nb debug guardianmove: start one of its moves now, aimed at that player. False: no such move. */
        boolean force(String m, ServerPlayer at) {
            return false;
        }

        /** How much more a hit counts for where it landed (a weak point), from the source. 1: nothing special. */
        protected double weakMult(DamageSource src) {
            return 1.0;
        }

        /** Where a hit landed on him, as a share of his height (0 at his feet), from a projectile's place; -1 if not known. */
        protected double hitHeight(DamageSource src) {
            if (src.getDirectEntity() == null || src.getDirectEntity() == src.getEntity()) return -1;
            // A bullet is often still where it was fired from when it hits: a player's is taken along their aim to him.
            if (src.getEntity() instanceof ServerPlayer p) {
                Vec3 eye = p.getEyePosition(), aim = p.getLookAngle();
                double flat = Math.hypot(aim.x, aim.z), far = Math.max(0, Math.hypot(getX() - eye.x, getZ() - eye.z) - getBbWidth() * 0.5);
                if (flat > 0.05) return (eye.y + aim.y / flat * far - getY()) / Math.max(0.1, getBbHeight());
            }
            return (src.getDirectEntity().getY() - getY()) / Math.max(0.1, getBbHeight());
        }

        /** True when the hit came from in front of him (within halfAngle degrees of the way he faces). */
        protected boolean fromFront(DamageSource src, double halfAngle) {
            Vec3 from = src.getDirectEntity() != null ? src.getDirectEntity().position() : src.getSourcePosition();
            if (from == null) return false;
            Vec3 to = new Vec3(from.x - getX(), 0, from.z - getZ());
            if (to.lengthSqr() < 1.0E-4) return true;
            Vec3 face = Vec3.directionFromRotation(0, yBodyRot);
            return Math.toDegrees(Math.acos(Mth.clamp(to.normalize().dot(face), -1, 1))) <= halfAngle;
        }

        @Override
        public boolean removeWhenFarAway(double d) {
            return false;
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        public boolean fireImmune() {
            return true;
        }

        @Override
        public boolean hurt(DamageSource src, float amount) {
            if (src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                bypass = true;
                try {
                    return super.hurt(src, amount);
                } finally {
                    bypass = false;
                }
            }
            if (asleep || move == ROAR || src.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) return false;
            if (guarded) {
                clang();
                return false;
            }
            double m = damageMult();
            if (staggerTicks > 0) m = Math.max(m, NbConfig.settings.arenaStaggerMult);
            m *= weakMult(src);
            return super.hurt(src, (float) (amount * m / Math.max(1F, hpScale)));
        }

        /** Until his guard has been broken, his health stops at the next third of the bar, and there he guards. */
        @Override
        public void setHealth(float h) {
            if (!bypass && !asleep && floorHp > 0 && h < floorHp && !level().isClientSide) {
                h = floorHp;
                guardPending = true;
            }
            super.setHealth(h);
        }

        /** A hit on his guard: it rings off. */
        private void clang() {
            if (clangCd > 0 || !(level() instanceof ServerLevel level)) return;
            clangCd = 8;
            playSound(SoundEvents.SHIELD_BLOCK, 1.6F, 0.6F + random.nextFloat() * 0.15F);
            level.sendParticles(ParticleTypes.CRIT, getX(), getY() + getBbHeight() * 0.6, getZ(), 10, 0.5, 0.6, 0.5, 0.25);
        }

        /** Arena: guards break, so the bar is in thirds. Off: the old way (one change at half health). */
        static boolean guards() {
            return NbConfig.settings.arenaGuards;
        }

        private void raiseGuard(ServerLevel level) {
            guardPending = false;
            setGuarded(true);
            stage++;
            getNavigation().stop();
            playSound(SoundEvents.ANVIL_LAND, 2.5F, 0.5F);
            playSound(SoundEvents.RESPAWN_ANCHOR_CHARGE, 2.5F, 0.6F);
            level.sendParticles(ParticleTypes.ENCHANTED_HIT, getX(), getY() + getBbHeight() * 0.5, getZ(), 60, 0.8, 1.2, 0.8, 0.4);
        }

        /**
         * The arena's job is done (a bell rang, the candles burn, the valves run...). If he is guarded, the guard breaks:
         * he staggers, and hits count double for a while. Each kind's job calls this.
         */
        protected void jobDone() {
            if (!guarded) return;
            setGuarded(false);
            guardBreaks++;
            staggerTicks = NbConfig.settings.arenaStaggerSeconds * 20;
            floorHp = guardBreaks == 1 ? getMaxHealth() / 3F : 0F;
            playSound(SoundEvents.ANVIL_DESTROY, 2.5F, 0.5F);
            playSound(SoundEvents.GLASS_BREAK, 2.5F, 0.4F);
            if (level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.EXPLOSION, getX(), getY() + getBbHeight() * 0.5, getZ(), 3, 0.6, 0.8, 0.6, 0);
                level.sendParticles(ParticleTypes.ENCHANTED_HIT, getX(), getY() + getBbHeight() * 0.5, getZ(), 80, 1.0, 1.4, 1.0, 0.6);
            }
        }

        /** His moves come in pairs: from the middle third if he is not the first guardian beaten, else in the last. */
        protected boolean chains() {
            return guards() && (stage >= 2 || stage >= 1 && tier >= 1);
        }

        /** His warnings are a quarter shorter: in the last third, or from the middle third for the fourth guardian on. */
        protected boolean quick() {
            return guards() && (stage >= 2 || stage >= 1 && tier >= 3);
        }

        /** How much more a hit counts just now (his back to you, cowering). */
        protected double damageMult() {
            return 1.0;
        }

        /** Arena: the fight starts. */
        void wake() {
            asleep = false;
            phaseTwo = false;
            stage = 0;
            guardBreaks = 0;
            staggerTicks = 0;
            setGuarded(false);
            guardPending = chained = false;
            eyeOn = null;
            floorHp = guards() ? getMaxHealth() * 2F / 3F : 0F;
        }

        /** Arena: half health. A roar, and from now on it is quicker. */
        void enterPhaseTwo() {
            phaseTwo = true;
            onPhaseTwo();
            startMove(ROAR);
            getNavigation().stop();
            playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.55F);
        }

        protected void onPhaseTwo() {}

        /** Arena: his guard broken the second time. A roar, and the last third begins. */
        void enterPhaseThree() {
            onPhaseThree();
            startMove(ROAR);
            getNavigation().stop();
            playSound(SoundEvents.RAVAGER_ROAR, 3.0F, 0.45F);
            playSound(SoundEvents.WITHER_SPAWN, 1.2F, 0.6F);
        }

        protected void onPhaseThree() {}

        /** Arena: put back to sleep in its place (the team fell back). */
        void sleep(Vec3 at, float yaw) {
            asleep = true;
            phaseTwo = false;
            stage = 0;
            guardBreaks = 0;
            staggerTicks = 0;
            setGuarded(false);
            guardPending = chained = false;
            eyeOn = null;
            floorHp = 0F;
            move = 0;
            cooldown = 40;
            onSleep();
            getNavigation().stop();
            setTarget(null);
            moveTo(at.x, at.y, at.z, yaw, 0);
            setYHeadRot(yaw);
            setYBodyRot(yaw);
            setDeltaMovement(Vec3.ZERO);
            setHealth(getMaxHealth());
        }

        protected void onSleep() {}

        /** When a move lands (so a lure or a fright can still stop it before then). */
        protected abstract int hitTick(byte m);

        /** How long a move lasts on the server. */
        protected abstract int length(byte m);

        /** How long its pose lasts on the client. */
        protected int animLength(byte m) {
            return length(m);
        }

        /** True for this guardian's own entity events. */
        protected abstract boolean isPose(byte id);

        protected void startMove(byte m) {
            move = m;
            moveTick = 0;
            struck.clear();
            level().broadcastEntityEvent(this, m);
        }

        protected void endMove(int rest) {
            byte was = move;
            move = 0;
            double k = phaseTwo ? 0.65 : 1.0;
            cooldown = (int) (rest * k);
            // The second of a pair follows at once.
            if (was != ROAR && !guarded && staggerTicks <= 0 && chains()) {
                chained = !chained;
                if (chained) cooldown = Math.min(cooldown, 6);
            }
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (!(level() instanceof ServerLevel level)) return;
            if (asleep) {
                getNavigation().stop();
                setDeltaMovement(0, getDeltaMovement().y, 0);
                return;
            }
            if (clangCd > 0) clangCd--;
            if (weakCd > 0) weakCd--;
            if (staggerTicks > 0) staggerTicks--;
            if (guardPending && !guarded) raiseGuard(level);
            if (guarded && tickCount % 5 == 0) {
                double r = getBbWidth() * 0.9 + 0.4;
                for (int i = 0; i < 6; i++) {
                    double a = random.nextDouble() * Math.PI * 2;
                    level.sendParticles(ParticleTypes.ENCHANTED_HIT, getX() + Math.cos(a) * r, getY() + random.nextDouble() * getBbHeight(), getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
            }
            List<ServerPlayer> fighters = Arena.fighters(this);
            LivingEntity tgt = getTarget();
            if (tgt != null && (!tgt.isAlive() || !fighters.contains(tgt))) tgt = null;
            // Everyone gets its attention in turn, so nobody (the smallest player least of all) is left out or picked on.
            if (tgt == null || --retarget <= 0) {
                if (!fighters.isEmpty()) {
                    ServerPlayer pick = fighters.get(random.nextInt(fighters.size()));
                    if (fighters.size() > 1 && pick == tgt) pick = fighters.get((fighters.indexOf(pick) + 1) % fighters.size());
                    tgt = pick;
                } else tgt = null;
                retarget = NbConfig.settings.arenaRetargetSeconds * 20;
                setTarget(tgt);
                // A new pick: the eye shows over their head for a few seconds, and they hear it.
                if (tgt instanceof ServerPlayer sp && !sp.getUUID().equals(eyeOn)) {
                    eyeOn = sp.getUUID();
                    eyeTicks = 60;
                    sp.playNotifySound(SoundEvents.ENDER_EYE_DEATH, SoundSource.HOSTILE, 1.0F, 0.6F);
                }
            }
            if (eyeTicks > 0 && --eyeTicks % 3 == 0 && tgt instanceof ServerPlayer sp && sp.getUUID().equals(eyeOn)) eye(level, sp);
            if (move == ROAR) {
                setYHeadRot(getYRot());
                setYBodyRot(getYRot());
                if (++moveTick % 4 == 0) level.sendParticles(ParticleTypes.SONIC_BOOM, getX(), getY() + 2.4, getZ(), 1, 0, 0, 0, 0);
                if (moveTick >= length(ROAR)) endMove(20);
                return;
            }
            if (move != 0) {
                // Shorter warnings: every fourth tick of a wind-up counts twice.
                if (quick() && tickCount % 4 == 0 && moveTick < hitTick(move) - 2) tickMove(level, tgt);
                if (move != 0) tickMove(level, tgt);
                return;
            }
            act(level, tgt);
        }

        /** No move under way: walk, aim, pick the next one. */
        protected abstract void act(ServerLevel level, @Nullable LivingEntity tgt);

        /** A move under way (not the roar, which is shared). */
        protected abstract void tickMove(ServerLevel level, @Nullable LivingEntity tgt);

        /** Turns to face the way the move goes, fixing dir. */
        protected void face(Vec3 to) {
            dir = new Vec3(to.x, 0, to.z);
            dir = dir.lengthSqr() < 1.0E-4 ? Vec3.directionFromRotation(0, getYRot()) : dir.normalize();
            float yaw = (float) (Mth.atan2(dir.z, dir.x) * Mth.RAD_TO_DEG) - 90F;
            setYRot(yaw);
            setYHeadRot(yaw);
            setYBodyRot(yaw);
        }

        protected void hit(ServerPlayer p, double damage, Vec3 push, double up) {
            if (!struck.add(p.getUUID())) return;
            if (p.hurt(damageSources().mobAttack(this), (float) damage)) {
                if (!Worn.steady(p)) p.push(push.x, up, push.z);
                p.hurtMarked = true;
            }
        }

        /** The players an arc of radius r in front (within halfAngle degrees of dir) would catch: each struck once. */
        protected void arcHit(double r, double halfAngle, double damage) {
            for (ServerPlayer p : Arena.fighters(this)) {
                Vec3 to = p.position().subtract(position());
                Vec3 flat = new Vec3(to.x, 0, to.z);
                if (flat.length() > r || flat.length() < 0.01) continue;
                double ang = Math.toDegrees(Math.acos(Mth.clamp(flat.normalize().dot(dir), -1, 1)));
                if (ang > halfAngle) continue;
                hit(p, damage, flat.normalize().scale(0.6), 0.25);
            }
        }

        // ------------------------------------------------------------ the marks on the ground

        protected void arc(ServerLevel level, double r, double halfAngle) {
            double base = Math.atan2(dir.z, dir.x);
            for (double rr = 1.5; rr <= r; rr += 1.0) {
                int n = (int) (rr * 3);
                for (int i = 0; i <= n; i++) {
                    double a = base + Math.toRadians(-halfAngle + 2 * halfAngle * i / n);
                    level.sendParticles(rr >= r - 0.6 ? WARN_HOT : WARN, getX() + Math.cos(a) * rr, getY() + 0.15, getZ() + Math.sin(a) * rr, 1, 0, 0, 0, 0);
                }
            }
        }

        /** The violet eye over a player's head: he is coming for you. */
        static void eye(ServerLevel level, LivingEntity p) {
            double y = p.getY() + p.getBbHeight() + 0.7;
            for (int i = 0; i < 10; i++) {
                double a = Math.PI * 2 * i / 10;
                level.sendParticles(EYE, p.getX() + Math.cos(a) * 0.45, y + Math.sin(a) * 0.22, p.getZ() + Math.sin(a) * 0.45 * 0.3, 1, 0, 0, 0, 0);
            }
            level.sendParticles(EYE, p.getX(), y, p.getZ(), 2, 0.05, 0.05, 0.05, 0);
        }

        /**
         * One tick of a gold ring following someone (the SHARE move): 50 ticks of chimes, then its hit, each for every player
         * in the fight, shared out among whoever stands inside. False: they are gone, and the move should end.
         */
        protected boolean share(ServerLevel level, int t, @Nullable UUID who, double each, double r, String yours, String theirs) {
            ServerPlayer on = who == null ? null : level.getServer().getPlayerList().getPlayer(who);
            List<ServerPlayer> fs = Arena.fighters(this);
            if (on == null || !fs.contains(on)) return false;
            aim = on.position();
            face(aim.subtract(position()));
            if (t == 1) for (ServerPlayer p : fs) {
                p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.HOSTILE, 1.5F, 0.8F);
                p.displayClientMessage(net.minecraft.network.chat.Component.literal(p == on ? yours : theirs.replace("%s", on.getGameProfile().getName()))
                        .withStyle(net.minecraft.ChatFormatting.GOLD), true);
            }
            if (t < 50 && t % 3 == 1) goldRing(level, aim, r, t > 38);
            if (t < 50 && t % 10 == 5) for (ServerPlayer p : fs) p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.HOSTILE, 1.0F, 0.8F + t * 0.01F);
            if (t == 50) {
                List<ServerPlayer> in = new ArrayList<>();
                for (ServerPlayer p : fs) if (p.position().distanceTo(aim) <= r + 0.3) in.add(p);
                level.sendParticles(GOLD_HOT, aim.x, aim.y + 1.5, aim.z, 60, r * 0.5, 1.0, r * 0.5, 0);
                for (ServerPlayer p : in) hit(p, each * fs.size() / in.size(), Vec3.ZERO, 0.2);
            }
            return true;
        }

        /** A tether from him to someone: break it, with something solid between, or by getting far enough away. */
        static void tether(ServerLevel level, Vec3 from, Vec3 to, boolean hot) {
            Vec3 d = to.subtract(from);
            // A thin bright thread, stopping short of their eyes so it hides nothing.
            double len = d.length(), upTo = Math.max(0.3, 1 - 1.6 / Math.max(1.7, len));
            int n = (int) Math.max(4, len * (hot ? 5 : 3.5));
            for (int i = 1; i < n * upTo; i++) {
                double k = i / (double) n;
                level.sendParticles(i % 3 == 0 ? hot ? LINE_HOT : LINE : ParticleTypes.ELECTRIC_SPARK, from.x + d.x * k, from.y + d.y * k - Math.sin(k * Math.PI) * 0.35, from.z + d.z * k, 1, 0, 0, 0, 0);
            }
        }

        /** A gold ring: get together in it, and its hit is shared out among everyone inside. */
        static void goldRing(ServerLevel level, Vec3 at, double r, boolean hot) {
            int n = (int) (r * 10);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                level.sendParticles(hot ? GOLD_HOT : GOLD, at.x + Math.cos(a) * r, at.y + 0.15, at.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
            level.sendParticles(GOLD, at.x, at.y + 0.15, at.z, (int) (r * 3), r * 0.35, 0, r * 0.35, 0);
        }

        static void ring(ServerLevel level, Vec3 at, double r, boolean hot) {
            int n = (int) (r * 10);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                level.sendParticles(hot ? WARN_HOT : WARN, at.x + Math.cos(a) * r, at.y + 0.15, at.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
            level.sendParticles(WARN, at.x, at.y + 0.15, at.z, (int) (r * 4), r * 0.4, 0, r * 0.4, 0);
        }

        static void lane(ServerLevel level, Vec3 from, Vec3 to, double halfWidth, boolean hot) {
            lane(level, from, to, halfWidth, hot ? WARN_HOT : WARN);
        }

        static void lane(ServerLevel level, Vec3 from, Vec3 to, double halfWidth, DustParticleOptions mark) {
            Vec3 d = new Vec3(to.x - from.x, 0, to.z - from.z);
            double len = d.length();
            if (len < 0.5) return;
            Vec3 u = d.normalize(), side = new Vec3(-u.z, 0, u.x);
            for (double k = 1; k <= len; k += 0.7) {
                for (double w : new double[]{-halfWidth, halfWidth}) {
                    Vec3 p = from.add(u.scale(k)).add(side.scale(w));
                    level.sendParticles(mark, p.x, from.y + 0.15, p.z, 1, 0, 0, 0, 0);
                }
            }
        }

        // ------------------------------------------------------------ the client's poses

        @Override
        public void handleEntityEvent(byte id) {
            if (id == ROAR || isPose(id)) {
                anim = id;
                animTicks = animLength(id);
            } else super.handleEntityEvent(id);
        }

        @Override
        public void aiStep() {
            super.aiStep();
            if (level().isClientSide) {
                if (animTicks > 0 && --animTicks == 0) anim = 0;
                clientTick();
            }
        }

        /** On the client, each tick: little lights and motes. */
        protected void clientTick() {}

        /** Which pose, and how far into it (0 at its start, 1 at its end). */
        byte anim() {
            return anim;
        }

        float animProgress(float partial) {
            int len = animLength(anim);
            return len <= 0 ? 0 : Mth.clamp((len - animTicks + partial) / len, 0, 1);
        }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            tag.putBoolean("NbAsleep", asleep);
            tag.putFloat("NbHpScale", hpScale);
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            asleep = !tag.contains("NbAsleep") || tag.getBoolean("NbAsleep");
            hpScale = tag.contains("NbHpScale") ? Math.max(1F, tag.getFloat("NbHpScale")) : 1F;
        }

        @Override
        public SoundSource getSoundSource() {
            return SoundSource.HOSTILE;
        }
    }

    // ================================================================ the Tollkeeper

    public static class Tollkeeper extends Guardian {
        // A toll bell rang: he goes to it, whatever else he was doing.
        @Nullable
        private Vec3 lure;
        private int lureTicks;
        private boolean phaseTwoSecond;
        /** Synced: his toll box is open (winded after a charge): the weak point. */
        static final EntityDataAccessor<Boolean> BOX = SynchedEntityData.defineId(Tollkeeper.class, EntityDataSerializers.BOOLEAN);
        /** 0.181.0: the bridge has broken in two (TollBridge): he leaps the gaps. */
        boolean split;
        private Vec3 leapFrom = Vec3.ZERO;
        @Nullable
        private UUID dueOn;
        private int dueCd = 200, dingCd;

        public Tollkeeper(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(BOX, false);
        }

        public boolean boxOpen() {
            return entityData.get(BOX);
        }

        private void box(boolean open) {
            if (boxOpen() != open) entityData.set(BOX, open);
        }

        @Override
        protected double damageMult() {
            return lure != null ? NbConfig.settings.arenaLuredDamageMult : 1.0;
        }

        /** The open toll box on his chest: hits on it from in front count far more. */
        @Override
        protected double weakMult(DamageSource src) {
            if (!boxOpen() || !fromFront(src, 75)) return 1.0;
            double h = hitHeight(src);
            if (h >= 0 && (h < 0.4 || h > 0.92)) return 1.0;
            if (dingCd <= 0 && level() instanceof ServerLevel level) {
                dingCd = 5;
                playSound(SoundEvents.ANVIL_PLACE, 1.2F, 1.8F);
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 0.7F);
                Vec3 c = chest();
                level.sendParticles(ParticleTypes.CRIT, c.x, c.y, c.z, 12, 0.25, 0.25, 0.25, 0.3);
                level.sendParticles(GOLD_HOT, c.x, c.y, c.z, 6, 0.2, 0.2, 0.2, 0);
            }
            return NbConfig.settings.tollWeakMult;
        }

        /** Where the toll box is. */
        private Vec3 chest() {
            Vec3 f = Vec3.directionFromRotation(0, yBodyRot);
            return new Vec3(getX() + f.x * 0.75, getY() + getBbHeight() * 0.66, getZ() + f.z * 0.75);
        }

        @Override
        protected boolean unstoppable() {
            return move == LEAP;
        }

        @Override
        protected void flinch() {
            level().broadcastEntityEvent(this, STAMP);
        }

        /** TollBridge: a Coin-Bearer reached him. Healed, but never past the top of the third of his bar he is in. */
        void paid(double share) {
            float top = guards() ? getMaxHealth() * (3 - stage) / 3F : getMaxHealth();
            setHealth(Math.min(top, getHealth() + (float) (getMaxHealth() * share)));
            playSound(SoundEvents.PLAYER_LEVELUP, 1.5F, 0.5F);
            if (level() instanceof ServerLevel level) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 2, getZ(), 20, 0.6, 1.0, 0.6, 0);
        }

        /** Arena: a toll bell rang there. He turns and stamps towards it, and drops what he was doing unless it was about to land. */
        void lure(Vec3 at) {
            if (asleep || move == ROAR) return;
            lure = at;
            lureTicks = 140;
            if (move != 0 && move != LEAP && moveTick < hitTick(move) - 4) endMove(10);
            level().broadcastEntityEvent(this, STAMP);
            playSound(SoundEvents.RAVAGER_STUNNED, 2.0F, 0.6F);
        }

        boolean lured() {
            return lure != null;
        }

        @Override
        protected void onPhaseTwo() {
            lure = null;
            box(false);
        }

        @Override
        protected void onPhaseThree() {
            lure = null;
            box(false);
        }

        @Override
        protected void onSleep() {
            lure = null;
            split = false;
            dueOn = null;
            dueCd = 200;
            box(false);
        }

        @Override
        protected boolean isPose(byte id) {
            return id >= SWEEP && id <= STAMP;
        }

        @Override
        protected int hitTick(byte m) {
            return switch (m) {
                case SWEEP -> 16;
                case SLAM -> 20;
                case CHARGE -> 20;
                case LEAP -> 20;
                case DUE -> 50;
                default -> 0;
            };
        }

        /** After a charge he stands winded, his toll box open: longer with guards (it is the time to hit his weak point). */
        private int chargeLength() {
            return 54 + (guards() ? NbConfig.settings.tollWindedTicks : 0);
        }

        @Override
        protected int length(byte m) {
            return switch (m) {
                case SWEEP -> 26;
                case SLAM -> 32;
                case CHARGE -> chargeLength();
                case LEAP -> 32;
                case DUE -> 62;
                case ROAR -> 40;
                case STAMP -> 12;
                default -> 0;
            };
        }

        @Override
        protected int animLength(byte m) {
            return m == SWEEP ? 20 : m == CHARGE ? 54 : length(m);
        }

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide) {
                if (dingCd > 0) dingCd--;
                if (dueCd > 0) dueCd--;
                if (move != CHARGE) box(false);
            }
        }

        @Override
        boolean force(String m, ServerPlayer at) {
            if (asleep || move == ROAR) return false;
            if (move != 0) endMove(0);
            lure = null;
            setTarget(at);
            switch (m) {
                case "sweep" -> startMove(SWEEP);
                case "slam" -> startMove(SLAM);
                case "charge" -> startMove(CHARGE);
                case "due" -> {
                    dueOn = at.getUUID();
                    face(at.position().subtract(position()));
                    startMove(DUE);
                    return true;
                }
                case "leap" -> {
                    boolean was = split;
                    split = true;
                    boolean ok = leapTo(at.position());
                    split = was;
                    return ok;
                }
                default -> {
                    return false;
                }
            }
            aimAt(at);
            return true;
        }

        /** Over a gap: a leap to where he wants to be, marked where he will come down. */
        private boolean leapTo(Vec3 to) {
            if (!split) return false;
            Vec3 land = TollBridge.landing(this, to);
            if (land == null) return false;
            getNavigation().stop();
            leapFrom = position();
            aim = land;
            face(land.subtract(position()));
            startMove(LEAP);
            return true;
        }

        @Override
        protected void act(ServerLevel level, @Nullable LivingEntity tgt) {
            if (lure != null) {
                if (split && TollBridge.stretchOf(this, lure) != TollBridge.stretchOf(this, position())) {
                    if (leapTo(lure)) return;
                }
                if (--lureTicks <= 0 || position().distanceToSqr(lure) < 6.0) {
                    lure = null;
                    cooldown = 20;
                    startMove(STAMP);
                    playSound(SoundEvents.RAVAGER_STEP, 2.0F, 0.5F);
                } else {
                    getNavigation().moveTo(lure.x, lure.y, lure.z, 1.35);
                    getLookControl().setLookAt(lure.x, lure.y + 1, lure.z);
                }
                return;
            }
            if (tgt == null) {
                getNavigation().stop();
                return;
            }
            getLookControl().setLookAt(tgt, 30F, 30F);
            double d = distanceTo(tgt);
            // Across a gap from whoever he is after: he leaps it.
            if (split && TollBridge.stretchOf(this, tgt.position()) != TollBridge.stretchOf(this, position())) {
                if (--cooldown <= 0 && leapTo(tgt.position())) return;
                getNavigation().stop();
                return;
            }
            if (--cooldown <= 0) {
                // From the middle third, now and then: the toll is due (a gold ring on someone: share it).
                if (guards() && stage >= 1 && dueCd <= 0 && random.nextInt(3) == 0) {
                    dueOn = tgt.getUUID();
                    dueCd = NbConfig.settings.tollDueSeconds * 20;
                    getNavigation().stop();
                    face(tgt.position().subtract(position()));
                    startMove(DUE);
                    level.broadcastEntityEvent(this, STAMP);
                    return;
                }
                if (d < 4.5) {
                    startMove(random.nextInt(5) < 3 ? SWEEP : SLAM);
                } else if (d < 7.5) {
                    startMove(SLAM);
                } else if (d < 20 && random.nextInt(3) == 0) {
                    startMove(CHARGE);
                }
                if (move != 0) {
                    getNavigation().stop();
                    aimAt(tgt);
                    return;
                }
                cooldown = 10;
            }
            getNavigation().moveTo(tgt, 1.0);
        }

        /** Fixes where the move will land, at its start, so a player who moves out of the mark is safe. */
        private void aimAt(LivingEntity tgt) {
            Vec3 to = tgt.position().subtract(position());
            face(to);
            switch (move) {
                case SLAM -> {
                    double reach = Math.min(4.0, Math.max(2.0, to.horizontalDistance()));
                    aim = position().add(dir.scale(reach));
                }
                case CHARGE -> {
                    aim = Arena.keepOnDeck(this, position().add(dir.scale(NbConfig.settings.tollChargeLength)));
                    if (split) aim = TollBridge.keepOnStretch(this, position(), aim);
                }
                default -> aim = position();
            }
        }

        @Override
        protected void tickMove(ServerLevel level, @Nullable LivingEntity tgt) {
            int t = ++moveTick;
            setYHeadRot(getYRot());
            setYBodyRot(getYRot());
            NbConfig.Settings s = NbConfig.settings;
            switch (move) {
                case SWEEP -> {
                    if (t < 16 && t % 3 == 1 && marks()) arc(level, 5.5, 75);
                    // The chain rattles before it swings.
                    if (t < 14 && t % 4 == 1) {
                        playSound(SoundEvents.CHAIN_STEP, 1.5F, 0.5F + t * 0.03F);
                        level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.IRON_BARS.defaultBlockState()),
                                getX() + dir.x * 3, getY() + 0.3, getZ() + dir.z * 3, 4, 1.5, 0.1, 1.5, 0);
                    }
                    if (t == 14) playSound(SoundEvents.CHAIN_FALL, 2.0F, 0.6F);
                    if (t == 16) {
                        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.5F);
                        playSound(SoundEvents.CHAIN_BREAK, 1.5F, 0.5F);
                        arcHit(5.5, 75, s.tollSweepDamage);
                    }
                    // In the second phase the chain comes back the other way.
                    if (phaseTwo && t == 20) {
                        move = SWEEP;
                        moveTick = 4;
                        struck.clear();
                        phaseTwoSecond = !phaseTwoSecond;
                        if (!phaseTwoSecond) endMove(45);
                        else level.broadcastEntityEvent(this, SWEEP);
                        return;
                    }
                }
                case SLAM -> {
                    if (t < 20 && t % 3 == 1 && marks()) ring(level, aim, s.tollSlamRadius, t > 12);
                    // Coins rattle on the stones where it will come down.
                    if (t < 20 && t % 4 == 2) coins(level, aim, s.tollSlamRadius * 0.6);
                    if (t == 8) playSound(SoundEvents.CHAIN_PLACE, 2.0F, 0.5F);
                    if (t == 20) {
                        playSound(SoundEvents.ANVIL_LAND, 2.0F, 0.45F);
                        playSound(SoundEvents.GENERIC_EXPLODE, 1.0F, 0.6F);
                        level.sendParticles(ParticleTypes.EXPLOSION, aim.x, aim.y + 0.2, aim.z, 3, 1.0, 0.1, 1.0, 0);
                        level.sendParticles(ParticleTypes.LARGE_SMOKE, aim.x, aim.y + 0.2, aim.z, 30, 1.6, 0.1, 1.6, 0.04);
                        for (ServerPlayer p : Arena.fighters(this)) {
                            if (p.position().distanceTo(aim) <= s.tollSlamRadius) hit(p, s.tollSlamDamage, Vec3.ZERO, 0.55);
                        }
                    }
                }
                case CHARGE -> {
                    if (t < 20) {
                        if (t % 3 == 1 && marks()) lane(level, position(), aim, 1.2, t > 12);
                        // The stones crack along the way he will run.
                        if (t % 4 == 3) {
                            Vec3 run = aim.subtract(position());
                            for (int i = 1; i <= 5; i++) {
                                Vec3 c = position().add(run.scale(i / 5.0));
                                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CRACKED_STONE_BRICKS.defaultBlockState()), c.x, c.y + 0.1, c.z, 3, 0.4, 0.05, 0.4, 0);
                            }
                        }
                        if (t == 2) playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 0.8F);
                        if (t % 6 == 0) playSound(SoundEvents.RAVAGER_STEP, 1.5F, 0.6F);
                    } else if (t < 40) {
                        Vec3 to = aim.subtract(position());
                        Vec3 flat = new Vec3(to.x, 0, to.z);
                        if (flat.length() < 1.0) {
                            moveTick = 40;
                        } else {
                            Vec3 step = flat.normalize().scale(Math.min(flat.length(), s.tollChargeSpeed));
                            move(MoverType.SELF, new Vec3(step.x, -0.08, step.z));
                            if (t % 2 == 0) level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.2, getZ(), 3, 0.4, 0.1, 0.4, 0.02);
                            if (t % 4 == 0) playSound(SoundEvents.RAVAGER_STEP, 2.0F, 0.7F);
                            for (ServerPlayer p : Arena.fighters(this)) {
                                if (p.distanceTo(this) > 1.9 || struck.contains(p.getUUID())) continue;
                                // Thrown aside, not along: off the lane rather than down the whole bridge.
                                Vec3 side = new Vec3(-dir.z, 0, dir.x);
                                if (side.dot(p.position().subtract(position())) < 0) side = side.scale(-1);
                                hit(p, s.tollChargeDamage, side.scale(0.7), 0.3);
                            }
                        }
                    }
                    // After the charge he stands winded for a moment, his toll box hanging open: the time to hit back.
                    if (t == 40) {
                        playSound(SoundEvents.RAVAGER_STUNNED, 2.0F, 0.7F);
                        if (guards()) {
                            box(true);
                            playSound(SoundEvents.IRON_TRAPDOOR_OPEN, 2.0F, 0.6F);
                            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 1.2F);
                        }
                    }
                    if (boxOpen() && t % 3 == 0) {
                        Vec3 c = chest();
                        level.sendParticles(GOLD, c.x, c.y, c.z, 3, 0.18, 0.18, 0.18, 0);
                        level.sendParticles(ParticleTypes.WAX_ON, c.x, c.y, c.z, 1, 0.2, 0.2, 0.2, 0);
                    }
                }
                case LEAP -> {
                    // A crouch, the landing marked; up and over; down hard where it was marked.
                    if (t == 1) {
                        level.broadcastEntityEvent(this, SLAM);
                        playSound(SoundEvents.RAVAGER_ROAR, 1.8F, 0.9F);
                    }
                    if (t < 20 && t % 3 == 1 && marks()) ring(level, aim, s.tollSlamRadius, t > 12);
                    if (t < 20 && t % 4 == 2) coins(level, aim, s.tollSlamRadius * 0.6);
                    if (t >= 10 && t <= 20) {
                        double k = (t - 10) / 10.0;
                        Vec3 at = leapFrom.lerp(aim, k).add(0, Math.sin(k * Math.PI) * 5.0, 0);
                        setNoGravity(true);
                        moveTo(at.x, at.y, at.z, getYRot(), getXRot());
                        setDeltaMovement(Vec3.ZERO);
                        if (t % 2 == 0) level.sendParticles(ParticleTypes.CLOUD, getX(), getY(), getZ(), 2, 0.3, 0.1, 0.3, 0.01);
                    }
                    if (t == 20) {
                        setNoGravity(false);
                        resetFallDistance();
                        playSound(SoundEvents.ANVIL_LAND, 2.0F, 0.4F);
                        playSound(SoundEvents.GENERIC_EXPLODE, 1.2F, 0.5F);
                        level.sendParticles(ParticleTypes.EXPLOSION, aim.x, aim.y + 0.2, aim.z, 3, 1.0, 0.1, 1.0, 0);
                        level.sendParticles(ParticleTypes.LARGE_SMOKE, aim.x, aim.y + 0.2, aim.z, 30, 1.6, 0.1, 1.6, 0.04);
                        for (ServerPlayer p : Arena.fighters(this)) {
                            if (p.position().distanceTo(aim) <= s.tollSlamRadius) hit(p, s.tollLeapDamage, p.position().subtract(aim).normalize().scale(0.6), 0.5);
                        }
                    }
                }
                case DUE -> {
                    // The toll is due: a gold ring follows someone; when it comes due, its hit is shared by all inside.
                    ServerPlayer on = dueOn == null ? null : level.getServer().getPlayerList().getPlayer(dueOn);
                    List<ServerPlayer> fs = Arena.fighters(this);
                    if (on == null || !fs.contains(on)) {
                        endMove(20);
                        break;
                    }
                    aim = on.position();
                    face(aim.subtract(position()));
                    if (t == 1) for (ServerPlayer p : fs) {
                        p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.HOSTILE, 1.5F, 0.8F);
                        p.displayClientMessage(net.minecraft.network.chat.Component.literal(p == on ? "The toll is due! Get everyone into your gold ring!"
                                : "The toll is due! Get into " + on.getGameProfile().getName() + "'s gold ring to share it!").withStyle(net.minecraft.ChatFormatting.GOLD), true);
                    }
                    if (t < 50 && t % 3 == 1) goldRing(level, aim, s.tollDueRadius, t > 38);
                    if (t < 50 && t % 10 == 5) for (ServerPlayer p : fs) p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.HOSTILE, 1.0F, 0.8F + t * 0.01F);
                    if (t == 50) {
                        List<ServerPlayer> in = new ArrayList<>();
                        for (ServerPlayer p : fs) if (p.position().distanceTo(aim) <= s.tollDueRadius + 0.3) in.add(p);
                        playSound(SoundEvents.CHAIN_BREAK, 2.0F, 0.5F);
                        playSound(SoundEvents.ANVIL_LAND, 1.5F, 0.7F);
                        coins(level, aim, s.tollDueRadius);
                        level.sendParticles(GOLD_HOT, aim.x, aim.y + 1.5, aim.z, 60, s.tollDueRadius * 0.5, 1.0, s.tollDueRadius * 0.5, 0);
                        if (!in.isEmpty()) {
                            double each = s.tollDueDamage * fs.size() / in.size();
                            for (ServerPlayer p : in) hit(p, each, Vec3.ZERO, 0.2);
                        }
                    }
                }
                default -> {}
            }
            if (move != 0 && t >= length(move)) endMove(move == CHARGE ? 50 : 30 + random.nextInt(20));
        }

        /** Coins hopping and rattling on the stones: something is about to come down here. */
        private void coins(ServerLevel level, Vec3 at, double r) {
            level.sendParticles(new net.minecraft.core.particles.ItemParticleOption(ParticleTypes.ITEM, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.GOLD_NUGGET)),
                    at.x, at.y + 0.2, at.z, 8, r * 0.5, 0.05, r * 0.5, 0.12);
            level.playSound(null, BlockPos.containing(at), SoundEvents.CHAIN_HIT, SoundSource.HOSTILE, 1.0F, 1.6F + random.nextFloat() * 0.3F);
        }

        @Override
        protected void clientTick() {
            if (tickCount % 5 == 0) {
                // A little cold light falls from the slot in his face.
                level().addParticle(ParticleTypes.SMALL_FLAME, getX() - Math.sin(Math.toRadians(yBodyRot)) * 0.45, getY() + 2.55,
                        getZ() + Math.cos(Math.toRadians(yBodyRot)) * 0.45, 0, -0.01, 0);
            }
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getAmbientSound() {
            return asleep ? null : SoundEvents.CHAIN_STEP;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource src) {
            return SoundEvents.IRON_GOLEM_HURT;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getDeathSound() {
            return SoundEvents.RAVAGER_DEATH;
        }

        @Override
        protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            playSound(SoundEvents.RAVAGER_STEP, 0.6F, 0.7F);
        }
    }

    // ================================================================ the Sexton

    public static class Sexton extends Guardian {
        /** The graves he has been asked to call his dead from (Arena), done at his next chance. */
        private final List<Vec3> graves = new ArrayList<>();
        private final List<Vec3> raising = new ArrayList<>();
        /** The grave light's lanes, end points, while a BEAM is under way. */
        private final List<Vec3> beams = new ArrayList<>();
        private int cowerTicks;
        // 0.188.0. rites: the last rites (his last third): his lantern is out, and he shows only in candlelight.
        boolean rites;
        /** Synced: in the dark of the last rites, out of any light: only his eyes show, and hits count for less. */
        static final EntityDataAccessor<Boolean> DARK = SynchedEntityData.defineId(Sexton.class, EntityDataSerializers.BOOLEAN);
        /** The three swings of his lantern land at these ticks, and it hangs open until the move ends. */
        static final int[] SWINGS = {22, 38, 54};
        static final int SWING_LENGTH = 92, TETHER_TICKS = 60;
        private Vec3 swingDir = Vec3.ZERO;
        @Nullable
        private UUID tiedTo;
        private int tetherCd = 200, swingCd = 100;

        public Sexton(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(DARK, false);
        }

        /** On the client too: hidden in the dark. */
        public boolean dark() {
            return entityData.get(DARK);
        }

        @Override
        protected double damageMult() {
            if (move == COWER) return NbConfig.settings.arenaLuredDamageMult;
            if (!rites) return 1.0;
            return dark() ? NbConfig.settings.sextonDarkMult : NbConfig.settings.sextonLitMult;
        }

        /** His lantern while he swings it: hits from in front, above the knee, count far more. */
        @Override
        protected double weakMult(DamageSource src) {
            if (!open() || !fromFront(src, 80)) return 1.0;
            double h = hitHeight(src);
            if (h >= 0 && h < 0.25) return 1.0;
            weakHit(lantern());
            return NbConfig.settings.sextonWeakMult;
        }

        /** Where his lantern is while he holds it out. */
        private Vec3 lantern() {
            Vec3 f = Vec3.directionFromRotation(0, yBodyRot);
            return new Vec3(getX() + f.x * 1.3, getY() + 1.6, getZ() + f.z * 1.3);
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide) return;
            if (tetherCd > 0) tetherCd--;
            if (swingCd > 0) swingCd--;
            if (move != SWING) open(false);
            if (tickCount % 3 != 0) return;
            boolean seen = !rites || asleep || guarded || staggerTicks > 0 || (move != 0 && move != SPADE && move != RAISE) || SunkenNave.inLight(this);
            if (dark() == seen) {
                entityData.set(DARK, !seen);
                playSound(seen ? SoundEvents.FIRECHARGE_USE : SoundEvents.CANDLE_EXTINGUISH, 1.2F, seen ? 1.4F : 0.6F);
            }
        }

        @Override
        protected void onPhaseThree() {
            rites = guards();
            graves.clear();
            open(false);
        }

        @Override
        boolean force(String m, ServerPlayer at) {
            if (asleep || move == ROAR) return false;
            if (move != 0) endMove(0);
            setTarget(at);
            switch (m) {
                case "spade" -> startMove(SPADE);
                case "beam" -> startMove(BEAM);
                case "swing" -> startMove(SWING);
                case "tether" -> {
                    return tie(at);
                }
                default -> {
                    return false;
                }
            }
            aimAt(at);
            return true;
        }

        /** The tether: a line of his light to someone in sight, that has to be broken before it is drawn tight. */
        private boolean tie(LivingEntity tgt) {
            if (!hasLineOfSight(tgt) || distanceTo(tgt) > NbConfig.settings.sextonTetherLength) return false;
            tiedTo = tgt.getUUID();
            tetherCd = NbConfig.settings.sextonTetherSeconds * 20;
            getNavigation().stop();
            face(tgt.position().subtract(position()));
            startMove(TETHER);
            return true;
        }

        /** Arena (SunkenNave): call up the dead from these graves, at his next chance. */
        void raise(List<Vec3> at) {
            if (asleep || at.isEmpty()) return;
            graves.clear();
            graves.addAll(at);
        }

        /** Arena (SunkenNave): all four candles burn. He shrinks from the light, dropping whatever he was doing. */
        void cower(int ticks) {
            if (asleep || move == ROAR) return;
            graves.clear();
            raising.clear();
            cowerTicks = Math.max(20, ticks);
            jobDone();
            getNavigation().stop();
            startMove(COWER);
            playSound(SoundEvents.WITHER_SKELETON_HURT, 2.0F, 0.5F);
        }

        @Override
        protected void onSleep() {
            graves.clear();
            raising.clear();
            beams.clear();
            rites = false;
            tiedTo = null;
            tetherCd = 200;
            swingCd = 100;
            open(false);
            entityData.set(DARK, false);
        }

        @Override
        protected void onPhaseTwo() {
            graves.clear();
        }

        @Override
        protected boolean isPose(byte id) {
            return id >= SPADE && id <= REST || id == SWING || id == TETHER;
        }

        @Override
        protected int hitTick(byte m) {
            return switch (m) {
                case SPADE -> 18;
                case BEAM -> 24;
                case RAISE -> 30;
                case SWING -> SWINGS[0];
                case TETHER -> TETHER_TICKS;
                default -> 0;
            };
        }

        @Override
        protected int length(byte m) {
            return switch (m) {
                case SPADE -> 30;
                case BEAM -> 24 + (int) Math.ceil(NbConfig.settings.sextonBeamLength / Math.max(0.1, NbConfig.settings.sextonBeamSpeed)) + 6;
                case RAISE -> 44;
                case SWING -> SWING_LENGTH;
                case TETHER -> TETHER_TICKS + 12;
                case COWER -> cowerTicks > 0 ? cowerTicks : 80;
                case REST -> 1;
                case ROAR -> 40;
                default -> 0;
            };
        }

        @Override
        protected int animLength(byte m) {
            // The client does not know how long his cowering lasts: it holds the pose and lets it go when told (the next pose, or none).
            return m == COWER ? NbConfig.settings.sextonCowerSeconds * 20 : length(m);
        }

        @Override
        protected void act(ServerLevel level, @Nullable LivingEntity tgt) {
            if (tgt == null) {
                getNavigation().stop();
                return;
            }
            getLookControl().setLookAt(tgt, 30F, 30F);
            double d = distanceTo(tgt);
            if (--cooldown <= 0) {
                if (!graves.isEmpty()) {
                    raising.clear();
                    raising.addAll(graves);
                    graves.clear();
                    startMove(RAISE);
                } else if (guards() && stage >= 1 && tetherCd <= 0 && random.nextInt(2) == 0 && tie(tgt)) {
                    return;
                } else if (guards() && swingCd <= 0 && d < 9) {
                    swingCd = NbConfig.settings.sextonSwingSeconds * 20;
                    startMove(SWING);
                } else if (d < 4.5) {
                    startMove(random.nextInt(3) < 2 ? SPADE : BEAM);
                } else if (d < NbConfig.settings.sextonBeamLength + 2 && random.nextInt(2) == 0) {
                    startMove(BEAM);
                }
                if (move != 0) {
                    getNavigation().stop();
                    aimAt(tgt);
                    return;
                }
                cooldown = 10;
            }
            getNavigation().moveTo(tgt, 1.0);
        }

        private void aimAt(LivingEntity tgt) {
            face(tgt.position().subtract(position()));
            aim = position();
            beams.clear();
            swingDir = dir;
            if (move == BEAM) {
                double len = NbConfig.settings.sextonBeamLength;
                double[] turns = phaseTwo ? new double[]{-22, 22} : new double[]{0};
                for (double a : turns) {
                    double r = Math.toRadians(a);
                    Vec3 d = new Vec3(dir.x * Math.cos(r) - dir.z * Math.sin(r), 0, dir.x * Math.sin(r) + dir.z * Math.cos(r));
                    beams.add(blocked(Arena.keepOnDeck(this, position().add(d.scale(len)))));
                }
            }
        }

        /** His lantern swung like a censer: three wide arcs, to one side, then the other, and it hangs open and burning after. */
        private void swing(ServerLevel level, int t, NbConfig.Settings s) {
            if (t == 8) {
                open(true);
                playSound(SoundEvents.CHAIN_PLACE, 2.0F, 0.5F);
                playSound(SoundEvents.FIRECHARGE_USE, 1.6F, 0.6F);
            }
            for (int i = 0; i < SWINGS.length; i++) {
                int at = SWINGS[i], from = i == 0 ? 2 : SWINGS[i - 1] + 2;
                if (t < from || t > at) continue;
                double a = Math.toRadians(i % 2 == 0 ? 38 : -38);
                dir = new Vec3(swingDir.x * Math.cos(a) - swingDir.z * Math.sin(a), 0, swingDir.x * Math.sin(a) + swingDir.z * Math.cos(a));
                if (t < at) {
                    if ((t - from) % 3 == 1 && marks()) arc(level, 6.5, 50);
                    if ((t - from) % 5 == 1) playSound(SoundEvents.CHAIN_STEP, 1.8F, 0.6F + (t - from) * 0.03F);
                } else {
                    playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.45F);
                    playSound(SoundEvents.SOUL_ESCAPE, 2.5F, 0.8F);
                    double base = Math.atan2(dir.z, dir.x);
                    for (int k = -5; k <= 5; k++) {
                        double b = base + Math.toRadians(k * 10);
                        for (double r = 2.5; r <= 6.5; r += 1.3) level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, getX() + Math.cos(b) * r, getY() + 0.5, getZ() + Math.sin(b) * r, 1, 0.1, 0.2, 0.1, 0.01);
                    }
                    struck.clear();
                    arcHit(6.5, 50, s.sextonSwingDamage);
                }
                break;
            }
            if (t == SWINGS[2] + 2) {
                dir = swingDir;
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 1.2F);
            }
            if (t > SWINGS[2] && t % 6 == 0) {
                Vec3 c = lantern();
                level.sendParticles(ParticleTypes.WAX_ON, c.x, c.y, c.z, 2, 0.2, 0.2, 0.2, 0);
            }
        }

        /** The grave light stops at the first thing in its way at chest height (a pillar, the fallen bell): they are cover. */
        private Vec3 blocked(Vec3 end) {
            Vec3 run = new Vec3(end.x - getX(), 0, end.z - getZ());
            double len = run.length();
            if (len < 0.5) return end;
            Vec3 u = run.normalize();
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (double k = 1.0; k <= len; k += 0.4) {
                m.set(getX() + u.x * k, getY() + 1.2, getZ() + u.z * k);
                if (!level().getBlockState(m).getCollisionShape(level(), m).isEmpty()) return position().add(u.scale(Math.max(0.5, k - 0.6)));
            }
            return end;
        }

        @Override
        protected void tickMove(ServerLevel level, @Nullable LivingEntity tgt) {
            int t = ++moveTick;
            setYHeadRot(getYRot());
            setYBodyRot(getYRot());
            NbConfig.Settings s = NbConfig.settings;
            switch (move) {
                case SPADE -> {
                    if (t < 18 && t % 3 == 1 && marks()) arc(level, 5.0, 70);
                    // Grave dirt spills off the blade over the stones it will pass.
                    if (t < 18 && t % 3 == 2) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()),
                            getX() + dir.x * 3, getY() + 0.3, getZ() + dir.z * 3, 8, 1.4, 0.1, 1.4, 0);
                    if (t == 10) playSound(SoundEvents.SHOVEL_FLATTEN, 2.0F, 0.5F);
                    if (t == 18) {
                        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.6F);
                        playSound(SoundEvents.ROOTED_DIRT_BREAK, 2.0F, 0.6F);
                        arcHit(5.0, 70, s.sextonSpadeDamage);
                    }
                }
                case BEAM -> {
                    if (t < 24) {
                        if (t % 3 == 1 && marks()) for (Vec3 b : beams) lane(level, aim, b, 1.3, t > 14 ? COLD_HOT : COLD);
                        // Frost creeps along the floor ahead of the light.
                        if (guards()) for (Vec3 b : beams) {
                            Vec3 c = aim.lerp(b, Math.min(1, t / 20.0));
                            level.sendParticles(ParticleTypes.SNOWFLAKE, c.x, aim.y + 0.1, c.z, 2, 0.6, 0.02, 0.6, 0.005);
                        }
                        if (t == 2) playSound(SoundEvents.SOUL_ESCAPE, 2.5F, 0.5F);
                    } else {
                        // The light rolls out along each lane; anyone it passes over is struck and slowed.
                        double front = (t - 24) * s.sextonBeamSpeed;
                        if (t == 24) playSound(SoundEvents.BEACON_POWER_SELECT, 2.0F, 0.5F);
                        boolean any = false;
                        for (Vec3 b : beams) {
                            Vec3 run = new Vec3(b.x - aim.x, 0, b.z - aim.z);
                            double len = run.length();
                            if (len < 0.5 || front > len + 1) continue;
                            any = true;
                            Vec3 u = run.normalize(), side = new Vec3(-u.z, 0, u.x);
                            double at = Math.min(front, len);
                            for (double w = -1.2; w <= 1.21; w += 0.6) {
                                Vec3 p = aim.add(u.scale(at)).add(side.scale(w));
                                level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, aim.y + 0.3, p.z, 1, 0.05, 0.2, 0.05, 0.01);
                                level.sendParticles(ParticleTypes.END_ROD, p.x, aim.y + 0.6, p.z, 1, 0.05, 0.3, 0.05, 0.01);
                            }
                            for (ServerPlayer p : Arena.fighters(this)) {
                                Vec3 rel = new Vec3(p.getX() - aim.x, 0, p.getZ() - aim.z);
                                double along = rel.dot(u), across = Math.abs(rel.dot(side));
                                if (across > 1.4 || Math.abs(along - at) > 1.0) continue;
                                if (!struck.contains(p.getUUID())) {
                                    hit(p, s.sextonBeamDamage, Vec3.ZERO, 0.1);
                                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1));
                                }
                            }
                        }
                        if (!any) moveTick = length(BEAM);   // every lane run out (or stopped short at cover): done
                    }
                }
                case SWING -> swing(level, t, s);
                case TETHER -> {
                    ServerPlayer on = tiedTo == null ? null : level.getServer().getPlayerList().getPlayer(tiedTo);
                    List<ServerPlayer> fs = Arena.fighters(this);
                    if (on == null || !fs.contains(on)) {
                        endMove(20);
                        break;
                    }
                    if (t >= TETHER_TICKS) {
                        if (t == TETHER_TICKS) {
                            playSound(SoundEvents.WITHER_HURT, 2.0F, 0.5F);
                            level.sendParticles(ParticleTypes.SOUL, on.getX(), on.getY() + 1, on.getZ(), 24, 0.4, 0.7, 0.4, 0.05);
                            hit(on, s.sextonTetherDamage, position().subtract(on.position()).normalize().scale(0.9), 0.35);
                            on.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
                        }
                        break;
                    }
                    face(on.position().subtract(position()));
                    Vec3 from = new Vec3(getX() + dir.x * 0.7, getY() + 3.0, getZ() + dir.z * 0.7);
                    if (t == 1) {
                        on.playNotifySound(SoundEvents.CONDUIT_ACTIVATE, SoundSource.HOSTILE, 1.5F, 1.4F);
                        for (ServerPlayer p : fs) p.displayClientMessage(net.minecraft.network.chat.Component.literal(p == on ? "His light has hold of you! Get behind a pillar!"
                                : "His light has hold of " + on.getGameProfile().getName() + "!").withStyle(net.minecraft.ChatFormatting.AQUA), true);
                    }
                    if (t % 2 == 0) tether(level, from, on.getEyePosition().add(0, -0.5, 0), t > 40);
                    // Faster and higher as it draws tight.
                    if (t % (t > 40 ? 4 : 8) == 0) level.playSound(null, on.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.HOSTILE, 1.4F, 0.6F + t * 0.02F);
                    if (t >= 12 && (!hasLineOfSight(on) || distanceTo(on) > s.sextonTetherLength + 2)) {
                        playSound(SoundEvents.CHAIN_BREAK, 2.0F, 1.4F);
                        level.playSound(null, on.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 1.5F, 1.2F);
                        on.displayClientMessage(net.minecraft.network.chat.Component.literal("You broke his hold!").withStyle(net.minecraft.ChatFormatting.GREEN), true);
                        endMove(35);
                        level.broadcastEntityEvent(this, REST);
                        return;
                    }
                }
                case RAISE -> {
                    if (t == 4) playSound(SoundEvents.SHOVEL_FLATTEN, 2.0F, 0.4F);
                    if (t < 30 && t % 3 == 1) for (Vec3 g : raising) {
                        if (marks()) ring(level, g, 0.9, t > 20);
                        level.sendParticles(ParticleTypes.SOUL, g.x, g.y + 0.2, g.z, 2, 0.3, 0.05, 0.3, 0.01);
                    }
                    if (t == 20) for (Vec3 g : raising) level.playSound(null, BlockPos.containing(g), SoundEvents.ROOTED_DIRT_BREAK, SoundSource.HOSTILE, 1.5F, 0.5F);
                    if (t == 30) {
                        playSound(SoundEvents.ZOMBIE_VILLAGER_CURE, 1.2F, 0.5F);
                        for (Vec3 g : raising) level.sendParticles(ParticleTypes.LARGE_SMOKE, g.x, g.y + 0.5, g.z, 12, 0.4, 0.4, 0.4, 0.02);
                        Arena.risen(this, raising);
                        raising.clear();
                    }
                }
                case COWER -> {
                    if (t % 5 == 0) level.sendParticles(ParticleTypes.SMOKE, getX(), getY() + 2.4, getZ(), 4, 0.4, 0.3, 0.4, 0.01);
                    if (t >= length(COWER)) {
                        cowerTicks = 0;
                        endMove(20);
                        level.broadcastEntityEvent(this, REST);   // the client lets go of the pose
                        return;
                    }
                }
                default -> {}
            }
            if (move != COWER && t >= length(move)) endMove(move == BEAM ? 40 : move == RAISE ? 30 : 30 + random.nextInt(20));
        }

        @Override
        protected void clientTick() {
            if (open()) {
                // His lantern burns wild while he swings it.
                Vec3 c = lantern();
                if (tickCount % 5 == 0) level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, c.x + random.nextGaussian() * 0.5, c.y + 0.3, c.z + random.nextGaussian() * 0.5, 0, 0.02, 0);
            }
            if (guarding()) {
                // The cold light he hides behind, turning round him.
                for (int i = 0; i < 3; i++) {
                    double a = tickCount * 0.16 + i * Math.PI * 2 / 3;
                    level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX() + Math.cos(a) * 1.7, getY() + 0.4 + (tickCount * 3 + i * 25) % 75 / 25.0, getZ() + Math.sin(a) * 1.7, 0, 0.005, 0);
                }
            }
            if (tickCount % 4 == 0 && !dark()) {
                // The candle stubs on his shoulders, and the lantern in his hand.
                double yr = Math.toRadians(yBodyRot), cos = Math.cos(yr), sin = Math.sin(yr);
                for (int side : new int[]{-1, 1}) {
                    double x = side * 0.62, z = 0.1;
                    level().addParticle(ParticleTypes.SMALL_FLAME, getX() + x * cos - z * sin, getY() + 2.75, getZ() + x * sin + z * cos, 0, 0.005, 0);
                }
                if (tickCount % 8 == 0) {
                    double x = 0.95, z = -0.4;
                    level().addParticle(ParticleTypes.SOUL_FIRE_FLAME, getX() + x * cos - z * sin, getY() + 0.9, getZ() + x * sin + z * cos, 0, 0.01, 0);
                }
            }
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getAmbientSound() {
            return asleep ? null : SoundEvents.SKELETON_AMBIENT;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource src) {
            return SoundEvents.WITHER_SKELETON_HURT;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getDeathSound() {
            return SoundEvents.WITHER_SKELETON_DEATH;
        }

        @Override
        protected void playStepSound(BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
            playSound(SoundEvents.WOOD_STEP, 0.5F, 0.5F);
        }

        @Override
        public float getVoicePitch() {
            return 0.6F;
        }
    }

    // ================================================================ the Old Gardener

    public static class Gardener extends Guardian {
        private static final DustParticleOptions SPORE = new DustParticleOptions(new Vector3f(0.6F, 0.74F, 0.16F), 2.6F);
        private static final DustParticleOptions SPORE_MARK = new DustParticleOptions(new Vector3f(0.75F, 1.0F, 0.15F), 1.6F);
        private static final double CLOUD_R = 2.6, GRAB_R = 1.5, EMERGE_R = 2.6;
        private static final int SUNK = 16, RIPPLE_FIXED = 44, UP = 62;

        /** A spore cloud: where it hangs, and until when. */
        private record Cloud(Vec3 at, long until) {}

        /** A player the roots hold: where, until when, and the root blocks round them. */
        private static final class Held {
            Vec3 at = Vec3.ZERO;
            long until;
            final List<BlockPos> roots = new ArrayList<>();
        }

        private final List<Cloud> clouds = new ArrayList<>();
        /** Where the move under way will put its spore clouds or its grabbing roots. */
        private final List<Vec3> marks = new ArrayList<>();
        /** Where a sprinkler runs just now (RootHall), {x, z, radius}: no spores can hang there. */
        private final List<double[]> wet = new ArrayList<>();
        private final java.util.Map<UUID, Held> held = new java.util.HashMap<>();
        private Vec3 ripple = Vec3.ZERO;
        private boolean nameShown;
        private int soakTicks;
        // 0.188.0: how many hits his swollen mushrooms have taken, whether they burst; the gold ring; the flood's wave.
        private int swollenHits, shareCd = 200;
        private boolean burst;
        @Nullable
        private UUID shareOn;
        /** RootHall: the hall is flooded (his last third): where he comes up, a wave runs out over the water. */
        boolean flood;

        public Gardener(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        /** The mushrooms on his shoulders swell before he lets his spores go: hits high on him then count far more, and enough burst them. */
        @Override
        protected double weakMult(DamageSource src) {
            if (!open()) return 1.0;
            double h = hitHeight(src);
            if (h >= 0 && h < 0.55) return 1.0;
            weakHit(position().add(0, 2.9, 0));
            if (src.getEntity() instanceof ServerPlayer && ++swollenHits >= NbConfig.settings.gardenerBurstHits) burst = true;
            return NbConfig.settings.gardenerWeakMult;
        }

        @Override
        protected boolean unstoppable() {
            return sunk();
        }

        /** Down in the roots, where nothing reaches him. */
        boolean sunk() {
            return move == SINK && moveTick >= SUNK && moveTick < UP;
        }

        /** When his spores fly: later since 0.188.0, so there is time to shoot the mushrooms. */
        private int sporeTick() {
            return guards() ? 36 : 22;
        }

        @Override
        public void tick() {
            super.tick();
            if (!(level() instanceof ServerLevel level)) return;
            if (shareCd > 0) shareCd--;
            open(guards() && !guarded && move == SPORES && moveTick >= 6 && moveTick < sporeTick());
            if (!burst) return;
            burst = false;
            swollenHits = 0;
            if (move != SPORES) return;
            // Burst on him: his own spores in his face, and nobody else's.
            open(false);
            marks.clear();
            endMove(40);
            level.broadcastEntityEvent(this, DRY);
            staggerTicks = Math.max(staggerTicks, NbConfig.settings.gardenerBurstStagger * 20);
            cooldown = Math.max(cooldown, NbConfig.settings.gardenerBurstStagger * 20);
            playSound(SoundEvents.PUFFER_FISH_DEATH, 2.5F, 0.4F);
            playSound(SoundEvents.SLIME_BLOCK_BREAK, 2.5F, 0.5F);
            playSound(SoundEvents.ZOMBIE_VILLAGER_HURT, 2.0F, 0.5F);
            level.sendParticles(SPORE, getX(), getY() + 2.6, getZ(), 60, 0.7, 0.6, 0.7, 0);
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.RED_MUSHROOM_BLOCK.defaultBlockState()), getX(), getY() + 2.9, getZ(), 50, 0.6, 0.3, 0.6, 0.2);
            for (ServerPlayer p : Arena.fighters(this)) p.displayClientMessage(net.minecraft.network.chat.Component.literal("The mushrooms burst on him!").withStyle(net.minecraft.ChatFormatting.GOLD), true);
        }

        @Override
        boolean force(String m, ServerPlayer at) {
            if (asleep || move == ROAR || sunk()) return false;
            if (move != 0) endMove(0);
            setTarget(at);
            switch (m) {
                case "rake" -> startMove(RAKE);
                case "spores" -> startMove(SPORES);
                case "grab" -> startMove(GRAB);
                case "sink" -> startMove(SINK);
                case "share" -> {
                    shareOn = at.getUUID();
                    startMove(SHARE);
                }
                default -> {
                    return false;
                }
            }
            swollenHits = 0;
            aimAt(at);
            return true;
        }

        @Override
        public boolean hurt(DamageSource src, float amount) {
            // Down in the roots, nothing reaches him.
            if (move == SINK && moveTick >= SUNK && moveTick < UP && !src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return false;
            return super.hurt(src, amount);
        }

        @Override
        protected double damageMult() {
            return move == SOAK ? NbConfig.settings.arenaLuredDamageMult : 1.0;
        }

        /** RootHall: where the sprinklers run now. Clouds there wash away, and none can settle there. */
        void wet(List<double[]> zones) {
            wet.clear();
            wet.addAll(zones);
        }

        /** RootHall: a valve opened; its water washes away any cloud within r of (x, z). */
        void wash(double x, double z, double r) {
            clouds.removeIf(c -> {
                boolean gone = Math.hypot(c.at.x - x, c.at.z - z) <= r + CLOUD_R * 0.5;
                if (gone && level() instanceof ServerLevel level) {
                    level.sendParticles(ParticleTypes.SPLASH, c.at.x, c.at.y + 0.5, c.at.z, 30, 1.2, 0.3, 1.2, 0.1);
                }
                return gone;
            });
        }

        private boolean isWet(Vec3 p) {
            for (double[] w : wet) if (Math.hypot(p.x - w[0], p.z - w[1]) <= w[2]) return true;
            return false;
        }

        /** RootHall: all three valves run. Drenched, he stands spluttering (and comes up out of the roots if he was down there). */
        void soak(int ticks) {
            if (asleep || move == ROAR) return;
            if (move == SINK && moveTick >= SUNK) surface();
            marks.clear();
            soakTicks = Math.max(20, ticks);
            jobDone();
            getNavigation().stop();
            startMove(SOAK);
            playSound(SoundEvents.PLAYER_SPLASH_HIGH_SPEED, 2.0F, 0.6F);
            playSound(SoundEvents.ZOMBIE_VILLAGER_HURT, 2.0F, 0.5F);
        }

        /** RootHall: a root block right-clicked. Someone else's roots: torn away. Your own: you cannot reach. True when it was a root of his. */
        boolean free(ServerPlayer by, BlockPos pos) {
            for (java.util.Map.Entry<UUID, Held> e : new ArrayList<>(held.entrySet())) {
                if (!e.getValue().roots.contains(pos)) continue;
                if (e.getKey().equals(by.getUUID())) {
                    by.displayClientMessage(net.minecraft.network.chat.Component.literal("You can't reach to pull them off: a friend has to tear them away!")
                            .withStyle(net.minecraft.ChatFormatting.GRAY), true);
                    return true;
                }
                release(e.getKey(), by);
                return true;
            }
            return false;
        }

        boolean holds(UUID who) {
            return held.containsKey(who);
        }

        @Override
        protected void onSleep() {
            clouds.clear();
            marks.clear();
            wet.clear();
            releaseAll();
            flood = burst = false;
            swollenHits = 0;
            shareCd = 200;
            open(false);
            if (isInvisible()) {
                setInvisible(false);
                setCustomNameVisible(nameShown);
            }
        }

        @Override
        public void die(DamageSource src) {
            releaseAll();
            clouds.clear();
            super.die(src);
        }

        @Override
        protected boolean isPose(byte id) {
            return id >= RAKE && id <= DRY || id == SHARE;
        }

        @Override
        protected int hitTick(byte m) {
            return switch (m) {
                case RAKE -> 16;
                case SPORES -> sporeTick();
                case SHARE -> 50;
                case GRAB -> 24;
                case SINK -> UP;
                default -> 0;
            };
        }

        @Override
        protected int length(byte m) {
            return switch (m) {
                case RAKE -> 28;
                case SPORES -> sporeTick() + 12;
                case SHARE -> 62;
                case GRAB -> 40;
                case SINK -> UP + 14;
                case SOAK -> soakTicks > 0 ? soakTicks : 80;
                case DRY -> 1;
                case ROAR -> 40;
                default -> 0;
            };
        }

        @Override
        protected int animLength(byte m) {
            return switch (m) {
                case SINK -> SUNK + 2;
                case EMERGE -> 14;
                case SOAK -> NbConfig.settings.gardenerSoakSeconds * 20;
                default -> length(m);
            };
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (!(level() instanceof ServerLevel level) || asleep) return;
            tickClouds(level);
            tickHeld(level);
        }

        @Override
        protected void act(ServerLevel level, @Nullable LivingEntity tgt) {
            if (tgt == null) {
                getNavigation().stop();
                return;
            }
            getLookControl().setLookAt(tgt, 30F, 30F);
            double d = distanceTo(tgt);
            if (guarded) {
                // Shut up in his bark he stands rooted, and only his spores and his roots go out.
                getNavigation().stop();
                if (--cooldown > 0) return;
                startMove(random.nextInt(4) > 0 || held.containsKey(tgt.getUUID()) ? SPORES : GRAB);
                aimAt(tgt);
                return;
            }
            if (--cooldown <= 0) {
                swollenHits = 0;
                if (guards() && stage >= 1 && shareCd <= 0 && random.nextInt(3) == 0) {
                    shareCd = NbConfig.settings.gardenerShareSeconds * 20;
                    shareOn = tgt.getUUID();
                    getNavigation().stop();
                    startMove(SHARE);
                    return;
                }
                int r = random.nextInt(10);
                boolean canGrab = !held.containsKey(tgt.getUUID());
                if (d < 4.0) startMove(r < 6 ? RAKE : r < 8 && canGrab ? GRAB : SPORES);
                else if (d < 16) startMove(r < 4 ? SPORES : r < 7 && canGrab ? GRAB : SINK);
                else startMove(r < 6 ? SINK : SPORES);
                getNavigation().stop();
                aimAt(tgt);
                return;
            }
            getNavigation().moveTo(tgt, 1.0);
        }

        private void aimAt(LivingEntity tgt) {
            face(tgt.position().subtract(position()));
            aim = position();
            marks.clear();
            if (move == SPORES || move == GRAB) {
                // No root of his can grow up into the wide light.
                if (move == SPORES || !RootHall.sunlit(this, tgt.position())) marks.add(Arena.keepOnDeck(this, tgt.position()));
                if (phaseTwo) {
                    // From now on more of you at once: two more clouds, or a second grab.
                    int more = move == SPORES ? 2 : 1;
                    for (ServerPlayer p : Arena.fighters(this)) {
                        if (more <= 0) break;
                        if (p == tgt || held.containsKey(p.getUUID()) || move == GRAB && RootHall.sunlit(this, p.position())) continue;
                        marks.add(Arena.keepOnDeck(this, p.position()));
                        more--;
                    }
                }
            }
            if (move == SINK) ripple = clearSpot(Arena.keepOnDeck(this, tgt.position()));
        }

        /** A place he fits (not in the tree or a root), near p; where he is if there is none. */
        private Vec3 clearSpot(Vec3 p) {
            for (int r = 0; r <= 3; r++) for (int i = 0; i < (r == 0 ? 1 : 8); i++) {
                double a = Math.PI * 2 * i / 8;
                Vec3 q = p.add(Math.cos(a) * r, 0, Math.sin(a) * r);
                if (level().noCollision(this, getBoundingBox().move(q.subtract(position())))) return q;
            }
            return position();
        }

        @Override
        protected void tickMove(ServerLevel level, @Nullable LivingEntity tgt) {
            int t = ++moveTick;
            setYHeadRot(getYRot());
            setYBodyRot(getYRot());
            NbConfig.Settings s = NbConfig.settings;
            switch (move) {
                case RAKE -> {
                    if (t < 16 && t % 3 == 1 && marks()) arc(level, 4.5, 80);
                    if (t < 16 && t % 3 == 2) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSS_BLOCK.defaultBlockState()),
                            getX() + dir.x * 2.6, getY() + 0.2, getZ() + dir.z * 2.6, 8, 1.4, 0.05, 1.4, 0);
                    if (t == 8) playSound(SoundEvents.HOE_TILL, 2.0F, 0.5F);
                    if (t == 16) {
                        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.6F);
                        playSound(SoundEvents.ROOTED_DIRT_BREAK, 2.0F, 0.7F);
                        arcHit(4.5, 80, s.gardenerRakeDamage);
                    }
                }
                case SINK -> {
                    BlockParticleOption dirt = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState());
                    if (t < SUNK && t % 2 == 0) level.sendParticles(dirt, getX(), getY() + 0.2, getZ(), 8, 0.7, 0.1, 0.7, 0.1);
                    if (t == 2) playSound(SoundEvents.ROOTED_DIRT_BREAK, 2.0F, 0.5F);
                    if (t == SUNK) {
                        nameShown = isCustomNameVisible();
                        setCustomNameVisible(false);
                        setInvisible(true);
                        playSound(SoundEvents.MUD_BREAK, 2.0F, 0.5F);
                    }
                    // The ripple follows whoever he is after for a while, then holds still: that is where he will come up.
                    if (t > SUNK && t < RIPPLE_FIXED && tgt != null && tgt.isAlive()) ripple = clearSpot(Arena.keepOnDeck(this, tgt.position()));
                    if (t > SUNK && t < UP && t % 3 == 0) {
                        if (marks()) ring(level, ripple, EMERGE_R, t >= RIPPLE_FIXED);
                        level.sendParticles(dirt, ripple.x, ripple.y + 0.2, ripple.z, 6, 0.9, 0.05, 0.9, 0.05);
                        if (t % 9 == 0) level.playSound(null, BlockPos.containing(ripple), SoundEvents.ROOTED_DIRT_STEP, SoundSource.HOSTILE, 2.0F, 0.5F);
                    }
                    if (t == UP) {
                        surface();
                        playSound(SoundEvents.ROOTED_DIRT_BREAK, 2.5F, 0.4F);
                        playSound(SoundEvents.ZOMBIE_VILLAGER_AMBIENT, 2.0F, 0.45F);
                        level.sendParticles(dirt, getX(), getY() + 0.5, getZ(), 50, 1.2, 0.6, 1.2, 0.2);
                        for (ServerPlayer p : Arena.fighters(this)) {
                            Vec3 off = new Vec3(p.getX() - getX(), 0, p.getZ() - getZ());
                            if (off.length() > EMERGE_R || Math.abs(p.getY() - getY()) > 2.5) continue;
                            Vec3 out = off.lengthSqr() < 0.01 ? dir : off.normalize();
                            hit(p, s.gardenerEmergeDamage, out.scale(0.8), 0.5);
                        }
                        if (flood) RootHall.wave(this);
                    }
                }
                case SPORES -> {
                    int fly = sporeTick();
                    if (t < fly && t % 3 == 1 && marks()) for (Vec3 m : marks) sporeRing(level, m);
                    // They creak and swell, higher and higher.
                    if (t < fly && t % 6 == 3) playSound(SoundEvents.HONEY_BLOCK_SLIDE, 2.0F, 0.6F + t * 0.025F);
                    if (t % 4 == 0 && t < fly) level.sendParticles(SPORE, getX(), getY() + 2.6, getZ(), 6, 0.5, 0.3, 0.5, 0);
                    if (t == 2) playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 2.0F, 0.4F);
                    if (t == fly) {
                        playSound(SoundEvents.PUFFER_FISH_BLOW_OUT, 2.0F, 0.4F);
                        long until = level.getGameTime() + s.gardenerSporeSeconds * 20L;
                        for (Vec3 m : marks) {
                            if (isWet(m)) {
                                level.sendParticles(ParticleTypes.SPLASH, m.x, m.y + 0.5, m.z, 20, 1.0, 0.3, 1.0, 0.1);
                                continue;
                            }
                            clouds.add(new Cloud(m, until));
                            level.sendParticles(SPORE, m.x, m.y + 0.8, m.z, 40, 1.4, 0.6, 1.4, 0);
                        }
                    }
                }
                case GRAB -> {
                    if (t == 6) playSound(SoundEvents.ROOTED_DIRT_BREAK, 2.0F, 0.6F);
                    if (t < 24 && t % 3 == 1) for (Vec3 m : marks) {
                        if (marks()) ring(level, m, GRAB_R, t > 15);
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MANGROVE_ROOTS.defaultBlockState()), m.x, m.y + 0.2, m.z, 4, 0.6, 0.05, 0.6, 0.05);
                    }
                    if (t == 24) {
                        playSound(SoundEvents.MANGROVE_ROOTS_PLACE, 2.5F, 0.5F);
                        for (ServerPlayer p : Arena.fighters(this)) for (Vec3 m : marks) {
                            if (Math.hypot(p.getX() - m.x, p.getZ() - m.z) <= GRAB_R && Math.abs(p.getY() - m.y) < 2.0) {
                                hold(level, p);
                                break;
                            }
                        }
                    }
                }
                case SHARE -> {
                    if (!share(level, t, shareOn, s.gardenerShareDamage, s.gardenerShareRadius, "A seed takes root on you! Get everyone into your gold ring!",
                            "A seed takes root on %s! Get into the gold ring to share it!")) {
                        endMove(20);
                        break;
                    }
                    if (t == 50) {
                        playSound(SoundEvents.PUFFER_FISH_BLOW_OUT, 2.5F, 0.6F);
                        level.playSound(null, BlockPos.containing(aim), SoundEvents.MANGROVE_ROOTS_BREAK, SoundSource.HOSTILE, 2.5F, 0.6F);
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()), aim.x, aim.y + 0.4, aim.z, 50, 1.2, 0.5, 1.2, 0.2);
                    }
                }
                case SOAK -> {
                    if (t % 3 == 0) {
                        level.sendParticles(ParticleTypes.FALLING_WATER, getX(), getY() + 3.0, getZ(), 8, 0.6, 0.2, 0.6, 0);
                        level.sendParticles(ParticleTypes.SPLASH, getX(), getY() + 0.2, getZ(), 6, 0.6, 0.0, 0.6, 0.05);
                    }
                    if (t >= length(SOAK)) {
                        soakTicks = 0;
                        endMove(20);
                        level.broadcastEntityEvent(this, DRY);   // the client lets go of the pose
                        return;
                    }
                }
                default -> {}
            }
            if (move != SOAK && t >= length(move)) endMove(move == SINK ? 30 : 30 + random.nextInt(20));
        }

        /** Up out of the roots where the ripple was. */
        private void surface() {
            moveTo(ripple.x, ripple.y, ripple.z, getYRot(), 0);
            setInvisible(false);
            setCustomNameVisible(nameShown);
            level().broadcastEntityEvent(this, EMERGE);
            moveTick = Math.max(moveTick, UP);
        }

        private void sporeRing(ServerLevel level, Vec3 m) {
            int n = (int) (CLOUD_R * 10);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n;
                level.sendParticles(SPORE_MARK, m.x + Math.cos(a) * CLOUD_R, m.y + 0.15, m.z + Math.sin(a) * CLOUD_R, 1, 0, 0, 0, 0);
            }
            level.sendParticles(SPORE_MARK, m.x, m.y + 0.15, m.z, 6, 0.8, 0, 0.8, 0);
        }

        private void tickClouds(ServerLevel level) {
            long gt = level.getGameTime();
            clouds.removeIf(c -> gt >= c.until || isWet(c.at));
            if (clouds.isEmpty()) return;
            if (gt % 4 == 0) for (Cloud c : clouds) {
                level.sendParticles(SPORE, c.at.x, c.at.y + 0.7, c.at.z, 7, 1.3, 0.5, 1.3, 0);
                level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, c.at.x, c.at.y + 1.2, c.at.z, 2, 1.2, 0.5, 1.2, 0);
            }
            if (gt % 20 != 0) return;
            for (ServerPlayer p : Arena.fighters(this)) for (Cloud c : clouds) {
                if (Math.hypot(p.getX() - c.at.x, p.getZ() - c.at.z) > CLOUD_R || Math.abs(p.getY() - c.at.y) > 2.5) continue;
                p.hurt(damageSources().magic(), (float) NbConfig.settings.gardenerSporeDamage);
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 0));
                break;
            }
        }

        private void hold(ServerLevel level, ServerPlayer p) {
            if (held.containsKey(p.getUUID())) return;
            Held h = new Held();
            h.at = p.position();
            h.until = level.getGameTime() + NbConfig.settings.gardenerGrabSeconds * 20L;
            BlockPos feet = BlockPos.containing(p.position());
            for (int dy = 0; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
                if (dx == 0 && dz == 0) continue;
                BlockPos q = feet.offset(dx, dy, dz);
                BlockState here = level.getBlockState(q);
                boolean water = here.is(Blocks.WATER) && here.getFluidState().isSource();
                if (!here.isAir() && !water) continue;
                if (!level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(q)).isEmpty()) continue;
                level.setBlock(q, Blocks.MANGROVE_ROOTS.defaultBlockState().setValue(BlockStateProperties.WATERLOGGED, water), 2);
                h.roots.add(q.immutable());
            }
            held.put(p.getUUID(), h);
            p.setDeltaMovement(Vec3.ZERO);
            p.hurtMarked = true;
            Game.title(p, net.minecraft.network.chat.Component.empty(), net.minecraft.network.chat.Component.literal(Arena.fighters(this).size() > 1 ? "The roots have you! Call a friend!" : "The roots have you!")
                    .withStyle(net.minecraft.ChatFormatting.GOLD));
            String name = p.getGameProfile().getName();
            for (ServerPlayer q : Arena.fighters(this)) if (q != p) {
                q.displayClientMessage(net.minecraft.network.chat.Component.literal("The roots have " + name + "! Right-click the roots to tear them away!")
                        .withStyle(net.minecraft.ChatFormatting.GOLD), true);
            }
        }

        private void tickHeld(ServerLevel level) {
            if (held.isEmpty()) return;
            long gt = level.getGameTime();
            List<ServerPlayer> fs = Arena.fighters(this);
            for (java.util.Map.Entry<UUID, Held> e : new ArrayList<>(held.entrySet())) {
                ServerPlayer p = level.getServer().getPlayerList().getPlayer(e.getKey());
                Held h = e.getValue();
                if (p == null || !fs.contains(p) || p.level() != level || gt >= h.until) {
                    release(e.getKey(), null);
                    continue;
                }
                if (Math.hypot(p.getX() - h.at.x, p.getZ() - h.at.z) > 0.25) p.teleportTo(h.at.x, p.getY(), h.at.z);
                p.setDeltaMovement(0, Math.min(0, p.getDeltaMovement().y), 0);
                p.hurtMarked = true;
                if (gt % 10 == 0) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MANGROVE_ROOTS.defaultBlockState()),
                        p.getX(), p.getY() + 0.4, p.getZ(), 4, 0.4, 0.3, 0.4, 0.02);
            }
        }

        private void release(UUID who, @Nullable ServerPlayer by) {
            Held h = held.remove(who);
            if (h == null || !(level() instanceof ServerLevel level)) return;
            for (BlockPos q : h.roots) {
                BlockState st = level.getBlockState(q);
                if (!st.is(Blocks.MANGROVE_ROOTS)) continue;
                level.setBlock(q, st.getValue(BlockStateProperties.WATERLOGGED) ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState(), 2);
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st), q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.05);
            }
            Vec3 at = h.at;
            level.playSound(null, BlockPos.containing(at), SoundEvents.MANGROVE_ROOTS_BREAK, SoundSource.BLOCKS, 2.0F, 0.8F);
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(who);
            if (p != null && by != null) {
                String msg = by.getGameProfile().getName() + " tore the roots away from " + p.getGameProfile().getName() + "!";
                for (ServerPlayer q : Arena.fighters(this)) q.displayClientMessage(net.minecraft.network.chat.Component.literal(msg).withStyle(net.minecraft.ChatFormatting.GOLD), true);
            } else if (p != null) {
                p.displayClientMessage(net.minecraft.network.chat.Component.literal("The roots let go.").withStyle(net.minecraft.ChatFormatting.GRAY), true);
            }
        }

        private void releaseAll() {
            for (UUID who : new ArrayList<>(held.keySet())) release(who, null);
        }

        @Override
        protected void clientTick() {
            if (isInvisible()) return;
            if (tickCount % 6 == 0) {
                // Spores drifting off his coat.
                level().addParticle(ParticleTypes.SPORE_BLOSSOM_AIR, getX() + (random.nextDouble() - 0.5) * 1.4, getY() + 1.5 + random.nextDouble() * 1.5,
                        getZ() + (random.nextDouble() - 0.5) * 1.4, 0, 0, 0);
            }
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getAmbientSound() {
            return asleep || isInvisible() ? null : SoundEvents.ZOMBIE_VILLAGER_AMBIENT;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource src) {
            return SoundEvents.HUSK_HURT;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getDeathSound() {
            return SoundEvents.ZOMBIE_VILLAGER_DEATH;
        }

        @Override
        protected void playStepSound(BlockPos pos, BlockState state) {
            playSound(SoundEvents.ROOTED_DIRT_STEP, 0.6F, 0.5F);
        }

        @Override
        public float getVoicePitch() {
            return 0.55F;
        }
    }


    // ================================================================ the Furnace Master

    public static class FurnaceMaster extends Guardian {
        private static final EntityDataAccessor<Boolean> HOT = SynchedEntityData.defineId(FurnaceMaster.class, EntityDataSerializers.BOOLEAN);
        private static final double SLAM_R = 3.4, SLAG_R = 1.7;
        /** Where the slam comes down, and where the gobs of slag will land. */
        private Vec3 slam = Vec3.ZERO;
        private final List<Vec3> gobs = new ArrayList<>();
        private int steamTicks;
        /** Phase two: white-hot until hotUntil; the next time at nextHot (ticks of his own life). */
        private int hotUntil, nextHot;
        /** 0.188.0: who he is coming for, white-hot, and when he may again. */
        @Nullable
        private UUID chaseOn;
        private int chaseCd = 160;
        /** The three blows of the forge beat: each strikes a band of floor round him, {from, to}. */
        private static final double[][] BANDS = {{0, 3.6}, {3.6, 7.6}, {7.6, 12}};

        private int beat() {
            return 20;
        }

        private int blow(int k) {
            return 26 + k * beat();
        }

        /** After his great slam the hammer sticks, and the little chimney on his back roars: hits on him from behind count far more. */
        @Override
        protected double weakMult(DamageSource src) {
            if (!open() || fromFront(src, 95)) return 1.0;
            weakHit(position().add(0, 3.6, 0).subtract(dir.scale(0.9)));
            return NbConfig.settings.furnaceWeakMult;
        }

        @Override
        public void tick() {
            super.tick();
            if (!(level() instanceof ServerLevel level)) return;
            if (chaseCd > 0) chaseCd--;
            boolean was = open();
            open(guards() && !guarded && move == HAMMER && moveTick >= 25 && moveTick < 70);
            if (!open()) return;
            if (!was) {
                playSound(SoundEvents.LAVA_EXTINGUISH, 2.5F, 0.5F);
                playSound(SoundEvents.FIRECHARGE_USE, 2.0F, 0.5F);
            }
            Vec3 c = position().add(0, 4.3, 0).subtract(dir.scale(0.8));
            level.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 4, 0.12, 0.3, 0.12, 0.03);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + 0.5, c.z, 2, 0.1, 0.3, 0.1, 0.02);
        }

        @Override
        boolean force(String m, ServerPlayer at) {
            if (asleep || move == ROAR || !(level() instanceof ServerLevel level)) return false;
            if (move != 0) endMove(0);
            setTarget(at);
            switch (m) {
                case "hammer" -> startMove(HAMMER);
                case "slag" -> startMove(SLAG);
                case "kick" -> startMove(KICK);
                case "forge" -> startMove(FORGE);
                case "chase" -> {
                    chaseOn = at.getUUID();
                    startMove(CHASE);
                }
                default -> {
                    return false;
                }
            }
            aimAt(level, at);
            return true;
        }

        public FurnaceMaster(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(HOT, false);
        }

        /** For the model: how far through the beat of the forge blow under way (0 to 1, struck at 1). */
        float forgeSwing(float partial) {
            float at = animProgress(partial) * length(FORGE), k = (at - blow(0)) / beat() + 1;
            return at >= blow(2) ? 0 : k < 0 ? 0 : k - (float) Math.floor(k);
        }

        /** For the model: the slam's old pose, held on the floor while the hammer sticks. */
        float slamProgress(float p) {
            float at = p * length(HAMMER);
            return !guards() ? p : at <= 28 ? at / 38F : at < 68 ? 28 / 38F : Math.min(1, (at - 40) / 38F);
        }

        /** For the renderer: glowing white-hot. */
        boolean hot() {
            return entityData.get(HOT);
        }

        @Override
        protected double damageMult() {
            return move == STEAM || hot() ? NbConfig.settings.arenaLuredDamageMult : 1.0;
        }

        /** Arena (Crucible): both valves shut. He staggers in the steam, dropping whatever he was doing. */
        void steam(int ticks) {
            if (asleep || move == ROAR) return;
            gobs.clear();
            steamTicks = Math.max(20, ticks);
            jobDone();
            getNavigation().stop();
            startMove(STEAM);
            playSound(SoundEvents.IRON_GOLEM_DAMAGE, 2.0F, 0.5F);
        }

        @Override
        protected void onSleep() {
            gobs.clear();
            entityData.set(HOT, false);
            hotUntil = 0;
            nextHot = 0;
            chaseCd = 160;
            open(false);
        }

        @Override
        protected void onPhaseTwo() {
            nextHot = tickCount + 120;
        }

        @Override
        protected boolean isPose(byte id) {
            return id >= HAMMER && id <= STEADY || id == FORGE || id == CHASE;
        }

        @Override
        protected int hitTick(byte m) {
            return switch (m) {
                case HAMMER -> 24;
                case SLAG -> 28;
                case KICK -> 12;
                case FORGE -> blow(0);
                default -> 0;
            };
        }

        @Override
        protected int length(byte m) {
            return switch (m) {
                case HAMMER -> guards() ? 78 : 38;
                case SLAG -> 36;
                case KICK -> 26;
                case FORGE -> blow(2) + 16;
                case CHASE -> NbConfig.settings.furnaceChaseSeconds * 20;
                case STEAM -> steamTicks > 0 ? steamTicks : 100;
                case STEADY -> 1;
                case ROAR -> 40;
                default -> 0;
            };
        }

        @Override
        protected int animLength(byte m) {
            return m == STEAM ? NbConfig.settings.furnaceSteamSeconds * 20 : length(m);
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (!(level() instanceof ServerLevel level) || asleep) return;
            NbConfig.Settings s = NbConfig.settings;
            // Phase two: now and then he glows white-hot, scorching whoever is close.
            // Guarding, he is white-hot all through.
            if (guarded && !hot() && move != STEAM) {
                entityData.set(HOT, true);
                playSound(SoundEvents.BLAZE_SHOOT, 2.5F, 0.4F);
                hotUntil = tickCount;
            }
            if (phaseTwo && !hot() && nextHot > 0 && tickCount >= nextHot && move != STEAM) {
                entityData.set(HOT, true);
                hotUntil = tickCount + s.furnaceHotSeconds * 20;
                playSound(SoundEvents.BLAZE_SHOOT, 2.0F, 0.5F);
                playSound(SoundEvents.FIRECHARGE_USE, 2.0F, 0.6F);
                for (ServerPlayer p : Arena.fighters(this)) {
                    p.displayClientMessage(net.minecraft.network.chat.Component.literal("He glows white-hot! Hit him hard, but keep your distance!")
                            .withStyle(net.minecraft.ChatFormatting.GOLD), true);
                }
            }
            if (hot()) {
                if (tickCount % 3 == 0) {
                    ring(level, position(), 2.6, false);
                    level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 1.6, getZ(), 6, 0.6, 1.0, 0.6, 0.02);
                }
                if (tickCount % 20 == 0) for (ServerPlayer p : Arena.fighters(this)) {
                    if (p.distanceTo(this) > 2.6 + getBbWidth() / 2) continue;
                    if (p.hurt(damageSources().onFire(), (float) s.furnaceHotBurn)) p.setSecondsOnFire(2);
                }
                if (tickCount >= hotUntil && !guarded && move != CHASE || move == STEAM) {
                    entityData.set(HOT, false);
                    nextHot = tickCount + s.furnaceHotEverySeconds * 20;
                    playSound(SoundEvents.FIRE_EXTINGUISH, 1.5F, 0.6F);
                }
            }
        }

        @Override
        protected void act(ServerLevel level, @Nullable LivingEntity tgt) {
            if (tgt == null) {
                getNavigation().stop();
                return;
            }
            getLookControl().setLookAt(tgt, 30F, 30F);
            double d = distanceTo(tgt);
            if (guarded) {
                // White-hot he stands at his work: the beat, his slag, the ladle.
                getNavigation().stop();
                if (--cooldown > 0) return;
                int r = random.nextInt(5);
                startMove(d < 12.5 && r < 2 ? FORGE : Crucible.canPour(this) && r == 2 ? KICK : SLAG);
                aimAt(level, tgt);
                return;
            }
            if (--cooldown <= 0) {
                boolean ladle = Crucible.canPour(this);
                if (guards() && stage >= 1 && chaseCd <= 0 && d > 4 && random.nextInt(3) == 0) {
                    chaseCd = NbConfig.settings.furnaceChaseEverySeconds * 20;
                    chaseOn = tgt.getUUID();
                    startMove(CHASE);
                    return;
                }
                if (guards() && d < 11 && random.nextInt(4) == 0) {
                    getNavigation().stop();
                    startMove(FORGE);
                    aimAt(level, tgt);
                    return;
                }
                int r = random.nextInt(6);
                if (d < 4.5) startMove(r < 4 ? HAMMER : SLAG);
                else if (d < 14) startMove(ladle && r < 2 ? KICK : r < 5 ? SLAG : HAMMER);
                else startMove(ladle && r < 3 ? KICK : SLAG);
                if (move == HAMMER && d > 6) move = 0;   // too far for the hammer: walk in first
                if (move != 0) {
                    getNavigation().stop();
                    aimAt(level, tgt);
                    return;
                }
                cooldown = 10;
            }
            getNavigation().moveTo(tgt, 1.0);
        }

        private void aimAt(ServerLevel level, LivingEntity tgt) {
            face(tgt.position().subtract(position()));
            aim = tgt.position();
            gobs.clear();
            if (move == HAMMER) {
                double reach = Math.min(2.6, Math.max(1.6, distanceTo(tgt) - 0.5));
                slam = Arena.keepOnDeck(this, position().add(dir.scale(reach)));
            } else if (move == SLAG) {
                gobs.add(Arena.keepOnDeck(this, tgt.position()));
                if (phaseTwo) {
                    // Two more gobs: on others if there are others, else either side of the first.
                    List<ServerPlayer> others = new ArrayList<>(Arena.fighters(this));
                    others.remove(tgt);
                    for (int i = 0; i < 2; i++) {
                        if (!others.isEmpty()) gobs.add(Arena.keepOnDeck(this, others.remove(random.nextInt(others.size())).position()));
                        else {
                            double a = Math.toRadians(random.nextInt(360));
                            gobs.add(Arena.keepOnDeck(this, tgt.position().add(Math.cos(a) * 3.5, 0, Math.sin(a) * 3.5)));
                        }
                    }
                }
            }
        }

        @Override
        protected void tickMove(ServerLevel level, @Nullable LivingEntity tgt) {
            int t = ++moveTick;
            setYHeadRot(getYRot());
            setYBodyRot(getYRot());
            NbConfig.Settings s = NbConfig.settings;
            switch (move) {
                case HAMMER -> {
                    if (t < 24 && t % 3 == 1 && marks()) ring(level, slam, SLAM_R, t > 14);
                    // The floor under it begins to glow through its cracks.
                    if (t < 24 && t % 2 == 0) level.sendParticles(ParticleTypes.SMALL_FLAME, slam.x, slam.y + 0.05, slam.z, 3, SLAM_R * 0.4, 0, SLAM_R * 0.4, 0);
                    if (t == 8) playSound(SoundEvents.ANVIL_PLACE, 1.2F, 0.5F);
                    if (t == 24) {
                        playSound(SoundEvents.ANVIL_LAND, 2.5F, 0.5F);
                        playSound(SoundEvents.GENERIC_EXPLODE, 1.2F, 0.7F);
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BLACKSTONE.defaultBlockState()),
                                slam.x, slam.y + 0.2, slam.z, 40, SLAM_R * 0.4, 0.1, SLAM_R * 0.4, 0.2);
                        level.sendParticles(ParticleTypes.LAVA, slam.x, slam.y + 0.2, slam.z, 10, 0.8, 0.1, 0.8, 0);
                        for (ServerPlayer p : Arena.fighters(this)) {
                            Vec3 off = new Vec3(p.getX() - slam.x, 0, p.getZ() - slam.z);
                            if (off.length() > SLAM_R || p.getY() > slam.y + 2.5) continue;
                            Vec3 out = off.lengthSqr() < 0.01 ? dir : off.normalize();
                            hit(p, s.furnaceHammerDamage, out.scale(0.5), 0.45);
                        }
                        if (phaseTwo) Crucible.slag(this, slam);
                    }
                }
                case SLAG -> {
                    if (t < 28 && t % 3 == 1) for (Vec3 g : gobs) {
                        if (marks()) ring(level, g, SLAG_R, t > 18);
                        else level.sendParticles(ParticleTypes.SMOKE, g.x, g.y + 0.1, g.z, 5, 0.5, 0, 0.5, 0);
                    }
                    if (t == 6) playSound(SoundEvents.BUCKET_FILL_LAVA, 1.5F, 0.6F);
                    if (t == 16) playSound(SoundEvents.BLAZE_SHOOT, 1.5F, 0.5F);
                    if (t >= 16 && t < 28) {
                        // The gobs flying in a high arc from his hand.
                        double k = (t - 16) / 12.0;
                        Vec3 hand = position().add(0, 3.2, 0);
                        for (Vec3 g : gobs) {
                            Vec3 at = hand.lerp(g, k).add(0, Math.sin(k * Math.PI) * 4.0, 0);
                            level.sendParticles(ParticleTypes.LAVA, at.x, at.y, at.z, 2, 0.1, 0.1, 0.1, 0);
                            level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 2, 0.15, 0.15, 0.15, 0.01);
                        }
                    }
                    if (t == 28) {
                        for (Vec3 g : gobs) {
                            level.playSound(null, BlockPos.containing(g), SoundEvents.LAVA_POP, SoundSource.HOSTILE, 2.0F, 0.6F);
                            level.playSound(null, BlockPos.containing(g), SoundEvents.FIRE_EXTINGUISH, SoundSource.HOSTILE, 1.0F, 0.8F);
                            level.sendParticles(ParticleTypes.LAVA, g.x, g.y + 0.2, g.z, 12, 0.6, 0.1, 0.6, 0);
                            for (ServerPlayer p : Arena.fighters(this)) {
                                if (Math.hypot(p.getX() - g.x, p.getZ() - g.z) > SLAG_R || p.getY() > g.y + 2.5) continue;
                                if (struck.add(p.getUUID()) && p.hurt(damageSources().mobAttack(this), (float) s.furnaceSlagDamage)) p.setSecondsOnFire(3);
                            }
                            Crucible.slag(this, g);
                        }
                        gobs.clear();
                    }
                }
                case KICK -> {
                    if (t == 12) {
                        playSound(SoundEvents.ANVIL_LAND, 2.0F, 0.7F);
                        playSound(SoundEvents.CHAIN_PLACE, 2.0F, 0.5F);
                        Crucible.pour(this, aim);
                    }
                }
                case FORGE -> {
                    if (t == 1) aim = position();
                    for (int k = 0; k < 3; k++) {
                        int left = blow(k) - t;
                        if (left > 0 && left <= beat() && t % 3 == 1) band(level, BANDS[k][0], BANDS[k][1], left < 7);
                        if (left == 0) strike(level, k, s);
                    }
                    // Tick, tock: the half beat, so ears can keep the time.
                    int into = (t - blow(0) + 4 * beat()) % beat();
                    if (t < blow(2) && into == beat() / 2) playSound(SoundEvents.CHAIN_HIT, 1.8F, 0.8F);
                }
                case CHASE -> {
                    ServerPlayer on = chaseOn == null ? null : level.getServer().getPlayerList().getPlayer(chaseOn);
                    if (on == null || !Arena.fighters(this).contains(on)) {
                        endMove(20);
                        return;
                    }
                    if (t == 1) {
                        entityData.set(HOT, true);
                        hotUntil = tickCount + length(CHASE);
                        playSound(SoundEvents.RAVAGER_ROAR, 2.0F, 0.8F);
                        playSound(SoundEvents.FIRECHARGE_USE, 2.5F, 0.4F);
                        on.displayClientMessage(net.minecraft.network.chat.Component.literal("He is coming for you! Run!").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE), true);
                    }
                    if (t % 3 == 0) eye(level, on);
                    if (t % 10 == 0) on.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 2.0F, 1.0F);
                    if (t < 16) {
                        face(on.position().subtract(position()));
                        return;
                    }
                    if (t % 4 == 0) getNavigation().moveTo(on, NbConfig.settings.furnaceChaseSpeed);
                    level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 0.3, getZ(), 3, 0.5, 0.2, 0.5, 0.01);
                    if (distanceTo(on) < 3.2) {
                        // Caught up: the hammer.
                        getNavigation().stop();
                        endMove(0);
                        hotUntil = tickCount;
                        startMove(HAMMER);
                        aimAt(level, on);
                        return;
                    }
                }
                case STEAM -> {
                    if (t % 4 == 0) level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1.8, getZ(), 6, 0.6, 0.8, 0.6, 0.02);
                    if (t % 20 == 0) playSound(SoundEvents.LAVA_EXTINGUISH, 1.0F, 0.6F);
                    if (t >= length(STEAM)) {
                        steamTicks = 0;
                        endMove(20);
                        level.broadcastEntityEvent(this, STEADY);   // the client lets go of the pose
                        return;
                    }
                }
                default -> {}
            }
            if (move != STEAM && t >= length(move)) endMove(move == CHASE ? 30 : move == KICK ? 40 : move == SLAG ? 30 : 30 + random.nextInt(20));
        }

        /** The band of floor the next blow will strike: both its edges, and embers between them. */
        private void band(ServerLevel level, double in, double out, boolean hot) {
            if (marks()) {
                if (in > 0) ring(level, aim, in + 0.15, hot);
                ring(level, aim, out - 0.15, hot);
            }
            for (int i = 0; i < 10 + out * 2; i++) {
                double a = random.nextDouble() * Math.PI * 2, r = Math.sqrt(in * in + random.nextDouble() * (out * out - in * in));
                level.sendParticles(ParticleTypes.SMALL_FLAME, aim.x + Math.cos(a) * r, aim.y + 0.08, aim.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
            }
        }

        private void strike(ServerLevel level, int k, NbConfig.Settings s) {
            struck.clear();
            playSound(SoundEvents.ANVIL_LAND, 3.0F, 0.55F + k * 0.12F);
            playSound(SoundEvents.GENERIC_EXPLODE, 1.0F, 0.9F);
            double in = BANDS[k][0], out = BANDS[k][1];
            int n = (int) (out * 9);
            for (int i = 0; i < n; i++) {
                double a = Math.PI * 2 * i / n, r = in + random.nextDouble() * (out - in);
                double x = aim.x + Math.cos(a) * r, z = aim.z + Math.sin(a) * r;
                level.sendParticles(ParticleTypes.FLAME, x, aim.y + 0.2, z, 2, 0.1, 0.4, 0.1, 0.02);
                if (i % 4 == 0) level.sendParticles(ParticleTypes.LAVA, x, aim.y + 0.1, z, 1, 0, 0, 0, 0);
            }
            for (ServerPlayer p : Arena.fighters(this)) {
                double r = Math.hypot(p.getX() - aim.x, p.getZ() - aim.z);
                if (r < in || r > out || p.getY() > aim.y + 2.5) continue;
                hit(p, s.furnaceForgeDamage, Vec3.ZERO, 0.35);
                p.setSecondsOnFire(2);
            }
        }

        @Override
        protected void clientTick() {
            if (tickCount % 5 == 0) {
                // Sparks off his apron, and the slit of his mask smouldering.
                level().addParticle(hot() ? ParticleTypes.FLAME : ParticleTypes.SMALL_FLAME, getX() + (random.nextDouble() - 0.5) * 1.2,
                        getY() + 1.2 + random.nextDouble() * 1.6, getZ() + (random.nextDouble() - 0.5) * 1.2, 0, 0.02, 0);
            }
            if (tickCount % 9 == 0) level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 4.4, getZ(), 0, 0.04, 0);
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getAmbientSound() {
            return asleep ? null : SoundEvents.BLAZE_AMBIENT;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource src) {
            return SoundEvents.IRON_GOLEM_HURT;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getDeathSound() {
            return SoundEvents.IRON_GOLEM_DEATH;
        }

        @Override
        protected void playStepSound(BlockPos pos, BlockState state) {
            playSound(SoundEvents.IRON_GOLEM_STEP, 0.7F, 0.6F);
        }

        @Override
        public float getVoicePitch() {
            return 0.5F;
        }
    }


    // ================================================================ the Bellringer

    public static class Bellringer extends Guardian {
        private static final double TOLL_R = 5.0, LASH_LEN = 10.0, LASH_W = 1.1, DROP_R = 1.6;
        private final List<Vec3> drops = new ArrayList<>();
        private Vec3 lashEnd = Vec3.ZERO;
        private int deafTicks;
        /** Synced: how long a beat is, for the pose of the skipping rope. */
        private static final EntityDataAccessor<Integer> BEAT = SynchedEntityData.defineId(Bellringer.class, EntityDataSerializers.INT);
        private static final double ROPE_R = 9.0;
        /** The move he will start as soon as its blow would fall on the beat (0: none picked). */
        private byte next;
        private int clapperHits, ropeCd = 200, knellCd = 200, ringCd = 100, walkTicks;
        private double ropeAt;
        @Nullable
        private UUID knellOn;

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(BEAT, 26);
        }

        /** He keeps time: his beat quickens with each third (for him, instead of the shorter warnings). */
        int beat() {
            return guards() ? Math.max(12, entityData.get(BEAT)) : 26;
        }

        @Override
        protected boolean quick() {
            return false;
        }

        private double tollR() {
            return guards() ? 6.0 : TOLL_R;
        }

        /** True on the tick a beat falls. */
        private boolean onBeat(int ahead) {
            return !guards() || Math.floorMod(level().getGameTime() + ahead, beat()) == 0;
        }

        /** The clapper swings out of his bell of a head before he tolls: a hit up there stops his tongue. */
        @Override
        protected double weakMult(DamageSource src) {
            if (!open() || !fromFront(src, 110)) return 1.0;
            double h = hitHeight(src);
            if (h >= 0 && h < 0.62) return 1.0;
            weakHit(position().add(0, 2.9, 0).add(dir.scale(0.6)));
            clapperHits++;
            return NbConfig.settings.bellWeakMult;
        }

        /** Hit often enough, the clapper falls still: the toll is off, and he reels. */
        private boolean clapperStopped() {
            if (!open() || clapperHits < NbConfig.settings.bellClapperHits + (move == RING ? 2 : 0)) return false;
            open(false);
            clapperHits = 0;
            playSound(SoundEvents.ANVIL_LAND, 2.0F, 1.4F);
            playSound(SoundEvents.BELL_RESONATE, 1.5F, 1.6F);
            for (ServerPlayer p : Arena.fighters(this)) p.displayClientMessage(net.minecraft.network.chat.Component.literal("His clapper is stopped! No toll!")
                    .withStyle(net.minecraft.ChatFormatting.GOLD), true);
            deafTicks = 50;
            staggerTicks = Math.max(staggerTicks, 50);
            startMove(DEAF);
            return true;
        }

        @Override
        public void tick() {
            super.tick();
            if (!(level() instanceof ServerLevel level) || asleep || !guards()) return;
            NbConfig.Settings s = NbConfig.settings;
            int want = Math.max(12, s.bellBeat - s.bellBeatFaster * Math.min(2, stage + (tier >= 3 && stage >= 1 ? 1 : 0)));
            if (entityData.get(BEAT) != want) entityData.set(BEAT, want);
            if (ropeCd > 0) ropeCd--;
            if (knellCd > 0) knellCd--;
            if (ringCd > 0) ringCd--;
            // His beat, for everyone to hear: a deep knock on it, a small one between.
            if (move != DEAF && staggerTicks <= 0) {
                if (onBeat(0)) {
                    playSound(SoundEvents.NOTE_BLOCK_BASEDRUM.value(), 2.5F, 0.6F);
                    playSound(SoundEvents.NOTE_BLOCK_BELL.value(), 1.0F, 0.5F);
                    level.sendParticles(ParticleTypes.NOTE, getX(), getY() + 3.9, getZ(), 1, 0, 0, 0, 0);
                } else if (Math.floorMod(level.getGameTime(), beat()) == beat() / 2) playSound(SoundEvents.NOTE_BLOCK_HAT.value(), 1.5F, 0.7F);
            }
            boolean was = open(), now = !guarded && (move == TOLL && moveTick >= 6 && moveTick < hitTick(TOLL) - 1
                    || move == RING && moveTick >= 6 && moveTick < strikeAt(2) - 1);
            open(now);
            if (now && !was) {
                clapperHits = 0;
                playSound(SoundEvents.CHAIN_PLACE, 2.0F, 0.6F);
            }
            if (now && tickCount % 4 == 0) {
                Vec3 c = position().add(0, 2.7, 0).add(dir.scale(0.7));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y - 0.3, c.z, 2, 0.2, 0.1, 0.2, 0.05);
            }
            if (now) clapperStopped();
        }

        /** For the model: how far round the skipping rope is (radians, from straight ahead), and how much of it is let out; -1: put away. */
        float ropeTurn(float partial) {
            return (animProgress(partial) * length(ROPE) - 30) * Mth.PI / beat();
        }

        float ropeOut(float partial) {
            if (anim() != ROPE) return -1;
            float t = animProgress(partial) * length(ROPE), end = length(ROPE) - 10;
            return t > end ? -1 : Mth.clamp((t - 30 + beat()) / beat(), -1, 1);
        }

        /** The rope reaches far past him: he is drawn while it might be seen. */
        @Override
        public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
            return anim() == ROPE ? super.getBoundingBoxForCulling().inflate(ROPE_R, 0, ROPE_R) : super.getBoundingBoxForCulling();
        }

        /** When he strikes the fallen bell, three times, a beat and a half apart. */
        private int strikeAt(int k) {
            return 30 + k * (beat() * 3 / 2);
        }

        /** For the model: 0 to 1 through each swing at the fallen bell (struck at 1). */
        float ringSwing(float partial) {
            float at = animProgress(partial) * length(RING);
            for (int k = 0; k < 3; k++) if (at < strikeAt(k)) return Mth.clamp(1 - (strikeAt(k) - at) / 24F, 0, 1);
            return 0;
        }

        @Override
        boolean force(String m, ServerPlayer at) {
            if (asleep || move == ROAR || !(level() instanceof ServerLevel)) return false;
            if (move != 0) endMove(0);
            setTarget(at);
            next = 0;
            switch (m) {
                case "toll" -> startMove(TOLL);
                case "lash" -> startMove(LASH);
                case "drop" -> startMove(DROP);
                case "rope" -> startMove(ROPE);
                case "ring" -> ringCd = 0;
                case "share" -> {
                    knellOn = at.getUUID();
                    startMove(SHARE);
                }
                default -> {
                    return false;
                }
            }
            if (move != 0) aimAt(at);
            return true;
        }

        public Bellringer(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        protected double damageMult() {
            return move == DEAF ? NbConfig.settings.arenaLuredDamageMult : 1.0;
        }

        /** Arena (Belfry): all four corner bells wrapped. The silence makes him stagger, dropping whatever he was doing. */
        void deafen(int ticks) {
            if (asleep || move == ROAR) return;
            drops.clear();
            deafTicks = Math.max(20, ticks);
            jobDone();
            getNavigation().stop();
            startMove(DEAF);
            playSound(SoundEvents.BELL_RESONATE, 1.0F, 0.4F);
        }

        @Override
        protected void onSleep() {
            drops.clear();
            next = 0;
            ropeCd = knellCd = 200;
            ringCd = 100;
            open(false);
        }

        @Override
        protected boolean isPose(byte id) {
            return id >= TOLL && id <= HEAR || id == ROPE || id == RING || id == SHARE;
        }

        @Override
        protected int hitTick(byte m) {
            return switch (m) {
                case TOLL -> guards() ? 40 : 22;
                case ROPE -> 30;
                case SHARE -> 50;
                case LASH -> 20;
                case DROP -> 30;
                default -> 0;
            };
        }

        @Override
        protected int length(byte m) {
            return switch (m) {
                case TOLL -> guards() ? 52 : 34;
                case ROPE -> 30 + beat() * NbConfig.settings.bellRopeTurns + 10;
                case RING -> strikeAt(2) + 14;
                case SHARE -> 62;
                case LASH -> 30;
                case DROP -> 40;
                case DEAF -> deafTicks > 0 ? deafTicks : 100;
                case HEAR -> 1;
                case ROAR -> 40;
                default -> 0;
            };
        }

        @Override
        protected int animLength(byte m) {
            return m == DEAF ? NbConfig.settings.bellStaggerSeconds * 20 : length(m);
        }

        @Override
        protected void act(ServerLevel level, @Nullable LivingEntity tgt) {
            if (tgt == null) {
                getNavigation().stop();
                return;
            }
            getLookControl().setLookAt(tgt, 30F, 30F);
            double d = distanceTo(tgt);
            if (guards()) {
                paced(level, tgt, d);
                return;
            }
            if (--cooldown <= 0) {
                int r = random.nextInt(6);
                if (d < 4.5) startMove(r < 4 ? TOLL : LASH);
                else if (d < LASH_LEN) startMove(r < 3 ? LASH : DROP);
                else startMove(DROP);
                if (move != 0) {
                    getNavigation().stop();
                    aimAt(tgt);
                    return;
                }
                cooldown = 10;
            }
            getNavigation().moveTo(tgt, 1.0);
        }

        /** 0.188.0: he picks a blow, then holds it until it would land on the beat. */
        private void paced(ServerLevel level, LivingEntity tgt, double d) {
            Vec3 bell = Belfry.fallenBell(this);
            if (bell != null && !guarded && ringCd <= 0) {
                // The last third: to the fallen bell, and he rings it.
                next = 0;
                Vec3 off = new Vec3(getX() - bell.x, 0, getZ() - bell.z);
                if (off.length() > 6.3 && ++walkTicks < 160) {
                    getNavigation().moveTo(bell.x + off.normalize().x * 5.4, bell.y, bell.z + off.normalize().z * 5.4, 1.35);
                    return;
                }
                if (!onBeat(30)) {
                    getNavigation().stop();
                    return;
                }
                walkTicks = 0;
                ringCd = NbConfig.settings.bellRingSeconds * 20 + length(RING);
                getNavigation().stop();
                face(off.scale(-1));
                startMove(RING);
                return;
            }
            if (next == 0 && --cooldown <= 0) {
                int r = random.nextInt(6);
                List<ServerPlayer> fs = Arena.fighters(this);
                if (fs.size() >= 2 && stage >= 1 && knellCd <= 0 && r < 2) {
                    knellCd = NbConfig.settings.bellKnellSeconds * 20;
                    knellOn = fs.get(random.nextInt(fs.size())).getUUID();
                    next = SHARE;
                } else if (ropeCd <= 0 && d < ROPE_R && r < 3) {
                    ropeCd = 260;
                    next = ROPE;
                } else if (d < 5) next = r < 4 ? TOLL : LASH;
                else if (d < LASH_LEN) next = r < 3 ? LASH : r < 4 ? TOLL : DROP;
                else next = DROP;
            }
            if (next != 0 && onBeat(hitTick(next))) {
                getNavigation().stop();
                startMove(next);
                next = 0;
                aimAt(tgt);
                return;
            }
            if (guarded && d < 9) getNavigation().stop();
            else getNavigation().moveTo(tgt, 1.0);
        }

        private void aimAt(LivingEntity tgt) {
            face(tgt.position().subtract(position()));
            aim = position();
            drops.clear();
            if (move == LASH) lashEnd = Arena.keepOnDeck(this, position().add(dir.scale(LASH_LEN)));
            else if (move == DROP) {
                drops.add(Arena.keepOnDeck(this, tgt.position()));
                if (phaseTwo) {
                    List<ServerPlayer> others = new ArrayList<>(Arena.fighters(this));
                    others.remove(tgt);
                    for (int i = 0; i < 2; i++) {
                        if (!others.isEmpty()) drops.add(Arena.keepOnDeck(this, others.remove(random.nextInt(others.size())).position()));
                        else {
                            double a = Math.toRadians(random.nextInt(360));
                            drops.add(Arena.keepOnDeck(this, tgt.position().add(Math.cos(a) * 3.5, 0, Math.sin(a) * 3.5)));
                        }
                    }
                }
            }
        }

        @Override
        protected void tickMove(ServerLevel level, @Nullable LivingEntity tgt) {
            int t = ++moveTick;
            setYHeadRot(getYRot());
            setYBodyRot(getYRot());
            NbConfig.Settings s = NbConfig.settings;
            switch (move) {
                case TOLL -> {
                    int at = hitTick(TOLL);
                    double r = tollR();
                    if (t < at && t % 3 == 1 && marks()) ring(level, position(), r, t > at - 10);
                    // The dust jumps on the boards all round him.
                    if (t < at && t % 2 == 0) level.sendParticles(ParticleTypes.WHITE_ASH, getX(), getY() + 0.1, getZ(), 8, r * 0.45, 0.05, r * 0.45, 0);
                    if (t == 6) playSound(SoundEvents.BELL_RESONATE, 1.5F, 0.5F);
                    if (t == at) {
                        playSound(SoundEvents.BELL_BLOCK, 3.0F, 0.4F);
                        playSound(SoundEvents.ANVIL_LAND, 1.0F, 0.4F);
                        level.sendParticles(ParticleTypes.SONIC_BOOM, getX(), getY() + 1.0, getZ(), 1, 0, 0, 0, 0);
                        for (ServerPlayer p : Arena.fighters(this)) {
                            Vec3 off = new Vec3(p.getX() - getX(), 0, p.getZ() - getZ());
                            if (off.length() > r || p.getY() > getY() + 3) continue;
                            Vec3 out = off.lengthSqr() < 0.01 ? dir : off.normalize();
                            hit(p, s.bellTollDamage, out.scale(0.8), 0.3);
                        }
                    }
                }
                case ROPE -> skip(level, t, s);
                case SHARE -> {
                    if (!share(level, t, knellOn, s.bellKnellDamage, 3.0, "The bell tolls for you! Friends!", "It tolls for %s! Stand close!")) {
                        endMove(20);
                        return;
                    }
                    if (t == 50) {
                        playSound(SoundEvents.BELL_BLOCK, 4.0F, 0.3F);
                        level.sendParticles(ParticleTypes.SONIC_BOOM, aim.x, aim.y + 1.5, aim.z, 1, 0, 0, 0, 0);
                    }
                }
                case RING -> {
                    Vec3 bell = Belfry.fallenBell(this);
                    if (bell == null) {
                        endMove(20);
                        return;
                    }
                    if (t == 1) {
                        playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 0.7F);
                        for (ServerPlayer p : Arena.fighters(this)) p.displayClientMessage(net.minecraft.network.chat.Component.literal("He rings the great bell! Jump the waves!")
                                .withStyle(net.minecraft.ChatFormatting.RED), true);
                    }
                    if (t < strikeAt(0) && t % 3 == 1) ring(level, bell, 5.0, t > strikeAt(0) - 10);
                    for (int k = 0; k < 3; k++) if (t == strikeAt(k)) Belfry.struck(this);
                }
                case LASH -> {
                    if (t < 20 && t % 3 == 1 && marks()) lane(level, aim, lashEnd, LASH_W, t > 12);
                    else if (t < 20 && t % 3 == 1) lane(level, aim, lashEnd, 0.15, ROPE_DUST);
                    if (t == 4) playSound(SoundEvents.LEASH_KNOT_PLACE, 2.0F, 0.5F);
                    if (t == 20) {
                        playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 2.0F, 0.4F);
                        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.5F, 0.6F);
                        Vec3 run = new Vec3(lashEnd.x - aim.x, 0, lashEnd.z - aim.z);
                        double len = run.length();
                        if (len > 0.5) {
                            Vec3 u = run.normalize(), side = new Vec3(-u.z, 0, u.x);
                            for (double k = 1; k <= len; k += 0.8) {
                                Vec3 pt = aim.add(u.scale(k));
                                level.sendParticles(ParticleTypes.CRIT, pt.x, aim.y + 1.2, pt.z, 1, 0.05, 0.05, 0.05, 0);
                            }
                            for (ServerPlayer p : Arena.fighters(this)) {
                                Vec3 rel = new Vec3(p.getX() - aim.x, 0, p.getZ() - aim.z);
                                double along = rel.dot(u), across = Math.abs(rel.dot(side));
                                if (along < 0 || along > len + 0.5 || across > LASH_W + 0.3) continue;
                                // Caught by the rope: hauled in towards him.
                                hit(p, s.bellLashDamage, u.scale(-Math.min(1.4, 0.15 * along)), 0.25);
                            }
                        }
                    }
                }
                case DROP -> {
                    if (t < 30 && t % 3 == 1) for (Vec3 g : drops) {
                        if (marks()) ring(level, g, DROP_R, t > 20);
                        else level.sendParticles(ParticleTypes.WHITE_ASH, g.x, g.y + 1.5, g.z, 14, 0.5, 1.2, 0.5, 0);
                    }
                    if (t == 4) playSound(SoundEvents.BELL_RESONATE, 1.2F, 0.9F);
                    if (t >= 18 && t < 30) for (Vec3 g : drops) {
                        double h = (30 - t) * 0.9 + 0.5;
                        level.sendParticles(ParticleTypes.END_ROD, g.x, g.y + h, g.z, 2, 0.15, 0.1, 0.15, 0);
                    }
                    if (t == 30) {
                        for (Vec3 g : drops) {
                            level.playSound(null, BlockPos.containing(g), SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2.0F, 0.9F);
                            level.playSound(null, BlockPos.containing(g), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.2F, 0.8F);
                            level.sendParticles(ParticleTypes.CRIT, g.x, g.y + 0.3, g.z, 12, 0.6, 0.2, 0.6, 0.1);
                            for (ServerPlayer p : Arena.fighters(this)) {
                                if (Math.hypot(p.getX() - g.x, p.getZ() - g.z) > DROP_R || p.getY() > g.y + 2.5) continue;
                                hit(p, s.bellDropDamage, Vec3.ZERO, 0.1);
                            }
                            Belfry.fallen(this, g);
                        }
                        drops.clear();
                    }
                }
                case DEAF -> {
                    if (t % 6 == 0) level.sendParticles(ParticleTypes.NOTE, getX(), getY() + 3.4, getZ(), 2, 0.4, 0.2, 0.4, 0.5);
                    if (t >= length(DEAF)) {
                        deafTicks = 0;
                        endMove(20);
                        level.broadcastEntityEvent(this, HEAR);   // the client lets go of the pose
                        return;
                    }
                }
                default -> {}
            }
            if (move == ROPE && t >= length(ROPE)) ropeCd = Math.max(ropeCd, 260);
            if (move != DEAF && t >= length(move)) endMove(move == DROP ? 30 : 30 + random.nextInt(20));
        }

        /**
         * The skipping rope: his bell rope, both ends of it, swept round and round over the floor. It passes under everyone
         * once a beat, five beats long: jump it on the beat, or stand well back.
         */
        private void skip(ServerLevel level, int t, NbConfig.Settings s) {
            if (t == 1) {
                aim = position();
                ServerPlayer on = getTarget() instanceof ServerPlayer p ? p : null;
                ropeAt = on == null ? Math.atan2(dir.z, dir.x) : Math.atan2(on.getZ() - aim.z, on.getX() - aim.x);
                playSound(SoundEvents.LEASH_KNOT_PLACE, 2.5F, 0.4F);
                for (ServerPlayer p : Arena.fighters(this)) p.displayClientMessage(net.minecraft.network.chat.Component.literal("Jump his rope on the beat!")
                        .withStyle(net.minecraft.ChatFormatting.RED), true);
            }
            int start = 30, end = start + beat() * s.bellRopeTurns;
            if (t < start && t % 3 == 1) {
                if (marks()) ring(level, aim, ROPE_R, t > start - 10);
                level.sendParticles(ParticleTypes.WHITE_ASH, aim.x, aim.y + 0.2, aim.z, 12, ROPE_R * 0.4, 0.1, ROPE_R * 0.4, 0);
            }
            if (t < start - beat() || t > end) return;
            // Half a turn each beat, so one arm or the other passes on every beat. It is over the mark at start, start + beat, ...
            double turn = Math.PI / beat(), a = ropeAt + (t - start) * turn, slow = Math.min(1, (t - start + beat()) / (double) beat());
            double reach = ROPE_R * slow;
            if (t % 2 == 0) for (int arm = 0; arm < 2; arm++) for (double r = 1.5; r <= reach; r += 1.5) {
                double x = aim.x + Math.cos(a + arm * Math.PI) * r, z = aim.z + Math.sin(a + arm * Math.PI) * r;
                level.sendParticles(ParticleTypes.CRIT, x, aim.y + 0.2, z, 0, 0, 0, 0, 0);
            }
            if (t < start) return;
            if ((t - start) % beat() == 0) {
                struck.clear();
                playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.5F, 0.5F);
                playSound(SoundEvents.BELL_BLOCK, 1.5F, 0.8F);
            }
            for (ServerPlayer p : Arena.fighters(this)) {
                double dx = p.getX() - aim.x, dz = p.getZ() - aim.z, r = Math.hypot(dx, dz);
                if (r > ROPE_R + 0.2 || p.getY() > aim.y + 0.35) continue;
                // How far round from the rope they stand (either arm of it), as a distance along the floor.
                double off = Math.IEEEremainder(Math.atan2(dz, dx) - a, Math.PI);
                if (Math.abs(off) > turn * 0.5 + 0.15 / Math.max(1, r)) continue;
                hit(p, s.bellRopeDamage, new Vec3(-dz / Math.max(0.5, r), 0, dx / Math.max(0.5, r)).scale(0.45), 0.3);
            }
        }

        @Override
        protected void clientTick() {
            if (tickCount % 10 == 0) {
                // A faint hum of notes about his head.
                level().addParticle(ParticleTypes.NOTE, getX() + (random.nextDouble() - 0.5) * 0.8, getY() + 3.6, getZ() + (random.nextDouble() - 0.5) * 0.8,
                        random.nextDouble(), 0, 0);
            }
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getAmbientSound() {
            return asleep ? null : SoundEvents.BELL_RESONATE;
        }

        @Override
        protected float getSoundVolume() {
            return 0.6F;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource src) {
            return SoundEvents.BELL_BLOCK;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getDeathSound() {
            return SoundEvents.WITHER_SKELETON_DEATH;
        }

        @Override
        protected void playStepSound(BlockPos pos, BlockState state) {
            playSound(SoundEvents.WOOD_STEP, 0.5F, 0.6F);
        }

        @Override
        public float getVoicePitch() {
            return 0.5F;
        }
    }

    // ================================================================ the Grave Warden

    public static class GraveWarden extends Guardian {
        private static final double HOOK_R = 4.8, BASH_LEN = 6.0, BASH_W = 1.4, STONE_LEN = 13.0;
        private final List<Vec3> lanes = new ArrayList<>();
        private int cageTicks;
        private Vec3 cageAt = Vec3.ZERO;
        /** 0.188.0: whom he charges, how far he has run, how long the crash leaves him dazed. */
        @Nullable
        private UUID rushOn, shareOn;
        private int rushCd = 140, shareCd = 240, dazeTicks;
        private Vec3 rushEnd = Vec3.ZERO;

        /** The lock at the back of his helm: only while he is dazed or caged, and only from behind. */
        @Override
        protected double weakMult(DamageSource src) {
            if (!open() || fromFront(src, 100)) return 1.0;
            weakHit(position().add(0, 3.3, 0).subtract(Vec3.directionFromRotation(0, yBodyRot).scale(0.8)));
            return NbConfig.settings.wardenWeakMult;
        }

        @Override
        public void tick() {
            super.tick();
            if (!(level() instanceof ServerLevel level) || asleep) return;
            if (rushCd > 0) rushCd--;
            if (shareCd > 0) shareCd--;
            boolean now = guards() && !guarded && (move == DAZED || move == CAGED);
            if (now && !open()) playSound(SoundEvents.IRON_TRAPDOOR_OPEN, 2.0F, 1.5F);
            open(now);
            if (now && tickCount % 5 == 0) {
                Vec3 c = position().add(0, 3.3, 0).subtract(Vec3.directionFromRotation(0, yBodyRot).scale(1.0));
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 2, 0.15, 0.15, 0.15, 0.05);
            }
        }

        /** He has run into something: bent double, his back to whoever baited him. */
        private void daze(ServerLevel level, int ticks, String say) {
            dazeTicks = ticks;
            startMove(DAZED);
            for (ServerPlayer p : Arena.fighters(this)) p.displayClientMessage(net.minecraft.network.chat.Component.literal(say).withStyle(net.minecraft.ChatFormatting.GOLD), true);
        }

        @Override
        boolean force(String m, ServerPlayer at) {
            if (asleep || move == ROAR || move == CAGED || !(level() instanceof ServerLevel level)) return false;
            if (move != 0) endMove(0);
            setTarget(at);
            switch (m) {
                case "hook" -> startMove(HOOK);
                case "bash" -> startMove(BASH);
                case "stones" -> startMove(STONES);
                case "rush" -> {
                    rushOn = at.getUUID();
                    startMove(RUSH);
                }
                case "share" -> {
                    shareOn = at.getUUID();
                    startMove(SHARE);
                }
                case "daze" -> daze(level, (int) (NbConfig.settings.wardenDazeSeconds * 20), "He is dazed! Get behind him!");
                default -> {
                    return false;
                }
            }
            aimAt(at);
            return true;
        }

        public GraveWarden(EntityType<? extends Monster> type, Level level) {
            super(type, level);
        }

        @Override
        protected double damageMult() {
            return move == CAGED ? NbConfig.settings.arenaLuredDamageMult : 1.0;
        }

        /** Arena (GravePit): the cage has dropped on him. He is held in it, dropping whatever he was doing. */
        void caged(int ticks, Vec3 at) {
            if (asleep) return;
            lanes.clear();
            cageTicks = Math.max(20, ticks);
            jobDone();
            cageAt = at;
            getNavigation().stop();
            startMove(CAGED);
            teleportTo(at.x, at.y, at.z);
            playSound(SoundEvents.IRON_GOLEM_DAMAGE, 2.0F, 0.5F);
        }

        @Override
        protected void onSleep() {
            lanes.clear();
            rushCd = 140;
            shareCd = 240;
            open(false);
        }

        @Override
        protected boolean isPose(byte id) {
            return id >= HOOK && id <= FREED || id == RUSH || id == DAZED || id == SHARE;
        }

        @Override
        protected int hitTick(byte m) {
            return switch (m) {
                case HOOK -> 18;
                case BASH -> 22;
                case STONES -> 26;
                case RUSH -> 34;
                case SHARE -> 50;
                default -> 0;
            };
        }

        @Override
        protected int length(byte m) {
            return switch (m) {
                case HOOK -> 30;
                case BASH -> 36;
                case STONES -> 26 + (int) STONE_LEN + 8;
                case RUSH -> 34 + 40;
                case SHARE -> 62;
                case DAZED -> dazeTicks > 0 ? dazeTicks : 70;
                case CAGED -> cageTicks > 0 ? cageTicks : 100;
                case FREED -> 1;
                case ROAR -> 40;
                default -> 0;
            };
        }

        @Override
        protected int animLength(byte m) {
            return m == CAGED ? NbConfig.settings.wardenCageSeconds * 20 : length(m);
        }

        @Override
        protected void act(ServerLevel level, @Nullable LivingEntity tgt) {
            if (tgt == null) {
                getNavigation().stop();
                return;
            }
            getLookControl().setLookAt(tgt, 30F, 30F);
            double d = distanceTo(tgt);
            if (--cooldown <= 0) {
                if (guards() && rushCd <= 0 && d > 5 && random.nextInt(3) > 0) {
                    rushCd = NbConfig.settings.wardenRushSeconds * 20;
                    rushOn = tgt.getUUID();
                    getNavigation().stop();
                    startMove(RUSH);
                    aimAt(tgt);
                    return;
                }
                List<ServerPlayer> fs = Arena.fighters(this);
                if (guards() && stage >= 1 && fs.size() >= 2 && shareCd <= 0) {
                    shareCd = NbConfig.settings.wardenShareSeconds * 20;
                    shareOn = fs.get(random.nextInt(fs.size())).getUUID();
                    getNavigation().stop();
                    startMove(SHARE);
                    return;
                }
                int r = random.nextInt(6);
                if (d < 4.5) startMove(r < 4 ? HOOK : BASH);
                else if (d < 9) startMove(r < 3 ? BASH : STONES);
                else startMove(STONES);
                if (move != 0) {
                    getNavigation().stop();
                    aimAt(tgt);
                    return;
                }
                cooldown = 10;
            }
            getNavigation().moveTo(tgt, 1.0);
        }

        private void aimAt(LivingEntity tgt) {
            face(tgt.position().subtract(position()));
            aim = position();
            lanes.clear();
            if (move == RUSH) rushEnd = Arena.keepOnDeck(this, position().add(dir.scale(NbConfig.settings.wardenRushLength)));
            if (move == BASH) lanes.add(Arena.keepOnDeck(this, position().add(dir.scale(BASH_LEN))));
            else if (move == STONES) {
                double[] turns = phaseTwo ? new double[]{-20, 20} : new double[]{0};
                for (double a : turns) {
                    double r = Math.toRadians(a);
                    Vec3 d = new Vec3(dir.x * Math.cos(r) - dir.z * Math.sin(r), 0, dir.x * Math.sin(r) + dir.z * Math.cos(r));
                    lanes.add(Arena.keepOnDeck(this, position().add(d.scale(STONE_LEN))));
                }
            }
        }

        @Override
        protected void tickMove(ServerLevel level, @Nullable LivingEntity tgt) {
            int t = ++moveTick;
            setYHeadRot(getYRot());
            setYBodyRot(getYRot());
            NbConfig.Settings s = NbConfig.settings;
            switch (move) {
                case HOOK -> {
                    if (t < 18 && t % 3 == 1 && marks()) arc(level, HOOK_R, 85);
                    if (t < 18 && t % 2 == 0) level.sendParticles(ParticleTypes.ELECTRIC_SPARK, getX() - dir.z * 2.2, getY() + 1.6, getZ() + dir.x * 2.2, 2, 0.3, 0.3, 0.3, 0.05);
                    if (t == 8) playSound(SoundEvents.CHAIN_PLACE, 1.5F, 0.5F);
                    if (t == 18) {
                        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.5F);
                        arcHit(HOOK_R, 85, s.wardenHookDamage);
                    }
                }
                case BASH -> {
                    Vec3 end = lanes.isEmpty() ? position() : lanes.get(0);
                    if (t < 22 && t % 3 == 1 && marks()) lane(level, aim, end, BASH_W, t > 12);
                    if (t < 22) crumble(level, aim, end, 2);
                    if (t == 6) playSound(SoundEvents.SHIELD_BLOCK, 2.0F, 0.5F);
                    if (t >= 22 && t < 28) {
                        // The charge: a few heavy steps along the lane behind the tombstone, shoving whoever is in front.
                        Vec3 step = new Vec3(end.x - getX(), 0, end.z - getZ());
                        if (step.length() > 0.4) move(net.minecraft.world.entity.MoverType.SELF, step.normalize().scale(Math.min(1.0, step.length())));
                        if (t == 22) playSound(SoundEvents.RAVAGER_STEP, 2.0F, 0.6F);
                        for (ServerPlayer p : Arena.fighters(this)) {
                            Vec3 rel = new Vec3(p.getX() - getX(), 0, p.getZ() - getZ());
                            if (rel.length() > 2.2 || rel.dot(dir) < -0.3) continue;
                            hit(p, s.wardenBashDamage, dir.scale(1.0), 0.35);
                        }
                    }
                }
                case STONES -> {
                    if (t < 26 && t % 3 == 1 && marks()) for (Vec3 e : lanes) lane(level, aim, e, 0.8, t > 16);
                    if (t < 26) for (Vec3 e : lanes) crumble(level, aim, e, 2);
                    if (t == 10) playSound(SoundEvents.RAVAGER_STEP, 2.5F, 0.4F);
                    if (t >= 26) {
                        int k = t - 25;
                        if (k == 1) playSound(SoundEvents.ROOTED_DIRT_BREAK, 2.5F, 0.5F);
                        for (Vec3 e : lanes) {
                            Vec3 run = new Vec3(e.x - aim.x, 0, e.z - aim.z);
                            double len = run.length();
                            if (k > len || len < 0.5) continue;
                            Vec3 pt = aim.add(run.normalize().scale(k));
                            if (GravePit.raise(this, pt) && k % 3 == 0) {
                                level.playSound(null, BlockPos.containing(pt), SoundEvents.STONE_PLACE, SoundSource.HOSTILE, 1.5F, 0.5F);
                            }
                            for (ServerPlayer p : Arena.fighters(this)) {
                                if (Math.hypot(p.getX() - pt.x, p.getZ() - pt.z) > 1.0 || p.getY() > aim.y + 2) continue;
                                hit(p, s.wardenStoneDamage, run.normalize().scale(0.3), 0.55);
                            }
                        }
                    }
                }
                case RUSH -> {
                    ServerPlayer on = rushOn == null ? null : level.getServer().getPlayerList().getPlayer(rushOn);
                    if (t == 1) {
                        playSound(SoundEvents.RAVAGER_ROAR, 2.0F, 0.6F);
                        if (on != null) on.displayClientMessage(net.minecraft.network.chat.Component.literal("He is coming for you! Bait him!").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE), true);
                    }
                    if (t < 34) {
                        // He turns with whoever he has picked until the last moment, scraping the earth.
                        if (t < 24 && on != null && Arena.fighters(this).contains(on)) {
                            face(on.position().subtract(position()));
                            rushEnd = Arena.keepOnDeck(this, position().add(dir.scale(s.wardenRushLength)));
                        }
                        if (on != null && t % 3 == 0) eye(level, on);
                        if (t % 3 == 1 && marks()) lane(level, position(), rushEnd, 1.3, t > 24);
                        crumble(level, position(), position().add(dir.scale(4)), 3);
                        if (t % 8 == 0) playSound(SoundEvents.RAVAGER_STEP, 2.0F, 0.5F);
                        break;
                    }
                    if (t == 34) {
                        aim = position();
                        playSound(SoundEvents.RAVAGER_ATTACK, 2.5F, 0.5F);
                    }
                    if (GravePit.crash(this, dir)) {
                        daze(level, (int) (s.wardenDazeSeconds * 20), "He is dazed! Get behind him!");
                        return;
                    }
                    Vec3 was = position();
                    move(net.minecraft.world.entity.MoverType.SELF, new Vec3(dir.x * 0.75, -0.2, dir.z * 0.75));
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.ROOTED_DIRT.defaultBlockState()), getX(), getY() + 0.1, getZ(), 6, 0.6, 0.1, 0.6, 0.1);
                    if (t % 3 == 0) playSound(SoundEvents.RAVAGER_STEP, 2.0F, 0.7F);
                    for (ServerPlayer p : Arena.fighters(this)) {
                        Vec3 rel = new Vec3(p.getX() - getX(), 0, p.getZ() - getZ());
                        if (rel.length() > 1.9 || p.getY() > getY() + 3 || rel.dot(dir) < -0.5) continue;
                        Vec3 side = new Vec3(-dir.z, 0, dir.x);
                        hit(p, s.wardenRushDamage, side.scale(rel.dot(side) >= 0 ? 0.9 : -0.9), 0.4);
                    }
                    // Over the dark ring he stumbles: the bait is taken.
                    if (GravePit.trips(this)) {
                        daze(level, 45, "He stumbled in the ring! The lever!");
                        return;
                    }
                    double gone = Math.hypot(getX() - was.x, getZ() - was.z);
                    if (gone < 0.2) {
                        daze(level, (int) (s.wardenDazeSeconds * 20), "He is dazed! Get behind him!");
                        return;
                    }
                    if (Math.hypot(getX() - aim.x, getZ() - aim.z) >= Math.hypot(rushEnd.x - aim.x, rushEnd.z - aim.z) - 0.4) {
                        endMove(30);
                        level.broadcastEntityEvent(this, FREED);
                        return;
                    }
                }
                case DAZED -> {
                    if (t % 6 == 0) level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 3.9, getZ(), 5, 0.4, 0.1, 0.4, 0.1);
                    if (t >= length(DAZED)) {
                        dazeTicks = 0;
                        endMove(20);
                        level.broadcastEntityEvent(this, FREED);
                        return;
                    }
                }
                case SHARE -> {
                    if (!share(level, t, shareOn, s.wardenShareDamage, 3.0, "The dead reach for you! Friends!", "The dead want %s! Stand close!")) {
                        endMove(20);
                        return;
                    }
                    if (t % 5 == 0) level.sendParticles(ParticleTypes.SOUL, aim.x, aim.y + 0.2, aim.z, 6, 1.4, 0.1, 1.4, 0.02);
                }
                case CAGED -> {
                    if (position().distanceToSqr(cageAt) > 0.04) teleportTo(cageAt.x, cageAt.y, cageAt.z);
                    if (t % 12 == 0) {
                        playSound(SoundEvents.IRON_GOLEM_DAMAGE, 1.0F, 0.5F);
                        level.sendParticles(ParticleTypes.CRIT, getX(), getY() + 2.0, getZ(), 6, 0.8, 0.6, 0.8, 0.1);
                    }
                    if (t >= length(CAGED)) {
                        cageTicks = 0;
                        endMove(20);
                        level.broadcastEntityEvent(this, FREED);   // the client lets go of the pose
                        return;
                    }
                }
                default -> {}
            }
            if (move != CAGED && move != DAZED && t >= length(move)) endMove(move == STONES ? 30 : 30 + random.nextInt(20));
        }

        /** The keyman has let him out, or the cage is up again. */
        void uncage() {
            if (move == CAGED) moveTick = Math.max(moveTick, length(CAGED) - 1);
        }

        /** The earth itself, loosening along the way a blow will go. */
        private void crumble(ServerLevel level, Vec3 from, Vec3 to, int n) {
            for (int i = 0; i < n; i++) {
                Vec3 p = from.lerp(to, random.nextDouble());
                level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState()), p.x, from.y + 0.1, p.z, 2, 0.3, 0.02, 0.3, 0.05);
            }
        }

        @Override
        protected void clientTick() {
            if (tickCount % 8 == 0) {
                // Cold breath from inside the cage of his helm.
                double yr = Math.toRadians(yBodyRot);
                level().addParticle(ParticleTypes.SOUL, getX() - Math.sin(yr) * 0.4, getY() + 3.2, getZ() + Math.cos(yr) * 0.4, 0, 0.01, 0);
            }
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getAmbientSound() {
            return asleep ? null : SoundEvents.SKELETON_HORSE_AMBIENT;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getHurtSound(DamageSource src) {
            return SoundEvents.IRON_GOLEM_HURT;
        }

        @Override
        protected net.minecraft.sounds.SoundEvent getDeathSound() {
            return SoundEvents.SKELETON_HORSE_DEATH;
        }

        @Override
        protected void playStepSound(BlockPos pos, BlockState state) {
            playSound(SoundEvents.NETHERITE_BLOCK_STEP, 0.8F, 0.5F);
        }

        @Override
        public float getVoicePitch() {
            return 0.45F;
        }
    }
}
