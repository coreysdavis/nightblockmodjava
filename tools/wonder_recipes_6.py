"""
The sounds of the last six wonder weapons, those of 0.134.0 (run through make_wonder_sounds.py). Their materials:
  bullet_garden  soil, clay pots, a tin watering can, leaves; warm and round, G major
  kaleidoscope   small chips of coloured glass in a brass tube; light, an open chord on C sharp
  horde_roller   chewing gum: wet, stretched, slow; a gumball machine
  black_hole     everything runs backward and down; hardly anything above 900 Hz
  faultline      boulders, gravel, the ground itself; the slowest and the lowest
  exit_wound     a concrete stairwell, a fire door with a push bar, a lit sign that hums
"""
from wonder_synth import *  # noqa: F403
from wonder_recipes_2 import FULL, cork, handled, puff, pulses, reloads, takes, thump


def swell(seconds, up=1.0):
    return np.sin(np.pi * np.linspace(0, 1, ns(seconds)) ** up)


# ------------------------------------------------------------------------------------------- Bullet Garden
def clay(r, f, seconds=0.16, long_=1.0):
    """A flower pot is touched: fired clay, a dull ring that is soon over."""
    return struck(r, seconds, f, tuple((a, b, c * long_) for a, b, c in ((1, 0, 0.034), (1.83, -5, 0.02), (2.71, -9, 0.011), (4.1, -16, 0.005))), 0.005)


def soil(r, seconds, rate, shape):
    """Crumbs of earth."""
    return grains(r, seconds, rate, tick(260, 1500, 0.009), np.clip(shape, 0, 1))


def leaves(r, seconds, shape):
    m = np.abs(wander(r, seconds, 26)) ** 1.4 + 0.08
    return moving(noise(r, seconds), 900, 1700 + 1500 * m, 2) * m * shape


def water(r, seconds, shape, a=420, b=1250):
    """Out of a watering can: many small drops, each with its own little note."""
    def drop(q):
        f, d = q.uniform(a, b), 0.035
        return np.sin(phase(curve(d, (0, f), (d, f * 1.7), log=True))) * fall(d, 0.009, 0.002)
    return stack(seconds, (grains(r, seconds, 85, drop, np.clip(shape, 0, 1)), 0, 0), (moving(noise(r, seconds), 500, 2300, 2) * shape, 0, -9))


def bullet_garden_shoot():
    """Not a crack at all: a spade goes into wet earth, and a moment later the pot knocks: held down, it gallops."""
    r = rng("bullet_garden_shoot")
    dig = curve(0.1, (0, 150), (0.018, 230), (0.1, 66), log=True)
    y = drive(stack(0.13, (np.sin(phase(dig)) * fall(0.1, 0.027, 0.002), 0, 0), (puff(r, 0.09, 160, 1500, 420, 0.022, 0.002), 0, -3), (low(clip("drum", 2, 0.12, fade=0.06), 900), 0, -5)), 6, 0.1)
    knock_ = stack(0.18, (clay(r, 294, 0.17, 1.7), 0, 0), (clay(r, 392, 0.14, 1.2), 0.006, -6), (low(clip("knock", 0, 0.08), 1300), 0, -5))
    return stack(0.24, (y, 0, 0), (knock_, 0.043, -0.5), (soil(r, 0.14, 210, curve(0.14, (0, 1), (0.14, 0))), 0.02, -9))


def bullet_garden_draw():
    r = rng("bullet_garden_draw")
    y = stack(0.95, (leaves(r, 0.5, swell(0.5)), 0, -3), (low(clip("knock", -4, 0.2), 1000), 0.02, -5), (soil(r, 0.3, 90, curve(0.3, (0, 1), (0.3, 0.1))), 0.12, -8),
              (clay(r, 294, 0.2, 1.4), 0.42, 0), (clay(r, 392, 0.2, 1.4), 0.56, -3), (low(clip("tin", -9, 0.14), 1700), 0.62, -8))
    return room(r, y, 0.2, size=0.012, wet=-20, bright=2000)


def bullet_garden_reload(seconds, feed):
    """The pot lifts out, fresh earth is poured in, the pot is set down and patted, and the can waters it."""
    r = rng("bullet_garden_reload")
    pour, wet = feed - 1.9, seconds - feed - 0.45
    y = stack(seconds, (low(clip("knock", -5, 0.25), 1000), 0.1, -1), (clay(r, 262, 0.25, 1.6), 0.12, -2), (leaves(r, 0.6, swell(0.6)), 0.25, -8),
              (soil(r, pour, 130, swell(pour) ** 0.7), 0.95, -5), (moving(noise(r, pour), 180, 900, 2) * swell(pour) * (0.4 + 0.6 * np.abs(wander(r, pour, 7))), 0.95, -8),
              (low(clip("knock", -6, 0.3), 850), feed, 0), (clay(r, 220, 0.3, 1.7), feed, -1), (thump(0.12, 130, 75, 0.03), feed - 0.42, -5), (thump(0.12, 120, 72, 0.03), feed - 0.2, -5),
              (soil(r, 0.2, 120, fall(0.2, 0.06)), feed + 0.01, -10), (low(clip("tin", -7, 0.16), 1900), feed + 0.28, -5), (water(r, wet, swell(wet, 0.6)), feed + 0.4, -6))
    return room(r, y + handled(r, seconds, 0.6, feed - 0.4, 3, -21), 0.2, size=0.012, wet=-20, bright=1900)


def plant(take):
    """A seed goes into the soil: one soft plop."""
    r = rng("wonder_plant%d" % take)
    f = (300, 350, 265)[take]
    plop = np.sin(phase(curve(0.07, (0, f), (0.07, f * 1.8), log=True))) * fall(0.07, 0.016, 0.003)
    return stack(0.15, (plop, 0, 0), (thump(0.06, 140, 85, 0.014, 0.002), 0, -4), (soil(r, 0.09, 200, curve(0.09, (0, 1), (0.09, 0))), 0.012, -7))


def bloom(take):
    """A flower shoots: a soft pop out of a round mouth, and its petals shake."""
    r = rng("wonder_bloom%d" % take)
    f = (392, 440, 369)[take]
    mouth = np.sin(phase(curve(0.1, (0, f * 0.62), (0.025, f), (0.1, f * 1.06), log=True))) * fall(0.1, 0.024, 0.002)
    flutter = moving(noise(r, 0.12), 700, 2400, 2) * (0.5 + 0.5 * np.sin(phase(np.full(ns(0.12), 47.0)))) * fall(0.12, 0.04, 0.008)
    return stack(0.2, (mouth, 0, 0), (cork(r, f * 0.8), 0, -6), (flutter, 0.02, -7))


def harvest():
    """Water falls on all of them and the whole garden stands up."""
    r = rng("wonder_harvest")
    s = 1.35
    y = stack(s, (low(clip("tin", -8, 0.2), 1900), 0, -7), (water(r, 0.95, curve(0.95, (0, 0.2), (0.15, 1), (0.95, 0))), 0.03, -2), (leaves(r, 0.9, swell(0.9, 0.7)), 0.3, -3))
    for k, f in enumerate((196, 246.9, 293.7, 392, 493.9)):
        stem = tone(r, curve(0.5, (0, f * 0.8), (0.09, f), (0.5, f), log=True), ((1, 1), (2, 0.25), (3, 0.08)), voices=2, cents=6) * fall(0.5, 0.15, 0.03)
        y += stack(s, (stem, 0.22 + 0.075 * k, -4 - 0.5 * k), (clay(r, f * 2, 0.12), 0.22 + 0.075 * k, -13))
    return room(r, y, 0.5, size=0.025, wet=-17, bright=2300)


# ------------------------------------------------------------------------------------------- Kaleidoscope
CHORD = (554.37, 830.61, 932.33, 1244.5)                # C# G# A# D#: open, belongs nowhere


def chip(r, f, seconds=0.09, long_=1.0):
    """A bead of glass against another."""
    return struck(r, seconds, f, tuple((a, b, c * long_) for a, b, c in ((1, 0, 0.022), (2.41, -8, 0.01), (3.9, -17, 0.004))), 0.003)


def tumble(r, seconds, rate, shape, top=1.0):
    """The chips slide round in the tube."""
    def one(q):
        return low(stack(0.06, (chip(q, q.choice(CHORD) * q.choice((1, 1, 1.5)) * top, 0.05), 0, 0), (low(clip("glass_b", q.uniform(-7, -2), 0.04), 2800), 0, -7)), 3200)
    return grains(r, seconds, rate, one, np.clip(shape, 0, 1))


def brass_turn(r, seconds, a, b):
    return pulses(r, seconds, curve(seconds, (0, a), (seconds, b)), struck(r, 0.03, 740, ((1, 0, 0.006), (1.63, -4, 0.004), (2.7, -11, 0.002)), 0.008), 0.2)


def kaleidoscope_shoot():
    """Twenty of these a second: a small tap of air and one bead."""
    r = rng("kaleidoscope_shoot")
    tap = stack(0.05, (thump(0.04, 230, 120, 0.009), 0, 0), (puff(r, 0.03, 300, 2600, 900, 0.005, 0.0006), 0, -4))
    return low(stack(0.085, (tap, 0, -1), (chip(r, 830.61, 0.08, 0.8), 0.001, 0), (chip(r, 554.37, 0.08), 0.001, -5)), 3400)


def kaleidoscope_draw():
    r = rng("kaleidoscope_draw")
    y = stack(1.3, (low(clip("knock", -5, 0.2), 1000), 0, -3), (brass_turn(r, 0.6, 12, 30), 0.12, -6), (tumble(r, 0.85, 26, swell(0.85)), 0.15, -2), (low(clip("metal", -8, 0.25), 1900), 0.84, -5))
    for k, f in enumerate(CHORD[:3]):
        y += stack(1.3, (chip(r, f, 0.4, 5), 0.84 + 0.05 * k, -3 - k))
    return room(r, y, 0.4, size=0.015, wet=-18, bright=2700)


def facet():
    """The tube clicks one notch on, the chips fall over, and a new picture stands there."""
    r = rng("wonder_facet")
    s = 0.95
    y = stack(s, (low(clip("bounce", 1, 0.1), 2600), 0, -2), (low(clip("tube", -3, 0.08), 2000), 0, -4), (tumble(r, 0.22, 60, curve(0.22, (0, 1), (0.22, 0.1))), 0.02, -5))
    for k, f in enumerate(CHORD):
        held = tone(r, np.full(ns(0.8), f / 2), ((1, 1), (2, 0.4)), voices=3, cents=6, drift=3) * fall(0.8, 0.2, 0.012)
        y += stack(s, (chip(r, f, 0.7, 9), 0.06 + 0.018 * k, -1 - k), (held, 0.06, -9))
    return room(r, y, 0.6, size=0.03, wet=-16, bright=2600)


# ------------------------------------------------------------------------------------------- Horde Roller
def stretch(r, seconds, a, b, wet=0.6):
    """Gum is pulled: it sticks and lets go, many times a second, and its mouth opens."""
    x = np.linspace(0, 1, ns(seconds))
    f = curve(seconds, (0, a), (seconds, b), log=True) * (1 + 0.12 * wander(r, seconds, 14))
    skin = tone(r, f, FULL[:16], voices=2, cents=20, drift=30, rate=14) * (1 - wet * 0.6 * (0.5 + 0.5 * np.sin(phase(f * 0.25))))
    mouth = curve(seconds, (0, 380), (seconds * 0.6, 1050), (seconds, 600), log=True)
    return moving(skin, mouth * 0.55, mouth * 1.35, 2) * np.sin(np.pi * x ** 0.7)


def smack(r, f=240, seconds=0.12):
    """Lips, or a hand taken off wet gum."""
    pop_ = np.sin(phase(curve(seconds, (0, f), (seconds * 0.5, f * 2.3), (seconds, f * 2.5), log=True))) * fall(seconds, seconds / 5, 0.003)
    return stack(seconds, (pop_, 0, 0), (moving(noise(r, seconds), 350, 1900, 2) * fall(seconds, 0.012, 0.001), 0, -5), (low(clip("drip", -6, seconds), 1500), 0.005, -6))


def gumballs(r, seconds, rate, shape):
    """Sugar balls run down inside the machine."""
    return grains(r, seconds, rate, lambda q: struck(q, 0.05, q.uniform(620, 980), ((1, 0, 0.008), (1.9, -7, 0.004)), 0.004), np.clip(shape, 0, 1))


def horde_roller_shoot():
    r = rng("horde_roller_shoot")
    bend = curve(0.36, (0, 74), (0.05, 190), (0.36, 62), log=True) * (1 + 0.05 * np.sin(phase(np.full(ns(0.36), 17.0))))
    belly = tone(r, bend, ((1, 1), (2, 0.55), (3, 0.3), (4, 0.12)), voices=2, cents=12) * fall(0.36, 0.09, 0.004)
    y = drive(stack(0.5, (belly, 0, 0), (thump(0.25, 150, 48, 0.055), 0, 0), (low(clip("rubber", -8, 0.3), 1300), 0, -3), (puff(r, 0.12, 180, 1900, 500, 0.022, 0.002), 0, -4)), 6, 0.1)
    return room(r, stack(0.8, (y, 0, 0), (stretch(r, 0.3, 130, 70), 0.12, -9)), 0.35, size=0.018, wet=-19, bright=1500)


def horde_roller_draw():
    r = rng("horde_roller_draw")
    y = stack(0.8, (low(clip("rubber", -5, 0.25), 1500), 0, -2), (gumballs(r, 0.5, 24, curve(0.5, (0, 1), (0.5, 0.2))), 0.08, -3), (stretch(r, 0.22, 90, 170), 0.32, -4), (smack(r, 230), 0.55, 0))
    return room(r, y, 0.15, size=0.008, wet=-21, bright=2000)


def horde_roller_reload(seconds, feed):
    """A coin, the handle goes round, one big ball drops, and it is squeezed in."""
    r = rng("horde_roller_reload")
    turn = pulses(r, 0.6, np.full(ns(0.6), 13.0), low(clip("tin", -5, 0.07), 2000), 0.3)
    y = stack(seconds, (low(clip("metal", 2, 0.18), 2600), 0.12, -4), (low(clip("bounce", 0, 0.2), 2300), 0.24, -7), (turn, 0.55, -4), (gumballs(r, 0.9, 26, curve(0.9, (0, 0.2), (0.4, 1), (0.9, 0.2))), 0.95, -4),
              (thump(0.15, 170, 90, 0.03), 1.75, -2), (low(clip("rubber", -4, 0.2), 1500), 1.75, -4), (stretch(r, 0.5, 150, 80), feed - 0.52, -2), (smack(r, 170, 0.18), feed, 0), (low(clip("knock", -6, 0.25), 900), feed, -2),
              (smack(r, 260), feed + 0.27, -8))
    return room(r, y + handled(r, seconds, 0.5, feed - 0.5, 4, -21), 0.15, size=0.008, wet=-21, bright=1900)


def gum():
    """It lands flat, thinks about it, and starts to roll."""
    r = rng("wonder_gum")
    s = 0.95
    roll = moving(noise(r, 0.6), 110, 620, 2) * (0.35 + 0.65 * np.sin(phase(curve(0.6, (0, 5), (0.6, 9)))) ** 2) * curve(0.6, (0, 0), (0.15, 1), (0.6, 0))
    y = stack(s, (thump(0.2, 140, 58, 0.045, 0.002), 0, 0), (smack(r, 150, 0.2), 0, -2), (stretch(r, 0.4, 75, 160), 0.1, -3), (roll, 0.32, -6), (smack(r, 210), 0.5, -10), (smack(r, 230), 0.68, -13))
    return room(r, y, 0.2, size=0.01, wet=-21, bright=1500)


def stick(take):
    r = rng("wonder_stick%d" % take)
    return stack(0.27, (smack(r, (200, 225, 180)[take], 0.13), 0, 0), (stretch(r, 0.16, (170, 150, 190)[take], 95), 0.045, -3), (thump(0.08, 160, 90, 0.018, 0.002), 0, -4))


def gumpop():
    """The biggest bubble there ever was: it creaks for a moment, then it is all over everyone."""
    r = rng("wonder_gumpop")
    s, at = 1.0, 0.13
    skin = stretch(r, at + 0.01, 190, 420, 0.3) * np.linspace(0.4, 1, ns(at + 0.01))
    blow = drive(stack(0.4, (thump(0.3, 260, 52, 0.05), 0, 0), (cork(r, 170), 0, -1), (puff(r, 0.16, 220, 3600, 700, 0.024, 0.0005), 0, 0), (low(clip("rubber", -3, 0.25), 1700), 0, -3)), 7, 0.1)
    flap = pulses(r, 0.3, curve(0.3, (0, 34), (0.3, 13)), moving(noise(r, 0.03), 220, 1200, 2) * fall(0.03, 0.008), 0.3) * np.linspace(1, 0, ns(0.3))
    y = stack(s, (skin, 0, -9), (blow, at, 0), (flap, at + 0.05, -8))
    for k in range(6):
        y += stack(s, (smack(r, r.uniform(180, 320)), at + 0.17 + 0.08 * k + r.uniform(-0.02, 0.02), -11 - k))
    return room(r, y, 0.35, size=0.02, wet=-18, bright=1700)


# ------------------------------------------------------------------------------------------- Black Hole
def sucked(r, seconds, a, b, dirt=0.4):
    """A sound that grows into its own end and goes down as it does."""
    grow = np.linspace(0, 1, ns(seconds)) ** 2.2 * np.clip((seconds - t(seconds)) / 0.004, 0, 1)
    f = curve(seconds, (0, a), (seconds, b), log=True)
    return stack(seconds, (tone(r, f, ((1, 1), (2, 0.4), (3.02, 0.2)), voices=3, cents=16, drift=9) * grow, 0, 0), (moving(noise(r, seconds), f * 0.7, f * 3.5, 2) * grow, 0, 20 * np.log10(dirt)))


def deep(r, seconds, a, b, beat=5.0):
    """Two low notes that do not agree, slowly sinking."""
    f = curve(seconds, (0, a), (seconds, b), log=True)
    return tone(r, f, ((1, 1), (2, 0.5), (3, 0.28), (4.02, 0.12)), voices=2, cents=8, drift=4) + 0.8 * tone(r, f + beat, ((1, 1), (2, 0.5), (3, 0.2)), voices=1, cents=0, drift=4)


def black_hole_shoot():
    """The shot is heard for a moment, is drawn back in, and a door shuts on it."""
    r = rng("black_hole_shoot")
    crack = drive(stack(0.09, (thump(0.08, 240, 80, 0.02), 0, 0), (puff(r, 0.05, 200, 3000, 700, 0.011, 0.0006), 0, 0)), 7, 0.1)
    y = stack(0.75, (crack, 0, 1), (sucked(r, 0.27, 520, 110, 0.8), 0.05, 1), (thump(0.26, 105, 40, 0.06, 0.002), 0.32, 0), (deep(r, 0.4, 92, 58) * fall(0.4, 0.1, 0.01), 0.32, -5))
    return low(y, 2200)


def black_hole_draw():
    r = rng("black_hole_draw")
    ring = moving(tone(r, curve(0.55, (0, 180), (0.55, 92), log=True), FULL[:12], voices=3, cents=12), 90, 700, 2) * (1 + 0.6 * np.sin(phase(curve(0.55, (0, 6), (0.55, 13))))) * swell(0.55)
    return low(stack(0.75, (sucked(r, 0.14, 350, 120), 0, -4), (low(clip("knock", -8, 0.25), 700), 0.13, -1), (ring, 0.1, -2), (thump(0.15, 110, 55, 0.035, 0.002), 0.5, -2)), 1800)


def black_hole_reload(seconds, feed):
    """The cage opens, what was in it leaves backward, a new one drops into place and starts turning."""
    r = rng("black_hole_reload")
    d = min(0.5, feed * 0.4)
    y = stack(seconds, (low(clip("tube", -7, 0.18), 1400), 0.05, -3), (sucked(r, d, 520, 130, 0.6), 0.12, -4), (thump(0.15, 120, 55, 0.03, 0.002), 0.12 + d, -4), (sucked(r, 0.3, 300, 110), feed - 0.3, -5),
              (low(clip("knock", -7, 0.3), 800), feed, 0), (thump(0.22, 115, 46, 0.05, 0.002), feed, 0), (deep(r, seconds - feed, 70, 82, 7) * curve(seconds - feed, (0, 0), (0.08, 1), (seconds - feed, 0)), feed, -6))
    return low(y + handled(r, seconds, 0.4, feed - 0.1, 5, -20), 1700)


def orb():
    """It sets off: a hum that sinks under the floor."""
    r = rng("wonder_orb")
    s = 1.0
    turn = 1 + 0.45 * np.sin(phase(curve(s, (0, 11), (s, 5))))
    y = stack(s, (deep(r, s, 132, 66) * turn * curve(s, (0, 0), (0.09, 1), (0.5, 0.75), (s, 0)), 0, 0), (moving(noise(r, s), 130, curve(s, (0, 900), (s, 250), log=True), 2) * turn * swell(s, 0.6), 0, -9))
    return low(y, 1500)


def collapse(take):
    """All the air goes in, and something shuts."""
    r = rng("wonder_collapse%d" % take)
    d = (0.23, 0.2)[take]
    y = stack(0.6, (sucked(r, d, (700, 620)[take], 110, 1.1), 0, -2), (thump(0.24, (105, 96)[take], 42, 0.05, 0.001), d, 0), (low(clip("bassdrum", (2, 1)[take], 0.3, fade=0.2), 500), d, -3), (low(clip("knock", -9, 0.25), 600), d, -5))
    return low(y, 2000)


# ------------------------------------------------------------------------------------------- Faultline
def rock(r, f, seconds=0.2, rough=1.0):
    """One stone hits another: many dull notes that are gone at once, and grit."""
    y = struck(r, seconds, f, ((1, 0, 0.022), (1.37, -1, 0.018), (1.93, -2, 0.013), (2.66, -5, 0.008), (3.8, -9, 0.005)), 0.012)
    return stack(seconds, (y, 0, 0), (moving(noise(r, seconds), f * 0.8, 2600, 2) * fall(seconds, 0.014 * rough, 0.0008), 0, -4))


def rubble(r, seconds, rate, shape, a=170, b=620):
    """Stones of all sizes roll and settle."""
    return grains(r, seconds, rate, lambda q: rock(q, np.exp(q.uniform(np.log(a), np.log(b))), 0.09, 0.6), np.clip(shape, 0, 1))


def quake(r, seconds, shape, top=260):
    m = 0.35 + 0.65 * np.abs(wander(r, seconds, 17))
    return moving(noise(r, seconds), 34, top, 2) * m * shape


def faultline_shoot():
    r = rng("faultline_shoot")
    blow = drive(stack(0.6, (thump(0.5, 130, 36, 0.1), 0, 0), (low(clip("bassdrum", -3, 0.6, fade=0.4), 700), 0, -1), (puff(r, 0.2, 110, 3600, 420, 0.034, 0.0006), 0, 0), (rock(r, 210, 0.25, 2), 0.002, -1)), 9, 0.12)
    y = stack(1.35, (blow, 0, 0), (rubble(r, 0.8, 34, curve(0.8, (0, 1), (0.8, 0))), 0.1, -8), (quake(r, 1.0, fall(1.0, 0.25, 0.03)), 0.05, -5))
    return room(r, y, 0.9, size=0.05, wet=-16, bright=1500, dark=300)


def faultline_draw():
    r = rng("faultline_draw")
    grind = moving(noise(r, 0.6), 130, 900, 2) * np.abs(wander(r, 0.6, 38)) * swell(0.6)
    y = stack(1.2, (low(clip("ram", -5, 0.4), 900), 0, -2), (grind, 0.2, -4), (rubble(r, 0.6, 14, swell(0.6)), 0.2, -5), (rock(r, 180, 0.25), 0.82, 0), (low(clip("iron", -7, 0.3), 1000), 0.82, -5))
    return room(r, y, 0.4, size=0.025, wet=-18, bright=1400)


def faultline_reload(seconds, feed):
    """A slab is dragged out, a slab is dragged in, and the great bolt goes over."""
    r = rng("faultline_reload")

    def drag(d):
        return moving(noise(r, d), 120, 850, 2) * (0.15 + np.abs(wander(r, d, 32))) * swell(d, 0.8)
    pull = seconds - 0.62
    y = stack(seconds, (low(clip("knock", -8, 0.3), 700), 0.12, -2), (drag(0.55), 0.18, -5), (rock(r, 160, 0.25), 0.78, -3), (rubble(r, 0.5, 18, curve(0.5, (0, 1), (0.5, 0))), 0.85, -9), (drag(0.8), feed - 0.95, -5),
              (rock(r, 140, 0.3, 1.5), feed, 0), (thump(0.25, 110, 44, 0.05), feed, 0), (low(clip("iron", -8, 0.35), 900), feed, -6), (rubble(r, 0.4, 22, curve(0.4, (0, 1), (0.4, 0))), feed + 0.03, -9),
              (drag(0.22), pull, -5), (rock(r, 200, 0.2), pull + 0.24, -2), (low(clip("ram", -4, 0.3), 1100), pull + 0.24, -3))
    return room(r, y + handled(r, seconds, 0.9, feed - 0.9, 3, -22), 0.4, size=0.025, wet=-18, bright=1300)


def rupture():
    """The ground tears along a line: first a crack, then everything beside it."""
    r = rng("wonder_rupture")
    s = 1.25
    tear = pulses(r, 0.4, curve(0.4, (0, 95), (0.4, 24), log=True), rock(r, 260, 0.05), 0.5) * curve(0.4, (0, 1), (0.4, 0.3))
    y = stack(s, (drive(stack(0.35, (thump(0.3, 140, 38, 0.07), 0, 0), (rock(r, 230, 0.2, 2), 0, 0)), 7, 0.1), 0, 0), (tear, 0.02, -2), (quake(r, 1.1, curve(1.1, (0, 0.6), (0.15, 1), (1.1, 0))), 0.02, -3), (rubble(r, 0.9, 36, curve(0.9, (0, 1), (0.9, 0.05))), 0.12, -6))
    return room(r, y, 0.6, size=0.04, wet=-17, bright=1400, dark=300)


def rumble(take):
    """One step of the crack: it has to lie over the last one and the next one."""
    r = rng("wonder_rumble%d" % take)
    s = 0.42
    y = stack(s, (thump(0.22, (112, 98, 124)[take], 42, 0.05, 0.002), 0, 0), (rock(r, (190, 165, 220)[take], 0.2, 1.5), 0.004, -2), (quake(r, 0.38, swell(0.38, 0.5)), 0.01, -4), (rubble(r, 0.3, 34, curve(0.3, (0, 1), (0.3, 0))), 0.05, -7))
    return low(y, 2200)


def upheaval():
    """It comes up: a blow from below, stones in the air, and one after another they come down again."""
    r = rng("wonder_upheaval")
    s = 1.75
    lift = moving(noise(r, 0.35), 60, curve(0.35, (0, 260), (0.35, 1500), log=True), 2) * curve(0.35, (0, 0.4), (0.06, 1), (0.35, 0))
    y = stack(s, (drive(stack(0.6, (thump(0.55, 115, 34, 0.11), 0, 0), (low(clip("bassdrum", -4, 0.6, fade=0.4), 600), 0, -1), (rock(r, 150, 0.3, 3), 0, -1)), 8, 0.1), 0, 0), (lift, 0.03, -3), (quake(r, 0.9, fall(0.9, 0.22, 0.02)), 0.02, -4))
    for at, f, level in ((0.52, 190, -6), (0.66, 260, -8), (0.77, 150, -5), (0.93, 310, -10), (1.08, 220, -10), (1.27, 350, -14)):
        y += stack(s, (rock(r, f, 0.2), at, level), (thump(0.1, f * 0.6, 60, 0.02), at, level - 2))
    y += stack(s, (rubble(r, 0.8, 26, swell(0.8)), 0.5, -11))
    return room(r, y, 0.7, size=0.045, wet=-17, bright=1300, dark=300)


# ------------------------------------------------------------------------------------------- Exit Wound
def stairwell(r, y, seconds=1.0, wet=-9, bright=2600, slap=-9):
    """Bare concrete, four floors of it: the walls answer one after another."""
    out = np.concatenate([y, np.zeros(max(0, ns(seconds) - len(y)))])
    for k, at in enumerate((0.047, 0.081, 0.127, 0.186)):
        place(out, low(y, bright - 380 * k), at, slap - 3.5 * k)
    return room(r, out, min(1.0, seconds), size=0.045, wet=wet, bright=bright, dark=600)


def neon(r, seconds, shape):
    """The sign over the door: mains in a thin glass tube, not quite steady."""
    f = np.full(ns(seconds), 120.0)
    y = tone(r, f, tuple((k, 1 / k ** 0.6) for k in range(1, 15)), voices=2, cents=3, drift=2)
    return moving(y, 200, 1700, 2) * shape * (1 + 0.15 * wander(r, seconds, 30))


def push_bar(r):
    """The bar goes down, the latch lets go."""
    return stack(0.22, (low(clip("metal", -4, 0.14), 2400), 0, 0), (low(clip("tube", -5, 0.1), 1700), 0, -3), (low(clip("bounce", -3, 0.14), 2300), 0.075, -2), (low(clip("knock", -3, 0.14), 1200), 0.08, -2))


def slab_door(r):
    """A steel door falls into its frame."""
    plate_ = struck(r, 0.4, 118, ((1, 0, 0.09), (1.63, -2, 0.07), (2.4, -4, 0.05), (3.9, -9, 0.025), (6.2, -15, 0.012)), 0.006)
    return drive(stack(0.45, (thump(0.3, 150, 50, 0.05), 0, 0), (plate_, 0, -1), (low(clip("plate", -7, 0.35, fade=0.25), 1500), 0, -6), (puff(r, 0.1, 250, 2600, 700, 0.014), 0, -5), (low(clip("bounce", -4, 0.15), 2200), 0.03, -8)), 5, 0.1)


def exit_wound_shoot():
    r = rng("exit_wound_shoot")
    crack = drive(stack(0.16, (puff(r, 0.09, 550, 5400, 1500, 0.011, 0.0003), 0, 0), (thump(0.14, 330, 82, 0.022), 0, -1), (low(clip("crack", -2, 0.1), 3400), 0, -4)), 9, 0.15)
    return stairwell(r, crack, 1.35, wet=-6, bright=2900, slap=-4)


def exit_wound_draw():
    r = rng("exit_wound_draw")
    y = stack(0.75, (low(clip("knock", -2, 0.2), 1300), 0, -3), (push_bar(r), 0.3, 0), (neon(r, 0.35, curve(0.35, (0, 0), (0.02, 1), (0.05, 0.1), (0.09, 1), (0.35, 0))), 0.4, -10))
    return stairwell(r, y, 1.0, wet=-15, bright=2200)


def exit_wound_reload(seconds, feed):
    """The magazine out and in; a bolt that sounds like a door on each floor."""
    r = rng("exit_wound_reload")
    late = seconds - feed > 0.9                              # after a tactical reload there is time left for the bolt
    bolt = seconds - 0.75 if late else feed - 0.55
    seat = feed if late else feed - 1.5
    y = stack(seconds, (low(clip("tube", -4, 0.14), 1900), 0.12, -3), (low(clip("bounce", -4, 0.2), 2100), 0.14, -5), (low(clip("scrape", -6, 0.3), 1700), seat - 0.4, -11), (low(clip("knock", -4, 0.25), 1100), seat, 0),
              (low(clip("tin", -6, 0.14), 2000), seat, -5), (low(clip("scrape", -4, 0.16), 2100), bolt - 0.22, -8), (push_bar(r), bolt, -1), (low(clip("ram", 0, 0.25), 1500), bolt + 0.33, -1), (low(clip("bounce", -6, 0.2), 2000), bolt + 0.33, -4))
    return stairwell(r, y + handled(r, seconds, 0.5, seat - 0.1, 4, -20), seconds, wet=-17, bright=2000)


def door():
    """The bar, the latch, a long tired hinge, and the sign stammers on."""
    r = rng("wonder_door")
    s = 1.25
    f = curve(0.55, (0, 58), (0.3, 92), (0.55, 74), log=True) * (1 + 0.08 * wander(r, 0.55, 12))
    hinge = pulses(r, 0.55, f, struck(r, 0.04, 470, ((1, 0, 0.01), (1.7, -3, 0.007), (2.9, -8, 0.003)), 0.01), 0.3) * swell(0.55)
    sign = neon(r, 0.7, curve(0.7, (0, 0), (0.01, 1), (0.05, 1), (0.06, 0), (0.14, 0), (0.15, 1), (0.2, 1), (0.21, 0.1), (0.27, 0.1), (0.28, 1), (0.5, 0.8), (0.7, 0)))
    y = stack(s, (push_bar(r), 0, 0), (hinge, 0.14, -5), (sign, 0.45, -5))
    return stairwell(r, y, 1.45, wet=-14, bright=2200)


def noexit():
    """No."""
    r = rng("wonder_noexit")
    d = 0.1
    y = tone(r, np.full(ns(d), 155.6), tuple((k, 1 / k ** 0.8) for k in range(1, 12)), voices=2, cents=5, drift=2) + 0.6 * tone(r, np.full(ns(d), 164.8), ((1, 1), (3, 0.3), (5, 0.15)), voices=1)
    y = low(moving(y, 130, 1300, 2), 1500) * np.clip(t(d) / 0.004, 0, 1) * np.clip((d - t(d)) / 0.012, 0, 1)
    return stack(0.29, (y, 0, 0), (y, 0.155, -0.5), (low(clip("tube", -3, 0.05), 1700), 0, -9))


def exit_():
    """The door falls shut behind you, and the stairs have already forgotten you."""
    r = rng("wonder_exit")
    gust = moving(noise(r, 0.13), 180, curve(0.13, (0, 500), (0.13, 1900), log=True), 2) * np.linspace(0.05, 1, ns(0.13)) ** 1.5
    y = stack(0.75, (gust, 0, -7), (slab_door(r), 0.125, 0), (neon(r, 0.2, curve(0.2, (0, 1), (0.05, 1), (0.06, 0.1), (0.1, 0.8), (0.2, 0))), 0.3, -14))
    return stairwell(r, y, 1.5, wet=-10, bright=2200)


# ------------------------------------------------------------------------------------------- what is written
SOUNDS = {
    "bullet_garden": {**shots("bullet_garden", bullet_garden_shoot, AUTO - 1.5), T + "bullet_garden_draw": (bullet_garden_draw, DRAW), **reloads("bullet_garden", bullet_garden_reload, (7.3, 6.4), (5.6, 4.7)),
                      **takes("wonder_plant", plant, 3, CUE), **takes("wonder_bloom", bloom, 3, NOTE - 1.5), W + "wonder_harvest": (harvest, NOTE + 1)},
    "kaleidoscope": {**shots("kaleidoscope", kaleidoscope_shoot, AUTO - 4), T + "kaleidoscope_draw": (kaleidoscope_draw, DRAW), W + "wonder_facet": (facet, NOTE + 1)},
    "horde_roller": {**shots("horde_roller", horde_roller_shoot), T + "horde_roller_draw": (horde_roller_draw, DRAW), **reloads("horde_roller", horde_roller_reload, (3.1, 2.63), (3.1, 2.63)),
                     W + "wonder_gum": (gum, NOTE + 1), **takes("wonder_stick", stick, 3, NOTE), W + "wonder_gumpop": (gumpop, SHOT)},
    "black_hole": {**shots("black_hole", black_hole_shoot, SHOT - 0.5), T + "black_hole_draw": (black_hole_draw, DRAW), **reloads("black_hole", black_hole_reload, (2.5, 2.05), (1.95, 1.2)),
                   W + "wonder_orb": (orb, NOTE - 1), **takes("wonder_collapse", collapse, 2, SHOT - 2.5)},
    "faultline": {**shots("faultline", faultline_shoot, SHOT + 1.5), T + "faultline_draw": (faultline_draw, DRAW), **reloads("faultline", faultline_reload, (5.2, 4.3), (4.3, 3.28)),
                  W + "wonder_rupture": (rupture, SHOT - 1), **takes("wonder_rumble", rumble, 3, SHOT - 3), W + "wonder_upheaval": (upheaval, SHOT)},
    "exit_wound": {**shots("exit_wound", exit_wound_shoot, SHOT + 1), T + "exit_wound_draw": (exit_wound_draw, DRAW), **reloads("exit_wound", exit_wound_reload, (5.2, 4.93), (4.0, 2.8)),
                   W + "wonder_door": (door, NOTE + 1), W + "wonder_noexit": (noexit, CUE + 1), W + "wonder_exit": (exit_, SHOT - 1.5)},
}


def scenes():
    """The reel: levels and pitches as WonderFinals plays them."""
    def g(k, at=0.0):
        return T + k, at, 1, 1, 0

    def w(k, at=0.0, pitch=1.0, volume=1.0, take=0):
        return W + "wonder_" + k, at, pitch, volume, take

    def auto(name, at, count, rpm):
        return [g(name + "_shoot", at + k * 60 / rpm) for k in range(count)]
    return {
        "bullet_garden": [("drawn, twenty rounds, some take root", [g("bullet_garden_draw")] + auto("bullet_garden", 1.2, 20, 700) + [w("plant", 1.5 + 0.17 * k, (0.95, 1.1, 1.0, 1.18)[k % 4], 0.35, k) for k in range(8)]),
                          ("signature: the reload, and every flower shoots", [g("bullet_garden_reload_tactical"), w("harvest", 4.7, 1, 0.9)] + [w("bloom", 5.3 + 0.1 * k, 0.85 + 0.024 * k, 0.7, k) for k in range(14)])],
        "kaleidoscope": [("signature: drawn, four seconds held down, the picture opens three times", [g("kaleidoscope_draw")] + auto("kaleidoscope", 1.6, 80, 1200) + [w("facet", 2.6 + k, 1 + 0.2 * k, 0.9) for k in range(3)])],
        "horde_roller": [("drawn, a shot, reload", [g("horde_roller_draw"), g("horde_roller_shoot", 1.1), g("horde_roller_reload_empty", 2.2)]),
                         ("signature: the ball lands, seven stick to it, it bursts", [g("horde_roller_shoot"), w("gum", 0.6)] + [w("stick", 1.5 + 0.28 * k, 0.86 + 0.06 * k, 0.8, k) for k in range(7)] + [w("gumpop", 4.0, 0.85)])],
        "black_hole": [("drawn, a shot, reload", [g("black_hole_draw"), g("black_hole_shoot", 1.1), g("black_hole_reload_empty", 2.2)]),
                       ("signature: three balls set off, and close one after another", [e for k in range(3) for e in (g("black_hole_shoot", 0.5 * k), w("orb", 0.05 + 0.5 * k, (0.94, 1.0, 1.03)[k], 0.8), w("collapse", 2.9 + 0.5 * k, (1.0, 0.92, 1.07)[k], 0.7, k))])],
        "faultline": [("drawn, a shot, reload", [g("faultline_draw"), g("faultline_shoot", 1.5), g("faultline_reload_empty", 3.2)]),
                      ("signature: a shot, the ground splits, the crack runs on and throws up the end", [g("faultline_shoot"), w("rupture", 0.12)] + [w("rumble", 0.3 + 0.2 * k, (0.9, 1.05, 0.97, 1.08)[k % 4], 0.6, k) for k in range(5)] + [w("upheaval", 1.35, 0.97)])],
        "exit_wound": [("drawn, a shot, reload", [g("exit_wound_draw"), g("exit_wound_shoot", 1.3), g("exit_wound_reload_empty", 3.0)]),
                       ("signature: a door is marked, not there, a shot, and out", [w("door"), w("noexit", 2.0, 1, 0.7), g("exit_wound_shoot", 2.9), w("exit", 4.2, 1.0), w("exit", 4.23, 1.12, 0.6)])],
    }
