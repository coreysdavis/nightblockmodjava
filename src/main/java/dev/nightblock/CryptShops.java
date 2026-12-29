package dev.nightblock;

import java.util.ArrayList;
import java.util.List;

import static dev.nightblock.Defaults.loot;
import static dev.nightblock.Defaults.potion;
import static dev.nightblock.Defaults.sale;

/** The Crypt's own shops (0.172.0): eight, three of them in a run. Stone, bone and candles are cheap down here; daylight things are dear. */
final class CryptShops {
    private CryptShops() {}

    static List<NbConfig.IslandDef> all() {
        List<NbConfig.IslandDef> l = new ArrayList<>();
        NbConfig.IslandDef d = shop(l, "The Funeral Oven", "baker", "Bread for the dead. They leave most of it.", "minecraft:white_wool", "round", "lanterns", "cobwebs");
        d.shop.add(sale("Bread", "Eight loaves.", "minecraft:bread", 8, 4, 1));
        d.shop.add(sale("Mushroom Stew", "Two bowls. They grow well down here.", "minecraft:mushroom_stew", 2, 4, 1));
        d.shop.add(sale("Baked Potatoes", "Eight.", "minecraft:baked_potato", 8, 5, 1));
        d.shop.add(sale("Cookies", "Sixteen. Left at a grave.", "minecraft:cookie", 16, 4, 1));
        d.shop.add(sale("Honey", "Two bottles, for the embalming.", "minecraft:honey_bottle", 2, 8, 1));
        d.shop.add(sale("Grave Bread", "Only here. Eat it, and the next thing that hits you does nothing.", "nightblock:grave_bread", 1, 8, 1));

        d = shop(l, "The Root Cellar", "gardener", "Things that grow without the sun, and what they grow in.", "minecraft:lime_wool", "rugged", "bones", "dripstone");
        d.shop.add(sale("Bone Meal", "Twenty-four. There is plenty.", "minecraft:bone_meal", 24, 6, 1));
        d.shop.add(sale("Brown Mushrooms", "Eight.", "minecraft:brown_mushroom", 8, 3, 1));
        d.shop.add(sale("Glow Berries", "Twelve.", "minecraft:glow_berries", 12, 4, 1));
        d.shop.add(sale("Moss Blocks", "Sixteen.", "minecraft:moss_block", 16, 3, 1));
        d.shop.add(sale("Rooted Dirt", "Thirty-two.", "minecraft:rooted_dirt", 32, 3, 1));
        d.shop.add(sale("Corpse Candles", "Only here. Four. They burn blue while a monster is within 16 blocks.", "nightblock:corpse_candle", 4, 7, 1));

        d = shop(l, "The Unfinished Wall", "mason", "One brick short. It was always one brick short.", "minecraft:light_gray_wool", "tiered", "ruins", "cobwebs");
        d.shop.add(sale("Stone Bricks", "Sixty-four.", "minecraft:stone_bricks", 64, 6, 1));
        d.shop.add(sale("Bricks", "Thirty-two.", "minecraft:bricks", 32, 5, 1));
        d.shop.add(sale("Polished Andesite", "Forty-eight.", "minecraft:polished_andesite", 48, 4, 1));
        d.shop.add(sale("Stone Brick Walls", "Sixteen.", "minecraft:stone_brick_wall", 16, 3, 1));
        d.shop.add(sale("Iron Bars", "Sixteen. You can shoot through them.", "minecraft:iron_bars", 16, 7, 1));
        d.shop.add(sale("Loose Bricks", "Only here. Eight. You can walk through them, and nothing else can. Monsters still claw them down.", "nightblock:loose_brick", 8, 12, 1));

        d = shop(l, "The Bone Bow", "fletcher", "Everything here was somebody's.", "minecraft:red_wool", "crescent", "bones", "targets");
        d.shop.add(sale("Arrows", "Thirty-two.", "minecraft:arrow", 32, 6, 1));
        d.shop.add(sale("Bones", "Sixteen. Do not ask.", "minecraft:bone", 16, 2, 1));
        d.shop.add(sale("Bow", "", "minecraft:bow", 1, 6, 1));
        d.shop.add(sale("Crossbow", "", "minecraft:crossbow", 1, 12, 1));
        d.shop.add(sale("Spectral Arrows", "Eight. What they hit glows through walls.", "minecraft:spectral_arrow", 8, 8, 1));
        d.shop.add(sale("Bone Whistle", "Only here. Blow it and get away: they all go to where it was blown. Eight times.", "nightblock:bone_whistle", 1, 16, 1));

        d = shop(l, "The Gilded Saint", "painter", "Gold leaf over anything. Anything at all.", "minecraft:yellow_wool", "twin", "lanterns", "paint");
        d.shop.add(sale("Paintings", "Six.", "minecraft:painting", 6, 3, 1));
        d.shop.add(sale("Candles", "Twelve.", "minecraft:candle", 12, 4, 1));
        d.shop.add(sale("Glow Item Frames", "Four.", "minecraft:glow_item_frame", 4, 4, 1));
        d.shop.add(sale("Yellow Dye", "Sixteen.", "minecraft:yellow_dye", 16, 2, 1));
        d.shop.add(sale("Golden Apples", "Two. They are only leaf outside.", "minecraft:golden_apple", 2, 20, 1));
        d.shop.add(sale("Saint's Eye", "Only here. Hang it on a wall: whatever it stares at can only crawl. It weeps while it looks.", "nightblock:saints_eye", 1, 18, 1));

        d = shop(l, "The Knight's Rest", "smith", "He was buried with all of it. He says you can have it, for a price.", "minecraft:gray_wool", "long", "ruins", "torches");
        d.shop.add(sale("Shield", "", "minecraft:shield", 1, 9, 1));
        d.shop.add(sale("Chainmail Coat", "", "minecraft:chainmail_chestplate", 1, 12, 1));
        d.shop.add(sale("Iron Helmet", "He has another.", "minecraft:iron_helmet", 1, 10, 1));
        d.shop.add(sale("Iron Sword", "", "minecraft:iron_sword", 1, 6, 1));
        d.shop.add(sale("Iron Ingots", "Six.", "minecraft:iron_ingot", 6, 7, 1));
        d.shop.add(sale("Effigy", "Only here. Turn to stone for five seconds: nothing hurts you, nothing hunts you, and you can do nothing.", "nightblock:effigy", 1, 9, 1));

        d = shop(l, "The Five Jars", "brewer", "Each of them keeps something. One of them keeps shop.", "minecraft:orange_wool", "round", "lanterns", "bones");
        d.shop.add(potion("Healing Potion", "", "minecraft:potion", "minecraft:strong_healing", 12));
        d.shop.add(potion("Regeneration Potion", "", "minecraft:potion", "minecraft:regeneration", 12));
        d.shop.add(potion("Night Vision", "For 8 minutes. It is dark down here.", "minecraft:potion", "minecraft:long_night_vision", 4));
        d.shop.add(potion("Slow Falling", "", "minecraft:potion", "minecraft:slow_falling", 6));
        d.shop.add(sale("Milk", "It settles the stomach. Hers is in the third jar.", "minecraft:milk_bucket", 1, 5, 1));
        d.shop.add(sale("Last Breath", "Only here. Carry it: go down at night, and you have ten seconds more on your feet first.", "nightblock:last_breath", 1, 14, 1));

        d = shop(l, "The Chattering Wall", "collector", "They all want to tell you the price.", "minecraft:black_wool", "long", "bones", "cobwebs");
        d.shop.add(sale("Gold Ingots", "Six. From the teeth.", "minecraft:gold_ingot", 6, 8, 1));
        d.shop.add(sale("Ender Pearls", "Two.", "minecraft:ender_pearl", 2, 12, 1));
        d.shop.add(sale("Spyglass", "", "minecraft:spyglass", 1, 3, 1));
        d.shop.add(sale("Diamonds", "Two.", "minecraft:diamond", 2, 20, 1));
        d.shop.add(sale("Totem of Undying", "Saves you once. It is rather late for them.", "minecraft:totem_of_undying", 1, 60, 1));
        d.shop.add(sale("Borrowed Skull", "Only here. Carry it: it pays for the next perk you buy, whatever it costs. One perk a day.", "nightblock:borrowed_skull", 1, 28, 1));
        return l;
    }

    private static NbConfig.IslandDef shop(List<NbConfig.IslandDef> l, String name, String trade, String desc, String awning, String shape, String... decor) {
        List<String> all = new ArrayList<>(List.of(decor));
        all.add("crypt");
        NbConfig.IslandDef d = Defaults.look(Defaults.island(name, desc, 1, 22, 1, 4, "minecraft:polished_andesite", "minecraft:stone", awning, ""), "crypt_shop", shape, all.toArray(new String[0]));
        d.coreBlock = "minecraft:deepslate";
        d.keeper = "nightblock:" + trade + "_crypt";
        d.chestLoot.add(loot("minecraft:emerald", 10, 16, 1));
        d.chestLoot.add(loot("minecraft:candle", 3, 5, 1));
        l.add(d);
        return d;
    }
}
