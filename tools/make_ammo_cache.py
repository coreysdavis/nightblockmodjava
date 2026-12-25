"""The Ammo Cache (0.107.0): an olive army crate with a row of brass rounds stencilled on it, and the same with the lid
up and the rounds standing in it. Run from anywhere: python tools/make_ammo_cache.py"""
import json, os

import make_machines as mm
from make_machines import Machine, SHADE, mul

OUT = mm.OUT
OLIVE, IRON, BRASS, TIP, WHITE = (86, 98, 58), (62, 66, 66), (222, 172, 70), (196, 104, 58), (226, 226, 206)
ROUND = [".t.", "tbt", "bbb", "bbb", "bbb", "kkk"]


def cache(name, opened):
    m = Machine(name, "Ammo Cache", 41, light=13 if opened else 0)
    body = m.part("body", 1, 0, 3, 14, 8, 10)
    m.skin(body, OLIVE, 6)
    for face in ("north", "east", "west", "south"):
        r = body.rect(face)
        k = SHADE[face]
        for x in range(r[2]):
            m.put(r, x, 7, mul(IRON, k)); m.put(r, x, 0, mul(OLIVE, 0.7 * k))
        for x in (0, r[2] - 1):
            m.box(r, x, 0, 1, r[3], mul(IRON, k), 4)
        if face in ("north", "south"):
            for i in range(3):
                m.stamp(r, 2 + i * 4, 1, [row[:3] for row in ROUND], {"t": mul(TIP, k), "b": mul(BRASS, k), "k": mul(IRON, 0.6 * k)})
        else:
            m.box(r, 3, 2, 4, 1, mul(IRON, 1.4 * k), 3)          # the carrying handle
            m.put(r, 3, 3, mul(IRON, k)); m.put(r, 6, 3, mul(IRON, k))
    if opened:
        m.box(body.rect("up"), 1, 1, 12, 8, (30, 32, 22), 2)
        for i in range(5):                                        # rounds standing in the crate, lit
            for j in range(2):
                case = m.part("round%d%d" % (i, j), 2 + i * 2 + (i > 2), 7, 5 + j * 3, 1, 3, 1)
                m.skin(case, BRASS, 6)
                for face in SHADE:
                    r = case.rect(face)
                    if face not in ("up", "down"):
                        m.put(r, 0, 0, TIP)
                    elif face == "up":
                        m.put(r, 0, 0, mul(TIP, 1.2))
    lid = m.part("lid", 1, 8, 3, 14, 2, 10, rot=([8, 8, 13], "x", 45) if opened else None)
    m.skin(lid, mul(OLIVE, 1.12), 6)
    for face in SHADE:
        r = lid.rect(face)
        for x in (0, r[2] - 1):
            m.box(r, x, 0, 1, r[3], mul(IRON, SHADE[face]), 4)
    top = lid.rect("up")
    m.frame(top, 2, 2, 10, 6, WHITE)
    m.box(top, 4, 4, 6, 2, WHITE, 3)
    if not opened:
        for x in (3, 11):
            m.skin(m.part("latch%d" % x, x, 6, 2, 2, 3, 1), IRON, 4)
    m.save()


def write(path, obj, indent=1):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=indent, ensure_ascii=False)
        f.write("\n")


def build():
    cache("ammo_cache", False)
    cache("ammo_cache_open", True)
    for folder in ("blockstates", os.path.join("models", "item")):
        with open(os.path.join(OUT, folder, "mystery_box.json"), encoding="utf-8") as f:
            text = f.read().replace("mystery_box", "ammo_cache")
        write(os.path.join(OUT, folder, "ammo_cache.json"), json.loads(text))
    lang = os.path.join(OUT, "lang", "en_us.json")
    names = json.load(open(lang, encoding="utf-8"))
    names["block.nightblock.ammo_cache"] = "Ammo Cache"
    write(lang, names, 2)
    tag = os.path.join(OUT, "..", "..", "data", "tacz", "tags", "blocks", "interact_key", "whitelist.json")
    t = json.load(open(tag, encoding="utf-8"))
    if "nightblock:ammo_cache" not in t["values"]:
        t["values"].append("nightblock:ammo_cache")
        write(tag, t, 2)


if __name__ == "__main__":
    build()
