package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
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
 * ammunition) for emeralds. Hold a gun and use the Gunsmith (F, TaCZ's interact key): its screen (the Arsenal's, in
 * steel blue, since 0.114.0) shows only what fits that gun, slot by slot, and fits what you buy at once. Loose parts in
 * your pockets sell back for attachmentSellShare of their price. Whatever it replaces comes back to you as an item, so TaCZ's own refit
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
        // The slot too (0.178.0): some guns' lists name parts for a slot they do not have (the M249's lasers), and those can never be fitted.
        return !att.isEmpty() && Boolean.TRUE.equals(call(allowType, g, gunStack, part.type())) && Boolean.TRUE.equals(call(allowAttachment, g, gunStack, att));
    }

    /** What sits in the slot of that TaCZ type (its enum name, as "LASER") on a gun: its id, or null (GunLight). */
    static ResourceLocation fittedIn(ItemStack gunStack, String typeName) {
        if (!tacz() || types == null) return null;
        Object g = gun(gunStack);
        if (g == null) return null;
        for (Object t : types) {
            if (((Enum<?>) t).name().equals(typeName)) return fitted(g, gunStack, t);
        }
        return null;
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

    // ------------------------------------------------------------------ the bench (0.114.0: the Arsenal's screen)

    /** Its lines: a part for a slot of the gun in hand (buy and fit, or take off), and a loose part in a pocket (sell). */
    static final int PART = 10, LOOSE = 11;
    /** A PART line's up: it is on the gun now. */
    static final int ON = 1;

    /** Pressed F on the Gunsmith: its screen, for the gun in hand (if any) and the parts in your pockets. */
    static void open(ServerPlayer player) {
        if (!NbConfig.settings.gunsmith) {
            Machines.refuse(player, "The Gunsmith is closed on this server. (settings.json gunsmith)");
            return;
        }
        if (!tacz() || parts().isEmpty()) {
            Machines.refuse(player, "The Gunsmith has no attachments to work with (TaCZ's attachments did not load).");
            return;
        }
        player.closeContainer();
        Arsenal.OPEN.put(player.getUUID(), player.position());
        Net.sendArsenal(player, view(player, true));
    }

    /** What a loose part fetches: attachmentSellShare of its price, at least 1. */
    static int sellPrice(ResourceLocation id) {
        return Math.max(1, (int) Math.round(price(id).cost * NbConfig.settings.attachmentSellShare));
    }

    private static ResourceLocation looseId(ItemStack st) {
        if (st.isEmpty() || !st.hasTag() || !ATTACHMENT_ITEM.equals(String.valueOf(ForgeRegistries.ITEMS.getKey(st.getItem())))) return null;
        return ResourceLocation.tryParse(st.getTag().getString("AttachmentId"));
    }

    static Arsenal.View view(ServerPlayer p, boolean open) {
        List<Arsenal.Row> rows = new ArrayList<>();
        int night = GameState.get(p.server).round + 1;
        ItemStack held = p.getMainHandItem();
        Object g = gun(held);
        if (g != null) {
            String gunName = name(held);
            for (Slot s : slots()) {
                if (!Boolean.TRUE.equals(call(allowType, g, held, s.type()))) continue;
                ResourceLocation on = fitted(g, held, s.type());
                String page = ((Enum<?>) s.type()).name();
                int index = ((Enum<?>) s.type()).ordinal();
                for (Part part : parts()) {
                    if (part.type() != s.type() || banned(part.id()) || !fits(g, held, part)) continue;
                    NbConfig.AttachmentPrice pr = price(part.id());
                    boolean here = part.id().equals(on);
                    List<String> notes = here
                            ? List.of("On your " + gunName + " now.", "Take it off and it goes back in your pockets.")
                            : List.of("Fits your " + gunName + ".", on != null ? "The part it replaces goes back in your pockets." : "That slot is empty now.");
                    rows.add(new Arsenal.Row(PART, index, part.id().toString(), page, attachmentStack(part.id()), "", s.name(), pr.cost,
                            !here && night < pr.night ? "From night " + pr.night : "", 0, 0, here ? ON : 0, notes));
                }
            }
        }
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            ResourceLocation id = looseId(st);
            if (id == null) continue;
            int pay = sellPrice(id);
            rows.add(new Arsenal.Row(LOOSE, i, id.toString(), "sell", st.copyWithCount(1), "", "", pay, "", st.getCount(), 0, 0,
                    List.of("The Gunsmith buys it for " + pay + " emeralds" + (st.getCount() > 1 ? " each." : "."),
                            "New, these cost " + price(id).cost + ".")));
        }
        return new Arsenal.View(open, Arsenal.GUNSMITH, Game.emeralds(p), Profiles.get(p).shards, rows);
    }

    /** A click on the screen (Arsenal.act checked the player is still at it). */
    static void act(ServerPlayer p, Arsenal.Act a) {
        if (!tacz()) return;
        if (a.kind() == LOOSE) {
            if (a.what() != Arsenal.SELL || a.index() < 0 || a.index() >= p.getInventory().getContainerSize()) return;
            ItemStack st = p.getInventory().getItem(a.index());
            ResourceLocation id = looseId(st);
            if (id == null || !id.toString().equals(a.id())) {
                Gui.click(p, false);
                return;
            }
            st.shrink(1);
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.EMERALD, sellPrice(id)));
            Gui.click(p, true);
            return;
        }
        if (a.kind() != PART || a.index() < 0 || a.index() >= types.length) return;
        Slot s = null;
        for (Slot x : slots()) if (((Enum<?>) x.type()).ordinal() == a.index()) s = x;
        ItemStack held = p.getMainHandItem();
        Object g = gun(held);
        if (s == null || g == null) return;
        ResourceLocation on = fitted(g, held, s.type());
        if (a.what() == Arsenal.UPGRADE) {
            if (on != null && on.toString().equals(a.id())) takeOff(p, s);
            return;
        }
        if (a.what() != Arsenal.BUY) return;
        Part part = null;
        for (Part x : parts()) if (x.type() == s.type() && x.id().toString().equals(a.id())) part = x;
        NbConfig.AttachmentPrice pr = part == null ? null : price(part.id());
        if (part == null || banned(part.id()) || part.id().equals(on) || GameState.get(p.server).round + 1 < pr.night) {
            Gui.click(p, false);
            return;
        }
        buy(p, s, part, pr);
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

    /** For the action bar when a player looks at the Gunsmith. */
    static String hint(ItemStack held) {
        if (gun(held) == null) return "Gunsmith: press F to sell spare parts, or hold a gun for sights, grips and more";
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

    /** What each player had in hand a tick ago: which gun, which magazine on it, its rounds loaded and spare. */
    private record Load(int slot, String gun, String mag, int in, int spare) {}

    private static final Map<java.util.UUID, Load> loads = new java.util.HashMap<>();

    /**
     * 0.178.0: no round is lost to a change of magazine. TaCZ empties the gun into the spare rounds then, and throws away
     * what is over the most they may be: with full pockets, all that was loaded. Those go back into the gun; and what is
     * in it over what a smaller magazine holds goes to the spare rounds.
     */
    static void tick(ServerPlayer p) {
        ItemStack st = p.getMainHandItem();
        NbConfig.WeaponDef def = Weapons.of(st);
        CompoundTag t = st.getTag();
        if (def == null || t == null || !Wonders.isTaczGun(st) || def.ammoTag == null || def.ammoTag.isEmpty() || !t.contains(def.ammoTag)) {
            loads.remove(p.getUUID());
            return;
        }
        Load now = load(p, t, def), was = loads.put(p.getUUID(), now);
        if (was == null || was.slot != now.slot || !was.gun.equals(now.gun) || was.mag.equals(now.mag)) return;
        int room = magazine(st);
        // Only when rounds went missing, or there are more in it than it holds (not another gun of the same kind put in hand).
        if (room <= 0 || !(now.in == 0 && now.spare < was.in + was.spare || now.in > room)) return;
        int all = Math.max(was.in + was.spare, now.in + now.spare), in = Math.min(room, Math.max(was.in, now.in));
        t.putInt("GunCurrentAmmoCount", in);
        t.putInt(def.ammoTag, all - in);
        loads.put(p.getUUID(), load(p, t, def));
    }

    private static Load load(ServerPlayer p, CompoundTag t, NbConfig.WeaponDef def) {
        return new Load(p.getInventory().selected, t.getString("GunId"), t.contains("AttachmentEXTENDED_MAG") ? t.get("AttachmentEXTENDED_MAG").toString() : "",
                t.getInt("GunCurrentAmmoCount"), t.getInt(def.ammoTag));
    }

    /** For tests (/nb debug refit): what TaCZ does when a part is put on the gun in hand from its own screen. "" takes the magazine off. */
    static String refit(ServerPlayer p, String id) {
        ItemStack st = p.getMainHandItem();
        Object g = gun(st);
        if (g == null) return "no gun";
        try {
            if (id.equals("none")) {
                for (Slot s : slots()) if (((Enum<?>) s.type()).name().equals("EXTENDED_MAG")) unload.invoke(g, st, s.type());
            } else install.invoke(g, st, attachmentStack(new ResourceLocation(id)));
            g.getClass().getMethod("dropAllAmmo", net.minecraft.world.entity.player.Player.class, ItemStack.class).invoke(g, p, st);
        } catch (ReflectiveOperationException e) {
            return e.toString();
        }
        return "room for " + magazine(st);
    }

    /** For tests (/nb debug parts): every part the bench would sell for every gun and Eclipse weapon, fitted; what does not take. */
    static List<String> check() {
        List<String> out = new ArrayList<>();
        if (!tacz()) return List.of("no TaCZ");
        List<ItemStack> all = new ArrayList<>();
        for (NbConfig.WeaponDef d : NbConfig.weapons) if (Weapons.available(d)) all.add(Weapons.create(d));
        for (NbConfig.WonderDef w : NbConfig.settings.wonders) all.add(Wonders.make(w));
        int tried = 0;
        for (ItemStack st : all) {
            Object g = gun(st);
            if (g == null) continue;
            String id = st.getTag().getString("GunId");
            for (Part part : parts()) {
                boolean listed = Boolean.TRUE.equals(call(allowAttachment, g, st, attachmentStack(part.id())));
                if (listed && !fits(g, st, part)) out.add(id + ": " + part.id() + " is on its list, but it has no such slot");
                if (!fits(g, st, part)) continue;
                tried++;
                ItemStack c = st.copy();
                call(install, g, c, attachmentStack(part.id()));
                if (!part.id().equals(fitted(g, c, part.type()))) out.add(id + ": " + part.id() + " does not go on (there is " + fitted(g, c, part.type()) + ")");
                if (part.id().getPath().contains("extended_mag") && magazine(c) <= magazine(st)) out.add(id + ": " + part.id() + " gives no more rounds (" + magazine(c) + ")");
            }
        }
        for (NbConfig.WeaponDef d : NbConfig.weapons) {
            NbConfig.WonderDef w = Weapons.available(d) ? Wonders.forGun(d) : null;
            if (w == null) continue;
            ItemStack a = Weapons.create(d), b = a.copy();
            Wonders.become(b, w);
            for (Part part : parts()) if (gun(a) != null && gun(b) != null && fits(gun(a), a, part) && !fits(gun(b), b, part) && part.id().getPath().contains("extended_mag_3"))
                out.add(d.id + " takes " + part.id().getPath() + ", its " + w.name + " does not");
        }
        out.add(all.size() + " guns, " + tried + " fittings tried");
        return out;
    }

    /** After a gun became something else (the Eclipse Nexus): parts its new slots do not take go back to the player. */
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
