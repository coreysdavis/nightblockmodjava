"""
Nightblock's soundtrack: public domain (CC0) pieces from OpenGameArt, chosen by ear by the mod's author.

  python tools/make_music_cast.py <folder with the downloads>            all pieces, music_cast.json, the music keys of sounds.json
  python tools/make_music_cast.py --zones <the ost folder>               only the pieces of ZONES, ONCE and SHOPS, put where their pool says
  python tools/make_music_cast.py --reel out.mp3                         a listening reel of the finished files, with a chapter for each

For each piece: silence cut off both ends, one loudness for all music (the quiet sounds between pieces lower), peaks held
under full scale, a fade where a piece stops dead (so the next can come in over it), the old tags dropped and clean ones
written. music_cast.json tells the game (Soundtrack.java) which piece belongs where, how long it is and who made it.
The downloads are only read. Needs ffmpeg.
"""
import json
import os
import re
import shutil
import subprocess
import sys
from concurrent.futures import ThreadPoolExecutor

import numpy as np

SR = 44100
HERE = os.path.dirname(os.path.abspath(__file__))
ASSETS = os.path.join(HERE, "..", "src", "main", "resources", "assets", "nightblock")
MUSIC, AMBIENT = -14.0, -21.0          # integrated loudness, LUFS: the mod's own two pieces are at -14.2 and -13.2
GAP = 100                              # seconds: the game never plays more of a quiet sound than this (Soundtrack.java)
CEILING = -1.5                         # dB
OGA = "https://opengameart.org/content/"
LOOP = "boss_battle_#2_metal_loop.wav"
# id: (pool, title, author, page, files one after another, how it ends: "" as it is, "fade" when it stops at full strength)
CAST = {
    "warped": ("menu", "Bluelab", "Alexander Ehlers", "free-music-pack", ["Alexander Ehlers - Warped.mp3"], ""),
    "rising_moon": ("day", "Rising Moon", "RandomMind", "fantasy-rising-moon", ["Rising_Moon.mp3"], ""),
    "preparing_for_battle": ("day", "Preparing For Battle", "Juhani Junkala (SubspaceAudio)", "jrpg-pack-5-action", ["Action3 - Preparing For Battle.ogg"], "fade"),
    "not_that_east": ("day", "NotThatEast", "KiluaBoy", "sci-fi-adventure-eastern-quiet-piano-loop", ["NotThatEast.ogg"], "fade"),
    "forgotten_tombs": ("gap", "Forgoten tomb ambience", "kindland", "forgoten-tomb-ambience", ["Forgoten_tombs.mp3"], "fade"),
    "dark_shrine": ("gap", "Dark Shrine Loop", "qubodup", "dark-shrine-loop", ["qubodup-yd-DarkShrineLoop-OpenGameArt.ogg"], ""),
    "dramatic_boss_encounter": ("early", "Dramatic Boss Encounter", "cynicmusic", "dramatic-boss-encounter", ["Heavy Concept A Bass Master.wav"], ""),
    "great_mission": ("early", "Great mission", "Alexander Ehlers", "free-music-pack", ["Alexander Ehlers - Great mission.mp3"], ""),
    "night_prowler": ("late", "Night Prowler", "section31", "night-prowler", ["S31-Night Prowler.ogg"], "fade"),
    "waking_the_devil": ("late", "Waking the devil", "Alexander Ehlers", "free-music-pack", ["Alexander Ehlers - Waking the devil.mp3"], ""),
    "doomed": ("late", "Doomed", "Alexander Ehlers", "free-music-pack", ["Alexander Ehlers - Doomed.mp3"], ""),
    # The opening once, then its loop twice round, joined to the sample: two sounds started by the game would leave a gap.
    "metal": ("boss", "Boss Battle #2 [Symphonic Metal]", "nene", "boss-battle-2-symphonic-metal", ["boss_battle_#2_metal_opening.wav", LOOP, LOOP], "fade"),
    "army_approaching": ("boss", "Army Approaching", "Juhani Junkala (SubspaceAudio)", "jrpg-pack-5-action", ["Action2 - Army Approaching.ogg"], "fade"),
    "haunting_piano": ("cemetery", "Haunting piano", "Emma M. Andersson (Emma_MA)", "haunting-piano", ["haunting piano.mp3"], ""),
    "aquaria": ("sunken_garden", "Aquaria", "cynicmusic", "aquaria", ["TylerSong3_Normal.wav"], "fade"),
}
# The mod's own two, written by make_music.py: part of the same pools, their files left alone.
OWN = {"music_day": ("day", "Lantern Waltz"), "music_night": ("early", "They Are Coming"),
       "music_guardian_tollkeeper": ("guardian_tollkeeper", "The Toll"), "music_guardian_sexton": ("guardian_sexton", "Grave Light"),
       "music_guardian_gardener": ("guardian_gardener", "Root and Rot"),
       "music_guardian_furnace": ("guardian_furnace", "Hammer and Slag"),
       "music_guardian_bellringer": ("guardian_bellringer", "The Last Peal"),
       "music_guardian_warden": ("guardian_warden", "The Long Watch")}

# Pieces written for one zone (or for the worst nights of all of them), in two files: <ost folder>/<folder>/<id>_intro.ogg once, then <id>_loop.ogg over and over
# (IntroLoopStream.java). Taken as they are, not made louder. id: (pool, title, folder)
# The pool is where it plays: a zone's biome for its day ("foundry"), that and _night for its nights ("foundry_night"), that and
# _boss for its nights with a boss or a blood moon ("foundry_boss"), "boss" for those of every zone without its own,
# "hounds" for a pack night in any zone, "menu" for the title screen, "moon" for a moon trial, "coil_1" to "coil_3" for the stages of the Coil's fight, or None: not decided, so it is left out of the
# game (and taken out of it, if it was in). Pieces from CAST in the same pool stay in the files but are not played (Soundtrack.java).
ZONES = {
    "cold_furnace": ("foundry", "Cold Furnace", "foundry"),
    "night_shift": ("foundry_night", "Night Shift", "foundry"),
    "white_heat": ("foundry_boss", "White Heat", "foundry"),
    "pale_ash": ("cemetery", "Pale Ash", "cemetery"),
    "last_rites": ("cemetery_night", "Last Rites", "cemetery"),
    "no_daylight": ("crypt", "No Daylight", "crypt"),
    "bricked_in": ("crypt_night", "Bricked In", "crypt"),
    "milestones": ("old_road", "Milestones", "old_road"),
    "the_toll": ("old_road_night", "The Toll", "old_road"),
    "still_water": ("sunken_garden", "Still Water", "sunken_garden"),
    "pulled_under": ("sunken_garden_night", "Pulled Under", "sunken_garden"),
    "off_the_leash": ("hounds", "Off the Leash", "rounds"),
    "colossus": ("boss", "Colossus", "rounds"),
    "nightblock": ("menu", "Nightblock", "main_menu"),
    "red_ring": ("moon", "Red Ring", "moon"),
    "coil_1_stare": ("coil_1", "The Coil: The Stare", "the_coil"),
    "coil_2_bites": ("coil_2", "The Coil: The Bites", "the_coil"),
    "coil_3_mouth": ("coil_3", "The Coil: The Mouth", "the_coil"),
}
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


def trim(y):
    """Silence off both ends: everything more than 48 dB under the loudest 50 ms."""
    h = SR // 20
    k = np.sqrt(np.add.reduceat((y ** 2).mean(1), np.arange(0, len(y), h)) / h)
    loud = np.flatnonzero(k > k.max() * 10 ** (-48 / 20))
    a, b = max(0, loud[0] * h - h // 2), min(len(y), (loud[-1] + 2) * h)
    return y[a:b].copy(), a / SR, (len(y) - b) / SR


def limit(y, top):
    """Peaks turned down for a moment, both sides together, not cut off."""
    need = np.minimum(1, top / np.maximum(np.abs(y).max(1), 1e-9))
    if need.min() >= 1:
        return y
    w = SR // 400
    from scipy.ndimage import minimum_filter1d, uniform_filter1d
    return y * uniform_filter1d(uniform_filter1d(minimum_filter1d(need, 4 * w + 1), 2 * w + 1), w + 1)[:, None]


def make(folder, name):
    pool, title, author, page, files, end = CAST[name]
    parts = [read(os.path.join(folder, f)) for f in files]
    for a, b in zip(parts, parts[1:]):                                    # no click where one runs into the next: the step slides away in 5 ms
        b[:220] += (a[-1] - b[0]) * np.linspace(1, 0, 220)[:, None]
    y, cut_a, cut_b = trim(np.concatenate(parts))
    if pool == "gap":
        y = y[:GAP * SR]
    a, b = int(0.01 * SR), int((3.0 if end else 0.4) * SR)
    y[:a] *= np.linspace(0, 1, a)[:, None]
    y[-b:] *= (np.cos(np.linspace(0, np.pi, b)) * 0.5 + 0.5)[:, None]
    want = AMBIENT if pool == "gap" else MUSIC
    for _ in range(3):
        y = limit(y * 10 ** ((want - measure(y)[0]) / 20), 10 ** (CEILING / 20))
    out = os.path.join(ASSETS, "sounds", "music", name + ".ogg")
    tags = {"title": title, "artist": author, "license": "CC0 1.0", "comment": OGA + page}
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ac", "2", "-ar", str(SR), "-i", "-", "-map_metadata", "-1", "-fflags", "+bitexact", "-flags:a", "+bitexact",
                    *[x for k, v in tags.items() for x in ("-metadata", k + "=" + v)], "-c:a", "libvorbis", "-q:a", "2", out], check=True, input=y.astype(np.float32).tobytes())
    loud, peak = measure(path=out)
    line = "%-24s %-13s %5.1f s  cut %.1f/%.1f s  %6.1f LUFS  peak %5.1f dB  %5d KB" % (name, pool, len(y) / SR, cut_a, cut_b, loud, peak, os.path.getsize(out) // 1024)
    return line, {"id": "music/" + name, "pool": pool, "title": title, "author": author, "url": OGA + page, "seconds": round(len(y) / SR, 2)}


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
        if pool not in ("menu", "boss", "hounds", "moon", "coil_1", "coil_2", "coil_3") and pool.removesuffix("_night").removesuffix("_boss") not in biomes:
            raise SystemExit("%s: no zone for the pool %s" % (name, pool))
        parts = [os.path.join(folder, sub, name + p) for p in ("_intro.ogg", "_loop.ogg")]
        if shape(parts[0]) != shape(parts[1]) or not shape(parts[0]).startswith("vorbis"):
            raise SystemExit("%s: the two files must both be Ogg Vorbis, of one sample rate and as many channels" % name)
        a, b = read(parts[0]), read(parts[1])
        # The loop follows both the intro and itself: what comes just before it has to be the same music.
        x, y = a[-SR:], b[-SR:]
        off = 10 * np.log10(max(((x - y) ** 2).mean(), 1e-12) / max((y ** 2).mean(), 1e-12))
        if off > -10:
            raise SystemExit("%s: the intro does not end as the loop does (%.0f dB apart): there would be a jump" % (name, off))
        print("%-24s %-16s intro %.2f s, loop %.2f s, their ends %.0f dB apart, loop %.1f LUFS" % (name, pool, len(a) / SR, len(b) / SR, off, measure(b)[0]))
        copies += [(p, os.path.join(ASSETS, "sounds", "music", os.path.basename(p))) for p in parts]
        keys["music_" + name] = "music/%s_intro" % name
        cast.append({"id": "music/" + name, "pool": pool, "title": title, "author": "Nightblock", "url": "", "seconds": round((len(a) + len(b)) / SR, 2),
                     "intro": "music/%s_intro" % name, "loop": "music/%s_loop" % name})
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
    old = json.load(open(os.path.join(ASSETS, "music_cast.json"), encoding="utf-8"))
    out = [n for n in ZONES if "music_" + n not in keys]
    for n in out:
        for p in ("_intro.ogg", "_loop.ogg"):
            if os.path.exists(os.path.join(ASSETS, "sounds", "music", n + p)):
                os.remove(os.path.join(ASSETS, "sounds", "music", n + p))
        print("%-24s left out: no pool yet" % n)
    for a, b in copies:
        shutil.copyfile(a, b)
    write([c for c in old if "loop" not in c and c["id"][6:] not in ONCE and c["id"][6:] not in SHOPS] + cast, keys, ["music_" + n for n in out])


def build(folder):
    os.makedirs(os.path.join(ASSETS, "sounds", "music"), exist_ok=True)
    with ThreadPoolExecutor(5) as pool:
        done = list(pool.map(lambda n: make(folder, n), CAST))
    print("\n".join(d[0] for d in done))
    cast = [{"id": k, "pool": p, "title": title, "author": "Nightblock", "url": "", "seconds": round(length(os.path.join(ASSETS, "sounds", k + ".ogg")), 2)} for k, (p, title) in OWN.items()]
    cast += [d[1] for d in done]
    cast += [c for c in json.load(open(os.path.join(ASSETS, "music_cast.json"), encoding="utf-8")) if "loop" in c or c["id"][6:] in ONCE or c["id"][6:] in SHOPS]      # the zones' own: see zones()
    write(cast, {"music_" + n: "music/" + n for n in CAST})                # keys start with music_: OwnAudio makes no sound folder for those
    size = sum(os.path.getsize(os.path.join(ASSETS, "sounds", "music", n + ".ogg")) for n in CAST)
    print("%d pieces, %.1f minutes, %.1f MB" % (len(CAST), sum(d[1]["seconds"] for d in done) / 60, size / 1e6))


def reel(out):
    """The first 9 seconds of each piece, 13 from its middle, and its last 7 (with the ending as the game will play it)."""
    cast = json.load(open(os.path.join(ASSETS, "music_cast.json"), encoding="utf-8"))
    order = ["menu", "day", "gap", "cemetery", "sunken_garden", "early", "late", "boss"]
    parts, marks, at = [], [], 0.0
    for c in sorted(cast, key=lambda c: order.index(c["pool"])):
        y = read(os.path.join(ASSETS, "sounds", c["id"] + ".ogg"))
        mid = len(y) // 2
        cuts = [y[:9 * SR], y[mid:mid + 13 * SR], y[-7 * SR:]]
        for k, p in enumerate(cuts):
            p = p.copy()
            f = SR // 4
            if k:
                p[:f] *= np.linspace(0, 1, f)[:, None]
            if k < 2:
                p[-f:] *= np.linspace(1, 0, f)[:, None]
            cuts[k] = p
        seg = np.concatenate(cuts + [np.zeros((SR, 2))])
        marks.append((at, at + len(seg) / SR, "%s: %s - %s" % (c["pool"], c["title"], c["author"])))
        print("%d:%02d  %s" % (at // 60, at % 60, marks[-1][2]))
        parts.append(seg)
        at += len(seg) / SR
    meta = out + ".txt"
    with open(meta, "w", encoding="utf-8") as f:
        f.write(";FFMETADATA1\ntitle=Nightblock music cast\n")
        for a, b, name in marks:
            f.write("[CHAPTER]\nTIMEBASE=1/1000\nSTART=%d\nEND=%d\ntitle=%s\n" % (a * 1000, b * 1000, name.replace("#", "\\#").replace("=", "\\=")))
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "f32le", "-ac", "2", "-ar", str(SR), "-i", "-", "-i", meta, "-map", "0:a", "-map_metadata", "1", "-map_chapters", "1",
                    "-b:a", "192k", out], check=True, input=np.concatenate(parts).astype(np.float32).tobytes())
    os.remove(meta)


if __name__ == "__main__":
    if sys.argv[1] == "--reel":
        reel(sys.argv[2])
    elif sys.argv[1] == "--zones":
        zones(sys.argv[2])
    else:
        build(sys.argv[1])
