package dev.nightblock;

import dev.nightblock.Profiles.Profile;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Prestige (0.142.0). Every star a player earns also counts towards the next prestige; at prestigeStars of them they may
 * choose one thing to wear at the Relic Shrine, and the count goes down by that much. The stars themselves and all that
 * was bought with them stay. What is worn is for the eye alone. One of each slot can be worn at a time.
 */
final class Looks {
    private Looks() {}

    enum Slot {
        HAT("Hat"), CAPE("Cape"), TRAIL("Footsteps"), GLOW("Weapon glow"), OUTFIT("Outfit");

        final String title;

        Slot(String title) {
            this.title = title;
        }
    }

    enum Look {
        HEN(Slot.HAT, "Broody Hen", "She sits on your head and will not be moved."),
        CANDLES(Slot.HAT, "Candle Crown", "Five candles that never burn down."),
        EARS(Slot.HAT, "Bat Ears", "All the better to hear them coming."),
        MOON(Slot.HAT, "Little Moon", "It follows you, day and night."),
        SACK_MASK(Slot.HAT, "Sack Mask", "Two holes cut with a knife. Somebody wore it before you."),
        PORCELAIN(Slot.HAT, "Porcelain Face", "A doll's face, cracked from the brow to the chin. It smiles."),
        DEER_SKULL(Slot.HAT, "Deer Skull", "Antlers and all. Whatever it was, it is not a deer now."),
        GAS_MASK(Slot.HAT, "Rusted Gas Mask", "The filter has not been changed in a long time."),
        NAIL_CROWN(Slot.HAT, "Crown of Nails", "Driven through a band of iron. Points out, mostly."),
        BANDAGES(Slot.HAT, "Bandage Wrap", "Wound round and round. One eye left to look out of."),
        STEEL_HELMET(Slot.HAT, "Steel Helmet", "Dented, scratched, and the strap still holds."),
        BERET(Slot.HAT, "Beret", "Worn at an angle. Nobody has asked why."),
        NVG(Slot.HAT, "Night-Vision Mount", "A helmet and a pair of tubes. The batteries died long ago."),
        HOCKEY(Slot.HAT, "Hockey Mask", "Scuffed and cracked, with holes to breathe through."),
        BANDANA(Slot.HAT, "Face Bandana", "Pulled up over the nose against the smell."),
        BALL_CAP(Slot.HAT, "Bloodied Ball Cap", "The peak is stiff with something dark."),
        SKY(Slot.CAPE, "Night Sky Cape", "A piece of a clear night, hemmed in gold."),
        EMBER(Slot.CAPE, "Ember Cape", "Its edge is still burning."),
        MOTH(Slot.CAPE, "Moth Wings", "They flutter, but they do not fly."),
        STARDUST(Slot.TRAIL, "Stardust", "Gold and violet dust where you walk."),
        PETALS(Slot.TRAIL, "Petals", "Blossom falls behind you."),
        NOTES(Slot.TRAIL, "Little Tunes", "Every step a note. Nobody hears it."),
        SPARKS(Slot.TRAIL, "Sparks", "Your heels strike sparks. They burn nothing."),
        GHOSTLIGHT(Slot.GLOW, "Ghostlight", "Pale green wisps curl off whatever you hold."),
        EMBERLIGHT(Slot.GLOW, "Emberlight", "Embers drift up from whatever you hold."),
        STARLIGHT(Slot.GLOW, "Starlight", "Violet motes twinkle round whatever you hold."),
        GRAVEKEEPER(Slot.OUTFIT, "Gravekeeper's Coat", "A long coat, a wide hat, and a lantern that never goes out."),
        STARGAZER(Slot.OUTFIT, "Stargazer Robe", "The stars on it are real, or so they say. They twinkle."),
        PUMPKIN(Slot.OUTFIT, "Pumpkin Knight", "The biggest pumpkin of the patch, with you in it. The candle inside is lit."),
        WEREWOLF(Slot.OUTFIT, "Little Werewolf", "Fur all over, a wolf's head for a hood, and long claws."),
        DRAGON(Slot.OUTFIT, "Little Dragon", "Too small to fly. The fire in its belly is lit."),
        SKELETON(Slot.OUTFIT, "Skeleton Pajamas", "The bones glow. One button is undone."),
        FAIRY(Slot.OUTFIT, "Moth Fairy", "Wide wings, soft fluff, and a dress of gauze."),
        KNIGHT(Slot.OUTFIT, "Night Knight", "Black plate, with moonlight in the seams."),
        BUTCHER(Slot.OUTFIT, "Butcher's Apron", "Leather that will not come clean, rubber boots, a hook and a cleaver. Best with the Sack Mask."),
        HANGED(Slot.OUTFIT, "The Hanged", "A burlap smock and a frayed rope. The hands have gone grey. Best with the Sack Mask."),
        DROWNED(Slot.OUTFIT, "The Drowned", "Pale, waterlogged, wound with weed. It drips wherever it goes. Best with the Porcelain Face."),
        FLAYED(Slot.OUTFIT, "The Flayed", "Skin stitched back over the muscle, mostly. The staples hold. Best with the Crown of Nails."),
        CULTIST(Slot.OUTFIT, "The Cult Robe", "A deep hood, old wax, red thread. Nobody sees the face. Best with the Deer Skull."),
        SCARECROW(Slot.OUTFIT, "The Sack Scarecrow", "Patched burlap, straw at the cuffs, a grin sewn on the sack. Best with the Sack Mask."),
        RIFLEMAN(Slot.OUTFIT, "Trench Coat Rifleman", "A greatcoat caked to the knee, puttees, a dish of a helmet, a gas-mask bag. Best with the Rusted Gas Mask."),
        RAIDER(Slot.OUTFIT, "Night Raider", "Dark fatigues, a blackened face, a watch cap, a knife worn on the chest. Best with the Night-Vision Mount."),
        SAPPER(Slot.OUTFIT, "Sapper", "A blast apron, a padded collar, wire and tools. Walk where they walk. Best with the Rusted Gas Mask."),
        MEDIC(Slot.OUTFIT, "Field Medic", "An armband, a smock over the fatigues, never clean, and pouches of bandages. Best with the Steel Helmet."),
        RANGER(Slot.OUTFIT, "Mountain Ranger", "A fur-lined parka, goggles up on the brow, a coil of rope."),
        PARATROOPER(Slot.OUTFIT, "Paratrooper", "Jump boots, a harness, a padded helmet with the chin strap swinging. Best with the Steel Helmet."),
        TANKER(Slot.OUTFIT, "Tank Crewman", "Greasy coveralls, a padded leather crew helmet, goggles."),
        OFFICER(Slot.OUTFIT, "Officer in Black", "A long black coat, black boots and gloves, a peaked cap. No badge."),
        RIOT(Slot.OUTFIT, "Riot Scavenger", "Riot plates over a hoodie, duct tape, a visor cracked across. Best with the Hockey Mask."),
        HAZMAT(Slot.OUTFIT, "Hazmat Survivor", "A yellow suit, torn, taped at every seam, and a respirator. Best with the Rusted Gas Mask."),
        BITTEN(Slot.OUTFIT, "Bitten", "A bandaged arm, a flannel shirt, and veins going green up the neck. Best with the Bandage Wrap."),
        GARBAGE(Slot.OUTFIT, "Garbage Plate", "Road signs, a hubcap and a bin lid, strapped on with belts. Best with the Hockey Mask."),
        PARAMEDIC(Slot.OUTFIT, "The Last Paramedic", "A torn hi-vis jacket, a stethoscope, a radio nobody answers."),
        MALLCOP(Slot.OUTFIT, "Mall Cop", "A security shirt and vest, a dented flashlight, all the keys. Best with the Bloodied Ball Cap."),
        PREPPER(Slot.OUTFIT, "Prepper", "Camo, a pack the size of a child, a bedroll, a canteen, a crank radio."),
        WALKER(Slot.OUTFIT, "Walking Dead", "Rotting skin, torn clothes, and the ribs showing through."),
        FINAL_GIRL(Slot.OUTFIT, "The Final Girl", "A white top that was white this morning, jeans, a kitchen knife held low."),
        WARRANT(Slot.OUTFIT, "The Warrant Officer", "A grey ship's jumpsuit, a motion tracker, a flamer made from a welding tank."),
        CHAINSAW(Slot.OUTFIT, "The Chainsaw Hand", "A torn work shirt, a short shotgun across the back, and no left hand to speak of."),
        GHOST_RIG(Slot.OUTFIT, "The Paranormal Investigator", "A tan jumpsuit and a homemade rig: a crate, a battery, gauges and a jar that glows."),
        HUNTER(Slot.OUTFIT, "The Monster Hunter", "A long leather coat, a wide hat, stakes, a crossbow, a cross on a chain."),
        SHERIFF(Slot.OUTFIT, "The Small-Town Sheriff", "A tan uniform, a hat caked in mud, a shotgun and a flashlight."),
        PRIEST(Slot.OUTFIT, "The Priest", "A black cassock, a purple stole, a worn book and a vial of holy water."),
        KEEPER(Slot.OUTFIT, "The Lighthouse Keeper", "An oilskin coat, a knit cap, a storm lantern lit, a brass spyglass.");

        final Slot slot;
        final String title, about;

        Look(Slot slot, String title, String about) {
            this.slot = slot;
            this.title = title;
            this.about = about;
        }

        String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        static Look of(String id) {
            for (Look l : values()) if (l.id().equals(id)) return l;
            return null;
        }
    }

    /** A hat worn over the face rather than on top of the head: the name floats lower over it. */
    static boolean mask(Look l) {
        return l == Look.SACK_MASK || l == Look.PORCELAIN || l == Look.GAS_MASK || l == Look.BANDAGES || l == Look.HOCKEY || l == Look.BANDANA;
    }

    static int need() {
        return Math.max(0, NbConfig.settings.prestigeStars);
    }

    // ------------------------------------------------------------------ the count

    /** Stars that were earned: they are there to spend, and they count. */
    static void earn(Profile pr, int stars) {
        settle(pr);
        pr.shards += stars;
        pr.earned += Math.max(0, stars);
    }

    /** A profile from before prestige: what was earned by then counts as well, for one prestige at the most. */
    private static void settle(Profile pr) {
        if (pr.earned >= 0) return;
        long n = pr.shards;
        for (Map.Entry<String, Integer> e : pr.upgrades.entrySet()) {
            NbConfig.UpgradeDef d = NbConfig.settings.metaUpgrades.get(e.getKey());
            if (d != null) for (int i = 0; i < Math.min(e.getValue(), 100); i++) n += d.cost(i);
        }
        for (String id : pr.unlockedWeapons) {
            NbConfig.WeaponDef d = Weapons.byId(id);
            if (d != null) n += d.shardCost;
        }
        pr.earned = (int) Math.max(0, Math.min(need(), n));
    }

    private static boolean ready(Profile pr) {
        return need() > 0 && pr.earned >= need() && pr.looks.size() < Look.values().length;
    }

    // ------------------------------------------------------------------ the page of the Relic Shrine

    /** The row of the page that is no look: whether my outfit wears over the night. */
    static final String WEAR = "outfit_wear";

    static void rows(Profile pr, List<Arsenal.Row> rows) {
        if (need() <= 0) return;
        settle(pr);
        rows.add(new Arsenal.Row(Relics.LOOK, pr.prestiges, WEAR, "looks", new ItemStack(ModContent.LOOKS.get(Look.BUTCHER).get()), "Outfit Wear",
                "Your outfit takes the night with you: blood when you are hurt or kill close by, grime and burns as the hours go on. Clean again at dawn. Only how it looks.",
                0, "", 0, 0, pr.outfitWear ? Relics.USED : Relics.OWNED, List.of(pr.outfitWear ? "On: everyone sees it." : "Off: your outfit stays clean.")));
        for (Look l : Look.values()) {
            boolean owned = pr.looks.contains(l.id()), worn = owned && l.id().equals(pr.wearing.get(l.slot.name()));
            List<String> notes = new ArrayList<>();
            if (!owned) notes.add(ready(pr) ? "Prestige to have it for good. You keep all your stars." : "The bar counts stars earned since your last prestige. Spending does not lower it.");
            rows.add(new Arsenal.Row(Relics.LOOK, pr.prestiges, l.id(), "looks", new ItemStack(ModContent.LOOKS.get(l).get()), l.title, l.slot.title + ". " + l.about, 0, "",
                    Math.min(pr.earned, 9999), need(), worn ? Relics.USED : owned ? Relics.OWNED : Relics.LOCKED, notes));
        }
    }

    /** Click on one: wear it, take it off, or prestige for it. */
    static boolean act(ServerPlayer p, String id) {
        if (WEAR.equals(id)) {
            Profile pr = Profiles.get(p);
            pr.outfitWear = !pr.outfitWear;
            Profiles.save(p.getUUID());
            tell(p.server);
            return true;
        }
        Look l = Look.of(id);
        if (l == null || need() <= 0) return false;
        Profile pr = Profiles.get(p);
        settle(pr);
        if (pr.looks.contains(l.id())) {
            if (l.id().equals(pr.wearing.get(l.slot.name()))) pr.wearing.remove(l.slot.name());
            else pr.wearing.put(l.slot.name(), l.id());
        } else {
            if (!ready(pr)) return false;
            pr.earned -= need();
            pr.prestiges++;
            pr.looks.add(l.id());
            pr.wearing.put(l.slot.name(), l.id());
            NUDGED.remove(p.getUUID());
            String who = p.getGameProfile().getName(), n = pr.prestiges == 1 ? "for the first time" : pr.prestiges + " times now";
            Notices.all(p.serverLevel(), Notices.card(ModContent.LOOKS.get(l).get(), ChatFormatting.LIGHT_PURPLE, who + " prestiged!", l.title + ", " + n + ".",
                    who + " prestiged " + n + " and chose: " + l.title + "."));
            Game.sound(p, "minecraft:ui.toast.challenge_complete", 0.8F, 1.2F);
            p.serverLevel().sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 40, 0.4, 0.7, 0.4, 0.08);
        }
        Profiles.save(p.getUUID());
        tell(p.server);
        return true;
    }

    // ------------------------------------------------------------------ who wears what

    private static final Map<UUID, Integer> TOLD = new HashMap<>();
    /** Told that a prestige is waiting; once each time the game runs. */
    private static final Set<UUID> NUDGED = new HashSet<>();
    private static List<Net.LooksOf> worn = List.of();
    private static int version = 1;

    static void reset() {
        TOLD.clear();
        NUDGED.clear();
        worn = List.of();
    }

    static void forget(ServerPlayer p) {
        TOLD.remove(p.getUUID());
    }

    static void tick(MinecraftServer server, GameState gs) {
        if (server.getTickCount() % 20 != 7) return;
        tell(server);
        if (gs.roundActive || gs.over) return;
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            Profile pr = Profiles.get(p);
            settle(pr);
            if (p.tickCount < 200 || !ready(pr) || !NUDGED.add(p.getUUID())) continue;
            Notices.to(p, Notices.card(Items.NETHER_STAR, ChatFormatting.LIGHT_PURPLE, "You can prestige!", "Choose something to wear at the Relic Shrine.",
                    "You have earned " + need() + " stars. At the Relic Shrine, or with /nb menu, choose something to wear for good. You keep your stars."));
        }
    }

    static void tell(MinecraftServer server) {
        List<ServerPlayer> all = server.getPlayerList().getPlayers();
        List<Net.LooksOf> now = new ArrayList<>();
        if (need() > 0) for (ServerPlayer p : all) {
            Profile pr = Profiles.get(p);
            List<String> l = new ArrayList<>();
            for (Slot s : Slot.values()) l.add(pr.wearing.getOrDefault(s.name(), ""));
            // After the slots: whether the outfit wears over the night (no slot, so no look is read from it).
            l.add(pr.outfitWear ? "wear" : "");
            if (!pr.wearing.isEmpty()) now.add(new Net.LooksOf(p.getUUID(), l));
        }
        if (!now.equals(worn)) {
            worn = now;
            version++;
        }
        for (ServerPlayer p : all) {
            Integer told = TOLD.put(p.getUUID(), version);
            if (told == null || told != version) Net.gearTo(p, new Net.LooksAll(worn));
        }
    }
}
