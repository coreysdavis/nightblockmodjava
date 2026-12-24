package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * The Gunsmith: TaCZ's attachments (sights, scopes, muzzles, grips, stocks, lasers, bigger magazines and special
 * ammunition) for emeralds. Hold a gun and use the Gunsmith (F, TaCZ's interact key): it shows only what fits that gun,
 * slot by slot, and fits what you buy at once. Whatever it replaces comes back to you as an item, so TaCZ's own refit
 * screen still works for swapping things around by hand. Prices and the night each kind opens on are in settings.json
 * (attachmentPrices, first match wins); attachmentBanned keeps some out altogether (explosive and incendiary rounds by
 * default: no explosions, and nothing that sets the zombies alight to set you alight in turn).
 * <p>
 * The Attachment Case: specials and bosses sometimes drop one, and structure vaults hold one. Opened, it gives an
 * attachment that fits a gun you carry, for a slot that gun has free where there is one.
 * <p>
 * TaCZ is used through reflection only (as everywhere in Nightblock): with it missing, or a version that changed these
 * calls, the Gunsmith says so and the cases stay shut.
 */
final class Gunsmith {
    private Gunsmith() {}

    static final String ATTACHMENT_ITEM = "tacz:attachment";

    // ------------------------------------------------------------------ TaCZ, by reflection

    private static boolean tried, ok;
    private static Method getIGun, allowAttachment, allowType, getAttachment, getAttachmentId, getBuiltIn, install, unload;
    private static Method allIndex, idxType, idxPojo, pojoName, pojoHidden, idxSort;
    private static Object[] types;

    private static boolean tacz() {
        if (tried) return ok;
        tried = true;
        try {
            Class<?> iGun = Class.forName("com.tacz.guns.api.item.IGun");
            Class<?> type = Class.forName("com.tacz.guns.api.item.attachment.AttachmentType");
            Class<?> api = Class.forName("com.tacz.guns.api.TimelessAPI");
            Class<?> index = Class.forName("com.tacz.guns.resource.index.CommonAttachmentIndex");
            Class<?> pojo = Class.forName("com.tacz.guns.resource.pojo.AttachmentIndexPOJO");
            getIGun = iGun.getMethod("getIGunOrNull", ItemStack.class);
            allowAttachment = iGun.getMethod("allowAttachment", ItemStack.class, ItemStack.class);
            allowType = iGun.getMethod("allowAttachmentType", ItemStack.class, type);
            getAttachment = iGun.getMethod("getAttachment", ItemStack.class, type);
            getAttachmentId = iGun.getMethod("getAttachmentId", ItemStack.class, type);
            getBuiltIn = iGun.getMethod("getBuiltInAttachmentId", ItemStack.class, type);
            install = iGun.getMethod("installAttachment", ItemStack.class, ItemStack.class);
            unload = iGun.getMethod("unloadAttachment", ItemStack.class, type);
            allIndex = api.getMethod("getAllCommonAttachmentIndex");
            idxType = index.getMethod("getType");
            idxPojo = index.getMethod("getPojo");
            idxSort = index.getMethod("getSort");
            pojoName = pojo.getMethod("getName");
            pojoHidden = pojo.getMethod("isHidden");
            types = type.getEnumConstants();
            ok = true;
        } catch (ReflectiveOperationException | LinkageError e) {
            Nightblock.LOG.warn("Nightblock: TaCZ attachments are not available, so the Gunsmith is closed ({})", e.toString());
        }
        return ok;
    }

    /** A slot on a gun: TaCZ's attachment type, and what Nightblock calls it. */
    record Slot(Object type, String name, net.minecraft.world.level.ItemLike icon) {}

    private static List<Slot> slots() {
        List<Slot> out = new ArrayList<>();
        for (Object t : types) {
            String n = ((Enum<?>) t).name();
            switch (n) {
                case "SCOPE" -> out.add(new Slot(t, "Sight or scope", Items.SPYGLASS));
                case "MUZZLE" -> out.add(new Slot(t, "Muzzle", Items.IRON_BARS));
                case "GRIP" -> out.add(new Slot(t, "Grip", Items.TRIPWIRE_HOOK));
                case "STOCK" -> out.add(new Slot(t, "Stock", Items.STICK));
                case "LASER" -> out.add(new Slot(t, "Laser", Items.REDSTONE_TORCH));
                case "EXTENDED_MAG" -> out.add(new Slot(t, "Magazine or rounds", Items.GOLD_NUGGET));
                default -> { }
            }
        }
        return out;
    }

    /** One attachment TaCZ knows: its id, slot type, name key (translated on the player's screen) and order. */
    record Part(ResourceLocation id, Object type, String nameKey, int sort) {}

    private static List<Part> parts;

    /** Every attachment the loaded gun packs have, hidden and banned ones left out. Read once (gun packs load at start). */
    @SuppressWarnings("unchecked")
    private static List<Part> parts() {
        if (parts != null) return parts;
        List<Part> out = new ArrayList<>();
        try {
            for (Map.Entry<ResourceLocation, Object> e : (Collection<Map.Entry<ResourceLocation, Object>>) allIndex.invoke(null)) {
                Object idx = e.getValue(), pojo = idxPojo.invoke(idx);
                if ((boolean) pojoHidden.invoke(pojo)) continue;
                out.add(new Part(e.getKey(), idxType.invoke(idx), (String) pojoName.invoke(pojo), (int) idxSort.invoke(idx)));
            }
        } catch (ReflectiveOperationException | ClassCastException e) {
            Nightblock.LOG.warn("Nightblock: could not read TaCZ's attachments", e);
        }
        out.sort(Comparator.comparingInt(Part::sort).thenComparing(p -> p.id().toString()));
        if (!out.isEmpty()) parts = out;
        return out;
    }

    private static boolean banned(ResourceLocation id) {
        for (String b : NbConfig.settings.attachmentBanned) if (b != null && b.equalsIgnoreCase(id.toString())) return true;
        return false;
    }

    static ItemStack attachmentStack(ResourceLocation id) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(ATTACHMENT_ITEM));
        if (item == null || item == Items.AIR) return ItemStack.EMPTY;
        ItemStack st = new ItemStack(item);
        st.getOrCreateTag().putString("AttachmentId", id.toString());
        return st;
    }

    private static Object gun(ItemStack st) {
        if (st.isEmpty() || !tacz()) return null;
        try {
            return getIGun.invoke(null, st);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private static Object call(Method m, Object on, Object... args) {
        try {
            return m.invoke(on, args);
        } catch (ReflectiveOperationException e) {
            Nightblock.LOG.warn("Nightblock: TaCZ call {} failed", m.getName(), e);
            return null;
        }
    }

    private static boolean fits(Object g, ItemStack gunStack, Part part) {
        ItemStack att = attachmentStack(part.id());
        return !att.isEmpty() && Boolean.TRUE.equals(call(allowAttachment, g, gunStack, att));
    }

    /** What sits in that slot now: its id, or null when nothing (or only the gun's own built-in part). */
    private static ResourceLocation fitted(Object g, ItemStack gunStack, Object type) {
        Object id = call(getAttachmentId, g, gunStack, type);
        if (!(id instanceof ResourceLocation rl) || rl.getPath().isEmpty() || rl.getPath().equals("empty")) return null;
        return rl;
    }

    // ------------------------------------------------------------------ prices

    /** The price rule for an attachment: the first in settings.json attachmentPrices whose match its id contains. */
    static NbConfig.AttachmentPrice price(ResourceLocation id) {
        String s = id.toString();
        for (NbConfig.AttachmentPrice p : NbConfig.settings.attachmentPrices) {
            if (p != null && (p.match == null || p.match.isEmpty() || s.contains(p.match))) return p;
        }
        NbConfig.AttachmentPrice p = new NbConfig.AttachmentPrice();
        p.cost = 10;
        return p;
    }

    // ------------------------------------------------------------------ the bench

    /** Used with a gun in hand: the slots that gun has. */
    static void open(ServerPlayer player) {
        if (!NbConfig.settings.gunsmith) {
            Machines.refuse(player, "The Gunsmith is closed on this server. (settings.json gunsmith)");
            return;
        }
        if (!tacz() || parts().isEmpty()) {
            Machines.refuse(player, "The Gunsmith has no attachments to work with (TaCZ's attachments did not load).");
            return;
        }
        if (gun(player.getMainHandItem()) == null) {
            Machines.refuse(player, "Hold the gun you want to fit out, then press F (interact) on the Gunsmith.");
            return;
        }
        bench(player);
    }

    private static void bench(ServerPlayer player) {
        Gui.open(player, "Gunsmith", 4, (page, p) -> {
            ItemStack held = p.getMainHandItem();
            Object g = gun(held);
            if (g == null) {
                p.closeContainer();
                return;
            }
            page.set(4, Gui.decorate(held.copy(), name(held), "Pick a slot to fit something to this gun.",
                    "Whatever comes off goes back in your pockets.", "You have " + Game.emeralds(p) + " emeralds."), null);
            List<Slot> slots = new ArrayList<>();
            for (Slot s : slots()) if (Boolean.TRUE.equals(call(allowType, g, held, s.type()))) slots.add(s);
            int slot = 18 + Math.max(0, (9 - slots.size()) / 2);     // the third row, centred
            for (Slot s : slots) {
                ResourceLocation on = fitted(g, held, s.type());
                int choices = 0;
                for (Part part : parts()) if (part.type() == s.type() && !banned(part.id()) && fits(g, held, part)) choices++;
                ItemStack icon;
                if (on != null) {
                    icon = attachmentStack(on);
                    lore(icon, s.name() + ": fitted", choices + " to choose from. Click to see them.");
                } else {
                    icon = Gui.icon(s.icon(), s.name() + ": empty", choices + " to choose from. Click to see them.");
                }
                final Slot chosen = s;
                page.set(slot++, icon, pl -> choose(pl, chosen, 0));
            }
            if (slots.isEmpty()) page.set(22, Gui.icon(Items.BARRIER, "Nothing fits this gun", "TaCZ gives it no attachment slots."), null);
        });
    }

    private static final int PER_PAGE = 36;

    /** The attachments that fit one slot of the held gun, with prices; buying one fits it. */
    private static void choose(ServerPlayer player, Slot s, int pageNo) {
        Gui.open(player, "Gunsmith: " + s.name(), 6, (page, p) -> {
            ItemStack held = p.getMainHandItem();
            Object g = gun(held);
            if (g == null) {
                p.closeContainer();
                return;
            }
            int night = GameState.get(p.server).round + 1;
            List<Part> fit = new ArrayList<>();
            for (Part part : parts()) if (part.type() == s.type() && !banned(part.id()) && fits(g, held, part)) fit.add(part);
            ResourceLocation on = fitted(g, held, s.type());
            page.set(4, Gui.icon(Items.EMERALD, Game.emeralds(p) + " emeralds", "For your " + name(held) + "."), null);
            int from = pageNo * PER_PAGE, slot = 9;
            for (int i = from; i < fit.size() && i < from + PER_PAGE; i++) {
                Part part = fit.get(i);
                NbConfig.AttachmentPrice pr = price(part.id());
                ItemStack icon = attachmentStack(part.id());
                boolean here = part.id().equals(on);
                if (here) lore(icon, "Fitted to this gun now.");
                else if (night < pr.night) lore(icon, "The Gunsmith has these from night " + pr.night + ".");
                else lore(icon, "Cost: " + pr.cost + " emeralds", "Click to fit it.");
                page.set(slot++, icon, here || night < pr.night ? null : pl -> buy(pl, s, part, pr));
            }
            if (on != null) {
                page.set(45, Gui.icon(Items.SHEARS, "Take it off", "The part goes back in your pockets.", "Free."), pl -> takeOff(pl, s));
            }
            if (pageNo > 0) page.set(48, Gui.icon(Items.ARROW, "Previous page"), pl -> choose(pl, s, pageNo - 1));
            page.set(49, Gui.icon(Items.ARROW, "Back to the slots"), Gunsmith::bench);
            if (from + PER_PAGE < fit.size()) page.set(50, Gui.icon(Items.ARROW, "Next page"), pl -> choose(pl, s, pageNo + 1));
        });
    }

    private static void buy(ServerPlayer p, Slot s, Part part, NbConfig.AttachmentPrice pr) {
        ItemStack held = p.getMainHandItem();
        Object g = gun(held);
        if (g == null || !fits(g, held, part)) {
            Gui.click(p, false);
            return;
        }
        if (!Game.pay(p, pr.cost)) {
            Game.tell(p, "That costs " + pr.cost + " emeralds. You have " + Game.emeralds(p) + ".", ChatFormatting.RED);
            Gui.click(p, false);
            return;
        }
        giveBack(p, g, held, s.type());
        call(install, g, held, attachmentStack(part.id()));
        Notices.to(p, Notices.line(Component.literal("The Gunsmith fits ").append(Component.translatable(part.nameKey())).append(" to your " + name(held) + "."), ChatFormatting.AQUA));
        p.level().playSound(null, p.blockPosition(), SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1.2F);
        Gui.click(p, true);
    }

    private static void takeOff(ServerPlayer p, Slot s) {
        ItemStack held = p.getMainHandItem();
        Object g = gun(held);
        if (g == null) return;
        giveBack(p, g, held, s.type());
        p.level().playSound(null, p.blockPosition(), SoundEvents.ARMOR_EQUIP_IRON, SoundSource.PLAYERS, 0.7F, 1.3F);
    }

    /** Takes whatever sits in that slot off the gun and gives it to the player (not the gun's own built-in parts). */
    private static void giveBack(ServerPlayer p, Object g, ItemStack gunStack, Object type) {
        ResourceLocation on = fitted(g, gunStack, type);
        if (on == null) return;
        Object builtIn = call(getBuiltIn, g, gunStack, type);
        if (on.equals(builtIn)) return;
        Object old = call(getAttachment, g, gunStack, type);
        call(unload, g, gunStack, type);
        if (old instanceof ItemStack st && !st.isEmpty()) ItemHandlerHelper.giveItemToPlayer(p, st.copy());
        else ItemHandlerHelper.giveItemToPlayer(p, attachmentStack(on));
    }

    private static void lore(ItemStack st, String... lines) {
        ListTag list = new ListTag();
        for (String line : lines) {
            list.add(StringTag.valueOf(Component.Serializer.toJson(
                    Component.literal(line).withStyle(x -> x.withItalic(false).withColor(ChatFormatting.GRAY)))));
        }
        st.getOrCreateTagElement("display").put("Lore", list);
    }

    /** For the action bar when a player looks at the Gunsmith. */
    static String hint(ItemStack held) {
        if (gun(held) == null) return "Gunsmith: hold a gun and press F for sights, grips and more";
        return "Gunsmith: press F to fit out your " + name(held);
    }

    /** The gun's name as Nightblock knows it (TaCZ's own names are translated on the player's screen only). */
    private static String name(ItemStack gun) {
        return Weapons.displayName(gun);
    }

    // ------------------------------------------------------------------ the Mystery Box keeps your parts

    /** A gun traded in at the box: its parts go onto the new gun where they fit, and back to the player where not. */
    static void moveParts(ServerPlayer p, ItemStack from, ItemStack to) {
        Object a = gun(from), b = gun(to);
        if (a == null) return;
        for (Slot s : slots()) {
            ResourceLocation on = fitted(a, from, s.type());
            if (on == null || on.equals(call(getBuiltIn, a, from, s.type()))) continue;
            Object old = call(getAttachment, a, from, s.type());
            ItemStack part = old instanceof ItemStack st && !st.isEmpty() ? st.copy() : attachmentStack(on);
            if (b != null && Boolean.TRUE.equals(call(allowAttachment, b, to, part)) && fitted(b, to, s.type()) == null) {
                call(install, b, to, part);
            } else {
                ItemHandlerHelper.giveItemToPlayer(p, part);
                Game.tell(p, "Your old gun's attachments that do not fit the new one are in your pockets.", ChatFormatting.GRAY);
            }
        }
    }

    private static Method gunIndex, gunData, roomFor;

    /** How many rounds a magazine of this gun takes, a bigger one fitted counted in; 0 when it cannot be told. */
    static int magazine(ItemStack gunStack) {
        if (gun(gunStack) == null) return 0;
        try {
            if (roomFor == null) {
                gunIndex = Class.forName("com.tacz.guns.api.TimelessAPI").getMethod("getCommonGunIndex", ResourceLocation.class);
                gunData = Class.forName("com.tacz.guns.resource.index.CommonGunIndex").getMethod("getGunData");
                roomFor = Class.forName("com.tacz.guns.util.AttachmentDataUtils").getMethod("getAmmoCountWithAttachment", ItemStack.class,
                        Class.forName("com.tacz.guns.resource.pojo.data.gun.GunData"));
            }
            ResourceLocation id = ResourceLocation.tryParse(gunStack.getTag().getString("GunId"));
            Object index = id == null ? null : ((java.util.Optional<?>) gunIndex.invoke(null, id)).orElse(null);
            return index == null ? 0 : (Integer) roomFor.invoke(null, gunStack, gunData.invoke(index));
        } catch (ReflectiveOperationException | LinkageError e) {
            return 0;
        }
    }

    /** After a gun became something else (the Dream Engine): parts its new slots do not take go back to the player. */
    static int dropUnfit(ServerPlayer p, ItemStack gunStack) {
        Object g = gun(gunStack);
        if (g == null) return 0;
        int n = 0;
        for (Slot s : slots()) {
            ResourceLocation on = fitted(g, gunStack, s.type());
            if (on == null) continue;
            Object old = call(getAttachment, g, gunStack, s.type());
            ItemStack part = old instanceof ItemStack st && !st.isEmpty() ? st.copy() : attachmentStack(on);
            if (Boolean.TRUE.equals(call(allowType, g, gunStack, s.type())) && Boolean.TRUE.equals(call(allowAttachment, g, gunStack, part))) continue;
            giveBack(p, g, gunStack, s.type());
            n++;
        }
        return n;
    }

    // ------------------------------------------------------------------ the case

    static void maybeDropCase(ServerLevel level, Mob mob) {
        NbConfig.Settings s = NbConfig.settings;
        boolean boss = mob.getPersistentData().getBoolean(Game.BOSS), special = mob.getPersistentData().getBoolean(Game.SPECIAL);
        double chance = boss ? s.attachmentCaseBossChance : special ? s.attachmentCaseSpecialChance : 0;
        if (chance <= 0 || !s.gunsmith || Game.RNG.nextDouble() >= chance) return;
        ItemEntity it = new ItemEntity(level, mob.getX(), mob.getY() + 0.5, mob.getZ(), new ItemStack(ModContent.ATTACHMENT_CASE.get()));
        it.setDeltaMovement(0, 0.2, 0);
        it.setGlowingTag(true);
        level.addFreshEntity(it);
    }

    /** Opens a case: an attachment for a gun the player carries (the one in hand first), for a free slot where there is one. */
    static boolean openCase(ServerPlayer p) {
        if (!tacz() || parts().isEmpty()) {
            Machines.refuse(p, "The case is rusted shut. (TaCZ's attachments did not load.)");
            return false;
        }
        List<ItemStack> guns = new ArrayList<>();
        if (gun(p.getMainHandItem()) != null) guns.add(p.getMainHandItem());
        for (ItemStack st : p.getInventory().items) if (st != p.getMainHandItem() && gun(st) != null) guns.add(st);
        if (guns.isEmpty()) {
            Machines.refuse(p, "Carry a gun when you open it: the case holds a part for one of your guns.");
            return false;
        }
        for (boolean freeOnly : new boolean[]{true, false}) {
            for (ItemStack gunStack : guns) {
                Object g = gun(gunStack);
                List<Part> pool = new ArrayList<>();
                for (Part part : parts()) {
                    if (banned(part.id()) || !fits(g, gunStack, part)) continue;
                    if (freeOnly && fitted(g, gunStack, part.type()) != null) continue;
                    pool.add(part);
                }
                if (pool.isEmpty()) continue;
                Part got = pool.get(Game.RNG.nextInt(pool.size()));
                ItemHandlerHelper.giveItemToPlayer(p, attachmentStack(got.id()));
                Notices.to(p, Notices.card(attachmentStack(got.id()), ChatFormatting.GOLD, "In the case", Component.translatable(got.nameKey()).append(", for your " + name(gunStack) + ". Fit it with Z."),
                        Component.literal("In the case: ").append(Component.translatable(got.nameKey())).append(", for your " + name(gunStack) + ". Take it to a Gunsmith, or fit it yourself (Z).")));
                p.level().playSound(null, p.blockPosition(), SoundEvents.CHEST_OPEN, SoundSource.PLAYERS, 0.8F, 1.3F);
                return true;
            }
        }
        Machines.refuse(p, "Nothing in the case fits your guns.");
        return false;
    }

    /** The Attachment Case item: right-click to open. */
    static final class CaseItem extends Item {
        CaseItem(Properties props) {
            super(props);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack st = player.getItemInHand(hand);
            if (level.isClientSide || !(player instanceof ServerPlayer p)) return InteractionResultHolder.success(st);
            if (!openCase(p)) return InteractionResultHolder.fail(st);
            if (!p.getAbilities().instabuild) st.shrink(1);
            p.getCooldowns().addCooldown(this, 20);
            return InteractionResultHolder.consume(st);
        }
    }
}
