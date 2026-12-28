"""
The shopkeepers with a trade of their own (the Peddler, tools/make_peddler.py, minds every other shop). A trade has one
body, and each zone dresses it in its own way. This script is the one place they are described. It writes
  src/main/java/dev/nightblock/KeeperMeshes.java            the boxes (do not edit by hand)
  assets/nightblock/textures/entity/keeper_<look>.png        a skin per look
  assets/nightblock/textures/entity/keeper_<look>_glow.png   what shines in the dark

Run:  python tools/make_keepers.py            add --preview FILE.png to see them all side by side without the game

Measures, in pixels: the floor is y 24 and up is less; the front is -z; the keeper's left hand is +x. The booth's counter top
is at y 8, from z -11 to z -24. On it stand a little crate (x 0 to 6, z -21 to -15), the scales (x -20 to -9, z -20 to
-17) and a stack of emeralds (x 15 to 17).
"""
import math, os, random, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "nightblock", "textures", "entity")
JAVA = os.path.join(ROOT, "src", "main", "java", "dev", "nightblock", "KeeperMeshes.java")


def mul(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


class Figure:
    """Parts (a pivot and a rotation, in a tree), each with any number of boxes; every box gets its own bit of the sheet."""

    def __init__(self, seed):
        self.rng = random.Random(seed)
        self.parts, self.boxes = [], []

    def part(self, name, parent, pivot, rot=(0, 0, 0)):
        self.parts.append((name, parent, pivot, rot))
        return name

    def box(self, part, at, size, paint, puff=0.0):
        """paint(face, x, y, w, h) gives a colour, None for a hole, or (colour, True) for one that shines."""
        self.boxes.append([part, at, size, paint, puff, None])

    def finish(self):
        self.size = 128
        while not self.lay_out(self.size):
            self.size *= 2
        S = self.size
        self.skin = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        self.glow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        for b in self.boxes:
            for face, (u, v, w, h) in rects(b).items():
                for yy in range(h):
                    for xx in range(w):
                        c = b[3](face, xx, yy, w, h)
                        if c is None:
                            continue
                        lit = len(c) == 2
                        if lit:
                            c = c[0]
                            self.glow.putpixel((u + xx, v + yy), mul(c, 1) + (255,))
                        self.skin.putpixel((u + xx, v + yy), mul(c, 1) + (255,))
        return self

    def lay_out(self, S):
        x = y = row = 0
        for b in sorted(self.boxes, key=lambda b: -(b[2][1] + b[2][2])):
            w, h, d = b[2]
            fw, fh = 2 * (w + d), h + d
            if x + fw > S:
                x, y, row = 0, y + row, 0
            b[5] = (x, y)
            x += fw
            row = max(row, fh)
        return y + row <= S

    # ---- paints

    def cloth(self, c, noise=7, edge=0.84, folds=0):
        def p(face, x, y, w, h):
            k = edge if x in (0, w - 1) or y == h - 1 else 1.0
            if folds and face not in ("top", "bottom") and x % folds == folds - 1:
                k *= 0.88
            n = self.rng.randint(-noise, noise)
            return mul([v + n for v in c], k)
        return p

    def over(self, base, *marks):
        """base with marks painted on: each mark is (faces, function(x, y, w, h) -> colour or None)."""
        def p(face, x, y, w, h):
            c = base(face, x, y, w, h)
            for faces, f in marks:
                if face in faces:
                    m = f(x, y, w, h)
                    if m is not None:
                        c = m if m != "hole" else None
            return c
        return p


SIDES = ("front", "back", "left", "right")
ALL = SIDES + ("top", "bottom")


def rects(b):
    (u, v), (w, h, d) = b[5], b[2]
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def lit(c):
    return (c, True)


def pixels(rows, key, ox=0, oy=0):
    """A little picture: rows of letters, looked up in key; a dot leaves what is under it."""
    def f(x, y, w, h):
        x, y = x - ox, y - oy
        return key.get(rows[y][x]) if 0 <= y < len(rows) and 0 <= x < len(rows[y]) else None
    return f


# ---------------------------------------------------------------------------------------------------- the baker

CREAM, CRUST, DOUGH = (232, 222, 200), (188, 124, 60), (238, 220, 180)
WOOD, IRON, BONE = (142, 104, 62), (78, 80, 88), (222, 214, 190)
TOOTH, PIT, BLUE = (226, 212, 172), (14, 8, 10), (90, 200, 255)


def baker(zone):
    f = Figure(4300 + len(zone))
    cloth, over, rng = f.cloth, f.over, f.rng
    dead, hot = zone == "cemetery", zone == "foundry"

    def flour(chance, c=(250, 246, 236)):
        return lambda x, y, w, h: c if rng.random() < chance else None

    shirt = {"": (150, 74, 58), "cemetery": (66, 68, 84), "foundry": (166, 172, 180)}[zone]
    apron = {"": CREAM, "cemetery": (148, 150, 158), "foundry": (120, 82, 52)}[zone]
    skin = {"": (112, 78, 60), "cemetery": BONE, "foundry": (150, 156, 166)}[zone]
    whisk = {"": (240, 236, 226), "cemetery": (150, 156, 172), "foundry": None}[zone]
    eye = {"": (255, 206, 104), "cemetery": BLUE, "foundry": (255, 186, 70)}[zone]
    scarf = {"": (196, 60, 48), "cemetery": (60, 110, 170), "foundry": (232, 120, 36)}[zone]
    hat = {"": (246, 242, 232), "cemetery": (174, 176, 188), "foundry": (236, 232, 222)}[zone]
    check = lambda x, y, w, h: mul(scarf, 0.7) if (x // 2 + y) % 2 else None
    quilt = (SIDES, lambda x, y, w, h: mul(shirt, 0.82) if (x + y) % 4 == 0 or (x - y) % 4 == 0 else None)

    # ---- legs, trunk, apron
    f.part("legs", None, (0, 13, 0))
    f.part("body", None, (0, 13, 0), (0.06, 0.12, 0))
    if dead:
        for x in (-4, 2):
            f.box("legs", (x, 0, -1), (2, 11, 2), cloth(BONE))
        f.box("body", (-1, -14, 1), (2, 15, 2), over(cloth(BONE), (SIDES, lambda x, y, w, h: mul(BONE, 0.6) if y % 3 == 2 else None)))
        ribs = over(cloth(BONE), (SIDES, lambda x, y, w, h: "hole" if y % 3 == 2 and not (x in (w // 2, w // 2 - 1)) else None),
                    (("bottom",), lambda x, y, w, h: "hole"))
        f.box("body", (-6, -14, -4), (12, 9, 8), ribs)
        f.box("body", (-2, -11, -2), (4, 4, 3), lambda *a: lit(BLUE) if rng.random() < 0.6 else lit((40, 130, 230)))      # what keeps them going
        f.box("body", (-5, -2, -3), (10, 3, 6), cloth(BONE))
        f.box("body", (-7, -15, -4), (14, 3, 8), over(cloth(shirt), (SIDES, lambda x, y, w, h: "hole" if y == h - 1 and x % 3 == 0 else None)), 0.4)
        f.box("body", (-6, -4, -5), (12, 13, 1), over(cloth(apron, folds=4), (ALL, lambda x, y, w, h: "hole" if y > h - 4 and (x * 7 + y) % 5 < 2 and w > 1 else None),
              (("front",), pixels(["..kk..", ".kkkk.", ".kwkw.", ".kkkk.", "..k.k."], {"k": mul(shirt, 0.8), "w": lit(BLUE)}, 3, 2))))
    else:
        f.box("legs", (-6, 0, -4), (12, 11, 8), cloth(mul(shirt, 0.5) if not hot else shirt))
        f.box("body", (-8, -10, -7), (16, 11, 13), over(cloth(shirt, folds=5), *([quilt] if hot else [])))
        f.box("body", (-7, -15, -5), (14, 6, 10), over(cloth(shirt), *([quilt] if hot else [])))
        f.box("body", (-6, -9, -8), (12, 14, 1), over(cloth(apron, folds=6),
              (("front",), lambda x, y, w, h: mul(apron, 0.78) if y == 7 and 2 <= x <= 9 or x in (2, 9) and 7 <= y <= 11 else None),
              (("front",), flour(0.12) if not hot else lambda x, y, w, h: (52, 38, 30) if rng.random() < 0.10 else None),
              *([(("front",), pixels(["w.w.", "www.", "www.", ".w.."], {"w": (255, 253, 246)}, 6, 2))] if zone == "" else [])))
        f.box("body", (-5, -14, -6), (10, 6, 1), cloth(apron))
        f.box("body", (-7, -4, 5), (14, 2, 2), cloth(mul(apron, 0.85)))                            # the strings, tied behind
    f.box("body", (-5, -17, -5), (10, 3, 9), over(cloth(scarf), (ALL, check)))

    # ---- head
    f.part("head", "body", (0, -15, -1), (-0.05, -0.12, 0))
    if hot:
        helm = over(cloth(skin), quilt)
        f.box("head", (-5, -10, -5), (10, 10, 10), over(helm,
              (("front",), lambda x, y, w, h: "hole" if 2 <= x <= 7 and 3 <= y <= 6 else (54, 56, 62) if 1 <= x <= 8 and 2 <= y <= 7 else None)))
        f.box("head", (-4, -8, -4), (8, 6, 8), over(cloth((40, 26, 20), 3), (("front",), pixels([".ee..ee.", ".ee..ee."], {"e": lit(eye)}, 0, 2))))
        f.box("head", (-3, -7, -5), (6, 4, 0), lambda face, x, y, w, h: (255, 214, 130) if x - y in (3, 4) and y < 3 else None)       # a shine on the visor
        f.box("head", (-2, -3, -7), (4, 3, 2), over(cloth((58, 60, 66)), (("front",), lambda x, y, w, h: (20, 20, 22) if x % 2 else None)))
        f.box("head", (-6, -13, -1), (1, 9, 2), cloth(mul(scarf, 0.9)))                              # the strap that holds the hat on
        f.box("head", (5, -13, -1), (1, 9, 2), cloth(mul(scarf, 0.9)))
    elif dead:
        f.box("head", (-4, -9, -5), (8, 7, 8), over(cloth(BONE, 5), (("front",), pixels(
            ["........", "........", ".kkk.kkk", ".kbk.kbk"[0:8], ".kkk.kkk", "....k...", "........"],
            {"k": (26, 24, 34), "b": lit(eye)}))))
        f.part("jaw", "head", (0, -2, 1), (0.12, 0, 0))
        f.box("jaw", (-3, 0, -6), (6, 2, 6), over(cloth(BONE), (("front", "left", "right"), lambda x, y, w, h: (60, 54, 56) if y == 0 and x % 2 else None)))
    else:
        f.box("head", (-5, -9, -5), (10, 9, 9), over(cloth(skin), (("front",), pixels(["..ee..ee..", "..ee..ee.."], {"e": lit(eye)}, 0, 3)),
              (("front",), lambda x, y, w, h: mul(skin, 0.6) if y < 3 else None)))
        f.box("head", (-1, -5, -7), (2, 2, 2), cloth(mul(skin, 1.2)))
        for s in (-1, 1):
            f.box("head", (-6 if s < 0 else 5, -6, -1), (1, 3, 2), cloth(mul(skin, 0.95)))
        f.part("jaw", "head", (0, -1, 2))                                                            # behind the moustache, and it opens much too far
        f.box("jaw", (-4, 0, -6.6), (8, 2, 7), over(cloth(skin), (("top",), lambda *a: (62, 12, 14))))
        f.box("jaw", (-3, -1, -6.4), (6, 1, 0), lambda face, x, y, w, h: TOOTH if x % 2 == 0 else None)
        f.part("gullet", "jaw", (0, 0, 0))                                                           # hidden in the head until the jaw comes down
        f.box("gullet", (-3.5, -5, -4.9), (7, 5, 5), over(cloth((34, 8, 12), 3), (("front",), lambda x, y, w, h: TOOTH if y == 1 and x % 2 == 0 else (96, 20, 24) if 2 <= x <= 4 and y == 4 else None)))
    if whisk:                                                                                        # every baker has the moustache
        f.part("whiskers", "head", (0, -3.6 if not dead else -3.4, -5))
        for s in (-1, 1):
            f.box("whiskers", (-5 if s < 0 else 0, 0, -1.6), (5, 2, 2), cloth(whisk, 12))
            f.box("whiskers", (-6 if s < 0 else 4, 1, -1.4), (2, 3, 1), cloth(mul(whisk, 0.92), 12))

    # ---- hat
    f.part("hat", "head", (0, -9 if not hot else -10, 0), (-0.10, 0, 0.10))
    f.box("hat", (-5, -2, -5), (10, 3, 10), over(cloth(mul(hat, 0.9)), (SIDES, lambda x, y, w, h: scarf if y == h - 1 else None)), 0.2)
    torn = [(SIDES, lambda x, y, w, h: "hole" if (x * 3 + y * 5) % 13 == 0 else None)] if dead else []
    f.box("hat", (-7, -8, -6), (13, 6, 12), over(cloth(hat, 5, folds=3), *torn, (ALL, lambda x, y, w, h: (70, 66, 72) if hot and rng.random() < 0.05 else None)))
    if dead:                                                                                     # and a candle to see by
        f.box("hat", (-1, -12, -1), (3, 4, 3), over(cloth((230, 224, 206)), (SIDES, lambda x, y, w, h: (250, 246, 232) if y < 1 + x % 3 else None)))
        flame(f, "candle", "hat", (0.5, -12, 0.5), 4, 5)

    # ---- arms: an upper arm and a forearm each, reaching over the counter
    for s, name in ((-1, "right"), (1, "left")):
        f.part(name + "_arm", "body", (7.5 * s if not dead else 7 * s, -13, 0), (-0.62, -0.10 if s < 0 else 0.62, 0))
        f.part(name + "_fore", name + "_arm", (1.5 * s, 6.5, 0), (-1.0, 0, 0))
        if dead:
            f.box(name + "_arm", (0 if s > 0 else -3, -1, -2), (3, 5, 4), over(cloth(shirt), (SIDES, lambda x, y, w, h: "hole" if y == h - 1 and x % 2 else None)), 0.3)
            f.box(name + "_arm", (0.5 if s > 0 else -2.5, 0, -1), (2, 7, 2), cloth(BONE))
            f.box(name + "_fore", (-1, 0, -1), (2, 9, 2), over(cloth(BONE), (SIDES, lambda x, y, w, h: "hole" if x == 1 and 2 < y < 7 else None)))
            for i in range(3):
                f.box(name + "_fore", (-2 + 1.5 * i, 9, -1), (1, 3, 1), cloth(BONE))
        else:
            f.box(name + "_arm", (-1 if s > 0 else -4, -2, -3), (5, 8, 6), over(cloth(shirt), *([quilt] if hot else [])))
            f.box(name + "_fore", (-2, -1, -2), (4, 3, 4), cloth(mul(shirt, 1.15)), 0.5)             # the rolled sleeve
            f.box(name + "_fore", (-1.5, 1, -1.5), (3, 7, 3), over(cloth(skin if not hot else shirt), (ALL, flour(0.25) if not hot else lambda *a: None)))
            glove = (206, 96, 34) if hot else mul(skin, 1.1)
            f.box(name + "_fore", (-2, 8, -2), (4, 4, 4), over(cloth(glove), (ALL, flour(0.35) if not hot else lambda *a: None)), 0.4 if hot else 0)

    # ---- on the counter
    dough, crust = {"": (DOUGH, CRUST), "cemetery": ((206, 214, 226), (214, 206, 186)), "foundry": (DOUGH, (150, 90, 44))}[zone]
    counter_top(f, IRON if hot else WOOD, dough, crust, (96, 92, 100) if dead else (168, 122, 70), pixels(["k.k", "...", ".k."], {"k": (40, 34, 44)}) if dead else None)
    if zone == "":
        for i, y in enumerate((-3, -6)):                                                             # two fresh loaves and the rolling pin
            f.box("counter", (8 + i, y, -20 + i), (6 - i, 3, 8 - 2 * i), over(cloth(CRUST), (("top",), lambda x, y, w, h: mul(CRUST, 1.4) if y % 3 == 1 else None)))
        f.part("pin", "body", (0, -3, 7.5), (0, 0, 0.9))
        f.box("pin", (-6, -1, 0), (12, 2, 2), cloth(WOOD))
        f.box("pin", (-9, -0.5, 0.5), (18, 1, 1), cloth(mul(WOOD, 0.7)))
    elif dead:                                                                                       # a little range with blue fire in it
        f.box("counter", (8, -6, -20), (7, 6, 7), over(cloth(IRON), (("front", "back"), lambda x, y, w, h: lit(BLUE if (x + y) % 2 else (190, 240, 255)) if 1 <= x <= 5 and 2 <= y <= 4 else None)))
        f.box("counter", (12, -10, -15), (2, 4, 2), cloth(mul(IRON, 0.8)))
        flame(f, "fire", "counter", (10.5, -6, -17.5), 6, 7)
    else:                                                                                            # a slab of hot iron with buns on it
        f.box("counter", (8, -2, -20), (7, 2, 8), over(cloth(IRON), (("top",) + SIDES, lambda x, y, w, h: lit((255, 120 + rng.randint(-24, 40), 36)) if h > 2 and 0 < x < w - 1 and 0 < y < h - 1 or h == 2 and y == 0 else None)))
        for (x, z) in ((8.5, -19), (11.5, -19), (10, -15.5)):
            f.box("counter", (x, -4, z), (3, 2, 3), cloth(CRUST))
    if hot:                                                                                          # the fan, on a bent pipe off a pack on their back
        f.box("body", (-4, -14, 6), (8, 11, 4), over(cloth((206, 96, 34)), (("back",), lambda x, y, w, h: (60, 50, 46) if y % 3 == 1 and 1 < x < 6 else None)))
        f.box("body", (9, -25, 6), (1, 15, 1), cloth(IRON))
        f.box("body", (4, -11, 7), (6, 1, 1), cloth(IRON))
        f.box("body", (9, -25, -2), (1, 1, 9), cloth(IRON))
        f.part("fan", "body", (12, -23, -3), (0, 0.95, 0))
        ring = lambda face, x, y, w, h: (62, 64, 72) if 13 < (x - 4.5) ** 2 + (y - 4.5) ** 2 < 27 else None
        f.box("fan", (-5, -5, -2), (10, 10, 0), ring)
        f.box("fan", (-1, -1, -1), (2, 2, 2), cloth(IRON))
        f.part("blades", "fan", (0, 0, -1.5))
        f.box("blades", (-4, -1, 0), (8, 2, 0), lambda face, x, y, w, h: (226, 178, 74) if x not in (3, 4) else IRON)
        f.box("blades", (-1, -4, 0), (2, 8, 0), lambda face, x, y, w, h: (226, 178, 74) if y not in (3, 4) else IRON)
    return f.finish()


def shroom_baker():
    """The Sunken Garden's: drowned, and what grew in the skull has got so big it split the head open and does the baking now."""
    f = Figure(4306)
    cloth, over, rng = f.cloth, f.over, f.rng
    shirt, apron, skin, hat = (54, 70, 56), (150, 146, 108), (122, 140, 124), (128, 44, 40)
    flesh, old, stalk = (150, 52, 46), (74, 20, 16), (206, 188, 150)
    veins = (ALL, lambda x, y, w, h: (62, 70, 84) if (x * 3 + y * 5) % 13 == 0 or (x + y * 4) % 19 == 0 else None)

    def speck(chance, c):
        return (ALL, lambda x, y, w, h: mul(c, rng.uniform(0.7, 1.1)) if rng.random() < chance else None)

    f.part("legs", None, (0, 13, 0))
    f.box("legs", (-6, 0, -4), (12, 11, 8), cloth(mul(shirt, 0.5)))
    f.part("body", None, (0, 13, 0), (0.12, 0.12, 0))
    f.box("body", (-8, -10, -7), (16, 11, 13), cloth(shirt, folds=5))
    f.box("body", (-7, -15, -5), (14, 6, 10), cloth(shirt))
    f.box("body", (-6, -9, -8), (12, 14, 1), over(cloth(apron, folds=6), (("front",), lambda x, y, w, h: (70, 92, 52) if y > h - 3 - (x * 5) % 4 else None)))
    f.box("body", (-5, -14, -6), (10, 6, 1), cloth(apron))
    f.box("body", (-7, -4, 5), (14, 2, 2), cloth(mul(apron, 0.8)))
    f.box("body", (-5, -17, -5), (10, 3, 9), cloth((92, 62, 84)))

    f.part("head", "body", (0, -15, -1), (-0.05, -0.12, 0.05))
    for s in (-1, 1):                                                                                       # the skull has parted down the middle
        half = "half_r" if s < 0 else "half_l"
        f.part(half, "head", (0, -1, 0), (0, 0, 0.17 * s))
        f.box(half, (-6 if s < 0 else 1, -9, -5), (5, 9, 9), over(cloth(skin, 6), veins,
              (("left",) if s < 0 else ("right",), lambda x, y, w, h: flesh if rng.random() < 0.6 else old),
              (("front",), pixels([".....", ".....", ".kkk.", ".kek.", ".kkk.", "..g..", ".....", "kkkkk", "tktkt"] if s < 0 else
                                  [".....", ".....", ".ggg.", "ghghg", ".ggg.", "..g..", ".....", "kkkkk", "ktktk"],
                                  {"k": PIT, "e": lit((214, 240, 110)), "g": (150, 128, 84), "h": (214, 190, 140), "t": TOOTH}))))
    f.box("head", (-1.5, -11, -4), (3, 11, 7), cloth(stalk, folds=2))                                         # the stalk that did it
    for (x, y, z) in ((-8, -5, 0), (5, -7, 1), (6, -3, -2)):
        f.box("head", (x, y, z), (3, 1, 4), over(cloth((176, 112, 58)), (("bottom",), lambda *a: (222, 206, 170))))
    f.part("jaw", "head", (0, -1, 2), (0.32, 0, 0))
    f.box("jaw", (-4, 0, -6), (8, 2, 7), over(cloth(skin, 6), veins, (("front",), lambda x, y, w, h: TOOTH if y == 0 and x % 2 else PIT if y == 0 else None), (("top",), lambda *a: (52, 30, 40))))
    for (x, h) in ((-3, 2), (-1, 3), (1, 2)):
        f.box("jaw", (x, -h, -5), (1, h, 1), cloth((214, 200, 168)))
        f.box("jaw", (x - 1, -h - 1, -6), (3, 1, 3), cloth((150, 96, 60)))

    f.part("hat", "head", (0, -11, 0), (-0.14, 0, 0.14))
    spots = lambda x, y, w, h: stalk if (x * 5 + y * 3) % 11 < 2 and (x + 2 * y) % 3 else None
    f.box("hat", (-8, -3, -8), (16, 3, 16), over(cloth(hat), speck(0.12, (70, 16, 20)), (SIDES + ("top",), spots), (SIDES, lambda x, y, w, h: "hole" if y == h - 1 and x % 5 == 0 else None),
          (("bottom",), lambda x, y, w, h: (190, 160, 122) if x % 2 else (120, 88, 70))))
    f.box("hat", (-5, -6, -5), (10, 3, 10), over(cloth(mul(hat, 1.1)), speck(0.10, (70, 16, 20)), (ALL, spots)))
    for (x, z, h) in ((-7, -7, 4), (-3, -8, 6), (4, -8, 3), (7, -5, 5), (-8, 1, 5)):                        # strings of it hang from the rim
        f.box("hat", (x, 0, z), (1, h, 1), over(cloth((156, 136, 96)), (SIDES, lambda x, y, w, h: lit((120, 230, 190)) if y == h - 1 else None)))

    for s, name in ((-1, "right"), (1, "left")):
        arm, fore = name + "_arm", name + "_fore"
        f.part(arm, "body", (7.5 * s, -13, 0), (-0.62, -0.10 if s < 0 else 0.62, 0))
        f.part(fore, arm, (1.5 * s, 6.5, 0), (-1.0, 0, 0))
        f.box(arm, (-1 if s > 0 else -4, -2, -3), (5, 8, 6), cloth(shirt))
        f.box(fore, (-2, -1, -2), (4, 3, 4), cloth(mul(shirt, 1.2)), 0.5)
        f.box(fore, (-1.5, 1, -1.5), (3, 7, 3), over(cloth(skin, 6), veins))
        f.box(fore, (-2, 8, -1.5), (4, 2, 3), over(cloth(skin), veins))
        for i in range(4):
            f.box(fore, (-2 + 1.05 * i, 10, 0.1 if i in (1, 2) else -0.5), (1, 4 if i in (1, 2) else 3, 1), over(cloth(skin), (("bottom",), lambda *a: (40, 30, 26))))

    counter_top(f, WOOD, (152, 160, 116), (112, 116, 66), (92, 88, 58), pixels(["gkg", "kek", "gkg"], {"k": PIT, "g": (170, 160, 90), "e": lit((214, 240, 110))}))
    f.box("counter", (8, -1, -20), (8, 1, 8), over(cloth((58, 100, 48)), (("top",), lambda x, y, w, h: "hole" if x == w // 2 and y > 4 else None)))
    f.part("frog", "counter", (11.5, -1, -16))                                                              # a toad that has somebody's teeth, and eyes
    toad = (116, 112, 76)
    warts = (ALL, lambda x, y, w, h: (150, 128, 84) if (x * 5 + y * 3) % 8 == 0 else None)
    f.box("frog", (-3, -4, -2), (6, 4, 5), over(cloth(toad), warts, (("front",), lambda x, y, w, h: PIT if y in (1, 3) else TOOTH if y == 2 and x % 4 != 3 else PIT if y == 2 else None)))
    for s in (-1, 1):
        f.box("frog", (-3 if s < 0 else 1, -6, -1.5), (2, 2, 2), over(cloth((226, 220, 206)), (("front",), lambda x, y, w, h, s=s: (60, 90, 140) if x == (1 if s < 0 else 0) and y == 0 else None)))
        f.box("frog", (-5 if s < 0 else 3, -2, 0), (2, 2, 4), over(cloth(mul(toad, 0.85)), warts))
    f.part("throat", "frog", (0, 0, -2))
    f.box("throat", (-2, -1, -1), (4, 1, 1), cloth((186, 170, 130)))
    return f.finish()


def counter_top(f, board, dough, crust, basket, bun=None):
    """On the counter: a board with the dough, and a basket of bread over the booth's little crate."""
    cloth, over, rng = f.cloth, f.over, f.rng
    f.part("counter", None, (0, 8, 0))
    f.box("counter", (-9, -1, -19), (9, 1, 8), cloth(board, folds=3))
    f.part("dough", "counter", (-4.5, -1, -14.5))
    f.box("dough", (-3, -3, -2.5), (6, 3, 5), cloth(dough, 5))
    f.box("dough", (-2, -4, -1.5), (4, 1, 3), cloth(mul(dough, 1.04), 4))
    f.box("counter", (-1, -6, -22), (8, 6, 8), lambda face, x, y, w, h: None if face == "top" else mul(basket, (0.72 if (x + y) % 2 else 1.0) * rng.uniform(0.94, 1.05)))
    for (x, y, z, d) in ((0, -8, -21.5, 6), (3, -8, -21.5, 3), (3, -8.5, -18, 3)):
        f.box("counter", (x, y, z), (3, 3, d), over(cloth(crust), (("top",), lambda x, y, w, h: mul(crust, 1.3) if y % 2 else None), *([(("front",), bun)] if bun else [])))


def flame(f, name, parent, pivot, w, h):
    """Two crossed sheets of blue fire, pivoted at the foot so the game can make them lick."""
    f.part(name, parent, pivot)

    def burn(face, x, y, ww, hh):
        up = (hh - 1 - y) / (hh - 1)
        half = (ww / 2) * (1 - up ** 1.4) + 0.35
        dx = abs(x + 0.5 - ww / 2)
        if dx > half:
            return None
        return lit((220, 248, 255) if dx < half - 1.2 and up < 0.5 else (120, 214, 255) if up < 0.6 else (52, 140, 240))
    f.box(name, (-w / 2, -h, 0), (w, h, 0), burn)
    f.part(name + "_b", name, (0, 0, 0), (0, math.pi / 2, 0))
    f.box(name + "_b", (-w / 2, -h, 0), (w, h, 0), burn)


# ---------------------------------------------------------------------------------------------------- the other trades

GOLD, STRAW, LEAF = (222, 172, 62), (208, 172, 88), (84, 128, 54)


def reach(f, x, y, thick, up, low, hand, fingers=False):
    """Two arms that reach over the counter, as the baker's do: right_arm and right_fore, left_arm and left_fore."""
    a, b = thick
    for s, side in ((-1, "right"), (1, "left")):
        f.part(side + "_arm", "body", (x * s, y, 0), (-0.62, -0.10 if s < 0 else 0.62, 0))
        f.part(side + "_fore", side + "_arm", (0, 6.5, 0), (-1.0, 0, 0))
        f.box(side + "_arm", (-a / 2, -2, -a / 2), (a, 8, a), up)
        f.box(side + "_fore", (-b / 2, -1, -b / 2), (b, 9, b), low)
        if fingers:
            for i in range(3):
                f.box(side + "_fore", (-1.6 + 1.1 * i, 8, -0.5), (1, 4, 1), hand)
        else:
            f.box(side + "_fore", (-b / 2 - 0.5, 8, -b / 2 - 0.5), (b + 1, 3, b + 1), hand)


def bench(f, board, box, fill=None):
    """The counter: a board to work on, and something to stand over the booth's little crate. The work itself is "piece"."""
    f.part("counter", None, (0, 8, 0))
    f.box("counter", (-9, -1, -19), (9, 1, 8), f.cloth(board, folds=3))
    f.box("counter", (-1, -6, -22), (8, 6, 8), f.over(f.cloth(box, folds=4), (("top",), fill or (lambda x, y, w, h: PIT if 0 < x < w - 1 and 0 < y < h - 1 else None))))
    f.part("piece", "counter", (-4.5, -1, -15))


def gardener():
    """A scarecrow, still on its post. The head turns right over in the shade of the hat."""
    f = Figure(4401)
    cloth, over = f.cloth, f.over
    coat, sack, rope = (92, 84, 58), (178, 148, 98), (120, 92, 54)
    straw = lambda face, x, y, w, h: None if face not in ("top", "bottom") and y > h - 3 and (x * 3) % 4 < 1 + y - (h - 3) else mul(STRAW, 0.7 if (x * 5 + y) % 4 == 0 else f.rng.uniform(0.92, 1.08))
    f.part("post", None, (0, 24, 0))
    f.box("post", (-1, -31, 4), (2, 31, 2), cloth(WOOD))
    f.box("post", (-16, -25, 4), (32, 2, 2), cloth(WOOD))
    f.part("body", None, (0, 13, 0), (0.05, 0.08, 0))
    f.box("body", (-6, -14, -4), (12, 18, 8), over(cloth(coat, folds=4), (SIDES, lambda x, y, w, h: rope if y == 11 else "hole" if y > h - 4 and (x * 7) % 5 < y - (h - 4) else None),
          (("front",), lambda x, y, w, h: (134, 66, 44) if 7 <= x <= 9 and 5 <= y <= 7 else None)))
    f.box("body", (-5, -16, -3.5), (10, 3, 7), straw, 0.3)
    f.part("head", "body", (0, -15, -1), (0, -0.08, 0))
    f.part("skull", "head", (0, -5, 0))
    f.box("skull", (-4.5, -4.5, -4.5), (9, 9, 9), over(cloth(sack, 6), (("front",), pixels(
        [".........", ".........", ".kk...kk.", ".ke...ek.", ".........", "s.......s", "ksksksksk", ".s.s.s.s.", "........."], {"k": (30, 20, 16), "e": lit((255, 190, 80)), "s": (62, 42, 28)})),
        (("left", "right", "back"), lambda x, y, w, h: mul(sack, 0.8) if (x + y * 2) % 7 == 0 else None)))
    f.part("hat", "head", (0, -9, 0), (-0.08, 0, 0.12))
    weave = lambda face, x, y, w, h: mul(STRAW, 0.78 if (x // 2 + y // 2) % 2 else 1.0)
    f.box("hat", (-9, -1, -9), (18, 1, 18), over(weave, (ALL, lambda x, y, w, h: "hole" if h > 1 and (x in (0, w - 1) or y in (0, h - 1)) and (x * 3 + y * 5) % 4 == 0 else None)))
    f.box("hat", (-5, -5, -5), (10, 4, 10), over(weave, (SIDES, lambda x, y, w, h: (120, 44, 36) if y == h - 1 else None)))
    reach(f, 6.5, -12, (4, 3), cloth(coat), over(cloth(mul(coat, 1.15)), (SIDES, lambda x, y, w, h: STRAW if y > h - 3 else None)), cloth((96, 70, 44)), True)
    f.part("crow", None, (12, -1, 5))                                                               # it goes with the job
    black = cloth((30, 30, 40), 5)
    f.box("crow", (-1.5, -4, -2), (3, 3, 6), black)
    f.box("crow", (-1, -3.5, 4), (2, 1, 3), black)
    f.part("crow_head", "crow", (0, -4, -1.5))
    f.box("crow_head", (-1.5, -3, -2), (3, 3, 3), over(black, (("left", "right"), lambda x, y, w, h: lit((255, 60, 40)) if x == 1 and y == 1 else None)))
    f.box("crow_head", (-0.5, -2, -4), (1, 1, 2), cloth((70, 66, 60)))
    bench(f, WOOD, (118, 84, 50), lambda x, y, w, h: (92, 62, 40))
    for i, (x, z) in enumerate(((0, -21), (3.5, -21), (0, -17.5), (3.5, -17.5))):
        f.box("counter", (x, -8.3, z), (3, 3, 3), over(cloth((176, 40, 36) if i != 2 else (120, 156, 52)), (("top",), lambda x, y, w, h: (80, 54, 34) if x == 1 and y == 1 else None)))
    f.box("piece", (-2.5, -2, -2), (5, 2, 4), cloth((92, 62, 40)))
    f.box("piece", (-0.5, -5, -0.5), (1, 3, 1), cloth(LEAF))
    f.box("piece", (-2, -6, -1), (4, 1, 2), cloth(mul(LEAF, 1.2)))
    f.box("counter", (9, -4, -19), (6, 4, 6), over(cloth((160, 88, 56)), (("top",), lambda x, y, w, h: (80, 54, 36) if 0 < x < w - 1 and 0 < y < h - 1 else None)))
    f.box("counter", (11.5, -9, -16.5), (1, 5, 1), cloth(WOOD))
    f.box("counter", (8.5, -14, -19.5), (7, 6, 7), over(cloth(LEAF, 14), (ALL, lambda x, y, w, h: "hole" if (x * 5 + y * 3) % 9 == 0 else (190, 44, 38) if (x * 3 + y * 7) % 17 == 0 else None)))
    return f.finish()


def mason():
    """He has walled himself in. One brick is loose, and there is somebody in there."""
    f = Figure(4402)
    cloth, over = f.cloth, f.over
    stone, joint = (138, 136, 132), (92, 88, 84)

    def bricks(c):
        return over(cloth(c, 6, 1.0), (ALL, lambda x, y, w, h: joint if y % 3 == 2 or (x + (y // 3 % 2) * 3) % 6 == 5 else None))
    f.part("body", None, (0, 13, 0), (0, 0.06, 0))
    f.box("body", (-9, -14, -6), (18, 25, 12), bricks(stone))
    f.box("body", (-6, -9, -7), (12, 16, 1), over(cloth((116, 84, 56)), (("front",), lambda x, y, w, h: (84, 58, 38) if y == 7 else None)))
    f.part("head", "body", (0, -14, 0), (0, -0.06, 0))
    slot = lambda x, y: 2 <= x <= 9 and 4 <= y <= 6
    f.box("head", (-6, -10, -6), (12, 10, 12), over(bricks(mul(stone, 1.08)), (("front",), lambda x, y, w, h: "hole" if slot(x, y) else None)))
    f.box("head", (-5, -8, -4.5), (10, 7, 1), over(cloth(PIT, 2), (("front",), pixels(["..........", "..........", "..ww..ww..", "..wk..kw..", "..ww..ww.."], {"w": lit((236, 232, 214)), "k": (10, 8, 8)}, 0, 1))))
    f.part("brick", "head", (0, -4.5, -6))                                                          # the loose one
    f.box("brick", (-4, -1.5, -0.6), (8, 3, 2), cloth((158, 98, 78), 8))
    f.box("head", (-6.5, -12, -6.5), (13, 2, 13), cloth((74, 78, 88), folds=4))
    f.box("head", (-5, -11, -10), (10, 1, 4), cloth((62, 66, 76)))
    reach(f, 10, -11, (5, 4), bricks(stone), bricks(mul(stone, 1.05)), cloth((112, 80, 52)))
    f.part("tool", "right_fore", (0, 9.5, 0), (-0.2, 0, 0))
    f.box("tool", (-0.5, -0.5, -8), (1, 1, 9), cloth(WOOD))
    f.box("tool", (-1.5, -3, -10), (3, 6, 3), cloth((150, 116, 72)))
    f.box("left_fore", (-0.5, 9, 0), (1, 1, 6), cloth(IRON))
    bench(f, WOOD, (104, 84, 60), lambda x, y, w, h: (120, 116, 112))
    f.box("counter", (0, -9, -21), (6, 3, 3), cloth((150, 148, 142)))
    f.box("counter", (1, -9, -17.5), (6, 3, 3), cloth((132, 130, 126)))
    f.box("piece", (-3, -3, -2), (6, 3, 4), cloth((168, 104, 82)))
    for i, (x, y) in enumerate(((8, -3), (12, -3), (10, -6))):
        f.box("counter", (x, y, -20), (4, 3, 7), cloth(((164, 100, 80), (150, 88, 70), (172, 112, 90))[i]))
    return f.finish()


def fletcher():
    """Somebody shot him, a long time ago. He keeps the arrow in, aims with the other eye, and has a great deal of neck."""
    f = Figure(4403)
    cloth, over = f.cloth, f.over
    coat, pale, red = (70, 84, 62), (192, 172, 150), (176, 44, 40)
    f.part("body", None, (0, 13, 0), (0.22, 0.08, 0))
    f.box("body", (-4, -17, -3), (8, 28, 6), over(cloth(coat, folds=4), (SIDES, lambda x, y, w, h: (92, 62, 38) if y == 15 else None), (("front",), lambda x, y, w, h: (92, 62, 38) if x == y // 2 and y < 15 else None)))
    f.box("body", (-5, -18, -3.5), (10, 4, 7), cloth(mul(coat, 0.8)))
    f.box("body", (1, -20, 3), (4, 13, 4), cloth((104, 72, 44)))                                    # the quiver
    for (x, z, h) in ((1.5, 3.5, 5), (3.5, 4, 7), (2, 5.5, 4)):
        f.box("body", (x, -20 - h, z), (1, h, 1), over(cloth(WOOD), (SIDES, lambda x, y, w, h: red if y < 3 else None)))
    f.part("neck", "body", (0, -17, -1), (0.62, 0, 0))
    bands = lambda face, x, y, w, h: mul(pale, 0.78 if y % 2 else 0.95)
    f.box("neck", (-1.5, -5, -1.5), (3, 6, 3), bands)
    f.part("neck2", "neck", (0, -3, 0))
    f.box("neck2", (-1, -5, -1), (2, 10, 2), bands)
    f.part("head", "neck2", (0, -4, 0), (-0.80, 0, 0))
    f.box("head", (-3, -8, -4), (6, 8, 7), over(cloth(pale), (("front",), pixels(["......", "......", ".kk.kk", ".ke.kk", "......", "......", ".kkkk.", "......"], {"k": (34, 22, 22), "e": lit((255, 220, 120))}))))
    f.box("head", (-0.5, -5, -6), (1, 3, 2), cloth(mul(pale, 0.92)))
    f.box("head", (-4, -10, -4.5), (8, 4, 9), over(cloth(coat), (("front",), lambda x, y, w, h: "hole" if y == h - 1 and 0 < x < w - 1 else None)))
    f.box("head", (-1, -11.5, -3), (2, 2, 9), cloth(mul(coat, 0.85)))
    f.box("head", (-4, -15, 1), (0, 7, 3), lambda face, x, y, w, h: red if (x + y) % 5 else mul(red, 0.6))
    f.box("head", (1.2, -5.6, -12), (1, 1, 19), cloth((168, 128, 78)))                              # in at the eye and out at the back
    f.box("head", (0.2, -5.1, -12), (3, 0, 4), lambda *a: (232, 228, 216))
    f.box("head", (1.7, -6.6, -12), (0, 3, 4), lambda *a: red)
    f.box("head", (0.7, -6.1, 7), (2, 2, 2), cloth(IRON))
    reach(f, 4.5, -14, (3, 2), cloth(coat), cloth(mul(coat, 1.2)), cloth(pale), True)
    bench(f, WOOD, (96, 74, 48), lambda x, y, w, h: ((232, 228, 216), red, (90, 120, 160))[(x + y * 2) % 3])
    f.box("piece", (-4, -1, -0.5), (9, 1, 1), cloth((168, 128, 78)))
    f.box("piece", (3, -1.5, -1), (2, 2, 2), cloth((232, 228, 216)))
    f.box("piece", (-5, -1.2, -1), (2, 1, 2), cloth(IRON))
    f.box("counter", (9, -5, -19), (5, 5, 5), cloth((104, 72, 44), folds=2))
    for (x, z, h) in ((9.5, -18.5, 7), (12, -18, 9), (10.5, -16, 6), (12.5, -15.5, 8)):
        f.box("counter", (x, -5 - h, z), (1, h, 1), over(cloth((168, 128, 78)), (SIDES, lambda x, y, w, h: ((232, 228, 216), red)[int(h) % 2] if y < 3 else None)))
    return f.finish()


def painter():
    """A portrait in a gilt frame, where a head would be. It is a good likeness, until it sees you."""
    f = Figure(4404)
    cloth, over = f.cloth, f.over
    smock = (108, 122, 148)
    dabs = [(200, 60, 52), (230, 186, 70), (70, 140, 180), (110, 160, 80)]
    f.part("body", None, (0, 13, 0), (0.05, 0.10, 0))
    f.box("body", (-7, -13, -5), (14, 24, 10), over(cloth(smock, folds=5), (("front",), lambda x, y, w, h: dabs[(x // 3 + y // 3) % 4] if (x // 2 * 5 + y // 2 * 3) % 23 == 0 else None)))
    f.box("body", (-5, -15, -4), (10, 2, 8), cloth(mul(smock, 0.8)))
    f.box("body", (-4, -13, -6), (8, 3, 1), cloth((168, 50, 48)))
    f.part("head", "body", (0, -14, 0), (0.04, -0.10, 0.05))
    f.box("head", (-1, -2, -1), (2, 3, 2), cloth(WOOD))
    gilt = over(cloth(GOLD, 10), (ALL, lambda x, y, w, h: mul(GOLD, 0.66) if (x + y) % 3 == 0 else None))
    for at, size in (((-7, -17, -1.5), (14, 2, 3)), ((-7, -4, -1.5), (14, 2, 3)), ((-7, -15, -1.5), (2, 11, 3)), ((5, -15, -1.5), (2, 11, 3))):
        f.box("head", at, size, gilt)
    f.box("head", (-5, -15, 0), (10, 11, 1), cloth((150, 122, 82), folds=5))
    key = {"b": (52, 70, 66), "d": (36, 50, 50), "h": (70, 44, 30), "s": (214, 176, 142), "m": (184, 142, 112), "k": (22, 14, 16), "r": (150, 60, 54), "c": (92, 40, 48),
           "w": lit((250, 246, 230)), "o": (8, 4, 6), "t": (232, 224, 200), "g": (156, 168, 158), "x": (112, 124, 120)}

    def paint(rows):
        return lambda face, x, y, w, h: key[rows[y][x]] if face == "front" else None
    f.part("calm", "head", (0, 0, 0))
    f.box("calm", (-5, -15, -0.6), (10, 11, 1), paint(["bbbhhhhbbb", "bbhhhhhhbb", "bbhsssshbb", "bbhsssshbb", "bbskssksbb", "bbssmssmbb", "bdssmmssdb", "bdsrssrsdb", "ddmsrrsmdd", "ddcmssmcdd", "dccccccccd"]))
    f.part("scream", "head", (0, 0, 0))
    f.box("scream", (-5, -15, -0.6), (10, 11, 1), paint(["ddhhhhhhdd", "dhhgggghhd", "dhgggggghd", "dgwwggwwgd", "dgwkggkwgd", "dggxggxggd", "dxgoooogxd", "dxoottooxd", "ddooooooxd", "ddooooooxd", "cdxottoxdc"]))
    f.box("head", (-7, -19, -4), (12, 3, 9), cloth((168, 50, 48)))                                   # the beret
    f.box("head", (-2, -20, 0), (1, 1, 1), cloth((168, 50, 48)))
    reach(f, 7.5, -11, (5, 3), cloth(smock), cloth(mul(smock, 1.15)), cloth((206, 168, 138)))
    f.part("tool", "right_fore", (0, 10, 0), (0.2, 0, 0.2))
    f.box("tool", (-0.5, -0.5, -7), (1, 1, 9), cloth((190, 150, 90)))
    f.box("tool", (-1, -1, -10), (2, 2, 3), cloth(dabs[0]))
    f.box("left_fore", (-3, 8, -3), (6, 6, 1), over(cloth((170, 124, 76)), (("back", "front"), lambda x, y, w, h: dabs[(x + y) // 3 % 4] if (x + y * 2) % 3 == 0 and 0 < x < 5 and 0 < y < 5 else None)))
    bench(f, WOOD, (112, 86, 58), lambda x, y, w, h: (70, 52, 36))
    for i, (x, z) in enumerate(((-0.5, -21.5), (3.5, -21.5), (-0.5, -17.5), (3.5, -17.5))):
        f.box("counter", (x, -9, z), (3, 4, 3), over(cloth((190, 190, 186)), (("top",), lambda x, y, w, h, c=dabs[i]: c), (SIDES, lambda x, y, w, h, c=dabs[i]: c if y < 1 + (x * 2) % 3 else None)))
    f.box("piece", (-2, -3, -2), (4, 3, 4), over(cloth((150, 150, 150)), (("top",), lambda x, y, w, h: dabs[0])))
    sitter = pixels(["rrrrrrrr", "rrrkkrrr", "rrkkkkrr", "rrkkkkrr", "rrrkkrrr", "rkkkkkkr", "kkkkkkkk", "kkkkkkkk"], {"r": (150, 50, 44), "k": (20, 16, 20)}, 0, 1)      # you, before the face goes on
    f.box("counter", (8, -11, -17), (8, 10, 1), over(cloth((226, 218, 200)), (("front",), sitter)))
    f.box("counter", (9, -12, -16), (1, 12, 1), cloth(WOOD))
    f.box("counter", (14, -12, -16), (1, 12, 1), cloth(WOOD))
    f.box("counter", (8, -1, -18.5), (8, 1, 3), cloth(WOOD))
    return f.finish()


def smith():
    """An anvil for a head, and nowhere else to do the hammering."""
    f = Figure(4405)
    cloth, over = f.cloth, f.over
    skin, hide, iron = (124, 86, 70), (88, 58, 40), (74, 76, 86)
    hot = lambda c: lambda *a: lit(mul(c, f.rng.uniform(0.86, 1.0)))
    f.part("body", None, (0, 13, 0), (0.04, 0, 0))
    f.box("body", (-9, -14, -5), (18, 13, 11), cloth(skin, 6))
    f.box("body", (-8, -1, -5), (16, 12, 10), cloth((60, 54, 56), folds=4))
    f.box("body", (-7, -11, -6), (14, 20, 1), over(cloth(hide, folds=7), (("front",), lambda x, y, w, h: mul(hide, 0.6) if y in (0, 9) else None)))
    for x in (-6, 4):
        f.box("body", (x, -14.3, -5.4), (2, 4, 11), cloth(hide))
    f.part("head", "body", (0, -14, 0))
    metal = over(cloth(iron, 5), (("top",), lambda x, y, w, h: mul(iron, 1.35)))
    f.box("head", (-4, -2, -4), (8, 2, 8), metal)
    f.box("head", (-3, -5, -3), (6, 3, 6), metal)
    f.box("head", (-5, -11, -5), (10, 6, 9), over(metal, (("front",), pixels(["..........", "..........", ".eee..eee.", "..ee..ee..", "..........", ".kkkkkkkk."], {"e": lit((255, 140, 44)), "k": (30, 28, 32)}))))
    f.box("head", (-8, -11, -3), (3, 4, 6), metal)
    f.box("head", (5, -11, -3), (4, 4, 6), metal)
    f.box("head", (9, -11, -2), (3, 2, 4), metal)
    f.box("head", (12, -11, -1), (2, 1, 2), metal)
    f.part("piece", "head", (0, -11, -1))                                                            # what he is making, lying across it
    f.box("piece", (-9, -1, -1), (16, 1, 2), hot((255, 150, 50)))
    f.box("piece", (7, -1, -1), (3, 1, 2), cloth(IRON))
    f.box("piece", (10, -1.5, -2), (1, 2, 4), cloth(GOLD))
    f.box("piece", (11, -1, -1), (4, 1, 2), cloth(hide))
    for s, side in ((-1, "right"), (1, "left")):                                                    # both arms go up to it
        f.part(side + "_arm", "body", (9 * s, -11, 0), (0, 0, -2.25 * s))
        f.part(side + "_fore", side + "_arm", (0, 7, 0), (0, 0, -0.95 * s))
        f.box(side + "_arm", (-2.5, -2, -2.5), (5, 9, 5), cloth(skin, 6))
        f.box(side + "_fore", (-2, -1, -2), (4, 9, 4), over(cloth(skin, 6), (SIDES, lambda x, y, w, h: hide if y > 5 else None)))
        f.box(side + "_fore", (-2.5, 8, -2.5), (5, 3, 5), cloth(hide))
    f.part("tool", "right_fore", (0, 9.5, 0))
    f.box("tool", (-10, -0.5, -0.5), (12, 1, 1), cloth(WOOD))
    f.box("tool", (-13, -3, -2), (4, 6, 4), cloth((110, 112, 122)))
    f.part("counter", None, (0, 8, 0))
    f.box("counter", (-1, -6, -22), (8, 6, 8), over(cloth((66, 60, 60), folds=4), (("top",), lambda x, y, w, h: lit((255, 110 + (x * 31 + y * 17) % 60, 40)) if (x * 5 + y * 3) % 4 == 0 else (34, 30, 32))))
    f.box("counter", (8, -7, -20), (7, 7, 7), over(cloth((150, 154, 164)), (("front",), lambda x, y, w, h: (20, 20, 24) if y == 3 and 0 < x < 6 or x == 3 and y > 3 else None)))
    f.box("counter", (11, -10, -20), (1, 3, 8), cloth((150, 40, 36)))
    f.box("counter", (-8, -1, -18), (7, 1, 2), cloth((150, 154, 164)))
    f.box("counter", (-8, -1, -14.5), (6, 1, 3), over(cloth(IRON), (("top",), lambda x, y, w, h: "hole" if 0 < y < 2 and x > 1 else None)))
    return f.finish()


def brewer():
    """The hood is empty of everything but sleep. What is awake is in the glass."""
    f = Figure(4406)
    cloth, over = f.cloth, f.over
    robe, green, pale = (74, 58, 92), (56, 150, 84), (206, 206, 176)
    f.part("body", None, (0, 13, 0), (0.05, 0.06, 0))
    f.box("body", (-7, -3, -5), (14, 14, 10), cloth(robe, folds=4))
    glass = lambda face, x, y, w, h: (150, 214, 186) if x in (0, w - 1) or y in (0, h - 1) else (232, 250, 240) if face in SIDES and x == 2 and 2 <= y <= 6 or face in SIDES and (x, y) == (2, 8) else None
    f.box("body", (-8, -17, -7), (16, 14, 13), glass)
    f.box("body", (-7, -16, 2), (14, 13, 3), lambda face, x, y, w, h: lit(mul((30, 104, 62), 1.25 if (x * 3 + y * 5) % 7 == 0 else 1.0)) if face == "front" else green)
    f.box("body", (-7, -4, -6), (14, 1, 8), lambda *a: lit((30, 104, 62)))
    f.part("thing", "body", (0, -11, -1.5))
    f.box("thing", (-4.5, -4, -2.5), (9, 7, 4), over(cloth(pale, 6), (("front",), pixels([".........", ".........", ".........", ".........", ".........", "..mmmmm..", "........."], {"m": (120, 84, 78)}))))
    f.box("thing", (-2, 3, -1), (4, 2, 3), cloth(mul(pale, 0.85)))
    f.part("lid", "thing", (0, 0, 0))
    f.box("lid", (-2.5, -2.4, -2.7), (5, 3, 0), lambda face, x, y, w, h: (120, 100, 92) if y == 1 else mul(pale, 0.92))
    f.part("eye", "thing", (0, 0, 0))
    f.box("eye", (-3, -3.2, -2.8), (6, 4, 0), pixelface(["wwwwww", "wwkkww", "wwkkww", "wwwwww"], {"w": lit((255, 236, 120)), "k": (12, 10, 10)}))
    for s, side in ((-1, "palm_r"), (1, "palm_l")):
        f.part(side, "body", (6 * s, -11, -6.1))
        f.box(side, (-1.5, -1, 0), (3, 3, 1), cloth(pale))
        for i in range(3):
            f.box(side, (-1.5 + i, -3, 0), (1, 2, 1), cloth(mul(pale, 0.95)))
    for i, (x, z) in enumerate(((-5, -3), (5, -1), (0, 1))):
        f.part("bubble%d" % i, "body", (x, -4, z))
        f.box("bubble%d" % i, (-0.5, -0.5, -0.5), (1, 1, 1), lambda *a: lit((170, 255, 200)))
    f.box("body", (-8, -19, -6), (16, 3, 11), cloth(robe, folds=4), 0.3)
    f.part("head", "body", (0, -18, -2), (0.62, 0, 0.16))                                              # asleep, or worse
    f.box("head", (-4, -8, -4), (8, 8, 8), over(cloth(robe), (("front",), lambda x, y, w, h: "hole" if 0 < x < 7 and 1 < y else None)))
    f.box("head", (-3, -7, -3), (6, 7, 6), over(cloth((150, 140, 136)), (("front",), pixels(["......", "......", "kk..kk", "......", "......", ".kkkk.", "......"], {"k": (84, 70, 72)}))))
    f.box("head", (-2, -10, -1), (4, 3, 6), cloth(mul(robe, 0.85)))
    reach(f, 9, -14, (4, 3), cloth(robe), cloth(mul(robe, 1.2)), cloth((150, 140, 136)))
    f.part("tool", "right_fore", (0, 10, 0), (0.1, 0, 0))
    f.box("tool", (-0.5, -0.5, -6), (1, 1, 10), cloth((200, 196, 186)))
    bench(f, WOOD, (92, 72, 52), lambda x, y, w, h: (54, 42, 32))
    flasks = ((214, 70, 90), (90, 150, 230), (240, 190, 70), (170, 90, 210))
    for i, (x, z) in enumerate(((0.5, -21), (4, -21), (0.5, -17.5), (4, -17.5))):                    # low, so as not to hide what is behind them
        f.box("counter", (x, -7, z), (2, 1, 2), lambda *a, c=flasks[i]: lit(c))
    f.box("piece", (-2.5, -3, -2.5), (5, 3, 5), over(cloth((176, 172, 166)), (("top",), lambda x, y, w, h: lit((90, 220, 120)) if 0 < x < w - 1 and 0 < y < h - 1 else None)))
    f.box("counter", (8, -2, -20), (7, 2, 7), cloth(IRON))
    f.box("counter", (9.5, -6, -18.5), (4, 4, 4), lambda face, x, y, w, h: lit((214, 70, 90)) if y > 1 or face == "bottom" else (210, 230, 226))
    f.box("counter", (10.5, -9, -17.5), (2, 3, 2), cloth((190, 214, 208)))
    return f.finish()


def pixelface(rows, key):
    return lambda face, x, y, w, h: key.get(rows[y][x]) if face == "front" else None


def collector():
    """Six hands, so as not to lose count."""
    f = Figure(4407)
    cloth, over = f.cloth, f.over
    robe = (88, 34, 62)
    gold = cloth(GOLD, 12)
    f.part("body", None, (0, 13, 0), (0.05, 0, 0))
    f.box("body", (-6, -15, -4), (12, 26, 8), over(cloth(robe, folds=4), (("front",), lambda x, y, w, h: GOLD if x in (5, 6) or y % 6 == 5 and 3 < x < 8 else None)))
    f.box("body", (-8, -17, -6), (16, 2, 12), over(gold, (ALL, lambda x, y, w, h: mul(GOLD, 0.7) if x % 2 else None)))
    f.part("head", "body", (0, -17, -0.5))
    f.box("head", (-4, -9, -3), (8, 9, 7), cloth(mul(robe, 0.7)))
    f.box("head", (-4, -9, -4), (8, 9, 1), over(gold, (("front",), pixels(["........", "........", ".dd..dd.", ".kk..kk.", "...dd...", "........", ".k....k.", "..kkkk..", "........"], {"k": (86, 52, 20), "d": mul(GOLD, 0.7)}))))
    f.part("scream", "head", (0, 0, 0))                                                              # the eyes, when they open
    f.box("scream", (-4, -9, -4.1), (8, 9, 0), pixelface(["........", "........", ".kkk.kkk", ".kwk.kwk", ".kkk.kkk", "........", ".k....k.", ".kkkkkk.", "........"], {"k": (18, 10, 8), "w": lit((255, 250, 220))}))
    f.box("head", (-4.5, -11, -4.5), (9, 2, 9), over(gold, (SIDES, lambda x, y, w, h: (190, 40, 60) if x % 4 == 2 and y == 1 else None)))
    for i, x in enumerate((-4.5, -1.5, 1.5)):
        f.box("head", (x + 0.5, -14 - (i == 1) * 2, -4.5), (2, 3 + (i == 1) * 2, 1), gold)
    sleeve = cloth(mul(robe, 1.15))
    reach(f, 6, -13, (3, 2), sleeve, gold, gold, True)
    for n, (y, up, bend) in enumerate(((-14, 2.35, 0.75), (-9, 1.05, 0.75)), 2):                      # two pairs more: one held high, one out to the sides
        for s, side in ((-1, "right"), (1, "left")):
            a, b = "%s_arm%d" % (side, n), "%s_fore%d" % (side, n)
            f.part(a, "body", (6 * s, y, 1), (-0.25 if n == 2 else -0.5, 0, -up * s))
            f.part(b, a, (0, 7, 0), (-0.3 if n == 2 else -0.9, 0, (-bend if n == 2 else bend) * s))
            f.box(a, (-1.5, -2, -1.5), (3, 6, 3), sleeve)
            f.box(a, (-1, 3, -1), (2, 5, 2), gold)
            f.box(b, (-1, -1, -1), (2, 8, 2), gold)
            for i in range(3):
                f.box(b, (-1.6 + 1.1 * i, 7, -0.5), (1, 3, 1), gold)
            f.box(b, (-1, 9.5, -1.6), (2, 2, 1), cloth(mul(GOLD, 1.2)))
    bench(f, WOOD, (110, 60, 44), lambda x, y, w, h: mul(GOLD, 0.8 + 0.12 * ((x * 3 + y * 5) % 4)))
    f.box("counter", (0, -7.5, -21), (6, 2, 6), over(cloth(GOLD, 14), (ALL, lambda x, y, w, h: (60, 190, 110) if (x * 5 + y * 3) % 11 == 0 else None)))
    coins = over(cloth(GOLD, 6), (SIDES, lambda x, y, w, h: mul(GOLD, 0.66) if y % 2 else None))
    f.box("piece", (-3.5, -4, -1.5), (3, 4, 3), coins)
    f.box("piece", (0.5, -2, -1.5), (3, 2, 3), coins)
    for (x, z, h) in ((8, -20, 6), (12, -20, 3), (8, -16, 4), (12, -16, 8)):
        f.box("counter", (x, -h, z), (3, h, 3), coins)
    return f.finish()


# ---------------------------------------------------------------------------------------------------- the Cemetery's

GRAVE, SOIL, ROT, SLATE = (96, 98, 110), (74, 54, 42), (150, 152, 128), (108, 112, 124)


def dead_gardener():
    """Buried to the chest in the bed she keeps. The lilies have come up through the only two holes there were."""
    f = Figure(4501)
    cloth, over = f.cloth, f.over
    lily, stem = (236, 234, 226), (74, 104, 66)
    turf = over(cloth(SOIL, 12), (("top",), lambda x, y, w, h: (66, 82, 52) if (x * 3 + y * 5) % 7 < 2 else None))
    f.part("mound", None, (0, 13, 0))
    f.box("mound", (-14, 1, -9), (28, 10, 16), turf)
    f.box("mound", (-10, -3, -7), (20, 4, 13), turf)
    f.box("mound", (-7, -6, -5), (14, 3, 10), turf)
    f.part("stone", None, (0, 13, 6), (-0.05, 0, 0.09))                                               # hers
    slab = over(cloth(GRAVE), (ALL, lambda x, y, w, h: (78, 92, 70) if (x * 7 + y * 3) % 19 == 0 else None))
    f.box("stone", (-9, -27, 0), (18, 27, 3), slab)
    f.box("stone", (-7, -30, 0), (14, 3, 3), slab)
    f.part("body", None, (0, 9, -1), (0.10, 0.06, 0))
    shroud = over(cloth((112, 108, 100), folds=4), (ALL, lambda x, y, w, h: "hole" if y == h - 1 and x % 3 == 0 else None))
    f.box("body", (-6, -11, -3), (12, 10, 6), shroud)
    f.box("body", (-7, -12, -3.5), (14, 4, 7), shroud)
    f.part("head", "body", (0, -12, -1), (0, -0.06, 0))
    f.part("skull", "head", (0, 0, 0))
    f.box("skull", (-4.5, -9, -5), (9, 7, 9), over(cloth(BONE, 5), (("front",), pixels(
        [".........", ".........", ".kkk.kkk.", ".kkk.kkk.", ".kkk.kkk.", "....k....", "........."], {"k": PIT})), (ALL, lambda x, y, w, h: (110, 120, 88) if (x * 5 + y * 3) % 17 == 0 else None)))
    f.box("skull", (-3.5, -2, -5), (7, 2, 6), over(cloth(BONE), (("front",), lambda x, y, w, h: PIT if x % 2 else TOOTH)))
    for s, side in ((-1, "r"), (1, "l")):                                                             # shut while she works; open, there is something to see with
        f.part("stalk_" + side, "skull", (2 * s, -5.5, -4.5), (0, -0.55 * s, 0))
        f.box("stalk_" + side, (-0.5, -0.5, -4), (1, 1, 6), cloth(stem))
        f.part("bud_" + side, "stalk_" + side, (0, 0, -4))
        f.box("bud_" + side, (-1, -1, -3), (2, 2, 3), over(cloth(lily), (ALL, lambda x, y, w, h: stem if (x + y) % 3 == 2 else None)))
        f.part("bloom_" + side, "stalk_" + side, (0, 0, -4))
        f.box("bloom_" + side, (-3.5, -3.5, -0.6), (7, 7, 0), pixelface(["..p.p..", ".ppppp.", "pppqppp", ".pqqqp.", "pppqppp", ".ppppp.", "..p.p.."], {"p": lily, "q": (196, 196, 176)}))
        f.box("bloom_" + side, (-1.5, -1.5, -1.5), (3, 3, 1), over(cloth(PIT), (("front",), pixels(["...", ".b.", "..."], {"b": lit(BLUE)}))))
    f.part("wreath", "head", (0, -9, 0), (0, 0, 0.05))
    for i in range(10):
        a = i * math.tau / 10
        f.box("wreath", (4.6 * math.cos(a) - 1.5, -1.5 - (i % 3) * 0.4, 4.6 * math.sin(a) - 1.5), (3, 2, 3), cloth(((70, 84, 56), (60, 74, 50), (92, 80, 62))[i % 3], 10))
    reach(f, 6.5, -10, (4, 2), shroud, cloth(BONE), cloth(BONE), True)
    bench(f, (92, 76, 62), (76, 62, 54), lambda x, y, w, h: SOIL)
    for i, (x, z) in enumerate(((0, -21), (3.5, -21), (0, -17.5), (3.5, -17.5))):                     # what she grows
        f.box("counter", (x, -8.3, z), (3, 3, 3), over(cloth(BONE if i != 1 else (92, 116, 70)), (("front",), lambda x, y, w, h, i=i: PIT if i != 1 and y == 1 and x != 1 else None)))
    f.box("piece", (-2.5, -2, -2), (5, 2, 4), cloth(SOIL))
    f.box("piece", (-0.5, -5, -0.5), (1, 3, 1), cloth(stem))
    f.box("piece", (-1.5, -7, -1.5), (3, 2, 3), cloth(lily))
    f.box("counter", (9, -4, -19), (6, 4, 6), over(cloth(GRAVE), (("top",), lambda x, y, w, h: SOIL if 0 < x < w - 1 and 0 < y < h - 1 else None)))
    for i, (x, h) in enumerate(((9.5, 5), (10.8, 6), (12.1, 6), (13.4, 5))):                                          # a hand coming up nicely
        f.box("counter", (x, -4 - h, -16.5), (1, h, 1), over(cloth(BONE), (SIDES, lambda x, y, w, h: mul(BONE, 0.65) if y % 3 == 2 else None)))
    return f.finish()


LETTERS = {"Y": ("k.k", "k.k", ".k.", ".k.", ".k."), "O": ("kkk", "k.k", "k.k", "k.k", "kkk"), "U": ("k.k", "k.k", "k.k", "k.k", "kkk")}


def dead_mason():
    """His head is a headstone, and he does the lettering himself. He leaves the name until he has seen who it is."""
    f = Figure(4502)
    cloth, over = f.cloth, f.over
    coat = (58, 60, 72)
    f.part("body", None, (0, 13, 0), (0.06, 0, 0))
    f.box("body", (-7, -13, -5), (14, 24, 10), cloth(coat, folds=4))
    f.box("body", (-8, -15, -5.5), (16, 5, 11), cloth(mul(coat, 0.8)))
    f.box("body", (-5, -9, -6), (10, 16, 1), over(cloth((104, 98, 92)), (("front",), lambda x, y, w, h: (74, 68, 66) if y == 7 else None)))
    f.part("head", "body", (0, -14, 0))
    stone = over(cloth(SLATE, 6), (ALL, lambda x, y, w, h: (84, 100, 78) if (x * 7 + y * 5) % 23 == 0 else None))
    f.box("head", (-8, -13, -2.5), (16, 13, 5), over(stone, (("front",), lambda x, y, w, h: mul(SLATE, 0.62) if x in (1, 14) or y == h - 2 and 0 < x < 15 else None)))
    f.box("head", (-7, -16, -2.5), (14, 3, 5), over(stone, (("front",), lambda x, y, w, h: mul(SLATE, 0.62) if x in (0, 13) and y > 0 or y == 1 and x in (1, 12) else None)))
    f.box("head", (-5, -18, -2.5), (10, 2, 5), over(stone, (("front",), lambda x, y, w, h: mul(SLATE, 0.62) if y == 1 else None)))
    f.box("head", (-9, -1, -4), (18, 2, 8), stone)
    f.part("blank", "head", (0, 0, 0))                                                               # a skull and a rule under it: the name is not in yet
    f.box("blank", (-5.5, -14, -2.7), (11, 11, 0), pixelface(["...........", "...kkkkk...", "..kk.k.kk..", "...kkkkk...", "....k.k....", "...........", ".kkkkkkkkk.", "...........", "...........", ".kkkkkkkkk.", "..........."], {"k": mul(SLATE, 0.5)}))
    f.part("named", "head", (0, 0, 0))
    rows = ["." * 11] * 3 + [".".join(LETTERS[c][r] for c in "YOU") for r in range(5)] + ["." * 11] * 3
    rows[9] = "kkkkkkkkkkk"
    f.box("named", (-5.5, -14, -2.75), (11, 11, 0), pixelface(rows, {"k": lit((150, 225, 255))}))
    reach(f, 8.5, -11, (5, 3), cloth(coat), cloth(mul(coat, 1.2)), cloth(BONE), True)
    f.part("tool", "right_fore", (0, 9.5, 0), (-0.2, 0, 0))
    f.box("tool", (-0.5, -0.5, -7), (1, 1, 8), cloth(WOOD))
    f.box("tool", (-1.5, -2.5, -9), (3, 5, 3), cloth(IRON))
    f.box("left_fore", (-0.5, 9, -0.5), (1, 1, 7), cloth((150, 154, 164)))
    bench(f, (92, 76, 62), (70, 66, 68), lambda x, y, w, h: (86, 88, 98))
    for (x, y, z, w, h) in ((0, -11, -20.5, 6, 5), (1, -12, -20.5, 4, 1)):                              # samples
        f.box("counter", (x, y, z), (w, h, 2), over(stone, (("front",), lambda x, y, w, h: mul(SLATE, 0.5) if h == 5 and (y in (1, 3) and 0 < x < 5) else None)))
    f.box("counter", (0.5, -8, -17), (5, 2, 3), cloth(mul(SLATE, 0.85)))
    f.box("piece", (-3.5, -2, -2.5), (7, 2, 5), over(cloth(SLATE), (("top",), lambda x, y, w, h: mul(SLATE, 0.5) if y in (1, 3) and 0 < x < 5 else None)))
    f.box("counter", (9, -13, -17), (6, 13, 2), over(stone, (("front",), pixels(["......", "..kk..", ".kkkk.", "..kk..", "..kk..", "......", ".kkkk.", "......", ".kkkk."], {"k": mul(SLATE, 0.5)}))))
    f.box("counter", (8, -1, -18.5), (8, 1, 5), stone)
    return f.finish()


def dead_fletcher():
    """They hung him in a cage at the crossroads. He has had a long time to get his arms out through the bars."""
    f = Figure(4503)
    cloth, over = f.cloth, f.over
    rust, rag = (112, 78, 64), (82, 70, 62)
    bar = cloth(rust, 12, 1.0)
    f.part("cage", None, (0, -19, 0))                                                                 # hangs from the roof, so everything hangs from it
    f.box("cage", (-0.5, -8, -0.5), (1, 8, 1), over(bar, (SIDES, lambda x, y, w, h: mul(rust, 0.5) if y % 2 else None)))
    f.box("cage", (-3, 0, -3), (6, 1, 6), bar)
    for y, r in ((2, 5.5), (14, 6.5), (26, 6.5), (37, 5)):
        for s in (-1, 1):
            f.box("cage", (-r, y, r * s - 0.5), (round(2 * r), 1, 1), bar)
            f.box("cage", (r * s - 0.5, y, -r), (1, 1, round(2 * r)), bar)
    for (x, z) in ((-6, -6), (6, -6), (-6, 6), (6, 6), (0, 6.2), (-6.2, 0), (6.2, 0)):
        f.box("cage", (x - 0.5, 2, z - 0.5), (1, 36, 1), bar)
    f.box("cage", (-5, 38, -5), (10, 1, 10), bar)
    f.part("body", "cage", (0, 34, 0), (0.12, 0, 0))
    ribs = over(cloth(BONE), (SIDES, lambda x, y, w, h: "hole" if y % 3 == 2 and x not in (w // 2, w // 2 - 1) else None), (("bottom", "top"), lambda x, y, w, h: "hole"))
    f.box("body", (-1, -18, 1), (2, 18, 2), cloth(BONE))
    f.box("body", (-4, -18, -2.5), (8, 9, 6), ribs)
    f.box("body", (-4, -5, -2.5), (8, 6, 5), over(cloth(rag, folds=3), (SIDES, lambda x, y, w, h: "hole" if y == h - 1 and x % 3 else None)))
    f.box("body", (-3.5, 1, -1), (2, 4, 2), cloth(BONE))
    f.box("body", (1.5, 1, -1), (2, 4, 2), cloth(BONE))
    f.part("head", "body", (0, -18, -0.5), (0.1, 0, 0))
    f.box("head", (-3.5, -8, -4), (7, 6, 7), over(cloth(BONE, 5), (("front",), pixels([".......", ".......", "kkk.kkk", "kek.kek", "kkk.kkk", "...k..."], {"k": PIT, "e": lit(BLUE)}))))
    f.part("jaw", "head", (0, -2, 1), (0.1, 0, 0))
    f.box("jaw", (-2.5, 0, -5), (5, 2, 5), over(cloth(BONE), (("front",), lambda x, y, w, h: PIT if y == 0 and x % 2 else None)))
    f.box("head", (-4, -10, -4.5), (8, 3, 8), over(cloth(rag, folds=3), (SIDES, lambda x, y, w, h: "hole" if y == 2 and x % 2 else None)))
    reach(f, 5, -16, (2, 2), cloth(BONE), cloth(BONE), cloth(BONE), True)
    bench(f, (92, 76, 62), (76, 62, 54), lambda x, y, w, h: ((40, 38, 50), (150, 152, 160), (70, 110, 150))[(x + y * 2) % 3])
    f.box("piece", (-4, -1, -0.5), (9, 1, 1), cloth(BONE))
    f.box("piece", (3, -1.5, -1), (2, 2, 2), cloth((40, 38, 50)))
    f.box("counter", (9, -5, -19), (5, 5, 5), over(cloth(BONE, 5), (("front",), pixels([".....", "kk.kk", "kk.kk", "..k..", "k.k.k"], {"k": PIT}))))              # he keeps them in a friend
    for (x, z, h) in ((9.5, -18.5, 7), (12, -18, 9), (10.5, -16, 6), (12.5, -15.5, 8)):
        f.box("counter", (x, -5 - h, z), (1, h, 1), over(cloth((130, 120, 100)), (SIDES, lambda x, y, w, h: ((70, 110, 150), (40, 38, 50))[int(h) % 2] if y < 3 else None)))
    return f.finish()


def dead_painter():
    """She paints them as they were, from the masks. Behind her own there is nothing but the eyes of all the others."""
    f = Figure(4504)
    cloth, over = f.cloth, f.over
    veil, plaster = (34, 32, 42), (226, 222, 212)
    hem = (SIDES, lambda x, y, w, h: "hole" if y > h - 4 and (x * 7) % 5 < y - (h - 4) else None)
    f.part("body", None, (0, 13, 0), (0.05, 0.06, 0))
    f.box("body", (-7, -13, -5), (14, 24, 10), cloth(veil, 4, folds=3))
    f.box("body", (-8, -15, -6), (16, 12, 12), over(cloth(mul(veil, 1.3), 4, folds=4), hem))
    f.part("head", "body", (0, -14, -0.5))
    f.box("head", (-5, -13, -4), (10, 13, 9), over(cloth(mul(veil, 1.3), 4, folds=3), (("front",), lambda x, y, w, h: PIT if 1 <= x <= 8 and 2 <= y else None)))
    f.box("head", (-6, -14, -5), (12, 3, 11), cloth(mul(veil, 1.45), 4))
    f.box("head", (-6, -11, -5), (1, 12, 10), over(cloth(mul(veil, 1.45), 4), hem))
    f.box("head", (5, -11, -5), (1, 12, 10), over(cloth(mul(veil, 1.45), 4), hem))
    f.part("eyes", "head", (0, 0, 0))
    f.box("eyes", (-4, -11, -4.2), (8, 11, 0), pixelface(["........", "w..w....", "......w.", ".w......", "....w..w", "........", "w.w.....", ".....w..", ".w......", "...w..w.", "........"], {"w": lit((214, 240, 255))}))
    f.part("mask", "head", (0, -10.5, -4.6))
    f.box("mask", (-4, 0, -1), (8, 11, 1), over(cloth(plaster, 4), (("front",), pixels(["........", "........", ".dd..dd.", ".kk..kk.", "...dd...", "...dd...", "........", "..kkkk..", "...dd...", "........", "k......k"], {"d": mul(plaster, 0.78), "k": (70, 62, 66)}))))
    f.box("mask", (-1, 4, -2), (2, 2, 1), cloth(plaster, 4))
    reach(f, 7.5, -11, (4, 2), cloth(mul(veil, 1.2), 4), cloth(mul(veil, 1.4), 4), cloth(ROT), True)
    f.part("tool", "right_fore", (0, 10, 0), (0.2, 0, 0.2))
    f.box("tool", (-0.5, -0.5, -7), (1, 1, 9), cloth(BONE))
    f.box("tool", (-1, -1, -9), (2, 2, 2), cloth((30, 26, 34)))
    bench(f, (92, 76, 62), (62, 54, 58), lambda x, y, w, h: (40, 34, 40))
    face = pixels(["......", ".k..k.", "......", "..kk..", "......"], {"k": (70, 62, 66)})
    for (x, y, z) in ((0, -11, -21), (1.5, -9.5, -17)):                                                # other people
        f.box("counter", (x, y, z), (6 if z < -20 else 5, 5 if z < -20 else 4, 1), over(cloth(plaster, 4), (("front",), face)))
    f.box("piece", (-2.5, -1, -3), (5, 1, 6), over(cloth(plaster, 4), (("top",), pixels([".....", ".k.k.", ".....", ".kkk.", "....."], {"k": (70, 62, 66)}))))
    f.box("counter", (8, -12, -17), (8, 11, 1), over(cloth((60, 56, 64)), (("front",), pixels(["gggggggg", "g......g", "g.wwww.g", "g.kwwk.g", "g.wwww.g", "g..ww..g", "g.dddd.g", "gddddddg", "gddddddg", "g......g", "gggggggg"],
          {"g": (120, 104, 72), "w": plaster, "k": PIT, "d": (24, 22, 30)}))))
    f.box("counter", (8, -1, -18.5), (8, 1, 3), cloth((92, 76, 62)))
    return f.finish()


def dead_smith():
    """He makes the nails and the box they go in. This one he was asked to finish from the inside."""
    f = Figure(4505)
    cloth, over = f.cloth, f.over
    board, nail = (98, 72, 56), (150, 154, 168)
    plank = over(cloth(board, folds=4), (ALL, lambda x, y, w, h: nail if y in (1, h - 2) and x % 4 == 1 and h > 3 else None))
    f.part("body", None, (0, 13, 1), (-0.04, 0, 0))
    # the box: back, sides, and stepped shoulders
    f.box("body", (-8, -23, 4), (16, 34, 1), cloth(mul(board, 0.6), folds=4))
    for s in (-1, 1):
        f.box("body", (-9 if s < 0 else 8, -20, -4), (1, 31, 9), plank)
        f.box("body", (-7 if s < 0 else 6, -27, -4), (1, 7, 9), plank)
        f.box("body", (-9 if s < 0 else 6, -21, -4), (3, 1, 9), plank)
    f.box("body", (-7, -28, -4), (14, 1, 9), plank)
    f.box("body", (-7, -27, 4), (14, 5, 1), cloth(mul(board, 0.6), folds=4))
    f.box("body", (-8, -2, -3), (16, 13, 7), cloth((40, 34, 38), folds=4))
    f.part("inside", "body", (0, -4, 0))                                                               # who is in it
    ribs = over(cloth(BONE), (SIDES, lambda x, y, w, h: "hole" if y % 3 == 2 and x not in (w // 2, w // 2 - 1) else None), (("bottom", "top"), lambda x, y, w, h: "hole"))
    f.box("inside", (-1, -12, 2), (2, 13, 1), cloth(BONE))
    f.box("inside", (-5, -11, -2), (10, 9, 5), ribs)
    f.box("inside", (-3, -9, -1), (6, 5, 3), lambda *a: lit(BLUE) if f.rng.random() < 0.6 else lit((40, 130, 230)))
    f.part("head", "inside", (0, -12, 0))
    f.box("head", (-4, -8, -3), (8, 6, 7), over(cloth(BONE, 5), (("front",), pixels(["........", "........", ".kkk.kkk"[0:8], ".kek.kek"[0:8], ".kkk.kkk"[0:8], "....k..."], {"k": PIT, "e": lit(BLUE)}))))
    f.part("jaw", "head", (0, -2, 1), (0.1, 0, 0))
    f.box("jaw", (-3, 0, -4), (6, 2, 5), over(cloth(BONE), (("front",), lambda x, y, w, h: PIT if y == 0 and x % 2 else None)))
    f.part("lid", "body", (9, 0, -5))                                                                  # hinged at his left
    f.box("lid", (-18, -20, -1), (18, 26, 1), over(plank, (("front",), lambda x, y, w, h: "hole" if y == 6 and x in (5, 6, 11, 12) else None)))
    f.box("lid", (-16, -28, -1), (14, 8, 1), plank)
    f.box("lid", (-10, -16, -1.6), (2, 12, 1), cloth(IRON))
    f.box("lid", (-12, -13, -1.6), (6, 2, 1), cloth(IRON))
    for (x, y) in ((-16, -18), (-3, -18), (-16, 3), (-3, 3), (-14, -26), (-5, -26)):                    # driven from the inside
        f.box("lid", (x, y, -3), (1, 1, 2), cloth(nail))
    for s, side in ((-1, "right"), (1, "left")):
        f.part(side + "_arm", "body", (9.5 * s, -15, 0), (-0.45, 0, -0.35 * s))
        f.part(side + "_fore", side + "_arm", (0, 7, 0), (-1.15, 0, 0.25 * s))
        f.box(side + "_arm", (-1.5, -1, -1.5), (3, 8, 3), cloth(BONE))
        f.box(side + "_arm", (-2.5, -2, -2.5), (5, 5, 5), over(cloth((58, 60, 72)), (SIDES, lambda x, y, w, h: "hole" if y == 4 and x % 2 else None)))
        f.box(side + "_fore", (-1, -1, -1), (2, 10, 2), cloth(BONE))
        f.box(side + "_fore", (-1.5, 8, -1.5), (3, 3, 3), cloth(BONE))
    f.part("tool", "right_fore", (0, 9.5, 0), (-0.2, 0, 0))
    f.box("tool", (-0.5, -0.5, -7), (1, 1, 9), cloth(WOOD))
    f.box("tool", (-2, -3, -10), (4, 6, 4), cloth((92, 94, 106)))
    f.part("counter", None, (0, 8, 0))
    f.box("counter", (-9, -1, -19), (9, 1, 8), cloth(IRON))
    f.part("piece", "counter", (-4.5, -1, -15))
    f.box("piece", (-3, -1, -0.5), (6, 1, 1), lambda *a: lit((130, 210, 255)))
    f.box("counter", (-1, -6, -22), (8, 6, 8), over(cloth((66, 66, 76), folds=4), (("top",), lambda x, y, w, h: lit(BLUE) if (x * 5 + y * 3) % 4 == 0 else (30, 32, 40))))
    f.box("counter", (8, -4, -20), (7, 4, 7), over(cloth(board), (("top",), lambda x, y, w, h: nail if (x + y) % 2 and 0 < x < 6 and 0 < y < 6 else PIT if 0 < x < 6 and 0 < y < 6 else None)))
    for (x, z) in ((9, -18), (11.5, -16), (13, -18.5)):
        f.box("counter", (x, -7, z), (1, 4, 1), cloth(nail))
    return f.finish()


def dead_brewer():
    """Everybody takes the beak for a mask."""
    f = Figure(4506)
    cloth, over = f.cloth, f.over
    coat, hide, wet = (44, 42, 52), (202, 190, 164), (128, 34, 44)
    f.part("body", None, (0, 13, 0), (0.08, 0.06, 0))
    f.box("body", (-7, -13, -5), (14, 24, 10), over(cloth(coat, 4, folds=4), (("front",), lambda x, y, w, h: (150, 130, 80) if x == 7 and y % 4 == 1 else None)))
    f.box("body", (-8, -16, -6), (16, 7, 12), over(cloth(mul(coat, 1.35), 4, folds=3), (SIDES, lambda x, y, w, h: "hole" if y == h - 1 and x % 3 == 0 else None)))
    f.part("head", "body", (0, -15, -1), (0.05, -0.05, 0))
    f.box("head", (-4.5, -9, -4), (9, 9, 9), over(cloth(mul(coat, 1.2), 4), (("front",), pixels(["hhhhhhhhh", "hhhhhhhhh", "hkkkhkkkh", "hkekhkekh", "hkkkhkkkh", "hhhhhhhhh", "hhhhhhhhh", "hhhhhhhhh", "hhhhhhhhh"], {"h": hide, "k": (40, 32, 30), "e": lit((190, 235, 255))}))))
    f.box("head", (-8, -10, -8), (16, 1, 16), cloth(mul(coat, 0.9), 4))
    f.box("head", (-4.5, -16, -4.5), (9, 6, 9), over(cloth(mul(coat, 0.9), 4), (SIDES, lambda x, y, w, h: (104, 96, 74) if y == h - 1 else None)))
    teeth = lambda x, y, w, h: TOOTH if x % 2 == 0 else wet
    f.part("beak", "head", (0, -4, -4))                                                               # the upper half: it lifts
    f.box("beak", (-2, -1.5, -6), (4, 2, 6), over(cloth(hide), (("bottom",), lambda *a: wet), (("front", "left", "right"), lambda x, y, w, h: mul(hide, 0.75) if y == 0 else None)))
    f.box("beak", (-1.5, -1, -11), (3, 2, 5), over(cloth(hide), (("bottom",), lambda *a: wet)))
    f.box("beak", (-1, 0, -14), (2, 2, 3), cloth(mul(hide, 0.8)))
    f.box("beak", (-1.8, 0.5, -11), (0, 1, 11), lambda face, x, y, w, h: TOOTH if x % 2 else None)
    f.box("beak", (1.8, 0.5, -11), (0, 1, 11), lambda face, x, y, w, h: TOOTH if x % 2 else None)
    f.part("jaw", "head", (0, -3, -4))
    f.box("jaw", (-1.8, 0, -10), (3, 1, 10), over(cloth(mul(hide, 0.9)), (("top",), lambda *a: wet)))
    f.box("jaw", (-1.7, -1, -10), (0, 1, 10), lambda face, x, y, w, h: TOOTH if x % 2 else None)
    f.box("jaw", (1.1, -1, -10), (0, 1, 10), lambda face, x, y, w, h: TOOTH if x % 2 else None)
    f.part("tongue", "jaw", (0, -0.6, 0))
    f.box("tongue", (-0.8, -0.4, -9), (1, 1, 9), cloth((170, 60, 72)))
    reach(f, 7.5, -12, (5, 3), cloth(coat, 4), cloth(mul(coat, 1.2), 4), cloth((112, 84, 62)), True)
    f.part("tool", "right_fore", (0, 11, 0), (0.1, 0, 0))
    f.box("tool", (-0.5, -0.5, -7), (1, 1, 9), cloth((190, 194, 204)))
    bench(f, (92, 76, 62), (62, 54, 58), lambda x, y, w, h: (54, 46, 48))
    for i, (x, z) in enumerate(((0, -21), (3.5, -21), (0, -17.5), (3.5, -17.5))):                      # canopic jars
        f.box("counter", (x, -9, z), (3, 3, 3), over(cloth((206, 192, 156)), (SIDES, lambda x, y, w, h: (70, 110, 150) if y == 1 and x % 2 else None)))
        f.box("counter", (x + 0.5, -10, z + 0.5), (2, 1, 2), cloth(((60, 60, 72), (150, 110, 60))[i % 2]))
    f.box("piece", (-3, -2, -2), (6, 2, 4), over(cloth((214, 206, 186)), (ALL, lambda x, y, w, h: (180, 170, 148) if (x + y) % 3 == 0 else None)))      # something small, well wrapped
    glass = lambda face, x, y, w, h: (150, 190, 200) if x in (0, w - 1) or y in (0, h - 1) else None
    f.box("counter", (8, -11, -20), (8, 10, 8), glass)
    f.box("counter", (8, -12, -20), (8, 1, 8), cloth(IRON))
    f.box("counter", (8, -1, -20), (8, 1, 8), cloth(IRON))
    f.part("jarred", "counter", (12, -5, -16))                                                         # a customer
    f.box("jarred", (-2.5, -3.5, -2.5), (5, 6, 5), over(cloth(ROT, 5), (("front",), pixels([".....", ".....", "kk.kk", ".....", ".kkk.", "....."], {"k": (60, 52, 56)}))))
    f.part("awake", "jarred", (0, 0, 0))
    f.box("awake", (-2.5, -3.5, -2.65), (5, 6, 0), pixelface([".....", "ww.ww", "wk.kw", ".....", ".kkk.", ".kkk."], {"w": lit((214, 240, 255)), "k": PIT}))
    return f.finish()


def dead_collector():
    """He has not said a word since he dug it up. It does the selling."""
    f = Figure(4507)
    cloth, over = f.cloth, f.over
    coat, sack, skin = (74, 62, 54), (132, 112, 82), (140, 136, 128)
    f.part("body", None, (0, 13, 0), (0.30, 0, 0))
    f.box("body", (-6, -11, -4), (12, 22, 8), cloth(coat, folds=4))
    f.box("body", (-7, -12, -4.5), (14, 5, 9), cloth(mul(coat, 0.8)))
    f.part("head", "body", (0, -11, -3), (0.55, 0, 0.10))                                              # it hangs
    f.box("head", (-3.5, -6, -4), (7, 7, 7), over(cloth(skin), (("front",), pixels([".......", ".......", "kk...kk", ".......", "...d...", ".kkkkk.", "......."], {"k": (56, 46, 46), "d": mul(skin, 0.7)}))))
    f.box("head", (-4.5, -7, -6), (9, 2, 10), cloth(mul(coat, 0.7)))
    f.box("head", (-3.5, -9, -3), (7, 2, 6), cloth(mul(coat, 0.7)))
    burlap = over(cloth(sack, 9), (ALL, lambda x, y, w, h: mul(sack, 0.82) if (x + y) % 4 == 0 or (x - y) % 5 == 0 else None))
    f.part("sack", None, (0, -2, 5))                                                                   # over both shoulders, and a good deal bigger than he is
    f.box("sack", (-11, -12, -4), (22, 20, 10), burlap)
    f.box("sack", (-9, -15, -3), (18, 3, 8), burlap)
    f.box("sack", (-9, 8, -3), (18, 5, 8), burlap)
    f.box("sack", (-12.5, -8, -2), (25, 13, 7), burlap)
    f.box("sack", (-2, -18, -1), (4, 3, 4), burlap)
    f.box("sack", (-3, -16, -2), (6, 1, 6), cloth((92, 70, 44)))
    f.part("shut", "sack", (0, 0, 0))
    f.box("shut", (-9, -12, -4.2), (18, 9, 0), pixelface(["." * 18] * 4 + [".s.s.s.s.s.s.s.s..", "ssssssssssssssssss", ".s.s.s.s.s.s.s.s.."] + ["." * 18] * 2, {"s": (62, 46, 32)}))
    f.part("agape", "sack", (0, 0, 0))
    grin = ["..................", "...eee......eee...", "..eewwe....ewwee..", "...eee......eee...", ".k..............k.", "kktktktktktktktkkk", "kktktktktktktktkkk", ".kkkkkkkkkkkkkkkk.", "...ktktktktktktk.."]
    f.box("agape", (-9, -12, -4.3), (18, 9, 0), pixelface(grin, {"e": PIT, "w": lit((190, 235, 255)), "k": PIT, "t": TOOTH}))
    reach(f, 6.5, -9, (4, 3), cloth(coat), cloth(mul(coat, 1.15)), cloth(skin), True)
    bench(f, (92, 76, 62), (76, 62, 54), lambda x, y, w, h: SOIL)
    gold = cloth(GOLD, 14)
    f.box("counter", (0, -8, -21), (5, 2, 5), over(cloth(BONE), (("front",), pixels(["kk.kk", "k.k.k"], {"k": PIT}))))
    f.box("counter", (-0.5, -8.6, -21.5), (6, 1, 6), gold)                                                # somebody's crown, with somebody in it
    for x in (-0.5, 2, 4.5):
        f.box("counter", (x, -9.6, -21.5), (1, 1, 1), gold)
    f.box("piece", (-3, -1, -1.5), (3, 1, 3), gold)
    f.box("piece", (0.5, -1, -1), (2, 1, 2), cloth(BONE))
    f.box("counter", (9, -5, -19), (4, 5, 4), lambda face, x, y, w, h: IRON if x in (0, w - 1) or y in (0, h - 1) else lit((150, 225, 255)))
    f.box("counter", (10, -7, -18), (2, 2, 2), cloth(IRON))
    f.box("counter", (14, -22, -14), (1, 22, 1), cloth(WOOD))                                          # the spade
    f.box("counter", (12.5, -26, -14), (4, 6, 1), cloth((112, 114, 124)))
    return f.finish()


# ---------------------------------------------------------------------------------------------------- the Sunken Garden's

CLAY, MOSS, DROWNED, SLUDGE = (164, 92, 60), (86, 116, 54), (168, 186, 176), (52, 60, 46)


def garden_gardener():
    """The plant keeps the shop. It has potted the gardener."""
    f = Figure(4601)
    cloth, over = f.cloth, f.over
    green, vein, gum = (104, 148, 62), (74, 112, 48), (190, 52, 70)
    skin = over(cloth(green, 8), (ALL, lambda x, y, w, h: vein if (x + y * 2) % 7 == 0 else None))
    f.part("pot", None, (0, 24, 1))
    f.box("pot", (-8, -13, -7), (16, 13, 14), cloth(CLAY, 8))
    f.box("pot", (-9, -16, -8), (18, 4, 16), over(cloth(mul(CLAY, 1.12), 8), (("top",), lambda x, y, w, h: SOIL if 1 < x < w - 2 and 1 < y < h - 2 else None)))
    f.part("body", None, (0, 9, 1), (0.10, 0, 0))
    f.box("body", (-1.5, -13, -1.5), (3, 14, 3), skin)
    for s in (-1, 1):                                                                                 # leaves at its foot
        f.box("body", (-9 if s < 0 else 1, -3, -3), (8, 1, 5), over(cloth(green, 8), (ALL, lambda x, y, w, h: "hole" if h > 1 and (x in (0, w - 1)) and y in (0, h - 1) else None)))
    f.part("head", "body", (0, -13, 3), (0.05, 0, 0))
    spike = lambda face, x, y, w, h: (206, 214, 150) if x % 2 == 0 and (y < h - 1 or x % 4 == 0) else None
    for name, s in (("lobe_t", -1), ("lobe_b", 1)):                                                    # hinged at the back
        f.part(name, "head", (0, 0, 2), (0.10 * s, 0, 0))
        inner = ("bottom",) if s < 0 else ("top",)
        f.box(name, (-8, -4 if s < 0 else 0, -14), (16, 4, 14), over(skin, (inner, lambda x, y, w, h: gum if 0 < x < w - 1 and 0 < y < h - 1 else (226, 120, 110)),
              (inner, lambda x, y, w, h: (150, 30, 50) if (x * 5 + y * 3) % 11 == 0 else None)))
        f.box(name, (-7, -6 if s < 0 else 4, -12), (14, 2, 11), skin)
        f.box(name, (-8, 0 if s < 0 else -4, -14.2), (16, 4, 0), spike if s < 0 else (lambda face, x, y, w, h: (206, 214, 150) if x % 2 == 1 and (y > 0 or x % 4 == 1) else None))
        for side in (-8.2, 8.2):
            f.box(name, (side, 0 if s < 0 else -4, -13), (0, 4, 12), spike if s < 0 else (lambda face, x, y, w, h: (206, 214, 150) if x % 2 == 1 and (y > 0 or x % 4 == 1) else None))
    f.part("hat", "lobe_t", (0, -6, -7), (0, 0, 0.10))                                                # it was his
    weave = lambda face, x, y, w, h: mul(STRAW, 0.78 if (x // 2 + y // 2) % 2 else 1.0)
    f.box("hat", (-8, -1, -8), (16, 1, 16), weave)
    f.box("hat", (-4.5, -5, -4.5), (9, 4, 9), over(weave, (SIDES, lambda x, y, w, h: (92, 122, 58) if y == h - 1 else None)))
    f.part("left_in", "lobe_b", (3, 0, -6), (0, 0, 0.12))                                             # the last one to lean in
    f.box("left_in", (-1.5, -5, -1), (3, 5, 2), cloth((92, 104, 140)))
    f.box("left_in", (-1.5, -7, -1), (3, 2, 2), cloth((206, 168, 138)))
    for i in range(3):
        f.box("left_in", (-1.5 + i, -9, -0.5), (1, 2, 1), cloth((206, 168, 138)))
    reach(f, 5, -6, (2, 2), skin, skin, skin)
    for side in ("right", "left"):
        f.box(side + "_fore", (-3, 8, -2.5), (6, 1, 5), over(cloth(green, 8), (("top", "bottom"), lambda x, y, w, h: vein if y == 2 else "hole" if x in (0, 5) and y in (0, 4) else None)))
    bench(f, WOOD, (106, 92, 58), lambda x, y, w, h: SOIL)
    for i, (x, z) in enumerate(((0, -21), (3.5, -21), (0, -17.5), (3.5, -17.5))):
        f.box("counter", (x, -8.3, z), (3, 3, 3), cloth(((186, 60, 50), (226, 170, 60), (150, 70, 130), (120, 156, 60))[i], 12))
    f.box("piece", (-2.5, -2, -2), (5, 2, 4), cloth(SOIL))
    f.box("piece", (-0.5, -4, -0.5), (1, 2, 1), cloth(green))
    f.box("counter", (8.5, -4, -20), (7, 4, 7), over(cloth(CLAY, 8), (("top",), lambda x, y, w, h: SOIL if 0 < x < w - 1 and 0 < y < h - 1 else None)))
    f.part("potted", "counter", (12, -4, -16.5))                                                       # he needs watering
    man = (206, 168, 138)
    f.box("potted", (-2.5, -6, -2.5), (5, 6, 5), over(cloth(man, 5), (("front",), pixels([".....", ".....", "dd.dd", ".....", ".ddd.", "....."], {"d": (120, 84, 70)}))))
    f.box("potted", (-3, -7, -3), (6, 2, 6), cloth((92, 122, 58), 14))
    f.box("potted", (-0.5, -10, -0.5), (1, 3, 1), cloth(green))
    f.box("potted", (-2, -10, -0.5), (4, 1, 2), cloth(mul(green, 1.2)))
    f.part("awake", "potted", (0, 0, 0))
    f.box("awake", (-2.5, -6, -2.65), (5, 6, 0), pixelface([".....", "ww.ww", "wk.wk", ".....", ".kkk.", ".kkk."], {"w": lit((240, 244, 236)), "k": PIT}))
    return f.finish()


def garden_mason():
    """The arms do the work. The rest of her stays down there until somebody looks over."""
    f = Figure(4602)
    cloth, over = f.cloth, f.over
    stone, joint = (126, 132, 118), (82, 92, 72)
    course = over(cloth(stone, 7, 1.0), (ALL, lambda x, y, w, h: joint if y % 4 == 3 or (x + (y // 4 % 2) * 3) % 6 == 5 else MOSS if (x * 7 + y * 5) % 17 == 0 else None))
    f.part("well", None, (0, 24, 2))
    for at, size in (((-10, -20, -9), (20, 20, 3)), ((-10, -20, 6), (20, 20, 3)), ((-10, -20, -6), (3, 20, 12)), ((7, -20, -6), (3, 20, 12))):
        f.box("well", at, size, course)
    for s in (-1, 1):
        f.box("well", (-9.5 if s < 0 else 7.5, -42, -1), (2, 22, 2), cloth(WOOD))
    f.box("well", (-8, -40, -0.5), (16, 1, 1), cloth(mul(WOOD, 0.8)))
    tiles = over(cloth((108, 74, 56), 8), (ALL, lambda x, y, w, h: (80, 54, 42) if (x + y // 2 * 2) % 4 == 0 else MOSS if (x * 3 + y * 7) % 13 == 0 else None))
    f.part("roof_f", "well", (0, -46, 0), (0.62, 0, 0))
    f.box("roof_f", (-11, 0, -10), (22, 1, 10), tiles)
    f.part("roof_b", "well", (0, -46, 0), (-0.62, 0, 0))
    f.box("roof_b", (-11, 0, 0), (22, 1, 10), tiles)
    f.box("well", (-7, -17, -6), (14, 0, 12), lambda face, x, y, w, h: (22, 40, 42) if (x + y) % 5 else (36, 62, 62))
    f.part("body", None, (0, 12, 2))                                                                  # all of it under water
    f.box("body", (-4, -1, -2), (8, 9, 4), cloth((196, 200, 190), folds=3))
    f.part("head", "body", (0, -1, 0))
    black = cloth((26, 28, 30), 5, folds=2)
    f.box("head", (-4, -9, -4), (8, 9, 8), over(cloth(DROWNED, 5), (("front",), pixels(
        ["........", "........", "kkk..kkk", "kwk..kwk", "kkk..kkk", "........", ".kkkkkk.", "..kkkk..", "........"], {"k": (30, 36, 40), "w": lit((236, 244, 220))}))))
    f.box("head", (-4.6, -10, -4), (9, 3, 9), black)
    f.box("head", (-5, -9, -4.4), (2, 15, 9), black)
    f.box("head", (3, -9, -4.4), (2, 15, 9), black)
    f.box("head", (-4, -9, 3.6), (8, 15, 2), black)
    f.part("fringe", "head", (0, -9, -4.4))                                                           # and this parts
    f.box("fringe", (-3, 0, 0), (6, 12, 0), lambda face, x, y, w, h: (26, 28, 30) if y < 8 + (x * 5) % 4 else None)
    wet = over(cloth(DROWNED, 6), (ALL, lambda x, y, w, h: (136, 156, 148) if (x + y * 3) % 7 == 0 else None))
    for s, side in ((-1, "right"), (1, "left")):                                                    # up over the rim, and down again
        f.part(side + "_arm", None, (6 * s, 9, -4), (-2.55, 0, 0.10 * s))
        f.part(side + "_fore", side + "_arm", (0, 14, 0), (2.05, 0, 0))
        f.box(side + "_arm", (-1, 0, -1), (2, 15, 2), wet)
        f.box(side + "_fore", (-1, -1, -1), (2, 11, 2), wet)
        f.box(side + "_fore", (-1.5, 9, -1), (3, 3, 2), wet)
        for i in range(4):
            f.box(side + "_fore", (-1.9 + i, 12, -0.5), (1, 4, 1), over(wet, (("bottom",), lambda *a: (40, 44, 40))))
    bench(f, WOOD, (104, 96, 72), lambda x, y, w, h: (96, 80, 60))
    f.box("counter", (0, -9, -21), (6, 3, 3), cloth((142, 112, 86)))
    f.box("counter", (0.5, -9, -17.5), (6, 3, 3), course)
    f.box("piece", (-3, -3, -2), (6, 3, 4), cloth((142, 112, 86)))
    f.box("counter", (9, -6, -19), (6, 6, 6), over(cloth(WOOD, folds=2), (("top",), lambda x, y, w, h: (40, 74, 76) if 0 < x < 5 and 0 < y < 5 else None), (SIDES, lambda x, y, w, h: IRON if y in (1, 4) else None)))
    return f.finish()


def garden_fletcher():
    """It is very patient, and it only wants to see the arrow in your hand. Closer."""
    f = Figure(4603)
    cloth, over = f.cloth, f.over
    leaf, pale = (126, 160, 70), (186, 200, 120)
    shell = over(cloth(leaf, 6), (ALL, lambda x, y, w, h: mul(leaf, 0.8) if y % 4 == 3 else None))
    f.part("body", None, (0, 13, 1), (0.16, 0, 0))
    f.box("body", (-2, -20, -2), (4, 22, 4), shell)
    f.box("body", (-3, -21, -2.5), (6, 8, 5), shell)
    f.part("tail", "body", (0, 0, 1), (0.5, 0, 0))
    f.box("tail", (-4, 0, -1), (8, 12, 7), shell)
    f.box("tail", (-5, -9, 2), (10, 20, 1), over(cloth(mul(leaf, 1.1), 6, folds=3), (ALL, lambda x, y, w, h: "hole" if y > h - 4 and x in (0, 1, 8, 9) and w > 2 else None)))      # folded wings
    f.box("body", (-3.5, -17, -3), (7, 5, 6), cloth((92, 74, 48), folds=2))                              # a quiver strap, a bit of a person's coat
    f.part("head", "body", (0, -21, 0), (-0.12, 0, 0))
    f.box("head", (-4, -6, -3), (8, 3, 5), shell)
    f.box("head", (-3, -4, -3.5), (6, 3, 5), shell)
    f.box("head", (-1.5, -2, -3.5), (3, 3, 4), cloth(pale, 6))
    for s, side in ((-1, "r"), (1, "l")):
        f.box("head", (-7.5 if s < 0 else 2.5, -9, -3.5), (5, 6, 5), over(cloth(pale, 4), (("front",), lambda x, y, w, h, s=s: PIT if (x, y) in ((3, 3), (3, 4)) and s < 0 or (x, y) in ((1, 3), (1, 4)) and s > 0 else None),
              (SIDES, lambda x, y, w, h: mul(pale, 0.86) if y % 2 else None)))
        f.part("feel_" + side, "head", (1.5 * s, -6, -2.5), (0.5, 0, 0.35 * s))
        f.box("feel_" + side, (-0.5, -11, -0.5), (1, 11, 1), cloth(mul(leaf, 0.6)))
        f.part("fang_" + side, "head", (0.8 * s, 0.6, -2.5), (0, 0, -0.1 * s))
        f.box("fang_" + side, (-0.5, 0, -0.5), (1, 3, 1), cloth((70, 52, 40)))
    saw = lambda face, x, y, w, h: (70, 52, 40) if (x % 2 == 0 or y == h - 1) and face in ("left", "right") else None
    for s, side in ((-1, "right"), (1, "left")):                                                    # folded, as if it were praying
        f.part(side + "_arm", "body", (3.5 * s, -18, -1), (-1.15, -0.25 * s, 0))
        f.part(side + "_fore", side + "_arm", (0, 12, 0), (2.65, 0, 0))
        f.part(side + "_hook", side + "_fore", (0, 13, 0), (-0.5, 0, 0))
        f.box(side + "_arm", (-1, -1, -1), (2, 14, 2), shell)
        f.box(side + "_fore", (-1, 0, -1.5), (2, 13, 3), shell)
        f.box(side + "_fore", (0, 1, 1.5), (0, 11, 2), saw)
        f.box(side + "_hook", (-0.5, 0, -0.5), (1, 7, 1), cloth((70, 52, 40)))
    bench(f, WOOD, (112, 104, 64), lambda x, y, w, h: ((196, 190, 130), MOSS, (120, 170, 160))[(x + y * 2) % 3])
    f.box("piece", (-4, -1, -0.5), (9, 1, 1), cloth((190, 176, 110)))
    f.box("piece", (3, -1.5, -1), (2, 2, 2), cloth((120, 170, 160)))
    f.box("counter", (9, -5, -19), (5, 5, 5), cloth(CLAY))
    for (x, z, h) in ((9.5, -18.5, 8), (12, -18, 11), (10.5, -16, 7), (12.5, -15.5, 9)):                # bulrushes
        f.box("counter", (x, -5 - h, z), (1, h, 1), cloth((150, 160, 84)))
        f.box("counter", (x - 0.5, -8 - h, z - 0.5), (2, 4, 2), cloth((104, 66, 42)))
    return f.finish()


def garden_painter():
    """A small shy person in a big soft cloak. It is not a cloak, and the eyes on it are not painted."""
    f = Figure(4604)
    cloth, over = f.cloth, f.over
    fur, dust, dark = (232, 220, 200), (178, 128, 92), (92, 58, 64)
    f.part("body", None, (0, 13, 0), (0.06, 0, 0))
    ruff = over(cloth(fur, 14), (SIDES, lambda x, y, w, h: "hole" if y == h - 1 and x % 2 else None))
    f.box("body", (-4, -11, -3), (8, 20, 6), over(cloth((150, 112, 92), 10), (ALL, lambda x, y, w, h: mul(fur, 0.86) if y % 4 == 0 else None)))
    f.box("body", (-6, -14, -5), (12, 6, 9), ruff)
    f.part("head", "body", (0, -13, -1), (0, 0, 0))
    f.box("head", (-4, -8, -4), (8, 8, 7), over(cloth(fur, 10), (("front",), pixels(["........", "........", "kkk..kkk", "kgk..kgk", "kkk..kkk", ".kk..kk.", "........", "........"], {"k": (24, 18, 26), "g": (120, 100, 130)}))))
    f.box("head", (-5, -9, -3), (10, 3, 6), ruff)
    comb = lambda face, x, y, w, h: (150, 112, 84) if x in (w // 2,) or (y % 2 == 0 and abs(x - w // 2) <= 2 + (y > 2)) else None
    for s, side in ((-1, "r"), (1, "l")):
        f.part("feel_" + side, "head", (2.5 * s, -8, -2), (0.25, 0, 0.55 * s))
        f.box("feel_" + side, (-3.5, -10, 0), (7, 10, 0), comb)

    def wing(side):
        def p(face, x, y, w, h):
            if face not in ("front", "back"):
                return None
            u = x if (side > 0) == (face == "front") else w - 1 - x                                   # from the body outwards
            top, low = -0.35 * u + 7, h - 1 - max(0, (u - 11)) * 1.1 - (2 if u < 3 else 0)
            if y < max(0, top) or y > low or (u, y) in ((17, 0), (17, 1)):
                return None
            d = math.hypot(u - 10.5, y - 11.5)
            if d < 5.4:
                return (24, 18, 26) if d < 4.4 else (226, 178, 74)
            if y > low - 1.5 or u > 16 or y < max(0, top) + 1:
                return dark
            return mul(dust, 0.78 if (u + y * 2) % 6 == 0 else f.rng.uniform(0.94, 1.08)) if (u // 3 + y // 5) % 3 else mul((206, 168, 120), 1.0)
        return p
    for s, side in ((-1, "r"), (1, "l")):
        f.part("wing_" + side, "body", (2 * s, -14, 4), (0, 0, 0))
        f.box("wing_" + side, (-18 if s < 0 else 0, -7, 0), (18, 30, 0), wing(s))
        f.part("spot_" + side, "wing_" + side, (10.5 * s + (0.5 * s), 5, -0.15))                      # they open too
        f.box("spot_" + side, (-4, -4, 0), (8, 8, 0), pixelface(["..wwww..", ".wwwwww.", "wwwrrwww", "wwrkkrww", "wwrkkrww", "wwwrrwww", ".wwwwww.", "..wwww.."], {"w": lit((250, 244, 220)), "r": lit((214, 120, 40)), "k": (10, 6, 10)}))
    reach(f, 5, -10, (3, 2), cloth(fur, 14), cloth(mul(fur, 0.86), 10), cloth(dark), True)
    f.part("tool", "right_fore", (0, 10, 0), (0.2, 0, 0.2))
    f.box("tool", (-0.5, -0.5, -7), (1, 1, 9), cloth((190, 176, 110)))
    f.box("tool", (-1, -1, -9), (2, 2, 2), cloth((206, 90, 160)))
    bench(f, WOOD, (112, 104, 64), lambda x, y, w, h: (84, 70, 48))
    dabs = [(226, 90, 150), (90, 190, 200), (240, 190, 70), (130, 90, 200)]
    for i, (x, z) in enumerate(((-0.5, -21.5), (3.5, -21.5), (-0.5, -17.5), (3.5, -17.5))):
        f.box("counter", (x, -8, z), (3, 3, 3), over(cloth(CLAY), (("top",), lambda x, y, w, h, c=dabs[i]: c), (SIDES, lambda x, y, w, h, c=dabs[i]: c if y < 1 + (x * 2) % 2 else None)))
    f.box("piece", (-2.5, -1, -3), (5, 1, 6), over(cloth((226, 218, 200)), (("top",), lambda x, y, w, h: dabs[(x + y) % 4] if (x * 3 + y) % 4 == 0 else None)))
    f.box("counter", (8, -2, -20), (8, 2, 8), over(cloth((150, 120, 84)), (("top",), lambda x, y, w, h: dabs[(x // 2 + y // 2 * 3) % 4] if 0 < x < 7 and 0 < y < 7 else None)))
    return f.finish()


def garden_smith():
    """A good suit of armour. Somebody new has moved in, and is proud of the place."""
    f = Figure(4605)
    cloth, over = f.cloth, f.over
    steel, rust, crab, pale = (126, 130, 126), (150, 86, 50), (206, 92, 52), (238, 186, 140)
    plate = over(cloth(steel, 6), (ALL, lambda x, y, w, h: rust if (x * 5 + y * 3) % 13 < 2 else MOSS if (x * 3 + y * 7) % 29 == 0 else None))
    barn = over(cloth((206, 200, 182), 6), (("top", "front"), lambda x, y, w, h: PIT if x == w // 2 and y == h // 2 else None))
    f.part("body", None, (0, 13, 0), (0.04, 0, 0))
    f.box("body", (-8, -13, -6), (16, 15, 12), over(plate, (("front",), lambda x, y, w, h: mul(steel, 0.66) if x in (7, 8) and y > 2 or y == h - 3 else None)))
    f.box("body", (-7, 2, -5), (14, 5, 10), over(plate, (SIDES, lambda x, y, w, h: mul(steel, 0.6) if y % 2 else None)))
    f.box("body", (-5, -15, -5), (10, 3, 10), over(cloth(mul(steel, 0.9), 6), (("top",), lambda x, y, w, h: PIT if 0 < x < w - 1 and 0 < y < h - 1 else None)))
    for (x, y, z) in ((-7, -11, -7.5), (4, -5, -7.5), (-4, -3, -7.5), (6, -9, -7.5), (-6, -7.5, -7.5)):
        f.box("body", (x, y, z), (3, 3, 2), barn)
    chitin = over(cloth(crab, 8), (ALL, lambda x, y, w, h: pale if (x * 7 + y * 5) % 11 == 0 else None))
    for s in (-1, 1):                                                                                 # legs, from under the skirt
        for i in range(3):
            n = "leg_%s%d" % ("r" if s < 0 else "l", i)
            f.part(n, "body", (5 * s, 6, -3 + 3 * i), (0, 0, -1.05 * s))
            f.box(n, (-1, 0, -1), (2, 8, 2), chitin)
            f.part(n + "b", n, (0, 8, 0), (0, 0, 1.15 * s))
            f.box(n + "b", (-0.5, -1, -0.5), (1, 8, 1), cloth(mul(crab, 0.8)))
    f.part("face", "body", (0, -13, -1))                                                              # keeps down, until it wants to look
    f.box("face", (-4, -4, -4), (8, 6, 7), chitin)
    f.box("face", (-3, -1, -5), (6, 3, 1), lambda face, x, y, w, h: pale if x % 2 == 0 else mul(crab, 0.5))
    for s, side in ((-1, "r"), (1, "l")):
        f.part("stalk_" + side, "face", (2.2 * s, -4, -2), (0, 0, 0.16 * s))
        f.box("stalk_" + side, (-0.5, -8, -0.5), (1, 8, 1), chitin)
        f.box("stalk_" + side, (-1.5, -11, -1.5), (3, 4, 3), over(cloth((30, 24, 26), 3), (("front",), pixels(["...", ".w.", "...", "..."], {"w": lit((255, 232, 170))}))))
        f.part("whisk_" + side, "face", (1.2 * s, -3, -4), (0.9, 0, 0.6 * s))
        f.box("whisk_" + side, (-0.5, -12, 0), (1, 12, 0), lambda *a: mul(crab, 0.7))
    f.part("helm", "body", (0, -14, 0))
    f.box("helm", (-5, -10, -5), (10, 10, 10), over(plate, (("bottom",), lambda *a: "hole"), (("front",), pixels(["..........", "..........", "....ss....", ".kkkssskkk"[0:10], "....ss....", "....ss....", ".k.kssk.k.", ".k.kssk.k.", ".k.kssk.k.", ".........."], {"s": mul(steel, 1.25), "k": PIT}))))
    f.box("helm", (-1, -13, -5), (2, 4, 11), over(cloth((70, 108, 84), 12), (ALL, lambda x, y, w, h: "hole" if y == 0 and x % 2 else None)))      # weed for a plume
    f.box("helm", (2.5, -7, -6), (3, 3, 2), barn)
    for s, side in ((-1, "right"), (1, "left")):
        f.part(side + "_arm", "body", (9 * s, -10, 0), (-0.70, 0, -0.20 * s))
        f.part(side + "_fore", side + "_arm", (0, 8, 0), (-1.05, 0, 0.25 * s))
        f.box(side + "_arm", (-3, -3, -3), (6, 5, 6), plate, 0.3)
        f.box(side + "_arm", (-1.5, 0, -1.5), (3, 9, 3), chitin)
        big = side == "right"
        k = 1 if big else 0
        f.box(side + "_fore", (-1.5, -1, -1.5), (3, 7, 3), chitin)
        f.box(side + "_fore", (-2.5 - k, 5, -2 - k), (5 + 2 * k, 5 + k, 4 + 2 * k), chitin)
        f.box(side + "_fore", (-2.5 - k, 9 + k, -2 - k), (2, 5 + k, 3 + k), over(chitin, (ALL, lambda x, y, w, h: pale if x == w - 1 and y % 2 else None)))
        f.part("nip_" + side, side + "_fore", (1 + k, 9 + k, 0), (0, 0, 0))
        f.box("nip_" + side, (0, 0, -2 - k), (2, 5 + k, 3 + k), over(chitin, (ALL, lambda x, y, w, h: pale if x == 0 and y % 2 else None)))
    f.part("counter", None, (0, 8, 0))
    f.box("counter", (-9, -1, -19), (9, 1, 8), cloth(IRON))
    f.part("piece", "counter", (-4.5, -1, -15))
    f.box("piece", (-3, -1, -1), (7, 1, 2), lambda *a: lit((255, 150, 60)))
    f.box("counter", (-1, -6, -22), (8, 6, 8), over(cloth((112, 104, 64), folds=2), (SIDES, lambda x, y, w, h: "hole" if y % 3 == 1 and x % 2 else None), (("top",), lambda x, y, w, h: "hole" if x % 2 and y % 2 else None)))      # a crab pot
    f.box("counter", (0, -5, -21), (6, 4, 6), cloth((60, 80, 74), 10))
    f.box("counter", (8, -6, -20), (7, 6, 7), over(plate, (("front",), lambda x, y, w, h: PIT if y == 2 and 0 < x < 6 else None)))                              # rooms to let
    f.box("counter", (10, -8, -18), (3, 2, 3), barn)
    return f.finish()


def garden_brewer():
    """Nobody has kept these bees for years. They keep the suit going, for the look of the thing."""
    f = Figure(4606)
    cloth, over = f.cloth, f.over
    suit, wax, honey = (222, 214, 190), (214, 152, 52), (240, 176, 50)
    drip = (SIDES, lambda x, y, w, h: honey if y < (x * 7) % 5 else None)
    f.part("body", None, (0, 13, 0), (0.05, 0.05, 0))
    f.box("body", (-7, -13, -5), (14, 24, 10), over(cloth(suit, folds=5), (("front",), lambda x, y, w, h: mul(suit, 0.7) if x == 7 else None), (("front",), lambda x, y, w, h: honey if y < 3 + (x * 7) % 6 and 3 < x < 11 else None)))
    f.box("body", (-8, -14, -5.5), (16, 4, 11), over(cloth(mul(suit, 0.92)), drip))
    f.part("head", "body", (0, -14, -0.5), (0.02, 0, 0))

    def comb(face, x, y, w, h):
        col = (x + (y // 3 % 2) * 2) % 4
        return mul(wax, 1.12) if col == 3 or y % 3 == 2 else (104, 58, 20)
    f.box("head", (-4.5, -10, -4), (9, 10, 8), comb)                                                   # and that is all there is
    f.box("head", (-3.5, -11, -3), (7, 1, 6), comb)
    f.part("cells", "head", (0, 0, 0))                                                                # till they all look out
    f.box("cells", (-4.5, -10, -4.15), (9, 10, 0), lambda face, x, y, w, h: None if face != "front" or (x + (y // 3 % 2) * 2) % 4 == 3 or y % 3 == 2 else
          lit((255, 246, 214)) if (x + (y // 3 % 2) * 2) % 4 == 1 and y % 3 == 0 else (16, 10, 8))
    weave = lambda face, x, y, w, h: mul(STRAW, 0.80 if (x // 2 + y // 2) % 2 else 1.02)
    f.box("head", (-8, -12, -8), (16, 1, 16), weave)
    f.box("head", (-4.5, -16, -4.5), (9, 4, 9), over(weave, (SIDES, lambda x, y, w, h: (70, 62, 54) if y == h - 1 else None)))
    f.part("veil", "head", (0, -11, -7))                                                              # hangs from the brim, and lifts
    net = lambda face, x, y, w, h: (52, 50, 54) if (x + y) % 2 == 0 or y == h - 1 else None
    f.box("veil", (-7, 0, 0), (14, 12, 0), net)
    f.box("veil", (-7, 0, 0), (0, 12, 13), net)
    f.box("veil", (7, 0, 0), (0, 12, 13), net)
    reach(f, 8, -11, (5, 4), cloth(suit), cloth(mul(suit, 0.95)), cloth((168, 124, 76)))
    f.part("tool", "right_fore", (0, 10, 0), (0.1, 0, 0))                                              # the smoker
    f.box("tool", (-2, -2, -7), (4, 4, 6), cloth((150, 154, 160)))
    f.box("tool", (-1, -1, -10), (2, 2, 3), cloth((120, 124, 130)))
    bee = lambda face, x, y, w, h: (40, 30, 24) if x % 2 and face != "front" else (244, 196, 60)
    for i, (x, y, z) in enumerate(((8, -10, -7), (-8, -4, -8), (3, -17, -8), (-6, -14, -6))):
        f.part("bee%d" % i, "body", (x, y, z))
        f.box("bee%d" % i, (-1, -1, -1.5), (2, 2, 3), over(cloth((244, 196, 60), 4), (("left", "right", "top"), lambda x, y, w, h: (40, 30, 24) if (x if h == 2 and w == 3 else y) == 1 else None)))
        f.box("bee%d" % i, (-2, -1.3, -0.5), (4, 0, 2), lambda *a: (226, 236, 240))
    bench(f, WOOD, (112, 104, 64), lambda x, y, w, h: (84, 70, 48))
    for i, (x, z) in enumerate(((0, -21), (3.5, -21), (0, -17.5), (3.5, -17.5))):
        f.box("counter", (x, -8.5, z), (3, 3, 3), lambda face, x, y, w, h, i=i: (222, 206, 160) if face == "top" else lit(((240, 170, 40), (220, 120, 30), (250, 206, 90), (232, 150, 50))[i]))
    f.box("piece", (-3, -2, -2.5), (6, 2, 5), comb)
    skep = lambda face, x, y, w, h: mul((206, 168, 96), 0.78 if y % 2 else 1.0)
    f.box("counter", (8, -5, -20), (8, 5, 8), over(skep, (("front",), lambda x, y, w, h: PIT if x in (3, 4) and y > 2 else None)))
    f.box("counter", (9, -8, -19), (6, 3, 6), skep)
    f.box("counter", (10.5, -10, -17.5), (3, 2, 3), skep)
    return f.finish()


def garden_collector():
    """Such a friendly little man. He never seems to touch the ground."""
    f = Figure(4607)
    cloth, over = f.cloth, f.over
    hide, lip = (58, 70, 58), (92, 60, 66)
    rock = over(cloth(hide, 10), (("top",), lambda x, y, w, h: MOSS if (x * 3 + y * 5) % 5 < 3 else None), (SIDES, lambda x, y, w, h: MOSS if y < 1 + (x * 5) % 4 else (44, 54, 46) if (x * 7 + y * 3) % 17 == 0 else None))
    f.part("body", None, (0, 10, 10))
    f.part("jaw", "body", (0, 0, 0))                                                                  # lower half: below the counter while it is shut
    f.box("jaw", (-13, 0, -11), (26, 13, 11), rock)
    f.box("jaw", (-12, -0.1, -10.5), (24, 0, 10), lambda face, x, y, w, h: (70, 26, 36))
    fang = lambda face, x, y, w, h: (226, 226, 200) if (x % 4 == 1 or (x % 4 in (0, 2) and y > 2 + (x // 4) % 2)) else None
    f.part("teeth_b", "jaw", (0, 0, -10.6))
    f.box("teeth_b", (-12, -5, 0), (24, 5, 0), fang)
    f.part("brow", "body", (0, 0, 0))
    f.box("brow", (-13, -16, -11), (26, 16, 11), over(rock, (("bottom",), lambda *a: (70, 26, 36))))
    f.box("brow", (-10, -19, -9), (20, 3, 9), rock)
    f.part("teeth_t", "brow", (0, 0, -10.6))
    f.box("teeth_t", (-12, 0, 0), (24, 5, 0), lambda face, x, y, w, h: (226, 226, 200) if (x % 4 == 3 or (x % 4 in (2, 0) and y < 3 - (x // 4) % 2)) else None)
    f.box("body", (-12, -15, -2), (24, 16, 1), cloth((30, 14, 20), 3))                                  # down the throat
    f.part("eyes", "brow", (0, 0, 0))
    f.box("eyes", (-11, -12, -11.2), (22, 6, 0), pixelface([".kkkk............kkkk.", "kkwwkk..........kkwwkk", "kwwwwk..........kwwwwk", "kwwwwk..........kwwwwk", "kkwwkk..........kkwwkk", ".kkkk............kkkk."], {"k": (24, 28, 26), "w": lit((226, 244, 190))}))
    f.part("rod", "brow", (0, -19, -6), (0.30, 0, 0))                                                 # it grows out of the top of the thing
    cord = over(cloth(hide, 8), (ALL, lambda x, y, w, h: lip if (x + y) % 4 == 0 else None))
    f.box("rod", (-0.5, -5, -0.5), (1, 6, 1), cord)
    f.part("rod2", "rod", (0, -5, 0), (0, 0.20, 0))
    f.box("rod2", (-0.5, -0.5, -17), (1, 1, 17), cord)
    f.part("string", "rod2", (0, 0, -16.5), (-0.30, 0, 0))
    f.box("string", (-0.5, 0, -0.5), (1, 9, 1), cord)
    f.part("puppet", "string", (0, 9, 0))                                                             # the merchant
    coat, face_, hat = (190, 58, 60), (244, 206, 170), (60, 90, 150)
    f.box("puppet", (-2.5, 5, -1.5), (5, 6, 3), over(cloth(coat, 5), (("front",), lambda x, y, w, h: (246, 214, 90) if x == 2 and y % 2 else None)))
    f.box("puppet", (-2, 11, -1), (1, 4, 2), cloth((70, 60, 80)))
    f.box("puppet", (1, 11, -1), (1, 4, 2), cloth((70, 60, 80)))
    f.part("nod", "puppet", (0, 5, 0))
    f.box("nod", (-3, -5, -2.5), (6, 5, 5), cloth(face_, 4))
    f.box("nod", (-3.5, -6, -3), (7, 1, 6), cloth(hat))
    f.box("nod", (-2, -8, -2), (4, 2, 4), cloth(hat))
    f.part("smile", "nod", (0, 0, 0))
    f.box("smile", (-3, -5, -2.65), (6, 5, 0), pixelface(["......", ".k..k.", ".k..k.", "k....k", ".kkkk."], {"k": (60, 34, 30)}))
    f.part("slack", "nod", (0, 0, 0))
    f.box("slack", (-3, -5, -2.65), (6, 5, 0), pixelface(["......", "kk..kk", "kk..kk", "......", "..kk.."], {"k": (20, 12, 14)}))
    for s, side in ((-1, "r"), (1, "l")):
        f.part("wave_" + side, "puppet", (2.5 * s, 5.5, 0), (0, 0, -0.6 * s))
        f.box("wave_" + side, (0 if s > 0 else -1, 0, -1), (1, 5, 2), over(cloth(coat, 5), (("bottom",), lambda *a: face_)))
    bench(f, WOOD, (112, 104, 64), lambda x, y, w, h: (70, 110, 116))
    f.box("counter", (0, -7, -21), (6, 1, 6), over(cloth(GOLD, 14), (ALL, lambda x, y, w, h: (90, 190, 200) if (x * 5 + y * 3) % 7 == 0 else None)))
    f.box("piece", (-3, -1, -1.5), (3, 1, 3), cloth(GOLD, 14))
    f.box("piece", (1, -1, -1), (2, 1, 2), cloth((120, 210, 200)))
    f.box("counter", (8, -3, -20), (8, 3, 8), over(cloth((126, 132, 118)), (("top",), lambda x, y, w, h: (GOLD if (x * 3 + y * 5) % 9 == 0 else (60, 120, 128)) if 0 < x < 7 and 0 < y < 7 else None)))      # the pool
    f.box("counter", (10.5, -5, -20.5), (3, 2, 1), over(cloth((206, 168, 138)), (("front",), lambda x, y, w, h: None)))      # somebody else's fingers, still holding on
    return f.finish()


# --------------------------------------------------------------------------------------------------------- the Foundry's

STEEL, RUST, HOT, SOOT, BRICK, COPPER = (118, 122, 130), (142, 82, 50), (255, 150, 50), (22, 20, 24), (138, 78, 60), (196, 116, 74)


def plate_of(f, c, rust=13):
    """Sheet metal with rivets along its edges."""
    return f.over(f.cloth(c, 6), (ALL, lambda x, y, w, h: RUST if math.sin(x * 0.9 + rust) + math.sin(y * 0.8 + rust * 2) + math.sin((x + y) * 0.45) > 1.75 else None),
                  (ALL, lambda x, y, w, h: mul(c, 1.35) if w > 4 and h > 4 and x in (1, w - 2) and y % 4 == 1 else None))


def iron_gardener():
    """Something came up between the plates. It is all cutting edge."""
    f = Figure(4701)
    cloth, over = f.cloth, f.over
    pipe, saw = plate_of(f, (92, 104, 92)), (176, 180, 188)
    f.part("body", None, (0, 13, 1), (0.06, 0, 0))
    f.box("body", (-7, 0, -5), (14, 11, 10), plate_of(f, STEEL, 7))                                    # an oil drum for a pot
    f.box("body", (-6, -1, -4), (12, 1, 8), cloth((40, 34, 34), 12))
    f.box("body", (-1.5, -14, -1.5), (3, 14, 3), pipe)
    f.box("body", (-2.5, -8, -2.5), (5, 2, 5), cloth(RUST, 8))
    for s in (-1, 1):                                                                                 # leaves of torn sheet
        n = "leaf_" + ("r" if s < 0 else "l")
        f.part(n, "body", (1.5 * s, -4, 0), (0, 0, -0.45 * s))
        f.box(n, (-8 if s < 0 else 0, 0, -2.5), (8, 1, 5), over(cloth((98, 116, 96), 8), (ALL, lambda x, y, w, h: "hole" if h > 1 and (x + y) % 5 == 0 and y in (0, h - 1) else None)))
    f.part("head", "body", (0, -16, -1.5), (0.05, 0, 0))
    def disc(r0, teeth):
        def p(face, x, y, w, h):
            if face not in ("front", "back"):
                return None
            u, v = x - (w - 1) / 2, y - (h - 1) / 2
            d, a = math.hypot(u, v), math.atan2(v, u)
            edge = r0 - 1.6 * (((a / (2 * math.pi)) * teeth) % 1)
            return None if d > edge else mul(saw, 1.25) if d > edge - 1.2 else mul(saw, 0.72) if int(d) == 5 else (150, 60, 44) if (x * 7 + y * 3) % 19 == 0 and d > 6 else mul(saw, f.rng.uniform(0.94, 1.04))
        return p
    f.part("blade", "head", (0, 0, 0))
    f.box("blade", (-10, -10, 0), (20, 20, 0), disc(10, 14))
    f.part("blade2", "head", (0, 0, -1))
    f.box("blade2", (-7, -7, 0), (14, 14, 0), disc(7, 9))
    f.box("head", (-3, -3, -2.5), (6, 6, 2), cloth((58, 50, 46), 8))
    f.part("shut", "head", (0, 0, 0))
    f.box("shut", (-3, -3, -2.7), (6, 6, 0), pixelface(["......", "......", "kkkkkk", "......", "......", "......"], {"k": PIT}))
    f.part("awake", "head", (0, 0, 0))
    f.box("awake", (-3, -3, -2.7), (6, 6, 0), pixelface([".wwww.", "wwrrww", "wrkkrw", "wrkkrw", "wwrrww", ".wwww."], {"w": lit((255, 226, 170)), "r": lit(HOT), "k": PIT}))
    reach(f, 6, -9, (2, 2), pipe, pipe, cloth(RUST, 8))
    for side in ("right", "left"):                                                                    # shears for hands
        for s in (-1, 1):
            f.part("%s_snip%d" % (side, max(s, 0)), side + "_fore", (0, 9, 0), (0, 0, 0.22 * s))
            f.box("%s_snip%d" % (side, max(s, 0)), (-0.5, 0, -1), (1, 7, 2), cloth(saw, 4))
    bench(f, IRON, (92, 84, 80), lambda x, y, w, h: SOIL)
    for i, (x, z) in enumerate(((0, -21), (3.5, -21), (0, -17.5), (3.5, -17.5))):
        f.box("counter", (x, -8, z), (3, 3, 3), cloth(((60, 58, 66), COPPER, (214, 190, 150), (60, 58, 66))[i], 14))
    f.box("piece", (-2.5, -1, -2), (5, 1, 4), cloth(SOIL))
    f.box("piece", (-0.5, -4, -0.5), (1, 3, 1), cloth(STEEL))
    f.box("counter", (8, -5, -20), (7, 5, 7), plate_of(f, STEEL, 7))
    f.box("counter", (11, -11, -17), (1, 6, 1), cloth(STEEL))
    f.box("counter", (9.5, -13, -16.6), (4, 4, 0), disc(2.4, 7))
    return f.finish()


def iron_mason():
    """Everything here is cast. So is she, and she is not set yet."""
    f = Figure(4702)
    cloth, over = f.cloth, f.over
    apron, sand = (96, 84, 76), (150, 122, 86)
    f.part("body", None, (0, 13, 0), (0.05, 0, 0))
    f.box("body", (-8, -13, -5), (16, 24, 10), over(cloth((70, 66, 70), folds=5), (("front",), lambda x, y, w, h: mul(apron, 0.94 if x % 4 else 0.8) if 2 < x < 13 else None)))
    f.part("head", "body", (0, -13, 0))
    glow = lambda face, x, y, w, h: lit((255, 196, 90)) if (x + y * 2) % 5 else lit(HOT)
    f.part("core", "head", (0, 0, 0))                                                                 # what is in the mould
    f.box("core", (-4, -11, -4), (8, 11, 8), glow)
    f.box("core", (-4, -11, -4.2), (8, 11, 0), pixelface(["........", "........", "kkk..kkk", "k.k..k.k", "kkk..kkk", "........", "..kkkk..", ".kkkkkk.", ".kkkkkk.", "..kkkk..", "........"], {"k": (60, 16, 6)}))
    for i, (x, h) in enumerate(((-3, 4), (0.5, 6), (2.5, 3))):                                        # it runs
        f.part("drip%d" % i, "core", (x, -1, -4.2))
        f.box("drip%d" % i, (0, 0, 0), (1, h, 1), glow)
    iron = plate_of(f, (104, 98, 96), 9)
    for s, side in ((-1, "r"), (1, "l")):
        f.part("half_" + side, "head", (7 * s, 0, 5))                                                 # hinged at the back
        f.box("half_" + side, (-7 if s > 0 else 0, -14, -11), (7, 14, 12), over(iron, (("right" if s > 0 else "left",), lambda x, y, w, h: sand if 0 < x < w - 1 and 0 < y < h - 1 else None)))
        for y in (-12, -5):
            f.box("half_" + side, (-7 if s > 0 else 5, y, -12), (2, 3, 1), cloth(RUST, 8))
    f.part("spout", "head", (0, -14, 0))
    f.box("spout", (-2.5, -3, -2.5), (5, 3, 5), over(iron, (("top",), lambda x, y, w, h: lit(HOT) if 0 < x < 4 and 0 < y < 4 else None)))
    reach(f, 9, -11, (4, 4), cloth((70, 66, 70)), cloth((86, 80, 80)), cloth((120, 96, 70)))
    f.part("tool", "right_fore", (0, 10, 0), (0.1, 0, 0))
    f.box("tool", (-0.5, -0.5, -8), (1, 1, 10), cloth(IRON))
    f.box("tool", (-2, -2, -11), (4, 3, 4), over(cloth(IRON), (("top",), lambda x, y, w, h: lit(HOT) if 0 < x < 3 and 0 < y < 3 else None)))
    bench(f, IRON, (92, 84, 80), lambda x, y, w, h: (60, 54, 54))
    f.box("counter", (0, -9, -21), (6, 3, 3), cloth((58, 54, 62)))
    f.box("counter", (0.5, -9, -17.5), (6, 3, 3), cloth(COPPER, 10))
    f.box("piece", (-3.5, -3, -2), (7, 3, 4), over(cloth(sand), (("top",), lambda x, y, w, h: lit((255, 180, 80)) if 0 < x < 6 and 0 < y < 3 else None)))
    f.box("counter", (8, -7, -20), (6, 7, 6), over(cloth(sand, 8), (("front",), pixels(["......", ".kkkk.", ".k..k.", ".k..k.", ".k..k.", ".kkkk.", "......"], {"k": (104, 82, 56)}))))
    return f.finish()


def iron_fletcher():
    """A smooth iron head with a great many small holes in it."""
    f = Figure(4703)
    cloth, over = f.cloth, f.over
    coat = (84, 70, 58)
    f.part("body", None, (0, 13, 0), (0.06, 0, 0))
    f.box("body", (-6, -13, -4), (12, 24, 8), over(cloth(coat, folds=4), (("front",), lambda x, y, w, h: (196, 172, 90) if x in (3, 8) and y % 3 == 1 else (54, 44, 38) if x in (3, 8) else None)))
    f.box("body", (-7, -14, -5), (14, 4, 10), plate_of(f, STEEL))
    f.part("head", "body", (0, -14, 0))
    holes = [(x, y) for y in range(1, 11, 3) for x in range(1 + (y // 3) % 2, 11, 3)]
    f.box("head", (-6, -12, -6), (12, 12, 12), over(plate_of(f, (134, 138, 146), 29), (ALL, lambda x, y, w, h: PIT if (x, y) in holes else None)))
    f.box("head", (-6.5, -7, -6.5), (13, 1, 13), cloth(IRON, 5))
    f.part("slit", "head", (0, 0, 0))
    f.box("slit", (-4, -8, -6.7), (8, 1, 0), lambda *a: lit((255, 236, 190)))
    nail = cloth((198, 202, 210), 4)
    f.part("nails", "head", (0, 0, 0))                                                                # each stays in its hole until it is wanted
    for (x, y) in holes:
        if y not in (4,) or x not in (4, 5, 7):
            f.box("nails", (-6 + x, -12 + y, -11), (1, 1, 6), nail)
    for (x, y) in holes[::2]:
        f.box("nails", (5, -12 + y, -6 + x), (6, 1, 1), nail)
        f.box("nails", (-11, -12 + y, -6 + x), (6, 1, 1), nail)
        f.box("nails", (-6 + x, -17, -6 + y), (1, 6, 1), nail)
    reach(f, 7, -11, (3, 3), cloth(coat), cloth(mul(coat, 0.85)), cloth((120, 96, 70)), True)
    bench(f, IRON, (92, 84, 80), lambda x, y, w, h: ((190, 194, 200), RUST, (120, 124, 130))[(x + y * 2) % 3])
    f.box("piece", (-4, -1, -0.5), (9, 1, 1), cloth((198, 202, 210)))
    f.box("piece", (-5, -1.5, -1), (1, 2, 2), cloth((198, 202, 210)))
    f.box("counter", (9, -6, -19), (6, 6, 6), plate_of(f, STEEL, 7))
    for (x, z, h) in ((10, -18, 6), (12, -18.5, 8), (13, -16, 5), (10.5, -15.5, 7)):
        f.box("counter", (x, -6 - h, z), (1, h, 1), nail)
        f.box("counter", (x - 1, -7 - h, z - 1), (3, 1, 3), nail)
    return f.finish()


def iron_painter():
    """There was a flash. This is the mark it left on the wall, and it is still working."""
    f = Figure(4704)
    cloth, over = f.cloth, f.over
    ash = lambda x, y: SOOT if (x * 5 + y * 3) % 9 else (34, 30, 34)

    def shade(rows):
        return lambda face, x, y, w, h: ash(x, y) if face in ("front", "back") and rows(x, y, w, h) else None
    f.part("scorch", None, (0, 4, 14.5))                                                              # the wall round it, burnt pale
    f.box("scorch", (-16, -22, 0), (32, 36, 0), lambda face, x, y, w, h: ((86, 58, 40) if (x + y) % 2 else (64, 44, 32)) if face == "front" and 11 < math.hypot(x - 15.5, (y - 18) * 0.85) + f.rng.uniform(-1.5, 1.5) < 16 else None)
    f.part("body", None, (0, 13, 14))
    f.box("body", (-7, -12, 0), (14, 26, 0), shade(lambda x, y, w, h: abs(x - 6.5) < 4.5 + min(2.5, y * 0.6)))
    f.part("head", "body", (0, -12, 0))
    f.box("head", (-5, -11, 0), (10, 12, 0), shade(lambda x, y, w, h: math.hypot((x - 4.5) * 1.15, y - 5) < 5.4 or y > 8 and abs(x - 4.5) < 2))
    f.part("eyes", "head", (0, 0, -0.15))
    f.box("eyes", (-5, -11, 0), (10, 12, 0), pixelface(["..........", "..........", "..........", "..........", ".ww....ww.", ".ww....ww.", "..........", "..........", "..........", "..........", "..........", ".........."], {"w": lit((255, 250, 236))}))
    f.part("grin", "head", (0, 0, -0.15))
    f.box("grin", (-5, -11, 0), (10, 12, 0), pixelface(["..........", "..........", "..........", "..........", "..........", "..........", "..........", ".w......w.", ".ww.ww.ww.", "...ww.ww..", "..........", ".........."], {"w": lit((255, 250, 236))}))
    for s, side in ((-1, "right"), (1, "left")):                                                    # the arms lie along the wall, much too long
        f.part(side + "_arm", "body", (5.5 * s, -9, 0.05), (0, 0, -0.55 * s))
        f.box(side + "_arm", (-1.5, 0, 0), (3, 13, 0), shade(lambda *a: True))
        f.part(side + "_fore", side + "_arm", (0, 12, 0.02), (0, 0, 0.95 * s))
        f.box(side + "_fore", (-1, 0, 0), (2, 11, 0), shade(lambda *a: True))
        f.box(side + "_fore", (-2.5, 10, 0), (5, 7, 0), shade(lambda x, y, w, h: y < 2 or x % 2 == 0))
    bench(f, IRON, (92, 84, 80), lambda x, y, w, h: (60, 54, 54))
    dabs = [(226, 90, 40), (240, 196, 60), (60, 60, 70), (214, 214, 214)]
    for i, (x, z) in enumerate(((-0.5, -21.5), (3.5, -21.5), (-0.5, -17.5), (3.5, -17.5))):
        f.box("counter", (x, -8.5, z), (3, 3, 3), over(cloth(STEEL), (("top",), lambda x, y, w, h, c=dabs[i]: c), (SIDES, lambda x, y, w, h, c=dabs[i]: c if y < 1 + x % 2 else None)))
    f.box("piece", (-3, -1, -3), (6, 1, 6), over(cloth((214, 206, 190)), (("top",), pixels(["......", ".kk.k.", ".kkkk.", ".kkkk.", "..kk..", "......"], {"k": SOOT}))))      # a hand, printed
    f.part("brush", "counter", (-4.5, -3, -13))                                                        # nobody is holding it
    f.box("brush", (-0.5, -7, -0.5), (1, 8, 1), cloth(WOOD))
    f.box("brush", (-1, 1, -1), (2, 2, 2), cloth(SOOT))
    f.box("counter", (8, -5, -20), (3, 5, 3), over(cloth((70, 60, 60)), (("front",), lambda x, y, w, h: (240, 196, 60) if y > 1 and (x + y) % 2 else None)))
    f.box("counter", (12, -4, -18), (3, 4, 3), cloth((70, 60, 60)))
    return f.finish()


def iron_smith():
    """The anvil was always free, and it was always the right height."""
    f = Figure(4706)
    cloth, over = f.cloth, f.over
    skin, hide = (150, 104, 84), (78, 52, 38)
    f.part("body", None, (0, 13, 0), (0.05, 0, 0))
    f.box("body", (-9, -13, -5), (18, 24, 11), over(cloth(skin, 8), (("front", "left", "right"), lambda x, y, w, h: hide if y > 5 or w > 12 and 4 < x < 13 else None), (("front",), lambda x, y, w, h: (110, 40, 30) if y < 2 and 5 < x < 12 else None)))
    f.part("head", "body", (0, -13, 0))
    iron = over(cloth((74, 76, 84), 6), (ALL, lambda x, y, w, h: (104, 106, 116) if (x * 7 + y * 5) % 23 == 0 else None))
    f.box("head", (-4, -3, -3.5), (8, 3, 7), iron)
    f.box("head", (-3, -7, -3), (6, 4, 6), iron)
    f.box("head", (-7, -13, -4.5), (14, 6, 9), over(iron, (("top",), lambda x, y, w, h: lit(HOT) if 4 < x < 10 and 2 < y < 7 else (150, 152, 160) if x in (0, 13) else None)))
    f.box("head", (7, -12, -3), (4, 4, 6), iron)
    f.box("head", (11, -11.5, -1.5), (3, 2, 3), iron)
    f.box("head", (-10, -12, -4), (3, 3, 8), iron)
    f.part("calm", "head", (0, 0, 0))
    f.box("calm", (-7, -13, -4.7), (14, 6, 0), pixelface(["..............", "...kk....kk...", "..............", "..............", "....kkkkkk....", ".............."], {"k": PIT}))
    f.part("awake", "head", (0, 0, 0))
    f.box("awake", (-7, -13, -4.7), (14, 6, 0), pixelface(["..kkk....kkk..", "..kwk....kwk..", "..kkk....kkk..", "..kkkkkkkkkk..", "..ktktktktkk..", "..kkkkkkkkkk.."], {"k": PIT, "w": lit((255, 220, 140)), "t": lit(HOT)}))
    for s, side in ((-1, "right"), (1, "left")):
        f.part(side + "_arm", "body", (10 * s, -10, 0), (-0.55, 0, -0.12 * s))
        f.part(side + "_fore", side + "_arm", (0, 9, 0), (-0.95, 0, 0.20 * s))
        f.box(side + "_arm", (-2.5, -2, -2.5), (5, 12, 5), cloth(skin, 8))
        f.box(side + "_fore", (-2, 0, -2), (4, 9, 4), cloth(skin, 8))
        f.box(side + "_fore", (-2.5, 7, -2.5), (5, 5, 5), cloth(hide, 8))
    f.part("tool", "right_fore", (0, 10, 0), (0, 0, 0))
    f.box("tool", (-1, -1, -9), (2, 2, 12), cloth(WOOD))
    f.box("tool", (-2.5, -4, -12), (5, 8, 4), cloth(IRON))
    bench(f, IRON, (92, 84, 80), lambda x, y, w, h: (60, 54, 54))
    f.box("piece", (-4, -1, -1), (8, 1, 2), lambda *a: lit(HOT))
    f.box("counter", (0, -8, -21), (6, 3, 6), over(cloth(STEEL), (("top",), lambda x, y, w, h: PIT if 1 < x < 4 and 1 < y < 4 else None)))
    f.box("counter", (8, -4, -20), (7, 4, 6), plate_of(f, STEEL, 7))
    f.box("counter", (9, -5, -19), (5, 1, 1), cloth(IRON))
    f.box("counter", (9, -5, -17), (5, 1, 1), cloth(IRON))
    return f.finish()


def iron_brewer():
    """It takes a good while to distil anybody. She is nearly clear."""
    f = Figure(4707)
    cloth, over = f.cloth, f.over
    cop = over(cloth(COPPER, 7), (ALL, lambda x, y, w, h: (92, 150, 126) if math.sin(x * 0.8) + math.sin(y * 0.55 + 1) + math.sin((x - y) * 0.4) > 1.8 else mul(COPPER, 1.3) if y in (0, h - 1) and x % 3 == 1 and w > 6 else None))
    f.part("body", None, (0, 13, 1))
    f.box("body", (-8, -21, -7), (16, 32, 14), cop)
    f.box("body", (-9, -2, -8), (18, 2, 16), cloth(mul(COPPER, 0.7), 6))
    f.part("lidtop", "body", (0, -21, 0))
    f.box("lidtop", (-6, -4, -5), (12, 4, 10), cop)
    f.box("lidtop", (-1.5, -9, -1.5), (3, 5, 3), cop)
    f.box("lidtop", (-1.5, -10, -1.5), (13, 3, 3), cop)                                              # the swan's neck
    f.box("lidtop", (9, -7, -1.5), (3, 14, 3), cop)
    f.part("glass", "body", (0, -14.5, -7.4))
    f.box("glass", (-5, -6, 0), (10, 11, 0), lambda face, x, y, w, h: None if face not in ("front", "back") or math.hypot(x - 4.5, y - 5) > 5.6 else cop("front", x, y, w, h) if math.hypot(x - 4.5, y - 5) > 4.5 else (70, 96, 40) if (x + y * 3) % 7 else (96, 130, 54))
    for i, (x, y) in enumerate(((-2, 3), (1, 2), (2.5, 3.5))):
        f.part("bubble%d" % i, "glass", (x, y, -0.2))
        f.box("bubble%d" % i, (-0.5, -0.5, 0), (1, 1, 0), lambda *a: lit((210, 240, 130)))
    f.part("face", "glass", (0, 0, -0.3))                                                              # comes up against the glass
    f.box("face", (-4, -5, 0), (8, 9, 0), pixelface([".ssssss.", "ssssssss", "skkssKKs", "skwssWKs", "skkssKKs", "ssssssss", "sskkkkss", "sskkkkss", ".skkkks."],
          {"s": lit((170, 190, 110)), "k": (20, 26, 10), "K": (20, 26, 10), "w": lit((250, 255, 220)), "W": lit((250, 255, 220))}))
    f.part("palm", "glass", (0, 0, -0.35))
    f.box("palm", (1.5, 0, 0), (4, 5, 0), pixelface(["s.s.", "s.ss", "ssss", ".sss", ".ss."], {"s": lit((190, 208, 130))}))
    for s, side in ((-1, "right"), (1, "left")):                                                    # and what she still has outside
        f.part(side + "_arm", "body", (8 * s, -5, -2), (-0.65, 0, -0.12 * s))
        f.part(side + "_fore", side + "_arm", (0, 9, 0), (-0.75, 0, 0.12 * s))
        f.box(side + "_arm", (-2, -2, -2), (4, 4, 4), cop)
        f.box(side + "_arm", (-1.5, 0, -1.5), (3, 10, 3), cloth((206, 196, 170), folds=3))
        f.box(side + "_fore", (-1.5, 0, -1.5), (3, 8, 3), cloth((206, 196, 170), folds=3))
        f.box(side + "_fore", (-1.5, 8, -1.5), (3, 4, 2), cloth((176, 150, 124)))
    f.part("dial", "body", (5.7, -1, -7.3))
    f.box("dial", (-1.5, -1.5, 0), (3, 3, 0), lambda *a: (230, 226, 210))
    bench(f, IRON, (92, 84, 80), lambda x, y, w, h: (60, 54, 54))
    for i, (x, z) in enumerate(((0, -21), (3.5, -21), (0, -17.5), (3.5, -17.5))):
        f.box("counter", (x, -9, z), (3, 4, 3), lambda face, x, y, w, h, i=i: (150, 150, 150) if y == 0 else lit(((200, 230, 90), (240, 150, 60), (130, 210, 200), (210, 240, 130))[i]))
    f.box("piece", (-1.5, -4, -1.5), (3, 4, 3), lambda face, x, y, w, h: (190, 200, 200) if y == 0 else lit((200, 230, 90)))
    f.box("counter", (8.5, -6, -19.5), (6, 6, 6), over(cloth(WOOD, folds=2), (SIDES, lambda x, y, w, h: IRON if y in (1, 4) else None)))
    return f.finish()


def iron_collector():
    """The pay office. It opens when you are due, and you are overdue."""
    f = Figure(4708)
    cloth, over = f.cloth, f.over
    suit, paper = (52, 56, 70), (238, 230, 204)
    f.part("body", None, (0, 13, 0), (0.03, 0, 0))
    f.box("body", (-6, -13, -4), (12, 24, 8), over(cloth(suit, folds=4), (("front",), lambda x, y, w, h: paper if y < 8 and abs(x - 5.5) < 3 - y * 0.35 else None), (("front",), lambda x, y, w, h: (150, 40, 36) if 1 < y < 9 and x in (5, 6) else None)))
    f.box("body", (-7.5, -14, -4.5), (15, 3, 9), cloth(mul(suit, 0.85)))
    f.part("head", "body", (0, -14, 0))
    case = over(cloth((104, 68, 42), folds=5), (ALL, lambda x, y, w, h: (70, 44, 28) if x in (0, w - 1) or y in (0, h - 1) else None))
    f.box("head", (-7, -20, -5), (14, 20, 10), case)
    f.box("head", (-8, -21, -6), (16, 1, 12), cloth((70, 44, 28)))
    f.box("head", (-6, -23, -5), (12, 2, 10), case)
    def dial(face, x, y, w, h):
        d = math.hypot(x - 5.5, y - 5.5)
        if face != "front" or d > 6.2:
            return None
        return (190, 150, 60) if d > 5.2 else (40, 34, 30) if 4.0 < d < 5.0 and (abs(x - 5.5) < 1 or abs(y - 5.5) < 1) else lit(paper)
    f.box("head", (-6, -19, -5.3), (12, 12, 0), dial)
    for n, l in (("hour", 3), ("minute", 5)):
        f.part(n, "head", (0, -13, -5.5 - (n == "minute") * 0.1))
        f.box(n, (-0.5, -l, 0), (1, l, 0), lambda *a: (24, 18, 18))
    f.part("glare", "head", (0, -13, -5.45))                                                          # the numbers were in the way
    f.box("glare", (-4, -3, 0), (8, 7, 0), pixelface(["kk....kk", "kkk..kkk", ".kk..kk.", "........", ".kkkkkk.", "kkk..kkk", "k......k"], {"k": (120, 16, 12)}))
    f.box("head", (-9.5, -7, -6), (19, 2, 2), over(cloth(IRON), (("front",), lambda x, y, w, h: PIT if y == 1 and 0 < x < w - 1 else None)))
    f.part("card", "head", (0, -5.2, -6.2))
    letters = {"L": ["k..", "k..", "k..", "kkk"], "A": ["kkk", "k.k", "kkk", "k.k"], "T": ["kkk", ".k.", ".k.", ".k."], "E": ["kkk", "kk.", "k..", "kkk"]}
    rows = ["." * 17] + ["." + ".".join(letters[c][y] for c in "LATE") + "." for y in range(4)] + ["." * 17]
    f.box("card", (-8.5, 0, 0), (17, 6, 0), lambda face, x, y, w, h: None if face not in ("front", "back") else (170, 24, 20) if rows[y][x if face == "front" else w - 1 - x] == "k" else paper)
    f.part("bell", "head", (0, -23, 0))
    f.box("bell", (-2.5, -3, -2.5), (5, 3, 5), cloth(GOLD, 8))
    reach(f, 7, -11, (3, 3), cloth(suit), cloth(suit), cloth((206, 200, 190)), True)
    bench(f, IRON, (92, 84, 80), lambda x, y, w, h: (60, 54, 54))
    for i, (x, z, h) in enumerate(((0, -21, 3), (3, -21, 5), (0, -18, 4), (3.5, -17.5, 2))):
        f.box("counter", (x, -5 - h, z), (2, h, 2), over(cloth(GOLD, 10), (SIDES, lambda x, y, w, h: mul(GOLD, 0.7) if y % 2 else None)))
    f.box("piece", (-3, -1, -2), (6, 1, 4), over(cloth(paper), (("top",), lambda x, y, w, h: (60, 60, 70) if y % 2 == 1 and 0 < x < 5 else None)))
    f.box("counter", (8, -6, -20), (7, 6, 6), over(plate_of(f, STEEL, 17), (("front",), lambda x, y, w, h: (196, 160, 70) if (x, y) in ((3, 2), (3, 3), (2, 3), (4, 3)) else None)))
    return f.finish()


# ---------------------------------------------------------------------------------- the ones who mind a place of their own
# Destinations and the first stalls of each zone (0.149.0). Until then every one of them was the Peddler.

HAIR, NIGHT, PALE, WAX, CLOAK = (38, 30, 28), (44, 44, 56), (196, 184, 166), (236, 222, 184), (30, 28, 34)


def fire(f, name, parent, pivot, w, h):
    """A candle's flame, two crossed sheets: flame() in yellow."""
    def burn(face, x, y, ww, hh):
        up = (hh - 1 - y) / max(1, hh - 1)
        dx = abs(x + 0.5 - ww / 2)
        return None if dx > (ww / 2) * (1 - up ** 1.4) + 0.35 else lit((255, 246, 200) if up < 0.4 and dx < 1 else (255, 196, 80) if up < 0.75 else (240, 120, 40))
    f.part(name, parent, pivot)
    f.box(name, (-w / 2, -h, 0), (w, h, 0), burn)
    f.part(name + "_b", name, (0, 0, 0), (0, math.pi / 2, 0))
    f.box(name + "_b", (-w / 2, -h, 0), (w, h, 0), burn)


def coachman():
    """The last coach came in with nobody holding the reins. The horse has been wearing him since."""
    f = Figure(4801)
    cloth, over = f.cloth, f.over
    coat, hide, mane = (92, 44, 40), (96, 68, 50), (34, 26, 24)
    f.part("body", None, (0, 13, 0), (0.06, 0, 0))
    f.box("body", (-8, -13, -5), (16, 24, 10), over(cloth(coat, folds=5), (("front",), lambda x, y, w, h: GOLD if x in (5, 10) and y % 4 == 2 else mul(coat, 0.6) if x in (7, 8) else None)))
    f.box("body", (-9.5, -14, -6), (19, 7, 12), cloth(mul(coat, 0.8), folds=4))                          # a driver's cape
    f.part("head", "body", (0, -13, 0))
    fur = cloth(hide, 6)
    f.box("head", (-3.5, -7, -2), (7, 8, 7), fur)
    f.box("head", (-4.5, -15, -4), (9, 9, 9), over(fur, (("left", "right"), lambda x, y, w, h: PIT if 2 <= x <= 5 and 2 <= y <= 4 else None)))
    f.box("head", (-1.5, -15.5, 4), (3, 15, 3), cloth(mane, 9, folds=2))
    for s in (-1, 1):
        f.box("head", (-4.5 if s < 0 else 2.5, -18, 2), (2, 3, 2), fur)
        f.box("head", (4.6 * s - 0.5, -13, -1), (1, 3, 3), over(cloth((226, 220, 206), 4), (ALL, lambda x, y, w, h: PIT if y == 1 and x == 1 else None)))
    f.box("head", (-5, -16, -4), (10, 1, 9), cloth(CLOAK))                                                # and his hat
    f.box("head", (-3.5, -22, -2.5), (7, 6, 7), over(cloth(CLOAK, 4), (SIDES, lambda x, y, w, h: (130, 40, 36) if y == 5 else None)))
    gum = (150, 62, 66)
    teeth = lambda x, y, w, h: TOOTH if x % 2 == 0 else mul(TOOTH, 0.7)
    f.part("snout", "head", (0, -12, -3))
    f.box("snout", (-4, -2.5, -11), (8, 5, 11), over(fur, (("front",), lambda x, y, w, h: PIT if y in (1, 2) and x in (1, 6) else None), (("bottom",), lambda *a: gum)))
    f.box("snout", (-3.5, 2.5, -10.6), (7, 1, 1), over(cloth(TOOTH), (("front",), teeth)))
    f.part("jaw", "head", (0, -9, -3))
    f.box("jaw", (-3.5, 0, -10), (7, 3, 10), over(fur, (("top",), lambda *a: gum)))
    f.box("jaw", (-3, -1, -9.6), (6, 1, 1), over(cloth(TOOTH), (("front",), teeth)))
    f.part("rider", "head", (0, -9.5, -2))                                                                # what is left of him, looking out
    f.box("rider", (-3, -3.5, -5), (6, 7, 5), over(cloth(PALE, 4), (("front",), pixels(["......", "kk..kk", "kw..wk", "......", ".kkkk.", ".kkkk.", "......"], {"k": PIT, "w": lit((255, 236, 190))}))))
    reach(f, 8.5, -11, (5, 4), cloth(coat), cloth(mul(coat, 1.15)), cloth((60, 44, 36)))
    f.part("tool", "right_fore", (0, 9.5, 0), (0.5, 0, 0))                                                # the whip
    f.box("tool", (-0.5, -0.5, -13), (1, 1, 14), cloth(WOOD))
    f.box("tool", (-0.5, 0, -13), (1, 6, 1), cloth(mane))
    bench(f, WOOD, (112, 78, 48), lambda x, y, w, h: STRAW if (x + y) % 3 else mul(STRAW, 0.8))
    f.box("piece", (-3, -1, -2), (6, 1, 1), cloth(IRON))                                                  # a horseshoe, for a boot
    f.box("piece", (-3, -1, -1), (2, 1, 3), cloth(IRON))
    f.box("piece", (1, -1, -1), (2, 1, 3), cloth(IRON))
    f.box("counter", (9, -7, -19), (5, 7, 5), lambda face, x, y, w, h: IRON if face in ("top", "bottom") or x in (0, 4) or y in (0, 6) else lit((255, 206, 110)))
    f.box("counter", (10.5, -9, -17.5), (2, 2, 2), cloth(IRON))
    return f.finish()


def drover():
    """They hung a bell on him so that he would not stray."""
    f = Figure(4802)
    cloth, over = f.cloth, f.over
    brass, skin = (172, 128, 58), (158, 120, 98)
    cow = over(cloth((222, 212, 196), 6), (ALL, lambda x, y, w, h: (62, 42, 34) if math.sin(x * 0.55 + 1) + math.sin(y * 0.5) + math.sin((x - y) * 0.35) > 0.8 else None))
    f.part("body", None, (0, 13, 0), (0.05, 0, 0))
    f.box("body", (-8, -12, -5), (16, 23, 10), cow)
    f.box("body", (-3, -14, -3), (6, 2, 6), over(cloth(skin), (("top",), lambda *a: (92, 28, 26))))
    f.box("body", (-14, -14, -2), (28, 3, 4), cloth(WOOD, folds=5))                                      # an ox's yoke
    for s in (-1, 1):
        f.box("body", (11 * s - 1, -33, -1), (2, 20, 2), cloth(WOOD))
    f.box("body", (-13, -35, -1.5), (26, 2, 3), cloth(mul(WOOD, 0.8), folds=5))
    f.part("bell", "body", (0, -33, 0))
    ring = over(cloth(brass, 7), (SIDES, lambda x, y, w, h: mul(brass, 1.25) if x in (2, 3) else (92, 130, 104) if (x * 5 + y * 7) % 17 == 0 else None))
    f.part("shell", "bell", (0, 7, 0))                                                                     # sits down on the shoulders, or is drawn up
    f.box("shell", (-1.5, -3, -1.5), (3, 3, 3), cloth(IRON))
    f.box("shell", (-4, 0, -4), (8, 3, 8), ring)
    dark = (("bottom",), lambda *a: PIT)
    f.box("shell", (-5.5, 3, -5.5), (11, 6, 11), over(ring, dark))
    f.box("shell", (-7, 9, -7), (14, 3, 14), over(ring, dark, (SIDES, lambda x, y, w, h: mul(brass, 0.6) if y == 0 else None)))
    f.part("head", "bell", (0, 7, 0))                                                                      # the clapper
    f.box("head", (-0.5, 0, -0.5), (1, 7, 1), cloth((120, 96, 66)))
    f.box("head", (-4, 6, -4), (8, 8, 8), over(cloth(skin, 5), (("front",), pixels(
        ["........", ".kkkkkk.", ".ktktkk.", "........", "...dd...", ".kk..kk.", ".kw..wk.", "........"], {"k": PIT, "t": TOOTH, "d": mul(skin, 0.7), "w": lit((255, 240, 200))}))))
    f.box("head", (-4.5, 13, -3.5), (9, 1, 8), cloth(HAIR, 8))                                            # the right way up for him
    for i in range(5):
        f.box("head", (-4 + 1.7 * i, 14, -2 + i % 2 * 2), (1, 2 + i % 3, 1), cloth(HAIR))
    reach(f, 8, -10, (4, 3), cow, cloth(skin), cloth(mul(skin, 0.9)), True)
    bench(f, WOOD, (112, 78, 48), lambda x, y, w, h: STRAW if (x + y) % 3 else mul(STRAW, 0.8))
    f.box("piece", (-3, -2, -2), (6, 2, 4), cow)
    f.box("counter", (9, -6, -19), (5, 5, 5), ring)
    f.box("counter", (8, -1, -20), (7, 1, 7), ring)
    f.box("counter", (10.5, -8, -17.5), (2, 2, 2), cloth(IRON))
    return f.finish()


def landlord():
    """Drink up, he said, and they did, and it was his turn."""
    f = Figure(4803)
    cloth, over = f.cloth, f.over
    oak, skin = (134, 88, 50), (204, 150, 122)
    staves = over(cloth(oak, 6, folds=3), (("top", "left", "right", "bottom"), lambda x, y, w, h: IRON if (y if h == 14 and w != 14 else x) in (2, 11) else None))
    f.part("legs", None, (0, 13, 0))
    f.box("legs", (-7, -2, -5), (14, 13, 10), cloth((58, 48, 44)))
    f.part("body", None, (0, 13, 0))
    f.box("body", (-10, -17, -7), (20, 13, 14), staves)                                                  # a barrel on its side, with the end to you
    f.box("body", (-7, -20, -7), (14, 19, 14), staves)
    f.part("maw", "body", (0, -10.5, -7.1))                                                               # what the end hides
    def gullet(face, x, y, w, h):
        d = math.hypot(x - 8.5, (y - 8) * 1.05)
        return None if face != "front" or d > 9 else TOOTH if 6.6 < d and int(math.degrees(math.atan2(y - 8, x - 8.5)) + 360) // 12 % 2 else (110, 26, 30) if d > 5 else (52, 10, 16) if d > 3 else PIT
    f.box("maw", (-9, -8.5, 0), (18, 17, 0), gullet)
    f.part("guest", "maw", (0, 0, -0.1))                                                                  # somebody who had one too many
    f.box("guest", (-3, -6, 0), (6, 6, 0), pixelface(["..ss..", ".ssss.", ".wssw.", ".ssss.", ".skks.", "..ss.."], {"s": (122, 104, 96), "w": lit((255, 236, 190)), "k": PIT}))
    lid = lambda half: over(cloth(mul(oak, 1.15), 5, folds=3), (("front",), lambda x, y, w, h: IRON if (y == 1 if half == "up" else y == h - 2) else None))
    f.part("lid_up", "body", (0, -19, -7))
    f.box("lid_up", (-7, 0, -1.5), (14, 9, 1), lid("up"))
    f.part("lid_dn", "body", (0, -2, -7))
    f.box("lid_dn", (-7, -8, -1.5), (14, 8, 1), lid("dn"))
    for i in range(7):                                                                                   # the staves bite
        f.box("lid_up", (-7 + 2 * i, 9, -1.3), (1, 2, 1), cloth(TOOTH))
        f.box("lid_dn", (-6 + 2 * i, -10, -1.7), (1, 2, 1), cloth(TOOTH))
    f.box("lid_up", (-1, 6, -3.5), (2, 2, 2), cloth(COPPER))                                             # the tap
    f.box("lid_up", (-0.5, 5, -4.5), (1, 3, 1), cloth(COPPER))
    f.part("head", "body", (0, -20, 0))                                                                   # nobody has told the head
    f.box("head", (-3.5, -7, -3.5), (7, 7, 7), over(cloth(skin, 5), (("front",), pixels([".......", ".......", "hh...hh", "kk...kk", "..rrr..", ".hhhhh.", "..kkk.."], {"k": (70, 40, 36), "h": (150, 120, 84), "r": (206, 92, 76)}))))
    f.box("head", (-4, -8, -4), (8, 2, 8), cloth((206, 196, 176)))
    for s, side in ((-1, "right"), (1, "left")):
        f.part(side + "_arm", "body", (10 * s, -15, 0), (-0.55, 0, -0.15 * s))
        f.part(side + "_fore", side + "_arm", (0, 8, 0), (-0.85, 0, 0.25 * s))
        f.box(side + "_arm", (-2.5, -2, -2.5), (5, 10, 5), cloth((206, 196, 176), folds=3))
        f.box(side + "_fore", (-2, 0, -2), (4, 8, 4), cloth(skin))
        f.box(side + "_fore", (-2.5, 7, -2.5), (5, 4, 4), cloth(skin))
    f.part("tool", "right_fore", (0, 11, 0), (1.4, 0, 0))                                                 # a cloth and a mug
    f.box("tool", (-2.5, -3, -2.5), (5, 6, 5), over(cloth((150, 152, 158)), (("top",), lambda x, y, w, h: (246, 240, 220) if 0 < x < 4 and 0 < y < 4 else None)))
    bench(f, WOOD, (112, 78, 48), lambda x, y, w, h: (96, 56, 30))
    f.box("piece", (-2.5, -1, -2), (5, 1, 4), cloth((206, 196, 176)))
    for (x, z) in ((8, -20), (12, -18.5)):
        f.box("counter", (x, -5, z), (4, 5, 4), over(cloth((150, 152, 158)), (("top",), lambda x, y, w, h: (246, 240, 220) if 0 < x < 3 and 0 < y < 3 else None)))
    return f.finish()


def innkeeper():
    """There is always a room. It is quite a small room."""
    f = Figure(4804)
    cloth, over = f.cloth, f.over
    gown, oak, skin = (150, 146, 132), (104, 64, 40), (206, 196, 178)
    f.part("body", None, (0, 13, 0), (0.04, 0, 0))
    f.box("body", (-5.5, -13, -4), (11, 24, 8), cloth(gown, folds=3))
    f.box("body", (-6.5, -14, -4.5), (13, 4, 9), cloth(mul(gown, 0.8)))
    f.box("body", (-3, -7, -5), (6, 1, 1), cloth(IRON))                                                   # everybody's keys
    for i in range(3):
        f.box("body", (-3 + 2 * i, -6, -5), (1, 3 + i % 2, 1), cloth(GOLD))
    f.part("head", "body", (0, -14, 0))
    frame = cloth(mul(oak, 0.62), 5)
    f.box("head", (-7, -20, -3), (14, 20, 7), over(frame, (("front",), lambda x, y, w, h: (18, 12, 14) if 1 < x < 12 and 1 < y else None)))
    f.box("head", (-8, -22, -4), (16, 2, 9), frame)
    f.part("lodger", "head", (0, -6, -3.1))                                                               # who has it now
    f.box("lodger", (-4, -7, 0), (8, 11, 0), pixelface([".ssssss.", "ssssssss", "skkssKKs", "skwssWKs", "skkssKKs", "ssssssss", "ssskksss", "sskkkkss", "sskkkkss", "sskkkkss", ".sskkss."],
          {"s": skin, "k": PIT, "K": PIT, "w": lit((255, 240, 200)), "W": lit((255, 240, 200))}))
    f.part("door", "head", (-5, -10, -3.2))                                                               # hinged on its right
    panel = (("front", "back"), lambda x, y, w, h: mul(oak, 0.68) if x in (1, 8) and (2 <= y <= 7 or 10 <= y <= 15) or 1 <= x <= 8 and y in (2, 7, 10, 15) else None)
    f.box("door", (0, -8, -1), (10, 18, 1), over(cloth(oak, 5), panel, (("front",), pixels(["ggg", "..g", ".g.", ".g."], {"g": GOLD}, 4, 3))))
    f.box("door", (8, 1, -2), (1, 2, 1), cloth(GOLD))
    f.part("keyhole", "door", (8.5, 4.5, -1.1))                                                          # it is being looked through
    f.box("keyhole", (-0.5, -1, 0), (1, 2, 0), lambda *a: lit((255, 240, 200)))
    f.part("grip", "head", (5.5, -5, -4))                                                                 # and it has hold of the frame
    for i in range(4):
        f.box("grip", (-1.5, -3 + 1.7 * i, -0.6), (4, 1, 1), cloth(skin))
    reach(f, 6.5, -11, (4, 3), cloth(gown), cloth(mul(gown, 0.9)), cloth(skin), True)
    f.part("tool", "left_fore", (0, 10, -1), (1.55, 0, 0))                                                # a candle to light you up
    f.box("tool", (-2, 0, -2), (4, 1, 4), cloth(GOLD))
    f.box("tool", (-1, -6, -1), (2, 6, 2), cloth(WAX))
    fire(f, "candle", "tool", (0, -6, 0), 3, 5)
    bench(f, WOOD, (112, 78, 48), lambda x, y, w, h: (206, 196, 176))
    f.box("piece", (-3.5, -1, -2.5), (7, 1, 5), over(cloth((236, 228, 206)), (("top",), lambda x, y, w, h: (70, 60, 70) if y % 2 and x != 3 else None)))
    f.box("counter", (8, -3, -20), (7, 3, 5), cloth(oak))
    f.box("counter", (10, -5, -18.5), (3, 2, 3), cloth(GOLD, 10))                                         # ring for service
    return f.finish()


def dead_sexton():
    """He rings it himself, morning and evening. There was only the one rope."""
    f = Figure(4811)
    cloth, over = f.cloth, f.over
    coat, skin, rope = (56, 54, 62), (150, 142, 146), (170, 142, 96)
    twist = over(cloth(rope, 6), (SIDES, lambda x, y, w, h: mul(rope, 0.7) if (x + y) % 3 == 0 else None))
    f.part("hang", None, (0, -25, 0))
    f.box("hang", (-1.5, -8, 0), (3, 26, 3), twist)
    f.part("body", "hang", (0, 34, 0))
    f.box("body", (-6.5, -13, -4), (13, 22, 8), over(cloth(coat, folds=4), (("front",), lambda x, y, w, h: (120, 116, 112) if abs(x - 6) < 2 - y * 0.2 else None)))
    f.box("body", (-7.5, -13, -4.5), (15, 4, 9), cloth(mul(coat, 0.8)))
    f.box("body", (-1.5, -21, -1.5), (3, 9, 3), over(cloth(skin), (SIDES, lambda x, y, w, h: (110, 76, 92) if y in (1, 4, 6) else None)))        # a good deal of neck
    f.box("body", (-2.5, -20, -2.5), (5, 2, 5), twist)
    f.part("head", "body", (0, -20, 0))
    f.box("head", (-4, -8, -4.5), (8, 8, 8), over(cloth(skin, 5), (("front",), pixels(["........", "........", ".kk..kk.", ".kk..kk.", "........", "..kkkk..", "..kkkk..", "........"], {"k": PIT})),
          (("top", "back"), lambda x, y, w, h: HAIR if (x * 3 + y) % 5 else None)))
    f.box("head", (-1, -2.5, -6), (2, 4, 2), cloth((112, 60, 84)))                                        # his tongue
    f.part("awake", "head", (0, 0, 0))
    f.box("awake", (-4, -8, -4.7), (8, 8, 0), pixelface(["........", "........", ".kb..bk.", "........", "........", "........", "........", "........"], {"b": lit(BLUE), "k": PIT}))
    for s, side in ((-1, "right"), (1, "left")):
        f.part(side + "_arm", "body", (7.5 * s, -11, 0), (0, 0, -0.06 * s))
        f.part(side + "_fore", side + "_arm", (0, 8, 0))
        f.box(side + "_arm", (-1.5, -2, -2), (3, 10, 4), cloth(coat))
        f.box(side + "_fore", (-1.5, 0, -1.5), (3, 7, 3), cloth(coat))
        for i in range(3):
            f.box(side + "_fore", (-1.6 + 1.1 * i, 7, -0.5), (1, 4, 1), cloth(skin))
    bench(f, (92, 76, 62), (76, 62, 54), lambda x, y, w, h: SOIL)
    f.box("piece", (-3, -2, -1.5), (6, 2, 3), cloth(BONE))
    f.box("counter", (8, -4, -20), (8, 4, 7), cloth((82, 58, 44), folds=3))                               # a very small coffin
    f.box("counter", (9, -5, -19), (6, 1, 5), over(cloth((82, 58, 44)), (("top",), lambda x, y, w, h: GOLD if x == 2 or y == 2 else None)))
    return f.finish()


def dead_digger():
    """He has not needed the spade for years. Nor the eyes."""
    f = Figure(4812)
    cloth, over = f.cloth, f.over
    fur, flesh, claw = (48, 42, 48), (222, 134, 132), (214, 200, 170)
    pelt = over(cloth(fur, 8), (ALL, lambda x, y, w, h: SOIL if (x * 7 + y * 5) % 23 == 0 else None))
    f.part("body", None, (0, 9, 1), (0.16, 0, 0))
    f.box("body", (-10, -13, -6), (20, 27, 13), pelt)
    f.box("body", (-8, -16, -5), (16, 3, 11), pelt)
    f.box("body", (-5, -8, -7), (10, 16, 1), cloth((104, 84, 62), folds=4))
    f.part("head", "body", (0, -14, -4))
    f.box("head", (-5, -7, -5), (10, 9, 9), pelt)                                                         # no eyes: there is no place for them
    f.box("head", (-3.5, -5, -9), (7, 6, 4), pelt)
    f.box("head", (-2.5, -4, -11), (5, 4, 2), cloth(flesh, 6))
    f.part("mouth", "head", (0, -2, -11.2))
    def round_mouth(face, x, y, w, h):
        d = math.hypot(x - 3, y - 3)
        return None if face != "front" or d > 3.6 else TOOTH if 2 < d and (x + y) % 2 else (150, 40, 50) if d > 2 else PIT
    f.box("mouth", (-3.5, -3.5, 0), (7, 7, 0), round_mouth)
    for i in range(10):                                                                                  # and round it, what he feels his way with
        f.part("ray%d" % i, "head", (0, -2, -11), (0, 0, i * math.tau / 10))
        f.part("finger%d" % i, "ray%d" % i, (0, -2, 0))
        f.box("finger%d" % i, (-1, -6, -0.5), (2, 6, 1), over(cloth(flesh, 6), (("front",), lambda x, y, w, h: mul(flesh, 1.12) if y % 2 else mul(flesh, 0.8))))
    f.box("head", (-6, -9, -4), (12, 2, 9), cloth((92, 70, 50)))                                          # the cap
    f.box("head", (-5, -11, -3), (10, 2, 7), cloth((92, 70, 50)))
    for s, side in ((-1, "right"), (1, "left")):
        f.part(side + "_arm", "body", (10.5 * s, -9, -2), (-1.0, 0, -0.10 * s))
        f.part(side + "_fore", side + "_arm", (0, 7, 0), (-0.85, 0, 0.14 * s))
        f.box(side + "_arm", (-3, -2, -3), (6, 10, 6), pelt)
        f.box(side + "_fore", (-4, 0, -1.5), (8, 7, 3), cloth(flesh, 7))                                   # hands like shovels
        for i in range(5):
            f.box(side + "_fore", (-4.2 + 1.75 * i, 7, -0.5), (1, 4 + (i in (1, 2, 3)) * 2, 1), cloth(claw))
    bench(f, (92, 76, 62), (76, 62, 54), lambda x, y, w, h: SOIL)
    f.box("piece", (-3, -2, -2.5), (6, 2, 5), cloth(SOIL, 12))
    f.box("piece", (-1, -3, -1), (3, 1, 1), cloth(BONE))
    f.box("counter", (8, -3, -20), (7, 3, 6), cloth(SOIL, 12))
    for i, x in enumerate((9, 10.5, 12, 13.5)):                                                           # what he brought up
        f.box("counter", (x, -7 - i % 2, -17), (1, 4 + i % 2, 1), cloth(BONE))
    return f.finish()


def dead_chaplain():
    """One candle is lit from the next. He was the first."""
    f = Figure(4813)
    cloth, over = f.cloth, f.over
    robe, sash = (70, 48, 82), (214, 200, 160)
    wax = over(cloth(WAX, 5), (SIDES, lambda x, y, w, h: mul(WAX, 0.86) if x % 3 == 1 and h > 3 else None))
    drip = over(wax, (SIDES, lambda x, y, w, h: "hole" if y > h - 1 - (x * 5) % 4 else None))
    f.part("body", None, (0, 13, 0), (0.04, 0, 0))
    f.box("body", (-7, -13, -5), (14, 24, 10), over(cloth(robe, folds=4), (("front",), lambda x, y, w, h: sash if x in (3, 4, 9, 10) else None)))
    f.box("body", (-8, -15, -6), (16, 8, 12), drip)                                                       # it has run down over his shoulders
    f.part("head", "body", (0, -14, 0))
    f.box("head", (-4.5, -11, -4.5), (9, 12, 9), wax)
    for i, (x, z, h) in enumerate(((-3.5, -3.5, 3), (0, -4, 5), (3.5, -3, 2), (-2, 2, 6), (2.5, 2, 4))):
        f.box("head", (x - 1, -11 - h, z - 1), (2, h, 2), wax)
        fire(f, "wick%d" % i, "head", (x, -11 - h, z), 3, 4)
    f.part("face", "head", (0, -9, -4.6))                                                                  # as low as it has got today
    slid = ["ssssssss", "ssssssss", "skkssssss"[:8], "skkssskk", "skkssskk", "ssssskks"[:8], "ssdsskks"[:8], "ssdsssss", "ssdsssss", "ssssssss", "sskkssss", "skkkksss", "skkkkkss", "sskkkkss", "ssskkkss", ".ssssss.", "..ss.ss.", "..s...s."]
    f.box("face", (-4, 0, -2), (8, 18, 2), lambda face, x, y, w, h: {"s": mul(WAX, 0.93), "k": (70, 40, 34), "d": mul(WAX, 0.75)}.get(slid[y][x]) if face == "front" else mul(WAX, 0.85) if y < 15 else None)
    f.part("awake", "face", (0, 0, -2.1))
    f.box("awake", (-4, 0, 0), (8, 18, 0), pixelface(["." * 8] * 3 + [".ww.....", "......ww"] + ["." * 8] * 13, {"w": lit((255, 206, 100))}))
    for s, side in ((-1, "right"), (1, "left")):
        f.part(side + "_arm", "body", (7.5 * s, -11, 0), (-0.62, -0.10, 0) if s < 0 else (-0.45, 0, -0.95))
        f.part(side + "_fore", side + "_arm", (0, 6.5, 0), (-1.0, 0, 0) if s < 0 else (-0.5, 0, -1.9))
        f.box(side + "_arm", (-2.5, -2, -2.5), (5, 9, 5), cloth(robe))
        f.box(side + "_fore", (-1.5, -1, -1.5), (3, 9, 3), wax)
        if s < 0:
            for i in range(3):
                f.box(side + "_fore", (-1.6 + 1.1 * i, 8, -0.5), (1, 4, 1), wax)
        else:                                                                                            # one hand is lit too
            f.box(side + "_fore", (-3, 8, -1), (6, 4, 2), wax)
            for i, (x, h) in enumerate(((-3, 4), (-1.2, 5), (0.6, 5), (2.2, 3))):
                f.box(side + "_fore", (x, 12, -0.5), (1, h, 1), wax)
                f.part("tip%d" % i, side + "_fore", (x + 0.5, 12 + h, 0), (math.pi, 0, 0))
                fire(f, "wick%d" % (5 + i), "tip%d" % i, (0, 0, 0), 3, 4)
    bench(f, (92, 76, 62), (76, 62, 54), lambda x, y, w, h: WAX if (x + y) % 2 else mul(WAX, 0.8))
    for i, (x, z, h) in enumerate(((9, -19, 6), (12, -17, 9), (13, -20, 4))):
        f.box("counter", (x, -h, z), (2, h, 2), wax)
        fire(f, "wick%d" % (9 + i), "counter", (x + 1, -h, z + 1), 3, 4)
    f.box("piece", (-4, -2, -1), (8, 2, 2), wax)
    return f.finish()


def dead_vigil():
    """Somebody has to stay awake with them. It takes four hands."""
    f = Figure(4814)
    cloth, over = f.cloth, f.over
    robe, skin = (48, 46, 56), (172, 164, 156)
    f.part("body", None, (0, 13, 0), (0.08, 0, 0))
    f.box("body", (-7, -13, -4.5), (14, 24, 9), cloth(robe, folds=4))
    f.box("body", (-8, -14, -5), (16, 5, 10), cloth(mul(robe, 0.8)))
    f.part("head", "body", (0, -14, -1))
    f.box("head", (-5.5, -11, -4), (11, 11, 8), over(cloth(skin, 5), (("front",), pixels(["..........."] * 8 + ["...kkkkk...", "...kkkkk...", "..........."], {"k": (70, 48, 50)}))))
    f.box("head", (-6, -12, -3), (12, 3, 8), cloth((206, 202, 196), 9))
    for s, side in ((-1, "r"), (1, "l")):
        f.part("ball_" + side, "head", (3.2 * s, -6, -4))
        f.box("ball_" + side, (-3, -3, -3), (6, 6, 4), over(cloth((236, 230, 216), 3), (("front", "left", "right"), lambda x, y, w, h: (190, 70, 66) if (x * 3 + y * 4) % 7 == 0 and (x in (0, 5) or y in (0, 5)) else None)))
        f.part("pupil_" + side, "ball_" + side, (0, 0, -3.1))
        f.box("pupil_" + side, (-0.5, -0.5, 0), (1, 1, 0), lambda *a: PIT)
        f.box("pupil_" + side, (-1.5, -1.5, 0.05), (3, 3, 0), lambda *a: lit((110, 170, 220)))
        f.part("lid_" + side, "head", (3.2 * s, -9.6, -4))                                                   # they will keep trying to shut
        f.box("lid_" + side, (-3.5, -1, -3.4), (7, 3, 4), cloth(mul(skin, 0.82)))
        f.part("hold_" + side, "body", (7 * s, -13, -2), (0, 0, -2.52 * s))                                # the other two hands
        f.box("hold_" + side, (-1.5, -1, -1.5), (3, 14, 3), cloth(robe))
        f.part("holdf_" + side, "hold_" + side, (0, 12.2, 0), (0, 0, -1.9 * s))
        f.box("holdf_" + side, (-1, -1, -1.5), (2, 7, 3), cloth(robe))
        f.box("holdf_" + side, (-1.5, 5, -7), (3, 2, 7), cloth(skin))
        for i in range(2):
            f.box("holdf_" + side, (-1.5 + 2 * i, 5 + (0 if s > 0 else 0), -9), (1, 3, 2), cloth(skin))
    reach(f, 7.5, -10, (4, 3), cloth(robe), cloth(robe), cloth(skin), True)
    bench(f, (92, 76, 62), (76, 62, 54), lambda x, y, w, h: WAX if (x + y) % 2 else mul(WAX, 0.8))
    f.box("piece", (-4, -1, -2.5), (8, 1, 5), over(cloth((222, 212, 186)), (("top",), lambda x, y, w, h: (70, 60, 60) if y in (1, 3) and x not in (3, 4) else None)))
    f.box("counter", (9, -9, -18), (2, 9, 2), cloth(WAX))
    fire(f, "wick0", "counter", (10, -9, -17), 3, 5)
    f.box("counter", (12, -3, -19), (4, 3, 4), over(cloth(GRAVE), (("top",), lambda *a: (40, 24, 18))))        # coffee
    return f.finish()


def dead_family():
    """The vault was built for one."""
    f = Figure(4815)
    cloth, over = f.cloth, f.over
    shroud = (112, 116, 128)
    f.part("body", None, (0, 13, 0), (0.03, 0, 0))
    f.box("body", (-8, -12, -5.5), (16, 23, 11), over(cloth(shroud, folds=4), (("front",), lambda x, y, w, h: mul(shroud, 0.6) if x in (7, 8) else None)))
    f.box("body", (-9, -13, -6), (18, 4, 12), cloth(mul(shroud, 0.8), folds=3))
    def skull(part, r, tall, deep, bone, brow):
        w = 2 * r
        rows = lambda x, y, ww, h: PIT if (1 <= x < 1 + r - 2 or ww - r + 1 <= x < ww - 1) and brow <= y < brow + max(2, r - 2) else PIT if y >= h - 2 and x % 2 and 0 < x < ww - 1 else None
        f.box(part, (-r, -tall, -deep / 2), (w, tall, deep), over(cloth(bone, 5), (("front",), rows)))
        f.part(part + "_eyes", part, (0, 0, -deep / 2 - 0.15))
        f.box(part + "_eyes", (-r, -tall, 0), (w, tall, 0), lambda face, x, y, ww, h: lit(BLUE) if face == "front" and y == brow + 1 and x in (1 + (r - 2) // 2, ww - 2 - (r - 2) // 2) else None)
    f.part("head", "body", (0, -13, 0))                                                                    # Father
    skull("head", 5, 9, 9, (206, 196, 170), 2)
    f.box("head", (-4, -1, -6), (8, 5, 2), over(cloth((150, 146, 140), 9, folds=2), (SIDES, lambda x, y, w, h: "hole" if y == h - 1 and x % 2 else None)))
    f.part("head2", "body", (0, -22, 0))                                                                   # Mother
    skull("head2", 4, 7, 7, (222, 214, 190), 2)
    f.box("head2", (-5, -8, -3), (10, 7, 8), over(cloth((72, 60, 84)), (("front",), lambda x, y, w, h: "hole")))
    f.part("head3", "body", (0, -29, 0))                                                                   # and the little one
    skull("head3", 3, 5, 5, (232, 226, 206), 1)
    f.part("wax", "head3", (0, -5, 0))
    f.box("wax", (-1, -2, -1), (2, 2, 2), cloth(WAX))
    flame(f, "candle", "wax", (0, -2, 0), 3, 3)
    reach(f, 9, -11, (5, 3), cloth(shroud), cloth(BONE), cloth(BONE), True)
    for s, side in ((-1, "right"), (1, "left")):                                                         # hers, and then the small ones
        for n, (x, y, l) in enumerate(((5, -23, 7), (3, -29.5, 4))):
            f.part("%s_arm%d" % (side, n + 2), "body", (x * s, y + 1, -1), (-0.8, 0, -0.6 * s))
            f.box("%s_arm%d" % (side, n + 2), (-0.5, 0, -0.5), (1, l, 1), cloth(BONE))
            f.box("%s_arm%d" % (side, n + 2), (-1.5, l, -0.5), (3, 2, 1), over(cloth(BONE), (("front", "back"), lambda x, y, w, h: "hole" if x == 1 and y == 1 else None)))
    bench(f, (92, 76, 62), (76, 62, 54), lambda x, y, w, h: SOIL)
    f.box("piece", (-3, -2, -2), (6, 2, 4), cloth(SLATE))
    f.box("counter", (8, -6, -20), (7, 6, 6), over(cloth(GRAVE), (("front",), pixels([".......", ".k.k.k.", ".k.k.k.", ".k.k.k.", ".......", "......."], {"k": PIT}))))
    f.box("counter", (7.5, -8, -20.5), (8, 2, 7), cloth(mul(GRAVE, 1.15)))
    return f.finish()


def mourner():
    """She has cried her eyes out. All but one."""
    f = Figure(4816)
    cloth, over = f.cloth, f.over
    dress, skin = (34, 32, 42), (226, 208, 196)
    f.part("body", None, (0, 13, 0), (0.05, 0, 0))
    f.box("body", (-6, -13, -4), (12, 14, 8), over(cloth(dress, 5, folds=3), (("front",), lambda x, y, w, h: (120, 116, 128) if x in (5, 6) and y % 3 == 1 else None)))
    f.box("body", (-10, -1, -7), (20, 12, 14), cloth(dress, 5, folds=4))
    f.box("body", (-8, -14, -5), (16, 6, 10), over(cloth(mul(dress, 1.3), 5), (SIDES, lambda x, y, w, h: "hole" if y == h - 1 and x % 2 else None)))
    f.part("head", "body", (0, -14, 0))                                                                    # a wrist, and on it a hand
    f.box("head", (-2, -5, -1.5), (4, 6, 3), cloth(skin, 4))
    f.box("head", (-4.5, -12, -2), (9, 8, 4), over(cloth(skin, 4), (("front",), lambda x, y, w, h: mul(skin, 0.8) if y == 1 and x % 7 or x == 6 and y > 4 else None)))
    for i, (x, l) in enumerate(((-3.4, 6), (-1.2, 8), (1.2, 8), (3.4, 6))):
        f.part("digit%d" % i, "head", (x, -12, 0), (0, 0, 0.09 * (i - 1.5)))
        f.box("digit%d" % i, (-1, -l / 2, -1), (2, l // 2, 2), cloth(skin, 4))
        f.part("tipp%d" % i, "digit%d" % i, (0, -l / 2, 0))
        f.box("tipp%d" % i, (-1, -l / 2, -1), (2, l // 2, 2), over(cloth(skin, 4), (("front",), lambda x, y, w, h: (120, 30, 44) if y == 0 else None)))
    f.part("thumb", "head", (4.5, -7, 0), (0, 0, 0.8))
    f.box("thumb", (-1, -5, -1), (2, 5, 2), cloth(skin, 4))
    f.part("shut", "head", (0, -8, -2.1))
    f.box("shut", (-3.5, -2, 0), (7, 4, 0), pixelface([".......", "k.....k", ".kkkkk.", "..k.k.."], {"k": (90, 50, 52)}))
    f.part("awake", "head", (0, -8, -2.15))
    f.box("awake", (-3.5, -2.5, 0), (7, 5, 0), pixelface([".kkkkk.", "kwwrwwk", "wwrkrww", "kwwrwwk", ".kkkkk."], {"k": (90, 50, 52), "w": lit((250, 244, 230)), "r": lit((150, 190, 220))}))
    f.part("tear", "head", (0, -5.5, -2.2))
    f.box("tear", (-0.5, 0, 0), (1, 2, 0), lambda *a: (90, 120, 160))
    f.part("veil", "head", (0, -20, 1))                                                                    # drawn over all of it, till she lifts it
    crape = over(cloth(CLOAK, 3, folds=3), (SIDES, lambda x, y, w, h: "hole" if y == h - 1 and x % 3 == 1 else (92, 88, 104) if y == h - 3 else None))
    f.box("veil", (-7, 1, -5.5), (14, 20, 9), crape)
    for (x, h) in ((-5, 2), (-1.7, 4), (1.7, 4), (5, 2)):                                                  # it does not lie as it would on a head
        f.box("veil", (x - 1.5, 1 - h, -2), (3, h, 3), cloth(CLOAK, 3))
    reach(f, 6.5, -11, (3, 3), cloth(dress, 5), cloth(dress, 5), cloth(skin), True)
    bench(f, (92, 76, 62), (76, 62, 54), lambda x, y, w, h: SOIL)
    f.box("piece", (-3, -1, -2), (6, 1, 4), over(cloth((206, 206, 214)), (ALL, lambda x, y, w, h: (150, 150, 166) if (x + y) % 3 == 0 else None)))      # a wet handkerchief
    for i, (x, z) in enumerate(((9, -19), (11.5, -18), (10, -16.5))):
        f.box("counter", (x, -7 - i % 2, z), (1, 7 + i % 2, 1), cloth((74, 104, 66)))
        f.box("counter", (x - 1, -9 - i % 2, z - 1), (3, 2, 3), cloth((236, 234, 226)))
    f.box("counter", (9, -4, -19), (4, 4, 4), cloth(GRAVE))
    return f.finish()


# ---- the Sunken Garden's places and the Foundry's (0.150.0)

HEDGE, MARBLE, CHITIN, WATER = (62, 96, 50), (222, 222, 214), (178, 84, 62), (96, 156, 190)
GBENCH, GBOX, FBENCH, FBOX = (104, 92, 66), (112, 104, 64), IRON, (92, 84, 80)


def garden_grower():
    """He keeps the cabbages. It is hard to say from which end."""
    f = Figure(4901)
    cloth, over = f.cloth, f.over
    shirt, dung, leaf = (150, 120, 84), (72, 84, 104), (112, 152, 84)
    f.part("body", None, (0, 13, 0), (0.06, 0, 0))
    f.box("body", (-7, -13, -5), (14, 24, 10), over(cloth(shirt, folds=4), (("front",), lambda x, y, w, h: dung if y > 6 or x in (3, 10) else None), (("back", "left", "right"), lambda x, y, w, h: dung if y > 8 else None)))
    f.part("head", "body", (0, -13, 0))
    f.box("head", (-1.5, -2, -1.5), (3, 4, 3), cloth((186, 204, 150)))
    f.box("head", (-3.5, -9, -3.5), (7, 7, 7), over(cloth((226, 220, 186), 4), (("front",), pixels([".......", "kkk.kkk", "kwk.kwk", "kkk.kkk", ".......", "..kkk..", "..kkk.."], {"k": (70, 74, 44), "w": lit((230, 250, 170))}))))
    vein = lambda x, y, w, h: (206, 222, 168) if x == w // 2 or (abs(x - w // 2) == (h - y) % 4 and y % 4 < 2) else None
    ragged = lambda x, y, w, h: "hole" if y == 0 and x % 3 == 1 or x in (0, w - 1) and y % 4 == 0 else None
    for i in range(12):                                                                                   # two rows of leaves, wrapped round what is in there
        out = i >= 6
        f.part("leaf%d" % i, "head", (0, -1, 0), (0, (i % 6 + (0.5 if out else 0)) * math.tau / 6, 0))
        f.part("peel%d" % i, "leaf%d" % i, (0, 0, -5 if out else -4))
        c = mul(leaf, 0.85 if out else 1.12)
        if out:
            f.box("peel%d" % i, (-4, -8, -1), (8, 9, 1), over(cloth(c, 5), (("front", "back"), vein), (ALL, ragged)))
        else:
            f.box("peel%d" % i, (-3.5, -10, -1), (7, 11, 1), over(cloth(c, 5), (("front", "back"), vein)))
            f.box("peel%d" % i, (-2.5, -11, -0.5), (5, 1, 5), cloth(c, 5))
    reach(f, 7, -11, (4, 3), cloth(shirt), cloth(mul(shirt, 0.85)), cloth((120, 140, 84)), True)
    bench(f, GBENCH, GBOX, lambda x, y, w, h: SOIL)
    ball = over(cloth(leaf, 6), (ALL, lambda x, y, w, h: (206, 222, 168) if x == 2 or y == 2 else None))
    for (x, z) in ((0, -21), (3, -18)):
        f.box("counter", (x, -10, z), (4, 4, 4), ball)
    f.box("piece", (-2, -4, -2), (4, 4, 4), ball)
    f.box("counter", (8, -5, -20), (6, 5, 6), ball)                                                       # this one is looking
    f.box("counter", (9, -4, -20.3), (4, 2, 0), pixelface(["w..w", "k..k"], {"w": lit((230, 250, 170)), "k": PIT}))
    return f.finish()


def garden_ferryman():
    """He was under the boat for a week. Something moved in."""
    f = Figure(4902)
    cloth, over = f.cloth, f.over
    shell = over(cloth(CHITIN, 6), (ALL, lambda x, y, w, h: mul(CHITIN, 0.72) if y % 4 == 3 else None))
    skin = (176, 190, 184)
    f.part("body", None, (0, 13, 0), (0.08, 0, 0))
    f.box("body", (-8, -10, -5), (16, 21, 11), shell)
    f.box("body", (-6, -12, -6), (12, 5, 11), shell)
    f.part("head", "body", (0, -11, -2))
    f.box("head", (-4, -8, -4), (8, 9, 8), over(cloth(skin, 4), (("front",), pixels(["........", "........", ".kk..kk.", ".kk..kk.", "...dd...", "........", ".kkkkkk.", ".kkkkkk.", "..kkkk.."], {"k": PIT, "d": mul(skin, 0.75)}))))
    for s, side in ((-1, "r"), (1, "l")):                                                               # its eyes, out of his
        f.part("stalk_" + side, "head", (2 * s, -5, -4), (0.5, 0, 0.35 * s))
        f.box("stalk_" + side, (-0.5, -8, -0.5), (1, 8, 1), cloth(CHITIN))
        f.box("stalk_" + side, (-1.5, -11, -1.5), (3, 3, 3), over(cloth(PIT, 2), (("front", "left", "right"), pixels(["ww.", "ww.", "..."], {"w": lit((255, 240, 190))}))))
        for i in range(2):                                                                               # feelers in the mouth
            f.part("feel_%s%d" % (side, i), "head", ((1 + i) * s, -1, -4), (-0.5, 0, -0.2 * s))
            f.box("feel_%s%d" % (side, i), (-0.5, 0, -0.5), (1, 5, 1), cloth(CHITIN))
    hull = over(cloth((92, 84, 66), 6, folds=5), (ALL, lambda x, y, w, h: MOSS if (x * 5 + y * 7) % 29 == 0 else None))
    f.part("boat", "body", (0, -14, 5))                                                                    # keel up, as it was found
    f.box("boat", (-16, -5, -14), (32, 3, 16), over(hull, (("bottom",), lambda *a: (30, 26, 24))))
    f.box("boat", (-14, -8, -13), (28, 3, 14), hull)
    f.box("boat", (-11, -10, -11), (22, 2, 10), hull)
    f.box("boat", (-13, -11, -6.5), (26, 1, 1), cloth(WOOD))
    for s, side in ((-1, "right"), (1, "left")):                                                        # and these are its own
        f.part(side + "_arm", "body", (9 * s, -7, -2), (-1.35, 0, -0.30 * s))
        f.part(side + "_fore", side + "_arm", (0, 8, 0), (-0.55, 0, 0.45 * s))
        f.box(side + "_arm", (-2, -2, -2), (4, 10, 4), shell)
        f.box(side + "_fore", (-3, 0, -2), (6, 5, 4), shell)
        for t, k in ((-1, "a"), (1, "b")):
            f.part("claw_%s_%s" % (side, k), side + "_fore", (1.8 * t, 4.5, 0), (0, 0, -0.12 * t))
            f.box("claw_%s_%s" % (side, k), (-1.5, 0, -1.5), (3, 6 if t * s < 0 else 7, 3), over(shell, (SIDES, lambda x, y, w, h: (60, 30, 28) if y >= h - 2 else None)))
    bench(f, GBENCH, GBOX, lambda x, y, w, h: (70, 110, 116))
    f.box("counter", (0, -8, -21), (6, 2, 2), cloth((140, 156, 160)))
    f.box("counter", (1, -8, -18), (6, 2, 2), cloth((120, 136, 130)))
    f.box("piece", (-4, -2, -1), (6, 2, 2), over(cloth((140, 156, 160)), (("front",), lambda x, y, w, h: PIT if x == 1 and y == 0 else None)))
    f.box("piece", (2, -2.5, -1), (2, 3, 1), cloth((120, 136, 130)))
    f.box("counter", (9, -7, -18), (5, 7, 5), lambda face, x, y, w, h: IRON if face in ("top", "bottom") or x in (0, 4) or y in (0, 6) else lit((190, 236, 190)))
    return f.finish()


def garden_topiary():
    """She was cut to look at. She looks back."""
    f = Figure(4903)
    cloth, over = f.cloth, f.over
    hedge = over(cloth(HEDGE, 9), (ALL, lambda x, y, w, h: mul(HEDGE, 1.35) if (x * 3 + y * 5) % 11 == 0 else None))
    f.part("fan", None, (0, 5, 5))
    for i in range(9):
        k = i - 4
        n = 26 - int(abs(k) * 1.7)
        f.part("plume%d" % i, "fan", (0, 0, abs(k) * 0.15), (0, 0, k * 0.33))
        f.box("plume%d" % i, (-1, -n + 5, 0), (2, n - 5, 1), hedge)
        f.box("plume%d" % i, (-3.5, -n, -0.4), (7, 7, 1), over(hedge, (("front",), lambda x, y, w, h: (150, 170, 80) if math.hypot(x - 3, y - 3) > 2.8 else (40, 62, 40))))
        f.part("wink%d" % i, "plume%d" % i, (0, -n + 3.5, -0.6))
        f.box("wink%d" % i, (-2.5, -1.5, 0), (5, 3, 0), pixelface([".www.", "wwkww", ".www."], {"w": lit((226, 250, 180)), "k": PIT}))
    f.part("body", None, (0, 13, 0), (0.03, 0, 0))
    f.box("body", (-9, -2, -7), (18, 13, 14), hedge)
    f.box("body", (-6, -10, -5), (12, 8, 10), hedge)
    f.box("body", (-7, -12, -5), (14, 5, 9), hedge)
    f.part("head", "body", (0, -12, 0))
    f.box("head", (-1.5, -4, -1.5), (3, 5, 3), hedge)
    f.box("head", (-4, -12, -4), (8, 9, 8), hedge)
    f.box("head", (-3, -15, -3), (6, 3, 6), hedge)
    f.box("head", (-3.5, -11, -5), (7, 8, 1), over(cloth(MARBLE, 3), (("front",), pixels([".......", ".......", "kkk.kkk", ".......", "...d...", ".......", "..rrr..", "......."], {"k": (120, 120, 116), "d": (190, 190, 182), "r": (150, 84, 80)})), (("front",), lambda x, y, w, h: (150, 150, 144) if (x, y) in ((5, 0), (5, 1), (4, 2), (5, 5), (4, 4)) else None)))
    f.part("beak", "head", (0, -6, -5))                                                                    # behind the mask, when it drops
    f.part("mask", "beak", (0, 0, 0))
    reach(f, 7, -10, (4, 3), hedge, hedge, cloth((104, 84, 56)), True)
    bench(f, GBENCH, GBOX, lambda x, y, w, h: HEDGE if (x + y) % 2 else mul(HEDGE, 1.3))
    f.box("piece", (-2, -4, -2), (4, 4, 4), hedge)
    f.part("tool", "right_fore", (0, 10, 0), (0.2, 0, 0))                                                 # she does her own ends
    for s in (-1, 1):
        f.part("snip%d" % max(s, 0), "tool", (0, 0, 0), (0, 0.2 * s, 0))
        f.box("snip%d" % max(s, 0), (-0.5, -0.5, -9), (1, 1, 10), cloth((176, 180, 188), 4))
    f.box("counter", (8, -4, -20), (6, 4, 6), cloth(CLAY))
    f.box("counter", (9, -7, -19), (4, 3, 4), hedge)
    return f.finish()


def garden_pumper():
    """The well had to go somewhere."""
    f = Figure(4904)
    cloth, over = f.cloth, f.over
    skin, shirt = (150, 182, 190), (206, 200, 180)
    taut = over(cloth(skin, 4), (SIDES, lambda x, y, w, h: (110, 146, 164) if (x * 3 + y * 7) % 31 == 0 else None))
    f.part("legs", None, (0, 13, 0))
    f.box("legs", (-7, 0, -4), (14, 11, 8), cloth((70, 78, 92)))
    f.part("body", None, (0, 13, 0))
    f.part("belly", "body", (0, -5, 0))
    f.box("belly", (-9, -7, -8), (18, 12, 14), taut)
    f.box("belly", (-7, -8, -9), (14, 13, 16), taut)
    f.box("belly", (-0.5, 1, -9.4), (1, 2, 1), cloth(mul(skin, 0.6)))
    f.box("body", (-8, -14, -5), (16, 6, 10), over(cloth(shirt, folds=3), (SIDES, lambda x, y, w, h: "hole" if y == h - 1 and x % 3 else None)))
    f.part("head", "body", (0, -13, -1))
    f.box("head", (-4.5, -9, -4.5), (9, 9, 9), over(taut, (("front",), pixels([".........", ".........", ".kk...kk.", ".kw...wk.", ".........", ".........", "...kkk...", "...kkk...", "........."], {"k": PIT, "w": lit((210, 250, 255))}))))
    for s in (-1, 1):
        f.box("head", (4.2 * s - 1.5, -5, -4.8), (3, 4, 5), taut)
    f.box("head", (-4, -10, -4), (8, 1, 8), cloth((60, 70, 70)))
    f.part("jet", "head", (0, -2.5, -4.6), (-0.9, 0, 0))
    f.box("jet", (-0.5, 0, -0.5), (1, 12, 1), cloth(WATER, 10))
    f.part("pump", None, (12, 8, -3))                                                                      # plumbed in at the back
    f.box("pump", (-2, -14, -2), (4, 20, 4), plate_of(f, (74, 100, 84), 5))
    f.box("pump", (-2.5, -16, -2.5), (5, 2, 5), cloth((74, 100, 84)))
    f.box("pump", (-1, -10, -6), (2, 2, 4), cloth((74, 100, 84)))
    f.box("pump", (-12, -3, 6), (12, 2, 2), cloth((74, 100, 84)))
    f.box("pump", (-1, -3, 2), (2, 2, 5), cloth((74, 100, 84)))
    f.part("lever", "pump", (0, -15, 0))
    f.box("lever", (-14, -1, -0.5), (15, 1, 1), cloth(IRON))
    reach(f, 8, -11, (5, 4), taut, taut, taut)
    bench(f, GBENCH, GBOX, lambda x, y, w, h: WATER)
    f.box("piece", (-3, -4, -3), (6, 4, 6), over(cloth(IRON), (("top",), lambda x, y, w, h: WATER if 0 < x < 5 and 0 < y < 5 else None)))
    f.box("counter", (8, -5, -21), (5, 5, 5), over(cloth(IRON), (("top",), lambda x, y, w, h: WATER if 0 < x < 4 and 0 < y < 4 else None)))
    return f.finish()


def garden_florist():
    """She does a lovely arrangement. She is in it."""
    f = Figure(4905)
    cloth, over = f.cloth, f.over
    frock, paper, skin = (190, 120, 132), (236, 224, 200), (240, 226, 214)
    f.part("body", None, (0, 13, 0), (0.04, 0, 0))
    f.box("body", (-6, -12, -4), (12, 23, 8), over(cloth(frock, folds=4), (("front",), lambda x, y, w, h: (238, 234, 224) if 2 < x < 9 and y > 3 else None)))
    f.box("body", (-7, -13, -4.5), (14, 4, 9), cloth(mul(frock, 1.12)))
    f.part("head", "body", (0, -12, 0))
    f.part("face", "head", (0, -3, 0))                                                                     # down among the stalks until somebody comes to smell them
    f.box("face", (-3.5, -7, -3.5), (7, 8, 7), over(cloth(skin, 3), (("front",), pixels([".......", ".kk.kk.", ".kw.wk.", ".......", "r.....r", "kkkkkkk", "ktktktk", ".kkkkk."], {"k": (52, 26, 34), "w": lit((255, 236, 240)), "r": (220, 130, 130), "t": TOOTH})), (("top", "back"), lambda *a: LEAF)))
    fold = over(cloth(paper, 4, folds=3), (("top",), lambda x, y, w, h: "hole" if 0 < x < w - 1 and 0 < y < h - 1 else None))
    f.box("head", (-3, -4, -3), (6, 5, 6), fold)
    f.box("head", (-3.5, -4, -3.5), (7, 2, 7), cloth((180, 60, 70)))
    f.box("head", (-5, -8, -5), (10, 4, 10), fold)
    f.box("head", (-6.5, -12, -6.5), (13, 4, 13), over(fold, (SIDES, lambda x, y, w, h: "hole" if y == 0 and x % 4 == 0 else None), (("bottom",), lambda x, y, w, h: "hole" if 2 < x < 10 and 2 < y < 10 else None)))
    hues = ((226, 84, 80), (244, 206, 92), (236, 234, 226), (150, 96, 170), (236, 140, 60))
    for i in range(10):
        a = i * math.tau / 8
        x, z, h = (4.3 * math.cos(a), 4.3 * math.sin(a), 6 + i * 3 % 4) if i < 8 else ((-1.5, 0, 9) if i == 8 else (1.8, 1, 8))
        c = hues[i % 5]
        f.part("bloom%d" % i, "head", (x, -8, z))
        f.box("bloom%d" % i, (-0.5, -h, -0.5), (1, h, 1), cloth(LEAF))
        f.box("bloom%d" % i, (-2, -h - 2, -2), (4, 3, 4), over(cloth(c, 6), (("top", "front"), lambda x, y, w, h, c=c: (90, 60, 30) if x in (1, 2) and y in (1, 2) else None), (SIDES, lambda x, y, w, h: "hole" if y == 2 and x % 3 == 0 else None)))
    reach(f, 6, -10, (3, 2), cloth(frock), cloth(skin), cloth(skin), True)
    bench(f, GBENCH, GBOX, lambda x, y, w, h: LEAF if (x + y) % 2 else mul(LEAF, 0.7))
    for i, (x, z) in enumerate(((0, -21), (3.5, -20), (1.5, -17.5))):
        f.box("counter", (x, -9, z), (3, 3, 3), cloth(hues[i + 1]))
    f.box("piece", (-4, -1, -0.5), (6, 1, 1), cloth(LEAF))
    f.box("piece", (2, -2, -1.5), (3, 3, 3), cloth(hues[0]))
    f.box("counter", (9, -6, -19), (4, 6, 4), cloth(MARBLE))
    for i, (x, z, h) in enumerate(((9, -19, 4), (11.5, -18, 6), (10, -16.5, 5))):
        f.box("counter", (x, -6 - h, z), (1, h, 1), cloth(LEAF))
        f.box("counter", (x - 1, -8 - h, z - 1), (3, 2, 3), cloth(hues[i]))
    return f.finish()


def iron_cook():
    """The soup is off. The soup has been off for years."""
    f = Figure(4911)
    cloth, over = f.cloth, f.over
    white, skin = (214, 210, 200), (222, 132, 112)
    f.part("body", None, (0, 13, 0), (0.05, 0, 0))
    f.box("body", (-8, -13, -5), (16, 24, 10), over(cloth(white, folds=5), (("front",), lambda x, y, w, h: (70, 70, 80) if x in (5, 10) and y % 4 == 2 else None)))
    f.box("body", (-6, -4, -6), (12, 15, 1), cloth((120, 110, 100), folds=4))
    f.box("body", (-5, -15, -4), (10, 3, 8), cloth((170, 56, 48)))
    f.part("head", "body", (0, -14, 0))
    broth = (("top",), lambda x, y, w, h: ((220, 130, 50) if (x + y * 2) % 7 else (250, 190, 90)) if 0 < x < w - 1 and 0 < y < h - 1 else None)
    pot = plate_of(f, (132, 134, 142), 22)
    f.box("head", (-6.5, -10, -6.5), (13, 10, 13), over(pot, broth))
    f.box("head", (-7, -10, -7), (14, 1, 14), over(cloth((156, 158, 166)), broth))
    for s in (-1, 1):
        f.box("head", (8 * s - 1.5, -8, -2), (3, 1, 4), cloth(IRON))
    f.part("boiled", "head", (0, -10, 0))                                                                 # comes up to see if it is done
    f.box("boiled", (-4.5, 0, -4.5), (9, 9, 9), over(cloth(skin, 5), (("front",), pixels([".........", ".........", ".kkk.kkk.", ".kwk.kwk.", ".kkk.kkk.", ".........", "..kkkkk..", "..kkkkk..", "........."], {"k": PIT, "w": lit((255, 240, 200))})), (("top",), lambda x, y, w, h: (246, 214, 190) if (x * 3 + y * 5) % 7 == 0 else None)))
    f.box("boiled", (-5.5, 1, -2), (1, 4, 3), cloth(skin))
    f.box("boiled", (4.5, 1, -2), (1, 4, 3), cloth(skin))
    f.part("lidd", "head", (0, -10, 0))
    f.box("lidd", (-6.5, -1, -6.5), (13, 1, 13), cloth((156, 158, 166)))
    f.box("lidd", (-4, -3, -4), (8, 2, 8), cloth(white))
    f.box("lidd", (-5, -7, -5), (10, 4, 10), cloth(white, folds=2))                                       # his hat is on it
    reach(f, 8.5, -11, (5, 4), cloth(white), cloth(skin), cloth(skin))
    f.part("tool", "right_fore", (0, 10, 0), (0.4, 0, 0))
    f.box("tool", (-0.5, -0.5, -9), (1, 1, 11), cloth(STEEL))
    f.box("tool", (-2, -1, -12), (4, 3, 4), over(cloth(STEEL), (("top",), lambda x, y, w, h: (220, 130, 50) if 0 < x < 3 and 0 < y < 3 else None)))
    bench(f, FBENCH, FBOX, lambda x, y, w, h: (188, 124, 60))
    f.box("piece", (-2.5, -3, -2.5), (5, 3, 5), over(cloth((206, 200, 190)), broth))
    for i in range(3):
        f.box("counter", (8, -2 - 2 * i, -20), (6, 1, 6), cloth((206, 200, 190)))
    f.box("counter", (10, -8, -18), (1, 2, 1), cloth(BONE))
    f.box("counter", (12, -9, -17), (1, 3, 1), cloth(BONE))
    return f.finish()


def iron_cribman():
    """Everything in its place. He is very particular about what is his."""
    f = Figure(4912)
    cloth, over = f.cloth, f.over
    skin, paint = (206, 176, 150), (74, 98, 92)
    steel = plate_of(f, paint, 4)
    f.part("body", None, (0, 13, 0))
    f.box("body", (-9, -19, -4), (18, 30, 9), over(steel, (("front",), lambda x, y, w, h: PIT if 1 <= y <= 14 and x not in (0, 8, 9, 17) else None)))
    f.box("body", (-10, -20, -5.5), (20, 1, 11), cloth(mul(paint, 0.7)))
    front = over(cloth(mul(paint, 1.2), 5), (("front",), lambda x, y, w, h: (206, 176, 80) if y == 1 and 2 <= x <= 4 else mul(paint, 0.7) if x in (0, w - 1) or y in (0, h - 1) else None))
    for n in range(6):                                                                                     # what is in them is what is not in his face
        r, c = divmod(n, 2)
        f.part("drawer%d" % n, "body", (-8 if c == 0 else 1, -18 + 5 * r, -4))
        f.box("drawer%d" % n, (0, 0, -1), (7, 4, 1), front)
        f.box("drawer%d" % n, (0, 1, 0), (7, 3, 8), over(cloth(mul(paint, 0.6)), (("top",), lambda *a: (34, 28, 28))))
        f.part("in%d" % n, "drawer%d" % n, (0, 1, 0))
        if n in (0, 1):
            f.box("in%d" % n, (1.5, 0, 0), (4, 4, 4), over(cloth((240, 234, 220), 3), (("front", "top"), lambda x, y, w, h: lit((120, 200, 230)) if x in (1, 2) and y in (1, 2) else None)))
        elif n == 2:
            for i in range(3):
                f.box("in2", (0.5 + 2.2 * i, 0, 0.5), (2, 4, 2), cloth(TOOTH))
        elif n == 3:
            f.box("in3", (1.5, 0, 0), (4, 2, 5), cloth((186, 74, 84), 5))                             # his tongue
            f.box("in3", (2, 0.4, -4), (3, 1, 4), cloth((186, 74, 84), 5))
            f.box("in3", (2, 0.4, -5), (3, 5, 1), cloth((186, 74, 84), 5))
        elif n == 4:
            for i in range(4):
                f.box("in4", (0.8 + 1.5 * i, 0 - (i in (1, 2)), 0.5), (1, 5, 1), cloth(skin))
    f.part("head", "body", (0, -20, 0))
    f.box("head", (-1.5, -2, -1.5), (3, 2, 3), cloth(mul(skin, 0.8)))
    f.box("head", (-4, -10, -4), (8, 8, 8), over(cloth(skin, 4), (("front",), pixels(["........", "........", ".dd..dd.", ".dd..dd.", "...ss...", "........", ".dddddd.", "........"], {"d": mul(skin, 0.82), "s": mul(skin, 0.7)}))))
    f.box("head", (-4.5, -11, -4.5), (9, 2, 9), cloth((60, 58, 66)))
    f.box("head", (-4, -9.6, -7), (8, 1, 3), cloth((60, 58, 66)))
    reach(f, 11, -15, (4, 3), cloth((92, 96, 112)), cloth((92, 96, 112)), cloth(skin), True)
    bench(f, FBENCH, FBOX, lambda x, y, w, h: (60, 54, 54))
    f.box("counter", (1, -11, -20), (1, 5, 1), cloth(STEEL))
    f.box("counter", (4, -10, -19), (1, 4, 1), cloth(RUST))
    f.box("piece", (-4, -1, -0.5), (7, 1, 1), cloth(STEEL))
    f.box("piece", (3, -1, -1.5), (2, 1, 3), cloth(STEEL))
    f.box("counter", (8, -4, -20), (7, 4, 5), plate_of(f, (170, 60, 46), 3))
    f.box("counter", (10, -6, -18), (3, 1, 1), cloth(IRON))
    return f.finish()


def iron_foreman():
    """The six-fifteen did not stop. Neither did he."""
    f = Figure(4913)
    cloth, over = f.cloth, f.over
    coat, skin = (62, 70, 92), (206, 168, 142)
    def cut(x, y, w, h):                                                                                  # a clean one
        return (232, 224, 204) if abs(x - (w - 1) / 2) < 1.6 and abs(y - (h - 1) / 2) < 1.6 else (170, 44, 48) if 0 < x < w - 1 and 0 < y < h - 1 else None
    raw = (("top", "bottom"), cut)
    button = (("front",), lambda x, y, w, h: GOLD if x in (w // 2 - 2, w // 2 + 1) and y % 3 == 1 else None)
    f.part("hips", None, (0, 13, 0))
    f.box("hips", (-7, -4, -4.5), (14, 15, 9), over(cloth(coat, folds=4), raw))
    f.part("waist", None, (0, 9, 0))
    f.box("waist", (-7, -5, -4.5), (14, 5, 9), over(cloth(coat, folds=4), raw, button))
    f.part("body", None, (0, 4, 0))
    f.box("body", (-8, -7, -5), (16, 7, 10), over(cloth(coat, folds=4), raw, button))
    f.box("body", (-8.5, -7.5, -5.5), (17, 2, 11), over(cloth(mul(coat, 1.2)), raw))
    f.part("head", "body", (0, -7, 0))
    f.box("head", (-2, -2, -2), (4, 2, 4), cloth(skin))
    f.box("head", (-4.5, -6, -4.5), (9, 4, 9), over(cloth(skin, 5), raw, (("front",), pixels([".........", ".kkkkkkk.", ".ktktktk.", "........."], {"k": PIT, "t": TOOTH}))))
    f.part("crown", "head", (0, -6, 0))
    f.box("crown", (-4.5, -6, -4.5), (9, 6, 9), over(cloth(skin, 5), raw, (("front",), pixels([".........", ".........", ".hhh.hhh.", ".kwk.kwk.", "....d....", ".hhhhhhh."], {"k": PIT, "w": lit((255, 214, 150)), "h": (92, 74, 60), "d": mul(skin, 0.8)}))))
    f.box("crown", (-5, -9, -5), (10, 3, 10), over(cloth(coat), (SIDES, lambda x, y, w, h: GOLD if y == 2 else None)))
    f.box("crown", (-4.5, -6.5, -8), (9, 1, 4), cloth((26, 26, 32)))
    reach(f, 8.5, -5, (4, 3), cloth(coat), cloth(coat), cloth(skin), True)
    f.part("tool", "left_fore", (0, 10, 0), (1.4, 0, 0))                                                 # his lamp
    f.box("tool", (-2, 0, -2), (4, 5, 4), over(cloth(IRON), (SIDES, lambda x, y, w, h: lit((255, 70, 50)) if 0 < x < 3 and 0 < y < 4 else None)))
    bench(f, FBENCH, FBOX, lambda x, y, w, h: (222, 212, 186) if y % 2 else (180, 170, 150))
    f.box("piece", (-3, -1, -2.5), (6, 1, 5), over(cloth((222, 212, 186)), (("top",), lambda x, y, w, h: (70, 60, 70) if y in (1, 3) and 0 < x < 5 else None)))
    f.box("counter", (8, -2, -20), (8, 2, 2), cloth(STEEL))                                               # a yard of rail, for the desk
    f.box("counter", (8, -2, -16), (8, 2, 2), cloth(STEEL))
    f.box("counter", (9, -3, -21), (2, 1, 8), cloth(WOOD))
    f.box("counter", (13, -3, -21), (2, 1, 8), cloth(WOOD))
    return f.finish()


def iron_tapper():
    """Somebody has to taste it."""
    f = Figure(4914)
    cloth, over = f.cloth, f.over
    char = (34, 30, 32)
    seam = lambda x, y, w, h: lit(HOT if (x + y) % 3 else (255, 206, 100)) if w > 4 and h > 4 and x == (w // 3 + (0, 1, 2, 1)[y // 2 % 4]) and y % 9 < 7 else None
    crust = over(cloth(char, 6), (SIDES, seam))
    plain = cloth(char, 6)
    f.part("body", None, (-4, 13, 0), (0.08, 0, 0))
    f.box("body", (-5, -4, -3), (10, 15, 6), crust)
    f.box("body", (-7, -14, -4), (14, 10, 8), over(crust, (("front",), lambda x, y, w, h: lit((255, 226, 130) if 3 < y < 7 else HOT) if 2 <= x <= 11 and 1 <= y <= 8 and y % 2 == 1 and x not in (6, 7) else char)))
    f.box("body", (-2, -17, -2), (4, 4, 4), over(plain, (SIDES, lambda x, y, w, h: lit(HOT) if y == 1 else None)))
    f.part("head", "body", (0, -16, 0))
    f.box("head", (-4.5, -8, -4.5), (9, 8, 9), over(crust, (("front",), lambda x, y, w, h: char), (("front",), pixels([".........", ".........", ".eee.eee.", ".ewe.ewe.", ".eee.eee.", "....e....", ".........", ".t.t.t.t."], {"e": lit((240, 110, 30)), "w": lit((255, 240, 180)), "t": TOOTH})), (("bottom",), lambda *a: lit(HOT))))
    f.box("head", (-3, -10, -2), (2, 2, 3), plain)
    f.box("head", (1, -9, 0), (3, 1, 3), plain)
    f.part("jaw", "head", (0, 0, 2))
    f.box("jaw", (-4, 0, -6.5), (8, 2, 7), over(plain, (("top",), lambda x, y, w, h: lit((255, 206, 100)) if 0 < x < 7 else None), (("front",), lambda x, y, w, h: TOOTH if y == 0 and x % 2 else None)))
    f.part("pour", "head", (0, 1, -7.5))                                                                  # a bucket, sir?
    f.box("pour", (-1.5, 0, -1), (3, 10, 2), lambda face, x, y, w, h: lit((255, 226, 130) if x == 1 else HOT if (y + x) % 4 else (240, 110, 30)))
    reach(f, 7.5, -12, (3, 2), crust, plain, plain, True)
    bench(f, FBENCH, FBOX, lambda x, y, w, h: SOOT)
    f.part("bucket", None, (-4.5, 8, -11))
    f.box("bucket", (-3.5, -4, -3), (7, 4, 6), over(cloth((150, 152, 160)), (("top",), lambda x, y, w, h: lit(HOT if (x + y) % 3 else (255, 206, 100)) if 0 < x < 6 and 0 < y < 5 else None)))
    f.box("counter", (8, -5, -21), (5, 5, 5), over(cloth((150, 152, 160)), (("top",), lambda x, y, w, h: lit(HOT) if 0 < x < 4 and 0 < y < 4 else None)))
    f.box("counter", (12, -5, -16), (4, 5, 4), over(cloth((150, 152, 160)), (("top",), lambda x, y, w, h: PIT if 0 < x < 3 and 0 < y < 3 else None)))
    return f.finish()


def iron_tinker():
    """Go on. Turn the handle."""
    f = Figure(4915)
    cloth, over = f.cloth, f.over
    coat, red, cream = (84, 74, 62), (164, 56, 48), (226, 206, 160)
    f.part("body", None, (0, 13, 0), (0.04, 0, 0))
    f.box("body", (-7, -13, -5), (14, 24, 10), over(cloth(coat, folds=4), (("front",), lambda x, y, w, h: STEEL if (x, y) in ((3, 4), (4, 4), (3, 5), (10, 6), (10, 7)) else None)))
    f.box("body", (-8, -14, -5.5), (16, 4, 11), cloth(mul(coat, 0.8)))
    f.part("head", "body", (0, -14, 0))
    side_ = over(cloth(red, 5), (SIDES, lambda x, y, w, h: GOLD if x in (0, w - 1) or y in (0, h - 1) else cream if abs(x - 5.5) + abs(y - 4.5) < 3.6 else None), (("top",), lambda x, y, w, h: PIT if 0 < x < w - 1 and 0 < y < h - 1 else GOLD))
    f.box("head", (-6, -10, -6), (12, 10, 12), side_)
    f.box("head", (-6, -4.5, -6.3), (12, 4, 0), pixelface(["............", ".kkkkkkkkkk.", ".tktktktktk.", "............"], {"k": PIT, "t": TOOTH}))
    f.part("crank", "head", (-6, -5, 0))
    f.box("crank", (-2, -0.5, -0.5), (2, 1, 1), cloth(STEEL))
    f.box("crank", (-2.5, -0.5, -0.5), (1, 5, 1), cloth(STEEL))
    f.box("crank", (-4.5, 3.5, -0.5), (2, 1, 1), cloth(WOOD))
    f.part("lidd", "head", (0, -10, 6))
    f.box("lidd", (-6, -1, -12), (12, 1, 12), over(cloth(red, 5), (("top", "bottom"), lambda x, y, w, h: GOLD if x in (0, 11) or y in (0, 11) else None)))
    f.part("spring", "head", (0, -9, 0))
    for i in range(5):
        f.box("spring", (-2.5 + (i % 2) * 0.6, -1.6 * i - 1, -2.5 + (i % 2) * 0.6), (5, 1, 5), over(cloth((176, 180, 188)), (("top", "bottom"), lambda x, y, w, h: "hole" if 0 < x < 4 and 0 < y < 4 else None)))
    f.part("jack", "head", (0, -9, 0))
    f.box("jack", (-3.5, -7, -3.5), (7, 7, 7), over(cloth((232, 214, 190), 3), (("front",), pixels([".......", "kk...kk", "kw...wk", "..rrr..", "kkkkkkk", "tktktkt", "kkkkkkk"], {"k": PIT, "w": lit((255, 240, 190)), "r": red, "t": TOOTH})), (("top", "back"), lambda *a: (150, 70, 40))))
    f.box("jack", (-5, -1, -4), (10, 1, 8), cloth(cream, 5, 0.7, 2))
    for s in (-1, 1):
        f.box("jack", (4 * s - 1, -8, -1), (2, 4, 3), cloth((190, 90, 44), 12))
    reach(f, 7.5, -11, (4, 3), cloth(coat), cloth(mul(coat, 1.2)), cloth((186, 150, 120)), True)
    bench(f, FBENCH, FBOX, lambda x, y, w, h: ((190, 194, 200), RUST, GOLD)[(x + y * 2) % 3])
    f.box("piece", (-2.5, -3, -2), (5, 3, 4), over(cloth(red), (SIDES, lambda x, y, w, h: GOLD if x in (0, w - 1) else None)))
    f.box("counter", (9, -6, -19), (4, 5, 3), cloth((150, 130, 90)))                                      # a tin somebody, wound up
    f.box("counter", (9.5, -9, -19), (3, 3, 3), over(cloth(STEEL), (("front",), pixels(["k.k", "...", "kkk"], {"k": PIT}))))
    f.box("counter", (9, -1, -19), (1, 1, 3), cloth(IRON))
    f.box("counter", (12, -1, -19), (1, 1, 3), cloth(IRON))
    f.box("counter", (10.5, -5, -16), (1, 1, 2), cloth(GOLD))
    return f.finish()


# ---------------------------------------------------------------------------------- the Old Road's own shops (0.151.0)

def road_baker():
    """Four and twenty of them, and nobody asked what else was in it."""
    f = Figure(4901)
    cloth, over = f.cloth, f.over
    shirt, apron, crust = (150, 128, 104), (226, 216, 196), (206, 148, 74)
    f.part("body", None, (0, 13, 0), (0.05, 0, 0))
    f.box("body", (-8, -12, -5), (16, 23, 11), over(cloth(shirt, folds=5), (("front",), lambda x, y, w, h: apron if 2 < x < 13 and y > 3 else None)))
    f.box("body", (-3, -14, -3), (6, 3, 6), cloth((176, 130, 108), 5))
    f.part("head", "body", (0, -13, 0))
    tin = over(cloth((126, 128, 140), 5), (SIDES, lambda x, y, w, h: (170, 172, 184) if y == 0 else (92, 94, 106) if x % 4 == 0 else None))
    f.box("head", (-7, -4, -7), (14, 4, 14), tin)
    f.box("head", (-8, -8, -8), (16, 4, 16), over(tin, (("top",), lambda *a: (52, 20, 26)), (("front",), pixels(
        ["................", "...kkk....kkk...", "...kkk....kkk...", "................"], {"k": PIT}))))
    for i, (x, z) in enumerate(((-5, -4), (0, -5), (5, -4), (-3, 1), (3, 1))):                              # what was in it
        f.part("bird%d" % i, "head", (x, -5, z))
        black = cloth((34, 32, 44), 5)
        f.box("bird%d" % i, (-1.5, -2, -1.5), (3, 6, 3), black)
        f.box("bird%d" % i, (-2, -6, -2.5), (4, 4, 5), over(black, (("left", "right"), lambda x, y, w, h: lit((255, 214, 90)) if x in (1, 2) and y in (1, 2) else None),
              (("front",), lambda x, y, w, h: lit((255, 214, 90)) if x in (0, 3) and y == 1 else None)))
        f.box("bird%d" % i, (-0.5, -4.5, -5.5), (1, 1, 3), cloth((232, 172, 52)))
        if i == 1:                                                                                         # and one of them has found an eye
            f.box("bird1", (-1.5, -5.5, -8), (3, 3, 3), over(cloth((240, 236, 226), 3), (("front",), lambda x, y, w, h: PIT if x == 1 and y == 1 else lit((96, 170, 210)))))
    f.part("crust", "head", (0, -8, 8))
    bake = over(cloth(crust, 9), (SIDES, lambda x, y, w, h: mul(crust, 0.72) if x % 3 == 0 else None))
    f.box("crust", (-9, -2, -17), (18, 2, 18), over(bake, (("bottom",), lambda *a: (120, 40, 40))))
    f.box("crust", (-6, -4, -14), (12, 2, 12), over(bake, (("top",), lambda x, y, w, h: PIT if (x in (5, 6) and 2 < y < 9) or (y in (5, 6) and 2 < x < 9) else None)))
    reach(f, 8, -10, (5, 4), cloth(shirt), cloth((186, 140, 116)), cloth((196, 150, 126)))
    bench(f, WOOD, (150, 104, 62), lambda x, y, w, h: (206, 160, 92))
    f.box("piece", (-3, -2, -2.5), (6, 2, 5), cloth((232, 210, 164), 6))
    f.box("counter", (0, -8, -21), (6, 2, 6), bake)
    f.box("counter", (9, -3, -20), (6, 3, 6), over(cloth((126, 128, 140)), (("top",), lambda *a: (190, 120, 60))))
    f.box("counter", (11, -7, -17.5), (2, 4, 1), cloth((34, 32, 44)))                                       # one that got out, feet up
    return f.finish()


def road_gardener():
    """They wove it in a day, for the harvest. It is nearly always full."""
    f = Figure(4902)
    cloth, over = f.cloth, f.over
    cane, dark = (176, 132, 74), (112, 78, 42)
    weave = lambda face, x, y, w, h: mul(cane, (1.08 if (x // 3 + y // 2) % 2 else 0.80) * f.rng.uniform(0.97, 1.03))
    rope = lambda x, y, w, h: dark if y in (0, h - 1) else None
    f.part("body", None, (0, 13, 0), (0.04, 0, 0))
    f.box("body", (-8, -12, -5), (16, 23, 11), over(weave, (SIDES, lambda x, y, w, h: dark if y in (0, 8, 9, 22) else None)))
    f.part("head", "body", (0, -12, 0))
    f.box("head", (-8, -17, -5), (1, 17, 11), over(weave, (ALL, rope)))
    f.box("head", (7, -17, -5), (1, 17, 11), over(weave, (ALL, rope)))
    f.box("head", (-7, -17, 5), (14, 17, 1), over(weave, (("front",), lambda *a: (44, 28, 18))))
    f.box("head", (-8, -18, -6), (16, 2, 12), over(weave, (("bottom",), lambda *a: (44, 28, 18))))
    f.box("head", (-8, -1, -6), (16, 1, 12), cloth(dark))
    for s in (-1, 1):                                                                                      # a crown of twigs
        f.part("twig%d" % (s > 0), "head", (6 * s, -18, 0), (0, 0, 0.45 * s))
        f.box("twig%d" % (s > 0), (-0.5, -9, -0.5), (1, 9, 1), cloth(dark))
        f.box("twig%d" % (s > 0), (0.5 if s > 0 else -4.5, -5, -0.5), (4, 1, 1), cloth(dark))
        f.box("twig%d" % (s > 0), (3.5 if s > 0 else -4.5, -8, -0.5), (1, 3, 1), cloth(dark))
    for x, h in ((-3, 5), (-1, 7), (1, 6), (3, 5)):
        f.box("head", (x - 0.5, -18 - h, -1), (1, h, 1), cloth(STRAW))
        f.box("head", (x - 1, -20 - h, -1.5), (2, 3, 2), cloth((226, 188, 92)))
    f.part("captive", "head", (0, -8, 0))                                                                  # this year's
    f.box("captive", (-4.5, -5, -4), (9, 10, 8), over(cloth((214, 178, 156), 5), (("front",), pixels(
        [".........", ".kkk.kkk.", ".kwk.kwk.", ".kkk.kkk.", ".........", "..kkkkk..", "..kkkkk..", "..kkkkk..", "..kkkkk..", "........."], {"k": PIT, "w": lit((255, 246, 220))})),
        (("top", "back"), lambda *a: HAIR), (("left", "right"), lambda x, y, w, h: HAIR if y < 3 else None)))
    for s in (-1, 1):
        f.part("grip%d" % (s > 0), "captive", (6 * s, 4, -5))
        for i in range(4):
            f.box("grip%d" % (s > 0), (-1.5, -3 + 1.5 * i, -1), (3, 1, 2), cloth((214, 178, 156), 5))
    f.part("door", "head", (-8, -1, -5.5))                                                                 # its face is a door
    f.box("door", (0, -15, -0.5), (16, 15, 1), over(weave, (("front", "back"), lambda x, y, w, h: dark if x in (0, w - 1) or y in (0, h - 1) else None), (("front", "back"), lambda x, y, w, h:
          "hole" if 3 <= y <= 5 and (3 <= x <= 5 or 10 <= x <= 12) or 9 <= y <= 11 and 3 <= x <= 12 and x % 2 else None)))
    reach(f, 8.5, -10, (5, 4), weave, over(weave, (SIDES, lambda x, y, w, h: dark if y == h - 1 else None)), cloth(dark), True)
    bench(f, WOOD, (118, 84, 50), lambda x, y, w, h: (92, 62, 40))
    for i, (x, z, c) in enumerate(((0, -21, (214, 122, 40)), (3.5, -21, (196, 60, 44)), (0, -17.5, (222, 172, 62)), (3.5, -17.5, (120, 156, 52)))):
        f.box("counter", (x, -8.3, z), (3, 3, 3), cloth(c))
    f.box("piece", (-3.5, -1, -1), (7, 1, 1), cloth(cane))
    f.box("piece", (-1, -1.3, -3), (1, 1, 6), cloth(cane))
    f.box("counter", (9, -9, -19), (4, 9, 4), over(cloth(STRAW, 9), (SIDES, lambda x, y, w, h: (150, 50, 40) if y == 5 else None)))
    return f.finish()


def road_mason():
    """He was mending the road when the roller came. It is a very good road."""
    f = Figure(4903)
    cloth, over = f.cloth, f.over
    skin, shirt, vest = (204, 160, 132), (92, 96, 112), (204, 116, 44)
    press = lambda c: (ALL, lambda x, y, w, h: mul(c, 0.74) if h > 2 and (y % 5 == 0 or (x + (y // 5) * 4) % 8 == 0) else None)   # the stones, printed through
    f.part("body", None, (0, 24, 1))
    f.box("body", (-13, -14, 0), (26, 14, 1), over(cloth(shirt), press(shirt)))
    f.part("chest", "body", (0, -14, 0))
    f.box("chest", (-14, -13, 0), (28, 13, 1), over(cloth(vest), press(vest), (("front",), lambda x, y, w, h: (238, 224, 150) if x in (6, 7, 20, 21) else None)))
    f.part("head", "chest", (0, -13, 0))
    f.box("head", (-4, -3, 0), (8, 4, 1), cloth(skin, 5))
    f.box("head", (-11, -15, 0), (22, 13, 1), over(cloth(skin, 5), press(skin), (("front",), pixels(
        ["hhhhhhhhhhhhhhhhhhhhhh", "hhhhhhhhhhhhhhhhhhhhhh", "hh..................hh", "......................", "......................", "......................", "..........nn..........", "........nnnnnn........",
         "......................", "..kkkkkkkkkkkkkkkkkk..", "..ktktktktktktktktkk..", "..kkkkkkkkkkkkkkkkkk..", "......................"], {"h": HAIR, "n": (160, 112, 90), "k": PIT, "t": TOOTH}))))
    for s in (-1, 1):                                                                                      # those did not go flat
        f.part("eye%d" % (s > 0), "head", (6 * s, -10, 0))
        f.box("eye%d" % (s > 0), (-2, -2, -2), (4, 4, 3), over(cloth((242, 238, 228), 3), (("front",), lambda x, y, w, h: PIT if x in (1, 2) and y in (1, 2) else lit((255, 250, 236)))))
    for s, side in ((-1, "right"), (1, "left")):
        f.part(side + "_arm", "chest", (12 * s, -11, -0.5), (-1.15, 0, 0.10 * s))
        f.part(side + "_fore", side + "_arm", (0, 11, 0), (-0.60, 0, 0.25 * s))
        f.box(side + "_arm", (-4, -1, 0), (8, 13, 1), over(cloth(shirt), press(shirt)))
        f.box(side + "_fore", (-3.5, 0, 0), (7, 8, 1), over(cloth(skin, 5), press(skin)))
        f.box(side + "_fore", (-5, 8, 0), (10, 4, 1), cloth(skin, 5))
        for i in range(5):
            f.box(side + "_fore", (-5.5 + 2.4 * i, 12 - (i in (0, 4)) * 2, 0), (2, 4, 1), cloth(skin, 5))
    bench(f, (116, 116, 122), (112, 88, 62), lambda x, y, w, h: (130, 128, 132) if (x // 2 + y // 2) % 2 else (96, 94, 100))
    f.box("piece", (-3, -2, -2.5), (6, 2, 5), cloth((134, 132, 138), 8))
    f.box("counter", (0, -8, -21), (3, 3, 3), cloth((134, 132, 138), 8))
    f.box("counter", (3, -8, -18), (3, 3, 3), cloth((116, 114, 122), 8))
    f.part("roller", "counter", (12, -4, -17))                                                               # a small one, for the edges
    f.box("roller", (-4, -4, -4), (8, 8, 8), over(cloth((96, 98, 108), 6), (("front", "top"), lambda x, y, w, h: (120, 40, 34) if y in (5, 6) and x > 2 else None)))
    return f.finish()


def road_fletcher():
    """They always practised here. It got so that it could see them coming."""
    f = Figure(4904)
    cloth, over = f.cloth, f.over
    coat, straw = (74, 86, 58), (206, 170, 92)
    f.part("body", None, (0, 13, 0), (0.05, 0, 0))
    f.box("body", (-7, -9, -4), (14, 20, 8), over(cloth(coat, folds=4), (("front",), lambda x, y, w, h: (104, 72, 44) if abs(x - y) < 2 else None)))
    f.part("head", "body", (0, -21, 0))
    f.box("head", (-2, 9, -1), (4, 5, 3), cloth(WOOD))
    def ring(face, x, y, w, h):
        d = math.hypot(x - 9.5, y - 9.5)
        if d > 10:
            return None
        if face != "front":
            return mul(straw, 0.75 if int(d) % 3 == 0 else 0.95)
        return (straw if d > 9 else (232, 228, 214) if d > 7.6 else (40, 40, 48) if d > 6.2 else (62, 116, 176) if d > 4.9 else (180, 44, 40))
    f.box("head", (-10, -10, -2), (20, 20, 0), lambda face, *a: ring(face, *a) if face == "front" else None)
    f.box("head", (-10, -10, 2.1), (20, 20, 0), lambda face, *a: ring(face, *a) if face == "back" else None)
    side = lambda face, x, y, w, h: mul(straw, 0.8 if (x + y) % 3 == 0 else 1.0)
    for x, y, w, h in ((-7, -9, 14, 18), (-9, -7, 18, 14), (-8, -8, 16, 16)):
        f.box("head", (x, y, -1.9), (w, h, 4), lambda face, a, b, c, d: None if face in ("front", "back") else side(face, a, b, c, d))
    f.part("ball", "head", (0, 0, -2.2))
    f.box("ball", (-7, -7, 0), (14, 14, 0), lambda face, x, y, w, h: None if face != "front" or math.hypot(x - 6.5, y - 6.5) > 7.2 else (110, 24, 26) if math.hypot(x - 6.5, y - 6.5) > 6.3 else lit((250, 242, 224)))
    f.part("pupil", "ball", (0, 0, -0.3))
    f.box("pupil", (-4, -4, 0), (8, 8, 0), lambda face, x, y, w, h: None if face != "front" or math.hypot(x - 3.5, y - 3.5) > 4.1 else PIT if math.hypot(x - 3.5, y - 3.5) < 2 else lit((226, 164, 40)))
    gold = lambda half: lambda face, x, y, w, h: None if face != "front" or math.hypot(x - 6.5, (y - 6.5) if half == 0 else y + 0.5) > 7.2 else mul((228, 178, 52), 0.62 if y == (h - 1 if half == 0 else 0) else 1.0) if math.hypot(x - 6.5, (y - 6.5) if half == 0 else y + 0.5) < 4.4 else (180, 44, 40)
    f.part("lid_up", "head", (0, -7, -2.8))
    f.box("lid_up", (-7, 0, 0), (14, 7, 0), gold(0))
    f.part("lid_down", "head", (0, 7, -2.8))
    f.box("lid_down", (-7, -7, 0), (14, 7, 0), gold(1))
    for i, (x, y, a, b) in enumerate(((-8, -4, 0.25, 0.5), (7, -7, 0.35, -0.4), (8, 4, -0.2, -0.5), (-6, 7, -0.3, 0.35))):         # near misses, all of them
        f.part("shaft%d" % i, "head", (x, y, -2), (a, b, 0))
        f.box("shaft%d" % i, (-0.5, -0.5, -9), (1, 1, 9), cloth(WOOD))
        f.box("shaft%d" % i, (-0.5, -1.5, -10), (1, 3, 4), cloth((222, 216, 200) if i % 2 else (170, 48, 42)))
    reach(f, 7.5, -7, (4, 3), cloth(coat), cloth(mul(coat, 1.2)), cloth((104, 72, 44)), True)
    bench(f, WOOD, (104, 76, 48), lambda x, y, w, h: (60, 42, 30))
    for i, (x, z) in enumerate(((0, -21), (2, -19), (4, -21), (5, -18), (1, -17))):
        f.box("counter", (x, -8, z), (1, 2, 1), cloth(WOOD))
        f.box("counter", (x - 1, -10, z), (3, 3, 1), cloth((222, 216, 200) if i % 2 else (170, 48, 42)))
    f.box("piece", (-4, -1, 0), (9, 1, 1), cloth(WOOD))
    f.box("piece", (4, -1, -1), (2, 1, 3), cloth((222, 216, 200)))
    f.box("counter", (9, -2, -20), (6, 2, 6), cloth((222, 216, 200), 8))
    return f.finish()


def road_painter():
    """Have you seen this man? Have you seen this one?"""
    f = Figure(4905)
    cloth, over = f.cloth, f.over
    coat, paper, raw = (62, 56, 66), (232, 218, 182), (142, 48, 46)
    f.part("body", None, (0, 13, 0), (0.04, 0, 0))
    f.box("body", (-7, -12, -4), (14, 23, 9), over(cloth(coat, folds=5), (("front",), lambda x, y, w, h: paper if (2 <= x <= 5 and 6 <= y <= 11 or 8 <= x <= 12 and 9 <= y <= 15) else None),
          (("front",), lambda x, y, w, h: PIT if (x, y) in ((3, 8), (4, 8), (9, 11), (11, 11), (10, 13)) else None)))
    f.part("head", "body", (0, -12, 0))
    f.box("head", (-3, -2, -3), (6, 3, 6), cloth(raw, 6))
    f.box("head", (-7, -18, -5), (14, 16, 10), over(cloth(raw, 7), (("front",), pixels(                      # what they are pasted on
        ["..............", "..............", "..............", ".kkkkk..kkkkk.", ".kwwwk..kwwwk.", ".kwpwk..kwpwk.", ".kwwwk..kwwwk.", ".kkkkk..kkkkk.", "..............", ".kkkkkkkkkkkk.",
         ".ktktktktktkk.", ".kkkkkkkkkkkk.", ".kkkkkkkkkkkk.", ".kktktktktktk.", ".kkkkkkkkkkkk.", ".............."], {"k": PIT, "w": lit((255, 244, 226)), "p": PIT, "t": lit(TOOTH)}))))
    letters = {"L": ["k..", "k..", "k..", "kkk"], "O": ["kkk", "k.k", "k.k", "kkk"], "S": ["kkk", "kk.", ".kk", "kkk"], "T": ["kkk", ".k.", ".k.", ".k."]}
    top = ["." * 17] + ["." + ".".join(letters[c][y] for c in "LOST") + "." for y in range(4)] + ["." * 17]
    faces = [
        ["....hhhhhhhhh....", "...hhhhhhhhhhh...", "...hsssssssssh...", "...sssssssssss...", "...sskksssksss...", "...sskksssksss...", "...sssssnsssss...", "...sssssnsssss...", "...sskssssskss...", "...ssskkkkksss...", "....sssssssss....", ".....sssssss....."],
        ["....yyyyyyyyy....", "...yyyyyyyyyyy...", "..yysssssssssyy..", "..yysssssssssyy..", "..yyskkssskksyy..", "..yysskssskssyy..", "..yysssssssssyy..", "..yyssssnssssyy..", "..yysssssssssyy..", "..yysskkkkkssyy..", "..yysssssssssyy..", "..yy.sssssss.yy.."],
        ["....rrrrrrrrr....", "...rrssssssrrr...", "...rsssssssssr...", "...skkssssskks...", "...sskksssskkss..", "...sskkssskkss...", "...sssssnsssss...", "...ssssnnnssss...", "...rrrkkkkkrrr...", "...rrrrrrrrrrr...", "....rrrrrrrrr....", ".....rrrrrrr....."],
        ["....hhhhhhhhh....", "...hhhhhhhhhhh...", "...hsssssssssh...", "...skkkssskkks...", "...skwkssskwks...", "...skkkssskkks...", "...sssssssssss...", "...sssskkkssss...", "...ssskkkkksss...", "...ssskkkkksss...", "....sskkkkkss....", ".....sskkkss....."]]
    for n, face in enumerate(faces):
        rows = top + face
        assert all(len(r) == 17 for r in rows), (n, [len(r) for r in rows])
        ink = {"k": (40, 30, 34), "h": (74, 52, 40), "y": (190, 142, 60), "r": (150, 72, 40), "s": mul((224, 184, 150), 1 - 0.05 * n), "n": (170, 124, 98), "w": (250, 246, 236)}
        f.part("sheet%d" % n, "head", (0, -19, -5.3 - 0.35 * (3 - n)))
        f.box("sheet%d" % n, (-8.5, 0, 0), (17, 18, 0), (lambda rows, ink, n: lambda side, x, y, w, h: (ink.get(rows[y][x]) or mul(paper, 1 - 0.05 * n)) if side == "front" else None)(rows, ink, n))
        f.box("sheet%d" % n, (-8.5, 0, 0.15), (17, 18, 0), lambda side, x, y, w, h: mul(paper, 0.8) if side == "back" else None)
    reach(f, 7.5, -10, (4, 3), cloth(coat), cloth(mul(coat, 1.25)), cloth(raw, 6), True)
    f.part("tool", "right_fore", (0, 9.5, 0), (0.6, 0, 0))                                                 # the paste brush
    f.box("tool", (-0.5, -0.5, -8), (1, 1, 10), cloth(WOOD))
    f.box("tool", (-2.5, -1, -11), (5, 2, 4), cloth((226, 216, 190)))
    bench(f, WOOD, (110, 104, 116), lambda x, y, w, h: (236, 230, 210))
    f.box("piece", (-3.5, -1, -2.5), (7, 1, 5), over(cloth(paper), (("top",), lambda x, y, w, h: PIT if (x, y) in ((2, 1), (4, 1), (2, 3), (3, 3), (4, 3)) else None)))
    for i in range(4):
        f.box("counter", (9 + (i % 2) * 3, -3 - 3 * (i // 2), -21), (3, 3, 9), over(cloth(paper), (("front",), lambda x, y, w, h: (120, 104, 80) if x == 1 and y == 1 else None)))
    return f.finish()


def road_smith():
    """It was set for something else. It works just as well on him."""
    f = Figure(4906)
    cloth, over = f.cloth, f.over
    skin, hide, rust = (178, 128, 102), (82, 58, 42), (116, 82, 66)
    f.part("body", None, (0, 13, 0), (0.05, 0, 0))
    f.box("body", (-9, -12, -5), (18, 23, 11), over(cloth(skin, 6), (("front", "left", "right"), lambda x, y, w, h: hide if y > 5 or w > 12 and 4 < x < 13 else None)))
    f.part("head", "body", (0, -12, 0))
    f.box("head", (-4.5, -11, -4), (9, 11, 9), over(cloth(skin, 5), (("front",), pixels(
        ["hhhhhhhhh", "hhhhhhhhh", ".........", ".kkk.kkk.", ".kwk.kwk.", ".kkk.kkk.", "....n....", "bbbbbbbbb", "bbkkkkkbb", "bbbbbbbbb", ".bbbbbbb."], {"h": HAIR, "b": (70, 48, 38), "k": PIT, "n": (140, 92, 74), "w": lit((255, 226, 150))})),
        (("top", "back"), lambda *a: HAIR), (("left", "right"), lambda x, y, w, h: HAIR if y < 5 else None)))
    iron = over(cloth(rust, 8), (ALL, lambda x, y, w, h: (150, 146, 148) if (x * 5 + y * 3) % 17 == 0 else None))
    f.box("head", (-13, -2, -6), (26, 3, 12), iron)                                                       # the spring, round his neck
    f.box("head", (-15, -3, -2), (3, 5, 4), iron)
    f.box("head", (12, -3, -2), (3, 5, 4), iron)
    tooth = cloth((206, 204, 200), 6)
    for name, z in (("jaw_front", -1), ("jaw_back", 1)):
        f.part(name, "head", (0, -1, z))
        for s in (-1, 1):
            f.box(name, (12 * s - 1, -13, -1), (2, 13, 2), iron)
            f.box(name, (10 * s - 1, -16, -1), (2, 4, 2), iron)
            for i in range(3):                                                                               # teeth from the sides
                x = 11 * s - (3 if s > 0 else 0)
                f.box(name, (x, -12 + 4 * i, -0.5), (3, 2, 1), tooth)
                f.box(name, (x - (2 if s > 0 else -3), -11.5 + 4 * i, -0.5), (2, 1, 1), tooth)
        f.box(name, (-9, -18, -1), (18, 2, 2), iron)
        for i in range(5):                                                                                   # and from above
            f.box(name, (-8 + 3.6 * i, -16, -0.5), (2, 3, 1), tooth)
            f.box(name, (-7.5 + 3.6 * i, -13, -0.5), (1, 2, 1), tooth)
    for s, side in ((-1, "right"), (1, "left")):
        f.part(side + "_arm", "body", (10 * s, -9, 0), (-0.62, 0, -0.10 * s))
        f.part(side + "_fore", side + "_arm", (0, 8, 0), (-0.95, 0, 0.24 * s))
        f.box(side + "_arm", (-2.5, -2, -2.5), (5, 11, 5), cloth(skin, 6))
        f.box(side + "_fore", (-2, 0, -2), (4, 9, 4), cloth(skin, 6))
        f.box(side + "_fore", (-2.5, 7, -2.5), (5, 4, 5), cloth(hide))
    f.part("tool", "right_fore", (0, 10, 0))
    f.box("tool", (-0.5, -0.5, -8), (1, 1, 10), cloth(WOOD))
    f.box("tool", (-2.5, -1.5, -10), (5, 3, 3), cloth(IRON))
    bench(f, IRON, (92, 84, 80), lambda x, y, w, h: (60, 54, 54))
    f.box("piece", (-3, -1, -2), (6, 1, 1), lambda *a: lit((255, 150, 60)))                                  # horseshoes
    f.box("piece", (-3, -1, -1), (2, 1, 3), lambda *a: lit((255, 150, 60)))
    f.box("piece", (1, -1, -1), (2, 1, 3), lambda *a: lit((255, 150, 60)))
    for i in range(3):
        f.box("counter", (0, -7 - i, -21 + i), (6, 1, 2), cloth(IRON))
        f.box("counter", (0, -7 - i, -19 + i), (2, 1, 3), cloth(IRON))
        f.box("counter", (4, -7 - i, -19 + i), (2, 1, 3), cloth(IRON))
    f.box("counter", (9, -4, -20), (6, 4, 6), over(cloth((96, 66, 42)), (("top",), lambda x, y, w, h: (150, 146, 148) if 0 < x < 5 and 0 < y < 5 else None)))
    return f.finish()


def road_brewer():
    """The first cure is free. They have been very good to him."""
    f = Figure(4907)
    cloth, over = f.cloth, f.over
    coat, pale, slick = (48, 40, 56), (214, 206, 196), (46, 52, 38)
    f.part("body", None, (0, 13, 0), (0.04, 0, 0))
    f.box("body", (-7, -12, -4), (14, 23, 9), over(cloth(coat, folds=5), (("front",), lambda x, y, w, h: (196, 186, 164) if y < 8 and abs(x - 6.5) < 3 - y * 0.3 else (150, 60, 120) if y > 9 and 4 < x < 9 else None)))
    for i, c in enumerate(((90, 170, 90), (200, 120, 50), (90, 130, 200))):                                   # the stock
        f.box("body", (-6 + 4.5 * i, 0, -5.5), (2, 4, 2), over(cloth(c, 5), (ALL, lambda x, y, w, h: (150, 110, 70) if y == 0 else None)))
    f.part("head", "body", (0, -12, 0))
    f.box("head", (-4, -11, -4), (8, 11, 8), over(cloth(pale, 4), (("front",), pixels(
        ["........", "........", "........", ".kk..kk.", "kkkkkkkk".replace("kkkkkkkk", "kkk..kkk"), "kwk..kwk", ".kk..kk.", "...nn...", "........", "..kkkk..", "........"], {"k": PIT, "w": lit((240, 236, 226)), "n": (150, 136, 130)}))))
    f.box("head", (-8, -12, -8), (16, 1, 16), cloth(CLOAK))
    f.box("head", (-5, -21, -5), (10, 9, 10), over(cloth(CLOAK, 4), (SIDES, lambda x, y, w, h: (150, 60, 120) if y in (6, 7) else None)))
    skin = over(cloth(slick, 7), (SIDES, lambda x, y, w, h: (92, 102, 66) if x == 1 else mul(slick, 0.7) if y % 2 else None))
    gape = lambda face, x, y, w, h: slick if face in SIDES or face == "top" else (lambda d: PIT if d < 1.2 else lit((250, 240, 214)) if d < 1.6 else slick if d > 2.7 else (170, 44, 56))(math.hypot(x - 2, y - 2))
    for i, (x, z, fan) in enumerate(((-6, -3, 0.75), (-3.8, -6, 0.42), (-1.3, -7, 0.12), (1.3, -7, -0.12), (3.8, -6, -0.42), (6, -3, -0.75), (0, -5.2, 0))):
        f.part("leech%d" % i, "head", (x, -11, z), (0, 0, 0))
        f.box("leech%d" % i, (-1, 0, -1), (2, 5, 2), skin)
        f.part("mid%d" % i, "leech%d" % i, (0, 5, 0))
        f.box("mid%d" % i, (-1.5, -1, -1.5), (3, 6, 3), skin)
        f.part("end%d" % i, "mid%d" % i, (0, 5, 0))
        f.box("end%d" % i, (-2.5, -1, -2.5), (5, 2, 5), gape)
    reach(f, 7.5, -10, (4, 3), cloth(coat), cloth(mul(coat, 1.2)), cloth(pale, 4), True)
    bench(f, WOOD, (118, 70, 96), lambda x, y, w, h: (60, 40, 30))
    for i, (x, z, c) in enumerate(((0, -21, (90, 170, 90)), (3, -21, (200, 120, 50)), (1, -18, (90, 130, 200)), (4, -18, (170, 80, 150)))):
        f.box("counter", (x, -10, z), (2, 4, 2), cloth(c, 5))
        f.box("counter", (x + 0.5, -11, z + 0.5), (1, 1, 1), cloth(WOOD))
    f.box("piece", (-2, -4, -2), (4, 4, 4), cloth((150, 180, 170), 5))
    jar = lambda face, x, y, w, h: (150, 120, 80) if y == 0 or face == "top" else (170, 196, 190) if x in (0, w - 1) or y == h - 1 else slick if (x + y) % 3 == 0 and y > 3 else (110, 140, 130)
    f.box("counter", (9, -9, -20), (6, 9, 6), jar)
    return f.finish()


def road_collector():
    """They took his head for it. He went and took it back."""
    f = Figure(4908)
    cloth, over = f.cloth, f.over
    coat, red, pale = (40, 38, 50), (150, 38, 36), (204, 188, 164)
    f.part("body", None, (0, 13, 0), (0.05, 0, 0))
    f.box("body", (-8, -13, -5), (16, 24, 10), over(cloth(coat, folds=5), (("front",), lambda x, y, w, h: pale if y < 9 and abs(x - 7.5) < 3 else GOLD if x in (3, 12) and y % 4 == 1 else None)))
    f.box("body", (-10, -14, -5), (20, 5, 11), cloth(mul(coat, 0.85), folds=4))
    for s in (-1, 1):                                                                                      # a high collar, and nobody in it
        f.box("body", (6 * s - 0.5, -20, -4), (1, 7, 9), over(cloth(coat), (("left" if s < 0 else "right",), lambda *a: red)))
    f.box("body", (-6, -21, 4), (12, 8, 1), over(cloth(coat), (("front",), lambda *a: red)))
    f.box("body", (-3, -16, -3), (6, 3, 6), over(cloth(pale, 4), (("top",), lambda x, y, w, h: (232, 224, 200) if x in (2, 3) and y in (2, 3) else (134, 30, 32)), (SIDES, lambda x, y, w, h: (134, 30, 32) if y == 0 else None)))
    reach(f, 9, -10, (5, 4), cloth(coat), over(cloth(coat), (SIDES, lambda x, y, w, h: red if y > h - 3 else None)), cloth((92, 66, 46)), True)
    f.part("counter", None, (0, 8, 0))
    f.box("counter", (-14, -1, -19), (9, 1, 8), cloth((104, 40, 44), folds=3))
    for i, (x, z, h) in enumerate(((-13, -18, 3), (-10.5, -17, 2), (-8, -18, 4))):
        f.box("counter", (x, -1 - h, z), (2, h, 2), over(cloth(GOLD, 10), (SIDES, lambda x, y, w, h: mul(GOLD, 0.7) if y % 2 else None)))
    f.part("piece", "counter", (-8.5, -1, -13))
    oak = over(cloth((112, 74, 44), folds=4), (ALL, lambda x, y, w, h: (92, 94, 106) if x in (0, w - 1) or w > 9 and x in (4, w - 5) else None))
    f.box("counter", (-4, -8, -22), (14, 8, 10), over(oak, (("top",), lambda x, y, w, h: PIT if 0 < x < w - 1 and 0 < y < h - 1 else None)))
    f.part("lidd", "counter", (3, -8, -12))
    f.box("lidd", (-7, -4, -10), (14, 4, 10), over(oak, (("bottom",), lambda *a: red), (("front",), lambda x, y, w, h: GOLD if 5 < x < 8 and y > 1 else None)))
    f.part("head", "counter", (3, -2, -17))                                                                  # where he keeps it
    f.box("head", (-4, -8, -4), (8, 8, 8), over(cloth(pale, 4), (("front",), pixels(
        ["........", "mmmmmmmm", "mkkmmkkm", "mkwmmwkm", "mmmmmmmm", "........", ".gtgttg.", ".kkkkkk."], {"m": (30, 26, 32), "k": PIT, "w": lit((255, 236, 170)), "g": lit((250, 204, 80)), "t": TOOTH})), (("back", "left", "right"), lambda x, y, w, h: HAIR if y < 6 else None)))
    f.box("head", (-6, -9, -5), (12, 1, 9), cloth(CLOAK))                                                   # with the hat on
    f.box("head", (-6, -12, -5), (12, 3, 1), over(cloth(CLOAK), (("front",), lambda x, y, w, h: GOLD if y == 0 else None)))
    f.box("head", (-6, -12, -4), (1, 3, 8), cloth(CLOAK))
    f.box("head", (5, -12, -4), (1, 3, 8), cloth(CLOAK))
    f.box("head", (-4, -12, -4), (8, 3, 7), cloth(CLOAK))
    return f.finish()


# ---------------------------------------------------------------------------------------------------- the Crypt's (0.173.0)

TERRA, LINEN, TOMB, ROOT = (176, 92, 64), (206, 198, 176), (138, 146, 156), (214, 202, 172)
SKULL = [".bbbbbb.", "bbbbbbbb", "bkkbbkkb", "bkkbbkkb", "bbbkkbbb", ".bbbbbb."]


def skull(f, part, size, bone, deep=None, jaw=True):
    """A skull that hangs from its pivot by the neck, its jaw a part of its own (<part>_jaw), and a light for its eyes (<part>_eyes)."""
    w, deep = 8 * size, deep or 7
    k = size
    f.box(part, (-w / 2, -8 * k, -deep / 2), (w, 6 * k, deep), f.over(f.cloth(bone, 5), (("front",), lambda x, y, ww, h: PIT if SKULL[y // k][x // k] == "k" else None)))
    f.part(part + "_eyes", part, (0, 0, -deep / 2 - 0.12))
    f.box(part + "_eyes", (-w / 2, -8 * k, 0), (w, 6 * k, 0), lambda face, x, y, ww, h: lit((255, 196, 96)) if face == "front" and y // k in (2, 3) and x // k in (1, 2, 5, 6) and (x // k in (2, 5)) and y // k == 2 else None)
    if jaw:
        f.part(part + "_jaw", part, (0, -2.4 * k, deep / 2 - 1))
        f.box(part + "_jaw", (-w / 2 + 1, 0, -deep + 1.4), (w - 2, 2 * k, deep - 2), f.over(f.cloth(mul(bone, 0.92), 5), (("front",), lambda x, y, ww, h: PIT if y == 0 and x % 2 else None), (("top",), lambda *a: PIT)))


def crypt_baker():
    """A shroud, still at its kneading. There is nobody under it."""
    f = Figure(5001)
    cloth, over = f.cloth, f.over
    hem = lambda x, y, w, h: "hole" if y > h - 3 and (x // 3 + y) % 2 else mul(LINEN, 0.72) if y % 11 == 10 else None
    f.part("body", None, (0, 13, 0), (0.05, 0, 0))
    f.box("body", (-7, -12, -4), (14, 22, 9), over(cloth(LINEN, folds=4), (SIDES, hem)))
    f.box("body", (-7.5, 1, -4.5), (15, 2, 10), cloth(TERRA, 6))                                             # the cord it was tied with
    f.part("head", "body", (0, -12, 0))
    dark = lambda *a: PIT
    f.box("head", (-6, -14, -5), (12, 14, 11), lambda face, x, y, w, h: None if face == "front" and 1 < x < w - 2 and 1 < y else mul(LINEN, (0.86 if x % 5 == 4 else 1.0) * f.rng.uniform(0.96, 1.04)))
    f.box("head", (-5, -13, -4), (10, 13, 9), lambda face, x, y, w, h: None if face == "front" else PIT)       # the hollow
    f.box("head", (-4.5, -12.5, 3.5), (9, 12, 0), lambda face, x, y, w, h: PIT if face == "front" else None)
    f.part("veil", "head", (0, -13, -5.2))
    f.box("veil", (-5, 0, 0), (10, 15, 0), lambda face, x, y, w, h: None if face not in ("front", "back") or y > h - 3 and (x // 2 + y) % 2 else
          mul(LINEN, 0.62) if y in (5, 6) and x in (2, 3, 6, 7) or y == 10 and 3 <= x <= 6 else mul(LINEN, 0.9 if x % 4 == 3 else 1.03))    # where a face would press
    sleeve = over(cloth(LINEN, folds=3), (("bottom",), dark), (SIDES, lambda x, y, w, h: "hole" if y == h - 1 and x % 2 else None))
    reach(f, 7.5, -9, (5, 6), cloth(LINEN, folds=3), sleeve, lambda *a: None)
    counter_top(f, (120, 126, 134), DOUGH, CRUST, TERRA, lambda x, y, w, h: PIT if (x, y) in ((0, 1), (2, 1)) else None)
    for s in (-1, 1):                                                                                      # prints in the dough, and nothing making them
        f.box("dough", (-2.5 + (s > 0) * 3, -4.1, -1), (2, 0, 3), lambda face, x, y, w, h: mul(DOUGH, 0.6))
    return f.finish()


def crypt_gardener():
    """The roots came down through the roof, and found somebody to wear."""
    f = Figure(5002)
    cloth, over = f.cloth, f.over
    root = over(cloth(ROOT, 9), (SIDES, lambda x, y, w, h: mul(ROOT, 0.7) if (x + y // 3) % 3 == 0 else None))
    f.part("body", None, (0, 13, 0), (0.05, 0, 0))
    f.box("body", (-1.5, -13, 1), (3, 24, 3), cloth(BONE))
    for i in range(5):                                                                                     # ribs, and what is packed between them
        w = 12 - abs(i - 1) * 1
        f.box("body", (-w / 2, -12 + 3 * i, -4), (w, 1, 8), cloth(BONE, 6))
    f.box("body", (-4.5, -11.5, -3), (9, 14, 6), root)
    f.box("body", (-5, 3, -3.5), (10, 3, 7), cloth(BONE))
    for i, (x, z) in enumerate(((-5, -2), (-2, -4), (1, -2), (4, -4), (-3, 2), (3, 2))):
        f.box("body", (x, 5, z), (2, 6, 2), root)
    f.part("back", "body", (0, -12, 3))                                                                     # they go up into the roof
    for x, l, a in ((-6, 15, 0.22), (-2, 19, 0.05), (3, 17, -0.12), (6, 12, -0.3)):
        f.part("up%d" % (x + 6), "back", (x * 0.6, 0, 0), (0, 0, -a))
        f.box("up%d" % (x + 6), (-1, -l, -1), (2, l, 2), root)
    f.part("head", "body", (0, -13, -0.5))
    skull(f, "head", 1, BONE)
    for n, (x, y) in enumerate(((-2.5, -5.5), (2.5, -5.5), (0, -2.6))):                                      # out of the eyes, and then the mouth
        f.part("sprout%d" % n, "head", (x, y, -2.5))
        f.box("sprout%d" % n, (-1, -1, -5), (2, 2, 6), root)
        f.part("twist%d" % n, "sprout%d" % n, (0, 0, -5))
        f.box("twist%d" % n, (-0.5, -0.5, -5), (1, 1, 6), root)
        for a in range(3):
            f.part("feel%d_%d" % (n, a), "twist%d" % n, (0, 0, -5), (0.5 * (a == 0) - 0.3 * (a > 0), 0.55 * (a - 1), 0))
            f.box("feel%d_%d" % (n, a), (-0.5, -0.5, -4), (1, 1, 4), cloth(mul(ROOT, 1.1)))
    reach(f, 6.5, -11, (2, 2), cloth(BONE), root, root, True)
    bench(f, WOOD, TERRA, lambda x, y, w, h: SOIL)
    f.box("piece", (-2.5, -3, -2.5), (5, 3, 5), over(cloth(TERRA), (("top",), lambda *a: SOIL)))
    f.box("piece", (-0.5, -8, -0.5), (1, 5, 1), cloth(ROOT))
    f.box("piece", (-1.5, -10, -1.5), (3, 2, 3), lambda *a: lit((44, 104, 132)))
    for x, z, h in ((9, -20, 3), (12, -18, 6), (14, -21, 4)):
        f.box("counter", (x, -3 - h, z), (1, h, 1), cloth(ROOT))
        f.box("counter", (x - 0.5, -4.5 - h, z - 0.5), (2, 2, 2), lambda *a: lit((44, 104, 132)))
    f.box("counter", (9, -3, -21), (6, 3, 7), over(cloth(SOIL, 10), (("top",), lambda x, y, w, h: BONE if (x * 3 + y * 5) % 7 == 0 else None)))
    return f.finish()


def crypt_mason():
    """He was walling somebody up. He was on the wrong side of it when he had finished."""
    f = Figure(5003)
    cloth, over = f.cloth, f.over
    brick, mortar, skin = (128, 136, 146), (84, 90, 98), (196, 184, 170)
    def wall(face, x, y, w, h):
        course = y // 4
        if y % 4 == 3 or (x + (course % 2) * 4) % 8 == 7:
            return mul(mortar, f.rng.uniform(0.92, 1.05))
        t = TERRA if (course * 5 + (x + (course % 2) * 4) // 8 * 3) % 13 == 0 else brick
        return mul(t, f.rng.uniform(0.94, 1.05) * (1.1 if y % 4 == 0 else 1))
    f.part("body", None, (0, 24, 0))
    f.box("body", (-17, -24, -3), (34, 24, 6), wall)                                                         # the courses up to his chin
    f.box("body", (-17, -36, -3), (11, 12, 6), wall)
    f.box("body", (6, -36, -3), (11, 12, 6), wall)
    f.box("body", (-17, -44, -3), (34, 8, 6), wall)
    f.box("body", (-6, -36, 2.5), (12, 12, 0), lambda face, *a: PIT if face == "front" else None)
    f.part("head", "body", (0, -24, 3))
    f.box("head", (-5, -11, -5), (10, 11, 6), over(cloth(skin, 5), (("front",), pixels(
        ["dddddddddd", "..........", ".kkk..kkk.", ".kwk..kwk.", ".kkk..kkk.", "....dd....", "....dd....", "..........", "..kkkkkk..", "..k....k..", ".........."], {"k": PIT, "d": mul(skin, 0.72), "w": lit((255, 240, 206))}))))
    for n, (x, y, z) in enumerate(((-12, -30, 0), (12, -33, 1), (-3, -40, 0), (11, -20, 0))):               # these are not holding
        f.part("brick%d" % n, "body", (x, y, -2.8))
        f.box("brick%d" % n, (-3.5, -1.5, -0.5), (7, 3, 4), cloth(TERRA if n % 2 else brick, 8))
    f.part("hole", "body", (-10.5, -17, -3.1))
    f.box("hole", (-3.5, -3.5, 0), (7, 7, 0), lambda face, x, y, w, h: PIT if face == "front" else None)
    f.part("right_arm", "body", (-10.5, -17, -2), (-1.35, -0.25, 0))                                          # the one he got out
    f.box("right_arm", (-2, -2, -2), (4, 11, 4), cloth(skin, 6))
    f.part("right_fore", "right_arm", (0, 8.5, 0), (-0.1, 0, -0.45))
    f.box("right_fore", (-1.5, -1, -1.5), (3, 9, 3), cloth(skin, 6))
    f.box("right_fore", (-2, 7, -2), (4, 3, 4), cloth(mul(skin, 0.8)))
    f.part("tool", "right_fore", (0, 9, -1), (0.5, 0, 0))
    f.box("tool", (-0.5, -0.5, -4), (1, 1, 5), cloth(WOOD))
    f.box("tool", (-2.5, -0.5, -10), (5, 1, 6), cloth((150, 154, 166)))
    bench(f, (112, 118, 126), TERRA, lambda x, y, w, h: (176, 176, 178))
    f.box("piece", (-3.5, -3, -2), (7, 3, 4), cloth(brick, 8))
    f.box("piece", (-3, -4, -1.5), (6, 1, 3), cloth((186, 186, 184), 6))
    for x, y, z in ((8, -3, -21), (12, -3, -16), (9, -6, -20)):
        f.box("counter", (x, y, z), (7 if y > -5 else 4, 3, 4), cloth(TERRA if y < -5 else brick, 8))
    return f.finish()


def crypt_fletcher():
    """The ribs made the best bow. It draws itself."""
    f = Figure(5004)
    cloth, over = f.cloth, f.over
    bone, horn = cloth(BONE, 6), cloth((196, 182, 146), 7)
    f.part("body", None, (0, 13, 0), (0.05, 0, 0))
    f.box("body", (-1.5, -18, 1), (3, 29, 3), bone)
    for i in range(4):
        f.box("body", (-5 + i * 0.5, -8 + 3 * i, -3), (10 - i, 1, 7), bone)
    f.box("body", (-5, 8, -3), (10, 3, 7), bone)
    f.box("body", (-7, -18, -1), (14, 3, 4), cloth(TERRA, folds=3))
    f.part("bow", "body", (0, -12, -4), (0, 0, 0.55))
    for s, side in ((-1, "r"), (1, "l")):                                                                    # each limb three ribs long, curling back to the string
        f.part("limb_" + side, "bow", (2 * s, 0, 0), (0, 0.30 * s, 0.10 * s))
        f.box("limb_" + side, (-9 if s < 0 else 0, -1.5, -1), (9, 3, 2), horn)
        f.part("tip_" + side, "limb_" + side, (8.5 * s, 0, 0), (0, -0.75 * s, 0))
        f.box("tip_" + side, (-8 if s < 0 else 0, -1, -1), (8, 2, 2), horn)
        f.part("nock_" + side, "tip_" + side, (7.5 * s, 0, 0), (0, 0.9 * s, 0))
        f.box("nock_" + side, (-4 if s < 0 else 0, -1, -0.5), (4, 2, 1), horn)
    f.box("body", (-3, -14.5, -5.5), (6, 5, 3), bone)
    f.part("arrow", "bow", (0, 0, 2))
    f.box("arrow", (-0.5, -0.5, -13), (1, 1, 15), cloth((232, 226, 206)))
    f.box("arrow", (-1.5, -0.5, -15), (3, 1, 3), cloth((92, 96, 110)))
    f.box("arrow", (-0.5, -1.5, -14.5), (1, 3, 2), cloth((92, 96, 110)))
    for s, side in ((-1, "r"), (1, "l")):
        f.part("cord_" + side, "arrow", (0, 0, 2), (0, 0.12 * s, 0))
        f.box("cord_" + side, (-16 if s < 0 else 0, -0.5, 0), (16, 1, 0), lambda face, *a: (150, 44, 40) if face in ("front", "back") else None)
    f.part("head", "body", (0, -18, 0.5))
    skull(f, "head", 1, BONE)
    f.box("head", (-5, -9, -4), (10, 2, 9), cloth(TERRA, 6))
    reach(f, 7, -13, (2, 2), bone, bone, bone, True)
    bench(f, WOOD, TERRA, lambda x, y, w, h: PIT)
    f.box("counter", (8, -6, -22), (8, 6, 7), over(cloth(mul(TERRA, 0.85)), (("top",), lambda x, y, w, h: PIT if 0 < x < w - 1 and 0 < y < h - 1 else None)))
    for i, (x, z) in enumerate(((9, -21), (11, -19), (13, -21), (14, -18), (10, -17))):
        f.box("counter", (x, -10 - i % 2, z), (1, 4 + i % 2, 1), bone)
        f.box("counter", (x - 0.5, -12 - i % 2, z - 0.5), (2, 2, 2), horn)
    f.box("piece", (-4, -1, 0), (9, 1, 1), bone)
    for i in range(3):
        f.box("counter", (-0.5, -7 - i, -20 + 2 * i), (7, 1, 1), bone)
    return f.finish()


def crypt_painter():
    """A saint, in her gold. Somebody has been living in there."""
    f = Figure(5005)
    cloth, over = f.cloth, f.over
    robe, face_c, flesh = (188, 138, 48), (236, 192, 92), (212, 196, 182)
    crack = lambda seed: lambda x, y, w, h: (46, 28, 18) if abs(x - (w * 0.3 + 2.2 * math.sin(y * 0.9 + seed))) < 0.7 and y % 9 != seed else None
    f.part("body", None, (0, 13, 0), (0.03, 0, 0))
    f.box("body", (-7, -12, -4), (14, 23, 9), over(cloth(robe, 9, folds=4), (("front",), lambda x, y, w, h: TERRA if x in (6, 7) else None), (SIDES, crack(3))))
    f.box("body", (-8, -13, -5), (16, 4, 11), over(cloth(GOLD, 9, folds=4), (("front",), lambda x, y, w, h: (150, 40, 44) if y == 2 and x % 4 == 2 else None)))
    f.part("halo", "body", (0, -20, 5))
    def disc(face, x, y, w, h):
        d = math.hypot(x - 10.5, y - 10.5)
        if face not in ("front", "back") or d > 11 or d > 9.6 and int(math.degrees(math.atan2(y - 10.5, x - 10.5)) // 15) % 2:
            return None
        return lit((255, 214, 110)) if 8 < d < 9 else mul(GOLD, 0.7 if d > 9 else 0.86 if int(math.degrees(math.atan2(y - 10.5, x - 10.5)) // 15) % 2 else 1.0)
    f.box("halo", (-11, -11, 0), (22, 22, 0), disc)
    f.part("head", "body", (0, -13, 0))
    f.box("head", (-5, -13, -3), (10, 13, 8), over(cloth(robe, 8), (("front",), lambda *a: PIT)))
    f.part("within", "head", (0, -8, -3.2))
    f.box("within", (-3, -1, 0), (6, 2, 0), lambda face, x, y, w, h: lit((255, 250, 232)) if face == "front" and x in (0, 1, 4, 5) else None)
    calm = ["gggggggggg", "g........g", "g........g", "gddd..dddg", "gkkk..kkkg", "g........g", "g...dd...g", "g...dd...g", "g........g", "g..dkkd..g", "g........g", "g........g", "gg......gg"]
    for s, side in ((-1, "r"), (1, "l")):                                                                    # a face in two leaves
        f.part("leaf_" + side, "head", (5 * s, 0, -3.4))
        x0 = 0 if s < 0 else 5
        def leaf(face, x, y, w, h, x0=x0):
            if face != "front":
                return mul(GOLD, 0.55)
            c = calm[y][x + x0]
            if x + x0 == (5 if (y // 2) % 2 else 4) or (x + x0, y) in ((2, 5), (3, 6), (2, 7), (7, 2), (8, 3)):
                return (46, 28, 18)
            return {"g": mul(GOLD, 0.8), ".": mul(face_c, f.rng.uniform(0.96, 1.04)), "d": mul(face_c, 0.72), "k": (96, 56, 24)}[c]
        f.box("leaf_" + side, (0 if s < 0 else -5, -13, -1), (5, 13, 1), leaf)
        for i in range(4):                                                                                   # and what holds them
            f.part("grip_%s%d" % (side, i), "leaf_" + side, (5 if s < 0 else -5, -10.5 + 2.4 * i, -0.5))
            f.box("grip_%s%d" % (side, i), (-3 if s < 0 else 0, -0.5, -1.2), (3, 1, 1), cloth(flesh, 6))
            f.box("grip_%s%d" % (side, i), (-0.5, -0.5, -1), (1, 1, 3), cloth(mul(flesh, 0.85), 6))
    reach(f, 7.5, -10, (4, 3), over(cloth(robe, 9), (SIDES, crack(1))), cloth(GOLD, 9), cloth(face_c, 6), True)
    f.part("tool", "right_fore", (0, 9.5, 0), (0.6, 0, 0))
    f.box("tool", (-0.5, -0.5, -7), (1, 1, 9), cloth(WOOD))
    f.box("tool", (-1, -1, -10), (2, 2, 3), cloth(GOLD))
    bench(f, WOOD, (92, 44, 48), lambda x, y, w, h: GOLD if (x + y) % 3 else mul(GOLD, 1.2))
    f.box("piece", (-3, -6, 0), (6, 6, 1), over(cloth(GOLD), (("front",), lambda x, y, w, h: (246, 240, 220) if y in (2, 3) and x not in (2, 3) else PIT if y in (2, 3) else None)))
    for i, c in enumerate(((150, 40, 44), (52, 78, 140), GOLD)):
        f.box("counter", (9 + 2.4 * i, -4, -20 + (i % 2) * 3), (2, 4, 2), cloth(c))
    return f.finish()


def crypt_smith():
    """The knight on the lid. He gets up for customers."""
    f = Figure(5006)
    cloth, over = f.cloth, f.over
    stone, pale, dark = cloth(TOMB, 7), cloth(mul(TOMB, 1.14), 6), mul(TOMB, 0.55)
    f.part("tomb", None, (0, 24, 1))
    f.box("tomb", (-20, -12, -6), (40, 12, 13), over(cloth(mul(TOMB, 0.78), 8), (("front",), lambda x, y, w, h: PIT if 3 < y < 10 and x % 8 in (3, 4) else TERRA if y in (1, 2) else None)))
    f.box("tomb", (-21, -15, -7), (42, 3, 15), over(cloth(mul(TOMB, 0.92), 8), (SIDES, lambda x, y, w, h: TERRA if y == 1 and x % 6 < 3 else None)))
    f.box("tomb", (-19, -18, -4), (7, 3, 9), pale)                                                            # the pillow
    for z in (-3.5, 1.5):                                                                                   # his legs stay where they are
        f.box("tomb", (4, -19, z), (12, 4, 4), over(stone, (SIDES + ("top",), lambda x, y, w, h: dark if x == 5 else None)))
        f.box("tomb", (15, -21, z), (3, 6, 4), stone)
    f.box("tomb", (1, -20, -4), (5, 5, 10), stone)
    f.part("body", "tomb", (3, -17, 0.5), (0, 0, 0))                                                          # drawn sitting up; the game lays him down
    f.box("body", (-6, -14, -3), (12, 14, 6), over(cloth(TOMB, 7), (("front",), pixels(
        ["............", "............", ".....tt.....", ".....tt.....", "..tttttttt..", "..tttttttt..", ".....tt.....", ".....tt.....", ".....tt.....", ".....tt.....", "............", "dddddddddddd", "............", "............"], {"t": TERRA, "d": dark}))))
    f.box("body", (-7.5, -14.5, -3.5), (4, 5, 7), pale)
    f.box("body", (3.5, -14.5, -3.5), (4, 5, 7), pale)
    f.part("head", "body", (0, -14, 0))
    f.box("head", (-4.5, -11, -4.5), (9, 11, 9), over(cloth(mul(TOMB, 1.08), 6), (("front",), lambda x, y, w, h: PIT if y in (4, 5) and 0 < x < 8 or 6 < y < 10 and x in (2, 4, 6) else dark if x == 4 and y < 4 else None)))
    f.box("head", (-1, -13, -4), (2, 2, 9), stone)
    f.part("eyes", "head", (0, 0, -4.7))
    f.box("eyes", (-4, -7, 0), (8, 2, 0), lambda face, x, y, w, h: lit((255, 208, 110)) if face == "front" and x in (1, 2, 5, 6) else None)
    for s, side in ((-1, "right"), (1, "left")):                                                             # hands together, as he was carved
        f.part(side + "_arm", "body", (7 * s, -12, 0), (-0.55, 0, 0))
        f.part(side + "_fore", side + "_arm", (0, 7, 0), (-1.75, 0, 0.75 * s))
        f.box(side + "_arm", (-2, -2, -2), (4, 10, 4), stone)
        f.box(side + "_fore", (-1.5, -1, -1.5), (3, 8, 3), pale)
        f.box(side + "_fore", (-2, 6, -2), (4, 4, 4), stone)
    f.part("counter", None, (0, 8, 0))
    f.box("counter", (-9, -1, -19), (9, 1, 8), cloth((92, 40, 44), folds=3))
    f.box("counter", (-8.5, -2, -15.5), (8, 1, 1), cloth((190, 196, 206)))                                     # his sword
    f.box("counter", (-2, -2, -17), (1, 1, 4), cloth(GOLD))
    f.box("counter", (-1, -6, -22), (8, 6, 8), over(cloth(TOMB, 8), (("top",), lambda x, y, w, h: PIT if 0 < x < w - 1 and 0 < y < h - 1 else None)))
    for x, z in ((0, -21), (3, -20), (5, -18)):
        f.box("counter", (x, -9, z), (2, 4, 2), cloth(IRON, 9))
    f.box("counter", (9, -5, -20), (6, 5, 6), over(cloth(mul(TOMB, 1.05)), (("front",), lambda x, y, w, h: PIT if y == 2 and 0 < x < 5 else None)))
    return f.finish()


def crypt_brewer():
    """They put her away as the custom was: each part in a jar of its own. All of them came along."""
    f = Figure(5007)
    cloth, over = f.cloth, f.over
    clay, glaze, flesh, bone = (198, 122, 84), (74, 126, 130), (198, 120, 112), cloth(BONE)
    def jar(c, belt):
        return over(cloth(c, 7), (SIDES, lambda x, y, w, h: belt if y in (3, 4) else mul(c, 1.25) if y == 5 and x % 3 else mul(c, 0.7) if y == h - 1 else None), (("top",), lambda x, y, w, h: PIT if 0 < x < w - 1 and 0 < y < h - 1 else None))
    f.part("body", None, (0, 13, 0), (0.02, 0, 0))
    f.box("body", (-8, -4, -6), (16, 15, 12), over(jar(clay, TERRA), (("front",), lambda x, y, w, h: glaze if y > 7 and (abs(x - 7.5) + abs(y - 11)) < 3.6 else None)))
    f.box("body", (-6, -6, -4.5), (12, 2, 9), over(cloth(mul(clay, 0.85)), (("top",), lambda *a: PIT)))
    f.part("chest", "body", (0, -6, 0))                                                                      # the mouth's
    f.box("chest", (-6, -11, -5), (12, 11, 10), lambda face, x, y, w, h: None if face == "front" and 1 < x < 10 and 3 < y < 9 else jar(glaze, GOLD)(face, x, y, w, h))
    f.box("chest", (-5, -10, 3), (10, 9, 0), lambda face, *a: (70, 20, 26) if face == "front" else None)
    f.part("maw_up", "chest", (0, -7, -3))
    f.box("maw_up", (-4, -1.5, -1.5), (8, 3, 4), over(cloth(flesh, 7), (("front",), lambda x, y, w, h: TOOTH if y == 2 else None)))
    f.part("maw_down", "chest", (0, -3.5, -3))
    f.box("maw_down", (-4, -0.5, -1.5), (8, 3, 4), over(cloth(flesh, 7), (("front",), lambda x, y, w, h: TOOTH if y == 0 else None), (("top",), lambda x, y, w, h: (150, 50, 60))))
    f.part("head", "chest", (0, -11, 0))                                                                     # the eyes'
    f.box("head", (-5, -8, -4), (10, 8, 8), jar(clay, GOLD))
    f.part("peek", "head", (0, -7, 0))
    for s in (-1, 1):
        f.box("peek", (2.4 * s - 0.5, 0, -0.5), (1, 6, 1), cloth(flesh))
        f.part("eye%d" % (s > 0), "peek", (2.4 * s, -1, 0))
        f.box("eye%d" % (s > 0), (-2, -2, -2), (4, 4, 4), over(cloth((244, 238, 226), 4), (("front",), lambda x, y, w, h: PIT if x in (1, 2) and y in (1, 2) else lit((255, 250, 236))), (("back",), lambda *a: flesh)))
    f.part("lid", "head", (0, -8, 3.5))
    f.box("lid", (-5.5, -2, -8), (11, 2, 9), cloth(mul(clay, 0.8)))
    f.box("lid", (-3, -7, -6), (6, 5, 6), over(cloth(mul(clay, 1.1)), (("front",), pixels(["......", ".k..k.", "......", "..kk..", "......"], {"k": PIT}))))   # a small calm face
    reach(f, 7, -9, (3, 2), bone, bone, bone, True)
    f.part("counter", None, (0, 8, 0))
    f.box("counter", (-9, -1, -19), (9, 1, 8), cloth(WOOD, folds=3))
    f.part("piece", "counter", (-4.5, -1, -15))
    f.box("piece", (-2.5, -5, -2.5), (5, 5, 5), jar(glaze, GOLD))
    f.part("beat", "piece", (0, -4.5, 0))
    f.box("beat", (-1.5, -2.5, -1.5), (3, 4, 3), lambda face, x, y, w, h: lit((150, 26, 28) if (x + y) % 3 else (104, 14, 20)))
    f.box("counter", (-1, -6, -22), (8, 6, 8), jar(TERRA, GOLD))
    f.part("wave", "counter", (12, -7, -18))                                                                  # and a hand that wants to help
    f.box("wave", (-1, -6, -1), (2, 7, 2), cloth(flesh))
    f.box("wave", (-2, -9, -1), (4, 3, 2), cloth(flesh))
    for i in range(4):
        f.box("wave", (-2 + 1.1 * i, -12 + (i in (0, 3)), -0.5), (1, 3, 1), cloth(flesh))
    f.box("wave", (2, -8, -0.5), (2, 1, 1), cloth(flesh))
    f.box("counter", (8, -9, -22), (8, 9, 8), jar(clay, glaze))
    return f.finish()


def crypt_collector():
    """Every one of them has something to add."""
    f = Figure(5008)
    cloth, over = f.cloth, f.over
    f.part("body", None, (0, 24, 2))
    f.box("body", (-20, -48, 0), (40, 48, 5), over(cloth(mul(TOMB, 0.6), 7), (("front",), lambda x, y, w, h: mul(TOMB, 0.42) if y % 11 == 10 or (x + (y // 11) * 5) % 10 == 9 else None)))
    f.box("body", (-20, -18, -3), (40, 3, 4), cloth(TERRA, 8))
    n = 0
    for row, y in enumerate((-37.5, -27.5, -17.5)):
        for col in range(4):
            x = -14.4 + 9.6 * col
            big = row == 1 and col == 1
            f.part("head" if big else "skull%d" % n, "body", (x, y, -2.5))
            tone = mul((222, 214, 190), (1.0, 0.88, 1.06, 0.94, 0.82)[(row * 3 + col * 2) % 5])
            skull(f, "head" if big else "skull%d" % n, 1, tone)
            n += not big
    for x, y in ((-19, -14), (-12, -12), (-3, -14), (4, -12), (12, -14)):                                    # long bones under them
        f.box("body", (x, y, -1.5), (7, 2, 2), cloth(BONE, 6))
    for s, side in ((-1, "right"), (1, "left")):
        f.part(side + "_arm", "body", (17 * s, -26, -1), (-0.75, 0, 0.12 * s))
        f.part(side + "_fore", side + "_arm", (0, 10, 0), (-0.85, 0, 0.55 * s))
        f.box(side + "_arm", (-1, -1, -1), (2, 11, 2), cloth(BONE))
        f.box(side + "_fore", (-1, -1, -1), (2, 11, 2), cloth(BONE))
        for i in range(3):
            f.box(side + "_fore", (-1.6 + 1.1 * i, 9, -0.5), (1, 4, 1), cloth(BONE))
    bench(f, WOOD, TERRA, lambda x, y, w, h: mul(GOLD, 0.8 + 0.12 * ((x * 3 + y * 5) % 4)))
    coins = over(cloth(GOLD, 6), (SIDES, lambda x, y, w, h: mul(GOLD, 0.66) if y % 2 else None))
    f.box("piece", (-3.5, -4, -1.5), (3, 4, 3), coins)
    f.box("piece", (0.5, -2, -1.5), (3, 2, 3), coins)
    f.box("counter", (9, -4, -20), (6, 4, 6), over(cloth(BONE), (("front",), lambda x, y, w, h: PIT if y in (0, 1) and x in (1, 4) else None)))
    return f.finish()


LOOKS = {"baker": lambda: baker(""), "baker_cemetery": lambda: baker("cemetery"), "baker_garden": shroom_baker, "baker_foundry": lambda: baker("foundry"),
         "gardener": gardener, "mason": mason, "fletcher": fletcher, "painter": painter, "smith": smith, "brewer": brewer, "collector": collector,
         "gardener_cemetery": dead_gardener, "mason_cemetery": dead_mason, "fletcher_cemetery": dead_fletcher, "painter_cemetery": dead_painter,
         "smith_cemetery": dead_smith, "brewer_cemetery": dead_brewer, "collector_cemetery": dead_collector,
         "gardener_garden": garden_gardener, "mason_garden": garden_mason, "fletcher_garden": garden_fletcher, "painter_garden": garden_painter,
         "smith_garden": garden_smith, "brewer_garden": garden_brewer, "collector_garden": garden_collector,
         "gardener_foundry": iron_gardener, "mason_foundry": iron_mason, "fletcher_foundry": iron_fletcher, "painter_foundry": iron_painter,
         "smith_foundry": iron_smith, "brewer_foundry": iron_brewer, "collector_foundry": iron_collector,
         "coachman": coachman, "drover": drover, "landlord": landlord, "innkeeper": innkeeper,
         "sexton_cemetery": dead_sexton, "digger_cemetery": dead_digger, "chaplain_cemetery": dead_chaplain, "vigil_cemetery": dead_vigil,
         "family_cemetery": dead_family, "mourner_cemetery": mourner,
         "grower_garden": garden_grower, "ferryman_garden": garden_ferryman, "topiary_garden": garden_topiary, "pumper_garden": garden_pumper,
         "florist_garden": garden_florist, "cook_foundry": iron_cook, "cribman_foundry": iron_cribman, "foreman_foundry": iron_foreman,
         "tapper_foundry": iron_tapper, "tinker_foundry": iron_tinker,
         "baker_road": road_baker,
         "gardener_road": road_gardener,
         "mason_road": road_mason,
         "fletcher_road": road_fletcher,
         "painter_road": road_painter,
         "smith_road": road_smith,
         "brewer_road": road_brewer,
         "collector_road": road_collector,
         "baker_crypt": crypt_baker,
         "gardener_crypt": crypt_gardener,
         "mason_crypt": crypt_mason,
         "fletcher_crypt": crypt_fletcher,
         "painter_crypt": crypt_painter,
         "smith_crypt": crypt_smith,
         "brewer_crypt": crypt_brewer,
         "collector_crypt": crypt_collector}


# ---------------------------------------------------------------------------------------------------- writing it out

def num(v):
    return "%sF" % round(float(v), 4)


def java(figs):
    out = ["package dev.nightblock;", "",
           "import net.minecraft.client.model.geom.PartPose;",
           "import net.minecraft.client.model.geom.builders.CubeDeformation;",
           "import net.minecraft.client.model.geom.builders.CubeListBuilder;",
           "import net.minecraft.client.model.geom.builders.LayerDefinition;",
           "import net.minecraft.client.model.geom.builders.MeshDefinition;",
           "import net.minecraft.client.model.geom.builders.PartDefinition;", "",
           "/** Client only. The shopkeepers' boxes. Written by tools/make_keepers.py: change them there, not here. */",
           "final class KeeperMeshes {", "    private KeeperMeshes() {}", "",
           "    static final String[] LOOKS = {" + ", ".join('"%s"' % k for k in figs) + "};", "",
           "    static LayerDefinition create(String look) {", "        return switch (look) {"]
    out += ['            case "%s" -> %s();' % (k, k) for k in figs]
    out += ['            default -> throw new IllegalArgumentException(look);', "        };", "    }"]
    out += ["", "    /** Every part of a look by the way to it from the root, parents first: \"body/head/jaw\". */", "    static String[] parts(String look) {", "        return switch (look) {"]
    for k, f in figs.items():
        way = {None: ""}
        for name, parent, _, _ in f.parts:
            way[name] = way[parent] + ("/" if way[parent] else "") + name
        out.append('            case "%s" -> new String[]{%s};' % (k, ", ".join('"%s"' % way[p[0]] for p in f.parts)))
    out += ["            default -> new String[0];", "        };", "    }"]
    for k, f in figs.items():
        out += ["", "    private static LayerDefinition %s() {" % k, "        MeshDefinition mesh = new MeshDefinition();", "        PartDefinition root = mesh.getRoot();"]
        for name, parent, piv, rot in f.parts:
            out.append('        PartDefinition %s = %s.addOrReplaceChild("%s", CubeListBuilder.create()' % (name, parent or "root", name))
            for b in f.boxes:
                if b[0] == name:
                    out.append("                .texOffs(%d, %d).addBox(%s, new CubeDeformation(%s))" % (b[5] + (", ".join(num(v) for v in tuple(b[1]) + tuple(b[2])), num(b[4]))))
            out[-1] += ", PartPose.offsetAndRotation(%s));" % ", ".join(num(v) for v in tuple(piv) + tuple(rot))
        out += ["        return LayerDefinition.create(mesh, %d, %d);" % (f.size, f.size), "    }"]
    open(JAVA, "w", encoding="utf-8", newline="\n").write("\n".join(out + ["}", ""]))


def preview(figs, path, views=((0.0, 0.12), (0.65, 0.25), (2.6, 0.2))):
    """A plain picture of each look from a few sides: every texel is a dot, the nearest wins."""
    import numpy as np
    Z, W, H = 7, 380, 420
    sheet = Image.new("RGB", (W * len(figs), H * len(views)), (58, 60, 70))

    def rot(r):
        (a, b, c) = r
        X = np.array([[1, 0, 0], [0, math.cos(a), -math.sin(a)], [0, math.sin(a), math.cos(a)]])
        Y = np.array([[math.cos(b), 0, math.sin(b)], [0, 1, 0], [-math.sin(b), 0, math.cos(b)]])
        C = np.array([[math.cos(c), -math.sin(c), 0], [math.sin(c), math.cos(c), 0], [0, 0, 1]])
        return C @ Y @ X
    for n, f in enumerate(figs.values()):
        place = {None: (np.eye(3), np.zeros(3))}
        for name, parent, piv, r in f.parts:
            R, T = place[parent]
            place[name] = (R @ rot(r), T + R @ np.array(piv, float))
        pts, cols = [], []
        sk = np.array(f.skin)
        for b in f.boxes:
            R, T = place[b[0]]
            (x, y, z), (w, h, d), g = b[1], b[2], b[4]
            for face, (u, v, fw, fh) in rects(b).items():
                a, c = (v.ravel() for v in np.meshgrid((np.arange(fw * 8) + 0.5) / 8, (np.arange(fh * 8) + 0.5) / 8))
                t = sk[v + c.astype(int), u + a.astype(int)].reshape(-1, 4)
                a, c, t = a[t[:, 3] > 0], c[t[:, 3] > 0], t[t[:, 3] > 0]
                if not len(t):
                    continue
                o = np.zeros_like(a)
                p = {"front": (a, c, o), "back": (w - a, c, o + d), "right": (o, c, d - a), "left": (o + w, c, a), "top": (a, o, d - c), "bottom": (a, o + h, d - c)}[face]
                q = [e + (-g + p[k] * (z_ + 2 * g) / z_ if z_ else p[k]) for k, (e, z_) in enumerate(zip((x, y, z), (w, h, d)))]
                k = {"front": 1.0, "back": 0.8, "left": 0.8, "right": 0.8, "top": 1.05, "bottom": 0.6}[face]
                pts.append(np.stack(q, 1) @ R.T + T); cols.append(np.minimum(t[:, :3] * k, 255))
        pts, cols = np.concatenate(pts), np.concatenate(cols)
        for m, (yaw, pitch) in enumerate(views):
            q = pts @ (rot((pitch, 0, 0)) @ rot((0, yaw, 0))).T
            sx = (W / 2 - q[:, 0] * -Z).astype(int); sy = (H - 60 + (q[:, 1] - 24) * Z + 0).astype(int)
            order = np.argsort(-q[:, 2])
            img = np.full((H, W, 3), (58, 60, 70), np.uint8)
            ok = order[(0 <= sx[order]) & (sx[order] < W - 1) & (0 <= sy[order]) & (sy[order] < H - 1)]
            img[sy[ok], sx[ok]] = cols[ok]
            sheet.paste(Image.fromarray(img), (n * W, m * H))
    sheet.save(path)


if __name__ == "__main__":
    figs = {k: make() for k, make in LOOKS.items()}
    for k, f in figs.items():
        f.skin.save(os.path.join(TEX, "keeper_%s.png" % k))
        f.glow.save(os.path.join(TEX, "keeper_%s_glow.png" % k))
    java(figs)
    if "--preview" in sys.argv:
        only = [a for a in sys.argv[sys.argv.index("--preview") + 2:]]
        preview({k: f for k, f in figs.items() if not only or k in only}, sys.argv[sys.argv.index("--preview") + 1])
    print("wrote", len(figs), "keepers")