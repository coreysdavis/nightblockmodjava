"""The Lamplighter's and the Flare Gun's sounds (0.161.0), from the recordings in tools/wonder_sources (all CC0 or our own;
see sources.csv). He is glass, breath and a brass-shod pole; the flare a cardboard tube and burning powder.

Run from the project folder:  python tools/make_lamplighter_sounds.py
"""
import make_gear_sounds as g
from wonder_synth import *  # noqa: F403


def breathe(r, seconds, lo, hi, shape):
    """Air through a throat: noise that opens and closes, with a flutter in it."""
    y = g.rush(r, seconds, lo, hi, shape)
    return y * (0.72 + 0.28 * np.sin(2 * np.pi * 17 * np.arange(len(y)) / SR))


def breath(r):
    inn = breathe(r, 1.5, 260, g.curve(1.5, (0, 700), (1.2, 2600), (1.5, 900), log=True), g.curve(1.5, (0, 0), (1.1, 1), (1.5, 0)))
    out = breathe(r, 1.6, 120, g.curve(1.6, (0, 1500), (1.6, 350), log=True), g.curve(1.6, (0, 0), (0.15, 1), (1.6, 0)))
    rattle = g.grains(r, 1.5, 24, g.tick(1800, 5200, 0.012), g.curve(1.5, (0, 0), (0.4, 1), (1.5, 0)))
    moan = low(clip("horn", -22, 1.8), 700) * np.hanning(len(clip("horn", -22, 1.8)))
    return stack(3.4, (inn, 0, 0), (out, 1.6, -1), (moan, 1.5, -5), (rattle, 1.5, -15), (low(clip("glass_a", -12, 0.5), 3000), 1.45, -16))


def step(r):
    return stack(0.7, (low(clip("knock", -8, 0.3), 1100), 0, 0), (low(clip("iron", -3, 0.5), 3400), 0.004, -6), (low(clip("chain_b", -6, 0.4), 2600), 0.12, -16))


def reach(r):
    wood = low(clip("scrape", -7, 0.9), 1600)
    return stack(1.3, (wood, 0, -2), (low(clip("bell", -14, 1.1), 1800), 0.15, -8), (breathe(r, 1.2, 300, 1500, g.curve(1.2, (0, 0), (1.0, 1), (1.2, 0))), 0.05, -4))


def snuff(r):
    # the bell goes over the flame: a dull clap, the hiss of it dying, and he swallows
    hiss = g.rush(r, 0.9, 900, g.curve(0.9, (0, 7500), (0.9, 1300), log=True), g.fall(0.9, 0.22, 0.004))
    gulp = low(clip("drip", -20, 0.5), 700)
    return stack(1.5, (low(clip("bell", -17, 1.2), 1500), 0, 0), (low(clip("tube", -10, 0.2), 1000), 0, 0), (hiss, 0.03, -5), (gulp, 0.75, 0), (low(clip("bassdrum", -9, 0.5), 260), 0.78, -5))


def dull(r):
    return stack(0.45, (low(clip("rubber", -10, 0.25), 900), 0, 0), (low(clip("knock", -12, 0.3), 600), 0, 0), (low(clip("glass_b", -10, 0.3), 2200), 0.01, -12))


def alight(r):
    whoof = g.rush(r, 0.9, 70, g.curve(0.9, (0, 400), (0.12, 2600), (0.9, 350), log=True), g.curve(0.9, (0, 0), (0.1, 1), (0.9, 0)))
    cry = low(clip("horn", -8, 1.4), 2600) * np.hanning(len(clip("horn", -8, 1.4)))
    crack = g.grains(r, 1.0, 38, g.tick(1500, 6000, 0.006), g.fall(1.0, 0.4, 0.05))
    return stack(1.8, (whoof, 0, 0), (cry, 0.12, -4), (low(clip("glass_c", -7, 0.8), 5000), 0.02, -8), (crack, 0.1, -12))


def swing(r):
    air = g.rush(r, 0.45, 110, g.curve(0.45, (0, 500), (0.2, 2400), (0.45, 500), log=True), g.curve(0.45, (0, 0), (0.2, 1), (0.45, 0)))
    return stack(1.1, (air, 0, -2), (low(clip("bell", -10, 0.9), 2200), 0.16, -3), (low(clip("knock", -9, 0.3), 1200), 0.16, 0))


def hurt(r):
    return stack(0.9, (low(clip("glass_b", -4, 0.6), 6000), 0, 0), (low(clip("horn", -11, 0.7), 1900) * g.fall(len(clip("horn", -11, 0.7)) / SR, 0.25, 0.02)[:len(clip("horn", -11, 0.7))], 0.01, -3))


def dies(r):
    n = low(clip("horn", -14, 2.4), 2000)
    n = np.interp(np.cumsum(np.linspace(1.3, 0.45, len(n))), np.arange(len(n)), n) * np.linspace(1, 0, len(n)) ** 0.6
    shards = g.grains(r, 1.6, 45, g.tick(2200, 7000, 0.02), g.fall(1.6, 0.4))
    return stack(3.2, (low(clip("glass_a", -5, 1.0), 7000), 0, 0), (low(clip("glass_c", -9, 1.2), 5000), 0.06, -3), (n, 0.05, 0), (shards, 0.05, -9),
                 (low(clip("knock", -11, 0.4), 800), 1.3, 0), (low(clip("bell", -13, 1.6), 1700), 1.45, -4))


def relight(r):
    return stack(0.6, (g.rush(r, 0.4, 120, g.curve(0.4, (0, 600), (0.06, 3000), (0.4, 600), log=True), g.fall(0.4, 0.12, 0.03)), 0, 0), (g.grains(r, 0.5, 30, g.tick(1200, 5000, 0.005), g.fall(0.5, 0.2)), 0.02, -9))


def flare_fire(r):
    tail = g.rush(r, 1.0, 700, g.curve(1.0, (0, 7000), (1.0, 1700), log=True), g.fall(1.0, 0.3, 0.01))
    return stack(1.2, (low(clip("tube", -5, 0.2), 2200), 0, 0), (low(clip("bassdrum", 1, 0.5), 900), 0, 0), (low(clip("crack", -8, 0.12), 3200), 0, -5), (tail, 0.02, -4))


def flare_stick(r):
    return stack(0.7, (low(clip("knock", -2, 0.2), 1900), 0, 0), (g.rush(r, 0.6, 500, g.curve(0.6, (0, 5500), (0.6, 2000), log=True), g.fall(0.6, 0.2, 0.01)), 0.01, -3))


def flare_burn(r):
    n = 1.5
    shape = g.curve(n, (0, 0), (0.2, 1), (1.2, 1), (n, 0))
    return stack(n, (g.rush(r, n, 900, 4600, shape), 0, 0), (g.rush(r, n, 90, 420, shape), 0, -2), (g.grains(r, n, 55, g.tick(1500, 7000, 0.004), shape), 0, -7))


if __name__ == "__main__":
    g.save({"lamplighter_breath": (breath, -17, "Something draws a long breath", 40), "lamplighter_step": (step, -18, "A pole strikes the ground", 0),
            "lamplighter_reach": (reach, -17, "Lamplighter reaches for a light", 0), "lamplighter_snuff": (snuff, -14, "A light goes out", 40),
            "lamplighter_dull": (dull, -19, "The dark swallows a shot", 0), "lamplighter_lit": (alight, -13, "Lamplighter's lamp flares up", 40),
            "lamplighter_swing": (swing, -15, "Lamplighter swings his pole", 0), "lamplighter_hurt": (hurt, -16, "Lamplighter's glass cracks", 0),
            "lamplighter_dies": (dies, -12, "Lamplighter goes out", 40), "lamp_relight": (relight, -20, "A light burns again", 0),
            "gear_flare_fire": (flare_fire, -14, "Flare Gun fires", 0), "flare_stick": (flare_stick, -18, "Flare lands", 0), "flare_burn": (flare_burn, -24, "Flare burns", 0)})
