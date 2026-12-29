package dev.nightblock;

import dev.nightblock.NbConfig.Settings;
import dev.nightblock.NbConfig.WeaponDef;
import dev.nightblock.NbConfig.WonderDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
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
 * Step 2: eight kinds of challenge, each with its own crater (Kind), picked to show off the weapon's trick.
 */
final class Trials {
    private Trials() {}

    static final ResourceKey<Level> MOON = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(Nightblock.MODID, "moon"));
    static final String SAVE = "NbTrial", FAILS = "NbTrialFails", MOB = "NbMoonEcho";
    /** Craters, one per player on the moon at once, this far apart along x. */
    static final int SPACING = 2000, FLOOR = 64;
    /** Ticks between the end of a trial and going home, so the result can be seen. */
    static final int LINGER = 40, WAKE = 30;

    /**
     * The eight kinds of challenge (step 2), each with its own crater. r: the crater's radius (0: no bowl); b: where
     * the invisible wall stands; x, z, yaw: where the player arrives.
     */
    enum Kind {
        RUSH("rush", 14, 17, -9, 0, -90, "Clear them all!", "A crowd is coming at you"),
        FILE("file", 0, 28, -1, 0, -90, "Down the trench!", "They come at you in a line"),
        BRUTE("brute", 11, 14, -8, 0, -90, "Bring down the brute!", "One huge monster, coming slowly"),
        SURROUNDED("surrounded", 12, 15, 0, 0, -90, "Surrounded!", "They rise all around you"),
        HIDING("hiding", 14, 17, -10, 0, -90, "They are hiding!", "Reach the ones behind the rocks"),
        FAR("far", 22, 25, -16, 0, -90, "Far away!", "Reach the ones on the pillars"),
        RUN("run", 0, 14, -9, 0, 0, "Keep moving!", "A pack is chasing you"),
        BUILDING("building", 14, 17, -9, 0, -90, "Wave after wave!", "Each wave is bigger");

        final String id, title, sub;
        final int r, b, x, z;
        final float yaw;

        Kind(String id, int r, int b, int x, int z, float yaw, String title, String sub) {
            this.id = id;
            this.r = r;
            this.b = b;
            this.x = x;
            this.z = z;
            this.yaw = yaw;
            this.title = title;
            this.sub = sub;
        }

        static Kind of(String id) {
            if (id != null) for (Kind k : values()) if (k.id.equalsIgnoreCase(id.trim())) return k;
            return null;
        }
    }

    /** Which challenge shows off each Eclipse weapon's trick (moon-trial-design.md); a wonder's "trial" overrides it. */
    private static final Map<String, Kind> KINDS = new HashMap<>();

    static {
        for (String id : List.of("glimmer_lance", "piledriver", "centipede", "black_hole")) KINDS.put(id, Kind.FILE);
        for (String id : List.of("storm_singer", "hot_potato", "horde_roller", "block_party", "bubble_burster", "reapers_garden", "midas_touch",
                "turncoat", "trinity")) KINDS.put(id, Kind.RUSH);
        for (String id : List.of("spectrum", "debt_collector", "glassmaker", "last_rites")) KINDS.put(id, Kind.BRUTE);
        for (String id : List.of("life_insurance", "locust", "inhale_exhale", "stasis", "timekeeper", "marionette", "sentry_box"))
            KINDS.put(id, Kind.SURROUNDED);
        for (String id : List.of("phantom", "wormhole", "ricochet_rabbit", "rebound", "double_helix", "switchboard")) KINDS.put(id, Kind.HIDING);
        for (String id : List.of("snowball", "rainmaker", "constellation", "faultline", "bullet_garden")) KINDS.put(id, Kind.FAR);
        for (String id : List.of("backblast", "roadrunner", "exit_wound", "echo_chamber", "quartermaster")) KINDS.put(id, Kind.RUN);
        for (String id : List.of("harvester", "jackpot", "metronome", "kaleidoscope", "overclock")) KINDS.put(id, Kind.BUILDING);
    }

    static Kind kindOf(WonderDef w) {
        Kind k = w == null ? null : Kind.of(w.trial);
        return k != null ? k : w == null ? Kind.RUSH : KINDS.getOrDefault(w.id, Kind.RUSH);
    }

    static final class Trial {
        UUID who;
        int arena, total, wave;
        int[] waves = {0};
        Kind kind;
        WonderDef w;
        long start, ends, doneAt = -1;
        boolean won, spawned;
        final List<UUID> mobs = new ArrayList<>();
        ServerBossEvent bar;
    }

    private static final Map<UUID, Trial> ACTIVE = new HashMap<>();

    /** In a trial now, with their own things put by. */
    static boolean trying(ServerPlayer p) {
        return p.getPersistentData().contains(SAVE);
    }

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

    static int seconds(Kind k) {
        Settings s = NbConfig.settings;
        Integer v = s.trialKindSeconds == null ? null : s.trialKindSeconds.get(k.id);
        return Math.max(5, v != null ? v : s.trialSeconds);
    }

    // ------------------------------------------------------------------ going

    /** Sends the player to the moon to tame this wonder. False if the moon is missing (the gun then changes at once). */
    static boolean start(ServerPlayer p, WonderDef w, int cost, BlockPos nexus) {
        return start(p, w, cost, nexus, null);
    }

    /** As above; force: this kind of challenge instead of the weapon's own (the test command). */
    static boolean start(ServerPlayer p, WonderDef w, int cost, BlockPos nexus, Kind force) {
        ServerLevel moon = p.server.getLevel(MOON);
        if (moon == null) return false;
        Settings s = NbConfig.settings;
        ItemStack held = p.getMainHandItem();
        int slot = p.getInventory().selected;
        Kind kind = force != null ? force : kindOf(w);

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
        if (kind == Kind.RUN && "quartermaster".equals(w.id)) {
            // the one weapon that works with a second gun: a plain pistol beside it
            ItemStack pistol = Weapons.create(Weapons.byId(s.trialSidearm));
            if (!pistol.isEmpty()) p.getInventory().setItem((slot + 1) % 9, pistol);
        }

        int arena = freeArena();
        BlockPos c = centre(arena);
        build(moon, c, kind);
        // Survival on the moon: its rock and dust can be broken (Moon Dust comes home); the crater is rebuilt each visit.
        p.setGameMode(GameType.SURVIVAL);
        p.removeAllEffects();
        p.clearFire();
        p.setHealth(p.getMaxHealth());
        Moon.lighten(p, true);
        p.teleportTo(moon, c.getX() + kind.x + 0.5, ground(moon, c.getX() + kind.x, c.getZ() + kind.z), c.getZ() + kind.z + 0.5, kind.yaw, 0F);

        double a = Game.assist(p);
        Trial t = new Trial();
        t.who = p.getUUID();
        t.arena = arena;
        t.kind = kind;
        t.w = w;
        long now = p.server.overworld().getGameTime();
        t.start = now + WAKE;
        t.ends = t.start + Math.round(seconds(kind) * 20 * (1 + 0.08 * a));
        int n = Math.max(1, s.trialRushMonsters);
        t.total = switch (kind) {
            case BRUTE -> 1;
            case HIDING, FAR -> Math.max(4, (int) Math.round(8 * (1 - 0.05 * a)));
            case RUN -> Math.max(4, (int) Math.round(10 * (1 - 0.05 * a)));
            default -> Math.max(4, (int) Math.round(n * (1 - 0.05 * a)));
        };
        if (kind == Kind.BUILDING) {
            int w1 = Math.max(2, Math.round(t.total * 0.25F)), w2 = Math.max(2, Math.round(t.total * 0.33F));
            t.waves = new int[]{w1, w2, Math.max(3, t.total - w1 - w2)};
        } else t.waves = new int[]{t.total};
        t.bar = new ServerBossEvent(Component.literal("The moon is waking...").withStyle(ChatFormatting.RED), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.PROGRESS);
        t.bar.addPlayer(p);
        ACTIVE.put(t.who, t);
        music(p, "moon");

        Game.title(p, Component.literal(kind.title).withStyle(ChatFormatting.RED), Component.literal(kind.sub));
        moon.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8F, 0.6F);
        return true;
    }

    /** The trial's music starts when they are there, and is over when the trial is (Soundtrack). */
    private static void music(ServerPlayer p, String pool) {
        Net.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> p), new Net.ArenaMusic(pool, 1.0F));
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

    /** The y to stand at on top of the ground at x, z (ignoring the invisible wall). */
    private static double ground(ServerLevel moon, int x, int z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(x, FLOOR + 16, z);
        while (m.getY() > FLOOR - 8 && (moon.getBlockState(m).isAir() || moon.getBlockState(m).is(Blocks.LIGHT) || moon.getBlockState(m).is(Blocks.BARRIER))) m.move(0, -1, 0);
        return m.getY() + 1;
    }

    // ------------------------------------------------------------------ the craters

    /** The hiding walls (x, z of their middle) and the far pillars (x, z of their corner, height). */
    private static final int[][] WALLS = {{4, -9}, {4, -3}, {4, 3}, {4, 9}};
    private static final int[][] PILLARS = {{3, -12, 5}, {6, 5, 6}, {9, -4, 4}, {12, 11, 7}, {14, -10, 6}, {17, 2, 5}};
    private static final int TRENCH_TO = 26, OUTSIDE = 14, WRECK = 6;

    /** The ground's height (blocks above FLOOR) at dx, dz from the centre, and whether that column is a rock feature. */
    private static int surface(Kind k, int dx, int dz) {
        double d = Math.hypot(dx, dz);
        int base;
        if (k.r <= 0) base = d <= k.b + 1 ? 0 : (int) Math.round(1.2 * Math.sin(Math.min(Math.PI, Math.PI * (d - k.b - 1) / 2)));
        else if (d <= k.r) base = (int) Math.round(-2.0 * (1 - (d / k.r) * (d / k.r)));
        else if (d <= k.r + 4) base = (int) Math.round(1.6 * Math.sin(Math.PI * (d - k.r) / 4));
        else base = 0;
        // the mound the saucer ploughed up coming down, flat on top so it sits level, high enough to see over the rim
        double ds = Math.hypot(dx, dz + k.b + WRECK);
        if (ds <= 9) base = Math.max(base, ds <= 5 ? 3 : (int) Math.round(3 * (9 - ds) / 4));
        return base + feature(k, dx, dz);
    }

    /** How high a rock feature rises above the ground here (0: none). */
    private static int feature(Kind k, int dx, int dz) {
        switch (k) {
            case FILE -> {
                boolean pit = Math.abs(dx) <= 3 && Math.abs(dz) <= 3, trench = dz == 0 && dx > 3 && dx <= TRENCH_TO;
                return pit || trench ? 0 : 4;
            }
            case RUN -> {
                return Math.hypot(dx, dz) <= 5 ? 4 : 0;
            }
            case HIDING -> {
                for (int[] w : WALLS) if (dx == w[0] && Math.abs(dz - w[1]) <= 2) return 4;
                return 0;
            }
            case FAR -> {
                for (int[] p : PILLARS) if ((dx == p[0] || dx == p[0] + 1) && (dz == p[1] || dz == p[1] + 1)) return p[2];
                return 0;
            }
            default -> {
                return 0;
            }
        }
    }

    private static int hash(int x, int y, int z) {
        int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
        h ^= h >>> 13;
        return Math.abs(h * 0x5bd1e995);
    }

    private static boolean light(Kind k, int dx, int dz) {
        if (k == Kind.FILE) return (dz == 2 || dz == -2) && dx % 6 == 0 && dx >= 0 && dx <= TRENCH_TO;
        int lr = Math.max(6, (k.r > 0 ? k.r : k.b) - 3);
        double d = Math.hypot(dx, dz);
        return dx == 0 && dz == 0 || Math.abs(d - lr) < 0.5 && hash(dx, 0, dz) % 7 == 0;
    }

    /**
     * A fresh crater of this kind: every block of the area is set to what the crater should be, so whatever an earlier
     * trial broke, dug or left is put right. The ground is Regolith over Moon Rock; walls and pillars are Moon Rock; an
     * invisible wall (barrier) rings the play area; a crashed saucer lies just outside it.
     */
    static void build(ServerLevel moon, BlockPos c, Kind k) {
        int g = k.b + OUTSIDE;
        for (Entity e : moon.getEntities((Entity) null, new AABB(c).inflate(g + 4, 30, g + 4), e -> !(e instanceof Player))) e.discard();
        BlockState air = Blocks.AIR.defaultBlockState(), regolith = Moon.REGOLITH.get().defaultBlockState(), rock = Moon.ROCK.get().defaultBlockState();
        BlockState barrier = Blocks.BARRIER.defaultBlockState(), lamp = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 11);
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -g; dx <= g; dx++) {
            for (int dz = -g; dz <= g; dz++) {
                double d = Math.hypot(dx, dz);
                boolean inside = d <= g;
                int top = surface(k, dx, dz), feat = feature(k, dx, dz);
                boolean wall = Math.abs(d - k.b) < 0.75, lit = light(k, dx, dz);
                for (int y = -6; y <= 16; y++) {
                    BlockState want = air;
                    if (inside && y >= -5 && y <= top) {
                        int h = hash(dx, y, dz);
                        if (feat > 0 && y > top - feat) want = h % 9 == 0 ? regolith : rock;
                        else if (y == top) want = h % 11 == 0 ? rock : regolith;
                        else want = h % 4 == 0 ? regolith : rock;
                    } else if (inside && wall && y > top && y <= 10) want = barrier;
                    else if (inside && lit && y == top + 3) want = lamp;
                    m.set(c.getX() + dx, c.getY() + y, c.getZ() + dz);
                    if (moon.getBlockState(m) != want) moon.setBlock(m, want, 2);
                }
            }
        }
        wreck(moon, c, k);
    }

    /** The crashed saucer and its unlucky crew, outside the invisible wall where the player can see them. */
    private static void wreck(ServerLevel moon, BlockPos c, Kind k) {
        int dz = -(k.b + WRECK);
        BlockPos at = new BlockPos(c.getX(), (int) ground(moon, c.getX(), c.getZ() + dz), c.getZ() + dz);
        if (Props.ALL.containsKey("crashed_saucer")) Props.placeBig(moon, at, "crashed_saucer", Direction.SOUTH);
        // its crew: two run through by shards of their own ship, and a head someone (something?) put on a pike
        Object[][] crew = {{-5, 3, "impaled_alien", Direction.SOUTH}, {5, 4, "impaled_alien", Direction.SOUTH}, {1, 6, "alien_head_pike", Direction.SOUTH}};
        for (Object[] one : crew) {
            if (!Props.ALL.containsKey((String) one[2])) continue;
            int x = c.getX() + (int) one[0], z = c.getZ() + dz + (int) one[1];
            BlockPos q = new BlockPos(x, (int) ground(moon, x, z), z);
            BlockState st = Props.ALL.get((String) one[2]).get().defaultBlockState();
            if (st.hasProperty(HorizontalDirectionalBlock.FACING)) st = st.setValue(HorizontalDirectionalBlock.FACING, (Direction) one[3]);
            if (moon.getBlockState(q).isAir()) moon.setBlock(q, st, 2);
        }
    }

    // ------------------------------------------------------------------ the monsters

    private static Mob echo(ServerLevel moon, EntityType<? extends Mob> type, ServerPlayer p, double x, double z, double health, boolean still) {
        Mob z0 = type.create(moon);
        if (z0 == null) return null;
        z0.moveTo(x, ground(moon, (int) Math.floor(x), (int) Math.floor(z)), z, 90F, 0F);
        if (z0 instanceof Zombie zb) zb.setBaby(false);
        z0.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        z0.setHealth(z0.getMaxHealth());
        z0.setPersistenceRequired();
        z0.setCanPickUpLoot(false);
        if (still) {
            z0.setNoAi(true);
            z0.lookAt(p, 360F, 360F);
            z0.setYHeadRot(z0.getYRot());
        }
        CompoundTag d = z0.getPersistentData();
        d.putBoolean(Game.WAVE, true);
        d.putBoolean(MOB, true);
        d.putInt(Game.EMERALDS, 0);
        moon.addFreshEntity(z0);
        Moon.lighten(z0, true);
        if (!still) z0.setTarget(p);
        moon.sendParticles(ParticleTypes.CLOUD, x, z0.getY() + 0.3, z, 6, 0.3, 0.2, 0.3, 0.02);
        return z0;
    }

    /** The monsters of the current wave, set out as the challenge wants them. */
    private static void spawn(ServerLevel moon, Trial t, ServerPlayer p) {
        BlockPos c = centre(t.arena);
        double a = Game.assist(p), hp = 20.0 * (1 - 0.06 * a);
        int n = t.waves[Math.min(t.wave, t.waves.length - 1)];
        Random rng = new Random();
        double cx = c.getX() + 0.5, cz = c.getZ() + 0.5;
        switch (t.kind) {
            case FILE -> {
                for (int i = 0; i < n; i++) add(t, echo(moon, EntityType.ZOMBIE, p, cx + 8 + 1.3 * i, cz, hp, false));
            }
            case BRUTE -> {
                Mob b = echo(moon, ModMobs.BRUTE.get(), p, cx + 8, cz, NbConfig.settings.trialBruteHealth * (1 - 0.06 * a), false);
                if (b != null) {
                    b.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.16);
                    b.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1.0);
                    add(t, b);
                }
            }
            case SURROUNDED -> {
                for (int i = 0; i < n; i++) {
                    double ang = Math.PI * 2 * i / n, r = 7 + rng.nextDouble() * 2;
                    Mob m = echo(moon, EntityType.ZOMBIE, p, cx + Math.cos(ang) * r, cz + Math.sin(ang) * r, hp, false);
                    if (m != null) m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 3, false, false));
                    add(t, m);
                }
            }
            case HIDING -> {
                int k = 0;
                for (int i = 0; i < n; i++) {
                    int[] w = WALLS[i % WALLS.length];
                    double side = (i / WALLS.length) % 2 == 0 ? -1 : 1;
                    add(t, echo(moon, EntityType.ZOMBIE, p, cx + w[0] + 2 + (k++ % 3 == 0 ? 1 : 0), cz + w[1] + side, hp, true));
                }
            }
            case FAR -> {
                for (int i = 0; i < n; i++) {
                    double x, z;
                    if (i < PILLARS.length) {
                        x = c.getX() + PILLARS[i][0] + 1.0;
                        z = c.getZ() + PILLARS[i][1] + 1.0;
                    } else {
                        x = cx + 18;
                        z = cz + (i - PILLARS.length) * 6 - 3;
                    }
                    Mob m = echo(moon, EntityType.ZOMBIE, p, x, z, hp, true);
                    if (m != null) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 20 * 120, 0, false, false));
                    add(t, m);
                }
            }
            case RUN -> {
                for (int i = 0; i < n; i++) {
                    Mob m = echo(moon, EntityType.ZOMBIE, p, cx + 9 + (i % 3) - 1, cz + (i / 3) * 1.5 - 2, hp, false);
                    if (m != null) m.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.3);
                    add(t, m);
                }
            }
            default -> {   // RUSH, BUILDING
                for (int i = 0; i < n; i++) {
                    double x = cx + 7 + rng.nextInt(5), z = cz - 9 + Math.round(18F * i / Math.max(1, n - 1));
                    add(t, echo(moon, EntityType.ZOMBIE, p, x, z, hp, false));
                }
            }
        }
    }

    private static void add(Trial t, Mob m) {
        if (m != null) t.mobs.add(m.getUUID());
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
            BlockPos c = centre(t.arena);
            Moon.lighten(p, true);
            if (p.getY() < FLOOR - 8 || Math.hypot(p.getX() - c.getX() - 0.5, p.getZ() - c.getZ() - 0.5) > t.kind.b + 3) {
                // somehow past the wall or into the void: back to where the trial began
                int x = c.getX() + t.kind.x, z = c.getZ() + t.kind.z;
                p.teleportTo(moon, x + 0.5, ground(moon, x, z), z + 0.5, t.kind.yaw, 0F);
                p.fallDistance = 0;
            }
            if (!t.spawned && t.doneAt < 0 && now >= t.start) {
                spawn(moon, t, p);
                t.spawned = true;
            }
            int alive = 0;
            Mob brute = null;
            for (UUID id : t.mobs) {
                if (moon.getEntity(id) instanceof Mob m && m.isAlive()) {
                    if (m.getY() < FLOOR - 12) {
                        m.discard();     // thrown out of the crater into the dark: as good as beaten
                        continue;
                    }
                    if (WonderTricks.turned(m)) continue;     // won over by the Turncoat: on your side now
                    alive++;
                    brute = m;
                }
            }
            if (t.doneAt < 0 && t.spawned) {
                if (alive == 0 && t.wave < t.waves.length - 1) {
                    t.wave++;
                    spawn(moon, t, p);
                    Game.title(p, Component.empty(), Component.literal("Wave " + (t.wave + 1) + " of " + t.waves.length).withStyle(ChatFormatting.RED));
                    alive = t.waves[t.wave];
                } else if (alive == 0) end(moon, t, p, true, now);
                else if (now >= t.ends) end(moon, t, p, false, now);
            }
            if (t.doneAt < 0) {
                boolean waking = now < t.start;
                String what = waking ? "The moon is waking..."
                        : t.kind == Kind.BRUTE && brute != null ? "Bring down the brute!  " + Math.round(100 * brute.getHealth() / Math.max(1, brute.getMaxHealth())) + "%"
                        : t.kind == Kind.BUILDING ? "Wave " + (t.wave + 1) + " of " + t.waves.length + ":  " + alive + " left"
                        : t.kind.title + "  " + alive + " left";
                t.bar.setName(Component.literal(what).withStyle(ChatFormatting.RED));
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
        music(p, "");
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
        music(p, "");
        WonderDef w = Wonders.byId(save.getString("Wonder"));
        int dust = p.getInventory().countItem(Moon.DUST.get());
        Moon.lighten(p, false);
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
        if (dust > 0) {
            // Moon Dust broken from the crater comes home (for amulets and the like, later)
            ItemStack bag = new ItemStack(Moon.DUST.get(), dust);
            if (!p.getInventory().add(bag) && !bag.isEmpty()) p.drop(bag, false);
        }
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
