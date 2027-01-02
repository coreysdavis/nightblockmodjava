package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * The endgame's second half (0.157.0; design in endgame-design.md): the fight with the Coil.
 * <p>
 * <b>The fallen blade.</b> Once the team has coilKeys keys, on every even night one of the dagger blades down the Coil's
 * back breaks off and falls, and sticks point-down in the ground beside the block, taller than a house, humming. When
 * everyone who is up has stood round it for coilVoteSeconds, it draws back down into the void and takes them with it.
 * It goes at dawn, like the Ferryman (who comes on the odd nights).
 * <p>
 * <b>The Gullet</b> is an arena of its own in the guardians' realm: a ring of eight small islands over the void, joined by
 * causeways, each with two standing stones and a bell. The Coil comes up out of the void in the middle of it.
 * <ol>
 * <li><b>The stare</b> (to two thirds of its health): it turns to look at someone. Anyone it can see takes a little
 *     harm while it stares; behind a standing stone you are safe. Its eyes can only be hurt while it looks away.</li>
 * <li><b>The bites</b> (to a third): it dives, and marks an island (red, a countdown), then comes up under it and eats
 *     it, and stays up a while, its eyes open to shots. Ringing the bell on the marked island in time makes it flinch:
 *     it misses, and stays up longer, hurt more. Each bell rings once. It never takes the last two islands. Now and then
 *     a monster falls off its spines onto the ring.</li>
 * <li><b>The mouth</b>: it lays its jaw by the biggest island left and the team shoots the soft roof of its mouth while
 *     the teeth close. When they meet, everyone near is crushed, and it opens again.</li>
 * </ol>
 * Killing it ends the run as a win ("THE COIL IS SLAIN") with coilWinStars each. If everyone in the Gullet is down it is
 * lost: the run ends as a loss, and each player gets half of what the Ferryman would have paid. Downs and revives work as
 * at night. Falling off brings you back on an island with a little harm. While the fight is on, the night above waits.
 */
public final class Gullet {
    private Gullet() {}

    public static final RegistryObject<EntityType<Blade>> BLADE = ModMobs.ENTITIES.register("coil_blade",
            () -> EntityType.Builder.<Blade>of(Blade::new, MobCategory.MISC).sized(1.6F, 7.0F).clientTrackingRange(12).build("nightblock:coil_blade"));
    public static final RegistryObject<EntityType<Coil>> COIL = ModMobs.ENTITIES.register("coil",
            () -> EntityType.Builder.<Coil>of(Coil::new, MobCategory.MISC).sized(4.0F, 4.0F).fireImmune().clientTrackingRange(32).build("nightblock:coil"));

    static void init() {}

    static void attributes(net.minecraftforge.event.entity.EntityAttributeCreationEvent e) {
        e.put(BLADE.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0).add(Attributes.MOVEMENT_SPEED, 0.0).add(Attributes.KNOCKBACK_RESISTANCE, 1.0).build());
        e.put(COIL.get(), Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 3000.0).add(Attributes.MOVEMENT_SPEED, 0.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0).add(Attributes.ARMOR, 0.0).build());
    }

    // ================================================================== the arena's shape

    /** The middle of the ring, in the realm, far from every guardian's arena. */
    static final int CX = -8192, CZ = 0, DECK = Arena.DECK_Y, RING = 22, ISLANDS = 8, ISLE = 4;
    /** How high its eyes hang over the deck while they can be shot, and how far its face is bowed towards the islands
     * (0.182.0): any flatter, and from below its own snout is in front of its eyes. */
    static final int UP = 13, BOW = -38;
    /** The Coil's size: its head is this many blocks long. */
    static final float SIZE = 30;
    /** In the head's own model space (CoilHead): between the eyes, and the soft roof of its mouth. */
    static final Vector3f EYES = new Vector3f(0.43F, 0.16F, 0), ROOF = new Vector3f(0.72F, 0.05F, 0);

    /** 0.182.0: the jaw's hinge in head.bin, for where the skull tips to as the mouth opens (CoilHead is the client's only). */
    private static final Vector3f HINGE = new Vector3f(0.12F, -0.035F, 0);
    /** The middle of one eye (the other is at -z), and of the soft roof of its mouth, in the head's own model space. */
    private static final Vector3f EYE = new Vector3f(0.429F, 0.162F, 0.101F), PALATE = new Vector3f(0.62F, 0.085F, 0);
    /**
     * Its hit boxes, in blocks: how far from the middle of each eye (forward, up, apart), their width and height; then how
     * far from the middle of its mouth's roof (forward, up), and its length, width and height. An op moves them in the game
     * with /nb coil adjust (settings.json coilHitBoxes; none there: these).
     */
    static final float[] BOXES = {0, 0, 0, 3, 3, 0, 0, 13, 6, 2.5F};
    static final float[] BOX_LOW = {-6, -6, -3, 0.5F, 0.5F, -10, -6, 2, 0.5F, 0.5F}, BOX_HIGH = {6, 6, 5, 10, 10, 10, 6, 24, 16, 10};

    static float[] boxes() {
        float[] b = NbConfig.settings.coilHitBoxes;
        return b != null && b.length == BOXES.length ? b : BOXES;
    }

    static float[] checked(float[] in) {
        float[] out = BOXES.clone();
        for (int i = 0; i < out.length && i < in.length; i++) if (Float.isFinite(in[i])) out[i] = Mth.clamp(in[i], BOX_LOW[i], BOX_HIGH[i]);
        return out;
    }

    /** /nb coil adjust: a Coil that holds still and cannot be hurt, for moving its hit boxes. With no fight on it is a practice, which ends in nothing. */
    static String adjust(ServerPlayer p) {
        ServerLevel over = p.server.overworld();
        if (fight != null && !fight.team.contains(p.getUUID())) return "Someone else is fighting the Coil.";
        if (fight == null) {
            begin(over, GameState.get(over), List.of(p));
            if (fight == null) return "The Coil's arena could not be opened.";
            fight.practice = true;
            fight.intro = 0;
        }
        if (fight.dying >= 0 || fight.losing >= 0) return "The fight is ending.";
        if (fight.hold == 0) hold(p, 1, 4);
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Net.CoilAdjust((byte) fight.hold, fight.holdJaw, boxes()));
        return null;
    }

    private static void hold(ServerPlayer p, int which, float jaw) {
        Fight f = fight;
        boolean turned = f.hold != which;
        f.hold = which;
        f.holdJaw = Mth.clamp(jaw, 0, 59);
        if (!turned) return;
        // Where it is plainly seen: the ring's middle for its eyes, the island's inner side for its mouth.
        Vec3 at = holdIsle(f), in = new Vec3(CX + 0.5 - at.x, 0, CZ + 0.5 - at.z).normalize();
        Vec3 look = which == 1 ? new Vec3(CX + 0.5, DECK + UP, CZ + 0.5) : mouthAt(at).add(0, 5, 0);
        Vec3 stand = at.add(in.scale(2.5)).add(0, 1, 0);
        Vec3 d = look.subtract(stand.add(0, 1.6, 0));
        p.teleportTo((ServerLevel) p.level(), stand.x, stand.y, stand.z, (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG), (float) (-Mth.atan2(d.y, Math.hypot(d.x, d.z)) * Mth.RAD_TO_DEG));
    }

    private static Vec3 holdIsle(Fight f) {
        for (int i = 0; i < ISLANDS; i++) if (!f.gone[i]) return isle(i);
        return isle(0);
    }

    private static Vec3 mouthAt(Vec3 isle) {
        double ax = (isle.x - (CX + 0.5)) / RING, az = (isle.z - (CZ + 0.5)) / RING;
        return new Vec3(isle.x + ax * (ISLE + 7), DECK + 3.5, isle.z + az * (ISLE + 7));
    }

    /** From the adjusting screen: what 0 moved, 1 moved and saved, 2 finished. */
    static void adjusted(ServerPlayer p, int what, int which, float jaw, float[] to) {
        if (!p.hasPermissions(2) || fight == null || fight.hold == 0 || !fight.team.contains(p.getUUID()) || p.level().dimension() != Arena.REALM) return;
        if (what == 2) {
            release(p.server.overworld());
            return;
        }
        float[] b = checked(to);
        fight.trying = b;
        hold(p, which == 2 ? 2 : 1, Float.isFinite(jaw) ? jaw : 4);
        if (what != 1) return;
        NbConfig.settings.coilHitBoxes = java.util.Arrays.equals(b, BOXES) ? null : b;
        NbConfig.saveSettings();
        Nightblock.LOG.info("Nightblock: the Coil's hit boxes are now {}", java.util.Arrays.toString(b));
    }

    /** Done adjusting: a practice is put away and its player brought home; a real fight goes on where it was. */
    static void release(ServerLevel overworld) {
        Fight f = fight;
        if (f == null) return;
        if (!f.practice) {
            f.hold = 0;
            f.trying = null;
            ServerLevel realm = Arena.realm(overworld.getServer());
            if (realm != null && realm.getEntity(f.coil) instanceof Coil c) {
                c.anchor(f.phase == 3 ? 1 : 0);
                c.held(false);
                c.boxes(boxes());
            }
            return;
        }
        abandon(overworld);
        GameState gs = GameState.get(overworld);
        for (UUID id : f.team) {
            ServerPlayer p = overworld.getServer().getPlayerList().getPlayer(id);
            if (p == null) continue;
            GameState.RunPlayer rp = gs.players.get(id);
            if (rp != null && rp.downed) Game.revive(p, gs, false);
            else Game.toIsland(p, overworld, gs);
        }
    }

    static Vec3 isle(int i) {
        double a = i * Math.PI * 2 / ISLANDS;
        return new Vec3(CX + 0.5 + Math.cos(a) * RING, DECK, CZ + 0.5 + Math.sin(a) * RING);
    }

    static boolean inside(Vec3 p) {
        return Math.abs(p.x - CX) < RING + 14 && Math.abs(p.z - CZ) < RING + 14;
    }

    // ================================================================== the fight's state (not saved: a restart ends it)

    static final class Fight {
        final Set<UUID> team = new LinkedHashSet<>();
        final boolean[] gone = new boolean[ISLANDS], rung = new boolean[ISLANDS];
        UUID coil;
        ServerBossEvent bar;
        int phase = 0, t = 0, step = 0, marked = -1, mark = 0, starer = -1, crush = 0, intro = 100, dying = -1;
        /** 0.179.0: how long the one it stares at has been out of its sight; a rest after it loses them; the lost fight's last moments. */
        int hidden = 0, calm = 0, losing = -1;
        Vec3 seen;
        UUID stareAt;
        /** When a bell last turned it away (game time). */
        long rangAt = -100;
        int pay;
        /** 0.182.0, /nb coil adjust: held still at its eyes (1) or mouth (2), its jaw so far open; boxes not saved yet; no real fight. */
        int hold;
        float holdJaw;
        float[] trying;
        boolean practice;
        /** Whom the music has been told to, and which: a player who comes back is another ServerPlayer. */
        final Map<ServerPlayer, String> music = new WeakHashMap<>();
    }

    static Fight fight;

    static String status() {
        Fight f = fight;
        if (f == null) return "no fight";
        StringBuilder g = new StringBuilder();
        for (int i = 0; i < ISLANDS; i++) g.append(f.gone[i] ? 'x' : f.rung[i] ? 'r' : 'o');
        return "phase " + f.phase + " step " + f.step + " t " + f.t + " marked " + f.marked + " islands " + g;
    }

    static boolean active() {
        return fight != null;
    }

    static void reset() {
        fight = null;
    }

    static List<ServerPlayer> team(ServerLevel realm) {
        List<ServerPlayer> out = new ArrayList<>();
        if (fight == null) return out;
        for (UUID id : fight.team) {
            ServerPlayer p = realm.getServer().getPlayerList().getPlayer(id);
            if (p != null) out.add(p);
        }
        return out;
    }

    // ================================================================== the blade (overworld)

    static UUID bladeId;
    private static int gatherTicks;
    private static long nextLook;

    static boolean due(GameState gs) {
        NbConfig.Settings s = NbConfig.settings;
        return s.ferryman && s.coilFight && gs.initialized && !gs.over && gs.roundActive && (gs.round + 1) % 2 == 0
                && Ferryman.keys(gs) >= Math.max(1, s.coilKeys) && fight == null;
    }

    static Blade blade(ServerLevel level) {
        return bladeId != null && level.getEntity(bladeId) instanceof Blade b && b.isAlive() ? b : null;
    }

    static void tick(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        if (fight != null) {
            ServerLevel realm = Arena.realm(level.getServer());
            if (realm != null) fightTick(level, realm, gs);
            return;
        }
        Blade b = blade(level);
        if (b == null && due(gs) && level.getGameTime() >= nextLook) {
            nextLook = level.getGameTime() + 20;
            fall(level, gs, all);
            return;
        }
        if (b == null || b.landed < Blade.FALL || b.sinking >= 0 || level.getGameTime() % 5 != 0) return;
        gather(level, gs, all, b);
    }

    private static void fall(ServerLevel level, GameState gs, List<ServerPlayer> all) {
        if (all.isEmpty() || !level.isLoaded(gs.origin)) return;
        Vec3 at = bladeSpot(level, gs.origin);
        Blade b = BLADE.get().create(level);
        if (b == null) return;
        b.target = at;
        b.moveTo(at.x, at.y + 60, at.z, level.random.nextFloat() * 360, 0);
        level.addFreshEntity(b);
        bladeId = b.getUUID();
        gatherTicks = 0;
        for (ServerPlayer p : all) {
            Game.sound(p, "minecraft:entity.elder_guardian.curse", 0.6F, 0.5F);
            Notices.to(p, Notices.card(net.minecraft.world.item.Items.ECHO_SHARD, ChatFormatting.DARK_RED, "A blade falls from the Coil",
                    "Stand round it, all of you, and it takes you to the Coil.",
                    "One of the blades down the Coil's back has broken off and fallen beside the block. Everyone who is up stands round it, and it drags the team "
                            + "down to the Coil. Kill it and the run is won, with " + NbConfig.settings.coilWinStars + " stars each. If it gets you all, the run is lost."));
        }
    }

    /** Ground beside the block with room round it: a few blocks out, nearest the block's height. */
    static Vec3 bladeSpot(ServerLevel level, BlockPos home) {
        for (int r = 5; r <= 10; r++) {
            for (int a = 0; a < 16; a++) {
                double ang = a * Math.PI / 8 + r;
                int x = home.getX() + (int) Math.round(Math.cos(ang) * r), z = home.getZ() + (int) Math.round(Math.sin(ang) * r);
                Integer y = Ferryman.ground(level, x, home.getY(), z);
                if (y == null) continue;
                int round = 0;
                for (int dx = -2; dx <= 2; dx += 2) for (int dz = -2; dz <= 2; dz += 2) {
                    Integer g = Ferryman.ground(level, x + dx, y - 1, z + dz);
                    if (g != null && Math.abs(g - y) <= 1) round++;
                }
                if (round >= 7) return new Vec3(x + 0.5, y, z + 0.5);
            }
        }
        return new Vec3(home.getX() + 3.5, home.getY() + 1, home.getZ() + 0.5);
    }

    private static void gather(ServerLevel level, GameState gs, List<ServerPlayer> all, Blade b) {
        int need = 0, near = 0;
        for (ServerPlayer p : all) {
            if (!gs.players.containsKey(p.getUUID()) || !Ferryman.up(p, gs)) continue;
            need++;
            if (b.round(p)) near++;
        }
        if (need == 0) return;
        int seconds = Math.max(1, NbConfig.settings.coilVoteSeconds);
        if (near < need) {
            gatherTicks = 0;
            if (near > 0) for (ServerPlayer p : all) if (b.round(p))
                p.displayClientMessage(Component.literal("Round the blade: " + near + " of " + need + ". Everyone who is up must come.").withStyle(ChatFormatting.DARK_RED), true);
            return;
        }
        gatherTicks += 5;
        int left = seconds - gatherTicks / 20;
        for (ServerPlayer p : all) if (b.round(p))
            p.displayClientMessage(Component.literal(left > 0 ? "The blade takes you to the Coil in " + left + "..." : "Down...").withStyle(ChatFormatting.DARK_RED), true);
        if (gatherTicks >= seconds * 20) {
            gatherTicks = 0;
            List<ServerPlayer> going = new ArrayList<>();
            for (ServerPlayer p : all) if (gs.players.containsKey(p.getUUID()) && Ferryman.up(p, gs) && b.round(p)) going.add(p);
            b.sink();
            begin(level, gs, going);
        }
    }

    /** At dawn the blade is pulled back up. */
    static void dawn(ServerLevel level) {
        Blade b = blade(level);
        bladeId = null;
        gatherTicks = 0;
        if (b != null) b.sink();
    }

    static void clear(ServerLevel level) {
        bladeId = null;
        gatherTicks = 0;
        for (Blade b : level.getEntities(BLADE.get(), x -> true)) b.discard();
    }

    // ================================================================== into the Gullet

    static void begin(ServerLevel level, GameState gs, List<ServerPlayer> going) {
        ServerLevel realm = Arena.realm(level.getServer());
        if (realm == null || going.isEmpty()) return;
        NbConfig.Settings s = NbConfig.settings;
        Fight f = new Fight();
        f.pay = Ferryman.pay(gs);
        forceLoad(realm, true);
        for (ServerPlayer p : going) f.team.add(p.getUUID());
        build(realm, f);
        for (Mob m : realm.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(Mob.class), m -> inside(m.position()))) m.discard();
        Coil c = COIL.get().create(realm);
        if (c == null) return;
        double hp = Math.max(100, s.coilHealth) * (1 + Math.max(0, s.coilHealthPerPlayer) * (going.size() - 1));
        c.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
        c.setHealth((float) hp);
        c.moveTo(CX + 0.5, DECK - 60, CZ + 0.5, 0, 0);
        c.boxes(boxes());
        c.pose(0, -15, 0, 0);
        realm.addFreshEntity(c);
        f.coil = c.getUUID();
        f.bar = new ServerBossEvent(Component.literal("The Coil").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
        f.bar.setDarkenScreen(true);
        f.bar.setCreateWorldFog(true);
        fight = f;
        int i = 0;
        for (ServerPlayer p : going) {
            Vec3 at = isle(0).add((i % 3 - 1) * 1.2, 1, (i / 3 - 1) * 1.2);
            i++;
            p.teleportTo(realm, at.x, at.y, at.z, 90, 0);
            p.resetFallDistance();
            f.bar.addPlayer(p);
            Game.title(p, Component.literal("The Coil").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                    Component.literal("Hide from its eyes. Ring the bells. Don't stand where it bites.").withStyle(ChatFormatting.GRAY));
            Sfx.to(p, "guardian_stinger", 0.9F, 0.6F);
            music(p, f);
        }
    }

    /** Tells a player here what the fight sounds like now, if they do not know: the Coil's own music has a pool for each stage, any other in coilMusic plays all through. */
    private static void music(ServerPlayer p, Fight f) {
        String set = NbConfig.settings.coilMusic == null ? "" : NbConfig.settings.coilMusic.trim();
        boolean own = set.equals("coil");
        String pool = own ? "coil_" + Math.max(1, f.phase) : set;
        if (pool.equals(f.music.put(p, pool))) return;
        Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Net.ArenaMusic(pool, own ? 1.0F : 0.8F));
    }

    /** The arena's chunks stay loaded while the fight is on, so the Coil is there before anyone has arrived. */
    static void forceLoad(ServerLevel realm, boolean on) {
        int r = RING + ISLE + 16;
        for (int x = (CX - r) >> 4; x <= (CX + r) >> 4; x++)
            for (int z = (CZ - r) >> 4; z <= (CZ + r) >> 4; z++) realm.setChunkForced(x, z, on);
    }

    /**
     * 0.186.0: a bell can be shot, so walls two high keep it out of sight from everywhere but its own island (worked out by
     * tracing the lines of sight off the other islands and the causeways: only hairline cracks reach it). From the bell, {x, z}, for the
     * island to the east, and for the one to the south-east; the others are these, turned. Low enough to shoot over at the Coil.
     */
    private static final int[][] SCREEN = {{-7, 0}, {-6, -1}, {-6, 1}, {-1, -4}, {-1, -1}, {-1, 1}, {-1, 4}},
            SCREEN_DIAGONAL = {{-6, -4}, {-5, -5}, {-4, -6}, {-5, 1}, {-4, 2}, {1, -5}, {2, -4}, {-2, 0}, {0, -2}};

    /** A step {x, z} turned a quarter round, n times. */
    private static int[] turned(int[] v, int n) {
        int x = v[0], z = v[1];
        for (int k = 0; k < n; k++) {
            int t = x;
            x = -z;
            z = t;
        }
        return new int[]{x, z};
    }

    /** The ring, whole again: islands, causeways, standing stones, bells and the walls that hide them. */
    static void build(ServerLevel realm, Fight f) {
        BlockState top = Blocks.DEEPSLATE_TILES.defaultBlockState(), under = Blocks.COBBLED_DEEPSLATE.defaultBlockState(),
                edge = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), stone = Blocks.CHISELED_DEEPSLATE.defaultBlockState(),
                path = Blocks.DEEPSLATE_BRICKS.defaultBlockState();
        // clear what is left of the last fight
        for (int x = -RING - ISLE - 3; x <= RING + ISLE + 3; x++)
            for (int z = -RING - ISLE - 3; z <= RING + ISLE + 3; z++)
                for (int y = DECK - 5; y <= DECK + 5; y++) {
                    BlockPos p = new BlockPos(CX + x, y, CZ + z);
                    if (!realm.getBlockState(p).isAir()) realm.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                }
        for (int i = 0; i < ISLANDS; i++) {
            Vec3 c = isle(i);
            int cx = Mth.floor(c.x), cz = Mth.floor(c.z);
            for (int x = -ISLE - 1; x <= ISLE + 1; x++)
                for (int z = -ISLE - 1; z <= ISLE + 1; z++) {
                    double d = Math.sqrt(x * x + z * z);
                    if (d > ISLE + 0.5) continue;
                    realm.setBlock(new BlockPos(cx + x, DECK - 1, cz + z), d > ISLE - 0.5 ? edge : top, 2);
                    for (int k = 2; k <= 4; k++) if (d < ISLE + 0.5 - k * 1.2) realm.setBlock(new BlockPos(cx + x, DECK - k, cz + z), under, 2);
                }
            // two standing stones on the side towards the middle, side by side with a gap: cover from its eyes
            double ax = (CX + 0.5 - c.x) / RING, az = (CZ + 0.5 - c.z) / RING;
            for (int sgn = -1; sgn <= 1; sgn += 2) {
                double sx = c.x + ax * 2.4 + az * 1.8 * sgn, sz = c.z + az * 2.4 - ax * 1.8 * sgn;
                for (int w = 0; w <= 1; w++) {
                    BlockPos b = BlockPos.containing(sx + az * w * sgn, DECK, sz - ax * w * sgn);
                    for (int y = 0; y < 3; y++) realm.setBlock(b.above(y), stone, 2);
                }
            }
            realm.setBlock(BlockPos.containing(c.x + ax * 2.4, DECK, c.z + az * 2.4), Blocks.SOUL_LANTERN.defaultBlockState(), 2);
            // a bell on the far side
            int[] o = turned(i % 2 == 0 ? new int[]{3, 0} : new int[]{2, 2}, i / 2);
            BlockPos bell = new BlockPos(cx + o[0], DECK, cz + o[1]);
            realm.setBlock(bell, Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.FLOOR)
                    .setValue(BellBlock.FACING, Direction.fromYRot(Math.toDegrees(Math.atan2(-ax, az)))), 2);
            for (int[] w : i % 2 == 0 ? SCREEN : SCREEN_DIAGONAL) {
                int[] q = turned(w, i / 2);
                for (int y = 0; y < 2; y++) realm.setBlock(bell.offset(q[0], y, q[1]), y == 0 ? path : edge, 2);
            }
            // the causeway to the next island
            Vec3 n = isle((i + 1) % ISLANDS);
            for (double u = 0; u <= 1; u += 0.02) {
                double px = Mth.lerp(u, c.x, n.x), pz = Mth.lerp(u, c.z, n.z);
                if (Math.hypot(px - c.x, pz - c.z) < ISLE - 0.5 || Math.hypot(px - n.x, pz - n.z) < ISLE - 0.5) continue;
                for (int w = -1; w <= 1; w++) {
                    double dx = (n.z - c.z), dz = -(n.x - c.x), l = Math.hypot(dx, dz);
                    realm.setBlock(BlockPos.containing(px + dx / l * w, DECK - 1, pz + dz / l * w), path, 2);
                }
            }
        }
    }

    // ================================================================== the fight

    private static void fightTick(ServerLevel overworld, ServerLevel realm, GameState gs) {
        Fight f = fight;
        NbConfig.Settings s = NbConfig.settings;
        Coil c = realm.getEntity(f.coil) instanceof Coil k && k.isAlive() ? k : null;
        List<ServerPlayer> team = team(realm);
        List<ServerPlayer> up = new ArrayList<>();
        for (ServerPlayer p : team) {
            if (p.level() != realm) continue;
            if (!f.bar.getPlayers().contains(p)) f.bar.addPlayer(p);
            music(p, f);
            GameState.RunPlayer rp = gs.players.get(p.getUUID());
            if (rp == null || !rp.downed) up.add(p);
            if (p.getY() < DECK - 18 && !p.isSpectator()) catchFall(realm, p, f);
        }
        if (c == null && f.t++ < 60) return;                                     // not there yet
        if (f.practice && (c == null || team.isEmpty() || up.isEmpty())) {
            release(overworld);
            return;
        }
        if (c == null && f.dying >= 0) {                                         // gone while sinking: it was beaten all the same
            Nightblock.LOG.info("Nightblock: the Coil's fight is won: it went while sinking");
            end(overworld, realm, gs, true);
            return;
        }
        if (c == null || team.isEmpty()) {
            Nightblock.LOG.info("Nightblock: the Coil's fight ends: {}", c == null ? "the Coil is gone" : "nobody of the team is online");
            end(overworld, realm, gs, false);
            return;
        }
        if (up.isEmpty() || f.losing >= 0) {
            // 0.179.0: not a cut to the end: everyone watches from behind themselves as it comes down on them and shuts its jaws.
            if (f.losing < 0) {
                Nightblock.LOG.info("Nightblock: the Coil's fight is lost: the whole team is down ({} in the realm of {})", team.stream().filter(p -> p.level() == realm).count(), team.size());
                f.losing = 0;
                c.invulnerable = true;
                c.staring(false);
                c.anchor(1);
                for (ServerPlayer p : team) if (p.level() == realm) {
                    Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Net.CoilCam(true));
                    Game.title(p, Component.literal("The Coil has you").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD), Component.empty());
                }
                realm.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0F, 0.35F);
            }
            Vec3 mid = Vec3.ZERO;
            int n = 0;
            for (ServerPlayer p : team) if (p.level() == realm) {
                mid = mid.add(p.position());
                n++;
            }
            mid = n > 0 ? mid.scale(1.0 / n) : new Vec3(CX + 0.5, DECK, CZ + 0.5);
            int k = f.losing++;
            // It rises over them from beyond the ring, its mouth wide, then comes down and the teeth meet just before them.
            Vec3 from = new Vec3(mid.x - CX - 0.5, 0, mid.z - CZ - 0.5);
            from = from.lengthSqr() < 1 ? new Vec3(1, 0, 0) : from.normalize();
            double e = Math.min(1, k / 50.0);
            e = 1 - (1 - e) * (1 - e);
            Vec3 at = mid.add(from.scale(Mth.lerp(e, 40, 10))).add(0, Mth.lerp(e, 20, 3.5), 0);
            if (k == 0 || k == 25) for (ServerPlayer p : team) if (p.level() == realm) {
                // Turned to face it, so the view from behind them has it coming at them.
                Vec3 d = at.subtract(p.getEyePosition());
                float yaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
                float pitch = (float) (-Mth.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)) * Mth.RAD_TO_DEG);
                p.connection.teleport(p.getX(), p.getY(), p.getZ(), yaw, pitch);
            }
            c.setPos(at.x, at.y, at.z);
            float jaw = k < 50 ? 55 : k < 58 ? 55 * (1 - (k - 50) / 8F) : 0;
            c.pose(face(c, mid), k < 50 ? 10 : 25, jaw, 0);
            if (k == 58) {
                realm.playSound(null, mid.x, mid.y, mid.z, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 6.0F, 0.4F);
                realm.playSound(null, mid.x, mid.y, mid.z, SoundEvents.PLAYER_HURT_SWEET_BERRY_BUSH, SoundSource.HOSTILE, 3.0F, 0.5F);
            }
            if (k >= 100) end(overworld, realm, gs, false);
            return;
        }
        f.bar.setProgress(Mth.clamp(c.getHealth() / c.getMaxHealth(), 0, 1));
        if (f.hold > 0 && f.dying < 0) {
            Vec3 at = holdIsle(f), to = f.hold == 1 ? new Vec3(CX + 0.5, DECK + UP, CZ + 0.5) : mouthAt(at);
            c.held(true);
            c.staring(false);
            c.invulnerable = false;
            c.anchor(f.hold == 2 ? 1 : 0);
            c.boxes(f.trying != null ? f.trying : boxes());
            c.setPos(to.x, to.y, to.z);
            c.pose(face(c, f.hold == 1 ? at : new Vec3(CX + 0.5, 0, CZ + 0.5)), f.hold == 1 ? BOW : -4, f.holdJaw, 0);
            return;
        }
        f.t++;
        if (f.dying >= 0) {
            c.invulnerable = true;
            c.pose(c.getYRot(), Mth.lerp(f.dying / 80F, -10, 40), 40, 0);
            c.setPos(c.getX(), c.getY() - 0.5, c.getZ());
            if (f.dying % 10 == 0) realm.playSound(null, c.getX(), c.getY(), c.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 4.0F, 0.4F);
            if (++f.dying >= 80) end(overworld, realm, gs, true);
            return;
        }
        if (f.intro > 0) {
            f.intro--;
            Vec3 to = new Vec3(CX + 0.5, DECK + UP, CZ + 0.5);
            c.invulnerable = true;
            double k = 1 - f.intro / 100.0;
            c.setPos(to.x, Mth.lerp(1 - (1 - k) * (1 - k), DECK - 60, to.y), to.z);
            c.pose(face(c, isle(0)), BOW, 0, 0);
            if (f.intro == 60) realm.playSound(null, to.x, DECK, to.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 6.0F, 0.35F);
            return;
        }
        float frac = c.getHealth() / c.getMaxHealth();
        int want = frac > 2 / 3F ? 1 : frac > 1 / 3F ? 2 : 3;
        if (want != f.phase) {
            f.phase = want;
            f.step = 0;
            f.t = 0;
            f.marked = -1;
            f.stareAt = null;
            if (want > 1) for (ServerPlayer p : team) {
                Game.title(p, Component.literal(want == 2 ? "It dives" : "It opens its mouth").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD),
                        Component.literal(want == 2 ? "Get off the red island! Ring its bell to make it miss." : "Shoot the roof of its mouth before the teeth close.").withStyle(ChatFormatting.GRAY));
                realm.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 3.0F, 0.5F);
            }
        }
        switch (f.phase) {
            case 1 -> stare(realm, f, c, up);
            case 2 -> bites(realm, f, c, up);
            default -> mouth(realm, f, c, up);
        }
    }

    /** Yaw that faces from the Coil towards a point. */
    static float face(Entity c, Vec3 to) {
        return (float) (Mth.atan2(to.z - c.getZ(), to.x - c.getX()) * Mth.RAD_TO_DEG) - 90;
    }

    private static float turn(float from, float to, float max) {
        return from + Mth.clamp(Mth.wrapDegrees(to - from), -max, max);
    }

    /** Phase 1: it looks for you, and stares; out of its sight behind a stone you are safe. */
    private static void stare(ServerLevel realm, Fight f, Coil c, List<ServerPlayer> up) {
        // a slow cycle: 6 s of looking about (eyes open to shots), 2 s turning to someone, 4 s staring
        Vec3 home = new Vec3(CX + 0.5, DECK + UP + Math.sin(f.t * 0.02) * 1.5, CZ + 0.5);
        c.setPos(home.x, home.y, home.z);
        if (f.calm > 0) {
            // 0.179.0: it lost them, and looks about for them a while, its eyes open to shots.
            f.calm--;
            f.t--;
            c.invulnerable = false;
            c.staring(false);
            c.pose(turn(c.getYRot(), face(c, isle((f.calm / 40) % ISLANDS)), 1.2F), BOW, 4 + 4 * Mth.sin(f.t * 0.05F), 0);
            return;
        }
        int cycle = f.t % 240;
        if (cycle == 120 || f.stareAt == null && cycle > 120) {
            ServerPlayer p = up.get(realm.random.nextInt(up.size()));
            f.stareAt = p.getUUID();
            for (ServerPlayer q : up) q.displayClientMessage(Component.literal("It turns its eyes on " + (q == p ? "you" : p.getGameProfile().getName()) + "... HIDE!").withStyle(ChatFormatting.DARK_RED), true);
            realm.playSound(null, home.x, home.y, home.z, SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 3.0F, 0.6F);
        }
        ServerPlayer target = f.stareAt == null ? null : realm.getServer().getPlayerList().getPlayer(f.stareAt);
        // 0.179.0: it looks where it last saw you, not through the stone at you; out of its sight long enough, and it loses you.
        if (target != null && cycle >= 120) {
            Vec3 eye0 = c.position().add(0, 0.5, 0);
            boolean sees = realm.clip(new ClipContext(target.getEyePosition(), eye0, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, target)).getType() != HitResult.Type.BLOCK;
            if (sees || f.seen == null) {
                f.seen = target.position();
                f.hidden = 0;
            } else if (++f.hidden >= (up.size() == 1 ? 15 : 25) && cycle >= 135) {
                f.stareAt = null;
                f.seen = null;
                f.hidden = 0;
                f.t += 240 - cycle;
                // On your own it looks about longer before it turns on you again: there is nobody else to turn on.
                f.calm = up.size() == 1 ? 100 : 40;
                target.displayClientMessage(Component.literal("It has lost you. Shoot its eyes while it looks about!").withStyle(ChatFormatting.GOLD), true);
                realm.playSound(null, home.x, home.y, home.z, SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 2.0F, 0.8F);
                return;
            }
        } else f.seen = null;
        boolean staring = cycle >= 160 && target != null;
        c.invulnerable = cycle >= 120;
        c.staring(staring);
        float yaw = target != null && cycle >= 120 ? face(c, f.seen != null ? f.seen : target.position()) : face(c, isle((f.t / 120) % ISLANDS));
        c.pose(turn(c.getYRot(), yaw, cycle >= 120 ? 4F : 1.2F), BOW, 4 + 4 * Mth.sin(f.t * 0.05F), 0);
        if (cycle == 239) f.stareAt = null;
        if (staring && f.t % 10 == 0) {
            Vec3 eye = c.position().add(0, 0.5, 0);
            for (ServerPlayer p : up) {
                if (realm.clip(new ClipContext(p.getEyePosition(), eye, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.BLOCK) continue;
                p.hurt(realm.damageSources().magic(), (float) NbConfig.settings.coilStareDamage);
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0, false, false));
            }
        }
    }

    /** Phase 2: it marks an island, comes up under it and eats it, then stays up a while to be shot. */
    private static void bites(ServerLevel realm, Fight f, Coil c, List<ServerPlayer> up) {
        NbConfig.Settings s = NbConfig.settings;
        List<Integer> left = new ArrayList<>();
        for (int i = 0; i < ISLANDS; i++) if (!f.gone[i]) left.add(i);
        switch (f.step) {
            case 0 -> {                                                          // it dives
                c.invulnerable = true;
                c.staring(false);
                c.setPos(c.getX(), Math.max(DECK - 60, c.getY() - 2.0), c.getZ());
                if (c.getY() <= DECK - 59) {
                    f.step = 1;
                    f.t = 0;
                    f.marked = left.size() > 2 ? pick(realm, f, left, up) : -1;
                    f.mark = 20 * Math.max(5, s.coilBiteSeconds);
                    if (f.marked >= 0) for (ServerPlayer p : team(realm))
                        p.displayClientMessage(Component.literal("It marks an island! Get off the red one, or ring its bell (a shot will do)!").withStyle(ChatFormatting.RED), true);
                }
            }
            case 1 -> {                                                          // the countdown under the marked island
                Vec3 under = f.marked >= 0 ? isle(f.marked) : new Vec3(CX + 0.5, DECK, CZ + 0.5);
                c.setPos(under.x, DECK - 40, under.z);
                if (f.marked >= 0) {
                    if (f.t % 4 == 0) for (int k = 0; k < 14; k++) {
                        double a = realm.random.nextDouble() * Math.PI * 2, r = realm.random.nextDouble() * ISLE;
                        realm.sendParticles(new DustParticleOptions(new Vector3f(0.75F, 0.05F, 0.05F), 2.0F), under.x + Math.cos(a) * r, DECK + 0.2 + realm.random.nextDouble() * 2,
                                under.z + Math.sin(a) * r, 1, 0, 0.05, 0, 0);
                    }
                    if (f.t % 20 == 0) {
                        realm.playSound(null, under.x, DECK - 3, under.z, SoundEvents.WARDEN_HEARTBEAT, SoundSource.HOSTILE, 3.0F, 0.5F + f.t / 400F);
                        int secs = (f.mark - f.t) / 20;
                        f.bar.setName(Component.literal("The Coil  -  GET OFF! " + secs).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                    }
                }
                if (f.t >= f.mark || f.marked < 0 && f.t > 60) {
                    f.step = 2;
                    f.t = 0;
                    f.bar.setName(Component.literal("The Coil").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                }
            }
            case 2 -> {                                                          // up, snout first, and snap
                Vec3 under = f.marked >= 0 ? isle(f.marked) : new Vec3(CX + 0.5, DECK, CZ + 0.5);
                c.setPos(under.x, Math.min(DECK + 4, DECK - 40 + f.t * 3.0), under.z);
                c.pose(c.getYRot(), 70, f.t < 14 ? 80 : 0, 0);
                if (f.t == 14 && f.marked >= 0) eat(realm, f, f.marked);
                if (f.t >= 26) {
                    f.step = 3;
                    f.t = 0;
                    Vec3 rest = new Vec3(CX + 0.5, DECK + 12, CZ + 0.5);
                    c.setPos(rest.x, rest.y, rest.z);
                }
            }
            case 3 -> {                                                          // it stays up: shoot its eyes
                c.invulnerable = false;
                ServerPlayer near = up.get(0);
                c.pose(turn(c.getYRot(), face(c, near.position()), 2F), BOW, 10, c.stunned > 0 ? 1 : 0);
                if (f.t % 200 == 100 && left.size() > 1) spawnFallen(realm, left);
                int stay = 20 * (c.stunned > 0 ? 16 : 10);
                if (c.stunned > 0) c.stunned--;
                if (f.t >= stay) {
                    f.step = 0;
                    f.t = 0;
                }
            }
        }
    }

    /** The island it goes for: the one most of the team stands on, else any. */
    private static int pick(ServerLevel realm, Fight f, List<Integer> left, List<ServerPlayer> up) {
        int best = left.get(realm.random.nextInt(left.size())), most = 0;
        for (int i : left) {
            int n = 0;
            for (ServerPlayer p : up) if (p.position().distanceTo(isle(i)) < ISLE + 1.5) n++;
            if (n > most) {
                most = n;
                best = i;
            }
        }
        return best;
    }

    private static void eat(ServerLevel realm, Fight f, int i) {
        f.gone[i] = true;
        Vec3 c = isle(i);
        realm.playSound(null, c.x, DECK, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.0F, 0.5F);
        for (int x = -ISLE - 2; x <= ISLE + 2; x++)
            for (int z = -ISLE - 2; z <= ISLE + 2; z++)
                for (int y = DECK - 5; y <= DECK + 4; y++) {
                    BlockPos p = BlockPos.containing(c.x + x, y, c.z + z);
                    if (Math.hypot(x, z) > ISLE + 2.2 || realm.getBlockState(p).isAir()) continue;
                    realm.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
                    if (realm.random.nextInt(6) == 0) realm.sendParticles(ParticleTypes.LARGE_SMOKE, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 1, 0, 0, 0, 0);
                }
        for (ServerPlayer p : team(realm))
            if (p.position().distanceTo(c) < ISLE + 2 && p.getY() > DECK - 3) p.hurt(realm.damageSources().magic(), (float) NbConfig.settings.coilBiteDamage);
    }

    private static void spawnFallen(ServerLevel realm, List<Integer> left) {
        int alive = realm.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(Mob.class), m -> m.getTags().contains("nb_gullet") && m.isAlive()).size();
        if (alive >= NbConfig.settings.coilMonstersMax) return;
        Vec3 c = isle(left.get(realm.random.nextInt(left.size())));
        Mob m = EntityType.HUSK.create(realm);
        if (m == null) return;
        m.moveTo(c.x, DECK + 6, c.z, 0, 0);
        m.addTag("nb_gullet");
        m.finalizeSpawn(realm, realm.getCurrentDifficultyAt(BlockPos.containing(c)), MobSpawnType.EVENT, null, null);
        realm.addFreshEntity(m);
    }

    /** Phase 3: its jaw on the biggest island left; shoot the roof of its mouth before the teeth meet. */
    private static void mouth(ServerLevel realm, Fight f, Coil c, List<ServerPlayer> up) {
        NbConfig.Settings s = NbConfig.settings;
        int at = -1;
        for (int i = 0; i < ISLANDS; i++) if (!f.gone[i]) {
            at = i;
            break;
        }
        Vec3 isle = at >= 0 ? isle(at) : new Vec3(CX + 0.5, DECK, CZ + 0.5);
        // lying beyond the island's outer edge, its mouth open towards the island's middle
        double ax = (isle.x - (CX + 0.5)) / RING, az = (isle.z - (CZ + 0.5)) / RING;
        c.anchor(1);
        c.staring(false);
        c.invulnerable = false;
        Vec3 roof = new Vec3(isle.x + ax * (ISLE + 7), DECK + 3.5, isle.z + az * (ISLE + 7));
        c.setPos(roof.x, roof.y, roof.z);
        int close = 20 * Math.max(10, s.coilMouthSeconds);
        int k = f.crush++ % (close + 60);
        float open = k < close ? 55 * (1 - k / (float) close) + 4 : (k < close + 10 ? 0 : 55 * Math.min(1, (k - close - 10) / 50F));
        c.pose((float) (Mth.atan2(-az, -ax) * Mth.RAD_TO_DEG) - 90, -4, open, 0);
        if (k % 40 == 0 && (k < close - 100 || k > close + 10)) for (ServerPlayer p : up) {
            // 0.179.0: which way it lies, for anyone not by its mouth already.
            if (p.position().distanceTo(roof) < 14) continue;
            String[] dirs = {"south", "south-west", "west", "north-west", "north", "north-east", "east", "south-east"};
            float bearing = (float) (Mth.atan2(roof.x - p.getX(), roof.z - p.getZ()) * Mth.RAD_TO_DEG);
            String way = dirs[Math.floorMod(Math.round(-bearing / 45F), 8)];
            p.displayClientMessage(Component.literal("Its mouth lies open to the " + way + ", by an island's edge. Shoot the roof of its mouth!").withStyle(ChatFormatting.GOLD), true);
        }
        if (k == close - 100) for (ServerPlayer p : up) p.displayClientMessage(Component.literal("The teeth are closing! Step back from its mouth!").withStyle(ChatFormatting.RED), true);
        if (k == close) {
            realm.playSound(null, roof.x, roof.y, roof.z, SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.HOSTILE, 5.0F, 0.4F);
            for (ServerPlayer p : up) if (p.position().distanceTo(roof) < 9) p.hurt(realm.damageSources().magic(), (float) s.coilCrushDamage);
        }
    }

    /** Fallen off: back on an island that is left, with a little harm. */
    private static void catchFall(ServerLevel realm, ServerPlayer p, Fight f) {
        int best = -1;
        for (int i = 0; i < ISLANDS; i++)
            if (!f.gone[i] && (best < 0 || isle(i).distanceToSqr(p.position()) < isle(best).distanceToSqr(p.position()))) best = i;
        if (best >= 0) {
            Vec3 c = isle(best);
            p.teleportTo(realm, c.x, DECK + 1, c.z, p.getYRot(), p.getXRot());
            p.resetFallDistance();
            p.setDeltaMovement(Vec3.ZERO);
            p.hurt(realm.damageSources().fall(), 4.0F);
            return;
        }
    }

    /** Where a player who goes down in the Gullet lies, or null if they are not in it. */
    static BlockPos downSpot(ServerPlayer p) {
        if (fight == null || !fight.team.contains(p.getUUID()) || p.level().dimension() != Arena.REALM) return null;
        if (p.getY() > DECK - 3) return p.blockPosition();
        for (int i = 0; i < ISLANDS; i++) if (!fight.gone[i]) return BlockPos.containing(isle(i)).above();
        return BlockPos.containing(isle(0)).above();
    }

    /** A self-revive in the Gullet: up again on an island that is left. */
    static void toStart(ServerPlayer p) {
        ServerLevel realm = Arena.realm(p.server);
        if (realm == null || fight == null) return;
        catchFall(realm, p, fight);
    }

    /** A bell rung on an island: if it is the marked one, the Coil flinches and misses. */
    static void onRightClick(PlayerInteractEvent.RightClickBlock e) {
        if (e.getEntity() instanceof ServerPlayer p) ring(p, e.getPos(), false);
    }

    /** 0.186.0: a bullet or an arrow hit a block: a bell counts as rung, as everywhere else. */
    static void shot(ServerPlayer p, BlockPos pos) {
        ring(p, pos, true);
    }

    private static void ring(ServerPlayer p, BlockPos pos, boolean shot) {
        if (fight == null || !(p.level() instanceof ServerLevel realm) || realm.dimension() != Arena.REALM) return;
        if (!realm.getBlockState(pos).is(Blocks.BELL)) return;
        Fight f = fight;
        if (shot && realm.getGameTime() < f.rangAt + 30) return;                 // the rest of the burst that rang it
        Nightblock.LOG.info("Nightblock: a bell in the Gullet at {}{}: {}", pos.toShortString(), shot ? " (shot)" : "", status());
        for (int i = 0; i < ISLANDS; i++) {
            if (f.gone[i] || isle(i).distanceTo(Vec3.atCenterOf(pos)) > ISLE + 1) continue;
            if (f.rung[i]) {
                p.displayClientMessage(Component.literal("This bell is cracked. It won't ring again.").withStyle(ChatFormatting.GRAY), true);
                return;
            }
            if (f.phase != 2 || f.step != 1 || f.marked != i) {
                p.displayClientMessage(Component.literal("Save it: ring it when it marks this island.").withStyle(ChatFormatting.GRAY), true);
                return;
            }
            f.rung[i] = true;
            f.rangAt = realm.getGameTime();
            f.marked = -1;
            f.t = f.mark;
            if (realm.getEntity(f.coil) instanceof Coil c) c.stunned = 20 * 4;
            for (ServerPlayer q : team(realm)) {
                Game.title(q, Component.literal("It flinches!").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD),
                        Component.literal(p.getGameProfile().getName() + " rang the bell. Shoot its eyes!").withStyle(ChatFormatting.YELLOW));
            }
            realm.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 3.0F, 0.7F);
            return;
        }
    }

    // ================================================================== the end

    /** A new run starts while a fight is on: put it away quietly, with no game over and no pay. */
    static void abandon(ServerLevel overworld) {
        Fight f = fight;
        if (f == null) return;
        fight = null;
        if (f.bar != null) f.bar.removeAllPlayers();
        ServerLevel realm = Arena.realm(overworld.getServer());
        if (realm != null) {
            forceLoad(realm, false);
            if (realm.getEntity(f.coil) instanceof Coil c) c.discard();
            for (Mob m : realm.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(Mob.class), m -> m.getTags().contains("nb_gullet"))) m.discard();
            Game.removeMarkers(realm, null);
        }
        for (UUID id : f.team) {
            ServerPlayer p = overworld.getServer().getPlayerList().getPlayer(id);
            if (p == null) continue;
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Net.ArenaMusic("", 1.0F));
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Net.CoilCam(false));
        }
        Nightblock.LOG.info("Nightblock: the Coil's fight put away for a new run");
    }

    static void end(ServerLevel overworld, ServerLevel realm, GameState gs, boolean won) {
        Fight f = fight;
        if (f == null) return;
        fight = null;
        List<ServerPlayer> team = new ArrayList<>();
        for (UUID id : f.team) {
            ServerPlayer p = overworld.getServer().getPlayerList().getPlayer(id);
            if (p != null) team.add(p);
        }
        if (f.bar != null) f.bar.removeAllPlayers();
        forceLoad(realm, false);
        if (realm.getEntity(f.coil) instanceof Coil c) c.discard();
        for (Mob m : realm.getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(Mob.class), m -> m.getTags().contains("nb_gullet"))) m.discard();
        Game.removeMarkers(realm, null);
        for (ServerPlayer p : team) {
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Net.ArenaMusic("", 1.0F));
            Net.CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Net.CoilCam(false));
            GameState.RunPlayer rp = gs.players.get(p.getUUID());
            if (rp != null && rp.downed) Game.revive(p, gs, false);
            else Game.toIsland(p, overworld, gs);
        }
        List<ServerPlayer> all = new ArrayList<>(overworld.getServer().getPlayerList().getPlayers());
        if (won) Game.coilEnd(overworld, gs, all, true, Math.max(0, NbConfig.settings.coilWinStars));
        else Game.coilEnd(overworld, gs, all, false, Math.max(0, f.pay / 2));
    }

    // ================================================================== the blade, as a thing

    public static class Blade extends PathfinderMob {
        static final int FALL = 24;
        Vec3 target;
        int landed, sinking = -1;

        public Blade(EntityType<? extends Blade> type, Level level) {
            super(type, level);
            setInvulnerable(true);
            setPersistenceRequired();
            setNoGravity(true);
            noPhysics = true;
        }

        boolean round(Player p) {
            return target != null && Math.hypot(p.getX() - target.x, p.getZ() - target.z) < 4.5 && Math.abs(p.getY() - target.y) < 3;
        }

        void sink() {
            if (sinking < 0) sinking = 0;
        }

        @Override
        public void tick() {
            super.tick();
            setDeltaMovement(Vec3.ZERO);
            if (level().isClientSide) {
                if (random.nextInt(3) == 0) level().addParticle(ParticleTypes.SOUL, getX() + (random.nextDouble() - 0.5) * 3, getY() + random.nextDouble() * 0.5,
                        getZ() + (random.nextDouble() - 0.5) * 3, 0, 0.03, 0);
                return;
            }
            if (sinking < 0 && !getUUID().equals(bladeId)) {
                discard();
                return;
            }
            if (target == null) target = position();
            if (sinking >= 0) {
                setPos(target.x, target.y - sinking * 0.25, target.z);
                if (++sinking > 40) discard();
            } else if (landed < FALL) {
                landed++;
                double k = landed / (double) FALL;
                setPos(target.x, target.y + 60 * (1 - k * k), target.z);
                if (landed == FALL) {
                    level().playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 3.0F, 0.3F);
                    ((ServerLevel) level()).sendParticles(ParticleTypes.EXPLOSION, getX(), getY(), getZ(), 6, 1.5, 0.3, 1.5, 0);
                }
            } else {
                setPos(target.x, target.y, target.z);
                if (tickCount % 60 == 0) level().playSound(null, getX(), getY() + 3, getZ(), SoundEvents.BEACON_AMBIENT, SoundSource.HOSTILE, 2.0F, 0.5F);
            }
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return false;
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        protected void doPush(Entity e) {}

        @Override
        public boolean removeWhenFarAway(double d) {
            return false;
        }

        @Override
        public boolean shouldRenderAtSqrDistance(double d) {
            return d < 256 * 256;
        }

        @Override
        public void addAdditionalSaveData(CompoundTag t) {
            super.addAdditionalSaveData(t);
            if (target != null) {
                t.putDouble("tx", target.x);
                t.putDouble("ty", target.y);
                t.putDouble("tz", target.z);
            }
            t.putInt("landed", landed);
            t.putInt("sinking", sinking);
        }

        @Override
        public void readAdditionalSaveData(CompoundTag t) {
            super.readAdditionalSaveData(t);
            if (t.contains("tx")) target = new Vec3(t.getDouble("tx"), t.getDouble("ty"), t.getDouble("tz"));
            landed = t.getInt("landed");
            sinking = t.contains("sinking") ? t.getInt("sinking") : -1;
        }
    }

    // ================================================================== the Coil, as a thing

    /**
     * Its head is drawn by GulletClient round where it is (between its eyes, or the roof of its mouth at the end) from its
     * pose: which way it faces (yRot), how far its snout is tipped up, and how far its jaw is open. What is hit (0.182.0)
     * are its parts: a box on each eye, or a row of them along the roof of its mouth, moved with the skull, which tips
     * back as the jaw opens.
     */
    public static class Coil extends PathfinderMob {
        static final EntityDataAccessor<Float> PITCH = SynchedEntityData.defineId(Coil.class, EntityDataSerializers.FLOAT);
        static final EntityDataAccessor<Float> JAW = SynchedEntityData.defineId(Coil.class, EntityDataSerializers.FLOAT);
        static final EntityDataAccessor<Byte> FLAGS = SynchedEntityData.defineId(Coil.class, EntityDataSerializers.BYTE);
        static final EntityDataAccessor<CompoundTag> BOX = SynchedEntityData.defineId(Coil.class, EntityDataSerializers.COMPOUND_TAG);
        boolean invulnerable = true;
        int stunned;
        private Spot[] spots;
        private float[] box = BOXES;
        /** Which part each shot struck first, and when: a blast, or a bullet going through, hurts it once. */
        private final Map<Integer, int[]> struck = new java.util.HashMap<>();

        public Coil(EntityType<? extends Coil> type, Level level) {
            super(type, level);
            setNoGravity(true);
            noPhysics = true;
            setPersistenceRequired();
            spots = new Spot[]{new Spot(this, 0), new Spot(this, 1), new Spot(this, 2), new Spot(this, 3)};
            setId(ENTITY_COUNTER.getAndAdd(spots.length + 1) + 1);
        }

        /**
         * 0.190.0: whatever the blow, it never dies of one in a real fight: at 1 it sinks (Fight.dying) and the run is won.
         * hurtAt stops a blow at 1, but the damage bonuses (gun tier, assist, Deadeye) are put on after, in LivingHurtEvent,
         * so a hit on the roof of its mouth could take it past 0: it died, the fight found it gone and called it lost.
         */
        @Override
        public void setHealth(float h) {
            if (!level().isClientSide && fight != null && fight.hold == 0 && !fight.practice && h < 1 && getHealth() > 0) {
                h = 1;
                if (fight.dying < 0) fight.dying = 0;
            }
            super.setHealth(h);
        }

        /** The parts' numbers follow its own, the same on both sides. */
        @Override
        public void setId(int id) {
            super.setId(id);
            if (spots != null) for (int i = 0; i < spots.length; i++) spots[i].setId(id + i + 1);
        }

        @Override
        public boolean isMultipartEntity() {
            return true;
        }

        @Override
        public net.minecraftforge.entity.PartEntity<?>[] getParts() {
            return spots;
        }

        void boxes(float[] b) {
            CompoundTag t = new CompoundTag();
            for (int i = 0; i < b.length; i++) t.putFloat("" + i, b[i]);
            entityData.set(BOX, t);
        }

        private float[] readBoxes() {
            CompoundTag t = entityData.get(BOX);
            float[] b = BOXES.clone();
            for (int i = 0; i < b.length; i++) if (t.contains("" + i)) b[i] = t.getFloat("" + i);
            return b;
        }

        @Override
        public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
            super.onSyncedDataUpdated(key);
            if (BOX.equals(key)) box = readBoxes();
        }

        /** A point of the skull (model space) in the world, as GulletClient draws it. */
        private Vec3 onSkull(Vector3f p) {
            float yaw = getYRot() * Mth.DEG_TO_RAD, pitch = pitch() * Mth.DEG_TO_RAD, tip = jaw() * 0.4F * Mth.DEG_TO_RAD;
            Vector3f at = anchor() == 1 ? ROOF : EYES;
            float x = p.x - HINGE.x, y = p.y - HINGE.y;
            float mx = (x * Mth.cos(tip) - y * Mth.sin(tip) + HINGE.x - at.x) * SIZE, my = (x * Mth.sin(tip) + y * Mth.cos(tip) + HINGE.y - at.y) * SIZE, mz = (p.z - at.z) * SIZE;
            Vector3f fx = new Vector3f(-Mth.sin(yaw) * Mth.cos(pitch), Mth.sin(pitch), Mth.cos(yaw) * Mth.cos(pitch));
            Vector3f fz = new Vector3f(fx).cross(0, 1, 0).normalize(), fy = new Vector3f(fz).cross(fx).normalize();
            return new Vec3(getX() + fx.x * mx + fy.x * my + fz.x * mz, getY() + 0.5 + fx.y * mx + fy.y * my + fz.y * mz, getZ() + fx.z * mx + fy.z * my + fz.z * mz);
        }

        /** Its boxes, where its head is now. */
        void place() {
            if (spots == null) return;
            float[] b = box;
            if (anchor() == 0) {
                for (int i = 0; i < 2; i++) {
                    int side = i == 0 ? 1 : -1;
                    spots[i].put(onSkull(new Vector3f(EYE.x + b[0] / SIZE, EYE.y + b[1] / SIZE, side * (EYE.z + b[2] / SIZE))), b[3], b[4]);
                }
                spots[2].off();
                spots[3].off();
            } else {
                int n = spots.length;
                for (int i = 0; i < n; i++) {
                    float along = b[7] * ((i + 0.5F) / n - 0.5F);
                    spots[i].put(onSkull(new Vector3f(PALATE.x + (b[5] + along) / SIZE, PALATE.y + b[6] / SIZE, PALATE.z)), b[8], b[9]);
                }
            }
            setBoundingBox(makeBoundingBox());
        }

        /** Its own box is only for what looks for creatures near a place (blasts): round the middle of its parts. */
        @Override
        protected net.minecraft.world.phys.AABB makeBoundingBox() {
            if (spots == null || !spots[0].on) return super.makeBoundingBox();
            Vec3 m = onSkull(anchor() == 0 ? new Vector3f(EYE.x, EYE.y, 0) : PALATE);
            return net.minecraft.world.phys.AABB.ofSize(m, 2, 2, 2);
        }

        void held(boolean on) {
            byte f = entityData.get(FLAGS);
            entityData.set(FLAGS, (byte) (on ? f | 4 : f & ~4));
        }

        boolean held() {
            return (entityData.get(FLAGS) & 4) != 0;
        }

        @Override
        protected void defineSynchedData() {
            super.defineSynchedData();
            entityData.define(BOX, new CompoundTag());
            entityData.define(PITCH, -15F);
            entityData.define(JAW, 0F);
            entityData.define(FLAGS, (byte) 0);
        }

        void pose(float yaw, float pitch, float jaw, int stun) {
            setYRot(yaw);
            yRotO = yaw;
            setYBodyRot(yaw);
            setYHeadRot(yaw);
            entityData.set(PITCH, pitch);
            entityData.set(JAW, jaw);
            place();
        }

        void staring(boolean on) {
            byte f = entityData.get(FLAGS);
            entityData.set(FLAGS, (byte) (on ? f | 1 : f & ~1));
        }

        boolean staring() {
            return (entityData.get(FLAGS) & 1) != 0;
        }

        /** 0: the box is at its eyes; 1: at the roof of its mouth. */
        void anchor(int which) {
            byte f = entityData.get(FLAGS);
            entityData.set(FLAGS, (byte) (which == 1 ? f | 2 : f & ~2));
        }

        int anchor() {
            return (entityData.get(FLAGS) & 2) != 0 ? 1 : 0;
        }

        float pitch() {
            return entityData.get(PITCH);
        }

        float jaw() {
            return entityData.get(JAW);
        }

        @Override
        public void tick() {
            super.tick();
            setDeltaMovement(Vec3.ZERO);
            place();
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return hurtAt(-1, source, amount);
        }

        /** The same shot in another part of it already. */
        private boolean again(int spot, DamageSource source) {
            Entity by = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
            if (by == null) return false;
            struck.values().removeIf(s -> tickCount - s[1] > 20);
            int[] was = struck.get(by.getId());
            // A swing or a beam comes from its player, again and again: only the same moment counts as the same one.
            if (was != null && (!(by instanceof LivingEntity) || was[1] == tickCount)) return was[0] != spot;
            struck.put(by.getId(), new int[]{spot, tickCount});
            return false;
        }

        boolean hurtAt(int spot, DamageSource source, float amount) {
            if (level().isClientSide) return false;
            if (source.is(net.minecraft.world.damagesource.DamageTypes.FELL_OUT_OF_WORLD)) return false;
            if (invulnerable || fight == null || fight.dying >= 0) return false;
            if (!(source.getEntity() instanceof Player)) return false;                         // its own monsters' blows, and falls, do nothing
            if (again(spot, source)) return false;
            if (fight.hold > 0) {
                // Held still to have its boxes moved: it says where it was hit, and takes nothing.
                String where = spot < 0 ? "blast" : anchor() == 1 ? "roof of its mouth" : "eye";
                if (source.getEntity() instanceof ServerPlayer p) p.displayClientMessage(Component.literal("Hit: " + where).withStyle(ChatFormatting.GREEN), true);
                boolean hit = super.hurt(source, 0.01F);
                setHealth(getHealth() + 0.01F);
                invulnerableTime = 0;
                return hit;
            }
            float dealt = stunned > 0 ? amount * 2 : amount;
            if (getHealth() - dealt <= 1) {                                      // it never dies of a blow: it sinks (Fight.dying)
                dealt = Math.max(0, getHealth() - 1);
                fight.dying = 0;
            }
            boolean hit = dealt > 0 && super.hurt(source, dealt);
            invulnerableTime = 0;                                                // every bullet counts
            return hit;
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        protected void doPush(Entity e) {}

        @Override
        public boolean removeWhenFarAway(double d) {
            return false;
        }

        @Override
        public boolean shouldRenderAtSqrDistance(double d) {
            return d < 512 * 512;
        }

        @Override
        public boolean isPickable() {
            return false;                                                        // its parts are
        }
    }

    /** One of the Coil's hit boxes (0.182.0): a shot in it hurts the Coil. */
    static final class Spot extends net.minecraftforge.entity.PartEntity<Coil> {
        final int index;
        boolean on;
        private EntityDimensions size = EntityDimensions.fixed(1, 1);

        Spot(Coil c, int index) {
            super(c);
            this.index = index;
            noPhysics = true;
        }

        void put(Vec3 middle, float w, float h) {
            if (size.width != w || size.height != h) {
                size = EntityDimensions.fixed(w, h);
                refreshDimensions();
            }
            xo = xOld = getX();
            yo = yOld = getY();
            zo = zOld = getZ();
            setPos(middle.x, middle.y - h / 2, middle.z);
            if (!on) {
                xo = xOld = getX();
                yo = yOld = getY();
                zo = zOld = getZ();
            }
            on = true;
        }

        void off() {
            on = false;
            setPos(getParent().getX(), DECK - 200, getParent().getZ());
        }

        @Override
        public EntityDimensions getDimensions(Pose pose) {
            return size == null ? EntityDimensions.fixed(1, 1) : size;
        }

        /** The very middle of it is what TaCZ counts as a headshot. */
        @Override
        protected float getEyeHeight(Pose pose, EntityDimensions d) {
            return d.height / 2;
        }

        @Override
        protected void defineSynchedData() {}

        @Override
        protected void readAdditionalSaveData(CompoundTag t) {}

        @Override
        protected void addAdditionalSaveData(CompoundTag t) {}

        @Override
        public boolean isPickable() {
            return on;
        }

        @Override
        public boolean is(Entity e) {
            return this == e || getParent() == e;
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return on && getParent().hurtAt(index, source, amount);
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }
    }
}
