package dev.nightblock;

import dev.nightblock.NbConfig.MobEntry;
import dev.nightblock.NbConfig.Settings;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Pallbearer (0.143.0): a big, slow flyer that brings two or three of the night's own monsters and lets them down on
 * a roof or a platform. It only comes when a player stays on something they built that nothing can walk to (perch), it
 * lands them under the open sky and never within carrierClear blocks of a player, and it can be shot down on the way:
 * then what it carried falls with it.
 *
 * It takes one place in the night's count and its passengers take theirs, so a night is no longer for it. It carries one
 * load and leaves.
 */
public final class Carrier {
    private Carrier() {}

    static final String NAME = "Pallbearer";
    /** Until when a monster that fell off a Pallbearer counts as dropped (Game.tend), and whose doing it was. */
    private static final String FELL = "NbFell", FELL_BY = "NbFellBy";

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 60.0).add(Attributes.ATTACK_DAMAGE, 0.0)
                .add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FLYING_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 64.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85);
    }

    /** Not in mobs.json: the night does not draw it by chance, it comes for a reason. */
    static MobEntry entry() {
        MobEntry m = new MobEntry();
        m.entity = "nightblock:pallbearer";
        m.name = NAME;
        m.weight = 0;
        m.minRound = NbConfig.settings.carrierFromNight;
        m.healthMult = Math.max(0.05, NbConfig.settings.carrierHealth / 60.0);
        m.damageMult = 1;
        m.speedMult = 1;
        m.emeralds = Math.max(0, NbConfig.settings.carrierEmeralds);
        m.special = false;
        m.boss = false;
        return m;
    }

    // ------------------------------------------------------------------ who is out of reach

    private static final int MOST = 500, CLIFF = 7, STEP = 3, ROOM = 12;

    /** What a player stands on: its top blocks (the air above them), when it is a perch; else null. */
    record Perch(List<BlockPos> top) {}

    static String why = "";

    /**
     * The structure under (or over) a player, by its top surface alone: everything joined to it in steps of up to three
     * blocks. It is a perch when it is not big, mostly built by the players, and all round it is the void, or ground far
     * below the player. On the lower floors of a house on the ground nobody is on a perch, however tall it is.
     */
    @Nullable
    static Perch perch(ServerLevel level, GameState gs, ServerPlayer p) {
        BlockPos start = top(level, p.getBlockX(), p.getBlockZ());
        if (start == null) {
            why = "no ground";
            return null;
        }
        Map<Long, BlockPos> seen = new HashMap<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        seen.put(key(start), start);
        open.add(start);
        int edge = 0, cliff = 0, built = 0;
        while (!open.isEmpty()) {
            BlockPos at = open.poll();
            if (gs.placedBlocks.contains(at.below().asLong())) built++;
            for (Direction d : Direction.Plane.HORIZONTAL) {
                int x = at.getX() + d.getStepX(), z = at.getZ() + d.getStepZ();
                if (seen.containsKey(BlockPos.asLong(x, 0, z))) continue;
                BlockPos n = top(level, x, z);
                int step = n == null ? 0 : Math.abs(n.getY() - at.getY());
                // Their own walls and roofs belong to it even where they rise higher over the floor than that.
                if (n != null && (step <= STEP || step <= ROOM && gs.placedBlocks.contains(n.below().asLong()) && gs.placedBlocks.contains(at.below().asLong()))) {
                    seen.put(key(n), n);
                    open.add(n);
                    if (seen.size() > MOST) {
                        why = "joined to the ground, or big";
                        return null;
                    }
                    continue;
                }
                edge++;
                if (n == null || p.getBlockY() - n.getY() >= CLIFF) cliff++;
            }
        }
        why = seen.size() + " blocks, " + built + " built, edge " + edge + ", drops " + cliff;
        if (built * 2 < seen.size() || cliff * 10 < edge * 7) return null;
        return new Perch(new ArrayList<>(seen.values()));
    }

    private static long key(BlockPos p) {
        return BlockPos.asLong(p.getX(), 0, p.getZ());
    }

    /** The first air over the highest block of that column; null for the bare void, or where nothing is loaded. */
    @Nullable
    private static BlockPos top(ServerLevel level, int x, int z) {
        if (!level.hasChunk(x >> 4, z >> 4)) return null;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return y <= level.getMinBuildHeight() ? null : new BlockPos(x, y, z);
    }

    /** Fit to be let down on: the open sky over it, a whole block under it, no lamp near and no player close. */
    private static boolean fits(ServerLevel level, GameState gs, BlockPos p, List<ServerPlayer> players) {
        BlockPos t = top(level, p.getX(), p.getZ());
        if (t == null || t.getY() != p.getY()) return false;
        BlockState st = level.getBlockState(p.below());
        if (st.getBlock() instanceof Gear.Pad || !st.isFaceSturdy(level, p.below(), Direction.UP) || !level.getFluidState(p.below()).isEmpty()) return false;
        if (p.getX() == gs.origin.getX() && p.getZ() == gs.origin.getZ() || HallowLamp.covers(gs, p)) return false;
        double clear = Math.max(1, NbConfig.settings.carrierClear);
        for (ServerPlayer o : players) if (o.distanceToSqr(p.getX() + 0.5, p.getY(), p.getZ() + 0.5) < clear * clear) return false;
        return true;
    }

    /** Where on the perch to land: one of the spots farthest from everybody. */
    @Nullable
    private static BlockPos landing(ServerLevel level, GameState gs, Perch perch, List<ServerPlayer> players) {
        List<BlockPos> good = new ArrayList<>();
        for (BlockPos p : perch.top) if (fits(level, gs, p, players)) good.add(p);
        if (good.isEmpty()) return null;
        good.sort(java.util.Comparator.comparingDouble((BlockPos p) -> {
            double d = Double.MAX_VALUE;
            for (ServerPlayer o : players) d = Math.min(d, o.distanceToSqr(p.getX() + 0.5, p.getY(), p.getZ() + 0.5));
            return -d;
        }));
        return good.get(Game.RNG.nextInt(Math.max(1, good.size() / 3)));
    }

    // ------------------------------------------------------------------ when one is sent

    /** How many seconds of this night each player has spent on a perch. */
    private static final Map<UUID, Integer> STAYED = new HashMap<>();
    private static long nextAt;
    private static int night = -1;

    static void reset() {
        STAYED.clear();
        nextAt = 0;
        night = -1;
    }

    /** Once a second during a night. */
    static void watch(ServerLevel level, GameState gs, List<ServerPlayer> targets) {
        Settings s = NbConfig.settings;
        if (night != gs.round) {
            reset();
            night = gs.round;
        }
        if (s.carrierMax <= 0 || gs.round + 1 < s.carrierFromNight) return;
        for (ServerPlayer p : targets) {
            int n = STAYED.getOrDefault(p.getUUID(), 0);
            // Coming down for a moment does not start it over; staying down does.
            STAYED.put(p.getUUID(), perch(level, gs, p) != null ? Math.min(n + 1, 2 * s.carrierPerchSeconds) : Math.max(0, n - 2));
        }
    }

    /** In place of the night's next monster: a Pallbearer, if somebody has been out of reach for a while. True when it came. */
    static boolean send(ServerLevel level, GameState gs, List<ServerPlayer> targets) {
        Settings s = NbConfig.settings;
        long now = level.getGameTime();
        if (s.carrierMax <= 0 || gs.round + 1 < s.carrierFromNight || gs.toSpawn < 3 || now < nextAt) return false;
        int about = 0;
        for (Mob m : Game.waveMobs(level)) if (m instanceof Bearer) about++;
        if (about >= (gs.round + 1 < s.carrierFromNight + 6 ? Math.min(1, s.carrierMax) : s.carrierMax)) return false;
        List<ServerPlayer> up = new ArrayList<>();
        for (ServerPlayer p : targets) if (STAYED.getOrDefault(p.getUUID(), 0) >= s.carrierPerchSeconds) up.add(p);
        if (up.isEmpty()) return false;
        nextAt = now + 100;     // could not come: look again shortly
        Bearer b = summon(level, gs, targets, up.get(Game.RNG.nextInt(up.size())), entry());
        if (b == null) return false;
        gs.toSpawn = Math.max(1, gs.toSpawn - b.getPassengers().size());     // the caller takes one off for the Pallbearer itself
        nextAt = now + Math.max(200, s.carrierEverySeconds * 20L) / (gs.bloodMoon ? 2 : 1);
        return true;
    }

    /** One with its passengers, some way out in the open air over the perch; null when there is nowhere for it. */
    @Nullable
    static Bearer summon(ServerLevel level, GameState gs, List<ServerPlayer> targets, ServerPlayer at, MobEntry e) {
        Perch perch = perch(level, gs, at);
        BlockPos land = perch == null ? null : landing(level, gs, perch, targets);
        BlockPos from = land == null ? null : sky(level, gs, land, targets);
        if (from == null) return null;
        boolean first = !gs.met.contains(NAME);
        if (!Game.spawnEntry(level, gs, targets, e, false, at, from) || !(Game.lastMade instanceof Bearer b)) return null;
        b.land = land;
        b.prey = at.getUUID();
        Settings s = NbConfig.settings;
        int n = Math.max(1, Math.min(3, s.carrierLoadMin + Game.RNG.nextInt(Math.max(1, s.carrierLoadMax - s.carrierLoadMin + 1))));
        for (int i = 0; i < n * 4 && b.getPassengers().size() < n; i++) {
            MobEntry c = Game.ordinary(gs.round + 1, at);
            if (c == null || !carries(c) || !Game.spawnEntry(level, gs, targets, c, false, at, from)) continue;
            Mob m = Game.lastMade;
            if (m == null || !m.startRiding(b, true)) {
                if (m != null) m.discard();
            }
        }
        Sfx.at(level, b.getX(), b.getY(), b.getZ(), "carrier_call", 2.5F, 1);
        if (first) Notices.all(level, Notices.card(ModMobs.egg("pallbearer"), ChatFormatting.GOLD, NAME, "It carries others to you. Shoot it down first!",
                "A Pallbearer brings monsters to those who stay where nothing can walk. Shoot it down and they fall with it.").danger());
        return b;
    }

    /** Ordinary monsters of about a player's size that walk. */
    private static boolean carries(MobEntry e) {
        net.minecraft.resources.ResourceLocation id = net.minecraft.resources.ResourceLocation.tryParse(e.entity);
        EntityType<?> t = id == null ? null : ForgeRegistries.ENTITY_TYPES.getValue(id);
        return t != null && !e.special && !e.boss && !e.pack && t.getHeight() <= 2.2F && t.getWidth() <= 1.0F && t.getHeight() >= 0.9F
                && t != ModMobs.EYE_BAT.get() && t != ModMobs.COFFINWRIGHT.get();
    }

    @Nullable
    private static BlockPos sky(ServerLevel level, GameState gs, BlockPos land, List<ServerPlayer> targets) {
        for (int i = 0; i < 40; i++) {
            double a = Game.RNG.nextDouble() * Math.PI * 2, d = 44 - i * 0.5 + Game.RNG.nextDouble() * 6;
            BlockPos p = BlockPos.containing(land.getX() + Math.cos(a) * d, land.getY() + 13 + Game.RNG.nextInt(4), land.getZ() + Math.sin(a) * d);
            if (!level.hasChunk(p.getX() >> 4, p.getZ() >> 4) || !level.isPositionEntityTicking(p) || HallowLamp.covers(gs, p) || p.getY() > level.getMaxBuildHeight() - 6) continue;
            BlockPos t = top(level, p.getX(), p.getZ());
            if (t != null && t.getY() > p.getY() - 4) continue;
            boolean clear = true;
            for (ServerPlayer o : targets) if (o.distanceToSqr(Vec3.atCenterOf(p)) < 20 * 20) clear = false;
            if (clear) return p;
        }
        return null;
    }

    // ------------------------------------------------------------------ those that fell

    /** Fell off a Pallbearer that was shot: the void keeps it, and whoever shot gets the credit. */
    static boolean fell(ServerLevel level, Mob m) {
        CompoundTag d = m.getPersistentData();
        if (d.getLong(FELL) <= level.getGameTime()) return false;
        if (d.hasUUID(FELL_BY) && level.getPlayerByUUID(d.getUUID(FELL_BY)) instanceof ServerPlayer p) m.setLastHurtByPlayer(p);
        return true;
    }

    // ------------------------------------------------------------------ the creature

    public static final class Bearer extends FlyingMob implements Enemy {
        /** 0 on its way, 1 coming down to land, 2 leaving. */
        private static final EntityDataAccessor<Byte> MOOD = SynchedEntityData.defineId(Bearer.class, EntityDataSerializers.BYTE);

        @Nullable
        private BlockPos land;
        @Nullable
        private UUID prey;
        private int waited, leaving, wing, call = 60;
        /** Client: how much it is coming down, smoothed. */
        public float brake, brakeO;

        public Bearer(EntityType<? extends Bearer> type, Level level) {
            super(type, level);
            setNoGravity(true);
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(MOOD, (byte) 0);
        }

        public int mood() {
            return entityData.get(MOOD);
        }

        private void mood(int m) {
            if (mood() != m) entityData.set(MOOD, (byte) m);
        }

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide) return;
            brakeO = brake;
            brake += ((mood() == 1 ? 1F : 0F) - brake) * 0.12F;
        }

        private double pace() {
            AttributeInstance a = getAttribute(Attributes.MOVEMENT_SPEED);
            double slowed = a == null || a.getBaseValue() <= 0 ? 1 : a.getValue() / a.getBaseValue();
            return Math.max(0.02, NbConfig.settings.carrierSpeed * slowed);
        }

        private void steer(Vec3 to, double top) {
            Vec3 want = to.subtract(position());
            double len = want.length();
            if (len > top) want = want.scale(top / len);
            setDeltaMovement(getDeltaMovement().scale(0.88).add(want.scale(0.12)));
            if (want.horizontalDistanceSqr() > 0.0004) {
                setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(want.z, want.x) * Mth.RAD_TO_DEG) - 90F, 4F));
                yBodyRot = yHeadRot = getYRot();
            }
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (!(level() instanceof ServerLevel level) || !isAlive()) return;
            if (--wing <= 0) {
                wing = mood() == 1 ? 14 : 24;
                Sfx.at(level, getX(), getY(), getZ(), "carrier_wing", mood() == 1 ? 1.6F : 1.3F, 0.9F + random.nextFloat() * 0.15F);
            }
            if (mood() != 2 && --call <= 0) {
                call = 150 + random.nextInt(60);
                Sfx.at(level, getX(), getY(), getZ(), "carrier_call", 2.5F, 0.94F + random.nextFloat() * 0.1F);
            }
            if (mood() != 2 && (getPassengers().isEmpty() || WonderTricks.turned(this))) leave();
            if (mood() == 2) {
                away(level);
                return;
            }
            GameState gs = GameState.get(level);
            List<ServerPlayer> players = Game.targets(level, gs);
            if (tickCount % 10 == 0 && (land == null || !fits(level, gs, land, players))) again(level, gs, players);
            if (land == null) {
                // Circles overhead while there is nowhere to put them; it does not wait for ever.
                mood(0);
                double a = tickCount * 0.02;
                ServerPlayer p = prey == null ? null : level.getServer().getPlayerList().getPlayer(prey);
                if (p != null && p.level() == level) steer(p.position().add(Math.cos(a) * 12, 13, Math.sin(a) * 12), pace());
                else steer(position(), pace());
                // Nobody in the game (a server that has just started): it bides its time.
                if (!players.isEmpty() && ++waited > 300) leave();
                return;
            }
            Vec3 spot = new Vec3(land.getX() + 0.5, land.getY() + hang() + 0.35, land.getZ() + 0.5);
            double flat = Math.hypot(spot.x - getX(), spot.z - getZ());
            if (mood() == 0) {
                double over = Math.max(spot.y + 9, ahead(level, spot) + 6);
                steer(new Vec3(spot.x, over, spot.z), pace());
                climb();
                if (flat < 1.2) {
                    mood(1);
                    call = 200;
                    Sfx.at(level, getX(), getY(), getZ(), "carrier_call", 2.0F, 1.12F);
                }
                return;
            }
            if (flat > 3.5) {            // the spot has changed: up again and over there
                mood(0);
                return;
            }
            steer(spot, pace() * 0.55);
            if (tickCount % 3 == 0) for (int i = 0; i < 5; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                level.sendParticles(ParticleTypes.LARGE_SMOKE, spot.x + Math.cos(a) * 0.6, land.getY() + 0.1, spot.z + Math.sin(a) * 0.6, 0, Math.cos(a), 0.05, Math.sin(a), 0.12);
            }
            if (getY() - spot.y < 0.4 || onGround()) letDown(level, gs, players);
        }

        /** From its feet up to its hooks, with the tallest it carries in between. */
        private double hang() {
            double h = 0;
            for (Entity e : getPassengers()) h = Math.max(h, e.getBbHeight());
            return h - 0.1;
        }

        private void again(ServerLevel level, GameState gs, List<ServerPlayer> players) {
            land = null;
            ServerPlayer p = prey == null ? null : level.getServer().getPlayerList().getPlayer(prey);
            if (p == null || !players.contains(p)) {
                p = players.isEmpty() ? null : players.get(random.nextInt(players.size()));
                if (p != null) prey = p.getUUID();
            }
            Perch perch = p == null ? null : perch(level, gs, p);
            if (perch != null) land = landing(level, gs, perch, players);
        }

        /** The highest thing on the next stretch of the way. */
        private double ahead(ServerLevel level, Vec3 to) {
            Vec3 d = new Vec3(to.x - getX(), 0, to.z - getZ());
            double len = d.length(), top = level.getMinBuildHeight();
            if (len < 0.1) return top;
            for (double k = 0; k <= Math.min(len, 14); k += 2) {
                BlockPos t = top(level, Mth.floor(getX() + d.x / len * k), Mth.floor(getZ() + d.z / len * k));
                if (t != null) top = Math.max(top, t.getY());
            }
            return top;
        }

        private void climb() {
            if (horizontalCollision) setDeltaMovement(getDeltaMovement().add(0, 0.12, 0));
        }

        private void letDown(ServerLevel level, GameState gs, List<ServerPlayer> players) {
            List<Entity> load = new ArrayList<>(getPassengers());
            // Side by side where there is room; all on the one spot where there is not.
            List<BlockPos> near = new ArrayList<>();
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) for (int dy = -1; dy <= 1; dy++) {
                BlockPos p = land.offset(dx, dy, dz);
                if ((dx != 0 || dz != 0) && fits(level, gs, p, players)) near.add(p);
            }
            java.util.Collections.shuffle(near, new java.util.Random(random.nextLong()));
            near.add(0, land);
            ejectPassengers();
            for (int i = 0; i < load.size(); i++) {
                BlockPos p = near.get(i % near.size());
                load.get(i).moveTo(p.getX() + 0.5, p.getY() + 0.1, p.getZ() + 0.5, load.get(i).getYRot(), 0);
                load.get(i).fallDistance = 0;
            }
            level.sendParticles(ParticleTypes.CLOUD, land.getX() + 0.5, land.getY() + 0.2, land.getZ() + 0.5, 24, 0.9, 0.1, 0.9, 0.06);
            Sfx.at(level, getX(), getY(), getZ(), "carrier_drop", 1.6F, 1);
            leave();
        }

        private void leave() {
            mood(2);
            land = null;
        }

        /** Up and off, and gone; whatever it still carries goes back to the night. */
        private void away(ServerLevel level) {
            Vec3 out = Vec3.directionFromRotation(0, getYRot());
            steer(position().add(out.x * 10, 5, out.z * 10), pace() * 1.4);
            climb();
            if (++leaving < 160) return;
            GameState gs = GameState.get(level);
            for (Entity e : new ArrayList<>(getPassengers())) {
                if (e.getPersistentData().getBoolean(Game.WAVE)) gs.toSpawn++;
                e.discard();
            }
            gs.setDirty();
            level.sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 0.5, getZ(), 30, 1.2, 0.5, 1.2, 0.02);
            discard();
        }

        @Override
        public void die(DamageSource src) {
            if (level() instanceof ServerLevel level && !isRemoved() && !dead) {
                Sfx.at(level, getX(), getY(), getZ(), "carrier_dies", 2.2F, 1);
                LivingEntity by = getKillCredit();
                for (Entity e : getPassengers()) {
                    CompoundTag d = e.getPersistentData();
                    d.putLong(FELL, level.getGameTime() + 300);
                    if (by instanceof ServerPlayer p) d.putUUID(FELL_BY, p.getUUID());
                }
                ejectPassengers();
            }
            super.die(src);
        }

        // ------------------------------------------------------------ carrying

        @Override
        protected boolean canAddPassenger(Entity e) {
            return getPassengers().size() < 3;
        }

        @Override
        public boolean shouldRiderSit() {
            return false;
        }

        /** They hang by the shoulders, one behind the other. */
        @Override
        protected void positionRider(Entity e, MoveFunction move) {
            int i = getPassengers().indexOf(e), n = getPassengers().size();
            if (i < 0) return;
            double off = (i - (n - 1) / 2.0) * 1.1, a = getYRot() * Mth.DEG_TO_RAD;
            move.accept(e, getX() + Math.sin(a) * off, getY() - e.getBbHeight() + 0.1, getZ() - Math.cos(a) * off);
            e.fallDistance = 0;
        }

        @Override
        public Vec3 getDismountLocationForPassenger(LivingEntity e) {
            return e.position();
        }

        @Nullable
        @Override
        public LivingEntity getControllingPassenger() {
            return null;
        }

        // ------------------------------------------------------------ the rest

        @Override
        public void travel(Vec3 v) {
            if (isControlledByLocalInstance()) {
                if (deathTime > 0) setDeltaMovement(getDeltaMovement().add(0, -0.05, 0));
                move(MoverType.SELF, getDeltaMovement());
                setDeltaMovement(getDeltaMovement().scale(0.98));
            }
            calculateEntityAnimation(true);
        }

        @Override
        protected void checkFallDamage(double y, boolean ground, BlockState st, BlockPos pos) {}

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        protected void doPush(Entity e) {}

        @Override
        public boolean removeWhenFarAway(double d) {
            return false;
        }

        @Override
        protected boolean shouldDespawnInPeaceful() {
            return true;
        }

        @Override
        public void playSound(SoundEvent s, float volume, float pitch) {
            super.playSound(Voices.voice(this, s), volume, pitch);
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource src) {
            return SoundEvents.PHANTOM_HURT;
        }

        @Nullable
        @Override
        protected SoundEvent getDeathSound() {
            return null;
        }

        @Override
        public float getVoicePitch() {
            return 0.5F + random.nextFloat() * 0.1F;
        }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            tag.putByte("Mood", (byte) mood());
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            // After a restart it looks for its landing afresh.
            mood(tag.getByte("Mood") == 2 ? 2 : 0);
        }
    }
}
