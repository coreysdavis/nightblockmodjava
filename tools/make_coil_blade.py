"""Paints the fallen blade of the Coil (0.156.0) from scratch: textures/entity/coil_blade.png and its glow layer.
Run from the project folder:  python tools/make_coil_blade.py      UV layout: GulletClient.BladeModel (64x64).
"""
import random
from PIL import Image

OUT = "src/main/resources/assets/nightblock/textures/entity/"
rng = random.Random(156)
img = Image.new("RGBA", (64, 64)); px = img.load()
glow = Image.new("RGBA", (64, 64)); gl = glow.load()
BONE, DARK, PALE, FLESH, RAW = (78, 62, 54), (46, 36, 32), (206, 200, 186), (96, 22, 26), (150, 40, 44)


def rect(u, v, w, h, d, paint):
    W, H = 2 * (w + d), d + h
    for y in range(H):
        for x in range(W):
            c, lit = paint(x, y, W, H)
            k = 1 + rng.uniform(-.08, .08)
            px[u + x, v + y] = tuple(max(0, min(255, int(a * k))) for a in c) + (255,)
            if lit: gl[u + x, v + y] = lit + (255,)


def blade(x, y, w, h):
    c = DARK if (x + y * 2) % 7 == 0 else BONE
    crack = rng.random() < 0.05
    return (c, (170, 40, 40) if crack else None)


def edge(x, y, w, h):
    return (PALE if y % 5 else (180, 172, 158), None)


def root(x, y, w, h):
    return (RAW if rng.random() < 0.4 else FLESH, (120, 20, 24) if rng.random() < 0.15 else None)


rect(0, 0, 1, 4, 1, blade)
rect(8, 0, 2, 6, 1, blade)
rect(16, 0, 3, 8, 2, blade)
rect(28, 0, 4, 8, 2, blade)
rect(42, 0, 5, 3, 3, root)
rect(42, 8, 2, 3, 2, edge)
rect(0, 12, 1, 21, 1, edge)
img.save(OUT + "coil_blade.png")
glow.save(OUT + "coil_blade_glow.png")
print("wrote", OUT + "coil_blade.png")
