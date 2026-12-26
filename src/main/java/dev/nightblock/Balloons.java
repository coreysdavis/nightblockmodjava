package dev.nightblock;

import dev.nightblock.NbConfig.WeaponDef;
import dev.nightblock.Profiles.Profile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Supply balloons: after a night is survived, a balloon floats down beside the island's block with a crate of special
 * weapons, bought with shards (the permanent currency). It hangs there all day and floats away when night falls.
 * What it can carry is every weapon in weapons.json with a "balloonShards" price.
 */
public final class Balloons {
    private Balloons() {}

    static void afterNight(ServerLevel level, GameState gs) {
        NbConfig.Settings s = NbConfig.settings;
        if (s.balloonFirstNight <= 0 || gs.round < s.balloonFirstNight
                || (gs.round - s.balloonFirstNight) % Math.max(1, s.balloonEvery) != 0) return;
        send(level, gs);
    }

    /** Sends one now (also /nb balloon). Returns false when nothing could be offered. */
    static boolean send(ServerLevel level, GameState gs) {
        List<String> offers = pickOffers();
        if (offers.isEmpty()) return false;
        clear(level);
        BlockPos o = gs.origin;
        // Beside the block, close enough to reach from it; preferably over empty space.
        List<Direction> dirs = new ArrayList<>(Direction.Plane.HORIZONTAL.stream().toList());
        Collections.shuffle(dirs, Game.RNG);
        Direction side = dirs.get(0);
        for (Direction d : dirs) {
            BlockPos at = o.relative(d, 3).above();
            if (level.getBlockState(at).isAir() && level.getBlockState(at.above()).isAir()) {
                side = d;
                break;
            }
        }
        double x = o.getX() + 0.5 + side.getStepX() * 2.9, z = o.getZ() + 0.5 + side.getStepZ() * 2.9;
        double hover = o.getY() + 1.2;
        SkyBalloon b = ModMobs.SKY_BALLOON.get().create(level);
        if (b == null) return false;
        b.moveTo(x, hover + 36, z, Game.RNG.nextFloat() * 360F, 0);
        b.setTargetY((float) hover);
        b.offers.addAll(offers);
        level.addFreshEntity(b);
        Notices.all(level, Notices.card(net.minecraft.world.item.Items.CHEST, ChatFormatting.LIGHT_PURPLE, "A supply balloon!", "It lands beside the block. Right-click its crate.", ""));
        for (ServerPlayer p : level.players()) p.playNotifySound(SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.MASTER, 0.8F, 1.2F);
        return true;
    }

    private static List<String> pickOffers() {
        List<WeaponDef> own = new ArrayList<>(), other = new ArrayList<>();
        for (WeaponDef w : NbConfig.weapons) {
            if (w == null || w.balloonShards <= 0 || !Weapons.available(w)) continue;
            if (w.item != null && w.item.startsWith(Nightblock.MODID + ":")) own.add(w);
            else other.add(w);
        }
        Collections.shuffle(own, Game.RNG);
        Collections.shuffle(other, Game.RNG);
        List<String> l = new ArrayList<>();
        // At least one of Nightblock's own beam weapons when there is one, then anything.
        if (!own.isEmpty()) l.add(own.remove(0).id);
        List<WeaponDef> rest = new ArrayList<>(own);
        rest.addAll(other);
        Collections.shuffle(rest, Game.RNG);
        for (WeaponDef w : rest) if (l.size() < Math.max(1, NbConfig.settings.balloonOffers)) l.add(w.id);
        return l;
    }

    /** Night is falling: every balloon lets go and drifts up and away. */
    static void leaveAll(ServerLevel level) {
        for (SkyBalloon b : level.getEntities(ModMobs.SKY_BALLOON.get(), x -> true)) b.setLeaving();
    }

    static void clear(ServerLevel level) {
        for (SkyBalloon b : level.getEntities(ModMobs.SKY_BALLOON.get(), x -> true)) b.discard();
    }

    static void open(ServerPlayer player, SkyBalloon b) {
        Gui.open(player, "Supply Balloon", 3, (page, p) -> {
            Profile pr = Profiles.get(p);
            page.set(4, Gui.icon(Items.NETHER_STAR, pr.shards + " stars", "Paid in stars, the currency you keep, or in emeralds.",
                    "What you buy here is yours for this run."), null);
            int[] slots = {11, 13, 15, 12, 14};
            int i = 0;
            for (String id : b.offers) {
                WeaponDef w = Weapons.byId(id);
                if (w == null || i >= slots.length) continue;
                ItemStack icon = Weapons.create(w);
                if (icon.isEmpty()) continue;
                boolean bought = b.bought.contains(p.getUUID() + "|" + id);
                page.set(slots[i++], Gui.decorate(icon, w.name, bought ? "You have bought this one." : "Cost: " + w.balloonShards + " stars",
                        bought ? null : pr.shards >= w.balloonShards ? "Click to buy." : "Not enough stars yet."), pl -> {
                    Profile prof = Profiles.get(pl);
                    String key = pl.getUUID() + "|" + id;
                    if (!b.isAlive() || b.leaving() || b.bought.contains(key) || prof.shards < w.balloonShards) {
                        Gui.click(pl, false);
                        return;
                    }
                    prof.shards -= w.balloonShards;
                    Profiles.save(pl.getUUID());
                    b.bought.add(key);
                    Weapons.give(pl, w);
                    Gui.click(pl, true);
                });
                int cost = emeralds(w);
                if (cost > 0 && !bought) {
                    // 0.140.0: the same gun for emeralds, on the row beneath.
                    page.set(slots[i - 1] + 9, Gui.icon(Items.EMERALD, "Or " + cost + " emeralds", "Buy the " + w.name + " with emeralds instead.",
                            Game.emeralds(p) >= cost ? "Click to buy." : "Not enough emeralds yet."), pl -> {
                        String key = pl.getUUID() + "|" + id;
                        if (!b.isAlive() || b.leaving() || b.bought.contains(key) || !Game.pay(pl, cost)) {
                            Gui.click(pl, false);
                            return;
                        }
                        b.bought.add(key);
                        Weapons.give(pl, w);
                        Gui.click(pl, true);
                    });
                }
            }
        });
    }

    /** A balloon gun's emerald price: its own, or its star price at balloonEmeraldsPerStar. 0: stars only. */
    static int emeralds(WeaponDef w) {
        if (w.balloonEmeralds > 0) return w.balloonEmeralds;
        return Math.max(0, w.balloonShards * NbConfig.settings.balloonEmeraldsPerStar);
    }

    /** The balloon itself. Not a mob: it cannot be hurt or pushed, and it moves the same way on both sides. */
    public static class SkyBalloon extends Entity {
        private static final EntityDataAccessor<Float> TARGET_Y = SynchedEntityData.defineId(SkyBalloon.class, EntityDataSerializers.FLOAT);
        private static final EntityDataAccessor<Boolean> LEAVING = SynchedEntityData.defineId(SkyBalloon.class, EntityDataSerializers.BOOLEAN);

        final List<String> offers = new ArrayList<>();
        final Set<String> bought = new LinkedHashSet<>();

        public SkyBalloon(EntityType<? extends SkyBalloon> type, Level level) {
            super(type, level);
            this.noPhysics = true;
            this.setNoGravity(true);
        }

        @Override
        protected void defineSynchedData() {
            this.entityData.define(TARGET_Y, 0F);
            this.entityData.define(LEAVING, false);
        }

        void setTargetY(float y) {
            this.entityData.set(TARGET_Y, y);
        }

        void setLeaving() {
            this.entityData.set(LEAVING, true);
        }

        boolean leaving() {
            return this.entityData.get(LEAVING);
        }

        boolean arrived() {
            return !leaving() && getY() <= this.entityData.get(TARGET_Y) + 0.05;
        }

        @Override
        public void tick() {
            super.tick();
            double ty = this.entityData.get(TARGET_Y);
            double y = getY();
            if (leaving()) {
                y += 0.18;
                if (!level().isClientSide && y > ty + 70) discard();
            } else if (y > ty) {
                // Slows down as it gets close.
                y = Math.max(ty, y - Math.max(0.03, Math.min(0.15, (y - ty) * 0.03)));
            }
            setPos(getX(), y, getZ());
        }

        @Override
        public InteractionResult interact(Player player, InteractionHand hand) {
            if (!level().isClientSide && player instanceof ServerPlayer sp) {
                if (arrived()) open(sp, this);
                else sp.displayClientMessage(net.minecraft.network.chat.Component.literal("Wait for it to come down."), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        @Override
        public boolean isPickable() {
            return !leaving();
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        public boolean skipAttackInteraction(Entity attacker) {
            return true;
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return false;
        }

        @Override
        public AABB getBoundingBoxForCulling() {
            // The balloon is drawn well above the crate.
            return getBoundingBox().expandTowards(0, 5.0, 0).inflate(1.0);
        }

        @Override
        public boolean shouldRenderAtSqrDistance(double distSq) {
            return distSq < 128 * 128;
        }

        @Override
        protected void readAdditionalSaveData(CompoundTag t) {
            setTargetY(t.getFloat("TargetY"));
            if (t.getBoolean("Leaving")) setLeaving();
            offers.clear();
            ListTag o = t.getList("Offers", Tag.TAG_STRING);
            for (int i = 0; i < o.size(); i++) offers.add(o.getString(i));
            bought.clear();
            ListTag b = t.getList("Bought", Tag.TAG_STRING);
            for (int i = 0; i < b.size(); i++) bought.add(b.getString(i));
        }

        @Override
        protected void addAdditionalSaveData(CompoundTag t) {
            t.putFloat("TargetY", this.entityData.get(TARGET_Y));
            t.putBoolean("Leaving", leaving());
            ListTag o = new ListTag();
            for (String s : offers) o.add(StringTag.valueOf(s));
            t.put("Offers", o);
            ListTag b = new ListTag();
            for (String s : bought) b.add(StringTag.valueOf(s));
            t.put("Bought", b);
        }

        @Override
        public Packet<ClientGamePacketListener> getAddEntityPacket() {
            return new ClientboundAddEntityPacket(this);
        }
    }
}
