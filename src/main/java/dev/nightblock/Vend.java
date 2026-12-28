package dev.nightblock;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

/**
 * The vending screen (0.156.0: VendScreen): every shop with a choice of things. A row of them along the top, the one you
 * picked turning beneath in the grip of whatever works the machine, and one big button. The server works out every line
 * and does every deal; the screen shows what it was sent and says what was pressed.
 */
final class Vend {
    private Vend() {}

    /** Whose colours it wears. */
    static final int SHOP = 0, SHRINE = 1, BALLOON = 2;
    static final int EMERALDS = 0, STARS = 1, CLOSE = 2;

    /**
     * One thing. entity: a helper, shown as itself (else empty). cost: emeralds, 0 when it cannot be had for them; stars the
     * same. no: why it cannot be had now (empty: it can, money aside). note: what is worth knowing in a few words.
     */
    record Row(ItemStack icon, String entity, String name, String desc, String note, int cost, int stars, String no) {
        void write(FriendlyByteBuf b) {
            b.writeItem(icon);
            b.writeUtf(entity);
            b.writeUtf(name);
            b.writeUtf(desc);
            b.writeUtf(note);
            b.writeVarInt(cost);
            b.writeVarInt(stars);
            b.writeUtf(no);
        }

        static Row read(FriendlyByteBuf b) {
            return new Row(b.readItem(), b.readUtf(), b.readUtf(), b.readUtf(), b.readUtf(), b.readVarInt(), b.readVarInt(), b.readUtf());
        }
    }

    /** Server to client. open: put the screen up, else only bring it up to date. got: the line just bought, or -1. */
    record View(boolean open, int serial, int style, String title, String blurb, int emeralds, int stars, int got, List<Row> rows) {
        static void write(View v, FriendlyByteBuf b) {
            b.writeBoolean(v.open);
            b.writeVarInt(v.serial);
            b.writeByte(v.style);
            b.writeUtf(v.title);
            b.writeUtf(v.blurb);
            b.writeVarInt(v.emeralds);
            b.writeVarInt(v.stars);
            b.writeVarInt(v.got + 1);
            b.writeCollection(v.rows, (o, r) -> r.write(o));
        }

        static View read(FriendlyByteBuf b) {
            return new View(b.readBoolean(), b.readVarInt(), b.readByte(), b.readUtf(), b.readUtf(), b.readVarInt(), b.readVarInt(), b.readVarInt() - 1, b.readList(Row::read));
        }
    }

    /** Client to server: the button under one line, or that the screen is shut. */
    record Act(int serial, int what, int index, String name) {
        static void write(Act a, FriendlyByteBuf b) {
            b.writeVarInt(a.serial);
            b.writeByte(a.what);
            b.writeVarInt(a.index);
            b.writeUtf(a.name);
        }

        static Act read(FriendlyByteBuf b) {
            return new Act(b.readVarInt(), b.readByte(), b.readVarInt(), b.readUtf());
        }
    }

    /** What is in the machine. Each deal pays, hands over and says whether it came off. */
    static final class Stock {
        final List<Row> rows = new ArrayList<>();
        private final List<List<Predicate<ServerPlayer>>> deals = new ArrayList<>();

        void add(Row r, Predicate<ServerPlayer> emeralds, Predicate<ServerPlayer> stars) {
            rows.add(r);
            List<Predicate<ServerPlayer>> l = new ArrayList<>();
            l.add(emeralds);
            l.add(stars);
            deals.add(l);
        }
    }

    private record Open(int serial, int style, String title, String blurb, Vec3 at, BiConsumer<Stock, ServerPlayer> filler) {}

    private static final Map<UUID, Open> OPEN = new HashMap<>();
    private static int serials;

    static void open(ServerPlayer p, int style, String title, String blurb, BiConsumer<Stock, ServerPlayer> filler) {
        p.closeContainer();
        Open o = new Open(++serials, style, title, blurb == null ? "" : blurb, p.position(), filler);
        OPEN.put(p.getUUID(), o);
        Stock s = new Stock();
        filler.accept(s, p);
        send(p, o, s, true, -1);
    }

    private static void send(ServerPlayer p, Open o, Stock s, boolean open, int got) {
        Net.sendVend(p, new View(open, o.serial, o.style, o.title, o.blurb, Game.emeralds(p), Profiles.get(p).shards, got, s.rows));
    }

    /** Is somebody at one now? (A keeper says goodbye when they leave.) */
    static boolean busy(net.minecraft.world.entity.player.Player p) {
        return OPEN.containsKey(p.getUUID());
    }

    static void forget(UUID id) {
        OPEN.remove(id);
    }

    static void act(ServerPlayer p, Act a) {
        Open o = OPEN.get(p.getUUID());
        if (o == null || o.serial != a.serial) return;
        if (a.what == CLOSE) {
            forget(p.getUUID());
            return;
        }
        if (!p.isAlive() || p.isSpectator() || o.at.distanceToSqr(p.position()) > 64) return;
        Stock s = new Stock();
        o.filler.accept(s, p);
        boolean ok = false;
        if (a.index >= 0 && a.index < s.rows.size() && (a.what == EMERALDS || a.what == STARS)) {
            Row r = s.rows.get(a.index);
            Predicate<ServerPlayer> deal = s.deals.get(a.index).get(a.what);
            // The list may have changed since it was drawn: only what was pressed is sold.
            if (r.name.equals(a.name) && r.no.isEmpty() && deal != null) ok = deal.test(p);
        }
        s = new Stock();
        o.filler.accept(s, p);
        send(p, o, s, false, ok ? a.index : -1);
    }
}
