package dev.nightblock;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingKnockBackEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Gear that is only worn (0.164.0): it takes the place of a tool and works by itself. Heavy Boots: nothing throws you.
 * Pack Frame: more room, for supplies and blocks, never for guns or ammo. Mourner's Bell: tolls for what comes up behind
 * you (all of that is in GearClient: your own game knows best which way you look).
 */
final class Worn {
    private Worn() {}

    private static final Map<UUID, Long> CLUNK = new HashMap<>();

    static void init() {
        MinecraftForge.EVENT_BUS.addListener((LivingKnockBackEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer p && steady(p)) e.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, Worn::blast);
        // Last of all: whatever else wants the thing has had its turn.
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, EntityItemPickupEvent.class, Worn::pickup);
    }

    static boolean has(ServerPlayer p, Gear.Kind k) {
        GameState.RunPlayer rp = GameState.get(p.server).players.get(p.getUUID());
        return rp != null && !rp.downed && k.id.equals(rp.gear);
    }

    // ------------------------------------------------------------------ Heavy Boots

    /** Something is about to throw them: true if their boots hold (and are heard and seen to). */
    static boolean steady(ServerPlayer p) {
        if (!has(p, Gear.Kind.BOOTS)) return false;
        ServerLevel level = p.serverLevel();
        long now = level.getGameTime();
        Long last = CLUNK.get(p.getUUID());
        if (last == null || now - last > 8 || now < last) {
            CLUNK.put(p.getUUID(), now);
            Sfx.at(level, p.getX(), p.getY(), p.getZ(), "gear_boots_hold", 0.8F, 0.92F + level.random.nextFloat() * 0.16F);
            BlockState on = level.getBlockState(p.getOnPos());
            if (!on.isAir()) level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, on), p.getX(), p.getY() + 0.1, p.getZ(), 14, 0.3, 0.05, 0.3, 0.1);
        }
        return true;
    }

    private static java.lang.reflect.Field radius;

    /**
     * An explosion throws players in a message of its own, whatever else is refused. So it does not get to them at all: they
     * are taken off its list and hurt here, by the game's own sum.
     */
    private static void blast(net.minecraftforge.event.level.ExplosionEvent.Detonate e) {
        if (!(e.getLevel() instanceof ServerLevel)) return;
        var ex = e.getExplosion();
        for (var it = e.getAffectedEntities().iterator(); it.hasNext(); ) {
            if (!(it.next() instanceof ServerPlayer p) || !has(p, Gear.Kind.BOOTS) || p.ignoreExplosion()) continue;
            float wide;
            try {
                if (radius == null) for (var f : net.minecraft.world.level.Explosion.class.getDeclaredFields()) {
                    if (f.getType() != float.class || java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    radius = f;                 // it has only the one
                }
                wide = radius.getFloat(ex) * 2;
            } catch (Exception x) {
                Nightblock.LOG.warn("Nightblock: blast: {}", x.toString());
                return;
            }
            it.remove();
            double far = Math.sqrt(p.distanceToSqr(ex.getPosition())) / wide;
            if (far > 1) continue;
            double k = (1 - far) * net.minecraft.world.level.Explosion.getSeenPercent(ex.getPosition(), p);
            p.hurt(ex.getDamageSource(), (int) ((k * k + k) / 2 * 7 * wide + 1));
            steady(p);
        }
    }

    // ------------------------------------------------------------------ Pack Frame

    static int size() {
        return Math.max(1, Math.min(6, (NbConfig.settings.frameSlots + 8) / 9)) * 9;
    }

    /** Supplies and blocks. Guns and ammo stay in the hands; emeralds stay where the shops look for them. */
    static boolean fits(ItemStack st) {
        if (st.isEmpty() || Weapons.isWeapon(st) || st.is(Items.EMERALD) || st.is(Items.EMERALD_BLOCK)) return false;
        var id = ForgeRegistries.ITEMS.getKey(st.getItem());
        return id != null && !id.getNamespace().equals("tacz") && !(st.getItem() instanceof RayGun) && st.getItem().canFitInsideContainerItems();
    }

    private static boolean ready(ServerPlayer p) {
        return has(p, Gear.Kind.FRAME) && p.isAlive() && !p.isSpectator() && !Trials.trying(p);
    }

    /** What is in it, as a chest that writes back. */
    private static SimpleContainer open(GameState gs, GameState.RunPlayer rp) {
        SimpleContainer c = new SimpleContainer(size());
        for (int i = 0; i < c.getContainerSize() && i < rp.pack.size(); i++) c.setItem(i, rp.pack.get(i));
        c.addListener(x -> store(gs, rp, x));
        return c;
    }

    private static void store(GameState gs, GameState.RunPlayer rp, Container c) {
        // Slots past the end (frameSlots made smaller meanwhile) keep what they hold.
        for (int i = 0; i < c.getContainerSize(); i++) {
            while (rp.pack.size() <= i) rp.pack.add(ItemStack.EMPTY);
            rp.pack.set(i, c.getItem(i));
        }
        gs.setDirty();
    }

    /** X. */
    static void unpack(ServerPlayer p) {
        if (!ready(p)) return;
        GameState gs = GameState.get(p.server);
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        p.openMenu(new SimpleMenuProvider((id, inv, who) -> new Menu(id, inv, open(gs, rp), rp), Component.literal("Pack Frame")));
        Sfx.at(p.serverLevel(), p.getX(), p.getY() + 1, p.getZ(), "gear_frame_open", 0.7F, 0.95F + p.getRandom().nextFloat() * 0.1F);
    }

    /** A plain chest for the player's own game, with slots that refuse what does not belong. */
    private static final class Menu extends ChestMenu {
        private final GameState.RunPlayer rp;

        Menu(int id, Inventory inv, Container c, GameState.RunPlayer rp) {
            super(type(c.getContainerSize() / 9), id, inv, c, c.getContainerSize() / 9);
            this.rp = rp;
        }

        private static MenuType<?> type(int rows) {
            return switch (rows) {
                case 1 -> MenuType.GENERIC_9x1;
                case 2 -> MenuType.GENERIC_9x2;
                case 3 -> MenuType.GENERIC_9x3;
                case 4 -> MenuType.GENERIC_9x4;
                case 5 -> MenuType.GENERIC_9x5;
                default -> MenuType.GENERIC_9x6;
            };
        }

        @Override
        protected Slot addSlot(Slot s) {
            if (s.container instanceof Inventory) return super.addSlot(s);
            return super.addSlot(new Slot(s.container, s.getContainerSlot(), s.x, s.y) {
                @Override
                public boolean mayPlace(ItemStack st) {
                    return fits(st);
                }
            });
        }

        @Override
        public boolean stillValid(Player p) {
            return p instanceof ServerPlayer sp && ready(sp) && GameState.get(sp.server).players.get(sp.getUUID()) == rp;
        }
    }

    /** With no room left in the pockets, what they walk over goes into the frame. */
    private static void pickup(EntityItemPickupEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof ServerPlayer p)) return;
        ItemEntity it = e.getItem();
        ItemStack st = it.getItem();
        if (st.isEmpty() || p.getInventory().getFreeSlot() >= 0 || p.getInventory().getSlotWithRemainingSpace(st) >= 0 || !fits(st) || !ready(p)) return;
        if (p.containerMenu instanceof Menu) return;            // open: it is being sorted by hand
        GameState gs = GameState.get(p.server);
        SimpleContainer c = open(gs, gs.players.get(p.getUUID()));
        int had = st.getCount();
        ItemStack rest = c.addItem(st.copy());
        if (rest.getCount() == had) return;
        p.take(it, had - rest.getCount());
        if (rest.isEmpty()) {
            it.discard();
            e.setCanceled(true);
        } else it.setItem(rest);
    }

    /** It comes off: all that was in it goes back to them, and to their feet what does not fit. */
    static void empty(ServerPlayer p, GameState gs, GameState.RunPlayer rp) {
        if (p.containerMenu instanceof Menu) p.closeContainer();
        Purse.empty(p, rp);
        List<ItemStack> out = new ArrayList<>(rp.pack);
        rp.pack.clear();
        gs.setDirty();
        for (ItemStack st : out) if (!st.isEmpty()) ItemHandlerHelper.giveItemToPlayer(p, st);
    }

    static int used(GameState.RunPlayer rp) {
        int n = 0;
        for (ItemStack st : rp.pack) if (!st.isEmpty()) n++;
        return n;
    }

    static ListTag save(List<ItemStack> pack) {
        ListTag l = new ListTag();
        for (int i = 0; i < pack.size(); i++) if (!pack.get(i).isEmpty()) {
            CompoundTag t = pack.get(i).save(new CompoundTag());
            t.putInt("At", i);
            l.add(t);
        }
        return l;
    }

    static void load(List<ItemStack> pack, ListTag l) {
        for (int i = 0; i < l.size(); i++) {
            int at = l.getCompound(i).getInt("At");
            while (pack.size() <= at) pack.add(ItemStack.EMPTY);
            pack.set(at, ItemStack.of(l.getCompound(i)));
        }
    }
}
