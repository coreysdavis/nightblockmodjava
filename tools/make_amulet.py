"""The Moon Amulet's item picture: a silver crescent on a dark cord, with a pale stone set in it. 16x16, painted here
pixel by pixel (nothing from vanilla or anyone's pack).

Run from the project folder:  python tools/make_amulet.py
Writes  assets/nightblock/textures/item/moon_amulet.png
"""
import math, os
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "nightblock",
                   "textures", "item", "moon_amulet.png")
CORD = (70, 52, 44)
CORD_HI = (112, 86, 70)
SILVER_DARK = (110, 118, 140)
SILVER = (186, 194, 214)
SILVER_HI = (236, 240, 252)
STONE = (120, 170, 255)
STONE_HI = (214, 232, 255)


def build():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    # The cord: from the top corners down to the pendant's tip.
    for (x0, x1) in ((2, 7), (13, 8)):
        for y in range(0, 5):
            x = round(x0 + (x1 - x0) * y / 5)
            px[x, y] = (CORD_HI if y % 2 else CORD) + (255,)
    # The crescent: a disc with a second disc cut out of its upper right.
    cx, cy, r = 7.5, 10.0, 5.2
    ox, oy, orr = 10.4, 8.0, 3.9
    for y in range(16):
        for x in range(16):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            if dx * dx + dy * dy > r * r:
                continue
            ex, ey = x + 0.5 - ox, y + 0.5 - oy
            if ex * ex + ey * ey < orr * orr:
                continue
            d = math.hypot(dx, dy)
            # Lit from the upper left: brighter toward the outer edge on that side.
            light = (-dx - dy) / (r * 1.4)
            c = SILVER_HI if light > 0.45 and d > r - 1.6 else SILVER if light > -0.25 else SILVER_DARK
            if d > r - 0.9 and light < -0.2:
                c = (78, 84, 104)
            px[x, y] = c + (255,)
    # The ring the cord goes through, at the crescent's top horn.
    for (x, y) in ((7, 5), (8, 5), (7, 6)):
        px[x, y] = SILVER_DARK + (255,)
    # A pale stone set in the thick of the crescent.
    for (x, y) in ((4, 11), (5, 11), (4, 12), (5, 12)):
        px[x, y] = STONE + (255,)
    px[4, 11] = STONE_HI + (255,)
    img.save(OUT)
    big = img.resize((256, 256), Image.NEAREST)
    big.save(os.path.join(os.path.dirname(OUT), "..", "..", "..", "..", "..", "..", "..", "build", "moon_amulet_preview.png"))
    print("wrote", os.path.normpath(OUT))


if __name__ == "__main__":
    build()
