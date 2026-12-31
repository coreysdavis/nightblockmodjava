"""The Gnomlings' sounds (0.185.0), made from nothing on the bench of wonder_synth.py: no recordings at all. A small
high voice (a buzzy tone through the throat's shapes), a pop of smoke, a growl and the shriek when one leaps at you.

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
    """Hee-hee-hee-hee: quick, high, tumbling down."""
    parts, at, f = [], 0.0, 1050
    for i in range(5 + r.integers(0, 2)):
        s = 0.075 + r.uniform(-0.01, 0.015)
        parts.append((syllable(r, s, f, f * 0.86, EE), at, -1 - i * 0.6))
        at += s + 0.035 + r.uniform(0, 0.02)
        f *= 0.95
    return stack(at + 0.1, *parts)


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
    """In your face: a thump, then a scream that climbs and shakes, through a throat too small for it."""
    s = 1.5
    voices = []
    for k, det in enumerate((1.0, 1.012, 0.985)):
        f0 = curve(s, (0, 600 * det), (0.12, 1250 * det), (0.9, 1450 * det), (s, 900 * det), log=True)
        f0 = f0 * (1 + 0.06 * np.sin(phase(np.full(len(f0), 11.0 + k))))
        voices.append(voice(r, f0, AH, buzz=14, rough=0.6))
    scream = drive(sum(voices), 3.0) * curve(s, (0, 0), (0.04, 1), (1.1, 0.9), (s, 0))
    thump = low(np.sin(phase(curve(0.3, (0, 120), (0.3, 40), log=True))) * fall(0.3, 0.08, 0.001), 400)
    grit = g.rush(r, s, 1500, 7000, curve(s, (0, 0), (0.05, 1), (1.2, 0.5), (s, 0)))
    return stack(s, (scream, 0.02, 0), (thump, 0, -2), (grit, 0.02, -10))


if __name__ == "__main__":
    g.save({"gnome_giggle": (giggle, -20, "Gnomling giggles", 0), "gnome_squeal": (squeal, -18, "Gnomling squeals", 0),
            "gnome_poof": (poof, -19, "Gnomling goes up in smoke", 0), "gnome_warn": (warn, -16, "Gnomling growls", 0),
            "gnome_leap": (leap, -15, "Gnomling leaps", 0), "gnome_shriek": (shriek, -10, "Gnomling shrieks in your face", 0)})
