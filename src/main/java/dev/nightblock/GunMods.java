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

    private static String name(String mod) {
        return switch (mod) {
            case STOCKPILE -> "Stockpile";
            case EMBER -> "Ember Forge";
            default -> "Tempest Coil";
        };
    }

    private static String desc(String mod) {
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
        return has(st, STOCKPILE) ? (int) Math.round(def.reserveAmmo * NbConfig.settings.stockpileMult) : def.reserveAmmo;
    }

    // ------------------------------------------------------------------ workshop menu

    static void workshop(ServerPlayer player, String mod) {
        Gui.open(player, name(mod), 3, (page, p) -> {
            page.set(4, Gui.icon(Items.EMERALD, Game.emeralds(p) + " emeralds", desc(mod), "Click a weapon to fit it: " + cost(mod) + " emeralds.",
                    "Each weapon needs it only once."), null);
            int slot = 9;
            for (int i = 0; i < p.getInventory().getContainerSize() && slot < 18; i++) {
                ItemStack st = p.getInventory().getItem(i);
                WeaponDef def = Weapons.of(st);
                if (def == null) continue;
                boolean done = has(st, mod);
                final int inv = i;
                page.set(slot++, Gui.decorate(st.copy(), def.name, done ? "Already fitted." : "Click to fit: " + cost(mod) + " emeralds"), pl -> {
                    ItemStack s2 = pl.getInventory().getItem(inv);
                    if (Weapons.of(s2) == null || has(s2, mod) || !Game.pay(pl, cost(mod))) {
                        Gui.click(pl, false);
                        return;
                    }
                    s2.getOrCreateTag().putBoolean(tag(mod), true);
                    if (mod.equals(STOCKPILE)) Weapons.refill(s2);
                    pl.playNotifySound(SoundEvents.SMITHING_TABLE_USE, SoundSource.MASTER, 0.8F, 1.0F);
                    Game.tell(pl, name(mod) + " fitted to your " + Weapons.of(s2).name + ".", ChatFormatting.GREEN);
                });
            }
            if (slot == 9) page.set(13, Gui.icon(Items.BARRIER, "No weapons", "You are not carrying a weapon."), null);
        });
    }

    // ------------------------------------------------------------------ relic stands

    static void relic(ServerPlayer player, String id) {
        UpgradeDef def = NbConfig.settings.metaUpgrades.get(id);
        if (def == null) {
            Game.tell(player, "This stand is empty. (No upgrade \"" + id + "\" in settings.json.)", ChatFormatting.GRAY);
            return;
        }
        Gui.open(player, def.name, 3, (page, p) -> {
            Profiles.Profile pr = Profiles.get(p);
            int lvl = pr.level(id);
            boolean max = lvl >= def.maxLevel;
            page.set(4, Gui.icon(Items.NETHER_STAR, pr.shards + " stars", "Stars (shards) come from surviving nights.", "What you buy here is kept forever."), null);
            ItemStack icon = Gui.icon(def.icon, def.name + "  " + lvl + "/" + def.maxLevel, def.desc,
                    max ? "Fully upgraded" : "Click to buy the next level: " + def.cost(lvl) + " stars");
            icon.setCount(Math.max(1, Math.min(64, lvl)));
            page.set(13, icon, pl -> Gui.click(pl, Menus.buyMeta(pl, id)));
        });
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
