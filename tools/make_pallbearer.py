"""Paints the Pallbearer (0.143.0) from scratch, no outside art: textures/entity/pallbearer.png and its glow layer.
Run from the project folder:  python tools/make_pallbearer.py      UV layout: CarrierModel.java (128x128).
"""
import math, random
from PIL import Image

OUT = "src/main/resources/assets/nightblock/textures/entity/"
rng = random.Random(143)
img = Image.new("RGBA", (128, 128)); px = img.load()
glow = Image.new("RGBA", (128, 128)); gl = glow.load()
SHROUD, WOOD, BRASS, BONE, IRON = (44, 40, 52), (92, 60, 40), (196, 150, 70), (206, 196, 168), (92, 94, 104)


def put(x, y, c, k=1.0, lit=False):
    px[x, y] = tuple(max(0, min(255, int(v * k))) for v in c) + (255,)
    if lit: gl[x, y] = tuple(c) + (255,)


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def box(u, v, w, h, d, paint):
    for name, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
        for y in range(fh):
            for x in range(fw):
                c = paint(name, x, y, fw, fh)
                if c: put(x0 + x, y0 + y, c, {"top": 1.1, "bottom": 0.7}.get(name, 1) + rng.uniform(-.06, .06))


def body(n, x, y, w, h):
    if n in ("left", "right") and y > 2:                    # the ribs show through the rotten cloth
        return BONE if x % 4 == 1 and 2 < x < w - 2 else (24, 18, 26)
    if n == "bottom": return BONE if y % 4 == 1 else (24, 18, 26)
    return SHROUD if (x * 3 + y * 5) % 7 else (32, 28, 40)


def lid(n, x, y, w, h):
    if n == "top":
        if x in (0, w - 1) or y in (0, h - 1): return BRASS
        if x in (w // 2 - 1, w // 2) and 3 < y < h - 3 or y in (7, 8) and 2 < x < w - 3: return BRASS
        return WOOD if x % 3 else (66, 42, 30)
    return BRASS if y == 0 else (74, 48, 32)


def skull(n, x, y, w, h):
    if n == "front": return (18, 12, 16) if y in (2, 3) and x in (0, 1, w - 2, w - 1) else BONE
    if n in ("left", "right"): return (18, 12, 16) if y in (2, 3) and (x < 3 if n == "left" else x > w - 4) else SHROUD if (x > w - 3 if n == "left" else x < 2) else BONE
    return SHROUD if n in ("top", "back") else BONE


def beak(n, x, y, w, h):
    k = y / max(1, h - 1) if n == "top" else 0.5
    return tuple(int(a * (1 - 0.45 * k)) for a in BONE)


box(0, 0, 10, 8, 20, body)
box(0, 28, 12, 2, 22, lid)
box(62, 0, 6, 6, 7, skull)
box(90, 0, 3, 3, 8, beak)
box(70, 28, 18, 2, 2, lambda n, x, y, w, h: BONE if x % 9 else (150, 138, 112))         # arm bones, both joints
box(62, 14, 1, 7, 1, lambda n, x, y, w, h: IRON if y % 2 else (58, 60, 70))             # chain
box(68, 14, 3, 3, 3, lambda n, x, y, w, h: IRON if y < 2 else (150, 60, 40))            # hook
# the lantern under its neck: brass cage, sick green light
for name, (x0, y0, w, h) in faces(82, 14, 4, 5, 4).items():
    for y in range(h):
        for x in range(w):
            cage = name in ("top", "bottom") or y in (0, h - 1) or x in (0, w - 1)
            put(x0 + x, y0 + y, (120, 92, 46) if cage else (168, 255, 150), 1, not cage)
# embers in the eyes
for name, (x0, y0, w, h) in faces(62, 0, 6, 6, 7).items():
    if name == "front":
        for x in (1, 4): put(x0 + x, y0 + 2, (168, 255, 150), 1, True)
    if name in ("left", "right"): put(x0 + (1 if name == "left" else w - 2), y0 + 2, (168, 255, 150), 1, True)


def cloth(u, v, w, h, tip):
    """A flat box lying down: its top face, then its bottom face beside it. Torn along the trailing edge."""
    for side in (0, 1):
        r = random.Random(7 + tip)
        edge = [h - r.randrange(0, 5) - (3 if x % 5 == 2 else 0) for x in range(w)]
        for x in range(w):
            deep = max(3, int(edge[x] * (1 - 0.55 * (w - 1 - x if tip else 0) / w)))
            for y in range(deep):
                hole = r.random() < 0.012 and 3 < y < deep - 2
                if hole: continue
                fold = 0.82 + 0.3 * (0.5 + 0.5 * math.sin(x * 1.1 + y * 0.15))
                c = SHROUD if y < deep - 2 else (72, 62, 78)
                put(u + side * w + x, v + y, c, fold * (0.75 if side else 1) + rng.uniform(-.05, .05))


cloth(0, 54, 18, 16, 0)
cloth(0, 72, 18, 14, 1)
cloth(74, 54, 7, 16, 2)
img.save(OUT + "pallbearer.png"); glow.save(OUT + "pallbearer_eyes.png")
