package dev.nightblock;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CakeBlock;
import net.minecraft.world.level.block.CandleCakeBlock;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;

/**
 * No hunger (0.159.0). Everyone can always run and always eat; the game's own food level is held just under the point where
 * it would heal. Instead you heal slowly by yourself once you have gone a while without being hurt (healDelaySeconds,
 * healEverySeconds). Food is a treat: any of it gives a few hearts back slowly, and four meals each do one thing until dawn,
 * one meal at a time. Also here: the farm animals that no longer come, and the seeds nobody asked for.
 */
final class Meals {
    private Meals() {}

    enum Meal {
        STEAK("Until dawn, you start healing sooner after a hit."),
        CAKE("Until dawn, you heal faster."),
        FISH("Until dawn, you get friends back up faster."),
        CARROT("Until dawn, the potions you drink last half as long again.");

        final String line;

        Meal(String line) {
            this.line = line;
        }

        Item icon() {
            return switch (this) {
                case STEAK -> Items.COOKED_BEEF;
                case CAKE -> Items.CAKE;
                case FISH -> Items.COOKED_COD;
                case CARROT -> Items.GOLDEN_CARROT;
            };
        }
    }

    /** Enough to sprint (over 6), too little for the game's own healing (18), and never full, so anything can be eaten. */
    private static final int LEVEL = 17;
    /** What any food gives back: this much health, one every so many ticks. It does not add up. */
    private static final int SNACK = 4, SNACK_EVERY = 40;
    private static final String MEAL = "NbMeal", DAY = "NbMealDay";

    private static final class Mend {
        long hit = Long.MIN_VALUE / 2;
        int clock, snack, snackClock;
        /** They have just used a cake: if they ate of it, the next tick shows. */
        boolean cake;
        boolean hinted, sent;
        int sentMeal, sentDelay;
        long sentHit;
    }

    private static final Map<UUID, Mend> MENDS = new HashMap<>();

    /** Server to client: the meal (or -1), how long ago the last hurt was, and how long healing waits after one. */
    record State(int meal, int ago, int delay) {
        static void write(State s, FriendlyByteBuf b) {
            b.writeByte(s.meal);
            b.writeVarInt(s.ago);
            b.writeVarInt(s.delay);
        }

        static State read(FriendlyByteBuf b) {
            return new State(b.readByte(), b.readVarInt(), b.readVarInt());
        }
    }

    static void register() {
        MinecraftForge.EVENT_BUS.addListener(Meals::tick);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDamageEvent.class, Meals::hurt);
        MinecraftForge.EVENT_BUS.addListener(Meals::eaten);
        MinecraftForge.EVENT_BUS.addListener(Meals::slice);
        MinecraftForge.EVENT_BUS.addListener(Meals::starving);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.HIGH, false, EntityItemPickupEvent.class, Meals::pickup);
        MinecraftForge.EVENT_BUS.addListener(Meals::spawning);
        MinecraftForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedOutEvent e) -> MENDS.remove(e.getEntity().getUUID()));
    }

    // ---------------------------------------------------------------- what is a meal

    static Meal of(ItemStack st) {
        if (st.is(Items.COOKED_BEEF) || st.is(Items.COOKED_MUTTON) || st.is(Items.COOKED_PORKCHOP)) return Meal.STEAK;
        if (st.is(Items.CAKE)) return Meal.CAKE;
        if (st.is(Items.COOKED_COD) || st.is(Items.COOKED_SALMON)) return Meal.FISH;
        return st.is(Items.GOLDEN_CARROT) ? Meal.CARROT : null;
    }

    /** What eating it does, for the shops and the tooltip, or "" for what is not food (or, like our own, says it itself). */
    static String line(ItemStack st) {
        Meal m = of(st);
        if (m == Meal.CAKE) return "Until dawn, everyone who eats a slice heals faster.";
        if (m != null) return m.line;
        ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(st.getItem());
        boolean ours = id != null && id.getNamespace().equals(Nightblock.MODID);
        return !ours && !st.is(Items.GOLDEN_APPLE) && !st.is(Items.ENCHANTED_GOLDEN_APPLE) && st.isEdible() ? "Heals " + SNACK / 2 + " hearts, slowly." : "";
    }

    /** What they have eaten that still counts, or null. */
    static Meal now(ServerPlayer p) {
        CompoundTag t = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        int m = t.getInt(MEAL) - 1;
        return m < 0 || m >= Meal.values().length || t.getInt(DAY) != GameState.get(p.server).round ? null : Meal.values()[m];
    }

    static void give(ServerPlayer p, Meal m) {
        CompoundTag t = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        t.putInt(MEAL, m.ordinal() + 1);
        t.putInt(DAY, GameState.get(p.server).round);
        p.getPersistentData().put(Player.PERSISTED_NBT_TAG, t);
        p.displayClientMessage(Component.literal(m.line).withStyle(ChatFormatting.GOLD), true);
    }

    /** A new run starts on an empty stomach. */
    static void forget(ServerPlayer p) {
        CompoundTag t = p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        t.remove(MEAL);
        t.remove(DAY);
        MENDS.remove(p.getUUID());
    }

    /** The Shared Pie: what a cake does, for everybody in reach at once. Friends keep the meal they chose themselves. */
    static void pie(ServerPlayer p, int range) {
        give(p, Meal.CAKE);
        for (ServerPlayer o : p.serverLevel().players()) {
            if (o == p || o.isSpectator() || o.distanceToSqr(p) > range * range) continue;
            snack(o);
            if (now(o) == null) give(o, Meal.CAKE);
            p.serverLevel().playSound(null, o.blockPosition(), SoundEvents.PLAYER_BURP, net.minecraft.sounds.SoundSource.PLAYERS, 0.5F, 1.0F);
        }
    }

    static void snack(ServerPlayer p) {
        Mend m = MENDS.computeIfAbsent(p.getUUID(), k -> new Mend());
        m.snack = SNACK;
    }

    // ---------------------------------------------------------------- healing

    private static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        Mend m = MENDS.computeIfAbsent(p.getUUID(), k -> new Mend());
        var food = p.getFoodData();
        // Anything eaten shows here, a slice of cake too.
        if (food.getFoodLevel() > LEVEL && p.tickCount > 40) {
            m.snack = SNACK;
            if (m.cake) give(p, Meal.CAKE);
        }
        m.cake = false;
        if (food.getFoodLevel() != LEVEL) food.setFoodLevel(LEVEL);
        food.setSaturation(0);
        food.setExhaustion(0);

        long now = p.level().getGameTime();
        if (m.hit > now) m.hit = now;
        Meal meal = now(p);
        int delay = Wares.fed(p) ? 0 : ticks(meal == Meal.STEAK ? NbConfig.settings.healDelaySeconds / 2 : NbConfig.settings.healDelaySeconds);
        int every = Math.max(1, ticks(meal == Meal.CAKE ? NbConfig.settings.healEverySeconds * 0.6 : NbConfig.settings.healEverySeconds));
        GameState.RunPlayer rp = GameState.get(p.server).players.get(p.getUUID());
        boolean can = p.isAlive() && !p.isSpectator() && (rp == null || !rp.downed) && p.getHealth() < p.getMaxHealth();
        if (!can) {
            m.clock = 0;
            if (!p.isAlive() || p.getHealth() >= p.getMaxHealth()) m.snack = 0;
        } else {
            if (NbConfig.settings.healEverySeconds > 0 && now - m.hit >= delay) {
                if (++m.clock >= every) {
                    m.clock = 0;
                    p.heal(1.0F);
                }
            } else m.clock = 0;
            if (m.snack > 0 && ++m.snackClock >= SNACK_EVERY) {
                m.snackClock = 0;
                m.snack--;
                p.heal(1.0F);
            }
        }
        int id = meal == null ? -1 : meal.ordinal();
        if (!m.sent || m.sentMeal != id || m.sentDelay != delay || m.sentHit != m.hit) {
            m.sent = true;
            m.sentMeal = id;
            m.sentDelay = delay;
            m.sentHit = m.hit;
            Net.sendMeal(p, new State(id, (int) Math.min(100000, now - m.hit), delay));
        }
    }

    private static int ticks(double seconds) {
        return (int) Math.round(Math.max(0, seconds) * 20);
    }

    private static void hurt(LivingDamageEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getAmount() > 0) MENDS.computeIfAbsent(p.getUUID(), k -> new Mend()).hit = p.level().getGameTime();
    }

    /** A slice is eaten off the block, not out of the hand. */
    private static void slice(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Block b = p.level().getBlockState(e.getPos()).getBlock();
        if (b instanceof CakeBlock || b instanceof CandleCakeBlock) MENDS.computeIfAbsent(p.getUUID(), k -> new Mend()).cake = true;
    }

    private static void eaten(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Meal m = of(e.getItem());
        if (m != null) give(p, m);
        if (e.getItem().getItem() instanceof PotionItem && now(p) == Meal.CARROT) for (MobEffectInstance i : PotionUtils.getMobEffects(e.getItem())) {
            MobEffect f = i.getEffect();
            if (stretches(f)) p.addEffect(new MobEffectInstance(f, i.getDuration() * 3 / 2, i.getAmplifier(), i.isAmbient(), i.isVisible()));
        }
    }

    /** The good effects that may be made to last: not the ones that make weapons or armour better. */
    static boolean stretches(MobEffect f) {
        return f.isBeneficial() && !f.isInstantenous() && f != MobEffects.DAMAGE_BOOST && f != MobEffects.DAMAGE_RESISTANCE && f != MobEffects.ABSORPTION;
    }

    /** There is nothing left for the hunger effect to do. */
    private static void starving(MobEffectEvent.Applicable e) {
        if (e.getEntity() instanceof Player && e.getEffectInstance().getEffect() == MobEffects.HUNGER) e.setResult(Event.Result.DENY);
    }

    // ---------------------------------------------------------------- what stays on the ground, and what stays away

    /**
     * Seeds and flowers a block dropped are left lying, unless you sneak or already carry some of the same. Saplings are
     * picked up like anything else (0.175.0: they grow trees, so they are worth having).
     */
    private static void pickup(EntityItemPickupEvent e) {
        ItemStack st = e.getItem().getItem();
        if (!NbConfig.settings.leaveSeeds || !(e.getEntity() instanceof ServerPlayer p) || p.isShiftKeyDown() || e.getItem().getOwner() != null) return;
        if (!st.is(Tags.Items.SEEDS) && !st.is(ItemTags.SMALL_FLOWERS) && !st.is(ItemTags.TALL_FLOWERS)) return;
        if (p.getInventory().hasAnyMatching(x -> x.is(st.getItem()))) return;
        e.setCanceled(true);
        Mend m = MENDS.computeIfAbsent(p.getUUID(), k -> new Mend());
        if (m.hinted) return;
        m.hinted = true;
        p.displayClientMessage(Component.literal("Sneak to pick up seeds and flowers.").withStyle(ChatFormatting.GRAY), true);
    }

    static boolean farm(EntityType<?> t) {
        return t == EntityType.COW || t == EntityType.PIG || t == EntityType.SHEEP || t == EntityType.CHICKEN || t == EntityType.RABBIT || t == EntityType.GOAT
                || t == EntityType.MOOSHROOM || t == EntityType.HORSE || t == EntityType.DONKEY || t == EntityType.MULE || t == EntityType.LLAMA;
    }

    /** Whether that animal does not come any more (settings.json farmAnimals). */
    static boolean gone(String id) {
        if (NbConfig.settings.farmAnimals || id == null) return false;
        return EntityType.byString(id).map(Meals::farm).orElse(false);
    }

    private static void spawning(MobSpawnEvent.FinalizeSpawn e) {
        if (!NbConfig.settings.farmAnimals && (e.getSpawnType() == MobSpawnType.NATURAL || e.getSpawnType() == MobSpawnType.CHUNK_GENERATION)
                && farm(e.getEntity().getType())) e.setSpawnCancelled(true);
    }
}
