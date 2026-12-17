package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.List;

/** Glowing pickups that night mobs sometimes leave behind. Walking over one triggers it for the whole team. */
final class Powerups {
    private Powerups() {}

    static final String TAG = "NbPowerup";

    enum Type {
        FULL_AMMO("Full Ammo", Items.GUNPOWDER, ChatFormatting.AQUA),
        DOUBLE("Double Emeralds", Items.EMERALD_BLOCK, ChatFormatting.GREEN),
        ONE_SHOT("One-Shot", Items.WITHER_SKELETON_SKULL, ChatFormatting.RED),
        SHOCKWAVE("Shockwave", Items.TNT, ChatFormatting.GOLD),
        MEDIC("Medic", Items.GOLDEN_APPLE, ChatFormatting.LIGHT_PURPLE);

        final String label;
        final Item item;
        final ChatFormatting color;

        Type(String label, Item item, ChatFormatting color) {
            this.label = label;
            this.item = item;
            this.color = color;
        }

        static Type byName(String s) {
            for (Type t : values()) if (t.name().equalsIgnoreCase(s)) return t;
            return null;
        }
    }

    static void maybeDrop(ServerLevel level, GameState gs, Vec3 pos) {
        NbConfig.Settings s = NbConfig.settings;
        long gt = level.getGameTime();
        if (gt - gs.lastPowerup < s.powerupCooldownTicks || Game.RNG.nextDouble() >= s.powerupChance) return;
        gs.lastPowerup = gt;
        drop(level, pos, Type.values()[Game.RNG.nextInt(Type.values().length)]);
    }

    static void drop(ServerLevel level, Vec3 pos, Type type) {
        ItemStack st = new ItemStack(type.item);
        st.getOrCreateTag().putString(TAG, type.name());
        st.setHoverName(Component.literal(type.label).withStyle(type.color, ChatFormatting.BOLD));
        ItemEntity e = new ItemEntity(level, pos.x, pos.y + 0.3, pos.z, st);
        e.setDeltaMovement(Vec3.ZERO);
        e.setGlowingTag(true);
        e.setCustomName(st.getHoverName());
        e.setCustomNameVisible(true);
        e.setPickUpDelay(10);
        e.lifespan = 600;
        level.addFreshEntity(e);
    }

    /** Returns true when the item was a pickup and has been consumed. */
    static boolean onPickup(ServerPlayer p, ItemEntity item) {
        ItemStack st = item.getItem();
        if (!st.hasTag() || !st.getTag().contains(TAG)) return false;
        Type type = Type.byName(st.getTag().getString(TAG));
        item.discard();
        if (type != null) activate(p.serverLevel().getServer().overworld(), type);
        return true;
    }

    static void activate(ServerLevel level, Type type) {
        GameState gs = GameState.get(level);
        NbConfig.Settings s = NbConfig.settings;
        long gt = level.getGameTime();
        List<ServerPlayer> all = new ArrayList<>(level.getServer().getPlayerList().getPlayers());
        switch (type) {
            case FULL_AMMO -> {
                for (ServerPlayer p : all) {
                    Weapons.refillAll(p);
                    if (p.getInventory().contains(new ItemStack(Items.BOW)) || p.getInventory().contains(new ItemStack(Items.CROSSBOW))) {
                        ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.ARROW, 16));
                    }
                }
            }
            case DOUBLE -> gs.doubleUntil = gt + s.powerupDurationTicks;
            case ONE_SHOT -> gs.instaUntil = gt + s.powerupDurationTicks;
            case SHOCKWAVE -> {
                Game.purging = true;
                try {
                    for (Mob m : Game.waveMobs(level)) {
                        if (m.getPersistentData().getBoolean(Game.BOSS)) m.hurt(level.damageSources().magic(), m.getMaxHealth() * 0.25F);
                        else m.hurt(level.damageSources().magic(), Float.MAX_VALUE);
                    }
                } finally {
                    Game.purging = false;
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
            Game.title(p, Component.literal(type.label.toUpperCase()).withStyle(type.color, ChatFormatting.BOLD), Component.empty());
            p.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, 0.8F, 1.4F);
        }
    }
}
