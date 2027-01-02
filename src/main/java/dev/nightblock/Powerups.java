package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

/**
 * Glowing pickups that night mobs sometimes leave behind. Walking over one triggers it for the whole team.
 * Each has its own model (tools/make_powerups.py), sound (Sfx) and effect on screen (ClientFx).
 */
final class Powerups {
    private Powerups() {}

    static final String TAG = "NbPowerup";
    /** How fast the shockwave travels, in blocks per tick. ClientFx draws its ring at the same speed. */
    static final double WAVE_SPEED = 0.8;

    enum Type {
        FULL_AMMO("Full Ammo", ChatFormatting.AQUA),
        DOUBLE("Double Emeralds", ChatFormatting.GREEN),
        ONE_SHOT("One-Shot", ChatFormatting.RED),
        SHOCKWAVE("Shockwave", ChatFormatting.GOLD),
        MEDIC("Medic", ChatFormatting.LIGHT_PURPLE);

        final String label;
        final ChatFormatting color;

        Type(String label, ChatFormatting color) {
            this.label = label;
            this.color = color;
        }

        String id() {
            return "powerup_" + name().toLowerCase(Locale.ROOT);
        }

        Item item() {
            Item i = ForgeRegistries.ITEMS.getValue(new ResourceLocation(Nightblock.MODID, id()));
            return i == null || i == Items.AIR ? Items.NETHER_STAR : i;
        }

        static Type byName(String s) {
            for (Type t : values()) if (t.name().equalsIgnoreCase(s)) return t;
            return null;
        }
    }

    /** A monster the shockwave has not reached yet. */
    private record Hit(Mob mob, long due, Vec3 from) {}

    private static final List<Hit> wave = new ArrayList<>();

    static void maybeDrop(ServerLevel level, GameState gs, Vec3 pos) {
        NbConfig.Settings s = NbConfig.settings;
        long gt = level.getGameTime();
        if (gt - gs.lastPowerup < s.powerupCooldownTicks || Game.RNG.nextDouble() >= s.powerupChance) return;
        gs.lastPowerup = gt;
        drop(level, pos, Type.values()[Game.RNG.nextInt(Type.values().length)]);
    }

    static void drop(ServerLevel level, Vec3 pos, Type type) {
        ItemStack st = new ItemStack(type.item());
        st.getOrCreateTag().putString(TAG, type.name());
        st.setHoverName(Component.literal(type.label).withStyle(type.color, ChatFormatting.BOLD));
        ItemEntity e = new ItemEntity(level, pos.x, pos.y + 0.3, pos.z, st);
        e.setDeltaMovement(Vec3.ZERO);
        e.setGlowingTag(true);
        e.setCustomName(Component.literal("0:" + e.lifespan / 20).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD));
        e.setCustomNameVisible(true);
        e.setPickUpDelay(10);
        e.lifespan = 600;
        level.addFreshEntity(e);
        DROPS.add(e);
        Sfx.at(level, pos.x, pos.y, pos.z, "powerup_drop", 1.2F, 1.0F);
    }

    /** Returns true when the item was a pickup and has been consumed. */
    static boolean onPickup(ServerPlayer p, ItemEntity item) {
        ItemStack st = item.getItem();
        if (!st.hasTag() || !st.getTag().contains(TAG)) return false;
        Type type = Type.byName(st.getTag().getString(TAG));
        Vec3 at = item.position();
        item.discard();
        if (type != null) activate(p.serverLevel().getServer().overworld(), type, at);
        return true;
    }

    /** From a command: the effect starts at the home block. */
    static void activate(ServerLevel level, Type type) {
        GameState gs = GameState.get(level);
        activate(level, type, Vec3.atBottomCenterOf(gs.origin.above()));
    }

    static void activate(ServerLevel level, Type type, Vec3 at) {
        GameState gs = GameState.get(level);
        NbConfig.Settings s = NbConfig.settings;
        long gt = level.getGameTime();
        List<ServerPlayer> all = new ArrayList<>(level.getServer().getPlayerList().getPlayers());
        switch (type) {
            case FULL_AMMO -> {
                for (ServerPlayer p : all) {
                    Weapons.refillAll(p);
                    if (EclipseBows.carries(p)) {
                        ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.ARROW, 16));
                    }
                }
            }
            case DOUBLE -> gs.doubleUntil = gt + s.powerupDurationTicks;
            case ONE_SHOT -> gs.instaUntil = gt + s.powerupDurationTicks;
            case SHOCKWAVE -> {
                // The wave rolls outward: each monster is struck when the ring reaches it.
                for (Mob m : Game.waveMobs(level)) {
                    double d = Math.sqrt(m.distanceToSqr(at));
                    wave.add(new Hit(m, gt + Math.round(d / WAVE_SPEED), at));
                }
                for (ServerPlayer p : Game.targets(level, gs)) Game.reward(p, gs, 5);
            }
            case MEDIC -> {
                for (ServerPlayer p : all) {
                    GameState.RunPlayer rp = gs.players.get(p.getUUID());
                    if (rp != null && rp.downed) Game.revive(p, gs, false);
                    p.setHealth(p.getMaxHealth());
                }
            }
        }
        gs.setDirty();
        for (ServerPlayer p : all) {
            Game.title(p, Fonts.title(type.label, type.color), Component.empty());
            Sfx.to(p, type.id(), 1.0F, 1.0F);
            Net.sendFx(p, type.ordinal(), at);
        }
    }

    /** Strikes the monsters the shockwave has reached by now. */
    /** 0.190.0: pickups lying about, whose names count down the time they have left. */
    private static final List<ItemEntity> DROPS = new ArrayList<>();

    /** "0:24" over it, red for the last five seconds (user 2027-01-02: only the time; what it is, they find out). */
    private static void countDown(long gt) {
        if (DROPS.isEmpty() || gt % 10 != 0) return;
        for (Iterator<ItemEntity> it = DROPS.iterator(); it.hasNext(); ) {
            ItemEntity e = it.next();
            if (!e.isAlive()) {
                it.remove();
                continue;
            }
            Type type = Type.byName(e.getItem().hasTag() ? e.getItem().getTag().getString(TAG) : "");
            if (type == null) continue;
            int secs = Math.max(0, (e.lifespan - e.getAge() + 19) / 20);
            e.setCustomName(Component.literal(secs / 60 + ":" + String.format("%02d", secs % 60)).withStyle(secs <= 5 ? ChatFormatting.RED : ChatFormatting.WHITE, ChatFormatting.BOLD));
        }
    }

    static void tick(ServerLevel level) {
        countDown(level.getGameTime());
        if (wave.isEmpty()) return;
        long gt = level.getGameTime();
        Game.purging = true;
        try {
            for (Iterator<Hit> it = wave.iterator(); it.hasNext(); ) {
                Hit h = it.next();
                if (h.due > gt) continue;
                it.remove();
                Mob m = h.mob;
                if (!m.isAlive() || m.level() != level) continue;
                Vec3 away = m.position().subtract(h.from).multiply(1, 0, 1);
                if (away.lengthSqr() > 1.0E-4) {
                    away = away.normalize();
                    m.setDeltaMovement(away.x * 0.7, 0.45, away.z * 0.7);
                    m.hurtMarked = true;
                }
                if (m.getPersistentData().getBoolean(Game.BOSS)) m.hurt(level.damageSources().magic(), m.getMaxHealth() * 0.25F);
                else m.hurt(level.damageSources().magic(), Float.MAX_VALUE);
            }
        } finally {
            Game.purging = false;
        }
    }

    static void reset() {
        wave.clear();
        DROPS.clear();
    }
}
