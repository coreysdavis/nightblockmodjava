package dev.nightblock;

import dev.nightblock.NbConfig.MobEntry;
import dev.nightblock.NbConfig.Settings;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.registries.ForgeRegistries;

import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * The rules that make a night something you run through rather than stand in (docs/movement.md has the reasoning).
 *   swing   - a monster's hit is a wind-up first; it only lands if you are still in reach when the wind-up ends
 *   hit cap - no ordinary hit takes more than its role's share of a player's health, whatever the monster carries
 *   pace    - how fast a monster really covers ground, in blocks a second, against a player's 4.32 walk and 5.61 sprint
 *   audit   - every monster on the roster measured against the rules (/nb mobs audit)
 */
final class Movement {
    private Movement() {}

    /** A player's ground speeds in blocks a second (speed attribute 0.1; sprinting is 1.3 times that). */
    static final double WALK = 4.317, SPRINT = 5.612;
    /** Nothing on legs should keep up a pace above this unless it is a fragile chaser (see audit). */
    static final double RUNNER_MAX = SPRINT * 0.95;
    /** A chaser may outrun a sprint only if it dies this fast and hits this softly. */
    static final double CHASER_SECONDS = 1.5, CHASER_HIT = 3.0;

    /**
     * Blocks a second for a walking mob. A mob's speed attribute counts twice (it is both how hard it pushes and how
     * much of that push it uses), so pace goes with the square: a zombie's 0.23 is 2.3 blocks a second, and a quarter
     * more attribute is over half as fast again.
     */
    static double pace(double attribute) {
        return WALK / 0.1 * attribute * attribute;
    }

    /** Does it fight from afar as it is now? A skeleton with a sword, or with an arm off, does not (0.165.0). */
    static boolean shoots(Mob mob) {
        if (mob instanceof net.minecraft.world.entity.monster.Witch) return (Limbs.mask(mob) & Limbs.ARMS) != Limbs.ARMS;
        return mob instanceof net.minecraft.world.entity.monster.RangedAttackMob && (!(mob instanceof AbstractSkeleton || mob instanceof net.minecraft.world.entity.monster.Pillager) || mob.getMainHandItem().getItem() instanceof ProjectileWeaponItem);
    }

    /** How much faster than its attribute a vanilla mob chases (the speed its attack goal asks for). */
    static double chaseFactor(Mob mob) {
        return mob instanceof AbstractSkeleton ? 1.2 : 1.0;
    }

    // ================================================================ the swing

    private record Pending(UUID player, long due, double reachSq, DamageSource source, float amount) {}

    private static final Map<UUID, Pending> swings = new HashMap<>();
    private static boolean landing;

    static void reset() {
        swings.clear();
    }

    /** A hit that is its own warning already (a slam, a blast) goes straight through. */
    static void direct(Runnable hit) {
        boolean was = landing;
        landing = true;
        try {
            hit.run();
        } finally {
            landing = was;
        }
    }

    /**
     * A night monster has just reached a player with its hit. Returns true when that hit is held back and becomes
     * the start of a swing instead.
     */
    static boolean windUp(ServerPlayer p, DamageSource src, float amount) {
        Settings s = NbConfig.settings;
        if (landing || s.swingWindupTicks <= 0) return false;
        if (!(src.getEntity() instanceof Mob m) || src.getDirectEntity() != m) return false;
        if (m instanceof Guardians.Guardian) return false;   // 0.188.0: his blows are marked on the floor, and land when they say
        if (!src.is(DamageTypes.MOB_ATTACK) && !src.is(DamageTypes.MOB_ATTACK_NO_AGGRO)) return false;
        if (!m.getPersistentData().getBoolean(Game.WAVE) || !(m.level() instanceof ServerLevel level)) return false;
        if (swings.containsKey(m.getUUID())) return true;
        int ticks = s.swingWindupTicks + (int) Math.round(Game.assist(p) * s.assistSwingTicksPerLevel);
        double reach = m.distanceTo(p) + Math.max(0.0, s.swingGrace);
        swings.put(m.getUUID(), new Pending(p.getUUID(), level.getGameTime() + ticks, reach * reach, src, amount));
        return true;
    }

    /** Every tick: swings whose wind-up is over land if the player is still there, and cut air if not. */
    static void tick(ServerLevel level) {
        if (swings.isEmpty()) return;
        long now = level.getGameTime();
        List<Map.Entry<UUID, Pending>> due = null;
        for (Iterator<Map.Entry<UUID, Pending>> it = swings.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<UUID, Pending> en = it.next();
            if (now < en.getValue().due) continue;
            it.remove();
            if (due == null) due = new ArrayList<>();
            due.add(en);
        }
        if (due == null) return;
        for (Map.Entry<UUID, Pending> en : due) {
            Pending sw = en.getValue();
            if (!(level.getEntity(en.getKey()) instanceof Mob m) || !m.isAlive()) continue;
            if (!(level.getPlayerByUUID(sw.player) instanceof ServerPlayer p) || !p.isAlive() || p.isSpectator()) continue;
            m.swing(InteractionHand.MAIN_HAND);
            if (m.distanceToSqr(p) > sw.reachSq) {
                level.playSound(null, m.getX(), m.getY() + m.getBbHeight() * 0.6, m.getZ(), SoundEvents.PLAYER_ATTACK_NODAMAGE, SoundSource.HOSTILE, 0.9F, 0.7F);
                continue;
            }
            direct(() -> {
                if (m.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)) m.doHurtTarget(p);
                else p.hurt(sw.source, sw.amount);
            });
        }
    }

    // ================================================================ the hit cap

    /** The most one ordinary hit of this night monster may take from a player tonight; 0 for no cap. */
    static float hitCap(Mob m, int night) {
        Settings s = NbConfig.settings;
        if (!s.hitCap) return 0F;
        CompoundTag d = m.getPersistentData();
        double base = d.getBoolean(Game.BOSS) ? s.planBossMaxHit : d.getBoolean(Game.SPECIAL) ? s.planSpecialMaxHit : s.planCommonMaxHit;
        return (float) (base * (1.0 + s.damagePerRound * Math.max(0, night - 1)));
    }

    /** Applies the cap to a melee hit on a player. */
    static float capHit(DamageSource src, float amount, int night) {
        if (!(src.getEntity() instanceof Mob m) || src.getDirectEntity() != m) return amount;
        if (!src.is(DamageTypes.MOB_ATTACK) && !src.is(DamageTypes.MOB_ATTACK_NO_AGGRO)) return amount;
        if (!m.getPersistentData().getBoolean(Game.WAVE)) return amount;
        float cap = hitCap(m, night);
        return cap > 0 && amount > cap ? cap : amount;
    }

    // ================================================================ the scream

    /**
     * A Wailer's scream makes the others faster, but never faster than a player can run from: the strongest of
     * Speed II and Speed I that keeps this one under the runner's pace, or no speed at all.
     */
    static void hurry(Mob o, int ticks) {
        if (o instanceof FlyingMob || !o.getAttributes().hasAttribute(Attributes.MOVEMENT_SPEED)) return;
        double now = o.getAttributeValue(Attributes.MOVEMENT_SPEED) * chaseFactor(o);
        if (o.hasEffect(MobEffects.MOVEMENT_SPEED)) return;   // already counted in "now"; it is refreshed when it runs out
        for (int amp = 1; amp >= 0; amp--) {
            if (pace(now * (1.0 + 0.2 * (amp + 1))) > NbConfig.settings.wailerMaxPace) continue;
            o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, amp, false, true));
            return;
        }
    }

    // ================================================================ the audit

    static final class Row {
        MobEntry entry;
        String label = "", role = "", note = "";
        double health, hit, pace;
        int night;
        boolean ranged, flying, built;
        List<String> fails = new ArrayList<>();
        List<String> watch = new ArrayList<>();
    }

    /** Builds one roster monster as a night would (without putting it in the world) and reads its real numbers. */
    static Row measure(ServerLevel level, MobEntry e) {
        Settings s = NbConfig.settings;
        Row r = new Row();
        r.entry = e;
        r.night = Math.max(1, e.minRound);
        r.role = e.boss ? "boss" : e.pack ? "pack" : e.special ? "special" : "common";
        r.label = (e.name == null || e.name.isEmpty() ? e.entity : e.name) + (e.zone == null || e.zone.isEmpty() ? "" : " [" + e.zone + "]");
        ResourceLocation rl = ResourceLocation.tryParse(e.entity == null ? "" : e.entity);
        EntityType<?> type = rl == null || !ForgeRegistries.ENTITY_TYPES.containsKey(rl) ? null : ForgeRegistries.ENTITY_TYPES.getValue(rl);
        if (type == null) {
            r.note = "not installed";
            return r;
        }
        Entity ent;
        try {
            ent = type.create(level);
        } catch (Throwable t) {
            r.note = "could not be created";
            return r;
        }
        if (!(ent instanceof Mob mob)) {
            if (ent != null) ent.discard();
            r.note = "not a mob";
            return r;
        }
        try {
            mob.moveTo(0.5, level.getMinBuildHeight() - 32, 0.5, 0, 0);
            SpawnGroupData group = mob instanceof Zombie ? new Zombie.ZombieGroupData(e.baby, false) : null;
            try {
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.EVENT, group, null);
            } catch (Throwable ignored) {
                // some mobs want a real place to stand; their bare numbers will do
            }
            mob.setBaby(e.baby);
            if (e.nbt != null && !e.nbt.isEmpty()) {
                try {
                    CompoundTag full = mob.saveWithoutId(new CompoundTag());
                    full.merge(TagParser.parseTag(e.nbt));
                    mob.load(full);
                } catch (Exception ignored) {
                }
            }
            double nightHealth = 1 + s.healthPerRound * (r.night - 1), nightDamage = 1 + s.damagePerRound * (r.night - 1);
            r.health = mob.getMaxHealth() * (e.healthMult > 0 ? e.healthMult : 1.0) * nightHealth;
            r.flying = mob instanceof FlyingMob || mob.isNoGravity();
            // A skeleton with a sword or a drowned with bare hands is a melee monster, whatever its class can do.
            boolean armed = mob.getMainHandItem().getItem() instanceof ProjectileWeaponItem || mob.getMainHandItem().getItem() instanceof TridentItem;
            r.ranged = mob instanceof RangedAttackMob && (armed || !(mob instanceof AbstractSkeleton || mob instanceof Drowned));
            if (mob.getAttributes().hasAttribute(Attributes.MOVEMENT_SPEED)) {
                // The entry's multiplier goes on the base value, under the mob's own modifiers (a baby's half again).
                double total = mob.getAttributeValue(Attributes.MOVEMENT_SPEED);
                double mult = e.speedMult > 0 ? e.speedMult : 1.0;
                r.pace = pace(total * mult * (r.ranged ? 1.0 : chaseFactor(mob)));
            }
            if (mob.getAttributes().hasAttribute(Attributes.ATTACK_DAMAGE)) {
                double held = 0;
                for (AttributeModifier mod : mob.getMainHandItem().getAttributeModifiers(EquipmentSlot.MAINHAND).get(Attributes.ATTACK_DAMAGE)) {
                    if (mod.getOperation() == AttributeModifier.Operation.ADDITION) held += mod.getAmount();
                }
                // As a night does it: the multipliers scale what the mob has of its own, and what it holds comes on top.
                r.hit = mob.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) * (e.damageMult > 0 ? e.damageMult : 1.0) * nightDamage + held;
            }
            r.built = true;
        } finally {
            for (Entity rider : new ArrayList<>(mob.getPassengers())) rider.discard();
            mob.discard();
        }
        judge(r);
        return r;
    }

    private static void judge(Row r) {
        Settings s = NbConfig.settings;
        MobEntry e = r.entry;
        double cap = (e.boss ? s.planBossMaxHit : e.special ? s.planSpecialMaxHit : s.planCommonMaxHit) * (1.0 + s.damagePerRound * (r.night - 1));
        double seconds = r.health / Balance.firepower(r.night);
        if (!r.flying && r.pace > RUNNER_MAX) {
            boolean fragile = seconds <= CHASER_SECONDS && Math.min(r.hit, cap) <= CHASER_HIT;
            if (!fragile) r.fails.add(String.format(Locale.ROOT, "outruns a sprint (%.1f > %.1f) without being a fragile chaser", r.pace, RUNNER_MAX));
            else r.watch.add("chaser: faster than a sprint, but dies in " + String.format(Locale.ROOT, "%.1f s", seconds));
        }
        if (!r.flying && !e.special && !e.boss && !e.pack && r.night <= 2 && r.pace > WALK) {
            r.fails.add(String.format(Locale.ROOT, "a common monster of the first nights faster than a walk (%.1f > %.1f)", r.pace, WALK));
        }
        if (!r.ranged && r.hit > cap + 0.05) {
            if (s.hitCap) r.watch.add(String.format(Locale.ROOT, "its %.1f hit is held to the %.1f cap", r.hit, cap));
            else r.fails.add(String.format(Locale.ROOT, "hits for %.1f, over the %.1f cap, and hitCap is off", r.hit, cap));
        }
        if (!r.ranged && s.swingWindupTicks <= 0) r.fails.add("swingWindupTicks is 0: its hit cannot be dodged");
        if (r.ranged) r.watch.add("ranged: check by eye that a strafing player is missed");
        String ability = e.ability == null ? "" : e.ability;
        if (ability.contains("bomber") && s.bomberFuseTicks < 20) r.fails.add("bomber fuse under a second");
        if (ability.contains("slam") && s.slamWindupTicks < 20) r.fails.add("slam wind-up under a second");
    }

    private static String tier(Row r) {
        if (r.flying) return "flies";
        return r.pace < 3.0 ? "shambler" : r.pace <= WALK ? "walker" : r.pace <= RUNNER_MAX ? "runner" : "chaser";
    }

    /** The whole roster against the rules; also saved as config/nightblock/movement-audit.txt. */
    static List<String> audit(ServerLevel level) {
        Settings s = NbConfig.settings;
        List<String> out = new ArrayList<>();
        out.add(String.format(Locale.ROOT, "Player: walk %.2f, sprint %.2f blocks/s (backwards is a walk). Runner limit %.2f. Swing wind-up %d ticks, grace %.2f blocks. Hit caps %.0f/%.0f/%.0f (common/special/boss), %s.",
                WALK, SPRINT, RUNNER_MAX, s.swingWindupTicks, s.swingGrace, s.planCommonMaxHit, s.planSpecialMaxHit, s.planBossMaxHit, s.hitCap ? "enforced" : "NOT enforced"));
        out.add(String.format(Locale.ROOT, "%-34s %-8s %5s %7s %6s %6s  %-9s %s", "monster", "role", "night", "health", "hit", "pace", "tier", "verdict"));
        int fails = 0, missing = 0;
        for (MobEntry e : NbConfig.mobs) {
            if (e == null || e.weight <= 0) continue;
            Row r = measure(level, e);
            if (!r.built) {
                missing++;
                continue;
            }
            String verdict = r.fails.isEmpty() ? "ok" : "FAIL: " + String.join("; ", r.fails);
            if (!r.watch.isEmpty()) verdict += " (" + String.join("; ", r.watch) + ")";
            if (!r.fails.isEmpty()) fails++;
            out.add(String.format(Locale.ROOT, "%-34s %-8s %5d %7.1f %6s %6.2f  %-9s %s", r.label.length() > 34 ? r.label.substring(0, 34) : r.label,
                    r.role, r.night, r.health, r.ranged && r.hit <= 0 ? "ranged" : String.format(Locale.ROOT, "%.1f", r.hit), r.pace, tier(r), verdict));
        }
        out.add(fails + " failing" + (missing > 0 ? ", " + missing + " skipped (their mod is not installed)" : "") + ".");
        try {
            Files.write(NbConfig.dir().resolve("movement-audit.txt"), out);
        } catch (Exception ex) {
            Nightblock.LOG.warn("Could not save the movement audit", ex);
        }
        return out;
    }
}
