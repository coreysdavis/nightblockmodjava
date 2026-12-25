"""
A second layer under the shots and actions of the wonder weapons: science fiction sounds from "60 CC0 Sci-Fi SFX" by rubberduck
(CC0 1.0, https://opengameart.org/content/60-cc0-sci-fi-sfx). They add depth; the sounds they lie under stay as they were made.
As published they are nearly all between 5 and 9 kHz, so they are slowed down and darkened. A weapon has its own ones, so that
no two come closer to each other. Draws, reloads and the smallest cues (lock, hatch, tick, catch, star) are left alone.
"""
from wonder_synth import *  # noqa: F403

WHO = ("rubberduck, 60 CC0 Sci-Fi SFX (opengameart.org/content/60-cc0-sci-fi-sfx)", "CC0 1.0")
# clip: (file in the pack, start, seconds)
CLIPS_USED = {
    "sf_" + n: ("sfx_%s.ogg" % n, start, seconds) for n, start, seconds in (
        ("01b", 0, 0.7), ("01c", 0, 0.5), ("02a", 0, 0.26), ("03b", 0, 0.4), ("04b", 0, 0.45), ("05a", 0, 0.4), ("05b", 0, 0.4), ("06b", 0.1, 1.9),
        ("07b", 0.03, 0.17), ("07c", 0, 0.2), ("08a", 0.05, 0.6), ("08b", 0.05, 0.6), ("09b", 0, 0.12), ("10a", 0, 0.28), ("10b", 0, 0.32), ("11c", 1.0, 0.4),
        ("12b", 0.05, 0.28), ("12c", 0, 0.26), ("13a", 0, 0.55), ("13c", 0, 0.5), ("14b", 0, 0.3), ("14c", 0, 0.3), ("15a", 0, 0.28), ("15b", 0, 0.3), ("15c", 0, 0.32),
        ("16a", 0.3, 0.9), ("16b", 0.2, 2.1), ("17a", 0, 0.35), ("18a", 0.2, 2.2), ("18b", 0, 1.7), ("19a", 2.2, 1.6), ("19c", 2.0, 0.9), ("20a", 0, 0.18),
        ("21a", 0, 0.45), ("21b", 0, 0.4), ("22a", 0, 0.3))}


def to(own, wanted):
    """Semitones from the clip's own note to one that fits the weapon."""
    return 12 * np.log2(wanted / own)


# sound: (clip, semitones, at, seconds, dB against the sound itself, upper edge in Hz)
LAYERS = {
    "backblast_shoot": ("06b", -5, 0.03, 2.0, -8, 2600),
    "constellation_shoot": ("12b", to(5718, 1760), 0.03, 0.9, -11, 3500), "wonder_wire": ("12c", to(5620, 1174.7), 0, 0.4, -8, 3000),
    "last_rites_shoot": ("19c", to(316, 293.66), 0.01, 0.8, -8, 2500), "wonder_toll": ("19c", to(316, 293.66), 0, 0.3, -9, 2500),
    "quartermaster_shoot": ("09b", -5, 0, 0.14, -8, 3600), "wonder_supply": ("02a", -9, 0.02, 0.28, -9, 3200),
    "double_helix_shoot": ("21b", -19, 0, 0.17, -11, 1500),
    "rebound_shoot": ("03b", -8, 0, 0.6, -8, 3000), "wonder_recall": ("04b", -12, 0, 0.6, -7, 2300),
    "glimmer_lance_shoot": ("01c", -15, 0, 0.7, -8, 2200), "wonder_burst": ("01b", -20, 0, 0.9, -7, 1900), "wonder_engine": ("18a", -5, 0.1, 2.3, -7, 3000),
    "bubble_burster_shoot": ("21a", -22, 0, 0.36, -8, 2200), "wonder_pop": ("21a", -17, 0, 0.22, -9, 2600),
    "storm_singer_shoot": ("07b", -5, 0, 0.2, -8, 3400), "wonder_zap": ("07c", -7, 0, 0.3, -7, 3200),
    "life_insurance_shoot": ("13a", -13, 0, 0.25, -10, 2800), "wonder_insured": ("13a", -10, 0.12, 0.7, -8, 3200), "wonder_payout": ("13c", -14, 0, 1.0, -7, 3000),
    "ricochet_rabbit_shoot": ("20a", -19, 0, 0.3, -8, 1600), "wonder_boing": ("20a", -21, 0, 0.32, -8, 2000),
    "locust_shoot": ("17a", -11, 0, 0.09, -8, 3400), "wonder_locust": ("17a", -14, 0.03, 0.27, -8, 3000),
    "piledriver_shoot": ("05a", -5, 0, 0.55, -7, 2800), "wonder_slam": ("05b", -9, 0, 0.6, -8, 2400),
    "roadrunner_shoot": ("11c", -12, 0, 0.17, -8, 2600),
    "echo_chamber_shoot": ("08a", to(409, 466.2), 0.01, 0.6, -8, 2600), "wonder_echo": ("08b", to(409, 311.1), 0.15, 1.0, -7, 2000),
    "trinity_shoot": ("22a", -7, 0, 0.26, -8, 3000), "wonder_bark": ("22a", -15, 0, 0.8, -7, 2200),
    "timekeeper_shoot": ("16a", to(313, 293.66), 0.01, 0.9, -9, 2600), "wonder_clock": ("16b", to(313, 293.66), 0.02, 1.6, -6, 2600),
    "snowball_shoot": ("14c", -10, 0, 0.3, -9, 2200), "wonder_snow": ("14b", -8, 0, 0.4, -8, 2600),
    "inhale_exhale_shoot": ("15a", -6, 0, 0.4, -8, 2200), "wonder_inhale": ("15c", -20, 0.05, 1.0, -7, 2000), "wonder_exhale": ("15b", -12, 0, 0.6, -7, 2200),
    "spectrum_shoot": ("10a", to(3171, 987.77), 0, 0.14, -9, 2000), "wonder_prism": ("10b", to(3411, 987.77), 0.05, 1.2, -7, 2400),
    "harvester_shoot": ("19a", -4, 0.05, 1.7, -8, 1800), "wonder_reap": ("18b", 0, 0, 1.2, -7, 2800),
    # 0.121.0: the Metronome has none (it is a band), nor have the Overclock's stream (it must join up) and the call boxes (a telephone is thin)
    "switchboard_shoot": ("14b", -9, 0, 0.13, -9, 2600), "wonder_plug": ("02a", -14, 0, 0.3, -9, 2400),
    "overclock_shoot": ("07c", -12, 0, 0.09, -8, 2600), "wonder_spool": ("16a", -9, 0, 0.7, -9, 2000), "wonder_vent": ("01c", -9, 0, 0.8, -9, 2600),
    "centipede_shoot": ("20a", -12, 0, 0.08, -9, 2400), "wonder_bite": ("09b", -10, 0, 0.12, -9, 2400),
    "rainmaker_shoot": ("05b", -14, 0, 0.6, -8, 1700), "wonder_rain": ("06b", -12, 0, 1.6, -8, 1500),
    "midas_touch_shoot": ("12b", to(5718, 1244.5), 0.02, 0.7, -11, 2600), "wonder_gild": ("10b", to(3411, 698.5), 0, 0.9, -9, 2200), "wonder_shatter": ("13c", -11, 0, 0.9, -8, 2600),
    # 0.124.0: the small and frequent ones (sabre, coins, snap, win) have none
    "turncoat_shoot": ("14c", -5, 0, 0.16, -9, 2600),
    "hot_potato_shoot": ("05a", -16, 0, 0.18, -8, 1500), "wonder_mash": ("05b", -13, 0, 0.8, -8, 1700),
    "jackpot_shoot": ("10a", to(3171, 880), 0, 0.14, -10, 2400), "wonder_jackpot": ("10b", to(3411, 1046.5), 0.4, 1.0, -12, 2600),
    "wormhole_shoot": ("15c", -10, 0, 0.14, -7, 2200), "wonder_hole": ("16b", -14, 0, 1.0, -6, 1500),
    "reapers_garden_shoot": ("22a", -17, 0, 0.17, -9, 1400), "wonder_sprout": ("04b", -17, 0.05, 0.45, -10, 1600),
    "phantom_shoot": ("08a", to(409, 293.66), 0, 0.2, -9, 1800), "wonder_haunt": ("08b", to(409, 146.83), 0.1, 0.5, -8, 1300),
    # 0.127.0: Stasis' shot has none (it must stop dead), nor has the dance (a band again)
    "glassmaker_shoot": ("12b", to(5718, 1174.7), 0.01, 0.8, -11, 2800), "wonder_glassbreak": ("01b", -16, 0, 0.9, -9, 2200),
    "debt_collector_shoot": ("09b", -12, 0, 0.14, -9, 2400), "wonder_stamp": ("05a", -18, 0, 0.3, -9, 1200),
    "marionette_shoot": ("03b", -14, 0, 0.6, -9, 1700), "wonder_strings": ("18a", -12, 0, 0.8, -9, 1500),
    "sentry_box_shoot": ("14b", -13, 0, 0.13, -10, 2200), "wonder_sentry": ("02a", -12, 0, 0.3, -11, 2200),
    "block_party_shoot": ("20a", -20, 0, 0.3, -9, 1500), "wonder_party_pop": ("21a", -15, 0, 0.3, -10, 2400),
    "wonder_stasis": ("16b", to(313, 220), 0.25, 1.1, -10, 1200),
    # 0.134.0: the Kaleidoscope's shot has none (twenty a second), nor have the smallest ones (plant, bloom, stick, noexit)
    "bullet_garden_shoot": ("21b", -14, 0, 0.13, -11, 1500), "wonder_harvest": ("04b", -10, 0.2, 0.7, -11, 2200),
    "wonder_facet": ("12c", to(5620, 1108.7), 0.05, 0.7, -11, 2600),
    "horde_roller_shoot": ("21a", -20, 0, 0.45, -9, 1400), "wonder_gumpop": ("20a", -23, 0.13, 0.4, -9, 1500),
    "black_hole_shoot": ("15c", -17, 0.05, 0.3, -8, 1300), "wonder_orb": ("16b", -19, 0, 1.0, -8, 900), "wonder_collapse": ("15b", -18, 0, 0.23, -9, 1300),
    "faultline_shoot": ("05b", -19, 0, 0.9, -9, 1000), "wonder_rupture": ("06b", -17, 0, 1.2, -9, 1000), "wonder_upheaval": ("01b", -23, 0, 1.2, -9, 1000),
    "exit_wound_shoot": ("03b", -7, 0, 0.5, -11, 2800), "wonder_exit": ("05a", -13, 0.12, 0.6, -10, 1700),
}
BACKWARD = {"wonder_inhale", "wormhole_shoot", "black_hole_shoot", "wonder_collapse"}                           # drawn in, so played from its end


def layered(key, y, take=0):
    """The finished sound y with its layer under it; other takes get the layer a little higher or lower."""
    if key not in LAYERS:
        return y
    name, semis, at, seconds, level, top = LAYERS[key]
    x = low(clip("sf_" + name, semis + (0, 0.7, -0.7)[take]), top, 4)
    if key in BACKWARD:
        x = x[::-1]
    x = x[:ns(seconds)].copy()
    f = min(len(x), ns(seconds * 0.4))
    x[-f:] *= np.linspace(1, 0, f) ** 1.5
    return stack(max(len(y) / SR, at + len(x) / SR), (y, 0, 0), (high(x, 60), at, level))


def add_layers(sounds):
    """Puts the layers under every sound in the table that has one, the shots heard from other players included."""
    for table in sounds.values():
        for path, (make, level) in list(table.items()):
            key = path.split("/")[-1]
            if key.endswith("_shoot_3p"):
                continue
            take = int(key[-1]) - 1 if key[-2:] in ("_2", "_3") else 0
            key = key[:-2] if take else key
            if key not in LAYERS:
                continue
            table[path] = (lambda make=make, key=key, take=take: layered(key, make(), take), level)
            if key.endswith("_shoot"):
                far = path + "_3p"
                table[far] = (lambda make=table[path][0], key=key: elsewhere(make(), rng(key[:-6] + "3p")), table[far][1])
