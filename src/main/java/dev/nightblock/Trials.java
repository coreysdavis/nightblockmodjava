package dev.nightblock;

import dev.nightblock.NbConfig.Settings;
import dev.nightblock.NbConfig.WeaponDef;
import dev.nightblock.NbConfig.WonderDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/**
 * The moon trial (0.140.0). At the Eclipse Nexus a gun is not changed on the spot: its owner goes alone to a crater on
 * the moon (nightblock:moon, its own dimension) holding only the Eclipse weapon it would become, and has trialSeconds
 * to clear the challenge. Win, and back home the emeralds are paid and the gun changes. Lose (time runs out, or the
 * player goes down there), and nothing has changed: the inventory saved before leaving is simply given back.
 *
 * Everything a player had is saved in their own data (NbTrial) before they leave, so a crash, a disconnect or a
 * server restart in the middle of a trial ends it as if it were lost, with everything given back at the next login.
 * Step 1: one kind of challenge, the Rush (a crowd of monsters across an open crater).
 */
final class Trials {
    private Trials() {}

    static final ResourceKey<Level> MOON = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(Nightblock.MODID, "moon"));
    static final String SAVE = "NbTrial", FAILS = "NbTrialFails", MOB = "NbMoonEcho";
    /** Craters, one per player on the moon at once, this far apart along x. */
    static final int SPACING = 2000, FLOOR = 64, RADIUS = 14;
    /** Ticks between the end of a trial and going home, so the result can be seen. */
    static final int LINGER = 40, WAKE = 30;

    static final class Trial {
        UUID who;
        int arena, total;
        WonderDef w;
        long start, ends, doneAt = -1;
        boolean won;
        final List<UUID> mobs = new ArrayList<>();
        ServerBossEvent bar;
    }

    private static final Map<UUID, Trial> ACTIVE = new HashMap<>();

    static boolean on(MinecraftServer server) {
        return NbConfig.settings.moonTrials && server.getLevel(MOON) != null;
    }

    /** One number for "which day of which run it is", for the same-day retry price. */
    static int day(MinecraftServer server) {
        GameState gs = GameState.get(server);
        return gs.run * 1000 + gs.round;
    }

    /** What the Nexus asks for this wonder now: wonderCost, and trialRetryExtra more if its trial was lost today. */
    static int cost(ServerPlayer p, WonderDef w) {
        Settings s = NbConfig.settings;
        int c = s.wonderCost;
        CompoundTag fails = p.getPersistentData().getCompound(FAILS);
        if (on(p.server) && w != null && fails.contains(w.id) && fails.getInt(w.id) == day(p.server)) c += Math.max(0, s.trialRetryExtra);
        return c;
    }

    /** Why the moon will not take this player now, or null. */
    static String refusal(ServerPlayer p) {
        if (ACTIVE.containsKey(p.getUUID())) return "You are already on the moon.";
        GameState gs = GameState.get(p.server);
        if (gs.roundActive) return "The moon only answers in daylight. Come back after the night.";
        long t = p.server.overworld().getDayTime() % 24000L;
        int start = NbConfig.settings.nightStartTime;
        if (t >= start || start - t < NbConfig.settings.trialNightMargin * 20L) return "Night is too close: the moon will answer tomorrow.";
        return null;
    }

    // ------------------------------------------------------------------ going

    /** Sends the player to the moon to tame this wonder. False if the moon is missing (the gun then changes at once). */
    static boolean start(ServerPlayer p, WonderDef w, int cost, BlockPos nexus) {
        ServerLevel moon = p.server.getLevel(MOON);
        if (moon == null) return false;
        Settings s = NbConfig.settings;
        ItemStack held = p.getMainHandItem();
        int slot = p.getInventory().selected;

        CompoundTag save = new CompoundTag();
        save.put("Inv", p.getInventory().save(new ListTag()));
        save.putInt("Slot", slot);
        save.putString("Wonder", w.id);
        save.putInt("Cost", cost);
        save.putString("Dim", p.level().dimension().location().toString());
        save.putDouble("X", p.getX());
        save.putDouble("Y", p.getY());
        save.putDouble("Z", p.getZ());
        save.putFloat("Yaw", p.getYRot());
        save.putFloat("Pitch", p.getXRot());
        save.putFloat("Health", p.getHealth());
        save.putInt("Mode", p.gameMode.getGameModeForPlayer().getId());
        save.putLong("Nexus", nexus.asLong());
        p.getPersistentData().put(SAVE, save);

        ItemStack gun = held.copy();
        Wonders.become(gun, w);
        p.getInventory().clearContent();
        p.getInventory().setItem(slot, gun);

        int arena = freeArena();
        BlockPos c = centre(arena);
        build(moon, c);
        p.setGameMode(GameType.ADVENTURE);
        p.removeAllEffects();
        p.clearFire();
        p.setHealth(p.getMaxHealth());
        int sx = c.getX() - 9, sz = c.getZ();
        p.teleportTo(moon, sx + 0.5, moon.getHeight(Heightmap.Types.MOTION_BLOCKING, sx, sz), sz + 0.5, -90F, 0F);

        double a = Game.assist(p);
        Trial t = new Trial();
        t.who = p.getUUID();
        t.arena = arena;
        t.w = w;
        long now = p.server.overworld().getGameTime();
        t.start = now + WAKE;
        t.ends = t.start + Math.round(Math.max(5, s.trialSeconds) * 20 * (1 + 0.08 * a));
        t.total = Math.max(4, (int) Math.round(Math.max(1, s.trialRushMonsters) * (1 - 0.05 * a)));
        t.bar = new ServerBossEvent(Component.literal("The moon is waking...").withStyle(ChatFormatting.RED), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
        t.bar.addPlayer(p);
        ACTIVE.put(t.who, t);

        Game.title(p, Component.literal("Clear them all!").withStyle(ChatFormatting.RED), Component.literal("Tame the " + w.name + " before the shadow passes"));
        moon.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 0.6F);
        return true;
    }

    private static int freeArena() {
        for (int i = 0; ; i++) {
            final int n = i;
            if (ACTIVE.values().stream().noneMatch(t -> t.arena == n)) return i;
        }
    }

    static BlockPos centre(int arena) {
        return new BlockPos(SPACING * (arena + 1), FLOOR, 0);
    }

    /** A fresh crater: whatever was left from an earlier trial is cleared first. */
    static void build(ServerLevel moon, BlockPos c) {
        int r = RADIUS + 4;
        for (Entity e : moon.getEntities((Entity) null, new AABB(c).inflate(r + 8, 24, r + 8), e -> !(e instanceof Player))) e.discard();
        Random rng = new Random(c.asLong());
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockState[] dust = {Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(),
                Blocks.SMOOTH_STONE.defaultBlockState(), Blocks.ANDESITE.defaultBlockState(), Blocks.TUFF.defaultBlockState(),
                Blocks.CALCITE.defaultBlockState()};
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                double d = Math.hypot(dx, dz);
                for (int y = -5; y <= 10; y++) moon.setBlock(m.set(c.getX() + dx, c.getY() + y, c.getZ() + dz), air, 2);
                if (d > r) continue;
                // a shallow bowl, with a raised rim
                double top = d <= RADIUS ? -2.0 * (1 - (d / RADIUS) * (d / RADIUS)) : 1.6 * Math.sin(Math.PI * (d - RADIUS) / (r - RADIUS));
                int ty = c.getY() + (int) Math.round(top);
                for (int y = c.getY() - 5; y <= ty; y++) moon.setBlock(m.set(c.getX() + dx, y, c.getZ() + dz), dust[rng.nextInt(dust.length)], 2);
            }
        }
        // light the crater without anything to see: invisible light blocks around the rim
        BlockState light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 11);
        for (int k = 0; k < 10; k++) {
            double ang = Math.PI * 2 * k / 10;
            int x = c.getX() + (int) Math.round(Math.cos(ang) * (RADIUS - 3)), z = c.getZ() + (int) Math.round(Math.sin(ang) * (RADIUS - 3));
            moon.setBlock(m.set(x, moon.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) + 3, z), light, 2);
        }
        moon.setBlock(m.set(c.getX(), c.getY() + 4, c.getZ()), light, 2);
    }

    /** The Rush: a crowd of pale echoes across the crater from the player. */
    private static void spawnRush(ServerLevel moon, Trial t, ServerPlayer p) {
        BlockPos c = centre(t.arena);
        double a = Game.assist(p);
        Random rng = new Random();
        for (int i = 0; i < t.total; i++) {
            Zombie z = EntityType.ZOMBIE.create(moon);
            if (z == null) continue;
            int x = c.getX() + 7 + rng.nextInt(5), zz = c.getZ() - 9 + Math.round(18F * i / Math.max(1, t.total - 1));
            z.moveTo(x + 0.5, moon.getHeight(Heightmap.Types.MOTION_BLOCKING, x, zz), zz + 0.5, 90F, 0F);
            z.setBaby(false);
            z.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20.0 * (1 - 0.06 * a));
            z.setHealth(z.getMaxHealth());
            z.setPersistenceRequired();
            z.setCanPickUpLoot(false);
            CompoundTag d = z.getPersistentData();
            d.putBoolean(Game.WAVE, true);
            d.putBoolean(MOB, true);
            d.putInt(Game.EMERALDS, 0);
            moon.addFreshEntity(z);
            z.setTarget(p);
            t.mobs.add(z.getUUID());
        }
    }

    // ------------------------------------------------------------------ the trial running

    static void tick(MinecraftServer server) {
        if (ACTIVE.isEmpty()) return;
        ServerLevel moon = server.getLevel(MOON);
        long now = server.overworld().getGameTime();
        List<Runnable> after = new ArrayList<>();
        for (Iterator<Trial> it = ACTIVE.values().iterator(); it.hasNext(); ) {
            Trial t = it.next();
            ServerPlayer p = server.getPlayerList().getPlayer(t.who);
            if (p == null || moon == null || p.level() != moon) {
                cleanup(moon, t);
                it.remove();
                if (p != null) after.add(() -> restore(p, false, false));
                continue;
            }
            if (t.mobs.isEmpty() && t.doneAt < 0 && now >= t.start) spawnRush(moon, t, p);
            int alive = 0;
            for (UUID id : t.mobs) if (moon.getEntity(id) instanceof Mob m && m.isAlive()) alive++;
            if (t.doneAt < 0 && now >= t.start && !t.mobs.isEmpty()) {
                if (alive == 0) end(moon, t, p, true, now);
                else if (now >= t.ends) end(moon, t, p, false, now);
            }
            if (t.doneAt < 0) {
                boolean waking = now < t.start;
                t.bar.setName(Component.literal(waking ? "The moon is waking..." : "Clear them all!  " + alive + " left").withStyle(ChatFormatting.RED));
                t.bar.setProgress(waking ? 1F : Math.max(0F, Math.min(1F, (t.ends - now) / (float) Math.max(1, t.ends - t.start))));
            }
            if (t.doneAt >= 0 && now - t.doneAt >= LINGER) {
                cleanup(moon, t);
                it.remove();
                boolean won = t.won;
                after.add(() -> restore(p, won, true));
            }
        }
        after.forEach(Runnable::run);
    }

    private static void end(ServerLevel moon, Trial t, ServerPlayer p, boolean won, long now) {
        t.won = won;
        t.doneAt = now;
        for (UUID id : t.mobs) if (moon.getEntity(id) instanceof Mob m) m.discard();
        t.bar.setName(Component.literal(won ? "Tamed!" : "The shadow has passed").withStyle(won ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        t.bar.setColor(won ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.WHITE);
        t.bar.setProgress(won ? 1F : 0F);
        if (won) {
            Game.title(p, Component.literal("Tamed!").withStyle(ChatFormatting.GOLD), Component.literal("The " + t.w.name + " is yours"));
            moon.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.7F, 1.0F);
        } else {
            Game.title(p, Component.literal("The shadow has passed").withStyle(ChatFormatting.GRAY), Component.literal("Your gun and emeralds are as they were"));
            moon.playSound(null, p.blockPosition(), SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.8F, 0.6F);
        }
    }

    private static void cleanup(ServerLevel moon, Trial t) {
        if (moon != null) for (UUID id : t.mobs) if (moon.getEntity(id) instanceof Mob m) m.discard();
        t.bar.removeAllPlayers();
    }

    /** Going down on the moon is not a real down: it ends the trial, lost. True if the death was taken care of. */
    static boolean absorb(ServerPlayer p) {
        Trial t = ACTIVE.get(p.getUUID());
        if (t == null) return false;
        p.setHealth(p.getMaxHealth());
        p.clearFire();
        p.invulnerableTime = 60;
        if (t.doneAt < 0 && p.level() instanceof ServerLevel moon) end(moon, t, p, false, p.server.overworld().getGameTime());
        return true;
    }

    // ------------------------------------------------------------------ coming home

    /**
     * Gives back everything saved before the trial and takes the player home. Won: the emeralds are paid now and the
     * gun becomes the Eclipse weapon. Lost: nothing has changed; with counts, a retry today costs a little more.
     */
    static void restore(ServerPlayer p, boolean won, boolean counts) {
        CompoundTag save = p.getPersistentData().getCompound(SAVE);
        if (save.isEmpty()) return;
        p.getPersistentData().remove(SAVE);
        WonderDef w = Wonders.byId(save.getString("Wonder"));
        p.getInventory().clearContent();
        p.getInventory().load(save.getList("Inv", Tag.TAG_COMPOUND));
        int slot = save.getInt("Slot");
        p.getInventory().selected = slot;
        p.connection.send(new ClientboundSetCarriedItemPacket(slot));
        p.setGameMode(GameType.byId(save.getInt("Mode")));
        p.removeAllEffects();
        p.clearFire();
        ResourceLocation dim = ResourceLocation.tryParse(save.getString("Dim"));
        ServerLevel back = dim == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, dim));
        if (back == null) back = p.server.overworld();
        p.teleportTo(back, save.getDouble("X"), save.getDouble("Y"), save.getDouble("Z"), save.getFloat("Yaw"), save.getFloat("Pitch"));
        p.setHealth(Math.max(1F, Math.min(p.getMaxHealth(), save.getFloat("Health"))));
        p.inventoryMenu.broadcastChanges();

        BlockPos nexus = BlockPos.of(save.getLong("Nexus"));
        ItemStack held = p.getInventory().getItem(slot);
        WeaponDef def = Weapons.of(held);
        if (won && w != null && def != null && Wonders.of(held) == null && Game.pay(p, save.getInt("Cost"))) {
            Wonders.become(held, w);
            Wonders.made(p, held, def, w, nexus);
            return;
        }
        if (w != null && counts && !won) {
            CompoundTag fails = p.getPersistentData().getCompound(FAILS);
            fails.putInt(w.id, day(p.server));
            p.getPersistentData().put(FAILS, fails);
        }
        String again = "Try again tomorrow at the usual price, or today for " + Math.max(0, NbConfig.settings.trialRetryExtra) + " emeralds more.";
        Notices.to(p, Notices.card(held.isEmpty() ? new ItemStack(ModContent.WONDER_ENGINE.get()) : held.copy(), ChatFormatting.GRAY,
                won ? "Back from the moon" : counts ? "The shadow has passed" : "Your trip to the moon was cut short",
                Component.literal("Your gun and emeralds are as they were."),
                Component.literal((won ? "The Eclipse Nexus could not finish the change." : counts ? "You did not tame the " + (w == null ? "weapon" : w.name) + " in time. "
                        + again : "Nothing was lost: your gun and emeralds are as they were.") + "")));
    }

    static void onLogin(ServerPlayer p) {
        if (!p.getPersistentData().contains(SAVE) || ACTIVE.containsKey(p.getUUID())) return;
        // A trial that a crash, a disconnect or a restart cut short: everything back, and it does not count as a try.
        p.server.tell(new TickTask(p.server.getTickCount() + 1, () -> restore(p, false, false)));
    }

    static void onLogout(ServerPlayer p) {
        Trial t = ACTIVE.remove(p.getUUID());
        if (t != null) cleanup(p.server.getLevel(MOON), t);
    }
}
