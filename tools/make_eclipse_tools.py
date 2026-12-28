"""Paints the four Eclipse tools (0.161.0) from scratch: black heads with a pale lilac rim, like the ring of light round
an eclipse, on dark violet handles. Run from the project folder:  python tools/make_eclipse_tools.py

Each is drawn by hand on a 16x16 grid. The pickaxe, shovel and sword are the same on both sides of the handle's line
(bottom-left to top-right), so only the half above that line is drawn and the rest is its mirror image.
"""
from PIL import Image

OUT = "src/main/resources/assets/nightblock/textures/item/"
COL = {
    "h": (58, 36, 78), "l": (98, 66, 124), "b": (150, 120, 190),     # handle, its lit side, a band
    "k": (20, 14, 30), "c": (46, 34, 66),                             # the black of the head, a lighter fleck
    "r": (192, 156, 255), "w": (246, 236, 255),                       # the rim of light, its brightest point
}


def grid(rows):
    g = [[None] * 16 for _ in range(16)]
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                g[y][x] = ch
    return g


def mirror(g):
    """Fills the side below the handle's line (x + y > 15) from the side above it."""
    for y in range(16):
        for x in range(16):
            if g[y][x] and x + y < 15 and g[15 - x][15 - y] is None:
                g[15 - x][15 - y] = g[y][x]
    return g


def handle(g, top, lit=True):
    """The handle along x + y = 15 from the bottom-left corner up to x = top, its lit side just above."""
    for x in range(0, top + 1):
        y = 15 - x
        if g[y][x] is None:
            g[y][x] = "b" if x <= 1 else "h"
        if lit and 2 <= x < top and g[y][x - 1] is None:
            g[y][x - 1] = "l"
    return g


def save(g, name):
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            if g[y][x]:
                img.putpixel((x, y), COL[g[y][x]] + (255,))
    img.save(OUT + name + ".png")
    print("wrote", OUT + name + ".png")


#                0123456789012345
save(handle(mirror(grid([
    "................",
    "...rrrrrrw......",
    "..rkkkckkkrr....",
    ".rkkrrrrrkkkr...",
    ".rkr.....rrk....",
    ".rr.......r.....",
])), 9), "eclipse_pickaxe")

save(handle(grid([
    "................",
    ".....rrw........",
    "....rkkkrr......",
    "...rkkkkkkr.h...",
    "..wkkkckkk.h....",
    "..wkkkkkk.......",
    "...rkkkk........",
    "....rrr.........",
]), 12), "eclipse_axe")

save(handle(mirror(grid([
    "............rrrw",
    "...........rkkk.",
    "..........rkkc..",
    ".........rkkk...",
    ".........rkk....",
    "..........b.....",
])), 9), "eclipse_shovel")

sword = [[None] * 16 for _ in range(16)]
for x in range(4, 16):
    sword[15 - x][x] = "k"                                  # the blade's spine on the line
    if x <= 14:
        sword[14 - x][x] = "r"                              # its edge above the line (mirrored below)
sword[0][15] = "w"
for x, y in ((1, 10), (2, 11), (3, 12), (4, 13), (5, 14)):  # the crossguard, across the blade
    sword[y][x] = "b"
sword = mirror(sword)
for x, y in ((1, 10), (2, 11), (3, 12), (4, 13), (5, 14)):
    sword[y][x] = "b"
sword[13][2], sword[14][1], sword[15][0] = "h", "l", "r"   # grip and pommel
save(sword, "eclipse_sword")
