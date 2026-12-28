package dev.nightblock;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Melee. Since 0.98.0 everyone has a swipe on V, with a gun or anything else in hand ("quick" here; the "melee" lines in
 * settings.json). The Night Knife as an item (0.53.0) is only handed out with "starterKnife" on. With it in hand: tap attack for a quick light slash; hold it to wind up a
 * heavy blow that cleaves through several monsters - the longer the hold, the harder it lands. Hold use to block: hits
 * from in front cost stamina instead of health, and when the stamina runs out the guard breaks. Attack while blocking
 * to shove everything in front back. Every hit freezes the monster for an instant, so it lands. All numbers: the
 * "melee" lines in settings.json. The client side (keys, the stamina pips, the knife's moves) is MeleeClient.
 */
public final class Melee {
    Melee() {}

    /** The Night Knife. Right-click (or F) holds a block; the swings come from MeleeClient. */
    public static final class Knife extends Item {
        Knife(Properties p) {
            super(p);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(p.getItemInHand(hand));
            p.startUsingItem(hand);
            return InteractionResultHolder.consume(p.getItemInHand(hand));
        }

        @Override
        public UseAnim getUseAnimation(ItemStack st) {
            return UseAnim.BLOCK;
        }

        @Override
        public int getUseDuration(ItemStack st) {
            return 72000;
        }

        @Override
        public boolean canAttackBlock(net.minecraft.world.level.block.state.BlockState st, Level level, net.minecraft.core.BlockPos pos, Player p) {
            return true;
        }
    }

    static boolean holding(Player p) {
        return p.getMainHandItem().getItem() instanceof Knife;
    }

    static boolean blocking(Player p) {
        return p.isUsingItem() && p.getUseItem().getItem() instanceof Knife;
    }

    // ---------------------------------------------------------------- stamina

    private static final Map<UUID, Double> STAMINA = new HashMap<>();
    private static final Map<UUID, Long> SPENT_AT = new HashMap<>();
    private static final Map<UUID, Integer> SHOWN = new HashMap<>();
    private static final Map<UUID, Long> SWUNG_AT = new HashMap<>();

    static double stamina(Player p) {
        return STAMINA.getOrDefault(p.getUUID(), (double) NbConfig.settings.staminaMax);
    }

    private static boolean spend(ServerPlayer p, double amount) {
        double now = stamina(p);
        SPENT_AT.put(p.getUUID(), p.level().getGameTime());
        if (now < amount) {
            STAMINA.put(p.getUUID(), 0.0);
            return false;
        }
        STAMINA.put(p.getUUID(), now - amount);
        return true;
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        NbConfig.Settings s = NbConfig.settings;
        double now = stamina(p);
        long since = p.level().getGameTime() - SPENT_AT.getOrDefault(p.getUUID(), -1000L);
        if (now < s.staminaMax && since >= s.staminaRegenDelayTicks) {
            double regen = s.staminaRegenPerSecond / 20.0 * (blocking(p) ? 0.5 : 1.0);
            now = Math.min(s.staminaMax, now + regen);
            STAMINA.put(p.getUUID(), now);
        }
        int shown = (int) Math.round(now);
        Integer was = SHOWN.put(p.getUUID(), shown);
        if (was == null || was != shown) Net.sendStamina(p, (float) now, s.staminaMax);
    }

    // ---------------------------------------------------------------- swings

    /** Who a swing may hit: monsters, never players, the team's sentries and hounds, guards or shopkeepers. */
    static boolean foe(LivingEntity e) {
        if (!e.isAlive() || e instanceof Player || e instanceof net.minecraft.world.entity.decoration.ArmorStand) return false;
        if (e instanceof ModMobs.Sentry || e instanceof NightBone.TamedHound || e instanceof Keepers.Keeper) return false;
        if (e.getTags().contains(Game.GUARD_TAG)) return false;
        return e instanceof Enemy || e.getPersistentData().getBoolean(Game.WAVE);
    }

    /** The monsters in reach in front, best lined up first. */
    private static List<LivingEntity> inFront(ServerPlayer p, double reach, double arcDegrees) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize();
        double cos = Math.cos(Math.toRadians(arcDegrees / 2));
        List<LivingEntity> out = new ArrayList<>();
        Map<LivingEntity, Double> score = new HashMap<>();
        for (LivingEntity t : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach + 1.5), Melee::foe)) {
            Vec3 mid = t.position().add(0, t.getBbHeight() * 0.5, 0);
            Vec3 to = mid.subtract(eye);
            double dist = to.length() - t.getBbWidth() * 0.5;
            if (dist > reach) continue;
            Vec3 toFlat = new Vec3(to.x, 0, to.z);
            double dot = toFlat.lengthSqr() < 1.0E-4 ? 1 : toFlat.normalize().dot(flat);
            // Right up close everything in front counts; further out, only what is inside the arc.
            if (dot < cos && !(dist < 0.9 && dot > 0)) continue;
            if (!p.hasLineOfSight(t)) continue;
            out.add(t);
            score.put(t, (1 - dot) * 3 + dist);
        }
        out.sort((a, b) -> Double.compare(score.get(a), score.get(b)));
        return out;
    }

    /** A swing from the client: heavy (with how far it was charged, 0..1) or light. */
    static void swing(ServerPlayer p, boolean heavy, float charge) {
        swing(p, heavy, charge, false);
    }

    /** quick: the swipe on V with whatever is in hand, guns too, the knife drawn from the belt (0.98.0: it is always there). */
    static void swing(ServerPlayer p, boolean heavy, float charge, boolean quick) {
        NbConfig.Settings s = NbConfig.settings;
        if (quick ? heavy : !holding(p)) return;
        if (p.isSpectator() || !p.isAlive() || blocking(p)) return;
        long gt = p.level().getGameTime();
        long last = SWUNG_AT.getOrDefault(p.getUUID(), -1000L);
        if (gt - last < Math.max(1, (heavy ? s.heavyHoldTicks : quick ? s.meleeCooldown : s.knifeLightCooldown) - 2)) return;
        SWUNG_AT.put(p.getUUID(), gt);
        if (heavy) Net.sendMeleeAnim(p, MeleeAnims.HEAVY);
        else {
            boolean left = LEFT.contains(p.getUUID());
            if (left) LEFT.remove(p.getUUID());
            else LEFT.add(p.getUUID());
            Net.sendMeleeAnim(p, left ? MeleeAnims.LIGHT_LEFT : MeleeAnims.LIGHT_RIGHT);
        }
        charge = Math.max(0F, Math.min(1F, charge));
        double damage = heavy ? s.knifeHeavyDamageMin + (s.knifeHeavyDamage - s.knifeHeavyDamageMin) * charge : quick ? s.meleeDamage : s.knifeLightDamage;
        int cleave = heavy ? s.knifeHeavyCleave : quick ? s.meleeCleave : s.knifeLightCleave;
        double arc = heavy ? s.knifeHeavyArc : quick ? s.meleeArc : s.knifeLightArc;
        ServerLevel level = p.serverLevel();
        level.playSound(null, p.getX(), p.getY(), p.getZ(), heavy ? SoundEvents.PLAYER_ATTACK_SWEEP : SoundEvents.PLAYER_ATTACK_NODAMAGE,
                SoundSource.PLAYERS, heavy ? 0.9F : 0.6F, heavy ? 0.8F + 0.2F * charge : 1.3F + p.getRandom().nextFloat() * 0.2F);
        WonderFeats.swing(p);
        List<LivingEntity> targets = inFront(p, quick ? s.meleeReach : s.knifeReach, arc);
        int hits = 0;
        double dmg = damage;
        Vec3 look = p.getLookAngle();
        for (LivingEntity t : targets) {
            if (hits >= Math.max(1, cleave)) break;
            DamageSource src = p.damageSources().playerAttack(p);
            t.invulnerableTime = 0;
            swiping = quick;
            striking = true;
            Limbs.knife(p, t, heavy);
            boolean landed;
            try {
                landed = t.hurt(src, (float) dmg);
            } finally {
                swiping = false;
                striking = false;
            }
            if (!landed) continue;
            hits++;
            double kb = heavy ? s.knifeHeavyKnockback * (0.5 + 0.5 * charge) : quick ? s.meleeKnockback : s.knifeLightKnockback;
            if (kb > 0) t.knockback(kb, -look.x, -look.z);
            freeze(t, heavy ? s.hitstopHeavyTicks : s.hitstopLightTicks);
            level.sendParticles(heavy ? ParticleTypes.SWEEP_ATTACK : ParticleTypes.CRIT, t.getX(), t.getY() + t.getBbHeight() * 0.6, t.getZ(),
                    heavy ? 1 : 6, 0.2, 0.2, 0.2, 0.1);
            dmg *= s.cleaveFalloff;
        }
        if (hits > 0) {
            level.playSound(null, p.getX(), p.getY(), p.getZ(), heavy ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_SWEEP,
                    SoundSource.PLAYERS, 0.9F, heavy ? 0.9F : 1.4F);
            Net.sendHitStop(p, heavy ? s.hitstopHeavyTicks : s.hitstopLightTicks, heavy ? 1.0F + 0.3F * hits : 0.5F);
        }
    }

    /** A swipe (or a grenade) is landing: it is the knife's blow, so the gun in hand adds neither its level nor what it does to those it hits. */
    static boolean swiping;
    /** Any blow of the knife is landing (the High Priestess asks). */
    static boolean striking;

    /** Which way the next light slash goes on the body, so the slashes alternate for everyone watching. */
    private static final java.util.Set<UUID> LEFT = new java.util.HashSet<>();

    /** The heavy wind-up began or was dropped: only shown on the player's body, for everyone. */
    static void charge(ServerPlayer p, boolean on) {
        if (on && (!holding(p) || p.isSpectator() || blocking(p))) return;
        Net.sendMeleeAnim(p, on ? MeleeAnims.CHARGE : MeleeAnims.STOP);
    }

    /** A shove while blocking: everything close in front is pushed back and staggered. Costs stamina. */
    static void push(ServerPlayer p) {
        NbConfig.Settings s = NbConfig.settings;
        if (!holding(p) || p.isSpectator()) return;
        long gt = p.level().getGameTime();
        if (gt - SWUNG_AT.getOrDefault(p.getUUID(), -1000L) < s.knifeLightCooldown) return;
        SWUNG_AT.put(p.getUUID(), gt);
        ServerLevel level = p.serverLevel();
        Net.sendMeleeAnim(p, MeleeAnims.SHOVE);
        if (!spend(p, s.pushStaminaCost)) {
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_ATTACK_WEAK, SoundSource.PLAYERS, 0.7F, 0.7F);
            return;
        }
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.8F, 0.7F);
        Vec3 look = p.getLookAngle();
        int n = 0;
        for (LivingEntity t : inFront(p, s.pushRange, s.pushArc)) {
            t.knockback(s.pushKnockback, -look.x, -look.z);
            t.hurtMarked = true;
            freeze(t, s.pushStaggerTicks);
            level.sendParticles(ParticleTypes.CLOUD, t.getX(), t.getY() + 0.8, t.getZ(), 4, 0.2, 0.3, 0.2, 0.02);
            n++;
        }
        if (n > 0) Net.sendHitStop(p, 2, 0.6F);
    }

    // ---------------------------------------------------------------- blocking

    /** A hit on a blocking player from in front costs stamina instead; with too little, the guard breaks. */
    @SubscribeEvent
    public void onAttacked(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !blocking(p)) return;
        NbConfig.Settings s = NbConfig.settings;
        DamageSource src = e.getSource();
        if (src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_SHIELD) || src.getSourcePosition() == null) return;
        Vec3 to = src.getSourcePosition().subtract(p.position());
        Vec3 flat = new Vec3(to.x, 0, to.z);
        Vec3 look = p.getLookAngle();
        Vec3 lookFlat = new Vec3(look.x, 0, look.z).normalize();
        if (flat.lengthSqr() > 1.0E-4 && flat.normalize().dot(lookFlat) < Math.cos(Math.toRadians(s.blockArc / 2))) return;
        ServerLevel level = p.serverLevel();
        double cost = e.getAmount() * s.blockStaminaPerDamage;
        if (spend(p, cost)) {
            e.setCanceled(true);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0F, 0.9F + p.getRandom().nextFloat() * 0.2F);
            Entity by = src.getDirectEntity();
            if (by instanceof LivingEntity le && le.distanceToSqr(p) < 9) {
                le.knockback(0.35, p.getX() - le.getX(), p.getZ() - le.getZ());
                freeze(le, s.hitstopLightTicks);
            }
            Net.sendHitStop(p, 2, 0.4F);
        } else {
            // Guard broken: the hit gets through and the arms drop for a moment.
            p.stopUsingItem();
            p.getCooldowns().addCooldown(p.getMainHandItem().getItem(), s.guardBreakTicks);
            p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, s.guardBreakTicks, 1, false, false));
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1.0F, 1.0F);
            p.displayClientMessage(net.minecraft.network.chat.Component.literal("Guard broken!").withStyle(net.minecraft.ChatFormatting.RED), true);
        }
    }

    // ---------------------------------------------------------------- hit-stop

    /** Monsters frozen in place for an instant after a hit, until this game time. */
    private static final Map<Entity, Long> FROZEN = new java.util.WeakHashMap<>();

    static void freeze(LivingEntity t, int ticks) {
        if (ticks <= 0) return;
        long until = t.level().getGameTime() + ticks;
        FROZEN.merge(t, until, Math::max);
        t.setDeltaMovement(t.getDeltaMovement().multiply(0.3, 1, 0.3));
    }

    @SubscribeEvent
    public void onLivingTick(LivingEvent.LivingTickEvent e) {
        LivingEntity t = e.getEntity();
        if (t.level().isClientSide || FROZEN.isEmpty()) return;
        Long until = FROZEN.get(t);
        if (until == null) return;
        if (t.level().getGameTime() >= until || !t.isAlive()) {
            FROZEN.remove(t);
            return;
        }
        // Held: no step, no swing - but knockback already given carries on next tick.
        e.setCanceled(true);
    }

    static void forget(UUID id) {
        Arsenal.forget(id);
        Vend.forget(id);
        STAMINA.remove(id);
        SPENT_AT.remove(id);
        SHOWN.remove(id);
        SWUNG_AT.remove(id);
    }
}
