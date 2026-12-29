package dev.nightblock;

import dev.nightblock.NbConfig.WeaponDef;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Weapons are plain item stacks built from an item id plus NBT, so this mod never has to compile against a gun mod.
 * TaCZ guns are given a "dummy ammo" reserve: they reload from a counter on the gun instead of from ammo items,
 * which is what lets the arsenal bench and the Max Ammo drop refill them.
 */
public final class Weapons {
    private Weapons() {}

    public static final String TAG_ID = "NbWeapon";
    public static final String TAG_TIER = "NbTier";
    public static final String TAG_FALLBACK = "NbFallback";

    public static WeaponDef byId(String id) {
        if (id == null || id.isEmpty()) return null;
        for (WeaponDef w : NbConfig.weapons) if (id.equals(w.id)) return w;
        return null;
    }

    public static WeaponDef of(ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) return null;
        return byId(stack.getTag().getString(TAG_ID));
    }

    public static boolean isWeapon(ItemStack stack) {
        return of(stack) != null;
    }

    public static int tier(ItemStack stack) {
        return stack.hasTag() ? stack.getTag().getInt(TAG_TIER) : 0;
    }

    public static ItemStack build(String item, String nbt, int count) {
        if (item == null || item.isEmpty()) return ItemStack.EMPTY;
        ResourceLocation rl = ResourceLocation.tryParse(item);
        if (rl == null || !ForgeRegistries.ITEMS.containsKey(rl)) return ItemStack.EMPTY;
        ItemStack st = new ItemStack(ForgeRegistries.ITEMS.getValue(rl), Math.max(1, count));
        if (nbt != null && !nbt.isEmpty()) {
            try {
                st.setTag(TagParser.parseTag(nbt));
            } catch (Exception e) {
                Nightblock.LOG.warn("Bad NBT for {}: {}", item, nbt);
            }
        }
        return st;
    }

    public static boolean available(WeaponDef def) {
        return !create(def).isEmpty();
    }

    /** Shows the Amplifier level in the gun's name: "Glock 17 Lv 2", coloured by level. Level 0 keeps the plain name. */
    public static void name(ItemStack st) {
        WeaponDef def = of(st);
        if (def == null) return;
        NbConfig.WonderDef w = Wonders.of(st);
        if (w != null) {
            wonderName(st, w);
            return;
        }
        int lvl = tier(st);
        boolean fallback = st.hasTag() && st.getTag().getBoolean(TAG_FALLBACK);
        if (lvl <= 0) {
            if (fallback) st.setHoverName(Component.literal(def.name).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)));
            else st.resetHoverName();
            return;
        }
        ChatFormatting c = lvl >= 3 ? ChatFormatting.GOLD : lvl == 2 ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.GREEN;
        st.setHoverName(Component.literal(def.name + " Lv " + lvl).withStyle(s -> s.withItalic(false).withColor(c)));
    }

    /** An Eclipse weapon's name, in its own colour, with its Amplifier level: "Glimmer Lance Lv 2". */
    private static void wonderName(ItemStack st, NbConfig.WonderDef w) {
        int lvl = tier(st);
        ChatFormatting c = ChatFormatting.getByName(w.color);
        ChatFormatting colour = c == null || !c.isColor() ? ChatFormatting.GOLD : c;
        st.setHoverName(Component.literal(w.name + (lvl > 0 ? " Lv " + lvl : "")).withStyle(s -> s.withItalic(false).withBold(true).withColor(colour)));
        // Which gun it was made from, so its wall board (which sells its ammo) can be found (0.140.0).
        WeaponDef from = of(st);
        net.minecraft.nbt.ListTag lore = new net.minecraft.nbt.ListTag();
        lore.add(net.minecraft.nbt.StringTag.valueOf(Component.Serializer.toJson(Component.literal("An Eclipse weapon from the Eclipse Nexus")
                .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.LIGHT_PURPLE)))));
        if (from != null) lore.add(net.minecraft.nbt.StringTag.valueOf(Component.Serializer.toJson(
                Component.literal("Made from the " + from.name + ": the " + from.name + "'s wall board sells its ammo")
                        .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))));
        st.getOrCreateTagElement("display").put("Lore", lore);
    }

    /** What the gun is, in plain words: its own desc, or Nightblock's for that id. */
    public static String describe(WeaponDef def) {
        if (def == null) return "";
        return def.desc != null && !def.desc.isBlank() ? def.desc : Defaults.weaponDesc(def.id);
    }

    /** What this gun in hand is: an Eclipse weapon's own words, or its gun's. */
    public static String describe(ItemStack st) {
        NbConfig.WonderDef w = Wonders.of(st);
        if (w != null && w.desc != null && !w.desc.isBlank()) return w.desc;
        return describe(of(st));
    }

    /** What Nightblock calls the gun: its Eclipse weapon's name, or its own. */
    public static String displayName(ItemStack st) {
        NbConfig.WonderDef w = Wonders.of(st);
        if (w != null) return w.name;
        WeaponDef def = of(st);
        return def != null ? def.name : "gun";
    }

    public static ItemStack create(WeaponDef def) {
        if (def == null) return ItemStack.EMPTY;
        ItemStack st = build(def.item, def.nbt, 1);
        boolean fallback = false;
        if (st.isEmpty()) {
            st = build(def.fallbackItem, def.fallbackNbt, 1);
            fallback = true;
            if (st.isEmpty()) return ItemStack.EMPTY;
            st.setHoverName(Component.literal(def.name).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)));
        }
        CompoundTag tag = st.getOrCreateTag();
        tag.putString(TAG_ID, def.id);
        if (fallback) tag.putBoolean(TAG_FALLBACK, true);
        refill(st);
        return st;
    }

    /**
     * The miniguns draw every round from the reserve and have no magazine, but TaCZ's client only fires as many shots
     * as the magazine counts: at 0 the trigger did nothing (until 0.134.0). One counted round, never spent, is enough.
     */
    static void belt(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        if (tag == null || tag.getInt("GunCurrentAmmoCount") > 0) return;
        String gun = tag.getString("GunId");
        if (gun.equals("tacz:minigun") || gun.equals(Nightblock.MODID + ":kaleidoscope")) tag.putInt("GunCurrentAmmoCount", 1);
    }

    /** Tops the reserve back up. Returns true when the stack is a weapon with a reserve. */
    public static boolean refill(ItemStack stack) {
        WeaponDef def = of(stack);
        if (def == null || def.reserveAmmo <= 0) return false;
        CompoundTag tag = stack.getOrCreateTag();
        if (tag.getBoolean(TAG_FALLBACK)) return true;
        belt(stack);
        int reserve = GunMods.reserve(stack, def);
        if (def.ammoTag != null && !def.ammoTag.isEmpty()) tag.putInt(def.ammoTag, reserve);
        if (def.maxAmmoTag != null && !def.maxAmmoTag.isEmpty()) tag.putInt(def.maxAmmoTag, reserve);
        return true;
    }

    public static void give(ServerPlayer p, WeaponDef def) {
        ItemStack st = create(def);
        if (st.isEmpty()) return;
        boolean fallback = st.getTag().getBoolean(TAG_FALLBACK);
        ItemHandlerHelper.giveItemToPlayer(p, st);
        if (fallback && !p.getInventory().contains(new ItemStack(Items.ARROW))) {
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.ARROW, 1));
        }
    }

    public static int refillAll(ServerPlayer p) {
        int n = 0;
        for (ItemStack st : p.getInventory().items) if (refill(st)) n++;
        for (ItemStack st : p.getInventory().offhand) if (refill(st)) n++;
        return n;
    }
}
