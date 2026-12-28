"""The gear's sounds (0.140.0), from the recordings in tools/wonder_sources (all CC0 or our own; see sources.csv) on the bench
of wonder_synth.py. Each tool keeps to its own material: the grapple rope, ratchet and iron; the zipline a steel wire that
sings and a wheel on it; the platform launcher coffin boards, nails and a hollow barrel.

Run from the project folder:  python tools/make_gear_sounds.py
"""
import json, os
from wonder_synth import *  # noqa: F403

ASSETS = os.path.join(HERE, "..", "src", "main", "resources", "assets", "nightblock")


def rush(r, seconds, a, b, shape):
    return moving(noise(r, seconds), a, b, 2) * shape


def buckle(r):
    return stack(0.75, (low(clip("chain_b", -2, 0.4), 4500), 0, -5), (low(clip("rubber", -3, 0.3), 2500), 0.1, -4), (clip("click", -4, 0.08), 0.33, 0), (low(clip("tin", -5, 0.15), 4000), 0.335, -5))


def ready(r):
    return stack(0.4, (clip("click", -7, 0.07), 0, -2), (low(clip("tin", -2, 0.12), 5000), 0.07, 0), (low(clip("ring", 0, 0.3), 5000), 0.072, -13))


def empty(r):
    return stack(0.25, (clip("click", -9, 0.08), 0, 0), (low(clip("knock", 2, 0.1), 1800), 0.004, -6))


def hook_fire(r):
    # a spring lets go, then rope runs off the drum
    run = rush(r, 0.42, 500, curve(0.42, (0, 5200), (0.42, 1700), log=True), fall(0.42, 0.16, 0.01))
    whip = grains(r, 0.42, 70, tick(700, 2600, 0.006), curve(0.42, (0, 1), (0.42, 0.1)))
    return stack(0.6, (low(clip("bounce", -4, 0.3), 3500), 0, -2), (low(clip("tube", -6, 0.2), 1800), 0, 0), (clip("click", -3, 0.05), 0, -4), (run, 0.015, -3), (whip, 0.02, -9), (low(clip("chain_b", 3, 0.35), 5000), 0.05, -11))


def bite(r):
    return stack(0.8, (low(clip("iron", 1, 0.5), 5200), 0, 0), (low(clip("knock", -4, 0.3), 1500), 0, -1), (low(clip("chain_a", 0, 0.6), 4500), 0.03, -9), (grains(r, 0.3, 60, tick(300, 1600, 0.01), fall(0.3, 0.09)), 0.02, -9))


def zip_fire(r):
    # compressed air throws the bolt; the wire sings out behind it and pulls tight
    air = rush(r, 0.5, 120, curve(0.5, (0, 4200), (0.1, 1500), (0.5, 400), log=True), fall(0.5, 0.09, 0.002))
    wire = low(clip("spic_70", -9, 0.8), 3000) * curve(ns(0.8) / SR, (0, 0.2), (0.3, 1), (0.8, 0))[:len(clip("spic_70", -9, 0.8))]
    return stack(1.35, (low(clip("bassdrum", 2, 0.5), 1200), 0, 0), (drive(air * 3, 3), 0, -3), (low(clip("bounce", -8, 0.4), 2500), 0.004, -6), (wire, 0.1, -10), (low(clip("strum", -7, 0.8), 2600), 0.42, -8))


def zip_grab(r):
    return stack(0.55, (low(clip("metal", -3, 0.35), 4200), 0, 0), (clip("click", -5, 0.07), 0.05, -3), (low(clip("rubber", -5, 0.25), 1800), 0.02, -5))


def zip_snap(r):
    lash = rush(r, 0.5, curve(0.5, (0, 900), (0.5, 250), log=True), curve(0.5, (0, 7000), (0.5, 900), log=True), fall(0.5, 0.1, 0.001))
    return stack(1.3, (low(clip("crack", -6, 0.12), 5000), 0, 0), (low(clip("strum", -12, 1.0), 2200), 0, -2), (lash, 0.01, -5), (low(clip("chain_a", -3, 0.7), 3800), 0.25, -8), (low(clip("bounce", -5, 0.4), 2600), 0.5, -10))


def pad_fire(r):
    return stack(0.6, (low(clip("drum", -3, 0.45), 1400), 0, 0), (low(clip("tube", -9, 0.2), 1300), 0, 0), (rush(r, 0.3, 90, 1600, fall(0.3, 0.06, 0.002)), 0, -4), (low(clip("knock", 3, 0.2), 2400), 0.01, -6))


def pad_open(r):
    # boards clap open one after the other, and the nails go home
    y = np.zeros(ns(0.85))
    for i, (at, semis) in enumerate(((0, -6), (0.055, -3), (0.1, -5), (0.15, -1), (0.21, -7))):
        place(y, low(clip("knock", semis, 0.25), 2600), at, -1.5 * (i % 2))
        place(y, clip("click", -8 + semis, 0.05), at + 0.012, -8)
    return y + stack(0.85, (low(clip("bassdrum", 0, 0.5), 500), 0.2, -5), (low(clip("tin", -10, 0.2), 1800), 0.225, -10))


def splinters(r, seconds, rate, shape):
    return grains(r, seconds, rate, tick(350, 2600, 0.012), shape)


def pad_crack(r):
    return stack(0.5, (low(clip("crack", -9, 0.12), 3500), 0, 0), (low(clip("crack", -13, 0.12), 2500), 0.13, -3), (low(clip("rubber", -12, 0.4), 900), 0.02, -5), (splinters(r, 0.4, 55, fall(0.4, 0.15)), 0.02, -6))


def pad_break(r):
    return stack(0.9, (low(clip("crack", -7, 0.12), 4000), 0, 0), (low(clip("knock", -8, 0.3), 1300), 0.01, 0), (splinters(r, 0.7, 120, fall(0.7, 0.18)), 0.01, -3), (low(clip("knock", -2, 0.25), 2000), 0.16, -6), (low(clip("knock", -5, 0.25), 1700), 0.29, -9))


def loop(y, blend=0.25):
    """The end run into the beginning, so that it goes round without a seam."""
    n = ns(blend)
    k = np.sin(np.linspace(0, np.pi / 2, n))
    out = y[:-n].copy()
    out[:n] = out[:n] * k + y[-n:] * k[::-1]
    return out


def hook_reel(r):
    # a ratchet at a run: every tooth a recorded click, no two alike
    s = 1.65
    y = np.zeros(ns(s) + ns(0.1))
    k = 0
    while k * 0.04 < s:
        place(y, low(clip(("click", "tin")[k % 5 == 0], r.uniform(-7, -5), 0.045), 4500), k * 0.04, r.uniform(-4, 0))
        k += 1
    y = y[:ns(s)]
    rope = moving(noise(r, s), 250, 1500, 2) * (0.7 + 0.3 * wander(r, s, 14))
    return loop(y + rope * 0.22)


def zip_ride(r):
    # the wheel's hum on the wire, with the scrape of steel in it
    s = 2.25
    hiss = moving(noise(r, s), 500, 2600, 2) * (0.75 + 0.25 * wander(r, s, 18))
    body = moving(noise(r, s), 110, 420, 2) * (0.8 + 0.2 * wander(r, s, 9))
    sing = resonance(resonance(noise(r, s), 622, 40, 26), 933, 45, 22) - noise(r, s)
    sing = band(sing, 450, 1200) * (0.7 + 0.3 * wander(r, s, 5))
    y = hiss / np.abs(hiss).max() * 0.4 + body / np.abs(body).max() * 0.8 + sing / np.abs(sing).max() * 0.3
    for k in range(9):
        place(y, low(clip("scrape", r.uniform(-7, -3), 0.4, fade=0.2), 2600), k * 0.22, -15)
    return loop(y[:ns(s)])


SOUNDS = {"gear_buckle": (buckle, -17, "Gear buckled on", 0), "gear_ready": (ready, -21, "Gear ready", 0), "gear_empty": (empty, -20, "Gear not ready", 0),
          "gear_hook_fire": (hook_fire, -14, "Grapple fires", 0), "gear_hook_bite": (bite, -14, "Claw bites", 32), "gear_hook_reel": (hook_reel, -19, "Rope reels in", 0),
          "gear_zip_fire": (zip_fire, -13, "Zipline fires", 0), "gear_zip_grab": (zip_grab, -16, "Hands on the zipline", 0), "gear_zip_ride": (zip_ride, -18, "Zipline hums", 0),
          "gear_zip_snap": (zip_snap, -13, "Zipline snaps", 32), "gear_pad_fire": (pad_fire, -14, "Platform launched", 0), "gear_pad_open": (pad_open, -14, "Boards clap open", 0),
          "gear_pad_crack": (pad_crack, -18, "Platform cracks", 0), "gear_pad_break": (pad_break, -16, "Platform falls apart", 0)}


def write(name, y):
    """In pieces: the encoder falls over a long sound handed to it in one go."""
    y = y.astype(np.float32)
    with sf.SoundFile(os.path.join(ASSETS, "sounds", name + ".ogg"), "w", SR, 1, format="OGG", subtype="VORBIS") as f:
        for i in range(0, len(y), SR):
            f.write(y[i:i + SR])


def save(sounds):
    """Writes them, their names for the subtitles and their lines in sounds.json."""
    table = os.path.join(ASSETS, "sounds.json")
    with open(table, encoding="utf-8", newline="") as f:
        text = f.read()
    have = json.loads(text)
    lang = os.path.join(ASSETS, "lang", "en_us.json")
    names = json.load(open(lang, encoding="utf-8"))
    add = ""
    for name, (make, level, words, far) in sounds.items():
        y = make(rng(name))
        if name in ("gear_hook_reel", "gear_zip_ride"):
            y = limit(y * db(level - loudness(y)), -1.5)          # no fades: it goes round
        else:
            y = finish(y, level)
        write(name, y)
        print("%-16s %.2f s  %6.1f dB  onset %3.0f ms  %s" % (name, len(y) / SR, loudness(y), onset(y), spectrum(y)))
        names["subtitles.nightblock." + name] = words
        if name not in have:
            one = '{"name": "nightblock:%s", "attenuation_distance": %d}' % (name, far) if far else '"nightblock:%s"' % name
            add += ' "%s": {\n  "subtitle": "subtitles.nightblock.%s",\n  "sounds": [\n   %s\n  ]\n },\n' % (name, name, one)
    if add:
        i = text.index("{") + 1
        i = text.index("\n", i) + 1
        text = text[:i] + (add.replace("\n", "\r\n") if "\r\n" in text else add) + text[i:]
        json.loads(text)
        with open(table, "w", encoding="utf-8", newline="") as f:
            f.write(text)
    with open(lang, "w", encoding="utf-8", newline="\n") as f:
        json.dump(names, f, indent=2, ensure_ascii=False)
        f.write("\n")


if __name__ == "__main__":
    save(SOUNDS)
