"""
Nightblock's two pieces of music, written here note by note and played by a few small synthesised instruments.
Nothing is recorded, sampled or borrowed.

  music_day    "Lantern Waltz"   a slow music-box waltz in A minor for building by day     (3/4, 84 bpm, 32 bars)
  music_night  "They Are Coming" a driving piece in D minor for the fight at night        (4/4, 132 bpm, 32 bars)
  music_guardian_tollkeeper  "The Toll"  the Tollkeeper's fight on the Toll Bridge     (4/4, 100 bpm, 24 bars)
  music_guardian_sexton      "Grave Light"  the Sexton's fight in the Sunken Nave     (3/4, 96 bpm, 32 bars)
  music_guardian_gardener    "Root and Rot"  the Old Gardener's fight in the Root Hall (4/4, 88 bpm, 24 bars)
  music_guardian_furnace     "Hammer and Slag"  the Furnace Master's fight in the Crucible (4/4, 108 bpm, 24 bars)
  music_guardian_bellringer  "The Last Peal"  the Bellringer's fight in the Belfry       (3/4, 126 bpm, 32 bars)
  music_guardian_warden      "The Long Watch"  the Grave Warden's fight in the Grave Pit (4/4, 80 bpm, 24 bars)
  guardian_stinger           the hit when the mist is crossed: one great bell and a low blow (3.5 s, not a loop)

Both loop without a seam: every note that rings past the end comes back in at the start.
Writes  src/main/resources/assets/nightblock/sounds/music_*.ogg ; run tools/make_sounds.py afterwards for sounds.json.

    python tools/make_music.py              all of them
    python tools/make_music.py guardians    only the guardian pieces (0.140.0)
"""
import os
import random

import numpy as np
import soundfile as sf

SR = 44100
OUT = os.path.join("src", "main", "resources", "assets", "nightblock", "sounds")
rng = np.random.default_rng(1031)


def hz(n):
    return 440.0 * 2 ** ((n - 69) / 12.0)


def tt(seconds):
    return np.arange(int(SR * seconds)) / SR


def env(x, a, r):
    """Fade in over a seconds, out over the last r."""
    return np.clip(x / a, 0, 1) * np.clip((x[-1] - x) / r, 0, 1)


def half(x, h):
    return np.exp(-np.log(2) * x / h)


def spectrum_filter(y, shape):
    """Filter by shaping the spectrum directly (so it wraps round cleanly). shape(f) gives the gain at each frequency."""
    s = np.fft.rfft(y)
    f = np.fft.rfftfreq(len(y), 1 / SR)
    return np.fft.irfft(s * shape(f), len(y))


class Song:
    def __init__(self, bpm, beats):
        self.beat = 60.0 / bpm
        self.n = int(round(beats * self.beat * SR))
        self.dry = np.zeros((2, self.n))
        self.wet = np.zeros((2, self.n))

    def add(self, at, snd, gain=1.0, pan=0.0, send=0.25):
        """Mix a sound in at a beat; whatever runs past the end wraps round to the start."""
        i = int(round(at * self.beat * SR)) % self.n
        l, r = np.cos((pan + 1) * np.pi / 4), np.sin((pan + 1) * np.pi / 4)
        pos = 0
        while pos < len(snd):
            n = min(len(snd) - pos, self.n - i)
            part = snd[pos:pos + n] * gain
            self.dry[0, i:i + n] += part * l
            self.dry[1, i:i + n] += part * r
            self.wet[0, i:i + n] += part * l * send
            self.wet[1, i:i + n] += part * r * send
            pos += n
            i = 0

    def render(self, room=1.6, peak=0.7):
        """Add the room (a wash of fading noise, wrapped round the loop) and bring it to level."""
        ir_t = tt(room * 2.5)
        out = np.zeros_like(self.dry)
        for c in range(2):
            ir = rng.normal(0, 1, len(ir_t)) * half(ir_t, room / 5) * np.clip(ir_t / 0.01, 0, 1)
            ir = np.concatenate([ir, np.zeros(self.n - len(ir))]) if len(ir) < self.n else ir[:self.n]
            ir /= np.sqrt(np.sum(ir ** 2))
            wet = np.fft.irfft(np.fft.rfft(self.wet[c]) * np.fft.rfft(ir), self.n)
            wet = spectrum_filter(wet, lambda f: 1 / (1 + (f / 5000.0) ** 2) * (f > 120))
            out[c] = self.dry[c] + wet
        out = np.tanh(out / np.max(np.abs(out)) * 1.4)
        return (out / np.max(np.abs(out)) * peak).T


# ---------------------------------------------------------------- instruments

def music_box(n, length=1.6):
    x = tt(length)
    f = hz(n)
    y = (np.sin(2 * np.pi * f * x) + 0.35 * np.sin(2 * np.pi * 2 * f * x) * half(x, 0.12)
         + 0.2 * np.sin(2 * np.pi * 3.01 * f * x) * half(x, 0.07) + 0.08 * np.sin(2 * np.pi * 5.4 * f * x) * half(x, 0.03))
    return y * half(x, 0.33) * np.clip(x / 0.002, 0, 1) * np.clip((x[-1] - x) / 0.05, 0, 1)


def pad(notes, length, bright=5, wobble=0.0):
    """A soft held chord: a few slightly out-of-tune voices per note."""
    x = tt(length)
    y = np.zeros_like(x)
    for n in notes:
        for cents in (-6, 0, 7):
            f = hz(n) * 2 ** (cents / 1200.0)
            ph = rng.uniform(0, 2 * np.pi)
            vib = 1 + wobble * np.sin(2 * np.pi * 0.31 * x + ph)
            for k in range(1, bright + 1):
                y += np.sin(2 * np.pi * f * k * x * vib + ph * k) / (k ** 1.7)
    return y * env(x, min(0.9, length / 3), min(1.2, length / 3)) / (3 * len(notes))


def voice(n, length, vib=5.2, depth=0.006):
    """A thin wavering voice, like a far-off singer or a saw being bowed."""
    x = tt(length)
    f = hz(n) * (1 + depth * np.sin(2 * np.pi * vib * x) * np.clip(x / 0.5, 0, 1))
    ph = 2 * np.pi * np.cumsum(f) / SR
    return (np.sin(ph) + 0.25 * np.sin(2 * ph) + 0.08 * np.sin(3 * ph)) * env(x, 0.25, 0.4)


def soft_bass(n, length):
    x = tt(length)
    f = hz(n)
    return (np.sin(2 * np.pi * f * x) + 0.3 * np.sin(2 * np.pi * 2 * f * x) * half(x, 0.2)) * half(x, 0.6) * env(x, 0.01, 0.08)


def saw(n, length, harmonics=14, roll=1.0):
    x = tt(length)
    f = hz(n)
    y = np.zeros_like(x)
    for k in range(1, harmonics + 1):
        if f * k > 9000:
            break
        y += np.sin(2 * np.pi * f * k * x) / (k ** roll)
    return y


def drive_bass(n, length):
    x = tt(length)
    return (saw(n, length, 8, 1.3) + 1.2 * np.sin(2 * np.pi * hz(n) * x)) * half(x, 0.16) * env(x, 0.004, 0.02)


def stab(notes, length=0.22):
    x = tt(length)
    y = sum(saw(n, length, 12, 1.15) for n in notes) / len(notes)
    return y * half(x, 0.07) * env(x, 0.003, 0.03)


def lead(n, length):
    x = tt(length)
    f = hz(n) * (1 + 0.007 * np.sin(2 * np.pi * 5.6 * x) * np.clip((x - 0.12) / 0.2, 0, 1))
    ph = 2 * np.pi * np.cumsum(f) / SR
    y = sum(np.sin(ph * k) / k for k in (1, 3, 5, 7, 9)) + 0.3 * np.sin(2 * ph)
    return y * env(x, 0.012, 0.06) * (0.75 + 0.25 * half(x, 0.25))


def kick():
    x = tt(0.3)
    f = 46 + 110 * half(x, 0.035)
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * half(x, 0.07) + 0.25 * rng.uniform(-1, 1, len(x)) * half(x, 0.004)


def snare():
    x = tt(0.24)
    nz = spectrum_filter(rng.uniform(-1, 1, len(x)), lambda f: (f > 900) * 1.0 / (1 + (f / 7000.0) ** 2))
    return nz * half(x, 0.045) + 0.5 * np.sin(2 * np.pi * 185 * x) * half(x, 0.03)


def hat(length=0.05, h=0.012):
    x = tt(length)
    return spectrum_filter(rng.uniform(-1, 1, len(x)), lambda f: (f > 6500) * 1.0) * half(x, h)


def tom(n):
    x = tt(0.3)
    f = hz(n) * (1 + 0.5 * half(x, 0.03))
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * half(x, 0.08)


def toll(n, length=4.0):
    """A far-off bell."""
    x = tt(length)
    f = hz(n)
    y = np.zeros_like(x)
    for mult, amp, h in ((0.5, 0.5, 1.6), (1.0, 1.0, 1.2), (1.19, 0.6, 0.9), (1.5, 0.35, 0.7), (2.0, 0.5, 0.6), (2.51, 0.25, 0.4), (3.0, 0.15, 0.3)):
        y += amp * np.sin(2 * np.pi * f * mult * x) * half(x, h * 0.5)
    return y * np.clip(x / 0.004, 0, 1) * np.clip((x[-1] - x) / 0.3, 0, 1)


# ---------------------------------------------------------------- the day

A2, C3, D3, E3, F3, G3 = 45, 48, 50, 52, 53, 55
CH = {  # bass note, then the notes of the chord
    "Am": (45, (57, 60, 64)), "Dm": (50, (57, 62, 65)), "E": (40, (56, 59, 64)), "F": (41, (57, 60, 65)),
    "C": (48, (55, 60, 64)), "E7": (40, (56, 59, 62)),
}
DAY_CHORDS = ["Am", "Am", "Dm", "Dm", "Am", "Am", "E", "E",
              "Am", "Am", "Dm", "Dm", "F", "E", "Am", "Am",
              "F", "F", "C", "C", "Dm", "Dm", "E", "E7",
              "Am", "Am", "Dm", "Dm", "F", "E", "Am", "Am"]
# The tune: for each bar, (beat, note, how long it is left to ring in beats).
E5, F5, G5, Gs5, A5, B5, C6, D6, Ds6, E6, F6 = 76, 77, 79, 80, 81, 83, 84, 86, 87, 88, 89
A4, C5, D5 = 69, 72, 74
DAY_TUNE = [
    [(0, E5, 1), (1, A5, 1), (2, C6, 1)], [(0, B5, 2), (2, A5, 1)], [(0, A5, 1), (1, F5, 1), (2, D5, 1)], [(0, F5, 3)],
    [(0, E5, 1), (1, A5, 1), (2, C6, 1)], [(0, E6, 2), (2, C6, 1)], [(0, B5, 1), (1, Gs5, 1), (2, E5, 1)], [(0, Gs5, 3)],
    [(0, E5, 1), (1, A5, 1), (2, C6, 1)], [(0, B5, 2), (2, A5, 1)], [(0, A5, 1), (1, F5, 1), (2, D5, 1)], [(0, D6, 2), (2, A5, 1)],
    [(0, C6, 1), (1, A5, 1), (2, F5, 1)], [(0, B5, 1), (1, Gs5, 1), (2, E5, 1)], [(0, A5, 3)], [(1, A4, 2)],
    [(0, A5, 1), (1, C6, 1), (2, F6, 1)], [(0, E6, 2), (2, C6, 1)], [(0, G5, 1), (1, C6, 1), (2, E6, 1)], [(0, D6, 2), (2, C6, 1)],
    [(0, D6, 1), (1, A5, 1), (2, F5, 1)], [(0, A5, 2), (2, D5, 1)], [(0, E5, 1), (1, Gs5, 1), (2, B5, 1)], [(0, Ds6, 0.5), (0.5, E6, 2.5)],
    [(0, E5, 1), (2, C6, 1)], [(0, B5, 2)], [(0, A5, 1), (2, D5, 1)], [(0, F5, 3)],
    [(0, C5, 1), (1, F5, 1), (2, A5, 1)], [(0, Gs5, 2), (2, B5, 1)], [(0, A5, 3)], [(1, E5, 1), (2, A4, 1)],
]


def day():
    s = Song(84, 32 * 3)
    for bar, name in enumerate(DAY_CHORDS):
        b = bar * 3
        root, chord = CH[name]
        s.add(b, soft_bass(root, 1.4), 0.55, 0.0, 0.1)
        for k, beat in enumerate((1, 2)):
            for j, n in enumerate(chord):
                s.add(b + beat + j * 0.012, music_box(n, 0.9), 0.11, -0.3 + 0.3 * j, 0.3)
        # One held chord under every two bars, so it breathes rather than pumps.
        if bar % 2 == 0:
            nxt = CH[DAY_CHORDS[bar + 1]][1]
            notes = chord if nxt == chord else tuple(sorted(set(chord) & set(nxt))) or chord
            s.add(b - 0.5, pad(notes, 6.6 * s.beat, 4, 0.002), 0.5, 0.0, 0.5)
    for bar, notes in enumerate(DAY_TUNE):
        for beat, n, ring in notes:
            s.add(bar * 3 + beat, music_box(n, 0.5 + ring * 0.6), 0.42, 0.15, 0.45)
            if bar >= 16 and bar < 24:  # the middle eight an octave down as well, fuller
                s.add(bar * 3 + beat, music_box(n - 12, 0.5 + ring * 0.6), 0.16, -0.2, 0.4)
    # Something a little wrong about it: a thin voice drifting over the turnarounds, a bell far away.
    for bar, n, bars in ((6, 76, 2), (14, 81, 2), (22, 83, 1.5), (23.5, 80, 0.5), (29, 77, 1), (30, 76, 2)):
        s.add(bar * 3, voice(n, bars * 3 * s.beat + 0.5), 0.085, -0.5, 0.8)
    for bar in (0, 16):
        s.add(bar * 3, toll(45, 5.0), 0.2, 0.4, 0.9)
    return s.render(room=2.2, peak=0.62)


# ---------------------------------------------------------------- the night

NC = {"Dm": (38, (62, 65, 69)), "Bb": (34, (62, 65, 70)), "Gm": (31, (62, 67, 70)), "A": (33, (61, 64, 69))}
NIGHT_CHORDS = ["Dm", "Dm", "Bb", "Bb", "Gm", "Gm", "A", "A"]
A4n, Bb4, Cs5, D5n, E5n, F5n, G5n, A5n, Bb5 = 69, 70, 73, 74, 76, 77, 79, 81, 82
NIGHT_TUNE = [
    [(0, A4n, 1), (1, D5n, 1), (2, F5n, 1.5), (3.5, E5n, 0.5)], [(0, D5n, 3), (3, E5n, 1)],
    [(0, F5n, 1), (1, D5n, 1), (2, Bb4, 1.5), (3.5, D5n, 0.5)], [(0, F5n, 2), (2, G5n, 1), (3, F5n, 1)],
    [(0, G5n, 1), (1, Bb5, 1), (2, A5n, 1.5), (3.5, G5n, 0.5)], [(0, D5n, 3), (3, G5n, 1)],
    [(0, A5n, 1), (1, G5n, 1), (2, E5n, 1), (3, Cs5, 1)], [(0, E5n, 2), (2, Cs5, 1), (3, A4n, 1)],
]


def night():
    s = Song(132, 32 * 4)
    k, sn = kick(), snare()
    for bar in range(32):
        b = bar * 4
        sec = bar // 8           # 0 the approach, 1 the drums, 2 the tune, 3 everything
        root, chord = NC[NIGHT_CHORDS[bar % 8]]
        last = bar % 8 == 7
        # Bass: eight to the bar, leaning on the octave and the fifth.
        for i, step in enumerate((0, 0, 12, 0, 0, 12, 0, 7)):
            s.add(b + i * 0.5, drive_bass(root + step, 0.3), 0.5 if i % 2 == 0 else 0.4, 0.0, 0.05)
        # Drums.
        for i in range(8):
            open_hat = sec == 3 and i % 2 == 1
            s.add(b + i * 0.5, hat(0.12, 0.035) if open_hat else hat(), 0.11 if i % 2 else 0.07, 0.35, 0.1)
        if sec == 0:
            for beat in (0, 2.5):
                s.add(b + beat, k, 0.75, 0.0, 0.03)
        else:
            for beat in (0, 1, 2, 3):
                s.add(b + beat, k, 0.8, 0.0, 0.03)
            for beat in (1, 3):
                s.add(b + beat, sn, 0.42, 0.1, 0.25)
            if sec >= 2:
                s.add(b + 3.75, sn, 0.2, 0.1, 0.25)
        if last:  # a run round the toms into the next eight bars
            for i, n in enumerate((50, 50, 47, 47, 43, 43, 40, 40)):
                s.add(b + 2 + i * 0.25, tom(n), 0.5, -0.5 + i * 0.14, 0.2)
        # Stabs: the chord, pushed off the beat.
        if sec >= 1:
            for beat in (0, 1.5, 3) if sec < 3 else (0, 0.75, 1.5, 3, 3.5):
                s.add(b + beat, stab(chord), 0.3, -0.25, 0.3)
        # A low growl under the turn of each phrase, a semitone out.
        if bar % 8 == 6:
            s.add(b, pad((45, 46), 8 * s.beat, 6, 0.004), 0.5, 0.2, 0.5)
        if sec >= 2:
            for beat, n, ln in NIGHT_TUNE[bar % 8]:
                s.add(b + beat, lead(n, ln * s.beat * 0.92), 0.2, 0.2, 0.35)
                if sec == 3:
                    s.add(b + beat, lead(n + 12, ln * s.beat * 0.92), 0.07, -0.3, 0.4)
        if sec == 3:  # sixteenths running up and down the chord over the top
            arp = (chord[0], chord[1], chord[2], chord[1] + 12, chord[2], chord[1], chord[0], chord[1])
            for i in range(16):
                s.add(b + i * 0.25, music_box(arp[i % 8] + 12, 0.25), 0.1, 0.5 - (i % 4) * 0.3, 0.3)
    for bar in (0, 8, 16, 24):
        s.add(bar * 4, toll(38, 4.0), 0.3, -0.3, 0.8)
    return s.render(room=1.1, peak=0.7)


# ---------------------------------------------------------------- the guardians (0.140.0)

TC = {"Cm": (36, (60, 63, 67)), "Ab": (32, (60, 63, 68)), "Fm": (29, (60, 65, 68)), "G": (31, (59, 62, 67))}
TOLL_CHORDS = ["Cm", "Cm", "Ab", "Ab", "Fm", "Fm", "G", "G"]
G4, Ab4, B4, C5t, D5t, Eb5, F5t, G5t, Ab5 = 67, 68, 71, 72, 74, 75, 77, 79, 80
# A toll in the tune: the same note struck again and again, as if counting coins.
TOLL_TUNE = [
    [(0, G4, 1), (1, C5t, 1), (2, Eb5, 1.5), (3.5, D5t, 0.5)], [(0, C5t, 1), (1, C5t, 0.5), (1.5, C5t, 0.5), (2, C5t, 2)],
    [(0, Eb5, 1), (1, C5t, 1), (2, Ab4, 1.5), (3.5, C5t, 0.5)], [(0, Eb5, 1), (1, Eb5, 0.5), (1.5, Eb5, 0.5), (2, F5t, 2)],
    [(0, F5t, 1), (1, Ab5, 1), (2, G5t, 1.5), (3.5, F5t, 0.5)], [(0, C5t, 1), (1, C5t, 0.5), (1.5, C5t, 0.5), (2, F5t, 2)],
    [(0, G5t, 1), (1, F5t, 1), (2, D5t, 1), (3, B4, 1)], [(0, D5t, 1), (1, D5t, 0.5), (1.5, D5t, 0.5), (2, B4, 1), (3, G4, 1)],
]


def chain_rattle(length=0.35):
    """A shake of a heavy chain: clinks of metal in a burst of noise."""
    x = tt(length)
    y = spectrum_filter(rng.uniform(-1, 1, len(x)), lambda f: ((f > 1800) & (f < 9000)) * 1.0) * half(x, 0.06) * 0.5
    for _ in range(6):
        at = int(rng.uniform(0, length * 0.7) * SR)
        f = rng.uniform(2400, 4200)
        k = tt(0.08)
        y[at:at + len(k)] += (np.sin(2 * np.pi * f * k) + 0.5 * np.sin(2 * np.pi * f * 2.76 * k))[:len(y) - at] * half(k, 0.015)[:len(y) - at]
    return y


def tollkeeper():
    """Heavy and slow, a bell counting through it: C minor, half-time drums, the chain shaken on the off-beats."""
    s = Song(100, 24 * 4)
    k, sn = kick(), snare()
    for bar in range(24):
        b = bar * 4
        sec = bar // 8           # 0 the bell and the bass, 1 the drums and the tune, 2 everything, higher
        root, chord = TC[TOLL_CHORDS[bar % 8]]
        last = bar % 8 == 7
        for i, step in enumerate((0, 0, 0, 12, 0, 0, 7, 0)):
            s.add(b + i * 0.5, drive_bass(root + step, 0.32), 0.55 if i % 2 == 0 else 0.42, 0.0, 0.05)
        # Half-time: the kick on one and the and of two, the snare on three. It sounds like walking in armour.
        for beat in ((0, 1.5) if sec == 0 else (0, 1.5, 2.75)):
            s.add(b + beat, k, 0.85, 0.0, 0.03)
        if sec >= 1:
            s.add(b + 2, sn, 0.5, 0.1, 0.35)
            for i in range(8):
                s.add(b + i * 0.5, hat(), 0.08 if i % 2 else 0.05, 0.35, 0.1)
        for beat in (1, 3):
            s.add(b + beat, chain_rattle(), 0.16 if sec else 0.1, -0.45 if beat == 1 else 0.45, 0.3)
        if last:
            for i, n in enumerate((48, 48, 46, 46, 43, 43, 41, 41)):
                s.add(b + 2 + i * 0.25, tom(n), 0.55, -0.5 + i * 0.14, 0.2)
        if sec >= 1:
            for beat in ((0, 2.5) if sec == 1 else (0, 1.5, 2.5, 3.5)):
                s.add(b + beat, stab(chord), 0.28, -0.25, 0.3)
        if bar % 2 == 0:
            s.add(b, pad(chord, 8 * s.beat, 4, 0.003), 0.32, 0.15, 0.6)
        # The choir: two low voices a fifth apart over the start of each phrase.
        if bar % 8 in (0, 4):
            for j, n in enumerate((root + 24, root + 31)):
                s.add(b, voice(n, 4 * 4 * s.beat, 4.6, 0.004), 0.09, -0.4 + 0.8 * j, 0.8)
        if sec >= 1:
            up = 12 if sec == 2 else 0
            for beat, n, ln in TOLL_TUNE[bar % 8]:
                s.add(b + beat, lead(n + up - 12 if sec == 1 else n, ln * s.beat * 0.9), 0.2, 0.2, 0.35)
                if sec == 2:
                    s.add(b + beat, lead(n - 12, ln * s.beat * 0.9), 0.1, -0.3, 0.4)
    # The toll itself: once every two bars at first, then every bar.
    for bar in range(24):
        if bar < 8 and bar % 2:
            continue
        s.add(bar * 4, toll(36, 4.5), 0.34 if bar % 8 == 0 else 0.22, -0.3, 0.85)
    return s.render(room=2.0, peak=0.7)


SC = {"Dm": (38, (62, 65, 69)), "Bb": (34, (62, 65, 70)), "Gm": (31, (62, 67, 70)), "A": (33, (61, 64, 69))}
SEXTON_CHORDS = ["Dm", "Dm", "Bb", "Bb", "Gm", "Gm", "A", "A"]
# A slow waltz for the dead, in threes: it climbs and sinks back, and the leading note pulls it round again.
SEXTON_TUNE = [
    [(0, 74, 1), (1, 77, 1), (2, 81, 1)], [(0, 79, 2), (2, 77, 1)],
    [(0, 74, 1), (1, 77, 1), (2, 82, 1)], [(0, 81, 3)],
    [(0, 79, 1), (1, 77, 1), (2, 74, 1)], [(0, 70, 1.5), (1.5, 74, 1.5)],
    [(0, 73, 1), (1, 76, 1), (2, 79, 1)], [(0, 76, 2), (2, 73, 1)],
]


def sexton():
    """A funeral waltz in D minor: an organ, a music box, a choir, and the great bell on the first of every four bars."""
    s = Song(96, 32 * 3)
    k = kick()
    for bar in range(32):
        b = bar * 3
        sec = bar // 8           # 0 organ and music box, 1 the choir and drums, 2 everything and higher, 3 thinning out again
        root, chord = SC[SEXTON_CHORDS[bar % 8]]
        # The organ: the chord held for two bars, with the bass under it on each first beat.
        if bar % 2 == 0:
            s.add(b, pad(chord, 6 * s.beat, 7, 0.002), 0.34, -0.1, 0.65)
            s.add(b, pad((root + 12,), 6 * s.beat, 3, 0.0), 0.3, 0.0, 0.5)
        s.add(b, drive_bass(root, 0.8), 0.5, 0.0, 0.1)
        if sec in (1, 2):
            s.add(b + 2, drive_bass(root + 7, 0.4), 0.3, 0.0, 0.1)
        # The beat: a heavy kick on one, toms answering on three, like a slow procession.
        if sec >= 1:
            s.add(b, k, 0.8 if sec == 2 else 0.6, 0.0, 0.05)
            s.add(b + 2, tom(41 if bar % 2 else 43), 0.4, 0.3, 0.2)
            if sec == 2:
                s.add(b + 1, tom(48), 0.22, -0.3, 0.2)
                for beat in (1, 2):
                    s.add(b + beat, stab(chord, 0.3), 0.18, 0.2, 0.35)
        # The choir: low voices over the start of each phrase, in the middle sections.
        if sec in (1, 2, 3) and bar % 4 == 0:
            for j, n in enumerate((root + 24, root + 31, root + 36)):
                s.add(b, voice(n, 4 * 3 * s.beat, 4.4, 0.004), 0.07, -0.5 + 0.5 * j, 0.85)
        # The tune: a music box at first, then a lead over it; an octave up in the third section.
        for beat, n, ln in SEXTON_TUNE[bar % 8]:
            if sec in (0, 3):
                s.add(b + beat, music_box(n, 1.8), 0.22 if sec == 0 else 0.16, 0.25, 0.5)
            else:
                up = 12 if sec == 2 else 0
                s.add(b + beat, lead(n - 12 + up, ln * s.beat * 0.92), 0.17, 0.15, 0.4)
                s.add(b + beat, music_box(n + up, 1.4), 0.1, -0.3, 0.5)
        if bar % 8 == 7:
            for i, n in enumerate((50, 48, 46, 45)):
                s.add(b + 1.5 + i * 0.375, tom(n), 0.35 + 0.08 * sec, -0.4 + i * 0.25, 0.2)
    # The great bell, deep, on the first of every four bars; and a smaller one on the third bar of each eight.
    for bar in range(0, 32, 4):
        s.add(bar * 3, toll(26, 5.5), 0.4, -0.25, 0.9)
    for bar in range(2, 32, 8):
        s.add(bar * 3 + 1, toll(50, 3.0), 0.12, 0.4, 0.8)
    # Sparse, so softly limited to sit as loud as the other guardian's theme.
    y = s.render(room=2.6, peak=0.7)
    return np.tanh(y * 2.4) / np.tanh(0.7 * 2.4) * 0.7


GC = {"Em": (40, (64, 67, 71)), "F": (41, (65, 69, 72)), "Dm": (38, (62, 65, 69)), "C": (36, (64, 67, 72))}
GARDENER_CHORDS = ["Em", "F", "Em", "Dm", "Em", "F", "C", "F"]
# A slow, crooked tune for a flute in the dark: phrygian, so the F leans on the E like a branch on a wall.
GARDENER_TUNE = [
    [(0, 76, 2), (2, 79, 1), (3, 77, 1)], [(0, 76, 3), (3, 72, 1)],
    [(0, 71, 1.5), (1.5, 72, 0.5), (2, 74, 2)], [(0, 72, 4)],
    [(0, 76, 2), (2, 79, 1), (3, 81, 1)], [(0, 77, 3), (3, 76, 1)],
    [(0, 72, 1), (1, 71, 1), (2, 69, 2)], [(0, 77, 2), (2, 76, 2)],
]


def marimba(n, length=0.9):
    """A hollow wooden bar, struck: a few inharmonic partials that die away fast."""
    x = tt(length)
    f = hz(n)
    y = (np.sin(2 * np.pi * f * x) * half(x, 0.22) + 0.35 * np.sin(2 * np.pi * 3.93 * f * x) * half(x, 0.05)
         + 0.12 * np.sin(2 * np.pi * 9.2 * f * x) * half(x, 0.015))
    return y * np.clip(x / 0.002, 0, 1)


def flute(n, length):
    """A breathy wooden flute: a wavering tone with air in it."""
    x = tt(length)
    f = hz(n) * (1 + 0.005 * np.sin(2 * np.pi * 4.8 * x) * np.clip((x - 0.2) / 0.3, 0, 1))
    ph = 2 * np.pi * np.cumsum(f) / SR
    air = spectrum_filter(rng.uniform(-1, 1, len(x)), lambda q: np.exp(-((q - hz(n) * 2) / 900.0) ** 2))
    return (np.sin(ph) + 0.18 * np.sin(2 * ph) + 0.05 * np.sin(3 * ph) + 0.25 * air) * env(x, 0.09, 0.15)


def creak(length=0.6):
    """Old wood bending: a slow, uneven train of clicks through a resonance."""
    x = tt(length)
    y = np.zeros_like(x)
    t, rate = 0.0, 38.0
    while t < length:
        i = int(t * SR)
        y[i:i + 40] += np.hanning(40) * rng.uniform(0.6, 1.0)
        rate *= rng.uniform(0.9, 1.12)
        t += 1.0 / max(12, min(90, rate))
    y = spectrum_filter(y, lambda q: np.exp(-((q - 520) / 260.0) ** 2) + 0.4 * np.exp(-((q - 1300) / 400.0) ** 2))
    return y * env(x, 0.05, 0.15)


def drip(n):
    """A drop falling into still water."""
    x = tt(0.35)
    f = hz(n) * (1 + 0.6 * half(x, 0.02))
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * half(x, 0.05)


def gardener():
    """In the Root Hall: a woody, swaying piece in E phrygian. Marimba, a breathy flute, log drums, creaking wood, drips."""
    s = Song(88, 24 * 4)
    k = kick()
    drops = random.Random(7)
    for bar in range(24):
        b = bar * 4
        sec = bar // 8           # 0 the drone, marimba and creaks; 1 drums and the flute; 2 all of it, a fifth up for the tune
        root, chord = GC[GARDENER_CHORDS[bar % 8]]
        # A low drone on the root for two bars at a time, and a hollow chord over it.
        if bar % 2 == 0:
            s.add(b, pad((root, root + 7), 8 * s.beat, 3, 0.003), 0.32, 0.0, 0.6)
            s.add(b, pad(chord, 8 * s.beat, 4, 0.004), 0.16 + 0.06 * sec, 0.2, 0.7)
        # The marimba: an uneven figure of eighths, like something picking through the roots.
        figure = [chord[0], chord[2], chord[1] + 12, chord[2], chord[0] + 12, chord[2], chord[1] + 12, chord[1]]
        for i, n in enumerate(figure):
            if sec == 0 and i in (3, 7):
                continue
            s.add(b + i * 0.5, marimba(n - 12, 0.8), 0.22 if i % 2 == 0 else 0.14, -0.35 + 0.1 * (i % 4), 0.35)
        s.add(b, soft_bass(root, 1.6), 0.45, 0.0, 0.1)
        # Log drums: a heavy one and an answer, like a slow heart.
        if sec >= 1:
            s.add(b, k, 0.55 if sec == 1 else 0.7, 0.0, 0.05)
            s.add(b + 1.5, tom(40), 0.4, -0.3, 0.2)
            s.add(b + 2.5, tom(43), 0.32, 0.3, 0.2)
            if sec == 2:
                s.add(b + 3, k, 0.45, 0.0, 0.05)
                s.add(b + 3.5, tom(47), 0.25, 0.4, 0.2)
        # The flute's tune over the middle and the end, a fifth higher at the last.
        if sec >= 1:
            up = 7 if sec == 2 else 0
            for beat, n, ln in GARDENER_TUNE[bar % 8]:
                s.add(b + beat, flute(n + up - 12, ln * s.beat * 0.95), 0.2, 0.15, 0.55)
            if sec == 2 and bar % 2 == 0:
                for j, n in enumerate((root + 24, root + 31)):
                    s.add(b, voice(n, 8 * s.beat, 4.0, 0.004), 0.06, -0.4 + 0.8 * j, 0.85)
        # Old wood creaking now and then, and drops of water falling into the pool.
        if bar % 4 == 1:
            s.add(b + 2.25, creak(drops.uniform(0.5, 0.9)), 0.22, drops.uniform(-0.7, 0.7), 0.7)
        for _ in range(2):
            s.add(b + drops.choice((0.75, 1.25, 2.75, 3.25)), drip(drops.choice((84, 86, 88, 91))), 0.08, drops.uniform(-0.8, 0.8), 0.9)
        if bar % 8 == 7:
            for i, n in enumerate((52, 50, 47, 45)):
                s.add(b + 2 + i * 0.5, marimba(n, 0.6), 0.25, -0.3 + i * 0.2, 0.3)
    y = s.render(room=3.0, peak=0.7)
    return np.tanh(y * 2.4) / np.tanh(0.7 * 2.4) * 0.65   # as loud as the other guardians' themes


FC = {"A": (33, (61, 64, 69)), "Bb": (34, (62, 65, 70)), "Gm": (31, (62, 67, 70)), "Dm": (38, (62, 65, 69)), "E": (40, (64, 68, 71))}
FURNACE_CHORDS = ["A", "Bb", "A", "Gm", "A", "Bb", "Dm", "E"]
# A hot, foreign-sounding tune: A phrygian dominant (the B flat and the C sharp side by side), climbing and falling back.
FURNACE_TUNE = [
    [(0, 76, 1.5), (1.5, 77, 0.5), (2, 76, 1), (3, 73, 1)], [(0, 74, 2), (2, 73, 1), (3, 70, 1)],
    [(0, 69, 1), (1, 73, 1), (2, 76, 1), (3, 81, 1)], [(0, 79, 2), (2, 77, 1), (3, 74, 1)],
    [(0, 76, 1.5), (1.5, 77, 0.5), (2, 79, 1), (3, 77, 1)], [(0, 76, 2), (2, 74, 1), (3, 73, 1)],
    [(0, 74, 1), (1, 77, 1), (2, 81, 1), (3, 77, 1)], [(0, 76, 3), (3, 73, 1)],
]


def anvil(n, length=0.9, hard=1.0):
    """A hammer on an anvil: a bright clang of out-of-tune partials over a dull thud."""
    x = tt(length)
    f = hz(n)
    y = np.zeros_like(x)
    for mult, amp, h in ((1.0, 1.0, 0.25), (2.76, 0.6, 0.16), (5.40, 0.35, 0.1), (8.93, 0.2, 0.06), (13.3, 0.1, 0.04)):
        y += amp * np.sin(2 * np.pi * f * mult * x + rng.uniform(0, 6.28)) * half(x, h)
    thud = np.sin(2 * np.pi * np.cumsum(70 + 90 * half(x, 0.02)) / SR) * half(x, 0.05)
    click = rng.uniform(-1, 1, len(x)) * half(x, 0.003)
    return (y * 0.5 * hard + thud * 0.6 + click * 0.4 * hard) * np.clip((x[-1] - x) / 0.05, 0, 1)


def bellows(length=1.6):
    """The great bellows breathing: a swell of low, rushing air and a sigh out."""
    x = tt(length)
    nz = spectrum_filter(rng.uniform(-1, 1, len(x)), lambda f: (f > 60) * 1.0 / (1 + (f / 500.0) ** 2))
    shape = np.sin(np.pi * np.clip(x / length, 0, 1)) ** 2
    return nz * shape


def hiss(length=0.8):
    """Hot iron dropped in water."""
    x = tt(length)
    return spectrum_filter(rng.uniform(-1, 1, len(x)), lambda f: (f > 3000) * 1.0 / (1 + (f / 9000.0) ** 2)) * half(x, 0.25) * np.clip(x / 0.02, 0, 1)


def brass(n, length):
    """A low, rough horn: a saw softened, swelling in."""
    x = tt(length)
    ph = 2 * np.pi * np.cumsum(hz(n) * (1 + 0.004 * np.sin(2 * np.pi * 4.8 * x))) / SR
    y = sum(np.sin(ph * k) / k ** 1.3 for k in range(1, 10))
    return y * env(x, 0.12, 0.25)


def furnace():
    """In the Crucible: a smith's anvil keeping time, bellows breathing, low brass and a choir, A phrygian dominant."""
    s = Song(108, 24 * 4)
    k = kick()
    steam = random.Random(11)
    for bar in range(24):
        b = bar * 4
        sec = bar // 8           # 0 anvil, bellows and the bass; 1 drums and the brass tune; 2 everything, the tune an octave up
        root, chord = FC[FURNACE_CHORDS[bar % 8]]
        # The anvil: strike, strike, rest, a light tap; like a smith at work, never quite still.
        for beat, hard in ((0, 1.0), (1, 0.7), (2.5, 0.45), (3, 0.8)):
            s.add(b + beat, anvil(81 if beat != 2.5 else 88, 0.8, hard), 0.17, 0.35, 0.4)
        # The bass, heavy on the beat, with the fifth on the and of two.
        s.add(b, drive_bass(root, 0.6), 0.55, 0.0, 0.05)
        s.add(b + 1.5, drive_bass(root + 7, 0.3), 0.38, 0.0, 0.05)
        s.add(b + 2, drive_bass(root, 0.5), 0.48, 0.0, 0.05)
        if sec >= 1:
            s.add(b + 3.5, drive_bass(root + 12, 0.25), 0.35, 0.0, 0.05)
        # The bellows every two bars; a low chord held over them.
        if bar % 2 == 0:
            s.add(b, bellows(2 * 4 * s.beat * 0.9), 0.2, -0.3, 0.6)
            s.add(b, pad(chord, 8 * s.beat, 3, 0.003), 0.22 + 0.05 * sec, 0.2, 0.65)
        # The drums: a kick under the anvil's strikes, toms rolling into each phrase.
        if sec >= 1:
            for beat in (0, 1, 2.5):
                s.add(b + beat, k, 0.75 if beat == 0 else 0.55, 0.0, 0.05)
            s.add(b + 2, tom(38), 0.4, -0.25, 0.2)
            if sec == 2:
                s.add(b + 3.5, tom(41), 0.3, 0.25, 0.2)
                for i in range(8):
                    s.add(b + i * 0.5, hat(), 0.05 if i % 2 else 0.035, 0.4, 0.1)
        if bar % 8 == 7:
            for i, n in enumerate((45, 45, 43, 43, 41, 40, 38, 36)):
                s.add(b + 2 + i * 0.25, tom(n), 0.45, -0.5 + i * 0.14, 0.2)
        # The tune: low brass in the middle, joined an octave up at the end.
        if sec >= 1:
            for beat, n, ln in FURNACE_TUNE[bar % 8]:
                s.add(b + beat, brass(n - 24, ln * s.beat * 0.92), 0.2, -0.15, 0.4)
                if sec == 2:
                    s.add(b + beat, lead(n - 12, ln * s.beat * 0.9), 0.13, 0.25, 0.4)
        # The choir: deep voices over the start of each phrase.
        if bar % 4 == 0:
            for j, n in enumerate((root + 24, root + 31)):
                s.add(b, voice(n, 4 * 4 * s.beat, 4.2, 0.004), 0.07 + 0.02 * sec, -0.4 + 0.8 * j, 0.8)
        # Now and then hot iron goes into the water.
        if bar % 4 == 3:
            s.add(b + steam.choice((1.5, 2.5)), hiss(steam.uniform(0.6, 1.0)), 0.06, steam.uniform(-0.7, 0.7), 0.6)
    y = s.render(room=2.2, peak=0.7)
    return np.tanh(y * 2.2) / np.tanh(0.7 * 2.2) * 0.68   # as loud as the other guardians' themes


BC = {"Em": (40, (64, 67, 71)), "C": (36, (64, 67, 72)), "D": (38, (62, 66, 69)), "B": (35, (63, 66, 71)), "Am": (45, (64, 69, 72))}
BELL_CHORDS = ["Em", "Em", "C", "C", "Am", "Am", "B", "B"]
# Eight bells, rung in rounds (high to low), then in a changed order each phrase, as ringers do.
ROUNDS = [88, 86, 84, 83, 81, 79, 78, 76]
CHANGES = [[0, 1, 2, 3, 4, 5, 6, 7], [1, 0, 3, 2, 5, 4, 7, 6], [1, 3, 0, 5, 2, 7, 4, 6], [3, 1, 5, 0, 7, 2, 6, 4]]
BELL_TUNE = [
    [(0, 76, 2), (2, 79, 1)], [(0, 83, 3)], [(0, 84, 1), (1, 83, 1), (2, 79, 1)], [(0, 76, 3)],
    [(0, 81, 2), (2, 84, 1)], [(0, 83, 1), (1, 81, 1), (2, 78, 1)], [(0, 75, 1.5), (1.5, 78, 1.5)], [(0, 71, 3)],
]


def handbell(n, length=1.4):
    """A small bright bell: a hum and a strike tone, quickly fading."""
    x = tt(length)
    f = hz(n)
    y = np.zeros_like(x)
    for mult, amp, h in ((0.5, 0.35, 0.6), (1.0, 1.0, 0.45), (1.2, 0.5, 0.3), (1.5, 0.3, 0.25), (2.0, 0.4, 0.2), (2.7, 0.15, 0.1)):
        y += amp * np.sin(2 * np.pi * f * mult * x) * half(x, h)
    return y * np.clip(x / 0.003, 0, 1) * np.clip((x[-1] - x) / 0.1, 0, 1)


def bellringer():
    """In the Belfry: eight bells ringing rounds and changes in threes over a choir, strings, and the great bell below."""
    s = Song(126, 32 * 3)
    k = kick()
    for bar in range(32):
        b = bar * 3
        sec = bar // 8           # 0 bells and strings, 1 drums and the choir's tune, 2 everything higher, 3 the bells alone again
        root, chord = BC[BELL_CHORDS[bar % 8]]
        # The ringing: eighth notes, eight bells round and round (so the pattern drifts across the bar), a new change each phrase.
        order = CHANGES[(bar // 4) % len(CHANGES)]
        for i in range(6):
            n = ROUNDS[order[(bar * 6 + i) % 8]]
            s.add(b + i * 0.5, handbell(n - 12, 1.3), 0.11 if sec in (0, 3) else 0.08, -0.6 + 1.2 * ((bar * 6 + i) % 8) / 7, 0.6)
        if bar % 2 == 0:
            s.add(b, pad(chord, 6 * s.beat, 5, 0.004), 0.26 + 0.04 * (sec == 2), 0.1, 0.65)
            s.add(b, pad((root + 12,), 6 * s.beat, 3, 0.0), 0.24, 0.0, 0.5)
        s.add(b, drive_bass(root, 0.7), 0.42, 0.0, 0.1)
        if sec in (1, 2):
            s.add(b, k, 0.7, 0.0, 0.05)
            s.add(b + 1.5, tom(43), 0.32, 0.3, 0.2)
            s.add(b + 2, k, 0.45, 0.0, 0.05)
            if sec == 2:
                for i in range(6):
                    s.add(b + i * 0.5, hat(), 0.05 if i % 2 else 0.035, 0.4, 0.1)
            up = 12 if sec == 2 else 0
            for beat, n, ln in BELL_TUNE[bar % 8]:
                s.add(b + beat, voice(n - 12 + up, ln * s.beat * 0.95, 4.8, 0.006), 0.15, -0.2, 0.6)
                s.add(b + beat, lead(n - 24 + up, ln * s.beat * 0.9), 0.08, 0.25, 0.4)
        if bar % 8 == 7:
            for i, n in enumerate((52, 50, 48, 47)):
                s.add(b + 1 + i * 0.5, tom(n), 0.35 + 0.05 * sec, -0.4 + i * 0.25, 0.2)
    # The great bell, deep, on the first of every four bars.
    for bar in range(0, 32, 4):
        s.add(bar * 3, toll(28, 5.0), 0.38, 0.0, 0.9)
    y = s.render(room=3.0, peak=0.7)
    return np.tanh(y * 2.4) / np.tanh(0.7 * 2.4) * 0.68


WC = {"Gm": (31, (62, 67, 70)), "Eb": (39, (63, 67, 70)), "Cm": (36, (63, 67, 72)), "D": (38, (62, 66, 69))}
WARDEN_CHORDS = ["Gm", "Gm", "Eb", "Eb", "Cm", "Cm", "D", "D"]
# A slow watchman's tune, low and heavy, sinking to the leading note and back.
WARDEN_TUNE = [
    [(0, 67, 2), (2, 70, 1), (3, 69, 1)], [(0, 67, 4)], [(0, 70, 2), (2, 72, 1), (3, 70, 1)], [(0, 67, 3), (3, 63, 1)],
    [(0, 63, 2), (2, 67, 1), (3, 72, 1)], [(0, 70, 2), (2, 67, 2)], [(0, 66, 2), (2, 69, 1), (3, 72, 1)], [(0, 69, 2), (2, 66, 2)],
]


def warden():
    """In the Grave Pit: a slow march of heavy boots and chains, a low horn and a cello-like line, a lantern creaking."""
    s = Song(80, 24 * 4)
    k, sn = kick(), snare()
    creaks = random.Random(5)
    for bar in range(24):
        b = bar * 4
        sec = bar // 8           # 0 the boots, chains and drone; 1 the tune; 2 all of it, heavier
        root, chord = WC[WARDEN_CHORDS[bar % 8]]
        # The boots: heavy on one and three, a shuffle of chain after each.
        for beat in (0, 2):
            s.add(b + beat, k, 0.85, 0.0, 0.08)
            s.add(b + beat + 0.5, chain_rattle(0.3), 0.1, -0.4 if beat == 0 else 0.4, 0.3)
        if sec >= 1:
            s.add(b + 3, sn, 0.22, 0.15, 0.4)
            s.add(b + 3.5, sn, 0.12, 0.15, 0.4)
        if sec == 2:
            s.add(b + 1, tom(36), 0.4, -0.2, 0.2)
            s.add(b + 3, tom(38), 0.35, 0.2, 0.2)
        # The drone and the chord, held two bars.
        if bar % 2 == 0:
            s.add(b, pad((root, root + 7), 8 * s.beat, 3, 0.002), 0.34, 0.0, 0.6)
            s.add(b, pad(chord, 8 * s.beat, 4, 0.003), 0.2 + 0.05 * sec, 0.15, 0.7)
        s.add(b, soft_bass(root, 2.6), 0.4, 0.0, 0.1)
        # The tune: a low horn, joined by a voice an octave up at the end.
        if sec >= 1:
            for beat, n, ln in WARDEN_TUNE[bar % 8]:
                s.add(b + beat, brass(n - 24, ln * s.beat * 0.95), 0.24, -0.1, 0.45)
                if sec == 2:
                    s.add(b + beat, voice(n - 12, ln * s.beat * 0.95, 4.4, 0.005), 0.1, 0.3, 0.7)
        # A lantern creaking on its post now and then; a far bell at each phrase.
        if bar % 4 == 2:
            s.add(b + creaks.choice((1.5, 2.5)), creak(creaks.uniform(0.5, 0.8)), 0.18, creaks.uniform(-0.7, 0.7), 0.7)
        if bar % 8 == 0:
            s.add(b, toll(43, 4.0), 0.14, 0.5, 0.9)
        if bar % 8 == 7:
            for i, n in enumerate((43, 41, 39, 38)):
                s.add(b + 2 + i * 0.5, tom(n), 0.4, -0.3 + i * 0.2, 0.2)
    y = s.render(room=2.6, peak=0.7)
    return np.tanh(y * 2.4) / np.tanh(0.7 * 2.4) * 0.68


def guardian_stinger():
    """One great bell over a low blow and a rising rush of noise, for the moment the mist closes."""
    n = int(3.5 * SR)
    y = np.zeros(n)
    def put(at, snd, gain):
        i = int(at * SR)
        m = min(len(snd), n - i)
        y[i:i + m] += snd[:m] * gain
    x = tt(0.6)
    swell = spectrum_filter(rng.uniform(-1, 1, len(x)), lambda f: (f > 300) * 1.0 / (1 + (f / 3000.0) ** 2)) * (x / x[-1]) ** 2
    put(0.0, swell, 0.35)
    put(0.6, toll(36, 2.9), 0.9)
    put(0.6, toll(48, 2.9), 0.35)
    put(0.6, kick(), 1.0)
    put(0.6, stab((36, 43, 48, 51), 1.6) * np.clip(1 - tt(1.6) / 1.6, 0, 1), 0.5)
    put(0.62, chain_rattle(0.6), 0.3)
    y = np.tanh(y / np.max(np.abs(y)) * 1.3)
    fade = int(0.4 * SR)
    y[-fade:] *= np.linspace(1, 0, fade)
    y = y / np.max(np.abs(y)) * 0.8
    return np.stack([y, y], axis=1)


def write(name, y):
    path = os.path.join(OUT, name + ".ogg")
    # In pieces: writing a long Vorbis file in one call can crash the encoder.
    with sf.SoundFile(path, "w", SR, 2, format="OGG", subtype="VORBIS") as f:
        for i in range(0, len(y), SR):
            f.write(y[i:i + SR].astype(np.float32))
    back, sr = sf.read(path)
    print(f"{name:12s} {len(back) / sr:6.2f} s  peak {np.max(np.abs(back)):.2f}  rms {float(np.sqrt(np.mean(back ** 2))):.3f}  {os.path.getsize(path)} bytes")


if __name__ == "__main__":
    import sys
    os.makedirs(OUT, exist_ok=True)
    if sys.argv[1:] != ["guardians"]:
        write("music_day", day())
        write("music_night", night())
    write("music_guardian_tollkeeper", tollkeeper())
    write("music_guardian_sexton", sexton())
    write("music_guardian_gardener", gardener())
    write("music_guardian_furnace", furnace())
    write("music_guardian_bellringer", bellringer())
    write("music_guardian_warden", warden())
    write("guardian_stinger", guardian_stinger())
