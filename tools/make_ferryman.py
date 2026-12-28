"""Paints the Ferryman (0.155.0) from scratch, no outside art: textures/entity/ferryman.png and its glow layer.
Run from the project folder:  python tools/make_ferryman.py      UV layout: FerrymanModel.java (128x128).
"""
import random
from PIL import Image

OUT = "src/main/resources/assets/nightblock/textures/entity/"
rng = random.Random(155)
img = Image.new("RGBA", (128, 128)); px = img.load()
glow = Image.new("RGBA", (128, 128)); gl = glow.load()
WOOD, WET, ROBE, RAG, BONE, IRON, FLAME, ROPE = (54, 42, 34), (34, 28, 26), (26, 28, 26), (44, 46, 40), (150, 144, 128), (70, 58, 48), (226, 236, 150), (96, 84, 62)


def put(x, y, c, k=1.0, lit=None):
    px[x, y] = tuple(max(0, min(255, int(v * k))) for v in c) + (255,)
    if lit: gl[x, y] = tuple(lit) + (255,)


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def box(u, v, w, h, d, paint, glows=None):
    for name, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
        for y in range(fh):
            for x in range(fw):
                c = paint(name, x, y, fw, fh)
                if c is None: continue
                lit = glows(name, x, y, fw, fh) if glows else None
                put(x0 + x, y0 + y, c, {"top": 1.1, "bottom": 0.7}.get(name, 1) + rng.uniform(-.07, .07), lit)


def planks(n, x, y, w, h):
    # black, rotten, and wet along the bottom; seams run the boat's length
    if n == "bottom": return WET
    if n == "top": return WET if y % 4 == 3 else WOOD
    c = WET if y % 3 == 2 else WOOD
    return (28, 34, 30) if y >= h - 2 and rng.random() < .5 else c      # weed at the waterline


def post(n, x, y, w, h):
    return WET if y % 5 == 4 else WOOD


def robe(n, x, y, w, h):
    if n in ("front", "back", "left", "right") and rng.random() < .12: return RAG
    return ROBE if (x + y * 3) % 5 else (20, 21, 20)


def hem(n, x, y, w, h):
    if n in ("front", "back", "left", "right") and y >= h - 2 and (x * 7 + y) % 3 == 0: return (12, 12, 12)   # torn
    return robe(n, x, y, w, h)


def bone(n, x, y, w, h):
    if y >= h - 3: return (120, 112, 96) if (x + y) % 2 else BONE      # long knuckles
    return BONE if (y * 2 + x) % 6 else (118, 112, 100)


def iron(n, x, y, w, h):
    return (92, 60, 40) if rng.random() < .25 else IRON                 # rust


def flame(n, x, y, w, h):
    # the face in the flame: two holes for eyes and a long mouth, on its front
    if n == "front" and ((y == 1 and x in (0, 3)) or (y == 3 and x in (1, 2))): return (30, 26, 10)
    return FLAME


def flame_glow(n, x, y, w, h):
    if n == "front" and ((y == 1 and x in (0, 3)) or (y == 3 and x in (1, 2))): return None
    return (210, 230, 120) if (x + y) % 3 else (240, 250, 170)


def lamp(n, x, y, w, h):
    return (200, 210, 130)


def lamp_glow(n, x, y, w, h):
    return (180, 200, 110)


box(0, 0, 40, 1, 16, planks)          # floor
box(0, 17, 40, 6, 1, planks)          # the sides
box(0, 24, 18, 7, 1, planks)          # bow and stern
box(40, 24, 2, 14, 2, post)           # the posts
box(50, 24, 3, 4, 3, lamp, lamp_glow) # the lamp at the prow
box(64, 24, 6, 22, 4, robe)           # his robe
box(86, 24, 8, 6, 6, hem)             # its hem
box(86, 36, 8, 3, 5, robe)            # shoulders
box(0, 48, 2, 3, 2, bone)             # neck
box(10, 48, 1, 7, 1, iron)            # the lantern's corners, and its ring
box(20, 48, 7, 2, 7, iron)            # its cap
box(50, 56, 6, 1, 6, iron)            # its base
box(92, 48, 4, 5, 4, flame, flame_glow)
box(0, 60, 3, 16, 3, bone)            # arms
box(124, 0, 1, 60, 1, post)           # the pole
for y in range(60, 64):
    for x in range(116, 120): put(x, y, ROPE)

img.save(OUT + "ferryman.png")
glow.save(OUT + "ferryman_glow.png")
print("wrote", OUT + "ferryman.png", OUT + "ferryman_glow.png")
