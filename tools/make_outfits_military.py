"""Military outfits (0.188.0): no real army's insignia, badges or flags. Boxes and paint of our own.
Run from the tools folder:  python make_outfits_military.py
"""
from outfit_kit import *

OLIVE, KHAKI, DRAB, BROWN, WEB = (96, 98, 60), (150, 132, 92), (112, 102, 70), (96, 66, 42), (124, 116, 78)


def buttons(base, cols, rows, c=BRASS):
    return lambda f, x, y, w, h: mul(c, SHADOW[f]) if f == "front" and x in cols and y in rows else base(f, x, y, w, h)


def puttee(base_c, seed=0):
    """Cloth wound round the shin: bands that slope."""
    return lambda f, x, y, w, h: mul(base_c, SHADOW[f] * (0.82 if (y + x // 2 + seed) % 3 == 0 else 1.0) * (0.95 + 0.08 * rnd(x, y, seed)))


def helmet_dome(o, paint, brim=None, when=ON_HEAD, height=3, width=9, y=-8.4, rot=(0, 0, 0)):
    """A helmet that sits on top of the head: a dome, and a brim round it if brim gives (w, paint)."""
    p = o.piece("head", (0, y, 0), rot, when=list(when))
    o.cube(p, -width / 2, -height, -width / 2, width, height, width, 0.0, paint)
    o.cube(p, -(width - 2) / 2, -height - 1, -(width - 2) / 2, width - 2, 1, width - 2, 0.0, paint)
    if brim:
        bw, bp = brim
        o.cube(p, -bw / 2, -0.4, -bw / 2, bw, 1, bw, (0, -0.2, 0), bp)
    return p


def satchel(o, at, rot, c, when=("!legs",), strap=True):
    p = thing(o, "body", at, rot, [(-2, 0, -1.5, 4, 4, 3, 0, lambda f, x, y, w, h: mul(c, SHADOW[f] * (1.1 if y == 0 and f != "down" else 0.95 + 0.08 * rnd(x, y)))),
                                   (-2, -0.6, -1.6, 4, 2, 1, (0.05, 0, 0.1), lambda f, x, y, w, h: mul(c, 0.8)), (-0.5, 1.6, -1.8, 1, 1, 1, -0.2, solid(BRASS))],
              when=list(when), move="hang")
    return p


def goggles(o, y=-8.6, z=-3.2, when=ON_HEAD, rot=(-0.3, 0, 0), strap=(56, 48, 40), glass=(120, 150, 150)):
    p = o.piece("head", (0, y, z), rot, when=list(when))
    for x in (-3.5, 0.5):
        o.cube(p, x, -1, -1, 3, 2, 2, 0.05, lambda f, i, j, a, b: mul(glass, 1.2 if (i, j) == (0, 0) else 0.9) if f == "front" else mul((90, 84, 70), SHADOW[f]))
    o.cube(p, -0.5, -0.5, -0.7, 1, 1, 1, 0, solid((90, 84, 70)))
    o.cube(o.piece("head", when=list(when)), -4, y + 0.5 - 1, -4, 8, 1, 8, (0.85, 0, 0.85), lambda f, x, yy, w, h: None if f in ("up", "down") or f == "front" else mul(strap, SHADOW[f]))
    return p


# ------------------------------------------------------------------ the Trench Coat Rifleman

def rifleman():
    o = Outfit("rifleman")
    COAT = (110, 104, 70)
    coat = lambda seed: grime(cloth(COAT, 0.14, seed), MUD, 0.35, seed + 1)
    body = band(buttons(coat(1), (2, 5), (2, 4, 6, 8)), (9, 10), BROWN)
    shirt(o, lambda f, x, y, w, h: mul(COAT, 1.1) if f == "front" and y < 2 and 3 <= x <= 4 else body(f, x, y, w, h))
    o.cube(o.piece("body", when=["!chest"]), -4, -0.8, -2, 8, 2, 4, (0.7, 0, 0.75), lambda f, x, y, w, h: None if f in ("up", "down") or f == "front" and 2 <= x <= 5 else coat(2)(f, x, y, w, h))
    sleeves(o, band(coat(3), (8,), mul(COAT, 0.8)), length=10)
    tails(o, torn(lambda f, x, y, w, h: mix(coat(4)(f, x, y, w, h), MUD, max(0, (y - 5) / 8)) if f != "up" else None, 4, 1, 0.4), length=8)
    trousers(o, coat(5))
    o.pair("leg", lambda p: o.cube(p, -2, 5, -2, 4, 6, 4, 0.42, lambda f, x, y, w, h: None if f == "up" else grime(puttee((104, 96, 66)), MUD, 0.4, 6)(f, x, y, w, h)), when=["!feet"])
    boots(o, rough((64, 46, 30), 0.15, 7), top=10)
    # The Brodie-shaped helmet: a shallow dish with a wide brim.
    tin = lambda seed: lambda f, x, y, w, h: mul(mix((92, 96, 68), MUD, 0.3 * rnd(x, y, seed)), SHADOW[f])
    helmet_dome(o, tin(8), (14, tin(9)), height=2, width=9, y=-8.3, rot=(-0.08, 0, 0))
    o.cube(o.piece("head", when=ON_HEAD), -4, -2, -4, 8, 1, 8, (0.6, 0, 0.6), lambda f, x, y, w, h: mul(BROWN, 0.9) if f in ("right", "left") and x in (3, 4) else None)
    # The gas-mask bag at the left hip, its strap over the right shoulder.
    satchel(o, (3.2, 9.0, -2.6), (0, 0, 0), (130, 120, 86))
    shirt(o, strap(NONE, (90, 84, 60), 1, True), grow=0.47)
    o.save()


# ------------------------------------------------------------------ the Night Raider

def raider():
    o = Outfit("raider")
    BLACK_, DARK, GREEN = (34, 36, 38), (48, 50, 52), (50, 64, 44)
    fat = lambda seed: grime(camo([BLACK_, DARK, (40, 46, 40)], seed), (60, 56, 46), 0.2, seed + 1)
    shirt(o, band(strap(fat(1), (58, 54, 44), 1), (9,), (30, 30, 30)))
    sleeves(o, fat(2), length=10)
    gloves(o, lambda f, x, y, w, h: None if f != "down" and y >= 2 and f == "front" else rough((28, 28, 28), 0.1, 3)(f, x, y, w, h), at=9)
    trousers(o, fat(4))
    boots(o, rough((26, 24, 24), 0.12, 5), top=8)
    # Face paint: black and green across the face.
    head(o, lambda f, x, y, w, h: ((20, 22, 20) if (x + y) % 4 < 2 else mul(GREEN, 0.9)) if f == "front" and (y in (3, 5, 6) and (x + y) % 3 != 0 or y == 4 and x in (0, 3, 4, 7)) else
         (20, 22, 20) if f in ("right", "left") and y in (5, 6) and x > 4 else None, grow=0.02, when=["!head"])
    # The watch cap, rolled.
    knit = lambda f, x, y, w, h: mul((36, 38, 40), SHADOW[f] * (1.08 if x % 2 else 0.9))
    head(o, lambda f, x, y, w, h: None if f == "down" or f != "up" and y > 2 else mul(knit(f, x, y, w, h), 1.2 if y == 2 else 1.0), grow=0.65)
    # The knife, upside down on the chest webbing.
    thing(o, "body", (-1.8, 2.0, -2.7), (0, 0, 0.25), [(-1, 0, -0.5, 2, 4, 1, (0.1, 0, 0), rough((40, 38, 34), 0.15, 6)),
                                                       (-0.5, 4, -0.5, 1, 2, 1, (0, 0, 0.05), rough((30, 28, 26), 0.2, 7)),
                                                       (-1, 3.6, -0.7, 2, 1, 1, (0.1, -0.2, 0), solid((110, 110, 110)))], when=["!chest"])
    o.save()


# ------------------------------------------------------------------ the Sapper

def sapper():
    o = Outfit("sapper")
    PAD, PLATE, WIRE = (92, 96, 74), (82, 84, 76), (150, 120, 70)
    shirt(o, grime(plain(OLIVE), MUD, 0.3, 1))
    sleeves(o, grime(plain(OLIVE), MUD, 0.3, 2), length=10)
    gloves(o, rough((120, 96, 66), 0.2, 3), at=9)
    trousers(o, grime(plain(DRAB), MUD, 0.4, 4))
    boots(o, rough((60, 44, 30), 0.15, 5), top=8)
    # The blast apron: padded panels, quilted, from the collar to the knees.
    quilt = lambda seed: lambda f, x, y, w, h: mul(PAD, SHADOW[f] * (0.78 if y % 3 == 2 or x % 4 == 0 else 1.0) * (0.96 + 0.08 * rnd(x, y, seed)))
    vest(o, quilt(6), length=11, grow=(0.8, 0.3, 0.95))
    thing(o, "body", (0, 10.6, -2.95), (0, 0, 0), [(-3.5, 0, -1, 7, 7, 1, (0.1, 0, 0), quilt(7))], when=["!legs"], move="front")
    # The padded collar.
    o.cube(o.piece("body", when=["!chest"]), -4, -1.6, -2, 8, 3, 4, (1.2, 0, 1.3), lambda f, x, y, w, h: None if f == "down" or f == "up" and 1 <= x <= 6 and 1 <= y <= 2 else
           mul(PAD, SHADOW[f] * (0.85 if x % 2 else 1.05)))
    # Tools at the belt: wire cutters, a mallet; a coil of wire over the shoulder.
    shirt(o, band(NONE, (9,), (70, 54, 36)), grow=0.9, when=["!chest"])
    thing(o, "body", (-3.0, 10.0, -3.4), (0, 0, 0.3), [(-0.5, 0, -0.5, 1, 4, 1, 0, solid((150, 30, 26))), (-0.5, 4, -0.5, 1, 2, 1, 0.05, rough((140, 140, 146), 0.2, 8))], when=["!legs"], move="hang")
    thing(o, "body", (3.2, 10.0, -3.2), (0, 0, -0.2), [(-0.5, 0, -0.5, 1, 5, 1, -0.1, rough((120, 90, 56), 0.2, 9)), (-1.5, 4, -1, 3, 2, 2, 0, rough((90, 92, 96), 0.2, 10))], when=["!legs"], move="hang")
    def coil(f, x, y, w, h):
        return mul(WIRE, SHADOW[f] * (1.15 if (x + y) % 2 else 0.8)) if not (1 <= x <= w - 2 and 1 <= y <= h - 2 and f in ("front", "back")) else None
    thing(o, "body", (-4.6, 1.0, 0), (0, 0, -0.35), [(-0.5, -1, -3, 1, 6, 6, (0.2, 0, 0), lambda f, x, y, w, h: coil(f, x, y, w, h) if f in ("right", "left", "up", "down") else mul(WIRE, 0.8))],
          when=["!chest"])
    o.save()


# ------------------------------------------------------------------ the Field Medic

def medic():
    o = Outfit("medic")
    SMOCK, POUCH = (214, 208, 190), (132, 124, 90)
    shirt(o, grime(plain(OLIVE), MUD, 0.3, 1))
    sleeves(o, grime(plain(OLIVE), MUD, 0.3, 2), length=10)
    # The armband on the left arm: white, a red cross.
    for build, x, w in (("wide", -1, 4), ("slim", -1, 3)):
        p = o.piece("left_arm", build=build)
        cross = {(1, 1), (0, 1), (2, 1), (1, 0), (1, 2)}
        o.cube(p, x, 1, -2, w, 3, 4, 0.5, lambda f, i, j, a, b: None if f in ("up", "down") else (186, 30, 30) if f == "left" and (i - (a // 2 - 1), j) in cross else mul(WHITE, SHADOW[f]))
    # The smock over the fatigues, bloodied.
    smock = splash(drips(grime(plain(SMOCK), MUD, 0.25, 3), OLD_BLOOD, 4, 4, 3), BLOOD, 0.14, 5, low=0.3)
    vest(o, cut(smock, lambda f, x, y, w, h: f == "front" and y < 3 and 2 <= x <= 5), length=12, grow=(0.6, 0.3, 0.7))
    skirt(o, splash(plain(SMOCK), BLOOD, 0.14, 6, low=0.3), length=5, grow=(0.65, 0, -0.2))
    trousers(o, grime(plain(DRAB), MUD, 0.4, 7))
    boots(o, rough((64, 46, 30), 0.15, 8), top=8)
    # Bandage pouches on the belt.
    for n, x in enumerate((-3.2, -1.0, 2.8)):
        thing(o, "body", (x, 9.0, -3.3), (0, 0, 0), [(-1, 0, -0.6, 2, 3, 1, (0.1, 0, 0.1), lambda f, i, j, a, b: mul(POUCH, SHADOW[f] * (1.1 if j == 0 else 0.95))),
                                                    (-0.5, 0.8, -1.0, 1, 1, 1, -0.25, solid(WHITE))], when=["!legs"])
    o.save()


# ------------------------------------------------------------------ the Mountain Ranger

def ranger():
    o = Outfit("ranger")
    PARKA, FUR, FUR2, ROPE = (196, 200, 196), (176, 156, 124), (226, 214, 190), (186, 60, 40)
    parka = lambda seed: grime(cloth(PARKA, 0.12, seed), (140, 146, 150), 0.25, seed + 1)
    trim = fur(FUR, FUR2, 3)
    shirt(o, band(stitches(parka(1), cols=(3,), c=(150, 154, 156)), (9,), (90, 90, 96)))
    sleeves(o, parka(2), length=10)
    cuffs(o, trim, at=8, rows=2)
    gloves(o, rough((70, 60, 54), 0.15, 4), at=10)
    tails(o, parka(5), length=4, front=True, back=True)
    trousers(o, plain((78, 82, 90)))
    boots(o, over(only(trim, lambda f, x, y, w, h: y == 0), rough((76, 56, 40), 0.15, 6)), top=7)
    # The hood, fur round the face.
    head(o, open_face(parka(7), None), grow=0.85)
    o.cube(o.piece("head", when=ON_HEAD), -4, -8, -4, 8, 8, 1, (1.3, 1.1, 0.5), lambda f, x, y, w, h: None if f in ("up", "down") or f in ("front", "back") and 1 <= x <= 6 and y >= 2 else trim(f, x, y, w, h))
    goggles(o, y=-7.8, z=-5.0, rot=(-0.45, 0, 0), glass=(110, 150, 180))
    # A coil of rope over the shoulder.
    def coil(f, x, y, w, h):
        return mul(ROPE, SHADOW[f] * (1.1 if (x + y) % 2 else 0.85)) if not (1 <= x <= w - 2 and 1 <= y <= h - 2 and f in ("right", "left")) else None
    thing(o, "body", (0, 5.5, 0), (0, 0, 0.75), [(-6, -1, -3, 12, 2, 6, (0.3, 0.2, 0.3), lambda f, x, y, w, h: None if f in ("up", "down") and 1 <= x <= w - 2 and 1 <= y <= h - 2 else coil(f, x, y, w, h))],
          when=["!chest"])
    o.save()


# ------------------------------------------------------------------ the Paratrooper

def paratrooper():
    o = Outfit("paratrooper")
    JUMP, HARNESS = (126, 118, 84), (88, 82, 60)
    jump = lambda seed: grime(cloth(JUMP, 0.14, seed), MUD, 0.25, seed + 1)
    harness = lambda base: strap(strap(band(base, (9, 10), HARNESS), HARNESS, 1, False), HARNESS, 1, True)
    shirt(o, harness(patch(jump(1), 1, 6, 3, 8, mul(JUMP, 0.9))))
    sleeves(o, patch(jump(2), 0, 5, 3, 7, mul(JUMP, 0.88), "right"), length=10)
    trousers(o, patch(jump(3), 0, 3, 3, 6, mul(JUMP, 0.88), "right"))
    # Leg straps of the harness.
    o.pair("leg", lambda p: o.cube(p, -2, 1, -2, 4, 1, 4, 0.4, lambda f, x, y, w, h: None if f in ("up", "down") else mul(HARNESS, SHADOW[f])))
    # Tall laced jump boots.
    boots(o, lambda f, x, y, w, h: mul((180, 170, 150), 1.0) if f == "front" and y % 2 == 0 and x in (1, 2) and y < 5 else rough((112, 72, 42), 0.12, 4)(f, x, y, w, h), top=5)
    # The padded helmet, the chin strap undone and swinging.
    tin = rough((86, 92, 66), 0.12, 5)
    helmet_dome(o, tin, (10, tin), height=2, width=9, y=-7.6)
    o.cube(o.piece("head", when=ON_HEAD), -4, -8, -4, 8, 3, 8, (0.85, 0.3, 0.85), lambda f, x, y, w, h: None if f in ("down",) or f == "front" and y > 0 else tin(f, x, y, w, h))
    for s in (-1, 1):
        thing(o, "head", (s * 4.7, -5.2, -0.5), (0, 0, s * 0.1), [(-0.5, 0, -0.5, 1, 5, 1, (0, 0, -0.3), solid(BROWN)), (-0.5, 4.6, -0.8, 1, 1, 1, -0.2, solid(BRASS))], when=ON_HEAD)
    o.save()


# ------------------------------------------------------------------ the Tank Crewman

def tanker():
    o = Outfit("tanker")
    COVER, GREASE, LEATH = (70, 78, 62), (30, 28, 24), (70, 50, 34)
    cov = lambda seed: splash(grime(cloth(COVER, 0.14, seed), (40, 40, 34), 0.35, seed + 1), GREASE, 0.1, seed + 2)
    shirt(o, band(lambda f, x, y, w, h: mul((150, 150, 150), SHADOW[f]) if f == "front" and x == 3 and y < 9 else cov(1)(f, x, y, w, h), (9,), (44, 38, 30)))
    sleeves(o, cov(2), length=10)
    gloves(o, rough(LEATH, 0.15, 3), at=9)
    trousers(o, cov(4))
    boots(o, rough((40, 32, 26), 0.15, 5), top=9)
    # The padded leather crew helmet, ribs running front to back, flaps over the ears.
    def padded(f, x, y, w, h):
        if f == "down" or f == "front" and y >= 2:
            return None
        if f in ("right", "left") and y >= 2 and not (2 <= x <= 5):
            return None
        return mul(LEATH, SHADOW[f] * (1.15 if x % 2 == 0 and f in ("up", "front", "back") else 0.88))
    head(o, padded, grow=0.85)
    o.cube(o.piece("head", when=ON_HEAD), -0.5, -9.4, -4.5, 1, 1, 9, 0.1, rough((50, 36, 24), 0.2, 6))
    goggles(o, y=-8.6, z=-3.6, rot=(-0.55, 0, 0))
    o.save()


# ------------------------------------------------------------------ the Officer in Black

def officer():
    o = Outfit("officer")
    BLACK_, EDGE, PIPE, SILVER = (28, 28, 32), (52, 52, 60), (98, 30, 36), (170, 170, 178)
    coat = lambda seed: cloth(BLACK_, 0.1, seed)
    body = band(buttons(coat(1), (2, 5), (2, 4, 6, 8), SILVER), (9, 10), (18, 18, 20))
    shirt(o, lambda f, x, y, w, h: mul(EDGE, 1.2) if f == "front" and y < 3 and 3 <= x <= 4 else body(f, x, y, w, h))
    o.cube(o.piece("body", when=["!chest"]), -4, -0.8, -2, 8, 2, 4, (0.7, 0, 0.75), lambda f, x, y, w, h: None if f in ("up", "down") or f == "front" and 2 <= x <= 5 else mul(PIPE, 0.9) if y == 1 else coat(2)(f, x, y, w, h))
    sleeves(o, band(coat(3), (8,), PIPE), length=10)
    gloves(o, rough((20, 20, 22), 0.1, 4), at=9)
    tails(o, lambda f, x, y, w, h: None if f == "up" else coat(5)(f, x, y, w, h), length=11)
    trousers(o, coat(6))
    boots(o, lambda f, x, y, w, h: mul((70, 70, 80), SHADOW[f]) if f == "front" and (x, y) == (1, 1) else mul((16, 16, 18), SHADOW[f] * (0.95 + 0.1 * rnd(x, y))), top=4)
    # The peaked cap, black on black, a dark red band and no badge.
    p = o.piece("head", (0, -8.3, 0), (-0.05, 0, 0), when=ON_HEAD)
    o.cube(p, -4.5, -2, -4.5, 9, 2, 9, 0, lambda f, x, y, w, h: None if f == "down" else mul(PIPE, SHADOW[f]) if f != "up" and y == 1 else coat(7)(f, x, y, w, h))
    o.cube(p, -5, -3.2, -5.5, 10, 1, 10, (0, -0.1, 0), lambda f, x, y, w, h: mul(coat(8)(f, x, y, w, h), 1.15) if f == "up" else mul(EDGE, 0.8))
    o.cube(p, -4, -0.2, -7, 8, 1, 3, (0, -0.3, 0), lambda f, x, y, w, h: mul((14, 14, 16), 1.3 if f == "up" and y == 0 else 1.0))
    o.cube(p, -3.5, -1.2, -4.7, 7, 1, 1, (0, -0.35, -0.3), solid(SILVER))
    o.save()


ALL = (rifleman, raider, sapper, medic, ranger, paratrooper, tanker, officer)

if __name__ == "__main__":
    for make in ALL:
        make()
