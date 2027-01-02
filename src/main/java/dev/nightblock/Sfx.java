package dev.nightblock;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Set;

/**
 * The mod's own sound effects (made by tools/make_sounds.py). Each has a key; settings.json "sounds" can point a key at
 * any other sound id instead: a vanilla one, another mod's, or one a resource pack adds.
 */
final class Sfx {
    private Sfx() {}

    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, Nightblock.MODID);
    static final String[] KEYS = {"powerup_shockwave", "powerup_full_ammo", "powerup_double", "powerup_one_shot", "powerup_medic",
            "powerup_drop", "perk_buy", "star_buy", "workshop_buy", "box_open", "revive",
            "monster_leap", "night_bell", "ambient_whisper", "ambient_moan", "ambient_wind", "coil_call", "hen_dance",
            "gear_buckle", "gear_ready", "gear_empty", "gear_hook_fire", "gear_hook_bite", "gear_hook_reel", "gear_zip_fire", "gear_zip_grab", "gear_zip_ride", "gear_zip_snap",
            "gear_pad_fire", "gear_pad_open", "gear_pad_crack", "gear_pad_break",
            "carrier_call", "carrier_wing", "carrier_drop", "carrier_dies",
            "lamplighter_breath", "lamplighter_step", "lamplighter_reach", "lamplighter_snuff", "lamplighter_dull", "lamplighter_lit", "lamplighter_swing",
            "lamplighter_hurt", "lamplighter_dies", "lamp_relight", "gear_flare_fire", "gear_boots_hold", "gear_frame_open", "gear_bell_toll", "flare_stick", "flare_burn",
            "choir_song", "choir_breath", "choir_shriek", "choir_silence", "choir_snap", "choir_rise", "choir_hurt", "choir_clap", "choir_dies",
            "gnome_giggle", "gnome_squeal", "gnome_poof", "gnome_warn", "gnome_leap", "gnome_shriek",
            "pet_dog_growl", "pet_dog_snarl", "pet_dog_sniff", "pet_dog_dies", "pet_hand_tap", "pet_hand_grab", "pet_hand_dies",
            "pet_moth_flutter", "pet_moth_call", "pet_moth_dies", "pet_hen_cluck", "pet_hen_inside", "pet_hen_egg", "pet_hen_dies"};

    /**
     * What happens at the far end of a shot must carry to the one who fired: a sound is sent no further than 16 blocks
     * otherwise. sounds.json gives the same distance ("attenuation_distance"), over which it fades.
     */
    static final float FAR = 40;
    static final Set<String> CARRY = Set.of("wonder_collapse", "wonder_rupture", "wonder_rumble", "wonder_upheaval", "wonder_gumpop", "carrier_call", "carrier_dies", "lamplighter_breath", "lamplighter_snuff", "lamplighter_lit", "lamplighter_dies",
            "choir_song", "choir_breath", "choir_shriek", "choir_silence", "choir_snap", "choir_rise", "choir_dies");

    static {
        for (String k : KEYS) {
            SOUNDS.register(k, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(Nightblock.MODID, k)));
        }
    }

    static SoundEvent event(String key) {
        String id = NbConfig.settings.sounds == null ? null : NbConfig.settings.sounds.get(key);
        ResourceLocation rl = id == null || id.isBlank() ? new ResourceLocation(Nightblock.MODID, key) : ResourceLocation.tryParse(id.trim());
        if (rl == null) return null;
        SoundEvent se = ForgeRegistries.SOUND_EVENTS.getValue(rl);
        // Unregistered ids still play if a resource pack defines them.
        if (se != null) return se;
        return rl.getNamespace().equals(Nightblock.MODID) && CARRY.contains(rl.getPath()) ? SoundEvent.createFixedRangeEvent(rl, FAR) : SoundEvent.createVariableRangeEvent(rl);
    }

    /** For this player alone, at full strength wherever they stand. */
    static void to(ServerPlayer p, String key, float volume, float pitch) {
        SoundEvent se = event(key);
        if (se != null) p.playNotifySound(se, SoundSource.MASTER, volume, pitch);
    }

    /** For everyone, wherever they stand. */
    static void all(ServerLevel level, String key, float volume, float pitch) {
        for (ServerPlayer p : level.getServer().getPlayerList().getPlayers()) to(p, key, volume, pitch);
    }

    /** In the world: heard by whoever is near, fading with distance. */
    static void at(ServerLevel level, double x, double y, double z, String key, float volume, float pitch) {
        SoundEvent se = event(key);
        if (se != null) level.playSound(null, x, y, z, se, SoundSource.PLAYERS, volume, pitch);
    }
}
