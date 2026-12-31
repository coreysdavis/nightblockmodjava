"""Horror-hero homages (0.188.0): nods to the kinds of hero horror stories have, never a real character's name, face, logo
or exact costume. Boxes and paint of our own. Run from the tools folder:  python make_outfits_homage.py
"""
from outfit_kit import *
from make_outfits_military import buttons, satchel, helmet_dome
from make_outfits_survival import jeans, taped

WOOD, GUNMETAL, COPPER, GLASS = (110, 72, 44), (54, 56, 60), (196, 116, 64), (130, 220, 150)


def shotgun(o, at, rot, when=("!cape",), short=True):
    """A shotgun slung across the back."""
    n = 9 if short else 13
    return thing(o, "body", at, rot, [(-0.5, 0, -0.5, 1, n, 1, 0.05, rough(GUNMETAL, 0.12, 1)), (-1, n - 1, -0.6, 2, 2, 1, (0, 0, 0.05), rough(GUNMETAL, 0.1, 2)),
                                     (-1, n + 1, -0.7, 2, 4, 1, (0.1, 0, 0.1), rough(WOOD, 0.2, 3))], when=list(when))


def flashlight(o, at, when=("!legs",)):
    return thing(o, "body", at, (0, 0, 0.12), [(-1, 0, -1, 2, 4, 2, (-0.1, 0, -0.1), rough((40, 40, 44), 0.1, 4)),
                                              (-1, -0.8, -1, 2, 1, 2, 0.1, lambda f, x, y, w, h: (250, 240, 180) if f == "up" else (60, 60, 64))], when=list(when), move="hang")


# ------------------------------------------------------------------ the Final Girl

def finalgirl():
    o = Outfit("final_girl")
    TANK = (232, 230, 222)
    top = splash(drips(grime(plain(TANK, 0.06, 1), MUD, 0.2, 2), BLOOD, 3, 4, 0), BLOOD, 0.14, 4, low=0.2)
    shirt(o, lambda f, x, y, w, h: None if f == "front" and y == 0 and 2 <= x <= 5 else top(f, x, y, w, h))
    # Bare arms, blood up to the elbow.
    o.arms(lambda p, x, w: o.cube(p, x, 3, -2, w, 9, 4, 0.33, lambda f, i, j, a, b: None if f == "up" else mul(mix(BLOOD, OLD_BLOOD, rnd(i, j)), SHADOW[f]) if rnd(i // 2, j, 5, len(f)) < 0.18 + 0.3 * j / b else None))
    trousers(o, splash(torn(jeans(6), 7, 1, 0.3), OLD_BLOOD, 0.1, 8))
    boots(o, rough((220, 220, 220), 0.08, 9), top=10, toe=False)
    # The kitchen knife, held backhand: the blade runs up along the outside of the forearm.
    on_arm(o, "right", lambda p, w: [o.cube(p, -0.5, 0, -1, 1, 2, 2, 0.05, rough((30, 28, 26), 0.1, 10)),
                                     o.cube(p, -0.4, -5, -0.5, 1, 5, 1, (-0.2, 0, 0.1), lambda f, x, y, w_, h: mul(BLOOD, 0.9) if y > 2 and f in ("front", "right") else rough((200, 204, 210), 0.06, 11)(f, x, y, w_, h))],
           (-(2.2), 10.5, -0.2), (0, 0, 0), third=True)
    o.save()


# ------------------------------------------------------------------ the Warrant Officer

def warrant():
    o = Outfit("warrant")
    GREY, DARK = (128, 132, 132), (70, 74, 76)
    suit = lambda seed: grime(cloth(GREY, 0.1, seed), (60, 60, 56), 0.25, seed + 1)
    shirt(o, band(patch(lambda f, x, y, w, h: mul(DARK, SHADOW[f]) if f == "front" and x == 3 and 1 <= y <= 8 else suit(1)(f, x, y, w, h), 5, 2, 6, 3, (190, 140, 40), "front", None), (9,), (44, 44, 46)))
    sleeves(o, patch(suit(2), 1, 1, 2, 2, (90, 110, 130), "left"), length=10)
    trousers(o, patch(suit(3), 0, 4, 2, 6, mul(GREY, 0.85), "right"))
    boots(o, rough((60, 58, 56), 0.12, 4), top=9)
    # A motion tracker on the belt: a little screen, a green sweep.
    def screen(f, x, y, w, h):
        if f == "front":
            return (90, 255, 130) if (x, y) in ((1, 1), (2, 0), (0, 2)) else (20, 50, 26)
        return rough((180, 170, 120), 0.1, 5)(f, x, y, w, h)
    thing(o, "body", (-2.6, 9.0, -3.2), (0, 0, 0), [(-1.5, 0, -1, 3, 3, 2, 0, screen, lambda f, x, y, w, h: (60, 200, 90) if f == "front" and (x, y) in ((1, 1), (2, 0), (0, 2)) else None)],
          when=["!legs"])
    # The flamethrower made from a welding tank: the tank on the back, a hose, a nozzle at the hip with its pilot lit.
    tank = lambda f, x, y, w, h: mul((150, 40, 30) if y > 1 else (90, 90, 96), SHADOW[f] * (0.9 + 0.15 * rnd(x, y, 6)))
    thing(o, "body", (1.4, 1.0, 2.2), (0, 0, 0.08), [(-1.5, 0, 0, 3, 10, 3, 0, tank), (-0.5, -1.5, 0.5, 1, 2, 2, -0.1, rough((150, 150, 150), 0.1, 7))], when=["!cape"])
    shirt(o, strap(NONE, (50, 50, 52), 1), grow=0.48)
    noz = thing(o, "body", (3.6, 9.8, -1.6), (-0.5, 0, 0.1), [(-0.5, 0, -0.5, 1, 6, 1, 0, rough((70, 70, 74), 0.1, 8)), (-1, 5.5, -1, 2, 2, 2, -0.1, taped(rough((50, 50, 54), 0.1, 9), rows=(0,))),
                                                         (-0.5, 7.4, -0.5, 1, 1, 1, -0.2, solid((120, 170, 255)), lit((90, 150, 255), 0.9))], when=["!legs"], move="hang",
                halo=[0, 7.9, 0, 0.12, 0x6AA0FF])
    o.save()


# ------------------------------------------------------------------ the Chainsaw Hand

def chainsaw():
    o = Outfit("chainsaw")
    WORK, ORANGE = (62, 86, 132), (190, 120, 40)
    work = lambda seed: splash(grime(torn(cloth(WORK, 0.12, seed), seed, 2, 0.5), MUD, 0.35, seed + 1), OLD_BLOOD, 0.1, seed + 2)
    shirt(o, buttons(work(1), (3,), (2, 4, 6), (200, 200, 200)))
    sleeves(o, work(2), length=6)
    trousers(o, jeans(3))
    boots(o, rough((80, 56, 36), 0.15, 4), top=9)
    shirt(o, band(NONE, (9,), (60, 40, 26)), grow=0.5)
    # A short shotgun slung at the back.
    shotgun(o, (-1.0, 1.0, 2.6), (0, 0, -0.55))
    shirt(o, strap(NONE, (60, 40, 26), 1, True), grow=0.48)
    # Where the left hand was: a chainsaw, strapped to the stump.
    def saw(p, w):
        o.cube(p, -2, -1, -2, 4, 2, 4, 0.45, lambda f, x, y, w_, h: mul((60, 40, 26), SHADOW[f]))                      # the cuff it is strapped to
        o.cube(p, -2, 1, -2.5, 4, 4, 5, 0, lambda f, x, y, w_, h: (30, 30, 30) if f in ("right", "left") and (x + y) % 3 == 0 else mul(ORANGE, SHADOW[f] * (0.9 + 0.15 * rnd(x, y, 5))))
        o.cube(p, -0.5, 5, -1.5, 1, 8, 3, (0, 0, -0.5), lambda f, x, y, w_, h: (40, 40, 40) if f in ("front", "back", "down") or y == 0 else mul((160, 164, 170), SHADOW[f]) if 0 < x < w_ - 1 else (40, 40, 40))
        o.cube(p, -0.5, 5, -1.7, 1, 9, 1, (0.05, 0, 0), lambda f, x, y, w_, h: (70, 70, 70) if y % 2 else mul(BLOOD, 0.8))       # the chain, front edge
    on_arm(o, "left", saw, (0, 9.5, 0), (0, 0, 0), third=True)
    o.save()


# ------------------------------------------------------------------ the Paranormal Investigator

def investigator():
    o = Outfit("ghost_rig")
    TAN, CRATE = (176, 156, 110), (130, 96, 58)
    suit = lambda seed: grime(cloth(TAN, 0.1, seed), MUD, 0.25, seed + 1)
    shirt(o, band(lambda f, x, y, w, h: mul((120, 104, 74), SHADOW[f]) if f == "front" and x == 3 and y < 9 else suit(1)(f, x, y, w, h), (9,), (70, 52, 36)))
    sleeves(o, suit(2), length=10)
    gloves(o, rough((60, 50, 40), 0.1, 3), at=10)
    trousers(o, suit(4))
    boots(o, rough((50, 40, 32), 0.12, 5), top=9)
    shirt(o, strap(strap(NONE, (70, 52, 36), 1), (70, 52, 36), 1, True), grow=0.48)
    # The rig: a wooden crate on the back, a car battery, a copper coil, two gauges, a jar that glows; a hose to a wand.
    crate = lambda f, x, y, w, h: mul(CRATE, SHADOW[f] * (0.75 if x in (0, w - 1) or y in (0, h - 1) else 0.95 + 0.1 * rnd(x, y, 6)))
    def gauge(f, x, y, w, h):
        return ((240, 236, 220) if (x, y) != (1, 0) else (180, 30, 30)) if f == "back" else mul((150, 120, 60), SHADOW[f])
    r = thing(o, "body", (0, 0.5, 2.2), (0.04, 0, 0), [(-4, 0, 0, 8, 10, 3, 0, crate), (-3.5, 0.6, 3, 3, 3, 1, 0, gauge), (1.0, 6.0, 3, 2, 2, 1, 0, gauge),
                                                      (-3.4, 5.5, 2.4, 4, 3, 2, 0, lambda f, x, y, w, h: (190, 40, 40) if f == "up" and x == 0 else (30, 30, 34))], when=["!cape"])
    o.cube(r, 1.0, 0.8, 2.6, 2, 4, 2, 0.1, lambda f, x, y, w, h: mul(COPPER, SHADOW[f] * (1.2 if y % 2 else 0.8)))
    o.cube(r, -1.5, -3.0, 0.8, 3, 3, 2, 0, lambda f, x, y, w, h: (100, 100, 100) if y == 0 else GLASS, lambda f, x, y, w, h: mul(GLASS, 0.6) if y > 0 else None)
    r["halo"] = [0, -1.6, 1.8, 0.22, 0x7CFF96]
    # The hose and the wand at the right hip.
    thing(o, "body", (-3.8, 8.8, 1.0), (0.3, 0, 0), [(-0.5, 0, -0.5, 1, 1, 4, 0.1, rough((40, 40, 40), 0.15, 7))], when=["!legs"])
    thing(o, "body", (-4.2, 9.0, -1.8), (0, 0, 0.1), [(-0.5, 0, -0.5, 1, 7, 1, 0.1, rough((60, 60, 64), 0.12, 8)), (-1, -1.5, -1, 2, 2, 2, 0, taped(rough(COPPER, 0.1, 9), rows=(1,)))],
          when=["!legs"], move="hang")
    o.save()


# ------------------------------------------------------------------ the Monster Hunter

def hunter():
    o = Outfit("hunter")
    COAT, HAT, STAKE, SILVER = (70, 46, 32), (40, 32, 28), (176, 140, 90), (190, 192, 198)
    coat = lambda seed: grime(cloth(COAT, 0.16, seed), MUD, 0.3, seed + 1)
    shirt(o, band(lambda f, x, y, w, h: mul((40, 36, 34), SHADOW[f]) if f == "front" and 2 <= x <= 5 and y < 8 else coat(1)(f, x, y, w, h), (9,), (30, 24, 20)))
    o.cube(o.piece("body", when=["!chest"]), -4, -0.8, -2, 8, 2, 4, (0.7, 0, 0.75), lambda f, x, y, w, h: None if f in ("up", "down") or f == "front" and 2 <= x <= 5 else coat(2)(f, x, y, w, h))
    sleeves(o, coat(3), length=10)
    gloves(o, rough((36, 28, 22), 0.1, 4), at=9)
    tails(o, torn(lambda f, x, y, w, h: None if f == "up" else coat(5)(f, x, y, w, h), 5, 1, 0.4), length=11)
    trousers(o, plain((44, 40, 38)))
    boots(o, rough((36, 28, 22), 0.12, 6), top=5)
    # A belt of stakes across the chest.
    shirt(o, lambda f, x, y, w, h: (mul(STAKE, SHADOW[f]) if f == "front" and x % 2 == 0 else mul((70, 50, 30), SHADOW[f])) if f in ("front", "back") and abs((y - 1) - (x if f == "front" else w - 1 - x) * 1.1) < 1 else None, grow=0.55)
    for n, (x, y) in enumerate(((-2.8, 2.6), (-0.8, 4.8), (1.2, 7.0))):
        thing(o, "body", (x, y, -2.9), (0, 0, -0.75), [(-0.5, -2.5, -0.5, 1, 3, 1, (-0.1, 0, -0.1), lambda f, i, j, a, b: mul(STAKE, SHADOW[f] * (1.1 if j == 0 else 0.95)))], when=["!chest"])
    # A cross on a chain.
    o.cube(o.piece("body", when=["!chest"]), -4, -0.3, -2, 8, 1, 4, (0.5, 0, 0.6), lambda f, x, y, w, h: mul(SILVER, 0.8) if f == "front" and x in (2, 5) else None)
    thing(o, "body", (0, 3.2, -2.8), (0, 0, 0), [(-0.5, 0, -0.5, 1, 3, 1, (-0.1, 0, -0.3), solid(SILVER)), (-1.5, 0.8, -0.5, 3, 1, 1, (-0.1, -0.1, -0.3), solid(SILVER))], when=["!chest"], move="hang")
    # A crossbow on the back.
    thing(o, "body", (0.5, 1.5, 2.8), (0, 0, 0.5), [(-0.5, 0, -0.5, 1, 9, 1, 0.05, rough(WOOD, 0.2, 7)), (-4, 1, -0.4, 8, 1, 1, (0, -0.1, -0.1), rough((60, 60, 64), 0.1, 8))], when=["!cape"])
    # The hat: a tall crown, a wide flat brim.
    p = o.piece("head", (0, -8.4, 0), (-0.05, 0, 0), when=ON_HEAD)
    o.cube(p, -7, -0.6, -7, 14, 1, 14, (0, -0.15, 0), lambda f, x, y, w, h: mul(HAT, 0.9 + 0.12 * rnd(x, y, 9)))
    o.cube(p, -4.5, -6, -4.5, 9, 6, 9, 0, lambda f, x, y, w, h: None if f == "down" else mul((80, 60, 40), SHADOW[f]) if f != "up" and y == h - 1 else mul(HAT, SHADOW[f] * (0.9 + 0.1 * rnd(x, y, 10))))
    o.save()


# ------------------------------------------------------------------ the Small-Town Sheriff

def sheriff():
    o = Outfit("sheriff")
    TAN, BROWN_, STAR = (190, 166, 116), (90, 66, 44), (214, 180, 80)
    shirt(o, band(pixels(buttons(grime(cloth(TAN, 0.1, 1), MUD, 0.3, 2), (3,), (3, 5, 7), (230, 220, 190)), "front", {(5, 2), (5, 3), (6, 3), (4, 3), (5, 4)}, STAR), (9, 10), (60, 40, 26)))
    sleeves(o, grime(cloth(TAN, 0.1, 3), MUD, 0.3, 4), length=6)
    trousers(o, grime(plain(BROWN_), MUD, 0.5, 5))
    boots(o, grime(rough((70, 48, 30), 0.15, 6), MUD, 0.8, 7), top=7)
    shotgun(o, (1.0, 1.0, 2.6), (0, 0, 0.5), short=False)
    shirt(o, strap(NONE, (60, 40, 26), 1, False), grow=0.48)
    flashlight(o, (-3.4, 9.4, -2.6))
    # A muddy campaign hat.
    HAT = (150, 124, 84)
    mud = lambda seed: grime(lambda f, x, y, w, h: mul(HAT, SHADOW[f] * (0.92 + 0.1 * rnd(x, y, seed))), MUD, 0.9, seed)
    p = o.piece("head", (0, -8.4, 0), (-0.06, 0, 0), when=ON_HEAD)
    o.cube(p, -7, -0.6, -7, 14, 1, 14, (0, -0.15, 0), mud(8))
    o.cube(p, -4.5, -4, -4.5, 9, 4, 9, 0, lambda f, x, y, w, h: None if f == "down" else mul((60, 40, 26), SHADOW[f]) if f != "up" and y == h - 1 else mud(9)(f, x, y, w, h))
    o.cube(p, -3.5, -5, -3.5, 7, 1, 7, 0, mud(10))
    o.save()


# ------------------------------------------------------------------ the Priest

def priest():
    o = Outfit("priest")
    BLACK_, STOLE, BOOK, PAGE = (30, 28, 32), (96, 50, 120), (90, 40, 30), (220, 210, 180)
    cass = lambda seed: grime(cloth(BLACK_, 0.1, seed), MUD, 0.2, seed + 1)
    shirt(o, lambda f, x, y, w, h: WHITE if f == "front" and y == 0 and x in (3, 4) else buttons(cass(1), (3,), range(1, 12), (70, 66, 72))(f, x, y, w, h))
    sleeves(o, cass(2), length=10)
    skirt(o, torn(cass(3), 3, 1, 0.3), length=12)
    trousers(o, cass(4))
    boots(o, rough((20, 20, 22), 0.1, 5), top=10)
    # The stole, hanging on both sides of the chest.
    stole = lambda f, x, y, w, h: (220, 200, 120) if f == "front" and y in (h - 2,) else mul(STOLE, SHADOW[f] * (0.95 + 0.08 * rnd(x, y, 6)))
    for s in (-1, 1):
        thing(o, "body", (s * 2.2, -0.2, -2.7), (0, 0, 0), [(-1, 0, -0.5, 2, 15, 1, (0, 0, -0.2), stole)], when=["!chest"], move="hang")
    o.cube(o.piece("body", when=["!chest"]), -4, -0.6, -2, 8, 1, 4, (0.6, 0, 0.7), lambda f, x, y, w, h: None if f in ("up", "down") or f == "front" and 2 <= x <= 5 else mul(STOLE, SHADOW[f]))
    # A worn book at the belt, on a chain; a vial of holy water.
    thing(o, "body", (-3.2, 9.6, -2.8), (0, 0, 0.12), [(-1.5, 0, -1, 3, 4, 2, 0, lambda f, x, y, w, h: mul(PAGE, 0.9) if f in ("right",) else mul(BOOK, SHADOW[f] * (0.85 + 0.2 * rnd(x, y, 7)))),
                                                     (-0.5, -1, -0.5, 1, 1, 1, -0.2, solid((150, 150, 156)))], when=["!legs"], move="hang")
    thing(o, "body", (3.0, 9.6, -2.8), (0, 0, -0.1), [(-0.5, 0, -0.5, 1, 1, 1, 0, solid((150, 110, 70))), (-1, 1, -1, 2, 3, 2, -0.1, lambda f, x, y, w, h: (170, 210, 240) if f != "up" else (220, 240, 255))],
          when=["!legs"], move="hang")
    o.save()


# ------------------------------------------------------------------ the Lighthouse Keeper

def keeper():
    o = Outfit("keeper")
    OIL, KNIT, BRASS_ = (196, 160, 50), (40, 52, 78), (196, 152, 70)
    oil = lambda seed: grime(lambda f, x, y, w, h: mul(OIL, SHADOW[f] * (0.9 + 0.15 * rnd(x, y // 2, seed)) * (1.12 if (x + y) % 7 == 0 else 1)), (80, 70, 40), 0.3, seed)
    shirt(o, buttons(oil(1), (3,), (2, 5, 8), (40, 40, 40)))
    o.cube(o.piece("body", when=["!chest"]), -4, -0.8, -2, 8, 2, 4, (0.7, 0, 0.75), lambda f, x, y, w, h: None if f in ("up", "down") or f == "front" and 2 <= x <= 5 else oil(2)(f, x, y, w, h))
    sleeves(o, oil(3), length=10)
    tails(o, lambda f, x, y, w, h: None if f == "up" else oil(4)(f, x, y, w, h), length=9)
    trousers(o, plain((50, 54, 62)))
    boots(o, rough((30, 32, 30), 0.1, 5), top=5)
    # The knit cap, rolled.
    head(o, lambda f, x, y, w, h: None if f == "down" or f != "up" and y > 3 else mul(KNIT, SHADOW[f] * (1.15 if x % 2 else 0.9) * (1.15 if y == 3 else 1)), grow=0.65)
    # A storm lantern at the left hip, lit; a brass spyglass at the right.
    iron = lambda f, x, y, w, h: mul((40, 40, 44), SHADOW[f])
    pane = lambda f, x, y, w, h: iron(f, x, y, w, h) if f in ("up", "down") or x != 1 else (255, 220, 130)
    thing(o, "body", (3.2, 9.6, -2.8), (0, 0, 0), [(-0.5, 0, -0.5, 1, 1, 1, 0, iron), (-1.5, 1, -1.5, 3, 4, 3, -0.1, pane, lambda f, x, y, w, h: (230, 180, 90) if f not in ("up", "down") and x == 1 else None),
                                                 (-1.5, 5, -1.5, 3, 1, 3, 0.05, iron)], when=["!legs"], move="hang", halo=[0, 3, 0, 0.22, 0xFFB050])
    thing(o, "body", (-3.4, 9.2, -2.6), (0, 0, 0.3), [(-1, 0, -1, 2, 4, 2, 0, rough(BRASS_, 0.12, 6)), (-0.75, 4, -0.75, 1, 3, 1, (0.25, 0, 0.25), rough(BRASS_, 0.1, 7)),
                                                    (-1, -0.6, -1, 2, 1, 2, 0.05, solid((40, 40, 44)))], when=["!legs"], move="hang")
    o.save()


ALL = (finalgirl, warrant, chainsaw, investigator, hunter, sheriff, priest, keeper)

if __name__ == "__main__":
    for make in ALL:
        make()
