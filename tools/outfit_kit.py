"""Parts that many outfits share (0.188.0): a shirt, sleeves, trousers, boots, coat tails, a hood, a helmet, and paint that
can be laid one over the other (grime, blood, stitches, straps). Used by tools/make_outfits_*.py; make_outfits.py holds the
first eight and the Outfit class.

A paint is paint(face, x, y, w, h) -> colour or None (a hole: the player's own skin, or nothing, shows there). The faces are
up down front back right left, the player's own right and left.
"""
from make_outfits import Outfit, SHADOW, rnd, cloth, fur, hood, across, GOLD, BRASS
from make_machines import mul, mix

BLOOD, OLD_BLOOD, RUST, MUD, SKIN_GREY = (128, 18, 16), (78, 16, 14), (132, 72, 38), (86, 70, 50), (148, 160, 168)
BLACK, WHITE, LEATHER, STEEL, CANVAS = (24, 22, 24), (232, 228, 216), (96, 64, 40), (112, 116, 124), (150, 138, 102)
ON_HEAD = ["!cap", "!head"]


# ------------------------------------------------------------------ paint

def plain(c, noise=0.1, seed=0):
    return cloth(c, noise, seed)


def over(*paints):
    """The first that paints: the ones before lie on top."""
    def paint(f, x, y, w, h):
        for p in paints:
            c = p(f, x, y, w, h)
            if c is not None:
                return c
        return None
    return paint


def only(paint, where):
    """paint where where(f, x, y, w, h) says so, else nothing."""
    return lambda f, x, y, w, h: paint(f, x, y, w, h) if where(f, x, y, w, h) else None


def cut(paint, where):
    """A hole where where(...) says so."""
    return lambda f, x, y, w, h: None if where(f, x, y, w, h) else paint(f, x, y, w, h)


def faces(*names):
    return lambda f, x, y, w, h: f in names


def sides(f, x, y, w, h):
    return f not in ("up", "down")


def splash(base, c, amount, seed=0, low=0.0, faces_=None):
    """Stains of c over base: blobs, thicker further down when low > 0."""
    def paint(f, x, y, w, h):
        b = base(f, x, y, w, h)
        if b is None or faces_ and f not in faces_:
            return b
        k = amount + low * (y / max(1, h - 1) - 0.5)
        n = (rnd(x // 2, y // 2, seed, len(f)) + rnd(x, y, seed + 1, len(f)) * 0.5) / 1.5
        if n < k:
            return mul(mix(c, b, 0.15 * rnd(x, y, seed + 2)), SHADOW[f])
        if n < k + 0.06:
            return mix(b, mul(c, SHADOW[f]), 0.5)
        return b
    return paint


def drips(base, c, seed=0, every=3, top=0):
    """Runs of c down the front, from the top (or from row top) down to a random length."""
    def paint(f, x, y, w, h):
        b = base(f, x, y, w, h)
        if b is None or f in ("up", "down"):
            return b
        if (x + seed) % every == 0 and top <= y < top + 2 + int(rnd(x, seed, len(f)) * (h - top)):
            return mul(c, SHADOW[f] * (0.9 + 0.2 * rnd(x, y, seed)))
        return b
    return paint


def grime(base, c=MUD, amount=0.35, seed=0):
    """Dirt worked into cloth, heavier low down."""
    def paint(f, x, y, w, h):
        b = base(f, x, y, w, h)
        if b is None:
            return b
        k = amount * (0.3 + 0.7 * y / max(1, h - 1)) * rnd(x, y, seed, 3)
        return mix(b, mul(c, SHADOW[f]), min(0.7, k))
    return paint


def torn(base, seed=0, edge=2, rate=0.5):
    """A ragged bottom edge: holes in the last rows."""
    def paint(f, x, y, w, h):
        if f not in ("up", "down") and y >= h - edge and rnd(x, seed, len(f)) * edge < (y - (h - edge) + 1) * rate:
            return None
        return base(f, x, y, w, h)
    return paint


def stitches(base, rows=(), cols=(), c=(40, 30, 28), faces_=("front",)):
    """A line of stitches across rows and down columns."""
    def paint(f, x, y, w, h):
        if f in faces_ and (y in rows and x % 2 == 0 or x in cols and y % 2 == 0):
            return c
        return base(f, x, y, w, h)
    return paint


def band(base, rows, c, faces_=None):
    """A belt, a stripe: rows of c all round."""
    def paint(f, x, y, w, h):
        if f not in ("up", "down") and y in rows and (faces_ is None or f in faces_):
            return mul(c, SHADOW[f] * (1.05 if y == rows[0] else 0.9))
        return base(f, x, y, w, h)
    return paint


def strap(base, c, width=1, flip=False):
    """A strap across the chest and back, from one shoulder to the other hip."""
    def paint(f, x, y, w, h):
        if f in ("front", "back"):
            d = x if (f == "front") != flip else w - 1 - x
            if abs(y * (w - 1) / max(1, h - 4) - d) < width * 0.9:
                return mul(c, SHADOW[f] * (0.95 + 0.1 * rnd(x, y)))
        if f == "up" and (x == 1 if not flip else x == w - 2):
            return mul(c, SHADOW[f])
        return base(f, x, y, w, h)
    return paint


def patch(base, x0, y0, x1, y1, c, face="front", seam=None):
    """A square of c on one face, with a darker seam round it."""
    def paint(f, x, y, w, h):
        if f == face and x0 <= x <= x1 and y0 <= y <= y1:
            edge = x in (x0, x1) or y in (y0, y1)
            return mul(seam or c, 0.75) if edge and seam is not False else mul(c, SHADOW[f] * (0.95 + 0.1 * rnd(x, y, 5)))
        return base(f, x, y, w, h)
    return paint


def pixels(base, face, points, c):
    """Single pixels: points is a set of (x, y) or a picture: a list of strings, '#' painted."""
    if isinstance(points, list):
        points = {(x, y) for y, row in enumerate(points) for x, ch in enumerate(row) if ch == "#"}
    return lambda f, x, y, w, h: (c(f, x, y, w, h) if callable(c) else c) if f == face and (x, y) in points else base(f, x, y, w, h)


def picture(base, face, rows, colours):
    """A picture on one face: rows of characters, each a key of colours ('.' is the base)."""
    def paint(f, x, y, w, h):
        if f == face and y < len(rows) and x < len(rows[y]) and rows[y][x] in colours:
            c = colours[rows[y][x]]
            return c(f, x, y, w, h) if callable(c) else c
        return base(f, x, y, w, h)
    return paint


def solid(c):
    return lambda f, x, y, w, h: mul(c, SHADOW[f])


def rough(c, noise=0.18, seed=0):
    """Metal, bone, wood: plain with a strong grain."""
    return lambda f, x, y, w, h: mul(c, SHADOW[f] * (1 - noise / 2 + noise * rnd(x, y, seed, len(f))))


def camo(colours, seed=0, size=2):
    def paint(f, x, y, w, h):
        k = rnd(x // size + len(f), y // size, seed) + 0.5 * rnd((x + 1) // size, (y + 1) // size, seed + 1)
        c = colours[int(k / 1.5 * len(colours)) % len(colours)]
        return mul(c, SHADOW[f] * (0.95 + 0.08 * rnd(x, y, seed)))
    return paint


def burlap(c=(150, 120, 78), seed=0):
    """Coarse weave: a grid of lighter and darker threads."""
    def paint(f, x, y, w, h):
        k = 1.06 if (x + y) % 2 == 0 else 0.92
        return mul(mix(c, (96, 74, 46), 0.35 if rnd(x, y, seed) > 0.85 else 0), SHADOW[f] * k)
    return paint


def lit(c, k=0.8):
    """The glow of a paint that is all lit."""
    return lambda *a: mul(c, k)


def glow_of(paint, where, k=0.7):
    return lambda f, x, y, w, h: mul(paint(f, x, y, w, h), k) if where(f, x, y, w, h) and paint(f, x, y, w, h) else None


NONE = lambda *a: None


# ------------------------------------------------------------------ clothes

def neck(f, x, y, w, h):
    return f == "up" and 2 <= x <= 5


def shirt(o, paint, glow=None, grow=0.42, when=(), length=12):
    """Over the body. length: rows that are cloth, from the shoulders down."""
    o.cube(o.piece("body", when=list(when)), -4, 0, -2, 8, 12, 4, grow,
           lambda f, x, y, w, h: None if neck(f, x, y, w, h) or f == "down" and length < 12 or f not in ("up", "down") and y >= length else paint(f, x, y, w, h), glow)


def vest(o, paint, glow=None, grow=(0.7, 0.3, 0.8), length=10, when=("!chest",)):
    """A second layer over the shirt: a vest, an apron's bib, armour."""
    o.cube(o.piece("body", when=list(when)), -4, 0, -2, 8, length, 4, grow,
           lambda f, x, y, w, h: None if f == "down" or f == "up" and 1 < x < 6 else paint(f, x, y, w, h), glow)


def sleeves(o, paint, glow=None, length=10, grow=0.34, when=(), **kw):
    """Sleeves down to row length of the arm (12 is down to the fingers; 10 leaves the hands bare)."""
    def make(p, x, w):
        o.cube(p, x, -2, -2, w, 12, 4, grow,
               lambda f, i, j, a, b: None if f == "down" and length < 12 or f not in ("up", "down") and j >= length else paint(f, i, j, a, b), glow)
    o.arms(make, when=list(when), **kw)


def cuffs(o, paint, at=8, rows=2, grow=(0.6, 0.1, 0.6), when=()):
    o.arms(lambda p, x, w: o.cube(p, x, at, -2, w, rows, 4, grow, lambda f, i, j, a, b: None if f in ("up", "down") else paint(f, i, j, a, b)), when=list(when))


def gloves(o, paint, at=8, grow=0.38, when=()):
    """Over the hand, from row at down."""
    o.arms(lambda p, x, w: o.cube(p, x, at, -2, w, 12 - at, 4, grow, lambda f, i, j, a, b: None if f == "up" else paint(f, i, j, a, b)), when=list(when))


def trousers(o, paint, glow=None, grow=0.3, length=12, when=()):
    o.pair("leg", lambda p: o.cube(p, -2, 0, -2, 4, 12, 4, grow,
                                   lambda f, x, y, w, h: None if f == "up" or f == "down" and length < 12 or f not in ("up", "down") and y >= length else paint(f, x, y, w, h), glow),
           when=list(when))


def boots(o, paint, top=6, grow=(0.45, 0.1, 0.45), toe=True, when=("!feet",)):
    """From row top of the leg down, a bit bigger than the trousers; toe: a toe cap that sticks out in front."""
    def make(p):
        o.cube(p, -2, top, -2, 4, 12 - top, 4, grow, lambda f, x, y, w, h: None if f == "up" else paint(f, x, y, w, h))
        if toe:
            o.cube(p, -2, 10, -3, 4, 2, 1, (grow[0] - 0.05, 0.05, 0.3), lambda f, x, y, w, h: None if f == "back" else mul(paint(f, x, y, w, h) or (30, 30, 30), 0.95))
    o.pair("leg", make, when=list(when))


def tails(o, paint, length=10, legs=True, grow=(0.2, 0, -0.25), front=True, back=True, when=("!legs",)):
    """Coat tails, two in front and two behind, each following its own leg."""
    for fr in ((True,) if front else ()) + ((False,) if back else ()):
        for s in (-1, 1):
            p = o.piece("body", (s * 2.15, 11.6, -2.45 if fr else 2.45), when=list(when), move=("front_" if fr else "back_") + ("r" if s < 0 else "l"))
            o.cube(p, -2, 0, -1 if fr else 0, 4, length, 1, grow, paint)


def skirt(o, paint, length=11, width=8, grow=(0.55, 0, -0.2), glow=None, when=("!legs",)):
    """Two panels, front and back, like a robe's, that swing with the legs."""
    for fr in (True, False):
        p = o.piece("body", (0, 11.6, -2.45 if fr else 2.45), when=list(when), move="front" if fr else "back")
        o.cube(p, -width / 2, 0, -1 if fr else 0, width, length, 1, grow, lambda f, x, y, w, h: None if f == "up" else paint(f, x, y, w, h), glow)


def head(o, paint, glow=None, grow=0.8, when=ON_HEAD, pivot=(0, 0, 0), rot=(0, 0, 0)):
    """A box over the whole head: a hood, a helmet, a mask. paint decides where it is open."""
    p = o.piece("head", pivot, rot, when=list(when))
    o.cube(p, -4, -8, -4, 8, 8, 8, grow, paint, glow)
    return p


def open_face(paint, trim=None, top=2, side=1):
    """A hood with the face open from row top down."""
    def on(f, x, y, w, h):
        if f == "down" or f == "front" and side <= x <= w - 1 - side and y >= top:
            return None
        if trim and f == "front":
            return trim if callable(trim) is False else trim(f, x, y, w, h)
        return paint(f, x, y, w, h)
    return on


def thing(o, on, pivot, rot, boxes, when=(), move="", halo=None):
    """A prop: boxes is a list of (x, y, z, w, h, d, grow, paint[, glow])."""
    p = o.piece(on, pivot, rot, when=list(when), move=move, halo=halo)
    for b in boxes:
        o.cube(p, *b)
    return p


def mirror_thing(o, on, pivot, rot, boxes, when=(), move=""):
    """The same prop on both sides of one part, the second mirrored."""
    r = thing(o, on, pivot, rot, boxes, when, move)
    l = o.piece(on, (-pivot[0], *pivot[1:]), (rot[0], -rot[1], -rot[2]), when=list(when), move=move)
    for c in r["cubes"]:
        o.twin(l, c)
    return r, l


def on_arms(o, make, pivot, rot=(0, 0, 0), when=(), third=False):
    """A prop on both arms, placed for each build: make(piece, w) with the arm w wide; pivot x is from the arm's middle."""
    for build, x, w in (("wide", -3, 4), ("slim", -2, 3)):
        o.pair("arm", lambda p, w=w: make(p, w), pivot=(x + w / 2 + pivot[0], pivot[1], pivot[2]), rot=rot, build=build, when=list(when), third=third)


def on_arm(o, side, make, pivot, rot=(0, 0, 0), when=(), third=False, move=""):
    """A prop on one arm only ("right" or "left"), placed for each build."""
    for build, x, w in (("wide", -3, 4), ("slim", -2, 3)):
        mid = x + w / 2 if side == "right" else -(x + w / 2)
        px = mid + (pivot[0] if side == "right" else -pivot[0])
        p = o.piece(side + "_arm", (px, pivot[1], pivot[2]), rot, when=list(when), build=build, third=third, move=move)
        make(p, w)
