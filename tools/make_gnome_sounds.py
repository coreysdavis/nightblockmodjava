"""The Gnomlings' sounds, made from nothing on the bench of wonder_synth.py, two recordings aside. A small
high voice (a buzzy tone through the throat's shapes), a pop of smoke, a growl and a snarl; the giggles
and the scream in your face are recordings from Pixabay (tools/wonder_sources/sources.csv), kept out of git.

Run from the project folder:  python tools/make_gnome_sounds.py
"""
import make_gear_sounds as g
from wonder_synth import *  # noqa: F403

# the shapes of the throat for a few vowels: (Hz, width, dB)
EE = ((320, 6, 16), (2400, 8, 14), (3100, 9, 10))
AH = ((800, 5, 16), (1200, 6, 13), (2600, 8, 8))
OO = ((350, 5, 16), (800, 6, 10), (2300, 8, 4))


def voice(r, f0, vowel, buzz=10, rough=0.0):
    """A buzzy little voice: harmonics of f0 (a curve), shaped by the vowel's resonances."""
    n = len(f0)
    vib = 1 + 0.03 * np.sin(phase(np.full(n, 6.5)))
    y = np.zeros(n)
    for k in range(1, buzz + 1):
        y += np.sin(phase(f0 * vib * k, r.uniform(0, 6.28))) / k * (f0 * k < 14000)
    if rough:
        y *= 1 + rough * moving(noise(r, n / SR), 30, 90, 2)[:n] * 4
    for f, q, gain in vowel:
        y = resonance(y, f, q, gain)
    return band(y, 180, 9000)


def syllable(r, seconds, f_from, f_to, vowel, rough=0.0):
    f0 = curve(seconds, (0, f_from), (seconds, f_to), log=True)
    env = curve(seconds, (0, 0), (seconds * 0.15, 1), (seconds * 0.6, 0.8), (seconds, 0))
    return voice(r, f0, vowel, rough=rough) * env


def giggle(r):
    """Hee-hee-hee-hee: quick, high, tumbling down (whispered inside the growl)."""
    parts, at, f = [], 0.0, 1050
    for i in range(5 + r.integers(0, 2)):
        s = 0.075 + r.uniform(-0.01, 0.015)
        parts.append((syllable(r, s, f, f * 0.86, EE), at, -1 - i * 0.6))
        at += s + 0.035 + r.uniform(0, 0.02)
        f *= 0.95
    return stack(at + 0.1, *parts)


# the seven chuckles in gnome_chuckles: where each begins and ends (seconds), their quiet tails and all
CHUCKLES = ((0.53, 2.05), (2.74, 4.55), (5.28, 7.15), (7.44, 9.75), (10.6, 12.3), (12.72, 14.85), (15.38, 19.0))


def chuckles():
    """One file for each chuckle, all under the one name: the game picks one each time."""
    for i, (a, b) in enumerate(CHUCKLES, 1):
        y = clip("gnome_chuckles", seconds=b - a, start=a, fade=0.15)
        loud = np.nonzero(np.abs(y) > 0.004)[0][-1]                 # no dead air at the end
        y = finish(y[:min(len(y), loud + ns(0.05))], -20)
        g.write("gnome_giggle_%d" % i, y)
        print("gnome_giggle_%d  %.2f s  %6.1f dB  onset %3.0f ms" % (i, len(y) / SR, loudness(y), onset(y)))


def squeal(r):
    """Hit: a squeak that shoots up and wobbles."""
    s = 0.5
    f0 = curve(s, (0, 800), (0.12, 1700), (0.3, 1350), (s, 1000), log=True)
    env = curve(s, (0, 0), (0.03, 1), (0.35, 0.7), (s, 0))
    return voice(r, f0, AH, rough=0.3) * env


def poof(r):
    """A soft pop and a puff of smoke."""
    s = 0.5
    puff = g.rush(r, s, 200, curve(s, (0, 4200), (s, 500), log=True), fall(s, 0.11, 0.004))
    pop = np.sin(phase(curve(0.06, (0, 520), (0.06, 140), log=True))) * fall(0.06, 0.015, 0.001)
    sparkle = grains(r, 0.4, 40, tick(3000, 8000, 0.003), fall(0.4, 0.12))
    return stack(s, (puff, 0, 0), (pop, 0, -3), (sparkle, 0.02, -16))


def warn(r):
    """Its eyes go red: a low, wet growl that rises, with a whispered giggle inside it."""
    s = 1.8
    f0 = curve(s, (0, 70), (1.5, 120), (s, 150), log=True)
    growl = voice(r, f0, OO, buzz=24, rough=0.9) * curve(s, (0, 0), (0.25, 0.6), (1.6, 1), (s, 0.4))
    hiss = g.rush(r, s, 2500, curve(s, (0, 4000), (s, 8000)), curve(s, (0, 0), (1.4, 0.6), (s, 0)))
    gig = giggle(r)
    whisper = moving(noise(r, len(gig) / SR), 1800, 5000)[:len(gig)] * low(np.abs(gig), 40)
    return stack(s, (growl, 0, 0), (hiss, 0, -9), (whisper, 0.6, -13))


def leap(r):
    """The jump: a rush of air and a snarl."""
    s = 0.45
    air = g.rush(r, s, 300, curve(s, (0, 900), (0.3, 5000), (s, 2000), log=True), curve(s, (0, 0), (0.25, 1), (s, 0)))
    snarl = syllable(r, 0.3, 300, 520, AH, rough=0.8)
    return stack(s, (air, 0, 0), (snarl, 0.08, -2))


def shriek(r):
    """In your face: the user's own pick, a squeaky scream (gnome_scare in tools/wonder_sources), dying away with the smoke."""
    y = clip("gnome_scare", seconds=1.8)
    return y * curve(len(y) / SR, (0, 1), (1.3, 1), (len(y) / SR, 0))


if __name__ == "__main__":
    chuckles()
    g.save({"gnome_squeal": (squeal, -18, "Gnomling squeals", 0),
            "gnome_poof": (poof, -19, "Gnomling goes up in smoke", 0), "gnome_warn": (warn, -16, "Gnomling growls", 0),
            "gnome_leap": (leap, -15, "Gnomling leaps", 0), "gnome_shriek": (shriek, -10, "Gnomling shrieks in your face", 0)})
