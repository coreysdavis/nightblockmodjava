"""The relic pets (0.190.0): paints the Blind Dog's and the Hand's skins and their two pictures for the Relic Shrine, and
makes their sounds (synthesised, and from the recordings in tools/wonder_sources). All our own.

Run from the project folder:  python tools/make_pets.py            skins and pictures
                              python tools/make_pets.py sounds     the sounds
                              python tools/make_pets.py preview x.png    both, drawn from the model's own numbers
The boxes come from PetModels.java, so a part's size is only ever written there.
"""
import random, re, sys
import numpy as np
from PIL import Image

A = "src/main/resources/assets/nightblock/"
SRC = open("src/main/java/dev/nightblock/PetModels.java", encoding="utf-8").read()


def parts(cls):
    """name -> (parent, pivot, turn, uv, corner, size), in order."""
    body = SRC[SRC.index("static final class %s " % cls):]
    body = body[:body.index("LayerDefinition.create(mesh")]
    out = {}
    for parent, name, nums in re.findall(r'part\((\w+), "(\w+)", ([^;]+)\);', body):
        n = [float(q) for q in nums.split(",")]
        out[name] = (parent, n[0:3], n[3:6], [int(q) for q in n[6:8]], n[8:11], [int(q) for q in n[11:14]])
    return out


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def paint(cls, size, painters, seed):
    rng = random.Random(seed)
    img = Image.new("RGBA", size)
    px = img.load()
    for name, (_, _, _, (u, v), _, (w, h, d)) in parts(cls).items():
        how = next((f for k, f in painters.items() if re.fullmatch(k, name)), None)
        if not how:
            continue
        for face, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            for y in range(fh):
                for x in range(fw):
                    c = how(face, x, y, fw, fh)
                    k = {"top": 1.08, "bottom": 0.7}.get(face, 1) * (1 + rng.uniform(-0.025, 0.025))
                    px[x0 + x, y0 + y] = tuple(max(0, min(255, int(q * k))) for q in c) + (255,)
    return img


# ------------------------------------------------------------------ the Blind Dog

COAT, COAT2, RIB = (52, 45, 44), (38, 33, 34), (70, 61, 58)
BARE, BARE2, HOLLOW = (206, 172, 158), (174, 136, 126), (184, 148, 137)
NOSE, WET, GUM, TOOTH, CLAW = (24, 20, 24), (92, 88, 100), (120, 40, 44), (226, 216, 190), (150, 140, 124)


def dog():
    def chest(f, x, y, w, h):
        if f in ("left", "right") and y > 1 and y < h - 1:
            return RIB if x % 2 == 0 and 2 <= y <= 6 else COAT          # ribs
        if f == "top":
            return RIB if x == w // 2 and y % 2 == 0 else COAT2         # the spine
        return COAT

    def skull(f, x, y, w, h):
        if f == "front":
            # Nothing but skin. Only two shallow hollows, grown over, say where eyes would be.
            if y == 2 and x in (1, 4):
                return HOLLOW
            return BARE
        front = x if f == "left" else w - 1 - x                         # how far back from the face
        if f in ("left", "right"):
            return BARE if front < 3 else BARE2 if front == 3 else COAT
        if f == "top":
            return BARE if y >= h - 3 else BARE2 if y == h - 4 else COAT
        return BARE2 if f == "bottom" else COAT

    def snout(f, x, y, w, h):
        if f in ("left", "right") and y == h - 1:
            return TOOTH if x % 2 == 0 else GUM                          # its lips do not close
        return GUM if f == "bottom" else BARE2 if f == "top" and y == h - 1 else BARE

    def nose(f, x, y, w, h):
        if f == "front" and y == 1 and x in (0, w - 1):
            return (4, 3, 5)
        return WET if f == "top" and y == 1 and x in (1, 2) else NOSE

    def jaw(f, x, y, w, h):
        return (TOOTH if (x + y) % 2 == 0 and (x in (0, w - 1) or y == h - 1) else GUM) if f == "top" else BARE2

    def leg(f, x, y, w, h):
        return mix(COAT, COAT2, y / h)
    return paint("Dog", (128, 64), {
        "body": chest, "loin": lambda f, x, y, w, h: RIB if f == "top" and x == 2 and y % 2 == 0 else mix(COAT, COAT2, 0.5),
        "neck": lambda f, x, y, w, h: COAT2 if f == "top" else COAT, "head": skull, "snout": snout, "nose": nose, "jaw": jaw,
        "ear_l": lambda f, x, y, w, h: BARE2 if f == "front" and y > 1 and x == 1 else COAT2, "tail": lambda f, x, y, w, h: COAT2,
        "leg_fl|leg_bl|shin_fl": leg, "paw_fl": lambda f, x, y, w, h: CLAW if f == "front" and x % 2 == 0 else COAT2}, 1)


# ------------------------------------------------------------------ the Hand

SKIN, SKIN2, VEIN, KNUCKLE, NAIL = (188, 168, 156), (164, 140, 132), (134, 128, 140), (158, 112, 104), (76, 60, 62)
GOLD, GOLD2, SHINE, BONE, FLESH, FLESH2 = (232, 180, 52), (176, 122, 30), (255, 238, 158), (230, 220, 194), (116, 30, 32), (74, 18, 22)


def hand():
    def palm(f, x, y, w, h):
        if f == "top":
            if y == h - 1 and x % 2 == 0:
                return KNUCKLE
            return VEIN if (x, y) in ((4, 0), (4, 1), (4, 2), (3, 3), (3, 4), (2, 5), (5, 3), (5, 4), (6, 5)) else SKIN
        return SKIN2 if f == "bottom" else SKIN

    def wrist(f, x, y, w, h):
        if f == "back":
            return FLESH2 if x in (0, w - 1) or y in (0, h - 1) else FLESH
        # the torn edge: uneven
        far = y if f == "top" else 99
        edge = (0, 1, 0, 2, 1, 0)[x % 6]
        if f in ("top", "bottom"):
            back = y if f == "top" else h - 1 - y
            return FLESH if back <= edge else VEIN if f == "top" and x in (2, 3) and back > 3 else SKIN
        back = w - 1 - x if f == "left" else x
        return FLESH if back <= (1, 0, 2, 1)[y % 4] else SKIN

    def finger(f, x, y, w, h):
        return KNUCKLE if f == "top" and y == 0 else SKIN2 if f == "bottom" else SKIN

    def tip(f, x, y, w, h):
        if f == "top" and y <= 2 or f == "front" and y == 0:
            return NAIL
        return SKIN2
    img = paint("Hand", (64, 64), {
        "palm": palm, "wrist": wrist, "bone": lambda f, x, y, w, h: (150, 120, 100) if f == "back" and (x, y) == (0, 1) else BONE,
        "index": finger, "index2": finger, "index3": lambda f, x, y, w, h: NAIL if f == "top" and y >= h - 2 else SKIN2 if f in ("bottom", "front") else SKIN,
        "band": lambda f, x, y, w, h: SHINE if f == "top" and x == 1 else GOLD2 if f == "bottom" else GOLD,
        "thumb": finger, "thumb2": lambda f, x, y, w, h: NAIL if f == "top" and y >= h - 2 else SKIN}, 2)
    return img


# ------------------------------------------------------------------ the Lantern Moth

FUR, FUR2, WING, WING2, RIM = (196, 182, 156), (150, 134, 110), (206, 196, 172), (168, 150, 122), (84, 66, 52)
FACE, FACE2, LID, LIP, EYE, PUPIL = (214, 190, 174), (182, 152, 140), (104, 72, 72), (150, 92, 90), (246, 240, 224), (14, 10, 12)
LAMP, LAMP2, HOT = (232, 140, 40), (150, 76, 24), (255, 214, 120)


def moth(glow=False):
    def head(f, x, y, w, h):
        if f == "front":
            if y == 0:
                return FUR2
            if y == 2 and x in (0, 1, 3, 4):
                return LID                                              # closed: one dark line each
            if y == 3 and x == 2:
                return FACE2                                            # the nose
            if y == 4 and 1 <= x <= 3:
                return LIP
            return FACE2 if y == 5 else FACE
        return FUR2 if (x + y) % 2 else FUR

    def eyes(f, x, y, w, h):
        return EYE if x in (0, 4) else PUPIL if x in (1, 3) else FACE

    def lamp(f, x, y, w, h):
        if f == "front":
            return RIM
        along = y if f in ("top", "bottom") else 0
        ring = (h - 1 - y if f == "top" else y) if f in ("top", "bottom") else (x if f == "left" else w - 1 - x)
        return RIM if f != "back" and ring % 3 == 0 else HOT if f == "back" else LAMP

    def wing(right, low):
        def how(f, x, y, w, h):
            if f not in ("top", "bottom"):
                return RIM
            out = (w - 1 - x if right else x) / (w - 1)                 # 0 at the body
            fore = y / (h - 1) if f == "bottom" else 1 - y / (h - 1)    # 0 at the front edge
            if out > 0.92 or (fore > 0.93 if not low else fore > 0.9):
                return RIM
            if abs(out - 0.62) < 0.07:
                return WING2
            return mix(FUR, WING, out) if out < 0.5 else WING
        return how
    img = paint("Moth", (64, 64), {"body": lambda f, x, y, w, h: FUR2 if (x + y) % 3 == 0 else FUR, "head": head, "eyes": eyes, "ant_l": lambda f, x, y, w, h: FUR2 if y % 2 else RIM,
        "tail": lamp, "wing_l": wing(False, False), "wing_r": wing(True, False), "low_l": wing(False, True), "low_r": wing(True, True)}, 3)
    if not glow:
        return img
    # What shines: the lamp between its rings, and the whites of its eyes.
    out = Image.new("RGBA", img.size)
    ps = parts("Moth")
    for name in ("tail", "eyes"):
        (u, v), (w, h, d) = ps[name][3], ps[name][5]
        for f, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            for y in range(y0, y0 + fh):
                for x in range(x0, x0 + fw):
                    c = img.getpixel((x, y))
                    if c[0] > 170 and (name == "tail" or f == "front"):
                        out.putpixel((x, y), c if name == "tail" else tuple(int(q * 0.8) for q in c[:3]) + (255,))
    return out


# ------------------------------------------------------------------ the Pallid Hen

PALE, PALE2, PIMPLE, QUILL, STITCH = (222, 196, 186), (196, 162, 154), (204, 172, 164), (232, 228, 218), (34, 26, 28)
SHANK, BEAK, COMB, DEAD = (150, 132, 96), (126, 104, 74), (128, 96, 104), (206, 206, 196)


def hen():
    def body(f, x, y, w, h):
        if f == "front":
            # Sewn up the middle, with big black stitches.
            if x == 3:
                return (150, 78, 78)
            return STITCH if y % 2 == 1 and x in (2, 4) else PALE
        if f == "bottom":
            return STITCH if y % 2 == 1 and x in (2, 4) else (150, 78, 78) if x == 3 else PALE2
        if f == "top":
            return QUILL if y < 4 else PALE2 if x == 3 else PALE        # a few feathers left at the back
        back = x if f == "left" else w - 1 - x
        if f in ("left", "right") and back >= 6 and y < 4 or f == "back" and y < 5:
            return QUILL
        return PIMPLE if x % 3 == 1 and y % 3 == 1 else PALE

    def head(f, x, y, w, h):
        front = x if f == "left" else w - 1 - x
        if f in ("left", "right") and y == 1 and front == 1:
            return DEAD                                                 # a clouded eye
        return PALE2 if f == "top" else PALE
    return paint("Hen", (64, 64), {"body": body, "bulge": lambda f, x, y, w, h: mix(PALE, (226, 150, 146), 0.5) if f in ("left", "right") and 0 < x < w - 1 and 0 < y < h - 1 else PALE,
        "wing_l": lambda f, x, y, w, h: QUILL if y == h - 1 else PALE2, "tail": lambda f, x, y, w, h: QUILL if x % 2 == 0 else (190, 186, 176),
        "neck": lambda f, x, y, w, h: PALE2 if y % 3 == 2 else PALE, "head": head, "beak": lambda f, x, y, w, h: BEAK, "comb|wattle": lambda f, x, y, w, h: COMB,
        "leg_l|foot_l": lambda f, x, y, w, h: SHANK}, 4)


# ------------------------------------------------------------------ the good dogs: twice as fine, for their eyes

TAN, TAN2, CREAM, SADDLE, SADDLE2 = (196, 140, 82), (164, 108, 60), (226, 188, 138), (44, 36, 34), (62, 50, 44)
BLACK, BLACK2, WHITE, WHITE2, PINK, TONGUE = (38, 38, 44), (54, 54, 62), (244, 242, 238), (222, 218, 214), (226, 160, 156), (236, 124, 136)
IRIS, DARK, GLINT = (122, 74, 34), (18, 12, 12), (255, 255, 255)


def fine(img, cls, left, top, iris, rim):
    """Twice the size, and two round brown eyes with a light in them on the front of the head (in fine pixels from its corner)."""
    img = img.resize((img.width * 2, img.height * 2), 0)
    (u, v), (w, h, d) = parts(cls)["head"][3], parts(cls)["head"][5]
    x0, y0 = (u + d) * 2, (v + d) * 2
    eye = ["rrrr", "rgdr", "ridr", "rddr", "rrrr"]
    for side in (0, 1):
        for y, row in enumerate(eye):
            for x, c in enumerate(row):
                corner = x in (0, 3) and y in (0, 4)
                px = x0 + (left + x if side == 0 else w * 2 - 1 - left - x)
                if side == 1 and c == "g":
                    c = "d"                                             # the light falls from one side on both
                elif side == 1 and (x, y) == (2, 1):
                    c = "g"
                if not corner:
                    img.putpixel((px, y0 + top + y), {"r": rim, "g": GLINT, "d": DARK, "i": iris}[c] + (255,))
    return img


def shepherd():
    def side(x, y, w, h, deep):
        return SADDLE if y < deep else SADDLE2 if y == deep and x % 2 else TAN if y < h - 1 else CREAM

    def trunk(f, x, y, w, h):
        if f == "top":
            return SADDLE
        if f == "bottom":
            return CREAM
        return side(x, y, w, h, 4) if f in ("left", "right") else CREAM if f == "front" and 2 <= x <= 4 else TAN

    def head(f, x, y, w, h):
        if f == "front":
            return SADDLE2 if y == 0 else TAN if y < 4 else CREAM
        if f == "top":
            return SADDLE2
        return TAN2 if f == "back" or y < 2 else TAN if y < 5 else CREAM

    def ear(f, x, y, w, h):
        return PINK if f == "front" and y > 0 and x == 1 else SADDLE if f != "front" else TAN2
    img = paint("Shepherd", (128, 64), {"body|loin": trunk, "neck": lambda f, x, y, w, h: SADDLE if f == "top" else CREAM if f in ("bottom", "front") else TAN2 if y < 2 else TAN,
        "collar": lambda f, x, y, w, h: (196, 44, 48), "tag": lambda f, x, y, w, h: GOLD, "head": head,
        "snout": lambda f, x, y, w, h: SADDLE if f in ("top", "front") or y == 0 else SADDLE2, "nose": lambda f, x, y, w, h: (16, 14, 16), "jaw": lambda f, x, y, w, h: (150, 74, 74) if f == "top" else SADDLE2,
        "tongue": lambda f, x, y, w, h: TONGUE, "ear_l": ear, "tail": lambda f, x, y, w, h: SADDLE if f == "top" or f == "back" else TAN2 if f != "bottom" else CREAM,
        "leg_fl|shin_bl": lambda f, x, y, w, h: TAN if y < h // 2 else mix(TAN, CREAM, .5), "leg_bl": lambda f, x, y, w, h: SADDLE2 if y == 0 else TAN, "paw_fl|paw_bl": lambda f, x, y, w, h: CREAM}, 5)
    return fine(img, "Shepherd", 1, 2, IRIS, SADDLE)


def pit():
    def trunk(f, x, y, w, h):
        if f == "front":
            return WHITE if 2 <= x <= w - 3 or y >= h - 2 else BLACK     # the shirt front
        if f == "bottom":
            return WHITE2
        return WHITE if f in ("left", "right") and y == h - 1 else BLACK2 if f == "top" and x in (w // 2 - 1, w // 2) else BLACK

    def head(f, x, y, w, h):
        if f == "front":
            return WHITE if x in (3, 4) or y == h - 1 and 1 < x < 6 else BLACK
        if f == "top":
            return WHITE if x in (3, 4) and y >= h - 3 else BLACK
        return WHITE if f == "bottom" else BLACK
    img = paint("PitBull", (128, 64), {"body|loin": trunk, "neck": lambda f, x, y, w, h: WHITE if f in ("bottom", "front") else BLACK,
        "collar": lambda f, x, y, w, h: (40, 126, 206), "tag": lambda f, x, y, w, h: GOLD, "head": head, "snout": lambda f, x, y, w, h: WHITE2 if f in ("left", "right") and y == h - 1 else WHITE,
        "nose": lambda f, x, y, w, h: (22, 20, 24), "jaw": lambda f, x, y, w, h: (176, 92, 96) if f == "top" else WHITE2, "tongue": lambda f, x, y, w, h: TONGUE,
        "ear_l": lambda f, x, y, w, h: PINK if f == "bottom" else BLACK2, "ear_r": lambda f, x, y, w, h: PINK if f == "bottom" else BLACK2, "tail": lambda f, x, y, w, h: WHITE if f in ("top", "bottom") and y < 2 or f == "back" else BLACK,
        "leg_fl": lambda f, x, y, w, h: WHITE if y >= h - 3 else BLACK, "leg_bl": lambda f, x, y, w, h: BLACK, "shin_bl": lambda f, x, y, w, h: WHITE if y > 1 else BLACK, "paw_fl|paw_bl": lambda f, x, y, w, h: WHITE}, 6)
    return fine(img, "PitBull", 1, 1, IRIS, BLACK2)


# ------------------------------------------------------------------ pictures for the list: a face, a ring, a moth, an egg

def picture(rows, colours):
    img = Image.new("RGBA", (16, 16))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c != ".":
                img.putpixel((x, y), colours[c] + (255,))
    return img


def pictures():
    face = ["................", "..dd........dd..", "..dDd......dDd..", "..dDDddddddDDd..", "...dDDDDDDDDd...", "...dpppppppPd...", "...pppppppppp...",
            "...pssppppssp...", "...pssppppssp...", "...pppppppppp...", "....pppnnppp....", "....ppnnnnpp....", ".....pnnnnp.....", ".....ttttttt....".replace("ttttttt.", "tgtgtg.."),
            "......pppp......", "................"]
    dogp = picture([(r + "." * 16)[:16] for r in face], {"d": (30, 26, 27), "D": COAT, "p": BARE, "P": BARE, "s": HOLLOW, "n": NOSE, "t": TOOTH, "g": GUM})
    ring = ["................", "................", "......oooo......", "....oogGGgoo....", "...ogGsGGGGgo...", "..ogGo....oGgo..", "..oGo......oGo..", ".ogG........Ggo.",
            ".ogG........Ggo.", "..oGo......oGo..", "..ogGo....oGgo..", "...ogGGGGGGgo...", "....oogGGgoo....", "......oooo......", "................", "................"]
    mothp = ["................", "................", ".....a....a.....", "......a..a......", ".www..ffff..www.", "wWWWw.ffff.wWWWw", "wWWWWwllllwWWWWw", "wWWwWwffffwWwWWw", ".wWwWwfmmfwWwWw.",
             ".wWWWwffffwWWWw.", "..wWWw.LL.wWWw..", "..wWw.LhhL.wWw..", "...w..LhhL..w...", "......LhhL......", ".......LL.......", "................"]
    egg = ["................", "......oooo......", ".....oeeeeo.....", "....oeseeeeo....", "....oeseeeeo....", "...oeseeeeeeo...", "...oeeekeeeeo...", "...oeekkkeeeo...", "..oeeeekekeeeo..",
           "..oeekkkkkkeeo..", "..oeeeekekeeeo..", "...oeekkkeeeo...", "...oeeekeeeeo...", "....oeeeeeeo....", ".....oooooo.....", "................"]
    shep = ["................", "..s..........s..", "..ss........ss..", "..sps......sps..", "..spps.ss.spps..", "..ssssssssssss..", "...tttttttttt...", "...tgettttget...",
            "...teettttee.t..".replace(" ", "")[:16], "...tttssssttt...", "...ccssnnsscc...", "....cssnnssc....", ".....ssssss.....", "......crrc......", ".......rr.......", "................"]
    shep[8] = "...teetttteet..."
    pitp = ["................", "................", "....kkkwwkkk....", ".llkkkkwwkkkkll.", "llpkkkkwwkkkkpll", "lp.kgekwwkgek.pl", "...keekwwkeek...", "...kkkwwwwkkk...",
            "...kkwwnnwwkk...", "...kwwwnnwwwk...", "...wwwwwwwwww...", "....wkkwwkkw....", ".....wwrrww.....", ".......rr.......", "................", "................"]
    return (dogp, picture(ring, {"o": (96, 62, 16), "g": GOLD2, "G": GOLD, "s": SHINE}),
            picture(mothp, {"a": RIM, "w": RIM, "W": WING, "f": FACE, "l": LID, "m": LIP, "L": LAMP, "h": HOT}),
            picture(egg, {"o": (120, 92, 86), "e": PALE, "s": (246, 232, 226), "k": STITCH}),
            picture(shep, {"s": SADDLE, "p": PINK, "t": TAN, "c": CREAM, "e": DARK, "g": GLINT, "n": (16, 14, 16), "r": TONGUE}),
            picture(pitp, {"k": BLACK, "p": PINK, "w": WHITE, "e": DARK, "i": IRIS, "g": GLINT, "n": (16, 14, 16), "r": TONGUE, "l": BLACK2}))


# ------------------------------------------------------------------ a preview: the boxes, flat shaded

def turn(r):
    (cx, cy, cz), (sx, sy, sz) = np.cos(r), np.sin(r)
    X = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
    Y = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]])
    Z = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]])
    return Z @ Y @ X


def draw(cls, img, yaw, pitch, size=420, zoom=13.0, pose=None):
    tex = np.asarray(img).astype(float)
    fineness = 2 if img.width == 256 else 1
    colour, depth = np.full((size, size, 3), (58, 56, 64), float), np.full((size, size), 1e9)
    view = turn(np.array([pitch, 0, 0])) @ turn(np.array([0, yaw, 0]))
    frames = {"root": (np.eye(3), np.zeros(3))}
    for name, (parent, piv, rot, (u, v), corner, (w, h, d)) in parts(cls).items():
        R0, T0 = frames[parent]
        R, T = R0 @ turn(np.array(rot) + np.array((pose or {}).get(name, (0, 0, 0)))), T0 + R0 @ np.array(piv)
        frames[name] = (R, T)
        c = np.array(corner)
        for face, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            n = 24
            a, b = np.meshgrid((np.arange(fw * n) + .5) / n, (np.arange(fh * n) + .5) / n)
            o = np.zeros_like(a)
            # entity's right is -x; the skin's front runs from its right to its left
            q, m = {"front": ((a, b, o), (0, 0, -1)), "back": ((w - a, b, o + d), (0, 0, 1)), "right": ((o, b, d - a), (-1, 0, 0)), "left": ((o + w, b, a), (1, 0, 0)),
                    "top": ((a, o, d - b), (0, -1, 0)), "bottom": ((a, o + h, d - b), (0, 1, 0))}[face]
            P = np.stack([k.ravel() for k in q], 1) + c
            P = (P @ R.T + T - np.array([0, 15, 0])) @ view.T
            N = view @ R @ np.array(m, float)
            if N[2] > 0:
                continue
            light = 0.62 + 0.38 * max(0, float((R @ np.array(m, float)) @ np.array([-.35, -.85, -.4])))
            col = tex[((y0 + b) * fineness).astype(int).ravel(), ((x0 + a) * fineness).astype(int).ravel(), :3] * light
            X, Y = (size / 2 + P[:, 0] * zoom).astype(int), (size / 2 + P[:, 1] * zoom).astype(int)
            ok = (X >= 0) & (X < size) & (Y >= 0) & (Y < size)
            i = np.where(ok)[0]
            i = i[np.argsort(-P[i, 2], kind="stable")]                   # the nearest is written last
            best = np.full((size, size), 1e9)
            best[Y[i], X[i]] = P[i, 2]
            face_colour = np.zeros_like(colour)
            face_colour[Y[i], X[i]] = col[i]
            near = best < depth
            depth[near], colour[near] = best[near], face_colour[near]
    return Image.fromarray(colour.clip(0, 255).astype("uint8"))


def preview3(path, s, p):
    """The good dogs."""
    shots = [draw("Shepherd", s, .7, .25), draw("Shepherd", s, 0, .1), draw("Shepherd", s, 1.5, .1), draw("PitBull", p, .7, .25), draw("PitBull", p, 0, .1), draw("PitBull", p, 1.5, .1)]
    sheet = Image.new("RGB", (420 * 3, 840))
    for i, q in enumerate(shots):
        sheet.paste(q, (i % 3 * 420, i // 3 * 420))
    for i, q in enumerate(pictures()[4:]):
        q = q.resize((80, 80), 0)
        sheet.paste(q, (10 + i * 90, 750), q)
    sheet.save(path)


def preview2(path, m, h):
    """The Moth and the Hen."""
    awake = {"head": (-.1, 0, 0)}
    shots = [draw("Moth", m, .5, .35, zoom=17, pose={"head": (.3, 0, .15)}), draw("Moth", m, 0, .05, zoom=17, pose=awake), draw("Moth", m, 2.5, .5, zoom=17),
             draw("Hen", h, .6, .25, zoom=20), draw("Hen", h, 0, .1, zoom=20), draw("Hen", h, -1.3, .15, zoom=20)]
    sheet = Image.new("RGB", (420 * 3, 840))
    for i, s in enumerate(shots):
        sheet.paste(s, (i % 3 * 420, i // 3 * 420))
    for i, p in enumerate(pictures()[2:]):
        p = p.resize((80, 80), 0)
        sheet.paste(p, (10 + i * 90, 750), p)
    sheet.save(path)


def preview(path, d, h):
    point = {"neck": (.65, 0, 0), "head": (-.65, 0, 0), "tail": (.82, 0, 0), "leg_fr": (-.9, 0, 0), "shin_fr": (1.7, 0, 0), "jaw": (.42, 0, 0)}
    shots = [draw("Dog", d, .7, .3), draw("Dog", d, 0, .1), draw("Dog", d, 1.5, .1, pose=point), draw("Hand", h, .6, .55, zoom=16), draw("Hand", h, 0.0, .3, zoom=16), draw("Hand", h, 2.6, .5, zoom=16)]
    sheet = Image.new("RGB", (420 * 3, 840))
    for i, s in enumerate(shots):
        sheet.paste(s, (i % 3 * 420, i // 3 * 420))
    sheet.save(path)


# ------------------------------------------------------------------ sounds

def sounds():
    import make_gear_sounds as g
    import wonder_synth as s

    def throat(r, n, f0, f1, shape, rough, wet):
        """A growl: a buzzing voice opened and shut twenty-odd times a second, through a long throat."""
        f = np.linspace(f0, f1, s.ns(n)) * (1 + 0.05 * np.interp(np.arange(s.ns(n)), np.linspace(0, s.ns(n), 14), r.standard_normal(14)))
        ph = np.cumsum(f) / s.SR
        saw = 2 * (ph % 1) - 1
        flap = np.clip(np.sin(2 * np.pi * np.cumsum(f * 0.34) / s.SR) * 1.6 + 0.35, 0, 1) ** 0.8
        y = (saw + wet * s.noise(r, n)[:len(saw)] * 0.5) * (1 - rough + rough * flap)
        y = s.band(y, 110, 620) * 1.0 + s.band(y, 800, 1500) * 0.5 + s.band(y, 2100, 3300) * 0.22
        return s.drive(y / (np.abs(y).max() + 1e-9), 2.2) * shape

    def growl(r):
        return throat(r, 1.9, 78, 66, s.curve(1.9, (0, 0), (0.25, 1), (1.2, 0.85), (1.9, 0)), 0.8, 0.5)

    def snarl(r):
        a = throat(r, 1.3, 104, 82, s.curve(1.3, (0, 0), (0.1, 1), (0.8, 0.9), (1.3, 0)), 0.9, 1.0)
        snap = s.low(s.clip("crack", -6, 0.12), 4200)
        return s.stack(1.6, (a, 0, 0), (snap, 1.22, -5), (g.grains(r, 1.0, 20, g.tick(900, 3000, 0.008), s.curve(1.0, (0, 0), (0.3, 1), (1.0, 0))), 0.1, -16))

    def sniff(r):
        one = lambda n, k: g.rush(r, n, 500, s.curve(n, (0, 1800), (n * 0.7, 4200 * k), (n, 2600), log=True), s.curve(n, (0, 0), (n * 0.6, 1), (n, 0)))
        return s.stack(1.1, (one(0.13, 1), 0, -3), (one(0.12, 1.1), 0.2, -2), (one(0.15, 1.2), 0.39, 0), (g.rush(r, 0.35, 200, 1100, s.curve(0.35, (0, 0), (0.08, 1), (0.35, 0))), 0.66, -5))

    def whine(r):
        n = 1.1
        f = s.curve(n, (0, 620), (0.18, 980), (0.5, 760), (n, 420), log=True)
        ph = 2 * np.pi * np.cumsum(f) / s.SR
        y = (np.sin(ph) + 0.35 * np.sin(2 * ph) + 0.12 * np.sin(3 * ph)) * s.curve(n, (0, 0), (0.06, 1), (0.5, 0.6), (n, 0))
        return y + s.band(s.noise(r, n)[:len(y)], 900, 3000) * 0.06 * s.curve(n, (0, 0), (0.1, 1), (n, 0))[:len(y)]

    def tap(r):
        k = s.low(s.clip("knock", 9, 0.12), 3800)
        nail = s.low(s.clip("click", 2, 0.05), 6000)
        return s.stack(0.5, *[(q, at, db) for i, at in enumerate((0, 0.075, 0.145, 0.235)) for q, db in ((k, -i % 3 * -1.5), (nail, -9))])

    def grab(r):
        return s.stack(0.5, (s.low(s.clip("rubber", 2, 0.25), 2200), 0, 0), (s.low(s.clip("knock", 6, 0.15), 2600), 0.03, -4), (s.low(s.clip("ring", 8, 0.35), 8000), 0.05, -13))

    def snaps(r):
        c = s.low(s.clip("crack", -3, 0.12), 5200)
        return s.stack(0.9, (c, 0, 0), (c, 0.06, -3), (c, 0.15, -1), (s.low(s.clip("rubber", -6, 0.3), 1300), 0.02, -3), (s.low(s.clip("ring", 5, 0.5), 9000), 0.3, -9))

    def flutter(r):
        n = 1.3
        beat = np.clip(np.sin(2 * np.pi * 15 * np.arange(s.ns(n)) / s.SR), 0, 1) ** 1.5
        return g.rush(r, n, 140, 1500, s.curve(n, (0, 0), (0.3, 1), (0.9, 0.7), (n, 0)))[:len(beat)] * beat

    def call(r):
        # a sleeper waking: a breath drawn in, then a small cold bell
        n = 0.7
        gasp = g.rush(r, n, 350, s.curve(n, (0, 900), (0.5, 3000), (n, 1400), log=True), s.curve(n, (0, 0), (0.5, 1), (n, 0)))
        return s.stack(2.0, (gasp, 0, -2), (s.low(s.clip("ring", -5, 0.6), 5000), 0.55, -3), (s.low(s.clip("bell", 14, 1.3), 4200), 0.55, -7), (flutter(r), 0.3, -9))

    def moth_dies(r):
        return s.stack(1.4, (s.low(s.clip("glass_b", -5, 0.5), 5000), 0, 0), (flutter(r), 0.05, -3), (g.rush(r, 0.8, 200, s.curve(0.8, (0, 1800), (0.8, 400), log=True), s.curve(0.8, (0, 0), (0.1, 1), (0.8, 0))), 0.3, -6))

    def bawk(r, n, f0, f1, wet=0.5):
        return throat(r, n, f0, f1, s.curve(n, (0, 0), (0.02, 1), (n * 0.5, 0.7), (n, 0)), 0.35, wet)

    def cluck(r):
        # a hen's three notes, too low and too slow
        return s.stack(1.4, (bawk(r, 0.16, 250, 190), 0, -3), (bawk(r, 0.14, 240, 200), 0.34, -4), (bawk(r, 0.42, 300, 170, 0.8), 0.68, 0))

    def inside(r):
        # a big slow breath through a thin wall, and something wet that turns over
        out = [g.rush(r, n, 90, hz, s.curve(n, (0, 0), (n * 0.45, 1), (n, 0))) for n, hz in ((1.1, 700), (1.3, 480))]
        return s.stack(3.0, (out[0], 0, 0), (out[1], 1.25, 1), (s.low(s.clip("rubber", -12, 0.4), 700), 1.1, -2), (s.low(s.clip("drip", -14, 0.4), 800), 2.3, -5))

    def lay(r):
        return s.stack(1.0, (bawk(r, 0.3, 230, 340, 0.6), 0, 0), (s.low(s.clip("drip", -6, 0.3), 2200), 0.34, 0), (s.low(s.clip("knock", 4, 0.15), 1800), 0.42, -5))

    def hen_dies(r):
        return s.stack(1.9, (bawk(r, 0.7, 420, 150, 1.0), 0, 0), (s.low(s.clip("rubber", -8, 0.4), 1500), 0.45, -3), (inside(r), 0.6, -4))
    g.save({"pet_moth_flutter": (flutter, -27, "Wings flutter", 0), "pet_moth_call": (call, -18, "The Moth wakes: somebody is down", 32), "pet_moth_dies": (moth_dies, -19, "The Moth goes out", 0),
            "pet_hen_cluck": (cluck, -23, "The Hen clucks, slowly", 0), "pet_hen_inside": (inside, -25, "Something breathes in the Hen", 0),
            "pet_hen_egg": (lay, -21, "The Hen lays an egg", 0), "pet_hen_dies": (hen_dies, -18, "The Hen screams", 0)})
    g.save({"pet_dog_growl": (growl, -18, "Blind Dog growls at something", 24), "pet_dog_snarl": (snarl, -15, "Blind Dog snarls: it is close", 24),
            "pet_dog_sniff": (sniff, -24, "Blind Dog sniffs", 0), "pet_dog_dies": (whine, -19, "Blind Dog whines", 0),
            "pet_hand_tap": (tap, -24, "Fingers patter", 0), "pet_hand_grab": (grab, -21, "The Hand grabs something", 0), "pet_hand_dies": (snaps, -18, "Knuckles break", 0)})


if __name__ == "__main__":
    what = sys.argv[1] if len(sys.argv) > 1 else ""
    if what == "sounds":
        sys.path.insert(0, "tools")
        sounds()
    else:
        d, h = dog(), hand()
        m, n = moth(), hen()
        if what == "preview":
            preview(sys.argv[2], d, h)
        elif what == "preview2":
            preview2(sys.argv[2], m, n)
        elif what == "preview3":
            preview3(sys.argv[2], shepherd(), pit())
        else:
            d.save(A + "textures/entity/blind_dog.png")
            h.save(A + "textures/entity/crawling_hand.png")
            m.save(A + "textures/entity/lantern_moth.png")
            moth(True).save(A + "textures/entity/lantern_moth_eyes.png")
            n.save(A + "textures/entity/pallid_hen.png")
            shepherd().save(A + "textures/entity/german_shepherd.png")
            pit().save(A + "textures/entity/pit_bull.png")
            for name, img in zip(("blind_dog", "hand", "lantern_moth", "pallid_hen", "german_shepherd", "pit_bull"), pictures()):
                img.save(A + "textures/item/pet_%s.png" % name)
