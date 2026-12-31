"""Zombie-survival outfits (0.188.0). Boxes and paint of our own; no real brand, badge or sign.
Run from the tools folder:  python make_outfits_survival.py
"""
from outfit_kit import *
from make_outfits_military import buttons, satchel

TAPE, DENIM, FLANNEL, FLANNEL2 = (176, 178, 182), (62, 80, 112), (150, 40, 36), (60, 30, 30)


def taped(base, rows=(), cols=(), faces_=("front", "back", "right", "left")):
    """Strips of grey tape, a little crooked."""
    def paint(f, x, y, w, h):
        if f in faces_ and (y in rows and rnd(x, 3) < 0.9 or x in cols and rnd(y, 4) < 0.9):
            return mul(TAPE, SHADOW[f] * (0.9 + 0.15 * rnd(x, y, 5)))
        return base(f, x, y, w, h)
    return paint


def plaid(a, b, seed=0):
    return lambda f, x, y, w, h: mul(mix(a, b, 0.6 if x % 4 == 0 or y % 4 == 0 else 0) if not (x % 4 == 0 and y % 4 == 0) else b, SHADOW[f] * (0.95 + 0.08 * rnd(x, y, seed)))


def jeans(seed=0):
    return grime(lambda f, x, y, w, h: mul(DENIM, SHADOW[f] * (0.9 + 0.15 * rnd(x, y, seed)) * (1.1 if y in (5, 6) and x in (1, 2) else 1)), MUD, 0.3, seed + 1)


# ------------------------------------------------------------------ the Riot Scavenger

def riot():
    o = Outfit("riot")
    HOOD, PLATE, VISOR = (90, 92, 96), (34, 36, 40), (40, 52, 60)
    hoodie = grime(cloth(HOOD, 0.14, 1), MUD, 0.3, 2)
    shirt(o, hoodie)
    sleeves(o, hoodie, length=10)
    gloves(o, rough((30, 30, 30), 0.1, 3), at=9)
    trousers(o, jeans(4))
    boots(o, rough((40, 36, 32), 0.15, 5), top=9)
    # Riot plates over it, held with tape.
    plate = lambda seed: lambda f, x, y, w, h: mul(mix(PLATE, (70, 72, 78), 0.4 if (x + y + seed) % 5 == 0 else 0), SHADOW[f] * (1.1 if y == 0 else 1.0))
    vest(o, taped(plate(6), rows=(7,), cols=(), faces_=("front", "back")), length=8, grow=(0.75, 0.3, 0.85))
    def pad(p, x, w):
        o.cube(p, x - 0.5, -2.5, -2, w + 1, 4, 4, (0.45, 0.2, 0.55), taped(plate(7), rows=(2,), faces_=("right", "front", "back")))
        o.cube(p, x, 4, -2, w, 4, 4, (0.6, 0, 0.6), lambda f, i, j, a, b: None if f in ("up", "down") else taped(plate(8), rows=(1,))(f, i, j, a, b))
    o.arms(pad, when=["!chest"])
    o.pair("leg", lambda p: o.cube(p, -2, 4, -2.5, 4, 5, 1, (0.4, 0, 0.3), taped(plate(9), rows=(3,), faces_=("front",))), when=["!legs"])
    # The helmet, a visor cracked across, the hood of the hoodie out under it at the back.
    def helm(f, x, y, w, h):
        if f == "down":
            return None
        if f == "front" and y >= 2:
            crack = abs((x - 1) * 0.8 - (y - 2)) < 0.6 or (x, y) in ((5, 4), (6, 5), (6, 3))
            return (200, 210, 214) if crack else mul(VISOR, 0.9 + 0.2 * (y == 2))
        return plate(10)(f, x, y, w, h)
    head(o, helm, grow=0.9)
    o.cube(o.piece("body", when=["!chest"]), -3, -0.5, 1.6, 6, 3, 1, (0.3, 0, 0.3), lambda f, x, y, w, h: hoodie(f, x, y, w, h))
    o.save()


# ------------------------------------------------------------------ the Hazmat Survivor

def hazmat():
    o = Outfit("hazmat")
    SUIT, SUIT2, MASK = (222, 190, 40), (180, 150, 30), (44, 46, 48)
    suit = lambda seed: grime(lambda f, x, y, w, h: mul(mix(SUIT, SUIT2, 0.4 * rnd(x, y // 2, seed)), SHADOW[f]), MUD, 0.3, seed + 1)
    rips = lambda base, seed: lambda f, x, y, w, h: None if f != "up" and rnd(x // 2, y // 2, seed) > 0.93 else base(f, x, y, w, h)
    shirt(o, taped(rips(suit(1), 2), rows=(9,), cols=(3, 4), faces_=("front", "back")))
    sleeves(o, taped(rips(suit(3), 4), rows=(9,)), length=10)
    gloves(o, rough((40, 44, 40), 0.1, 5), at=10)
    trousers(o, taped(rips(suit(6), 7), rows=(10,)))
    boots(o, rough((50, 56, 50), 0.1, 8), top=10)
    # The hood of the suit, the face open, and the respirator over the mouth.
    head(o, open_face(suit(9), None, top=2), grow=0.9)
    p = o.piece("head", (0, -2.0, -4.6), (0, 0, 0), when=ON_HEAD)
    o.cube(p, -3, -1.5, -1, 6, 3, 1, (0.2, 0.2, 0.2), lambda f, x, y, w, h: mul(MASK, SHADOW[f] * (1.1 if y == 0 else 0.95)))
    for s in (-1, 1):
        o.cube(p, -3.8 if s < 0 else 1.8, -0.5, -3, 2, 2, 2, 0.1, lambda f, x, y, w, h: mul((120, 120, 110), 1.1 if f == "front" else 0.8) if (x + y) % 2 or f != "front" else (30, 30, 30))
    o.cube(o.piece("head", when=ON_HEAD), -4, -4, -4, 8, 1, 8, (0.95, 0, 0.95), lambda f, x, y, w, h: None if f in ("up", "down") or f == "front" and 1 <= x <= 6 else mul(MASK, 0.9))
    o.save()


# ------------------------------------------------------------------ Bitten

def bitten():
    o = Outfit("bitten")
    VEIN, SICK, BANDAGE = (70, 120, 52), (196, 186, 150), (220, 212, 190)
    flannel = grime(plaid(FLANNEL, FLANNEL2, 1), MUD, 0.25, 2)
    shirt(o, splash(flannel, OLD_BLOOD, 0.06, 3))
    sleeves(o, flannel, length=5)
    trousers(o, jeans(4))
    boots(o, rough((110, 80, 52), 0.15, 5), top=10)
    # The bite on the left forearm, under a bandage that is soaking through.
    def wrap(f, x, y, w, h):
        if f in ("up", "down"):
            return None
        seep = f in ("front", "left") and 1 <= y <= 3 and rnd(x, y, 6) < 0.7
        return mul(mix(BANDAGE, OLD_BLOOD, 0.75 if seep else 0.1 * ((x + y) % 2)), SHADOW[f])
    for build, x, w in (("wide", -1, 4), ("slim", -1, 3)):
        o.cube(o.piece("left_arm", build=build), x, 5, -2, w, 5, 4, 0.36, wrap)
    # Green veins up the neck and over the jaw, and on the arms.
    vein = lambda f, x, y, w, h: mul(VEIN, SHADOW[f] * (0.9 + 0.2 * rnd(x, y, 7)))
    def neck_veins(f, x, y, w, h):
        if f in ("up", "down"):
            return None
        if f == "front":
            on = y == 7 and x in (0, 1, 6, 7) or y == 6 and x in (0, 7)
        else:
            on = y >= 4 and (x + (7 - y)) % 3 == 0 and rnd(x, y, 8) < 0.85
        return vein(f, x, y, w, h) if on else None
    head(o, neck_veins, grow=0.03, when=["!head"])
    o.arms(lambda p, x, w: o.cube(p, x, 2, -2, w, 3, 4, 0.34, lambda f, i, j, a, b: vein(f, i, j, a, b) if f in ("front", "left") and (i + j) % 3 == 0 else None))
    o.save()


# ------------------------------------------------------------------ the Garbage Plate

def garbage():
    o = Outfit("garbage")
    YEL, BLUE_, LID, CHROME = (230, 186, 40), (40, 80, 150), (140, 144, 150), (196, 200, 206)
    shirt(o, grime(plain((70, 76, 62)), MUD, 0.3, 1))
    sleeves(o, grime(plain((70, 76, 62)), MUD, 0.3, 2), length=10)
    gloves(o, rough((110, 84, 56), 0.15, 3), at=9)
    trousers(o, jeans(4))
    boots(o, rough((54, 42, 32), 0.15, 5), top=8)
    # A hubcap on the chest, strapped on with belts.
    shirt(o, strap(strap(NONE, (60, 40, 28), 1), (60, 40, 28), 1, True), grow=0.5)
    def hubcap(f, x, y, w, h):
        if f not in ("front",):
            return mul(CHROME, 0.6) if f != "back" else None
        r = ((x - 2.5) ** 2 + (y - 2.5) ** 2) ** 0.5
        if r > 3.1:
            return None
        return mul(CHROME, 1.15) if r < 0.8 else (60, 60, 64) if 1.6 < r < 2.2 and (x + y) % 2 else mul(CHROME, 0.95 + 0.1 * rnd(x, y, 6))
    thing(o, "body", (0, 4.5, -2.9), (0, 0, 0.1), [(-3, -3, -1, 6, 6, 1, 0, hubcap)], when=["!chest"])
    # A trash-can lid on the left shoulder.
    def lid(f, x, y, w, h):
        if f in ("up", "down"):
            r = ((x - 2.5) ** 2 + (y - 2.5) ** 2) ** 0.5
            return None if r > 3.1 else mul(LID, (1.1 if f == "up" else 0.7) * (0.85 if int(r) % 2 else 1.0) * (0.95 + 0.1 * rnd(x, y, 7)))
        return mul(LID, 0.7)
    def lid_on(p, w):
        o.cube(p, -3, 0, -3, 6, 1, 6, (0.3, 0, 0.3), lid)
        o.cube(p, -1, -1, -0.5, 2, 1, 1, 0, solid(mul(LID, 0.8)))
    on_arm(o, "left", lid_on, (0.6, -3.2, 0), (0, 0, 0.35),
           when=["!chest"], third=True)
    # Road-sign plates on the shins and the right forearm: a yellow warning diamond, a blue panel.
    def diamond(f, x, y, w, h):
        if f != "front":
            return mul((150, 150, 150), 0.7) if f != "back" else (120, 120, 120)
        d = abs(x - 1.5) + abs(y - 2)
        return None if d > 2.6 else (20, 20, 20) if d > 1.9 or (x in (1, 2) and y in (1, 2)) else YEL
    o.pair("leg", lambda p: o.cube(p, -2, 3, -2.8, 4, 5, 1, (0.2, 0, 0), diamond), when=["!legs"])
    on_arm(o, "right", lambda p, w: o.cube(p, -2, 0, -2.4, 4, 4, 1, (0.4, 0, 0), lambda f, x, y, w_, h: (240, 240, 240) if f == "front" and (y == 0 or y == h - 1 or x in (0, w_ - 1)) else
                                                  mul(BLUE_, SHADOW[f]) if f != "back" else (120, 120, 120)), (0, 5, 0), (0, 0, 0), third=True)
    o.save()


# ------------------------------------------------------------------ the Last Paramedic

def paramedic():
    o = Outfit("paramedic")
    VIS, REFL, NAVY = (200, 220, 40), (210, 214, 220), (36, 44, 66)
    vis = lambda seed: band(splash(grime(cloth(VIS, 0.1, seed), MUD, 0.35, seed + 1), OLD_BLOOD, 0.07, seed + 2), (7, 8), REFL)
    shirt(o, plain(NAVY, 0.1, 1))
    vest(o, torn(cut(vis(2), lambda f, x, y, w, h: f == "front" and x in (3, 4)), 3, 1, 0.4), length=12, grow=(0.6, 0.3, 0.75))
    sleeves(o, torn(band(cloth(VIS, 0.1, 4), (6,), REFL), 5, 2, 0.6), length=9)
    gloves(o, solid((96, 120, 180)), at=10, grow=0.34)
    trousers(o, plain(NAVY, 0.1, 6))
    boots(o, rough((28, 28, 30), 0.1, 7), top=9)
    # The stethoscope round the neck.
    steth = lambda f, x, y, w, h: mul((40, 40, 44), SHADOW[f])
    o.cube(o.piece("body", when=["!chest"]), -4, -0.8, -2, 8, 1, 4, (0.95, 0, 0.95), lambda f, x, y, w, h: None if f in ("up", "down") or f == "front" and 2 <= x <= 5 else steth(f, x, y, w, h))
    for s in (-1, 1):
        thing(o, "body", (s * 2.6, -0.2, -3.3), (0, 0, -s * 0.12), [(-0.5, 0, -0.5, 1, 5, 1, -0.2, steth)], when=["!chest"])
    thing(o, "body", (-2.2, 4.8, -3.4), (0, 0, 0), [(-1, 0, -0.5, 2, 2, 1, 0, solid((186, 190, 196)))], when=["!chest"])
    # The radio on the left shoulder.
    thing(o, "body", (2.6, 1.2, -3.2), (0, 0, 0.05), [(-1, 0, -1, 2, 3, 1, 0.1, lambda f, x, y, w, h: (120, 30, 30) if f == "front" and (x, y) == (0, 0) else rough((30, 30, 32), 0.1, 8)(f, x, y, w, h)),
                                                    (0.3, -2.5, -0.8, 1, 3, 1, (-0.35, 0, -0.35), solid((30, 30, 32)))], when=["!chest"])
    o.save()


# ------------------------------------------------------------------ the Mall Cop

def mallcop():
    o = Outfit("mallcop")
    SHIRT, NAVY, VEST_, BADGE = (150, 170, 196), (34, 40, 60), (30, 32, 36), (196, 172, 90)
    shirt(o, band(buttons(cloth(SHIRT, 0.08, 1), (3,), (2, 4, 6), (230, 230, 230)), (9, 10), (20, 20, 22)))
    sleeves(o, cloth(SHIRT, 0.08, 2), length=5)
    trousers(o, plain(NAVY, 0.1, 3))
    boots(o, rough((20, 20, 22), 0.1, 4), top=10)
    vest(o, patch(pixels(cloth(VEST_, 0.1, 5), "front", {(5, 1), (6, 1)}, BADGE), 1, 2, 3, 3, (210, 210, 210), "front", None), length=9, grow=(0.65, 0.3, 0.75))
    # A flashlight at the belt, dented; a ring of keys.
    thing(o, "body", (-3.4, 9.4, -2.8), (0, 0, 0.15), [(-1, 0, -1, 2, 5, 2, (-0.1, 0, -0.1), lambda f, x, y, w, h: mul((60, 62, 66), SHADOW[f] * (0.7 if (x, y) == (1, 2) else 1.0))),
                                                     (-1, -0.8, -1, 2, 1, 2, 0.1, lambda f, x, y, w, h: (240, 230, 170) if f == "up" else (70, 70, 74))], when=["!legs"], move="hang")
    thing(o, "body", (2.8, 9.8, -2.7), (0, 0, 0), [(-1, 0, -0.5, 2, 2, 1, (0, 0, -0.3), lambda f, x, y, w, h: mul(BADGE if (x + y) % 2 else (170, 170, 176), SHADOW[f]) if x == 0 or y == 1 else None),
                                                 (-1.2, 1.5, -0.6, 1, 2, 1, (-0.3, 0, -0.3), solid((176, 176, 180))), (0.2, 1.6, -0.6, 1, 2, 1, (-0.3, 0, -0.3), solid(BADGE))], when=["!legs"], move="hang")
    o.save()


# ------------------------------------------------------------------ the Prepper

def prepper():
    o = Outfit("prepper")
    PACK, ROLL, CANTEEN = (86, 96, 62), (122, 50, 40), (100, 110, 80)
    cam = lambda seed: grime(camo([(92, 98, 62), (66, 72, 46), (118, 106, 74), (48, 46, 36)], seed), MUD, 0.2, seed + 1)
    shirt(o, cam(1))
    sleeves(o, cam(2), length=10)
    gloves(o, lambda f, x, y, w, h: None if f != "down" and y >= 2 and f != "back" else rough((70, 60, 44), 0.15, 3)(f, x, y, w, h), at=9)
    trousers(o, cam(4))
    boots(o, rough((80, 60, 40), 0.15, 5), top=8)
    shirt(o, over(only(solid((60, 56, 40)), lambda f, x, y, w, h: f in ("front", "back") and x in (1, 6) or f == "up" and x in (1, 6)), NONE), grow=0.5)
    # The big pack, a bedroll on top, a crank radio on its side.
    pack = lambda seed: lambda f, x, y, w, h: mul(PACK, SHADOW[f] * (0.8 if y in (3,) or x in (0, w - 1) and f == "back" else 1.0) * (0.95 + 0.08 * rnd(x, y, seed)))
    p = thing(o, "body", (0, 1.0, 2.2), (0.05, 0, 0), [(-3.5, 0, 0, 7, 9, 4, 0, pack(6)), (-2.5, 5, 4, 5, 3, 1, 0, pack(7))], when=["!cape"])
    o.cube(p, -4.5, -2.6, 0.5, 9, 3, 3, 0, lambda f, x, y, w, h: mul(ROLL, SHADOW[f] * (0.75 if f in ("right", "left") and (x + y) % 3 == 0 or f not in ("right", "left") and x % 3 == 0 else 1.0)))
    o.cube(p, 3.5, 2, 1, 2, 3, 2, 0, lambda f, x, y, w, h: (220, 200, 40) if f == "right" and y == 0 else rough((180, 70, 30), 0.15, 8)(f, x, y, w, h))
    # A canteen at the hip.
    thing(o, "body", (3.6, 9.2, 0.4), (0, 0, -0.1), [(-1, 0, -1.5, 2, 4, 3, 0, rough(CANTEEN, 0.15, 9)), (-0.5, -0.8, -0.5, 1, 1, 1, 0, solid((40, 40, 40)))], when=["!legs"], move="hang")
    o.save()


# ------------------------------------------------------------------ the Walking Dead

def walker():
    o = Outfit("walker")
    ROT, ROT2, BRUISE_, BONE_, DARK = (120, 140, 96), (92, 104, 70), (90, 70, 84), (220, 210, 184), (40, 20, 20)
    rot = lambda seed: lambda f, x, y, w, h: mul(mix(ROT, ROT2 if rnd(x, y, seed) > 0.4 else BRUISE_, 0.6 * rnd(x // 2, y // 2, seed + 1)), SHADOW[f])
    shirt_c = grime(splash(cloth((140, 120, 96), 0.15, 1), OLD_BLOOD, 0.14, 2), MUD, 0.5, 3)
    # The ribs show through a hole torn in the shirt and the skin.
    RIBS = ["........",
            "........",
            "..r..r..",
            ".rRr.Rr.",
            ".r.r.r..",
            ".rRr.Rr.",
            ".r.r..r.",
            "..rr.r..",
            "........"]
    def chest(f, x, y, w, h):
        if f == "front" and y < len(RIBS) and RIBS[y][x] != ".":
            return BONE_ if RIBS[y][x] == "R" else DARK if (x + y) % 2 else (110, 30, 26)
        return torn(shirt_c, 4, 3, 0.6)(f, x, y, w, h)
    shirt(o, chest)
    # Where the shirt is torn at the bottom, the rotten skin shows.
    o.cube(o.piece("body"), -4, 0, -2, 8, 12, 4, 0.2, lambda f, x, y, w, h: rot(5)(f, x, y, w, h) if f not in ("up", "down") and y >= 9 else None)
    sleeves(o, torn(shirt_c, 6, 3, 0.7), length=6)
    o.arms(lambda p, x, w: o.cube(p, x, 4, -2, w, 8, 4, 0.33, lambda f, i, j, a, b: None if f == "up" else mul(BONE_, SHADOW[f]) if f == "front" and j == 4 and i == 1 else rot(7)(f, i, j, a, b)))
    trousers(o, torn(splash(jeans(8), OLD_BLOOD, 0.1, 9), 10, 3, 0.6), length=10)
    o.pair("leg", lambda p: o.cube(p, -2, 9, -2, 4, 3, 4, 0.31, lambda f, x, y, w, h: None if f == "up" else rot(11)(f, x, y, w, h)), when=["!feet"])
    # Rot over the face, all but the eyes: a cheek torn to the teeth.
    def face(f, x, y, w, h):
        if f == "front":
            if y in (3, 4) and x in (1, 2, 5, 6):
                return None
            if y == 6 and 4 <= x <= 6:
                return BONE_ if x % 2 else DARK
            return rot(12)(f, x, y, w, h) if rnd(x, y, 13) < 0.7 else None
        return rot(14)(f, x, y, w, h) if f in ("right", "left") and rnd(x, y, 15) < 0.5 else None
    head(o, face, grow=0.04, when=["!head"])
    o.save()


ALL = (riot, hazmat, bitten, garbage, paramedic, mallcop, prepper, walker)

if __name__ == "__main__":
    for make in ALL:
        make()
