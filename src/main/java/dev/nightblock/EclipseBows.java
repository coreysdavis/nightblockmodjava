package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The Eclipse bow and crossbow (0.178.0), made at the Eclipse Nexus from any bow or crossbow, with no moon trial. Neither
 * hits harder than a plain one: what they do is get more out of one arrow (Shafts).
 * <ul>
 * <li><b>Sinew</b>, the bow: fully drawn, it looses three of the arrow in a narrow fan and uses up one.</li>
 * <li><b>Rib Cage</b>, the crossbow: its bolt goes through up to six monsters in a line, and a special arrow works on each.</li>
 * </ul>
 * Also here: how a bow of any kind draws faster for each level of the Amplifier.
 */
final class EclipseBows {
    private EclipseBows() {}

    static final int THROUGH = 6;
    static final float FAN = 6F;

    static final RegistryObject<Item> BOW = ModContent.ITEMS.register("eclipse_bow", () -> new Sinew(props()));
    static final RegistryObject<Item> CROSSBOW = ModContent.ITEMS.register("eclipse_crossbow", () -> new RibCage(props()));

    private static Item.Properties props() {
        return new Item.Properties().stacksTo(1).rarity(Rarity.UNCOMMON).fireResistant();
    }

    static void init() {
        MinecraftForge.EVENT_BUS.register(EclipseBows.class);
    }

    static boolean is(ItemStack st) {
        return st.getItem() instanceof Sinew || st.getItem() instanceof RibCage;
    }

    /** Has this player a bow or crossbow of any kind, amplified and Eclipse ones too (so arrows are of use to them)? */
    static boolean carries(Player p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            Item it = p.getInventory().getItem(i).getItem();
            if (it instanceof BowItem || it instanceof CrossbowItem) return true;
        }
        return false;
    }

    // ================================================================== at the Eclipse Nexus

    @Nullable
    private static Item other(ItemStack st) {
        Item i = st.getItem();
        if (i instanceof Sinew) return Items.BOW;
        if (i instanceof RibCage) return Items.CROSSBOW;
        if (i instanceof BowItem) return BOW.get();
        if (i instanceof CrossbowItem) return CROSSBOW.get();
        return null;
    }

    /** The same bow, Eclipse or plain again: enchantments, Amplifier level, name and a loaded bolt go along; wear does not. */
    static ItemStack turned(ItemStack st) {
        ItemStack out = new ItemStack(other(st));
        if (st.getTag() != null) {
            CompoundTag t = st.getTag().copy();
            t.remove("Damage");
            if (!t.isEmpty()) out.setTag(t);
        }
        return out;
    }

    static boolean undoable(ItemStack st) {
        return is(st) && NbConfig.settings.wonderUndoTicks > 0;
    }

    /** F on the Eclipse Nexus: true if a bow or crossbow is in hand, and so dealt with here. */
    static boolean engine(ServerPlayer p, BlockPos at) {
        ItemStack held = p.getMainHandItem();
        if (other(held) == null) return false;
        String was = held.getHoverName().getString();
        ServerLevel level = p.serverLevel();
        ItemStack out = turned(held);
        String now = out.getHoverName().getString();
        if (is(held)) {
            if (!undoable(held)) {
                Machines.refuse(p, "Your " + was + " is already an Eclipse weapon.");
                return true;
            }
            if (!Hold.ready(p, out, NbConfig.settings.wonderUndoTicks)) return true;
            p.setItemInHand(InteractionHand.MAIN_HAND, out);
            Game.tell(p, "Your " + was + " is a " + now + " again.", ChatFormatting.LIGHT_PURPLE);
            Sfx.at(level, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, "wonder_engine", 0.9F, 0.6F);
            level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.getX() + 0.5, at.getY() + 1.6, at.getZ() + 0.5, 50, 0.3, 0.6, 0.3, 0.05);
            return true;
        }
        int cost = Math.max(0, NbConfig.settings.eclipseBowCost);
        if (!Game.pay(p, cost)) {
            Machines.refuse(p, "The Eclipse Nexus costs " + cost + " emeralds for your " + was + ". You have " + Game.emeralds(p) + ".");
            return true;
        }
        p.setItemInHand(InteractionHand.MAIN_HAND, out);
        String trick = trick(out.getItem());
        Notices.to(p, Notices.card(out.copy(), ChatFormatting.LIGHT_PURPLE, now + "!", Component.literal(trick),
                Component.literal("The Eclipse Nexus hums... your " + was + " is now the " + now + ". " + trick)));
        Sfx.at(level, at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, "wonder_engine", 1.0F, 1.0F);
        level.playSound(null, at, SoundEvents.BONE_BLOCK_BREAK, SoundSource.BLOCKS, 1.4F, 0.5F);
        level.sendParticles(ParticleTypes.END_ROD, at.getX() + 0.5, at.getY() + 1.6, at.getZ() + 0.5, 40, 0.3, 0.6, 0.3, 0.08);
        return true;
    }

    @Nullable
    static String hint(ItemStack held) {
        Item to = other(held);
        if (to == null) return null;
        String name = held.getHoverName().getString();
        if (is(held)) return undoable(held) ? "Hold F: your " + name + " becomes a " + turned(held).getHoverName().getString() + " again, nothing paid back"
                : "Your " + name + " is already an Eclipse weapon";
        // Short, to fit on the screen; the card tells the rest.
        return "Your " + name + " becomes " + turned(held).getHoverName().getString() + " (" + (to instanceof Sinew ? "three arrows for one" : "shoots through " + THROUGH) + "), "
                + NbConfig.settings.eclipseBowCost + " emeralds: press F";
    }

    static String trick(Item i) {
        return i instanceof Sinew ? "Fully drawn, it looses three of your arrow and uses up one."
                : "Its bolt goes through " + THROUGH + " monsters in a line, and your arrow works on each.";
    }

    private static void tip(List<Component> lines, Item i) {
        lines.add(Component.literal(trick(i)).withStyle(ChatFormatting.GOLD));
        lines.add(Component.literal("Never wears out.").withStyle(ChatFormatting.DARK_GRAY));
    }

    // ================================================================== Sinew

    static final class Sinew extends BowItem {
        Sinew(Properties p) {
            super(p);
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            tip(lines, this);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            InteractionResultHolder<ItemStack> r = super.use(level, p, hand);
            if (p.isUsingItem() && !level.isClientSide) level.playSound(null, p, SoundEvents.BONE_BLOCK_STEP, SoundSource.PLAYERS, 0.7F, 0.5F);
            return r;
        }

        @Override
        public void releaseUsing(ItemStack st, Level level, LivingEntity by, int left) {
            ItemStack ammo = by instanceof Player p ? p.getProjectile(st).copy() : ItemStack.EMPTY;    // before the one is used up
            super.releaseUsing(st, level, by, left);
            if (level.isClientSide || !(by instanceof Player p) || ammo.isEmpty()) return;
            // As soon as it is seen fully drawn (its last picture, at nine tenths), not only at the very end.
            float drawn = getPowerForTime(getUseDuration(st) - left);
            if (drawn < getPowerForTime(18)) return;
            ArrowItem kind = ammo.getItem() instanceof ArrowItem a ? a : (ArrowItem) Items.ARROW;
            int power = st.getEnchantmentLevel(Enchantments.POWER_ARROWS), punch = st.getEnchantmentLevel(Enchantments.PUNCH_ARROWS);
            for (int side = -1; side <= 1; side += 2) {
                AbstractArrow a = customArrow(kind.createArrow(level, ammo, p));
                a.shootFromRotation(p, p.getXRot(), p.getYRot() + side * FAN, 0F, drawn * 3F, 1F);
                a.setCritArrow(drawn >= 1);
                if (power > 0) a.setBaseDamage(a.getBaseDamage() + power * 0.5 + 0.5);
                if (punch > 0) a.setKnockback(punch);
                if (st.getEnchantmentLevel(Enchantments.FLAMING_ARROWS) > 0) a.setSecondsOnFire(100);
                a.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;                                         // only one was ever used up
                level.addFreshEntity(a);
            }
            level.playSound(null, p, SoundEvents.LEASH_KNOT_BREAK, SoundSource.PLAYERS, 1.4F, 0.5F);
        }
    }

    // ================================================================== Rib Cage

    static final class RibCage extends CrossbowItem {
        RibCage(Properties p) {
            super(p);
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
            super.appendHoverText(st, level, lines, flag);
            tip(lines, this);
        }

        /** Its bolts pierce, without an enchantment to show for it. */
        @Override
        public int getEnchantmentLevel(ItemStack st, Enchantment e) {
            int l = super.getEnchantmentLevel(st, e);
            return e == Enchantments.PIERCING ? Math.max(THROUGH - 1, l) : l;
        }

        @Override
        public void releaseUsing(ItemStack st, Level level, LivingEntity by, int left) {
            boolean was = isCharged(st);
            super.releaseUsing(st, level, by, left);
            if (!was && isCharged(st) && !level.isClientSide)
                level.playSound(null, by.getX(), by.getY(), by.getZ(), SoundEvents.BONE_BLOCK_BREAK, SoundSource.PLAYERS, 1.2F, 0.6F);
        }
    }

    // ================================================================== a faster draw

    /** An amplified bow is drawn in 15, 12 or 10 ticks for 20. The same on both sides, so the arm and the arrow agree. */
    @SubscribeEvent
    public static void onDraw(LivingEntityUseItemEvent.Tick e) {
        if (!(e.getItem().getItem() instanceof BowItem) || !(e.getEntity() instanceof Player)) return;
        int l = ToolAmp.level(e.getItem()), d = e.getDuration();
        if (l <= 0 || d <= 2) return;
        if (l >= 3 || (l == 1 ? d % 4 == 0 : d % 5 == 0 || d % 5 == 3)) e.setDuration(d - 1);
    }

    static String words(int level) {
        return "draws " + new String[]{"", "a third", "two thirds", "twice as"}[Math.min(3, level)] + (level >= 3 ? " fast" : " faster");
    }
}
