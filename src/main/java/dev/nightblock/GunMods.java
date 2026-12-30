package dev.nightblock;

import dev.nightblock.NbConfig.Settings;
import dev.nightblock.NbConfig.UpgradeDef;
import dev.nightblock.NbConfig.WeaponDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Gun workshops (one-time installs on one gun, stored on the gun like its upgrade level) and the relic stands
 * (one permanent shard upgrade each).
 *  - Stockpile: a bigger ammo reserve.
 *  - Ember Forge: monsters it hits burn for a few seconds. The mod deals the burn itself; nothing is set on fire,
 *    because a burning zombie sets whoever it hits alight.
 *  - Tempest Coil: each hit arcs to the nearest other monster for part of the damage.
 */
final class GunMods {
    private GunMods() {}

    static final String STOCKPILE = "stockpile", EMBER = "ember", TEMPEST = "tempest";
    private static final String BURN = "nightblock_burn";

    static String tag(String mod) {
        return switch (mod) {
            case STOCKPILE -> "NbStockpile";
            case EMBER -> "NbEmber";
            default -> "NbTempest";
        };
    }

    static boolean has(ItemStack st, String mod) {
        return st.hasTag() && st.getTag().getBoolean(tag(mod));
    }

    static String name(String mod) {
        return switch (mod) {
            case STOCKPILE -> "Stockpile";
            case EMBER -> "Ember Forge";
            default -> "Tempest Coil";
        };
    }

    static String desc(String mod) {
        Settings s = NbConfig.settings;
        return switch (mod) {
            case STOCKPILE -> "Carries " + Math.round(s.stockpileMult * 100 - 100) + "% more spare ammo.";
            case EMBER -> "Monsters it hits burn for " + s.emberSeconds + " seconds.";
            default -> "Each hit arcs to another monster nearby.";
        };
    }

    private static int cost(String mod) {
        Settings s = NbConfig.settings;
        return switch (mod) {
            case STOCKPILE -> s.stockpileCost;
            case EMBER -> s.emberCost;
            default -> s.tempestCost;
        };
    }

    /** Reserve ammo for a gun, counting Stockpile. */
    static int reserve(ItemStack st, WeaponDef def) {
        NbConfig.WonderDef w = Wonders.of(st);
        int base = w != null ? w.reserve : def.reserveAmmo;
        return has(st, STOCKPILE) ? (int) Math.round(base * NbConfig.settings.stockpileMult) : base;
    }

    // ------------------------------------------------------------------ workshop menu

    /** A workshop: hold a gun and use it; it is fitted at once if you can pay. */
    static void workshop(ServerPlayer p, String mod) {
        ItemStack held = p.getMainHandItem();
        WeaponDef def = Weapons.of(held);
        if (def == null) {
            Machines.refuse(p, "Hold the gun you want to fit and press F (interact) on the " + name(mod) + ".");
            return;
        }
        if (has(held, mod)) {
            Machines.refuse(p, "Your " + def.name + " already has " + name(mod) + ".");
            return;
        }
        if (Game.emeralds(p) < cost(mod) && !p.isCreative()) {
            Machines.refuse(p, name(mod) + " costs " + cost(mod) + " emeralds. You have " + Game.emeralds(p) + ".");
            return;
        }
        if (!Hold.ready(p, held.copy())) return;                              // 0.181.1: held F, as the other machines
        if (!Game.pay(p, cost(mod))) {
            Machines.refuse(p, name(mod) + " costs " + cost(mod) + " emeralds. You have " + Game.emeralds(p) + ".");
            return;
        }
        held.getOrCreateTag().putBoolean(tag(mod), true);
        if (mod.equals(STOCKPILE)) Weapons.refill(held);
        Sfx.to(p, "workshop_buy", 1.0F, 0.9F);
        Game.tell(p, name(mod) + " fitted to your " + def.name + ". " + desc(mod), ChatFormatting.GREEN);
    }

    /** What the workshop would do to the gun in hand (the action-bar hint). */
    static String hint(String mod, ItemStack held, WeaponDef def) {
        if (def == null) return name(mod) + ": hold a gun and press F (interact). " + desc(mod);
        if (has(held, mod)) return "Your " + def.name + " already has " + name(mod);
        return name(mod) + " for your " + def.name + ": " + cost(mod) + " emeralds, press F. " + desc(mod);
    }

    // ------------------------------------------------------------------ relic stands

    /** A star stand: use it and, if you have the stars, its upgrade goes up one level at once. No menu. */
    static void relic(ServerPlayer p, String id) {
        UpgradeDef def = NbConfig.settings.metaUpgrades.get(id);
        if (def == null) {
            Game.tell(p, "This stand is empty. (No upgrade \"" + id + "\" in settings.json.)", ChatFormatting.GRAY);
            return;
        }
        Profiles.Profile pr = Profiles.get(p);
        int lvl = pr.level(id);
        if (lvl >= def.maxLevel) {
            Machines.refuse(p, def.name + " is fully upgraded (" + lvl + "/" + def.maxLevel + ").");
            return;
        }
        int cost = def.cost(lvl);
        if (pr.shards < cost && !p.isCreative()) {
            Machines.refuse(p, def.name + " level " + (lvl + 1) + " costs " + cost + " stars. You have " + pr.shards + ".");
            return;
        }
        if (!Hold.ready(p, Gui.icon(def.icon, def.name))) return;            // 0.181.1: held F, with its ring, as the other machines
        if (!Menus.buyMeta(p, id)) {
            Machines.refuse(p, def.name + " level " + (lvl + 1) + " costs " + cost + " stars. You have " + pr.shards + ".");
            return;
        }
        Game.tell(p, def.name + " is now " + (lvl + 1) + "/" + def.maxLevel + ": " + def.desc + ". Kept forever. " + Profiles.get(p).shards + (Profiles.get(p).shards == 1 ? " star left." : " stars left."),
                ChatFormatting.LIGHT_PURPLE);
        if (p.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 20, 0.4, 0.5, 0.4, 0.05);
        }
    }

    /** 0.181.1: looking at a star stand or a workshop, the ring of what holding F gets (Machines.ring). */
    static void ring(ServerPlayer p, String kind, ItemStack held) {
        if (kind.startsWith("relic:")) {
            UpgradeDef def = NbConfig.settings.metaUpgrades.get(kind.substring(6));
            if (def == null) return;
            Profiles.Profile pr = Profiles.get(p);
            int lvl = pr.level(kind.substring(6));
            if (lvl < def.maxLevel) Hold.look(p, Gui.icon(def.icon, def.name), pr.shards >= def.cost(lvl));
        } else if (kind.startsWith("workshop:")) {
            String mod = kind.substring(9);
            if (Weapons.of(held) != null && !has(held, mod)) Hold.look(p, held.copy(), cost(mod));
        }
    }

    // ------------------------------------------------------------------ effects

    private static boolean arcing;

    /** A player hit a wave monster: Ember and Tempest from the gun in their hand. */
    static void onHit(ServerPlayer attacker, Mob target, float amount) {
        ItemStack gun = attacker.getMainHandItem();
        if (Weapons.of(gun) == null || arcing) return;
        Settings s = NbConfig.settings;
        if (has(gun, EMBER)) target.getPersistentData().putInt(BURN, s.emberSeconds);
        if (has(gun, TEMPEST) && target.level() instanceof ServerLevel level) {
            Mob next = null;
            double best = s.tempestRange * s.tempestRange;
            for (Mob m : Game.waveMobs(level)) {
                if (m == target || !m.isAlive()) continue;
                double d = m.distanceToSqr(target);
                if (d < best) {
                    best = d;
                    next = m;
                }
            }
            if (next == null) return;
            arcing = true;
            try {
                next.invulnerableTime = 0;
                next.hurt(level.damageSources().playerAttack(attacker), (float) (amount * s.tempestFraction));
            } finally {
                arcing = false;
            }
            double sx = target.getX(), sy = target.getY() + target.getBbHeight() * 0.6, sz = target.getZ();
            double ex = next.getX(), ey = next.getY() + next.getBbHeight() * 0.6, ez = next.getZ();
            for (int i = 0; i <= 10; i++) {
                double t = i / 10.0;
                level.sendParticles(ParticleTypes.ELECTRIC_SPARK, sx + (ex - sx) * t, sy + (ey - sy) * t, sz + (ez - sz) * t, 1, 0.05, 0.05, 0.05, 0);
            }
            level.playSound(null, next.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.3F, 1.8F);
        }
    }

    /** Every 20 ticks: burning monsters take their burn damage. */
    static void tick(ServerLevel level) {
        if (level.getGameTime() % 20 != 0) return;
        for (Mob m : Game.waveMobs(level)) {
            CompoundTag t = m.getPersistentData();
            int left = t.getInt(BURN);
            if (left <= 0 || !m.isAlive()) continue;
            t.putInt(BURN, left - 1);
            m.invulnerableTime = 0;
            m.hurt(level.damageSources().magic(), NbConfig.settings.emberDamage);
            level.sendParticles(ParticleTypes.FLAME, m.getX(), m.getY() + m.getBbHeight() * 0.5, m.getZ(), 8, m.getBbWidth() * 0.4, m.getBbHeight() * 0.3, m.getBbWidth() * 0.4, 0.01);
        }
    }
}
