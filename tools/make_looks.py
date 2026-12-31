"""What prestige earns (0.142.0): hats, capes, and the little flasks that stand for footstep trails and weapon glows. All
boxes and paint of our own, nothing from vanilla or anyone's pack.

A hat is drawn with the top of the head at y = 8 and the head around x = z = 8 (4..12), facing north. A cape hangs from
y = 8 down, its inner side at z = 8.

Run from the project folder:  python tools/make_looks.py
"""
import json, os

import make_machines as mm
from make_machines import SHADE, mul, mix
from make_gear import picture, box, write

OUT = mm.OUT
GOLD, WAX, FLAME, STRAW, WHITE = (222, 176, 78), (236, 226, 200), (255, 214, 110), (206, 170, 92), (240, 236, 226)
RED, BEAK, BAT, PINK, MOON = (200, 48, 44), (240, 160, 48), (58, 46, 66), (196, 122, 142), (250, 238, 184)


def hen(m, o=(0, 0, 0)):
    for n, (x, z, w, d) in enumerate(((3, 3, 10, 2), (3, 11, 10, 2), (3, 5, 2, 6), (11, 5, 2, 6))):
        p = box(m, "nest%d" % n, x, 7.6, z, w, 2, d, STRAW, 18)
    box(m, "bed", 5, 7.8, 5, 6, 1, 6, mul(STRAW, 0.8), 16)
    box(m, "body", 5, 8.6, 5, 6, 4, 7, WHITE, 6)
    box(m, "wing_l", 4, 9.6, 6, 1, 3, 5, mul(WHITE, 0.9), 8)
    box(m, "wing_r", 11, 9.6, 6, 1, 3, 5, mul(WHITE, 0.9), 8)
    box(m, "tail", 6, 11.6, 11, 4, 3, 2, mul(WHITE, 0.92), 8, ([8, 12, 11], "x", -22.5))
    h = box(m, "head", 6, 11.6, 3, 4, 5, 3, WHITE, 5)
    for f, u in (("east", 1), ("west", 1)):
        m.put(h.rect(f), u, 1, (24, 20, 26))
        m.put(h.rect(f), u, 2, (24, 20, 26))
    m.put(h.rect("north"), 0, 1, (24, 20, 26))
    m.put(h.rect("north"), 3, 1, (24, 20, 26))
    box(m, "beak", 7, 13.4, 1.4, 2, 1, 2, BEAK, 4)
    box(m, "wattle", 7.5, 11.8, 2.4, 1, 2, 1, RED, 6)
    box(m, "comb", 7.5, 16.4, 3, 1, 2, 3, RED, 8)


def candles(m, o=(0, 0, 0)):
    dark = (92, 66, 40)
    for n, (x, z, w, d) in enumerate(((3, 3, 10, 1), (3, 12, 10, 1), (3, 4, 1, 8), (12, 4, 1, 8))):
        p = box(m, "ring%d" % n, x, 5.6, z, w, 2, d, GOLD, 8)
        for f in ("north", "south", "east", "west"):
            r = p.rect(f)
            for i in range(1, r[2], 3):
                m.put(r, i, 1, (150, 40, 60))
    for n, (x, z, t) in enumerate(CANDLES):
        box(m, "cup%d" % n, x - 1, 7.6, z - 1, 2, 1, 2, dark, 6)
        box(m, "wax%d" % n, x - 0.5, 8.6, z - 0.5, 1, t, 1, WAX, 6)
        p = box(m, "lit%d" % n, x - 0.5, 8.6 + t, z - 0.5, 1, 2, 1, FLAME, 0)
        for f in SHADE:
            m.fill(p.rect(f), FLAME, 0)
            m.put(p.rect(f), 0, 0, (255, 246, 206))


CANDLES = ((8, 3.5, 4), (3.5, 6, 3), (12.5, 6, 3), (4.5, 12, 2), (11.5, 12, 2))


def ears(m, o=(0, 0, 0)):
    box(m, "band", 3.5, 7.4, 6.5, 9, 1, 2, mul(BAT, 0.7), 4)
    box(m, "side_l", 3.4, 3.2, 6.5, 1, 4, 2, mul(BAT, 0.7), 4)
    box(m, "side_r", 11.6, 3.2, 6.5, 1, 4, 2, mul(BAT, 0.7), 4)
    for s, x, a in (("l", 3, 22.5), ("r", 9, -22.5)):
        at = ([x + 2, 8, 7.5], "z", a)
        for k, (dx, y, w, h) in enumerate(((0, 8, 4, 3), (0.5, 11, 3, 2), (1, 13, 2, 2), (1.5, 15, 1, 1))):
            p = box(m, "ear_%s%d" % (s, k), x + dx, y, 7, w, h, 1, BAT, 6, at)
            if w > 1:
                r = p.rect("north")
                for i in range(1, max(2, w - 1)):
                    for j in range(h):
                        m.put(r, i, j, mul(PINK, 0.8 + 0.1 * j))


def moon(m, o=(0, 0, 0)):
    """A crescent, open to the right, floating well clear of the head."""
    for n, (x, y, w, h) in enumerate(((7, 13, 4, 1), (5, 14, 4, 1), (4, 15, 3, 1), (4, 16, 2, 4), (4, 20, 3, 1), (5, 21, 4, 1), (7, 22, 4, 1))):
        p = m.part("lit%d" % n, x, y, 7, w, h, 2)
        for f in SHADE:
            m.fill(p.rect(f), mul(MOON, 0.86 + 0.14 * SHADE[f] / 1.12), 7)
        if n == 3:
            m.put(p.rect("north"), 1, 1, mul(MOON, 0.72))
            m.put(p.rect("south"), 0, 2, mul(MOON, 0.72))


def cloth(m, paint):
    p = m.part("cloth", 3, -8, 8, 10, 16, 1)
    for f in SHADE:
        r = p.rect(f)
        for y in range(r[3]):
            for x in range(r[2]):
                m.put(r, x, y, paint(f, x, y))
    for s in (3, 11):
        box(m, "clasp%d" % s, s, 7, 7.4, 2, 2, 2, GOLD, 5)


STARS = {(2, 2): 1, (7, 1): 1, (5, 4): 2, (1, 6): 1, (8, 6): 1, (3, 8): 1, (6, 9): 2, (8, 11): 1, (1, 11): 2, (4, 12): 1, (7, 13): 1}


def sky(m, o=(0, 0, 0)):
    def paint(f, x, y):
        c = mix((24, 22, 58), (74, 40, 112), y / 15)
        if f in ("north", "south"):
            if y == 15 or x in (0, 9):
                return mul(GOLD, 0.85)
            if (x, y) in STARS:
                return (255, 250, 220) if STARS[(x, y)] == 1 else (170, 220, 255)
        return c
    cloth(m, paint)


def ember(m, o=(0, 0, 0)):
    def paint(f, x, y):
        c = mul((52, 44, 46), 0.85 + 0.3 * ((x * 7 + y * 5) % 5) / 5)
        edge = 10 + (0, 2, 1, 3, 1, 2, 0, 3, 2, 1)[x % 10]
        if f in ("north", "south", "east", "west") and y >= edge:
            c = mix((150, 34, 20), (255, 176, 60), min(1, (y - edge) / 4))
        elif y > 5 and (x * 13 + y * 7) % 17 == 0:
            c = (226, 96, 34)
        return c
    cloth(m, paint)


def wing(m, side, z=8.0):
    """One moth wing, spread to +x (side 1) or -x: an upper and a lower part cut to shape, a big eye spot on the upper."""
    tan, brown, cream = (196, 158, 112), (112, 78, 56), (238, 220, 184)
    for name, y, w, h, cut in (("upper", 1, 12, 10, lambda x, y: y < (x * 0.25 if x < 9 else 2 + (x - 9)) or y > 9 - max(0, x - 7) * 0.8),
                               ("lower", -7, 8, 9, lambda x, y: x + max(0, y - 4) * 1.1 > 8.5)):
        p = m.part(name, 8 if side > 0 else 8 - w, y, z, w, h, 1)
        z += 0.2
        for f in ("north", "south"):
            r = p.rect(f)
            for yy in range(h):
                for xx in range(w):
                    # xx from the spine out
                    if cut(xx, yy):
                        continue
                    u = xx if (f == "south") == (side > 0) else w - 1 - xx
                    edge = cut(xx + 1, yy) or cut(xx, yy + 1) or cut(xx, yy - 1) or xx == w - 1 or yy in (0, h - 1)
                    c = brown if edge else mix(tan, cream, 0.5 if (xx + yy) % 5 == 0 else 0.12 * (xx % 3))
                    if name == "upper":
                        d = ((xx - 6) ** 2 + (yy - 5) ** 2) ** 0.5
                        c = (28, 22, 34) if d < 1.2 else (120, 214, 220) if d < 2.1 else brown if d < 2.9 else c
                    m.put(r, u, yy, mul(c, SHADE[f] * (1 if f == "north" else 1.3)))


def moth(m, o=(0, 0, 0)):
    # The picture for the shrine: both wings, flat.
    wing(m, 1)
    wing(m, -1)


def flask(c):
    def make(m, o=(0, 0, 0)):
        p = m.part("lit", 5, 2, 5, 6, 6, 6)
        for f in SHADE:
            r = p.rect(f)
            for y in range(r[3]):
                for x in range(r[2]):
                    k = 0.62 + 0.5 * ((x * 5 + y * 3) % 7 == 0) + 0.06 * y
                    m.put(r, x, y, mix(mul(c, k), (255, 255, 255), 0.5 if (x, y) in ((1, 1), (1, 2), (2, 1)) else 0))
        box(m, "foot", 4.5, 1, 4.5, 7, 1, 7, (84, 74, 92), 4)
        box(m, "neck", 6.5, 8, 6.5, 3, 2, 3, mix(c, (220, 230, 240), 0.6), 4)
        box(m, "cork", 6, 10, 6, 4, 2, 4, (150, 108, 66), 8)
    return make


def doll(coat, legs, sleeve, foot, hood=None, mark=None, extra=None):
    """An outfit for the list: on a little wooden doll."""
    def make(m, o=(0, 0, 0)):
        wood = (206, 172, 128)
        box(m, "head", 5.5, 10, 5.5, 5, 5, 5, wood, 4)
        b = box(m, "body", 5, 4, 6, 6, 6, 4, coat, 6)
        for n, x in (("l", 3), ("r", 11)):
            box(m, "arm_" + n, x, 6, 6.5, 2, 4, 3, sleeve, 6)
            box(m, "hand_" + n, x, 5, 6.5, 2, 1, 3, wood, 4)
        for n, x in (("l", 5), ("r", 8)):
            box(m, "leg_" + n, x, 1, 6.5, 3, 3, 3, legs, 6)
            box(m, "foot_" + n, x, 0, 6, 3, 1, 4, foot, 6)
        if hood in ("pumpkin", "dragon", "skull", "knight"):
            box(m, "cap", 5, 14, 5, 6, 2, 6, coat, 8)
            for n, (x, z, w, d) in enumerate(((5, 10, 6, 1), (4.8, 5, 1, 6), (10.2, 5, 1, 6))):
                box(m, "helm%d" % n, x, 10, z, w, 4, d, coat, 8)
        if hood == "pumpkin":
            box(m, "stem", 7.5, 16, 7.5, 1, 2, 1, (74, 112, 48), 5)
        if hood == "dragon":
            box(m, "snout", 6, 14, 3, 4, 2, 2, (246, 214, 138), 5)
            for n, x in (("l", 5), ("r", 10)):
                box(m, "horn_" + n, x, 16, 8, 1, 2, 1, (240, 226, 192), 5)
            for n, x in (("l", 0), ("r", 11)):
                box(m, "wing_" + n, x, 6, 10, 5, 5, 1, (255, 158, 60), 8)
            box(m, "tail", 7, 2, 10, 2, 2, 5, coat, 8)
        if hood == "skull":
            k = box(m, "skull", 5, 15, 4, 6, 3, 6, (236, 232, 212), 6)
            for x in (1, 4):
                m.put(k.rect("north"), x, 1, (26, 24, 34))
        if hood == "knight":
            box(m, "lit_comb", 7.5, 16, 5, 1, 1, 6, (96, 178, 255), 5)
            box(m, "cape", 4, 2, 10, 4, 8, 1, (44, 52, 104), 8)
        if hood == "fairy":
            for n, x in (("l", 0), ("r", 9)):
                box(m, "wing_" + n, x, 6, 10, 7, 7, 1, (150, 216, 172), 8)
                box(m, "low_" + n, x + (3 if n == "l" else 0), 1, 10, 4, 5, 1, (214, 244, 206), 8)
            for n, x in (("l", 5.5), ("r", 9.5)):
                box(m, "feeler_" + n, x, 15, 6, 1, 3, 1, (255, 214, 112), 5)
            box(m, "ruff", 4.5, 9, 5.5, 7, 1, 5, (250, 242, 220), 6)
        if hood == "wolf":
            for n, x in (("l", 5.5), ("r", 8.5)):
                box(m, "ear_" + n, x, 15, 7.5, 2, 2, 1, sleeve, 8)
            box(m, "tail", 7, 3, 10, 2, 2, 4, sleeve, 8, ([8, 4, 10], "x", 22.5))
        for x, y, c in mark or ():
            m.put(b.rect("north"), x, y, c)
        if extra:
            extra(m)
    return make


# What the outfits of 0.188.0 add to their dolls.
def brim_hat(m):
    box(m, "brim", 3.5, 15, 3.5, 9, 1, 9, (44, 40, 42), 6)
    box(m, "crown", 5.5, 16, 5.5, 5, 2, 5, (44, 40, 42), 6)
    box(m, "band", 5.4, 16, 5.4, 5, 1, 5, (96, 70, 44), 4)


def pointed_hat(m):
    box(m, "brim", 4, 15, 4, 8, 1, 8, (36, 32, 84), 6)
    for n, (a, w) in enumerate(((5.5, 5), (6.5, 3), (7.5, 1))):
        box(m, "cone%d" % n, a, 16 + 2 * n, a, w, 2, w, mix((36, 32, 84), (92, 50, 134), n / 3), 6)
    box(m, "lit_star", 7.5, 22, 7.5, 1, 1, 1, (255, 226, 120), 0)


def pumpkin_face(m):
    f = box(m, "face", 5, 10, 4.6, 6, 4, 1, (232, 124, 34), 8)
    for x, y in ((1, 1), (4, 1), (1, 3), (2, 3), (3, 3), (4, 3)):
        m.put(f.rect("north"), x, y, (255, 196, 70))


def wolf_snout(m):
    s = box(m, "snout", 6.5, 14, 3, 3, 2, 3, (78, 66, 60), 6)
    m.put(s.rect("north"), 1, 0, (26, 22, 24))
    for x in (0, 2):
        m.put(s.rect("north"), x, 1, (244, 240, 228))


STAR, FIRE, BRASS = (255, 246, 206), (255, 206, 90), (214, 166, 74)
OUTFITS = [("gravekeeper", "Gravekeeper's Coat", doll((66, 76, 84), (66, 76, 84), (58, 66, 72), (92, 62, 40), None, [(x, 4, (110, 74, 46)) for x in range(6)] + [(2, 1, BRASS), (2, 3, BRASS), (4, 4, FIRE), (4, 5, FIRE)], brim_hat), 0.95),
           ("stargazer", "Stargazer Robe", doll((44, 38, 100), (92, 50, 134), (44, 38, 100), (222, 176, 78), None, [(x, 4, GOLD) for x in range(6)] + [(1, 1, STAR), (4, 0, STAR), (3, 2, STAR)], pointed_hat), 0.85),
           ("pumpkin", "Pumpkin Knight", doll((232, 124, 34), (232, 124, 34), (232, 124, 34), (178, 78, 20), "pumpkin", [(1, 1, FIRE), (4, 1, FIRE)] + [(x, 3, FIRE) for x in range(1, 5)], pumpkin_face), 1.0),
           ("werewolf", "Little Werewolf", doll((78, 66, 60), (78, 66, 60), (78, 66, 60), (128, 112, 98), "wolf", [(x, y, (176, 160, 140)) for x in (2, 3) for y in range(1, 5)], wolf_snout), 1.0),
           ("dragon", "Little Dragon", doll((62, 150, 104), (62, 150, 104), (62, 150, 104), (34, 98, 82), "dragon", [(x, y, FIRE if y % 2 else (246, 214, 138)) for x in range(1, 5) for y in range(1, 6)]), 0.95),
           ("skeleton", "Skeleton Pajamas", doll((44, 42, 58), (44, 42, 58), (44, 42, 58), (62, 60, 80), "skull", [(x, y, (236, 232, 212)) for y in (0, 2, 4) for x in range(1, 5)]), 0.95),
           ("fairy", "Moth Fairy", doll((206, 110, 156), (236, 222, 240), (206, 172, 128), (250, 242, 220), "fairy", [(2, 1, FIRE), (3, 1, FIRE)]), 0.9),
           ("knight", "Night Knight", doll((50, 54, 72), (50, 54, 72), (50, 54, 72), (34, 34, 44), "knight", [(3, 1, (96, 178, 255)), (2, 2, (96, 178, 255)), (2, 3, (96, 178, 255)), (3, 4, (96, 178, 255))]), 1.0)]


LOOKS = [("hen", "Broody Hen", hen, 0.95), ("candles", "Candle Crown", candles, 0.95), ("ears", "Bat Ears", ears, 0.95), ("moon", "Little Moon", moon, 0.9),
         ("sky", "Night Sky Cape", sky, 0.85), ("ember", "Ember Cape", ember, 0.85), ("moth", "Moth Wings", moth, 0.72),
         ("stardust", "Stardust", flask((250, 206, 92)), 1.05), ("petals", "Petals", flask((250, 160, 196)), 1.05), ("notes", "Little Tunes", flask((96, 200, 120)), 1.05), ("sparks", "Sparks", flask((250, 120, 50)), 1.05),
         ("ghostlight", "Ghostlight", flask((124, 255, 176)), 1.05), ("emberlight", "Emberlight", flask((255, 138, 60)), 1.05), ("starlight", "Starlight", flask((180, 140, 255)), 1.05)] + OUTFITS


def finish(name, gui=None, flat=False):
    """Parts called lit... shine by themselves; the shrine shows capes from behind."""
    f = os.path.join(OUT, "models", "block", name + ".json")
    d = json.load(open(f, encoding="utf-8"))
    for e in d["elements"]:
        if e.get("name", "").startswith("lit"):
            e["forge_data"] = {"block_light": 15, "sky_light": 15}
            e["shade"] = False
    write(f, d)
    f = os.path.join(OUT, "models", "item", name + ".json")
    d = json.load(open(f, encoding="utf-8"))
    if gui:
        d["display"]["gui"].update(gui)
    write(f, d)


if __name__ == "__main__":
    for n, (id, title, make, size) in enumerate(LOOKS):
        picture("look_" + id, title, make, 160 + n, size)
        gui = {"rotation": [12, 200, 0]} if id in ("sky", "ember", "moth") else {"rotation": [14, 156, 0], "translation": [0, -3.5 if id != "moon" else -7, 0]} if n < 4 else None
        if id in ("sky", "ember"):
            gui["translation"] = [0, 5.5, 0]
        if id == "moth":
            gui["translation"] = [0, 3.5, 0]
        finish("look_" + id, gui)
    for s, k in (("wing_l", 1), ("wing_r", -1)):
        picture("look_" + s, "Moth Wing", lambda m, o=(0, 0, 0), k=k: wing(m, k), 180, 0.8)
    lang = os.path.join(OUT, "lang", "en_us.json")
    names = json.load(open(lang, encoding="utf-8"))
    names.update({"item.nightblock.look_" + id: title for id, title, _, _ in LOOKS})
    write(lang, names, 2)
