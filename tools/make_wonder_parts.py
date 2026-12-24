"""The parts Nightblock draws over a wonder weapon (see WonderParts.java). All our own shapes and colours: TaCZ's gun is
neither copied nor changed, these are hung on its moving bones while it is drawn.

Measured like TaCZ's guns, 16 to a block: x to the left of whoever holds the gun, y up, the muzzle towards -z.
(In the files x is turned round, because WonderParts turns the parts the right way up by half a turn.)

Run from the project folder:  python tools/make_wonder_parts.py
Writes  models/block/wonder/<gun>/*.json and textures/block/wonder_<gun>.png
"""
import json, os, random
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "nightblock")
CELL, SIDE, FINE = 32, 128, 8        # texels: a material, the sheet, and per unit of length


class Gun:
    def __init__(self, name, seed):
        self.name, self.rng, self.mats, self.parts = name, random.Random(seed), {}, {}
        self.img = Image.new("RGBA", (SIDE, SIDE), (0, 0, 0, 0))

    def mat(self, name, fn):
        i = len(self.mats)
        ox, oy = i % 4 * CELL, i // 4 * CELL
        self.mats[name] = (ox, oy)
        for y in range(CELL):
            for x in range(CELL):
                self.img.putpixel((ox + x, oy + y), tuple(max(0, min(255, int(v))) for v in fn(x, y)) + (255,))

    def speck(self, base, rough=0.1, grain=None):
        """Worn material: patches, and streaks along it when it has a grain."""
        r = self.rng
        big = [[r.uniform(-1, 1) for _ in range(9)] for _ in range(9)]
        line = [r.uniform(-1, 1) for _ in range(CELL)]

        def f(x, y):
            k = 1 + rough * (big[y // 4][x // 4] + r.uniform(-0.6, 0.6) + (line[y] if grain else 0))
            return [v * k for v in base]
        return f

    def glow(self, core, edge):
        """Bright all over, brightest in the middle rows."""
        return lambda x, y: [edge[i] + (core[i] - edge[i]) * (1 - abs(y - 15.5) / 16) for i in range(3)]

    def box(self, part, mat, x0, y0, z0, x1, y1, z1, rot=None):
        self.parts.setdefault(part, []).append((mat, (x0, y0, z0), (x1, y1, z1), rot))

    def both(self, part, mat, x0, y0, z0, x1, y1, z1, rot=None):
        """The same on either side."""
        self.box(part, mat, x0, y0, z0, x1, y1, z1, rot)
        if rot and rot[0] != "x":
            rot = (rot[0], -rot[1], (-rot[2][0],) + tuple(rot[2][1:]))
        elif rot:
            rot = (rot[0], rot[1], (-rot[2][0],) + tuple(rot[2][1:]))
        self.box(part, mat, -x1, y0, z0, -x0, y1, z1, rot)

    def element(self, b):
        mat, (x0, y0, z0), (x1, y1, z1), rot = b
        assert x0 < x1 and y0 < y1 and z0 < z1, b
        ox, oy = self.mats[mat]

        def uv(w, h):
            w, h = min(CELL, max(1, round(w * FINE))), min(CELL, max(1, round(h * FINE)))
            u, v = ox + self.rng.randint(0, CELL - w), oy + self.rng.randint(0, CELL - h)
            return [round(c * 16 / SIDE, 4) for c in (u, v, u + w, v + h)]
        dx, dy, dz = x1 - x0, y1 - y0, z1 - z0
        faces = {f: {"uv": uv(*s), "texture": "#t"} for f, s in
                 dict(north=(dx, dy), south=(dx, dy), east=(dz, dy), west=(dz, dy), up=(dx, dz), down=(dx, dz)).items()}
        e = {"from": [round(-x1, 4), round(y0, 4), round(z0, 4)], "to": [round(-x0, 4), round(y1, 4), round(z1, 4)], "faces": faces}
        if rot:
            axis, angle, (px, py, pz) = rot
            e["rotation"] = {"axis": axis, "angle": angle if axis == "x" else -angle, "origin": [round(-px, 4), py, pz]}
        return e

    def write(self):
        folder = os.path.join(OUT, "models", "block", "wonder", self.name)
        os.makedirs(folder, exist_ok=True)
        tex = "nightblock:block/wonder_" + self.name
        self.img.save(os.path.join(OUT, "textures", "block", "wonder_" + self.name + ".png"))
        for part, boxes in self.parts.items():
            with open(os.path.join(folder, part + ".json"), "w", newline="\n") as f:
                json.dump({"textures": {"t": tex, "particle": tex}, "elements": [self.element(b) for b in boxes]}, f, separators=(",", ":"))
        print(self.name, {p: len(b) for p, b in self.parts.items()})


def last_rites():
    """M1911: a pistol for a funeral. Seven candles, one for each round, a bell under the barrel and a skull on the hammer."""
    g = Gun("last_rites", 1911)
    g.mat("iron", g.speck((44, 42, 52), 0.16))
    g.mat("edge", g.speck((104, 102, 118), 0.12))
    g.mat("bone", g.speck((214, 200, 168), 0.09, True))
    g.mat("dark_bone", g.speck((150, 130, 98), 0.12, True))
    g.mat("wax", g.speck((236, 226, 200), 0.05))
    g.mat("brass", g.speck((186, 140, 62), 0.12))
    g.mat("socket", g.speck((18, 12, 16), 0.1))
    g.mat("ember", g.glow((255, 246, 190), (255, 158, 48)))
    g.mat("cold", g.glow((250, 255, 255), (130, 214, 255)))

    # --- slide: ribs over the top, a shelf of candles on the left, a cross on the right
    for i, z in enumerate((-5.55, -4.35, -3.15, -1.95)):
        g.both("slide", "bone", 0.58, 4.5, z, 0.74, 5.75, z + 0.3)
        g.both("slide", "bone", 0.36, 5.72, z + 0.03, 0.7, 5.9, z + 0.27)
        g.both("slide", "dark_bone", 0.56, 4.32, z - 0.04, 0.8, 4.52, z + 0.34)
    g.box("slide", "brass", 0.6, 4.55, -5.9, 1.2, 4.68, 2.3)
    g.box("slide", "iron", 0.6, 4.4, -5.7, 1.0, 4.55, 2.1)
    g.box("slide", "brass", 1.14, 4.68, -5.9, 1.2, 4.78, 2.3)
    for i in range(7):
        z, top = candle(i)
        g.box("slide", "wax", 0.8, 4.68, z - 0.15, 1.1, top, z + 0.15)
        g.box("slide", "wax", 0.76, 4.68, z - 0.21, 1.13, 4.76, z + 0.2)
        g.box("slide", "wax", 1.08, top - 0.32 - 0.04 * (i % 3), z - 0.05, 1.14, top - 0.05, z + 0.06)
        g.box("slide", "socket", 0.93, top, z - 0.02, 0.97, top + 0.08, z + 0.02)
    g.box("slide", "edge", -0.72, 4.55, 0.95, -0.58, 5.65, 1.2)
    g.box("slide", "edge", -0.72, 5.15, 0.6, -0.58, 5.4, 1.55)

    # --- frame: tusks along the dust cover that pass the muzzle, and the yoke of the bell
    g.both("frame", "bone", 0.5, 3.75, -4.4, 0.84, 4.2, -1.4)
    g.both("frame", "bone", 0.54, 3.85, -6.6, 0.84, 4.2, -4.2, ("x", 22.5, (0.7, 4.0, -4.3)))
    g.both("frame", "dark_bone", 0.58, 4.86, -8.2, 0.8, 5.1, -6.35)
    g.both("frame", "bone", 0.62, 4.9, -9.0, 0.76, 5.04, -8.1, ("x", 22.5, (0.7, 5.0, -8.1)))
    g.both("frame", "iron", 0.46, 3.65, -2.6, 0.9, 4.3, -2.2)
    g.both("frame", "iron", 0.46, 3.65, -4.3, 0.9, 4.3, -3.9)
    g.box("frame", "iron", -0.9, 3.5, -4.3, 0.9, 3.72, -3.9)
    g.box("frame", "brass", -0.12, 3.2, -4.22, 0.12, 3.52, -3.98)

    # --- bell: hangs from y 3.25, z -4.1
    b = lambda m, r, y0, y1: g.box("bell", m, -r, y0, -4.1 - r, r, y1, -4.1 + r)
    b("brass", 0.16, 3.0, 3.25)
    b("brass", 0.3, 2.78, 3.02)
    b("brass", 0.4, 2.3, 2.8)
    b("edge", 0.44, 2.46, 2.54)
    b("brass", 0.54, 2.08, 2.32)
    b("socket", 0.42, 2.06, 2.1)
    b("iron", 0.12, 1.88, 2.1)

    # --- skull on the hammer, facing the one who shoots
    g.box("skull", "bone", -0.42, 4.95, 3.55, 0.42, 5.62, 4.3)
    g.box("skull", "bone", -0.34, 5.6, 3.65, 0.34, 5.74, 4.2)
    g.box("skull", "dark_bone", -0.3, 4.62, 3.7, 0.3, 4.98, 4.26)
    g.both("skull", "socket", 0.1, 5.14, 4.28, 0.33, 5.38, 4.32)
    g.box("skull", "socket", -0.05, 5.0, 4.28, 0.05, 5.12, 4.32)
    for x in (-0.2, -0.04, 0.12):
        g.box("skull", "socket", x, 4.66, 4.25, x + 0.06, 4.9, 4.28)
    for name, m in (("eyes", "ember"), ("eyes_last", "cold")):
        g.both(name, m, 0.15, 5.19, 4.3, 0.27, 5.31, 4.36)

    # --- magazine: a coffin for a floor plate (WonderParts tilts it to the slant of the grip's foot)
    g.box("mag", "bone", -0.64, 0.0, 1.5, 0.64, 0.16, 4.3)
    g.box("mag", "iron", -0.6, -0.5, 1.55, 0.6, 0.02, 4.25)
    g.box("mag", "iron", -0.78, -0.5, 1.95, 0.78, 0.02, 3.0)
    g.box("mag", "edge", -0.1, -0.56, 1.8, 0.1, -0.48, 3.9)
    g.box("mag", "edge", -0.4, -0.56, 2.3, 0.4, -0.48, 2.5)

    # --- a flame, drawn over each candle still burning: its foot at the origin
    for name, m in (("flame", "ember"), ("flame_last", "cold")):
        g.box(name, m, -0.09, 0.0, -0.09, 0.09, 0.26, 0.09)
        g.box(name, m, -0.055, 0.24, -0.055, 0.055, 0.42, 0.055)
    g.write()


def candle(i):
    """Where candle i (0 at the muzzle) stands, and how high it still is. WonderParts has the same."""
    return -5.45 + i * 1.12, 5.42 - (i * 5 % 7) * 0.075


def spots():
    """The halo of a flame (black at the rim: it is added to what is behind it) and a puff of smoke, both tinted in game."""
    n, folder = 64, os.path.join(OUT, "textures", "misc")
    os.makedirs(folder, exist_ok=True)
    glow, smoke = Image.new("RGBA", (n, n)), Image.new("RGBA", (n, n))
    for y in range(n):
        for x in range(n):
            d = min(1, ((x - n / 2 + 0.5) ** 2 + (y - n / 2 + 0.5) ** 2) ** 0.5 / (n / 2 - 1))
            g = round(255 * (0.65 * (1 - d) ** 2.4 + 0.35 * max(0, 1 - d * 3)))
            glow.putpixel((x, y), (g, g, g, 255))
            smoke.putpixel((x, y), (255, 255, 255, round(255 * (1 - d) ** 1.5)))
    glow.save(os.path.join(folder, "wonder_glow.png"))
    smoke.save(os.path.join(folder, "wonder_smoke.png"))


if __name__ == "__main__":
    spots()
    last_rites()
