"""The Choir's sounds (0.169.0), from the recordings in tools/wonder_sources (all CC0 or our own; see sources.csv).
The voices are a real choir (cynicmusic, CC0), sung a little too low and a little too slow.

Run from the project folder:  python tools/make_choir_sounds.py
"""
import make_gear_sounds as g
from wonder_synth import *  # noqa: F403


def voices(semis, start, seconds, lo=170, hi=5200):
    """A piece of the choir: start and seconds as they are in the recording."""
    y = clip("choir", 0, seconds, start)
    if semis:
        y = np.interp(np.arange(0, len(y) - 1, 2 ** (semis / 12)), np.arange(len(y)), y)
    return low(high(y, lo), hi)


def bend(y, a, b):
    """Slides from speed a to speed b."""
    at = np.cumsum(np.linspace(a, b, int(len(y) / ((a + b) / 2))))
    return np.interp(at[at < len(y) - 1], np.arange(len(y)), y)


def swell(y, a, b):
    k = np.linspace(0, 1, len(y))
    return y * np.minimum(1, k / a) * np.minimum(1, (1 - k) / b)


def song(r):
    """Four chords, round and round. A second row of singers is never quite with the first."""
    y = voices(-3, 5.72, 11.75)
    late = voices(-3.35, 5.72, 11.75)
    n = min(len(y), len(late))
    y = y[:n] + 0.55 * np.concatenate([late[n - ns(0.11):n], late[:n - ns(0.11)]])
    return g.loop(y, 0.6)


def breath(r):
    air = g.rush(r, 1.35, 320, g.curve(1.35, (0, 800), (1.2, 4200), (1.35, 1500), log=True), g.curve(1.35, (0, 0), (1.15, 1), (1.35, 0)))
    many = g.rush(r, 1.3, 700, g.curve(1.3, (0, 1500), (1.3, 6000), log=True), g.curve(1.3, (0, 0), (0.5, 0.5), (1.1, 1), (1.3, 0)))
    return stack(1.4, (air, 0, 0), (many, 0.05, -5), (swell(voices(-12, 3.3, 1.3, 90, 900), 0.7, 0.1), 0, -6))


def shriek(r):
    top = drive(voices(4, 17.3, 2.1, 700, 7000), 2.5)
    off = drive(voices(5.3, 18.0, 2.1, 700, 7000), 2.5)
    under = voices(-7, 17.2, 1.4, 90, 2200)
    k = lambda y: y * g.fall(len(y) / SR, 0.75, 0.015)[:len(y)]
    return stack(1.9, (k(top), 0, 0), (k(off), 0.01, -3), (k(under), 0, -3), (low(clip("bassdrum", -9, 0.5), 260), 0, -3))


def silence(r):
    cut = swell(bend(voices(-1, 6.2, 0.8, 250, 3600), 1.05, 0.45), 0.02, 0.6)
    pull = [(low(clip("rubber", 6 + 2 * i, 0.16), 4200), 0.05 + 0.10 * i, -7) for i in range(4)]
    return stack(1.3, (low(cut, 1500), 0, 0), *pull, (low(clip("knock", -6, 0.3), 700), 0.46, -4))


def snap(r):
    up = swell(bend(voices(-2, 14.3, 1.5, 200, 5000), 0.55, 1.0), 0.15, 0.35)
    tear = [(high(clip("crack", -3 + i, 0.12), 500), 0.07 * i, -3) for i in range(5)]
    return stack(2.0, *tear, (up, 0.25, 0))


def rise(r):
    y = swell(voices(-8, 8.8, 1.6, 90, 2200), 0.85, 0.12)
    earth = g.grains(r, 0.9, 45, g.tick(180, 1200, 0.02), g.curve(0.9, (0, 0), (0.6, 1), (0.9, 0)))
    return stack(2.2, (y, 0, 0), (earth, 1.0, -8), (low(clip("bassdrum", -10, 0.5), 240), 1.6, -4))


def hurt(r):
    y = swell(bend(voices(-1, 11.6 + r.uniform(0, 1.5), 0.6, 250, 4200), 1.1, 0.7), 0.03, 0.7)
    return stack(0.8, (y, 0, 0), (low(clip("rubber", -8, 0.25), 900), 0, -5))


def clap(r):
    """The hymn book claps shut on somebody."""
    return stack(0.7, (low(clip("knock", -5, 0.35), 2600), 0, 0), (low(clip("bassdrum", -5, 0.4), 500), 0, -2),
                 (g.rush(r, 0.4, 300, g.curve(0.4, (0, 3500), (0.4, 700), log=True), g.fall(0.4, 0.09, 0.003)), 0.01, -7))


def dies(r):
    y = bend(voices(-3, 14.2, 4.0, 100, 4200), 1.0, 0.28)
    y = y[:ns(5.2)] * np.linspace(1, 0, len(y[:ns(5.2)])) ** 0.7
    tear = [(high(clip("crack", -5 + i % 4, 0.12), 400), 0.15 + 0.23 * i, -9) for i in range(9)]
    return stack(5.4, (y, 0, 0), *tear, (low(clip("bassdrum", -12, 0.6), 220), 2.6, -2))


if __name__ == "__main__":
    g.save({"choir_breath": (breath, -15, "Many mouths draw one breath", 40), "choir_shriek": (shriek, -9, "The Choir shrieks", 40),
            "choir_silence": (silence, -14, "A mouth is sewn shut", 40), "choir_snap": (snap, -13, "Threads tear, a voice returns", 40),
            "choir_rise": (rise, -16, "Something is sung awake", 40), "choir_hurt": (hurt, -16, "The Choir falters", 0),
            "choir_clap": (clap, -15, "A hymn book claps shut", 0), "choir_dies": (dies, -11, "The Choir falls silent", 40),
            "choir_song": (song, -16, "The Choir sings", 40)})
    # the song goes round: written again without the fades at its ends
    y = song(rng("choir_song"))
    y = limit(y * db(-16 - loudness(y)), -1.5)
    g.write("choir_song", y)
    print("song %.2f s, seam %.4f" % (len(y) / SR, abs(y[0] - y[-1])))
