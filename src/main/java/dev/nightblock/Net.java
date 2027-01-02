package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import net.minecraft.network.FriendlyByteBuf;
import java.util.List;
import java.util.Optional;

/** The mod's packets: hold-to-revive, reach-around block placement, the stars tracker and power-up effects. */
public final class Net {
    private Net() {}

    // Bumped when packets change: client and server must run the same Nightblock.
    private static final String VERSION = "66";            // 0.190.0: Stars carries the reload speeds (Quickhands) (65: relic pets; 64: the active and passive slots)
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Nightblock.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    /** One player's numbers for the look back after a run (0.49.0). */
    public record PostRunRow(String name, int kills, int downs, int revives, int emeralds, boolean ready) {}

    /** Server -> client: the look back after a run; open false ends it (the next run is starting). */
    public record PostRun(boolean open, int nights, long blocks, int tiles, int seconds, java.util.List<PostRunRow> rows,
                          java.util.List<BlockPos> sights, boolean won, String title, String line) {}

    /** Client -> server: a melee swing (0.53.0): heavy with its charge 0..1, or light; or a shove while blocking. */
    public record MeleeSwing(byte kind, float charge) {}
    /** A player's gun would not fire and was drawn again (TaczUnstick): what TaCZ's states were, for the server's log. */
    public record GunStuck(String state) {}

    /** Server -> client: your stamina (the pips under the crosshair). */
    public record Stamina(float now, int max) {}

    /** Server -> client: your blow landed - a jolt of the camera this strong for this many ticks. */
    public record HitStop(int ticks, float strength) {}
    /** Server: a visible bolt from a to b for everyone within 64 blocks (Bolts draws it). */
    static void bolt(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 a, net.minecraft.world.phys.Vec3 b) {
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(a.x, a.y, a.z, 64, level.dimension())),
                new Bolt((float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z, 0));
    }
    /** Server: a straight streak of this colour, for everyone within 64 blocks (0.101.0). */
    static void beam(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 a, net.minecraft.world.phys.Vec3 b, int rgb) {
        CHANNEL.send(PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(a.x, a.y, a.z, 64, level.dimension())),
                new Bolt((float) a.x, (float) a.y, (float) a.z, (float) b.x, (float) b.y, (float) b.z, rgb));
    }
    private static PacketDistributor.PacketTarget near(net.minecraft.server.level.ServerLevel level, net.minecraft.world.phys.Vec3 at) {
        return PacketDistributor.NEAR.with(() -> new PacketDistributor.TargetPoint(at.x, at.y, at.z, 80, level.dimension()));
    }
    /** Server: a bullet of the Double Helix's set out, or has chosen another monster (0.102.0, ShotFx draws it). */
    static void dart(net.minecraft.server.level.ServerLevel level, int id, net.minecraft.world.entity.Entity target, net.minecraft.world.phys.Vec3 at, net.minecraft.world.phys.Vec3 going) {
        CHANNEL.send(near(level, at), new Dart(id, target == null ? -1 : target.getId(), at.toVector3f(), going.toVector3f()));
    }
    /** Server: pellets of this player's have come to rest there. */
    static void shards(net.minecraft.server.level.ServerLevel level, ServerPlayer p, java.util.List<net.minecraft.world.phys.Vec3> at) {
        CHANNEL.send(near(level, p.position()), new Shards(p.getId(), at.stream().map(net.minecraft.world.phys.Vec3::toVector3f).toList()));
    }
    /** Server: they are called back, or (false) gone. */
    static void recall(net.minecraft.server.level.ServerLevel level, ServerPlayer p, boolean home) {
        CHANNEL.send(near(level, p.position()), new Recall(p.getId(), home));
    }
    /** Server: a star of this player's, joined to the one before (-1: to none); no ticks: it goes out. */
    static void star(net.minecraft.server.level.ServerLevel level, ServerPlayer p, int id, net.minecraft.world.phys.Vec3 at, int before, int ticks) {
        CHANNEL.send(near(level, at), new Star(id, p.getId(), at.toVector3f(), before, ticks));
    }
    /** Server: something an Eclipse weapon does, for WonderFx to draw; what the numbers mean is said there (0.103.0). */
    static void fx(net.minecraft.server.level.ServerLevel level, int kind, int who, int a, int b, float size, net.minecraft.world.phys.Vec3... at) {
        CHANNEL.send(near(level, at[0]), new Wfx(kind, who, a, b, size, java.util.Arrays.stream(at).map(net.minecraft.world.phys.Vec3::toVector3f).toList()));
    }
    public record Wfx(int kind, int who, int a, int b, float size, java.util.List<org.joml.Vector3f> at) {}
    public record Dart(int id, int target, org.joml.Vector3f at, org.joml.Vector3f going) {}
    public record Shards(int owner, java.util.List<org.joml.Vector3f> at) {}
    public record Recall(int owner, boolean home) {}
    public record Star(int id, int owner, org.joml.Vector3f at, int before, int ticks) {}
    public record Powerups(int doubleLeft, int instaLeft) {}
    /** Server to client (0.140.0): a guardian's music to play ("" for none) and how fast and high (Arena, Soundtrack). */
    public record ArenaMusic(String pool, float pitch) {}
    public record Bolt(float ax, float ay, float az, float bx, float by, float bz, int straight) {}
    /** Client to server (0.54.0): the knife's heavy wind-up began (true) or was dropped without a swing (false). */
    public record MeleeCharge(boolean on) {}
    /** Server to everyone who can see the player (0.54.0): which knife move to show on the player's body. */
    public record MeleeAnim(int entity, byte move) {}

    /** Client -> server: Ready (or not) for the next run. */
    public record PostRunReady(boolean ready) {}

    /** Client -> server: shift + jump on a coffin board - let me drop through it (0.47.0). */
    public record BoardDrop() {}

    /** Client -> server: the revive key went down or came up. */
    public record ReviveKey(boolean held) {}

    /** Server -> client: you are (or are no longer) standing at a downed teammate. */
    public record ReviveNear(boolean near) {}

    /** Client -> server: place the held block at this spot, against the side of the block under the player. */
    public record ReachPlace(BlockPos target, Direction dir) {}

    /** Server -> client: how many stars you have and how many keys the team holds (the tracker in the corner of the screen; keys -1: none to show). */
    /**
     * The tracker's stars, the team's keys, (0.117.0) the player's perks: "id\tname\twhat it does" each, and (0.190.0)
     * how many times as fast they reload, and reload shell by shell (Quickhands; 1 without it).
     */
    public record Stars(int stars, int keys, List<String> perks, float reload, float shellReload) {}

    /** Server -> client: a power-up went off there. kind is Powerups.Type's ordinal. */
    public record Fx(int kind, double x, double y, double z) {}

    /** Server -> client: the hour. 0 day, 1 night, 2 a night with a boss out, 3 a blood moon, 4 a pack night (2 and up look alike but for the red moon); and which night it is (by day, the next). */
    public record Mood(int phase, int night) {}

    /** Server -> client: the Coil shows itself. kind 0 arches, 1 passing below, 2 the head; where round the sky (degrees); how long (ticks). */
    public record Sighting(int kind, float azimuth, int seed, int ticks) {}

    /** The Coil comes up under there and swallows it (0.45.0). */
    public record Bite(BlockPos centre, int radius, int bottom, int top) {}

    /** A block the Coil's bite breaks loose: where, which, and whether its jaws flung it (or it just falls). */
    public record Crumb(BlockPos at, int state, boolean flung) {}

    /** Server -> client: blocks to show falling (0.87.0). */
    public record Crumbs(java.util.List<Crumb> list) {}

    /** Server -> client: you have walked into a place. kind is ZoneBanner.ZONE or STRUCTURE. */
    public record Place(int kind, String name) {}

    /** What a zone's biome has on its ground: kind (NONE, MIST, SAND), how much (0..2), colour (-1: a pale shade of the biome's haze). */
    public record GroundEffect(int kind, float density, int rgb) {
        public static final int NONE = 0, MIST = 1, SAND = 2;
    }

    /** Server -> client: what lies on the ground in each zone's biome (GroundMist). */
    public record Ground(java.util.Map<ResourceLocation, GroundEffect> effects) {}

    // ---- gear (0.140.0, see Gear)
    /** Client -> server: 0 let go of the line or the rope, 1 use the tool, 2 take it in hand. Putting it away is choosing a hotbar slot. */
    public record GearKey(byte what) {}
    /** 0.183.0: the grenade key let go: throw the grenade in that inventory slot (GrenadeClient, Grenades.lob). */
    public record GrenadeThrow(int slot) {}

    /** The inventory screen's Sort button (0.183.0, InvSort). */
    public record SortInventory() {}
    /** Client -> server on joining (0.184.0): the player's Nightblock version, so a mismatch can be told (VersionTag). */
    public record Hello(String version) {}
    /** Server -> client (0.185.0): the storage screen just opened is a plain one, so it may have the chest buttons (ChestSort). */
    public record ChestSortable(int containerId) {}
    /** Client -> server (0.185.0): a chest button pressed: ChestSort.SORT, DEPOSIT, MATCHING, RESTOCK, TAKE or PACK. */
    public record ChestAction(int containerId, byte what) {}
    /** Server -> client (0.185.0): a Gnomling has leapt at this player's face (GnomeScareClient). */
    public record GnomeScare(int variant) {}
    /** Client -> server (0.173.0): the flashlight key. */
    public record FlashKey() {}
    /** Server -> client: the players whose gun flashlight is lit now (GunLight, FlashClient). */
    public record FlashLit(List<java.util.UUID> who) {}
    /** Client -> server (0.189.0): whether our shader draws this player's own beam, so no light blocks for it (GunLight). */
    public record FlashShader(boolean on) {}
    /** Server -> client: your own tool (0 none, else Gear.Kind + 1); charges -1 when it has none; ticks until ready or until the next charge. */
    public record GearState(byte kind, byte charges, byte most, int left, int total, byte passive, int pUsed, int pTotal) {}
    /** Server -> client (0.178.0): what holding F gets, and how far along it is (HoldRing). */
    public record HoldState(byte state, short held, short need, net.minecraft.world.item.ItemStack icon) {}
    /** Server -> client (0.179.0): the Coil's fight is lost, so watch it from behind yourself (true), or have your own view back. */
    public record CoilCam(boolean on) {}
    /** Server -> client (0.182.0): open the sliders for the Coil's hit boxes; which it shows (1 eyes, 2 mouth), its jaw, the boxes. */
    public record CoilAdjust(byte which, float jaw, float[] boxes) {}
    /** Client -> server: what they are now (what: 0 moved, 1 and save them, 2 finished). Only an op's counts. */
    public record CoilAdjusted(byte what, byte which, float jaw, float[] boxes) {}

    private static void floats(net.minecraft.network.FriendlyByteBuf b, float[] v) {
        b.writeByte(v.length);
        for (float x : v) b.writeFloat(x);
    }

    private static float[] floats(net.minecraft.network.FriendlyByteBuf b) {
        float[] v = new float[Math.min(32, b.readUnsignedByte())];
        for (int i = 0; i < v.length; i++) v[i] = b.readFloat();
        return v;
    }
    /** Server -> client (0.180.0): whether an empty gun reloads by itself for you (AutoReload; the assist's switch). */
    public record AutoReloadOn(boolean on) {}
    public record GearWorn(java.util.UUID who, int kind) {}
    public record GearLine(org.joml.Vector3f a, org.joml.Vector3f b) {}
    /** Server -> client: who wears what, and every line there is. */
    public record GearAll(List<GearWorn> worn, List<GearLine> lines) {}
    /** Server -> client: a rope went out to `at` and pulls its player to `to`; speed 0: nothing held; below 0: only the launcher's kick. */
    public record GearHook(int who, org.joml.Vector3f at, org.joml.Vector3f to, float speed) {}
    /** Server -> client: this player rides from there to there; speed 0: they have let go (of a rope as well). */
    public record GearRide(int who, org.joml.Vector3f from, org.joml.Vector3f to, float speed) {
        static GearRide off(int who) {
            return new GearRide(who, new org.joml.Vector3f(), new org.joml.Vector3f(), 0F);
        }
    }

    /** To the player and everyone who can see them. */
    /** Server -> client: what everyone wears from their prestiges (Looks), by slot; "" for nothing. */
    public record LooksOf(java.util.UUID who, List<String> worn) {}
    public record LooksAll(List<LooksOf> all) {}

    static void gear(ServerPlayer p, Object m) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), m);
    }

    static void gearTo(ServerPlayer p, Object m) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), m);
    }

    /** Server -> client: what this monster has lost (Limbs), and which of it just now (0: nothing new), knocked that way. */
    public record LimbsOff(int who, byte mask, byte fresh, org.joml.Vector3f dir) {}

    static void limbs(net.minecraft.world.entity.Entity e, int mask, int fresh, net.minecraft.world.phys.Vec3 dir) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> e), new LimbsOff(e.getId(), (byte) mask, (byte) fresh, dir.toVector3f()));
    }

    static void limbsTo(ServerPlayer p, net.minecraft.world.entity.Entity e, int mask) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new LimbsOff(e.getId(), (byte) mask, (byte) 0, new org.joml.Vector3f()));
    }

    private static void registerGear() {
        CHANNEL.registerMessage(56, LimbsOff.class, (m, b) -> {
            b.writeVarInt(m.who());
            b.writeByte(m.mask());
            b.writeByte(m.fresh());
            b.writeVector3f(m.dir());
        }, b -> new LimbsOff(b.readVarInt(), b.readByte(), b.readByte(), b.readVector3f()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> LimbsClient.on(m.who(), m.mask(), m.fresh(), m.dir())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(66, AutoReloadOn.class, (m, b) -> b.writeBoolean(m.on()), b -> new AutoReloadOn(b.readBoolean()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AutoReload.on = m.on()));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(67, CoilAdjust.class, (m, b) -> {
            b.writeByte(m.which());
            b.writeFloat(m.jaw());
            floats(b, m.boxes());
        }, b -> new CoilAdjust(b.readByte(), b.readFloat(), floats(b)), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.nightblock.CoilAdjust.open(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(68, CoilAdjusted.class, (m, b) -> {
            b.writeByte(m.what());
            b.writeByte(m.which());
            b.writeFloat(m.jaw());
            floats(b, m.boxes());
        }, b -> new CoilAdjusted(b.readByte(), b.readByte(), b.readFloat(), floats(b)), (m, ctx) -> {
            ctx.get().enqueueWork(() -> {
                ServerPlayer p = ctx.get().getSender();
                if (p != null) Gullet.adjusted(p, m.what(), m.which(), m.jaw(), m.boxes());
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(65, CoilCam.class, (m, b) -> b.writeBoolean(m.on()), b -> new CoilCam(b.readBoolean()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GulletClient.camera(m.on())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(64, HoldState.class, (m, b) -> {
            b.writeByte(m.state());
            b.writeShort(m.held());
            b.writeShort(m.need());
            b.writeItem(m.icon());
        }, b -> new HoldState(b.readByte(), b.readShort(), b.readShort(), b.readItem()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> HoldRing.on(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(62, FlashKey.class, (m, b) -> {}, b -> new FlashKey(), (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> GunLight.toggle(p));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(63, FlashLit.class, (m, b) -> {
            b.writeVarInt(m.who().size());
            for (java.util.UUID u : m.who()) b.writeUUID(u);
        }, b -> {
            int k = Math.min(b.readVarInt(), 256);
            List<java.util.UUID> l = new java.util.ArrayList<>();
            for (int i = 0; i < k; i++) l.add(b.readUUID());
            return new FlashLit(l);
        }, (m, ctx) -> {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> FlashClient.lit(m.who())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(77, FlashShader.class, (m, b) -> b.writeBoolean(m.on()), b -> new FlashShader(b.readBoolean()), (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> GunLight.shader(p, m.on()));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(71, GrenadeThrow.class, (m, b) -> b.writeVarInt(m.slot()), b -> new GrenadeThrow(b.readVarInt()), (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> Grenades.lob(p, m.slot()));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(72, SortInventory.class, (m, b) -> {}, b -> new SortInventory(), (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> InvSort.sort(p));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(73, Hello.class, (m, b) -> b.writeUtf(m.version(), 64), b -> new Hello(b.readUtf(64)), (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> VersionTag.hello(p, m.version()));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(74, ChestSortable.class, (m, b) -> b.writeVarInt(m.containerId()), b -> new ChestSortable(b.readVarInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                    () -> () -> ChestSortClient.allow(m.containerId())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(75, ChestAction.class, (m, b) -> { b.writeVarInt(m.containerId()); b.writeByte(m.what()); },
                b -> new ChestAction(b.readVarInt(), b.readByte()), (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> ChestSort.act(p, m.containerId(), m.what()));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(76, GnomeScare.class, (m, b) -> b.writeVarInt(m.variant()), b -> new GnomeScare(b.readVarInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GnomeScareClient.start(m.variant())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(50, GearKey.class, (m, b) -> b.writeByte(m.what()), b -> new GearKey(b.readByte()), (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> {
                if (m.what() == 1) Gear.use(p);
                else if (m.what() == 2) Gear.draw(p);
                else Gear.letGo(p);
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(51, GearState.class, (m, b) -> {
            b.writeByte(m.kind());
            b.writeByte(m.charges());
            b.writeByte(m.most());
            b.writeVarInt(m.left());
            b.writeVarInt(m.total());
            b.writeByte(m.passive());
            b.writeVarInt(m.pUsed());
            b.writeVarInt(m.pTotal());
        }, b -> new GearState(b.readByte(), b.readByte(), b.readByte(), b.readVarInt(), b.readVarInt(), b.readByte(), b.readVarInt(), b.readVarInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GearClient.state(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(52, GearAll.class, (m, b) -> {
            b.writeCollection(m.worn(), (x, w) -> {
                x.writeUUID(w.who());
                x.writeVarInt(w.kind());
            });
            b.writeCollection(m.lines(), (x, l) -> {
                x.writeVector3f(l.a());
                x.writeVector3f(l.b());
            });
        }, b -> new GearAll(b.readList(x -> new GearWorn(x.readUUID(), x.readVarInt())), b.readList(x -> new GearLine(x.readVector3f(), x.readVector3f()))), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GearClient.all(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(53, GearHook.class, (m, b) -> {
            b.writeVarInt(m.who());
            b.writeVector3f(m.at());
            b.writeVector3f(m.to());
            b.writeFloat(m.speed());
        }, b -> new GearHook(b.readVarInt(), b.readVector3f(), b.readVector3f(), b.readFloat()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GearClient.hook(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(54, GearRide.class, (m, b) -> {
            b.writeVarInt(m.who());
            b.writeVector3f(m.from());
            b.writeVector3f(m.to());
            b.writeFloat(m.speed());
        }, b -> new GearRide(b.readVarInt(), b.readVector3f(), b.readVector3f(), b.readFloat()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GearClient.ride(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    static void register() {
        registerGear();
        CHANNEL.registerMessage(55, LooksAll.class, (m, b) -> b.writeCollection(m.all(), (x, l) -> {
            x.writeUUID(l.who());
            x.writeCollection(l.worn(), net.minecraft.network.FriendlyByteBuf::writeUtf);
        }), b -> new LooksAll(b.readList(x -> new LooksOf(x.readUUID(), x.readList(net.minecraft.network.FriendlyByteBuf::readUtf)))), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> LooksClient.all(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(21, WorldMap.Data.class, WorldMap.Data::write, WorldMap.Data::read, (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MapClient.data = m));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(22, WorldMap.Mates.class, WorldMap.Mates::write, WorldMap.Mates::read, (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MapClient.mates = m.list()));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(23, Notices.Notice.class, Notices.Notice::write, Notices.Notice::read, (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> NoticeHud.receive(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(24, Arsenal.View.class, Arsenal.View::write, Arsenal.View::read, (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ArsenalScreen.receive(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(25, Arsenal.Act.class, Arsenal.Act::write, Arsenal.Act::read, (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> Arsenal.act(p, m));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        // The vending screen (0.156.0).
        CHANNEL.registerMessage(57, Vend.View.class, Vend.View::write, Vend.View::read, (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> VendScreen.receive(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(58, Vend.Act.class, Vend.Act::write, Vend.Act::read, (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> Vend.act(p, m));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        // A shopkeeper's menu (0.182.0).
        CHANNEL.registerMessage(69, Talk.View.class, Talk.View::write, Talk.View::read, (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> KeeperScreen.receive(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(70, Talk.Act.class, Talk.Act::write, Talk.Act::read, (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> Talk.act(p, m));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        // The tarot cards (0.171.0).
        CHANNEL.registerMessage(60, Tarot.View.class, Tarot.View::write, Tarot.View::read, (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> TarotClient.receive(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(61, Tarot.Give.class, Tarot.Give::write, Tarot.Give::read, (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> Tarot.give(p, m));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        // The meal eaten, and when healing starts (0.159.0).
        CHANNEL.registerMessage(59, Meals.State.class, Meals.State::write, Meals.State::read, (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> VitalsHud.meal(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        // Map pings (0.126.0): a player points at a spot, everyone sees it for a few seconds.
        CHANNEL.registerMessage(41, MapPing.class, (m, b) -> {
            b.writeDouble(m.gx());
            b.writeDouble(m.gz());
            b.writeVarInt(m.level());
        }, b -> new MapPing(b.readDouble(), b.readDouble(), b.readVarInt()), (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> mapPing(p, m));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(42, MapPinged.class, (m, b) -> {
            b.writeUtf(m.name());
            b.writeDouble(m.gx());
            b.writeDouble(m.gz());
            b.writeVarInt(m.level());
        }, b -> new MapPinged(b.readUtf(), b.readDouble(), b.readDouble(), b.readVarInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MapClient.pinged(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(8, Ground.class, (m, b) -> {
            b.writeVarInt(m.effects().size());
            m.effects().forEach((k, v) -> {
                b.writeResourceLocation(k);
                b.writeByte(v.kind());
                b.writeFloat(v.density());
                b.writeInt(v.rgb());
            });
        }, b -> {
            int n = Math.min(b.readVarInt(), 256);
            java.util.Map<ResourceLocation, GroundEffect> map = new java.util.HashMap<>();
            for (int i = 0; i < n; i++) map.put(b.readResourceLocation(), new GroundEffect(b.readByte(), b.readFloat(), b.readInt()));
            return new Ground(map);
        }, (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GroundMist.set(m.effects())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(7, Place.class, (m, b) -> {
            b.writeByte(m.kind());
            b.writeUtf(m.name(), 128);
        }, b -> new Place(b.readByte(), b.readUtf(128)), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Banner.show(m.kind(), m.name())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(11, PostRun.class, (m, b) -> {
            b.writeBoolean(m.open());
            b.writeVarInt(m.nights());
            b.writeVarLong(m.blocks());
            b.writeVarInt(m.tiles());
            b.writeVarInt(m.seconds());
            b.writeVarInt(m.rows().size());
            for (PostRunRow r : m.rows()) {
                b.writeUtf(r.name(), 64);
                b.writeVarInt(r.kills());
                b.writeVarInt(r.downs());
                b.writeVarInt(r.revives());
                b.writeVarInt(r.emeralds());
                b.writeBoolean(r.ready());
            }
            b.writeVarInt(m.sights().size());
            for (BlockPos p : m.sights()) b.writeBlockPos(p);
            b.writeBoolean(m.won());
            b.writeUtf(m.title(), 128);
            b.writeUtf(m.line(), 256);
        }, b -> {
            boolean open = b.readBoolean();
            int nights = b.readVarInt();
            long blocks = b.readVarLong();
            int tiles = b.readVarInt(), seconds = b.readVarInt();
            int n = Math.min(b.readVarInt(), 64);
            java.util.List<PostRunRow> rows = new java.util.ArrayList<>();
            for (int i = 0; i < n; i++) rows.add(new PostRunRow(b.readUtf(64), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readBoolean()));
            int k = Math.min(b.readVarInt(), 64);
            java.util.List<BlockPos> sights = new java.util.ArrayList<>();
            for (int i = 0; i < k; i++) sights.add(b.readBlockPos());
            boolean won = b.readBoolean();
            String title = b.readUtf(128), line = b.readUtf(256);
            return new PostRun(open, nights, blocks, tiles, seconds, rows, sights, won, title, line);
        }, (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PostRunClient.receive(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(12, PostRunReady.class, (m, b) -> b.writeBoolean(m.ready()), b -> new PostRunReady(b.readBoolean()), (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> dev.nightblock.PostRun.ready(p, m.ready()));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(43, GunStuck.class, (m, b) -> b.writeUtf(m.state(), 400), b -> new GunStuck(b.readUtf(400)), (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> TaczJam.stuck(p, m.state()));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(44, ArenaMusic.class, (m, b) -> {
            b.writeUtf(m.pool(), 64);
            b.writeFloat(m.pitch());
        }, b -> new ArenaMusic(b.readUtf(64), b.readFloat()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Soundtrack.guardian(m.pool(), m.pitch())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(13, MeleeSwing.class, (m, b) -> {
            b.writeByte(m.kind());
            b.writeFloat(m.charge());
        }, b -> new MeleeSwing(b.readByte(), b.readFloat()), (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> {
                if (m.kind() == 2) Melee.push(p);
                else if (m.kind() == 3) Melee.swing(p, false, 0F, true);
                else Melee.swing(p, m.kind() == 1, m.charge());
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(14, Stamina.class, (m, b) -> {
            b.writeFloat(m.now());
            b.writeVarInt(m.max());
        }, b -> new Stamina(b.readFloat(), b.readVarInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MeleeClient.stamina(m.now(), m.max())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(15, HitStop.class, (m, b) -> {
            b.writeVarInt(m.ticks());
            b.writeFloat(m.strength());
        }, b -> new HitStop(b.readVarInt(), b.readFloat()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MeleeClient.hitStop(m.ticks(), m.strength())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(16, MeleeCharge.class, (m, b) -> b.writeBoolean(m.on()), b -> new MeleeCharge(b.readBoolean()), (m, ctx) -> {
            ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> Melee.charge(p, m.on()));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(17, MeleeAnim.class, (m, b) -> {
            b.writeVarInt(m.entity());
            b.writeByte(m.move());
        }, b -> new MeleeAnim(b.readVarInt(), b.readByte()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> MeleeAnims.play(m.entity(), m.move())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(18, Bolt.class, (m, b) -> {
            b.writeFloat(m.ax()); b.writeFloat(m.ay()); b.writeFloat(m.az());
            b.writeFloat(m.bx()); b.writeFloat(m.by()); b.writeFloat(m.bz()); b.writeInt(m.straight());
        }, b -> new Bolt(b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Bolts.add(m.ax(), m.ay(), m.az(), m.bx(), m.by(), m.bz(), m.straight())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(26, Dart.class, (m, b) -> {
            b.writeVarInt(m.id());
            b.writeVarInt(m.target() + 1);
            b.writeVector3f(m.at());
            b.writeVector3f(m.going());
        }, b -> new Dart(b.readVarInt(), b.readVarInt() - 1, b.readVector3f(), b.readVector3f()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ShotFx.dart(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(27, Shards.class, (m, b) -> {
            b.writeVarInt(m.owner());
            b.writeCollection(m.at(), net.minecraft.network.FriendlyByteBuf::writeVector3f);
        }, b -> new Shards(b.readVarInt(), b.readList(net.minecraft.network.FriendlyByteBuf::readVector3f)), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ShotFx.shards(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(28, Recall.class, (m, b) -> {
            b.writeVarInt(m.owner());
            b.writeBoolean(m.home());
        }, b -> new Recall(b.readVarInt(), b.readBoolean()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ShotFx.recall(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(29, Star.class, (m, b) -> {
            b.writeVarInt(m.id());
            b.writeVarInt(m.owner());
            b.writeVector3f(m.at());
            b.writeVarInt(m.before() + 1);
            b.writeVarInt(m.ticks());
        }, b -> new Star(b.readVarInt(), b.readVarInt(), b.readVector3f(), b.readVarInt() - 1, b.readVarInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ShotFx.star(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(30, Wfx.class, (m, b) -> {
            b.writeVarInt(m.kind());
            b.writeVarInt(m.who() + 1);
            b.writeVarInt(m.a());
            b.writeVarInt(m.b());
            b.writeFloat(m.size());
            b.writeCollection(m.at(), net.minecraft.network.FriendlyByteBuf::writeVector3f);
        }, b -> new Wfx(b.readVarInt(), b.readVarInt() - 1, b.readVarInt(), b.readVarInt(), b.readFloat(), b.readList(net.minecraft.network.FriendlyByteBuf::readVector3f)), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> WonderFx.on(m)));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(19, Powerups.class, (m, b) -> {
            b.writeVarInt(m.doubleLeft());
            b.writeVarInt(m.instaLeft());
        }, b -> new Powerups(b.readVarInt(), b.readVarInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> PowerupHud.set(m.doubleLeft(), m.instaLeft())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(10, BoardDrop.class, (m, b) -> {}, b -> new BoardDrop(), (m, ctx) -> {
            net.minecraft.server.level.ServerPlayer p = ctx.get().getSender();
            if (p != null) ctx.get().enqueueWork(() -> Coffinwright.drop(p));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(9, Bite.class, (m, b) -> {
            b.writeBlockPos(m.centre());
            b.writeVarInt(m.radius());
            b.writeInt(m.bottom());
            b.writeInt(m.top());
        }, b -> new Bite(b.readBlockPos(), b.readVarInt(), b.readInt(), b.readInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DevourFx.bite(m.centre(), m.radius(), m.bottom(), m.top())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(20, Crumbs.class, (m, b) -> b.writeCollection(m.list(), (o, c) -> {
            o.writeBlockPos(c.at());
            o.writeVarInt(c.state());
            o.writeBoolean(c.flung());
        }), b -> new Crumbs(b.readList(o -> new Crumb(o.readBlockPos(), o.readVarInt(), o.readBoolean()))), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> DevourFx.crumbs(m.list())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(6, Sighting.class, (m, b) -> {
            b.writeByte(m.kind());
            b.writeFloat(m.azimuth());
            b.writeInt(m.seed());
            b.writeVarInt(m.ticks());
        }, b -> new Sighting(b.readByte(), b.readFloat(), b.readInt(), b.readVarInt()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Colossus.sight(m.kind(), m.azimuth(), m.seed(), m.ticks())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(5, Mood.class, (m, b) -> b.writeByte(m.phase()).writeShort(m.night()), b -> new Mood(b.readByte(), b.readShort()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> Gloom.setMood(m.phase(), m.night())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(3, Stars.class, (m, b) -> {
            b.writeVarInt(m.stars());
            b.writeVarInt(m.keys() + 1);
            b.writeCollection(m.perks(), FriendlyByteBuf::writeUtf);
            b.writeFloat(m.reload());
            b.writeFloat(m.shellReload());
        }, b -> new Stars(b.readVarInt(), b.readVarInt() - 1, b.readList(FriendlyByteBuf::readUtf), b.readFloat(), b.readFloat()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
                Quickhands.clientSpeed = m.reload() > 0 ? m.reload() : 1F;
                Quickhands.clientShellSpeed = m.shellReload() > 0 ? m.shellReload() : 1F;
                ClientFx.setStars(m.stars(), m.keys());
                PerkHud.set(m.perks());
            }));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(4, Fx.class, (m, b) -> {
            b.writeByte(m.kind());
            b.writeDouble(m.x());
            b.writeDouble(m.y());
            b.writeDouble(m.z());
        }, b -> new Fx(b.readByte(), b.readDouble(), b.readDouble(), b.readDouble()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFx.start(m.kind(), m.x(), m.y(), m.z())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(0, ReviveKey.class, (m, b) -> b.writeBoolean(m.held()), b -> new ReviveKey(b.readBoolean()), (m, ctx) -> {
            ServerPlayer sender = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (sender != null) Game.setReviveKey(sender, m.held());
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(1, ReviveNear.class, (m, b) -> b.writeBoolean(m.near()), b -> new ReviveNear(b.readBoolean()), (m, ctx) -> {
            ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHooks.setNear(m.near())));
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(2, ReachPlace.class, (m, b) -> {
            b.writeBlockPos(m.target());
            b.writeByte(m.dir().get3DDataValue());
        }, b -> new ReachPlace(b.readBlockPos(), Direction.from3DDataValue(b.readByte())), (m, ctx) -> {
            ServerPlayer sender = ctx.get().getSender();
            ctx.get().enqueueWork(() -> {
                if (sender != null) Building.reachAround(sender, m.target(), m.dir());
            });
            ctx.get().setPacketHandled(true);
        }, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    static void sendNotice(ServerPlayer p, Notices.Notice n) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), n);
    }

    static void sendArsenal(ServerPlayer p, Arsenal.View v) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), v);
    }

    static void sendTarot(ServerPlayer p, Tarot.View v) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), v);
    }

    static void sendMeal(ServerPlayer p, Meals.State m) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), m);
    }

    static void sendTalk(ServerPlayer p, Talk.View v) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), v);
    }

    static void sendVend(ServerPlayer p, Vend.View v) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), v);
    }

    static void sendMap(ServerPlayer p, WorldMap.Data m) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), m);
    }

    record MapPing(double gx, double gz, int level) {}

    record MapPinged(String name, double gx, double gz, int level) {}

    private static final java.util.Map<java.util.UUID, Long> LAST_PING = new java.util.HashMap<>();

    /** Passes a ping on to everyone, at most one a second from each player, and only spots that are numbers. */
    private static void mapPing(ServerPlayer p, MapPing m) {
        if (!Double.isFinite(m.gx()) || !Double.isFinite(m.gz()) || Math.abs(m.gx()) > 10_000 || Math.abs(m.gz()) > 10_000) return;
        long now = System.currentTimeMillis();
        Long last = LAST_PING.get(p.getUUID());
        if (last != null && now - last < 1000) return;
        LAST_PING.put(p.getUUID(), now);
        CHANNEL.send(PacketDistributor.ALL.noArg(), new MapPinged(p.getGameProfile().getName(), m.gx(), m.gz(), m.level()));
    }

    static void ping(double gx, double gz, int level) {
        CHANNEL.sendToServer(new MapPing(gx, gz, level));
    }

    static void sendMates(ServerPlayer p, WorldMap.Mates m) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), m);
    }

    static void sendGround(ServerPlayer p, java.util.Map<ResourceLocation, GroundEffect> effects) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Ground(effects));
    }

    static void sendBanner(ServerPlayer p, int kind, String name) {
        if (name.length() > 120) name = name.substring(0, 120);
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Place(kind, name));
    }

    static void sendSighting(ServerPlayer p, int kind, float azimuth, int seed, int ticks) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Sighting(kind, azimuth, seed, ticks));
    }

    static void sendStamina(ServerPlayer p, float now, int max) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Stamina(now, max));
    }

    static void sendMeleeAnim(ServerPlayer p, int move) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new MeleeAnim(p.getId(), (byte) move));
    }

    static void sendHitStop(ServerPlayer p, int ticks, float strength) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new HitStop(ticks, strength));
    }

    static void sendPostRun(ServerPlayer p, PostRun m) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), m);
    }

    static void sendDevour(ServerPlayer p, BlockPos centre, int radius, int bottom, int top) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Bite(centre, radius, bottom, top));
    }

    static void sendCrumbs(ServerPlayer p, java.util.List<Crumb> list) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Crumbs(list));
    }

    static void sendAutoReload(ServerPlayer p) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new AutoReloadOn(Profiles.get(p).autoReload));
    }

    static void sendMood(ServerPlayer p, int phase, int night) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Mood(phase, Math.min(night, Short.MAX_VALUE)));
    }

    static void sendStars(ServerPlayer p, int stars, int keys, List<String> perks, float reload, float shellReload) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Stars(stars, keys, perks, reload, shellReload));
    }

    static void sendFx(ServerPlayer p, int kind, net.minecraft.world.phys.Vec3 at) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new Fx(kind, at.x, at.y, at.z));
    }

    static void sendNear(ServerPlayer p, boolean near) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), new ReviveNear(near));
    }
}
