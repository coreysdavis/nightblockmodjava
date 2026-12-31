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


# ------------------------------------------------------------------ hats of 0.188.0, over the face as well

def painted(m, name, x, y, z, w, h, d, fn, rot=None):
    """A box painted pixel by pixel: fn(face, x, y, w, h) -> colour (faces north east south west up down)."""
    p = m.part(name, x, y, z, w, h, d, rot)
    for f in SHADE:
        r = p.rect(f)
        for j in range(r[3]):
            for i in range(r[2]):
                c = fn(f, i, j, r[2], r[3])
                if c:
                    m.put(r, i, j, mul(c, SHADE[f] / 1.12))
    return p


def rnd2(*a):
    n = 11
    for v in a:
        n = (n * 31 + int(v) * 7919 + 13) & 0xFFFFFF
        n ^= n >> 7
    return (n % 1000) / 1000


def weave(c, seed=0):
    return lambda f, x, y, w, h: mul(mix(c, (96, 74, 46), 0.35 if rnd2(x, y, seed) > 0.85 else 0), 1.06 if (x + y) % 2 == 0 else 0.92)


def sack_mask(m, o=(0, 0, 0)):
    SACK = (150, 122, 80)
    hole = {(2, 3), (2, 4), (3, 3), (3, 4), (6, 3), (6, 4), (7, 3), (7, 4)}
    painted(m, "sack", 3.5, -0.5, 3.5, 9, 9, 9, lambda f, x, y, w, h: (20, 14, 12) if f == "north" and (x, y) in hole else
            (110, 30, 24) if f == "north" and y == 7 and 2 <= x <= 6 and rnd2(x, 4) < 0.6 else weave(SACK)(f, x, y, w, h))
    painted(m, "tie", 3.0, 0.2, 3.0, 10, 1, 10, lambda f, x, y, w, h: None if f in ("up", "down") else mul((176, 146, 92), 1.08 if (x + y) % 2 else 0.86))
    painted(m, "knot", 7, 1.5, 1.5, 2, 2, 2, lambda f, x, y, w, h: (176, 146, 92))
    painted(m, "top", 6.5, 8.5, 6.5, 3, 2, 3, weave(SACK, 3))


def porcelain(m, o=(0, 0, 0)):
    WHITE, CRACK = (236, 230, 216), (120, 108, 100)
    crack = {(3, 0), (3, 1), (4, 1), (4, 2), (3, 3), (4, 4), (5, 4), (5, 5), (4, 6)}
    def face(f, x, y, w, h):
        if f != "north":
            return mul(WHITE, 0.85)
        if (x, y) in crack:
            return CRACK
        if y == 2 and x in (1, 2, 5, 6) or y == 3 and x in (1, 5):
            return (18, 14, 14)                                          # eyes
        if y == 3 and x in (0, 6):
            return (220, 150, 150)                                       # painted cheeks
        if y == 5 and 2 <= x <= 5 or y == 4 and x in (1, 6):
            return (150, 30, 40)                                         # a red smile
        return mul(WHITE, 0.96 + 0.06 * rnd2(x, y))
    painted(m, "mask", 4.5, 0.5, 3.0, 7, 7, 1, face)
    painted(m, "ribbon_l", 3.4, 4, 3.6, 1, 1, 8, lambda *a: (40, 30, 34))
    painted(m, "ribbon_r", 11.6, 4, 3.6, 1, 1, 8, lambda *a: (40, 30, 34))


def deer_skull(m, o=(0, 0, 0)):
    BONE, DARK, ANTLER = (224, 214, 190), (40, 34, 30), (176, 150, 112)
    bone = lambda seed: lambda f, x, y, w, h: mul(BONE, 0.9 + 0.12 * rnd2(x, y, seed))
    painted(m, "cranium", 4.5, 7.5, 4.5, 7, 3, 7, lambda f, x, y, w, h: DARK if f == "north" and y == 2 and x in (1, 2, 4, 5) else bone(1)(f, x, y, w, h))
    painted(m, "snout", 6, 6.5, 0.5, 4, 3, 5, lambda f, x, y, w, h: DARK if f == "north" and y == 0 and x in (1, 2) else DARK if f == "down" and rnd2(x, y) < 0.3 else bone(2)(f, x, y, w, h))
    painted(m, "jaw_teeth", 6.5, 6, 0.8, 3, 1, 3, lambda f, x, y, w, h: (200, 190, 160) if x % 2 == 0 else DARK)
    for side, x0, a in (("l", 4, 22.5), ("r", 11, -22.5)):
        at = ([x0 + 0.5, 10, 7], "z", a)
        painted(m, "beam_" + side, x0, 10, 6.5, 1, 8, 1, lambda f, x, y, w, h: mul(ANTLER, 0.85 + 0.2 * rnd2(x, y, 3)), at)
        out = -1 if side == "l" else 1
        for k, (dy, l) in enumerate(((12, 3), (15, 3), (17.5, 2))):
            painted(m, "tine_%s%d" % (side, k), x0 - l if out < 0 else x0 + 1, dy, 6.5, l, 1, 1,
                    lambda f, x, y, w, h: mul(ANTLER, 0.9 + 0.15 * rnd2(x, y, k)), at)
        painted(m, "fore_" + side, x0, 12.5, 4.5, 1, 1, 2, lambda f, x, y, w, h: mul(ANTLER, 0.95), at)


def gas_mask(m, o=(0, 0, 0)):
    RUBBER, RUST, GLASS = (52, 54, 48), (132, 72, 38), (60, 84, 70)
    rubber = lambda f, x, y, w, h: mul(mix(RUBBER, RUST, 0.4 if rnd2(x, y, 5) > 0.82 else 0), 0.92 + 0.12 * rnd2(x, y, 6))
    painted(m, "face", 4.3, 0.2, 3.2, 7, 6, 1, rubber)
    for side, x0 in (("l", 4.8), ("r", 8.2)):
        painted(m, "lens_" + side, x0, 3.2, 2.8, 3, 2, 1, lambda f, x, y, w, h: (150, 160, 150) if f == "north" and (x, y) == (0, 0) else GLASS if f == "north" else mul(RUST, 0.9))
    painted(m, "snout", 6.5, 0.3, 1.8, 3, 3, 2, rubber)
    painted(m, "filter", 6, -0.5, -0.8, 4, 3, 3, lambda f, x, y, w, h: mul(mix((110, 110, 100), RUST, 0.7 * rnd2(x, y, 8)), 1.1 if y == 0 else 0.9))
    for k, y in enumerate((5.5, 1.5)):
        painted(m, "strap%d" % k, 3.4, y, 3.8, 1, 1, 8, lambda *a: mul(RUBBER, 0.8))
        painted(m, "strapr%d" % k, 11.6, y, 3.8, 1, 1, 8, lambda *a: mul(RUBBER, 0.8))
        painted(m, "strapb%d" % k, 3.4, y, 11.6, 9, 1, 1, lambda *a: mul(RUBBER, 0.8))


def nail_crown(m, o=(0, 0, 0)):
    IRON, NAIL, BLOOD = (78, 72, 70), (150, 146, 140), (96, 18, 16)
    iron = lambda f, x, y, w, h: BLOOD if y == h - 1 and rnd2(x, 9) < 0.3 and f not in ("up", "down") else mul(mix(IRON, (132, 72, 38), 0.4 * rnd2(x, y, 4)), 1.0)
    for n, (x, z, w, d) in enumerate(((3.5, 3.5, 9, 1), (3.5, 11.5, 9, 1), (3.5, 4.5, 1, 7), (11.5, 4.5, 1, 7))):
        painted(m, "band%d" % n, x, 6.2, z, w, 2, d, iron)
    nail = lambda f, x, y, w, h: (200, 196, 190) if f == "up" else mul(NAIL, 0.9 + 0.15 * rnd2(x, y))
    k = 0
    for x in (4.5, 7, 9.5):
        painted(m, "nail%d" % k, x, 6.7, 1.2, 1, 1, 3, nail); k += 1
        painted(m, "nail%d" % k, x + 1, 6.7, 11.8, 1, 1, 3, nail); k += 1
    for z in (5.5, 9):
        painted(m, "nail%d" % k, 1.2, 6.7, z, 3, 1, 1, nail); k += 1
        painted(m, "nail%d" % k, 11.8, 6.7, z + 1, 3, 1, 1, nail); k += 1
    for x, z in ((4, 4), (8, 3.7), (11.6, 5), (4.2, 11.6), (11.4, 11.5), (7.5, 11.8)):
        painted(m, "up%d" % k, x, 8.2, z, 1, 3, 1, nail); k += 1


def bandages(m, o=(0, 0, 0)):
    LINEN, SEEP = (226, 218, 196), (140, 70, 50)
    def wrap(seed):
        def paint(f, x, y, w, h):
            c = mul(LINEN, 0.88 if (y + x // 3 + seed) % 3 == 0 else 1.0)
            return mix(c, SEEP, 0.6) if rnd2(x // 2, y, seed) > 0.9 else mul(c, 0.94 + 0.08 * rnd2(x, y, seed))
        return paint
    painted(m, "crown", 3.5, 4.2, 3.5, 9, 5, 9, wrap(1))
    painted(m, "jaw", 3.5, -0.5, 3.5, 9, 3, 9, wrap(2))
    # Round the eyes, but one is left uncovered.
    painted(m, "eye_band", 7.6, 2.5, 3.5, 5, 2, 9, wrap(3))
    painted(m, "eye_back", 3.5, 2.5, 5.0, 4, 2, 8, wrap(4))
    painted(m, "end", 11.8, 1.5, 6, 1, 4, 2, wrap(5))


def steel_helmet(m, o=(0, 0, 0)):
    STEEL = (88, 94, 80)
    tin = lambda f, x, y, w, h: mul(mix(STEEL, (60, 62, 56), 0.5 if rnd2(x, y, 1) > 0.85 else 0), 0.92 + 0.12 * rnd2(x, y, 2))
    painted(m, "shell", 3.4, 5.6, 3.4, 9, 3, 9, tin)
    painted(m, "dome", 4.4, 8.6, 4.4, 7, 2, 7, tin)
    painted(m, "rim", 3, 5.2, 3, 10, 1, 10, lambda *a: mul(STEEL, 0.75))
    for x in (3.1, 12.1):
        painted(m, "strap%d" % int(x), x, 0.5, 7, 1, 5, 1, lambda *a: (80, 60, 40))


def beret(m, o=(0, 0, 0)):
    WOOL = (70, 30, 34)
    painted(m, "band", 3.6, 6.4, 3.6, 9, 1, 9, lambda *a: (30, 24, 22))
    painted(m, "top", 4, 7.4, 3, 10, 2, 9, lambda f, x, y, w, h: mul(WOOL, 0.92 + 0.12 * rnd2(x, y, 3)), ([8, 8, 8], "z", -22.5))
    painted(m, "nub", 9, 9.4, 7, 1, 1, 1, lambda *a: WOOL)


def nvg(m, o=(0, 0, 0)):
    steel_helmet(m)
    painted(m, "mount", 6.5, 6, 2.4, 3, 2, 1, lambda *a: (40, 40, 40))
    painted(m, "arm", 7, 4.2, 1.4, 2, 2, 1, lambda *a: (40, 40, 40))
    for x in (5, 9):
        painted(m, "tube%d" % x, x, 3.5, -1.0, 2, 2, 3, lambda f, i, j, w, h: (60, 140, 70) if f == "north" and (i, j) == (0, 0) else (30, 32, 30) if f == "north" else (52, 54, 52))


def hockey(m, o=(0, 0, 0)):
    PLASTIC = (214, 206, 186)
    holes = {(1, 2), (2, 2), (5, 2), (6, 2), (2, 5), (4, 5), (3, 6), (5, 6), (1, 4), (6, 4), (3, 0), (4, 0)}
    crack = {(5, 0), (6, 1), (6, 3), (7, 4)}
    def face(f, x, y, w, h):
        if f != "north":
            return mul(PLASTIC, 0.8)
        if (x, y) in holes:
            return (20, 18, 16)
        if (x, y) in crack:
            return (110, 100, 90)
        return mul(mix(PLASTIC, (96, 70, 50), 0.5 if rnd2(x, y, 7) > 0.85 else 0), 0.95 + 0.08 * rnd2(x, y, 8))
    painted(m, "mask", 4, 0.2, 3.0, 8, 8, 1, face)
    for y in (5.5, 2):
        painted(m, "strap_l%d" % int(y), 3.4, y, 3.8, 1, 1, 8, lambda *a: (30, 30, 30))
        painted(m, "strap_r%d" % int(y), 11.6, y, 3.8, 1, 1, 8, lambda *a: (30, 30, 30))


def bandana(m, o=(0, 0, 0)):
    CLOTH = (120, 34, 30)
    patt = lambda f, x, y, w, h: (220, 210, 190) if (x + 2 * y) % 5 == 0 and rnd2(x, y) < 0.7 else mul(CLOTH, 0.92 + 0.12 * rnd2(x, y, 4))
    painted(m, "front", 3.6, 0.4, 3.4, 9, 3, 9, patt)
    painted(m, "point", 6, -1.2, 3.2, 4, 2, 1, patt)
    painted(m, "knot", 7, 1.4, 12.4, 2, 2, 1, patt)
    painted(m, "tail", 7.5, -1.4, 12.6, 1, 3, 1, patt)


def ball_cap(m, o=(0, 0, 0)):
    CAP, BLOOD = (40, 70, 120), (90, 16, 14)
    cap = lambda f, x, y, w, h: mix(CAP, BLOOD, 0.8) if rnd2(x // 2, y, 5) > 0.82 else mul(CAP, 0.92 + 0.1 * rnd2(x, y, 6))
    painted(m, "crown", 3.6, 5.6, 3.6, 9, 3, 9, cap)
    painted(m, "top", 4.6, 8.6, 4.6, 7, 1, 7, cap)
    painted(m, "peak", 4.6, 5.6, 0.4, 7, 1, 4, lambda f, x, y, w, h: mix(CAP, BLOOD, 0.85) if rnd2(x, y, 9) > 0.45 else mul(CAP, 0.85))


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


HATS = {"hen", "candles", "ears", "moon", "sack_mask", "porcelain", "deer_skull", "gas_mask", "nail_crown", "bandages", "steel_helmet", "beret", "nvg", "hockey", "bandana", "ball_cap"}

def hood_box(c, face=None):
    """A doll's hood or mask over its whole head; face: pixels on its front, {(x, y): colour}."""
    def make(m):
        h = box(m, "hood", 5.2, 9.8, 5.2, 6, 6, 6, c, 6)
        for (x, y), k in (face or {}).items():
            m.put(h.rect("north"), x, y, k)
    return make


def with_(*makes):
    def make(m):
        for f in makes:
            f(m)
    return make


def apron(m):
    a = box(m, "apron", 5.5, 2, 5.6, 5, 7, 1, (88, 60, 40), 8)
    for x, y in ((1, 2), (3, 4), (2, 5), (4, 1)):
        m.put(a.rect("north"), x, y, (128, 18, 16))
    box(m, "cleaver", 10.5, 5, 5, 1, 2, 3, (168, 170, 174), 4)


def noose(m):
    box(m, "rope", 5.5, 9.4, 5.5, 5, 1, 5, (204, 190, 150), 6)
    box(m, "end", 9, 5, 5.2, 1, 4, 1, (204, 190, 150), 6)


def weed(m):
    for n, x in enumerate((5.5, 9.5, 7.5)):
        box(m, "weed%d" % n, x, 4 + n, 5.6, 1, 6 - n, 1, (58, 92, 52), 8)


def candle(m):
    box(m, "candle", 11, 10, 7, 1, 2, 1, (226, 214, 180), 3)
    box(m, "lit_flame", 11, 12, 7, 1, 1, 1, (255, 190, 80), 0)


def straw(m):
    for n, (x, y) in enumerate(((2.6, 4.6), (11.4, 4.6), (4.6, 0.6), (9.4, 0.6), (4.6, 9.4))):
        box(m, "straw%d" % n, x, y, 6.2, 2, 1, 3, (226, 192, 96), 8)
    box(m, "tie", 5, 15.8, 7, 2, 1, 2, (156, 128, 84), 6)


BLK = (16, 12, 10)
OUTFITS += [("butcher", "Butcher's Apron", doll((196, 190, 172), (62, 60, 64), (196, 190, 172), (40, 46, 40), None, None, apron), 1.0),
            ("hanged", "The Hanged", doll((138, 112, 74), (74, 70, 64), (138, 112, 74), (128, 146, 158), None, None, noose), 1.0),
            ("drowned", "The Drowned", doll((52, 70, 76), (52, 70, 76), (52, 70, 76), (190, 204, 200), None, [(2, 2, (70, 90, 92))], weed), 1.0),
            ("flayed", "The Flayed", doll((150, 34, 30), (94, 128, 122), (150, 34, 30), (214, 176, 156), None, [(x, y, (214, 176, 156)) for x in range(6) for y in (0, 5)]), 1.0),
            ("cultist", "The Cult Robe", doll((54, 30, 34), (54, 30, 34), (54, 30, 34), (30, 18, 20), None, [(2, 1, (170, 26, 22)), (3, 1, (170, 26, 22)), (2, 2, (170, 26, 22)), (3, 3, (170, 26, 22))],
                                                with_(hood_box((54, 30, 34), {(x, y): (10, 8, 10) for x in range(1, 5) for y in range(1, 6)} | {(1, 3): (90, 14, 12), (4, 3): (90, 14, 12)}), candle)), 1.0),
            ("scarecrow", "The Sack Scarecrow", doll((156, 128, 84), (156, 128, 84), (156, 128, 84), (70, 52, 36), None, [(1, 1, (132, 74, 52)), (2, 1, (132, 74, 52))],
                                                     with_(hood_box((156, 128, 84), {(1, 2): BLK, (4, 2): BLK, (1, 4): (40, 26, 20), (2, 4): (40, 26, 20), (3, 4): (40, 26, 20), (4, 4): (40, 26, 20)}), straw)), 1.0)]

def helmet(c, brim=0):
    def make(m):
        box(m, "helmet", 5, 15, 5, 6, 1, 6, c, 6)
        box(m, "dome", 5.5, 16, 5.5, 5, 1, 5, c, 6)
        if brim:
            box(m, "brim", 5 - brim, 14.8, 5 - brim, 6 + 2 * brim, 1, 6 + 2 * brim, c, 6)
    return make


def cap(c, band):
    def make(m):
        box(m, "cap", 5, 15, 5, 6, 1, 6, band, 4)
        box(m, "top", 4.5, 16, 4.5, 7, 1, 7, c, 4)
        box(m, "visor", 5.5, 14.8, 3.5, 5, 1, 2, c, 4)
    return make


def gogs(m):
    for x in (6, 8.5):
        box(m, "gog%d" % int(x), x, 14, 4.8, 2, 1, 1, (120, 150, 150), 3)


def armband(m):
    a = box(m, "band", 10.8, 7, 6.3, 2, 1, 3, (232, 228, 216), 2)
    m.put(a.rect("east"), 1, 0, (186, 30, 30))


OUTFITS += [("rifleman", "Trench Coat Rifleman", doll((110, 104, 70), (104, 96, 66), (110, 104, 70), (64, 46, 30), None, [(2, 1, BRASS), (3, 1, BRASS), (2, 3, BRASS), (3, 3, BRASS)], helmet((92, 96, 68), 2)), 1.0),
            ("raider", "Night Raider", doll((40, 42, 44), (40, 42, 44), (40, 42, 44), (26, 24, 24), None, [(1, 1, (110, 110, 110))], cap((36, 38, 40), (36, 38, 40))), 1.0),
            ("sapper", "Sapper", doll((92, 96, 74), (112, 102, 70), (96, 98, 60), (60, 44, 30), None, [(x, y, (74, 78, 60)) for x in range(6) for y in (1, 3, 5)]), 1.0),
            ("medic", "Field Medic", doll((214, 208, 190), (112, 102, 70), (96, 98, 60), (64, 46, 30), None, [(2, 2, (128, 18, 16)), (4, 4, (128, 18, 16))], armband), 1.0),
            ("ranger", "Mountain Ranger", doll((196, 200, 196), (78, 82, 90), (196, 200, 196), (76, 56, 40), None, [(x, 3 - abs(x - 2), (186, 60, 40)) for x in range(5)],
                                                 with_(hood_box((196, 200, 196), {(x, y): (206, 172, 128) for x in range(1, 5) for y in range(2, 6)}), gogs)), 1.0),
            ("paratrooper", "Paratrooper", doll((126, 118, 84), (126, 118, 84), (126, 118, 84), (112, 72, 42), None, [(1, 1, (88, 82, 60)), (2, 2, (88, 82, 60)), (3, 3, (88, 82, 60)), (4, 2, (88, 82, 60))], helmet((86, 92, 66))), 1.0),
            ("tanker", "Tank Crewman", doll((70, 78, 62), (70, 78, 62), (70, 78, 62), (40, 32, 26), None, [(2, 2, (30, 28, 24)), (4, 4, (30, 28, 24))], with_(helmet((70, 50, 34)), gogs)), 1.0),
            ("officer", "Officer in Black", doll((28, 28, 32), (28, 28, 32), (28, 28, 32), (16, 16, 18), None, [(1, 1, (170, 170, 178)), (4, 1, (170, 170, 178)), (1, 3, (170, 170, 178)), (4, 3, (170, 170, 178))], cap((28, 28, 32), (98, 30, 36))), 1.0)]

def visor(m):
    h = box(m, "helm", 5.2, 9.8, 5.2, 6, 6, 6, (34, 36, 40), 4)
    for x in range(1, 5):
        for y in range(2, 5):
            m.put(h.rect("north"), x, y, (40, 52, 60) if (x + y) % 3 else (200, 210, 214))


def respirator(m):
    box(m, "hood", 5.2, 10.4, 5.2, 6, 5, 6, (222, 190, 40), 6)
    box(m, "mask", 6.5, 10.5, 4.6, 3, 1, 1, (44, 46, 48), 3)


def lid(m):
    box(m, "lid", 10, 10, 5, 4, 1, 6, (140, 144, 150), 6)
    h = box(m, "hub", 6.5, 5.5, 5.4, 3, 3, 1, (196, 200, 206), 4)


def pack(m):
    box(m, "pack", 5.5, 3, 10, 5, 6, 3, (86, 96, 62), 6)
    box(m, "roll", 5, 9, 10.5, 6, 2, 2, (122, 50, 40), 6)


OUTFITS += [("riot", "Riot Scavenger", doll((34, 36, 40), (62, 80, 112), (90, 92, 96), (40, 36, 32), None, [(x, 4, (176, 178, 182)) for x in range(6)], visor), 1.0),
            ("hazmat", "Hazmat Survivor", doll((222, 190, 40), (222, 190, 40), (222, 190, 40), (50, 56, 50), None, [(x, 5, (176, 178, 182)) for x in range(6)], respirator), 1.0),
            ("bitten", "Bitten", doll((150, 40, 36), (62, 80, 112), (150, 40, 36), (110, 80, 52), None, [(1, 1, (60, 30, 30)), (4, 3, (60, 30, 30)), (2, 0, (70, 120, 52))]), 1.0),
            ("garbage", "Garbage Plate", doll((70, 76, 62), (62, 80, 112), (70, 76, 62), (54, 42, 32), None, None, lid), 1.0),
            ("paramedic", "The Last Paramedic", doll((200, 220, 40), (36, 44, 66), (200, 220, 40), (28, 28, 30), None, [(x, 3, (210, 214, 220)) for x in range(6)]), 1.0),
            ("mallcop", "Mall Cop", doll((30, 32, 36), (34, 40, 60), (150, 170, 196), (20, 20, 22), None, [(4, 1, (196, 172, 90)), (1, 1, (210, 210, 210))]), 1.0),
            ("prepper", "Prepper", doll((92, 98, 62), (66, 72, 46), (118, 106, 74), (80, 60, 40), None, [(1, 2, (48, 46, 36)), (3, 4, (48, 46, 36)), (4, 1, (66, 72, 46))], pack), 1.0),
            ("walker", "Walking Dead", doll((140, 120, 96), (62, 80, 112), (120, 140, 96), (92, 104, 70), None, [(2, 2, (220, 210, 184)), (3, 3, (220, 210, 184)), (2, 4, (110, 30, 26))]), 1.0)]

def brim(c, crown=2):
    def make(m):
        box(m, "brim", 3.5, 15, 3.5, 9, 1, 9, c, 6)
        box(m, "crown", 5.5, 16, 5.5, 5, crown, 5, c, 6)
    return make


def knife(m):
    box(m, "knife", 11.2, 4, 5.5, 1, 4, 1, (200, 204, 210), 3)


def tank(m):
    box(m, "tank", 6.5, 3, 10, 3, 6, 2, (150, 40, 30), 6)
    box(m, "lit_pilot", 11, 2, 6, 1, 1, 1, (120, 170, 255), 0)


def saw(m):
    box(m, "saw", 2.4, 3, 5.5, 2, 2, 4, (190, 120, 40), 4)
    box(m, "bar", 3, 0, 6.5, 1, 3, 2, (160, 164, 170), 3)


def rig(m):
    box(m, "crate", 5, 3, 10, 6, 7, 3, (130, 96, 58), 6)
    box(m, "lit_jar", 7, 10, 10.5, 2, 2, 2, (130, 220, 150), 0)


def stole(m):
    for x in (6, 9):
        box(m, "stole%d" % x, x, 2, 5.6, 1, 8, 1, (96, 50, 120), 4)


def knit_cap(m):
    box(m, "cap", 5.2, 13, 5.2, 6, 3, 6, (40, 52, 78), 6)
    box(m, "lit_lantern", 10.5, 2, 5, 2, 2, 2, (255, 220, 130), 0)


OUTFITS += [("final_girl", "The Final Girl", doll((232, 230, 222), (62, 80, 112), (206, 172, 128), (220, 220, 220), None, [(1, 2, (128, 18, 16)), (3, 1, (128, 18, 16)), (2, 4, (128, 18, 16))], knife), 1.0),
            ("warrant", "The Warrant Officer", doll((128, 132, 132), (128, 132, 132), (128, 132, 132), (60, 58, 56), None, [(4, 1, (190, 140, 40))], tank), 1.0),
            ("chainsaw", "The Chainsaw Hand", doll((62, 86, 132), (62, 80, 112), (62, 86, 132), (80, 56, 36), None, [(2, 3, (128, 18, 16))], saw), 1.0),
            ("ghost_rig", "The Paranormal Investigator", doll((176, 156, 110), (176, 156, 110), (176, 156, 110), (50, 40, 32), None, [(1, 1, (70, 52, 36)), (4, 1, (70, 52, 36))], rig), 1.0),
            ("hunter", "The Monster Hunter", doll((70, 46, 32), (44, 40, 38), (70, 46, 32), (36, 28, 22), None, [(x, x, (176, 140, 90)) for x in range(5)], brim((40, 32, 28), 3)), 0.95),
            ("sheriff", "The Small-Town Sheriff", doll((190, 166, 116), (90, 66, 44), (190, 166, 116), (70, 48, 30), None, [(4, 1, (214, 180, 80))], brim((150, 124, 84))), 0.95),
            ("priest", "The Priest", doll((30, 28, 32), (30, 28, 32), (30, 28, 32), (20, 20, 22), None, [(2, 0, (232, 228, 216)), (3, 0, (232, 228, 216))], stole), 1.0),
            ("keeper", "The Lighthouse Keeper", doll((196, 160, 50), (50, 54, 62), (196, 160, 50), (30, 32, 30), None, [(2, 1, (40, 40, 40)), (2, 3, (40, 40, 40))], knit_cap), 1.0)]

LOOKS = [("hen", "Broody Hen", hen, 0.95), ("candles", "Candle Crown", candles, 0.95), ("ears", "Bat Ears", ears, 0.95), ("moon", "Little Moon", moon, 0.9),
         ("sack_mask", "Sack Mask", sack_mask, 0.95), ("porcelain", "Porcelain Face", porcelain, 0.95), ("deer_skull", "Deer Skull", deer_skull, 0.8),
         ("gas_mask", "Rusted Gas Mask", gas_mask, 0.95), ("nail_crown", "Crown of Nails", nail_crown, 0.95), ("bandages", "Bandage Wrap", bandages, 0.95),
         ("steel_helmet", "Steel Helmet", steel_helmet, 0.95), ("beret", "Beret", beret, 0.95), ("nvg", "Night-Vision Mount", nvg, 0.9),
         ("hockey", "Hockey Mask", hockey, 0.95), ("bandana", "Face Bandana", bandana, 0.95), ("ball_cap", "Bloodied Ball Cap", ball_cap, 0.95),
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
        gui = {"rotation": [12, 200, 0]} if id in ("sky", "ember", "moth") else {"rotation": [14, 156, 0], "translation": [0, -3.5 if id != "moon" else -7, 0]} if id in HATS else None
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
