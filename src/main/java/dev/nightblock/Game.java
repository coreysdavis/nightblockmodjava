package dev.nightblock;

import dev.nightblock.GameState.RunPlayer;
import dev.nightblock.NbConfig.MobEntry;
import dev.nightblock.NbConfig.Settings;
import dev.nightblock.NbConfig.WeaponDef;
import dev.nightblock.Profiles.Profile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.TickTask;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/** The run loop: island setup, nights, spawning, downs and revives, rewards, the hidden assist. */
public final class Game {
    private Game() {}

    public static final String WAVE = "NbWave";
    public static final String BOSS = "NbBoss";
    /** Which roster entry a wave monster came from (0.129.0, for the bosses beaten). */
    public static final String KIND = "NbKind";
    public static final String SPECIAL = "NbSpecial";
    public static final String EMERALDS = "NbEmeralds";
    public static final String STUCK = "NbStuck";
    public static final String DOWNED = "NbDowned";
    public static final String FLOATING = "NbFloat";
    public static final String MARKER_TAG = "nightblock_marker";
    public static final String WAVE_TAG = "nightblock_wave";
    public static final int MAX_ASSIST = 8;

    private static final UUID HEALTH_MOD = UUID.fromString("7b1f6a52-3a0e-4f5b-9d51-0f6f3c2a9a01");
    private static final UUID SPEED_MOD = UUID.fromString("7b1f6a52-3a0e-4f5b-9d51-0f6f3c2a9a02");
    static final Random RNG = new Random();

    private static ServerBossEvent bar;
    private static boolean powerupsShown;
    private static final Map<UUID, Integer> reviveProgress = new HashMap<>();
    private static final Map<UUID, Long> invulnUntil = new HashMap<>();
    private static final Set<UUID> ready = new HashSet<>();
    private static final Set<UUID> reviveKeys = new HashSet<>();
    private static final Set<UUID> nearDowned = new HashSet<>();
    private static final Map<UUID, Double> assistNow = new HashMap<>();
    private static final Map<UUID, Integer> regenClock = new HashMap<>();
    private static int alive;
    static boolean purging;
    static final String GUARD_TAG = "nightblock_guard";
    static final String FAR = "NbFar";

    public static void reset() {
        Dungeon.reset();
        Press.reset();
        if (bar != null) bar.removeAllPlayers();
        Arena.reset();
        Gullet.reset();
        Powerups.reset();
        Claw.reset();
        Movement.reset();
        starsShown.clear();
        moodShown.clear();
        bar = null;
        reviveProgress.clear();
        invulnUntil.clear();
        ready.clear();
        reviveKeys.clear();
        nearDowned.clear();
        assistNow.clear();
        regenClock.clear();
        alive = 0;
    }

    // ================================================================ the Coil

    /** Ticks until it is next seen; -1 not yet decided (a server just started). Not saved: it keeps no appointments. */
    private static int coilIn = -1;

    private static void coil(MinecraftServer server, ServerLevel level, GameState gs, List<ServerPlayer> all) {
        Settings s = NbConfig.settings;
        if (!s.theCoil || s.coilMinutes <= 0 || all.isEmpty()) return;
        boolean night = mood(level, gs) >= 1;
        if (coilIn < 0) coilIn = (int) (s.coilMinutes * 1200 * (0.35 + 0.5 * RNG.nextDouble()));
        // The clock runs half as fast again at night.
        coilIn -= night && level.getGameTime() % 2 == 0 ? 2 : 1;
        if (coilIn > 0) return;
        coilIn = (int) (s.coilMinutes * 1200 * (0.6 + 0.8 * RNG.nextDouble()));
        int roll = RNG.nextInt(100);
        sighting(server, night ? (roll < 28 ? 2 : roll < 68 ? 0 : 1) : (roll < 55 ? 0 : roll < 94 ? 1 : 2), -1);
    }

    /** Everybody sees it, in the same quarter of the sky. kind: 0 arches, 1 passing below, 2 the head; anything else: one of them. */
    static int sighting(MinecraftServer server, int kind, float bearing) {
        if (kind < 0 || kind > 2) kind = RNG.nextInt(3);
        float azimuth = bearing >= 0 ? bearing : RNG.nextFloat() * 360F;
        int seed = RNG.nextInt(), ticks = kind == 2 ? 1700 + RNG.nextInt(300) : 1300 + RNG.nextInt(700);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) Net.sendSighting(p, kind, azimuth, seed, ticks);
        return kind;
    }

    // ================================================================ main tick

    public static void tick(MinecraftServer server) {
        ServerLevel level = server.overworld();
        GameState gs = GameState.get(level);
        List<ServerPlayer> all = new ArrayList<>(server.getPlayerList().getPlayers());
        if (!gs.initialized) {
            if (all.isEmpty()) return;
            gs.baseX = level.getSharedSpawnPos().getX();
            gs.baseZ = level.getSharedSpawnPos().getZ();
            beginRun(level, gs);
        }
        TestMap.tick(level);
        if (gs.over) {
            // The run is over and everyone is looking back at it: nothing else happens until they are ready.
            PostRun.tick(level, gs, all);
            return;
        }
        long gt = level.getGameTime();
        OneBlock.tick(level, gs);
        Machines.tick(level, gs);
        Islands.tick(level, gs);
        Structures.tick(level, gs);
        Arena.tick(level, gs);
        Grid.tick(level, gs);
        Dungeon.tick(level, gs);
        Crucified.tick(level, gs);
        if (gt % 100 == 0 || gt % 10 == 0 && !gs.oldBarricades.isEmpty()) Gates.sync(level, gs);
        if (gt % 20 == 0) Destinations.ends(level, gs);
        Devour.tick(level, gs);
        Powerups.tick(level);
        if (gt % 10 == 0) {
            int mood = mood(level, gs);
            for (ServerPlayer p : all) {
                syncStars(p, false);
                int now = (gs.round + 1) * 10 + mood;
                Integer shown = moodShown.put(p.getUUID(), now);
                if (shown == null || shown != now) Net.sendMood(p, mood, gs.round + 1);
            }
        }
        coil(server, level, gs, all);
        GunMods.tick(level);
        Movement.tick(level);
        Gear.tick(level, gs);
        Stevedore.tick(level);
        for (ServerPlayer p : all) Gunsmith.tick(p);
        Lamplighter.tick(level, gs);
        Gnomlings.tick(level, gs);
        Pets.tick(server, gs);
        Tarot.tick(level, gs);
        Looks.tick(server, gs);
        Machines.hints(level, gs);
        Grinder.tick(level, gs);
        Press.tick(level);
        ZoneBanner.tick(level, gs);
        WorldMap.tick(level, gs);
        ZoneBiomes.tick(level, gs);
        if (gs.isVoid && NbConfig.settings.floatDrops) floatDrops(level, gs);
        if (gs.isVoid && NbConfig.settings.rescueAnimals && gt % 10 == 0) rescueAnimals(level, gs);
        if (all.isEmpty()) return;

        for (ServerPlayer p : all) {
            if (!gs.players.containsKey(p.getUUID())) join(p, level, gs);
        }
        if (gt % 5 == 0) {
            for (ServerPlayer p : all) {
                voidCheck(p, level, gs);
                assistTick(p, level, gs, all);
            }
            reviveTick(level, gs, all);
        }
        nightTick(level, gs, all, gt);
        Berth.tick(level, gs);
        Ferryman.tick(level, gs, all);
        Gullet.tick(level, gs, all);
        if (gt % 10 == 0) updateBar(level, gs, all);
        if (gt % 20 == 0) Hints.tick(level, gs, all);
    }

    // ================================================================ runs

    static void beginRun(ServerLevel level, GameState gs) {
        Settings s = NbConfig.settings;
        int x = gs.baseX + gs.run * s.runSpacing;
        int z = gs.baseZ;
        level.getChunk(x >> 4, z >> 4);
        int surface = level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z);
        boolean isVoid = surface <= level.getMinBuildHeight();
        int y = isVoid ? Math.max(level.getMinBuildHeight() + 2, Math.min(level.getMaxBuildHeight() - 8, s.originY)) : surface;
        BlockPos o = new BlockPos(x, y, z);

        Gullet.abandon(level);
        Lamplighter.clear(level, gs);
        Tarot.clear(level, gs);
        Machines.clear(level, gs);
        Areas.clearRun(level.getServer());
        gs.origin = o;
        gs.isVoid = isVoid;
        gs.initialized = true;
        gs.round = 0;
        Ledger.reset();
        gs.roundActive = false;
        gs.bloodMoon = false;
        gs.nightCleared = false;
        gs.toSpawn = 0;
        gs.bossToSpawn = 0;
        gs.roundTotal = 0;
        gs.doubleUntil = 0;
        gs.grinderDay = -1;
        gs.grinders.clear();
        gs.presses.clear();
        gs.keyForge = gs.hallDoor = 0;
        gs.keyMade = gs.hallOpen = false;
        Press.reset();
        gs.instaUntil = 0;
        gs.lastPowerup = 0;
        gs.players.clear();
        gs.islands.clear();
        gs.tiles.clear();
        gs.placeNotes.clear();
        gs.themed = 0;
        gs.structures.clear();
        gs.sources.clear();
        gs.sourceLeft.clear();
        gs.keys = 0;
        gs.zoneOpened.clear();
        gs.grid = isVoid && "grid".equalsIgnoreCase(s.islandLayout);
        gs.tieredSources = gs.grid && s.sourceTiers && s.sourceBlocks;
        gs.variedStart = true;
        gs.boards.clear();
        gs.barricades.clear();
        gs.oldBarricades.clear();
        gs.sites.clear();
        gs.placedBlocks.clear();
        Gear.clear(level, gs);
        gs.lamps.clear();
        gs.met.clear();
        gs.beaten.clear();
        gs.won = false;
        gs.firstKeyRound = -1;
        gs.ending = "";
        gs.ferryId = null;
        gs.ferryAt = null;
        gs.balloonAt = null;
        // 0.132.0: where this run starts; the zone that is home in zones.json may lie behind a gate this time.
        gs.startZone = gs.grid ? NbConfig.pickStart(RNG) : "";
        NbConfig.startAt(gs.startZone);
        Progress.clear();
        ready.clear();
        reviveProgress.clear();

        // No bedrock foot: the block refills the moment it is broken (OneBlock), so nobody drops into the hole.
        level.setBlockAndUpdate(o, Blocks.GRASS_BLOCK.defaultBlockState());
        gs.placed = 1;
        gs.phaseIdx = -1;
        gs.phaseChoice = -1;
        level.setDefaultSpawnPos(o.above(), 0.0F);
        level.getGameRules().getRule(GameRules.RULE_SPAWN_RADIUS).set(0, level.getServer());
        long t = level.getDayTime();
        if (t % 24000L < morning()) level.setDayTime(t - t % 24000L + morning());
        gs.setDirty();
        Islands.afterNight(level, gs); // Star Isle (night-0 islands) drifts in now
        Nightblock.LOG.info("Nightblock run {} begins at {}", gs.run + 1, o);
    }

    static void join(ServerPlayer p, ServerLevel level, GameState gs) {
        Settings s = NbConfig.settings;
        RunPlayer rp = new RunPlayer();
        gs.players.put(p.getUUID(), rp);
        Profile pr = Profiles.get(p);
        if (p.getPersistentData().getBoolean(DOWNED)) {
            p.getPersistentData().remove(DOWNED);
            p.setGameMode(GameType.SURVIVAL);
        }
        if (gs.run > 0 && s.clearInventoryOnNewRun && !p.isCreative()) {
            p.getInventory().clearContent();
            p.setExperienceLevels(0);
            p.setExperiencePoints(0);
        }
        rp.selfRevives = pr.level("second_wind");
        applyAttributes(p, gs);
        toIsland(p, level, gs);
        p.setHealth(p.getMaxHealth());
        p.removeAllEffects();
        Meals.forget(p);
        giveKit(p, pr);
        gs.setDirty();
        // The first runs only: after that they know (the list on the map has it all the same).
        Notices.Notice begin = Notices.card(Items.GRASS_BLOCK, ChatFormatting.GREEN, "Mine the block", "Build out and get ready: they come at night.  /nb menu: upgrades and your first weapon.",
                "Mine the block, build out, and get ready. They come at night. Type /nb menu for upgrades and your starting weapon.").type(Notices.TIP);
        Notices.to(p, pr.runs < 3 ? begin : begin.logOnly());
        if (!NbConfig.settings.starterKnife) {
            Notices.Notice swipe = Notices.card(new ItemStack(ModContent.NIGHT_KNIFE.get()), ChatFormatting.WHITE, "Swipe with V",
                    Component.literal("Your knife is always on your belt."),
                    Component.literal("V swipes with your knife, whatever is in your hand. More ammo for your starting gun is on its board at the first shop.")).type(Notices.TIP);
            Notices.to(p, pr.runs < 3 ? swipe : swipe.logOnly());
        } else {
            Notices.Notice knife = Notices.card(new ItemStack(p.getInventory().getItem(0).isEmpty() ? Items.IRON_SWORD : p.getInventory().getItem(0).getItem()), ChatFormatting.WHITE, "Your knife",
                    Component.literal("Tap to slash, hold for a heavy blow, hold use to block."),
                    Component.literal("Your knife: tap attack to slash, hold it for a heavy blow, hold use to block, attack while blocking to shove."
                            + (Weapons.byId(NbConfig.settings.sidearm) != null ? " A pistol is " + NbConfig.settings.sidearmCost + " emeralds in /nb menu." : ""))).type(Notices.TIP);
            Notices.to(p, pr.runs < 3 ? knife : knife.logOnly());
        }
    }

    private static final Item[][] ARMOR = {
            {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS},
            {Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS},
            {Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS}};
    private static final EquipmentSlot[] ARMOR_SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private static void giveKit(ServerPlayer p, Profile pr) {
        if (NbConfig.settings.starterKnife) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(ModContent.NIGHT_KNIFE.get()));
        WeaponDef w = Weapons.byId(pr.loadout);
        if (w == null || !pr.unlockedWeapons.contains(w.id) || !Weapons.available(w)) w = Weapons.byId(NbConfig.settings.starterWeapon);
        if (w != null) Weapons.give(p, w);
        if (NbConfig.settings.starterTools != null) for (String id : NbConfig.settings.starterTools) {
            ResourceLocation rl = id == null ? null : ResourceLocation.tryParse(id.trim());
            Item tool = rl == null ? null : net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(rl);
            if (tool == null || tool == Items.AIR || p.getInventory().contains(new ItemStack(tool))) continue;
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(tool));
        }
        int prov = pr.level("provisions");
        if (prov > 0) {
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.BREAD, 4 * prov));
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.TORCH, 8 * prov));
        }
        int head = pr.level("head_start");
        if (head > 0) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.EMERALD, Math.min(64, 10 * head)));
        int armor = Math.min(ARMOR.length, pr.level("armorer"));
        if (armor > 0) {
            for (int i = 0; i < 4; i++) {
                if (p.getItemBySlot(ARMOR_SLOTS[i]).isEmpty()) p.setItemSlot(ARMOR_SLOTS[i], new ItemStack(ARMOR[armor - 1][i]));
            }
        }
    }

    static void applyAttributes(ServerPlayer p, GameState gs) {
        RunPlayer rp = gs.players.get(p.getUUID());
        Profile pr = Profiles.get(p);
        double hp = 2.0 * pr.level("vitality") + (rp != null && rp.perks.contains("vigor") ? 8 : 0);
        setMod(p, Attributes.MAX_HEALTH, HEALTH_MOD, hp, AttributeModifier.Operation.ADDITION);
        setMod(p, Attributes.MOVEMENT_SPEED, SPEED_MOD, rp != null && rp.perks.contains("swift") ? 0.15 : 0, AttributeModifier.Operation.MULTIPLY_TOTAL);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    private static void setMod(ServerPlayer p, Attribute a, UUID id, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(a);
        if (inst == null) return;
        inst.removeModifier(id);
        if (amount != 0) inst.addTransientModifier(new AttributeModifier(id, "nightblock", amount, op));
    }

    static BlockPos islandTop(ServerLevel level, GameState gs) {
        if (Devour.homeGone(level, gs)) return Devour.refuge(level, gs);
        BlockPos.MutableBlockPos m = gs.origin.above().mutable();
        while (m.getY() < level.getMaxBuildHeight() - 2
                && !(level.getBlockState(m).getCollisionShape(level, m).isEmpty()
                && level.getBlockState(m.above()).getCollisionShape(level, m.above()).isEmpty())) {
            m.move(0, 1, 0);
        }
        return m.immutable();
    }

    static void toIsland(ServerPlayer p, ServerLevel level, GameState gs) {
        BlockPos top = islandTop(level, gs);
        p.stopRiding();
        p.teleportTo(level, top.getX() + 0.5, top.getY(), top.getZ() + 0.5, p.getYRot(), p.getXRot());
        p.setDeltaMovement(Vec3.ZERO);
        p.resetFallDistance();
    }

    // ================================================================ falling off, assist, revives

    private static void voidCheck(ServerPlayer p, ServerLevel level, GameState gs) {
        Settings s = NbConfig.settings;
        if (p.isSpectator() || p.isCreative() || p.level() != level) return;
        if (p.getY() >= gs.origin.getY() - s.voidDepth) return;
        boolean emptyColumn = level.getHeight(Heightmap.Types.MOTION_BLOCKING, p.getBlockX(), p.getBlockZ()) <= level.getMinBuildHeight();
        if (!emptyColumn && p.getY() > level.getMinBuildHeight() - 4) return;
        int assist = Profiles.get(p).assist;
        // 0.187.0: by day you climb back up where you fell, the worse for it; a player with a good deal of help is put back home.
        if (!gs.roundActive && s.fallClimbHealth > 0 && !s.voidRescueForEveryone && (assist <= 0 || assist < s.assistFallHomeLevel)) {
            if (Wares.feather(p, level, gs)) return;
            BlockPos at = Wares.climb(p, level, gs);
            if (at != null) {
                p.stopRiding();
                p.teleportTo(level, at.getX() + 0.5, at.getY(), at.getZ() + 0.5, p.getYRot(), p.getXRot());
                p.setDeltaMovement(Vec3.ZERO);
                p.hurtMarked = true;
                p.resetFallDistance();
            } else toIsland(p, level, gs);
            p.clearFire();
            invuln(p, 40);
            p.setHealth(Math.max(1F, (float) (p.getMaxHealth() * Math.min(1, s.fallClimbHealth))));
            level.playSound(null, p.blockPosition(), SoundEvents.PLAYER_BIG_FALL, SoundSource.PLAYERS, 0.8F, 0.7F);
            p.displayClientMessage(Component.literal("You haul yourself back up, the worse for it.").withStyle(ChatFormatting.GRAY), true);
            return;
        }
        if (s.voidRescueForEveryone || (assist > 0 && assist >= s.assistVoidRescueLevel)) {
            toIsland(p, level, gs);
            tell(p, "You scramble back onto the island.", ChatFormatting.GRAY);
        } else if (!Wares.feather(p, level, gs)) {
            down(p, gs);
        }
    }

    /**
     * The assist level actually in force right now. The host's slider sets the base; this drifts around it
     * depending on how the player is doing, and eases there slowly so nothing ever visibly switches on or off.
     */
    static double assist(ServerPlayer p) {
        int base = Profiles.get(p).assist;
        if (base <= 0) return 0;
        if (!NbConfig.settings.assistDynamic) return base;
        Double now = assistNow.get(p.getUUID());
        return now == null ? base : now;
    }

    private static double assistFactor(ServerPlayer p, ServerLevel level, GameState gs, List<ServerPlayer> all) {
        Settings s = NbConfig.settings;
        float health = Math.max(0F, Math.min(1F, p.getHealth() / Math.max(1F, p.getMaxHealth())));
        double f = s.assistLowHealthMult + (s.assistFullHealthMult - s.assistLowHealthMult) * health;
        if (!gs.roundActive) {
            f *= s.assistDaytimeMult;
        } else {
            int total = 0, up = 0;
            for (ServerPlayer o : all) {
                if (o.isCreative()) continue;
                total++;
                RunPlayer orp = gs.players.get(o.getUUID());
                if (orp == null || !orp.downed) up++;
            }
            if (total > 1 && up == 1) f *= s.assistLastStandingMult;
            else if (total > 1) f *= 1.0 + s.assistPerTeammateDown * (total - up);
            if (p.level() == level) {
                int close = level.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(6.0), m -> m.getPersistentData().getBoolean(WAVE)).size();
                if (close > 3) f *= 1.0 + Math.min(s.assistSwarmMaxBonus, s.assistSwarmBonusPerMob * (close - 3));
            }
        }
        RunPlayer rp = gs.players.get(p.getUUID());
        if (rp != null && rp.lastDown > 0 && level.getGameTime() - rp.lastDown < s.assistRecentDownTicks) f *= s.assistRecentDownMult;
        return Math.max(s.assistMinFactor, Math.min(s.assistMaxFactor, f));
    }

    private static void assistTick(ServerPlayer p, ServerLevel level, GameState gs, List<ServerPlayer> all) {
        Settings s = NbConfig.settings;
        int base = Profiles.get(p).assist;
        RunPlayer rp = gs.players.get(p.getUUID());
        if (base <= 0 || p.isSpectator() || !p.isAlive() || (rp != null && rp.downed)) {
            assistNow.remove(p.getUUID());
            return;
        }
        double target = s.assistDynamic ? base * assistFactor(p, level, gs, all) : base;
        double cur = assistNow.getOrDefault(p.getUUID(), (double) base);
        cur += (target - cur) * Math.max(0.01, Math.min(1.0, s.assistEaseRate));
        assistNow.put(p.getUUID(), cur);

        int interval = (int) Math.max(10, s.assistRegenBaseTicks - s.assistRegenTicksPerLevel * cur);
        int clock = regenClock.merge(p.getUUID(), 5, Integer::sum);
        if (clock >= interval) {
            regenClock.put(p.getUUID(), 0);
            if (p.getHealth() < p.getMaxHealth()) p.heal(1.0F);
        }
    }

    /** Where the day starts after a night (and on a new run): later than vanilla dawn, for a shorter day. */
    static long morning() {
        Settings s = NbConfig.settings;
        return Math.max(0, Math.min(s.nightStartTime - 1200, s.dayStartTime));
    }

    /** Somewhere for an animal from the block to stand: a built block next to the island's block, never the block itself, or null. */
    static BlockPos animalSpot(ServerLevel level, BlockPos o) {
        List<BlockPos> spots = new ArrayList<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (dx == 0 && dz == 0) continue;
                for (int dy = -2; dy <= 3; dy++) {
                    m.set(o.getX() + dx, o.getY() + dy, o.getZ() + dz);
                    if (level.getBlockState(m).getCollisionShape(level, m).isEmpty() || !level.getFluidState(m).isEmpty()) continue;
                    BlockPos up = m.above();
                    if (!level.getBlockState(up).getCollisionShape(level, up).isEmpty() || !level.getBlockState(up.above()).getCollisionShape(level, up.above()).isEmpty()) continue;
                    spots.add(up);
                }
            }
        }
        // Nothing built beside the block yet: no animal (it would only stand where everyone mines).
        return spots.isEmpty() ? null : spots.get(RNG.nextInt(spots.size()));
    }

    /** Animals (and helpers) that walk off the island are put back on it instead of dying in the void. */
    private static void rescueAnimals(ServerLevel level, GameState gs) {
        BlockPos o = gs.origin;
        AABB area = new AABB(o.getX() - 160, level.getMinBuildHeight() - 80, o.getZ() - 160, o.getX() + 160, o.getY() - 6, o.getZ() + 160);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, area, x -> x.isAlive() && !x.getPersistentData().getBoolean(WAVE)
                && (x instanceof net.minecraft.world.entity.animal.Animal || x instanceof net.minecraft.world.entity.animal.AbstractGolem))) {
            if (mob instanceof FlyingMob || mob.isNoGravity()) continue;
            if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, mob.getBlockX(), mob.getBlockZ()) > level.getMinBuildHeight()) continue;
            BlockPos to = animalSpot(level, o);
            if (to == null) to = islandTop(level, gs);
            mob.stopRiding();
            mob.teleportTo(to.getX() + 0.5, to.getY(), to.getZ() + 0.5);
            mob.setDeltaMovement(Vec3.ZERO);
            mob.resetFallDistance();
            mob.getNavigation().stop();
        }
    }

    /** Anything dropped over the void stops at the height of the one block instead of being lost. */
    private static void floatDrops(ServerLevel level, GameState gs) {
        double catchY = gs.origin.getY() + 0.6;
        // Anything below the island's surface with nothing under it is already lost, so catch it right away.
        double lostY = gs.origin.getY() + 1.0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (ItemEntity it : level.getEntities(EntityTypeTest.forClass(ItemEntity.class),
                i -> i.isAlive() && (i.getPersistentData().getBoolean(FLOATING) || (!i.isNoGravity() && i.getY() < lostY)))) {
            if (it.getPersistentData().getBoolean(FLOATING)) {
                // Floating items have no ground friction, so give them drag or a small nudge sends them gliding away.
                Vec3 v = it.getDeltaMovement();
                if (v.lengthSqr() > 1.0E-6) it.setDeltaMovement(v.x * 0.4, 0, v.z * 0.4);
                continue;
            }
            boolean ground = false;
            m.set(it.getBlockX(), it.getBlockY(), it.getBlockZ());
            for (int i = 0; i < 32 && m.getY() >= level.getMinBuildHeight(); i++) {
                if (!level.getBlockState(m).getCollisionShape(level, m).isEmpty() || !level.getFluidState(m).isEmpty()) {
                    ground = true;
                    break;
                }
                m.move(0, -1, 0);
            }
            if (ground) continue;
            it.setNoGravity(true);
            it.getPersistentData().putBoolean(FLOATING, true);
            it.setDeltaMovement(Vec3.ZERO);
            m.set(it.getBlockX(), gs.origin.getY(), it.getBlockZ());
            if (it.getY() > catchY - 6 && level.getBlockState(m).getCollisionShape(level, m).isEmpty()) {
                it.setPos(it.getX(), catchY, it.getZ());
            }
            it.hasImpulse = true;
        }
    }

    static void setReviveKey(ServerPlayer p, boolean held) {
        if (held) reviveKeys.add(p.getUUID());
        else reviveKeys.remove(p.getUUID());
    }

    private static void reviveTick(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        Settings s = NbConfig.settings;
        Set<UUID> nearNow = new HashSet<>();
        for (ServerPlayer d : all) {
            RunPlayer rp = gs.players.get(d.getUUID());
            if (rp == null || !rp.downed) continue;
            Vec3 spot = Vec3.atBottomCenterOf(rp.downPos);
            ServerLevel where = downLevel(level.getServer(), rp);
            ServerPlayer helper = null;
            for (ServerPlayer h : all) {
                RunPlayer hr = gs.players.get(h.getUUID());
                if (h == d || h.isSpectator() || h.level() != where || (hr != null && hr.downed)) continue;
                if (h.position().distanceToSqr(spot) >= 9.0) continue;
                nearNow.add(h.getUUID());
                boolean holding = reviveKeys.contains(h.getUUID()) || (s.reviveBySneaking && h.isShiftKeyDown());
                if (holding && helper == null) helper = h;
            }
            if (helper == null) {
                reviveProgress.remove(d.getUUID());
                continue;
            }
            int prog = reviveProgress.merge(d.getUUID(), Meals.now(helper) == Meals.Meal.FISH ? 8 : 5, Integer::sum);
            int need = Tarot.cursed(gs, Tarot.Card.HANGED_MAN) ? s.reviveTicks * 2 : Tarot.blessed(gs, Tarot.Card.HANGED_MAN) ? s.reviveTicks / 2 : s.reviveTicks;
            int pct = Math.min(100, prog * 100 / Math.max(1, need));
            helper.displayClientMessage(Component.literal("Reviving " + d.getGameProfile().getName() + "... " + pct + "%").withStyle(ChatFormatting.YELLOW), true);
            d.displayClientMessage(Component.literal(helper.getGameProfile().getName() + " is reviving you... " + pct + "%").withStyle(ChatFormatting.YELLOW), true);
            if (prog >= need) {
                RunPlayer hr = gs.players.get(helper.getUUID());
                if (hr != null) hr.revives++;
                revive(d, gs, true);
                Notices.all(level, Notices.about(d, ChatFormatting.GREEN, d.getGameProfile().getName() + " is back up!", "", ""));
            }
        }
        // Tell each client when it starts or stops standing at a downed teammate, so it knows when E means "revive".
        for (ServerPlayer h : all) {
            boolean near = nearNow.contains(h.getUUID());
            if (near != nearDowned.contains(h.getUUID())) {
                if (near) nearDowned.add(h.getUUID());
                else {
                    nearDowned.remove(h.getUUID());
                    reviveKeys.remove(h.getUUID());
                }
                Net.sendNear(h, near);
            }
        }
    }

    /** Called when a player would have died. Returns true when the death was absorbed. */
    static boolean handleDeath(ServerPlayer p) {
        GameState gs = GameState.get(p.server);
        if (!gs.initialized || !gs.players.containsKey(p.getUUID())) return false;
        if (Tarot.spared(p, gs)) return true;
        if (CryptWares.breath(p, gs)) return true;
        p.setHealth(p.getMaxHealth());
        p.clearFire();
        p.resetFallDistance();
        invuln(p, 60);
        down(p, gs);
        return true;
    }

    /**
     * The Coil has swallowed them (0.108.0): they are what they were when the run began, whatever they had since. Stars and
     * what stars bought stay (Profiles), and so do the counts for the look back. By night nothing gets them up: no
     * self-revive, and none of the help nobody is told about either. By day they stand on home ground again at once.
     */
    static void eaten(ServerPlayer p, GameState gs) {
        RunPlayer old = gs.player(p.getUUID()), rp = new RunPlayer();
        Profile pr = Profiles.get(p);
        p.closeContainer();
        p.getInventory().clearContent();
        p.getEnderChestInventory().clearContent();
        p.setExperienceLevels(0);
        p.setExperiencePoints(0);
        p.removeAllEffects();
        rp.selfRevives = pr.level("second_wind");
        rp.assistRevivesUsed = old.assistRevivesUsed;
        rp.cacheNight = old.cacheNight;
        rp.kills = old.kills;
        rp.downs = old.downs;
        rp.revives = old.revives;
        rp.emeralds = old.emeralds;
        rp.lastDown = old.lastDown;
        rp.downed = old.downed;
        gs.players.put(p.getUUID(), rp);
        applyAttributes(p, gs);
        p.setHealth(p.getMaxHealth());
        giveKit(p, pr);
        p.containerMenu.broadcastChanges();
        down(p, gs, true);
        gs.setDirty();
    }

    static void down(ServerPlayer p, GameState gs) {
        down(p, gs, false);
    }

    private static void down(ServerPlayer p, GameState gs, boolean eaten) {
        Settings s = NbConfig.settings;
        MinecraftServer server = p.server;
        ServerLevel level = server.overworld();
        RunPlayer rp = gs.player(p.getUUID());
        if (rp.downed) return;
        Wares.torn(p);
        rp.lastDown = level.getGameTime();
        int assist = Profiles.get(p).assist;
        boolean free = assist > 0 && assist >= s.assistFreeReviveLevel && rp.assistRevivesUsed < (assist >= MAX_ASSIST ? 2 : 1);
        // 0.140.0: in a guardian's fight a down is a down by day too, as at night (Arena), and getting up is at the mist.
        BlockPos inArena = eaten ? null : Arena.downSpot(p);
        BlockPos inCoil = inArena == null && !eaten ? Gullet.downSpot(p) : null;
        final boolean inGullet = inCoil != null;
        final BlockPos arena = inArena != null ? inArena : inCoil;

        if ((!gs.roundActive && arena == null) || !eaten && (free || rp.selfRevives > 0)) {
            if (gs.roundActive || arena != null) {
                if (free) rp.assistRevivesUsed++;
                else rp.selfRevives--;
            }
            invuln(p, 80);
            p.setHealth((gs.roundActive || arena != null) && Tarot.cursed(gs, Tarot.Card.HANGED_MAN) ? 6.0F : p.getMaxHealth());
            server.tell(new TickTask(server.getTickCount() + 1, () -> {
                if (arena != null && inGullet) Gullet.toStart(p);
                else if (arena != null) Arena.upAt(p, arena);
                else toIsland(p, level, gs);
                p.clearFire();
            }));
            if (!eaten) tell(p, "You got back up!", ChatFormatting.GREEN);
            gs.setDirty();
            return;
        }

        rp.downed = true;
        rp.downs++;
        boolean lost = p.level() != level || p.getY() < gs.origin.getY() - 8;
        rp.downPos = arena != null ? arena : lost ? islandTop(level, gs) : p.blockPosition();
        // 0.141.0: down in a guardian's fight is down in the guardians' realm, and the marker is there.
        rp.downDim = arena != null ? Arena.REALM.location().toString() : "";
        if (s.losePerksOnDown) {
            rp.perks.clear();
            applyAttributes(p, gs);
        }
        p.getPersistentData().putBoolean(DOWNED, true);
        p.setGameMode(GameType.SPECTATOR);
        spawnMarker(downLevel(server, rp), rp.downPos, p);
        // Friends see it under the night bar for as long as it lasts (NoticeHud.dangers); the list on the map keeps it.
        Notices.all(level, Notices.about(p, ChatFormatting.RED, p.getGameProfile().getName() + " is down!", "Stand at their marker and hold F.", "").logOnly().at(rp.downPos));
        gs.setDirty();
    }

    static void revive(ServerPlayer p, GameState gs, boolean atMarker) {
        ServerLevel level = p.server.overworld();
        RunPlayer rp = gs.player(p.getUUID());
        rp.downed = false;
        reviveProgress.remove(p.getUUID());
        p.getPersistentData().remove(DOWNED);
        p.setGameMode(GameType.SURVIVAL);
        if (atMarker) {
            p.teleportTo(downLevel(p.server, rp), rp.downPos.getX() + 0.5, rp.downPos.getY(), rp.downPos.getZ() + 0.5, p.getYRot(), p.getXRot());
        } else {
            toIsland(p, level, gs);
        }
        p.resetFallDistance();
        p.setHealth(Tarot.cursed(gs, Tarot.Card.HANGED_MAN) ? 6.0F : Math.max(6.0F, p.getMaxHealth() / 2.0F));
        invuln(p, 60);
        if (atMarker) Sfx.at(level, p.getX(), p.getY(), p.getZ(), "revive", 1.0F, 1.0F);
        removeMarkers(level, p.getUUID());
        ServerLevel realm = Arena.realm(p.server);
        if (realm != null) removeMarkers(realm, p.getUUID());
        rp.downDim = "";
        applyAttributes(p, gs);
        gs.setDirty();
    }

    /** The world a downed player lies in (the overworld, or the guardians' realm). */
    static ServerLevel downLevel(net.minecraft.server.MinecraftServer server, RunPlayer rp) {
        if (rp.downDim == null || rp.downDim.isEmpty()) return server.overworld();
        ResourceLocation dim = ResourceLocation.tryParse(rp.downDim);
        ServerLevel l = dim == null ? null : server.getLevel(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DIMENSION, dim));
        return l == null ? server.overworld() : l;
    }

    private static void spawnMarker(ServerLevel level, BlockPos pos, ServerPlayer owner) {
        ArmorStand st = EntityType.ARMOR_STAND.create(level);
        if (st == null) return;
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Marker", true);
        tag.putBoolean("Invisible", true);
        tag.putBoolean("NoBasePlate", true);
        st.readAdditionalSaveData(tag);
        st.moveTo(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, 0, 0);
        st.setNoGravity(true);
        st.setInvulnerable(true);
        st.setGlowingTag(true);
        st.setCustomName(Component.literal("+ " + owner.getGameProfile().getName() + " - hold F to revive").withStyle(ChatFormatting.YELLOW));
        st.setCustomNameVisible(true);
        st.addTag(MARKER_TAG);
        st.getPersistentData().putUUID("NbOwner", owner.getUUID());
        level.addFreshEntity(st);
    }

    static void removeMarkers(ServerLevel level, UUID owner) {
        for (ArmorStand a : level.getEntities(EntityTypeTest.forClass(ArmorStand.class), e -> e.getTags().contains(MARKER_TAG))) {
            CompoundTag d = a.getPersistentData();
            if (owner == null || (d.hasUUID("NbOwner") && owner.equals(d.getUUID("NbOwner")))) a.discard();
        }
    }

    static void invuln(ServerPlayer p, int ticks) {
        invulnUntil.put(p.getUUID(), p.server.overworld().getGameTime() + ticks);
    }

    static boolean isInvulnerable(ServerPlayer p) {
        Long until = invulnUntil.get(p.getUUID());
        return until != null && until > p.server.overworld().getGameTime();
    }

    // ================================================================ nights

    private static void nightTick(ServerLevel level, GameState gs, List<ServerPlayer> all, long gt) {
        Settings s = NbConfig.settings;
        long t = level.getDayTime();
        long dayTime = t % 24000L;
        boolean night = dayTime >= s.nightStartTime && dayTime < 23000;
        if (Gullet.active()) {
            // 0.157.0: the team is down fighting the Coil, and the night above waits for it to end.
            if (gs.roundActive && (dayTime < s.nightStartTime || dayTime >= 22000)) level.setDayTime(t - dayTime + 18000);
            return;
        }

        if (!gs.roundActive) {
            if (gs.nightCleared && !night) {
                gs.nightCleared = false;
                gs.setDirty();
            }
            if (night && !gs.nightCleared && Arena.busy()) {
                // 0.140.0: a guardian fight is on, and the night waits for it.
                level.setDayTime(t - dayTime + s.nightStartTime - 1);
                if (gt % 200 == 0) for (ServerPlayer p : all) p.displayClientMessage(Component.literal("The night waits for the guardian's fight to end.").withStyle(ChatFormatting.GRAY), true);
            } else if (night && !gs.nightCleared) startRound(level, gs, all);
            else if (!ready.isEmpty() && gt % 20 == 0) checkReady(level, gs, all);
            return;
        }

        if (s.freezeNightUntilCleared && (dayTime >= 22000 || dayTime < s.nightStartTime)) {
            level.setDayTime(t - dayTime + 18000);
        }
        List<ServerPlayer> targets = targets(level, gs);
        if (gt % 20 == 0) Carrier.watch(level, gs, targets);
        if (gt % 10 == 0) {
            List<? extends Mob> wave = waveMobs(level);
            alive = EyeBats.count(wave);
            boolean anyUp = false;
            for (ServerPlayer p : all) {
                RunPlayer rp = gs.players.get(p.getUUID());
                if (rp == null || !rp.downed) anyUp = true;
            }
            if (!anyUp) {
                gameOver(level, gs, all);
                return;
            }
            wave = WonderTricks.loyal(wave);
            if (gt % 10 == 0) Gates.tear(level, gs, wave);
            if (gt % 40 == 0) tend(level, gs, wave, targets);
            if (gt % Claw.STEP == 0) Claw.tick(level, gs, wave, targets);
            Specials.tick(level, gs, wave, targets);
            if (gs.toSpawn <= 0 && gs.bossToSpawn <= 0 && alive == 0 && !Tarot.rising()) {
                completeRound(level, gs, all);
                return;
            }
        }
        // Every friend brings the monsters in faster and lets more of them be about (0.105.0): with one arriving every
        // second and a half however many guns were waiting for it, a big team's night was a shooting gallery.
        int extra = Math.max(0, targets.size() - 1);
        double pace = (1 + s.spawnRatePerPlayer * extra) * (gs.bloodMoon ? 2 : 1)
                * Math.max(1.0, Math.min(Math.max(1.0, s.spawnRateMax), 1 + s.spawnRatePerRound * gs.round));
        if (gt % Math.max(4, Math.round(Math.max(1, s.spawnIntervalTicks) / pace)) == 0 && !targets.isEmpty() && (gs.toSpawn > 0 || gs.bossToSpawn > 0)) {
            int cap = Math.min(s.maxAliveCap + s.maxAliveCapPerPlayer * extra, s.maxAliveBase + s.maxAlivePerRound * (gs.round + 1) + s.maxAlivePerPlayer * targets.size());
            if (gs.bloodMoon) cap = cap * 3 / 2;
            // Night 1 is a knife fight: only so many at once (one more per extra player).
            if (gs.round == 0 && s.firstNightMaxAlive > 0 && !gs.bloodMoon) cap = Math.min(cap, s.firstNightMaxAlive + Math.max(0, targets.size() - 1));
            if (alive < cap) {
                boolean boss = gs.bossToSpawn > 0 && gs.toSpawn <= gs.roundTotal / 2;
                boolean made = spawnOne(level, gs, targets, boss);
                if (made) alive++;
                // Nowhere to put it: keep it for a later try rather than lose it (but never stall a night for good).
                if (!made && noRoom && ++noRoomStreak < 40) return;
                noRoomStreak = 0;
                if (boss) gs.bossToSpawn--;
                else gs.toSpawn--;
                gs.setDirty();
            }
        }
    }

    /** Pack nights come round on their own rhythm; a boss night always wins when the two land together. */
    static boolean isPackNight(int n) {
        Settings s = NbConfig.settings;
        if (s.packNightFirst <= 0 || n < s.packNightFirst || (n - s.packNightFirst) % Math.max(1, s.packNightEvery) != 0) return false;
        if (s.bossEvery > 0 && n % s.bossEvery == 0) return false;
        for (MobEntry e : NbConfig.mobs) {
            if (e == null || !e.pack || e.boss || e.weight <= 0) continue;
            ResourceLocation rl = ResourceLocation.tryParse(e.entity == null ? "" : e.entity);
            if (rl != null && ForgeRegistries.ENTITY_TYPES.containsKey(rl)) return true;
        }
        return false;
    }

    static void startRound(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        Settings s = NbConfig.settings;
        int n = gs.round + 1;
        int pc = Math.max(1, all.size());
        boolean pack = isPackNight(n);
        int count = (int) Math.round((s.baseMobs + s.mobsPerRound * (n - 1)) * (1 + s.extraPlayerMult * (pc - 1)) * (pack ? s.packNightCountMult : 1.0)
                * (n == 1 ? s.firstNightMobMult : 1.0));
        gs.toSpawn = Math.max(1, count);
        gs.bossToSpawn = (s.bossEvery > 0 && n % s.bossEvery == 0) ? 1 + n / (s.bossEvery * 3) : 0;
        gs.roundTotal = gs.toSpawn + gs.bossToSpawn;
        gs.roundActive = true;
        gs.bloodMoon = false;
        gs.nightCleared = false;
        alive = 0;
        ready.clear();
        Balloons.leaveAll(level);
        Machines.dusk(level, gs);
        AmmoCache.dusk(level, gs);
        Tarot.dusk(level, gs);
        Progress.dusk(level, gs, n, pack);
        for (RunPlayer rp : gs.players.values()) rp.assistRevivesUsed = 0;
        for (ServerPlayer p : all) {
            title(p, Fonts.title("Night " + n, ChatFormatting.DARK_RED),
                    Fonts.body(gs.bossToSpawn > 0 ? "Something big is coming..." : pack ? "The pack is hunting." : "They are coming.", ChatFormatting.GRAY));
            sound(p, pack ? "minecraft:entity.wolf.howl" : s.nightStartSound, pack ? 1.0F : 0.8F, 0.8F);
        }
        gs.setDirty();
    }

    static void completeRound(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        Settings s = NbConfig.settings;
        boolean wasBoss = s.bossEvery > 0 && (gs.round + 1) % s.bossEvery == 0;
        boolean wasPack = isPackNight(gs.round + 1);
        gs.round++;
        gs.roundActive = false;
        AmmoCache.dawn(level, gs);
        gs.bloodMoon = false;
        gs.nightCleared = true;
        gs.toSpawn = 0;
        gs.bossToSpawn = 0;
        int shards = s.shardsPerNight + (s.shardsNightDivisor > 0 ? gs.round / s.shardsNightDivisor : 0) + (wasBoss ? s.shardsBossBonus : 0);
        for (ServerPlayer p : all) {
            RunPlayer rp = gs.players.get(p.getUUID());
            if (rp != null && rp.downed) revive(p, gs, false);
            Profile pr = Profiles.get(p);
            Looks.earn(pr, shards);
            pr.bestNight = Math.max(pr.bestNight, gs.round);
            Profiles.save(p.getUUID());
            boolean ammo = wasPack && s.packNightFullAmmo;
            if (ammo) {
                Weapons.refillAll(p);
                if (EclipseBows.carries(p)) {
                    ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.ARROW, 16));
                }
            }
            title(p, Fonts.title("Night " + gs.round + " Survived", ChatFormatting.GOLD),
                    Fonts.body("+" + shards + (shards == 1 ? " star" : " stars") + (ammo ? "  -  Full Ammo!" : ""), ChatFormatting.LIGHT_PURPLE));
            sound(p, s.nightClearSound, 0.8F, 1.0F);
        }
        Ledger.dawn(gs.round, all);
        Ferryman.dawn(level, gs);
        Gullet.dawn(level);
        if (gs.won) {
            gameWon(level, gs, all);
            return;
        }
        removeMarkers(level, null);
        Islands.afterNight(level, gs);
        Devour.dawn(level, gs);
        Balloons.afterNight(level, gs);
        Tarot.dawn(level, gs);
        if (s.skipToDawnOnClear) {
            long t = level.getDayTime();
            long dayTime = t % 24000L;
            if (dayTime >= s.nightStartTime) level.setDayTime(t - dayTime + 24000L + morning());
        }
        gs.setDirty();
    }

    /**
     * The bosses a run must beat to be won (0.130.0): the guardian of every zone's main structure - the Tollkeeper,
     * the Sexton, the Old Gardener, the Furnace Master, the ones that hold the keys. A zone's second structure only
     * sometimes comes, so it does not count. Returns {beaten, of}.
     */
    static int[] guardians(GameState gs) {
        int beaten = 0, of = 0;
        for (NbConfig.ZoneDef z : NbConfig.zones) {
            if (z == null || z.structure == null || z.structure.name == null || z.structure.name.isEmpty()) continue;
            of++;
            GameState.Structure st = Structures.byName(gs, z.structure.name);
            // 0.179.0: beaten stays beaten while the Coil has the structure, and after it comes back.
            if (gs.beaten.contains(z.structure.name) || st != null && st.state == 2) beaten++;
        }
        return new int[]{beaten, of};
    }

    /** A structure was cleared: how many guardians are left is told, and the last one wins the run at dawn. */
    static void guardianBeaten(ServerLevel level, GameState gs, String structure) {
        Settings s = NbConfig.settings;
        if (!s.winOnAllBosses || gs.over || gs.won) return;
        boolean main = false;
        for (NbConfig.ZoneDef z : NbConfig.zones)
            if (z != null && z.structure != null && structure.equals(z.structure.name)) main = true;
        if (!main) return;
        int[] n = guardians(gs);
        if (n[1] == 0) return;
        if (n[0] >= 1 && gs.firstKeyRound < 0) {
            gs.firstKeyRound = gs.round;
            gs.setDirty();
        }
        if (s.ferryman) {
            // 0.157.0: no win by itself. The Ferryman takes the team home, and pays more the longer they hold out.
            int pay = Ferryman.pay(gs);
            if (n[0] >= n[1]) Notices.all(level, Notices.card(Items.NETHER_STAR, ChatFormatting.GOLD, "Every guardian is down!",
                    "The Ferryman pays " + pay + " stars now. Wait, and it's more.",
                    "That was the last of the guardians. Leave with the Ferryman when he comes, on an odd night, for " + pay
                            + " stars each, or hold out longer: every night you survive, he pays more.").type(Notices.GUARDIAN));
            else if (n[0] == 1) Notices.all(level, Notices.card(Items.LANTERN, ChatFormatting.GOLD, "1 of " + n[1] + " guardians beaten",
                    "Now the Ferryman will come, on odd nights.",
                    "The first guardian is down. From now on the Ferryman comes at nightfall on odd nights: everyone in his boat, and he takes you home. "
                            + "He pays nothing yet. Every key and every night you hold out makes it more.").type(Notices.GUARDIAN));
            else Notices.all(level, Notices.card(Items.WITHER_SKELETON_SKULL, ChatFormatting.GOLD, n[0] + " of " + n[1] + " guardians beaten",
                    "The Ferryman pays " + pay + " stars now.",
                    n[0] + " of the " + n[1] + " guardians are beaten. The Ferryman would pay " + pay + " stars each to take you home now. Every key and every night makes it more.").type(Notices.GUARDIAN));
            return;
        }
        if (n[0] >= n[1]) {
            gs.won = true;
            gs.setDirty();
            Notices.all(level, Notices.card(Items.NETHER_STAR, ChatFormatting.GOLD, "The last guardian is down!",
                    "Live till dawn and the run is won.", "That was the last of the guardians. See out the night and the run is won.").type(Notices.GUARDIAN));
        } else {
            Notices.all(level, Notices.card(Items.WITHER_SKELETON_SKULL, ChatFormatting.GOLD, n[0] + " of " + n[1] + " guardians beaten",
                    "Beat them all to win the run.", n[0] + " of the " + n[1] + " guardians are beaten. Beat every one to win the run.").type(Notices.GUARDIAN));
        }
    }

    /** Every guardian beaten and the night seen out (0.129.0): the run is won. Like gameOver, with stars. */
    static void gameWon(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        Settings s = NbConfig.settings;
        int nights = gs.round;
        clearRun(level);
        for (ServerPlayer p : all) {
            Profile pr = Profiles.get(p);
            pr.runs++;
            pr.wins++;
            Looks.earn(pr, Math.max(0, s.winStars));
            pr.bestNight = Math.max(pr.bestNight, nights);
            Profiles.save(p.getUUID());
            title(p, Fonts.title("Victory!", ChatFormatting.GOLD),
                    Fonts.body("Every guardian beaten in " + nights + (nights == 1 ? " night" : " nights") + (s.winStars > 0 ? "  -  +" + s.winStars + " stars" : ""), ChatFormatting.YELLOW));
            sound(p, "minecraft:ui.toast.challenge_complete", 1.0F, 1.0F);
            Notices.to(p, Notices.card(Items.NETHER_STAR, ChatFormatting.GOLD, "The run is won!", pr.shards + " stars to spend in /nb menu.",
                    "You beat every guardian in " + nights + " nights. You have " + pr.shards + " stars to spend in /nb menu, or on Star Isle once it has come."));
        }
        if (PostRun.start(level, gs, all)) return;
        nextRun(level, gs);
    }

    /** The team left with the Ferryman (0.157.0): the run ends as a win, and he pays what he said. Like gameWon. */
    static void extracted(ServerLevel level, GameState gs, List<ServerPlayer> all, int stars) {
        int nights = gs.round;
        gs.won = true;
        gs.ending = "extracted";
        gs.setDirty();
        clearRun(level);
        for (ServerPlayer p : all) {
            Profile pr = Profiles.get(p);
            pr.runs++;
            pr.wins++;
            if (stars > 0) Looks.earn(pr, stars);
            pr.bestNight = Math.max(pr.bestNight, nights);
            Profiles.save(p.getUUID());
            title(p, Fonts.title("You got away", ChatFormatting.GOLD),
                    Fonts.body("The Ferryman took you home" + (stars > 0 ? "  -  +" + stars + " stars" : ""), ChatFormatting.YELLOW));
            sound(p, "minecraft:ui.toast.challenge_complete", 1.0F, 0.8F);
            Notices.to(p, Notices.card(Items.LANTERN, ChatFormatting.GOLD, "You got away!", pr.shards + " stars to spend in /nb menu.",
                    "The Ferryman took you home after " + nights + " nights" + (stars > 0 ? " and paid " + stars + " stars" : ", and paid nothing")
                            + ". You have " + pr.shards + " stars to spend in /nb menu, or on Star Isle once it has come."));
        }
        if (PostRun.start(level, gs, all)) return;
        nextRun(level, gs);
    }

    /** The fight with the Coil is over (0.157.0): won, the run is won; lost, it is lost. Each player gets stars. */
    static void coilEnd(ServerLevel level, GameState gs, List<ServerPlayer> all, boolean won, int stars) {
        int nights = gs.round;
        gs.won = won;
        gs.ending = won ? "coil_won" : "coil_lost";
        gs.setDirty();
        clearRun(level);
        for (ServerPlayer p : all) {
            Profile pr = Profiles.get(p);
            pr.runs++;
            if (won) pr.wins++;
            if (stars > 0) Looks.earn(pr, stars);
            pr.bestNight = Math.max(pr.bestNight, nights);
            Profiles.save(p.getUUID());
            if (won) {
                title(p, Fonts.title("The Coil is slain", ChatFormatting.GOLD), Fonts.body("The run is won  -  +" + stars + " stars", ChatFormatting.YELLOW));
                // No jingle: the piece of the Coil's end (endMusic, below) opens here.
            } else {
                title(p, Fonts.title("The Coil has you", ChatFormatting.DARK_RED), Fonts.body(stars > 0 ? "+" + stars + " stars" : "Nothing to show for it", ChatFormatting.GRAY));
                sound(p, NbConfig.settings.gameOverSound, 0.6F, 0.6F);
            }
            Notices.to(p, Notices.card(Items.NETHER_STAR, won ? ChatFormatting.GOLD : ChatFormatting.DARK_RED, won ? "The Coil is slain!" : "The Coil has you",
                    pr.shards + " stars to spend in /nb menu.",
                    (won ? "You killed the Coil on night " + (nights + 1) + " and won the run, with " + stars + " stars each."
                            : "The Coil got the whole team on night " + (nights + 1) + ". The run is lost" + (stars > 0 ? ", but you keep " + stars + " stars each." : "."))
                            + " You have " + pr.shards + " stars to spend in /nb menu, or on Star Isle once it has come."));
            if (!won) Hints.afterRun(p, pr.runs);
        }
        boolean look = PostRun.start(level, gs, all);
        endMusic(all, won ? "coil_slain" : "game_over");
        if (look) return;
        nextRun(level, gs);
    }

    /** Takes the run's monsters, defences and markers out of the world, at its end. */
    private static void clearRun(ServerLevel level) {
        for (Mob m : waveMobs(level)) m.discard();
        for (Mob m : level.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(Mob.class),
                x -> x.getType() == ModMobs.SENTRY.get() || x.getType() == ModMobs.TAMED_HOUND.get() || x instanceof Pets.Pet || x.getTags().contains(GUARD_TAG)
                        || x.getTags().contains(Islands.NEST_TAG))) m.discard();
        for (NightTrap t : level.getEntities(NightTrap.TYPE.get(), x -> true)) t.discard();
        removeMarkers(level, null);
        Balloons.clear(level);
        Ferryman.clear(level, GameState.get(level));
        Gullet.clear(level);
    }

    static void gameOver(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        Settings s = NbConfig.settings;
        int nights = gs.round;
        clearRun(level);
        for (ServerPlayer p : all) {
            Profile pr = Profiles.get(p);
            pr.runs++;
            pr.bestNight = Math.max(pr.bestNight, nights);
            Profiles.save(p.getUUID());
            title(p, Fonts.title("Game Over", ChatFormatting.DARK_RED),
                    Fonts.body("You survived " + nights + (nights == 1 ? " night" : " nights"), ChatFormatting.GRAY));
            sound(p, s.gameOverSound, 0.6F, 0.8F);
            if (pr.shards > 0) Notices.to(p, Notices.card(Items.NETHER_STAR, ChatFormatting.GOLD, pr.shards + (pr.shards == 1 ? " star" : " stars") + " to spend",
                    "In /nb menu. They are yours forever.",
                    "Last run: " + nights + (nights == 1 ? " night" : " nights") + " survived. You have " + pr.shards + " stars to spend in /nb menu, or on Star Isle once it has come."));
            Hints.afterRun(p, pr.runs);
        }
        // Everyone looks back over this run first (PostRun); it calls nextRun when they are ready.
        boolean look = PostRun.start(level, gs, all);
        endMusic(all, "game_over");
        if (look) return;
        nextRun(level, gs);
    }

    /** The piece of a run's end, for everyone (Soundtrack). After PostRun.start: a player it brings over from another dimension loses every sound on the way. */
    private static void endMusic(List<ServerPlayer> all, String pool) {
        for (ServerPlayer p : all) Net.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p), new Net.ArenaMusic(pool, 1.0F));
    }

    static void nextRun(ServerLevel level, GameState gs) {
        gs.over = false;
        gs.run++;
        beginRun(level, gs);
        long t = level.getDayTime();
        level.setDayTime(t - (t % 24000L) + 24000L + morning());
        // join() runs for everyone on the next tick: fresh island, fresh kit.
    }

    static boolean isReady(UUID id) {
        return ready.contains(id);
    }

    static boolean beingRevived(UUID id) {
        return reviveProgress.containsKey(id);
    }

    /** Night is brought on by votes (settings.json nightfall "vote"), not by Moon Amulets. */
    static boolean votes() {
        return "vote".equalsIgnoreCase(NbConfig.settings.nightfall);
    }

    /** Whether the night can be brought on now; if not, tells the player why. */
    private static boolean canBringNight(ServerPlayer p, ServerLevel level, GameState gs) {
        long dayTime = level.getDayTime() % 24000L;
        if (gs.roundActive) {
            tell(p, "The night is already here.", ChatFormatting.RED);
            return false;
        }
        if (dayTime >= NbConfig.settings.nightStartTime && dayTime < 23000) {
            tell(p, "Rest. Dawn is coming.", ChatFormatting.GRAY);
            return false;
        }
        if (Arena.busy()) {
            tell(p, "Not while a guardian's fight is on.", ChatFormatting.RED);
            return false;
        }
        return true;
    }

    private static void nightNow(ServerLevel level) {
        ready.clear();
        long t = level.getDayTime();
        level.setDayTime(t - (t % 24000L) + NbConfig.settings.nightStartTime);
    }

    /** A Moon Amulet was used: night falls at once. False (and nothing spent) when it could not. */
    static boolean raiseMoon(ServerPlayer p) {
        ServerLevel level = p.server.overworld();
        GameState gs = GameState.get(level);
        if (!gs.initialized) return false;
        // Held up again in the night (0.105.0): the moon turns red. And once more: the Coil comes to it.
        if (gs.roundActive && !gs.bloodMoon && NbConfig.settings.bloodMoon) {
            bloodMoon(p, level, gs);
            return true;
        }
        if (gs.roundActive && NbConfig.settings.coilAmulet && NbConfig.settings.devour) return Devour.summon(p, level, gs);
        if (!canBringNight(p, level, gs)) return false;
        Notices.all(level, Notices.about(p, ChatFormatting.LIGHT_PURPLE, "The sky goes dark", p.getGameProfile().getName() + " raised a Moon Amulet.", ""));
        level.playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.BEACON_DEACTIVATE, net.minecraft.sounds.SoundSource.PLAYERS, 1.0F, 0.6F);
        nightNow(level);
        Hints.done(p, "amulet");
        return true;
    }

    /** The night again on top of what is left of it, worse and faster, and it pays better. */
    static void bloodMoon(ServerPlayer p, ServerLevel level, GameState gs) {
        Settings s = NbConfig.settings;
        gs.bloodMoon = true;
        int more = (int) Math.round(Math.max(0, gs.roundTotal) * s.bloodMoonCount), bosses = Math.max(0, s.bloodMoonBosses);
        gs.toSpawn += more;
        gs.bossToSpawn += bosses;
        gs.roundTotal += more + bosses;
        gs.setDirty();
        for (ServerPlayer o : level.getServer().getPlayerList().getPlayers()) {
            title(o, Fonts.title("Blood Moon", ChatFormatting.DARK_RED),
                    Fonts.body(p.getGameProfile().getName() + " woke it.  +" + Math.round((s.bloodMoonPay - 1) * 100) + "% ", ChatFormatting.RED).append(Fonts.emerald()));
            sound(o, "minecraft:entity.wither.spawn", 0.5F, 0.6F);
            sound(o, "minecraft:entity.wolf.howl", 1.0F, 0.6F);
        }
    }

    public static void voteReady(ServerPlayer p) {
        ServerLevel level = p.server.overworld();
        GameState gs = GameState.get(level);
        if (!canBringNight(p, level, gs)) return;
        if (!votes()) {
            tell(p, "Night falls at dusk - or at once, with a Moon Amulet from a peddler.", ChatFormatting.GRAY);
            return;
        }
        Hints.done(p, "ready");
        if (ready.add(p.getUUID())) {
            Notices.all(level, Notices.about(p, ChatFormatting.YELLOW, p.getGameProfile().getName() + " is ready for night" + votesNeeded(p.server.getPlayerList().getPlayers()), "You too? Use a bed or /nb ready.", ""));
        }
        checkReady(level, gs, new ArrayList<>(p.server.getPlayerList().getPlayers()));
    }

    /** How many votes bring the night, out of how many players (spectators aside). */
    private static int[] tally(List<ServerPlayer> all) {
        int players = 0, votes = 0;
        for (ServerPlayer p : all) {
            if (p.isSpectator()) continue;
            players++;
            if (ready.contains(p.getUUID())) votes++;
        }
        double share = net.minecraft.util.Mth.clamp(NbConfig.settings.nightVoteShare, 0.01, 1.0);
        return new int[]{votes, Math.max(1, (int) Math.ceil(players * share - 1e-9)), players};
    }

    private static String votesNeeded(List<ServerPlayer> all) {
        int[] t = tally(all);
        return t[2] <= 1 ? "" : " " + Math.min(t[0], t[1]) + "/" + t[1];
    }

    private static void checkReady(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        if (gs.roundActive || !votes()) return;
        int[] t = tally(all);
        if (t[2] == 0 || t[0] < t[1]) return;
        nightNow(level);
    }

    // ================================================================ mobs

    static List<? extends Mob> waveMobs(ServerLevel level) {
        return level.getEntities(EntityTypeTest.forClass(Mob.class), m -> m.isAlive() && m.getPersistentData().getBoolean(WAVE));
    }

    static List<ServerPlayer> targets(ServerLevel level, GameState gs) {
        List<ServerPlayer> out = new ArrayList<>();
        for (ServerPlayer p : level.players()) if (validTarget(p, gs)) out.add(p);
        return out;
    }

    private static boolean validTarget(ServerPlayer p, GameState gs) {
        if (!p.isAlive() || p.isSpectator() || p.isCreative()) return false;
        RunPlayer rp = gs.players.get(p.getUUID());
        return rp == null || !rp.downed;
    }

    /** How much a monster at "from" wants this player: nearer is better, a helped player less so. */
    private static double targetWeight(Vec3 from, ServerPlayer p) {
        double dist = Math.sqrt(p.position().distanceToSqr(from));
        return (1.0 / (1.0 + assist(p) * NbConfig.settings.assistTargetBiasPerLevel)) / (1.0 + dist / 12.0);
    }

    private static ServerPlayer pickTarget(Vec3 from, List<ServerPlayer> targets) {
        if (targets.isEmpty()) return null;
        double total = 0;
        double[] w = new double[targets.size()];
        for (int i = 0; i < w.length; i++) {
            w[i] = targetWeight(from, targets.get(i));
            total += w[i];
        }
        double r = RNG.nextDouble() * total;
        for (int i = 0; i < w.length; i++) {
            r -= w[i];
            if (r <= 0) return targets.get(i);
        }
        return targets.get(targets.size() - 1);
    }

    private static void tend(ServerLevel level, GameState gs, List<? extends Mob> wave, List<ServerPlayer> targets) {
        Settings s = NbConfig.settings;
        boolean lastFew = gs.toSpawn <= 0 && gs.bossToSpawn <= 0 && wave.size() <= 3;
        for (Mob m : wave) {
            CompoundTag data = m.getPersistentData();
            boolean emptyColumn = level.getHeight(Heightmap.Types.MOTION_BLOCKING, m.getBlockX(), m.getBlockZ()) <= level.getMinBuildHeight();
            if (m.getY() < level.getMinBuildHeight() - 8 || (emptyColumn && m.getY() < gs.origin.getY() - s.voidDepth)) {
                if (Carrier.fell(level, m) || m.getKillCredit() instanceof ServerPlayer) {
                    m.hurt(level.damageSources().fellOutOfWorld(), Float.MAX_VALUE);
                } else {
                    // Walked off on its own: it comes back, like a zombie respawning out of bounds.
                    m.discard();
                    if (data.getBoolean(BOSS)) gs.bossToSpawn++;
                    else gs.toSpawn++;
                    gs.setDirty();
                }
                continue;
            }
            if (m instanceof Carrier.Bearer || m.getVehicle() instanceof Carrier.Bearer) {
                // On its way with its load: nothing here moves it, or takes one off its hooks.
                if (lastFew) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
                continue;
            }
            if (Stevedore.carried(m)) continue;                          // in the Stevedore's hand, or on its way from it
            if (Limbs.headless(m)) {
                // Blind: it goes for nobody (Limbs), and is gone in a moment.
                if (lastFew) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
                continue;
            }
            LivingEntity tgt = m.getTarget();
            List<ServerPlayer> seen = Wares.seen(m, targets);            // not one with a Patient Reed standing still
            if (WonderTricks.turned(tgt)) {
                // Busy with one that changed sides.
            } else if (Wares.painted(tgt)) {
                // Somebody threw High-Visibility Paint over that one: they all want it.
            } else if (Wardens.taunted(m, tgt)) {
                // A Stonewarden called it onto itself: it stays on the Stonewarden for now.
            } else if (Grenades.lured(m, tgt)) {
                // It cannot take its eyes off a Disco Hen.
            } else if (m instanceof EyeBats.EyeBat && tgt != null && tgt.isAlive() && EyeBats.EyeBat.machine(tgt)) {
                // Eyeball Bats go for Sentry Guns and wardens of their own accord.
            } else if (Siege.busy(m, tgt)) {
                // A Spitter or Lanternjaw working on a machine from afar.
            } else if (ModMobs.Sentry.drawnTo(m, tgt)) {
                // A firing Sentry Gun drew it in (0.42.0): it goes for the turret for a few seconds.
            } else if (!(tgt instanceof ServerPlayer sp) || !validTarget(sp, gs) || !seen.contains(sp)) {
                tgt = pickTarget(m.position(), seen);
                m.setTarget(tgt);
            } else if (seen.size() > 1 && s.retargetAdvantage > 0) {
                // It goes for whoever is clearly the better catch now, so one player can draw the crowd off another.
                double mine = targetWeight(m.position(), sp), best = mine;
                ServerPlayer better = null;
                for (ServerPlayer o : seen) {
                    double w = o == sp ? 0 : targetWeight(m.position(), o);
                    if (w > best) {
                        best = w;
                        better = o;
                    }
                }
                if (better != null && best > mine * s.retargetAdvantage) {
                    tgt = better;
                    m.setTarget(better);
                }
            }
            boolean held = Gates.held(level, gs, m) || Shafts.held(m) || Limbs.spent(m) || m instanceof Midwife.Sack || m instanceof Crucified.Walker w && w.busy() || m instanceof Stevedore.Boss b && b.busy();   // a crawler stays where it fell; a sack where it was laid
            if (tgt instanceof ServerPlayer runner && s.farRespawnDistance > 0 && !Claw.busy(m) && !held) {
                // Left far behind, it turns up again near the player it is after: running away buys a breather, not the night.
                int left = m.distanceToSqr(tgt) > (double) s.farRespawnDistance * s.farRespawnDistance ? data.getInt(FAR) + 1 : 0;
                if (left >= 3) {
                    BlockPos np = findSpawn(level, gs, targets, runner, true);
                    if (np != null) {
                        m.teleportTo(np.getX() + 0.5, np.getY(), np.getZ() + 0.5);
                        level.sendParticles(ParticleTypes.SOUL, np.getX() + 0.5, np.getY() + 1.0, np.getZ() + 0.5, 10, 0.3, 0.5, 0.3, 0.02);
                    }
                    left = 0;
                }
                data.putInt(FAR, left);
            }
            if (tgt != null && !(m instanceof FlyingMob) && !m.isNoGravity()) {
                boolean far = m.distanceToSqr(tgt) > 36.0;
                boolean shooting = Movement.shoots(m) && m.hasLineOfSight(tgt);
                int stuck = far && !shooting && !Claw.busy(m) && !held && !(m instanceof Midwife.Boss) && m.getNavigation().isDone() ? data.getInt(STUCK) + 1 : 0;   // the Midwife keeps away on purpose
                if (stuck >= 5 && tgt instanceof ServerPlayer anchor) {
                    BlockPos np = findSpawn(level, gs, targets, anchor);
                    if (np != null) {
                        m.teleportTo(np.getX() + 0.5, np.getY(), np.getZ() + 0.5);
                        level.sendParticles(ParticleTypes.SOUL, np.getX() + 0.5, np.getY() + 1.0, np.getZ() + 0.5, 10, 0.3, 0.5, 0.3, 0.02);
                    }
                    stuck = 0;
                }
                data.putInt(STUCK, stuck);
            }
            if (lastFew) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0, false, false));
        }
    }

    /** Settled just before a monster is chosen: whether the moon is red, and how built-up it is where it is sent. */
    private static boolean red;
    private static double dugIn;

    /** Against somebody dug in, the ones that breach walls and bridge gaps come oftener (Heat). */
    private static double weight(MobEntry e, int night) {
        boolean breaks = "bomber".equals(e.ability) || "bridge".equals(e.ability);
        return e.weight * Progress.fade(e, night) * (breaks ? 1 + NbConfig.settings.heatMonsters * dugIn : 1);
    }

    /** zone: the zone the monster is being sent into ("" for the one round the home block). */
    private static MobEntry chooseEntry(int night, boolean boss, int specialsAlive, String zone) {
        List<String> first = NbConfig.settings.firstNightMobs;
        if (night == 1 && !boss && first != null && !first.isEmpty()) {
            // Night 1: only the plain kinds named (a knife against a hound pack is no fair fight). None in the roster: anything.
            MobEntry e = chooseEntry(night, false, specialsAlive, zone, first);
            if (e != null) return e;
        }
        return chooseEntry(night, boss, specialsAlive, zone, null);
    }

    /** "" (the home zone on the map) as the home zone's name, so a zone's own monsters come at home when the run starts there. */
    private static String home(String zone) {
        if (zone != null && !zone.isEmpty()) return zone;
        NbConfig.ZoneDef h = NbConfig.zone("");
        return h == null || h == NbConfig.firstInFile() ? "" : h.name;
    }

    private static MobEntry chooseEntry(int night, boolean boss, int specialsAlive, String zone, List<String> only) {
        int maxSpecials = 1 + night / 4;
        if (red) maxSpecials *= 2;
        boolean pack = !boss && isPackNight(night);
        List<MobEntry> commons = new ArrayList<>();
        List<MobEntry> specials = new ArrayList<>();
        List<MobEntry> zoneCommons = new ArrayList<>();
        List<MobEntry> zoneSpecials = new ArrayList<>();
        for (MobEntry e : NbConfig.mobs) {
            if (e == null || e.boss != boss || e.weight <= 0 || night < e.minRound || (e.maxRound > 0 && night > e.maxRound)) continue;
            if (e.pack != pack) continue;
            if (e.special && specialsAlive >= maxSpecials) continue;
            if (only != null && (e.special || !only.contains(e.entity) || (e.zone != null && !e.zone.isEmpty()))) continue;
            boolean zoned = e.zone != null && !e.zone.isEmpty();
            if (zoned && !e.zone.equalsIgnoreCase(home(zone))) continue;
            ResourceLocation rl = ResourceLocation.tryParse(e.entity == null ? "" : e.entity);
            if (rl == null || !ForgeRegistries.ENTITY_TYPES.containsKey(rl)) continue;
            if (zoned) (e.special && !boss ? zoneSpecials : zoneCommons).add(e);
            else (e.special && !boss ? specials : commons).add(e);
        }
        // In a zone behind a gate, a share of what comes is that zone's own.
        if (!zoneCommons.isEmpty() && (commons.isEmpty() || RNG.nextDouble() < NbConfig.settings.zoneMonsterShare)) {
            commons = zoneCommons;
            specials = zoneSpecials;
        }
        // First decide "special or common", then pick within that group, so a long roster of specials
        // (other mods can add hundreds) does not push the ordinary monsters out of the night.
        Settings s = NbConfig.settings;
        double share = Math.min(s.specialShareMax, s.specialShare + s.specialSharePerNight * (night - 1));
        if (red) share = Math.min(0.8, share * s.bloodMoonSpecials);
        List<MobEntry> pool = commons.isEmpty() ? specials : specials.isEmpty() ? commons : RNG.nextDouble() < share ? specials : commons;
        if (pool.isEmpty()) return null;
        // Same idea for monsters from other mods: they get a fixed share of the spawns, however many of them there are.
        List<MobEntry> own = new ArrayList<>();
        List<MobEntry> guests = new ArrayList<>();
        for (MobEntry e : pool) (e.entity.startsWith("minecraft:") || e.entity.startsWith("nightblock:") ? own : guests).add(e);
        if (!own.isEmpty() && !guests.isEmpty()) pool = RNG.nextDouble() < s.modMonsterShare ? guests : own;
        double total = 0;
        for (MobEntry e : pool) total += weight(e, night);
        double r = RNG.nextDouble() * total;
        for (MobEntry e : pool) {
            r -= weight(e, night);
            if (r < 0) return e;
        }
        return pool.get(0);
    }

    /** Where 400 monsters would appear, and how many of them within lampRadius of that block (debug). */
    static String spots(ServerLevel level, ServerPlayer p, BlockPos at) {
        GameState gs = GameState.get(level);
        int none = 0, near = 0, air = 0, airNear = 0;
        double r = NbConfig.settings.lampRadius, closest = 999;
        for (int i = 0; i < 400; i++) {
            BlockPos q = findSpawn(level, gs, List.of(p), p, true), a = airSpot(level, List.of(p), p);
            if (q == null) none++;
            else {
                double d = Math.sqrt(at.distToCenterSqr(q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5));
                closest = Math.min(closest, d);
                if (d <= r) near++;
            }
            if (a != null) {
                air++;
                if (at.distToCenterSqr(a.getX() + 0.5, a.getY() + 0.5, a.getZ() + 0.5) <= r * r) airNear++;
            }
        }
        return String.format("SPOTS lamps=%d ground=%d near=%d closest=%.1f | air=%d near=%d", gs.lamps.size(), 400 - none, near, closest, air, airNear);
    }

    /** What a night sends, in percent, from 5000 picks (debug). */
    static String mix(int night) {
        java.util.Map<String, Integer> n = new java.util.TreeMap<>();
        for (int i = 0; i < 5000; i++) {
            MobEntry e = chooseEntry(night, false, 0, "");
            if (e != null) n.merge(e.name, 1, Integer::sum);
        }
        StringBuilder b = new StringBuilder("MIX " + night + ":");
        n.entrySet().stream().sorted((x, y) -> y.getValue() - x.getValue()).forEach(x -> b.append(' ').append(x.getKey()).append(' ').append(Math.round(x.getValue() / 50.0)).append(','));
        return b.toString();
    }

    private static boolean spawnOne(ServerLevel level, GameState gs, List<ServerPlayer> targets, boolean boss) {
        Settings s = NbConfig.settings;
        int night = gs.round + 1;
        int specials = 0;
        for (Mob m : waveMobs(level)) if (m.getPersistentData().getBoolean(SPECIAL)) specials++;
        if (targets.isEmpty()) return false;
        if (!boss && Carrier.send(level, gs, targets)) return true;
        // Who it is sent at is settled first: what comes depends on where they are.
        ServerPlayer anchor = targets.get(RNG.nextInt(targets.size()));
        red = gs.bloodMoon;
        dugIn = Heat.at(level, gs, anchor.getX(), anchor.getZ());
        // A kind due its first night comes before anything is left to chance (Progress).
        MobEntry debut = boss ? null : Progress.next();
        boolean made = spawnEntry(level, gs, targets, debut != null ? debut : chooseEntry(night, boss, specials, Grid.zoneAt(gs, anchor.getX(), anchor.getY(), anchor.getZ())), boss, anchor);
        if (!made && !noRoom && debut != null) Progress.met(gs, debut);     // it cannot be made at all: do not keep trying
        return made;
    }

    /** One of tonight's plain monsters, for a Pallbearer to bring to that player. */
    static MobEntry ordinary(int night, ServerPlayer to) {
        GameState gs = GameState.get(to.server);
        MobEntry e = chooseEntry(night, false, Integer.MAX_VALUE, Grid.zoneAt(gs, to.getX(), to.getY(), to.getZ()));
        return e == null || e.special ? null : e;
    }

    /** The mob entry with this name, for /nb spawn. */
    static MobEntry entryByName(String name) {
        if (name.equalsIgnoreCase(Carrier.NAME) || name.equalsIgnoreCase("nightblock:pallbearer")) return Carrier.entry();
        for (MobEntry e : NbConfig.mobs) {
            if (e != null && e.name != null && (e.name.replace(" ", "_").equalsIgnoreCase(name.replace(" ", "_")) || name.equalsIgnoreCase(e.entity))) return e;
        }
        return null;
    }

    /** The last spawnEntry found nowhere at all to put it: the night loop keeps that one for later. */
    static boolean noRoom;
    /** Coffinwrights sent in place of a monster with no ground to arrive on (debug state). */
    static int wrightSubstitutes;
    /** Monsters that appeared where a Hallow Lamp should have kept them away: always 0 (debug state). */
    static int lampBreaches;
    private static int noRoomStreak;

    static boolean spawnEntry(ServerLevel level, GameState gs, List<ServerPlayer> targets, MobEntry e, boolean boss) {
        return spawnEntry(level, gs, targets, e, boss, null);
    }

    /** The monster the last spawnEntry made. */
    static Mob lastMade;

    static boolean spawnEntry(ServerLevel level, GameState gs, List<ServerPlayer> targets, MobEntry e, boolean boss, ServerPlayer near) {
        return spawnEntry(level, gs, targets, e, boss, near, null);
    }

    /** at: just there, or null for somewhere fair. */
    static boolean spawnEntry(ServerLevel level, GameState gs, List<ServerPlayer> targets, MobEntry e, boolean boss, ServerPlayer near, BlockPos at) {
        lastMade = null;
        Settings s = NbConfig.settings;
        int night = gs.round + 1;
        noRoom = false;
        if (e == null || targets.isEmpty()) return false;
        ServerPlayer anchor = near != null ? near : targets.get(RNG.nextInt(targets.size()));
        // Eyeball Bats come in from the open air; with no room there, from the ground like the rest.
        BlockPos pos = at != null ? at : EyeBats.swarms(e) ? airSpot(level, targets, anchor) : null;
        if (pos == null) pos = findSpawn(level, gs, targets, anchor, true);
        if (pos == null) {
            // Nowhere fair to stand (players out on a long bridge or up a tower): a Coffinwright floats in from the open
            // air instead and builds its own way to them. No room even for that: nothing now, try again shortly.
            MobEntry wright = entryByName("nightblock:coffinwright");
            BlockPos air = wright != null && !boss ? airSpot(level, targets, anchor) : null;
            if (air == null) {
                noRoom = true;
                return false;
            }
            e = wright;
            pos = air;
            wrightSubstitutes++;
        }
        EntityType<?> type = ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.tryParse(e.entity));
        if (type == null) return false;
        if (HallowLamp.covers(gs, pos)) lampBreaches++;
        Entity ent = type.create(level);
        if (!(ent instanceof Mob mob)) {
            if (ent != null) ent.discard();
            return false;
        }
        mob.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, RNG.nextFloat() * 360F, 0);
        // Zombies get fixed group data so one never arrives as a surprise baby riding a chicken.
        SpawnGroupData group = mob instanceof Zombie ? new Zombie.ZombieGroupData(e.baby, false) : null;
        mob.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, group, null);
        mob.setBaby(e.baby);
        if (e.nbt != null && !e.nbt.isEmpty()) {
            try {
                CompoundTag full = mob.saveWithoutId(new CompoundTag());
                full.merge(TagParser.parseTag(e.nbt));
                mob.load(full);
            } catch (Exception ex) {
                Nightblock.LOG.warn("Bad mob NBT for {}: {}", e.entity, e.nbt);
            }
        }
        int pc = Math.max(1, targets.size());
        scale(mob, Attributes.MAX_HEALTH, e.healthMult * (1 + s.healthPerRound * (night - 1)) * (1 + (boss ? 0.5 : s.healthPerPlayer) * (pc - 1))
                * (night == 1 ? s.firstNightHealthMult : 1));
        scale(mob, Attributes.ATTACK_DAMAGE, e.damageMult * (1 + s.damagePerRound * (night - 1)));
        scale(mob, Attributes.MOVEMENT_SPEED, e.speedMult);
        Progress.quicken(mob, night);
        AttributeInstance follow = mob.getAttribute(Attributes.FOLLOW_RANGE);
        if (follow != null) follow.setBaseValue(Math.max(follow.getBaseValue(), 64.0));
        mob.setHealth(mob.getMaxHealth());
        mob.setPersistenceRequired();
        mob.setCanPickUpLoot(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) mob.setDropChance(slot, 0.0F);

        CompoundTag data = mob.getPersistentData();
        data.putBoolean(WAVE, true);
        data.putBoolean(BOSS, boss);
        data.putString(KIND, Progress.key(e));
        data.putBoolean(SPECIAL, e.special);
        data.putInt(EMERALDS, e.emeralds);
        mob.addTag(WAVE_TAG);
        if (e.name != null && !e.name.isEmpty()) {
            mob.setCustomName(Component.literal(e.name).withStyle(boss ? ChatFormatting.DARK_RED : e.special ? ChatFormatting.GOLD : ChatFormatting.WHITE));
            mob.setCustomNameVisible(boss);
        }
        level.addFreshEntityWithPassengers(mob);
        lastMade = mob;
        mob.setTarget(pickTarget(mob.position(), targets));
        Specials.onSpawn(level, gs, mob, e);
        if (mob instanceof EyeBats.EyeBat && EyeBats.swarms(e)) EyeBats.gather(level, mob, e, pc);
        Progress.met(gs, e);
        if (e.pack) {
            // Pack mobs arrive on a lightning strike. It is only for show: no fire, no damage.
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
            if (bolt != null) {
                bolt.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                bolt.setVisualOnly(true);
                level.addFreshEntity(bolt);
            }
        }
        level.sendParticles(ParticleTypes.SOUL, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, boss ? 60 : 12, 0.3, 0.6, 0.3, 0.02);
        if (boss) Notices.all(level, Notices.card(Items.WITHER_SKELETON_SKULL, ChatFormatting.RED, e.name == null || e.name.isEmpty() ? "A boss" : e.name, "The boss has arrived!", "").danger());
        return true;
    }

    /** How much harder than on the first night things hit tonight. */
    static double nightDamage(ServerLevel level) {
        return 1 + NbConfig.settings.damagePerRound * GameState.get(level).round;
    }

    private static void scale(Mob mob, Attribute a, double mult) {
        AttributeInstance inst = mob.getAttribute(a);
        if (inst != null && mult > 0 && mult != 1.0) inst.setBaseValue(inst.getBaseValue() * mult);
    }

    /** Picks a standable top surface near the anchor player, preferring spots away from everyone. */
    static int roadSpawns, openSpawns;

    static BlockPos findSpawn(ServerLevel level, GameState gs, List<ServerPlayer> targets, ServerPlayer anchor) {
        return findSpawn(level, gs, targets, anchor, false);
    }

    /** With road: a share of the time, the far end of a road near the anchor (Grid.arrivals), if one is in range. */
    static BlockPos findSpawn(ServerLevel level, GameState gs, List<ServerPlayer> targets, ServerPlayer anchor, boolean road) {
        Settings s = NbConfig.settings;
        // A burning flare calls them (0.161.0): the players' own choice of where goes before any chance.
        BlockPos flare = road ? Flares.arrival(level, gs, targets, anchor) : null;
        if (flare != null) return flare;
        // Down in the Crypt they come along its passages, never on the roof over it (0.173.0).
        if (Dungeon.inside(gs, anchor.getX(), anchor.getY(), anchor.getZ()) != null) {
            BlockPos d = Dungeon.spawn(level, gs, targets, anchor, RNG);
            if (d != null) {
                level.sendParticles(ParticleTypes.LARGE_SMOKE, d.getX() + 0.5, d.getY() + 0.8, d.getZ() + 0.5, 8, 0.4, 0.6, 0.4, 0.01);
                return d;
            }
        }
        if (road && gs.grid && s.destinationAmbushShare > 0 && !gs.sites.isEmpty() && RNG.nextDouble() < s.destinationAmbushShare) {
            BlockPos a = ambush(level, gs, targets, anchor);
            if (a != null) {
                ambushSpawns++;
                level.sendParticles(ParticleTypes.LARGE_SMOKE, a.getX() + 0.5, a.getY() + 0.8, a.getZ() + 0.5, 8, 0.4, 0.6, 0.4, 0.01);
                return a;
            }
        }
        if (road && gs.grid && s.roadArrivalShare > 0 && RNG.nextDouble() < s.roadArrivalShare) {
            BlockPos r = roadArrival(level, gs, targets, anchor);
            if (r != null) {
                roadSpawns++;
                level.sendParticles(ParticleTypes.LARGE_SMOKE, r.getX() + 0.5, r.getY() + 0.8, r.getZ() + 0.5, 8, 0.4, 0.6, 0.4, 0.01);
                return r;
            }
        }
        openSpawns++;
        int r = Math.max(4, s.spawnRadius);
        List<BlockPos> good = scan(level, gs, targets, anchor, r, 12);
        // 0.68.0: never closer than minSpawnDistance to any player. Nothing fair in reach: look twice as far and high,
        // then at any road end; failing that there is no spot (null), and the caller does without - a monster is not
        // dropped beside the player as it used to be (the old farthest-even-if-close spot, or the player's own block).
        if (good.isEmpty()) good = scan(level, gs, targets, anchor, r * 2, 24);
        if (!good.isEmpty()) return Heat.pick(level, gs, good, anchor.getX(), anchor.getZ(), RNG);
        if (gs.grid) {
            BlockPos far = roadArrival(level, gs, targets, anchor, s.minSpawnDistance, Math.max(s.roadArrivalMax, r) * 2);
            if (far != null) return far;
        }
        noRoomSpawns++;
        return null;
    }

    /** Spawns the search found no fair spot for (debug state). */
    static int noRoomSpawns;

    /** Ground within r across and dy up or down of the anchor, at least minSpawnDistance from every player. */
    private static List<BlockPos> scan(ServerLevel level, GameState gs, List<ServerPlayer> targets, ServerPlayer anchor, int r, int dy) {
        return scan(level, gs, targets, anchor.getBlockX(), anchor.getBlockY(), anchor.getBlockZ(), r, dy);
    }

    static List<BlockPos> scan(ServerLevel level, GameState gs, List<ServerPlayer> targets, int ax, int ay, int az, int r, int dy) {
        Settings s = NbConfig.settings;
        double minSq = (double) s.minSpawnDistance * s.minSpawnDistance;
        List<BlockPos> good = new ArrayList<>();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int x = ax + dx, z = az + dz;
                if (!level.hasChunk(x >> 4, z >> 4)) continue;
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                if (y <= level.getMinBuildHeight() || Math.abs(y - ay) > dy) continue;
                // The island's block is where everyone mines: monsters never arrive on it.
                if (x == gs.origin.getX() && z == gs.origin.getZ()) continue;
                if (Islands.idle(gs, x, z, targets) || HallowLamp.covers(gs, x + 0.5, y, z + 0.5)) continue;
                m.set(x, y - 1, z);
                if (level.getBlockState(m).getBlock() instanceof Gear.Pad) continue;       // it will not be there long
                if (level.getBlockState(m).getCollisionShape(level, m).isEmpty() || !level.getFluidState(m).isEmpty()) continue;
                double nearest = Double.MAX_VALUE;
                for (ServerPlayer p : targets) nearest = Math.min(nearest, p.distanceToSqr(x + 0.5, y, z + 0.5));
                if (nearest >= minSq) good.add(new BlockPos(x, y, z));
            }
        }
        return good;
    }

    /** Open air a fair way out from the anchor, about its height, clear of every player: for a Coffinwright to float in at. */
    static BlockPos airSpot(ServerLevel level, List<ServerPlayer> targets, ServerPlayer anchor) {
        if (Dungeon.inside(GameState.get(level), anchor.getX(), anchor.getY(), anchor.getZ()) != null) return Dungeon.spawn(level, GameState.get(level), targets, anchor, RNG);
        double minSq = Math.pow(Math.max(12, NbConfig.settings.minSpawnDistance), 2);
        for (int i = 0; i < 24; i++) {
            double a = RNG.nextDouble() * Math.PI * 2, d = 16 + RNG.nextDouble() * 8;
            BlockPos p = BlockPos.containing(anchor.getX() + Math.cos(a) * d, anchor.getY() + 1 + RNG.nextInt(4), anchor.getZ() + Math.sin(a) * d);
            if (!level.hasChunk(p.getX() >> 4, p.getZ() >> 4)) continue;
            boolean clear = !HallowLamp.covers(GameState.get(level), p);
            for (int k = -1; k <= 2 && clear; k++) clear = level.getBlockState(p.above(k)).getCollisionShape(level, p.above(k)).isEmpty();
            for (ServerPlayer pl : targets) if (pl.distanceToSqr(p.getX() + 0.5, p.getY(), p.getZ() + 0.5) < minSq) clear = false;
            if (clear) return p;
        }
        return null;
    }

    private static BlockPos roadArrival(ServerLevel level, GameState gs, List<ServerPlayer> targets, ServerPlayer anchor) {
        return roadArrival(level, gs, targets, anchor, NbConfig.settings.roadArrivalMin, NbConfig.settings.roadArrivalMax);
    }

    private static BlockPos roadArrival(ServerLevel level, GameState gs, List<ServerPlayer> targets, ServerPlayer anchor, int min, int max) {
        Settings s = NbConfig.settings;
        double lo = (double) min * min, hi = (double) max * max;
        double minSq = (double) s.minSpawnDistance * s.minSpawnDistance;
        List<BlockPos> good = new ArrayList<>();
        for (BlockPos a : Grid.arrivals(gs)) {
            double d = anchor.distanceToSqr(a.getX() + 0.5, a.getY(), a.getZ() + 0.5);
            if (d < lo || d > hi || !level.hasChunk(a.getX() >> 4, a.getZ() >> 4)) continue;
            boolean clear = true;
            for (ServerPlayer p : targets) if (p.distanceToSqr(a.getX() + 0.5, a.getY(), a.getZ() + 0.5) < minSq) clear = false;
            BlockPos stand = clear ? standing(level, a) : null;
            if (stand != null && !HallowLamp.covers(gs, stand)) good.add(stand);
        }
        return good.isEmpty() ? null : Heat.pick(level, gs, good, anchor.getX(), anchor.getZ(), RNG);
    }

    static int ambushSpawns;

    /** An ambush marker of the destination the anchor is inside (0.70.1), clear of every player; null when none. */
    private static BlockPos ambush(ServerLevel level, GameState gs, List<ServerPlayer> targets, ServerPlayer anchor) {
        double minSq = (double) NbConfig.settings.minSpawnDistance * NbConfig.settings.minSpawnDistance;
        List<BlockPos> good = new ArrayList<>();
        for (Map.Entry<String, GameState.Site> e : gs.sites.entrySet()) {
            GameState.Site site = e.getValue();
            if (!site.inside(anchor.getX(), anchor.getY(), anchor.getZ()) || !Grid.hasSite(gs, e.getKey())) continue;
            for (BlockPos a : site.ambushes) {
                if (!level.hasChunk(a.getX() >> 4, a.getZ() >> 4)) continue;
                boolean clear = true;
                for (ServerPlayer p : targets) if (p.distanceToSqr(a.getX() + 0.5, a.getY(), a.getZ() + 0.5) < minSq) clear = false;
                BlockPos stand = clear ? standing(level, a) : null;
                if (stand != null && !HallowLamp.covers(gs, stand)) good.add(stand);
            }
        }
        return good.isEmpty() ? null : good.get(RNG.nextInt(good.size()));
    }

    /** Somewhere to stand at or near that spot: a solid block with two of air over it, a few blocks up or down. */
    private static BlockPos standing(ServerLevel level, BlockPos at) {
        for (int dy = 3; dy >= -4; dy--) {
            BlockPos p = at.above(dy);
            if (!level.getBlockState(p.below()).getCollisionShape(level, p.below()).isEmpty()
                    && level.getBlockState(p).getCollisionShape(level, p).isEmpty()
                    && level.getBlockState(p.above()).getCollisionShape(level, p.above()).isEmpty()
                    && level.getFluidState(p).isEmpty()) return p;
        }
        return null;
    }

    // ================================================================ rewards and damage

    static void onWaveMobDeath(Mob mob, DamageSource src) {
        if (!(mob.level() instanceof ServerLevel level)) return;
        GameState gs = GameState.get(level.getServer());
        if (purging) return;
        ServerPlayer killer = src.getEntity() instanceof ServerPlayer sp ? sp
                : mob.getKillCredit() instanceof ServerPlayer sp2 ? sp2 : null;
        if (killer == null) {
            // A helper got it (a bought golem, another mod's turret...): nobody's kill, but the team is still paid.
            if (src.getEntity() != null && !(src.getEntity() instanceof Player) && !src.getEntity().getPersistentData().getBoolean(WAVE)) {
                List<ServerPlayer> team = targets(level, gs);
                double share = team.isEmpty() ? 1.0 : NbConfig.settings.sharedRewards ? teamShare(team.size()) : 1.0 / team.size();
                for (ServerPlayer p : team) reward(p, gs, mob.getPersistentData().getInt(EMERALDS) * share);
                gs.setDirty();
            }
            return;
        }
        int base = mob.getPersistentData().getInt(EMERALDS);
        RunPlayer krp = gs.players.get(killer.getUUID());
        if (krp != null) krp.kills++;
        Profiles.get(killer).totalKills++;
        if (NbConfig.settings.sharedRewards) {
            List<ServerPlayer> team = targets(level, gs);
            double share = teamShare(team.size());
            for (ServerPlayer p : team) reward(p, gs, base * share);
        } else {
            reward(killer, gs, base);
        }
        if (!EyeBats.unpaid(mob)) {        // a cluster of bats is one monster's worth of luck, not ten
            Powerups.maybeDrop(level, gs, mob.position());
            Gunsmith.maybeDropCase(level, mob);
        }
        gs.setDirty();
    }

    /** Each player's part of a kill's pay with sharedRewards (splitKillPay: about a solo player's money each). */
    static double teamShare(int players) {
        Settings s = NbConfig.settings;
        if (!s.splitKillPay || players <= 1) return 1.0;
        return 1.0 / (1.0 + Math.max(0, s.extraPlayerMult) * (players - 1));
    }

    static void reward(ServerPlayer p, GameState gs, double base) {
        Settings s = NbConfig.settings;
        RunPlayer rp = gs.players.get(p.getUUID());
        if (rp == null || base <= 0) return;
        double mult = s.emeraldMult * (1 + 0.10 * Profiles.get(p).level("fortune"));
        if (rp.perks.contains("scavenger")) mult *= 1.5;
        if (gs.bloodMoon) mult *= s.bloodMoonPay;
        if (p.server.overworld().getGameTime() < gs.doubleUntil) mult *= 2;
        rp.emeraldCarry += base * mult;
        Ledger.earned(p, base * mult);
        rp.emeralds += base * mult;
        int whole = (int) rp.emeraldCarry;
        if (whole > 0) {
            rp.emeraldCarry -= whole;
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.EMERALD, whole));
        }
    }

    static float damageTakenMult(ServerPlayer p) {
        Settings s = NbConfig.settings;
        float m = (float) Math.max(0.15, 1.0 - s.assistDamageTakenPerLevel * assist(p));
        RunPlayer rp = GameState.get(p.server).players.get(p.getUUID());
        if (rp != null && rp.perks.contains("ironskin")) m *= 0.8F;
        return m * Tarot.taken(p);
    }

    /**
     * 0.128.0: how much tougher a monster on night n is than it was when monsters gained +10% health a night - the
     * pace Eclipse weapons, grenades, sentries and traps were tuned to. Those multiply their damage by this, so they
     * keep up (see toolsKeepUp, off since 0.129.0: then this is always 1). Never below 1.
     */
    static double keepUp(int night) {
        Settings s = NbConfig.settings;
        if (!s.toolsKeepUp || night <= 1 || s.healthPerRound <= 0.10) return 1.0;
        return (1.0 + s.healthPerRound * (night - 1)) / (1.0 + 0.10 * (night - 1));
    }

    /** keepUp for tonight (the night being fought, or the next one by day). */
    static double keepUpNow() {
        var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return 1.0;
        GameState gs = GameState.get(server);
        return keepUp(gs.roundActive ? gs.round + 1 : Math.max(1, gs.round));
    }

    /** Multiplier for damage a player deals; a negative value means "kill outright". */
    static float damageDealtMult(ServerPlayer a, LivingEntity target) {
        Settings s = NbConfig.settings;
        GameState gs = GameState.get(a.server);
        CompoundTag data = target.getPersistentData();
        if (data.getBoolean(WAVE) && !data.getBoolean(BOSS) && !(target instanceof Guardians.Guardian) && a.server.overworld().getGameTime() < gs.instaUntil) return -1F;
        float m = (float) (1.0 + s.assistDamageDealtPerLevel * assist(a));
        if (!Melee.swiping) m *= (float) (1.0 + s.tierDamageBonus * Weapons.tier(a.getMainHandItem()));
        RunPlayer rp = gs.players.get(a.getUUID());
        if (rp != null && rp.perks.contains("deadeye")) m *= 1.25F;
        return m;
    }

    /** Emeralds in the pockets, an emerald block counting nine (0.37.0). */
    static int emeralds(ServerPlayer p) {
        int n = Purse.in(p);
        Inventory inv = p.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            ItemStack st = inv.getItem(i);
            if (st.is(Items.EMERALD)) n += st.getCount();
            else if (st.is(Items.EMERALD_BLOCK)) n += 9 * st.getCount();
        }
        return n;
    }

    /** Loose emeralds first; then as many blocks as it takes, with the change handed back as emeralds. */
    static boolean pay(ServerPlayer p, int cost) {
        if (cost <= 0 || p.isCreative()) return true;
        if (emeralds(p) < cost) return false;
        Ledger.spent(p, cost);
        Tarot.paid(p, cost);
        cost -= Purse.take(p, cost);
        if (cost <= 0) return true;
        Inventory inv = p.getInventory();
        int loose = inv.clearOrCountMatchingItems(st -> st.is(Items.EMERALD), cost, p.inventoryMenu.getCraftSlots());
        int rest = cost - loose;
        if (rest > 0) {
            int blocks = (rest + 8) / 9;
            inv.clearOrCountMatchingItems(st -> st.is(Items.EMERALD_BLOCK), blocks, p.inventoryMenu.getCraftSlots());
            int change = blocks * 9 - rest;
            if (change > 0) ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.EMERALD, change));
        }
        return true;
    }

    // ================================================================ presentation

    private static void updateBar(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        if (bar == null) bar = new ServerBossEvent(Component.empty(), BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.PROGRESS);
        for (ServerPlayer p : all) bar.addPlayer(p);
        for (ServerPlayer p : new ArrayList<>(bar.getPlayers())) if (!all.contains(p)) bar.removePlayer(p);
        long gt = level.getGameTime();
        // The timed power-ups, for the spinning icons beside the bar (PowerupHud). Sent while one runs, and once at the end.
        int dLeft = (int) Math.max(0, gs.doubleUntil - gt), iLeft = (int) Math.max(0, gs.instaUntil - gt);
        if (dLeft > 0 || iLeft > 0 || powerupsShown) {
            for (ServerPlayer p : all) Net.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p), new Net.Powerups(dLeft, iLeft));
            powerupsShown = dLeft > 0 || iLeft > 0;
        }
        if (gs.roundActive) {
            int left = Math.max(0, gs.toSpawn) + Math.max(0, gs.bossToSpawn) + alive;
            bar.setName(Component.literal((gs.bloodMoon ? "Blood Moon" : "Night " + (gs.round + 1)) + "  -  " + left + " left").withStyle(ChatFormatting.RED));
            bar.setColor(BossEvent.BossBarColor.RED);
            bar.setProgress(gs.roundTotal <= 0 ? 0 : Math.max(0F, Math.min(1F, left / (float) gs.roundTotal)));
        } else {
            long dayTime = level.getDayTime() % 24000L;
            int nightStart = NbConfig.settings.nightStartTime;
            if (dayTime < nightStart) {
                long secs = (nightStart - dayTime) / 20;
                bar.setName(Component.literal("Day " + (gs.round + 1) + "  -  nightfall in " + (secs / 60) + ":" + String.format("%02d", secs % 60)).withStyle(ChatFormatting.YELLOW));
                bar.setColor(BossEvent.BossBarColor.YELLOW);
                bar.setProgress(Math.max(0F, Math.min(1F, 1F - dayTime / (float) nightStart)));
            } else {
                bar.setName(Component.literal("Night survived  -  dawn is coming").withStyle(ChatFormatting.GREEN));
                bar.setColor(BossEvent.BossBarColor.GREEN);
                bar.setProgress(1F);
            }
        }
    }

    /** The stars each player's screen was last told about (the tracker in the corner of the screen). */
    private static final Map<UUID, String> starsShown = new HashMap<>();

    private static final Map<UUID, Integer> moodShown = new HashMap<>();

    /** The hour, for each player's sky and music: 0 day, 1 night, 2 a night with a boss out, 3 a blood moon, 4 a pack night with neither. */
    private static int mood(ServerLevel level, GameState gs) {
        if (!gs.roundActive) return 0;
        if (gs.bloodMoon) return 3;
        if (gs.bossToSpawn > 0) return 2;
        for (Mob m : waveMobs(level)) if (m.getPersistentData().getBoolean(BOSS)) return 2;
        return isPackNight(gs.round + 1) ? 4 : 1;
    }

    /** The tracker's stars, and the team's keys (-1 where a run has no gates to open: the key line stays hidden). */
    static void syncStars(ServerPlayer p, boolean always) {
        int stars = Profiles.get(p).shards;
        GameState gs = GameState.get(p.server);
        int keys = gs.grid && NbConfig.zones.size() > 1 ? Math.min(gs.keys, 999) : -1;
        // 0.117.0: and the player's perks, for the inventory screen (PerkHud).
        List<String> perks = new ArrayList<>();
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (rp != null) {
            for (String id : rp.perks) {
                NbConfig.PerkDef d = NbConfig.settings.perks.get(id);
                if (d != null) perks.add(id + "\t" + d.name + "\t" + d.desc);
            }
            NbConfig.PerkDef sw = NbConfig.settings.perks.get("second_wind");
            if (rp.selfRevives > 0 && sw != null && !rp.perks.contains("second_wind"))
                perks.add("second_wind\t" + sw.name + (rp.selfRevives > 1 ? " x" + rp.selfRevives : "") + "\t" + sw.desc);
        }
        float reload = Quickhands.speed(p, false), shell = Quickhands.speed(p, true);   // 0.190.0: the client's hands keep pace
        String both = stars + "/" + keys + "/" + String.join("|", perks) + "/" + reload + "/" + shell;
        String shown = starsShown.put(p.getUUID(), both);
        if (always || !both.equals(shown)) Net.sendStars(p, stars, keys, perks, reload, shell);
    }

    static void onLogout(ServerPlayer p) {
        starsShown.remove(p.getUUID());
        moodShown.remove(p.getUUID());
        if (bar != null) bar.removePlayer(p);
        ready.remove(p.getUUID());
        reviveProgress.remove(p.getUUID());
        reviveKeys.remove(p.getUUID());
        nearDowned.remove(p.getUUID());
        assistNow.remove(p.getUUID());
        regenClock.remove(p.getUUID());
        Profiles.save(p.getUUID());
    }

    static void onLogin(ServerPlayer p) {
        syncStars(p, true);
        Tarot.onLogin(p);
        WorldMap.forget(p);
        Gear.forget(p);
        Looks.forget(p);
        GameState gs = GameState.get(p.server);
        RunPlayer rp = gs.players.get(p.getUUID());
        if (rp == null) return;
        applyAttributes(p, gs);
        if (rp.downed && !gs.roundActive) revive(p, gs, false);
    }

    static void title(ServerPlayer p, Component title, Component subtitle) {
        p.connection.send(new ClientboundSetTitlesAnimationPacket(10, 60, 20));
        p.connection.send(new ClientboundSetSubtitleTextPacket(subtitle));
        p.connection.send(new ClientboundSetTitleTextPacket(title));
    }

    static void sound(ServerPlayer p, String id, float volume, float pitch) {
        ResourceLocation rl = ResourceLocation.tryParse(id == null ? "" : id);
        if (rl == null || id.isEmpty()) return;
        SoundEvent se = ForgeRegistries.SOUND_EVENTS.getValue(rl);
        // Unregistered ids still play if a resource pack defines them, which is how custom music gets in.
        if (se == null) se = SoundEvent.createVariableRangeEvent(rl);
        p.playNotifySound(se, SoundSource.MASTER, volume, pitch);
    }

    /** The answer to something this player did: a line over their hotbar. */
    static void tell(ServerPlayer p, String msg, ChatFormatting color) {
        Notices.to(p, Notices.line(Component.literal(msg), color));
    }
}
