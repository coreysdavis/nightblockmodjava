"""The gates to the zones (0.100.0, see ZoneGate.java): one for each zone, with two leaves that swing open and a lock that drops.
Our own drawing, nothing from vanilla or anyone's pack.

A gate is five blocks wide and up to six high. It is drawn in its own measure: x 0-80 across, y up, z 0-16 through (8 is the middle,
+z the zone's side), 16 to a block. The frame is cut into six block models (a model may reach one block past its own), and
the leaves and the lock are models that ZoneGateRenderer turns.

Run from the project folder:  python tools/make_gates.py
Writes  models/block/gate/*.json, blockstates/zone_gate.json, textures/block/gate_*.png
"""
import json, os, random, shutil
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "src", "main", "resources", "assets", "nightblock")
MODELS = os.path.join(OUT, "models", "block", "gate")
STYLES = ["plain", "cemetery", "garden", "foundry", "road", "crypt"]
ANCHORS = [(0, 1), (2, 1), (4, 1), (0, 4), (2, 4), (4, 4)]  # the cells (column, row) that carry a piece of the frame


class Sheet:
    """A 256x256 texture: sixteen materials of 64x64."""

    def __init__(self, seed):
        self.img, self.rng, self.mats = Image.new("RGBA", (256, 256), (0, 0, 0, 0)), random.Random(seed), {}

    def add(self, name, fn):
        i = len(self.mats)
        ox, oy = i % 4 * 64, i // 4 * 64
        self.mats[name] = (ox, oy)
        for y in range(64):
            for x in range(64):
                c = fn(x, y)
                if c is not None:
                    self.img.putpixel((ox + x, oy + y), tuple(max(0, min(255, int(v))) for v in c[:3]) + (255,))


def noise(rng, size=4):
    g = [[rng.uniform(-1, 1) for _ in range(64 // size)] for _ in range(64 // size)]
    return lambda x, y: g[y // size % len(g)][x // size % len(g)]


def stone(s, base, course=0, wide=16, moss=None, amount=0.0, rough=0.1):
    """Dressed stone; with courses of blocks; with moss in the low spots."""
    a, b, m = noise(s.rng, 2), noise(s.rng, 8), noise(s.rng, 4)
    tone = [[s.rng.uniform(0.9, 1.08) for _ in range(16)] for _ in range(64)]

    def f(x, y):
        k = 1 + rough * (0.6 * a(x, y) + 0.8 * b(x, y)) + s.rng.uniform(-0.03, 0.03)
        if course:
            r = y // course
            xx = x + (wide // 2 if r % 2 else 0)
            k *= tone[r][xx // wide % 16]
            if y % course == course - 1 or xx % wide == wide - 1:
                k *= 0.66
            elif y % course == 0 or xx % wide == 0:
                k *= 1.12
        c = [v * k for v in base]
        if moss and m(x, y) + 0.5 * a(x, y) > 1 - amount * 2:
            c = [v * (0.9 + 0.2 * a(x, y)) for v in moss]
        return c
    return f


def metal(s, base, rust=None, amount=0.0, streak=True):
    a, m = noise(s.rng, 2), noise(s.rng, 4)
    col = [s.rng.uniform(0.92, 1.08) for _ in range(64)]

    def f(x, y):
        k = (col[x] if streak else 1) * (1 + 0.06 * a(x, y)) * s.rng.uniform(0.97, 1.03)
        c = [v * k for v in base]
        if rust and m(x, y) + 0.6 * a(x, y) > 1 - amount * 2:
            c = [v * (0.9 + 0.15 * a(x, y)) for v in rust]
        return c
    return f


def plate(s, base, rust):
    """Riveted sheet: seams each 16, a rivet at each corner and halfway."""
    m = metal(s, base, rust, 0.3)

    def f(x, y):
        c, u, v = m(x, y), x % 16, y % 16
        k = 0.6 if u == 15 or v == 15 else 1.15 if u == 0 or v == 0 else 1
        if (u in (2, 3, 12, 13)) and (v in (2, 3, 12, 13)):
            k = 1.45 if u in (2, 12) and v in (2, 12) else 0.75
        return [t * k for t in c]
    return f


def leaf(s, tones, holes, bloom=None, odds=0.0):
    def f(x, y):
        r = s.rng.random()
        if r < holes:
            return None
        if bloom and s.rng.random() < odds:
            return s.rng.choice(bloom)
        return s.rng.choice(tones)
    return f


def glow(a, b):
    return lambda x, y: [p + (q - p) * (((x * 7 + y * 5) % 11) / 10) for p, q in zip(a, b)]


class Model:
    def __init__(self, sheet):
        self.sheet, self.boxes = sheet, []

    def box(self, x0, y0, z0, x1, y1, z1, mat, rot=None, lit=False, seed=None):
        """rot: (axis, angle, origin) with an angle of 22.5 or 45, as the game allows."""
        self.boxes.append((x0, y0, z0, x1, y1, z1, mat, rot, lit))

    def both(self, x0, y0, z0, x1, y1, z1, mat, rot=None, lit=False):
        """The box, and its mirror on the other side of the gate."""
        self.box(x0, y0, z0, x1, y1, z1, mat, rot, lit)
        r = rot and (rot[0], rot[1] if rot[0] == "x" else -rot[1], (80 - rot[2][0], rot[2][1], rot[2][2]))
        self.box(80 - x1, y0, z0, 80 - x0, y1, z1, mat, r, lit)

    def element(self, b, ox, oy):
        x0, y0, z0, x1, y1, z1, mat, rot, lit = b
        mx, my = self.sheet.mats[mat]

        def uv(a, c, w, h):
            w, h = min(w, 64), min(h, 64)
            u, v = a % 64, c % 64
            u, v = min(u, 64 - w), min(v, 64 - h)
            return [round((mx + u) / 16, 4), round((my + v) / 16, 4), round((mx + u + w) / 16, 4), round((my + v + h) / 16, 4)]
        dx, dy, dz = x1 - x0, y1 - y0, z1 - z0
        faces = {"north": uv(x0, 96 - y1, dx, dy), "south": uv(x0, 96 - y1, dx, dy), "east": uv(z0 + 3, 96 - y1, dz, dy), "west": uv(z0 + 3, 96 - y1, dz, dy),
                 "up": uv(x0, z0 + 5, dx, dz), "down": uv(x0, z0 + 5, dx, dz)}
        if dz == 0:
            faces = {k: faces[k] for k in ("north", "south")}
        if dx == 0:
            faces = {k: faces[k] for k in ("east", "west")}
        e = {"from": [round(x0 - ox, 3), round(y0 - oy, 3), round(z0, 3)], "to": [round(x1 - ox, 3), round(y1 - oy, 3), round(z1, 3)],
             "faces": {k: {"uv": v, "texture": "#t"} for k, v in faces.items()}}
        if rot:
            a, g, o = rot
            e["rotation"] = {"origin": [o[0] - ox, o[1] - oy, o[2]], "axis": a, "angle": g}
        if lit:
            e["shade"] = False
            e["forge_data"] = {"block_light": 15, "sky_light": 15}
        return e

    def write(self, name, style, boxes, ox, oy):
        tex = "nightblock:block/gate_" + style
        with open(os.path.join(MODELS, name + ".json"), "w", newline="\n") as f:
            json.dump({"parent": "minecraft:block/block", "render_type": "minecraft:cutout", "textures": {"t": tex, "particle": tex},
                       "elements": [self.element(b, ox, oy) for b in boxes]}, f, separators=(",", ":"))

    def frame(self, style):
        parts = {a: [] for a in ANCHORS}

        def fits(b, a):
            cx, cy = a[0] * 16, a[1] * 16
            return b[0] >= cx - 16 and b[3] <= cx + 32 and b[1] >= cy - 16 and b[4] <= cy + 32

        def put(b):
            for a in ANCHORS:
                if fits(b, a):
                    parts[a].append(b)
                    return
            assert not b[7], ("a turned box must fit one piece", b)
            wide = not any(b[0] >= c * 16 - 16 and b[3] <= c * 16 + 32 for c in (0, 2, 4))
            for i, cut in ((0, 32), (0, 48), (1, 48)):
                if b[i] < cut < b[i + 3] and wide == (i == 0):
                    lo, hi = list(b), list(b)
                    lo[i + 3] = hi[i] = cut
                    put(tuple(lo)), put(tuple(hi))
                    return
            raise ValueError(b)
        for b in self.boxes:
            put(b)
        for (c, r), boxes in parts.items():
            self.write("%s_%d_%d" % (style, c, r), style, boxes, c * 16, r * 16)

    def moving(self, name, style, ox):
        self.write(style + "_" + name, style, self.boxes, ox, 16)


def leaves(sheet, style, draw):
    """draw(model, x): the left leaf, x(n) counting from the hinge (0) to the middle (24). The right one is its mirror."""
    left, right = Model(sheet), Model(sheet)

    class Pair:
        def box(self, a, y0, z0, b, y1, z1, mat, rot=None, lit=False):
            left.box(16 + a, y0, z0, 16 + b, y1, z1, mat, rot and (rot[0], rot[1], (16 + rot[2][0], rot[2][1], rot[2][2])), lit)
            right.box(64 - b, y0, z0, 64 - a, y1, z1, mat, rot and (rot[0], rot[1] if rot[0] == "x" else -rot[1], (64 - rot[2][0], rot[2][1], rot[2][2])), lit)
    draw(Pair())
    left.moving("left", style, 16)
    right.moving("right", style, 40)


def chain(m, mat, y=20, lock="lock"):
    """Two chains crossed over the middle and a padlock on them, on both faces of the gate."""
    for z0, z1 in ((4.2, 5.2), (10.8, 11.8)):
        for g in (22.5, -22.5):
            for i in range(-3, 4):
                m.box(40 + i * 3.4 - 1.4, y - (1 if i % 2 else 0.5), z0, 40 + i * 3.4 + 1.4, y + (1 if i % 2 else 0.5), z1, mat, ("z", g, (40, y, 8)))
    for z0, z1, h in ((2.6, 4.8, 2.3), (11.2, 13.4, 13.4)):
        m.box(36.5, y - 5, z0, 43.5, y + 2, z1, lock)
        m.box(37.5, y + 2, z0 + 0.5, 38.8, y + 5, z1 - 0.5, mat)
        m.box(41.2, y + 2, z0 + 0.5, 42.5, y + 5, z1 - 0.5, mat)
        m.box(37.5, y + 5, z0 + 0.5, 42.5, y + 6.2, z1 - 0.5, mat)
        m.box(39.2, y - 3.6, h, 40.8, y - 0.2, h + 0.3, "dark")


def plain():
    s = Sheet(11)
    s.add("stone", stone(s, (72, 73, 80), 8, 16))
    s.add("trim", stone(s, (92, 93, 102)))
    s.add("iron", metal(s, (70, 72, 80)))
    s.add("lock", metal(s, (176, 142, 72)))
    s.add("dark", lambda x, y: (18, 16, 22))
    s.add("fire", glow((90, 214, 226), (208, 252, 250)))
    m = Model(s)
    m.both(0, 0, 0, 16, 5, 16, "trim")
    m.both(2, 5, 2, 14, 46, 14, "stone")
    m.both(0.5, 46, 0.5, 15.5, 51, 15.5, "trim")
    m.both(3, 51, 3, 13, 53, 13, "stone")
    lantern(m, 8, 53, "iron", "fire")
    m.box(14, 49, 4, 66, 57, 12, "stone")
    m.box(12, 57, 3, 68, 60, 13, "trim")
    m.box(34, 47.5, 3, 46, 62, 13, "trim")
    m.frame("plain")

    def draw(p):
        for y in (3, 24, 43):
            p.box(0, y, 6.5, 24, y + 2.5, 9.5, "iron")
        for x in (0.5, 5.5, 10.5, 15.5, 21.5):
            p.box(x, 1, 7, x + 2, 47, 9, "iron")
    leaves(s, "plain", draw)
    k = Model(s)
    chain(k, "iron")
    k.moving("lock", "plain", 32)
    return s


def lantern(m, x, y, iron, fire):
    """One on each post: a cage with a light in it."""
    m.both(x - 4, y, 4, x + 4, y + 1.5, 12, iron)
    for a in (x - 3.5, x + 2.5):
        for z in (4.5, 10.5):
            m.both(a, y + 1.5, z, a + 1, y + 9, z + 1, iron)
    m.both(x - 2, y + 1.5, 6, x + 2, y + 6.5, 10, fire, None, True)
    m.both(x - 1, y + 6.5, 7, x + 1, y + 8.5, 9, fire, None, True)
    m.both(x - 4.5, y + 9, 3.5, x + 4.5, y + 10.5, 12.5, iron)
    m.both(x - 2.5, y + 10.5, 5.5, x + 2.5, y + 12.5, 10.5, iron)
    m.both(x - 0.75, y + 12.5, 7.25, x + 0.75, y + 16, 8.75, iron)


def spear(p, x, y0, y1, mat, z=8):
    """An iron bar with a spear point."""
    p.box(x - 0.8, y0, z - 0.8, x + 0.8, y1, z + 0.8, mat)
    p.box(x - 1.5, y1 - 0.6, z - 1.5, x + 1.5, y1 + 0.6, z + 1.5, mat)
    p.box(x - 1.1, y1 + 0.6, z - 0.6, x + 1.1, y1 + 2.8, z + 0.6, mat)
    p.box(x - 0.5, y1 + 2.8, z - 0.4, x + 0.5, y1 + 4.4, z + 0.4, mat)


def cemetery():
    s = Sheet(22)
    s.add("stone", stone(s, (126, 128, 130), 11, 20, (88, 100, 78), 0.12))
    s.add("trim", stone(s, (150, 152, 153), 0, 16, (92, 104, 80), 0.1))
    s.add("iron", metal(s, (44, 45, 52), (74, 56, 46), 0.12))
    s.add("lock", metal(s, (112, 100, 84), (120, 74, 44), 0.25))
    s.add("dark", lambda x, y: (16, 14, 20))
    s.add("fire", glow((70, 150, 235), (196, 236, 255)))
    s.add("bone", stone(s, (214, 206, 180), rough=0.07))
    m = Model(s)
    # The posts: a stepped foot, a sunk panel with a cross on both faces, a heavy cap, a lantern.
    m.both(0, 0, 0, 16, 4, 16, "trim")
    m.both(1, 4, 1, 15, 8, 15, "stone")
    m.both(2.5, 8, 2.5, 13.5, 43, 13.5, "stone")
    for z0, z1 in ((1.7, 2.5), (13.5, 14.3)):
        m.both(2.5, 8, z0, 4.5, 43, z1, "trim")
        m.both(11.5, 8, z0, 13.5, 43, z1, "trim")
        m.both(4.5, 40, z0, 11.5, 43, z1, "trim")
        m.both(4.5, 8, z0, 11.5, 11, z1, "trim")
        m.both(7, 16, z0, 9, 37, z1, "trim")
        m.both(5, 29, z0, 11, 31, z1, "trim")
    m.both(1, 43, 1, 15, 46, 15, "trim")
    m.both(0, 46, 0, 16, 49, 16, "trim")
    m.both(2, 49, 2, 14, 51, 14, "stone")
    lantern(m, 8, 51, "iron", "fire")
    # The overthrow: two iron arches rising to a skull, bars between them.
    for z0, z1 in ((7, 9),):
        m.both(13, 49, z0, 17, 51.5, z1, "iron")
        m.both(16, 49, z0, 41, 51, z1, "iron", ("z", 22.5, (16, 50, 8)))
        m.both(16, 58.8, z0, 34, 60.8, z1, "iron", ("z", 22.5, (16, 59.8, 8)))
        m.both(16, 51, z0 + 0.3, 17.5, 60, z1 - 0.3, "iron")
        m.both(21, 53, z0 + 0.3, 22.5, 62, z1 - 0.3, "iron")
        m.both(26, 55, z0 + 0.3, 27.5, 65, z1 - 0.3, "iron")
        m.both(31, 57, z0 + 0.3, 32.5, 67, z1 - 0.3, "iron")
    for x in (19, 24, 29):
        m.both(x - 0.6, 59 + (x - 14) * 0.41, 7.4, x + 0.6, 66 + (x - 14) * 0.41, 8.6, "iron")
        m.both(x - 1.3, 64 + (x - 14) * 0.41, 7.2, x + 1.3, 65 + (x - 14) * 0.41, 8.8, "iron")
    # The skull on its plaque, a crown of spikes over it.
    m.box(33, 57, 6, 47, 60, 10, "trim")
    m.box(34, 63, 3.5, 46, 73, 12.5, "bone")
    m.box(36, 60, 4.5, 44, 63, 11.5, "bone")
    for z0, z1 in ((3.2, 3.6), (12.4, 12.8)):
        m.box(35.4, 65, z0, 38.8, 68.6, z1, "dark")
        m.box(41.2, 65, z0, 44.6, 68.6, z1, "dark")
        m.box(36.6, 66, z0 - 0.1, 37.8, 67.2, z1 + 0.1, "fire", None, True)
        m.box(42.2, 66, z0 - 0.1, 43.4, 67.2, z1 + 0.1, "fire", None, True)
        m.box(39.3, 63.4, z0, 40.7, 65, z1, "dark")
    for z0, z1 in ((4.2, 4.6), (11.4, 11.8)):
        for x in (37.4, 39.4, 41.4):
            m.box(x, 60, z0, x + 0.7, 62.6, z1, "dark")
    m.box(33.5, 72, 3, 46.5, 73.6, 13, "iron")
    for x in (34.5, 40, 45.5):
        m.box(x - 0.8, 73.6, 7.2, x + 0.8, 78 + (2.5 if x == 40 else 0), 8.8, "iron")
    m.frame("cemetery")

    def draw(p):
        for y in (2, 8, 33):
            p.box(0, y, 7, 24, y + 1.6, 9, "iron")
        p.box(0, 1, 6.6, 1.8, 42, 9.4, "iron")
        p.box(22, 1, 6.6, 23.8, 46, 9.4, "iron")
        for i, x in enumerate((4.6, 8.2, 11.8, 15.4, 19)):
            spear(p, x, 1.5, 37 + i * 1.3, "iron")
        for x in (6.4, 10, 13.6, 17.2):        # short dog bars below, rings between the rails
            spear(p, x, 1.5, 12, "iron")
        for x in (2.6, 9.9, 17.2):
            p.box(x, 27, 7.4, x + 4, 28, 8.6, "iron")
            p.box(x, 31, 7.4, x + 4, 32, 8.6, "iron")
            p.box(x - 0.4, 28, 7.4, x + 0.6, 31, 8.6, "iron")
            p.box(x + 3.4, 28, 7.4, x + 4.4, 31, 8.6, "iron")
        p.box(1.8, 26, 7.2, 22, 27.2, 8.8, "iron")
    leaves(s, "cemetery", draw)
    k = Model(s)
    chain(k, "iron")
    k.moving("lock", "cemetery", 32)
    return s


def garden():
    s = Sheet(33)
    moss = (92, 122, 58)
    s.add("stone", stone(s, (138, 142, 122), 0, 16, moss, 0.22))
    s.add("trim", stone(s, (158, 160, 138), 0, 16, moss, 0.26))
    s.add("copper", metal(s, (86, 154, 130), (140, 98, 66), 0.16))
    s.add("lock", metal(s, (150, 104, 66), (92, 160, 134), 0.25))
    s.add("dark", lambda x, y: (22, 30, 26))
    greens = [(62, 104, 44), (78, 124, 52), (96, 142, 60), (52, 88, 42), (112, 156, 72)]
    s.add("leaf", leaf(s, greens, 0.16, [(206, 118, 178), (232, 168, 208)], 0.05))
    s.add("vine", leaf(s, greens, 0.42))
    s.add("wisteria", leaf(s, [(150, 104, 204), (176, 132, 224), (204, 168, 240), (122, 82, 176)], 0.34, greens, 0.1))
    s.add("fire", glow((255, 196, 96), (255, 244, 190)))
    s.add("petal", stone(s, (232, 150, 196), rough=0.12))
    m = Model(s)
    # The columns: fluted, on a round-shouldered foot, a square capital, a mound of green on top.
    m.both(0, 0, 0, 16, 5, 16, "trim")
    m.both(1.5, 5, 1.5, 14.5, 8, 14.5, "stone")
    m.both(3.6, 8, 3.6, 12.4, 42, 12.4, "stone")
    for a in (3.2, 6.8, 10.4):
        m.both(a, 8, 2.7, a + 2.4, 42, 13.3, "trim")
        m.both(2.7, 8, a, 13.3, 42, a + 2.4, "trim")
    m.both(1.5, 42, 1.5, 14.5, 45, 14.5, "stone")
    m.both(0, 45, 0, 16, 50, 16, "trim")
    m.both(1, 50, 1, 15, 56, 15, "leaf")
    m.both(3, 56, 2.5, 13, 60, 13, "leaf")
    m.both(5.5, 60, 5, 11, 63, 11, "leaf")
    # Green hanging down the columns.
    for z in (-0.3, 16.3):
        m.both(0.5, 30, z, 7.5, 50.5, z, "vine")
        m.both(9, 38, z, 15.5, 50.5, z, "vine")
        m.both(5.5, 41, z, 11, 50.5, z, "wisteria")
    m.both(-0.3, 26, 3, -0.3, 50.5, 13, "vine")
    m.both(2.4, 6, 2.4, 6.4, 26, 6.4, "vine")
    # The bough over the way: a stone lintel all but lost in leaves, wisteria hanging from it, a flower in the middle.
    m.box(14, 50, 4.5, 66, 54, 11.5, "stone")
    for x0, x1, y0, y1, d in ((14, 24, 53, 59, 1), (22, 33, 54, 62, 0), (31, 40, 53, 64, 1.5)):
        m.both(x0, y0, 2 + d, x1, y1, 14 - d, "leaf")
    m.both(26, 61, 4, 40, 67, 12, "leaf")
    m.box(35, 66, 5, 45, 70, 11, "leaf")
    for x, y, w in ((17, 45, 5), (23, 47.5, 4), (28, 43.5, 5), (34, 47, 5)):
        for z in (3.4, 12.6):
            m.both(x, y, z, x + w, 55, z, "wisteria" if x != 23 else "vine")
        m.both(x + w / 2, y + 1, 4, x + w / 2, 55, 12, "wisteria" if x != 23 else "vine")
    for z0, z1, c0, c1 in ((0.6, 2.2, 0, 0.7), (13.8, 15.4, 15.3, 16)):
        for g in (0, 45):
            r = ("z", g, (40, 59, 8)) if g else None
            m.box(34.5, 57.2, z0, 45.5, 60.8, z1, "petal", r)
            m.box(38.2, 53.5, z0, 41.8, 64.5, z1, "petal", r)
        m.box(38, 57, c0, 42, 61, c1, "fire", None, True)
    m.frame("garden")

    def draw(p):
        p.box(0, 1, 6.6, 2, 44, 9.4, "copper")
        p.box(21.8, 1, 6.6, 23.8, 44, 9.4, "copper")
        for y in (1, 13, 42):
            p.box(2, y, 7, 21.8, y + 2, 9, "copper")
        for x in (5.3, 9, 14, 17.6):
            p.box(x, 3, 7.3, x + 1.2, 13, 8.7, "copper")
        # Scrolls: square spirals, two up, two down.
        for x, y, f in ((3.5, 17, 1), (12.6, 17, -1), (3.5, 30, -1), (12.6, 30, 1)):
            p.box(x, y, 7.2, x + 7.8, y + 1.2, 8.8, "copper")
            p.box(x, y, 7.2, x + 1.2, y + 10, 8.8, "copper")
            p.box(x, y + 8.8, 7.2, x + 7.8, y + 10, 8.8, "copper")
            p.box(x + 6.6, y + (3 if f > 0 else 0), 7.2, x + 7.8, y + (10 if f > 0 else 7), 8.8, "copper")
            p.box(x + 2.8, y + (3 if f > 0 else 5.8), 7.2, x + 7.8, y + (4.2 if f > 0 else 7), 8.8, "copper")
        p.box(2, 28, 7.4, 21.8, 29.2, 8.6, "copper")
        p.box(11.3, 15, 7.4, 12.5, 42, 8.6, "copper")
        for z in (6.4, 9.6):
            p.box(0, 0.5, z, 11, 19, z, "vine")
            p.box(13, 32, z, 24, 45, z, "vine")
    leaves(s, "garden", draw)
    k = Model(s)
    chain(k, "copper")
    k.moving("lock", "garden", 32)
    return s


def foundry():
    s = Sheet(44)
    s.add("brick", stone(s, (112, 66, 54), 5, 10, (50, 40, 40), 0.12))
    s.add("steel", metal(s, (92, 94, 100), (128, 76, 46), 0.22))
    s.add("plate", plate(s, (104, 106, 112), (134, 80, 48)))
    s.add("lock", metal(s, (178, 52, 40), (110, 60, 44), 0.2))
    s.add("dark", lambda x, y: (22, 18, 18))
    s.add("fire", glow((255, 104, 24), (255, 214, 92)))
    s.add("hazard", lambda x, y: (222, 170, 40) if (x + y) // 4 % 2 else (34, 32, 34))
    s.add("brass", metal(s, (186, 140, 66), (120, 78, 46), 0.15))
    m = Model(s)
    # The posts: furnaces of brick in steel corners, a fire behind bars in each, a stack on top.
    m.both(0, 0, 0, 16, 5, 16, "steel")
    m.both(1.5, 5, 1.5, 14.5, 46, 14.5, "brick")
    for x in (0.5, 13):
        for z in (0.5, 13):
            m.both(x, 5, z, x + 2.5, 46, z + 2.5, "steel")
    for y in (20, 34):
        m.both(0.2, y, 0.2, 15.8, y + 2, 15.8, "steel")
    for z0, z1, b0, b1 in ((1.2, 1.5, 0.6, 1.2), (14.5, 14.8, 14.8, 15.4)):
        m.both(4, 9, z0, 12, 18, z1, "fire", None, True)
        for x in (5, 7.4, 9.8):
            m.both(x, 8.5, b0, x + 1.2, 18.5, b1, "dark")
        m.both(3, 24, z0 - 0.2, 13, 32, z1 + 0.2, "hazard")
    m.both(0, 46, 0, 16, 51, 16, "plate")
    m.both(4, 51, 4, 12, 68, 12, "steel")
    m.both(3, 56, 3, 13, 58, 13, "brass")
    m.both(3, 66, 3, 13, 70, 13, "steel")
    m.both(5, 70, 5, 11, 70.4, 11, "fire", None, True)
    # A girder across: flanges, web, rivets; a gear on it.
    m.box(14, 50, 2, 66, 52, 14, "steel")
    m.box(14, 52, 5, 66, 60, 11, "plate")
    m.box(14, 60, 2, 66, 62, 14, "steel")
    for x in (20, 27):
        for z0, z1 in ((3, 5), (11, 13)):
            m.both(x, 52, z0, x + 1.5, 60, z1, "steel")
    for z0, z1, h0, h1 in ((1.2, 3.6, 0.4, 1.2), (12.4, 14.8, 14.8, 15.6)):
        for g in (0, 45):
            r = ("z", g, (40, 58, 8)) if g else None
            m.box(30, 56, z0, 50, 60, z1, "brass", r)
            m.box(38, 48, z0, 42, 68, z1, "brass", r)
        m.box(33, 51, z0 + 0.3, 47, 65, z1 - 0.3, "brass")
        m.box(33, 51, z0 + 0.4, 47, 65, z1 - 0.4, "brass", ("z", 45, (40, 58, 8)))
        m.box(36, 54, h0, 44, 62, h1, "steel")
        m.box(38, 56, h0 - 0.4, 42, 60, h1 + 0.4, "dark")
    # Pipes from the stacks down behind the girder.
    m.both(12, 62, 6.5, 24, 65, 9.5, "brass")
    m.both(21, 60, 6.5, 24, 62, 9.5, "brass")
    m.frame("foundry")

    def draw(p):
        p.box(0, 1, 6, 24, 47, 10, "plate")
        for z0, z1 in ((4.8, 6), (10, 11.2)):
            p.box(0, 1, z0, 24, 4, z1, "steel")
            p.box(0, 44, z0, 24, 47, z1, "steel")
            p.box(0, 4, z0, 3, 44, z1, "steel")
            p.box(21, 4, z0, 24, 44, z1, "steel")
            p.box(3, 23, z0, 21, 26, z1, "steel")
            p.box(0.6, 32.6, z0 + 0.2, 23.4, 35.4, z1 - 0.2, "steel", ("z", 45, (12, 34, 8)))
        for z0, z1 in ((5.6, 6), (10, 10.4)):
            p.box(6, 8, z0, 18, 11, z1, "fire", None, True)
            p.box(3, 13, z0, 21, 18, z1, "hazard")
            for x in (8.4, 11.4, 14.4):
                p.box(x, 7.5, z0 - 0.4, x + 1.2, 11.5, z1 + 0.4, "dark")
    leaves(s, "foundry", draw)
    # A red hand wheel on a bar across both leaves, on each face.
    k = Model(s)
    for z0, z1, w0, w1, h0, h1 in ((3.4, 4.8, 1.4, 2.6, 1, 3.4), (11.2, 12.6, 13.4, 14.6, 12.6, 15)):
        k.box(24, 22.5, z0, 56, 26.5, z1, "steel")
        for g in (0, 45):
            r = ("z", g, (40, 24.5, 8)) if g else None
            for a in (-1, 1):
                x, y = 40 + a * 7.5, 24.5 + a * 7.5
                k.box(x - 1, 21.2, w0, x + 1, 27.8, w1, "lock", r)
                k.box(36.7, y - 1, w0, 43.3, y + 1, w1, "lock", r)
        k.box(33, 23.7, w0 + 0.2, 47, 25.3, w1 - 0.2, "lock")
        k.box(39.2, 17.5, w0 + 0.2, 40.8, 31.5, w1 - 0.2, "lock")
        k.box(38.3, 22.8, h0, 41.7, 26.2, h1, "brass")
    k.moving("lock", "foundry", 32)
    return s


def wood(s, base, board=0, rough=0.12):
    """Weathered timber: grain running up, darker cracks; with boards each so wide, a gap between them."""
    a, b = noise(s.rng, 2), noise(s.rng, 8)
    col = [s.rng.uniform(0.85, 1.1) for _ in range(64)]
    tone = [s.rng.uniform(0.88, 1.08) for _ in range(16)]
    crack = [s.rng.random() < 0.12 for _ in range(64)]

    def f(x, y):
        k = col[x] * (1 + rough * (0.4 * a(x // 3, y) + 0.8 * b(x, y // 4))) * s.rng.uniform(0.96, 1.04)
        if board:
            k *= tone[x // board % 16]
            if x % board == board - 1:
                k *= 0.45
        if crack[x] and (y * 7 + x) % 23 < 9:
            k *= 0.62
        return [v * k for v in base]
    return f


def road():
    """The Old Road's toll gate (0.132.0): timber posts on fieldstone, a beam with spikes along it and the toll board
    hanging under it, plank leaves with iron straps and a brace, and lanterns that burn a sick yellow."""
    s = Sheet(55)
    s.add("stone", stone(s, (104, 102, 96), 9, 13, (70, 84, 56), 0.2, 0.18))
    s.add("post", wood(s, (66, 54, 44)))
    s.add("plank", wood(s, (92, 84, 72), 6))
    s.add("iron", metal(s, (52, 48, 46), (98, 58, 38), 0.35))
    s.add("lock", metal(s, (128, 108, 70), (96, 74, 40), 0.3))
    s.add("dark", lambda x, y: (14, 12, 14))
    s.add("fire", glow((150, 160, 50), (226, 232, 140)))
    s.add("board", wood(s, (78, 50, 40), 8))
    m = Model(s)
    # The posts: a heap of fieldstone, a squared trunk with iron bands, a little roof of a cap.
    m.both(0, 0, 0, 16, 4, 16, "stone")
    m.both(1, 4, 1, 15, 8, 15, "stone")
    m.both(3.5, 8, 3.5, 12.5, 50, 12.5, "post")
    for y in (12, 30, 44):
        m.both(3, y, 3, 13, y + 1.5, 13, "iron")
    m.both(2, 50, 2, 14, 52, 14, "post")
    m.both(3, 52, 3, 13, 53.5, 13, "post")
    lantern(m, 8, 53.5, "iron", "fire")
    # The beam over the road and the spikes along it, so nothing climbs over without paying.
    m.box(13, 47, 4.5, 67, 52, 11.5, "post")
    m.box(12, 52, 5.5, 68, 53.5, 10.5, "post")
    for x in (17, 22, 27, 32, 37, 43, 48, 53, 58, 63):
        m.box(x - 0.7, 53.5, 7.3, x + 0.7, 57.5 + (1 if x % 2 else 0), 8.7, "iron")
        m.box(x - 0.35, 57.5 + (1 if x % 2 else 0), 7.65, x + 0.35, 59 + (1 if x % 2 else 0), 8.35, "iron")
    # Knee braces from the posts up to the beam.
    m.both(10, 40, 6.5, 22, 42, 9.5, "post", ("z", 45, (13, 41, 8)))
    # The toll board on two short chains, a dark slot in it where the coins went.
    # (On the road side of the leaves, so it hangs clear of them when they swing into the zone.)
    for x in (33, 47):
        m.box(x - 0.5, 45.5, 3.3, x + 0.5, 47, 4.3, "iron")
    m.box(30, 40.5, 2.8, 50, 45.5, 4.4, "board")
    m.box(36, 42.5, 2.6, 44, 43.5, 3.0, "dark")
    m.frame("road")

    def draw(p):
        for x in (0.5, 5.5, 10.5, 15.5, 20.5):
            p.box(x, 1, 7, x + 4.6, 45 if x < 20 else 44, 9, "plank")
        for y in (5, 37):
            p.box(0, y, 6.2, 24, y + 3, 7, "plank")
            p.box(0, y, 9, 24, y + 3, 9.8, "plank")
            p.box(0, y + 0.8, 5.8, 8, y + 2.2, 6.2, "iron")
            p.box(0, y + 0.8, 9.8, 8, y + 2.2, 10.2, "iron")
        p.box(-1, 20.5, 6.2, 25, 23.5, 7, "plank", ("z", 45, (12, 22, 8)))
        p.box(-1, 20.5, 9, 25, 23.5, 9.8, "plank", ("z", 45, (12, 22, 8)))
        for x in (3, 13, 21):
            for y in (6.5, 38.5):
                p.box(x - 0.6, y - 0.6, 5.6, x + 0.6, y + 0.6, 10.4, "iron")
    leaves(s, "road", draw)
    k = Model(s)
    chain(k, "iron", 26)
    k.moving("lock", "road", 32)
    return s


def crypt():
    """The Crypt's gate (0.171.0): grey stone piers banded in terracotta, a skull set in each, candles burning on top;
    a round arch over the way with a skull keystone; leaves of iron bars like a portcullis, a bronze boss on each."""
    s = Sheet(55)
    s.add("stone", stone(s, (112, 118, 126), 8, 16, (70, 76, 84), 0.15))
    s.add("terra", stone(s, (152, 82, 60), 4, 8))
    s.add("iron", metal(s, (62, 62, 70), (96, 70, 56), 0.12))
    s.add("bronze", metal(s, (104, 122, 96), (70, 96, 84), 0.3))
    s.add("bone", stone(s, (212, 202, 176)))
    s.add("dark", lambda x, y: (20, 18, 22))
    s.add("fire", glow((255, 186, 80), (255, 238, 176)))
    s.add("wax", lambda x, y: (226, 218, 196) if (x * 3 + y) % 7 else (236, 230, 212))
    m = Model(s)
    # The piers.
    m.both(0, 0, 0, 16, 5, 16, "terra")
    m.both(1.5, 5, 1.5, 14.5, 46, 14.5, "stone")
    for y in (18, 34):
        m.both(0.8, y, 0.8, 15.2, y + 2, 15.2, "terra")
    for z0, z1, d0, d1 in ((0.9, 1.5, 0.6, 0.9), (14.5, 15.1, 15.1, 15.4)):
        m.both(5, 23, z0, 11, 30, z1, "bone")
        for x in (6, 9):
            m.both(x, 26.5, d0, x + 1.2, 28, d1, "dark")
        m.both(7.6, 24.5, d0, 8.4, 25.5, d1, "dark")
    m.both(0, 46, 0, 16, 50, 16, "terra")
    m.both(3, 50, 3, 13, 51.5, 13, "stone")
    for x, z, h in ((5, 5, 5), (9.5, 6, 3.5), (6.5, 9.5, 4), (10, 10, 6)):
        m.both(x, 51.5, z, x + 1.4, 51.5 + h, z + 1.4, "wax")
        m.both(x + 0.2, 51.5 + h, z + 0.2, x + 1.2, 53.5 + h, z + 1.2, "fire", None, True)
    # The arch: a lintel, a ring of terracotta stepping up to the middle, a skull keystone.
    m.box(14, 47, 3, 66, 51, 13, "stone")
    m.both(14, 51, 3.5, 24, 54, 12.5, "terra")
    m.both(24, 51, 3.5, 32, 57, 12.5, "terra")
    m.box(32, 51, 3.5, 48, 59, 12.5, "terra")
    m.box(35, 51, 2, 45, 63, 14, "stone")
    for z0, z1, d0, d1 in ((1.4, 2, 1.1, 1.4), (14, 14.6, 14.6, 14.9)):
        m.box(36.5, 53, z0, 43.5, 61, z1, "bone")
        for x in (37.5, 40.8):
            m.box(x, 57, d0, x + 1.7, 59, d1, "dark")
        m.box(39.4, 55.5, d0, 40.6, 56.5, d1, "dark")
        m.box(38, 53.6, d0, 42, 54.3, d1, "dark")
    m.frame("crypt")

    def draw(p):
        for y in (2, 16, 31, 44):
            p.box(0, y, 6.5, 24, y + 2.5, 9.5, "iron")
        for x in (0.5, 5, 9.5, 14, 18.5, 22):
            p.box(x, 1, 7, x + 1.8, 47, 9, "iron")
        for z0, z1 in ((5.6, 6.5), (9.5, 10.4)):
            p.box(9, 21, z0, 17, 27, z1, "bronze")
            p.box(11.5, 23, z0 - 0.3, 14.5, 25, z1 + 0.3, "dark")
    leaves(s, "crypt", draw)
    k = Model(s)
    chain(k, "iron", 20, "bronze")
    k.moving("lock", "crypt", 32)
    return s


def main():
    shutil.rmtree(MODELS, ignore_errors=True)
    os.makedirs(MODELS)
    for name, fn in zip(STYLES, (plain, cemetery, garden, foundry, road, crypt)):
        fn().img.save(os.path.join(OUT, "textures", "block", "gate_%s.png" % name))
    # Which cells carry a piece; turned so that the model's +z faces the zone.
    parts = []
    for st in STYLES:
        for c, r in ANCHORS:
            for f, y in (("south", 0), ("west", 90), ("north", 180), ("east", 270)):
                a = {"model": "nightblock:block/gate/%s_%d_%d" % (st, c, r)}
                if y:
                    a["y"] = y
                parts.append({"when": {"style": st, "facing": f, "col": str(c), "row": str(r)}, "apply": a})
    with open(os.path.join(OUT, "blockstates", "zone_gate.json"), "w", newline="\n") as f:
        json.dump({"multipart": parts}, f, indent=0)
    print("gates:", ", ".join(STYLES))


main()
