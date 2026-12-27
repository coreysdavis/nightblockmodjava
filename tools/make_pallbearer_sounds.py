"""The Pallbearer's sounds (0.143.0), from the recordings in tools/wonder_sources (all CC0 or our own; see sources.csv).
Its voice is our own balloon-pipe recording, slowed until it is a horn over a graveyard; its wings are wet canvas.

Run from the project folder:  python tools/make_pallbearer_sounds.py
"""
import make_gear_sounds as g
from wonder_synth import *  # noqa: F403


def swell(n, a, b):
    t = np.linspace(0, 1, n)
    return np.minimum(1, t / a) * np.minimum(1, (1 - t) / b)


def moan(semis, seconds, cut):
    y = clip("horn", semis, seconds)
    return low(y, cut) * swell(len(y), 0.25, 0.4)


def call(r):
    return stack(3.0, (moan(-17, 2.8, 2600), 0, 0), (moan(-24, 2.8, 800), 0.1, -3), (moan(-9.5, 2.4, 3200), 0.3, -4), (moan(-16.6, 2.4, 1100), 0.35, -8), (low(clip("chain_a", -7, 1.0), 2600), 0.5, -16), (low(clip("chain_b", -5, 0.8), 2600), 1.5, -18))


def wing(r):
    down = g.rush(r, 0.7, 60, g.curve(0.7, (0, 300), (0.18, 1500), (0.7, 250), log=True), g.curve(0.7, (0, 0), (0.16, 1), (0.7, 0)))
    flap = g.grains(r, 0.4, 45, g.tick(200, 900, 0.015), g.fall(0.4, 0.12))
    return stack(0.85, (down, 0, 0), (low(clip("bassdrum", -7, 0.5), 300), 0.1, -5), (flap, 0.12, -13))


def drop(r):
    return stack(1.0, (low(clip("chain_a", -4, 0.9), 4200), 0, 0), (low(clip("iron", -6, 0.5), 3000), 0.02, -4), (low(clip("chain_b", -8, 0.8), 3000), 0.14, -3), (low(clip("knock", -9, 0.3), 900), 0.22, -2))


def dies(r):
    n = moan(-19, 2.0, 1700)
    bend = np.interp(np.cumsum(np.linspace(1.35, 0.55, len(n))), np.arange(len(n)), n)
    return stack(2.4, (bend, 0, 0), (low(clip("crack", -10, 0.12), 3000), 0, -2), (g.splinters(r, 0.8, 90, g.fall(0.8, 0.25)), 0.02, -9), (low(clip("chain_a", -6, 1.0), 3200), 0.3, -8), (low(clip("knock", -12, 0.3), 800), 0.9, -5))


if __name__ == "__main__":
    g.save({"carrier_call": (call, -14, "Pallbearer sounds its horn", 0), "carrier_wing": (wing, -17, "Pallbearer beats its wings", 0),
            "carrier_drop": (drop, -14, "Pallbearer lets go", 0), "carrier_dies": (dies, -13, "Pallbearer falls", 0)})
