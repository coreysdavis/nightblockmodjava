package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShearsItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The Amplifier for tools and armour (0.163.0): hold a pickaxe, axe, shovel, sword, shears, bow, crossbow or a piece of armour at the Amplifier
 * and it goes up a level, three in all, each giving what the best enchantments would for that thing, so an enchanting
 * table is never needed. Nothing already on it is ever made weaker. Eclipse tools can be amplified too (they never wear
 * out, so they get no Unbreaking). The level is kept on the item and shown in its tooltip.
 */
final class ToolAmp {
    private ToolAmp() {}

    static final String TAG = "nb_amp";
    static final int TOP = 3;

    /** What kind of thing it is, for the table below, or null if the Amplifier does nothing for it. */
    @Nullable
    static String kind(ItemStack st) {
        Item i = st.getItem();
        if (i instanceof PickaxeItem) return "pickaxe";
        if (i instanceof AxeItem) return "axe";
        if (i instanceof ShovelItem) return "shovel";
        if (i instanceof SwordItem) return "sword";
        if (i instanceof ShearsItem) return "shears";
        if (i instanceof net.minecraft.world.item.BowItem) return "bow";
        if (i instanceof net.minecraft.world.item.CrossbowItem) return "crossbow";
        if (i instanceof ArmorItem a) return a.getEquipmentSlot() == EquipmentSlot.FEET ? "boots" : "armour";
        return null;
    }

    static int level(ItemStack st) {
        CompoundTag t = st.getTag();
        int l = t == null ? 0 : t.getInt(TAG);
        if (l > 0 || !EclipseTools.is(st)) return l;
        // Made at the Nexus before 0.178.0, which forgot the level but kept what it gave: read back from that.
        Map<Enchantment, Integer> have = EnchantmentHelper.getEnchantments(st);
        while (l < TOP && gives(kind(st), l + 1, false).entrySet().stream().allMatch(e -> have.getOrDefault(e.getKey(), 0) >= e.getValue())) l++;
        return l;
    }

    /** What a level gives each kind of thing: enchantment and its level. */
    static Map<Enchantment, Integer> gives(String kind, int level, boolean wears) {
        Map<Enchantment, Integer> m = new LinkedHashMap<>();
        int[] eff = {0, 2, 4, 5}, unb = {0, 1, 2, 3};
        switch (kind) {
            case "pickaxe" -> {
                m.put(Enchantments.BLOCK_EFFICIENCY, eff[level]);
                if (level >= 2) m.put(Enchantments.BLOCK_FORTUNE, level == 2 ? 1 : 3);
            }
            case "axe", "shovel", "shears" -> m.put(Enchantments.BLOCK_EFFICIENCY, eff[level]);
            case "sword" -> {
                m.put(Enchantments.SHARPNESS, new int[]{0, 2, 4, 5}[level]);
                if (level >= 2) m.put(Enchantments.KNOCKBACK, 1);
                if (level >= 3) m.put(Enchantments.FIRE_ASPECT, 1);
            }
            // 0.178.0: these get faster (EclipseBows.onDraw for the bow); 0.190.0: and harder (Archery, bowAmpDamage, crossbowAmpDamage).
            case "bow" -> {}
            case "crossbow" -> m.put(Enchantments.QUICK_CHARGE, level);
            case "boots" -> {
                m.put(Enchantments.ALL_DAMAGE_PROTECTION, new int[]{0, 1, 3, 4}[level]);
                if (level >= 2) m.put(Enchantments.FALL_PROTECTION, level == 2 ? 2 : 4);
            }
            default -> m.put(Enchantments.ALL_DAMAGE_PROTECTION, new int[]{0, 1, 3, 4}[level]);
        }
        if (wears) m.put(Enchantments.UNBREAKING, unb[level]);
        return m;
    }

    /** In words, for the Amplifier's hint and the message after: "Efficiency IV, Fortune I". */
    static String words(Map<Enchantment, Integer> m) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<Enchantment, Integer> e : m.entrySet()) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(e.getKey().getFullname(e.getValue()).getString());
        }
        return sb.toString();
    }

    /** All that a level gives, in words. */
    private static String said(Map<Enchantment, Integer> m, String kind, int level) {
        String s = words(m) + more(kind, level);
        return s.startsWith(", ") ? s.substring(2) : s;
    }

    private static String more(String kind, int level) {
        if (kind.equals("bow")) return ", " + EclipseBows.words(level) + harder(NbConfig.settings.bowAmpDamage, level);
        if (kind.equals("crossbow")) return harder(NbConfig.settings.crossbowAmpDamage, level);
        return !kind.equals("shears") || level < 2 ? "" : level == 2 ? ", cuts the webs next to it too" : ", cuts every web within 2 blocks";
    }

    /** ", hits 20% harder" for a bow or crossbow at this level (Archery), or nothing. */
    static String harder(double[] m, int level) {
        int pct = (int) Math.round((Archery.ampMult(m, level) - 1.0) * 100);
        return pct <= 0 ? "" : ", hits " + pct + "% harder";
    }

    /** From a tool to the Eclipse tool made of it: the level goes along (0.178.0). */
    static void carry(ItemStack from, ItemStack to) {
        int l = level(from);
        if (l <= 0) return;
        to.getOrCreateTag().putInt(TAG, l);
        lore(to, l);
    }

    /** Amplified shears cut the webs round the one they cut: those next to it at level 2, two blocks off at level 3. No string of those. */
    static void webs(net.minecraftforge.event.level.BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer p) || !(e.getLevel() instanceof ServerLevel level) || !e.getState().is(net.minecraft.world.level.block.Blocks.COBWEB)) return;
        ItemStack held = p.getMainHandItem();
        int r = held.getItem() instanceof ShearsItem ? level(held) - 1 : 0;
        if (r <= 0) return;
        for (net.minecraft.core.BlockPos q : net.minecraft.core.BlockPos.betweenClosed(e.getPos().offset(-r, -r, -r), e.getPos().offset(r, r, r)))
            if (!q.equals(e.getPos()) && level.getBlockState(q).is(net.minecraft.world.level.block.Blocks.COBWEB)) level.destroyBlock(q.immutable(), false, p);
    }

    static int cost(int level) {
        int[] c = NbConfig.settings.toolAmpCosts;
        return c == null || level >= c.length ? -1 : Math.max(0, c[level]);
    }

    /** F on the Amplifier with a tool or armour in hand: true if it was one, and so dealt with here. */
    static boolean amplify(ServerPlayer p) {
        ItemStack held = p.getMainHandItem();
        String kind = kind(held);
        if (kind == null) return false;
        String name = held.getHoverName().getString();
        int lvl = level(held);
        int top = Math.min(TOP, NbConfig.settings.toolAmpCosts == null ? 0 : NbConfig.settings.toolAmpCosts.length);
        if (lvl >= top) {
            Machines.refuse(p, "Your " + name + " is already at the top level (" + lvl + ").");
            return true;
        }
        int cost = cost(lvl);
        if (Game.emeralds(p) < cost && !p.isCreative()) {
            Machines.refuse(p, "Amplifying your " + name + " costs " + cost + " emeralds. You have " + Game.emeralds(p) + ".");
            return true;
        }
        if (!Hold.ready(p, held.copy())) return true;
        if (!Game.pay(p, cost)) {
            Machines.refuse(p, "Amplifying your " + name + " costs " + cost + " emeralds. You have " + Game.emeralds(p) + ".");
            return true;
        }
        Map<Enchantment, Integer> add = gives(kind, lvl + 1, held.isDamageableItem());
        Map<Enchantment, Integer> have = new LinkedHashMap<>(EnchantmentHelper.getEnchantments(held));
        for (Map.Entry<Enchantment, Integer> e : add.entrySet()) have.merge(e.getKey(), e.getValue(), Math::max);   // never weaker
        EnchantmentHelper.setEnchantments(have, held);
        held.getOrCreateTag().putInt(TAG, lvl + 1);
        if (held.isDamageableItem()) held.setDamageValue(0);                                                         // mended too
        lore(held, lvl + 1);
        Game.tell(p, name + " is now level " + (lvl + 1) + ": " + said(add, kind, lvl + 1) + (held.isDamageableItem() ? ", and good as new." : "."), ChatFormatting.LIGHT_PURPLE);
        if (p.level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.5, 0.4, 0.2);
            sl.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.8F, 1.4F);
            sl.playSound(null, p.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.0F);
        }
        return true;
    }

    /** The level in the tooltip: "Amplified: level 2 of 3". */
    private static void lore(ItemStack st, int level) {
        CompoundTag display = st.getOrCreateTagElement("display");
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf(Component.Serializer.toJson(Component.literal("Amplified: level " + level + " of " + TOP)
                .withStyle(s -> s.withColor(ChatFormatting.LIGHT_PURPLE).withItalic(false)))));
        display.put("Lore", lore);
    }

    /** The Amplifier's line when looked at with a tool or armour in hand, or null if it is not one. */
    @Nullable
    static String hint(ServerPlayer p, ItemStack held) {
        String kind = kind(held);
        if (kind == null) return null;
        String name = held.getHoverName().getString();
        int lvl = level(held);
        int top = Math.min(TOP, NbConfig.settings.toolAmpCosts == null ? 0 : NbConfig.settings.toolAmpCosts.length);
        if (lvl >= top) return name + " is at the top level";
        // Short, to fit on the screen; the emeralds you have are in the corner of it anyway.
        return name + " level " + lvl + " -> " + (lvl + 1) + " (" + (kind.equals("bow") || kind.equals("crossbow") ? said(gives(kind, lvl + 1, false), kind, lvl + 1)
                : more(kind, lvl + 1).isEmpty() ? words(gives(kind, lvl + 1, held.isDamageableItem())) : more(kind, lvl + 1).substring(2)) + "), " + cost(lvl) + " emeralds: hold F";
    }
}
