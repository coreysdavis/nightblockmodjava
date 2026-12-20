package dev.nightblock;

import dev.nightblock.NbConfig.MobEntry;
import dev.nightblock.NbConfig.Settings;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Special night mobs. Each is an ordinary entity (Nightblock's own, vanilla or modded) with extra behaviour picked by
 * the "ability" field of its entry in mobs.json. Several can be combined with commas ("armored,slam").
 *   bomber  - runs at a player, lights a fuse when close and blows up; shot dead first, it blows up where it stands
 *   wailer  - screams every few seconds, making the mobs around it faster and stronger for a while
 *   armored - shrugs off most damage until its armour has soaked up enough, then the armour breaks off
 *   caller  - keeps raising weak minions; they all drop when it dies
 *   bile    - leaves a poison cloud where it dies
 *   pounce  - leaps at its target from a distance
 *   slam    - winds up, then hits the ground: everyone close by is hurt and thrown back
 */
final class Specials {
    private Specials() {}

    static final String ABILITY = "NbAbility";
    static final String ARMOR = "NbArmor";
    static final String FUSE = "NbFuse";
    static final String NEXT = "NbNext";
    static final String WINDUP = "NbWindup";
    static final String OWNER = "NbOwner";
    static final String DONE = "NbSpent";

    private static final Set<String> hinted = new HashSet<>();
    private static int hintedRun = -1;

    private static String[] parts(String ability) {
        return ability == null || ability.isBlank() ? new String[0] : ability.trim().toLowerCase().split("\\s*,\\s*");
    }

    static void onSpawn(ServerLevel level, GameState gs, Mob mob, MobEntry e) {
        String[] abilities = parts(e.ability);
        if (abilities.length == 0) return;
        CompoundTag d = mob.getPersistentData();
        d.putString(ABILITY, String.join(",", abilities));
        if (hintedRun != gs.run) {
            hintedRun = gs.run;
            hinted.clear();
        }
        for (String a : abilities) {
            d.putLong(NEXT + a, level.getGameTime() + 60 + Game.RNG.nextInt(60));
            if (a.equals("armored")) {
                d.putFloat(ARMOR, (float) (mob.getMaxHealth() * NbConfig.settings.armoredPoolMult));
                if (mob instanceof ModMobs.SpecialZombie z) z.setPlated(true);
            }
            if (!NbConfig.settings.specialHints || !hinted.add(a)) continue;
            String name = e.name == null || e.name.isEmpty() ? "Something new" : (e.boss ? "The " : "A ") + e.name;
            String tip = switch (a) {
                case "bomber" -> name + " is coming. Shoot it before it reaches you - it explodes!";
                case "wailer" -> name + " is out there. Its scream makes the others faster. Find it first!";
                case "armored" -> name + " is coming. Keep shooting until its armour breaks off.";
                case "caller" -> name + " is raising more of them. Take it down and its minions fall with it.";
                case "bile" -> name + " is coming. Do not stand where it dies.";
                case "pounce" -> name + " is hunting. It jumps from far away - keep moving!";
                case "slam" -> name + " smashes the ground. When it glows, back away!";
                case "bridge" -> name + " is laying coffin boards over the void - the horde walks where it builds. Shoot it down!";
                default -> null;
            };
            if (tip != null) Game.broadcast(level, tip, ChatFormatting.GOLD);
        }
    }

    /** Called twice a second during a night. */
    static void tick(ServerLevel level, GameState gs, List<? extends Mob> wave, List<ServerPlayer> targets) {
        long now = level.getGameTime();
        for (Mob m : wave) {
            CompoundTag d = m.getPersistentData();
            if (!d.contains(ABILITY) || !m.isAlive()) continue;
            for (String a : parts(d.getString(ABILITY))) {
                if (m.isAlive() && !m.isRemoved()) ability(level, a, m, d, now, wave, targets);
            }
        }
    }

    private static void ability(ServerLevel level, String a, Mob m, CompoundTag d, long now, List<? extends Mob> wave, List<ServerPlayer> targets) {
        Settings s = NbConfig.settings;
        String nextKey = NEXT + a;
        switch (a) {
            case "bomber" -> {
                int fuse = d.getInt(FUSE);
                if (fuse > 0) {
                    fuse += 10;
                    level.sendParticles(ParticleTypes.FLAME, m.getX(), m.getY() + m.getBbHeight() + 0.2, m.getZ(), 6, 0.15, 0.15, 0.15, 0.01);
                    level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.TNT_PRIMED, SoundSource.HOSTILE, 1.4F, 1.5F);
                    if (fuse > s.bomberFuseTicks) {
                        d.putBoolean(DONE, true);
                        explode(level, m, null);
                        m.discard();
                    } else d.putInt(FUSE, fuse);
                    return;
                }
                level.sendParticles(ParticleTypes.SMOKE, m.getX(), m.getY() + m.getBbHeight() + 0.2, m.getZ(), 2, 0.1, 0.1, 0.1, 0.0);
                double trigger = s.bomberTriggerRange * s.bomberTriggerRange;
                // Stuck at a wall the players built: it goes off there and blows a way through (Placed).
                if (s.bomberBlockRadius > 0 && s.bomberWallFuse && Claw.busy(m) && Placed.near(level, GameState.get(level.getServer()), m.position(), 1.5)) {
                    d.putInt(FUSE, 1);
                    m.setGlowingTag(true);
                    m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, s.bomberFuseTicks + 20, 2, false, false));
                    level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.CREEPER_PRIMED, SoundSource.HOSTILE, 1.6F, 0.8F);
                    return;
                }
                for (ServerPlayer p : targets) {
                    if (p.distanceToSqr(m) > trigger) continue;
                    d.putInt(FUSE, 1);
                    m.setGlowingTag(true);
                    m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, s.bomberFuseTicks + 20, 2, false, false));
                    level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.CREEPER_PRIMED, SoundSource.HOSTILE, 1.6F, 0.8F);
                    return;
                }
            }
            case "wailer" -> {
                if (now < d.getLong(nextKey) || targets.isEmpty()) return;
                d.putLong(nextKey, now + s.wailerIntervalTicks);
                level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.0F, 1.7F);
                level.sendParticles(ParticleTypes.SONIC_BOOM, m.getX(), m.getY() + m.getBbHeight() * 0.8, m.getZ(), 1, 0, 0, 0, 0);
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
                double r2 = s.wailerRadius * s.wailerRadius;
                for (Mob o : wave) {
                    if (o == m || !o.isAlive() || o.distanceToSqr(m) > r2) continue;
                    Movement.hurry(o, s.wailerBuffTicks);
                    o.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, s.wailerBuffTicks, 0, false, true));
                    level.sendParticles(ParticleTypes.ANGRY_VILLAGER, o.getX(), o.getY() + o.getBbHeight() + 0.2, o.getZ(), 1, 0, 0, 0, 0);
                }
            }
            case "caller" -> {
                if (now < d.getLong(nextKey) || targets.isEmpty()) return;
                d.putLong(nextKey, now + s.callerIntervalTicks);
                int mine = 0;
                for (Mob o : wave) {
                    CompoundTag od = o.getPersistentData();
                    if (o.isAlive() && od.hasUUID(OWNER) && od.getUUID(OWNER).equals(m.getUUID())) mine++;
                }
                int room = Math.min(s.callerMinionsPerCall, s.callerMaxMinions - mine);
                if (room <= 0) return;
                level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.HOSTILE, 1.6F, 0.8F);
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 60, 0, false, false));
                for (int i = 0; i < room; i++) raise(level, m);
            }
            case "pounce" -> {
                LivingEntity t = m.getTarget();
                if (now < d.getLong(nextKey) || t == null || !m.onGround()) return;
                double dist = m.distanceTo(t);
                if (dist < s.pounceMinRange || dist > s.pounceMaxRange || !m.hasLineOfSight(t)) return;
                d.putLong(nextKey, now + s.pounceIntervalTicks + Game.RNG.nextInt(30));
                Vec3 dir = new Vec3(t.getX() - m.getX(), 0, t.getZ() - m.getZ()).normalize();
                double power = Math.min(1.15, 0.35 + dist * 0.07);
                m.setDeltaMovement(dir.x * power, 0.42, dir.z * power);
                m.hasImpulse = true;
                level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.SPIDER_AMBIENT, SoundSource.HOSTILE, 1.4F, 1.8F);
            }
            case "slam" -> {
                int wind = d.getInt(WINDUP);
                if (wind > 0) {
                    wind += 10;
                    level.sendParticles(ParticleTypes.CRIT, m.getX(), m.getY() + 0.2, m.getZ(), 30, s.slamRadius * 0.5, 0.1, s.slamRadius * 0.5, 0.05);
                    if (wind <= s.slamWindupTicks) {
                        d.putInt(WINDUP, wind);
                        return;
                    }
                    d.putInt(WINDUP, 0);
                    d.putLong(nextKey, now + s.slamIntervalTicks);
                    slam(level, m);
                    return;
                }
                if (now < d.getLong(nextKey)) return;
                double near = (s.slamRadius - 0.5) * (s.slamRadius - 0.5);
                for (ServerPlayer p : targets) {
                    if (p.distanceToSqr(m) > near) continue;
                    d.putInt(WINDUP, 1);
                    m.addEffect(new MobEffectInstance(MobEffects.GLOWING, s.slamWindupTicks + 10, 0, false, false));
                    m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, s.slamWindupTicks + 5, 5, false, false));
                    level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.RAVAGER_ROAR, SoundSource.HOSTILE, 2.0F, 0.6F);
                    return;
                }
            }
            case "bile" -> level.sendParticles(ParticleTypes.ITEM_SLIME, m.getX(), m.getY() + m.getBbHeight() * 0.6, m.getZ(), 2, 0.2, 0.3, 0.2, 0.0);
            default -> { }
        }
    }

    private static void slam(ServerLevel level, Mob m) {
        Settings s = NbConfig.settings;
        Vec3 c = m.position();
        double r = Math.max(1.5, s.slamRadius);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.6F, 0.6F);
        level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.3, c.z, 8, r * 0.5, 0.1, r * 0.5, 0.0);
        level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + 0.2, c.z, 40, r * 0.5, 0.1, r * 0.5, 0.03);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, new AABB(c, c).inflate(r, 2.5, r), x -> x.isAlive() && !x.isSpectator() && !x.isCreative())) {
            double dist = p.position().distanceTo(c);
            if (dist > r) continue;
            Movement.direct(() -> p.hurt(level.damageSources().mobAttack(m), (float) s.slamDamage));   // the slam was its own warning
            Vec3 push = p.position().subtract(c);
            push = push.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : push.normalize();
            p.push(push.x * s.slamKnockback, 0.45, push.z * s.slamKnockback);
            p.hurtMarked = true;
        }
    }

    private static void raise(ServerLevel level, Mob caller) {
        Zombie z = ModMobs.RISEN.get().create(level);
        if (z == null) return;
        BlockPos spot = caller.blockPosition();
        for (int tries = 0; tries < 8; tries++) {
            BlockPos c = caller.blockPosition().offset(Game.RNG.nextInt(5) - 2, 0, Game.RNG.nextInt(5) - 2);
            if (!level.getBlockState(c.below()).getCollisionShape(level, c.below()).isEmpty()
                    && level.getBlockState(c).getCollisionShape(level, c).isEmpty()
                    && level.getBlockState(c.above()).getCollisionShape(level, c.above()).isEmpty()) {
                spot = c;
                break;
            }
        }
        z.moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, Game.RNG.nextFloat() * 360F, 0);
        AttributeInstance hp = z.getAttribute(Attributes.MAX_HEALTH);
        if (hp != null) hp.setBaseValue(Math.max(4.0, hp.getBaseValue() * NbConfig.settings.callerMinionHealth));
        AttributeInstance follow = z.getAttribute(Attributes.FOLLOW_RANGE);
        if (follow != null) follow.setBaseValue(64.0);
        z.setHealth(z.getMaxHealth());
        z.setPersistenceRequired();
        z.setCanPickUpLoot(false);
        CompoundTag d = z.getPersistentData();
        d.putBoolean(Game.WAVE, true);
        d.putInt(Game.EMERALDS, 0);
        d.putUUID(OWNER, caller.getUUID());
        z.addTag(Game.WAVE_TAG);
        z.setCustomName(Component.literal("Risen").withStyle(ChatFormatting.GRAY));
        level.addFreshEntity(z);
        z.setTarget(caller.getTarget());
        level.sendParticles(ParticleTypes.SOUL, spot.getX() + 0.5, spot.getY() + 0.6, spot.getZ() + 0.5, 20, 0.3, 0.5, 0.3, 0.03);
    }

    /** Lets armour soak damage. Returns the damage that gets through. */
    static float onHurt(Mob m, DamageSource src, float amount) {
        CompoundTag d = m.getPersistentData();
        if (amount <= 0 || !d.contains(ARMOR) || src.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return amount;
        float pool = d.getFloat(ARMOR);
        if (pool <= 0 || !(m.level() instanceof ServerLevel level)) return amount;
        pool -= amount;
        if (pool > 0) {
            d.putFloat(ARMOR, pool);
            level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.HOSTILE, 0.8F, 1.3F);
            level.sendParticles(ParticleTypes.CRIT, m.getX(), m.getY() + m.getBbHeight() * 0.6, m.getZ(), 6, 0.3, 0.4, 0.3, 0.1);
            return (float) (amount * (1.0 - NbConfig.settings.armoredReduction));
        }
        d.putFloat(ARMOR, 0F);
        if (m instanceof ModMobs.SpecialZombie z) z.setPlated(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot.getType() == EquipmentSlot.Type.ARMOR) m.setItemSlot(slot, ItemStack.EMPTY);
        }
        level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.ANVIL_DESTROY, SoundSource.HOSTILE, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.CRIT, m.getX(), m.getY() + m.getBbHeight() * 0.6, m.getZ(), 40, 0.4, 0.6, 0.4, 0.4);
        return amount;
    }

    static void onDeath(Mob m, DamageSource src) {
        if (Game.purging || !(m.level() instanceof ServerLevel level)) return;
        CompoundTag d = m.getPersistentData();
        if (!d.contains(ABILITY) || d.getBoolean(DONE)) return;
        d.putBoolean(DONE, true);
        Settings s = NbConfig.settings;
        for (String a : parts(d.getString(ABILITY))) {
            switch (a) {
                case "bomber" -> explode(level, m, src.getEntity() instanceof ServerPlayer sp ? sp : m.getKillCredit() instanceof ServerPlayer kc ? kc : null);
                case "bile" -> {
                    AreaEffectCloud cloud = new AreaEffectCloud(level, m.getX(), m.getY(), m.getZ());
                    cloud.setRadius(s.bileCloudRadius);
                    cloud.setRadiusPerTick(0F);
                    cloud.setWaitTime(10);
                    cloud.setDuration(s.bileCloudTicks);
                    cloud.setFixedColor(0x5CA02C);
                    cloud.addEffect(new MobEffectInstance(MobEffects.POISON, 80, 0));
                    level.addFreshEntity(cloud);
                    level.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.HOSTILE, 1.5F, 0.6F);
                }
                case "caller" -> {
                    boolean was = Game.purging;
                    Game.purging = true;
                    try {
                        for (Mob o : Game.waveMobs(level)) {
                            CompoundTag od = o.getPersistentData();
                            if (o == m || !od.hasUUID(OWNER) || !od.getUUID(OWNER).equals(m.getUUID())) continue;
                            level.sendParticles(ParticleTypes.SOUL, o.getX(), o.getY() + 1.0, o.getZ(), 12, 0.3, 0.5, 0.3, 0.03);
                            o.hurt(level.damageSources().magic(), Float.MAX_VALUE);
                        }
                    } finally {
                        Game.purging = was;
                    }
                }
                default -> { }
            }
        }
    }

    /**
     * A bomber going off. No blocks are touched. If a player killed it, the blast is theirs: it hits the other
     * mobs hard, pays out for them, and players only catch half of it.
     */
    private static void explode(ServerLevel level, Mob m, ServerPlayer killer) {
        Settings s = NbConfig.settings;
        Vec3 c = m.position();
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1.0, c.z, 1, 0, 0, 0, 0);
        level.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 2.0F, 1.0F);
        double r = Math.max(1.0, s.bomberRadius);
        if (s.bomberBlockRadius > 0) Placed.blast(level, c.add(0, 0.5, 0), s.bomberBlockRadius);
        for (LivingEntity le : level.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r), x -> x.isAlive() && x != m)) {
            double dist = le.position().distanceTo(c);
            if (dist > r) continue;
            float dmg = (float) (s.bomberDamage * (1.0 - 0.7 * dist / r));
            if (le instanceof ServerPlayer p) {
                if (p.isSpectator() || p.isCreative()) continue;
                p.hurt(level.damageSources().explosion(m, m), killer != null ? dmg * 0.5F : dmg);
            } else if (le.getPersistentData().getBoolean(Game.WAVE)) {
                le.hurt(killer != null ? level.damageSources().playerAttack(killer) : level.damageSources().explosion(null, null),
                        dmg * (float) s.bomberMobDamageMult);
            } else continue;
            Vec3 push = le.position().subtract(c);
            if (push.lengthSqr() > 1.0E-4) {
                push = push.normalize().scale(0.6 * (1.0 - dist / r));
                le.push(push.x, 0.25, push.z);
                le.hurtMarked = true;
            }
        }
    }
}
