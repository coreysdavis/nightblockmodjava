package dev.nightblock;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.level.ExplosionEvent;
import net.minecraftforge.event.level.PistonEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

/**
 * Protected areas: boxes, given by two corners, where nobody can break or place blocks. They keep a building whole
 * (a shop, a keeper's house) against players, explosions, pistons, buckets, trampling and the monsters' clawing.
 * Doors, chests, buttons and the machines inside still work. An op in creative can still build there
 * (opsBuildInAreas), so an area can be changed without taking it away first.
 * <p>
 * Marking one: an op takes the Surveyor's Rod (/nb area rod), left-clicks a block for the first corner and
 * right-clicks one for the second, then names it with /nb area mark &lt;name&gt;. Or in one go:
 * /nb area box &lt;from&gt; &lt;to&gt; &lt;name&gt;. Holding the rod shows every area nearby as a gold outline and the
 * corners being marked in pale blue. Areas are saved with the world (in the overworld) and stay put across runs.
 */
public final class Areas extends SavedData {

    public static final class Area {
        public String name;
        /** Made by the game for this run only (a shop booth), not by an op; gone when a new run begins. */
        public boolean run;
        public int x0, y0, z0, x1, y1, z1;      // inclusive, x0 <= x1 and so on

        Area(String name, BlockPos a, BlockPos b) {
            this.name = name;
            x0 = Math.min(a.getX(), b.getX()); x1 = Math.max(a.getX(), b.getX());
            y0 = Math.min(a.getY(), b.getY()); y1 = Math.max(a.getY(), b.getY());
            z0 = Math.min(a.getZ(), b.getZ()); z1 = Math.max(a.getZ(), b.getZ());
        }

        public boolean contains(BlockPos p) {
            return p.getX() >= x0 && p.getX() <= x1 && p.getY() >= y0 && p.getY() <= y1 && p.getZ() >= z0 && p.getZ() <= z1;
        }

        String describe() {
            return name + (run ? " (this run)" : "") + ": " + x0 + " " + y0 + " " + z0 + " to " + x1 + " " + y1 + " " + z1
                    + " (" + (x1 - x0 + 1) + " x " + (y1 - y0 + 1) + " x " + (z1 - z0 + 1) + ")";
        }
    }

    public final List<Area> list = new ArrayList<>();

    // ------------------------------------------------------------------ saving

    static Areas get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(Areas::load, Areas::new, "nightblock_areas");
    }

    static Areas load(CompoundTag t) {
        Areas a = new Areas();
        for (Tag x : t.getList("areas", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            int[] b = c.getIntArray("box");
            if (b.length != 6) continue;
            Area area = new Area(c.getString("name"), new BlockPos(b[0], b[1], b[2]), new BlockPos(b[3], b[4], b[5]));
            area.run = c.getBoolean("run");
            a.list.add(area);
        }
        return a;
    }

    @Override
    public CompoundTag save(CompoundTag t) {
        ListTag l = new ListTag();
        for (Area a : list) {
            CompoundTag c = new CompoundTag();
            c.putString("name", a.name);
            c.putIntArray("box", new int[]{a.x0, a.y0, a.z0, a.x1, a.y1, a.z1});
            if (a.run) c.putBoolean("run", true);
            l.add(c);
        }
        t.put("areas", l);
        return t;
    }

    // ------------------------------------------------------------------ asking

    /** The whole of the guardians' realm, as an area (it is never saved or listed). */
    private static final Area REALM = new Area("the guardians' realm", new BlockPos(-30000000, -64, -30000000), new BlockPos(30000000, 320, 30000000));

    /** The area at a spot in the overworld, if any (null when areas are switched off). */
    @Nullable
    public static Area at(Level level, BlockPos pos) {
        // 0.141.0: the guardians' realm is all arena, and none of it can be broken or built on.
        if (level instanceof ServerLevel r && r.dimension() == Arena.REALM) return REALM;
        if (!(level instanceof ServerLevel sl) || !NbConfig.settings.protectedAreas || sl != sl.getServer().overworld()) return null;
        for (Area a : get(sl.getServer()).list) if (a.contains(pos)) return a;
        return null;
    }

    public static boolean isProtected(Level level, BlockPos pos) {
        return at(level, pos) != null;
    }

    /** Whether this entity (a player, a monster, nothing) is kept from changing the block at pos. */
    static boolean stops(Level level, BlockPos pos, @Nullable Entity who) {
        if (who instanceof Player p && p.isCreative() && p.hasPermissions(2) && NbConfig.settings.opsBuildInAreas) return false;
        return isProtected(level, pos);
    }

    /** An area the game makes for this run, such as a shop booth. Replaces one of the same name. */
    static void addRun(MinecraftServer server, String name, BlockPos a, BlockPos b) {
        Areas all = get(server);
        all.list.removeIf(x -> x.run && x.name.equalsIgnoreCase(name));
        Area area = new Area(name, a, b);
        area.run = true;
        all.list.add(area);
        all.setDirty();
    }

    /** One run area gone (0.45.0: the Coil ate its island). */
    static void removeRun(MinecraftServer server, String name) {
        Areas all = get(server);
        if (all.list.removeIf(x -> x.run && x.name.equalsIgnoreCase(name))) all.setDirty();
    }

    /** A new run begins somewhere else: the last run's booths need no guarding. Areas an op marked stay. */
    static void clearRun(MinecraftServer server) {
        Areas all = get(server);
        if (all.list.removeIf(x -> x.run)) all.setDirty();
    }

    // ------------------------------------------------------------------ the rod

    /** Corners being marked, per op: [first, second]. Not saved. */
    private static final Map<UUID, BlockPos[]> MARKS = new HashMap<>();

    public static final class Rod extends Item {
        public Rod(Properties p) {
            super(p);
        }

        @Override
        public InteractionResult useOn(UseOnContext c) {
            if (c.getLevel().isClientSide) return InteractionResult.SUCCESS;
            if (c.getPlayer() instanceof ServerPlayer p) mark(p, c.getClickedPos(), 1);
            return InteractionResult.CONSUME;
        }

        @Override
        public boolean canAttackBlock(net.minecraft.world.level.block.state.BlockState st, Level level, BlockPos pos, Player p) {
            return false;   // a left-click marks, it never breaks
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.literal("Left-click a block: first corner").withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal("Right-click a block: second corner").withStyle(ChatFormatting.GRAY));
            lines.add(Component.literal("Then /nb area mark <name>").withStyle(ChatFormatting.GRAY));
        }
    }

    private static void mark(ServerPlayer p, BlockPos pos, int which) {
        if (!p.hasPermissions(2)) {
            p.displayClientMessage(Component.literal("Only an op can mark protected areas.").withStyle(ChatFormatting.RED), true);
            return;
        }
        BlockPos[] m = MARKS.computeIfAbsent(p.getUUID(), k -> new BlockPos[2]);
        m[which] = pos.immutable();
        String msg = (which == 0 ? "First" : "Second") + " corner: " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
        if (m[0] != null && m[1] != null) {
            Area a = new Area("", m[0], m[1]);
            msg += "  -  " + (a.x1 - a.x0 + 1) + " x " + (a.y1 - a.y0 + 1) + " x " + (a.z1 - a.z0 + 1) + ". Now /nb area mark <name>";
        }
        p.displayClientMessage(Component.literal(msg).withStyle(ChatFormatting.AQUA), true);
    }

    static boolean holdsRod(Player p) {
        return p.getMainHandItem().is(ModContent.SURVEYORS_ROD.get()) || p.getOffhandItem().is(ModContent.SURVEYORS_ROD.get());
    }

    // ------------------------------------------------------------------ events

    static void init() {
        MinecraftForge.EVENT_BUS.register(Areas.class);
    }

    private static final Map<UUID, Long> TOLD = new HashMap<>();

    private static void tell(Entity who) {
        if (!(who instanceof ServerPlayer p)) return;
        long now = p.serverLevel().getGameTime();
        Long last = TOLD.get(p.getUUID());
        if (last != null && now - last < 30) return;
        TOLD.put(p.getUUID(), now);
        Area a = at(p.level(), p.blockPosition());
        p.displayClientMessage(Component.literal("This place is protected" + (a != null && !a.name.isEmpty() ? " (" + a.name + ")." : ".")).withStyle(ChatFormatting.GOLD), true);
    }

    /** Ahead of everything else: a protected block is not broken, so nothing else hears about it. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (e.getLevel() instanceof Level level && stops(level, e.getPos(), e.getPlayer())) {
            e.setCanceled(true);
            tell(e.getPlayer());
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlace(BlockEvent.EntityPlaceEvent e) {
        if (e.getLevel() instanceof Level level && stops(level, e.getPos(), e.getEntity())) {
            e.setCanceled(true);
            tell(e.getEntity());
        }
    }

    @SubscribeEvent
    public static void onTrample(BlockEvent.FarmlandTrampleEvent e) {
        if (e.getLevel() instanceof Level level && isProtected(level, e.getPos())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void onExplosion(ExplosionEvent.Detonate e) {
        if (e.getLevel().isClientSide) return;
        e.getAffectedBlocks().removeIf(p -> isProtected(e.getLevel(), p));
        e.getAffectedEntities().removeIf(x -> (x instanceof HangingEntity || x instanceof ArmorStand) && isProtected(e.getLevel(), x.blockPosition()));
    }

    @SubscribeEvent
    public static void onPiston(PistonEvent.Pre e) {
        if (!(e.getLevel() instanceof Level level)) return;
        Direction d = e.getDirection();
        // A piston pushes at most twelve blocks, and its head takes the first spot.
        for (int i = 0; i <= 13; i++) {
            if (isProtected(level, e.getPos().relative(d, i))) {
                e.setCanceled(true);
                return;
            }
        }
    }

    @SubscribeEvent
    public static void onBucket(FillBucketEvent e) {
        if (!(e.getTarget() instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        Level level = e.getLevel();
        if (stops(level, hit.getBlockPos(), e.getEntity()) || stops(level, hit.getBlockPos().relative(hit.getDirection()), e.getEntity())) {
            e.setCanceled(true);
            tell(e.getEntity());
        }
    }

    /** Item frames, paintings and armour stands are part of a building too. */
    @SubscribeEvent
    public static void onAttack(AttackEntityEvent e) {
        Entity t = e.getTarget();
        if ((t instanceof HangingEntity || t instanceof ArmorStand) && stops(t.level(), t.blockPosition(), e.getEntity())) {
            e.setCanceled(true);
            tell(e.getEntity());
        }
    }

    /**
     * 0.182.0: a shop's own place is for looking at. Its cake, anvil, cauldrons, campfires and barrels are part of the
     * building, so inside a shop's area only the island's chest and our own blocks answer a right-click. Whatever is in
     * the hand still works (eating, drinking, guns); it just does nothing to the block. Areas an op marks are not shops,
     * and their doors and buttons work as before.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onUse(PlayerInteractEvent.RightClickBlock e) {
        Level level = e.getLevel();
        if (e.getHand() == net.minecraft.world.InteractionHand.MAIN_HAND && Keepers.over(e.getEntity(), e.getPos())) {
            e.setCanceled(true);                                    // 0.184.0: over the counter, or a knock: the keeper's
            e.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
            return;
        }
        Area a = at(level, e.getPos());
        if (a == null || !a.run || !a.name.endsWith(" shop") || a == REALM) return;
        Player p = e.getEntity();
        if (p.isCreative() && p.hasPermissions(2) && NbConfig.settings.opsBuildInAreas) return;
        net.minecraft.world.level.block.state.BlockState st = level.getBlockState(e.getPos());
        if (st.getBlock() instanceof net.minecraft.world.level.block.ChestBlock) return;
        net.minecraft.resources.ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(st.getBlock());
        if (id != null && id.getNamespace().equals(Nightblock.MODID)) return;
        e.setUseBlock(net.minecraftforge.eventbus.api.Event.Result.DENY);
        e.setUseItem(net.minecraftforge.eventbus.api.Event.Result.DENY);
    }

    @SubscribeEvent
    public static void onLeftClick(PlayerInteractEvent.LeftClickBlock e) {
        if (!e.getItemStack().is(ModContent.SURVEYORS_ROD.get())) return;
        e.setCanceled(true);
        if (e.getEntity() instanceof ServerPlayer p && e.getAction() == PlayerInteractEvent.LeftClickBlock.Action.START) mark(p, e.getPos(), 0);
    }

    /** While an op holds the rod: the areas nearby in gold, the corners being marked in pale blue. */
    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p) || p.tickCount % 6 != 0 || !holdsRod(p)) return;
        ServerLevel level = p.serverLevel();
        if (level != level.getServer().overworld()) return;
        for (Area a : get(level.getServer()).list) {
            if (p.distanceToSqr((a.x0 + a.x1) / 2.0, (a.y0 + a.y1) / 2.0, (a.z0 + a.z1) / 2.0) > 64 * 64) continue;
            outline(p, a, GOLD);
        }
        BlockPos[] m = MARKS.get(p.getUUID());
        if (m != null && (m[0] != null || m[1] != null)) {
            BlockPos a = m[0] != null ? m[0] : m[1], b = m[1] != null ? m[1] : a;
            outline(p, new Area("", a, b), BLUE);
        }
    }

    private static final DustParticleOptions GOLD = new DustParticleOptions(new Vector3f(1.0F, 0.78F, 0.25F), 1.6F);
    private static final DustParticleOptions BLUE = new DustParticleOptions(new Vector3f(0.5F, 0.85F, 1.0F), 1.6F);

    private static void outline(ServerPlayer p, Area a, DustParticleOptions dust) {
        double x0 = a.x0, y0 = a.y0, z0 = a.z0, x1 = a.x1 + 1, y1 = a.y1 + 1, z1 = a.z1 + 1;
        double[][] c = {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}, {x0, y1, z0}, {x1, y1, z0}, {x1, y1, z1}, {x0, y1, z1}};
        int[][] edges = {{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
        for (int[] ed : edges) {
            double[] s = c[ed[0]], t = c[ed[1]];
            double len = Math.abs(t[0] - s[0]) + Math.abs(t[1] - s[1]) + Math.abs(t[2] - s[2]);
            int n = (int) Math.min(160, Math.max(2, len * 3));     // three specks a block, so the line reads
            for (int i = 0; i <= n; i++) {
                double f = i / (double) n;
                p.serverLevel().sendParticles(p, dust, true, s[0] + (t[0] - s[0]) * f, s[1] + (t[1] - s[1]) * f, s[2] + (t[2] - s[2]) * f, 1, 0, 0, 0, 0);
            }
        }
    }

    // ------------------------------------------------------------------ commands

    static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(literal("nb").then(literal("area").requires(s -> s.hasPermission(2))
                .then(literal("rod").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(ModContent.SURVEYORS_ROD.get()));
                    return say(c, "Left-click a block for the first corner, right-click one for the second, then /nb area mark <name>.");
                }))
                .then(literal("mark").then(argument("name", StringArgumentType.greedyString()).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    BlockPos[] m = MARKS.get(p.getUUID());
                    if (m == null || m[0] == null || m[1] == null) return say(c, "Mark both corners with the Surveyor's Rod first (/nb area rod).");
                    int r = add(c, StringArgumentType.getString(c, "name"), m[0], m[1]);
                    MARKS.remove(p.getUUID());
                    return r;
                })))
                .then(literal("box").then(argument("from", BlockPosArgument.blockPos()).then(argument("to", BlockPosArgument.blockPos())
                        .then(argument("name", StringArgumentType.greedyString()).executes(c ->
                                add(c, StringArgumentType.getString(c, "name"), BlockPosArgument.getBlockPos(c, "from"), BlockPosArgument.getBlockPos(c, "to")))))))
                .then(literal("list").executes(c -> {
                    List<Area> l = get(c.getSource().getServer()).list;
                    if (l.isEmpty()) return say(c, "No protected areas.");
                    for (Area a : l) say(c, a.describe());
                    return l.size();
                }))
                .then(literal("here").executes(c -> {
                    Area a = at(c.getSource().getLevel(), BlockPos.containing(c.getSource().getPosition()));
                    return say(c, a == null ? "Not in a protected area." : "In " + a.describe());
                }))
                .then(literal("remove").then(argument("name", StringArgumentType.greedyString())
                        .suggests((c, b) -> {
                            for (Area a : get(c.getSource().getServer()).list) b.suggest(a.name);
                            return b.buildFuture();
                        })
                        .executes(c -> {
                            Areas all = get(c.getSource().getServer());
                            String n = StringArgumentType.getString(c, "name");
                            boolean gone = all.list.removeIf(a -> a.name.equalsIgnoreCase(n));
                            all.setDirty();
                            return say(c, gone ? "Removed " + n + "." : "No area called " + n + ".");
                        })))
                .then(literal("clear").executes(c -> {
                    Areas all = get(c.getSource().getServer());
                    int n = all.list.size();
                    all.list.clear();
                    all.setDirty();
                    return say(c, "Removed " + n + (n == 1 ? " area." : " areas."));
                }))));
    }

    private static int add(CommandContext<CommandSourceStack> c, String name, BlockPos a, BlockPos b) {
        Areas all = get(c.getSource().getServer());
        boolean replaced = all.list.removeIf(x -> x.name.equalsIgnoreCase(name));
        Area area = new Area(name.trim(), a, b);
        all.list.add(area);
        all.setDirty();
        return say(c, (replaced ? "Replaced " : "Protected ") + area.describe());
    }

    private static int say(CommandContext<CommandSourceStack> c, String msg) {
        c.getSource().sendSuccess(() -> Component.literal(msg), false);
        return 1;
    }
}
