"""The outfits prestige earns (0.183.0): what LooksClient hangs on a player's own body. Each is a list of pieces, a piece
being boxes that move with one part of the body. Unpainted pixels are holes: the player's own skin shows there. All
boxes and paint of our own, nothing from vanilla or anyone's pack.

Measures are the player model's: y goes down, -z is the front, -x the player's right. Arms come twice, for the wide
(4 pixels) and the slim (3 pixels) body; the game knows which one a player has, so one file serves both.

Writes  assets/nightblock/outfits/<id>.json, textures/entity/outfit/<id>.png and <id>_glow.png (what shines)

Run from the project folder:  python tools/make_outfits.py
"""
import json, os

from PIL import Image

import make_machines as mm
from make_machines import mul, mix

OUT = mm.OUT
SIZE = 128


def rnd(*a):
    n = 7
    for v in a:
        n = (n * 31 + int(v) * 7919 + 13) & 0xFFFFFF
        n ^= n >> 7
    return (n % 1000) / 1000


class Outfit:
    def __init__(self, id):
        self.id, self.pieces = id, []
        self.img, self.lit = Image.new("RGBA", (SIZE, SIZE)), Image.new("RGBA", (SIZE, SIZE))
        self.x = self.y = self.row = 0

    def piece(self, on, pivot=(0, 0, 0), rot=(0, 0, 0), when=(), move="", build="", skin=False, halo=None):
        p = {"on": on, "pivot": list(pivot), "rot": list(rot), "when": list(when), "move": move, "build": build, "skin": skin, "cubes": []}
        if halo:
            p["halo"] = halo
        self.pieces.append(p)
        return p

    def cube(self, piece, x, y, z, w, h, d, grow, paint, glow=None):
        """paint(face, x, y, w, h) gives a colour or None (a hole); faces: up down front back right left (the player's)."""
        W, H = 2 * (w + d), d + h
        if self.x + W > SIZE:
            self.x, self.y, self.row = 0, self.y + self.row, 0
        assert self.y + H <= SIZE, self.id + ": texture full"
        u, v = self.x, self.y
        self.x += W
        self.row = max(self.row, H)
        for f, (a, b, fw, fh) in {"right": (u, v + d, d, h), "front": (u + d, v + d, w, h), "left": (u + d + w, v + d, d, h),
                                  "back": (u + 2 * d + w, v + d, w, h), "up": (u + d, v, w, d), "down": (u + d + w, v, w, d)}.items():
            for j in range(fh):
                for i in range(fw):
                    for img, how in ((self.img, paint), (self.lit, glow)):
                        c = how(f, i, j, fw, fh) if how else None
                        if c:
                            img.putpixel((a + i, b + j), tuple(max(0, min(255, int(k))) for k in c[:3]) + (255,))
        return self.again(piece, u, v, x, y, z, w, h, d, grow, False)

    def again(self, piece, u, v, x, y, z, w, h, d, grow, mirror):
        g = grow if isinstance(grow, (tuple, list)) else (grow,) * 3
        c = [u, v, x, y, z, w, h, d, *g, 1 if mirror else 0]
        piece["cubes"].append(c)
        return c

    def twin(self, piece, c):
        """The same box and paint on the other side of the body, mirrored."""
        u, v, x, y, z, w, h, d, a, b, e, _ = c
        self.again(piece, u, v, -x - w, y, z, w, h, d, (a, b, e), True)

    def pair(self, on, make, pivot=(0, 0, 0), rot=(0, 0, 0), move="", **kw):
        """make(piece) fills the right one; the left one is its mirror image."""
        r = self.piece("right_" + on, pivot, rot, move=move, **kw)
        make(r)
        l = self.piece("left_" + on, (-pivot[0], *pivot[1:]), (rot[0], -rot[1], -rot[2]), move=move, **kw)
        for c in r["cubes"]:
            self.twin(l, c)

    def arms(self, make, **kw):
        """make(piece, x, w) for the wide arm and the slim one: the arm's boxes start at x and are w wide."""
        for build, x, w in (("wide", -3, 4), ("slim", -2, 3)):
            self.pair("arm", lambda p: make(p, x, w), build=build, **kw)

    def save(self):
        for d in ("outfits", os.path.join("textures", "entity", "outfit")):
            os.makedirs(os.path.join(OUT, d), exist_ok=True)
        t = os.path.join(OUT, "textures", "entity", "outfit", self.id)
        self.img.save(t + ".png")
        self.lit.save(t + "_glow.png")
        with open(os.path.join(OUT, "outfits", self.id + ".json"), "w", encoding="utf-8", newline="\n") as f:
            f.write('{"size": %d, "pieces": [\n' % SIZE + ",\n".join(json.dumps(p) for p in self.pieces) + "\n]}\n")


SHADOW = {"up": 1.1, "down": 0.6, "front": 1.0, "back": 0.94, "right": 0.9, "left": 0.9}


def cloth(c, noise=0.1, seed=0):
    def paint(f, x, y, w, h):
        k = SHADOW[f] * (1 - noise / 2 + noise * rnd(x, y, len(f), seed))
        if f not in ("up", "down") and x in (0, w - 1) and w > 2:
            k *= 0.93
        return mul(c, k)
    return paint


def fur(c, tip, seed=0):
    def paint(f, x, y, w, h):
        k = rnd(x, y // 2 + x % 2, len(f), seed)
        return mul(mix(c, tip, 0.75 if k > 0.8 else 0.3 if k > 0.55 else 0), SHADOW[f] * (0.92 + 0.14 * rnd(x, y, seed)))
    return paint


GOLD, BRASS = (222, 176, 78), (206, 160, 74)


# ------------------------------------------------------------------ the Gravekeeper's Coat

def gravekeeper():
    o = Outfit("gravekeeper")
    COAT, DARK, LINING, LEATHER, IRON = (58, 66, 72), (40, 46, 52), (104, 44, 42), (92, 62, 40), (58, 60, 66)
    base = cloth(COAT, 0.14)

    def body(f, x, y, w, h):
        if f == "up":
            return None if 2 <= x <= 5 else base(f, x, y, w, h)
        if y in (9, 10) and f != "down":
            if f == "front" and x in (3, 4):
                return BRASS if (x, y) != (4, 10) else mul(BRASS, 0.7)
            return mul(LEATHER, 1.0 if y == 9 else 0.8)
        if f == "front":
            open_ = 3 - y // 2                                       # open at the throat: the player's own shirt
            if y < 5 and abs(x - 3.5) < open_ - 0.6:
                return None
            if y < 6 and abs(x - 3.5) < open_ + 0.6:
                return mul(LINING, 1.1 - 0.05 * y)
            if x == 5 and y in (6, 8) or x == 2 and y in (6, 8):
                return BRASS
            if x == 4:
                return mul(COAT, 0.72)
        if f == "back" and x in (3, 4) and y > 3:
            return mul(COAT, 0.8 if x == 3 else 0.95)
        return base(f, x, y, w, h)
    o.cube(o.piece("body"), -4, 0, -2, 8, 12, 4, 0.42, body)

    # A short cape over the shoulders, and a collar turned up against the wind.
    def mantle(f, x, y, w, h):
        if f in ("down", "up"):
            return None if f == "down" or 2 <= x <= 5 else mul(DARK, 1.15)
        if f == "front" and abs(x - 3.5) < 2:
            return None
        if y == h - 1:
            return mul(DARK, 1.5) if x % 2 else None
        return cloth(DARK, 0.16, 3)(f, x, y, w, h)
    o.cube(o.piece("body", when=["!chest"]), -4, 0, -2, 8, 5, 4, (0.75, 0.3, 0.75), mantle)

    def collar(f, x, y, w, h):
        if f in ("up", "down"):
            return None
        if f == "front":
            return None if 1 <= x <= w - 2 else mul(LINING, 1.05)
        return mul(COAT, 1.25)
    o.cube(o.piece("body", when=["!chest"]), -4, -1, -2, 8, 1, 5, (0.55, 0.15, 0.55), collar)

    def sleeve(f, x, y, w, h):
        if f == "down" or y >= 10 and f != "up":
            return None                                              # the hand
        if f != "up" and y >= 8:
            return mul(LINING, 1.1 if y == 8 else 0.85)
        return base(f, x, y, w, h)

    def cuffs(p, x, w):
        o.cube(p, x, -2, -2, w, 12, 4, 0.34, sleeve)
        o.cube(p, x, 5, -2, w, 3, 4, (0.6, 0.1, 0.6), lambda f, i, j, a, b: None if f in ("up", "down") else BRASS if f == "right" and i == 1 and j == 1 else mul(DARK, 1.35 if j == 0 else 1.0))
    o.arms(cuffs)

    # Four tails, each following its own leg.
    def tail(side):
        def paint(f, x, y, w, h):
            if f == side:
                if y >= h - 1 and rnd(x, 5, len(side)) < 0.45:
                    return None
                c = mix(COAT, (84, 76, 62), max(0, (y - h + 4) / 6))         # grave dirt at the hem
                return mul(c, 0.94 + 0.12 * rnd(x, y, 9))
            return mul(LINING, 0.8) if f in ("front", "back") and (y < h - 1 or rnd(w - 1 - x, 5, len(side)) >= 0.45) else mul(COAT, 0.8) if f in ("right", "left") else None
        return paint
    for front in (True, False):
        for s in (-1, 1):
            p = o.piece("body", (s * 2.15, 11.6, -2.45 if front else 2.45), when=["!legs"], move=("front_" if front else "back_") + ("r" if s < 0 else "l"))
            o.cube(p, -2, 0, -1 if front else 0, 4, 10, 1, (0.2, 0, -0.25), tail("front" if front else "back"))

    def boot(f, x, y, w, h):
        if f == "up":
            return None
        if f == "down" or y >= 11:
            return (34, 28, 26)
        if y < 6:
            return None
        if y == 6:
            return mul(LEATHER, 1.2)
        if f == "front" and y in (8, 10) and x in (1, 2):
            return BRASS
        return cloth(mul(LEATHER, 0.8), 0.16, 4)(f, x, y, w, h)
    o.pair("leg", lambda p: o.cube(p, -2, 0, -2, 4, 12, 4, 0.3, boot))

    # The lantern at the left hip.
    p = o.piece("body", (2.9, 10.4, -2.9), move="hang", halo=[0, 3.2, -1.2, 0.2, 0xFFB050])
    o.cube(p, -1, 0, -2, 2, 1, 2, (-0.3, -0.2, -0.3), lambda *a: IRON)
    o.cube(p, -2, 1, -3, 3, 1, 3, 0.1, lambda f, x, y, w, h: mul(IRON, 1.2 * SHADOW[f]))
    pane = lambda f, x, y, w, h: mul(IRON, 0.9) if f in ("up", "down") or x != 1 else (255, 222, 130) if y == 1 else (240, 158, 60)
    o.cube(p, -2, 2, -3, 3, 3, 3, -0.15, pane, lambda f, x, y, w, h: (230, 180, 90) if f not in ("up", "down") and x == 1 else None)
    o.cube(p, -2, 5, -3, 3, 1, 3, 0.05, lambda f, x, y, w, h: mul(IRON, SHADOW[f]))
    o.save()


# ------------------------------------------------------------------ the Stargazer Robe

STARS = {(2, 1), (6, 4), (1, 7), (5, 10), (3, 13)}


def stargazer():
    o = Outfit("stargazer")
    NIGHT, DUSK = (28, 26, 70), (92, 50, 134)

    def sky(y0, seed, hem=None, long=24.0):
        """The night at this height of the robe: dark above, violet below."""
        def paint(f, x, y, w, h):
            c = mix(NIGHT, DUSK, max(0, min(1, (y0 + y) / long)))
            if f not in ("up", "down"):
                if hem is not None and y == h - 1:
                    return mul(GOLD, 0.95 + 0.1 * rnd(x, seed))
                if ((x + seed * 3) % 8, (y + y0 + seed * 5 + 3 * len(f)) % 14) in STARS:
                    return (226, 212, 168) if (x + y) % 3 else (166, 190, 226)
            return mul(c, SHADOW[f] * (0.95 + 0.1 * rnd(x, y, seed)))
        return paint

    def stars(paint):
        def glow(f, x, y, w, h):
            c = paint(f, x, y, w, h)
            return mul(c, 0.3) if c and min(c) > 160 else None
        return glow

    top = sky(0, 1)

    def body(f, x, y, w, h):
        if f == "up":
            return None if 2 <= x <= 5 else top(f, x, y, w, h)
        if f != "down" and y in (9, 10):
            return mul(GOLD, 1.0 if y == 9 else 0.8)
        if f == "front":
            if y == 0 and 2 <= x <= 5:
                return None
            if y < 2 and 1 <= x <= 6:
                return GOLD
            if (x, y) in ((3, 3), (2, 4), (2, 5), (3, 6), (4, 6)):           # a crescent on the chest
                return (255, 238, 170)
            if 1 < x < 6 and 2 < y < 8:
                return mul(NIGHT, 0.95)
        elif y == 0:
            return GOLD
        return top(f, x, y, w, h)
    o.cube(o.piece("body"), -4, 0, -2, 8, 12, 4, 0.42, body, stars(body))
    # The ends of the sash.
    p = o.piece("body", (2, 10.6, -2.75), move="hang", when=["!legs"])
    o.cube(p, 0, 0, -1, 2, 7, 1, (-0.1, 0, -0.35), lambda f, x, y, w, h: None if y == h - 1 and x else mul(GOLD, 0.8 if y == h - 2 else 1.0))

    arm, bell = sky(0, 2), sky(9, 3, hem=1)

    def sleeve(f, x, y, w, h):
        return None if f == "down" or f != "up" and y > 8 else arm(f, x, y, w, h)

    def cuff(f, x, y, w, h):
        return None if f == "up" else mul(NIGHT, 0.6) if f == "down" and False else None if f == "down" else bell(f, x, y, w, h)

    def sleeves(p, x, w):
        o.cube(p, x, -2, -2, w, 12, 4, 0.34, sleeve, stars(sleeve))
        o.cube(p, x, 2, -2, w, 3, 4, (0.55, 0, 0.55), lambda f, i, j, a, b: None if f in ("up", "down") else sky(5, 4)(f, i, j, a, b))
        o.cube(p, x, 5, -2, w, 4, 5, (0.8, 0, 0.8), cuff, stars(cuff))
    o.arms(sleeves)

    for front in (True, False):
        side = "front" if front else "back"
        cloth_ = sky(12, 5 if front else 6, hem=1)

        def skirt(f, x, y, w, h, cloth_=cloth_, side=side):
            return cloth_(f, x, y, w, h) if f != "up" else None
        p = o.piece("body", (0, 11.6, -2.45 if front else 2.45), when=["!legs"], move=side)
        o.cube(p, -4, 0, -1 if front else 0, 8, 11, 1, (0.55, 0, -0.2), skirt, stars(skirt))
    leg = sky(12, 7, hem=1)
    legs = lambda f, x, y, w, h: None if f in ("down", "up") else leg(f, x, y, w, h)
    o.pair("leg", lambda p: o.cube(p, -2, 0, -2, 4, 11, 4, 0.36, legs, stars(legs)))
    o.save()


# ------------------------------------------------------------------ the Pumpkin Knight

def pumpkin():
    o = Outfit("pumpkin")
    RIND, DEEP, VINE, LEAF, FLAME, QUILT = (232, 124, 34), (178, 78, 20), (74, 112, 48), (104, 150, 62), (255, 214, 96), (62, 48, 44)

    def rind(seed=0, dark=1.0, every=3):
        def paint(f, x, y, w, h):
            k = SHADOW[f] * dark * (0.95 + 0.1 * rnd(x, y, seed))
            if f == "up":
                return mul(mix(RIND, DEEP, 0.5 if x % every == every - 1 else 0), k)
            c = mix(RIND, DEEP, 0.85 if x % every == every - 1 else 0.25 if x % every == 0 else 0)
            return mul(mix(c, DEEP, 0.35 * y / max(1, h - 1)), k * (1.12 if y == 0 else 1))
        return paint

    quilt = lambda f, x, y, w, h: mul(QUILT, SHADOW[f] * (1.25 if (x + y) % 4 == 0 or (x - y) % 4 == 0 else 1.0))
    body = lambda f, x, y, w, h: None if f == "up" and 2 <= x <= 5 else quilt(f, x, y, w, h) if y not in (10, 11) or f in ("up", "down") else mul(VINE, 1.1 if (x + y) % 2 else 0.8)
    o.cube(o.piece("body"), -4, 0, -2, 8, 12, 4, 0.34, body)

    # The breastplate grins, and there is a light inside.
    FACE = ["........", ".#....#.", ".##..##.", "........", "#.#..#.#", "########", ".#.##.#.", "........", "........"]
    grin = lambda f, x, y: f == "front" and y < len(FACE) and FACE[y][x] == "#"
    plate = rind(1)

    def breast(f, x, y, w, h):
        if f == "up":
            return None if 1 < x < 6 else plate(f, x, y, w, h)
        return FLAME if grin(f, x, y) else plate(f, x, y, w, h)
    p = o.piece("body", when=["!chest"])
    o.cube(p, -4, 0, -2, 8, 9, 4, (0.85, 0.35, 0.95), breast, lambda f, x, y, w, h: (235, 170, 70) if grin(f, x, y) else None)
    o.cube(p, 3, 8, -4, 2, 2, 1, 0.1, lambda f, x, y, w, h: mul(LEAF, 0.8 + 0.4 * ((x + y) % 2)))
    # Tassets over the hips.
    for s in (-1, 1):
        q = o.piece("body", (s * 2.3, 10.4, -2.5), when=["!legs"], move="front_r" if s < 0 else "front_l")
        o.cube(q, -2, 0, -1, 4, 5, 1, (0.1, 0, 0.05), lambda f, x, y, w, h: None if y == h - 1 and x in (0, w - 1) and f in ("front", "back") else rind(2, 1, 4)(f, x, y, w, h))

    def under(f, x, y, w, h):
        return None if f == "down" or f != "up" and y >= 10 else quilt(f, x, y, w, h)
    o.arms(lambda p, x, w: o.cube(p, x, -2, -2, w, 12, 4, 0.3, under))

    def plates(p, x, w):
        o.cube(p, x - 1, -2, -2, w, 3, 4, (0.6, 0.45, 0.85), rind(3))                 # pauldron
        o.cube(p, x - 1, -3, -1, w - 1, 1, 2, (0.2, -0.1, 0.3), lambda f, i, j, a, b: mul(VINE, SHADOW[f]))
        o.cube(p, x, 1, -2, w, 1, 4, (0.6, 0.1, 0.6), rind(4, 0.85))
    o.arms(plates, when=["!chest"])

    def gauntlet(p, x, w):
        o.cube(p, x, 5, -2, w, 4, 4, (0.62, 0, 0.62), lambda f, i, j, a, b: None if f in ("up", "down") else mul(VINE, 1.1 if i % 2 else 0.85) if j == 0 else rind(5)(f, i, j, a, b))
    o.arms(gauntlet, when=["!chest"])

    def hose(f, x, y, w, h):
        return None if f == "up" else quilt(f, x, y, w, h)
    o.pair("leg", lambda p: o.cube(p, -2, 0, -2, 4, 12, 4, 0.3, hose))

    def greaves(p):
        o.cube(p, -2, 4, -2, 4, 2, 4, (0.55, 0, 0.75), lambda f, x, y, w, h: rind(6, 1.1)(f, x, y, w, h))
        o.cube(p, -2, 7, -2, 4, 5, 4, (0.62, 0, 0.62), lambda f, x, y, w, h: mul(VINE, 1.1 if x % 2 else 0.85) if y == 0 and f not in ("up", "down") else rind(7)(f, x, y, w, h))
        o.cube(p, -2, 10, -4, 4, 2, 2, (0.4, 0, 0.3), rind(8, 0.9))
    o.pair("leg", greaves, when=["!legs", "!feet"])

    # The helm: a hollowed pumpkin with the whole front cut away, so the face is the player's.
    def helm(f, x, y, w, h):
        if f == "down":
            return None
        if f == "front":
            if 1 <= x <= 6 and 2 <= y <= 7:
                return None
            if y == 1 and x in (2, 5) or y == 2:
                return DEEP
        return rind(9)(f, x, y, w, h)
    p = o.piece("head", when=["!hat", "!head"])
    o.cube(p, -4, -8, -4, 8, 8, 8, 0.85, helm)
    o.cube(p, -1, -11, -1, 2, 2, 2, 0.2, lambda f, x, y, w, h: mul(VINE, SHADOW[f] * (1.1 if x % 2 else 0.85)))
    o.cube(p, 0, -13, -1, 2, 2, 2, 0, lambda f, x, y, w, h: mul(VINE, SHADOW[f] * (1.2 if x % 2 else 0.95)))
    q = o.piece("head", (1, -9.2, 0), (0, 0.5, 0.2), when=["!hat", "!head"])
    o.cube(q, 0, 0, -2, 4, 1, 4, (0, -0.35, 0), lambda f, x, y, w, h: None if f in ("up", "down") and (x, y) in ((0, 0), (3, 0), (3, 3), (0, 3)) else mul(LEAF, 0.8 if y == 2 else 1.05))
    o.save()


# ------------------------------------------------------------------ the Little Werewolf

def werewolf():
    o = Outfit("werewolf")
    COAT, TIP, PALE, CLAW, PINK, NOSE = (104, 82, 70), (152, 126, 106), (204, 184, 160), (240, 234, 216), (206, 138, 138), (44, 36, 38)
    hair = fur(COAT, TIP)

    def ragged(top):
        """Fur that begins in points under a sleeve or a trouser leg."""
        def paint(f, x, y, w, h):
            if f == "up":
                return None
            return None if f != "down" and y < top + (0, 2, 1, 2)[x % 4] else hair(f, x, y, w, h)
        return paint

    def arm(p, x, w):
        o.cube(p, x, -2, -2, w, 12, 4, 0.36, ragged(3))
        o.cube(p, x, 6, -2, w, 4, 4, (0.65, 0.35, 0.65), lambda f, i, j, a, b: None if f == "up" or f != "down" and j == 0 and i % 2 else mul(PINK, 0.95) if f == "down" and 0 < i < a - 1 and 0 < j < 3 else hair(f, i, j, a, b))
        o.cube(p, x - 1, 4, 0, 1, 3, 2, (-0.2, 0, 0), fur(TIP, PALE, 2))                      # a tuft at the elbow
        for z in (-2, 0, 1):
            o.cube(p, x, 10, z, 1, 2, 1, (-0.12, -0.25, -0.22), lambda *a: CLAW)
    o.arms(arm)

    # Hind legs with a hock. The thigh is still the player's own trousers: their skin on a shorter box.
    thigh = -0.34
    for s, uv, over in ((-1, (0, 16), (0, 32)), (1, (16, 48), (0, 48))):
        on = "right_leg" if s < 0 else "left_leg"
        p = o.piece(on, rot=(thigh, 0, 0), when=["!legs", "!feet"], skin=True)
        o.again(p, *uv, -2, 0, -2, 4, 5, 4, (0.02, 0, 0.1), False)
        o.again(p, *over, -2, 0, -2, 4, 5, 4, (0.25, 0.2, 0.33), False)
    o.pair("leg", lambda p: o.cube(p, -2, 3, -2, 4, 4, 4, (0.12, 0, 0.18), ragged(0)), rot=(thigh, 0, 0), when=["!legs", "!feet"])
    o.pair("leg", lambda p: o.cube(p, -2, 0, -2, 4, 6, 3, (-0.2, 0.2, 0), fur(COAT, TIP, 3)), pivot=(0, 5.0, -1.2), rot=(0.72, 0, 0), when=["!legs", "!feet"])
    o.pair("leg", lambda p: o.cube(p, -2, -1, -1, 4, 4, 2, (-0.35, 0, 0.2), fur(COAT, TIP, 4)), pivot=(0, 9.0, 1.7), rot=(-0.35, 0, 0), when=["!legs", "!feet"])

    def paw(p):
        o.cube(p, -2, 10, -4, 4, 2, 6, (0.2, 0, 0), lambda f, x, y, w, h: mul(PINK, 0.8) if f == "down" else mul(COAT, 0.7) if f == "front" and x % 2 else fur(TIP, PALE, 5)(f, x, y, w, h))
        for x in (-2, -1, 1):
            o.cube(p, x, 11, -5, 1, 1, 1, (-0.2, -0.2, 0.1), lambda *a: CLAW)
    o.pair("leg", paw, when=["!legs", "!feet"])
    # Under armour the legs are plain, with fur on them.
    for w in (["legs"], ["!legs", "feet"]):
        o.pair("leg", lambda p: o.cube(p, -2, 0, -2, 4, 12, 4, 0.3, ragged(4)), when=w)

    def ear(p):
        inner = lambda f, x, y, w, h: PINK if f == "front" and 0 < x < w - 1 and y > 0 else hair(f, x, y, w, h)
        o.cube(p, -2, -2, 0, 4, 2, 2, (0, 0.05, -0.3), inner)
        o.cube(p, -1, -3, 0, 2, 1, 2, (0.3, 0, -0.35), lambda f, x, y, w, h: mul(PINK, 0.9) if f == "front" else hair(f, x, y, w, h))
        o.cube(p, -1, -4, 0, 2, 1, 2, (-0.4, 0, -0.45), lambda *a: mul(COAT, 0.7))
    r = o.piece("head", (-2.9, -8, -0.5), (-0.1, 0.15, -0.22), when=["!cap", "!head"], move="ear")
    ear(r)
    l = o.piece("head", (2.9, -8, -0.5), (-0.1, -0.15, 0.22), when=["!cap", "!head"], move="ear")
    for c in r["cubes"]:
        o.twin(l, c)

    p = o.piece("body", (0, 10.2, 1.8), (0.75, 0, 0), when=["!cape"], move="tail")
    o.cube(p, -1, 0, -1, 2, 3, 2, 0.2, fur(COAT, TIP, 6))
    o.cube(p, -2, 2, -2, 4, 6, 4, -0.2, fur(COAT, TIP, 7))
    o.cube(p, -1, 7, -1, 2, 4, 2, 0.35, fur(PALE, (240, 228, 208), 8))
    # A ruff at the neck, over the collar.
    o.cube(o.piece("body", when=["!chest"]), -4, 0, -2, 8, 3, 4, (0.45, 0.3, 0.6),
           lambda f, x, y, w, h: None if f == "down" or f == "up" and 2 <= x <= 5 or f != "up" and y >= (1, 3, 2, 2)[(x + len(f)) % 4] else fur(TIP, PALE, 9)(f, x, y, w, h))
    o.save()


if __name__ == "__main__":
    for make in (gravekeeper, stargazer, pumpkin, werewolf):
        make()
