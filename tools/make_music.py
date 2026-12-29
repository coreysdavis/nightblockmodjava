"""
The hit when the mist to a guardian is crossed (guardian_stinger): one great bell and a low blow, 3.5 s, synthesised here.
Nothing is recorded, sampled or borrowed. The tunes this script also wrote until 0.179.0 have made way for the ost's
(make_music_cast.py); they are in the project's history.

    python tools/make_music.py
"""
import os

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


def saw(n, length, harmonics=14, roll=1.0):
    x = tt(length)
    f = hz(n)
    y = np.zeros_like(x)
    for k in range(1, harmonics + 1):
        if f * k > 9000:
            break
        y += np.sin(2 * np.pi * f * k * x) / (k ** roll)
    return y


def stab(notes, length=0.22):
    x = tt(length)
    y = sum(saw(n, length, 12, 1.15) for n in notes) / len(notes)
    return y * half(x, 0.07) * env(x, 0.003, 0.03)


def kick():
    x = tt(0.3)
    f = 46 + 110 * half(x, 0.035)
    return np.sin(2 * np.pi * np.cumsum(f) / SR) * half(x, 0.07) + 0.25 * rng.uniform(-1, 1, len(x)) * half(x, 0.004)


def toll(n, length=4.0):
    """A far-off bell."""
    x = tt(length)
    f = hz(n)
    y = np.zeros_like(x)
    for mult, amp, h in ((0.5, 0.5, 1.6), (1.0, 1.0, 1.2), (1.19, 0.6, 0.9), (1.5, 0.35, 0.7), (2.0, 0.5, 0.6), (2.51, 0.25, 0.4), (3.0, 0.15, 0.3)):
        y += amp * np.sin(2 * np.pi * f * mult * x) * half(x, h * 0.5)
    return y * np.clip(x / 0.004, 0, 1) * np.clip((x[-1] - x) / 0.3, 0, 1)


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
    write("guardian_stinger", guardian_stinger())
