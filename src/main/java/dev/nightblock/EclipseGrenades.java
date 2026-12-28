package dev.nightblock;

import dev.nightblock.NbConfig.WonderDef;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.RegistryObject;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Eclipse grenades (0.163.0): one throw of an Eclipse weapon's trick, a cheap way to try it before buying the weapon.
 * Each is thrown like a Frag Grenade (it bounces, and goes off two seconds later), and then does what its weapon does,
 * at the place it lies, using that weapon's own effect and numbers from settings.wonders. Sold on the bench's Defences
 * page beside the Frag Grenades.
 */
final class EclipseGrenades {
    private EclipseGrenades() {}

    /** One kind: its item, the weapon it borrows from, and its two tooltip lines. */
    record Kind(String id, String wonder, String name, ChatFormatting color, String line1, String line2) {}

    static final List<Kind> KINDS = List.of(
            new Kind("stasis", "stasis", "Stasis Grenade", ChatFormatting.DARK_AQUA,
                    "Everything near where it goes off", "stands still until it is hurt."),
            new Kind("black_hole", "black_hole", "Black Hole Grenade", ChatFormatting.GOLD,
                    "A dark ball opens where it lies, drags", "the crowd in, and collapses on them."),
            new Kind("timekeeper", "timekeeper", "Timekeeper Grenade", ChatFormatting.GOLD,
                    "A clock on the ground: time runs", "slowly for every monster near it."),
            new Kind("bubble", "bubble_burster", "Bubble Grenade", ChatFormatting.AQUA,
                    "Bursts into bubbles that lift", "the monsters near it off their feet."),
            new Kind("storm", "storm_singer", "Storm Grenade", ChatFormatting.LIGHT_PURPLE,
                    "Lightning leaps from it to a monster,", "and on from monster to monster."),
            new Kind("garden", "reapers_garden", "Seed Grenade", ChatFormatting.DARK_GREEN,
                    "Hungry plants grow where it lies,", "and bite what comes near."),
            // 0.170.0: the last four
            new Kind("potato", "hot_potato", "Hot Potato Grenade", ChatFormatting.GOLD,
                    "A hot potato for the nearest monster.", "It jumps to whoever it bumps, and bursts."),
            new Kind("party", "block_party", "Block Party Grenade", ChatFormatting.LIGHT_PURPLE,
                    "Toy blocks stand up as a dancing wall,", "then burst one after another."),
            new Kind("strings", "marionette", "Marionette Grenade", ChatFormatting.GOLD,
                    "Hangs the monsters near it on strings:", "they cannot leave the spot."),
            new Kind("midas", "midas_touch", "Midas Grenade", ChatFormatting.YELLOW,
                    "A golden blast. What it kills turns", "to gold: shoot the statue to burst it."));

    static final Map<String, RegistryObject<Item>> ITEMS = new LinkedHashMap<>();

    static {
        for (Kind k : KINDS) ITEMS.put(k.id, ModContent.ITEMS.register("eclipse_grenade_" + k.id, () -> new Nade(k)));
    }

    /** Touch the class so the registrations above run. */
    static void init() {
    }

    static List<RegistryObject<Item>> all() {
        return new ArrayList<>(ITEMS.values());
    }

    public static class Nade extends Item {
        final Kind kind;

        Nade(Kind kind) {
            super(new Item.Properties().stacksTo(8).rarity(Rarity.UNCOMMON));
            this.kind = kind;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player p, InteractionHand hand) {
            ItemStack st = p.getItemInHand(hand);
            level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.7F, 0.5F);
            p.getCooldowns().addCooldown(this, 15);
            if (!level.isClientSide) {
                Grenades.Thrown t = new Grenades.Thrown(Grenades.THROWN.get(), p, level);
                t.setItem(st);
                t.shootFromRotation(p, p.getXRot(), p.getYRot(), -10.0F, 0.95F, 0.5F);
                level.addFreshEntity(t);
            }
            p.awardStat(Stats.ITEM_USED.get(this));
            if (!p.getAbilities().instabuild) st.shrink(1);
            return InteractionResultHolder.sidedSuccess(st, level.isClientSide);
        }

        @Override
        public void appendHoverText(ItemStack st, @Nullable Level level, List<Component> tip, TooltipFlag flag) {
            tip.add(Component.literal(kind.line1).withStyle(ChatFormatting.GRAY));
            tip.add(Component.literal(kind.line2).withStyle(ChatFormatting.GRAY));
            WonderDef w = Wonders.byId(kind.wonder);
            if (w != null) tip.add(Component.literal("The trick of the " + w.name + ".").withStyle(kind.color));
        }
    }

    /** The fuse has run out on a thrown grenade: true if it was an Eclipse one, which has now gone off. */
    static boolean burst(ServerLevel level, Grenades.Thrown t) {
        if (!(t.getItem().getItem() instanceof Nade n)) return false;
        Vec3 at = t.position();
        level.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y + 0.3, at.z, 30, 0.3, 0.3, 0.3, 0.15);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.AMETHYST_BLOCK_BREAK, SoundSource.PLAYERS, 1.0F, 0.6F);
        WonderDef gun = Wonders.byId(n.kind.wonder);
        if (!(t.getOwner() instanceof ServerPlayer p) || p.level() != level || gun == null) return true;   // a fizzle
        WonderDef w = NbConfig.GSON.fromJson(NbConfig.GSON.toJson(gun), WonderDef.class);
        NbConfig.Settings s = NbConfig.settings;
        double reach = s.eclipseGrenadeRadius;
        float damage = (float) (s.fragDamage + s.fragDamagePerNight * GameState.get(level).round);
        switch (n.kind.id) {
            case "stasis" -> WonderActs.stasisAt(p, w, at.add(0, 0.6, 0));
            case "black_hole" -> {
                w.seconds = Math.max(w.seconds, s.eclipseGrenadeHoleSeconds);
                WonderFinals.holeAt(p, w, at.add(0, 0.9, 0));
            }
            case "timekeeper" -> WonderWorks.clockAt(p, w, at);
            case "bubble" -> {
                w.seconds = Math.max(w.seconds, 3);
                Wonders.bubbleAt(p, w, at, reach);
            }
            case "storm" -> {
                w.jumps = Math.max(w.jumps, 5);
                Wonders.stormAt(p, w, at, reach + 2, damage);
            }
            case "garden" -> WonderTricks.gardenAt(p, w, at);
            case "potato" -> {
                List<Mob> near = near(level, at, reach, 1);
                if (!near.isEmpty()) WonderTricks.potatoOn(p, w, near.get(0));
            }
            case "party" -> WonderActs.partyAt(p, w, at, at.subtract(p.position()));
            case "strings" -> {
                for (Mob m : near(level, at, reach, Math.max(1, w.jumps))) WonderActs.stringsOn(p, w, m);
            }
            case "midas" -> {
                level.sendParticles(new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(1.0F, 0.8F, 0.2F), 1.6F), at.x, at.y + 0.5, at.z, 40, reach * 0.4, 0.4, reach * 0.4, 0);
                for (Mob m : near(level, at, reach, 99)) {
                    Wonders.strike(level, p, m, damage * (float) s.eclipseGrenadeMidasDamage);
                    if (!m.isAlive()) WonderFeats.midasOn(p, w, m);
                }
            }
            default -> { }
        }
        return true;
    }

    /** Wave monsters nearest a point, nearest first, at most n. */
    private static List<Mob> near(ServerLevel level, Vec3 at, double reach, int n) {
        List<Mob> l = new ArrayList<>();
        for (Mob m : Game.waveMobs(level)) if (m.isAlive() && m.distanceToSqr(at) < reach * reach) l.add(m);
        l.sort(java.util.Comparator.comparingDouble(m -> m.distanceToSqr(at)));
        return l.size() > n ? l.subList(0, n) : l;
    }

    /** A shop entry for each, for the bench's Defences page. */
    static List<NbConfig.ShopEntry> sales() {
        int[] cost = {25, 30, 20, 15, 20, 20, 20, 20, 25, 30}, night = {4, 5, 3, 2, 3, 3, 3, 3, 4, 5};
        List<NbConfig.ShopEntry> l = new ArrayList<>();
        for (int i = 0; i < KINDS.size(); i++) {
            Kind k = KINDS.get(i);
            NbConfig.ShopEntry e = new NbConfig.ShopEntry();
            e.name = k.name;
            e.desc = k.line1 + " " + k.line2 + " One throw of an Eclipse weapon's trick.";
            e.item = "nightblock:eclipse_grenade_" + k.id;
            e.count = 1;
            e.cost = cost[i];
            e.minNight = night[i];
            l.add(e);
        }
        return l;
    }
}
