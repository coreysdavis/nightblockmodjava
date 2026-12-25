"""
The sounds of the six wonder weapons of 0.127.0 (run through make_wonder_sounds.py). Their materials:
  glassmaker      big panes in lead, in a stone church: thick glass, G major
  debt_collector  abacus beads, till keys, a heavy rubber stamp on oak; bone dry
  marionette      gut strings, dry wood, old rope; E minor, low
  sentry_box      a tin toy drum, a clockwork, a pop gun, a toy horn in F
  block_party     wooden building blocks, corks, paper; a disco beat of 120 a minute
  stasis          one great blow that is cut off, frost, thin ice; and silence, which is a sound here
"""
from wonder_synth import *  # noqa: F403
from wonder_recipes_2 import FULL, cork, handled, puff, pulses, reloads, takes, thump


def swell(seconds, up=1.0):
    return np.sin(np.pi * np.linspace(0, 1, ns(seconds)) ** up)


# ------------------------------------------------------------------------------------------- Glassmaker
PANE = ((1, 0, 0.16), (1.59, -3, 0.12), (2.14, -5, 0.09), (2.92, -9, 0.06), (3.6, -14, 0.03))          # a plate, not a bell: its partials do not agree


def pane(r, f, seconds=0.6, long_=1.0):
    return struck(r, seconds, f, tuple((a, b, c * long_) for a, b, c in PANE), 0.0025)


def shards(r, seconds, rate, shape, top=1.0):
    """Pieces of thick glass falling on stone."""
    def one(q):
        return low(clip(q.choice(["glass_a", "glass_b", "glass_c"]), q.uniform(-11, -4) + 12 * np.log2(top), 0.14), 3600)
    return grains(r, seconds, rate, one, shape)


def glassmaker_shoot():
    r = rng("glassmaker_shoot")
    crack = drive(stack(0.25, (thump(0.2, 250, 70, 0.034), 0, 0), (puff(r, 0.12, 400, 5200, 900, 0.014, 0.0004), 0, 0), (low(clip("glass_a", -6, 0.2), 3600), 0, -5)), 6, 0.1)
    y = stack(0.9, (crack, 0, 0), (pane(r, 587.3, 0.85, 1.4), 0.006, -7), (pane(r, 880, 0.6), 0.02, -13))
    return room(r, y, 0.7, size=0.04, wet=-16, bright=2800, dark=700)


def glassmaker_draw():
    r = rng("glassmaker_draw")
    y = stack(0.95, (low(clip("scrape", -6, 0.2), 2400), 0, -7), (low(clip("glass_c", -9, 0.25), 2800), 0.16, -1), (pane(r, 440, 0.6), 0.17, -4), (pane(r, 587.3, 0.5), 0.36, -6))
    return room(r, y, 0.6, size=0.035, wet=-16, bright=2600)


def glassmaker_reload(seconds, feed):
    r = rng("glassmaker_reload")
    y = stack(seconds, (low(clip("glass_c", -10, 0.25), 2600), 0.05, -3), (low(clip("knock", -2, 0.2), 1300), 0.06, -5), (shards(r, 0.4, 14, curve(0.4, (0, 1), (0.4, 0.2)), 0.8), 0.15, -9),
              (low(clip("scrape", -7, 0.25), 2000), feed - 0.24, -9), (low(clip("knock", -4, 0.25), 1100), feed, 0), (low(clip("glass_a", -10, 0.25), 2600), feed, -3), (pane(r, 392, min(0.6, seconds - feed)), feed, -4),
              (pane(r, 587.3, min(0.45, seconds - feed - 0.12)), feed + 0.12, -7))
    return room(r, y + handled(r, seconds, 0.5, feed - 0.2, 5, -19), 0.5, size=0.03, wet=-16, bright=2400)


def glaze(take):
    """Glass creeps over it: small clear cracklings that run together and stand still."""
    r = rng("wonder_glaze%d" % take)
    s = 0.42
    y = stack(s, (pane(r, 784 * (1, 1.125, 0.89)[take], 0.3, 0.6), 0.13, 0), (low(clip("glass_b", -8 - take, 0.12), 3200), 0.13, -4))
    for k in range(6):
        y += stack(s, (pane(r, r.uniform(900, 1500), 0.07, 0.12), 0.022 * k, -11 + k))
    return room(r, y, 0.25, size=0.015, wet=-19, bright=2800)


def brittle():
    """The core shows: one pure ring, like a wet finger on a glass that was struck first."""
    r = rng("wonder_brittle")
    s = 1.5
    f = np.full(ns(s), 1174.7)
    ring = tone(r, f, ((1, 1), (2, 0.1), (0.5, 0.35)), voices=3, cents=4, drift=2) * curve(s, (0, 0), (0.012, 1), (0.35, 0.62), (s, 0)) ** 1.3
    y = stack(s, (ring, 0, 0), (pane(r, 1174.7, 0.4, 0.8), 0, -6), (low(clip("glass_b", -6, 0.15), 3400), 0, -6), (tone(r, f * 0.75, ((1, 1),), voices=3, cents=5, drift=2) * curve(s, (0, 0), (0.08, 1), (s, 0)), 0.05, -10))
    return room(r, y, 0.8, size=0.04, wet=-16, bright=2600)


def crack(take):
    r = rng("wonder_crack%d" % take)
    line = grains(r, 0.13, 150, tick(900, 3200, 0.004), curve(0.13, (0, 1), (0.13, 0.2)))
    return stack(0.32, (low(clip(("glass_a", "glass_c")[take], -6, 0.2), 3400), 0, 0), (line, 0.004, -5), (low(clip("crack", -3, 0.1), 3000), 0, -5), (pane(r, 698, 0.25, 0.5), 0, -8))


def glassbreak(take):
    """The whole window comes down."""
    r = rng("wonder_glassbreak%d" % take)
    s = 1.45
    blow = drive(stack(0.5, (thump(0.3, 220, 70, 0.045), 0, 0), (low(clip("glass_a", -9 - take, 0.4), 3000), 0, 0), (low(clip("plate", -1, 0.4, fade=0.3), 2000), 0, -9), (puff(r, 0.2, 500, 4600, 1300, 0.03), 0, -2)), 5, 0.1)
    y = stack(s, (blow, 0, 0), (shards(r, 0.95, 42, curve(0.95, (0, 1), (0.3, 0.8), (0.95, 0.05))), 0.05, -4), (shards(r, 0.8, 20, curve(0.8, (0, 1), (0.8, 0.1)), 0.7), 0.3, -9))
    for k, f in enumerate((392, 587.3, 784)):
        y += stack(s, (pane(r, f, 0.8), 0.01 * k, -9))
    return room(r, y, 0.8, size=0.045, wet=-15, bright=2700, dark=700)


# ------------------------------------------------------------------------------------------- Debt Collector
def bead(r, f=1050):
    """An abacus bead runs down its wire and meets the next one."""
    return stack(0.06, (struck(r, 0.05, f, ((1, 0, 0.006), (1.48, -3, 0.004), (2.6, -10, 0.002)), 0.008), 0, 0), (low(clip("knock", 9, 0.04), 2800), 0, -5))


def till_key(r):
    """A key of a very old till: a long way down, and it means it."""
    return stack(0.16, (low(clip("tube", -4, 0.1), 2200), 0, -4), (low(clip("bounce", -2, 0.14), 2600), 0.018, 0), (low(clip("knock", 2, 0.12), 1700), 0.018, -2))


def debt_collector_shoot():
    r = rng("debt_collector_shoot")
    flat = drive(stack(0.14, (thump(0.12, 280, 92, 0.024), 0, 0), (puff(r, 0.06, 350, 4200, 1300, 0.009, 0.0003), 0, -1), (low(clip("knock", -1, 0.12), 1800), 0, -3)), 9, 0.15)
    return stack(0.27, (flat, 0, 0), (till_key(r), 0.045, -6), (bead(r), 0.135, -13))


def debt_collector_draw():
    r = rng("debt_collector_draw")
    y = stack(0.7, (low(clip("knock", -2, 0.18), 1400), 0, -3), (low(clip("scrape", -5, 0.16), 2000), 0.05, -9), (till_key(r), 0.46, 0))
    for k in range(7):
        y += stack(0.7, (bead(r, r.uniform(950, 1200)), 0.16 + 0.036 * k, -7 + 0.5 * k))
    return y


def debt_collector_reload(seconds, feed):
    """Out, the paper tape runs, the beads are counted, in, and the lever is pulled."""
    r = rng("debt_collector_reload")
    d = max(0.4, feed - 0.75)
    tape = pulses(r, d, np.full(ns(d), 27.0), stack(0.03, (bead(r, 800)[:ns(0.03)], 0, 0), (band(noise(r, 0.02), 900, 3200) * fall(0.02, 0.004), 0, -3)), 0.15)
    y = stack(seconds, (low(clip("tube", -3, 0.12), 2200), 0.05, -3), (low(clip("tin", -6, 0.12), 2400), 0.06, -8), (tape, 0.28, -8))
    for k in range(5):
        y += stack(seconds, (bead(r, 1000 + 40 * k), feed - 0.4 + 0.06 * k, -8))
    y += stack(seconds, (low(clip("knock", -3, 0.22), 1300), feed, 0), (low(clip("bounce", -5, 0.2), 2200), feed, -5), (till_key(r), min(seconds - 0.17, feed + 0.22), -2))
    return y + handled(r, seconds, 0.25, feed - 0.05, 5, -20)


def ledger(take):
    r = rng("wonder_ledger%d" % take)
    return stack(0.13, (bead(r, 1000 + 70 * take), 0, 0), (low(clip("tube", 0, 0.07), 2400), 0.03, -5), (bead(r, 900), 0.052, -8))


def collect():
    """The drawer flies open, the bell says so, and all of it is counted out."""
    r = rng("wonder_collect")
    s = 1.15
    roll = moving(noise(r, 0.17), 200, curve(0.17, (0, 700), (0.17, 1800), log=True), 2) * np.linspace(0.3, 1, ns(0.17))
    y = stack(s, (till_key(r), 0, -2), (roll, 0.05, -8), (low(clip("bounce", -6, 0.35), 2000), 0.21, 0), (low(clip("knock", -5, 0.3), 1000), 0.21, 0),
              (struck(r, 0.85, 784, ((1, 0, 0.24), (2.0, -7, 0.12), (2.94, -14, 0.05)), 0.0012), 0.07, -2))
    for k in range(6):
        y += stack(s, (bead(r, r.uniform(900, 1250)), 0.42 + 0.055 * k, -10 - k))
    return room(r, y, 0.25, size=0.01, wet=-21, bright=2200)


def stamp(take):
    """PAID. A stamp as big as a brick comes down on an oak desk."""
    r = rng("wonder_stamp%d" % take)
    y = stack(0.36, (thump(0.24, 165, 58, 0.045, 0.001), 0, 0), (low(clip("rubber", -5 + take, 0.25), 1600), 0, 0), (low(clip("knock", -6 + take, 0.3), 900), 0.002, -1), (puff(r, 0.08, 300, 2400, 800, 0.012), 0, -5), (low(clip("tin", -9, 0.1), 1700), 0.03, -14))
    return drive(y, 5, 0.1)


# ------------------------------------------------------------------------------------------- Marionette
def gut(r, seconds, f, tau, touch=0.45, bend=0.03):
    """A thick gut string pulled and let go: sharp at first, then a round note."""
    x = t(seconds)
    pitch = f * (1 + bend * np.exp(-x / 0.03))
    y = np.zeros(len(x))
    for k in range(1, 19):
        y += np.sin(np.pi * k * 0.21) / k * np.exp(-x * (1 + touch * k) / tau) * np.sin(phase(pitch * k * (1 + 0.0004 * k * k), r.uniform(0, 0.4)))
    return y * np.clip(x / 0.001, 0, 1) * np.clip((seconds - x) / (seconds * 0.25), 0, 1)


def rattle(r, seconds, first, last):
    """Jointed wooden limbs knock against each other."""
    y, at = np.zeros(ns(seconds)), 0.0
    while at < seconds - 0.05:
        f = r.uniform(520, 820)
        y += stack(seconds, (struck(r, 0.05, f, ((1, 0, 0.009), (1.62, -3, 0.006), (2.7, -8, 0.003)), 0.008), at, -14 * at / seconds - r.uniform(0, 5)))
        at += (first + (last - first) * at / seconds) * r.uniform(0.7, 1.3)
    return y


def creak(r, seconds, a, b, body=360):
    f = curve(seconds, (0, a), (seconds, b), log=True) * (1 + 0.07 * wander(r, seconds, 15))
    return pulses(r, seconds, f, struck(r, 0.05, body, ((1, 0, 0.012), (1.9, -3, 0.007), (3.1, -9, 0.003)), 0.01), 0.35) * swell(seconds) ** 0.5


def marionette_shoot():
    r = rng("marionette_shoot")
    plank = struck(r, 0.2, 410, ((1, 0, 0.026), (1.71, -1, 0.019), (2.83, -4, 0.01), (4.3, -9, 0.005)), 0.004)
    y = drive(stack(0.35, (thump(0.3, 200, 56, 0.05), 0, 0), (plank, 0, -1), (puff(r, 0.1, 300, 4000, 700, 0.013, 0.0004), 0, -2), (low(clip("crack", -7, 0.12), 2800), 0, -4)), 7, 0.1)
    y = stack(0.75, (y, 0, 0), (gut(r, 0.55, 82.4, 0.3), 0.02, -7), (rattle(r, 0.3, 0.035, 0.07), 0.12, -14))
    return room(r, y, 0.5, size=0.025, wet=-17, bright=2200, dark=600)


def marionette_draw():
    r = rng("marionette_draw")
    y = stack(0.85, (creak(r, 0.24, 45, 85), 0, -4), (rattle(r, 0.35, 0.03, 0.05), 0.16, 0), (gut(r, 0.4, 123.5, 0.2), 0.4, -3), (gut(r, 0.35, 164.8, 0.18), 0.48, -5))
    return room(r, y, 0.3, size=0.015, wet=-18, bright=2200)


def marionette_reload(seconds, feed):
    r = rng("marionette_reload")
    y = stack(seconds, (low(clip("knock", 0, 0.18), 1500), 0.05, -2), (rattle(r, 0.3, 0.035, 0.07), 0.1, -7), (creak(r, 0.32, 38, 80), max(0.4, feed - 0.85), -7),
              (low(clip("knock", -4, 0.25), 1100), feed, 0), (rattle(r, 0.25, 0.03, 0.06), feed + 0.02, -8))
    for k, f in enumerate((82.4, 123.5, 164.8)):
        y += stack(seconds, (gut(r, min(0.45, seconds - feed - 0.1 - 0.07 * k), f, 0.22), feed + 0.1 + 0.07 * k, -5 - k))
    return room(r, y + handled(r, seconds, 0.4, feed - 0.4, 5, -19), 0.3, size=0.015, wet=-18, bright=2100)


def strings():
    """Cords come down out of the dark and are drawn tight; what hangs on them creaks."""
    r = rng("wonder_strings")
    s = 0.95
    d = 0.3
    haul = tone(r, curve(d, (0, 62), (d, 165), log=True), FULL[:14], voices=3, cents=14, drift=18, rate=14) * np.linspace(0.15, 1, ns(d)) * np.clip((d - t(d)) / 0.01, 0, 1)
    y = stack(s, (moving(haul, 120, curve(d, (0, 500), (d, 1900), log=True), 2), 0, -4), (creak(r, 0.4, 85, 40), 0.3, -3), (rattle(r, 0.4, 0.04, 0.09), 0.31, -4))
    for k, f in enumerate((82.4, 123.5, 196)):
        y += stack(s, (gut(r, 0.6, f, 0.28), 0.29 + 0.018 * k, -1 - 2 * k))
    return room(r, y, 0.5, size=0.025, wet=-16, bright=2000)


def twang(take):
    r = rng("wonder_twang%d" % take)
    y = stack(0.36, (gut(r, 0.32, (98, 110, 92.5)[take], 0.13, 0.35, 0.05), 0, 0), (rattle(r, 0.2, 0.03, 0.05), 0.012, -4))
    return room(r, y, 0.15, size=0.008, wet=-21, bright=2200)


def snip():
    r = rng("wonder_snip")
    blades = stack(0.09, (low(clip("scrape", 4, 0.05), 3600), 0, -5), (low(clip("tin", 4, 0.06), 3400), 0.04, 0))
    f = curve(0.3, (0, 165), (0.3, 70), log=True)
    slack = tone(r, f, ((1, 1), (2, 0.5), (3, 0.3), (4, 0.15)), voices=2, cents=10, drift=20, rate=16) * fall(0.3, 0.07, 0.002)
    return stack(0.42, (blades, 0, 0), (slack, 0.045, -2), (rattle(r, 0.25, 0.05, 0.08), 0.14, -9))


# ------------------------------------------------------------------------------------------- Sentry Box
def tin_drum(r, seconds, tau, hard=1.0):
    """A toy drum: a tin can with a paper skin and one loose wire."""
    can = struck(r, seconds, 545, ((1, 0, tau * 0.5), (1.52, -2, tau * 0.4), (2.27, -5, tau * 0.25), (3.4, -10, tau * 0.12)), 0.006)
    wire = moving(noise(r, seconds), 1100, 3800 * hard, 2) * fall(seconds, tau * 0.7, 0.0004) * (1 + 0.5 * np.sin(phase(np.full(ns(seconds), 95.0))))
    return stack(seconds, (can, 0, 0), (wire, 0, -3), (thump(min(0.08, seconds), 340, 200, 0.012), 0, -3))


def drum_roll(r, seconds, rate=21, shape=None):
    y, at = np.zeros(ns(seconds)), 0.0
    while at < seconds - 0.05:
        level = 0 if shape is None else shape[ns(at)]
        y += stack(seconds, (tin_drum(r, 0.07, 0.022, 0.9), at, level - 5 * r.random()))
        at += r.uniform(0.94, 1.06) / rate
    return y


def toy_horn(r, seconds, f):
    """A reed in a tin tube."""
    y = tone(r, f * curve(seconds, (0, 0.95), (0.03, 1), (seconds, 0.99)), tuple((k, 1 / k ** 0.7) for k in range(1, 14, 2)), voices=2, cents=9, drift=8)
    return moving(y, 380, 2100, 2) * np.clip(t(seconds) / 0.012, 0, 1) * np.clip((seconds - t(seconds)) / 0.04, 0, 1)


def clockwork(r, seconds, first, last):
    return pulses(r, seconds, curve(seconds, (0, first), (seconds, last)), struck(r, 0.025, 1280, ((1, 0, 0.005), (1.7, -4, 0.003)), 0.01), 0.2)


def flaps(r, step, up):
    """Three wooden walls swing round and click home."""
    y = np.zeros(ns(3 * step + 0.2))
    for k in range(3):
        y += stack(len(y) / SR, (low(clip("knock", (3 * k if up else 6 - 3 * k) - 1, 0.16), 1900), step * k, -k if not up else k - 2), (low(clip("tin", -4, 0.06), 2600), step * k + 0.008, -10))
    return y


def sentry_box_shoot():
    r = rng("sentry_box_shoot")
    y = drive(stack(0.1, (thump(0.08, 260, 84, 0.017), 0, 0), (puff(r, 0.04, 500, 4200, 1400, 0.006, 0.0003), 0, -3)), 6, 0.1)
    return stack(0.24, (y, 0, -4), (tin_drum(r, 0.22, 0.095), 0.002, 0), (thump(0.12, 150, 74, 0.03), 0, -3))


def sentry_box_draw():
    r = rng("sentry_box_draw")
    y = stack(0.8, (low(clip("knock", 1, 0.15), 1700), 0, -4), (clockwork(r, 0.25, 22, 34), 0.05, -7), (low(clip("tube", -2, 0.12), 2300), 0.32, -4), (drum_roll(r, 0.2, 24), 0.38, -6), (tin_drum(r, 0.16, 0.05), 0.6, 0))
    return room(r, y, 0.15, size=0.006, wet=-21, bright=2500)


def sentry_box_reload(seconds, feed):
    r = rng("sentry_box_reload")
    wind = max(0.4, feed - 0.9)
    y = stack(seconds, (low(clip("tube", -2, 0.12), 2300), 0.05, -3), (low(clip("tin", -4, 0.12), 2600), 0.06, -7), (clockwork(r, wind, 14, 30), 0.35, -8), (low(clip("tin", 0, 0.1), 2800), feed - 0.3, -8),
              (low(clip("knock", -3, 0.22), 1300), feed, 0), (tin_drum(r, 0.16, 0.05), feed, -3), (drum_roll(r, 0.2, 24), min(seconds - 0.4, feed + 0.16), -8), (tin_drum(r, 0.16, 0.05), min(seconds - 0.18, feed + 0.37), -2))
    return room(r, y + handled(r, seconds, 0.35, feed - 0.05, 5, -20), 0.15, size=0.006, wet=-21, bright=2400)


def sentry():
    """The box unfolds, a roll on the drum, and there he stands."""
    r = rng("wonder_sentry")
    s = 0.98
    y = stack(s, (flaps(r, 0.085, True), 0, 0), (drum_roll(r, 0.36, 23, curve(0.36, (0, -9), (0.36, 0))), 0.28, -4), (tin_drum(r, 0.2, 0.06), 0.65, 0), (toy_horn(r, 0.24, 698.5), 0.65, -8), (toy_horn(r, 0.24, 523.25), 0.65, -10))
    return room(r, y, 0.2, size=0.01, wet=-20, bright=2500)


def musket(take):
    r = rng("wonder_musket%d" % take)
    return stack(0.12, (cork(r, 360 + 35 * take), 0, 0), (puff(r, 0.05, 500, 2600, 1100, 0.008), 0, -4), (low(clip("tin", 1, 0.05), 2800), 0.012, -10))


def dismissed():
    r = rng("wonder_dismissed")
    y = stack(0.85, (toy_horn(r, 0.15, 523.25), 0, -3), (toy_horn(r, 0.27, 349.23), 0.17, -3), (flaps(r, 0.085, False), 0.42, 0))
    return room(r, y, 0.2, size=0.01, wet=-20, bright=2300)


# ------------------------------------------------------------------------------------------- Block Party
def block(r, f, seconds=0.12):
    """A wooden building block set down on others."""
    return stack(seconds, (struck(r, seconds, f, ((1, 0, 0.02), (2.7, -5, 0.009), (5.1, -13, 0.003)), 0.003), 0, 0), (low(clip("knock", 3, 0.08), 1900), 0, -4))


def confetti(r, seconds):
    m = np.abs(wander(r, seconds, 24)) + 0.15
    return stack(seconds, (grains(r, seconds, 120, tick(1400, 3600, 0.004), curve(seconds, (0, 1), (seconds, 0.05))), 0, 0), (moving(noise(r, seconds), 900, 1500 + 1800 * m, 2) * m * fall(seconds, seconds / 3, 0.01), 0, -5))


def block_party_shoot():
    r = rng("block_party_shoot")
    hollow = np.sin(phase(curve(0.22, (0, 150), (0.03, 310), (0.22, 395), log=True))) * fall(0.22, 0.042, 0.002)
    y = drive(stack(0.3, (cork(r, 230), 0, 0), (hollow, 0, 0), (thump(0.2, 170, 60, 0.035), 0, -1), (puff(r, 0.08, 250, 2600, 700, 0.012), 0, -4)), 5)
    return room(r, stack(0.5, (y, 0, 0), (confetti(r, 0.3), 0.06, -16)), 0.25, size=0.012, wet=-19, bright=2200)


def block_party_draw():
    r = rng("block_party_draw")
    y = stack(0.9, (low(clip("tube", -5, 0.15), 1900), 0, -5))
    for k, f in enumerate((392, 523.25, 659.26, 784)):
        y += stack(0.9, (block(r, f), 0.12 + 0.125 * k, -3 + k))
    return room(r, y, 0.15, size=0.007, wet=-21, bright=2400)


def block_party_reload(seconds, feed):
    r = rng("block_party_reload")
    y = stack(seconds, (low(clip("tube", -5, 0.18), 1900), 0.06, -2), (cork(r, 200), 0.07, -5))
    for k, f in enumerate((523.25, 392, 659.26, 523.25, 784)):
        y += stack(seconds, (block(r, f), 0.45 + 0.18 * k, -8 + k))
    y += stack(seconds, (low(clip("knock", -5, 0.25), 1000), feed, 0), (block(r, 261.6, 0.2), feed, -2), (block(r, 523.25), min(seconds - 0.3, feed + 0.25), -5), (block(r, 784), min(seconds - 0.17, feed + 0.375), -4))
    return room(r, y, 0.15, size=0.007, wet=-21, bright=2200)


def blocks():
    """Five land next to each other, each a little higher."""
    r = rng("wonder_blocks")
    y = np.zeros(ns(0.8))
    for k, f in enumerate((261.6, 329.6, 392, 440, 523.25)):
        y += stack(0.8, (block(r, f, 0.2), 0.085 * k, -1 + 0.4 * k), (thump(0.12, 150, 72, 0.025), 0.085 * k, -3))
    y += stack(0.8, (cork(r, 300), 0.43, -12))
    return room(r, y, 0.2, size=0.01, wet=-20, bright=2200)


def dance():
    """One beat: the drum with a clap on it, and the brass answers off the beat. It ends before the next one starts."""
    r = rng("wonder_dance")
    s = 0.4
    clap = np.zeros(ns(0.12))
    for at in (0, 0.009, 0.019):
        place(clap, band(noise(r, 0.1), 800, 3000) * fall(0.1, 0.016 if at > 0.01 else 0.004, 0.0004), at)
    stab = sum(moving(tone(r, np.full(ns(0.13), f), FULL[:10], voices=3, cents=10, drift=4), 200, curve(0.13, (0, 2400), (0.13, 700), log=True), 2) for f in (261.63, 392, 523.25)) * fall(0.13, 0.045, 0.004)
    bass = tone(r, np.full(ns(0.16), 65.41 * 2), ((1, 1), (2, 0.6), (3, 0.3)), voices=2, cents=5, drift=3) * fall(0.16, 0.06, 0.004)
    return stack(s, (thump(0.2, 135, 52, 0.05, 0.001), 0, 0), (clap, 0, -5), (bass, 0, -4), (stab, 0.25, -6), (band(noise(r, 0.06), 3000, 6500) * fall(0.06, 0.013, 0.001), 0.25, -10), (block(r, 784), 0.125, -12))


def party_pop(take):
    r = rng("wonder_party_pop%d" % take)
    y = stack(0.6, (drive(stack(0.12, (cork(r, 270 + 40 * take), 0, 0), (thump(0.1, 260, 100, 0.018), 0, 0), (puff(r, 0.08, 500, 4200, 1300, 0.012, 0.0003), 0, 0)), 5), 0, 0), (confetti(r, 0.5), 0.03, -9), (block(r, 659.26 * (1, 1.189)[take]), 0.01, -7))
    return room(r, y, 0.2, size=0.01, wet=-20, bright=2600)


# ------------------------------------------------------------------------------------------- Stasis
def frost(r, seconds, shape):
    """Ice needles growing: tiny, uneven, never bright."""
    return grains(r, seconds, 75, lambda q: struck(q, 0.03, q.uniform(1300, 2600), ((1, 0, 0.005), (1.6, -5, 0.003)), 0.01), np.clip(shape, 0, 1))


def stasis_shoot():
    """The biggest shot of all, and after a tenth of a second there is nothing: the world has shut the door on it."""
    r = rng("stasis_shoot")
    s = 0.17
    y = drive(stack(s, (thump(s, 190, 48, 0.12), 0, 0), (puff(r, s, 90, 4800, 700, 0.09, 0.0005, 0.01), 0, 0), (low(clip("bassdrum", 2, s, fade=0.01), 1100), 0, -3), (low(clip("ram", 0, s, fade=0.01), 2600), 0, -5)), 10, 0.1)
    y *= np.clip((0.135 - t(s)) / 0.012, 0, 1)
    return stack(0.42, (y, 0, 0), (frost(r, 0.24, curve(0.24, (0, 1), (0.24, 0.1))), 0.15, -25))


def stasis_draw():
    """A cold cabinet is opened: the seal lets go, a glass is set down."""
    r = rng("stasis_draw")
    seal = moving(noise(r, 0.12), 250, 1500, 2) * swell(0.12, 1.5)
    y = stack(0.8, (seal, 0, -4), (low(clip("rubber", -6, 0.15), 1300), 0.1, -2), (moving(noise(r, 0.5), 300, 1300, 2) * swell(0.5), 0.12, -9), (low(clip("glass_c", -5, 0.2), 3000), 0.46, -1), (frost(r, 0.5, swell(0.5)), 0.2, -8))
    return room(r, y, 0.15, size=0.006, wet=-22, bright=1900)


def stasis_reload(seconds, feed):
    r = rng("stasis_reload")
    y = stack(seconds, (low(clip("rubber", -6, 0.15), 1300), 0.05, -4), (low(clip("tube", -4, 0.12), 1900), 0.06, -4), (moving(noise(r, 0.5), 300, 1500, 2) * fall(0.5, 0.13, 0.02), 0.1, -7),
              (frost(r, max(0.5, feed - 0.7), swell(max(0.5, feed - 0.7))), 0.45, -10), (low(clip("glass_c", -7, 0.2), 2600), feed - 0.02, -4), (low(clip("knock", -4, 0.22), 1100), feed, 0), (low(clip("rubber", -8, 0.2), 1000), min(seconds - 0.25, feed + 0.18), -3))
    return room(r, y + handled(r, seconds, 0.5, feed - 0.05, 4, -20), 0.15, size=0.006, wet=-22, bright=1900)


def stasis():
    """All sound is sucked away, a door shuts, and what is left is a hum that hardly moves."""
    r = rng("wonder_stasis")
    s, shut = 1.45, 0.24
    grow = np.linspace(0, 1, ns(shut)) ** 2 * np.clip((shut - t(shut)) / 0.004, 0, 1)
    f = curve(shut, (0, 900), (shut, 180), log=True)
    sucked = stack(shut, (moving(noise(r, shut), f * 0.6, f * 4, 2) * grow, 0, 0), (tone(r, f * 0.5, ((1, 1), (2, 0.4)), voices=3, cents=15, drift=8) * grow, 0, -3))
    d = s - shut - 0.05
    hum = tone(r, np.full(ns(d), 110.0), ((1, 1), (2, 0.35), (3.01, 0.22), (5.02, 0.06)), voices=3, cents=3, drift=1.5) * curve(d, (0, 0), (0.12, 1), (0.6, 0.7), (d, 0))
    y = stack(s, (sucked, 0, 0), (thump(0.25, 120, 44, 0.05, 0.001), shut, 0), (low(clip("glass_c", -12, 0.3), 1700), shut, -7), (hum, shut + 0.05, -5), (frost(r, 0.8, curve(0.8, (0, 1), (0.8, 0))), shut + 0.02, -11))
    return room(r, y, 0.4, size=0.03, wet=-19, bright=1400)


def thaw(take):
    """Thin ice gives, and the air moves again."""
    r = rng("wonder_thaw%d" % take)
    bits = grains(r, 0.26, 55, lambda q: low(clip(q.choice(["glass_b", "crack"]), q.uniform(-7, 0), 0.07), 3400), curve(0.26, (0, 1), (0.26, 0.1)))
    return stack(0.42, (low(clip("crack", -4 + 2 * take, 0.12), 3200), 0, 0), (bits, 0.006, -2), (low(clip("drip", -3 + take, 0.25), 2200), 0.13, -8), (puff(r, 0.25, 250, 1500, 500, 0.06, 0.02), 0.03, -9))


# ------------------------------------------------------------------------------------------- what is written
SOUNDS = {
    "glassmaker": {**shots("glassmaker", glassmaker_shoot), T + "glassmaker_draw": (glassmaker_draw, DRAW), **reloads("glassmaker", glassmaker_reload, (3.1, 2.7), (2.0, 1.55)),
                   **takes("wonder_glaze", glaze, 3, NOTE - 1), W + "wonder_brittle": (brittle, NOTE + 1), **takes("wonder_crack", crack, 2, NOTE), **takes("wonder_glassbreak", glassbreak, 2, SHOT - 1)},
    "debt_collector": {**shots("debt_collector", debt_collector_shoot, SHOT - 0.5), T + "debt_collector_draw": (debt_collector_draw, DRAW), **reloads("debt_collector", debt_collector_reload, (2.4, 1.97), (2.0, 1.53)),
                       **takes("wonder_ledger", ledger, 3, CUE), W + "wonder_collect": (collect, NOTE + 1), **takes("wonder_stamp", stamp, 2, SHOT - 2)},
    "marionette": {**shots("marionette", marionette_shoot, SHOT + 0.5), T + "marionette_draw": (marionette_draw, DRAW), **reloads("marionette", marionette_reload, (3.4, 2.85), (2.2, 1.6)),
                   W + "wonder_strings": (strings, NOTE + 1), **takes("wonder_twang", twang, 3, NOTE), W + "wonder_snip": (snip, NOTE - 1)},
    "sentry_box": {**shots("sentry_box", sentry_box_shoot, AUTO - 0.5), T + "sentry_box_draw": (sentry_box_draw, DRAW), **reloads("sentry_box", sentry_box_reload, (3.6, 2.95), (2.65, 1.95)),
                   W + "wonder_sentry": (sentry, NOTE + 1), **takes("wonder_musket", musket, 3, CUE + 1), W + "wonder_dismissed": (dismissed, NOTE)},
    "block_party": {**shots("block_party", block_party_shoot), T + "block_party_draw": (block_party_draw, DRAW), T + "block_party_reload_empty": (lambda: block_party_reload(2.55, 1.78), RELOAD),
                    W + "wonder_blocks": (blocks, NOTE + 1.5), W + "wonder_dance": (dance, NOTE + 1), **takes("wonder_party_pop", party_pop, 2, NOTE + 2)},
    "stasis": {**shots("stasis", stasis_shoot, SHOT + 2), T + "stasis_draw": (stasis_draw, DRAW), **reloads("stasis", stasis_reload, (3.2, 2.85), (2.4, 2.05)),
               W + "wonder_stasis": (stasis, SHOT - 2), **takes("wonder_thaw", thaw, 3, NOTE)},
}


def scenes():
    """The reel: levels and pitches as WonderActs plays them."""
    def g(k, at=0.0):
        return T + k, at, 1, 1, 0

    def w(k, at=0.0, pitch=1.0, volume=1.0, take=0):
        return W + "wonder_" + k, at, pitch, volume, take

    def auto(name, at, count, rpm):
        return [g(name + "_shoot", at + k * 60 / rpm) for k in range(count)]
    return {
        "glassmaker": [("drawn, a shot, reload", [g("glassmaker_draw"), g("glassmaker_shoot", 1.4), g("glassmaker_reload_empty", 2.9)]),
                       ("signature: four hits turn it to glass, it rings, it cracks, it comes down", [g("glassmaker_shoot", 0.5 * k) for k in range(4)] + [w("glaze", 0.05 + 0.5 * k, 0.85 + 0.12 * (k + 1), 0.6, k) for k in range(3)]
                        + [w("brittle", 1.55, 1, 0.9)] + [e for k in range(2) for e in (g("glassmaker_shoot", 3.1 + 0.6 * k), w("crack", 3.13 + 0.6 * k, 0.9 + 0.15 * (k + 1), 0.7, k))] + [g("glassmaker_shoot", 4.3), w("glassbreak", 4.35)])],
        "debt_collector": [("drawn, five shots go on the bill", [g("debt_collector_draw")] + [e for k in range(5) for e in (g("debt_collector_shoot", 1.1 + 0.4 * k), w("ledger", 1.2 + 0.4 * k, 0.9 + 0.05 * (k + 1), 0.6, k))]),
                           ("signature: the reload collects from five monsters", [g("debt_collector_reload_empty"), w("collect", 2.0, 1, 0.9)] + [w("stamp", 2.5 + 0.1 * k, 0.95 + 0.08 * (k % 3), 1, k) for k in range(5)])],
        "marionette": [("drawn, a shot, reload", [g("marionette_draw"), g("marionette_shoot", 1.3), g("marionette_reload_empty", 2.6)]),
                       ("signature: two are hung on strings, each hit jerks them all, the strings are cut", [g("marionette_shoot"), w("strings", 0.06, 1, 0.9), g("marionette_shoot", 1.6), w("strings", 1.66, 1.04, 0.9)] + [w("twang", 2.9 + 0.35 * k, 1.2, 0.7, k) for k in range(4)] + [w("snip", 4.6, 1, 0.5), w("snip", 4.85, 1, 0.5)])],
        "sentry_box": [("drawn, twelve rounds, reload", [g("sentry_box_draw")] + auto("sentry_box", 1.1, 12, 600) + [g("sentry_box_reload_empty", 2.8)]),
                       ("signature: a guard takes over, shoots, and goes home", [w("sentry", 0, 1, 0.9)] + [w("musket", 1.3 + 0.2 * k, (0.96, 1.04, 1.0, 1.07)[k % 4], 0.5, k) for k in range(12)] + [w("dismissed", 4.1, 1, 0.7)])],
        "block_party": [("drawn, reload", [g("block_party_draw"), g("block_party_reload_empty", 1.4)]),
                        ("signature: a shot, five blocks land, they dance, they burst", [g("block_party_shoot"), w("blocks", 0.6)] + [w("dance", 1.5 + 0.5 * k, (1, 1.12)[k % 2], 0.8) for k in range(8)] + [w("party_pop", 5.5 + 0.15 * k, 0.85 + 0.1 * k, 0.9, k) for k in range(5)])],
        "stasis": [("drawn, a shot, reload", [g("stasis_draw"), g("stasis_shoot", 1.3), g("stasis_reload_empty", 2.4)]),
                   ("signature: a shot, everything stops, and is let go one by one", [g("stasis_shoot"), w("stasis", 0.15)] + [w("thaw", 2.4 + 0.3 * k, (0.95, 1.07, 1.0)[k], 0.7, k) for k in range(3)])],
    }
