"""Paints the supply balloon (entity, 128x192) and the two beam weapons (items, 16x16). No vanilla art is used.
Run from the project folder:  python tools/make_balloon.py
The balloon layout follows ClientModels.balloon(): each box's footprint at its texOffs.
"""
import os, random
from PIL import Image

ENT = "src/main/resources/assets/nightblock/textures/entity"
ITEM = "src/main/resources/assets/nightblock/textures/item"
random.seed(7)


def shade(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c) + (255,)


def jitter(c, n=8):
    return tuple(max(0, min(255, v + random.randint(-n, n))) for v in c[:3]) + (255,)


def footprint(u, v, w, h, d):
    """(x, y, width, height, face) rectangles of a cube's texture footprint."""
    return [(u + d, v, w, d, "top"), (u + d + w, v, w, d, "bottom"),
            (u, v + d, d, h, "side"), (u + d, v + d, w, h, "side"),
            (u + d + w, v + d, d, h, "side"), (u + 2 * d + w, v + d, w, h, "side")]


STRIPES = [(232, 64, 64), (246, 160, 52), (250, 220, 70), (90, 190, 90), (70, 150, 230), (160, 100, 210)]


def balloon_box(img, u, v, w, h, d):
    for (x0, y0, bw, bh, face) in footprint(u, v, w, h, d):
        for x in range(bw):
            for y in range(bh):
                c = STRIPES[(x // 4) % len(STRIPES)]
                if face == "top":
                    c = shade(c, 1.12)
                elif face == "bottom":
                    c = shade(c, 0.7)
                else:
                    # lighter towards the top of each side, a little shine near the upper edge
                    k = 1.08 - 0.3 * (y / max(1, bh - 1))
                    c = shade(c, k)
                    if y == 2 and x % 4 == 1:
                        c = shade(c, 1.25)
                img.putpixel((x0 + x, y0 + y), jitter(c, 5))


def plain_box(img, u, v, w, h, d, base, dark, planks=False):
    for (x0, y0, bw, bh, face) in footprint(u, v, w, h, d):
        for x in range(bw):
            for y in range(bh):
                c = base
                if planks and face == "side" and y % 4 == 3:
                    c = dark
                if x in (0, bw - 1) or y in (0, bh - 1):
                    c = dark
                if face == "bottom":
                    c = shade(c, 0.75)
                img.putpixel((x0 + x, y0 + y), jitter(c, 6))


def balloon():
    img = Image.new("RGBA", (128, 192), (0, 0, 0, 0))
    balloon_box(img, 0, 0, 24, 32, 24)      # body
    balloon_box(img, 0, 56, 28, 20, 20)     # wide_x
    balloon_box(img, 0, 96, 20, 20, 28)     # wide_z
    balloon_box(img, 0, 144, 18, 4, 18)     # cap
    plain_box(img, 72, 144, 8, 4, 8, (110, 80, 52), (70, 50, 32))          # neck
    plain_box(img, 0, 166, 14, 12, 14, (168, 122, 72), (98, 68, 38), True)  # crate
    # a gold star on the crate's sides
    for (x0, y0, bw, bh, face) in footprint(0, 166, 14, 12, 14):
        if face != "side":
            continue
        cx, cy = x0 + bw // 2, y0 + bh // 2
        for dx, dy in [(0, 0), (1, 0), (-1, 0), (0, 1), (0, -1), (0, -2), (2, 1), (-2, 1)]:
            if 0 <= cx + dx < x0 + bw and 0 <= cy + dy < y0 + bh:
                img.putpixel((cx + dx, cy + dy), (250, 214, 70, 255))
    plain_box(img, 116, 120, 1, 42, 1, (214, 190, 140), (184, 160, 110))   # ropes
    img.save(os.path.join(ENT, "sky_balloon.png"))


def item(name, rows, pal):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != " ":
                img.putpixel((x, y), pal[ch] + (255,))
    img.save(os.path.join(ITEM, name + ".png"))


def sparkcaster():
    # A chunky toy blaster held diagonally: grip bottom-left, glowing coil and tip top-right.
    item("sparkcaster", [
        "            y   ",
        "           yWy  ",
        "          bbyy  ",
        "         bWbb   ",
        "        bccb    ",
        "       bccb     ",
        "      gbbb      ",
        "     gggb       ",
        "    gYgg        ",
        "   dgggd        ",
        "  ddggd         ",
        "  dddd          ",
        " ddd            ",
        " dd             ",
        "                ",
        "                "],
        {"y": (255, 226, 74), "W": (255, 255, 230), "b": (70, 130, 220), "c": (130, 220, 255),
         "g": (90, 96, 110), "Y": (255, 200, 40), "d": (50, 54, 64)})


def frostbloom():
    # A slim wand-like lance with an ice-flower at the tip.
    item("frostbloom", [
        "          w c w ",
        "           cWc  ",
        "          cWWWc ",
        "           cWc  ",
        "          s w c ",
        "         ss     ",
        "        sas     ",
        "       sas      ",
        "      sas       ",
        "     tst        ",
        "    tTt         ",
        "   tTt          ",
        "  tTt           ",
        "  tt            ",
        "                ",
        "                "],
        {"w": (220, 245, 255), "c": (120, 200, 240), "W": (255, 255, 255), "s": (170, 210, 235),
         "a": (90, 150, 210), "t": (60, 80, 110), "T": (100, 130, 170)})


if __name__ == "__main__":
    os.makedirs(ENT, exist_ok=True)
    os.makedirs(ITEM, exist_ok=True)
    balloon()
    sparkcaster()
    frostbloom()
    print("balloon and beam weapon textures written")
