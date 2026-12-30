package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.RegistryObject;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Eclipse tools (0.162.0): the Eclipse Nexus makes them from a plain pickaxe, axe, shovel or sword, for emeralds and with
 * no moon trial. They never wear out, keep the enchantments of the tool they were made from, and each has a trick on
 * right-click, chosen for how tools are used in Nightblock (the one block and the source blocks are dug one at a time,
 * so the pickaxe digs no more than one block at once):
 * <ul>
 * <li><b>Eclipse Pickaxe</b>: digs fast; a source block (or the one block) it breaks drops twice now and then.
 *     Right-click: the ore nearby glows through the rock for a while.</li>
 * <li><b>Eclipse Axe</b>: wood, boards and props go in one swing. Right-click: it is thrown, spins out through the
 *     monsters in a line and comes back.</li>
 * <li><b>Eclipse Shovel</b>: earth, sand and gravel go in one swing. Right-click: a short wall of moon rock comes up out
 *     of the ground in front of you, and crumbles a few seconds later.</li>
 * <li><b>Eclipse Sword</b>: right-click sends a pale crescent ahead, cutting every monster in front of you.</li>
 * </ul>
 */
public final class EclipseTools {
    private EclipseTools() {}

    /** As good as netherite at what it digs, and it never wears out (0 uses: nothing to wear). */
    static final Tier TIER = new ForgeTier(4, 0, 12.0F, 3.0F, 15, BlockTags.NEEDS_DIAMOND_TOOL, () -> Ingredient.EMPTY);

    private static Item.Properties props() {
        return new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant();
    }

    public static final RegistryObject<Item> PICKAXE = ModContent.ITEMS.register("eclipse_pickaxe", () -> new Pick(props()));
    public static final RegistryObject<Item> AXE = ModContent.ITEMS.register("eclipse_axe", () -> new Hatchet(props()));
    public static final RegistryObject<Item> SHOVEL = ModContent.ITEMS.register("eclipse_shovel", () -> new Spade(props()));
    public static final RegistryObject<Item> SWORD = ModContent.ITEMS.register("eclipse_sword", () -> new Blade(props()));

    public static final RegistryObject<EntityType<Thrown>> THROWN = ModMobs.ENTITIES.register("eclipse_axe_thrown",
            () -> EntityType.Builder.<Thrown>of(Thrown::new, MobCategory.MISC).sized(0.9F, 0.9F).clientTrackingRange(8).updateInterval(1)
                    .build("nightblock:eclipse_axe_thrown"));

    static void init() {
        MinecraftForge.EVENT_BUS.register(EclipseTools.class);
    }

    /**
     * One of Nightblock's own machines (the Arsenal Bench, the Mystery Box, the shrines, the vending machines...): Eclipse
     * tools are no quicker at them than a bare hand, so no machine goes by accident. Props, boards, coffinwood and the
     * moon's rock and the ruins' charred wood are not machines.
     */
    static boolean machine(BlockState state) {
        Block b = state.getBlock();
        if (portable(b)) return false;
        net.minecraft.resources.ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getKey(b);
        if (id == null || !id.getNamespace().equals(Nightblock.MODID)) return false;
        if (b instanceof Props.PropBlock || b instanceof Props.Part || b == ModContent.COFFIN_BOARD.get()) return false;
        for (RegistryObject<Block> board : ModContent.BOARDS) if (board.get() == b) return false;
        String path = id.getPath();
        return !path.startsWith("coffinwood") && !path.startsWith("moon_") && !path.startsWith("snuffed_") && !path.startsWith("charred_") && !path.equals("gravecrete");
    }

    /**
     * The stations a player carries about and sets down where they like: the Arsenal Bench, the Relic Shrine, the Perk
     * Shrine and the Mystery Box. They come up at the speed of a good pickaxe or axe, an Eclipse one included, but never in
     * one swing, so one is not picked up by accident.
     */
    static boolean portable(Block b) {
        return b == ModContent.ARSENAL_BENCH.get() || b == ModContent.RELIC_SHRINE.get() || b == ModContent.PERK_SHRINE.get()
                || b == ModContent.MYSTERY_CRATE.get();
    }

    /** What the Eclipse Axe takes in one swing: props, boards and wood. */
    static boolean cleaves(BlockState state) {
        Block b = state.getBlock();
        if (machine(state) || portable(b)) return false;
        if (b instanceof Props.PropBlock || b instanceof Props.Part || b == ModContent.COFFIN_BOARD.get()) return true;
        for (RegistryObject<Block> board : ModContent.BOARDS) if (board.get() == b) return true;
        return state.is(BlockTags.MINEABLE_WITH_AXE);
    }

    static boolean is(ItemStack st) {
        Item i = st.getItem();
        return i instanceof Pick || i instanceof Hatchet || i instanceof Spade || i instanceof Blade;
    }

    /** Ash and the dull gold of an eclipse's ring: no bright colours, to suit old iron. */
    private static final DustParticleOptions PALE = new DustParticleOptions(new Vector3f(0.78F, 0.70F, 0.52F), 1.3F);
    private static final DustParticleOptions MOON = new DustParticleOptions(new Vector3f(0.92F, 0.80F, 0.50F), 2.4F);
    private static final DustParticleOptions DEEP = new DustParticleOptions(new Vector3f(0.30F, 0.27F, 0.25F), 1.6F);

    // ================================================================== at the Eclipse Nexus

    /** What the plain tool in hand would become, or null if it is not one. */
    @Nullable
    static Item forTool(ItemStack held) {
        Item i = held.getItem();
        if (is(held)) return null;
        if (i instanceof PickaxeItem) return PICKAXE.get();
        if (i instanceof AxeItem) return AXE.get();
        if (i instanceof ShovelItem) return SHOVEL.get();
        if (i instanceof SwordItem) return SWORD.get();
        return null;
    }

    /** The material of a plain tool ("wood", "iron"...), or "" if it is of none the game knows by name. */
    static String material(ItemStack held) {
        if (!(held.getItem() instanceof net.minecraft.world.item.TieredItem t)) return "";
        net.minecraft.world.item.Tier tier = t.getTier();
        if (tier == net.minecraft.world.item.Tiers.WOOD) return "wood";
        if (tier == net.minecraft.world.item.Tiers.STONE) return "stone";
        if (tier == net.minecraft.world.item.Tiers.IRON) return "iron";
        if (tier == net.minecraft.world.item.Tiers.GOLD) return "gold";
        if (tier == net.minecraft.world.item.Tiers.DIAMOND) return "diamond";
        if (tier == net.minecraft.world.item.Tiers.NETHERITE) return "netherite";
        return "";
    }

    /** The better the tool brought, the less the Nexus asks. */
    static int cost(ItemStack held) {
        NbConfig.Settings s = NbConfig.settings;
        Integer by = s.eclipseToolCostByMaterial == null ? null : s.eclipseToolCostByMaterial.get(material(held));
        return Math.max(0, by != null ? by : s.eclipseToolCost);
    }

    /** F on the Eclipse Nexus: true if what is in hand is a tool, and so dealt with here. */
    static boolean engine(ServerPlayer p, BlockPos at) {
        ItemStack held = p.getMainHandItem();
        if (is(held)) {
            Machines.refuse(p, "Your " + held.getHoverName().getString() + " is already an Eclipse tool.");
            return true;
        }
        Item to = forTool(held);
        if (to == null) return false;
        int cost = cost(held);
        if (!Game.pay(p, cost)) {
            Machines.refuse(p, "The Eclipse Nexus costs " + cost + " emeralds for your " + held.getHoverName().getString()
                    + " (better tools cost less). You have " + Game.emeralds(p) + ".");
            return true;
        }
        ItemStack out = new ItemStack(to);
        EnchantmentHelper.setEnchantments(EnchantmentHelper.getEnchantments(held), out);
        ToolAmp.carry(held, out);
        String was = held.getHoverName().getString();
        p.setItemInHand(InteractionHand.MAIN_HAND, out);
        ServerLevel level = p.serverLevel();
        level.playSound(null, at, SoundEvents.BEACON_POWER_SELECT, SoundSource.BLOCKS, 1.0F, 0.6F);
        level.playSound(null, at, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.BLOCKS, 1.0F, 0.8F);
        level.sendParticles(PALE, at.getX() + 0.5, at.getY() + 1.4, at.getZ() + 0.5, 30, 0.4, 0.5, 0.4, 0.02);
        String name = out.getHoverName().getString();
        Notices.to(p, Notices.card(out.copy(), ChatFormatting.GOLD, name + "!", Component.literal(trick(to)),
                Component.literal("The Eclipse Nexus hums... your " + was + " is now an " + name + ". It will never wear out. " + trick(to))));
        return true;
    }

    /** What the Eclipse Nexus says when you look at it with a tool in hand, or null if it is not a tool. */
    @Nullable
    static String hint(ItemStack held) {
        if (is(held)) return "Your " + held.getHoverName().getString() + " is already an Eclipse tool";
        Item to = forTool(held);
        if (to == null) return null;
        return "Eclipse Nexus: your " + held.getHoverName().getString() + " becomes an " + new ItemStack(to).getHoverName().getString()
                + " for " + cost(held) + " emeralds (better tools cost less), press F. " + trick(to);
    }

    static String trick(Item i) {
        if (i instanceof Pick) return "Digs fast, and source blocks drop twice now and then. Right-click: nearby ore shows through the rock.";
        if (i instanceof Hatchet) return "Wood, boards and props in one swing. Right-click: throw it through the monsters, and it comes back.";
        if (i instanceof Spade) return "Earth, sand and gravel in one swing. Right-click: a wall of moon rock comes up in front of you.";
        return "Right-click: a pale crescent cuts every monster in front of you.";
    }

    private static void tip(List<Component> lines, Item i) {
        lines.add(Component.literal(trick(i)).withStyle(ChatFormatting.GOLD));
        lines.add(Component.literal("Never wears out.").withStyle(ChatFormatting.DARK_GRAY));
    }

    // ================================================================== the pickaxe

    public static final class Pick extends PickaxeItem {
        Pick(Properties p) {
            super(TIER, 1, -2.8F, p);
        }

        @Override
        public float getDestroySpeed(ItemStack st, BlockState state) {
            return machine(state) ? 1.0F : super.getDestroySpeed(st, state);
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            tip(lines, this);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (level instanceof ServerLevel sl && p instanceof ServerPlayer sp) pulse(sl, sp);
            p.getCooldowns().addCooldown(this, 20 * 15);
            return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
        }
    }

    /** The glows the pickaxe has put on ore, and when each goes. */
    private static final Map<UUID, Long> glows = new HashMap<>();
    private static final Map<UUID, ServerLevel> glowLevels = new HashMap<>();

    static void pulse(ServerLevel level, ServerPlayer p) {
        int r = 14;
        BlockPos c = p.blockPosition();
        List<BlockPos> found = new ArrayList<>();
        for (BlockPos q : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
            if (q.distSqr(c) > r * r) continue;
            if (level.getBlockState(q).is(Tags.Blocks.ORES)) found.add(q.immutable());
        }
        found.sort((a, b) -> Double.compare(a.distSqr(c), b.distSqr(c)));
        int n = Math.min(found.size(), 40);
        for (int k = 0; k < n; k++) {
            BlockPos q = found.get(k);
            Display.BlockDisplay d = EntityType.BLOCK_DISPLAY.create(level);
            if (d == null) continue;
            CompoundTag t = new CompoundTag();
            t.put("block_state", NbtUtils.writeBlockState(level.getBlockState(q)));
            t.putInt("glow_color_override", 0xE0B060);
            CompoundTag light = new CompoundTag();
            light.putInt("sky", 15);
            light.putInt("block", 15);
            t.put("brightness", light);
            d.load(t);
            d.moveTo(q.getX(), q.getY(), q.getZ(), 0, 0);
            d.setGlowingTag(true);
            d.addTag("nb_eclipse_glow");
            glows.put(d.getUUID(), level.getGameTime() + 20 * 10);
            glowLevels.put(d.getUUID(), level);
            if (!level.addFreshEntity(d)) {
                glows.remove(d.getUUID());
                glowLevels.remove(d.getUUID());
            }
        }
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2F, 0.5F);
        level.sendParticles(PALE, p.getX(), p.getY() + 1, p.getZ(), 40, 2.5, 1.0, 2.5, 0.05);
        p.displayClientMessage(Component.literal(n == 0 ? "No ore close by." : n + (n == 1 ? " ore" : " ores") + " close by, glowing through the rock.")
                .withStyle(ChatFormatting.GOLD), true);
    }

    /** A source block (or the one block) broken with the Eclipse Pickaxe: now and then it drops twice. */
    @SubscribeEvent
    public static void onBreak(BlockEvent.BreakEvent e) {
        ToolAmp.webs(e);
        if (!(e.getPlayer() instanceof ServerPlayer p) || !(e.getLevel() instanceof ServerLevel level)) return;
        BlockPos pos = e.getPos();
        Long until = walls.remove(key(level, pos));
        if (until != null) {                                                    // a wall of the shovel's: it leaves nothing
            e.setCanceled(true);
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            level.sendParticles(PALE, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0);
            return;
        }
        ItemStack tool = p.getMainHandItem();
        if (!(tool.getItem() instanceof Pick) || p.isCreative() || level.dimension() != Level.OVERWORLD) return;
        BlockState st = e.getState();
        if (st.hasBlockEntity()) return;
        GameState gs = GameState.get(level);
        if (!pos.equals(gs.origin) && !Structures.isSource(gs, pos)) return;
        if (level.random.nextDouble() >= NbConfig.settings.eclipsePickDoubleChance) return;
        for (ItemStack drop : Block.getDrops(st, level, pos, null, p, tool)) Block.popResource(level, pos, drop);
        level.sendParticles(PALE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 12, 0.3, 0.3, 0.3, 0.02);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.BLOCKS, 1.0F, 1.4F);
    }

    // ================================================================== the axe

    public static final class Hatchet extends AxeItem {
        Hatchet(Properties p) {
            super(TIER, 5.0F, -3.0F, p);
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            tip(lines, this);
        }

        @Override
        public float getDestroySpeed(ItemStack st, BlockState state) {
            if (machine(state)) return 1.0F;
            return cleaves(state) ? 400F : super.getDestroySpeed(st, state);
        }

        /** No stripping of logs: right-click is always the throw. */
        @Override
        public InteractionResult useOn(UseOnContext c) {
            return InteractionResult.PASS;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (level instanceof ServerLevel sl) {
                Thrown t = THROWN.get().create(sl);
                if (t != null) {
                    Vec3 look = p.getLookAngle();
                    t.owner = p.getUUID();
                    t.dir = look;
                    t.moveTo(p.getX() + look.x * 1.8, p.getEyeY() - 0.5 + look.y * 1.8, p.getZ() + look.z * 1.8, p.getYRot(), 0);
                    sl.addFreshEntity(t);
                    sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 1.0F, 0.7F);
                }
            }
            p.swing(hand);
            p.getCooldowns().addCooldown(this, 30);
            return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
        }
    }

    /** The axe in flight: out along the look for a way, through whatever is there, and back to its thrower. */
    public static final class Thrown extends Entity {
        UUID owner;
        Vec3 dir = Vec3.ZERO;
        int age;
        boolean back;
        final Set<Integer> hit = new HashSet<>();

        public Thrown(EntityType<? extends Thrown> type, Level level) {
            super(type, level);
            noPhysics = true;
        }

        @Override
        protected void defineSynchedData() {}

        @Override
        public void tick() {
            super.tick();
            if (level().isClientSide) {
                if (tickCount % 2 == 0) level().addParticle(PALE, getX(), getY() + 0.45, getZ(), 0, 0, 0);
                return;
            }
            ServerLevel sl = (ServerLevel) level();
            Player p = owner == null ? null : sl.getPlayerByUUID(owner);
            if (p == null || age++ > 80) {
                discard();
                return;
            }
            Vec3 at = position();
            if (!back && age > 9) {
                back = true;
                hit.clear();
            }
            Vec3 step;
            if (!back) step = dir.scale(1.5);
            else {
                Vec3 to = p.position().add(0, 1.0, 0).subtract(at);
                if (to.length() < 1.4) {
                    sl.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 0.6F);
                    discard();
                    return;
                }
                step = to.normalize().scale(Math.min(1.8, to.length()));
            }
            setPos(at.add(step));
            setYRot((float) (Mth.atan2(step.z, step.x) * Mth.RAD_TO_DEG) - 90);
            if (tickCount % 4 == 0) sl.playSound(null, getX(), getY(), getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.5F, 1.6F);
            float damage = (float) NbConfig.settings.eclipseAxeDamage;
            for (LivingEntity m : sl.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.9).expandTowards(step.scale(-1)),
                    m -> m instanceof Enemy && m.isAlive())) {
                if (!hit.add(m.getId())) continue;
                m.hurt(sl.damageSources().thrown(this, p), damage);
                sl.sendParticles(DEEP, m.getX(), m.getY() + m.getBbHeight() * 0.6, m.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
            }
        }

        @Override
        protected void readAdditionalSaveData(CompoundTag t) {
            discard();                                                         // never kept over a restart
        }

        @Override
        protected void addAdditionalSaveData(CompoundTag t) {}

        @Override
        public boolean isPickable() {
            return false;
        }

        @Override
        public boolean shouldBeSaved() {
            return false;
        }
    }

    // ================================================================== the shovel

    public static final class Spade extends ShovelItem {
        Spade(Properties p) {
            super(TIER, 1.5F, -3.0F, p);
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            tip(lines, this);
        }

        @Override
        public float getDestroySpeed(ItemStack st, BlockState state) {
            if (machine(state)) return 1.0F;
            return state.is(BlockTags.MINEABLE_WITH_SHOVEL) ? 400F : super.getDestroySpeed(st, state);
        }

        /** No paths: right-click is always the wall. */
        @Override
        public InteractionResult useOn(UseOnContext c) {
            return InteractionResult.PASS;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (level instanceof ServerLevel sl && p instanceof ServerPlayer sp && !wall(sl, sp)) return InteractionResultHolder.fail(st);
            p.swing(hand);
            p.getCooldowns().addCooldown(this, 20 * 12);
            return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
        }
    }

    /** The moon rock the shovel has raised, and when each block crumbles. */
    private static final Map<String, Long> walls = new HashMap<>();

    private static String key(Level level, BlockPos pos) {
        return level.dimension().location() + "|" + pos.asLong();
    }

    /** Three wide and two high, two steps in front, standing on the ground. False if there is no room for any of it. */
    static boolean wall(ServerLevel level, ServerPlayer p) {
        if (level.dimension() != Level.OVERWORLD) {
            p.displayClientMessage(Component.literal("The moon rock will not come up here.").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        Vec3 look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4) flat = Vec3.directionFromRotation(0, p.getYRot());
        flat = flat.normalize();
        Vec3 side = new Vec3(-flat.z, 0, flat.x);
        Vec3 mid = p.position().add(flat.scale(2.2));
        long until = level.getGameTime() + 20L * Math.max(2, NbConfig.settings.eclipseWallSeconds);
        BlockState rock = Moon.ROCK.get().defaultBlockState();
        int placed = 0;
        for (int w = -1; w <= 1; w++) {
            BlockPos base = BlockPos.containing(mid.add(side.scale(w)));
            for (int h = 0; h < 2; h++) {
                BlockPos q = base.above(h);
                if (!level.getBlockState(q).isAir() || Areas.isProtected(level, q)) continue;
                if (!level.getEntitiesOfClass(Player.class, new AABB(q)).isEmpty()) continue;
                level.setBlock(q, rock, 3);
                walls.put(key(level, q), until);
                level.sendParticles(PALE, q.getX() + 0.5, q.getY() + 0.2, q.getZ() + 0.5, 6, 0.3, 0.1, 0.3, 0.01);
                placed++;
            }
        }
        if (placed == 0) {
            p.displayClientMessage(Component.literal("No room for a wall there.").withStyle(ChatFormatting.GRAY), true);
            return false;
        }
        level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.ROOTED_DIRT_PLACE, SoundSource.BLOCKS, 1.4F, 0.5F);
        level.playSound(null, mid.x, mid.y, mid.z, SoundEvents.BASALT_PLACE, SoundSource.BLOCKS, 1.2F, 0.6F);
        return true;
    }

    // ================================================================== the sword

    public static final class Blade extends SwordItem {
        Blade(Properties p) {
            super(TIER, 4, -2.4F, p);
        }

        @Override
        public float getDestroySpeed(ItemStack st, BlockState state) {
            return machine(state) ? 1.0F : super.getDestroySpeed(st, state);
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            tip(lines, this);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            if (level instanceof ServerLevel sl) crescent(sl, p);
            p.swing(hand);
            p.getCooldowns().addCooldown(this, 16);
            return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
        }
    }

    static void crescent(ServerLevel level, Player p) {
        Vec3 eye = p.getEyePosition(), look = p.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z).normalize(), side = new Vec3(-flat.z, 0, flat.x);
        double reach = 6.0;
        float damage = (float) NbConfig.settings.eclipseSwordDamage;
        for (LivingEntity m : level.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(reach), m -> m instanceof Enemy && m.isAlive())) {
            Vec3 to = m.position().add(0, m.getBbHeight() * 0.5, 0).subtract(eye);
            double d = to.length();
            if (d > reach + m.getBbWidth() * 0.5 || to.normalize().dot(look) < 0.55) continue;
            m.hurt(level.damageSources().playerAttack(p), damage);
            m.knockback(0.4, -flat.x, -flat.z);
            level.sendParticles(DEEP, m.getX(), m.getY() + m.getBbHeight() * 0.6, m.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
        }
        // the crescent itself: an arc of pale light opening out ahead
        for (int k = 0; k <= 4; k++) {
            double dist = 1.5 + k * 1.0;
            for (int a = -7; a <= 7; a++) {
                double ang = a * 0.09;
                Vec3 q = eye.add(flat.scale(Math.cos(ang) * dist)).add(side.scale(Math.sin(ang) * dist)).add(0, -0.4 + look.y * dist, 0);
                level.sendParticles(k == 4 || Math.abs(a) == 7 ? MOON : PALE, q.x, q.y, q.z, 1, 0.02, 0.02, 0.02, 0);
            }
        }
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, eye.x + flat.x * 2, eye.y - 0.3 + look.y * 2, eye.z + flat.z * 2, 1, 0, 0, 0, 0);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.6F);
        level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8F, 0.7F);
    }

    // ================================================================== tidying

    @SubscribeEvent
    public static void onTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        net.minecraft.server.MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null) return;
        if (!glows.isEmpty()) {
            for (Iterator<Map.Entry<UUID, Long>> it = glows.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<UUID, Long> g = it.next();
                ServerLevel level = glowLevels.get(g.getKey());
                if (level == null || level.getGameTime() < g.getValue()) continue;
                Entity d = level.getEntity(g.getKey());
                if (d != null) d.discard();
                glowLevels.remove(g.getKey());
                it.remove();
            }
        }
        if (!walls.isEmpty() && server.getTickCount() % 5 == 0) {
            ServerLevel level = server.overworld();
            long now = level.getGameTime();
            BlockState rock = Moon.ROCK.get().defaultBlockState();
            for (Iterator<Map.Entry<String, Long>> it = walls.entrySet().iterator(); it.hasNext(); ) {
                Map.Entry<String, Long> w = it.next();
                if (now < w.getValue()) continue;
                it.remove();
                BlockPos q = BlockPos.of(Long.parseLong(w.getKey().substring(w.getKey().indexOf('|') + 1)));
                if (!level.isLoaded(q) || level.getBlockState(q) != rock) continue;
                level.setBlock(q, Blocks.AIR.defaultBlockState(), 3);
                level.sendParticles(new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, rock), q.getX() + 0.5, q.getY() + 0.5, q.getZ() + 0.5,
                        10, 0.3, 0.3, 0.3, 0.05);
                level.playSound(null, q, SoundEvents.BASALT_BREAK, SoundSource.BLOCKS, 0.6F, 0.7F);
            }
        }
    }

    /** Glows left from before a restart: there is nothing to say when they go, so they go at once. */
    @SubscribeEvent
    public static void onJoinLevel(net.minecraftforge.event.entity.EntityJoinLevelEvent e) {
        if (!e.getLevel().isClientSide && e.getEntity().getTags().contains("nb_eclipse_glow") && !glows.containsKey(e.getEntity().getUUID()))
            e.setCanceled(true);
    }
}
