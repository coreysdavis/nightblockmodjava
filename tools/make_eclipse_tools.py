"""Paints the four Eclipse tools (0.161.0) from scratch, as old, grim, much-used things: weathered steel with a bright
worn edge, a fleck of rust, brass fittings, handles wrapped in leather, a dark outline. The axe carries the Nexus's
mark, a black disc in a thin brass ring. Run from the project folder:  python tools/make_eclipse_tools.py

Shapes are worked out along the handle's line (bottom-left to top-right): u = x - y runs up the handle, and
v = x + y across it, the handle itself being v = 15.
"""
import math
import random
from PIL import Image

OUT = "src/main/resources/assets/nightblock/textures/item/"
COL = {
    "K": (26, 23, 24),                                                    # outline
    "d": (60, 61, 64), "s": (101, 102, 104), "S": (150, 150, 148),         # steel, dark to light
    "e": (212, 208, 196),                                                 # the worn bright edge
    "u": (108, 70, 46), "U": (82, 52, 36),                                # rust
    "g": (124, 92, 42), "G": (190, 150, 74),                              # brass
    "L": (64, 40, 27), "l": (100, 66, 42),                                # leather wrap
    "w": (58, 40, 29), "W": (86, 60, 40),                                 # dark wood
    "o": (12, 10, 12),                                                    # the black disc of the mark
}


def new():
    return [[None] * 16 for _ in range(16)]


def put(g, x, y, c):
    if 0 <= x < 16 and 0 <= y < 16:
        g[y][x] = c


def handle(g, top, wrap_to, lit=True):
    """The handle from the bottom-left corner to x = top: a brass pommel, leather wrap to x = wrap_to, wood above."""
    for x in range(0, top + 1):
        y = 15 - x
        if x == 0:
            c, c2 = "G", None
        elif x <= wrap_to:
            c, c2 = ("L" if x % 2 else "l"), "l"
        else:
            c, c2 = "w", "W"
        if g[y][x] is None:
            g[y][x] = c
        if lit and c2 and 1 <= x < top and g[y][x - 1] is None:
            g[y][x - 1] = c2 if x > wrap_to else ("l" if x % 2 == 0 else "L")


def rust(g, seed, n, where):
    r = random.Random(seed)
    cells = [(x, y) for y in range(16) for x in range(16) if g[y][x] in ("s", "d") and where(x, y)]
    for x, y in r.sample(cells, min(n, len(cells))):
        g[y][x] = "u" if r.random() < 0.6 else "U"


def outline(g):
    out = [row[:] for row in g]
    for y in range(16):
        for x in range(16):
            if g[y][x] is None and any(0 <= x + dx < 16 and 0 <= y + dy < 16 and g[y + dy][x + dx] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                out[y][x] = "K"
    return out


def save(g, name):
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if g[y][x]:
                img.putpixel((x, y), COL[g[y][x]] + (255,))
    img.save(OUT + name + ".png")
    print("wrote", OUT + name + ".png")


def cells(test):
    for y in range(16):
        for x in range(16):
            if test(x, y, x - y, x + y):
                yield x, y


# ---------------------------------------------------------------- pickaxe: a heavy curved head, a brass collar
g = new()
def pick_band(x, y):
    d = math.hypot(x, y - 15)
    off = abs(math.degrees(math.atan2(15 - y, x)) - 45) / 45                # 0 at the crown, 1 out at the points
    return 9.6 + 0.9 * off ** 2 <= d <= 12.8 - 2.0 * off ** 1.4 and 2 <= x and y <= 13


for x, y in cells(lambda x, y, u, v: pick_band(x, y)):
    d = math.hypot(x, y - 15)
    g[y][x] = "S" if d > 11.8 else ("d" if d < 10.4 else "s")
for x, y in cells(lambda x, y, u, v: g[y][x] is not None and (x <= 3 or y >= 12)):
    g[y][x] = "e"                                                          # the two worn points
rust(g, 7, 3, lambda x, y: True)
for x, y in ((10, 5), (9, 6), (11, 5), (10, 6)):
    if g[y][x] is None or x + y == 15:
        put(g, x, y, "G" if (x + y) % 2 else "g")                          # the collar where head meets haft
handle(g, 9, 5)
save(outline(g), "eclipse_pickaxe")

# ---------------------------------------------------------------- axe: a bearded blade with the Nexus's mark (by hand)
AXE = [
    "................",
    "....eSSs........",
    "...eSSsssd......",
    "...eSsGsddg.w...",
    "..eSsGoGdgGw....",
    "..eSssGddgw.....",
    "..esusddgw......",
    "...esdd.w.......",
    "....ed.w........",
    "......w.........",
]
g = new()
for y, row in enumerate(AXE):
    for x, ch in enumerate(row):
        if ch != ".":
            g[y][x] = ch
put(g, 13, 2, "W")                                                         # the haft's end above the head
handle(g, 5, 5)
save(outline(g), "eclipse_axe")

# ---------------------------------------------------------------- shovel: a spade with a ridge, riveted to the haft
g = new()
for x, y in cells(lambda x, y, u, v: 5 <= u <= 13 and abs(v - 15) <= (2.6 if u <= 10 else 2.6 - (u - 10) * 0.85)):
    u, v = x - y, x + y
    g[y][x] = "e" if u >= 12 else ("S" if v < 15 else ("s" if v == 15 else "d"))
rust(g, 5, 3, lambda x, y: True)
for x, y in cells(lambda x, y, u, v: 3 <= u <= 4 and abs(v - 15) <= 1):
    g[y][x] = "G" if (x + y) % 2 else "g"
handle(g, 8, 4)
save(outline(g), "eclipse_shovel")

# ---------------------------------------------------------------- sword: a long fullered blade, a brass guard
g = new()
for x, y in cells(lambda x, y, u, v: -5 <= u <= 15 and abs(v - 15) <= (1 if u <= 11 else (1 if u <= 13 else 0))):
    u, v = x - y, x + y
    g[y][x] = "d" if v == 15 and u < 11 else ("e" if v < 15 or u >= 12 else "s")
rust(g, 3, 2, lambda x, y: x - y < 4)
for x, y in cells(lambda x, y, u, v: u in (-7, -6) and abs(v - 15) <= 3):
    u, v = x - y, x + y
    g[y][x] = "G" if abs(v - 15) <= 2 else "g"
for x, y in cells(lambda x, y, u, v: -11 <= u <= -8 and v == 15):
    g[y][x] = "L" if (x - y) % 4 else "l"
for x, y in cells(lambda x, y, u, v: u <= -12 and abs(v - 15) <= 1 and u >= -14):
    g[y][x] = "G" if x + y == 15 else "g"
save(outline(g), "eclipse_sword")
