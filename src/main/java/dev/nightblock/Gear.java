package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.fml.util.ObfuscationReflectionHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Since 0.189.0 gear is a real item (Tool), carried like any other and worn in one of two slots of the inventory screen
 * (GearSlots): the active slot holds a tool used with X, the passive slot gear that works by itself. What follows is the
 * older story of the active slot.
 *
 * Gear (0.140.0): one worn tool for getting about, in a slot of its own and used with a key of its own (X). It is bought
 * at a Gear Stand; another one takes its place, by day only. None of them hurts anything or grows stronger.
 *
 * Held like any other item since 0.141.0: X takes it in hand, a click uses it, the wheel or a number key puts it away. In
 * hand means that the chosen slot is SLOT, one past the hotbar. The game takes the main hand for empty then, so a gun is
 * put away by TaCZ itself, nothing can be dropped or used by mistake, and no real item ever moves.
 *
 * The moving itself is done by the player's own game (GearClient), as all walking is; the server decides what was hit,
 * keeps the time, and sees to it that nobody is hurt by the landing.
 */
final class Gear {
    private Gear() {}

    enum Kind {
        ZIPLINE("zipline", "Zipline Launcher", "Strings a line both ways from where you stand. Anyone can ride it."),
        GRAPPLE("grapple", "Grapple", "Pulls you to whatever it bites. It can save you from a fall."),
        PADS("pads", "Foam Gun", "Sprays foam that sets: aim low for a floor, higher for a wall. Soft blocks you carry feed it."),
        FLARE("flare", "Flare Gun", "Sticks a flare in the ground or a monster. Tonight's next monsters come to it."),
        BOOTS("boots", "Heavy Boots", "No blow, slam, blast or crowd moves you. You stay where you stand.", true),
        FRAME("frame", "Pack Frame", "More room for supplies and blocks, not for guns or ammo: its slots show beside your inventory. It fills when your pockets are full.", true),
        BELL("bell", "Mourner's Bell", "It tolls when something comes up behind you, from the side it comes from.", true),
        PURSE("purse", "Miser's Purse", "Swallows every emerald you pick up, and pays for everything from it: shops, Sentries, traps. Your pockets stay clear.", true);

        final String id, title, about;
        /** For the passive slot: it works by itself (Worn). Else for the active slot, used with X. */
        final boolean passive;

        Kind(String id, String title, String about) {
            this(id, title, about, false);
        }

        Kind(String id, String title, String about, boolean passive) {
            this.passive = passive;
            this.id = id;
            this.title = title;
            this.about = about;
        }

        static Kind of(String id) {
            for (Kind k : values()) if (k.id.equals(id)) return k;
            return null;
        }
    }

    /** The chosen slot while the tool is in hand. */
    static final int SLOT = net.minecraft.world.entity.player.Inventory.getSelectionSize();

    static boolean drawn(Player p) {
        return p.getInventory().selected == SLOT;
    }

    static final String STAND = "nightblock:gear_stand";
    /** How high over the ground a line runs at its posts, and how far under it a rider's feet hang. */
    static final double CABLE = 2.85, HANG = 2.05;

    /** A line between two posts: the blocks the posts stand in, whose it is, and what is left of each post. */
    static final class Line {
        final int id;
        final BlockPos a, b;
        final UUID owner;
        int hpA, hpB;

        Line(int id, BlockPos a, BlockPos b, UUID owner, int hpA, int hpB) {
            this.id = id;
            this.a = a;
            this.b = b;
            this.owner = owner;
            this.hpA = hpA;
            this.hpB = hpB;
        }
    }

    static Vec3 top(BlockPos post) {
        return new Vec3(post.getX() + 0.5, post.getY() + CABLE, post.getZ() + 0.5);
    }

    // ------------------------------------------------------------------ what is kept while the game runs

    private static final class Clock {
        String kind = "";
        long readyAt, chargeAt;
        int total = 1, charges;
        boolean changed = true;
        /** What was last told of the passive slot. */
        Kind passive;
        int pUsed, pTotal;
    }

    /** Somebody on a line or a rope. */
    private record Trip(int line, long until) {}

    private static final Map<UUID, Clock> CLOCKS = new HashMap<>();
    private static final Map<UUID, Trip> TRIPS = new HashMap<>();
    /** The slot to go back to. */
    private static final Map<UUID, Integer> HAD = new HashMap<>();
    /** Just let go: no harm from the fall until they have landed, or this time is up. */
    private static final Map<UUID, Long> SOFT = new HashMap<>();
    /** What each player has been told, and what there is to tell. */
    private static final Map<UUID, Integer> TOLD = new HashMap<>();
    private static Map<UUID, String> worn = new HashMap<>();
    private static int version = 1;

    static void reset() {
        CLOCKS.clear();
        HAD.clear();
        TRIPS.clear();
        SOFT.clear();
        TOLD.clear();
        worn = new HashMap<>();
    }

    static void forget(ServerPlayer p) {
        if (drawn(p)) away(p);                       // saved with it in hand: the client starts at the first slot
        TOLD.remove(p.getUUID());
        TRIPS.remove(p.getUUID());
        SOFT.remove(p.getUUID());
        Clock c = CLOCKS.get(p.getUUID());
        if (c != null) c.changed = true;
    }

    private static Clock clock(ServerPlayer p, Kind k) {
        Clock c = CLOCKS.computeIfAbsent(p.getUUID(), x -> new Clock());
        if (!c.kind.equals(k == null ? "" : k.id)) {
            c.kind = k == null ? "" : k.id;
            c.readyAt = 0;
            c.charges = most(k);
            c.chargeAt = 0;
            c.changed = true;
        }
        return c;
    }

    /** How many of it can be used in a row; 0: one at a time, with a wait after each. */
    private static int most(Kind k) {
        return k == Kind.PADS ? NbConfig.settings.padCharges : k == Kind.FLARE ? NbConfig.settings.flareCharges : 0;
    }

    private static int recharge(Kind k) {
        return k == Kind.FLARE ? NbConfig.settings.flareRecharge : NbConfig.settings.padRecharge;
    }

    private static void spend(Clock c, Kind k, long now) {
        if (c.charges >= most(k)) c.chargeAt = now + recharge(k);
        c.charges--;
        c.changed = true;
    }

    private static void wait(Clock c, long now, int ticks) {
        c.readyAt = now + ticks;
        c.total = Math.max(1, ticks);
        c.changed = true;
    }

    // ------------------------------------------------------------------ the stand

    /** Which tool of the stand is looked at: one on each of its four shelves. */
    private static Kind shelf(BlockPos stand, Vec3 at) {
        double y = at.y - stand.getY();
        return y > 1.41 ? Kind.ZIPLINE : y > 0.97 ? Kind.GRAPPLE : y > 0.53 ? Kind.FLARE : Kind.PADS;
    }

    static int cost(Kind k) {
        NbConfig.Settings s = NbConfig.settings;
return switch (k) {
            case ZIPLINE -> s.ziplineCost;
            case GRAPPLE -> s.grappleCost;
            case PADS -> s.padsCost;
            case FLARE -> s.flareCost;
            case BOOTS -> s.bootsCost;
            case FRAME -> s.frameCost;
            case BELL -> s.bellCost;
            case PURSE -> s.purseCost;
        };
    }

    /** The whole stock on a carousel, from the shelf that was looked at on; what is only worn comes after the tools. */
    static void stand(ServerPlayer player, BlockPos stand, Vec3 at) {
        if (!GameState.get(player.server).players.containsKey(player.getUUID())) {
            Machines.refuse(player, "Join the run first.");
            return;
        }
        List<Kind> order = new ArrayList<>(List.of(Kind.values()));
        java.util.Collections.rotate(order, -order.indexOf(shelf(stand, at)));
        Vend.open(player, Vend.SHOP, "Gear Stand", "Tools for the X slot, and gear that works by itself for the other.", (stock, p) -> {
            GameState gs = GameState.get(p.server);
            GameState.RunPlayer rp = gs.players.get(p.getUUID());
            for (Kind k : order) {
                boolean mine = rp != null && k.id.equals(k.passive ? rp.passive : rp.gear);
                stock.add(new Vend.Row(new net.minecraft.world.item.ItemStack(ModContent.GEAR.get(k.ordinal()).get()), "", k.title, k.about, k.passive ? "Passive slot: works by itself" : "Active slot: use it with X",
                        cost(k), 0, mine ? "You wear it" : rp == null ? "Join the run first" : ""), pl -> buy(pl, k), null);
            }
        });
    }

    private static boolean buy(ServerPlayer p, Kind k) {
        GameState gs = GameState.get(p.server);
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (rp == null || rp.downed || k.id.equals(k.passive ? rp.passive : rp.gear) || !Game.pay(p, cost(k))) {
            Gui.click(p, false);
            return false;
        }
        // Straight into its slot when that is empty; else into the pockets, to swap in the inventory whenever they like.
        net.minecraft.world.item.ItemStack st = new net.minecraft.world.item.ItemStack(ModContent.GEAR.get(k.ordinal()).get());
        net.minecraft.world.inventory.Slot slot = GearSlots.slot(p, k.passive ? GearSlots.PASSIVE : GearSlots.ACTIVE);
        boolean on = slot != null && !slot.hasItem() && slot.mayPlace(st);
        if (on) slot.set(st);
        else net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(p, st);
        gs.setDirty();
        ServerLevel level = p.serverLevel();
        Sfx.at(level, p.getX(), p.getY() + 1, p.getZ(), "gear_buckle", 1F, 1F);
        level.sendParticles(ParticleTypes.WAX_ON, p.getX(), p.getY() + 1, p.getZ(), 12, 0.4, 0.5, 0.4, 0.3);
        p.displayClientMessage((!on ? Component.literal(k.title + ": in your pockets. Put it in its slot in your inventory")
                : k.passive ? Component.literal(k.title + ": you have it on, and it works by itself") : Component.literal(k.title + ": press ")
                .append(Component.keybind("key.nightblock.gear")).append(" to hold it, click to use it")).withStyle(ChatFormatting.AQUA), true);
        return true;
    }

    static Component hint(GameState gs, ServerPlayer p, BlockPos stand, Vec3 at) {
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        return Component.literal("Gear Stand: press F");
    }

    // ------------------------------------------------------------------ the key

    private static boolean able(ServerPlayer p, GameState gs, GameState.RunPlayer rp) {
        return rp != null && !rp.downed && !gs.over && !p.isSpectator() && p.isAlive() && !p.isPassenger() && p.level().dimension() == Level.OVERWORLD;
    }

    /** X: the tool comes to hand. A client that thought so in vain is told its slot again. */
    static void draw(ServerPlayer p) {
        GameState gs = GameState.get(p.server);
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (!able(p, gs, rp) || Kind.of(rp.gear) == null) {
            if (drawn(p)) away(p);
            else p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(p.getInventory().selected));
            return;
        }
        if (drawn(p) || Kind.of(rp.gear).passive) return;
        p.stopUsingItem();
        HAD.put(p.getUUID(), p.getInventory().selected);
        p.getInventory().selected = SLOT;
        Sfx.at(p.serverLevel(), p.getX(), p.getY() + 1, p.getZ(), "gear_buckle", 0.5F, 1.25F);
    }

    /** Gear comes out of its slot (GearSlots): the tool in hand is put away; the frame and the purse give back what is in them. */
    static void off(ServerPlayer p, GameState gs, GameState.RunPlayer rp, Kind was) {
        if (!was.passive && drawn(p)) away(p);
        if (was == Kind.FRAME) Worn.spill(p, gs, rp);
        if (was == Kind.PURSE) Purse.empty(p, rp);
    }

    /** Back to what was in hand before, because the tool is gone or they are. */
    private static void away(ServerPlayer p) {
        Integer had = HAD.get(p.getUUID());
        p.getInventory().selected = had == null || had < 0 || had >= SLOT ? 0 : had;
        p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetCarriedItemPacket(p.getInventory().selected));
    }

    /** The key that swaps the hands would put the off hand's item into the backpack, over what is there. */
    static void onSwap(net.minecraftforge.event.entity.living.LivingSwapItemsEvent.Hands e) {
        if (e.getEntity() instanceof Player p && drawn(p)) e.setCanceled(true);
    }

    static void use(ServerPlayer p) {
        if (!drawn(p)) return;
        GameState gs = GameState.get(p.server);
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (!able(p, gs, rp)) return;
        Kind k = Kind.of(rp.gear);
        if (k == null || k.passive) return;
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        Clock c = clock(p, k);
        boolean soft = k == Kind.PADS && softShots(p) > 0;                    // 0.181.1: the Foam Gun fed with soft blocks
        if (soft ? now < c.readyAt : most(k) > 0 ? c.charges <= 0 : now < c.readyAt) {
            Sfx.to(p, "gear_empty", 0.7F, 1F);
            return;
        }
        switch (k) {
            case ZIPLINE -> string(level, gs, p, c, now);
            case GRAPPLE -> hook(level, p, c, now);
            case PADS -> foam(level, gs, p, c, now, soft);
            case FLARE -> {
                spend(c, k, now);
                Flares.shoot(level, p);
                Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "gear_flare_fire", 1.2F, 0.96F + level.random.nextFloat() * 0.08F);
                Vec3 at = p.getEyePosition().add(p.getViewVector(1F).scale(1.2));
                level.sendParticles(ParticleTypes.SMOKE, at.x, at.y - 0.3, at.z, 6, 0.05, 0.05, 0.05, 0.02);
                Net.gear(p, new Net.GearHook(p.getId(), at.toVector3f(), at.toVector3f(), -1F));
            }
            default -> {}
        }
    }

    private static HitResult aim(ServerPlayer p, double range) {
        Vec3 eye = p.getEyePosition();
        return p.level().clip(new ClipContext(eye, eye.add(p.getViewVector(1F).scale(range)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
    }

    private static void refuse(ServerPlayer p, String why) {
        p.displayClientMessage(Component.literal(why).withStyle(ChatFormatting.RED), true);
        Sfx.to(p, "gear_empty", 0.7F, 1F);
    }

    // ------------------------------------------------------------------ the grapple

    private static void hook(ServerLevel level, ServerPlayer p, Clock c, long now) {
        NbConfig.Settings s = NbConfig.settings;
        HitResult hit = aim(p, s.grappleRange);
        Vec3 at = hit.getLocation();
        Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "gear_hook_fire", 1F, 0.95F + level.random.nextFloat() * 0.1F);
        if (!(hit instanceof BlockHitResult b) || hit.getType() == HitResult.Type.MISS) {
            wait(c, now, 20);
            Net.gear(p, new Net.GearHook(p.getId(), at.toVector3f(), at.toVector3f(), 0F));
            return;
        }
        // Where the feet go: beside a wall, under a ceiling, on a floor.
        Direction side = b.getDirection();
        Vec3 to = side == Direction.UP ? at : side == Direction.DOWN ? at.add(0, -1.95, 0)
                : at.add(side.getStepX() * 0.35, -0.9, side.getStepZ() * 0.35);
        wait(c, now, s.grappleCooldown);
        TRIPS.put(p.getUUID(), new Trip(-1, now + 20 + (long) (at.distanceTo(p.position()) / Math.max(0.2, s.grappleSpeed) * 2)));
        Net.gear(p, new Net.GearHook(p.getId(), at.toVector3f(), to.toVector3f(), (float) s.grappleSpeed));
        Sfx.at(level, at.x, at.y, at.z, "gear_hook_bite", 1F, 0.95F + level.random.nextFloat() * 0.1F);
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(b.getBlockPos())), at.x, at.y, at.z, 14, 0.1, 0.1, 0.1, 0.12);
    }

    // ------------------------------------------------------------------ the zipline

    private static boolean room(ServerLevel level, GameState gs, BlockPos at) {
        for (BlockPos q : new BlockPos[]{at, at.above()}) {
            BlockState st = level.getBlockState(q);
            if (!st.canBeReplaced() || !st.getFluidState().isEmpty() || Areas.isProtected(level, q)) return false;
        }
        BlockPos under = at.below();
        return !under.equals(gs.origin) && level.getBlockState(under).isFaceSturdy(level, under, Direction.UP) && !(level.getBlockState(under).getBlock() instanceof Pad);
    }

    private static void string(ServerLevel level, GameState gs, ServerPlayer p, Clock c, long now) {
        NbConfig.Settings s = NbConfig.settings;
        if (!p.onGround()) {
            refuse(p, "Stand on the ground to string a line.");
            return;
        }
        // The post goes a step ahead, so as not to stand in the player's face.
        BlockPos from = p.blockPosition().relative(p.getDirection());
        if (!room(level, gs, from)) from = p.blockPosition();
        if (!room(level, gs, from)) {
            // On the source block, on a slab, in the grass beside a wall: the nearest spot next to them.
            BlockPos best = null;
            for (BlockPos q : BlockPos.betweenClosed(from.offset(-1, -1, -1), from.offset(1, 1, 1)))
                if (room(level, gs, q) && (best == null || q.distSqr(from) < best.distSqr(from))) best = q.immutable();
            if (best == null) {
                refuse(p, "No room for a post here.");
                return;
            }
            from = best;
        }
        if (!(aim(p, s.zipRange) instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) {
            refuse(p, "Too far: a line reaches " + s.zipRange + " blocks.");
            return;
        }
        // Aimed at the side of an island, the post goes on top of it.
        BlockPos to = null;
        BlockPos.MutableBlockPos q = hit.getBlockPos().mutable();
        for (int i = 0; i <= 6 && to == null; i++, q.move(0, 1, 0)) if (room(level, gs, q.above())) to = q.above().immutable();
        if (to == null) {
            refuse(p, "No room for a post there.");
            return;
        }
        Vec3 a = top(from), b = top(to);
        double flat = Math.hypot(b.x - a.x, b.z - a.z), len = a.distanceTo(b);
        if (flat < 5) {
            refuse(p, "Too close for a line.");
            return;
        }
        if (Math.abs(b.y - a.y) > flat) {
            refuse(p, "Too steep for a line.");
            return;
        }
        for (double d = 0.8; d < len - 0.8; d += 0.4) {
            Vec3 at = a.lerp(b, d / len).add(0, -HANG, 0);
            if (level.noCollision(new AABB(at.x - 0.3, at.y, at.z - 0.3, at.x + 0.3, at.y + 1.8, at.z + 0.3))) continue;
            level.sendParticles(p, ParticleTypes.ANGRY_VILLAGER, true, at.x, at.y + 1, at.z, 3, 0.2, 0.3, 0.2, 0);
            refuse(p, "Something is in the way of the line.");
            return;
        }
        List<Line> own = new ArrayList<>();
        int id = 1;
        for (Line l : gs.lines) {
            if (l.owner.equals(p.getUUID())) own.add(l);
            id = Math.max(id, l.id + 1);
        }
        while (own.size() >= Math.max(1, s.ziplines)) take(level, gs, own.remove(0), false);
        post(level, from, facing(from, to));
        post(level, to, facing(to, from));
        gs.lines.add(new Line(id, from, to, p.getUUID(), s.zipPostHealth, s.zipPostHealth));
        gs.setDirty();
        version++;
        wait(c, now, s.zipCooldown);
        Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "gear_zip_fire", 1.2F, 1F);
        Sfx.at(level, b.x, b.y, b.z, "gear_hook_bite", 1.2F, 0.8F);
        Net.gear(p, new Net.GearHook(p.getId(), b.toVector3f(), b.toVector3f(), 0F));
    }

    private static Direction facing(BlockPos from, BlockPos to) {
        return Machines.facingTowards(from, to);
    }

    private static void post(ServerLevel level, BlockPos at, Direction face) {
        BlockState st = ModContent.ZIP_POST.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, face);
        level.setBlock(at, st, 3);
        level.setBlock(at.above(), st.setValue(Post.HALF, DoubleBlockHalf.UPPER), 3);
        level.sendParticles(ParticleTypes.CLOUD, at.getX() + 0.5, at.getY() + 0.3, at.getZ() + 0.5, 8, 0.3, 0.2, 0.3, 0.02);
    }

    private static boolean stands(Level level, BlockPos at) {
        return level.getBlockState(at).getBlock() instanceof Post && level.getBlockState(at.above()).getBlock() instanceof Post;
    }

    /** The line goes, and what is left of its posts; whoever hangs on it falls. */
    private static void take(ServerLevel level, GameState gs, Line l, boolean broken) {
        gs.lines.remove(l);
        gs.setDirty();
        version++;
        for (BlockPos at : new BlockPos[]{l.a, l.b}) {
            for (BlockPos q : new BlockPos[]{at.above(), at}) if (level.getBlockState(q).getBlock() instanceof Post) level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
            Vec3 t = top(at);
            level.sendParticles(ParticleTypes.CRIT, t.x, t.y - 1, t.z, 10, 0.2, 0.8, 0.2, 0.2);
            if (broken) Sfx.at(level, t.x, t.y, t.z, "gear_zip_snap", 1.4F, 1F);
        }
        TRIPS.entrySet().removeIf(e -> {
            if (e.getValue().line != l.id) return false;
            ServerPlayer p = level.getServer().getPlayerList().getPlayer(e.getKey());
            if (p != null) Net.gear(p, Net.GearRide.off(p.getId()));
            return true;
        });
    }

    /** Someone takes hold of the line at this post. */
    static void ride(ServerPlayer p, BlockPos post) {
        GameState gs = GameState.get(p.server);
        if (!able(p, gs, gs.players.get(p.getUUID()))) return;
        for (Line l : gs.lines) {
            boolean atA = l.a.equals(post);
            if (!atA && !l.b.equals(post)) continue;
            Vec3 a = top(l.a), b = top(l.b);
            double speed = Math.max(0.1, NbConfig.settings.zipSpeed);
            TRIPS.put(p.getUUID(), new Trip(l.id, p.level().getGameTime() + 80 + (long) (a.distanceTo(b) / speed)));
            Net.gear(p, new Net.GearRide(p.getId(), (atA ? a : b).toVector3f(), (atA ? b : a).toVector3f(), (float) speed));
            Sfx.at(p.serverLevel(), p.getX(), p.getY() + 2, p.getZ(), "gear_zip_grab", 1F, 1F);
            return;
        }
    }

    /** 0.190.0: on a rope or a line now (RopeHook: webs do not hold them). */
    static boolean onRope(ServerPlayer p) {
        Trip t = TRIPS.get(p.getUUID());
        return t != null && p.level().getGameTime() <= t.until;
    }

    /** The player's game says they have let go (or arrived). */
    static void letGo(ServerPlayer p) {
        if (TRIPS.remove(p.getUUID()) == null) return;
        SOFT.put(p.getUUID(), p.level().getGameTime() + 60);
        Net.gear(p, Net.GearRide.off(p.getId()));
    }

    // ------------------------------------------------------------------ the platform launcher (until 0.181.1; the Foam Gun replaced it)

    private static void pad(ServerLevel level, GameState gs, ServerPlayer p, Clock c, long now) {
        NbConfig.Settings s = NbConfig.settings;
        HitResult hit = aim(p, s.padRange);
        BlockPos mid;
        if (hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK) mid = b.getBlockPos().relative(b.getDirection());
        else {
            // Nothing there: it opens in the air a little way off, further when falling fast, so it is there in time.
            double off = Math.min(s.padRange, 5 + 4 * Math.max(0, -(p.getY() - p.yo)));
            mid = BlockPos.containing(p.getEyePosition().add(p.getViewVector(1F).scale(off)));
        }
        BlockState board = ModContent.GEAR_PAD.get().defaultBlockState();
        List<BlockPos> laid = new ArrayList<>();
        int half = Math.max(0, Math.min(6, (s.padSize - 1) / 2));
        for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) {
            BlockPos q = mid.offset(x, 0, z);
            if (!level.getBlockState(q).isAir() || Areas.isProtected(level, q) || q.below().equals(gs.origin)) continue;
            level.setBlock(q, board, 3);
            laid.add(q);
        }
        if (laid.isEmpty()) {
            refuse(p, "No room for a platform there.");
            return;
        }
        spend(c, Kind.PADS, now);
        Vec3 at = Vec3.atCenterOf(mid);
        Sfx.at(level, p.getX(), p.getEyeY(), p.getZ(), "gear_pad_fire", 1F, 0.95F + level.random.nextFloat() * 0.1F);
        Sfx.at(level, at.x, at.y, at.z, "gear_pad_open", 1.2F, 0.95F + level.random.nextFloat() * 0.1F);
        for (BlockPos q : laid) level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, q.getX() + 0.5, q.getY() + 1.05, q.getZ() + 0.5, 3, 0.3, 0.02, 0.3, 0.01);
        Net.gear(p, new Net.GearHook(p.getId(), at.toVector3f(), at.toVector3f(), -1F));
    }

    // ------------------------------------------------------------------ the foam gun (0.181.1)

    /** What feeds the Foam Gun: a block a shovel digs (dirt, gravel, sand, clay, snow...), carried as an item. */
    static boolean soft(net.minecraft.world.item.ItemStack st) {
        return st.getItem() instanceof net.minecraft.world.item.BlockItem b && b.getBlock() != ModContent.FOAM.get()
                && b.getBlock().defaultBlockState().is(net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL);
    }

    /** How many shots the soft blocks this player carries make. Both sides (the HUD counts them too). */
    static int softShots(Player p) {
        int n = 0;
        for (net.minecraft.world.item.ItemStack st : p.getInventory().items) if (soft(st)) n += st.getCount();
        for (net.minecraft.world.item.ItemStack st : p.getInventory().offhand) if (soft(st)) n += st.getCount();
        return n / Math.max(1, NbConfig.settings.foamSoftPerShot);
    }

    private static void takeSoft(ServerPlayer p, int n) {
        var inv = p.getInventory();
        for (var list : List.of(inv.items, inv.offhand)) for (net.minecraft.world.item.ItemStack st : list) {
            if (n <= 0) return;
            if (!soft(st)) continue;
            int t = Math.min(n, st.getCount());
            st.shrink(t);
            n -= t;
        }
    }

    private record Wet(ServerLevel level, BlockPos pos, long at) {}

    private static final List<Wet> WET = new ArrayList<>();

    /**
     * A shot of foam: a floor if aimed low, a wall if aimed higher. The spray flies out as droplets, then each block of it
     * starts to swell a moment after the last, from where it landed outwards (Foam grows each one to a whole block).
     */
    private static void foam(ServerLevel level, GameState gs, ServerPlayer p, Clock c, long now, boolean soft) {
        NbConfig.Settings s = NbConfig.settings;
        Vec3 eye = p.getEyePosition(), look = p.getViewVector(1F);
        boolean floor = p.getXRot() > s.foamWallPitch;
        List<BlockPos> laid = new ArrayList<>();
        Vec3 at;
        if (floor) {
            HitResult hit = aim(p, s.padRange);
            int y;
            if (hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK) {
                at = hit.getLocation();
                // on top of ground: level with it, so the floor reaches out over the drop beside it; on a side: in front of it
                y = b.getDirection() == Direction.UP ? b.getBlockPos().getY() : b.getBlockPos().relative(b.getDirection()).getY();
                if (b.getDirection() != Direction.UP) at = Vec3.atCenterOf(b.getBlockPos().relative(b.getDirection()));
            } else {
                // nothing: where the spray comes down to the level of your feet (or as far as it reaches)
                double drop = eye.y - p.getY(), d = look.y < -0.05 ? Math.min(s.padRange, drop / -look.y) : 5;
                at = eye.add(look.scale(d));
                y = Mth.floor(p.getY()) - 1;
            }
            y = Math.min(y, Mth.floor(p.getY()) - 1);                         // a floor to stand on: never up round your legs
            int half = Math.max(0, Math.min(6, (s.foamFloorSize - 1) / 2)), cx = Mth.floor(at.x), cz = Mth.floor(at.z);
            for (int x = -half; x <= half; x++) for (int z = -half; z <= half; z++) laid.add(new BlockPos(cx + x, y, cz + z));
            at = new Vec3(cx + 0.5, y + 0.5, cz + 0.5);
        } else {
            HitResult hit = aim(p, s.foamWallRange);
            BlockPos base;
            if (hit instanceof BlockHitResult b && hit.getType() == HitResult.Type.BLOCK) base = b.getBlockPos().relative(b.getDirection());
            else base = BlockPos.containing(eye.add(look.scale(s.foamWallRange)));
            // stand it on the ground under the spot if there is ground within a few blocks, else hang it there
            BlockPos foot = base;
            for (int i = 0; i < 4 && level.getBlockState(foot.below()).isAir(); i++) foot = foot.below();
            if (level.getBlockState(foot.below()).isAir()) foot = base.below();
            Direction facing = Direction.fromYRot(p.getYRot()), across = facing.getClockWise();
            int half = Math.max(0, Math.min(6, (s.foamWallWidth - 1) / 2)), h = Math.max(1, Math.min(8, s.foamWallHeight));
            for (int r = 0; r < h; r++) for (int w = -half; w <= half; w++) laid.add(foot.relative(across, w).above(r));
            at = Vec3.atCenterOf(foot.above(h / 2));
        }
        Vec3 mid = at;
        laid.removeIf(q -> !level.getBlockState(q).isAir() || Areas.isProtected(level, q) || q.below().equals(gs.origin) || q.equals(gs.origin)
                || !level.getEntitiesOfClass(Player.class, new AABB(q)).isEmpty());    // nobody is set in foam
        if (laid.isEmpty()) {
            refuse(p, "No room for foam there.");
            return;
        }
        if (soft) {
            takeSoft(p, s.foamSoftPerShot);
            wait(c, now, Math.max(1, s.foamSoftCooldown));
        } else spend(c, Kind.PADS, now);
        // the spray: droplets along the way out, then each block swells a little after the one nearer the middle
        double dist = Math.max(1, eye.distanceTo(mid));
        int fly = (int) Math.min(14, 3 + dist / 2.5);
        BlockState drip = ModContent.FOAM.get().defaultBlockState();
        Vec3 from = eye.add(look.scale(1.0)).add(0, -0.25, 0);
        for (int i = 0; i <= 16; i++) {
            Vec3 q = from.lerp(mid, i / 16.0);
            level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, drip), q.x, q.y, q.z, 2, 0.08, 0.08, 0.08, 0);
        }
        level.playSound(null, p.getX(), p.getEyeY(), p.getZ(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.8F, 1.6F);
        level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.HONEY_BLOCK_PLACE, SoundSource.BLOCKS, 1.0F, 0.6F);
        laid.sort(java.util.Comparator.comparingDouble(q -> Vec3.atCenterOf(q).distanceToSqr(mid)));
        for (BlockPos q : laid) WET.add(new Wet(level, q.immutable(), now + fly + (long) (Math.sqrt(Vec3.atCenterOf(q).distanceToSqr(mid)) * 3)));
        Net.gear(p, new Net.GearHook(p.getId(), mid.toVector3f(), mid.toVector3f(), -1F));
    }

    /** Foam due to land: it starts swelling where the spot is still empty. */
    private static void wet(long now) {
        if (WET.isEmpty()) return;
        WET.removeIf(w -> {
            if (w.at > now) return false;
            if (w.level.isLoaded(w.pos) && w.level.getBlockState(w.pos).isAir() && w.level.getEntitiesOfClass(Player.class, new AABB(w.pos)).isEmpty()) w.level.setBlock(w.pos, ModContent.FOAM.get().defaultBlockState(), 3);
            return true;
        });
    }

    // ------------------------------------------------------------------ every tick

    private static java.lang.reflect.Field floating;
    private static boolean floatingFailed;

    /** A server that does not allow flying throws out whoever hangs in the air for four seconds: not on a rope. */
    private static void notFlying(ServerPlayer p) {
        p.fallDistance = 0;
        if (floatingFailed) return;
        try {
            if (floating == null) floating = ObfuscationReflectionHelper.findField(net.minecraft.server.network.ServerGamePacketListenerImpl.class, "f_9737_");
            floating.setInt(p.connection, 0);
        } catch (Exception e) {
            floatingFailed = true;
            Nightblock.LOG.warn("Nightblock: cannot tell the server that a rider is not flying: {}", e.toString());
        }
    }

    static void tick(ServerLevel level, GameState gs) {
        long now = level.getGameTime();
        wet(now);
        List<ServerPlayer> all = level.getServer().getPlayerList().getPlayers();
        for (ServerPlayer p : all) {
            UUID id = p.getUUID();
            GameState.RunPlayer rp = gs.players.get(id);
            Trip t = TRIPS.get(id);
            if (t != null) {
                notFlying(p);
                if (now > t.until || !able(p, gs, rp)) letGo(p);
            }
            Long soft = SOFT.get(id);
            if (soft != null) {
                p.fallDistance = 0;
                if (now > soft || p.onGround()) SOFT.remove(id);
            }
            Kind k = rp == null ? null : Kind.of(rp.gear);
            if (drawn(p) && (k == null || k.passive || !able(p, gs, rp))) away(p);
            Clock c = clock(p, k);
            int most = most(k);
            if (c.charges < most && now >= c.chargeAt) {
                c.charges++;
                c.chargeAt = now + recharge(k);
                c.changed = true;
            }
            // The passive slot: which, and its one number - how full the frame is, of how many; the purse; the bell's reach.
            Kind pk = rp == null ? null : Kind.of(rp.passive);
            int pUsed = pk == Kind.FRAME ? Worn.used(rp) : 0;
            int pTotal = pk == Kind.FRAME ? Worn.size() : pk == Kind.PURSE ? rp.purse : pk == Kind.BELL ? NbConfig.settings.bellRange : 0;
            if (pk != c.passive || pUsed != c.pUsed || pTotal != c.pTotal) {
                c.passive = pk;
                c.pUsed = pUsed;
                c.pTotal = pTotal;
                c.changed = true;
            }
            if (c.changed) {
                c.changed = false;
                boolean pads = most > 0;
                long left = pads ? c.charges < most ? c.chargeAt - now : 0 : c.readyAt - now;
                Net.gearTo(p, new Net.GearState((byte) (k == null ? 0 : k.ordinal() + 1), (byte) (pads ? c.charges : -1), (byte) most,
                        (int) Math.max(0, left), pads ? recharge(k) : c.total, (byte) (pk == null ? 0 : pk.ordinal() + 1), pUsed, pTotal));
            }
        }
        if (now % 10 == 0) gnaw(level, gs, now);
        if (now % 5 == 0) tellAll(gs, all);
    }

    /** Monsters by a post pull at it; one that was dug out, blown up or eaten takes its line with it. By day posts mend. */
    private static void gnaw(ServerLevel level, GameState gs, long now) {
        int full = NbConfig.settings.zipPostHealth;
        for (Line l : new ArrayList<>(gs.lines)) {
            boolean gone = false;
            for (boolean first : new boolean[]{true, false}) {
                BlockPos at = first ? l.a : l.b;
                if (!level.hasChunkAt(at)) continue;
                if (!stands(level, at)) {
                    gone = true;
                    break;
                }
                int hp = first ? l.hpA : l.hpB;
                if (!gs.roundActive) hp = full;
                else {
                    int n = level.getEntitiesOfClass(Mob.class, new AABB(at).expandTowards(0, 1, 0).inflate(1.1),
                            m -> m.isAlive() && m.getPersistentData().getBoolean(Game.WAVE) && !WonderTricks.turned(m)).size();
                    if (n > 0) {
                        hp -= n;
                        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.IRON_BLOCK.defaultBlockState()), at.getX() + 0.5, at.getY() + 0.9, at.getZ() + 0.5, 6, 0.15, 0.5, 0.15, 0.05);
                        level.playSound(null, at, SoundEvents.ZOMBIE_ATTACK_IRON_DOOR, SoundSource.HOSTILE, 0.5F, 1.3F);
                    }
                }
                if (first) l.hpA = hp;
                else l.hpB = hp;
                if (hp <= 0) gone = true;
            }
            if (gone) take(level, gs, l, true);
        }
    }

    /**
     * The active tool's kind + 1 (0 for none), 64 more with it in hand, 32 more under a Death Mask; and the passive slot's
     * kind + 1 times 256.
     */
    private static int worn(String k) {
        boolean hand = k.contains("+"), mask = k.startsWith("!");
        String[] two = k.replace("+", "").replace("!", "").split("/", -1);
        Kind kind = Kind.of(two[0]), passive = two.length > 1 ? Kind.of(two[1]) : null;
        return (kind == null ? 0 : kind.ordinal() + 1 + (hand ? 64 : 0)) + (mask ? 32 : 0) + (passive == null ? 0 : (passive.ordinal() + 1) << 8);
    }

    /** Everyone knows every line, and who wears what. */
    private static void tellAll(GameState gs, List<ServerPlayer> all) {
        Map<UUID, String> now = new HashMap<>();
        for (ServerPlayer p : all) {
            GameState.RunPlayer rp = gs.players.get(p.getUUID());
            boolean mask = Wares.masked(p);
            if (rp != null && (!rp.gear.isEmpty() || !rp.passive.isEmpty()) || mask)
                now.put(p.getUUID(), (mask ? "!" : "") + (drawn(p) ? "+" : "") + (rp == null ? "" : rp.gear + "/" + (rp.downed ? "" : rp.passive)));
        }
        if (!now.equals(worn)) {
            worn = now;
            version++;
        }
        Net.GearAll m = null;
        for (ServerPlayer p : all) {
            Integer told = TOLD.put(p.getUUID(), version);
            if (told != null && told == version) continue;
            if (m == null) {
                List<Net.GearWorn> w = new ArrayList<>();
                now.forEach((id, k) -> w.add(new Net.GearWorn(id, worn(k))));
                List<Net.GearLine> ls = new ArrayList<>();
                for (Line l : gs.lines) ls.add(new Net.GearLine(top(l.a).toVector3f(), top(l.b).toVector3f()));
                m = new Net.GearAll(w, ls);
            }
            Net.gearTo(p, m);
        }
    }

    /** For the debug command: the lines, and what is left of their posts. */
    static String describe(GameState gs) {
        StringBuilder b = new StringBuilder("lines " + gs.lines.size());
        for (Line l : gs.lines) b.append("; ").append(l.a.toShortString()).append(" (").append(l.hpA).append(") - ").append(l.b.toShortString()).append(" (").append(l.hpB).append(")");
        return b + "; on the way " + TRIPS.size();
    }

    /** A new run: the old lines stay behind with the old islands. */
    static void clear(ServerLevel level, GameState gs) {
        for (Line l : new ArrayList<>(gs.lines)) take(level, gs, l, false);
    }

    // ------------------------------------------------------------------ the item

    /** The gear as carried (0.189.0): into its slot by clicking, shift-clicking or right-clicking it in hand. */
    static final class Tool extends net.minecraft.world.item.Item {
        final Kind kind;

        Tool(Kind kind) {
            super(new net.minecraft.world.item.Item.Properties().stacksTo(1));
            this.kind = kind;
        }

        @Override
        public Component getName(net.minecraft.world.item.ItemStack st) {
            return Component.literal(kind.title);
        }

        @Override
        public void appendHoverText(net.minecraft.world.item.ItemStack st, Level level, List<Component> lines, net.minecraft.world.item.TooltipFlag flag) {
            lines.add(Component.literal(kind.about).withStyle(ChatFormatting.GRAY));
            lines.add((kind.passive ? Component.literal("Passive slot: works by itself") : Component.literal("Active slot: use it with ").append(Component.keybind("key.nightblock.gear")))
                    .withStyle(ChatFormatting.AQUA));
        }

        @Override
        public net.minecraft.world.InteractionResultHolder<net.minecraft.world.item.ItemStack> use(Level level, Player p, InteractionHand hand) {
            if (p instanceof ServerPlayer sp && !GearSlots.equip(sp, hand)) return net.minecraft.world.InteractionResultHolder.fail(p.getItemInHand(hand));
            return net.minecraft.world.InteractionResultHolder.sidedSuccess(p.getItemInHand(hand), level.isClientSide);
        }
    }

    // ------------------------------------------------------------------ blocks

    /** One end of a line, two blocks tall. Use it to ride; dig it out to take the line down. Nothing bumps into it. */
    public static class Post extends HorizontalDirectionalBlock {
        static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
        private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 16, 11);

        Post(Properties props) {
            super(props);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HALF, DoubleBlockHalf.LOWER));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, HALF);
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPE;
        }

        @Override
        @SuppressWarnings("deprecation")
        public InteractionResult use(BlockState st, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (player instanceof ServerPlayer sp) ride(sp, st.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    /**
     * The Foam Gun's foam (0.181.1): lands as a blob and swells, a stage every few ticks, into a whole soft block. No
     * timer after that: it stays until clawed or dug out (it drops nothing, so it is never ammunition for itself).
     */
    public static class Foam extends Block {
        static final net.minecraft.world.level.block.state.properties.IntegerProperty GROW = net.minecraft.world.level.block.state.properties.IntegerProperty.create("grow", 0, 3);
        private static final VoxelShape[] SHAPES = {Block.box(5, 0, 5, 11, 6, 11), Block.box(3, 0, 3, 13, 10, 13), Block.box(1, 0, 1, 15, 14, 15), Block.box(0, 0, 0, 16, 16, 16)};

        Foam(Properties props) {
            super(props);
            registerDefaultState(defaultBlockState().setValue(GROW, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(GROW);
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPES[st.getValue(GROW)];
        }

        @Override
        public void onPlace(BlockState st, Level level, BlockPos pos, BlockState old, boolean moving) {
            if (!level.isClientSide && st.getValue(GROW) < 3) level.scheduleTick(pos, this, 5);   // whole in 15 ticks: seen to swell
        }

        @Override
        public void tick(BlockState st, ServerLevel level, BlockPos pos, RandomSource rng) {
            int g = st.getValue(GROW);
            if (g >= 3) return;
            level.setBlock(pos, st.setValue(GROW, g + 1), 3);
            if (g == 2 && rng.nextInt(4) == 0) level.playSound(null, pos, SoundEvents.MOSS_PLACE, SoundSource.BLOCKS, 0.5F, 0.7F + rng.nextFloat() * 0.3F);
        }
    }

    /** A launched platform's board: a coffin board (up through it, shift and jump down) that breaks no bones and soon cracks. */
    public static class Pad extends Coffinwright.Board {
        static final BooleanProperty CRACKED = BooleanProperty.create("cracked");
        static final int LAST = 50;
        private static final VoxelShape SHAPE = Block.box(0, 12, 0, 16, 16, 16);

        /** About three of a platform's boards are heard, whatever its size. */
        private static boolean heard(RandomSource rng) {
            int n = Math.max(1, NbConfig.settings.padSize);
            return rng.nextInt(Math.max(1, n * n / 3)) == 0;
        }

        Pad(Properties props) {
            super(props);
            registerDefaultState(defaultBlockState().setValue(CRACKED, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            super.createBlockStateDefinition(b);
            b.add(CRACKED);
        }

        @Override
        @SuppressWarnings("deprecation")
        public VoxelShape getShape(BlockState st, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return SHAPE;
        }

        @Override
        public void fallOn(Level level, BlockState st, BlockPos pos, Entity e, float dist) {
            e.causeFallDamage(dist, 0F, level.damageSources().fall());
        }

        @Override
        public void onPlace(BlockState st, Level level, BlockPos pos, BlockState old, boolean moving) {
            if (!level.isClientSide) level.scheduleTick(pos, this, st.getValue(CRACKED) ? LAST : Math.max(10, NbConfig.settings.padLife - LAST));
        }

        @Override
        public void tick(BlockState st, ServerLevel level, BlockPos pos, RandomSource rng) {
            if (!st.getValue(CRACKED)) {
                level.setBlock(pos, st.setValue(CRACKED, true), 3);
                if (heard(rng)) Sfx.at(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, "gear_pad_crack", 0.8F, 0.9F + rng.nextFloat() * 0.2F);
                return;
            }
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, st), pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 12, 0.3, 0.05, 0.3, 0.05);
            if (heard(rng)) Sfx.at(level, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, "gear_pad_break", 0.9F, 0.9F + rng.nextFloat() * 0.2F);
            level.removeBlock(pos, false);
        }
    }
}
