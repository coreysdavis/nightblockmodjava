"""
What comes down in front of a shop when it shuts (Shutters.java): one 64 by 64 picture for each kind. The panel is the
top left 42 by 33 pixels, just the opening of the booth; under it, from row 40, the slot with somebody's eyes in it (16 by 6).
Run:  python tools/make_shutters.py
"""
import math, os, random
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.dirname(os.path.abspath(__file__))), "src", "main", "resources", "assets", "nightblock", "textures", "entity")
W, H = 42, 33


def mul(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def wood(x, y, r):
    row = y % 4
    c = mul((128, 92, 56), (1.12, 1.0, 0.9, 0.5)[row] * r.uniform(0.94, 1.06))
    if x in (4, W - 5) and row < 3:
        c = mul((62, 64, 72), 1.2 if row == 0 else 1)
    return c if y < H - 2 else mul((70, 50, 34), 1.2 if y == H - 2 else 0.9)


def cloth(x, y, r):
    fold = 0.86 + 0.14 * math.sin(x * 1.05)
    c = (168, 58, 50) if x // 6 % 2 else (206, 190, 156)
    if 9 <= x <= 14 and 12 <= y <= 18:
        c = (110, 100, 84) if x not in (9, 14) and y not in (12, 18) else (60, 50, 44) if (x + y) % 2 else c      # a patch
    return None if y == H - 1 and x % 6 in (0, 5) else mul(c, fold * r.uniform(0.96, 1.03))


def gate(x, y, r):
    iron = (54, 56, 68)
    if y in (3, 4, 17, 18):
        return mul(iron, (1.3 if y in (3, 17) else 0.8) * r.uniform(0.95, 1.05))
    k = x % 5
    if y >= H - 4:                                                              # points
        return mul(iron, 1.2) if k == 2 or (k in (1, 3) and y == H - 4) else None
    if k in (2, 3):
        return mul(iron, (1.25 if k == 2 else 0.75) * r.uniform(0.95, 1.05))
    if y in (10, 11) and k in (1, 4) or y in (24, 25) and k in (1, 4):
        return mul(iron, 1.0)
    return None


def steel(x, y, r):
    if y >= H - 5:
        return ((226, 178, 40) if (x + y) // 4 % 2 else (28, 26, 30)) if y < H - 1 else (40, 40, 46)
    c = mul((112, 116, 124), (1.22, 1.05, 0.72)[y % 3] * r.uniform(0.96, 1.04))
    return mul((142, 82, 50), r.uniform(0.8, 1.1)) if math.sin(x * 0.9 + 2) + math.sin(y * 0.6) + math.sin((x + y) * 0.35) > 1.9 else c


def boards(x, y, r):                                                             # whatever planks there were, nailed up in a hurry
    for n, (y0, lean, c) in enumerate(((3, 0.16, (150, 112, 70)), (10, -0.10, (122, 88, 56)), (17, 0.07, (160, 124, 80)), (23, -0.17, (134, 98, 62)), (30, 0.05, (118, 84, 54)))):
        d = y - (y0 + lean * (x - W / 2))
        if -3 <= d < 3.4:
            if x in (2 + n % 2, W - 4 + n % 2) and -1 <= d < 1:
                return (46, 46, 54)
            return mul(c, (1.16 if d < -2 else 0.62 if d > 2.4 else 1.0 if (x // 7 + n) % 3 else 0.9) * r.uniform(0.95, 1.05))
    return (16, 12, 14)


def slab(x, y, r):                                                               # the lid of a tomb, with a cross cut in it
    stone, cut, terra = (132, 140, 150), (66, 72, 80), (176, 92, 64)
    if y in (0, H - 1) or x in (0, W - 1):
        return mul(stone, 0.6)
    if y in (2, 3, H - 4, H - 3):
        return mul(terra, (1.1 if y in (2, H - 4) else 0.8) * r.uniform(0.95, 1.05))
    a = abs(x - (W - 1) / 2)
    if a < 2 and 6 < y < 27 or a < 7 and 10 < y < 14:
        return mul(cut, 1.25 if a > 1.4 and not 10 < y < 14 else 1.0)
    return mul(stone, (1.12 if y == 4 else 1.0) * r.uniform(0.95, 1.05))


def eyes(px, style, r):
    frame = {"wood": (62, 64, 72), "cloth": (110, 40, 36), "steel": (70, 72, 80), "roots": (60, 44, 34), "boards": (92, 66, 42), "slab": (104, 112, 122)}.get(style, (60, 60, 60))
    for y in range(6):
        for x in range(16):
            edge = x in (0, 15) or y in (0, 5)
            px[x, 40 + y] = (mul(frame, r.uniform(0.9, 1.1)) if edge else (8, 6, 8)) + (255,)
            px[x, 48 + y] = (0, 0, 0, 0)
    for x0 in (3, 10):                                                          # the eyes themselves, drawn alight
        for x in range(3):
            for y in (2, 3):
                px[x0 + x, 48 + y] = ((10, 6, 8) if x == 1 else (255, 244, 214)) + (255,)


if __name__ == "__main__":
    for style, f in (("wood", wood), ("cloth", cloth), ("gate", gate), ("steel", steel), ("boards", boards), ("slab", slab), ("roots", None)):
        r = random.Random(style)
        im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
        px = im.load()
        if f:
            for y in range(H):
                for x in range(W):
                    c = f(x, y, r)
                    if c:
                        px[x, y] = c + (255,)
        else:                                                                   # grown shut: a mat of roots, with leaves and thorns
            for y in range(H):
                for x in range(W):
                    px[x, y] = mul((40, 34, 28), r.uniform(0.8, 1.2)) + (255,)
            for n in range(26):
                x, c = r.uniform(-2, W + 2), mul((116, 84, 58), r.uniform(0.65, 1.25))
                lean, wob = r.uniform(-0.5, 0.5), r.uniform(0, 6)
                for y in range(H):
                    x += lean + 0.6 * math.sin(y * 0.5 + wob)
                    for d in range(2):
                        if 0 <= int(x) + d < W:
                            px[int(x) + d, y] = mul(c, 1.1 if d == 0 else 0.7) + (255,)
            for n in range(46):
                x, y = r.randrange(1, W - 2), r.randrange(0, H - 1)
                g = mul((98, 142, 62), r.uniform(0.7, 1.2))
                for dx, dy in ((0, 0), (1, 0), (0, 1), (-1, 0)):
                    px[x + dx, y + dy] = g + (255,)
            for x in range(W):
                if (x * 7) % 5 < 2:
                    px[x, H - 1] = (0, 0, 0, 0)
        eyes(px, style, r)
        im.save(os.path.join(OUT, "shutter_" + style + ".png"))
    print("wrote 7 shutters")
