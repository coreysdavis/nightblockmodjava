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


def paint_scare(n, scheme):
    """The close-up Gnomling that leaps at your face (GnomeScareModel, 128x128): one skin per colour scheme."""
    hat, coat, pants, beard, skin = scheme
    rng = random.Random(1850 + n)
    img = Image.new("RGBA", (128, 128))
    px = img.load()

    def box(u, v, w, h, d, paint, noise=.05):
        for name, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
            for y in range(fh):
                for x in range(fw):
                    c = paint(name, x, y, fw, fh)
                    if c:
                        k = {"top": 1.08, "bottom": 0.75}.get(name, 1) + rng.uniform(-noise, noise)
                        px[x0 + x, y0 + y] = shade(c, k) + (255,)

    MOUTH, GUM, TOOTH, NAIL = (52, 8, 12), (120, 30, 36), (222, 208, 160), (88, 72, 52)
    grey = shade(skin, 0.82)

    def head(f, x, y, w, h):
        if f == "front":                         # 16 x 14: brow ridge, black pits for the eyes, wrinkles, a dark mouth line
            for cx in (3.5, 11.5):
                if ((x - cx) / 3.2) ** 2 + ((y - 6.2) / 2.4) ** 2 <= 1:
                    return (12, 6, 8)
            if y in (3, 4) and (2 <= x <= 5 or 10 <= x <= 13):
                return shade(skin, 0.78)
            if y >= 12:
                return MOUTH
            if y == 9 and x in (1, 14) or y == 10 and x in (2, 13):
                return shade(skin, 0.75)         # deep lines down the cheeks
            if y == 8 and x in (2, 13):
                return (210, 110, 100)
            return skin
        if f == "bottom":
            return GUM if (x + y) % 4 else shade(GUM, 0.8)   # the roof of the mouth
        if f in ("left", "right"):
            if 5 <= y <= 8 and 5 <= x <= 7:
                return shade(skin, 0.85)          # an ear
            return skin if y > 2 else shade(beard, 0.9)
        if f == "back":
            return shade(beard, 0.88)
        return shade(beard, 0.9)
    box(0, 0, 16, 14, 14, head)

    def hat_p(f, x, y, w, h):
        return shade(hat, 0.82 if (x * 5 + y * 3) % 7 == 0 else 1.0)
    box(0, 28, 18, 3, 16, lambda f, x, y, w, h: shade(hat, 0.72 if y == h - 1 else 0.82))
    box(60, 0, 14, 6, 14, hat_p)
    box(68, 20, 10, 6, 10, hat_p)
    box(68, 36, 6, 5, 6, hat_p)
    box(92, 36, 3, 4, 3, lambda f, x, y, w, h: shade(hat, 1.12))
    box(104, 36, 6, 2, 3, lambda f, x, y, w, h: shade(beard, 0.8 if (x + y) % 2 else 0.95))      # brows
    box(110, 20, 4, 5, 4, lambda f, x, y, w, h: (60, 20, 20) if f == "bottom" and x in (0, 3) else
        (shade(skin, 0.92) if y < 3 else (214, 128, 112)))                                     # nose, red at the end
    box(0, 48, 18, 4, 4, lambda f, x, y, w, h: shade(beard, 0.78 if (x + y * 2) % 5 == 0 else 1.0))   # moustache
    box(44, 48, 1, 3, 1, lambda f, x, y, w, h: shade(TOOTH, 0.7) if y == h - 1 and f != "bottom" else TOOTH)   # teeth

    def eye(f, x, y, w, h):                       # drawn glowing: black is nothing
        if f != "front":
            return (40, 0, 0)
        return (255, 230, 120) if (x, y) == (1, 1) else (255, 40, 24)
    box(48, 48, 3, 3, 1, eye, 0)
    box(56, 48, 13, 8, 2, lambda f, x, y, w, h: shade(MOUTH, 0.7))                             # throat
    box(0, 64, 14, 4, 12, lambda f, x, y, w, h: GUM if f == "top" else skin)                   # jaw
    box(72, 76, 6, 2, 7, lambda f, x, y, w, h: (150, 52, 60) if x % 3 else (128, 40, 50))       # tongue

    def beard_p(f, x, y, w, h):
        return shade(beard, 0.78 if (x + y * 3) % 6 == 0 else (0.9 if x % 3 == 0 else 1.0))
    box(52, 64, 16, 7, 4, beard_p)
    box(92, 64, 12, 6, 3, beard_p)
    box(52, 76, 8, 5, 2, beard_p)
    box(0, 80, 5, 5, 14, lambda f, x, y, w, h: shade(coat, 0.75) if f in ("left", "right", "top", "bottom") and x < 2 else coat)

    def palm(f, x, y, w, h):
        if f == "front" and (x + y) % 5 == 0:
            return shade(skin, 0.82)              # creases
        return grey if f == "back" else skin
    box(40, 84, 7, 7, 3, palm)
    box(60, 84, 2, 4, 2, lambda f, x, y, w, h: NAIL if y == 0 and f in ("front", "top") else (skin if y > 0 else NAIL))
    img.save(OUT + "gnomling_scare_%d.png" % n)


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    for i, s in enumerate(SCHEMES):
        paint_skin(i, s)
        paint_scare(i, s)
    paint_eyes()
    print("gnomling skins, eyes and scare written")
