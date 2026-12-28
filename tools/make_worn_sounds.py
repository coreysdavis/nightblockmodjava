"""The sounds of worn gear (0.164.0), from the recordings in tools/wonder_sources (all CC0 or our own; see sources.csv).

Run from the project folder:  python tools/make_worn_sounds.py
"""
import make_gear_sounds as g
from wonder_synth import *  # noqa: F403


def hold(r):
    # a lead sole that will not shift: iron on the ground, and the nails take the strain
    return stack(0.8, (low(clip("bassdrum", -4, 0.5), 700), 0, 0), (low(clip("iron", -7, 0.5), 2400), 0.005, -3), (low(clip("scrape", -8, 0.4), 1500), 0.04, -8))


def unlid(r):
    # the rope slips, the lid is lifted, something settles inside
    return stack(1.0, (low(clip("scrape", -9, 0.6), 1500), 0, 0), (low(clip("knock", -7, 0.3), 1300), 0.42, -1), (low(clip("rubber", -6, 0.25), 1600), 0.02, -6))


def toll(r):
    # one stroke, low and close, and it does not ring for long: a hand is laid on it
    n = clip("bell", -9, 1.7)
    n = low(n, 3000) * g.fall(len(n) / SR, 0.55, 0.002)[:len(n)]
    return stack(1.7, (n, 0, 0), (low(clip("knock", -6, 0.2), 1800), 0, -9))


if __name__ == "__main__":
    g.save({"gear_boots_hold": (hold, -17, "Heavy Boots hold fast", 0), "gear_frame_open": (unlid, -19, "Pack Frame opens", 0),
            "gear_bell_toll": (toll, -16, "Mourner's Bell tolls", 0)})
