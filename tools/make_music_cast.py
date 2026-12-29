"""
Nightblock's soundtrack: the pieces written for it, in the ost folder, and nothing else (0.179.0).

  python tools/make_music_cast.py <the ost folder>       the pieces of ZONES, ONCE and SHOPS, put where their pool says

The files are taken as they are. music_cast.json tells the game (Soundtrack.java) which piece belongs where and how long it
is; the music keys of sounds.json are written too, and those of pieces no longer in a table are taken out, files and all.
Needs ffmpeg.
"""
import json
import os
import re
import shutil
import subprocess
import sys

import numpy as np

SR = 44100
HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "..", "src", "main", "resources", "assets", "nightblock")
# Pieces written for one zone (or for the worst nights of all of them), in two files: <ost folder>/<folder>/<id>_intro.ogg once, then <id>_loop.ogg over and over
# (IntroLoopStream.java). Taken as they are, not made louder. id: (pool, title, folder)
# The pool is where it plays: a zone's biome for its day ("foundry"), that and _night for its nights ("foundry_night"), that and
# _boss for its nights with a boss or a blood moon ("foundry_boss"), "boss" for those of every zone without its own,
# "hounds" for a pack night in any zone, "menu" for the title screen, "moon" for a moon trial, "coil_1" to "coil_3" for the stages of the Coil's fight, or None: not decided, so it is left out of the
# game (and taken out of it, if it was in). Outside the zones: "day", "early" (the first nights) and "late" (after musicEarlyNights). A guardian's
# fight: "guardian_" and its name. Several pools: one piece in several places, for as long as those have none of their own.
ZONES = {
    "cold_furnace": ("foundry", "Cold Furnace", "foundry"),
    "night_shift": (("foundry_night", "early"), "Night Shift", "foundry"),
    "white_heat": (("foundry_boss", "guardian_furnace"), "White Heat", "foundry"),
    "pale_ash": ("cemetery", "Pale Ash", "cemetery"),
    "last_rites": (("cemetery_night", "late"), "Last Rites", "cemetery"),
    "no_daylight": ("crypt", "No Daylight", "crypt"),
    "bricked_in": (("crypt_night", "late"), "Bricked In", "crypt"),
    "milestones": ("old_road", "Milestones", "old_road"),
    "the_toll": ("old_road_night", "The Toll", "old_road"),
    "still_water": ("sunken_garden", "Still Water", "sunken_garden"),
    "pulled_under": ("sunken_garden_night", "Pulled Under", "sunken_garden"),
    "off_the_leash": ("hounds", "Off the Leash", "rounds"),
    "colossus": (("boss", "guardian_tollkeeper", "guardian_sexton", "guardian_gardener", "guardian_bellringer", "guardian_warden"), "Colossus", "rounds"),
    "nightblock": (("menu", "day"), "Nightblock", "main_menu"),
    "red_ring": ("moon", "Red Ring", "moon"),
    "coil_1_stare": ("coil_1", "The Coil: The Stare", "the_coil"),
    "coil_2_bites": ("coil_2", "The Coil: The Bites", "the_coil"),
    "coil_3_mouth": ("coil_3", "The Coil: The Mouth", "the_coil"),
}
PLACES = {"menu", "day", "early", "late", "boss", "hounds", "moon", "coil_1", "coil_2", "coil_3",
          "guardian_tollkeeper", "guardian_sexton", "guardian_gardener", "guardian_furnace", "guardian_bellringer", "guardian_warden"}
# Pieces of the same kind in one file, <ost folder>/<folder>/<id>.ogg, that play once and do not repeat.
ONCE = {
    "lights_out": ("game_over", "Lights Out", "game_over"),               # a run is lost
    "coil_4_slain": ("coil_slain", "The Coil: Slain", "the_coil"),        # a run is won over the Coil
}
# The shops' tunes, one file each that goes round by itself, in one channel: they are heard from where the shop is (ShopMusic.java).
SHOPS = {
    "everything_must_go": "Everything Must Go",
    "last_customer": "Last Customer",
    "fresh_today": "Fresh Today",
}
CARRY = 16                             # blocks: how far a shop's tune is heard (ShopMusic.java)


def read(path):
    raw = subprocess.run(["ffmpeg", "-v", "error", "-i", path, "-map", "0:a:0", "-f", "f32le", "-ac", "2", "-ar", str(SR), "-"], check=True, capture_output=True).stdout
    return np.frombuffer(raw, np.float32).reshape(-1, 2).astype(np.float64)


def measure(y=None, path=None):
    """(integrated loudness in LUFS, true peak in dB)."""
    src = ["-i", path] if path else ["-f", "f32le", "-ac", "2", "-ar", str(SR), "-i", "-"]
    err = subprocess.run(["ffmpeg", "-hide_banner", "-nostats", *src, "-af", "ebur128=peak=true:framelog=quiet", "-f", "null", "-"], check=True, capture_output=True,
                         input=None if path else y.astype(np.float32).tobytes()).stderr.decode(errors="replace")
    tail = err[err.rindex("Summary:"):]
    return float(tail.split("I:")[1].split()[0]), float(tail.split("Peak:")[1].split()[0])


def length(path):
    return float(subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", path], check=True, capture_output=True).stdout)


def write(cast, keys, gone=()):
    """music_cast.json, and the music keys of sounds.json (key: file), without those in gone."""
    with open(os.path.join(ASSETS, "music_cast.json"), "w", encoding="utf-8", newline="\n") as f:
        f.write("[\n" + ",\n".join(" " + json.dumps(c, ensure_ascii=False) for c in cast) + "\n]\n")
    path = os.path.join(ASSETS, "sounds.json")
    text = open(path, encoding="utf-8").read()
    index = json.loads(text)
    want = {key: {"sounds": [{"name": "nightblock:" + file, "stream": True, **({"attenuation_distance": CARRY} if key[6:] in SHOPS else {})}]} for key, file in keys.items()}
    for key in [*gone, *want]:                                             # only these lines change: the rest of the file is as other scripts and hands left it
        if key in index and index[key] != want.get(key):
            text, n = re.subn(r',\n "%s": \{\n.*?\n \}' % re.escape(key), "", text, flags=re.S)
            assert n == 1, key
            del index[key]
        if key in want and key not in index:
            end = text.rindex("\n}")
            text = text[:end] + ',\n "%s": ' % key + json.dumps(want[key], indent=1).replace("\n", "\n ") + text[end:]
    assert {k: v for k, v in json.loads(text).items() if k in want} == want
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        f.write(text)


def shape(path):
    """(codec, sample rate, channels)"""
    return subprocess.run(["ffprobe", "-v", "error", "-select_streams", "a:0", "-show_entries", "stream=codec_name,sample_rate,channels", "-of", "csv=p=0", path],
                          check=True, capture_output=True, text=True).stdout.strip()


def zones(folder):
    """The pieces of ZONES into the game (or out of it), their files copied as they are."""
    biomes = {f[:-5] for f in os.listdir(os.path.join(ASSETS, "..", "..", "data", "nightblock", "worldgen", "biome"))}
    cast, copies, keys = [], [], {}
    for name, (pool, title, sub) in ZONES.items():                         # everything is checked before anything is written
        if pool is None:
            continue
        pools = (pool,) if isinstance(pool, str) else pool
        for p in pools:
            if p not in PLACES and p.removesuffix("_night").removesuffix("_boss") not in biomes:
                raise SystemExit("%s: no zone for the pool %s" % (name, p))
        parts = [os.path.join(folder, sub, name + p) for p in ("_intro.ogg", "_loop.ogg")]
        if shape(parts[0]) != shape(parts[1]) or not shape(parts[0]).startswith("vorbis"):
            raise SystemExit("%s: the two files must both be Ogg Vorbis, of one sample rate and as many channels" % name)
        a, b = read(parts[0]), read(parts[1])
        # The loop follows both the intro and itself: what comes just before it has to be the same music.
        x, y = a[-SR:], b[-SR:]
        off = 10 * np.log10(max(((x - y) ** 2).mean(), 1e-12) / max((y ** 2).mean(), 1e-12))
        if off > -10:
            raise SystemExit("%s: the intro does not end as the loop does (%.0f dB apart): there would be a jump" % (name, off))
        print("%-24s %-16s intro %.2f s, loop %.2f s, their ends %.0f dB apart, loop %.1f LUFS" % (name, pools[0], len(a) / SR, len(b) / SR, off, measure(b)[0]))
        copies += [(p, os.path.join(ASSETS, "sounds", "music", os.path.basename(p))) for p in parts]
        keys["music_" + name] = "music/%s_intro" % name
        cast += [{"id": "music/" + name, "pool": p, "title": title, "author": "Nightblock", "url": "", "seconds": round((len(a) + len(b)) / SR, 2),
                  "intro": "music/%s_intro" % name, "loop": "music/%s_loop" % name} for p in pools]
    for name, (pool, title, sub) in {**ONCE, **{n: ("shop", t, "shops") for n, t in SHOPS.items()}}.items():
        p = os.path.join(folder, sub, name + ".ogg")
        if not shape(p).startswith("vorbis"):
            raise SystemExit("%s: not Ogg Vorbis" % name)
        if name in SHOPS and not shape(p).endswith(",1"):
            raise SystemExit("%s: a shop's tune has to be mono, or it does not come from the shop" % name)
        print("%-24s %-16s one file, %.2f s, %.1f LUFS" % (name, pool, length(p), measure(path=p)[0]))
        copies.append((p, os.path.join(ASSETS, "sounds", "music", name + ".ogg")))
        keys["music_" + name] = "music/" + name
        cast.append({"id": "music/" + name, "pool": pool, "title": title, "author": "Nightblock", "url": "", "seconds": round(length(p), 2)})
    for a, b in copies:
        shutil.copyfile(a, b)
    keep, music = {os.path.basename(b) for _, b in copies}, os.path.join(ASSETS, "sounds", "music")
    for f in sorted(set(os.listdir(music)) - keep):
        os.remove(os.path.join(music, f))
        print("%-24s no longer in a table: deleted" % f)
    index = json.load(open(os.path.join(ASSETS, "sounds.json"), encoding="utf-8"))
    write(cast, keys, [k for k in index if k.startswith("music_") and k not in keys])


if __name__ == "__main__":
    zones(sys.argv[1])
