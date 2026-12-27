"""Nightblock's own sound effects, made from nothing but arithmetic: no samples, nothing recorded, nothing borrowed.
Every sound is a few sine waves, noise and envelopes added together, then saved as mono Ogg Vorbis.

Run from the project folder:  python tools/make_sounds.py
Writes  src/main/resources/assets/nightblock/sounds/<name>.ogg  and  .../nightblock/sounds.json
To replace a sound with your own: put a mono .ogg of the same name in that folder (and take the name out of SOUNDS
below so it is not written over), or point settings.json "sounds" at any other sound id.
"""
import json, os
import numpy as np
import soundfile as sf

SR = 44100
OUT = os.path.join("src", "main", "resources", "assets", "nightblock")
rng = np.random.default_rng(20261217)


def t(seconds):
    return np.arange(int(SR * seconds)) / SR


def note(n):
    """Frequency of a MIDI note number."""
    return 440.0 * 2 ** ((n - 69) / 12.0)


def decay(x, half):
    """Exponential fade: half the level every `half` seconds."""
    return np.exp(-np.log(2) * x / half)


def attack(x, a):
    return np.clip(x / a, 0, 1)


def sweep(x, f0, f1, curve=1.0):
    """A sine whose pitch glides from f0 to f1 over the length of x."""
    k = (x / x[-1]) ** curve
    f = f0 * (f1 / f0) ** k
    return np.sin(2 * np.pi * np.cumsum(f) / SR)


def noise(n):
    return rng.uniform(-1, 1, n)


def lowpass(x, cutoff):
    """One-pole low-pass, run twice. `cutoff` may be a number or an array (a moving cutoff)."""
    c = np.broadcast_to(np.asarray(cutoff, dtype=float), x.shape)
    a = 1 - np.exp(-2 * np.pi * c / SR)
    y = np.zeros_like(x)
    for _ in range(2):
        acc = 0.0
        for i in range(len(x)):
            acc += a[i] * (x[i] - acc)
            y[i] = acc
        x = y.copy()
    return y


def highpass(x, cutoff):
    return x - lowpass(x, cutoff)


def bell(x, f, half=0.25, bright=1.0):
    """A struck-metal tone: a few partials that are not whole multiples, the high ones dying first."""
    y = np.zeros_like(x)
    for mult, amp, h in ((1.0, 1.0, 1.0), (2.76, 0.45 * bright, 0.55), (5.4, 0.22 * bright, 0.3), (8.93, 0.1 * bright, 0.18)):
        y += amp * np.sin(2 * np.pi * f * mult * x) * decay(x, half * h)
    return y * attack(x, 0.002)


def pluck(x, f, half=0.2):
    """A music-box tooth: the note, a soft octave and a quick tick."""
    return (np.sin(2 * np.pi * f * x) + 0.3 * np.sin(2 * np.pi * 2 * f * x) * decay(x, half * 0.4)
            + 0.12 * np.sin(2 * np.pi * 3.01 * f * x) * decay(x, half * 0.2)) * decay(x, half) * attack(x, 0.003)


def place(buf, at, snd, gain=1.0):
    i = int(at * SR)
    n = min(len(snd), len(buf) - i)
    if n > 0:
        buf[i:i + n] += gain * snd[:n]


def echo(x, delay=0.11, gain=0.32, taps=3):
    """A little room: a few fading repeats."""
    y = x.copy()
    d = int(delay * SR)
    for k in range(1, taps + 1):
        if k * d < len(x):
            y[k * d:] += x[:-k * d] * gain ** k
    return y


def click(length=0.03, f=3200):
    x = t(length)
    return highpass(noise(len(x)), f * 0.5) * decay(x, length / 5) + 0.5 * np.sin(2 * np.pi * f * x) * decay(x, length / 6)


# ---------------------------------------------------------------- the sounds

def powerup_shockwave():
    """A deep thump that drops away, a crack on top, and the air rushing outward after it."""
    x = t(1.9)
    boom = sweep(x, 130, 32, 0.5) * decay(x, 0.32) * attack(x, 0.004)
    sub = np.sin(2 * np.pi * 46 * x) * decay(x, 0.5) * 0.5
    crack = highpass(noise(len(x)), 1800) * decay(x, 0.018) * 0.9
    rush = lowpass(noise(len(x)), 3800 * decay(x, 0.35) + 180) * attack(x, 0.05) * decay(x, 0.42) * 0.8
    ring = bell(x, 196, 0.5, 0.6) * 0.12
    return np.tanh(1.5 * (boom + sub + crack + rush)) + ring


def powerup_full_ammo():
    """Rounds going into a magazine, a bolt racked, then a bright two-note 'ready'."""
    x = t(1.15)
    y = np.zeros_like(x)
    for i, at in enumerate((0.0, 0.085, 0.17, 0.255)):
        place(y, at, click(0.03, 2600 + 240 * i), 0.7)
    slide = t(0.12)
    place(y, 0.36, highpass(noise(len(slide)), 900) * attack(slide, 0.01) * decay(slide, 0.035), 0.6)
    place(y, 0.47, click(0.05, 1500), 1.0)
    place(y, 0.56, bell(t(0.55), note(81), 0.16), 0.5)
    place(y, 0.68, bell(t(0.47), note(88), 0.2), 0.55)
    return y


def powerup_double():
    """Two quick showers of coins: the same rising run, twice."""
    x = t(1.1)
    y = np.zeros_like(x)
    run = (88, 92, 95, 100)
    for rep, start in enumerate((0.0, 0.3)):
        for i, n in enumerate(run):
            place(y, start + 0.055 * i, bell(t(0.5), note(n + 0 * rep), 0.11, 1.3), 0.4)
    place(y, 0.62, bell(t(0.45), note(104), 0.16, 1.2), 0.35)
    return echo(y, 0.07, 0.25, 2)


def powerup_one_shot():
    """One heavy strike: a low growl, a clang, and a note that sinks."""
    x = t(1.4)
    f = 82.4 * (1 - 0.06 * attack(x, 1.4))
    ph = 2 * np.pi * np.cumsum(f) / SR
    growl = sum(np.sin(k * ph) / k for k in range(1, 9)) * decay(x, 0.38) * attack(x, 0.003)
    fifth = sum(np.sin(1.5 * k * ph) / k for k in range(1, 6)) * decay(x, 0.3) * 0.5
    clang = bell(x, 311, 0.3, 1.5) * 0.5
    hit = lowpass(noise(len(x)), 900) * decay(x, 0.03) * 1.2
    return np.tanh(0.9 * (growl + fifth + hit)) + clang


def powerup_medic():
    """A warm chord that swells up, with a harp run rising through it."""
    x = t(1.6)
    chord = sum(np.sin(2 * np.pi * note(n) * x) for n in (60, 64, 67, 72)) / 4
    y = chord * attack(x, 0.35) * decay(np.maximum(x - 0.6, 0), 0.35) * 0.8
    for i, n in enumerate((72, 76, 79, 84, 88, 91)):
        place(y, 0.12 + 0.075 * i, pluck(t(0.6), note(n), 0.18), 0.35)
    return echo(y, 0.13, 0.3, 2)


def powerup_drop():
    """Something bright has appeared: a short upward blip and a twinkle."""
    x = t(0.55)
    y = sweep(t(0.14), 520, 1250, 0.7) * decay(t(0.14), 0.06) * attack(t(0.14), 0.004)
    out = np.zeros_like(x)
    place(out, 0.0, y, 0.6)
    place(out, 0.09, bell(t(0.45), note(93), 0.13, 1.2), 0.4)
    return out


def perk_buy():
    """A bottle hisses open, then a cheerful four-note jingle."""
    x = t(1.3)
    y = np.zeros_like(x)
    fizz = t(0.5)
    place(y, 0.0, highpass(noise(len(fizz)), 3500) * attack(fizz, 0.01) * decay(fizz, 0.11), 0.5)
    place(y, 0.0, click(0.03, 1900), 0.6)
    for i, n in enumerate((67, 72, 76, 79)):
        tone = t(0.5)
        v = (np.sin(2 * np.pi * note(n) * tone) + 0.35 * np.sin(2 * np.pi * 3 * note(n) * tone) * decay(tone, 0.05)) * decay(tone, 0.14) * attack(tone, 0.004)
        place(y, 0.3 + 0.11 * i, v, 0.5)
    place(y, 0.74, bell(t(0.5), note(84), 0.2), 0.4)
    return echo(y, 0.1, 0.22, 2)


def star_buy():
    """A run of sparkles climbing up to one long shining note."""
    x = t(1.5)
    y = np.zeros_like(x)
    for i, n in enumerate((76, 79, 81, 84, 88, 91, 93, 96)):
        place(y, 0.05 * i, bell(t(0.4), note(n), 0.09, 1.2), 0.3)
    tail = t(1.05)
    shimmer = 1 + 0.25 * np.sin(2 * np.pi * 7 * tail)
    place(y, 0.42, bell(tail, note(100), 0.34, 0.9) * shimmer, 0.5)
    place(y, 0.42, np.sin(2 * np.pi * note(88) * tail) * decay(tail, 0.3) * attack(tail, 0.02), 0.2)
    return echo(y, 0.12, 0.3, 3)


def workshop_buy():
    """A ratchet winding faster, a part locking home, and the metal ringing."""
    x = t(1.0)
    y = np.zeros_like(x)
    at = 0.0
    for i in range(6):
        place(y, at, click(0.025, 1800 + 150 * i), 0.55)
        at += 0.075 - 0.008 * i
    thunk = t(0.2)
    place(y, at + 0.02, sweep(thunk, 160, 70, 0.6) * decay(thunk, 0.05), 0.9)
    place(y, at + 0.02, bell(t(0.6), 523, 0.2, 1.6), 0.45)
    return y


def box_open():
    """A small music box: a short tune of its own, a little mysterious."""
    x = t(1.9)
    y = np.zeros_like(x)
    tune = ((0.0, 69), (0.16, 72), (0.32, 76), (0.48, 81), (0.72, 80), (0.88, 76), (1.04, 77), (1.28, 81))
    for at, n in tune:
        place(y, at, pluck(t(0.7), note(n), 0.2), 0.45)
        place(y, at, pluck(t(0.5), note(n - 12), 0.15), 0.12)
    return echo(y, 0.15, 0.28, 2)


def revive():
    """Back on your feet: a rising tone opening into a bright chord."""
    x = t(1.0)
    y = np.zeros_like(x)
    rise = t(0.3)
    place(y, 0.0, sweep(rise, 300, 660, 0.8) * attack(rise, 0.02) * decay(np.maximum(rise - 0.2, 0), 0.05), 0.5)
    tail = t(0.72)
    chord = sum(np.sin(2 * np.pi * note(n) * tail) for n in (64, 69, 73, 76)) / 4
    place(y, 0.26, chord * attack(tail, 0.02) * decay(tail, 0.2), 0.7)
    place(y, 0.26, bell(tail, note(88), 0.18), 0.25)
    return y


def spectrum(y, shape):
    """Filter by shaping the spectrum directly: shape(f) is the gain at each frequency."""
    f = np.fft.rfftfreq(len(y), 1 / SR)
    return np.fft.irfft(np.fft.rfft(y) * shape(f), len(y))


def monster_leap():
    """A monster gathering itself for a second, then going: a rising growl that breaks into a rush of air."""
    x = t(1.45)
    y = np.zeros_like(x)
    g = x[x < 1.0]
    # The growl: a rough low voice climbing, shaken harder as it climbs.
    f = 70 * (150 / 70.0) ** ((g / 1.0) ** 1.5)
    ph = 2 * np.pi * np.cumsum(f) / SR
    growl = sum(np.sin(ph * k) / k for k in range(1, 9))
    growl *= 1 + 0.6 * np.sin(2 * np.pi * (24 + 30 * g) * g)
    growl = growl * (g / 1.0) ** 1.3 * np.clip((1.0 - g) / 0.03, 0, 1)
    y[:len(g)] += growl * 0.5
    # The go: air torn past, falling away.
    w = x[x >= 0.97] - 0.97
    n = noise(len(w))
    rush = (spectrum(n, lambda fr: np.exp(-((fr - 900) / 700) ** 2)) * decay(w, 0.09) * attack(w, 0.01)
            + 0.6 * spectrum(n, lambda fr: np.exp(-((fr - 260) / 200) ** 2)) * decay(w, 0.16))
    y[len(x) - len(w):] += rush * 2.2
    return y


def night_bell():
    """Nightfall: one deep bell, a long way off."""
    x = t(4.5)
    y = np.zeros_like(x)
    f = note(38)
    for mult, amp, h in ((0.5, 0.6, 1.3), (1.0, 1.0, 1.0), (1.19, 0.7, 0.8), (1.5, 0.4, 0.6), (2.0, 0.55, 0.5), (2.51, 0.3, 0.35), (3.0, 0.2, 0.25), (4.2, 0.1, 0.15)):
        y += amp * np.sin(2 * np.pi * f * mult * x) * decay(x, h * 0.7)
    y *= attack(x, 0.004)
    return echo(y, 0.37, 0.4, 4) * np.clip((x[-1] - x) / 0.5, 0, 1)


def ambient_whisper():
    """Something breathing words just out of hearing."""
    x = t(3.6)
    n = noise(len(x))
    y = np.zeros_like(x)
    # Breath shaped by vowel-like bands that slide about, chopped into syllables.
    for centre, width, rate, ph in ((700, 180, 0.7, 0.0), (1500, 260, 1.1, 1.3), (2600, 400, 0.5, 2.1)):
        band = spectrum(n, lambda f, c=centre, w=width: np.exp(-((f - c) / w) ** 2))
        y += band * (0.6 + 0.4 * np.sin(2 * np.pi * rate * x + ph))
    syll = np.clip(np.sin(2 * np.pi * 3.1 * x + 0.9 * np.sin(2 * np.pi * 0.8 * x)) * 1.6 + 0.2, 0, 1) ** 2
    return y * syll * np.sin(np.pi * x / x[-1]) ** 1.5


def ambient_moan():
    """A low voice from below the islands, sinking."""
    x = t(4.2)
    y = np.zeros_like(x)
    for f0, f1, amp in ((98, 82, 1.0), (99.5, 81, 0.8), (147, 122, 0.5), (196, 163, 0.2)):
        y += amp * sweep(x, f0, f1, 1.6)
    y *= 1 + 0.25 * np.sin(2 * np.pi * 4.3 * x) * np.clip(x / 1.5, 0, 1)
    return echo(y * np.sin(np.pi * x / x[-1]) ** 2, 0.23, 0.45, 4)


def coil_call():
    """Something vast, calling from very far away: a slow, low horn that swells, sags and dies off into its own echo."""
    x = t(9.0)
    y = np.zeros_like(x)
    # A low fundamental nobody quite hears, and the overtones that carry: it slides down as it goes.
    for f0, f1, amp in ((49, 41, 0.35), (49.6, 41.3, 0.3), (98, 82, 1.0), (98.8, 82.5, 0.7), (147, 123.5, 0.7), (196, 164, 0.45), (294, 247, 0.2)):
        y += amp * sweep(x, f0, f1, 2.2)
    y *= 1 + 0.18 * np.sin(2 * np.pi * 0.9 * x)                      # a slow beat in it
    swell = np.clip(x / 3.2, 0, 1) ** 1.5 * np.clip((x[-1] - x) / 3.5, 0, 1) ** 1.2
    breath = lowpass(noise(len(x)), 260) * 0.5 * swell                # air moving, under the note
    return echo((y + breath) * swell, 0.41, 0.5, 5)


def ambient_wind():
    """Wind over the edge of the island."""
    x = t(6.0)
    n = noise(len(x))
    swell = 0.5 + 0.5 * np.sin(2 * np.pi * 0.21 * x - 1.2)
    low = spectrum(n, lambda f: np.exp(-((f - 320) / 260) ** 2))
    high = spectrum(n, lambda f: np.exp(-((f - 900) / 300) ** 2))
    whistle = spectrum(n, lambda f: np.exp(-((f - 1450) / 40) ** 2)) * 2.0
    return (low + high * swell + whistle * swell ** 3) * np.sin(np.pi * x / x[-1]) ** 1.2


SOUNDS = {
    "powerup_shockwave": (powerup_shockwave, "Shockwave"),
    "powerup_full_ammo": (powerup_full_ammo, "Full ammo"),
    "powerup_double": (powerup_double, "Double emeralds"),
    "powerup_one_shot": (powerup_one_shot, "One-shot"),
    "powerup_medic": (powerup_medic, "Medic"),
    "powerup_drop": (powerup_drop, "A power-up appears"),
    "perk_buy": (perk_buy, "Perk bought"),
    "star_buy": (star_buy, "Star upgrade bought"),
    "workshop_buy": (workshop_buy, "Weapon upgraded"),
    "box_open": (box_open, "Mystery Box opens"),
    "revive": (revive, "Teammate revived"),
    "monster_leap": (monster_leap, "Something gathers to leap"),
    "night_bell": (night_bell, "A bell tolls"),
    "ambient_whisper": (ambient_whisper, "Whispering"),
    "ambient_moan": (ambient_moan, "Something moans below"),
    "ambient_wind": (ambient_wind, "Wind"),
    "coil_call": (coil_call, "Something vast calls, far away"),
}

# Made by tools/make_music.py: long, so they are streamed, and they have no subtitle.
MUSIC = ["music_day", "music_night", "music_guardian_tollkeeper", "music_guardian_sexton", "music_guardian_gardener", "music_guardian_furnace", "music_guardian_bellringer", "music_guardian_warden"]


def build():
    os.makedirs(os.path.join(OUT, "sounds"), exist_ok=True)
    index = {}
    for name, (make, subtitle) in SOUNDS.items():
        y = np.asarray(make(), dtype=float)
        fade = min(len(y), int(0.03 * SR))
        y[-fade:] *= np.linspace(1, 0, fade)          # never end on a click
        y = y / max(1e-9, np.max(np.abs(y))) * 0.8    # the same peak level for all of them
        path = os.path.join(OUT, "sounds", name + ".ogg")
        sf.write(path, y.astype(np.float32), SR, format="OGG", subtype="VORBIS")
        back, sr = sf.read(path)
        rms = float(np.sqrt(np.mean(back ** 2)))
        print(f"{name:20s} {len(back) / sr:5.2f} s  peak {np.max(np.abs(back)):.2f}  rms {rms:.3f}  {os.path.getsize(path)} bytes")
        index[name] = {"subtitle": "subtitles.nightblock." + name, "sounds": ["nightblock:" + name]}
    # The guardian's stinger (tools/make_music.py): a short sound, so not streamed.
    if os.path.exists(os.path.join(OUT, "sounds", "guardian_stinger.ogg")):
        index["guardian_stinger"] = {"subtitle": "subtitles.nightblock.guardian_stinger", "sounds": ["nightblock:guardian_stinger"]}
    for name in MUSIC:
        if os.path.exists(os.path.join(OUT, "sounds", name + ".ogg")):
            index[name] = {"sounds": [{"name": "nightblock:" + name, "stream": True}]}
    with open(os.path.join(OUT, "sounds.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(index, f, indent=1)
    with open(os.path.join("build", "sound_subtitles.json"), "w", encoding="utf-8") as f:
        json.dump({"subtitles.nightblock." + n: s for n, (_, s) in SOUNDS.items()}, f, indent=1)


if __name__ == "__main__":
    build()
