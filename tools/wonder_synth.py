"""
The bench behind make_wonder_sounds.py: oscillators that drift, filters that move, struck objects, shaped noise, grains,
saturation, a room, and meters. Everything is mono float arrays at 44.1 kHz; times are in seconds, levels in dB.
"""
import os
import zlib

import numpy as np
import soundfile as sf
from scipy.signal import butter, fftconvolve, lfilter, resample_poly, sosfilt, sosfiltfilt

SR = 44100
HERE = os.path.dirname(os.path.abspath(__file__))
CLIPS = os.path.join(HERE, "wonder_sources")


def rng(name):
    """The same sound gets the same chances on every run."""
    return np.random.default_rng(zlib.crc32(name.encode()))


def db(g):
    return 10 ** (g / 20)


def ns(seconds):
    return int(round(seconds * SR))


def t(seconds):
    return np.arange(ns(seconds)) / SR


# ------------------------------------------------------------------------------------------- shapes over time
def curve(seconds, *points, log=False):
    """A line through (time, value) points; log=True for pitches and filter edges."""
    p, v = zip(*points)
    x = t(seconds)
    return np.exp(np.interp(x, p, np.log(v))) if log else np.interp(x, p, v)


def fall(seconds, tau, attack=0.0005, hold=0.0):
    """Up in `attack`, held, then dying away (tau: time to fall to 37 percent)."""
    x = t(seconds)
    return np.clip(x / max(attack, 1e-5), 0, 1) * np.exp(-np.clip(x - attack - hold, 0, None) / tau)


def wander(r, seconds, rate, depth=1.0):
    """A slow random walk without corners, about -depth..depth: what keeps a tone from standing still."""
    k = max(4, int(seconds * rate) + 4)
    pts = r.uniform(-1, 1, k)
    x = np.linspace(0, k - 1.001, ns(seconds))
    i = x.astype(int)
    f = (1 - np.cos(np.pi * (x - i))) / 2
    return depth * (pts[i] * (1 - f) + pts[i + 1] * f)


# ------------------------------------------------------------------------------------------- sources
def phase(freq, start=0.0):
    return 2 * np.pi * np.cumsum(freq) / SR + start


def tone(r, freq, partials=((1, 1.0),), voices=3, cents=7, drift=5, rate=5):
    """Several slightly mistuned voices, each drifting on its own; partials (ratio, gain). Nothing above 15 kHz."""
    n = len(freq)
    out = np.zeros(n)
    for v in range(voices):
        off = (v - (voices - 1) / 2) * cents + r.uniform(-1, 1)
        f = freq * 2 ** ((off + wander(r, n / SR, rate, drift)[:n]) / 1200)
        for ratio, g in partials:
            out += g * np.sin(phase(f * ratio, r.uniform(0, 6.28))) * (f * ratio < 15000)
    return out / voices


def fm(freq, ratio, index):
    """One wave bending another: index (may move) sets how rough and bright it is."""
    return np.sin(phase(freq) + index * np.sin(phase(freq * ratio)))


def struck(r, seconds, freq, modes, spread=0.002):
    """A struck object: modes (ratio, level dB, time constant); each is two waves a hair apart, so it shimmers."""
    x = t(seconds)
    out = np.zeros(len(x))
    for ratio, level, tau in modes:
        f = freq * ratio
        if f > 15000:
            continue
        for s in (-1, 1):
            out += 0.5 * db(level) * np.exp(-x / tau) * np.sin(2 * np.pi * f * (1 + s * r.uniform(0.3, 1) * spread) * x + r.uniform(0, 0.6))
    return out * np.clip(x / 0.0008, 0, 1) * np.clip((seconds - x) / (seconds * 0.3), 0, 1)


def noise(r, seconds):
    return r.normal(size=ns(seconds)) * 0.3


def moving(y, low, high, order=4):
    """A band pass whose edges move: low and high are Hz, numbers or curves as long as y."""
    n, size, hop = len(y), 1024, 128
    low, high = (np.full(n, float(v)) if np.isscalar(v) else np.resize(v, n) for v in (low, high))
    pad = np.concatenate([np.zeros(size), y, np.zeros(2 * size)])
    win = np.sqrt(np.hanning(size + 1)[:-1])
    starts = np.arange(0, len(pad) - size, hop)
    frames = np.fft.rfft(pad[starts[:, None] + np.arange(size)] * win, axis=1)
    at = np.clip(starts + size // 2 - size, 0, n - 1)
    f = np.maximum(np.fft.rfftfreq(size, 1 / SR), 1.0)[None, :]
    mask = 1 / np.sqrt(1 + (f / high[at][:, None]) ** (2 * order)) / np.sqrt(1 + (low[at][:, None] / f) ** (2 * order))
    frames = np.fft.irfft(frames * mask, axis=1) * win
    out = np.zeros(len(pad))
    for s, fr in zip(starts, frames):
        out[s:s + size] += fr
    return out[size:size + n] / (size / hop / 2)


def resonance(y, freq, q, gain):
    """A narrow peak added to a sound (a pipe, a throat)."""
    w = 2 * np.pi * freq / SR
    a = np.sin(w) / (2 * q)
    return y + (db(gain) - 1) * lfilter([a, 0, -a], [1 + a, -2 * np.cos(w), 1 - a], y)


def grains(r, seconds, rate, make, density=None):
    """Many tiny events at random times: make(r) gives one; density (0..1 over time) thins them out."""
    out = np.zeros(ns(seconds))
    at = 0.0
    while True:
        at += r.exponential(1 / rate)
        i = ns(at)
        if i >= len(out):
            return out
        if density is None or r.random() < density[i]:
            g = make(r)[:len(out) - i]
            out[i:i + len(g)] += g * r.uniform(0.25, 1)


def tick(low, high, length=0.004):
    """A grain maker: one short speck of noise somewhere between two pitches."""
    def make(r):
        f = np.exp(r.uniform(np.log(low), np.log(high)))
        x = t(length)
        return np.sin(2 * np.pi * f * x + r.uniform(0, 6)) * np.exp(-x / (length / 4))
    return make


_clips = {}


def clip(name, semis=0.0, seconds=None, start=0.0, fade=0.02):
    """One of the recordings in tools/wonder_sources, played faster or slower, cut short."""
    if name not in _clips:
        y, sr = sf.read(os.path.join(CLIPS, name + ".flac"))
        assert sr == SR and y.ndim == 1
        _clips[name] = y
    y = _clips[name][ns(start):]
    if semis:
        ratio = 2 ** (semis / 12)
        if ratio > 1:
            y = sosfilt(butter(6, min(0.95, 0.9 / ratio), output="sos"), y)
        y = np.interp(np.arange(0, len(y) - 1, ratio), np.arange(len(y)), y)
    if seconds:
        y = y[:ns(seconds)]
    y = y.copy()
    f = min(len(y), ns(fade))
    y[-f:] *= np.linspace(1, 0, f)
    return y / np.abs(y).max()


# ------------------------------------------------------------------------------------------- treatment
def low(y, hz, order=2):
    return sosfilt(butter(order, hz, "low", fs=SR, output="sos"), y)


def high(y, hz, order=2):
    return sosfilt(butter(order, hz, "high", fs=SR, output="sos"), y)


def band(y, a, b, order=2):
    return sosfilt(butter(order, (a, b), "band", fs=SR, output="sos"), y)


def drive(y, amount, lean=0.0):
    """Overdrive, worked out at four times the rate so it adds warmth and not whistles. lean: more on one side."""
    u = resample_poly(np.concatenate([y, np.zeros(64)]), 4, 1) * db(amount)
    u = np.tanh(u + lean) - np.tanh(lean)
    return resample_poly(u, 1, 4)[:len(y)]


def flange(y, delay_ms, mix=0.7):
    """The sound against itself a moving moment later: the hollow sweep of a jet going by."""
    i = np.arange(len(y)) - np.resize(delay_ms, len(y)) * SR / 1000
    return y + mix * np.interp(i, np.arange(len(y)), y, left=0)


def place(out, y, at=0.0, gain=0.0):
    """Lays y into out at a time and a level."""
    i = ns(at)
    y = y[:max(0, len(out) - i)]
    out[i:i + len(y)] += y * db(gain)
    return out


def stack(seconds, *layers):
    """layers: (sound, start, level of its loudest 50 ms in dB). Levels are set by loudness, not by peak."""
    out = np.zeros(ns(seconds))
    for y, at, level in layers:
        place(out, y / max(1e-9, db(loudness(y))), at, level)
    return out


def room(r, y, seconds, size=0.02, wet=-14, bright=5000, dark=900, gap=0.0, extra=0.0):
    """A place round the sound: a few early walls, then a tail that gets darker as it dies. gap: silence before it."""
    n = ns(seconds)
    x = np.arange(n) / SR
    tail = moving(r.normal(size=n), 120, curve(seconds, (0, bright), (seconds, dark), log=True), 2) * np.exp(-x / (seconds / 5)) * np.clip(x / (size * 2), 0, 1)
    tail /= np.sqrt(np.sum(tail ** 2))
    for k in range(6):
        i = ns(size * (0.3 + k * 0.55) * r.uniform(0.85, 1.15))
        if i < n:
            tail[i] += r.choice((-1, 1)) * 0.4 * 0.75 ** k
    out = np.concatenate([y, np.zeros(ns(extra))])
    return place(out, fftconvolve(y, tail), gap, wet)


def elsewhere(y, r, dark=3200):
    """The same shot from someone else's gun, some way off: less edge, more of the place."""
    return room(r, low(y, dark), 0.9, size=0.03, wet=-9, bright=2500, dark=500, extra=0.15)


# ------------------------------------------------------------------------------------------- meters
_K = None


def weighted(y):
    """Roughly how loud the ear takes each pitch to be (the K curve of the broadcast loudness standard, at 44.1 kHz)."""
    global _K
    if _K is None:
        w = 2 * np.pi * 1682 / SR
        g, a = db(4.0 / 2), np.sin(w) / (2 * 0.707)
        A, c, s = g, np.cos(w), 2 * np.sqrt(g) * a
        b = np.array([A * ((A + 1) + (A - 1) * c + s), -2 * A * ((A - 1) + (A + 1) * c), A * ((A + 1) + (A - 1) * c - s)])
        d = np.array([(A + 1) - (A - 1) * c + s, 2 * ((A - 1) - (A + 1) * c), (A + 1) - (A - 1) * c - s])
        _K = (b / d[0], d / d[0], butter(2, 38, "high", fs=SR))
    return lfilter(*_K[2], lfilter(_K[0], _K[1], y))


def loudness(y):
    """The loudest 50 ms, ear-weighted, in dB."""
    k = np.concatenate([weighted(y) ** 2, np.zeros(ns(0.05))])
    c = np.concatenate([[0], np.cumsum(k)])
    return 10 * np.log10(max(1e-12, np.max(c[ns(0.05):] - c[:-ns(0.05)]) / ns(0.05)))


def limit(y, ceiling=-1.5):
    """Holds the peaks under a ceiling by turning down for a moment, not by cutting them off."""
    top = db(ceiling)
    need = np.minimum(1, top / np.maximum(np.abs(y), 1e-9))
    w = ns(0.0015)
    held = -np.max(np.lib.stride_tricks.sliding_window_view(np.pad(-need, (w, w), constant_values=-1), 2 * w + 1), axis=1)
    k = np.hanning(2 * w + 1)
    return y * np.convolve(np.pad(held, (w, w), constant_values=1), k / k.sum(), "valid")


def finish(y, target, ceiling=-1.5):
    """No rumble below hearing, faded ends, set to its loudness, peaks held."""
    y = sosfilt(butter(2, 28, "high", fs=SR, output="sos"), y)
    f = min(len(y), ns(0.04))
    y[-f:] *= np.linspace(1, 0, f) ** 2
    for _ in range(4):
        y = limit(y * db(target - loudness(y)), ceiling)
    return y


def spectrum(y):
    """Share of the ear-weighted energy in bands, percent: under 120, 120-500, 500-2k, 2-5k, 5-9k, above."""
    p = np.abs(np.fft.rfft(weighted(y))) ** 2
    f = np.fft.rfftfreq(len(y), 1 / SR)
    e = [0, 120, 500, 2000, 5000, 9000, SR]
    return [round(100 * p[(f >= a) & (f < b)].sum() / p.sum()) for a, b in zip(e, e[1:])]


def onset(y):
    """When it first comes within 20 dB of its peak, ms."""
    return 1000 * np.argmax(np.abs(y) > 0.1 * np.abs(y).max()) / SR


def length(y):
    """When it has died to 50 dB under its peak, s."""
    return (len(y) - np.argmax(np.abs(y[::-1]) > db(-50) * np.abs(y).max())) / SR


# ------------------------------------------------------------------------------------------- how loud, and where to
# loudness of the loudest 50 ms, ear-weighted, in dB, per class
SHOT, FAR, DRAW, RELOAD, NOTE, CUE = -11.0, -15.0, -18.0, -16.0, -15.5, -19.0
AUTO = -13.5            # a shot of a gun that fires all the time
T, W = "tacz_sounds/wonder/", "sounds/"


def shots(name, make, level=SHOT):
    return {T + name + "_shoot": (make, level), T + name + "_shoot_3p": (lambda: elsewhere(make(), rng(name + "3p")), level + FAR - SHOT)}
