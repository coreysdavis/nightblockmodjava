"""Paints the Eyeball Bat (0.137.0) from scratch, no outside art: textures/entity/eye_bat.png and its glow layer.
Run from the project folder:  python tools/make_eye_bat.py      UV layout: EyeBatModel.java (64x64).
"""
import math, random
from PIL import Image

OUT = "src/main/resources/assets/nightblock/textures/entity/"
rng = random.Random(137)
img = Image.new("RGBA", (64, 64)); px = img.load()
glow = Image.new("RGBA", (64, 64)); gl = glow.load()


def put(x, y, c, k=1.0, a=255):
    px[x, y] = tuple(max(0, min(255, int(v * k))) for v in c) + (a,)


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


# the ball: wet off-white, darker to the edges and pinker to the back, with veins that creep forward from the nerve
for name, (x0, y0, w, h) in faces(0, 0, 8, 8, 8).items():
    for y in range(h):
        for x in range(w):
            r = math.hypot(x - 3.5, y - 3.5) / 5
            pink = {"back": 0.55, "front": 0.05}.get(name, 0.25)
            c = (232 - 20 * pink, 222 - 95 * pink, 205 - 90 * pink)
            put(x0 + x, y0 + y, c, (1.02 - 0.26 * r * r) * (0.8 if name == "bottom" else 1) + rng.uniform(-.03, .03))
    for _ in range(3 if name != "front" else 4):
        x, y = rng.choice([(0, rng.randrange(8)), (7, rng.randrange(8)), (rng.randrange(8), 0), (rng.randrange(8), 7)])
        for _ in range(rng.randrange(3, 6)):
            if 0 <= x < 8 and 0 <= y < 8 and not (name == "front" and 1 < x < 6 and 1 < y < 6):
                put(x0 + x, y0 + y, (176, 34, 36))
            x += (1 if x < 4 else -1) * rng.choice([0, 1]); y += (1 if y < 4 else -1) * rng.choice([0, 1])

# the iris: a raised disc, sickly yellow-orange round a slit
iris = [" oo ", "oyyo", "oyyo", " oo "]
for name, (x0, y0, w, h) in faces(32, 0, 4, 4, 1).items():
    for y in range(h):
        for x in range(w):
            put(x0 + x, y0 + y, (150, 62, 12))
            if name == "front":
                edge = iris[y][x]
                c = {" ": (120, 40, 10), "o": (226, 118, 22), "y": (255, 196, 60)}[edge]
                if x in (1, 2) and 0 < y < 3 or (x == 1 and y in (0, 3)): c = c if x == 2 else (14, 6, 8)
                put(x0 + x, y0 + y, c)
                if c != (14, 6, 8): gl[x0 + x, y0 + y] = tuple(int(v * 0.85) for v in c) + (255,)

# the lid: bruised purple skin with a wet red rim
for name, (x0, y0, w, h) in faces(0, 16, 8, 2, 8).items():
    for y in range(h):
        for x in range(w):
            c = (88, 52, 78) if (x + y * 3) % 5 else (70, 40, 66)
            if name not in ("top", "bottom") and y == h - 1: c = (150, 44, 52)
            if name == "bottom": c = (120, 30, 40)
            put(x0 + x, y0 + y, c, 1 + rng.uniform(-.08, .08))

# the wings: a bone along the top and fingers down from it, thin dark skin between, scalloped
def wing(u, v, tip):
    for x in range(8):
        k = 7 - x                                            # 0 at the body (mirrored for the other side)
        depth = 9 - (k // 3 if not tip else 1 + k * 5 // 7)
        finger = k in ((0, 4) if not tip else (0, 3, 6))
        depth += 1 if finger and depth < 9 else 0
        for y in range(depth):
            bone = y == 0 or finger
            c = (96, 60, 78) if bone else (112, 34, 44) if y < 3 else (84, 24, 36)
            put(u + x, v + y, c, 1 + rng.uniform(-.1, .1))

for col in (0, 8):                                           # flat boxes: the front face, then the back one
    wing(0 + col, 28, False)
    wing(16 + col, 28, True)

# the nerve
for u, v, w, h, d in ((32, 16, 2, 2, 5), (46, 16, 1, 1, 5)):
    for (x0, y0, fw, fh) in faces(u, v, w, h, d).values():
        for y in range(fh):
            for x in range(fw):
                put(x0 + x, y0 + y, (170, 52, 58) if (x + y) % 2 else (134, 34, 44), 1 + rng.uniform(-.08, .08))

img.save(OUT + "eye_bat.png"); glow.save(OUT + "eye_bat_eyes.png")
