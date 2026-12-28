"""Paints the Choir (0.169.0). All our own.  Run from the project folder:  python tools/make_choir.py
UV layout: ChoirModel.java (128x128). choir_glow.png is only what shines: the inside of the open mouths.
"""
import random
from PIL import Image

OUT = "src/main/resources/assets/nightblock/textures/entity/"
rng = random.Random(169)
img = Image.new("RGBA", (128, 128)); px = img.load()
glow = Image.new("RGBA", (128, 128)); gl = glow.load()
LINEN, FOLD, THREAD, RED, DEEP = (214, 208, 192), (176, 168, 152), (26, 20, 24), (120, 22, 28), (78, 14, 20)
SKINS = [(196, 186, 172), (206, 190, 178), (178, 172, 162), (190, 176, 158), (204, 198, 188)]
HAIR = [None, (30, 24, 24), (112, 106, 100), (74, 48, 32), None]          # bald, black, grey, brown, bald
HEADS = [(0, 0), (28, 0), (56, 0), (84, 0), (0, 13)]
JAWS = [(28, 13), (56, 13), (84, 13), (0, 26), (28, 26)]


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def box(u, v, w, h, d, paint, noise=.03, to=None):
    for n, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
        for y in range(fh):
            for x in range(fw):
                c = paint(n, x, y, fw, fh)
                if c:
                    k = {"top": 1.06, "bottom": 0.75}.get(n, 1) + rng.uniform(-noise, noise) if to is None else 1
                    (to or px)[x0 + x, y0 + y] = tuple(max(0, min(255, int(q * k))) for q in c) + (255,)


def dim(c, k): return tuple(int(q * k) for q in c)


MOUTH, TOOTH = (46, 6, 10), (226, 214, 184)
for i, (u, v) in enumerate(HEADS):
    s, h = SKINS[i], HAIR[i]

    def head(n, x, y, w, hh):
        if n == "bottom": return TOOTH if y == 0 and 0 < x < w - 1 else MOUTH
        if n == "top": return h or s
        if n == "back": return h or s
        if n in ("left", "right"):
            back = x > 3 if n == "left" else x < 3
            return h if h and (y < 2 or back) else dim(s, .92) if y == 4 else s
        if h and (y == 0 or y == 1 and x in (0, 6)): return h
        if y == 2 and x in (1, 2, 4, 5): return dim(s, .62)               # brows drawn up in song
        if y == 3 and x in (1, 2, 4, 5): return THREAD                    # shut
        if y == 4 and x in (1, 5): return dim(s, .74)
        if y == 4 and x == 3 or y == 3 and x == 3: return dim(s, .88)
        return s
    box(u, v, 7, 6, 7, head)
    u, v = JAWS[i]

    def jaw(n, x, y, w, hh):
        if n == "top": return TOOTH if y == hh - 1 and 0 < x < w - 1 else (128, 34, 40) if 2 <= x <= 4 and y > 2 else MOUTH
        if n == "front": return dim(s, .7) if y == 0 else dim(s, .9) if y == 2 else s
        return h if h and i != 2 and n == "back" else dim(s, .93)
    box(u, v, 7, 3, 7, jaw)
    for n, (x0, y0, w, hh) in faces(u, v, 7, 3, 7).items():
        if n == "top":
            for y in range(1, 4):
                for x in range(2, w - 2): gl[x0 + x, y0 + y] = (46, 16, 8, 255)
    u, v = HEADS[i]
    x0, y0, w, hh = faces(u, v, 7, 6, 7)["bottom"]
    for y in range(hh - 4, hh - 1):
        for x in range(2, w - 2): gl[x0 + x, y0 + y] = (46, 16, 8, 255)

# the throat: dark, and something burns far down in it
def deep(n, x, y, w, h):
    if n != "front": return (40, 6, 10)
    return ((60, 10, 12), (120, 34, 18), (226, 140, 58))[min(x, w - 1 - x) if y == 1 else 0]


def ember(n, x, y, w, h):
    return ((14, 2, 2), (92, 30, 12), (235, 142, 54))[min(x, w - 1 - x) if y == 1 else 0] if n == "front" else None


box(104, 84, 5, 3, 4, deep, 0)
box(104, 84, 5, 3, 4, ember, 0, gl)
for x in range(7):                                                 # teeth, above and below
    if x in (0, 6): continue
    px[112 + x, 13] = dim(TOOTH, .82 + .18 * (x % 2)) + (255,)
    px[112 + x, 15] = dim(TOOTH, .74 + .18 * (x % 2)) + (255,)
# A silenced face, twice as fine as the rest: eyes wide open on whoever looks, and sutures through the lips.
for left in (1, 8):
    for x in range(5):
        px[76 + left + x, 100] = (112, 88, 84, 255)                  # the lids drawn back as far as they go
        px[76 + left + x, 104] = (70, 40, 42, 255)
        for y in range(3):
            edge, dot = x in (0, 4) and y != 1, x == 2 and y == 1
            px[76 + left + x, 101 + y] = ((70, 40, 42) if edge else (6, 3, 5) if dot else (206, 160, 148) if x in (0, 4) else (228, 220, 202)) + (255,)
            gl[76 + left + x, 101 + y] = (0, 0, 0, 255) if edge or dot else (72, 68, 60, 255)
for x in range(1, 13): px[76 + x, 112 + (x in (1, 2, 11, 12))] = (96, 20, 26, 255)
for x in (2, 5, 8, 11):
    for y in range(-2, 3): px[76 + x, 112 + y + (x in (2, 11))] = THREAD + (255,)

box(56, 26, 7, 9, 1, lambda n, x, y, w, h: HAIR[1] if y < h - 1 - (x * 5 % 3) or n in ("top", "bottom") else None)     # long black hair
box(76, 26, 5, 5, 1, lambda n, x, y, w, h: HAIR[2] if y < h - abs(x - w // 2) or n in ("top", "bottom") else None)      # a grey beard

def gown(tone, hem):
    """One singer's gown; at both edges half of the stitches that hold it to its neighbour."""
    def paint(n, x, y, w, h):
        if n == "top": return dim(LINEN, tone)
        if n == "bottom": return DEEP
        if y >= h - hem + (x * 3 % 4 == 0): return DEEP if x % 3 == 0 else RED     # the cassock under the surplice
        if y == h - hem - 1: return dim(FOLD, tone)
        if n in ("front", "back"):
            edge = min(x, w - 1 - x)
            if edge == 0: return THREAD if y % 5 != 2 else dim(FOLD, tone * .8)
            if edge == 1 and y % 5 == 0: return THREAD
            return dim(FOLD, tone) if x == 2 and y > 6 or x == 4 and y > 11 else dim(LINEN, tone)
        return dim(FOLD if x % 3 == 0 else LINEN, tone * .93)
    return paint


for (u, v), h, tone, hem in zip(((0, 36), (38, 36), (0, 80), (38, 80)), (31, 28, 30, 32), (1.0, .8, .9, .7), (8, 11, 6, 9)): box(u, v, 6, h, 12, gown(tone, hem))
box(82, 36, 3, 6, 3, lambda n, x, y, w, h: (176, 164, 152) if x != 1 else (150, 136, 126))
box(96, 36, 5, 9, 5, lambda n, x, y, w, h: RED if y >= h - 1 and n not in ("top", "bottom") else FOLD if x % 2 else LINEN)
box(82, 46, 3, 4, 3, lambda n, x, y, w, h: SKINS[1] if x % 2 == 0 or y < 2 else dim(SKINS[1], .7))
box(82, 54, 3, 15, 3, lambda n, x, y, w, h: LINEN if y < 8 else RED if y == 8 else SKINS[2] if y < 14 else (40, 30, 30))
box(96, 52, 8, 10, 1, lambda n, x, y, w, h: (58, 16, 18) if n == "front" and not (3 <= x <= 4 and 2 <= y <= 7 or 1 < y == 4 and 2 <= x <= 5) else (168, 132, 60) if n == "front"
    else (230, 220, 190) if n == "back" and (y % 2 or x in (0, 7)) else (92, 78, 62) if n == "back" else (210, 200, 170))
box(96, 64, 3, 2, 5, lambda n, x, y, w, h: dim(SKINS[2], .85) if n != "front" or y == 0 else dim(SKINS[2], .6))
box(96, 72, 5, 1, 5, lambda n, x, y, w, h: RED)
img.save(OUT + "choir.png"); glow.save(OUT + "choir_glow.png")
