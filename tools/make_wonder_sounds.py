"""
The Eclipse weapons' own sounds: synthesis and recordings in layers (the bench itself: wonder_synth.py).

  python tools/make_wonder_sounds.py                      all weapons done here, with a table of measurements
  python tools/make_wonder_sounds.py backblast            one weapon
  python tools/make_wonder_sounds.py --reel out.wav [--old <folder>] [weapons]   a listening reel; --old: the assets/nightblock
                                                          folder of an earlier version, played before the new one
  python tools/make_wonder_sounds.py --import <STI_Soundfont>    cuts the source clips again (only needed when CLIPS changes)

  python tools/make_wonder_sounds.py --import-scifi <folder>       the same for the clips of wonder_layers.py
  python tools/make_wonder_sounds.py --variations         lists the _2 and _3 files in sounds.json under the keys that exist there

Writes only .ogg files named in SOUNDS below; --variations alone touches sounds.json. What each weapon needs is in the shared sound sheet.
Every weapon keeps to its own material, so that two are never taken for each other:
  backblast       hot iron, burning gas, a turbine; below 500 Hz
  constellation   glass and a bowed string in D (D E F# A B: the steps the game plays the stars in); high, dry, then wide
  last_rites      a church bell in D minor, matches, wax and breath; close and hushed
  quartermaster   typewriter, relays, a mains hum; bone dry, no room at all
  double_helix    water and two soft voices; round, 300-900 Hz
  rebound         a big steel spring and an electromagnet; wobbling pitch, things running backward
  glimmer_lance   a warm synthesizer whose filter opens and shuts; A major
  bubble_burster  rubber, breath and soap film; slow and round
  storm_singer    electric arcs with a singing throat in them; ragged
The twelve after these, with their materials: wonder_recipes_2.py. The science fiction layer under all of them: wonder_layers.py.
"""
import csv
import glob
import io
import json
import os
import sys

import numpy as np
import soundfile as sf

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from wonder_synth import *  # noqa: E402,F403
from wonder_synth import CLIPS as CLIP_DIR  # noqa: E402
import wonder_layers  # noqa: E402
import wonder_recipes_2 as second  # noqa: E402
import wonder_recipes_3 as third  # noqa: E402
import wonder_recipes_4 as fourth  # noqa: E402
import wonder_recipes_5 as fifth  # noqa: E402
import wonder_recipes_6 as sixth  # noqa: E402

ASSETS = os.path.join(HERE, "..", "src", "main", "resources", "assets", "nightblock")

OWN = ("the user's own recording", "own work")
SIG = ("Signature Sounds, Industrial Percussion Kit_Foley (signaturesounds.org)", "CC0 1.0")
POTS = ("Signature Sounds, Pots & Pans Drum Kit (signaturesounds.org)", "CC0 1.0")
VCSL = ("Versilian Studios, VCSL (github.com/sgossner/VCSL), tuned", "CC0 1.0")
IND = "cc0/signaturesounds/Industrial Percussion Kit_Foley/Industrial Percussion%s.wav"
# clip: (file in STI_Soundfont, start, seconds, (author, licence))
SOURCES = {
    "click": ("kit/batch5_click_1_01.wav", 0, 0.1, OWN),
    "tin": ("kit/batch5_tin_top_01.wav", 0, 0.2, OWN),
    "metal": ("kit/batch5_metal_bounce_1_04.wav", 0, 0.4, OWN),
    "bounce": ("kit/single_metal_bounce_2.wav", 0, 0.6, OWN),
    "knock": ("kit/batch5_thump_knock_1_01.wav", 0, 0.35, OWN),
    "tube": ("kit/batch5_plastic_2_02.wav", 0, 0.2, OWN),
    "glass_a": ("kit/batch5_glass_1_03.wav", 0, 0.45, OWN),
    "glass_b": ("kit/batch5_glass_1_02.wav", 0, 0.45, OWN),
    "glass_c": ("kit/batch5_glass_2_04.wav", 0, 0.35, OWN),
    "ram": (IND % "03", 0, 0.9, SIG),
    "iron": (IND % "04", 0.06, 0.8, SIG),
    "ring": ("kit/batch5_metal_ring_1_04.wav", 0, 0.6, OWN),
    "scrape": ("kit/single_metal_scrape_1.wav", 0.85, 0.5, OWN),
    "drip": ("kit/single_drip_1.wav", 0.17, 0.3, OWN),
    "horn": ("batch1_balloonpipe.wav", 0.5, 0.8, OWN),
    "bell": ("kit/batchcc0_churchbell_03.wav", 0.085, 2.2, ("Signature Sounds, Risan Church Bells (signaturesounds.org)", "CC0 1.0")),
    "strum": ("inst/strumstick_57.wav", 0, 1.2, VCSL),
    "bassdrum": ("cc0/vcsl/Bass Drum 2/bassdrum_hit_ff.wav", 0, 1.2, VCSL),
    "bow_74": ("inst/psaltery_bow_74.wav", 0.25, 2.0, VCSL),
    "bow_70": ("inst/psaltery_bow_70.wav", 0.25, 2.0, VCSL),
    "spic_70": ("inst/psaltery_spic_70.wav", 0, 0.9, VCSL),
    "rubber": ("kit/batch5_knife_on_rubber_1_02.wav", 0, 0.4, OWN),
    "crack": ("kit/single_knuckle_crack_1.wav", 0.09, 0.12, OWN),
    "chain_a": ("kit/batchcc0_armour_03.wav", 0, 0.7, POTS),
    "chain_b": ("kit/batchcc0_armour_01.wav", 0, 0.5, POTS),
    "plate": ("kit/batchcc0_metal_02.wav", 0, 1.2, SIG),
    "drum": ("kit/batchcc0_war_mid_01.wav", 0, 0.8, VCSL),
}


def import_clips(folder, sources):
    """Cuts clips from a folder; rows of other clips in sources.csv stay as they are."""
    os.makedirs(CLIP_DIR, exist_ok=True)
    table = os.path.join(CLIP_DIR, "sources.csv")
    with open(table, newline="", encoding="utf-8") as f:
        rows = {row[0]: row for row in csv.reader(f)}
    for name, (path, start, seconds, who) in sources.items():
        y, sr = sf.read(os.path.join(folder, path), always_2d=True)
        y = y.mean(1)
        if sr != SR:
            y = resample_poly(y, SR, sr)
        y = y[ns(start):]
        if not start:                                                       # begin at the hit itself
            y = y[max(0, int(np.argmax(np.abs(y) > 0.04 * np.abs(y).max())) - 20):]
        y = y[:ns(seconds)].copy()
        f = min(len(y), ns(0.03))
        y[-f:] *= np.linspace(1, 0, f)
        sf.write(os.path.join(CLIP_DIR, name + ".flac"), y / np.abs(y).max() * 0.9, SR, subtype="PCM_16")
        rows[name] = [name, path, "%.2f" % (len(y) / SR), *who]
    with open(table, "w", newline="", encoding="utf-8") as f:
        csv.writer(f, lineterminator="\n").writerows(rows.values())


# ------------------------------------------------------------------------------------------- Backblast
def jet(r, seconds, pitch, open_, heat):
    """Burning gas through a nozzle with a turbine behind it. pitch: the turbine in Hz; open_: the top of the roar in Hz; heat: loudness."""
    roar = moving(noise(r, seconds), 55, open_, 2) * (1 + 0.45 * wander(r, seconds, 38) + 0.3 * wander(r, seconds, 11))
    roar = resonance(resonance(roar, 145, 3, 8), 390, 4, 6)
    spit = grains(r, seconds, 170, lambda q: -q.exponential(1.0) * np.exp(-t(0.007) / 0.0016), np.clip(heat, 0, 1))         # a jet's crackle leans to one side
    roar = drive(roar * 2.2 + low(spit, 2600) * 0.5, 5, lean=0.25)
    roar = flange(roar, 1.2 + 5 * np.linspace(0, 1, len(roar)) ** 1.5 + wander(r, seconds, 3, 0.5), 0.6)
    whine = tone(r, pitch, ((1, 1), (1.503, 0.5), (2.01, 0.35), (2.76, 0.2)), voices=4, cents=16, drift=14, rate=9)
    whine = low(whine * (1 + 0.5 * wander(r, seconds, 27)), 2200)
    return (roar + 0.16 * whine) * heat


def backblast_shoot():
    r = rng("backblast_shoot")
    s = 2.5
    snap = stack(0.06, (clip("click", -9, 0.05), 0, -7), (low(noise(r, 0.03), 5000) * fall(0.03, 0.004), 0, 0))
    sub = np.sin(phase(curve(0.7, (0, 150), (0.05, 72), (0.25, 44), (0.7, 33), log=True))) * fall(0.7, 0.17, 0.001)
    body = drive(stack(0.9, (sub, 0, 0), (clip("bassdrum", -3, 0.9, fade=0.6), 0, -1), (clip("ram", -4, 0.8, fade=0.5), 0.001, -5)), 13, lean=0.15)
    gas = moving(noise(r, 0.8), 45, curve(0.8, (0, 7000), (0.04, 2600), (0.2, 700), (0.8, 180), log=True), 2) * fall(0.8, 0.15, 0.0008, 0.02)
    gas = drive(gas * 3, 8, lean=0.2)
    doors = stack(0.6, (low(clip("bounce", -11, 0.5), 2200), 0, 0), (low(clip("iron", -5, 0.5), 1800), 0, -3))
    d = 2.2
    away = jet(r, d, curve(d, (0, 240), (0.16, 610), (0.45, 560), (1.3, 270), (d, 120), log=True),
               curve(d, (0, 500), (0.14, 2700), (0.5, 1500), (1.2, 480), (d, 170), log=True),
               curve(d, (0, 0), (0.12, 1), (0.42, 0.85), (1.0, 0.33), (1.6, 0.09), (d, 0)))
    y = stack(s, (snap, 0, -5), (body, 0, 0), (gas, 0.001, -2), (doors, 0.012, -13), (away, 0.05, -6))
    y = drive(y / np.abs(y).max(), 3)
    return room(r, y, 1.3, size=0.035, wet=-15, bright=1800, dark=250)


def backblast_draw():
    """Taken in the hand; the igniter clicks; the pilot light catches and flutters."""
    r = rng("backblast_draw")
    s = 1.0
    y = stack(s, (low(clip("knock", -7, 0.25), 900), 0, -7), (low(clip("bounce", -6, 0.3), 2600), 0.02, -9))
    for at, g in ((0.13, -13), (0.2, -12), (0.27, -10)):
        place(y, band(clip("click", -5, 0.04), 700, 5000), at, g - 6)
    f = 0.68
    flame = moving(noise(r, f), curve(f, (0, 60), (0.1, 90), (f, 160)), curve(f, (0, 180), (0.07, 1300), (0.18, 520), (f, 330), log=True), 2)
    flame *= curve(f, (0, 0), (0.05, 1), (0.13, 0.55), (0.4, 0.22), (f, 0)) * (1 + 0.6 * wander(r, f, 24))
    puff = np.sin(phase(curve(0.25, (0, 60), (0.06, 118), (0.25, 62), log=True))) * fall(0.25, 0.06, 0.02)
    y += stack(s, (drive(flame * 4, 4, 0.2), 0.29, 0), (puff, 0.29, -4))
    return room(r, y, 0.4, size=0.008, wet=-16, bright=3000)


def shell(r, y, at, semis):
    """A fat shell slides into the chamber: a scrape, then a hollow thoonk."""
    slide = moving(noise(r, 0.09), curve(0.09, (0, 500), (0.09, 1100)), curve(0.09, (0, 1600), (0.09, 3200)), 2) * curve(0.09, (0, 0), (0.07, 1), (0.09, 0))
    pipe = struck(r, 0.22, 172 * 2 ** (semis / 12), ((1, 0, 0.05), (2.7, -9, 0.022), (4.9, -17, 0.012)), 0.006)
    y += stack(len(y) / SR, (slide, at - 0.085, -17), (pipe, at, -8), (clip("tube", -5 + semis, 0.18), at, -9), (low(clip("bounce", -3 + semis, 0.12), 3000), at + 0.004, -14))


def backblast_reload(seconds, feed):
    r = rng("backblast_reload")
    y = np.zeros(ns(seconds))
    # the latch, and the barrels drop open on a heavy hinge
    y += stack(seconds, (band(clip("click", -8, 0.05), 400, 5000), 0, -13), (low(clip("bounce", -9, 0.5), 2800), 0.035, -4), (low(clip("knock", -8, 0.3), 700), 0.04, -6))
    # steam: bursts out, closes down, spits at the end
    h = max(0.45, feed - 0.42)
    steam = moving(noise(r, h), curve(h, (0, 500), (0.06, 1300), (h, 700), log=True), curve(h, (0, 1500), (0.05, 6000), (h, 1900), log=True), 2)
    steam *= curve(h, (0, 0), (0.04, 1), (h * 0.5, 0.55), (h, 0)) * (1 + 0.5 * wander(r, h, 30))
    y += stack(seconds, (steam, 0.075, -6), (grains(r, h, 26, tick(500, 1700, 0.012), curve(h, (0, 0.2), (h * 0.5, 1), (h, 0.4))), 0.12, -19))
    shell(r, y, feed - 0.32, 0)
    shell(r, y, feed - 0.1, 2)
    # and slams shut; a tongue of flame answers
    shut = min(seconds - 0.25, feed + 0.17)
    puff = moving(noise(r, 0.3), 70, curve(0.3, (0, 1500), (0.3, 250), log=True), 2) * fall(0.3, 0.07, 0.02)
    y += stack(seconds, (drive(stack(0.5, (low(clip("iron", -2, 0.45), 2600), 0, 0), (clip("ram", -1, 0.4), 0, -1), (low(clip("metal", -9, 0.3), 3000), 0.004, -4)), 5), shut, 0), (puff, shut + 0.05, -10))
    return room(r, y, 0.5, size=0.01, wet=-17, bright=3000)


# ------------------------------------------------------------------------------------------- Constellation
GLASS = ((1, 0, 0.30), (2.004, -11, 0.2), (2.64, -15, 0.1), (4.70, -21, 0.035))      # the last two: measured from a struck glass


def bowed(r, seconds, freq):
    """A bowed string from the recording, twice, a hair apart, so that it breathes."""
    name = "bow_74" if freq > 520 else "bow_70"
    own = 440 * 2 ** ((int(name[-2:]) - 57) / 12)                                       # it sounds an octave above its number
    out = np.zeros(ns(seconds))
    for k, cents in enumerate((-5, 6)):
        semis = 12 * np.log2(freq / own) + cents / 100
        place(out, clip(name, semis, seconds, start=0.1 + 0.13 * k), 0)
    return low(out, 2600, 4)                                                              # as recorded it is nearly all shriek


def constellation_shoot():
    r = rng("constellation_shoot")
    s = 1.9
    x = t(0.012)
    wave = np.interp(x, (0, 0.0004, 0.0022, 0.0028, 0.012), (0, 1, -0.8, 0, 0))           # the pressure wave of a fast bullet: up, down, gone
    crack = stack(0.2, (low(wave, 6500), 0, 0),
                  (moving(noise(r, 0.12), curve(0.12, (0, 1100), (0.12, 500), log=True), curve(0.12, (0, 6500), (0.03, 3500), (0.12, 1500), log=True), 2) * fall(0.12, 0.013, 0.0004), 0, 0))
    knock = drive(stack(0.25, (np.sin(phase(curve(0.2, (0, 420), (0.02, 190), (0.2, 95), log=True))) * fall(0.2, 0.035), 0, 0), (clip("knock", -2, 0.2), 0, -4)), 5)
    action = stack(0.2, (band(clip("tin", -3, 0.08), 600, 6000), 0.035, 0), (band(clip("click", -7, 0.05), 500, 5000), 0.075, -5))
    # what hangs after it: an open chord on glass and a bowed string that swells after the crack and fades unevenly
    h = 1.6
    hang = np.zeros(ns(h))
    for f, g, at in ((587.33, -5, 0), (880.0, 0, 0.03), (1174.66, -3, 0.06), (1318.5, -10, 0.11)):
        v = bowed(r, h, f)
        v = v * np.interp(t(h)[:len(v)], (0, 0.09 + at, 0.35, 0.8, h), (0, 1, 0.55, 0.16, 0)) * (1 + 0.35 * wander(r, h, 6)[:len(v)])
        hang += stack(h, (v, 0, g))
        hang += stack(h, (struck(r, h - at, f, GLASS, 0.0016) * np.clip(t(h - at) / 0.02, 0, 1), at, g - 7))
    dust = grains(r, 0.7, 42, lambda q: np.sin(2 * np.pi * q.choice((2349, 2637, 2960, 3520)) * t(0.05)) * np.exp(-t(0.05) / 0.011) * np.clip(t(0.05) / 0.002, 0, 1),
                  curve(0.7, (0, 1), (0.7, 0.05)))
    dry = stack(s, (crack, 0, 0), (knock, 0, -2), (action, 0, -15))
    wet = stack(s, (hang, 0.045, -13), (dust, 0.09, -25))
    y = room(r, dry, 0.35, size=0.012, wet=-19, bright=4000)
    wide = room(r, stack(s, (crack, 0, -4), (hang, 0.045, -13)), 1.5, size=0.05, wet=-16, bright=3500, dark=900, gap=0.03) - stack(s, (crack, 0, -4), (hang, 0.045, -13))
    return y + wet + wide


def constellation_draw():
    """Brass rings turn and find their places, the chart lights: three soft notes and a breath of string."""
    r = rng("constellation_draw")
    s = 1.25
    y = stack(s, (low(clip("knock", 2, 0.15), 1500), 0, -12), (band(clip("tin", -6, 0.1), 500, 5000), 0.015, -14))
    at, step = 0.07, 0.026
    for k in range(11):                                                                     # the teeth, slowing down
        y += stack(s, (band(clip("click", -4 + r.uniform(-1, 1), 0.03), 1200, 6000), at, -26 + r.uniform(-2, 2)),
                   (struck(r, 0.05, 1480 * r.uniform(0.97, 1.03), ((1, 0, 0.008), (1.63, -5, 0.005))), at, -25))
        at += step
        step *= 1.14
    y += stack(s, (band(clip("metal", 1, 0.12), 500, 4500), at + 0.01, -17))
    for k, (f, when) in enumerate(((587.33, 0.2), (880, 0.34), (1318.5, 0.48))):
        note = struck(r, 0.75, f, GLASS, 0.0016) * np.clip(t(0.75) / 0.006, 0, 1)
        y += stack(s, (note, when, -9 - 1.5 * k))
    v = bowed(r, 0.95, 587.33)
    v *= np.interp(np.arange(len(v)) / SR, (0, 0.35, 0.95), (0, 1, 0)) ** 1.5
    y += stack(s, (v, 0.25, -11))
    return room(r, y, 0.9, size=0.03, wet=-16, bright=4000, dark=1000, extra=0.2)


def star(take):
    """A star is lit. G5, so that the game's first step (0.75) is D5: a struck glass, the string under it, a pinch of dust."""
    r = rng("wonder_star%d" % take)
    s, f = 1.3, 783.99
    hit = band(clip(("glass_a", "glass_b", "glass_c")[take], -5, 0.12), 900, 5500)
    ring = struck(r, s, f, GLASS, 0.0018)
    v = bowed(r, s, f)
    v *= np.interp(np.arange(len(v)) / SR, (0, 0.07, 0.25, 0.7, s), (0, 1, 0.5, 0.12, 0)) * (1 + 0.3 * wander(r, s, 6)[:len(v)])
    dust = grains(r, 0.4, 30, lambda q: np.sin(2 * np.pi * f * q.choice((2, 3, 4)) * t(0.04)) * np.exp(-t(0.04) / 0.009) * np.clip(t(0.04) / 0.002, 0, 1), curve(0.4, (0, 1), (0.4, 0)))
    y = stack(s, (ring, 0, 0), (hit, 0, -11), (v, 0.005, -6), (dust, 0.05, -21))
    return room(r, y, 1.0, size=0.03, wet=-17, bright=3500, dark=1000, extra=0.1)


def wire(take):
    """Something walks into a line: a taut thread is plucked, and the pluck runs away along it."""
    r = rng("wonder_wire%d" % take)
    s = 0.55
    pluck = low(clip("spic_70", -13 + (0, 2, -2)[take], 0.45), 2000, 4) * fall(0.45, 0.11, 0.0005)
    run = np.sin(phase(curve(0.13, (0, 2300), (0.02, 1050), (0.13, 400), log=True))) * fall(0.13, 0.026, 0.001)
    shard = band(clip(("glass_b", "glass_c", "glass_a")[take], -13, 0.1), 500, 2800)
    y = stack(s, (pluck, 0, 0), (run, 0, -6), (run, 0.055, -13), (run, 0.11, -20), (shard, 0, -15))
    return room(r, y, 0.5, size=0.02, wet=-18, bright=3500, dark=1000)


# ------------------------------------------------------------------------------------------- Last Rites
CHURCH = ((0.5, -7, 0.40), (1, 0, 0.30), (1.207, -5, 0.24), (2.02, -5, 0.16), (2.6, -10, 0.10), (3.04, -12, 0.07), (4.18, -15, 0.04))      # measured from the bell


def breath(r, seconds, a, b):
    """Air let out: a candle blown out, or a cold draught. a, b: where it starts and ends, Hz."""
    return moving(noise(r, seconds), curve(seconds, (0, a * 0.5), (seconds, b * 0.5), log=True), curve(seconds, (0, a * 1.8), (seconds, b * 1.6), log=True), 2) \
        * np.sin(np.pi * np.linspace(0, 1, ns(seconds)) ** 0.45)


def match(r):
    """A match: dragged over the box, catches, flares, settles."""
    s = 0.62
    drag = grains(r, 0.12, 700, tick(1500, 5200, 0.003), curve(0.12, (0, 0.3), (0.12, 1))) * curve(0.12, (0, 0.4), (0.1, 1), (0.12, 0.6))
    flare = moving(noise(r, 0.5), curve(0.5, (0, 900), (0.5, 250), log=True), curve(0.5, (0, 2500), (0.06, 5500), (0.5, 900), log=True), 2)
    flare *= curve(0.5, (0, 0), (0.035, 1), (0.14, 0.4), (0.5, 0)) * (1 + 0.5 * wander(r, 0.5, 40))
    return stack(s, (drag, 0, -4), (flare, 0.1, 0))


def fumble(r, seconds, a, b):
    """The hand between two magazines: cloth, a pocket, small knocks. Quiet; without it a reload has a hole in it."""
    d = b - a
    cloth = moving(noise(r, d), 250, 1700, 2) * np.clip(wander(r, d, 9), 0, 1) ** 1.5 * np.sin(np.pi * np.linspace(0, 1, ns(d)))
    return stack(seconds, (cloth, a, -14), (low(clip("knock", 3, 0.1), 1600), a + d * 0.42, -16), (low(clip("tube", -2, 0.1), 1800), a + d * 0.7, -15), (low(clip("metal", -2, 0.08), 2600), a + d * 0.72, -20))


def last_rites_shoot():
    r = rng("last_rites_shoot")
    s = 1.5
    thump = np.sin(phase(curve(0.32, (0, 210), (0.025, 92), (0.32, 50), log=True))) * fall(0.32, 0.075, 0.0008)
    body = drive(stack(0.35, (thump, 0, 0), (clip("knock", -6, 0.33), 0, -3)), 9, lean=0.2)
    snap = stack(0.09, (low(clip("click", -7, 0.05), 4200), 0, -5), (moving(noise(r, 0.08), 350, curve(0.08, (0, 5000), (0.08, 900), log=True), 2) * fall(0.08, 0.012), 0, 0))
    slide = low(clip("metal", -3, 0.14), 3200)
    toll = low(clip("bell", 0, 1.35, fade=0.9), 2400) * curve(1.35, (0, 0), (0.03, 1), (1.35, 0.5))[:ns(1.35)]
    y = stack(s, (body, 0, 0), (snap, 0, -2), (slide, 0.03, -17), (toll, 0.004, -11), (breath(r, 0.42, 1500, 420), 0.15, -18))
    return room(r, y, 0.7, size=0.012, wet=-18, bright=2200, dark=500)


def last_rites_draw():
    """Taken from under a coat; one match; far off, one bell."""
    r = rng("last_rites_draw")
    y = stack(1.5, (low(clip("knock", -4, 0.2), 900), 0, -7), (match(r), 0.08, 0), (low(clip("bell", 0, 1.1, fade=0.8), 1500), 0.3, -8))
    return room(r, y, 0.8, size=0.02, wet=-15, bright=2000, dark=500)


def last_rites_reload(seconds, feed):
    r = rng("last_rites_reload")
    y = stack(seconds, (low(clip("metal", -5, 0.2), 3000), 0.22, -6), (low(clip("scrape", -4, 0.2), 1800), 0.25, -15),
              (low(clip("knock", -3, 0.2), 1500), feed - 0.05, -3), (low(clip("metal", -2, 0.2), 3500), feed - 0.045, -5))
    y += fumble(r, seconds, 0.42, feed - 0.12)
    left = seconds - feed
    y += stack(seconds, (match(r), feed + 0.02, -6))
    n = 6
    for k in range(n):                                                                      # it goes from wick to wick
        w = 0.16
        catch = moving(noise(r, w), 180 + 50 * k, curve(w, (0, 500), (0.03, 1500 + 160 * k), (w, 500), log=True), 2) * curve(w, (0, 0), (0.02, 1), (w, 0))
        y += stack(seconds, (catch, feed + 0.18 + k * (left - 0.34) / n, -8))
    y += stack(seconds, (low(clip("bell", 12, 0.5, fade=0.4), 2600), seconds - 0.5, -11))
    return room(r, y, 0.5, size=0.012, wet=-18, bright=2500, dark=600)


def toll(take):
    """One of the magazine's shots again. The game sends one every 0.1 s, rising: the ring is short and has no bottom, or seven would be mud."""
    r = rng("wonder_toll%d" % take)
    s = 0.95
    ring = struck(r, s, 294, CHURCH, 0.0022)
    strike = band(clip("bell", 0, 0.16), 250, 3500)
    ghost = np.sin(phase(curve(0.12, (0, 520), (0.03, 230), (0.12, 130), log=True))) * fall(0.12, 0.03, 0.0008)
    y = stack(s, (ring, 0, -2), (strike, 0, -3), (ghost, 0, -3), (breath(r, 0.3, 700, 1700), 0.02, -13))
    return room(r, high(y, 170), 0.5, size=0.025, wet=-19, bright=2500, dark=800)


# ------------------------------------------------------------------------------------------- Quartermaster
def hum(r, seconds, shape, dirt=1.0):
    """Mains hum of old valves: a buzzing 100 Hz that never sits quite still."""
    f = 100 * (1 + 0.006 * wander(r, seconds, 5))
    y = sum(g * np.sin(phase(f * k, r.uniform(0, 6))) for k, g in ((1, 1), (2, 0.8), (3, 0.45 * dirt), (4, 0.3 * dirt), (6, 0.25 * dirt), (9, 0.12 * dirt)))
    return y * shape * (1 + 0.15 * wander(r, seconds, 13))


def relay(r, semis=0.0):
    """A telephone exchange relay: two tiny contacts and the arm behind them."""
    return stack(0.06, (band(clip("click", -9 + semis, 0.035), 600, 4200), 0, 0), (clip("tube", 7 + semis, 0.05), 0.002, -4), (band(clip("tin", -2 + semis, 0.03), 700, 4000), 0.011, -9))


def quartermaster_shoot():
    r = rng("quartermaster_shoot")
    knock = np.sin(phase(curve(0.13, (0, 300), (0.012, 150), (0.13, 92), log=True))) * fall(0.13, 0.022, 0.0006)
    snap = band(noise(r, 0.05), 600, 3800) * fall(0.05, 0.0065, 0.0003)
    key = band(clip("tin", -6, 0.06), 500, 3800)
    back = low(clip("metal", -1, 0.06), 3000)
    y = drive(stack(0.17, (knock, 0, 0), (clip("knock", 1, 0.1), 0, -5), (snap, 0, 0), (key, 0.001, -7)), 6, lean=0.15)
    return stack(0.17, (y, 0, 0), (back, 0.048, -15), (hum(r, 0.15, fall(0.15, 0.05)), 0, -17))


def tubes_on(r, y, at, seconds, count):
    """The figures come up one by one, the hum behind them."""
    for k in range(count):
        y += stack(len(y) / SR, (relay(r, r.uniform(-1, 1) + 0.4 * k), at + k * 0.062 + r.uniform(0, 0.008), -7))
    glow = hum(r, seconds, curve(seconds, (0, 0), (seconds * 0.45, 1), (seconds * 0.75, 0.6), (seconds, 0)))
    y += stack(len(y) / SR, (glow, at, -9))
    return y


def quartermaster_draw():
    r = rng("quartermaster_draw")
    y = stack(0.75, (low(clip("knock", -2, 0.15), 1500), 0, -3), (low(clip("bounce", -4, 0.15), 3000), 0.01, -11))
    return tubes_on(r, y, 0.12, 0.62, 5)


def quartermaster_reload(seconds, feed):
    r = rng("quartermaster_reload")
    off = np.sin(phase(curve(0.32, (0, 200), (0.32, 58), log=True))) * fall(0.32, 0.1, 0.004)
    y = stack(seconds, (relay(r, -3), 0, -2), (off, 0.01, -9), (hum(r, 0.2, fall(0.2, 0.05)), 0.01, -10),
              (low(clip("metal", -5, 0.18), 3000), 0.34, -2), (low(clip("tube", -3, 0.12), 2000), 0.36, -5),
              (low(clip("bounce", -5, 0.25), 3000), feed - 0.06, 0), (low(clip("knock", -5, 0.2), 900), feed - 0.055, -2),
              (low(clip("metal", -2, 0.1), 3500), feed + 0.12, -4), (low(clip("bounce", -1, 0.12), 3200), feed + 0.19, -3))
    y += fumble(r, seconds, 0.55, feed - 0.12)
    left = seconds - feed - 0.24
    return tubes_on(r, y, feed + 0.24, left, int(left / 0.068))


def supply(take):
    """Rounds counted over: four relays, and the bell of a typewriter at the end of its line."""
    r = rng("wonder_supply%d" % take)
    y = np.zeros(ns(0.5))
    for k in range(4):
        y += stack(0.5, (relay(r, k * 0.8 + r.uniform(-0.6, 0.6)), k * 0.042 + r.uniform(0, 0.005), -5))
    ding = low(clip("ring", -4, 0.3, fade=0.2), 3200)
    return y + stack(0.5, (ding, 0.175, -1), (low(clip("knock", 5, 0.06), 1800), 0.172, -9))


# ------------------------------------------------------------------------------------------- Double Helix
def bubble(low_, high_):
    """A grain maker: one bubble; its note climbs as it closes."""
    def make(q):
        f = np.exp(q.uniform(np.log(low_), np.log(high_)))
        x = t(0.075)
        tau = 0.010 + 5 / f
        return np.sin(2 * np.pi * f * (x + q.uniform(1.5, 5) * x * x)) * np.exp(-x / tau) * np.clip(x / 0.002, 0, 1)
    return make


def twins(r, seconds, base, turns):
    """Two soft voices winding round each other: as one climbs the other falls, and they change places in loudness."""
    w = 2 * np.pi * turns * np.linspace(0, 1, ns(seconds))
    soft = ((1, 1), (2, 0.22), (3, 0.07))
    a = tone(r, base * 2 ** (np.sin(w) * 3.5 / 12), soft, voices=2, cents=9) * (0.65 + 0.35 * np.cos(w))
    b = tone(r, base * 1.498 * 2 ** (-np.sin(w) * 3.5 / 12), soft, voices=2, cents=9) * (0.65 - 0.35 * np.cos(w))
    return a + 0.8 * b


def double_helix_shoot():
    r = rng("double_helix_shoot")
    s = 0.2
    v = twins(r, 0.17, 330, 1.5) * fall(0.17, 0.045, 0.004)
    push = np.sin(phase(curve(0.09, (0, 260), (0.09, 105), log=True))) * fall(0.09, 0.02, 0.001)
    puff = moving(noise(r, 0.06), 400, curve(0.06, (0, 3200), (0.06, 900), log=True), 2) * fall(0.06, 0.009, 0.0006)
    return stack(s, (push, 0, 0), (puff, 0, -5), (v, 0.002, -2), (low(clip("drip", 5, 0.09), 2500), 0.012, -10))


def slosh(r, seconds, a, b):
    """Liquid moving in a glass vessel: a hollow note that wanders from a to b."""
    y = moving(noise(r, seconds), curve(seconds, (0, a * 0.7), (seconds, b * 0.7), log=True), curve(seconds, (0, a * 1.35), (seconds, b * 1.35), log=True), 4)
    return y * (0.6 + 0.5 * wander(r, seconds, 12))


def double_helix_draw():
    r = rng("double_helix_draw")
    y = stack(0.85, (low(clip("tube", 1, 0.12), 2500), 0, -3), (low(clip("glass_b", -10, 0.2), 2600), 0.015, -12),
              (slosh(r, 0.4, 420, 760) * curve(0.4, (0, 0), (0.12, 1), (0.4, 0)), 0.04, -6),
              (grains(r, 0.6, 30, bubble(380, 1100), curve(0.6, (0, 0.4), (0.2, 1), (0.6, 0.1))), 0.12, 0))
    return room(r, y, 0.25, size=0.006, wet=-17, bright=3000)


def double_helix_reload(seconds, feed):
    r = rng("double_helix_reload")
    d = max(0.5, feed - 0.5)
    drain = slosh(r, d, 900, 230) * curve(d, (0, 0), (0.05, 1), (d * 0.7, 0.8), (d, 0))
    gulp = grains(r, d, 15, bubble(170, 420), curve(d, (0, 0.5), (d, 1)))
    y = stack(seconds, (low(clip("tube", -2, 0.15), 2200), 0.04, -2), (drain, 0.08, -6), (gulp, 0.12, -3),
              (low(clip("tube", 3, 0.12), 2600), d + 0.16, -3),                                # the old vial comes off with a pop
              (low(clip("knock", -1, 0.2), 1600), feed - 0.02, -2), (low(clip("glass_a", -9, 0.25), 2600), feed - 0.015, -9))
    left = seconds - feed
    y += stack(seconds, (grains(r, left - 0.12, 48, bubble(320, 1150), curve(left - 0.12, (0, 0.3), (left - 0.12, 1))), feed + 0.06, -3))
    w = min(0.55, left - 0.05)
    y += stack(seconds, (twins(r, w, 330, 2.5) * curve(w, (0, 0), (w * 0.7, 1), (w, 0)), seconds - w, -5))
    return room(r, y, 0.25, size=0.006, wet=-18, bright=3000)


def lock(take):
    """A monster in the window: two drops of water, no more."""
    r = rng("wonder_lock%d" % take)
    f = 640 * 2 ** ((0, 1, -1)[take] / 12)
    drop = lambda g: np.sin(2 * np.pi * g * (t(0.06) + 1.8 * t(0.06) ** 2)) * np.exp(-t(0.06) / 0.014) * np.clip(t(0.06) / 0.003, 0, 1)      # noqa: E731
    return stack(0.15, (drop(f), 0, -2), (drop(f * 1.335), 0.055 + r.uniform(0, 0.006), 0))


# ------------------------------------------------------------------------------------------- Rebound
def spring(r, seconds, base, quick, slow, bend):
    """A heavy coil let go: its note wobbles, fast at first and then slower, and the coils clash."""
    x = t(seconds)
    wob = np.sin(phase(curve(seconds, (0, quick), (seconds, slow), log=True), 1.2)) * np.exp(-x / (seconds * 0.38))
    f = base * 2 ** (bend * wob / 12) * 2 ** (-2.5 * x / seconds / 12)
    y = tone(r, f, ((1, 1), (2.09, 0.6), (3.36, 0.42), (5.1, 0.2), (7.2, 0.1)), voices=2, cents=11, drift=8)
    y = y * (1 + 0.45 * wob) + 0.12 * fm(f * 2.7, 1.414, 1.5 * np.exp(-x / 0.1))
    return drive(y * 1.4, 4) * fall(seconds, seconds * 0.27, 0.004)


def rebound_shoot():
    r = rng("rebound_shoot")
    s = 1.25
    sub = np.sin(phase(curve(0.4, (0, 190), (0.03, 88), (0.4, 47), log=True))) * fall(0.4, 0.085, 0.0008)
    boom = drive(stack(0.5, (sub, 0, 0), (clip("ram", 2, 0.45), 0, -4)), 9, lean=0.1)
    blast = moving(noise(r, 0.25), 200, curve(0.25, (0, 5200), (0.05, 1700), (0.25, 400), log=True), 2) * fall(0.25, 0.035, 0.0005)
    y = stack(s, (boom, 0, 0), (blast, 0, -2), (low(clip("bounce", -4, 0.3), 3000), 0.004, -9), (spring(r, 1.1, 175, 21, 8, 5), 0.02, -2.5))
    return room(r, y, 0.6, size=0.02, wet=-18, bright=2800, dark=500)


def magnet(r, seconds, f, shape):
    """An electromagnet: a square, throbbing hum with iron rattling in it."""
    y = tone(r, f, tuple((k, 1 / k) for k in (1, 2, 3, 5, 7, 9)), voices=3, cents=12, drift=6)
    return drive(low(y, 1500) * (1 + 0.35 * np.sin(phase(np.full(len(f), 13.0)))), 5) * shape


def rebound_draw():
    r = rng("rebound_draw")
    s = 0.95
    n = 0.75
    y = stack(s, (low(clip("bounce", -6, 0.3), 2600), 0, -3), (low(clip("knock", -5, 0.2), 900), 0, -5),
              (magnet(r, n, curve(n, (0, 48), (0.22, 73), (n, 73)), curve(n, (0, 0), (0.2, 1), (0.42, 0.7), (n, 0))), 0.1, 0),
              (low(clip("metal", -7, 0.15), 2600), 0.3, -6), (spring(r, 0.4, 260, 24, 13, 3), 0.31, -13))
    return room(r, y, 0.3, size=0.01, wet=-18, bright=2500)


def recall():
    """The magnet takes hold and the shot comes home: the gun's own shot running backward into a clank."""
    r = rng("wonder_recall")
    s, home = 0.68, 0.585
    back = rebound_shoot()[:ns(home)][::-1] * np.linspace(0, 1, ns(home)) ** 1.3
    f = curve(home, (0, 62), (home, 235), log=True)
    pull = magnet(r, home, f, np.linspace(0.12, 1, ns(home)) ** 1.6)
    rush = moving(noise(r, home), curve(home, (0, 250), (home, 900), log=True), curve(home, (0, 700), (home, 4200), log=True), 2) * np.linspace(0, 1, ns(home)) ** 2.2
    specks = grains(r, home, 75, lambda q: np.sin(2 * np.pi * q.uniform(900, 2400) * (t(0.03) + 6 * t(0.03) ** 2)) * np.sin(np.pi * t(0.03) / 0.03) ** 2, np.linspace(0.05, 1, ns(home)) ** 1.5)
    y = stack(s, (low(clip("metal", -8, 0.12), 2500), 0, -9), (back, 0, -3), (pull, 0, -4), (rush, 0, -4), (specks, 0, -13))
    return y + stack(s, (low(clip("bounce", -5, 0.09), 3000), home, -1), (low(clip("knock", -6, 0.09), 900), home, -3))


def catch(take):
    """A pellet snaps onto the magnet: a small click of iron on iron, stuck at once."""
    r = rng("wonder_catch%d" % take)
    return stack(0.1, (band(clip("metal", (2, 3, 1)[take], 0.05), 350, 3600), 0, 0), (low(clip("tube", 4, 0.06), 2200), 0.001, -3),
                 (struck(r, 0.07, 690 * (1, 1.04, 0.96)[take], ((1, 0, 0.012), (2.3, -8, 0.006)), 0.01), 0, -7))


# ------------------------------------------------------------------------------------------- the three shared weapons
SAW = tuple((k, 1 / k) for k in range(1, 13))


def warm(r, seconds, notes, top, voices=4):
    """A synthesizer chord with some width in it, seen through a filter that moves."""
    n = ns(seconds)
    y = sum(tone(r, np.full(n, f), SAW, voices=voices, cents=9, drift=6, rate=4) for f in notes)
    return moving(y, 60, top, 3)


def glimmer_lance_shoot():
    r = rng("glimmer_lance_shoot")
    s = 0.8
    bolt = tone(r, curve(0.3, (0, 1750), (0.03, 880), (0.12, 440), (0.3, 330), log=True), SAW, voices=3, cents=14)
    bolt = moving(bolt, 120, curve(0.3, (0, 4200), (0.3, 500), log=True), 3) * fall(0.3, 0.06, 0.002)
    kick = np.sin(phase(curve(0.14, (0, 240), (0.14, 80), log=True))) * fall(0.14, 0.032, 0.001)
    after = warm(r, 0.65, (440, 554.37, 659.26), curve(0.65, (0, 700), (0.09, 2700), (0.65, 450), log=True)) * curve(0.65, (0, 0), (0.05, 1), (0.25, 0.35), (0.65, 0))
    y = stack(s, (bolt, 0, 0), (kick, 0, -1), (band(clip("click", -8, 0.04), 500, 4000), 0, -9), (after, 0.03, -11))
    return room(r, y, 0.6, size=0.02, wet=-17, bright=3500, dark=900)


def burst():
    """A bolt lands: light blooms and folds up again."""
    r = rng("wonder_burst")
    s = 1.0
    bloom = warm(r, 0.9, (220, 440, 554.37, 659.26, 880), curve(0.9, (0, 500), (0.045, 3800), (0.3, 1300), (0.9, 300), log=True)) * curve(0.9, (0, 0.2), (0.03, 1), (0.25, 0.4), (0.9, 0))
    thump = np.sin(phase(curve(0.25, (0, 210), (0.25, 62), log=True))) * fall(0.25, 0.055, 0.001)
    y = stack(s, (thump, 0, 0), (moving(noise(r, 0.2), 300, curve(0.2, (0, 4500), (0.2, 700), log=True), 2) * fall(0.2, 0.03, 0.001), 0, -6), (bloom, 0, -1), (low(clip("strum", 12, 0.6, fade=0.5), 3000), 0.01, -9))
    return room(r, y, 0.7, size=0.025, wet=-16, bright=3200, dark=900)


def bubble_burster_shoot():
    r = rng("bubble_burster_shoot")
    s = 0.42
    f = curve(0.2, (0, 118), (0.05, 205), (0.2, 330), log=True)
    blow = tone(r, f, ((1, 1), (2, 0.45), (3, 0.2)), voices=2, cents=10, drift=20, rate=14) * (1 + 0.5 * np.sin(phase(curve(0.2, (0, 34), (0.2, 20))))) * fall(0.2, 0.07, 0.007)
    rubber = low(clip("horn", 5, 0.16, start=0.1, fade=0.1), 1400) * curve(0.16, (0, 0), (0.012, 1), (0.16, 0.2))[:ns(0.16)]
    air = moving(noise(r, 0.14), 250, curve(0.14, (0, 1800), (0.14, 700), log=True), 2) * fall(0.14, 0.035, 0.003)
    y = stack(s, (blow, 0, 0), (rubber, 0, -7), (air, 0, -7), (grains(r, 0.3, 26, bubble(450, 1300), curve(0.3, (0, 1), (0.3, 0.2))), 0.05, -8))
    return room(r, y, 0.2, size=0.006, wet=-19, bright=2500)


def pop(take):
    """The film breaks: a round pop, and a few droplets."""
    r = rng("wonder_pop%d" % take)
    f = (430, 480, 385)[take]
    p = np.sin(phase(curve(0.07, (0, f), (0.03, f * 2.1), (0.07, f * 2.6), log=True))) * fall(0.07, 0.014, 0.0015)
    snap = band(noise(r, 0.02), 900, 5000) * fall(0.02, 0.003, 0.0003)
    y = stack(0.3, (p, 0, 0), (snap, 0, -7), (low(clip("drip", 3 + take, 0.2), 2600), 0.03, -9), (grains(r, 0.2, 40, bubble(900, 1900), curve(0.2, (0, 1), (0.2, 0))), 0.035, -13))
    return room(r, y, 0.2, size=0.007, wet=-18, bright=3000)


def arc(r, seconds, rate, top, shape):
    """An electric arc: ragged sparks that come in clumps, with the buzz they make together."""
    beat = np.sin(phase(rate * (1 + 0.12 * wander(r, seconds, 30))))
    y = noise(r, seconds) * np.clip(beat, 0, 1) ** 6 * (0.4 + 0.6 * np.abs(wander(r, seconds, 45)))
    y = moving(drive(y, 16), 220, top, 2)
    return resonance(y, 1150, 3, 7) * shape


def sing(r, seconds, freq, shape):
    """A throat in the storm: a buzzing tone through two vowels, "oh" to "ah"."""
    y = tone(r, freq, tuple((k, 1 / k) for k in range(1, 20)), voices=3, cents=13, drift=18, rate=9)
    k = np.linspace(0, 1, len(y))
    oh = resonance(resonance(low(y, 900), 450, 5, 12), 800, 6, 9)
    ah = resonance(resonance(low(y, 1800), 750, 5, 12), 1200, 6, 9)
    return (oh * (1 - k) + ah * k) * shape


def storm_singer_shoot():
    r = rng("storm_singer_shoot")
    s = 0.34
    crack = moving(noise(r, 0.09), 300, curve(0.09, (0, 4000), (0.09, 900), log=True), 2) * fall(0.09, 0.011, 0.0004)
    push = np.sin(phase(curve(0.1, (0, 230), (0.1, 90), log=True))) * fall(0.1, 0.022, 0.0008)
    y = stack(s, (crack, 0, -1), (push, 0, 0), (arc(r, 0.2, 105, 2700, fall(0.2, 0.05, 0.001)), 0, -4),
              (sing(r, 0.24, curve(0.24, (0, 330), (0.05, 247), (0.24, 220), log=True), curve(0.24, (0, 0), (0.012, 1), (0.1, 0.35), (0.24, 0))), 0.004, -5))
    return y


def zap(take):
    """Lightning jumps from one to the next."""
    r = rng("wonder_zap%d" % take)
    k = (1, 1.12, 0.89)[take]
    s = 0.42
    y = stack(s, (moving(noise(r, 0.12), 400, curve(0.12, (0, 4000), (0.12, 900), log=True), 2) * fall(0.12, 0.012, 0.0004), 0, 0),
              (arc(r, 0.36, 125 * k, curve(0.36, (0, 3000), (0.36, 1300), log=True), fall(0.36, 0.085, 0.001)), 0, -2),
              (sing(r, 0.3, curve(0.3, (0, 294 * k), (0.06, 440 * k), (0.3, 247 * k), log=True), curve(0.3, (0, 0), (0.03, 1), (0.3, 0))), 0.01, -6))
    return room(r, y, 0.3, size=0.015, wet=-17, bright=3000)


def shared_draw():
    """The Eclipse Nexus's weapons wake: something handled, a small chord opens."""
    r = rng("shared_draw")
    s = 0.75
    y = stack(s, (low(clip("knock", 0, 0.15), 1800), 0, -4), (low(clip("tube", 2, 0.1), 2500), 0.02, -9),
              (warm(r, 0.65, (220, 329.63, 440, 554.37), curve(0.65, (0, 250), (0.25, 2300), (0.65, 500), log=True)) * curve(0.65, (0, 0), (0.18, 1), (0.65, 0)), 0.05, 0))
    return room(r, y, 0.4, size=0.015, wet=-17, bright=3000)


def shared_put_away():
    r = rng("shared_put_away")
    s = 0.55
    y = stack(s, (warm(r, 0.42, (220, 329.63, 440), curve(0.42, (0, 1900), (0.42, 180), log=True)) * curve(0.42, (0, 0), (0.02, 1), (0.42, 0)), 0, 0), (low(clip("knock", -3, 0.2), 1100), 0.25, -4))
    return room(r, y, 0.3, size=0.012, wet=-18, bright=2500)


def shared_reload(seconds):
    """A cell out, a cell in, and it charges up until it locks."""
    r = rng("shared_reload")
    inn, end = seconds * 0.42, seconds - 0.16
    c = end - inn - 0.05
    charge = tone(r, curve(c, (0, 82), (c, 330), log=True), SAW, voices=3, cents=12)
    charge = moving(charge, 60, curve(c, (0, 260), (c, 2400), log=True), 3) * np.linspace(0.15, 1, ns(c)) * (1 + 0.4 * np.sin(phase(curve(c, (0, 7), (c, 22)))))
    y = stack(seconds, (low(clip("tube", -2, 0.15), 2500), 0.12, -3), (low(clip("metal", -6, 0.2), 2500), 0.13, -6), (low(clip("knock", -4, 0.2), 1000), inn, -1), (low(clip("bounce", -5, 0.2), 2600), inn, -4),
              (charge, inn + 0.05, -5), (low(clip("metal", 0, 0.12), 3200), end, -1), (low(clip("ring", -5, 0.16), 3000), end, -8))
    y += fumble(r, seconds, 0.3, inn - 0.1)
    return room(r, y, 0.25, size=0.01, wet=-19, bright=2800)


def engine():
    """The Eclipse Nexus: a coin's clunk, the drum spins up, lightning finds the gun, and it opens its eyes."""
    r = rng("wonder_engine")
    s, land = 2.6, 1.55
    f = curve(land, (0, 48), (land, 196), log=True)
    drum = moving(tone(r, f, SAW, voices=4, cents=14, drift=9), 40, curve(land, (0, 220), (land, 2600), log=True), 3) * np.linspace(0.2, 1, ns(land)) * (1 + 0.5 * np.sin(phase(curve(land, (0, 4), (land, 19)))))
    y = stack(s, (low(clip("bounce", -6, 0.4), 2800), 0, -4), (low(clip("knock", -6, 0.3), 900), 0, -3), (drum, 0.05, -3))
    for at, d in ((0.5, 0.16), (0.86, 0.2), (1.12, 0.17), (1.32, 0.22)):
        y += stack(s, (arc(r, d, r.uniform(90, 135), 3600, fall(d, d / 3, 0.002)), at, -8 + 3 * at))
    thump = np.sin(phase(curve(0.4, (0, 170), (0.4, 50), log=True))) * fall(0.4, 0.1, 0.001)
    chord = warm(r, 1.0, (220, 329.63, 440, 554.37, 659.26, 880), curve(1.0, (0, 500), (0.08, 3600), (0.45, 1400), (1.0, 350), log=True)) * curve(1.0, (0, 0), (0.03, 1), (0.4, 0.45), (1.0, 0))
    y += stack(s, (thump, land, 0), (chord, land, 0), (low(clip("strum", 0, 1.0, fade=0.8), 3000), land, -7), (low(clip("strum", 12, 0.8, fade=0.6), 3000), land + 0.07, -10))
    return room(r, y, 0.9, size=0.03, wet=-16, bright=3000, dark=700)


# ------------------------------------------------------------------------------------------- what is written
SOUNDS = {
    "backblast": {
        **shots("backblast", backblast_shoot, SHOT + 3),
        T + "backblast_draw": (backblast_draw, DRAW),
        T + "backblast_reload_empty": (lambda: backblast_reload(2.3, 1.83), RELOAD),
        T + "backblast_reload_tactical": (lambda: backblast_reload(1.6, 1.23), RELOAD),
    },
    "constellation": {
        **shots("constellation", constellation_shoot),
        T + "constellation_draw": (constellation_draw, DRAW),
        W + "wonder_star": (lambda: star(0), NOTE), W + "wonder_star_2": (lambda: star(1), NOTE), W + "wonder_star_3": (lambda: star(2), NOTE),
        W + "wonder_wire": (lambda: wire(0), CUE), W + "wonder_wire_2": (lambda: wire(1), CUE), W + "wonder_wire_3": (lambda: wire(2), CUE),
    },
    "last_rites": {
        **shots("last_rites", last_rites_shoot),
        T + "last_rites_draw": (last_rites_draw, DRAW),
        T + "last_rites_reload_empty": (lambda: last_rites_reload(2.4, 1.6), RELOAD),
        T + "last_rites_reload_tactical": (lambda: last_rites_reload(1.95, 1.16), RELOAD),
        W + "wonder_toll": (lambda: toll(0), NOTE), W + "wonder_toll_2": (lambda: toll(1), NOTE),
    },
    "quartermaster": {
        **shots("quartermaster", quartermaster_shoot, AUTO),
        T + "quartermaster_draw": (quartermaster_draw, DRAW),
        T + "quartermaster_reload_empty": (lambda: quartermaster_reload(2.6, 2.0), RELOAD),
        T + "quartermaster_reload_tactical": (lambda: quartermaster_reload(2.0, 1.45), RELOAD),
        W + "wonder_supply": (lambda: supply(0), CUE), W + "wonder_supply_2": (lambda: supply(1), CUE), W + "wonder_supply_3": (lambda: supply(2), CUE),
    },
    "double_helix": {
        **shots("double_helix", double_helix_shoot, AUTO - 1.5),
        T + "double_helix_draw": (double_helix_draw, DRAW),
        T + "double_helix_reload_empty": (lambda: double_helix_reload(3.0, 2.3), RELOAD),
        T + "double_helix_reload_tactical": (lambda: double_helix_reload(1.87, 1.25), RELOAD),
        W + "wonder_lock": (lambda: lock(0), CUE), W + "wonder_lock_2": (lambda: lock(1), CUE), W + "wonder_lock_3": (lambda: lock(2), CUE),
    },
    "rebound": {
        **shots("rebound", rebound_shoot, SHOT + 1),
        T + "rebound_draw": (rebound_draw, DRAW),
        W + "wonder_recall": (recall, SHOT - 1),
        W + "wonder_catch": (lambda: catch(0), CUE), W + "wonder_catch_2": (lambda: catch(1), CUE), W + "wonder_catch_3": (lambda: catch(2), CUE),
    },
    "glimmer_lance": {
        **shots("glimmer_lance", glimmer_lance_shoot, SHOT - 1),
        W + "wonder_burst": (burst, SHOT - 1),
        T + "draw": (shared_draw, DRAW), T + "put_away": (shared_put_away, DRAW - 2),
        T + "reload_long": (lambda: shared_reload(2.4), RELOAD), T + "reload_short": (lambda: shared_reload(1.9), RELOAD),
        W + "wonder_engine": (engine, SHOT - 1),
    },
    "bubble_burster": {
        **shots("bubble_burster", bubble_burster_shoot, SHOT - 2),
        W + "wonder_pop": (lambda: pop(0), NOTE), W + "wonder_pop_2": (lambda: pop(1), NOTE), W + "wonder_pop_3": (lambda: pop(2), NOTE),
    },
    "storm_singer": {
        **shots("storm_singer", storm_singer_shoot, AUTO - 1.5),
        W + "wonder_zap": (lambda: zap(0), NOTE), W + "wonder_zap_2": (lambda: zap(1), NOTE), W + "wonder_zap_3": (lambda: zap(2), NOTE),
    },
}
SOUNDS.update(second.SOUNDS)
SOUNDS.update(third.SOUNDS)
SOUNDS.update(fourth.SOUNDS)
SOUNDS.update(fifth.SOUNDS)
SOUNDS.update(sixth.SOUNDS)
wonder_layers.add_layers(SOUNDS)


def build(only):
    print("%-28s %6s %6s %6s %6s  share of energy: <120 -500 -2k -5k -9k >9k" % ("", "peak", "loud", "start", "length"))
    for weapon in only:
        for path, (make, level) in SOUNDS[weapon].items():
            y = finish(make(), level)
            y = y[:ns(length(y) + 0.03)]
            y[-ns(0.03):] *= np.linspace(1, 0, ns(0.03))
            out = os.path.join(ASSETS, path + ".ogg")
            coded = io.BytesIO()
            sf.write(coded, y.astype(np.float32), SR, format="OGG", subtype="VORBIS")
            coded.seek(0)
            if not os.path.exists(out) or not np.array_equal(sf.read(out)[0], sf.read(coded)[0]):      # the same sound is never the same file twice: leave it
                with open(out, "wb") as f:
                    f.write(coded.getvalue())
            z, _ = sf.read(out)                                                             # measured as the game will read it
            print("%-28s %6.1f %6.1f %4.1fms %5.2fs  %s" % (os.path.basename(path), 20 * np.log10(np.abs(z).max()), loudness(z), onset(z), length(z), "".join("%5d" % v for v in spectrum(z))),
                  "CLIPS" if np.abs(z).max() >= 1 else "")


def variations():
    """Every wonder_* key already in sounds.json gets all the takes made here; no key is added."""
    path = os.path.join(ASSETS, "sounds.json")
    text = open(path, encoding="utf-8").read()
    index = json.loads(text)
    for key, entry in index.items():
        takes = sorted(p[len(W):] for w in SOUNDS.values() for p in w if p == W + key or p[:-2] == W + key and p[-2:] in ("_2", "_3"))
        if len(takes) > 1 and len(entry["sounds"]) != len(takes):
            entry["sounds"] = ["nightblock:" + n for n in takes]
            print(key, len(takes))
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(json.dumps(index, indent=1, ensure_ascii="\\u" in text) + ("\n" if text.endswith("\n") else ""))


# ------------------------------------------------------------------------------------------- the reel
STEPS = (0.75, 0.84, 0.94, 1.12, 1.26, 1.5)        # WonderShots.STEPS


def scenes(load):
    """weapon -> [(what is heard, [(sound, time, pitch, volume)])]; load(name, take) gives a sound."""
    def bb(k):
        return T + "backblast_" + k

    def co(k):
        return T + "constellation_" + k
    def g(k, at=0.0):
        return T + k, at, 1, 1, 0

    def auto(w, at, count, rpm):
        return [g(w + "_shoot", at + k * 60 / rpm) for k in range(count)]
    phrase = [(W + "wonder_star", 0.12 + i * 0.5, p, 0.8, i) for i, p in enumerate(STEPS)]
    return {
        "backblast": [
            ("one shot", [(bb("shoot"), 0, 1, 1, 0)]),
            ("drawn, both barrels, reload, one more", [(bb("draw"), 0, 1, 1, 0), (bb("shoot"), 1.3, 1, 1, 0), (bb("shoot"), 1.3 + 60 / 110, 1, 1, 0), (bb("reload_empty"), 3.4, 1, 1, 0), (bb("shoot"), 6.1, 1, 1, 0)]),
            ("heard from another player", [(bb("shoot_3p"), 0, 1, 1, 0)]),
        ],
        "constellation": [
            ("one shot", [(co("shoot"), 0, 1, 1, 0)]),
            ("drawn, then six shots as fast as it goes", [(co("draw"), 0, 1, 1, 0)] + [(co("shoot"), 1.6 + i * 60 / 260, 1, 1, 0) for i in range(6)]),
            ("six hits light six stars, the figure is renewed, monsters cross its lines",
             [(co("shoot"), i * 0.5, 1, 1, 0) for i in range(7)] + phrase + [(W + "wonder_star", 3.12, 1.5, 0.8, 1)]
             + [(W + "wonder_wire", at, p, 0.5, i) for i, (at, p) in enumerate(((4.4, 1.0), (4.95, 1.15), (5.3, 0.92), (6.0, 1.08)))]),
            ("the stars and the wire alone", phrase + [(W + "wonder_wire", 3.9 + i * 0.6, p, 0.5, i) for i, p in enumerate((1.0, 1.15, 0.92))]),
            ("heard from another player", [(co("shoot_3p"), 0, 1, 1, 0)]),
        ],
        "last_rites": [
            ("drawn, two shots, reload", [g("last_rites_draw"), g("last_rites_shoot", 1.5), g("last_rites_shoot", 2.4), g("last_rites_reload_empty", 3.7)]),
            ("signature: the last round fires all seven again", [g("last_rites_shoot")] + [(W + "wonder_toll", 0.1 + k * 0.1, 0.75 + 0.75 * k / 7, 0.8, k) for k in range(7)]),
        ],
        "quartermaster": [
            ("drawn, ten rounds, two kills supply the other gun", [g("quartermaster_draw")] + auto("quartermaster", 0.9, 10, 450) + [(W + "wonder_supply", 1.7, 1, 0.55, 0), (W + "wonder_supply", 2.6, 1.05, 0.55, 1)]),
            ("reload", [g("quartermaster_reload_empty")]),
        ],
        "double_helix": [
            ("drawn, a monster in the window, twenty rounds held down", [g("double_helix_draw"), (W + "wonder_lock", 1.0, 1, 0.35, 0)] + auto("double_helix", 1.3, 20, 780) + [(W + "wonder_lock", 3.4, 1, 0.35, 1)]),
            ("reload", [g("double_helix_reload_empty")]),
        ],
        "rebound": [
            ("drawn, one shot", [g("rebound_draw"), g("rebound_shoot", 1.2)]),
            ("signature: a shot, then the magnet calls the pellets home", [g("rebound_shoot"), (W + "wonder_recall", 1.4, 1, 0.9, 0)] + [(W + "wonder_catch", 1.95 + k * 0.09, 0.95 + 0.15 * k, 0.35, k) for k in range(5)]),
        ],
        "glimmer_lance": [
            ("drawn, three bolts, each bursts", [g("draw")] + [e for k in range(3) for e in (g("glimmer_lance_shoot", 1 + k * 0.6), (W + "wonder_burst", 1.18 + k * 0.6, (1, 1.12, 0.93)[k], 0.7, 0))]),
            ("reload, put away", [g("reload_long"), g("put_away", 2.8)]),
            ("the Eclipse Nexus transforms a gun", [(W + "wonder_engine", 0, 1, 1, 0)]),
        ],
        "bubble_burster": [("eight shots, bubbles pop", auto("bubble_burster", 0, 8, 260) + [(W + "wonder_pop", 0.9 + k * 0.27, (1, 1.2, 0.88, 1.1, 0.95, 1.22)[k], 0.5, k) for k in range(6)])],
        "storm_singer": [("twelve rounds, lightning jumps", auto("storm_singer", 0, 12, 600) + [(W + "wonder_zap", 0.5 + k * 0.4, (1, 1.15, 0.92)[k % 3], 0.6, k) for k in range(4)])],
        **second.scenes(),
        **third.scenes(),
        **fourth.scenes(),
        **fifth.scenes(),
        **sixth.scenes(),
        "lineup": [("one shot of each: " + ", ".join(w for w in SOUNDS), [g(w + "_shoot", 2.0 * k) for k, w in enumerate(SOUNDS)])],
    }


def reel(out, old, weapons):
    def loader(root):
        def load(name, take):
            files = [os.path.join(root, name + ".ogg")] + sorted(glob.glob(glob.escape(os.path.join(root, name)) + "_[2-9].ogg"))
            return sf.read(files[take % len(files)])[0]
        return load
    sides = ([("old", loader(old))] if old else []) + [("new", loader(ASSETS))]
    parts, table, at = [np.zeros(ns(0.4))], [], 0.4
    for weapon in weapons:
        for title, events in scenes(None)[weapon]:
            if old and all(open(os.path.join(old, e[0] + ".ogg"), "rb").read() == open(os.path.join(ASSETS, e[0] + ".ogg"), "rb").read() for e in events):
                continue                                                                    # nothing new to hear in it
            for side, load in sides:
                y = np.zeros(ns(45))
                for name, when, pitch, volume, take in events:
                    place(y, clip_pitch(load(name, take), pitch) * volume, when)
                y = limit(y, -1.0)                                                          # the game's mixer would cut; the reel must not
                y = y[:ns(min(45, length(y) + 0.05))]
                table.append((at, side, weapon, title))
                gap = np.zeros(ns(0.8 if side == "old" else 1.5))
                parts += [y, gap]
                at += (len(y) + len(gap)) / SR
    y = np.concatenate(parts)
    sf.write(out, y.astype(np.float32), SR)
    for at, side, weapon, title in table:
        print("%d:%04.1f  %-4s %-14s %s" % (at // 60, at % 60, side, weapon, title))
    print("reel: %.1f s, peak %.1f dB" % (len(y) / SR, 20 * np.log10(np.abs(y).max())))


def clip_pitch(y, ratio):
    """What the game does with a pitch: plays it faster or slower."""
    return y if ratio == 1 else np.interp(np.arange(0, len(y) - 1, ratio), np.arange(len(y)), y)


if __name__ == "__main__":
    args = sys.argv[1:]

    def option(name):
        if name not in args:
            return None
        i = args.index(name)
        value = args[i + 1]
        del args[i:i + 2]
        return value
    if "--variations" in args:
        variations()
        sys.exit()
    source, reel_out, old = option("--import"), option("--reel"), option("--old")
    if source:
        import_clips(source, SOURCES)
    scifi = option("--import-scifi")
    if scifi:
        import_clips(scifi, {k: (*v, wonder_layers.WHO) for k, v in wonder_layers.CLIPS_USED.items()})
    chosen = args or list(SOUNDS)
    if reel_out:
        reel(reel_out, old, chosen)
    elif not source and not scifi:
        build(chosen)
