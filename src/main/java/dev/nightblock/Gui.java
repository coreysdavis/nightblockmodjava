package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Click-to-act menus built on the vanilla chest screen. Everything is decided on the server,
 * so there is no client code and no custom network packets to keep in sync.
 */
public final class Gui {
    private Gui() {}

    public interface Filler {
        void fill(Page page, ServerPlayer viewer);
    }

    public static final class Page {
        final SimpleContainer container;
        final Map<Integer, Consumer<ServerPlayer>> actions = new HashMap<>();

        Page(int size) {
            container = new SimpleContainer(size);
        }

        public void set(int slot, ItemStack icon, Consumer<ServerPlayer> onClick) {
            if (slot < 0 || slot >= container.getContainerSize()) return;
            container.setItem(slot, icon);
            if (onClick != null) actions.put(slot, onClick);
        }

        public int size() {
            return container.getContainerSize();
        }
    }

    private static final class IconMenu extends ChestMenu {
        private final Page page;
        private final Filler filler;
        private final int size;

        IconMenu(MenuType<?> type, int id, Inventory inv, Page page, int rows, Filler filler) {
            super(type, id, inv, page.container, rows);
            this.page = page;
            this.filler = filler;
            this.size = rows * 9;
        }

        @Override
        public void clicked(int slot, int button, ClickType type, Player player) {
            if (!(player instanceof ServerPlayer sp)) return;
            if (slot >= 0 && slot < size && (type == ClickType.PICKUP || type == ClickType.QUICK_MOVE)) {
                Consumer<ServerPlayer> action = page.actions.get(slot);
                if (action != null) {
                    action.accept(sp);
                    if (sp.containerMenu == this) {
                        page.actions.clear();
                        page.container.clearContent();
                        filler.fill(page, sp);
                    }
                }
            }
            if (sp.containerMenu == this) sendAllDataToRemote();
        }

        @Override
        public ItemStack quickMoveStack(Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }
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

    public static void open(ServerPlayer player, String title, int rows, Filler filler) {
        int r = Math.max(1, Math.min(6, rows));
        player.openMenu(new SimpleMenuProvider((id, inv, pl) -> {
            Page page = new Page(r * 9);
            filler.fill(page, player);
            return new IconMenu(type(r), id, inv, page, r, filler);
        }, Component.literal(title)));
    }

    /** 0.113.0: a picture of a gun for the map and menus: TaCZ's M1911, or the crossbow without TaCZ. */
    public static ItemStack gunPicture() {
        net.minecraft.world.item.Item gun = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(new net.minecraft.resources.ResourceLocation("tacz", "modern_kinetic_gun"));
        if (gun == null || gun == net.minecraft.world.item.Items.AIR) return new ItemStack(net.minecraft.world.item.Items.CROSSBOW);
        ItemStack st = new ItemStack(gun);
        st.getOrCreateTag().putString("GunId", "tacz:m1911");
        return st;
    }

    public static ItemStack icon(ItemLike item, String name, String... lore) {
        return decorate(new ItemStack(item), name, lore);
    }

    public static ItemStack icon(String itemId, String name, String... lore) {
        ResourceLocation rl = ResourceLocation.tryParse(itemId == null ? "" : itemId);
        ItemLike item = rl != null && ForgeRegistries.ITEMS.containsKey(rl) ? ForgeRegistries.ITEMS.getValue(rl) : Items.PAPER;
        return icon(item, name, lore);
    }

    public static ItemStack decorate(ItemStack st, String name, String... lore) {
        st.setHoverName(Component.literal(name).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GOLD)));
        ListTag list = new ListTag();
        for (String line : lore) {
            if (line == null) continue;
            list.add(StringTag.valueOf(Component.Serializer.toJson(
                    Component.literal(line).withStyle(s -> s.withItalic(false).withColor(ChatFormatting.GRAY)))));
        }
        st.getOrCreateTagElement("display").put("Lore", list);
        st.getOrCreateTag().putInt("HideFlags", 127);
        return st;
    }

    public static void click(ServerPlayer p, boolean ok) {
        p.playNotifySound(ok ? SoundEvents.EXPERIENCE_ORB_PICKUP : SoundEvents.VILLAGER_NO, SoundSource.MASTER, 0.6F, ok ? 1.2F : 1.0F);
    }
}
