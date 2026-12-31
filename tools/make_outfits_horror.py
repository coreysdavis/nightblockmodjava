"""Horror outfits (0.188.0), rated T and M: the Butcher's Apron, the Hanged, the Drowned, the Flayed, the Cult Robe and the
Sack Scarecrow. Boxes and paint of our own. Run from the tools folder:  python make_outfits_horror.py
"""
from outfit_kit import *

BONE = (226, 218, 196)


# ------------------------------------------------------------------ the Butcher's Apron (M)

def butcher():
    o = Outfit("butcher")
    VEST, APRON, RUBBER, TROUSER = (196, 190, 172), (88, 60, 40), (40, 46, 40), (62, 60, 64)
    under = grime(splash(plain(VEST, 0.12), OLD_BLOOD, 0.08, 3), (130, 110, 80), 0.4)
    shirt(o, under)
    # Sleeves rolled to the elbow; the forearms are bare, and bloody.
    sleeves(o, band(under, (5, 6), mul(VEST, 0.85)), length=7)
    o.arms(lambda p, x, w: o.cube(p, x, 5, -2, w, 7, 4, 0.36, _bare_splash(7, 0.33)))

    hide = splash(drips(rough(APRON, 0.2, 2), OLD_BLOOD, 2, 4, 2), BLOOD, 0.16, 4, low=0.2)
    # The bib, its strap round the neck, the waist ties.
    bib = thing(o, "body", (0, 0, 0), (0, 0, 0), [(-3, 1, -2.9, 6, 9, 1, (0.05, 0, -0.2), hide)], when=["!chest"])
    shirt(o, over(only(solid(mul(APRON, 0.8)), lambda f, x, y, w, h: f in ("up",) and x in (1, 6) or f == "back" and y < 9 and (x == round(1 + y * 0.6) or x == round(6 - y * 0.6))
                       or f in ("right", "left") and y == 9),
                  NONE), grow=0.46)
    # The skirt of the apron, down to the shins, swinging with the legs.
    thing(o, "body", (0, 10.5, -2.7), (0, 0, 0), [(-3.5, 0, -1, 7, 9, 1, (0.05, 0, -0.25), torn(hide, 9, 1, 0.4))], when=["!legs"], move="front")
    trousers(o, grime(plain(TROUSER), MUD, 0.3, 4))
    boots(o, over(only(solid(mul(RUBBER, 1.3)), lambda f, x, y, w, h: y == 0), splash(rough(RUBBER, 0.12, 5), OLD_BLOOD, 0.1, 6)), top=4)

    # A meat hook at the left hip, a cleaver at the right.
    iron = rough((124, 118, 112), 0.2, 8)
    tip = lambda f, x, y, w, h: mul(OLD_BLOOD, SHADOW[f]) if y == 0 or f == "up" else iron(f, x, y, w, h)
    thing(o, "body", (2.4, 9.8, -3.0), (0, 0.3, 0.1), [(-0.5, 0, -0.5, 1, 1, 1, 0.1, solid(LEATHER)),
                                                     (-0.5, 1, -0.5, 1, 4, 1, -0.15, iron),
                                                     (-0.5, 4.6, -2.5, 1, 1, 2, -0.15, iron),
                                                     (-0.5, 2.6, -2.5, 1, 2, 1, -0.18, tip)], move="hang", when=["!legs"])
    blade = lambda f, x, y, w, h: mul(BLOOD, SHADOW[f]) if f != "up" and (y == h - 1 or rnd(x, y, 9) < 0.18) else rough((168, 170, 174), 0.1, 9)(f, x, y, w, h)
    thing(o, "body", (-2.2, 9.6, -3.4), (0, 1.35, -0.12), [(-0.5, -3, -0.5, 1, 3, 1, 0.05, rough((70, 44, 28), 0.2, 10)),
                                                         (-0.5, 0, -1.5, 1, 1, 1, 0.1, solid((150, 150, 150))),
                                                         (-0.3, 0, -1.8, 1, 5, 4, (-0.3, 0, 0), blade)], when=["!legs"])
    o.save()


# The stains of a forearm: splash() over a paint that is 'nothing' wherever there is no stain.
def _bare_splash(seed, amount):
    def paint(f, x, y, w, h):
        if f == "up":
            return None
        n = (rnd(x // 2, y // 2, seed, len(f)) + rnd(x, y, seed + 1, len(f)) * 0.5) / 1.5
        k = amount + 0.3 * (y / max(1, h - 1) - 0.5)
        return mul(mix(BLOOD, OLD_BLOOD, rnd(x, y, seed)), SHADOW[f]) if n < k else None
    return paint


# ------------------------------------------------------------------ the Hanged (M)

def hanged():
    o = Outfit("hanged")
    SACK, ROPE, DEAD, NAIL, BRUISE = (138, 112, 74), (204, 190, 150), (128, 146, 158), (86, 92, 112), (96, 62, 92)
    smock = grime(burlap(SACK, 1), MUD, 0.45, 2)
    shirt(o, stitches(smock, cols=(3,), c=(90, 70, 44)))
    sleeves(o, torn(smock, 3, 2, 0.6), length=10)
    skirt(o, torn(grime(burlap(SACK, 4), MUD, 0.6, 5), 6, 2, 0.6), length=7)
    trousers(o, torn(grime(plain((74, 70, 64)), MUD, 0.5, 6), 7, 3, 0.5), length=10)
    # Grey-blue hands and feet.
    dead = lambda f, x, y, w, h: mul(mix(DEAD, NAIL, 0.6 if rnd(x, y, 11) > 0.8 else 0), SHADOW[f] * (0.95 + 0.08 * rnd(x, y, 12)))
    gloves(o, over(only(solid(NAIL), lambda f, x, y, w, h: f == "down" or f == "front" and y == h - 1), dead), at=9, grow=0.32)
    o.pair("leg", lambda p: o.cube(p, -2, 10, -2, 4, 2, 4, 0.32, over(only(solid(NAIL), lambda f, x, y, w, h: f == "front" and y == 1 and x % 2 == 0), cut(dead, lambda f, *a: f == "up"))),
           when=["!feet"])
    # The mark the rope left, round the bottom of the neck.
    head(o, lambda f, x, y, w, h: mul(BRUISE, SHADOW[f] * (0.9 + 0.2 * rnd(x, y, 13))) if f not in ("up", "down") and y == h - 1 and rnd(x, 14) < 0.85 else None,
         grow=0.04, when=["!head"])
    # The noose, and the cut end of it.
    rope = lambda f, x, y, w, h: mul(ROPE, SHADOW[f] * (1.08 if (x + y) % 2 else 0.86))
    o.cube(o.piece("body"), -4, -1.2, -2, 8, 2, 4, (0.65, 0, 0.65), lambda f, x, y, w, h: None if f in ("up", "down") else rope(f, x, y, w, h))
    knot = thing(o, "body", (2.3, -0.6, -2.6), (0, 0, 0.25), [(-1, -2, -1, 2, 3, 2, 0.3, rope)])
    end = o.piece("body", (2.3, 0.6, -3.0), (-0.1, 0, 0.1), move="hang")
    o.cube(end, -0.5, 0, -0.5, 1, 7, 1, 0.1, rope)
    o.cube(end, -1.5, 7, -1, 3, 2, 2, (0, 0, -0.3), lambda f, x, y, w, h: mul(ROPE, 1.1) if f in ("front", "back") and x % 2 == 0 and y < 1 + x % 3 else None)
    o.save()


# ------------------------------------------------------------------ the Drowned (T)

def drowned():
    o = Outfit("drowned")
    WET, PALE, WEED, WEED2, SALT, BLUE = (52, 70, 76), (190, 204, 200), (58, 92, 52), (84, 118, 60), (206, 210, 200), (96, 120, 134)
    soaked = lambda seed: grime(splash(cloth(WET, 0.2, seed), SALT, 0.06, seed + 1), (36, 50, 46), 0.4, seed + 2)
    shirt(o, torn(patch(soaked(1), 1, 6, 3, 8, (70, 90, 92), seam=False), 2, 2, 0.5))
    sleeves(o, torn(soaked(3), 4, 2, 0.7), length=9)
    trousers(o, torn(soaked(5), 6, 3, 0.6), length=10)
    pale = lambda f, x, y, w, h: mul(mix(PALE, BLUE, 0.35 if rnd(x // 2, y, 7) > 0.7 else 0.08), SHADOW[f] * (0.95 + 0.08 * rnd(x, y, 8)))
    gloves(o, over(only(solid(mul(BLUE, 0.8)), lambda f, x, y, w, h: f == "down"), pale), at=9, grow=0.32)
    o.pair("leg", lambda p: o.cube(p, -2, 10, -2, 4, 2, 4, 0.32, cut(pale, lambda f, *a: f == "up")), when=["!feet"])
    # Pale skin wherever the clothes are torn at the throat.
    o.cube(o.piece("body"), -4, 0, -2, 8, 3, 4, 0.2, lambda f, x, y, w, h: pale(f, x, y, w, h) if f == "front" and 2 <= x <= 5 and y < 3 - abs(x - 3.5) // 2 else None)
    # Weed: over the hair, on the shoulders, at the belt, hanging and swaying.
    weed = lambda seed: lambda f, x, y, w, h: mul(mix(WEED, WEED2, rnd(x, y, seed)), SHADOW[f] * (0.85 + 0.3 * ((x + y) % 2))) if rnd(x, seed) < 0.75 and y < h - int(rnd(x, seed + 1) * 3) else None
    head(o, lambda f, x, y, w, h: weed(20)(f, x, y, w, h) if f == "up" and rnd(x, y, 21) < 0.6 or f in ("right", "left", "back") and y < 3 + int(rnd(x, 22) * 5) and rnd(x, 23) < 0.7 else None,
         grow=0.6, when=ON_HEAD)
    for n, (x, y, z, l) in enumerate(((-3.6, -0.2, -2.4, 6), (2.2, -0.2, -2.5, 4), (3.6, 9.5, -2.4, 7), (-1.2, 9.6, -2.5, 5), (1.5, 0.0, 2.5, 8), (-2.8, 9.6, 2.5, 6))):
        thing(o, "body", (x, y, z), (0, 0, 0.1 * (n % 3 - 1)), [(-1, 0, -0.5 if z < 0 else -0.5, 2, l, 1, (0, 0, -0.3), weed(30 + n))], move="hang",
              when=["!chest"] if y < 1 else ["!legs"])
    # Barnacles on the shoulder.
    o.arms(lambda p, x, w: o.cube(p, x, -2, -2, w, 3, 4, 0.5, lambda f, i, j, a, b: mul(SALT, SHADOW[f] * (0.8 + 0.3 * rnd(i, j))) if (f == "up" or j < 2) and rnd(i, j, len(f), 40) < 0.3 else None),
           when=["!chest"])
    o.save()


# ------------------------------------------------------------------ the Flayed (M)

def flayed():
    o = Outfit("flayed")
    MEAT, SINEW, FAT, SKIN, STAPLE, SCRUB = (150, 34, 30), (196, 92, 82), (226, 204, 150), (214, 176, 156), (180, 186, 194), (94, 128, 122)

    def muscle(seed):
        """Bands of muscle running down, with paler sinew between them."""
        def paint(f, x, y, w, h):
            lane = (x + seed + (y // 3) % 2) % 4
            if lane == 0 and f != "up" and rnd(x, y, seed) < 0.8:
                return mul(SINEW, SHADOW[f] * (0.85 + 0.15 * rnd(x, y, seed)))
            c = mix(MEAT, (88, 14, 16), 0.5 * rnd(x, y // 2, seed))
            if rnd(x, y, seed + 9) > 0.88:
                c = mix(c, (220, 120, 110), 0.5)                             # wet highlights
            return mul(c, SHADOW[f] * (0.92 + 0.1 * (lane % 2)))
        return paint

    def skin(seed, keep):
        """Skin stitched back over the muscle where keep(...) is true; a row of staples along every edge of it."""
        m = muscle(seed)

        def paint(f, x, y, w, h):
            if keep(f, x, y, w, h):
                edge = not keep(f, x + 1, y, w, h) or not keep(f, x - 1, y, w, h) or not keep(f, x, y + 1, w, h) or not keep(f, x, y - 1, w, h)
                if edge:
                    return STAPLE if (x + y) % 2 == 0 else mul(SKIN, 0.75)
                return mul(mix(SKIN, (180, 120, 110), 0.25 * rnd(x, y, seed)), SHADOW[f])
            return m(f, x, y, w, h)
        return paint

    chest = skin(1, lambda f, x, y, w, h: f in ("back", "up") or f == "front" and (y < 2 or y > 7 and x != 3) or f in ("right", "left") and y > 5)
    shirt(o, splash(chest, OLD_BLOOD, 0.05, 2, low=0.2))
    arm = skin(3, lambda f, x, y, w, h: f in ("up", "back", "left") and y < 4 or f in ("front", "right") and 6 <= y <= 8)
    sleeves(o, arm, length=10)
    # Skin over the hands, stapled at the wrist.
    gloves(o, lambda f, x, y, w, h: STAPLE if f != "down" and y == 0 and x % 2 == 0 else mul(SKIN, SHADOW[f] * (0.95 + 0.08 * rnd(x, y, 5))), at=10, grow=0.34)
    trousers(o, splash(torn(plain(SCRUB), 6, 3, 0.5), OLD_BLOOD, 0.14, 7, low=0.3), length=11)
    o.pair("leg", lambda p: o.cube(p, -2, 11, -2, 4, 1, 4, 0.32, lambda f, x, y, w, h: None if f == "up" else mul(SKIN, SHADOW[f])), when=["!feet"])
    # Staples up the throat.
    head(o, lambda f, x, y, w, h: (STAPLE if x % 2 else mul(MEAT, 0.9)) if f == "front" and y >= 6 and x in (3, 4) else None, grow=0.05, when=["!head"])
    o.save()


# ------------------------------------------------------------------ the Cult Robe (T)

def cultist():
    o = Outfit("cultist")
    ROBE, DEEP, THREAD, WAX, SHADE_, FLAME = (54, 30, 34), (30, 18, 20), (170, 26, 22), (226, 214, 180), (10, 8, 10), (255, 190, 80)
    cloth_ = lambda seed: cloth(ROBE, 0.16, seed)
    # Our own signs, sewn in red thread: a circle with a stroke through it, an eye, three lines.
    SIGN = ["..###...",
            ".#...#..",
            ".#.#.#..",
            ".#...#..",
            "..###...",
            "...#....",
            ".#####..",
            "...#....",
            "........",
            ".#.#.#..",
            "..#.#...",
            "........"]

    def waxed(base, seed, rows=4):
        """Crusts of candle wax, run down from the shoulders."""
        def paint(f, x, y, w, h):
            if f == "up" and rnd(x, y, seed) < 0.35:
                return mul(WAX, 1.05)
            if f != "down" and (x * 3 + seed) % 5 == 0 and y < 1 + int(rnd(x, seed) * rows):
                return mul(WAX, SHADOW[f] * (0.92 + 0.1 * rnd(x, y)))
            return base(f, x, y, w, h)
        return paint
    body = waxed(picture(band(cloth_(1), (9,), (70, 50, 30)), "front", SIGN, {"#": lambda f, x, y, w, h: mul(THREAD, 0.9 + 0.2 * rnd(x, y))}), 2)
    shirt(o, body)
    sleeves(o, waxed(cloth_(3), 4, 3), length=10)
    o.arms(lambda p, x, w: o.cube(p, x, 5, -2, w, 5, 5, (0.8, 0, 0.8), lambda f, i, j, a, b: None if f in ("up", "down") else mul(THREAD, 0.8) if j == b - 1 else cloth_(5)(f, i, j, a, b)))
    skirt(o, picture(torn(grime(cloth_(6), (40, 30, 26), 0.4, 7), 8, 1, 0.4), "front", ["........"] * 6 + [".#....#.", "..#..#..", "...##...", "..#..#..", ".#....#."],
                     {"#": solid(THREAD)}), length=12)
    trousers(o, cloth_(9))
    # A rope belt, its end hanging.
    thing(o, "body", (-2.4, 10.2, -2.6), (0, 0, 0.05), [(-0.5, 0, -0.5, 1, 6, 1, 0.05, rough((150, 120, 76), 0.25, 10)), (-1, 6, -1, 2, 2, 2, -0.2, solid(THREAD))], move="hang", when=["!legs"])
    # The hood, deep: the face is in shadow, and something in there looks back.
    def hood_(f, x, y, w, h):
        if f == "front" and 1 <= x <= 6 and y >= 1:
            return SHADE_ if (x, y) not in ((2, 4), (5, 4)) else (60, 14, 12)
        if f == "down":
            return SHADE_ if 1 <= x <= 6 else None
        return waxed(cloth_(11), 12, 2)(f, x, y, w, h)
    p = head(o, hood_, lambda f, x, y, w, h: (70, 10, 8) if f == "front" and (x, y) in ((2, 4), (5, 4)) else None, grow=0.9)
    # The peak of the hood, out over the brow, and its sides drawn forward.
    o.cube(p, -4, -9.6, -6, 8, 2, 3, (0.5, 0, 0), lambda f, x, y, w, h: mul(SHADE_, 2) if f == "down" else cloth_(13)(f, x, y, w, h))
    for s in (-1, 1):
        o.cube(p, -4.9 if s < 0 else 3.9, -8, -6, 1, 9, 3, (0, 0.2, 0), lambda f, x, y, w, h: mul(SHADE_, 2) if (f == "left") == (s < 0) else cloth_(14)(f, x, y, w, h))
    o.cube(p, -4, 0.2, -6.2, 8, 1, 2, (0.9, 0, 0), lambda f, x, y, w, h: None if f in ("up",) else cloth_(15)(f, x, y, w, h))
    # A candle stub on the left shoulder, lit.
    cand = thing(o, "left_arm", (1.0, -2.6, 0), (0, 0, 0), [(-1, -1, -1, 2, 1, 2, 0.2, rough(WAX, 0.1, 16)), (-0.5, -3, -0.5, 1, 2, 1, 0, rough(WAX, 0.1, 17)),
                                                       (-0.5, -4.2, -0.5, 1, 1, 1, -0.15, solid(FLAME), lit(FLAME, 0.9))],
                 when=["!chest"], halo=[0, -3.8, 0, 0.16, 0xFFA040])
    cand["third"] = True
    o.save()


# ------------------------------------------------------------------ the Sack Scarecrow (T)

def scarecrow():
    o = Outfit("scarecrow")
    SACK, PATCH1, PATCH2, STRAW, STRAW2, ROPE, THREAD = (156, 128, 84), (112, 92, 70), (132, 74, 52), (226, 192, 96), (190, 150, 66), (150, 120, 76), (40, 26, 20)
    sack = lambda seed: grime(burlap(SACK, seed), MUD, 0.35, seed + 1)
    shirt(o, patch(patch(stitches(sack(1), cols=(3, 4), c=(96, 76, 50)), 5, 2, 7, 5, PATCH1, "front", None), 1, 3, 4, 6, PATCH2, "back", None))
    sleeves(o, patch(sack(3), 1, 3, 2, 6, PATCH2, "front", None), length=9)
    trousers(o, patch(torn(sack(5), 6, 2, 0.5), 0, 4, 2, 7, PATCH1, "front", None), length=10)
    o.pair("leg", lambda p: o.cube(p, -2, 9, -2, 4, 3, 4, 0.32, lambda f, x, y, w, h: None if f == "up" else rough((70, 52, 36), 0.2, 6)(f, x, y, w, h)), when=["!feet"])
    straw = lambda seed: lambda f, x, y, w, h: mul(mix(STRAW, STRAW2, rnd(x, y, seed)), SHADOW[f]) if f in ("up", "down") or y < h - int(rnd(x, seed, len(f)) * h) else None
    # Straw at the cuffs, the ankles and the collar.
    o.arms(lambda p, x, w: o.cube(p, x, 8, -2, w, 4, 4, 0.55, straw(10)))
    o.pair("leg", lambda p: o.cube(p, -2, 9, -2, 4, 3, 4, 0.55, straw(11)), when=["!feet"])
    o.cube(o.piece("body", when=["!chest"]), -4, -1, -2, 8, 3, 4, (0.7, 0, 0.8), lambda f, x, y, w, h: None if f == "down" or f == "up" and 2 <= x <= 5 and 1 <= y <= 2 else straw(12)(f, x, y, w, h))
    # A rope at the waist.
    shirt(o, lambda f, x, y, w, h: mul(ROPE, SHADOW[f] * (1.1 if (x + y) % 2 else 0.85)) if f not in ("up", "down") and y == 9 else None, grow=0.5)
    # The sack over the head: eyes cut out, a grin sewn on, tied at the neck with straw coming out under the rope.
    FACE = ["........",
            "........",
            ".##..##.",
            ".##..##.",
            "........",
            "#.#.#.#.",
            ".######.",
            "#.#.#.#."]
    face = picture(sack(13), "front", FACE, {"#": lambda f, x, y, w, h: (16, 12, 10) if y < 4 else THREAD})
    p = head(o, lambda f, x, y, w, h: None if f == "down" else face(f, x, y, w, h), grow=0.75)
    o.cube(p, -4, -1.6, -4, 8, 1, 8, (0.95, 0, 0.95), lambda f, x, y, w, h: None if f in ("up", "down") else mul(ROPE, SHADOW[f] * (1.1 if (x + y) % 2 else 0.85)))
    o.cube(p, -4, -1, -4, 8, 2, 8, (1.25, 0, 1.25), lambda f, x, y, w, h: None if f in ("up",) or f == "down" and 1 <= x <= 6 and 1 <= y <= 6 else straw(14)(f, x, y, w, h))
    # The top of the sack, gathered and tied.
    o.cube(p, -1.5, -10.5, -1.5, 3, 2, 3, 0.1, sack(15))
    o.cube(p, -2, -11.5, -2, 4, 1, 4, 0, lambda f, x, y, w, h: None if f == "down" else sack(16)(f, x, y, w, h))
    o.save()


ALL = (butcher, hanged, drowned, flayed, cultist, scarecrow)

if __name__ == "__main__":
    for make in ALL:
        make()
