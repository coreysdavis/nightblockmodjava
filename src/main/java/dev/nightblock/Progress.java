package dev.nightblock;

import dev.nightblock.NbConfig.MobEntry;
import dev.nightblock.NbConfig.Settings;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * How the horde changes over a run (0.118.0), after tower defence games: every kind grows a little each night, the weak
 * kinds thin out (fadeFrom, fadeTo and fadeFloor in mobs.json) as worse ones take their place, and a new kind is an
 * event - named at nightfall and certain to turn up on its first night.
 */
final class Progress {
    private Progress() {}

    /** The kinds still owed to tonight, first come first. Not saved: a restart in the middle of a night forgoes them. */
    private static final List<MobEntry> owed = new ArrayList<>();

    /** How much of its weight a kind still has on that night: 1, sliding to fadeFloor between fadeFrom and fadeTo. */
    static double fade(MobEntry e, int night) {
        if (e.fadeFrom <= 0 || night <= e.fadeFrom) return 1;
        double floor = Math.max(0, Math.min(1, e.fadeFloor));
        if (night >= e.fadeTo || e.fadeTo <= e.fadeFrom) return floor;
        return 1 - (1 - floor) * (night - e.fadeFrom) / (double) (e.fadeTo - e.fadeFrom);
    }

    /** A little faster every night, but never so fast that a sprint does not get away (Movement). */
    static void quicken(Mob mob, int night) {
        Settings s = NbConfig.settings;
        double up = Math.min(s.speedRoundMax, s.speedPerRound * (night - 1));
        AttributeInstance a = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (a == null || up <= 0) return;
        double before = a.getBaseValue(), now = a.getValue() * Movement.chaseFactor(mob);
        double top = Math.sqrt(Movement.RUNNER_MAX / Movement.pace(1));
        if (now <= 0 || now >= top) return;
        a.setBaseValue(before * Math.min(1 + up, top / now));
    }

    private static String key(MobEntry e) {
        return e.name == null || e.name.isEmpty() ? e.entity : e.name;
    }

    /** One of these has been seen this run: it is nothing new any more. */
    static void met(GameState gs, MobEntry e) {
        owed.removeIf(o -> key(o).equals(key(e)));
        if (gs.met.add(key(e))) gs.setDirty();
    }

    /** Nightfall: which kinds are new tonight. Those a pack night kept away come on the next. */
    static void dusk(ServerLevel level, GameState gs, int night, boolean pack) {
        owed.clear();
        Settings s = NbConfig.settings;
        if (s.newKindsPerNight <= 0 || night < 2 || pack) return;
        for (MobEntry e : NbConfig.mobs) {
            if (e == null || e.boss || e.pack || e.weight <= 0 || e.minRound < 2 || e.minRound > night || e.minRound < night - 2) continue;
            if (e.maxRound > 0 && night > e.maxRound || e.zone != null && !e.zone.isEmpty() || gs.met.contains(key(e))) continue;
            ResourceLocation rl = ResourceLocation.tryParse(e.entity == null ? "" : e.entity);
            // Only the mod's own roster: another mod can add hundreds.
            if (rl == null || !rl.getNamespace().equals("minecraft") && !rl.getNamespace().equals(Nightblock.MODID) || !ForgeRegistries.ENTITY_TYPES.containsKey(rl)) continue;
            owed.add(e);
        }
        owed.sort(java.util.Comparator.comparingInt(e -> e.minRound));
        while (owed.size() > s.newKindsPerNight) owed.remove(owed.size() - 1);
        if (owed.isEmpty() || !s.newKindsCard) return;
        StringBuilder names = new StringBuilder();
        for (int i = 0; i < owed.size(); i++) names.append(i == 0 ? "" : i == owed.size() - 1 ? " and " : ", ").append(key(owed.get(i)));
        MobEntry last = owed.get(owed.size() - 1);
        SpawnEggItem egg = ForgeSpawnEggItem.fromEntityType(ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.tryParse(last.entity)));
        Notices.all(level, Notices.card(egg == null ? new ItemStack(Items.ZOMBIE_HEAD) : new ItemStack(egg), ChatFormatting.GOLD, "New tonight",
                net.minecraft.network.chat.Component.literal(names.toString()), net.minecraft.network.chat.Component.literal("")).danger());
    }

    /** The next kind owed to tonight, or null. It is struck off once one has really arrived (met). */
    static MobEntry next() {
        return owed.isEmpty() ? null : owed.get(0);
    }

    static void clear() {
        owed.clear();
    }
}
