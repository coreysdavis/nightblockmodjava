package dev.nightblock;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.List;
import java.util.Random;

/**
 * Talking to a shopkeeper (0.182.0: KeeperScreen): a short menu before the shop itself. Its wares, the plain things every
 * keeper has under the counter (tools, workbenches, some days dirt), a word with them, or leave.
 */
final class Talk {
    private Talk() {}

    static final int WARES = 0, SUPPLIES = 1, CHAT = 2;

    /** Server to client. open: put the menu up, else only bring one that is up to date. line: what it says now, or empty. */
    record View(boolean open, int keeper, String name, String place, String line, boolean wares) {
        static void write(View v, FriendlyByteBuf b) {
            b.writeBoolean(v.open);
            b.writeVarInt(v.keeper);
            b.writeUtf(v.name);
            b.writeUtf(v.place);
            b.writeUtf(v.line);
            b.writeBoolean(v.wares);
        }

        static View read(FriendlyByteBuf b) {
            return new View(b.readBoolean(), b.readVarInt(), b.readUtf(), b.readUtf(), b.readUtf(), b.readBoolean());
        }
    }

    /** Client to server: what was picked. (Leaving needs no word: nothing is kept open here.) */
    record Act(int keeper, int what) {
        static void write(Act a, FriendlyByteBuf b) {
            b.writeVarInt(a.keeper);
            b.writeByte(a.what);
        }

        static Act read(FriendlyByteBuf b) {
            return new Act(b.readVarInt(), b.readByte());
        }
    }

    /** "The Baker" for baker, baker_cemetery and so on. */
    static String name(String voice) {
        int cut = voice.indexOf('_');
        String n = cut < 0 ? voice : voice.substring(0, cut);
        return n.isEmpty() ? "The Peddler" : "The " + Character.toUpperCase(n.charAt(0)) + n.substring(1);
    }

    private static View view(ServerPlayer p, Keepers.Keeper k, boolean open, String line) {
        NbConfig.IslandDef d = Islands.selling(p, k.island);
        return new View(open, k.getId(), name(k.voice()), k.island, line, d != null && d.shop != null && !d.shop.isEmpty());
    }

    static void open(ServerPlayer p, Keepers.Keeper k) {
        Net.sendTalk(p, view(p, k, true, ""));
    }

    /**
     * A shop place has its counter closed off with unseen barriers up to the keeper's hat, and they catch every click meant
     * for the keeper: one on a barrier goes through to the keeper it was aimed at. True: it did.
     */
    static boolean through(ServerPlayer p, BlockPos pos) {
        if (!p.level().getBlockState(pos).is(Blocks.BARRIER)) return false;
        Vec3 eye = p.getEyePosition(), to = eye.add(p.getViewVector(1).scale(6));
        for (Keepers.Keeper k : p.level().getEntitiesOfClass(Keepers.Keeper.class, new AABB(pos).inflate(2.5))) {
            AABB b = k.getBoundingBox().inflate(0.35);
            if (!b.contains(eye) && b.clip(eye, to).isEmpty()) continue;
            k.interact(p, InteractionHand.MAIN_HAND);
            return true;
        }
        return false;
    }

    static void act(ServerPlayer p, Act a) {
        if (!p.isAlive() || p.isSpectator() || !(p.level().getEntity(a.keeper) instanceof Keepers.Keeper k) || k.distanceToSqr(p) > 64) return;
        NbConfig.IslandDef d = Islands.selling(p, k.island);
        if (k.shut() == Shutters.SHUT) {                 // it shut while they were choosing
            p.closeContainer();
            Shutters.tried(k, p, d);
            return;
        }
        switch (a.what) {
            case WARES -> {
                if (d == null) return;
                Menus.islandShop(p, d);
                k.serving(p);
            }
            case SUPPLIES -> {
                supplies(p, k.island);
                k.serving(p);
            }
            case CHAT -> Net.sendTalk(p, view(p, k, false, k.speak(p)));
            default -> { }
        }
    }

    // ---------------------------------------------------------------- under the counter

    /** Whether this keeper has dirt today: the same answer all day, for everybody. */
    static boolean dirtToday(ServerPlayer p, String island) {
        long seed = p.server.overworld().getSeed() * 31 + island.hashCode() * 7919L + GameState.get(p.server).round * 104729L;
        Random r = new Random(seed);
        r.nextInt();
        return r.nextDouble() < NbConfig.settings.keeperDirtChance;
    }

    private static void supplies(ServerPlayer player, String island) {
        Vend.open(player, Vend.SHOP, "Tools and Benches", "What every keeper has under the counter.", (stock, p) -> {
            NbConfig.Settings s = NbConfig.settings;
            sell(stock, island, new ItemStack(Items.WOODEN_PICKAXE), "Wooden Pickaxe", "Breaks stone, if you are patient.", s.keeperToolCost);
            sell(stock, island, new ItemStack(Items.WOODEN_AXE), "Wooden Axe", "For logs and planks.", s.keeperToolCost);
            sell(stock, island, new ItemStack(Items.WOODEN_SHOVEL), "Wooden Shovel", "For dirt, sand and gravel.", s.keeperToolCost);
            sell(stock, island, new ItemStack(Items.WOODEN_HOE), "Wooden Hoe", "Turns dirt into a field.", s.keeperToolCost);
            bench(stock, island, ModContent.ARSENAL_BENCH.get().asItem(), "Put it down at home to sell guns and buy helpers, traps and supplies.");
            bench(stock, island, ModContent.RELIC_SHRINE.get().asItem(), "Put it down at home to spend your stars.");
            NbConfig.IslandDef d = Islands.selling(p, island);
            boolean already = d != null && d.shop != null && d.shop.stream().anyMatch(e -> e != null && "minecraft:dirt".equals(e.item));
            if (!already && dirtToday(p, island)) sell(stock, island, new ItemStack(Items.DIRT, 16), "Dirt", "To build out your island. There may be none tomorrow.", s.keeperDirtCost);
        });
    }

    private static void bench(Vend.Stock stock, String island, Item it, String desc) {
        ItemStack st = new ItemStack(it);
        sell(stock, island, st, st.getHoverName().getString(), desc, NbConfig.settings.stationSpareCost);
    }

    private static void sell(Vend.Stock stock, String island, ItemStack what, String name, String desc, int cost) {
        stock.add(new Vend.Row(what, "", name, desc, "", cost, 0, ""), p -> {
            Keepers.Keeper k = Keepers.near(p, island);
            boolean ok = Game.pay(p, cost);
            if (ok) ItemHandlerHelper.giveItemToPlayer(p, what.copy());
            if (k != null) k.say(ok ? "yes" : "no", ok ? 0.8F : 0.9F);
            Gui.click(p, ok);
            return ok;
        }, null);
    }
}
