"""Paints the Gnomlings (0.185.0): four skins (hat and coat colours), their red eyes for the moment before they leap, and
the face that fills the screen when one does. All our own.
Run from the project folder:  python tools/make_gnomlings.py      UV layout: GnomlingModel.java (128x64).
"""
import os, random
from PIL import Image

A = "src/main/resources/assets/nightblock/"
OUT = A + "textures/entity/"

# hat, coat, trousers, beard, skin
SCHEMES = [
    ((196, 40, 52), (46, 104, 178), (52, 46, 44), (236, 236, 232), (232, 172, 140)),   # red cap, blue coat
    ((232, 112, 34), (66, 140, 58), (58, 48, 38), (214, 214, 210), (196, 140, 104)),   # orange cap, moss coat
    ((122, 58, 150), (150, 102, 58), (44, 40, 52), (190, 120, 70), (236, 186, 152)),   # plum cap, leather coat, ginger beard
    ((226, 190, 48), (40, 128, 128), (62, 52, 46), (170, 170, 176), (160, 110, 84)),   # mustard cap, teal coat, grey beard
]
BOOT, BELT, BUCKLE = (40, 34, 32), (58, 40, 30), (182, 186, 196)


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def shade(c, k):
    return tuple(max(0, min(255, int(q * k))) for q in c)


def paint_skin(n, scheme):
    hat, coat, pants, beard, skin = scheme
    rng = random.Random(185 + n)
    img = Image.new("RGBA", (128, 64))
    px = img.load()

    def box(u, v, w, h, d, paint, noise=.06):
        for name, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            for y in range(fh):
                for x in range(fw):
                    c = paint(name, x, y, fw, fh)
                    if c:
                        k = {"top": 1.1, "bottom": 0.72}.get(name, 1) + rng.uniform(-noise, noise)
                        px[x0 + x, y0 + y] = shade(c, k) + (255,)

    # head 8x7x7: skin, with eyes and cheeks on the front; the back and sides under the hat are hair the beard's colour
    def head(f, x, y, w, h):
        if f == "front":
            if y == 3 and x in (1, 2, 5, 6):
                return (20, 16, 18) if x in (2, 5) else (250, 250, 250)          # eyes: a white and a dark dot
            if y == 2 and x in (1, 2, 5, 6):
                return shade(beard, 0.85)                                         # bushy brows
            if y == 4 and x in (1, 6):
                return (226, 120, 112)                                            # rosy cheeks
            if y >= 5:
                return beard                                                      # moustache line
            return skin
        if f in ("left", "right"):
            return skin if y >= 3 and (x < 2 if f == "right" else x > 4) else shade(beard, 0.92)
        if f == "back":
            return shade(beard, 0.9)
        return skin if f == "bottom" else shade(beard, 0.9)
    box(0, 0, 8, 7, 7, head)

    # body 8x7x5: coat, belt with a buckle, buttons
    def body(f, x, y, w, h):
        if y == 4:
            return BUCKLE if f == "front" and x in (3, 4) else BELT
        if y > 4:
            return shade(coat, 0.86)
        if f == "front" and x in (3, 4) and y in (1, 3):
            return shade(coat, 0.6)
        return coat
    box(0, 14, 8, 7, 5, body)

    # beard 8x6x2: long, white and tufty, narrowing to a point at the bottom
    def beard_p(f, x, y, w, h):
        if f in ("front", "back") and y >= 4 and (x < y - 3 or x > w - 1 - (y - 3)):
            return None
        return shade(beard, 0.82 if (x + y) % 3 == 0 else 1.0)
    box(32, 0, 8, 6, 2, beard_p, 0.05)

    box(32, 8, 2, 3, 2, lambda f, x, y, w, h: shade(skin, 0.92) if y < 2 or f != "bottom" else (210, 120, 110))  # nose

    def hat_p(f, x, y, w, h):
        return shade(hat, 0.85 if (x * 7 + y * 3) % 5 == 0 else 1.0)
    box(54, 0, 9, 2, 8, lambda f, x, y, w, h: shade(hat, 0.75))                  # brim
    box(54, 10, 7, 4, 7, hat_p)
    box(88, 0, 5, 4, 5, hat_p)
    box(88, 10, 3, 3, 3, hat_p)
    box(100, 10, 1, 2, 1, lambda f, x, y, w, h: shade(hat, 1.15))

    # arm 3x7x3: sleeve with a mitten hand at the end
    box(0, 28, 3, 7, 3, lambda f, x, y, w, h: skin if y >= 5 or f == "bottom" else coat)
    # leg 3x4x3: trousers, then boots
    box(14, 28, 3, 4, 3, lambda f, x, y, w, h: BOOT if y >= 2 or f == "bottom" else pants)
    # boot toe 3x1x2
    box(28, 28, 3, 1, 2, lambda f, x, y, w, h: shade(BOOT, 1.1))
    img.save(OUT + "gnomling_%d.png" % n)


def paint_eyes():
    """Only the eyes, glowing red, for the two seconds before it leaps."""
    img = Image.new("RGBA", (128, 64))
    px = img.load()
    x0, y0 = 7, 7                       # head front: u+d, v+d
    for x in (1, 2, 5, 6):
        px[x0 + x, y0 + 3] = (255, 40, 30, 255) if x in (2, 5) else (150, 10, 10, 255)
    img.save(OUT + "gnomling_eyes.png")


def paint_scare():
    """The face that fills the screen, on one sheet (128x128):
    head  0,0   64x44 - the hat's brim, brows, the eyes, the nose, the moustache and the top teeth
    jaw   0,48  64x36 - the bottom teeth and the beard
    hand  72,0  28x36 - a grabbing hand, fingers up
    mouth 72,40 32x16 - the dark inside of the mouth (stretched)"""
    rng = random.Random(1850)
    img = Image.new("RGBA", (128, 128))
    px = img.load()
    hat, beard, skin = (196, 40, 52), (232, 230, 224), (226, 164, 132)

    def put(x, y, c, k=0.06):
        px[x, y] = shade(c, 1 + rng.uniform(-k, k)) + (255,)

    # head: hat brim across the top, skin below, brows, deep eyes with red pinpoints, a big nose, moustache, top teeth
    for y in range(44):
        for x in range(64):
            if y < 9:
                put(x, y, shade(hat, 0.75 if y > 6 else 1.0))
            elif y < 36:
                put(x, y, skin)
    for y in range(13, 17):                                      # brows, angry, slanting down to the middle
        for x in range(6, 28):
            if abs((y - 13) - (x - 6) // 6) <= 1: put(x, y, shade(beard, 0.8))
        for x in range(36, 58):
            if abs((y - 13) - (57 - x) // 6) <= 1: put(x, y, shade(beard, 0.8))
    for cx in (17, 46):                                          # eyes: black pits, a hot red point in each
        for y in range(18, 27):
            for x in range(cx - 6, cx + 7):
                if (x - cx) ** 2 / 40 + (y - 22) ** 2 / 18 <= 1:
                    put(x, y, (14, 8, 10), 0.02)
        for y in range(20, 24):
            for x in range(cx - 1, cx + 2):
                put(x, y, (255, 50, 30) if abs(x - cx) + abs(y - 21.5) < 2 else (170, 16, 10), 0.02)
    for y in range(20, 34):                                      # nose
        for x in range(27, 37):
            w = 3 + (y - 20) // 3
            if abs(x - 31.5) <= w: put(x, y, shade(skin, 0.9 if x < 31 else 0.98))
    for y in range(31, 38):                                      # moustache
        for x in range(4, 60):
            if y - 31 <= 6 - abs(x - 32) // 5: put(x, y, beard)
    for x in range(10, 54):                                      # top teeth: crooked, yellowed, pointed
        tooth = (x - 10) % 5
        for y in range(38, 44):
            if y - 38 < 6 - abs(tooth - 2) * 2 + rng.randint(-1, 0):
                put(x, y, (226, 214, 170) if tooth else (120, 100, 70))

    # jaw: bottom teeth along the top, then the beard, long and tufty
    for x in range(12, 52):
        tooth = (x - 12) % 5
        for y in range(48, 54):
            if 53 - y < 6 - abs(tooth - 2) * 2 + rng.randint(-1, 0):
                put(x, y, (214, 200, 156) if tooth else (110, 92, 64))
    for y in range(54, 84):
        for x in range(64):
            half = 32 - max(0, (y - 66)) * 1.4
            if abs(x - 31.5) <= half:
                put(x, y, shade(beard, 0.8 if (x + y * 2) % 7 == 0 else 1.0))

    # hand: a stubby palm and four fingers with dirty nails, reaching up
    for y in range(36):
        for x in range(28):
            fx = x // 7
            if y >= 18 or (y >= 3 + (fx in (0, 3)) * 4 and x % 7 < 6):
                c = shade(skin, 0.9 if x % 7 == 5 or y > 32 else 1.0)
                if y < 18 and y < 7 + (fx in (0, 3)) * 4:
                    c = (92, 78, 60)                              # nails
                put(72 + x, y, c)
    # mouth inside
    for y in range(16):
        for x in range(32):
            put(72 + x, 40 + y, (40 - y, 4, 8), 0.1)
    img.save(OUT + "gnomling_scare.png")


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for i, s in enumerate(SCHEMES):
        paint_skin(i, s)
    paint_eyes()
    paint_scare()
    print("gnomling skins, eyes and scare written")
