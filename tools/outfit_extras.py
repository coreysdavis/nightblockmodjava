"""What an outfit adds for a moment or for its own hat (0.188.0). Pieces here are added to an outfit as it is saved
(Outfit.save), after the outfit's own.

- "stir": shown for a few seconds when the outfit answers a moment of the night (OutfitLife.java): nightfall, a boss or a
  pack out, a kill close by, low health. Its light comes and goes with the moment, so these are mostly light: eyes that
  catch, a flashlight that comes on, a radio's lamp.
- "hurt": shown while the wearer is low on health.
- "hat=<id>": the outfit's own hat is on, and something finishes the pair: the Hazmat hood sealed round the gas mask, a
  hose from the mask to the bag, a noose of twine round a sack.
"""
from make_outfits import SHADOW, rnd
from make_machines import mul, mix
from outfit_kit import NONE, BLOOD, OLD_BLOOD, solid, rough, burlap, grime, open_face, MUD

NO_HAT_BUT = lambda hat: ["hat=" + hat, "!head"]


def eyes(o, colour, k=1.0, size=2, row=4, grow=0.95, when=("stir", "!cap", "!head")):
    """Two points of light where the eyes are, for a moment."""
    p = o.piece("head", when=list(when))
    cols = (1, 2, 5, 6) if size == 2 else (2, 5)
    o.cube(p, -4, -8, -4, 8, 8, 8, grow, NONE, lambda f, x, y, w, h: mul(colour, k) if f == "front" and y == row and x in cols else None)


def scarecrow(o):
    eyes(o, (255, 150, 40))
    # A grin that smoulders: the stitched mouth catches with the eyes.
    p = o.piece("head", when=["stir", "!cap", "!head"])
    o.cube(p, -4, -8, -4, 8, 8, 8, 0.96, NONE, lambda f, x, y, w, h: (200, 100, 30) if f == "front" and (y == 6 and 1 <= x <= 6 or y == 5 and x in (1, 6)) else None)
    # With the sack mask: straw stuffed out under it, round the neck.
    p = o.piece("head", when=NO_HAT_BUT("sack_mask"))
    o.cube(p, -4, -1.5, -4, 8, 2, 8, 1.15, lambda f, x, y, w, h: None if f in ("up", "down") or rnd(x, y, len(f), 31) > 0.7 else mul((206, 176, 92), SHADOW[f] * (0.85 + 0.3 * rnd(x, y, 32))))


def hanged(o):
    eyes(o, (190, 205, 180), 0.8, size=1)
    twine(o)


def flayed(o):
    eyes(o, (220, 40, 30), 0.9, size=1)
    trickle(o, "nail_crown")


def twine(o, c=(150, 126, 84)):
    """With the sack mask: drawn tight round the neck with twine, a knot at the side."""
    p = o.piece("head", when=NO_HAT_BUT("sack_mask"))
    o.cube(p, -4, -1.2, -4, 8, 1, 8, 1.05, lambda f, x, y, w, h: None if f in ("up", "down") else mul(c, SHADOW[f] * (1.1 if (x + y) % 2 else 0.85)))
    o.cube(p, -5.6, -1.6, -1, 1, 2, 2, 0.1, solid(mul(c, 0.9)))


def trickle(o, hat):
    """With a crown of nails: blood run down from the brow."""
    runs = {1: 4, 3: 2, 4: 5, 6: 3}
    p = o.piece("head", when=NO_HAT_BUT(hat))
    o.cube(p, -4, -8, -4, 8, 8, 8, 0.58, lambda f, x, y, w, h: (BLOOD if y < runs.get(x, 0) - 1 else OLD_BLOOD) if f == "front" and y < runs.get(x, 0) else
           (OLD_BLOOD if f in ("right", "left") and y < 2 and x % 3 == 1 else None), None)


def butcher(o):
    twine(o, (120, 96, 64))


def bitten(o):
    # The veins up the neck light green with what is in them.
    p = o.piece("head", when=["stir", "!head"])
    o.cube(p, -4, -8, -4, 8, 8, 8, 0.6, NONE, lambda f, x, y, w, h: (110, 200, 60) if f in ("right", "left", "front") and y >= 5 and rnd(x, y, len(f), 41) > (0.55 if y == 7 else 0.75) and (f != "front" or x in (0, 1, 6, 7)) else None)
    # With the bandage wrap: the ends hang down behind, soaked through.
    p = o.piece("head", when=NO_HAT_BUT("bandages"))
    for x in (-2.5, 0.5):
        o.cube(p, x, -3, 5.2, 2, 7, 0, 0, lambda f, x_, y, w, h: (BLOOD if y > 4 and x_ == 0 else (220, 212, 196) if y < 4 else (176, 120, 100)) if f in ("front", "back") else None)


def cultist(o):
    # With the deer skull: red threads and bone charms hung from the brow.
    p = o.piece("head", when=NO_HAT_BUT("deer_skull"))
    for x, n in ((-4.6, 5), (-4.4, 3), (3.6, 4), (3.4, 6)):
        o.cube(p, x, -7.5, -2.5 + n * 0.4, 1, n, 0, 0, lambda f, x_, y, w, h: (150, 20, 24) if f in ("front", "back") else None)
        o.cube(p, x, -7.5 + n, -3 + n * 0.4, 1, 1, 1, 0.15, rough((220, 210, 186), 0.2, n))
    trickle(o, "nail_crown")


def drowned(o):
    # With the porcelain face: weed draped over the head and down past the mask.
    p = o.piece("head", when=NO_HAT_BUT("porcelain"))
    weed = lambda f, x, y, w, h: None if f == "down" or f == "front" and 1 <= x <= 6 or rnd(x, len(f), 51) > 0.55 and y > 1 + 6 * rnd(x, len(f), 52) else \
        mul(mix((58, 78, 40), (36, 52, 34), rnd(x, y, 53)), SHADOW[f])
    o.cube(p, -4, -8, -4, 8, 9, 8, 1.1, weed)


def hazmat(o):
    # With the gas mask: the hood stays up and is taped round it.
    SUIT, SUIT2 = (222, 190, 40), (180, 150, 30)
    suit = grime(lambda f, x, y, w, h: mul(mix(SUIT, SUIT2, 0.4 * rnd(x, y // 2, 9)), SHADOW[f]), MUD, 0.3, 10)
    tape = (170, 170, 164)
    p = o.piece("head", when=NO_HAT_BUT("gas_mask"))
    o.cube(p, -4, -8, -4, 8, 8, 8, 1.2, open_face(lambda f, x, y, w, h: mul(tape, SHADOW[f]) if f == "front" and y == 2 or y == 7 else suit(f, x, y, w, h), None, top=3, side=0))


def hose(o, to, c=(54, 56, 50)):
    """With the gas mask: a ribbed hose from under the chin down to where the filter is kept."""
    p = o.piece("body", when=["hat=gas_mask", "!chest"])
    x0, y1, z1 = to
    n = int(y1)
    for i in range(n):
        k = i / max(n - 1, 1)
        o.cube(p, -0.5 + x0 * k, i, -3.4 + (z1 + 3.4) * k * 0.3 - 0.4 * (1 - abs(2 * k - 1)), 1, 1, 1, 0.15, lambda f, x, y, w, h, i=i: mul(c, SHADOW[f] * (1.15 if i % 2 else 0.8)))


def rifleman(o):
    hose(o, (3.2, 9, -2.6))


def sapper(o):
    hose(o, (-2.0, 6, -3))


def raider(o):
    # With the night-vision mount: a cable down the back to a battery pouch.
    p = o.piece("body", when=["hat=nvg", "!chest"])
    o.cube(p, 1, 0, 2.2, 1, 6, 1, -0.2, solid((30, 30, 30)))
    o.cube(p, 0, 5.5, 2.3, 3, 3, 2, 0.1, lambda f, x, y, w, h: mul((104, 108, 80), SHADOW[f] * (0.75 if y == 0 else 1.0)))


def strap(o, hat, c=(70, 62, 46)):
    """The helmet's chin strap, done up."""
    p = o.piece("head", when=NO_HAT_BUT(hat))
    for x in (-5.1, 4.1):
        o.cube(p, x, -6, -1.5, 1, 6, 1, (0, 0, 0.1), lambda f, x_, y, w, h: mul(c, SHADOW[f] * (1.0 if y % 3 else 0.7)))
    o.cube(p, -4.5, -0.4, -2.5, 9, 1, 1, 0.05, lambda f, x, y, w, h: mul(c, 0.8))


def paratrooper(o):
    strap(o, "steel_helmet")


def medic(o):
    strap(o, "steel_helmet", (90, 84, 64))


def riot(o):
    # Low on health: the visor cracks further.
    def cracks(f, x, y, w, h):
        if f != "front" or y < 2:
            return None
        if abs((6 - x) * 0.9 - (y - 2)) < 0.55 or abs((x - 3) * 1.6 - (y - 4)) < 0.6 and y > 3 or (x, y) in ((4, 2), (2, 6), (7, 3)):
            return (215, 225, 228)
        return None
    o.cube(o.piece("head", when=["hurt", "!cap", "!head"]), -4, -8, -4, 8, 8, 8, 0.95, cracks)
    # With the hockey mask: the hood of the hoodie pulled up round it.
    hoodie = lambda f, x, y, w, h: mul((66, 68, 74), SHADOW[f] * (0.92 + 0.12 * rnd(x, y, 61)))
    o.cube(o.piece("head", when=NO_HAT_BUT("hockey")), -4, -8, -4, 8, 8, 8, 1.15, open_face(hoodie, None, top=1, side=0))


def garbage(o):
    # With the hockey mask: a collar cut from a tyre to keep the bites off the neck.
    tread = lambda f, x, y, w, h: None if f in ("up", "down") else mul((58, 58, 60), SHADOW[f] * (1.3 if (x + 2 * y) % 3 == 0 else 0.85))
    o.cube(o.piece("head", when=NO_HAT_BUT("hockey")), -4, -1, -4, 8, 1, 8, (1.05, 0.3, 1.05), tread)


def mallcop(o):
    # The flashlight comes on at the belt.
    p = o.piece("body", (-3.4, 9.4, -2.8), (0, 0, 0.15), when=["stir", "!legs"], move="hang", halo=[0, -1.2, 0, 0.18, 0xFFF0C0])
    o.cube(p, -1, -0.8, -1, 2, 1, 2, 0.15, NONE, lambda f, x, y, w, h: (255, 245, 200) if f == "up" else None)
    # With the ball cap: the earpiece, its cord down to the collar.
    p = o.piece("head", when=NO_HAT_BUT("ball_cap"))
    o.cube(p, -4.6, -4, -0.5, 1, 1, 1, 0, solid((30, 30, 32)))
    o.cube(p, -4.9, -3, 0, 1, 3, 1, (-0.3, 0, -0.3), lambda f, x, y, w, h: mul((200, 200, 196), SHADOW[f]))


def paramedic(o):
    # The radio's lamp, as if it had heard something.
    p = o.piece("body", (2.6, 1.2, -3.2), (0, 0, 0.05), when=["stir", "!chest"], halo=[0, 0.4, -1.4, 0.08, 0xFF3020])
    o.cube(p, -1, 0, -1, 2, 3, 1, 0.14, NONE, lambda f, x, y, w, h: (255, 60, 40) if f == "front" and (x, y) == (0, 0) else None)


def prepper(o):
    # The crank radio's dial lights.
    p = o.piece("body", (0, 1.0, 2.2), (0.05, 0, 0), when=["stir", "!cape"])
    o.cube(p, 3.5, 2, 1, 2, 3, 2, 0.05, NONE, lambda f, x, y, w, h: (255, 230, 90) if f in ("right", "left", "back") and y == 0 else None)


ALL = {"scarecrow": scarecrow, "hanged": hanged, "flayed": flayed, "butcher": butcher, "bitten": bitten, "cultist": cultist,
       "drowned": drowned, "hazmat": hazmat, "rifleman": rifleman, "sapper": sapper, "raider": raider, "paratrooper": paratrooper,
       "medic": medic, "riot": riot, "garbage": garbage, "mallcop": mallcop, "paramedic": paramedic, "prepper": prepper}

# Which hat finishes which outfit, for the menu's words (Looks.java says the same).
SETS = {"scarecrow": "sack_mask", "hanged": "sack_mask", "butcher": "sack_mask", "flayed": "nail_crown", "cultist": "deer_skull",
        "bitten": "bandages", "drowned": "porcelain", "hazmat": "gas_mask", "rifleman": "gas_mask", "sapper": "gas_mask",
        "raider": "nvg", "paratrooper": "steel_helmet", "medic": "steel_helmet", "riot": "hockey", "garbage": "hockey", "mallcop": "ball_cap"}
