"""Nightblock Look: the resource pack that goes on top of Ashen in the mod pack. Everything in it is painted here, by
this script, from rectangles, noise and the Cinzel typeface (SIL Open Font License, shipped in the mod's jar): nothing
is taken from Ashen, from vanilla or from any other pack. The layouts (where a slot or a button sits) follow the
game's code, which decides where things are drawn.

Run from the project folder:  python resourcepack/make_look.py
Writes resourcepack/Nightblock_Look/ (pack.mcmeta, pack.png, assets/minecraft/textures/gui/...).
tools/make_pack.py zips that folder into the mod packs as Nightblock_Look.zip.

What it changes (Minecraft 1.20.1 texture paths):
  gui/container/inventory.png, generic_54.png (every chest), crafting_table.png   stone panels, dark slots
  gui/widgets.png                       hotbar, selection, buttons, language and lock icons
  gui/options_background.png, light_dirt_background.png                          dark stone behind the menus
  gui/title/minecraft.png, minceraft.png, edition.png                            the NIGHTBLOCK title
  gui/title/mojangstudios.png           the word on the loading screen (made dark by options.txt in the pack)
  gui/title/background/panorama_0..5.png, panorama_overlay.png                   the night sky behind the menu
"""
import json, math, os, random, shutil

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "Nightblock_Look")
GUI = os.path.join(OUT, "assets", "minecraft", "textures", "gui")
FONT = os.path.join(HERE, "..", "src", "main", "resources", "assets", "nightblock", "font", "cinzel.ttf")
FONT_LICENSE = os.path.join(HERE, "..", "src", "main", "resources", "assets", "nightblock", "font", "license_cinzel_ofl.txt")

# The palette: cold stone, black iron, bone-pale plaques, and the pumpkin ember of nightfall.
OUTLINE = (16, 15, 19)
IRON = (52, 50, 57)
IRON_HI = (84, 82, 90)
IRON_LO = (33, 32, 37)
STONE = (98, 95, 96)
PLAQUE = (170, 162, 146)
PLAQUE_EDGE = (92, 86, 80)
SLOT = (44, 42, 49)
SLOT_DARK = (26, 25, 30)
SLOT_LIGHT = (140, 134, 128)
EMBER = (222, 146, 62)
EMBER_HI = (255, 206, 128)
BONE = (226, 218, 198)


def rng(seed):
    return np.random.default_rng(seed)


def noise(w, h, seed, scale=1.0):
    """Smooth-ish value noise in -1..1, pixel-art friendly (a few octaves of blocky noise)."""
    r = rng(seed)
    out = np.zeros((h, w))
    for cell, amp in ((1, 0.45), (2, 0.35), (4, 0.2)):
        cw, ch = max(1, w // cell + 2), max(1, h // cell + 2)
        g = r.uniform(-1, 1, (ch, cw))
        out += amp * np.kron(g, np.ones((cell, cell)))[:h, :w]
    return out * scale


def canvas(w, h):
    return np.zeros((h, w, 4), dtype=float)


def fill(a, x, y, w, h, c, alpha=255):
    a[y:y + h, x:x + w, :3] = c
    a[y:y + h, x:x + w, 3] = alpha


def tint(a, x, y, w, h, n, amount):
    a[y:y + h, x:x + w, :3] += (n[y:y + h, x:x + w] * amount)[..., None]


def save(a, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    Image.fromarray(np.clip(np.rint(a), 0, 255).astype(np.uint8)).save(path, optimize=True)


# ---------------------------------------------------------------- panels and slots

def stone_wall(a, x, y, w, h, seed, base=STONE):
    """Small stone bricks, each a shade of its own, with darker joints: the body of every panel."""
    r = random.Random(seed)
    n = noise(a.shape[1], a.shape[0], seed)
    fill(a, x, y, w, h, base)
    tint(a, x, y, w, h, n, 5)
    bh, bw = 6, 14
    for row, yy in enumerate(range(y, y + h, bh)):
        off = (row % 2) * (bw // 2)
        for xx in range(x - off, x + w, bw):
            x0, x1 = max(x, xx), min(x + w, xx + bw)
            y1 = min(y + h, yy + bh)
            d = r.uniform(-7, 7)
            a[yy:y1, x0:x1, :3] += d
            # joints: the bottom row and the left column of each brick
            a[y1 - 1:y1, x0:x1, :3] -= 16
            if xx >= x:
                a[yy:y1, xx:xx + 1, :3] -= 12
            # a lit top edge
            a[yy:yy + 1, x0 + 1:x1 - 1, :3] += 7


def panel(a, x, y, w, h, seed):
    """A stone panel in an iron frame, rounded at the corners like the game's own."""
    fill(a, x, y, w, h, OUTLINE)
    fill(a, x + 1, y + 1, w - 2, h - 2, IRON)
    fill(a, x + 1, y + 1, w - 2, 1, IRON_HI)
    fill(a, x + 1, y + 1, 1, h - 2, IRON_HI)
    fill(a, x + 1, y + h - 2, w - 2, 1, IRON_LO)
    fill(a, x + w - 2, y + 1, 1, h - 2, IRON_LO)
    stone_wall(a, x + 3, y + 3, w - 6, h - 6, seed)
    # the inner edge of the frame throws a shadow onto the stone
    a[y + 3:y + 4, x + 3:x + w - 3, :3] -= 18
    a[y + 3:y + h - 3, x + 3:x + 4, :3] -= 14
    # rounded corners: the game's panels are cut 2 pixels in at each corner
    for cx, cy, sx, sy in ((x, y, 1, 1), (x + w - 1, y, -1, 1), (x, y + h - 1, 1, -1), (x + w - 1, y + h - 1, -1, -1)):
        a[cy, cx, 3] = 0
        a[cy, cx + sx, 3] = 0
        a[cy + sy, cx, 3] = 0
        a[cy + sy, cx + sx, :3] = OUTLINE
    # rivets
    for rx, ry in ((x + 3, y + 3), (x + w - 5, y + 3), (x + 3, y + h - 5), (x + w - 5, y + h - 5)):
        fill(a, rx, ry, 2, 2, (120, 118, 124))
        a[ry + 1, rx + 1, :3] = (40, 38, 44)


def slot(a, x, y, w=16, h=16):
    """A slot whose inside (w x h) starts at x, y: sunk into the stone, dark, with a lit lower rim."""
    fill(a, x - 1, y - 1, w + 2, h + 2, SLOT_LIGHT)
    fill(a, x - 1, y - 1, w + 1, h + 1, SLOT_DARK)
    fill(a, x, y, w, h, SLOT)
    fill(a, x, y, w, 1, (36, 35, 41))
    fill(a, x, y, 1, h, (38, 37, 43))
    a[y + h, x - 1, :3] = (96, 92, 90)
    a[y - 1, x + w, :3] = (96, 92, 90)


def plaque(a, x, y, w, h):
    """A pale stone plate for the game's dark grey lettering (titles such as "Crafting" or a chest's name)."""
    fill(a, x, y, w, h, PLAQUE_EDGE)
    fill(a, x + 1, y + 1, w - 2, h - 2, PLAQUE)
    fill(a, x + 1, y + 1, w - 2, 1, (190, 183, 168))
    n = noise(a.shape[1], a.shape[0], 99)
    tint(a, x + 1, y + 2, w - 2, h - 3, n, 4)


def window(a, x, y, w, h):
    """The black box the player stands in, in the inventory: a little night sky."""
    fill(a, x, y, w, h, SLOT_DARK)
    for i in range(h - 2):
        k = i / max(1, h - 3)
        c = (12 + 14 * k, 12 + 10 * k, 22 + 16 * k)
        fill(a, x + 1, y + 1 + i, w - 2, 1, c)
    r = random.Random(7)
    for _ in range(9):
        sx, sy = x + 2 + r.randrange(w - 4), y + 2 + r.randrange(h // 2)
        a[sy, sx, :3] = (120, 122, 150)
    fill(a, x, y + h - 1, w, 1, SLOT_LIGHT)
    fill(a, x + w - 1, y, 1, h, SLOT_LIGHT)


def arrow(a, x, y, w, h):
    """A carved arrow pointing at a crafting result."""
    mid = y + h // 2
    head = max(5, h // 2 + 1)
    fill(a, x, mid - 1, w - head, 3, (64, 61, 64))
    for i in range(head):
        hh = head - 1 - i
        fill(a, x + w - head + i, mid - hh, 1, 2 * hh + 1, (64, 61, 64))
    a[mid - 1, x:x + w - head, :3] = (54, 51, 54)
    a[mid + 2, x:x + w - head, :3] += 20


def dark_box(a, x, y, w, h):
    """A dark iron plate, for status effects (the game writes white text on it)."""
    fill(a, x, y, w, h, OUTLINE)
    fill(a, x + 1, y + 1, w - 2, h - 2, (46, 44, 51))
    fill(a, x + 1, y + 1, w - 2, 1, (70, 68, 76))
    fill(a, x + 1, y + h - 2, w - 2, 1, (32, 31, 36))
    for c in ((x, y), (x + w - 1, y), (x, y + h - 1), (x + w - 1, y + h - 1)):
        a[c[1], c[0], 3] = 0


def inventory():
    a = canvas(256, 256)
    panel(a, 0, 0, 176, 166, 11)
    window(a, 26, 8, 49, 70)
    for i in range(4):
        slot(a, 8, 8 + i * 18)
    slot(a, 77, 62)
    plaque(a, 95, 5, 60, 11)
    for i in range(2):
        for j in range(2):
            slot(a, 98 + j * 18, 18 + i * 18)
    slot(a, 154, 28)
    arrow(a, 135, 29, 16, 13)
    for i in range(3):
        for j in range(9):
            slot(a, 8 + j * 18, 84 + i * 18)
    for j in range(9):
        slot(a, 8 + j * 18, 142)
    dark_box(a, 0, 166, 120, 32)
    dark_box(a, 0, 198, 32, 32)
    save(a, os.path.join(GUI, "container", "inventory.png"))


def generic_54():
    a = canvas(256, 256)
    panel(a, 0, 0, 176, 222, 12)
    plaque(a, 5, 4, 166, 12)
    for i in range(6):
        for j in range(9):
            slot(a, 8 + j * 18, 18 + i * 18)
    # The game draws the top (one to six rows) and then this bottom part from row 126 down: seam it in.
    plaque(a, 5, 127, 166, 11)
    for i in range(3):
        for j in range(9):
            slot(a, 8 + j * 18, 140 + i * 18)
    for j in range(9):
        slot(a, 8 + j * 18, 198)
    save(a, os.path.join(GUI, "container", "generic_54.png"))


def crafting_table():
    a = canvas(256, 256)
    panel(a, 0, 0, 176, 166, 13)
    plaque(a, 26, 4, 70, 11)
    plaque(a, 5, 70, 80, 11)
    for i in range(3):
        for j in range(3):
            slot(a, 30 + j * 18, 17 + i * 18)
    slot(a, 120, 31, 24, 24)
    arrow(a, 90, 35, 22, 15)
    for i in range(3):
        for j in range(9):
            slot(a, 8 + j * 18, 84 + i * 18)
    for j in range(9):
        slot(a, 8 + j * 18, 142)
    save(a, os.path.join(GUI, "container", "crafting_table.png"))


# ---------------------------------------------------------------- widgets: hotbar and buttons

def button(a, y, kind):
    """A 200 x 20 button: the game nine-slices it (4 pixels top and bottom, 20 at the sides)."""
    x, w, h = 0, 200, 20
    n = noise(256, 256, 31 + kind)
    if kind == 0:  # disabled
        edge, body, hi, lo = (12, 12, 14), (34, 33, 37), (44, 43, 48), (28, 27, 31)
    elif kind == 1:  # normal
        edge, body, hi, lo = (10, 10, 12), (62, 60, 67), (98, 96, 104), (40, 39, 44)
    else:  # under the mouse
        edge, body, hi, lo = EMBER, (76, 70, 70), (122, 110, 100), (48, 44, 46)
    fill(a, x, y, w, h, edge)
    fill(a, x + 1, y + 1, w - 2, h - 2, body)
    tint(a, x + 1, y + 2, w - 2, h - 4, n, 4 if kind else 2)
    fill(a, x + 1, y + 1, w - 2, 1, hi)
    fill(a, x + 1, y + 1, 1, h - 2, hi)
    fill(a, x + 1, y + h - 2, w - 2, 1, lo)
    fill(a, x + w - 2, y + 1, 1, h - 2, lo)
    if kind == 2:
        fill(a, x + 1, y + h - 3, w - 2, 1, (150, 96, 48))


def icon_button(a, x, y, kind):
    """A 20 x 20 square button, same three looks as the long ones."""
    sub = canvas(256, 256)
    button(sub, 0, kind)
    a[y:y + 20, x:x + 10] = sub[0:20, 0:10]
    a[y:y + 20, x + 10:x + 20] = sub[0:20, 190:200]


def globe(a, x, y, c):
    cx, cy = x + 10, y + 9
    for yy in range(y + 3, y + 16):
        for xx in range(x + 4, x + 17):
            d = math.hypot(xx - cx, yy - cy)
            if 5.2 <= d <= 6.3:
                a[yy, xx, :3] = c
            elif d < 5.2 and (xx == cx or yy == cy or abs(xx - cx) == 3 and abs(yy - cy) < 4):
                a[yy, xx, :3] = c


def padlock(a, x, y, c, open_):
    fill(a, x + 6, y + 9, 8, 7, c)
    fill(a, x + 9, y + 11, 2, 3, (30, 29, 34))
    sx = x + 7 if not open_ else x + 10
    fill(a, sx, y + 4, 6, 1, c)
    fill(a, sx, y + 4, 1, 5, c)
    fill(a, sx + 5, y + 4, 1, 5 if not open_ else 3, c)


def widgets():
    a = canvas(256, 256)
    # The hotbar: nine windows in a bar of black iron.
    fill(a, 0, 0, 182, 22, OUTLINE)
    fill(a, 1, 1, 180, 20, IRON)
    fill(a, 1, 1, 180, 1, IRON_HI)
    fill(a, 1, 20, 180, 1, IRON_LO)
    for k in range(9):
        slot(a, 3 + 20 * k, 3)
        if k:
            fill(a, 20 * k + 1, 4, 1, 14, (70, 68, 76))
    # The selected slot: a ring of ember round the window.
    sel = (0, 22)
    for i, c in enumerate((OUTLINE, EMBER, EMBER_HI, (150, 92, 40))):
        x0, y0, s = sel[0] + i, sel[1] + i, 24 - 2 * i
        if i == 3:
            continue
        fill(a, x0, y0, s, 1, c)
        fill(a, x0, y0 + s - 1, s, 1, c)
        fill(a, x0, y0, 1, s, c)
        fill(a, x0 + s - 1, y0, 1, s, c)
    fill(a, 3, 25, 18, 1, (150, 92, 40))
    fill(a, 3, 25, 1, 18, (150, 92, 40))
    a[22, 0, 3] = a[22, 23, 3] = a[45, 0, 3] = a[45, 23, 3] = 0
    # The off-hand slot, left and right of the hotbar.
    for bx in (24, 60):
        fill(a, bx, 23, 22, 22, OUTLINE)
        fill(a, bx + 1, 24, 20, 20, IRON)
        fill(a, bx + 1, 24, 20, 1, IRON_HI)
        slot(a, bx + 3, 26)
        for c in ((bx, 23), (bx + 21, 23), (bx, 44), (bx + 21, 44)):
            a[c[1], c[0], 3] = 0
    # Buttons: disabled, normal, under the mouse.
    for kind, y in ((0, 46), (1, 66), (2, 86)):
        button(a, y, kind)
    # The language button (normal, under the mouse).
    for kind, y in ((1, 106), (2, 126)):
        icon_button(a, 0, y, kind)
        globe(a, 0, y, BONE if kind == 1 else EMBER_HI)
    # The difficulty lock: locked, unlocked; normal, under the mouse, disabled.
    for col, open_ in ((0, False), (20, True)):
        for kind, y in ((1, 146), (2, 166), (0, 186)):
            icon_button(a, col, y, kind)
            padlock(a, col, y, (BONE if kind == 1 else EMBER_HI if kind == 2 else (90, 88, 92)), open_)
    # Small notification marks the title screen can show: three dots, a plus, two letters, numbered badges.
    for i, (c, ring) in enumerate((((168, 40, 36), (90, 20, 18)), ((70, 170, 90), (230, 200, 80)), ((70, 68, 74), (40, 38, 44)))):
        x0 = 192 + 16 * i
        for yy in range(15):
            for xx in range(15):
                d = math.hypot(xx - 7, yy - 7)
                if d <= 7.2:
                    a[yy, x0 + xx] = (*ring, 255) if d > 5.6 else (*c, 255)
    fill(a, 247, 3, 1, 9, BONE)
    fill(a, 243, 7, 9, 1, BONE)
    for i in range(2):
        x0 = 166 + 16 * i
        fill(a, x0, 24, 15, 12, (60, 56, 52))
        fill(a, x0 + 1, 25, 13, 10, BONE)
        for k in range(6):
            a[25 + k // 1 if k < 5 else 30, x0 + 1 + k, :3] = (150, 140, 120)
            a[25 + k if k < 5 else 30, x0 + 13 - k, :3] = (150, 140, 120)
        fill(a, x0 + 6, 30, 3, 2, (170, 40, 36))
    for i in range(6):
        x0 = 198 + 8 * i
        for yy in range(8):
            for xx in range(8):
                if math.hypot(xx - 3.5, yy - 3.5) <= 4.0:
                    a[22 + yy, x0 + xx] = (150, 30, 30, 255)
        # the digit (or "!!!" for the last) as a few pixels
        digits = ["010,110,010,010,111", "110,001,010,100,111", "110,001,010,001,110", "101,101,111,001,001",
                  "111,100,110,001,110", "101,101,101,000,101"]
        for ry, row in enumerate(digits[i].split(",")):
            for rx, ch in enumerate(row):
                if ch == "1":
                    a[23 + ry, x0 + 2 + rx] = (*BONE, 255)
    save(a, os.path.join(GUI, "widgets.png"))


def tiles():
    """The stone behind menus and lists (the game draws it darkened)."""
    for name, base, seed in (("options_background", (88, 86, 92), 41), ("light_dirt_background", (104, 100, 104), 42)):
        a = canvas(16, 16)
        stone_wall(a, 0, 0, 16, 16, seed, base)
        # it tiles: make the joints line up across the edge
        a[15, :, :3] = a[14, :, :3] - 14
        save(a, os.path.join(GUI, name + ".png"))


# ---------------------------------------------------------------- the title, the loading screen, the panorama

def font(size):
    return ImageFont.truetype(FONT, size)


def lettering(text, size, track, fill_top, fill_bottom, outline, glow, w, h, anchor_x=None):
    """Carved capitals: a pale face shading down, a dark rim, a soft cold glow behind."""
    f = font(size)
    mask = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(mask)
    widths = [d.textlength(ch, font=f) for ch in text]
    total = sum(widths) + track * (len(text) - 1)
    x = (w - total) / 2 if anchor_x is None else anchor_x(total)
    asc, desc = f.getmetrics()
    y = (h - asc) / 2 + size * 0.06
    for ch, cw in zip(text, widths):
        d.text((x, y), ch, font=f, fill=255)
        x += cw + track
    rim = mask.filter(ImageFilter.MaxFilter(9))
    halo = mask.filter(ImageFilter.MaxFilter(13)).filter(ImageFilter.GaussianBlur(10))
    m = np.array(mask) / 255.0
    r_ = np.array(rim) / 255.0
    g_ = np.array(halo) / 255.0
    out = canvas(w, h)
    out[..., :3] = glow
    out[..., 3] = g_ * 150
    rows = np.linspace(0, 1, h)[:, None]
    face = np.array(fill_top)[None, None, :] * (1 - rows[..., None]) + np.array(fill_bottom)[None, None, :] * rows[..., None]
    n = noise(w, h, 5) * 10
    face = face + n[..., None]
    for k in range(3):
        out[..., k] = out[..., k] * (1 - r_) + outline[k] * r_
        out[..., k] = out[..., k] * (1 - m) + face[..., k] * m
    out[..., 3] = np.maximum(out[..., 3], r_ * 255)
    # a lit upper edge on each letter: where the letter is and the pixel 3 above is not
    up = np.roll(m, 3, axis=0)
    edge = np.clip(m - up, 0, 1)
    out[..., :3] += edge[..., None] * 40
    return out


def title():
    a = canvas(1024, 256)
    logo = lettering("NIGHTBLOCK", 124, 3, (236, 230, 214), (150, 140, 128), (18, 14, 24), (90, 110, 170), 1024, 176)
    a[0:176] = logo
    for name in ("minecraft", "minceraft"):
        save(a, os.path.join(GUI, "title", name + ".png"))
    e = canvas(512, 64)
    sub = lettering("ONE BLOCK - WAVE NIGHTS", 23, 1, (236, 170, 90), (200, 110, 50), (24, 14, 10), (120, 60, 20), 392, 56)
    e[0:56, 0:392] = sub
    save(e, os.path.join(GUI, "title", "edition.png"))
    # The loading screen word: the game draws the top half of this picture as the left half of its logo and the
    # bottom half as the right half, in white, on a background options.txt makes dark.
    m = canvas(512, 512)
    f = font(150)
    for text, top, right in (("NIGHT", 0, True), ("BLOCK", 256, False)):
        img = Image.new("L", (512, 256), 0)
        d = ImageDraw.Draw(img)
        tw = d.textlength(text, font=f)
        x = 512 - tw - 10 if right else 10
        d.text((x, 40), text, font=f, fill=255)
        m[top:top + 256, :, :3] = 255
        m[top:top + 256, :, 3] = np.array(img)
    save(m, os.path.join(GUI, "title", "mojangstudios.png"))
    for name in ("minecraft", "minceraft", "edition"):
        with open(os.path.join(GUI, "title", name + ".png.mcmeta"), "w", newline="\n") as fh:
            json.dump({"texture": {"blur": True}}, fh, indent=2)


def sky_colour(el):
    """Colour of the night sky by elevation (radians): violet overhead, a pale haze on the horizon, the void below."""
    zen = np.array((10, 7, 20.0))
    mid = np.array((30, 20, 46.0))
    haze = np.array((92, 78, 104.0))
    void = np.array((8, 6, 14.0))
    e = el[..., None]
    up = np.clip(e / 0.9, 0, 1)
    c = haze * (1 - np.clip(up * 3, 0, 1)) + mid * np.clip(up * 3, 0, 1)
    c = c * (1 - np.clip((up - 0.33) * 1.5, 0, 1)) + zen * np.clip((up - 0.33) * 1.5, 0, 1)
    down = np.clip(-e / 0.5, 0, 1)
    return c * (1 - down) + void * down


def panorama():
    """Six faces of a cube round the camera. Everything that is not a plain gradient (islands, the Coil, lanterns)
    sits well inside one face, so no seam has to match anything but the sky's colour."""
    N = 1024
    r = random.Random(2026)
    u = (np.arange(N) + 0.5) / N * 2 - 1
    U, V = np.meshgrid(u, u)
    faces, elevs = [], []
    for k in range(6):
        if k < 4:
            # a side: up is the top of the picture
            el = np.arctan2(-V, np.sqrt(1 + U * U))
            az = np.arctan2(U, 1) + k * math.pi / 2
        elif k == 4:
            el = np.arctan2(1, np.sqrt(U * U + V * V))
            az = np.arctan2(U, V)
        else:
            el = -np.arctan2(1, np.sqrt(U * U + V * V))
            az = np.arctan2(U, V)
        c = sky_colour(el)
        a = canvas(N, N)
        a[..., :3] = c
        a[..., 3] = 255
        # stars, overhead only, faint
        sr = rng(100 + k)
        for _ in range(260 if k == 4 else 90):
            x, y = sr.integers(4, N - 4), sr.integers(4, N - 4)
            if el[y, x] > 0.35:
                b = sr.uniform(60, 150) * min(1, (el[y, x] - 0.35) * 3)
                a[y:y + 2, x:x + 2, :3] += b
        faces.append(a)
        elevs.append(el)
    img = [Image.fromarray(np.clip(f, 0, 255).astype(np.uint8)) for f in faces]

    def island(d, cx, cy, s, shade, lantern):
        # a floating island: a flat top, a jagged underside hanging into the haze
        top = [(cx - s, cy), (cx - s * 0.7, cy - s * 0.12), (cx + s * 0.6, cy - s * 0.1), (cx + s, cy)]
        under = [(cx + s, cy), (cx + s * 0.55, cy + s * 0.35), (cx + s * 0.2, cy + s * 0.5), (cx, cy + s * 0.95),
                 (cx - s * 0.15, cy + s * 0.55), (cx - s * 0.55, cy + s * 0.4), (cx - s, cy)]
        d.polygon(top + under, fill=shade)
        # a tree and a hut on top
        d.rectangle((cx - s * 0.45, cy - s * 0.42, cx - s * 0.41, cy - s * 0.1), fill=shade)
        d.ellipse((cx - s * 0.6, cy - s * 0.62, cx - s * 0.26, cy - s * 0.32), fill=shade)
        d.rectangle((cx + s * 0.1, cy - s * 0.3, cx + s * 0.4, cy - s * 0.1), fill=shade)
        d.polygon([(cx + s * 0.05, cy - s * 0.3), (cx + s * 0.25, cy - s * 0.45), (cx + s * 0.45, cy - s * 0.3)], fill=shade)
        if lantern:
            lx, ly = cx + s * 0.2, cy - s * 0.22
            d.ellipse((lx - s * 0.05, ly - s * 0.05, lx + s * 0.05, ly + s * 0.05), fill=(255, 190, 100, 255))

    def coil(layer, cx, cy, s, shade):
        # three arches of the Coil, up out of the haze and back down into it, each further off and paler
        for i, (dx, sc, far) in enumerate(((0, 1.0, 0.0), (s * 0.78, 0.7, 0.35), (s * 1.28, 0.48, 0.6))):
            part = Image.new("RGBA", layer.size, (0, 0, 0, 0))
            d = ImageDraw.Draw(part)
            ax, R, th = cx + dx, s * 0.36 * sc, s * 0.075 * sc
            col = tuple(int(shade[j] + (92 - shade[j]) * far * 0.7) for j in range(3)) + (255,)
            d.ellipse((ax - R - th, cy - R - th, ax + R + th, cy + R + th), fill=col)
            d.ellipse((ax - R + th, cy - R + th, ax + R - th, cy + R - th), fill=(0, 0, 0, 0))
            for fa in (-1.0, -0.6, -0.2, 0.2, 0.6, 1.0):
                fx, fy = ax + math.sin(fa) * (R + th * 0.8), cy - math.cos(fa) * (R + th * 0.8)
                d.polygon([(fx - th * 0.6, fy + th * 0.3), (fx + th * 0.2, fy - th * 1.1), (fx + th * 0.6, fy + th * 0.3)], fill=col)
            arr = np.array(part)
            arr[int(cy):, :, 3] = 0  # below the haze line it is in the fog
            layer.alpha_composite(Image.fromarray(arr))

    horizon = N // 2
    for k in range(4):
        layer = Image.new("RGBA", (N, N), (0, 0, 0, 0))
        if k == 1:
            coil(layer, 190, horizon + 70, 470, (40, 32, 56))
        d = ImageDraw.Draw(layer)
        n = r.randint(2, 3)
        for i in range(n):
            s = r.uniform(50, 150) * (1.5 if i == 0 else 1)
            cx = 180 + i * (660 / max(1, n - 1)) + r.uniform(-40, 40)
            cy = horizon + r.uniform(-60, 120)
            shade = (24 + i * 10, 20 + i * 8, 34 + i * 10, 255)
            island(d, cx, cy, s, shade, r.random() < 0.7)
        # the haze swallows the bottom of everything that hangs below the horizon
        arr = np.array(layer).astype(float)
        fade = np.clip(1 - (np.arange(N) - horizon - 60) / 260.0, 0, 1)[:, None]
        arr[..., 3] *= fade
        layer = Image.fromarray(arr.astype(np.uint8))
        img[k].alpha_composite(layer)
        # a thin veil of haze across the horizon, in front of the islands
        veil = canvas(N, N)
        band = np.exp(-((elevs[k] + 0.12) / 0.16) ** 2)
        veil[..., :3] = (92, 78, 104)
        veil[..., 3] = np.clip(band * 200, 0, 255)
        img[k].alpha_composite(Image.fromarray(veil.astype(np.uint8)))
    folder = os.path.join(GUI, "title", "background")
    os.makedirs(folder, exist_ok=True)
    for k in range(6):
        img[k].convert("RGB").save(os.path.join(folder, "panorama_%d.png" % k), optimize=True)
    # the overlay the game lays over the panorama: a dark vignette
    v = canvas(256, 256)
    yy, xx = np.mgrid[0:256, 0:256]
    dd = np.sqrt(((xx - 127.5) / 128) ** 2 + ((yy - 127.5) / 128) ** 2)
    v[..., :3] = (6, 4, 10)
    v[..., 3] = np.clip((dd - 0.45) * 220, 0, 200)
    save(v, os.path.join(folder, "panorama_overlay.png"))


def pack_icon():
    a = canvas(128, 128)
    yy = np.arange(128)[:, None]
    a[..., :3] = np.array((14, 10, 26.0)) * (1 - yy[..., None] / 128) + np.array((70, 56, 84.0)) * (yy[..., None] / 128)
    a[..., 3] = 255
    # the one block, floating
    b = (40, 44, 48, 40)
    fill(a, b[0], b[1], b[2], b[3], (96, 92, 94))
    fill(a, b[0], b[1], b[2], 6, (84, 112, 60))
    stone = noise(128, 128, 9)
    tint(a, b[0], b[1] + 6, b[2], b[3] - 6, stone, 10)
    fill(a, b[0], b[1] + b[3] - 2, b[2], 2, (60, 56, 60))
    fill(a, 62, 34, 4, 6, (255, 196, 100))
    img = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8))
    d = ImageDraw.Draw(img)
    d.text((64, 108), "NIGHTBLOCK", font=font(15), fill=(230, 222, 204, 255), anchor="mm")
    img.save(os.path.join(OUT, "pack.png"), optimize=True)


def main():
    if os.path.isdir(OUT):
        shutil.rmtree(OUT)
    os.makedirs(GUI)
    with open(os.path.join(OUT, "pack.mcmeta"), "w", newline="\n") as fh:
        json.dump({"pack": {"pack_format": 15, "description": "Nightblock Look: stone menus and a night sky. Goes above Ashen."}}, fh, indent=2)
    shutil.copy(FONT_LICENSE, os.path.join(OUT, "license_cinzel_ofl.txt"))
    with open(os.path.join(OUT, "README.txt"), "w", newline="\n") as fh:
        fh.write("Nightblock Look - made for Nightblock by resourcepack/make_look.py, all of it painted by that script.\n"
                 "Lettering set in Cinzel by Natanael Gama / The Cinzel Project Authors (SIL Open Font License,\n"
                 "license_cinzel_ofl.txt). Load it above Ashen (or any other pack): it changes only the menus, the\n"
                 "hotbar, the containers listed in make_look.py, the title and the menu sky.\n")
    inventory()
    generic_54()
    crafting_table()
    widgets()
    tiles()
    title()
    panorama()
    pack_icon()
    print("wrote", OUT)


if __name__ == "__main__":
    main()
