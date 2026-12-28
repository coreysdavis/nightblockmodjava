package dev.nightblock;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The tarot cards (0.171.0). Every tarotEvery nights, at dawn, a card is drawn for the whole team and comes up reversed: a
 * curse on everybody. It hangs beside the block at home, and anyone may feed it experience by day; what everybody gives
 * goes towards one price. Paid off, it turns upright: the curse is over and its blessing stays for the rest of the run. A card nobody
 * turned burns up at the next draw - unless the game is on Hard, where it stays and the curses pile up.
 *
 * No card changes what a gun does.
 */
final class Tarot {
    private Tarot() {}

    enum Card {
        HANGED_MAN("The Hanged Man", "Getting a friend up takes twice as long, and whoever gets up has only three hearts.",
                "Getting a friend up takes half as long. Everyone got a self-revive when it turned."),
        MOON("The Moon", "At night the lights go out, one by one. A click lights one again.",
                "Monsters standing in the light of a lamp or torch show through walls."),
        TOWER("The Tower", "Monsters pull barricades down twice as fast.",
                "The first time a barricade is torn open each night, it nails itself shut again."),
        HERMIT("The Hermit", "With no friend within 12 blocks of you, hits hurt a quarter more.",
                "At night, stand still for 3 seconds and monsters lose you for 10. Then it needs half a minute."),
        DEATH("Death", "Some of the dead get up once more.",
                "The first blow each night that would put you down leaves you on half a heart."),
        DEVIL("The Devil", "Everything you buy costs half a heart as well.",
                "The first 40 emeralds you spend each day come back to you."),
        PRIESTESS("The High Priestess", "Shots are heard: every 30 the team fires in a night bring one more monster.",
                "Killing with the knife heals half a heart."),
        CHARIOT("The Chariot", "Monsters are quicker on their feet.",
                "A kill makes you quicker for five seconds.");

        final String title, curse, blessing;

        Card(String title, String curse, String blessing) {
            this.title = title;
            this.curse = curse;
            this.blessing = blessing;
        }

        String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    static final Card[] ALL = Card.values();

    /** One that was drawn this run and has not burned. */
    static final class Drawn {
        final Card card;
        boolean upright;
        int paid, price;

        Drawn(Card card, int price) {
            this.card = card;
            this.price = price;
        }
    }

    static final RegistryObject<Item> ITEM = ModContent.ITEMS.register("tarot_card", () -> new Item(new Item.Properties().stacksTo(1)));
    static final RegistryObject<EntityType<Spread>> TYPE = ModMobs.ENTITIES.register("tarot_spread",
            () -> EntityType.Builder.<Spread>of(Spread::new, MobCategory.MISC).sized(1.1F, 1.9F).clientTrackingRange(10).updateInterval(20)
                    .fireImmune().noSave().build("nightblock:tarot_spread"));

    static void init() {}

    // ------------------------------------------------------------------ what is in force

    private static Drawn find(GameState gs, Card c) {
        for (Drawn d : gs.tarot) if (d.card == c) return d;
        return null;
    }

    static boolean cursed(GameState gs, Card c) {
        Drawn d = find(gs, c);
        return d != null && !d.upright;
    }

    static boolean blessed(GameState gs, Card c) {
        Drawn d = find(gs, c);
        return d != null && d.upright;
    }

    /** Whether a card nobody turned stays (Hard) instead of burning up. */
    static boolean stays(ServerLevel level) {
        String k = NbConfig.settings.tarotStays;
        return "always".equalsIgnoreCase(k) || !"never".equalsIgnoreCase(k) && level.getDifficulty() == Difficulty.HARD;
    }

    // ------------------------------------------------------------------ saved

    static void save(GameState gs, CompoundTag t) {
        ListTag l = new ListTag();
        for (Drawn d : gs.tarot) {
            CompoundTag c = new CompoundTag();
            c.putString("card", d.card.name());
            c.putBoolean("up", d.upright);
            c.putInt("paid", d.paid);
            c.putInt("price", d.price);
            l.add(c);
        }
        t.put("tarot", l);
        ListTag gone = new ListTag();
        for (Card c : gs.tarotGone) gone.add(net.minecraft.nbt.StringTag.valueOf(c.name()));
        t.put("tarotGone", gone);
        t.putInt("tarotShots", gs.tarotShots);
        t.putInt("tarotCalled", gs.tarotCalled);
    }

    private static Card card(String name) {
        for (Card c : ALL) if (c.name().equalsIgnoreCase(name)) return c;
        return null;
    }

    static void load(GameState gs, CompoundTag t) {
        ListTag l = t.getList("tarot", Tag.TAG_COMPOUND);
        for (int i = 0; i < l.size(); i++) {
            CompoundTag c = l.getCompound(i);
            Card k = card(c.getString("card"));
            if (k == null) continue;
            Drawn d = new Drawn(k, c.getInt("price"));
            d.upright = c.getBoolean("up");
            d.paid = c.getInt("paid");
            gs.tarot.add(d);
        }
        for (Tag x : t.getList("tarotGone", Tag.TAG_STRING)) {
            Card k = card(x.getAsString());
            if (k != null) gs.tarotGone.add(k);
        }
        gs.tarotShots = t.getInt("tarotShots");
        gs.tarotCalled = t.getInt("tarotCalled");
    }

    /** A new run: a full deck. */
    static void clear(ServerLevel level, GameState gs) {
        gs.tarot.clear();
        gs.tarotGone.clear();
        gs.tarotShots = 0;
        gs.tarotCalled = 0;
        forget();
        for (Spread s : level.getEntities(TYPE.get(), x -> true)) s.discard();
        sync(level, gs);
    }

    static void forget() {
        RISING.clear();
        MENDING.clear();
        MENDED.clear();
        STILL.clear();
    }

    // ------------------------------------------------------------------ drawing, paying, turning

    /** A night has been lived through (Game.completeRound). */
    static void dawn(ServerLevel level, GameState gs) {
        RISING.clear();
        int every = NbConfig.settings.tarotEvery;
        if (every > 0 && gs.round > 0 && gs.round % every == 0) draw(level, gs, null);
    }

    /** What the next tarotEvery nights' monsters are worth in experience, for the whole team, and tarotPrice of that. */
    private static int price(ServerLevel level, GameState gs) {
        NbConfig.Settings s = NbConfig.settings;
        int players = Math.max(1, level.getServer().getPlayerList().getPlayerCount());
        double kills = 0;
        for (int n = gs.round + 1; n <= gs.round + Math.max(1, s.tarotEvery); n++) kills += s.baseMobs + s.mobsPerRound * (n - 1);
        kills *= 1 + s.extraPlayerMult * (players - 1);
        double share = "full".equals(s.xpSharing) ? players : 1;
        return Math.max(20, (int) (Math.round(kills * 5 * share * s.tarotPrice / 5.0) * 5));
    }

    /** The next card (this one, when given): first whatever was left unturned burns, or stays on Hard. */
    static Drawn draw(ServerLevel level, GameState gs, Card want) {
        boolean stays = stays(level);
        if (!stays) for (Drawn d : new ArrayList<>(gs.tarot)) if (!d.upright) burn(level, gs, d);
        List<Card> deck = new ArrayList<>();
        for (Card c : ALL) if (!gs.tarotGone.contains(c) && find(gs, c) == null) deck.add(c);
        if (want != null) {
            gs.tarot.removeIf(d -> d.card == want);
            deck = List.of(want);
        }
        gs.setDirty();
        if (deck.isEmpty()) {
            sync(level, gs);
            return null;
        }
        Drawn d = new Drawn(deck.get(Game.RNG.nextInt(deck.size())), price(level, gs));
        gs.tarot.add(d);
        Spread s = spread(level, gs);
        if (s != null) {
            s.show(gs);
            level.playSound(null, s, SoundEvents.BOOK_PAGE_TURN, SoundSource.AMBIENT, 2.0F, 0.5F);
            Sfx.at(level, s.getX(), s.getY(), s.getZ(), "lamplighter_snuff", 1.0F, 0.6F);
        }
        Notices.all(level, Notices.card(ITEM.get(), ChatFormatting.RED, d.card.title + ", reversed", d.card.curse + " Feed it XP at home to turn it.",
                d.card.title + " has been drawn, reversed. " + d.card.curse + " Feed the card experience beside the block at home, by day, and it turns upright: \"" + d.card.blessing + "\" "
                        + (stays ? "On Hard it stays until you do." : "Unturned, it burns up at the next draw.")).danger());
        sync(level, gs);
        return d;
    }

    private static void burn(ServerLevel level, GameState gs, Drawn d) {
        gs.tarot.remove(d);
        gs.tarotGone.add(d.card);
        lifted(level, gs, d.card);
        gs.setDirty();
        Spread s = spread(level, gs);
        if (s != null) {
            level.sendParticles(ParticleTypes.FLAME, s.getX(), s.getY() + 0.9, s.getZ(), 40, 0.3, 0.6, 0.3, 0.03);
            level.sendParticles(ParticleTypes.LARGE_SMOKE, s.getX(), s.getY() + 1.2, s.getZ(), 20, 0.3, 0.5, 0.3, 0.02);
            level.playSound(null, s, SoundEvents.FIRECHARGE_USE, SoundSource.AMBIENT, 1.4F, 0.7F);
        }
        Notices.all(level, Notices.card(ITEM.get(), ChatFormatting.GRAY, d.card.title + " burned up", "Its curse is over. Its blessing is lost.", "").logOnly());
    }

    static void turn(ServerLevel level, GameState gs, Drawn d) {
        d.upright = true;
        d.paid = d.price;
        gs.setDirty();
        lifted(level, gs, d.card);
        if (d.card == Card.HANGED_MAN) for (GameState.RunPlayer rp : gs.players.values()) rp.selfRevives++;
        Spread s = spread(level, gs);
        if (s != null) {
            s.show(gs, d.card);
            level.sendParticles(ParticleTypes.END_ROD, s.getX(), s.getY() + 0.9, s.getZ(), 40, 0.4, 0.7, 0.4, 0.06);
            level.playSound(null, s, SoundEvents.BELL_RESONATE, SoundSource.AMBIENT, 2.0F, 1.0F);
            level.playSound(null, s, SoundEvents.BOOK_PAGE_TURN, SoundSource.AMBIENT, 2.0F, 0.8F);
        }
        Notices.all(level, Notices.card(ITEM.get(), ChatFormatting.GOLD, d.card.title + " turns upright", d.card.blessing,
                d.card.title + " stands upright for the rest of the run. " + d.card.blessing));
        sync(level, gs);
    }

    /** What a curse left behind goes with it. */
    private static void lifted(ServerLevel level, GameState gs, Card c) {
        if (c == Card.CHARIOT) for (Mob m : Game.waveMobs(level)) quicken(m, false);
        if (c == Card.DEATH) RISING.clear();
    }

    // ------------------------------------------------------------------ experience

    private static int needed(int level) {
        return level >= 30 ? 112 + (level - 30) * 9 : level >= 15 ? 37 + (level - 15) * 5 : 7 + level * 2;
    }

    /** All the points a player holds, going by the bar they see. */
    static int points(Player p) {
        int n = Math.round(p.experienceProgress * needed(p.experienceLevel));
        for (int i = 0; i < p.experienceLevel; i++) n += needed(i);
        return n;
    }

    /** What giving one level comes to: back to where the bar stood a level ago. */
    static int oneLevel(Player p) {
        int l = p.experienceLevel, all = points(p);
        if (l == 0) return all;
        int left = Math.round(p.experienceProgress * needed(l - 1));
        for (int i = 0; i < l - 1; i++) left += needed(i);
        return Math.max(1, all - left);
    }

    private static void take(ServerPlayer p, int n) {
        int left = Math.max(0, points(p) - n), l = 0;
        while (left >= needed(l)) left -= needed(l++);
        p.setExperienceLevels(l);
        p.setExperiencePoints(left);
    }

    /** Client -> server: feed that card one level, or as much as it still asks for. */
    record Give(byte card, boolean all) {
        void write(FriendlyByteBuf b) {
            b.writeByte(card).writeBoolean(all);
        }

        static Give read(FriendlyByteBuf b) {
            return new Give(b.readByte(), b.readBoolean());
        }
    }

    static void give(ServerPlayer p, Give g) {
        if (g.card < 0 || g.card >= ALL.length || p.isSpectator() || !p.isAlive() || p.level().dimension() != Level.OVERWORLD) return;
        ServerLevel level = p.server.overworld();
        GameState gs = GameState.get(level);
        Drawn d = find(gs, ALL[g.card]);
        Spread s = spread(level, gs);
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (d == null || d.upright || gs.roundActive || s == null || s.distanceToSqr(p) > 100 || rp == null || rp.downed) {
            Gui.click(p, false);
            return;
        }
        int have = points(p), n = Math.min(d.price - d.paid, p.isCreative() ? d.price : g.all ? have : oneLevel(p));
        if (n <= 0) {
            Gui.click(p, false);
            return;
        }
        if (!p.isCreative()) take(p, n);
        d.paid += n;
        gs.setDirty();
        level.playSound(null, s, SoundEvents.SOUL_ESCAPE, SoundSource.AMBIENT, 2.5F, 0.7F + 0.6F * d.paid / Math.max(1, d.price));
        level.sendParticles(ParticleTypes.ENCHANT, s.getX(), s.getY() + 1.4, s.getZ(), 30, 0.5, 0.5, 0.5, 0.6);
        if (d.paid >= d.price) turn(level, gs, d);
        else sync(level, gs);
    }

    // ------------------------------------------------------------------ told to the players

    record Entry(byte card, boolean upright, int paid, int price) {}

    /** Server -> client: every card there is; open: show the screen. */
    record View(boolean open, boolean stays, boolean night, short round, short next, List<Entry> cards) {
        void write(FriendlyByteBuf b) {
            b.writeBoolean(open).writeBoolean(stays).writeBoolean(night).writeShort(round).writeShort(next);
            b.writeCollection(cards, (o, e) -> {
                o.writeByte(e.card).writeBoolean(e.upright);
                o.writeVarInt(e.paid);
                o.writeVarInt(e.price);
            });
        }

        static View read(FriendlyByteBuf b) {
            return new View(b.readBoolean(), b.readBoolean(), b.readBoolean(), b.readShort(), b.readShort(),
                    b.readList(o -> new Entry(o.readByte(), o.readBoolean(), o.readVarInt(), o.readVarInt())));
        }
    }

    private static View view(ServerLevel level, GameState gs, boolean open) {
        List<Entry> l = new ArrayList<>();
        for (Drawn d : gs.tarot) l.add(new Entry((byte) d.card.ordinal(), d.upright, d.paid, d.price));
        int every = Math.max(1, NbConfig.settings.tarotEvery);
        return new View(open, stays(level), gs.roundActive, (short) gs.round, (short) ((gs.round / every + 1) * every), l);
    }

    static void sync(ServerLevel level, GameState gs) {
        View v = view(level, gs, false);
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) Net.sendTarot(p, v);
    }

    static void onLogin(ServerPlayer p) {
        ServerLevel level = p.server.overworld();
        Net.sendTarot(p, view(level, GameState.get(level), false));
    }

    // ------------------------------------------------------------------ the curses and blessings

    /** Something the Death card gets up again. */
    private record Riser(EntityType<?> type, CompoundTag tag, BlockPos at, long when) {}

    private static final List<Riser> RISING = new ArrayList<>();
    /** Barricades that nail themselves shut: when, and which have done it this night. */
    private static final Map<String, Long> MENDING = new HashMap<>();
    private static final java.util.Set<String> MENDED = new java.util.HashSet<>();
    private static final UUID QUICK = UUID.fromString("5d0c2a1e-6a55-4b0e-9a3e-7f1f6a1b7c41");

    /** The night is not over while somebody is still getting up. */
    static boolean rising() {
        return !RISING.isEmpty();
    }

    static void dusk(ServerLevel level, GameState gs) {
        MENDING.clear();
        MENDED.clear();
        RISING.clear();
        gs.tarotShots = 0;
        gs.tarotCalled = 0;
    }

    static void tick(ServerLevel level, GameState gs) {
        long now = level.getGameTime();
        if (now % 20 == 0) {
            Spread s = gs.tarot.isEmpty() ? null : spread(level, gs);
            if (s != null) s.settle(level, gs);
            if (gs.tarot.isEmpty()) for (Spread x : level.getEntities(TYPE.get(), x -> true)) x.discard();
        }
        if (!gs.roundActive) {
            STILL.clear();
            return;
        }
        for (Iterator<Riser> it = RISING.iterator(); it.hasNext(); ) {
            Riser r = it.next();
            if (now % 5 == 0) level.sendParticles(ParticleTypes.SOUL, r.at.getX() + 0.5, r.at.getY() + 0.2, r.at.getZ() + 0.5, 2, 0.3, 0.1, 0.3, 0.02);
            if (now < r.when) continue;
            it.remove();
            Choir.stand(level, r.type, r.tag, r.at, NbConfig.settings.tarotRiseHealth);
            level.playSound(null, r.at, SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.HOSTILE, 0.5F, 0.6F);
        }
        if (cursed(gs, Card.MOON) && now % Math.max(20, NbConfig.settings.tarotMoonTicks) == 0) snuffOne(level, gs);
        if (blessed(gs, Card.HERMIT)) for (ServerPlayer p : level.players()) still(p, now);
        else STILL.clear();
        if (now % 10 != 0) return;
        boolean quick = cursed(gs, Card.CHARIOT), lit = blessed(gs, Card.MOON);
        if (quick || lit) for (Mob m : Game.waveMobs(level)) {
            if (quick && !m.getPersistentData().getBoolean(Game.BOSS)) quicken(m, true);
            if (lit && level.getBrightness(LightLayer.BLOCK, m.blockPosition()) >= 8) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 25, 0, false, false));
        }
    }

    private static void quicken(Mob m, boolean on) {
        AttributeInstance a = m.getAttribute(Attributes.MOVEMENT_SPEED);
        if (a == null) return;
        if (!on) a.removeModifier(QUICK);
        else if (a.getModifier(QUICK) == null) a.addTransientModifier(new AttributeModifier(QUICK, "Chariot, reversed", NbConfig.settings.tarotChariotSpeed, AttributeModifier.Operation.MULTIPLY_BASE));
    }

    /** The Moon: one light somewhere about a player goes out. */
    private static void snuffOne(ServerLevel level, GameState gs) {
        List<ServerPlayer> l = Game.targets(level, gs);
        if (l.isEmpty()) return;
        BlockPos c = l.get(Game.RNG.nextInt(l.size())).blockPosition();
        List<BlockPos> lights = new ArrayList<>();
        for (BlockPos p : BlockPos.betweenClosed(c.offset(-20, -6, -20), c.offset(20, 8, 20)))
            if (level.getBlockState(p).getLightEmission(level, p) >= 9) lights.add(p.immutable());
        java.util.Collections.shuffle(lights, Game.RNG);
        for (BlockPos p : lights) if (Lamplighter.snuff(level, gs, p)) {
            Sfx.at(level, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, "lamplighter_snuff", 0.9F, 1.1F);
            return;
        }
    }

    /** Lights that were put out stay out for as long as the Moon is reversed and it is night. */
    static boolean dark(GameState gs) {
        return gs.roundActive && cursed(gs, Card.MOON);
    }

    /** Death: does this one get up again? */
    static void fallen(ServerLevel level, GameState gs, Mob m, DamageSource src) {
        if (!gs.roundActive || Game.purging || !cursed(gs, Card.DEATH) || Choir.sung(m) || !Choir.canRise(m)) return;
        if (src.is(DamageTypes.FELL_OUT_OF_WORLD) || src.is(DamageTypes.GENERIC_KILL)) return;
        if (Game.RNG.nextDouble() >= NbConfig.settings.tarotRiseChance) return;
        BlockPos at = Choir.ground(level, m.blockPosition());
        if (at == null || HallowLamp.covers(gs, at)) return;
        RISING.add(new Riser(m.getType(), Choir.remains(m), at, level.getGameTime() + 60));
    }

    /** A player killed a night monster. */
    static void killed(ServerPlayer p) {
        GameState gs = GameState.get(p.server);
        if (gs.tarot.isEmpty()) return;
        if (Melee.striking && blessed(gs, Card.PRIESTESS)) p.heal(1);
        if (blessed(gs, Card.CHARIOT)) p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 100, 0, false, false));
    }

    /** A gun went off. */
    static void shot(ServerPlayer p) {
        GameState gs = GameState.get(p.server);
        if (!gs.roundActive || !cursed(gs, Card.PRIESTESS)) return;
        if (++gs.tarotShots % Math.max(1, NbConfig.settings.tarotShots) != 0 || gs.tarotCalled >= Math.max(1, gs.roundTotal * NbConfig.settings.tarotShotShare)) return;
        gs.tarotCalled++;
        gs.toSpawn++;
        gs.setDirty();
        p.serverLevel().playSound(null, p, SoundEvents.SCULK_SHRIEKER_SHRIEK, SoundSource.HOSTILE, 0.5F, 0.6F);
    }

    static float taken(ServerPlayer p) {
        GameState gs = GameState.get(p.server);
        if (!cursed(gs, Card.HERMIT)) return 1;
        for (ServerPlayer o : p.serverLevel().players()) if (o != p && !o.isSpectator() && o.isAlive() && o.distanceToSqr(p) <= 144) return 1;
        return 1.25F;
    }

    /** Death, upright: this blow leaves them standing. */
    static boolean spared(ServerPlayer p, GameState gs) {
        GameState.RunPlayer rp = gs.players.get(p.getUUID());
        if (rp == null || !gs.roundActive || !blessed(gs, Card.DEATH) || rp.sparedNight == gs.round + 1) return false;
        rp.sparedNight = gs.round + 1;
        gs.setDirty();
        p.setHealth(1);
        p.clearFire();
        p.resetFallDistance();
        Game.invuln(p, 40);
        p.serverLevel().sendParticles(ParticleTypes.SOUL, p.getX(), p.getY() + 1, p.getZ(), 30, 0.4, 0.7, 0.4, 0.05);
        p.serverLevel().playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.7F, 0.6F);
        Game.tell(p, "Death looks away. Not twice tonight.", ChatFormatting.GOLD);
        return true;
    }

    /** They have just paid that many emeralds. */
    static void paid(ServerPlayer p, int cost) {
        GameState gs = GameState.get(p.server);
        if (cursed(gs, Card.DEVIL)) {
            if (p.getHealth() > 1) p.setHealth(Math.max(1, p.getHealth() - 1));
            p.serverLevel().sendParticles(ParticleTypes.DAMAGE_INDICATOR, p.getX(), p.getY() + 1.2, p.getZ(), 2, 0.2, 0.2, 0.2, 0.1);
            p.playNotifySound(SoundEvents.PLAYER_HURT_SWEET_BERRY_BUSH, SoundSource.PLAYERS, 0.8F, 0.8F);
        } else if (blessed(gs, Card.DEVIL)) {
            GameState.RunPlayer rp = gs.player(p.getUUID());
            int day = gs.round + 1;
            if (rp.devilDay != day) {
                rp.devilDay = day;
                rp.devilBack = 0;
            }
            int back = Math.min(cost, NbConfig.settings.tarotDevilBack - rp.devilBack);
            if (back <= 0) return;
            rp.devilBack += back;
            gs.setDirty();
            ItemHandlerHelper.giveItemToPlayer(p, new ItemStack(Items.EMERALD, back));
            Game.tell(p, "The Devil pays you back " + back + ".", ChatFormatting.GOLD);
        }
    }

    /** A barricade has just been torn open (Gates.tear). */
    static void torn(ServerLevel level, GameState gs, String arm) {
        if (blessed(gs, Card.TOWER) && MENDED.add(arm)) MENDING.put(arm, level.getGameTime() + 60);
    }

    /** Those whose time has come and that nothing stands in: Gates nails them shut. */
    static void mend(ServerLevel level, java.util.function.Predicate<String> shut) {
        if (!MENDING.isEmpty()) MENDING.entrySet().removeIf(e -> level.getGameTime() >= e.getValue() && shut.test(e.getKey()));
    }

    // The Hermit, upright.

    private static final class Stood {
        Vec3 at;
        long since, until, rest;
    }

    private static final Map<UUID, Stood> STILL = new HashMap<>();
    private static final int STILL_TICKS = 60, UNSEEN_TICKS = 200, REST_TICKS = 600;

    private static void still(ServerPlayer p, long now) {
        Stood s = STILL.computeIfAbsent(p.getUUID(), k -> new Stood());
        if (s.at == null || s.at.distanceToSqr(p.position()) > 0.01) {
            if (s.until > 0) seen(p, s, now, "You moved.");
            s.at = p.position();
            s.since = now;
            return;
        }
        if (s.until > 0) {
            if (now >= s.until) seen(p, s, now, "They have found you.");
            else if (now % 5 == 0) for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(64), x -> x.getTarget() == p && !Wares.big(x))) m.setTarget(null);
        } else if (now >= s.rest && now - s.since >= STILL_TICKS && p.isAlive() && !p.isSpectator()) {
            s.until = now + UNSEEN_TICKS;
            Game.tell(p, "They have lost you. Keep still.", ChatFormatting.GOLD);
        }
    }

    private static void seen(ServerPlayer p, Stood s, long now, String why) {
        s.until = 0;
        s.rest = now + REST_TICKS;
        Game.tell(p, why, ChatFormatting.GRAY);
    }

    /** They shot or struck. */
    static void stirred(ServerPlayer p) {
        Stood s = STILL.get(p.getUUID());
        if (s == null) return;
        long now = p.level().getGameTime();
        if (s.until > 0) seen(p, s, now, "They heard you.");
        s.since = now;
    }

    static boolean hidden(ServerPlayer p) {
        Stood s = STILL.get(p.getUUID());
        return s != null && s.until > p.level().getGameTime();
    }

    static boolean anyHidden() {
        for (Stood s : STILL.values()) if (s.until > 0) return true;
        return false;
    }

    // ------------------------------------------------------------------ the cards at home

    /** The one there is, made if there is none (never saved with the world); null while home is not loaded. */
    static Spread spread(ServerLevel level, GameState gs) {
        if (!level.isLoaded(gs.origin)) return null;
        Spread keep = null;
        for (Spread s : level.getEntities(TYPE.get(), Entity::isAlive)) {
            if (keep == null && s.distanceToSqr(Vec3.atCenterOf(gs.origin)) < 400) keep = s;
            else s.discard();
        }
        if (keep != null) return keep;
        Spread s = TYPE.get().create(level);
        if (s == null) return null;
        Vec3 at = place(level, gs, null);
        s.moveTo(at.x, at.y, at.z, 0, 0);
        s.show(gs);
        return level.addFreshEntity(s) ? s : null;
    }

    /** Off a corner of the block, where nothing has been built; the balloon comes down off its sides. */
    private static Vec3 place(ServerLevel level, GameState gs, Vec3 now) {
        BlockPos o = gs.origin;
        for (int up = 0; up < 6; up++) for (int[] c : new int[][]{{1, 1}, {-1, 1}, {-1, -1}, {1, -1}}) {
            Vec3 at = new Vec3(o.getX() + 0.5 + c[0] * 1.9, o.getY() + 1.25 + up, o.getZ() + 0.5 + c[1] * 1.9);
            if (level.noCollision(new AABB(at.x - 0.55, at.y, at.z - 0.55, at.x + 0.55, at.y + 1.9, at.z + 0.55))) return at;
        }
        return now != null ? now : new Vec3(o.getX() + 2.4, o.getY() + 7, o.getZ() + 2.4);
    }

    static final class Spread extends Entity {
        /** Two bits for each card: 0 not there, 1 reversed, 2 upright. */
        private static final EntityDataAccessor<Integer> CARDS = SynchedEntityData.defineId(Spread.class, EntityDataSerializers.INT);
        /** The big one. */
        private static final EntityDataAccessor<Byte> FRONT = SynchedEntityData.defineId(Spread.class, EntityDataSerializers.BYTE);
        /** Out of the way of the guns while it is night. */
        private static final EntityDataAccessor<Boolean> AWAY = SynchedEntityData.defineId(Spread.class, EntityDataSerializers.BOOLEAN);

        /** For the picture: which one was in front, how long it has been, how far it has turned, how high it hangs. */
        int shown = -1;
        float in, inO, roll, rollO, lift, liftO;

        Spread(EntityType<? extends Spread> type, Level level) {
            super(type, level);
            noPhysics = true;
            setNoGravity(true);
        }

        @Override
        protected void defineSynchedData() {
            entityData.define(CARDS, 0);
            entityData.define(FRONT, (byte) 0);
            entityData.define(AWAY, false);
        }

        /** 0 not there, 1 reversed, 2 upright. */
        int state(int card) {
            return entityData.get(CARDS) >> card * 2 & 3;
        }

        int front() {
            return entityData.get(FRONT);
        }

        boolean away() {
            return entityData.get(AWAY);
        }

        /** The newest that still wants turning, or the newest of all. */
        void show(GameState gs) {
            Card front = null;
            for (Drawn d : gs.tarot) if (!d.upright) front = d.card;
            if (front == null && !gs.tarot.isEmpty()) front = gs.tarot.get(gs.tarot.size() - 1).card;
            show(gs, front);
        }

        void show(GameState gs, Card front) {
            int all = 0;
            for (Drawn d : gs.tarot) all |= (d.upright ? 2 : 1) << d.card.ordinal() * 2;
            entityData.set(CARDS, all);
            entityData.set(FRONT, (byte) (front == null ? 0 : front.ordinal()));
        }

        /** Once a second. */
        void settle(ServerLevel level, GameState gs) {
            entityData.set(AWAY, gs.roundActive);
            if (state(front()) != 2 || level.getGameTime() % 100 == 0) show(gs);
            if (!level.noCollision(this, getBoundingBox().deflate(0.05))) {
                Vec3 at = place(level, gs, position());
                moveTo(at.x, at.y, at.z);
            }
        }

        @Override
        public void tick() {
            super.tick();
            if (!level().isClientSide) return;
            inO = in;
            rollO = roll;
            liftO = lift;
            int f = front();
            boolean up = state(f) == 2;
            if (shown != f) {
                shown = f;
                in = inO = 0;
                roll = rollO = up ? 0 : 1;
            }
            in = Math.min(1, in + 1 / 24F);
            roll = up ? Math.max(0, roll - 1 / 36F) : 1;
            lift += ((away() ? 1 : 0) - lift) * 0.06F;
            if (!up && random.nextInt(6) == 0 && !away())
                level().addParticle(ParticleTypes.SMOKE, getX() + (random.nextDouble() - 0.5) * 0.8, getY() + random.nextDouble() * 1.5, getZ() + (random.nextDouble() - 0.5) * 0.8, 0, 0.01, 0);
        }

        @Override
        public InteractionResult interact(Player player, InteractionHand hand) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (player instanceof ServerPlayer p && level() instanceof ServerLevel level) Net.sendTarot(p, view(level, GameState.get(level), true));
            return InteractionResult.sidedSuccess(level().isClientSide);
        }

        @Override
        public boolean isPickable() {
            return !away();
        }

        @Override
        public boolean isPushable() {
            return false;
        }

        @Override
        public boolean skipAttackInteraction(Entity attacker) {
            return true;
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            return false;
        }

        @Override
        public AABB getBoundingBoxForCulling() {
            return getBoundingBox().inflate(1.5, 6, 1.5);
        }

        @Override
        public boolean shouldRenderAtSqrDistance(double distSq) {
            return distSq < 96 * 96;
        }

        @Override
        protected void readAdditionalSaveData(CompoundTag t) {}

        @Override
        protected void addAdditionalSaveData(CompoundTag t) {}

        @Override
        public Packet<ClientGamePacketListener> getAddEntityPacket() {
            return new ClientboundAddEntityPacket(this);
        }
    }

    // ------------------------------------------------------------------ for checking (/nb tarot)

    static String debug(ServerLevel level, GameState gs, String what, String name) {
        Card c = card(name);
        Drawn d = c == null ? null : find(gs, c);
        switch (what) {
            case "draw" -> {
                Drawn n = draw(level, gs, c);
                return n == null ? "No card left in the deck." : n.card.title + " drawn, " + n.price + " points.";
            }
            case "turn" -> {
                if (d == null || d.upright) return "Not there, or upright already.";
                turn(level, gs, d);
                return d.card.title + " turned.";
            }
            case "clear" -> {
                clear(level, gs);
                return "A full deck again.";
            }
            default -> {
                StringBuilder b = new StringBuilder("Tarot:");
                for (Drawn x : gs.tarot) b.append(' ').append(x.card.id()).append(x.upright ? " upright;" : " reversed " + x.paid + "/" + x.price + ";");
                return b + " burned " + gs.tarotGone + ", shots " + gs.tarotShots + ", called " + gs.tarotCalled + ", rising " + RISING.size();
            }
        }
    }
}
