package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.CarvedPumpkinBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.TorchBlock;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The Lamplighter (0.161.0): a boss of the boss nights. Very tall, a street lamp for a head with somebody's face behind the
 * glass. He walks to every light there is and puts it out, and nothing harms him but where there is light: a lamp he has not
 * reached yet, a flare (Flares), or while he burns. His own lamp burns while he can be hurt, so it can be seen from afar.
 *
 * Nothing he puts out is lost: what a light was is kept with the run, anyone can light it again with a click, digging one up
 * gives what it was, and when he is gone they all come back by themselves. With no light about for a good while, those he
 * has taken flare up in him for a moment: he can always be beaten.
 */
final class Lamplighter {
    private Lamplighter() {}

    static final String NAME = "Lamplighter";

    static final RegistryObject<EntityType<Boss>> TYPE = ModMobs.ENTITIES.register("lamplighter",
            () -> EntityType.Builder.<Boss>of(Boss::new, MobCategory.MONSTER).sized(0.9F, 3.9F).clientTrackingRange(10).fireImmune()
                    .build("nightblock:lamplighter"));

    static final RegistryObject<Block> TORCH = ModContent.BLOCKS.register("snuffed_torch", () -> new OutTorch(out(SoundType.WOOD).noCollission().instabreak()));
    static final RegistryObject<Block> WALL_TORCH = ModContent.BLOCKS.register("snuffed_wall_torch", () -> new OutWallTorch(out(SoundType.WOOD).noCollission().instabreak()));
    static final RegistryObject<Block> LANTERN = ModContent.BLOCKS.register("snuffed_lantern", () -> new OutLantern(out(SoundType.LANTERN).strength(1.5F).noOcclusion()));
    /** Any whole block that shone: glowstone, sea lanterns, shroomlights. */
    static final RegistryObject<Block> CINDER = ModContent.BLOCKS.register("snuffed_block", () -> new OutBlock(out(SoundType.GLASS).strength(0.5F)));

    static void init() {
        ModMobs.egg("lamplighter", TYPE, 0x14141A, 0xFFB347);
    }

    static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 100.0).add(Attributes.ATTACK_DAMAGE, 7.0).add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9).add(Attributes.FOLLOW_RANGE, 64.0);
    }

    // ------------------------------------------------------------------ lights that are out

    private static BlockBehaviour.Properties out(SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).sound(sound).noLootTable();
    }

    private static List<ItemStack> was(LootParams.Builder b) {
        Vec3 at = b.getOptionalParameter(LootContextParams.ORIGIN);
        BlockState st = at == null ? null : GameState.get(b.getLevel()).snuffed.get(BlockPos.containing(at).asLong());
        return st == null ? List.of() : st.getDrops(b);
    }

    private static InteractionResult again(Level level, BlockPos pos, Player p, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level instanceof ServerLevel sl) {
            p.swing(hand, true);
            relight(sl, GameState.get(sl), pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void smoulder(Level level, double x, double y, double z, RandomSource rng) {
        if (rng.nextInt(4) == 0) level.addParticle(ParticleTypes.SMOKE, x, y, z, 0, 0.01, 0);
    }

    static final class OutTorch extends TorchBlock {
        OutTorch(Properties p) { super(p, ParticleTypes.SMOKE); }

        @Override public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) { smoulder(l, p.getX() + 0.5, p.getY() + 0.7, p.getZ() + 0.5, r); }
        @Override public List<ItemStack> getDrops(BlockState s, LootParams.Builder b) { return was(b); }
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player who, InteractionHand h, BlockHitResult hit) { return again(l, p, who, h); }
    }

    static final class OutWallTorch extends WallTorchBlock {
        OutWallTorch(Properties p) { super(p, ParticleTypes.SMOKE); }

        @Override public void animateTick(BlockState s, Level l, BlockPos p, RandomSource r) {
            var back = s.getValue(FACING).getOpposite();
            smoulder(l, p.getX() + 0.5 + 0.27 * back.getStepX(), p.getY() + 0.92, p.getZ() + 0.5 + 0.27 * back.getStepZ(), r);
        }
        @Override public List<ItemStack> getDrops(BlockState s, LootParams.Builder b) { return was(b); }
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player who, InteractionHand h, BlockHitResult hit) { return again(l, p, who, h); }
    }

    static final class OutLantern extends LanternBlock {
        OutLantern(Properties p) { super(p); }

        @Override public List<ItemStack> getDrops(BlockState s, LootParams.Builder b) { return was(b); }
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player who, InteractionHand h, BlockHitResult hit) { return again(l, p, who, h); }
    }

    static final class OutBlock extends Block {
        OutBlock(Properties p) { super(p); }

        @Override public List<ItemStack> getDrops(BlockState s, LootParams.Builder b) { return was(b); }
        @Override public InteractionResult use(BlockState s, Level l, BlockPos p, Player who, InteractionHand h, BlockHitResult hit) { return again(l, p, who, h); }
    }

    /** What this light is once it is out; null for one he leaves alone: too faint, a shop or a machine, lava, a flare. */
    private static BlockState dark(ServerLevel level, GameState gs, BlockPos pos, BlockState st) {
        if (st.getLightEmission(level, pos) < 9 || pos.equals(gs.origin) || !st.getFluidState().isEmpty() || st.is(ModContent.HALLOW_LAMP.get())
                || st.getBlock() instanceof CandleBlock) return null;   // 0.172.0: candles stay lit (the Crypt's puzzle)
        Block b = st.getBlock();
        if (b instanceof WallTorchBlock) return WALL_TORCH.get().defaultBlockState().setValue(WallTorchBlock.FACING, st.getValue(WallTorchBlock.FACING));
        if (b instanceof TorchBlock) return TORCH.get().defaultBlockState();
        if (b instanceof LanternBlock) return LANTERN.get().defaultBlockState().setValue(LanternBlock.HANGING, st.getValue(LanternBlock.HANGING))
                .setValue(LanternBlock.WATERLOGGED, st.getValue(LanternBlock.WATERLOGGED));
        if (b == Blocks.JACK_O_LANTERN) return Blocks.CARVED_PUMPKIN.defaultBlockState().setValue(CarvedPumpkinBlock.FACING, st.getValue(CarvedPumpkinBlock.FACING));
        if (st.hasProperty(BlockStateProperties.LIT) && (!st.hasBlockEntity() || b instanceof CampfireBlock)) return st.setValue(BlockStateProperties.LIT, false);
        if (st.hasBlockEntity() || st.getDestroySpeed(level, pos) < 0 || b instanceof Flares.Glow || !st.isCollisionShapeFullBlock(level, pos)) return null;
        return CINDER.get().defaultBlockState();
    }

    static boolean snuff(ServerLevel level, GameState gs, BlockPos pos) {
        BlockState st = level.getBlockState(pos), dark = dark(level, gs, pos, st);
        if (dark == null) return false;
        gs.snuffed.put(pos.asLong(), st);
        gs.setDirty();
        level.setBlock(pos, dark, 2);          // no word to the neighbours: a lamp fed by a switch would come straight back on
        level.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 14, 0.15, 0.2, 0.15, 0.02);
        return true;
    }

    /** That light burns again, if what he left of it is still there. */
    private static void relight(ServerLevel level, GameState gs, BlockPos pos) {
        BlockState was = gs.snuffed.remove(pos.asLong());
        gs.setDirty();
        BlockState now = level.getBlockState(pos);
        Block b = now.getBlock();
        boolean ours = b instanceof OutTorch || b instanceof OutWallTorch || b instanceof OutLantern || b instanceof OutBlock;
        if (was == null) {
            if (ours) level.removeBlock(pos, false);       // nobody knows what it was (should not happen)
            return;
        }
        boolean same = ours || b == Blocks.CARVED_PUMPKIN && was.is(Blocks.JACK_O_LANTERN)
                || b == was.getBlock() && now.hasProperty(BlockStateProperties.LIT) && !now.getValue(BlockStateProperties.LIT);
        if (!same) return;
        level.setBlock(pos, was, 2);
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 6, 0.1, 0.15, 0.1, 0.01);
        Sfx.at(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, "lamp_relight", 0.7F, 0.9F + level.random.nextFloat() * 0.25F);
    }

    /** When one of him was last about. */
    private static long seen = -1000;
    private static final Map<UUID, Long> told = new HashMap<>();

    static void reset() {
        seen = -1000;
        told.clear();
    }

    /** Once he is gone the lights come back, one after the other. */
    static void tick(ServerLevel level, GameState gs) {
        long now = level.getGameTime();
        if (gs.snuffed.isEmpty() || Tarot.dark(gs) || now % 3 != 0 || now - seen < 30 && now >= seen) return;
        for (Iterator<Long> it = gs.snuffed.keySet().iterator(); it.hasNext(); ) {
            BlockPos pos = BlockPos.of(it.next());
            if (!level.hasChunkAt(pos)) continue;
            relight(level, gs, pos);
            return;
        }
    }

    /** The run is over: every light at once, and those out of reach are forgotten with the islands they stood on. */
    static void clear(ServerLevel level, GameState gs) {
        for (long at : gs.snuffed.keySet().toArray(new Long[0])) if (level.hasChunkAt(BlockPos.of(at))) relight(level, gs, BlockPos.of(at));
        gs.snuffed.clear();
        gs.setDirty();
    }

    // ------------------------------------------------------------------ himself

    static final class Boss extends Monster {
        private static final EntityDataAccessor<Boolean> LIT = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.BOOLEAN);
        /** 0: walking, 1: the pole goes out over a light, 2: it comes down on somebody. */
        private static final EntityDataAccessor<Byte> ACT = SynchedEntityData.defineId(Boss.class, EntityDataSerializers.BYTE);

        /** For the picture: how far into each act, and how brightly his lamp burns. */
        float reach, reachO, blow, blowO, glow, glowO;
        private int blowLeft, breath = 60, step;
        private long litAt, ownUntil, clinkAt;

        Boss(EntityType<? extends Boss> type, Level level) {
            super(type, level);
            setMaxUpStep(1.1F);
            xpReward = 20;
            litAt = level.getGameTime();
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(LIT, false);
            entityData.define(ACT, (byte) 0);
        }

        boolean lit() {
            return entityData.get(LIT);
        }

        @Override
        protected void registerGoals() {
            goalSelector.addGoal(1, new Snuff());
            goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true) {
                @Override
                protected double getAttackReachSqr(LivingEntity t) {
                    return 3.0 * 3.0 + t.getBbWidth();
                }
            });
            goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
            goalSelector.addGoal(8, new RandomLookAroundGoal(this));
            targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
        }

        /** Whether there is light where he stands, on any part of him. */
        private boolean inLight(ServerLevel level) {
            NbConfig.Settings s = NbConfig.settings;
            if (isOnFire() || Flares.lights(level, this)) return true;
            BlockPos at = blockPosition();
            for (int i = 0; i < 4; i++) {
                if (level.getBrightness(LightLayer.BLOCK, at.above(i)) >= s.lamplighterLight) return true;
            }
            return level.isDay() && level.canSeeSky(at.above(3));
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (!(level() instanceof ServerLevel level) || !isAlive()) return;
            long now = level.getGameTime();
            NbConfig.Settings s = NbConfig.settings;
            seen = now;
            if (tickCount == 5) meet(level);
            if (tickCount % 2 == 0) {
                boolean light = inLight(level);
                if (light) litAt = now;
                else if (now - litAt > s.lamplighterOwnEvery && now >= ownUntil) {
                    // Nothing has burned near him for long: what he has swallowed comes up again.
                    ownUntil = now + s.lamplighterOwnTicks;
                    litAt = ownUntil;
                }
                light |= now < ownUntil;
                if (light != lit()) {
                    entityData.set(LIT, light);
                    if (light) Sfx.at(level, getX(), getY() + 3.5, getZ(), "lamplighter_lit", 1.8F, 0.95F + random.nextFloat() * 0.1F);
                }
            }
            if (blowLeft > 0 && --blowLeft == 0 && entityData.get(ACT) == 2) entityData.set(ACT, (byte) 0);
            if (--breath <= 0) {
                breath = 110 + random.nextInt(80);
                Sfx.at(level, getX(), getY() + 3.5, getZ(), "lamplighter_breath", 1.6F, 0.92F + random.nextFloat() * 0.12F);
            }
        }

        private void meet(ServerLevel level) {
            GameState gs = GameState.get(level);
            if (!getPersistentData().getBoolean(Game.WAVE) || !gs.met.add(NAME + " explained")) return;      // his name alone is there already (Progress)
            gs.setDirty();
            Notices.all(level, Notices.card(ModMobs.egg("lamplighter"), ChatFormatting.GOLD, NAME, "Only light lets him be hurt. He puts it out.",
                    "The Lamplighter can only be hurt while he stands in light, and his head burns bright while he can be. He walks to every light and puts it out: "
                            + "wait for him at one he has not reached, light one again with a click, or hit him with a flare (Gear Stand). The lights come back when he dies.").danger());
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            if (level().isClientSide) return super.hurt(source, amount);
            if (lit() || source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) return super.hurt(source, amount);
            ServerLevel level = (ServerLevel) level();
            long now = level.getGameTime();
            if (isAlive() && now >= clinkAt) {
                clinkAt = now + 4;
                Sfx.at(level, getX(), getY() + 2, getZ(), "lamplighter_dull", 0.9F, 0.9F + random.nextFloat() * 0.2F);
                level.sendParticles(ParticleTypes.SQUID_INK, getX(), getY() + 2.2, getZ(), 5, 0.3, 0.8, 0.3, 0.03);
            }
            if (source.getEntity() instanceof ServerPlayer p && now - told.getOrDefault(p.getUUID(), -1000L) > 60) {
                told.put(p.getUUID(), now);
                p.displayClientMessage(Component.literal("The dark protects him. Get him into light!").withStyle(ChatFormatting.GOLD), true);
            }
            return false;
        }

        @Override
        public boolean doHurtTarget(Entity target) {
            entityData.set(ACT, (byte) 2);
            blowLeft = 12;
            if (level() instanceof ServerLevel sl) Sfx.at(sl, getX(), getY() + 2, getZ(), "lamplighter_swing", 1.2F, 0.95F + random.nextFloat() * 0.1F);
            boolean hit = super.doHurtTarget(target);
            // The bell of the pole comes down over the eyes.
            if (hit && target instanceof ServerPlayer p) p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 70, 0, false, false));
            return hit;
        }

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide) return;
            int act = entityData.get(ACT);
            reachO = reach;
            blowO = blow;
            glowO = glow;
            reach = Mth.approach(reach, act == 1 ? 1 : 0, act == 1 ? 0.06F : 0.1F);
            blow = Mth.approach(blow, act == 2 ? 1 : 0, act == 2 ? 0.3F : 0.12F);
            glow = Mth.approach(glow, lit() && isAlive() ? 1 : 0, 0.2F);
            if (random.nextInt(lit() ? 2 : 6) == 0) {
                double a = yBodyRot * Mth.DEG_TO_RAD;
                level().addParticle(lit() ? ParticleTypes.FLAME : ParticleTypes.SMOKE, getX() - Math.sin(a) * 0.35 + random.nextGaussian() * 0.12, getY() + 4.1,
                        getZ() + Math.cos(a) * 0.35 + random.nextGaussian() * 0.12, 0, 0.03, 0);
            }
        }

        @Override
        protected void playStepSound(BlockPos pos, BlockState st) {
            // Every other step the pole strikes the ground.
            if (level() instanceof ServerLevel sl && ++step % 2 == 0) Sfx.at(sl, getX(), getY(), getZ(), "lamplighter_step", 1.1F, 0.95F + random.nextFloat() * 0.1F);
        }

        @Override
        protected SoundEvent getAmbientSound() {
            return null;
        }

        @Override
        protected SoundEvent getDeathSound() {
            return null;
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource s) {
            return Sfx.event("lamplighter_hurt");
        }

        @Override
        public void die(DamageSource source) {
            boolean was = dead;
            super.die(source);
            if (!was && level() instanceof ServerLevel level) {
                Sfx.at(level, getX(), getY() + 2, getZ(), "lamplighter_dies", 2.2F, 1);
                level.sendParticles(ParticleTypes.FLAME, getX(), getY() + 3.6, getZ(), 60, 0.3, 0.4, 0.3, 0.15);
            }
        }

        @Override
        protected float getStandingEyeHeight(net.minecraft.world.entity.Pose pose, net.minecraft.world.entity.EntityDimensions size) {
            return 3.5F;
        }

        /** He goes to a light and holds the bell of his pole over it. Somebody close by comes first. */
        private final class Snuff extends Goal {
            private BlockPos light;
            private long rest, lookAt;
            private int held, walked;
            private final Map<BlockPos, Long> later = new HashMap<>();

            Snuff() {
                setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
            }

            @Override
            public boolean canUse() {
                if (!(level() instanceof ServerLevel level)) return false;
                long now = level.getGameTime();
                if (now < rest || now < lookAt) return false;
                lookAt = now + 10;
                light = nearest(level, now);
                LivingEntity t = getTarget();
                return light != null && (t == null || within(light) || distanceToSqr(t) > 5 * 5);
            }

            private BlockPos nearest(ServerLevel level, long now) {
                GameState gs = GameState.get(level);
                later.values().removeIf(x -> x < now);
                int r = NbConfig.settings.lamplighterSight;
                BlockPos me = blockPosition(), best = null;
                double near = Double.MAX_VALUE;
                for (BlockPos q : BlockPos.betweenClosed(me.offset(-r, -4, -r), me.offset(r, 7, r))) {
                    BlockState st = level.getBlockState(q);
                    if (st.isAir() || st.getLightEmission() == 0) continue;
                    double d = q.distSqr(me);
                    if (d >= near || later.containsKey(q) || dark(level, gs, q, st) == null) continue;
                    near = d;
                    best = q.immutable();
                }
                return best;
            }

            private boolean within(BlockPos q) {
                double dy = q.getY() - getY();
                return Math.hypot(q.getX() + 0.5 - getX(), q.getZ() + 0.5 - getZ()) <= NbConfig.settings.lamplighterReach && dy > -3.5 && dy < 7.5;
            }

            @Override
            public boolean canContinueToUse() {
                return light != null && level() instanceof ServerLevel level && dark(level, GameState.get(level), light, level.getBlockState(light)) != null;
            }

            @Override
            public boolean requiresUpdateEveryTick() {
                return true;
            }

            @Override
            public void start() {
                held = walked = 0;
            }

            @Override
            public void stop() {
                getNavigation().stop();
                light = null;
                if (entityData.get(ACT) == 1) entityData.set(ACT, (byte) 0);
            }

            @Override
            public void tick() {
                if (light == null) return;                 // done, or given up: the goal ends on a later tick
                ServerLevel level = (ServerLevel) level();
                getLookControl().setLookAt(light.getX() + 0.5, light.getY() + 0.5, light.getZ() + 0.5);
                if (!within(light)) {
                    if (held > 0) {
                        held = 0;
                        entityData.set(ACT, (byte) 0);
                    }
                    if (walked++ % 10 == 0) getNavigation().moveTo(light.getX() + 0.5, light.getY(), light.getZ() + 0.5, 1.0);
                    if (walked > 40 && getNavigation().isDone() || walked > 200) {     // no way there: some other time
                        later.put(light, level.getGameTime() + 400);
                        light = null;
                    }
                    return;
                }
                getNavigation().stop();
                if (held++ == 0) {
                    entityData.set(ACT, (byte) 1);
                    Sfx.at(level, light.getX() + 0.5, light.getY() + 0.5, light.getZ() + 0.5, "lamplighter_reach", 1.3F, 1);
                }
                Vec3 to = Vec3.atCenterOf(light), way = to.subtract(position());
                setYRot(Mth.approachDegrees(getYRot(), (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90F, 12F));
                yBodyRot = getYRot();
                if (held < NbConfig.settings.lamplighterSnuffTicks) return;
                if (snuff(level, GameState.get(level), light)) Sfx.at(level, to.x, to.y, to.z, "lamplighter_snuff", 1.5F, 0.95F + random.nextFloat() * 0.1F);
                rest = level.getGameTime() + NbConfig.settings.lamplighterRest;
                light = null;
            }
        }
    }
}
