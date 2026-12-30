package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * Grenades (0.99.0), thrown with use. Neither hurts players, pets or blocks.
 * <ul>
 * <li>Frag Grenade: bounces, and goes off two seconds after the throw. Sold at the Arsenal Bench (shop.json).</li>
 * <li>Disco Hen: a wind-up tin hen that dances where she lands. Monsters near her (bosses excepted) leave the players
 * alone and go for her, until she goes off. Hen Houses on some islands sell her, a tenth dearer every time; the
 * Mystery Box sometimes has her too.</li>
 * </ul>
 */
public final class Grenades {
    static final String HEN_HOUSE = "nightblock:hen_house";

    public static final RegistryObject<Item> FRAG = ModContent.ITEMS.register("frag_grenade", () -> new GrenadeItem(false));
    public static final RegistryObject<Item> HEN = ModContent.ITEMS.register("disco_hen", () -> new GrenadeItem(true));
    public static final RegistryObject<EntityType<Thrown>> THROWN = ModMobs.ENTITIES.register("grenade",
            () -> EntityType.Builder.<Thrown>of(Thrown::new, MobCategory.MISC).sized(0.3F, 0.3F).clientTrackingRange(6).updateInterval(5)
                    .noSave().build("nightblock:grenade"));
    public static final RegistryObject<EntityType<DiscoHen>> DISCO_HEN = ModMobs.ENTITIES.register("disco_hen",
            () -> EntityType.Builder.<DiscoHen>of(DiscoHen::new, MobCategory.MISC).sized(0.6F, 0.9F).clientTrackingRange(8).fireImmune()
                    .noSave().build("nightblock:disco_hen"));

    /** What the Mystery Box rolls when it comes up with hens: not a gun, only its name and tier are used. */
    static final NbConfig.WeaponDef BOX_HEN = new NbConfig.WeaponDef();

    static {
        BOX_HEN.id = "disco_hen";
        BOX_HEN.name = "Disco Hens";
        BOX_HEN.tier = 3;
    }

    /** The hens dancing now. */
    private static final Set<DiscoHen> DANCING = java.util.Collections.newSetFromMap(new WeakHashMap<>());

    /** Touch the class so the registrations above run. */
    static void init() {
    }

    static ItemStack hens(int n) {
        return new ItemStack(HEN.get(), Math.max(1, n));
    }

    // ---------------------------------------------------------------- the Hen House

    /** What this Hen House asks of this player now: a tenth more after every purchase of theirs here (0.105.0). */
    static int henCost(GameState.RunPlayer rp, BlockPos house) {
        NbConfig.Settings s = NbConfig.settings;
        int n = rp == null ? 0 : rp.hens.getOrDefault(house.asLong(), 0);
        return (int) Math.min(99999, Math.round(s.henCost * Math.pow(Math.max(1, s.henCostGrowth), n)));
    }

    private static String some() {
        int n = Math.max(1, NbConfig.settings.henCount);
        return n == 1 ? "a Disco Hen" : n + " Disco Hens";
    }

    static void henHouse(ServerPlayer p, BlockPos house) {
        GameState gs = GameState.get(p.server);
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (rp == null) {
            Machines.refuse(p, "Join the run first.");
            return;
        }
        int cost = henCost(rp, house);
        if (Game.emeralds(p) >= cost && !Hold.ready(p, new ItemStack(HEN.get()))) return;
        if (!Game.pay(p, cost)) {
            Machines.refuse(p, "It wants " + cost + " emeralds for " + some() + ". You have " + Game.emeralds(p) + ".");
            return;
        }
        rp.hens.merge(house.asLong(), 1, Integer::sum);
        gs.setDirty();
        ItemHandlerHelper.giveItemToPlayer(p, hens(NbConfig.settings.henCount));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.CHICKEN_EGG, SoundSource.PLAYERS, 1.0F, 0.8F);
    }

    static String henHouseHint(GameState gs, ServerPlayer p, BlockPos house) {
        return "Hen House: " + some() + ", " + henCost(gs.players.get(p.getUUID()), house) + " emeralds: hold F  (you have " + Game.emeralds(p) + ")";
    }

    // ---------------------------------------------------------------- luring

    private static boolean lurable(Entity e) {
        return e instanceof Mob m && NightTrap.prey(m) && !m.getPersistentData().getBoolean(Game.BOSS);
    }

    /** True while a monster is after a dancing hen (the game's own aiming leaves it be). */
    static boolean lured(Mob m, @Nullable LivingEntity target) {
        return target instanceof DiscoHen h && h.isAlive() && near(m, h);
    }

    private static boolean near(Mob m, DiscoHen h) {
        double r = NbConfig.settings.henRadius;
        return h.level() == m.level() && h.distanceToSqr(m) <= r * r;
    }

    /** A monster by a dancing hen that turns to a player turns back to the hen. */
    @SubscribeEvent
    public void onTarget(LivingChangeTargetEvent e) {
        if (DANCING.isEmpty() || !(e.getNewTarget() instanceof Player) || !lurable(e.getEntity())) return;
        for (DiscoHen h : DANCING) if (h.isAlive() && near((Mob) e.getEntity(), h)) {
            e.setNewTarget(h);
            return;
        }
    }

    // ---------------------------------------------------------------- the bang

    /** Damage falls to half at the edge, and is halved behind a wall. Only monsters are hurt; no block is. */
    static void burst(ServerLevel level, Entity what, @Nullable Entity by, double radius, double damage) {
        Vec3 at = what.position().add(0, 0.4, 0);
        DamageSource src = level.damageSources().explosion(what, by);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius), NightTrap::prey)) {
            AABB b = e.getBoundingBox();
            Vec3 near = new Vec3(Math.max(b.minX, Math.min(at.x, b.maxX)), Math.max(b.minY, Math.min(at.y, b.maxY)), Math.max(b.minZ, Math.min(at.z, b.maxZ)));
            double d = near.distanceTo(at);
            if (d > radius) continue;
            double hit = damage * (1 - 0.5 * d / radius);
            if (level.clip(new ClipContext(at, e.getEyePosition(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, what)).getType() != HitResult.Type.MISS) hit *= 0.5;
            e.invulnerableTime = 0;
            // The gun in the thrower's hand has nothing to do with it (as with the swipe).
            Melee.swiping = true;
            try {
                e.hurt(src, (float) hit);
            } finally {
                Melee.swiping = false;
            }
            Vec3 push = e.position().subtract(what.position()).multiply(1, 0, 1);
            if (push.lengthSqr() > 0.01) e.knockback(0.6, -push.x, -push.z);
        }
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 8, radius * 0.3, 0.4, radius * 0.3, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y, at.z, 25, radius * 0.25, 0.4, radius * 0.25, 0.03);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.0F, 1.1F);
    }

    // ---------------------------------------------------------------- the items

    public static class GrenadeItem extends Item {
        final boolean hen;

        GrenadeItem(boolean hen) {
            super(new Item.Properties().stacksTo(8));
            this.hen = hen;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), hen ? SoundEvents.CHICKEN_HURT : SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.7F, hen ? 1.3F : 0.6F);
            p.getCooldowns().addCooldown(this, 15);
            if (!level.isClientSide) {
                Thrown t = new Thrown(THROWN.get(), p, level);
                t.setItem(st);
                t.shootFromRotation(p, p.getXRot(), p.getYRot(), -10.0F, 0.95F, 0.5F);
                level.addFreshEntity(t);
            }
            p.awardStat(Stats.ITEM_USED.get(this));
            if (!p.getAbilities().instabuild) st.shrink(1);
            return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
            tip.add(Component.literal(hen ? "Wind her up and throw her. She dances, and" : "Throw it. It goes off two seconds later,").withStyle(ChatFormatting.GRAY));
            tip.add(Component.literal(hen ? "monsters come to look. Then she goes bang." : "and hurts only monsters.").withStyle(ChatFormatting.GRAY));
        }
    }

    /**
     * 0.182.0: the grenade key (GrenadeClient): the grenade in that slot thrown just as its item's own use throws it, without
     * it being in hand. Nothing happens if the slot holds no grenade or it is still cooling down.
     */
    static void lob(net.minecraft.server.level.ServerPlayer p, int slot) {
        if (p.isSpectator() || !p.isAlive() || slot < 0 || slot >= p.getInventory().items.size()) return;
        ItemStack st = p.getInventory().items.get(slot);
        Item i = st.getItem();
        boolean hen = i instanceof GrenadeItem g && g.hen;
        if (!(i instanceof GrenadeItem) && !(i instanceof EclipseGrenades.Nade) || p.getCooldowns().isOnCooldown(i)) return;
        Level level = p.level();
        level.playSound(null, p.getX(), p.getY(), p.getZ(), hen ? SoundEvents.CHICKEN_HURT : SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.7F,
                hen ? 1.3F : i instanceof EclipseGrenades.Nade ? 0.5F : 0.6F);
        p.getCooldowns().addCooldown(i, 15);
        Thrown t = new Thrown(THROWN.get(), p, level);
        t.setItem(st);
        t.shootFromRotation(p, p.getXRot(), p.getYRot(), -10.0F, 0.95F, 0.5F);
        level.addFreshEntity(t);
        p.awardStat(Stats.ITEM_USED.get(i));
        p.swing(InteractionHand.MAIN_HAND, true);
        if (!p.getAbilities().instabuild) st.shrink(1);
    }

    // ---------------------------------------------------------------- in the air

    public static class Thrown extends ThrowableItemProjectile {
        private static final int FUSE = 40, HEN_FUSE = 100;

        public Thrown(EntityType<? extends Thrown> type, Level level) {
            super(type, level);
        }

        Thrown(EntityType<? extends Thrown> type, LivingEntity by, Level level) {
            super(type, by, level);
        }

        @Override
        protected Item getDefaultItem() {
            return FRAG.get();
        }

        private boolean hen() {
            return getItem().is(HEN.get());
        }

        @Override
        protected float getGravity() {
            return 0.05F;
        }

        /** It goes past creatures, so it cannot stick to one or go off in the thrower's face. */
        @Override
        protected boolean canHitEntity(Entity e) {
            return false;
        }

        @Override
        protected void onHitBlock(BlockHitResult hit) {
            Direction side = hit.getDirection();
            Vec3 v = getDeltaMovement();
            if (side == Direction.UP && hen()) {
                if (level() instanceof ServerLevel sl) dance(sl, hit.getLocation());
                return;
            }
            // Bounce: most of the way back from what it hit, a little slower along it; then it lies still.
            double k = 0.35, s = 0.6;
            Vec3 out = switch (side.getAxis()) {
                case X -> new Vec3(-v.x * k, v.y * s, v.z * s);
                case Y -> new Vec3(v.x * s, -v.y * k, v.z * s);
                case Z -> new Vec3(v.x * s, v.y * s, -v.z * k);
            };
            boolean rest = side == Direction.UP && out.y < 0.08;
            if (rest) out = new Vec3(out.x * 0.5, 0, out.z * 0.5);
            Vec3 at = hit.getLocation().add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.06));
            setPos(at.x, at.y, at.z);
            setDeltaMovement(out);
            if (!rest && !level().isClientSide) level().playSound(null, at.x, at.y, at.z, SoundEvents.CHAIN_HIT, SoundSource.PLAYERS, 0.6F, 1.2F);
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide) {
                level().addParticle(ParticleTypes.SMOKE, getX(), getY() + 0.2, getZ(), 0, 0.02, 0);
                return;
            }
            if (isRemoved() || !(level() instanceof ServerLevel sl)) return;
            if (hen()) {
                if (tickCount >= HEN_FUSE) dance(sl, position());
            } else if (tickCount >= FUSE) {
                if (EclipseGrenades.burst(sl, this)) {          // 0.163.0: an Eclipse grenade does its weapon's trick
                    discard();
                    return;
                }
                NbConfig.Settings s = NbConfig.settings;
                burst(sl, this, getOwner(), s.fragRadius, (float) ((s.fragDamage + s.fragDamagePerNight * GameState.get(sl).round) * Game.keepUpNow()));
                discard();
            }
        }

        private void dance(ServerLevel level, Vec3 at) {
            DiscoHen h = DISCO_HEN.get().create(level);
            if (h != null) {
                h.moveTo(at.x, at.y, at.z, getOwner() == null ? 0 : getOwner().getYRot() + 180, 0);
                h.by = getOwner() == null ? null : getOwner().getUUID();
                level.addFreshEntity(h);
            }
            discard();
        }
    }

    // ---------------------------------------------------------------- on the dance floor

    public static class DiscoHen extends Mob {
        private static final Vector3f[] LIGHTS = {new Vector3f(1.0F, 0.3F, 0.7F), new Vector3f(0.3F, 0.85F, 1.0F), new Vector3f(1.0F, 0.85F, 0.25F)};
        @Nullable
        private java.util.UUID by;

        public DiscoHen(EntityType<? extends DiscoHen> type, Level level) {
            super(type, level);
        }

        static AttributeSupplier.Builder attributes() {
            return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
        }

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide) {
                if (tickCount == 1) HenMusic.start(this);
                double a = tickCount * 0.5;
                for (int i = 0; i < 3; i++) {
                    double b = a + i * Math.PI * 2 / 3;
                    level().addParticle(new DustParticleOptions(LIGHTS[i], 1.0F), getX() + Math.cos(b) * 1.1, getY() + 0.15, getZ() + Math.sin(b) * 1.1, 0, 0, 0);
                }
                return;
            }
            if (isRemoved() || !(level() instanceof ServerLevel level)) return;
            NbConfig.Settings s = NbConfig.settings;
            DANCING.add(this);
            if (tickCount % 10 == 1) {
                for (Mob m : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(s.henRadius), Grenades::lurable))
                    if (m.getTarget() != this && near(m, this)) m.setTarget(this);
            }
            if (tickCount % 4 == 0) {
                level.sendParticles(ParticleTypes.NOTE, getX() + random.nextDouble() - 0.5, getY() + 1.2, getZ() + random.nextDouble() - 0.5, 0, random.nextDouble(), 0, 0, 1);
            }
            if (tickCount % 25 == 5) level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHICKEN_AMBIENT, SoundSource.PLAYERS, 1.2F, 1.3F);
            if (tickCount >= s.henSeconds * 20) {
                Entity owner = by == null ? null : level.getServer().getPlayerList().getPlayer(by);
                discard();
                burst(level, this, owner, s.henBlastRadius, (float) ((s.henDamage + s.fragDamagePerNight * GameState.get(level).round) * Game.keepUpNow()));
                level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(Items.FEATHER)), getX(), getY() + 0.6, getZ(), 40, 0.4, 0.4, 0.4, 0.25);
                for (Vector3f c : LIGHTS) level.sendParticles(new DustParticleOptions(c, 1.6F), getX(), getY() + 1, getZ(), 30, 1.2, 0.8, 1.2, 0);
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.CHICKEN_DEATH, SoundSource.PLAYERS, 1.5F, 0.7F);
            }
        }

        @Override
        public void remove(RemovalReason why) {
            DANCING.remove(this);
            super.remove(why);
        }

        /** Tin: monsters peck at her for nothing. */
        @Override
        public boolean hurt(DamageSource src, float amount) {
            if (src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(src, amount);
            if (!level().isClientSide && random.nextInt(4) == 0) playSound(SoundEvents.CHAIN_HIT, 0.6F, 1.5F);
            return false;
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        public boolean removeWhenFarAway(double d) {
            return false;
        }

        @Override
        public boolean canBeLeashed(Player p) {
            return false;
        }
    }
}
