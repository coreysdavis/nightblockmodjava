"""The parts Nightblock draws over a wonder weapon (see WonderParts.java). All our own shapes and colours: TaCZ's gun is
neither copied nor changed, these are hung on its moving bones while it is drawn.

Measured like TaCZ's guns, 16 to a block: x to the left of whoever holds the gun, y up, the muzzle towards -z.
(In the files x is turned round, because WonderParts turns the parts the right way up by half a turn.)

Run from the project folder:  python tools/make_wonder_parts.py
Writes  models/block/wonder/<gun>/*.json and textures/block/wonder_<gun>.png
"""
import json, math, os, random
from PIL import Image, ImageDraw, ImageFilter

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "nightblock")
CELL, SIDE, FINE = 32, 128, 8        # texels: a material, the sheet, and per unit of length


class Gun:
    def __init__(self, name, seed):
        self.name, self.rng, self.mats, self.parts = name, random.Random(seed), {}, {}
        self.tinted = set()      # parts that WonderParts lays a colour over
        self.img = Image.new("RGBA", (SIDE, SIDE), (0, 0, 0, 0))

    def mat(self, name, fn, alpha=255):
        i = len(self.mats)
        ox, oy = i % 4 * CELL, i // 4 * CELL
        self.mats[name] = (ox, oy)
        for y in range(CELL):
            for x in range(CELL):
                self.img.putpixel((ox + x, oy + y), tuple(max(0, min(255, int(v))) for v in fn(x, y)) + (alpha,))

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

    def element(self, b, tint=False):
        mat, (x0, y0, z0), (x1, y1, z1), rot = b
        assert x0 < x1 and y0 < y1 and z0 < z1 and min(-x1, y0, z0) >= -16 and max(-x0, y1, z1) <= 32, b     # the game takes no more
        ox, oy = self.mats[mat]

        def uv(w, h):
            w, h = min(CELL, max(1, round(w * FINE))), min(CELL, max(1, round(h * FINE)))
            u, v = ox + self.rng.randint(0, CELL - w), oy + self.rng.randint(0, CELL - h)
            return [round(c * 16 / SIDE, 4) for c in (u, v, u + w, v + h)]
        dx, dy, dz = x1 - x0, y1 - y0, z1 - z0
        faces = {f: {"uv": uv(*s), "texture": "#t"} for f, s in
                 dict(north=(dx, dy), south=(dx, dy), east=(dz, dy), west=(dz, dy), up=(dx, dz), down=(dx, dz)).items()}
        if tint:
            for f in faces.values():
                f["tintindex"] = 0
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
                json.dump({"textures": {"t": tex, "particle": tex}, "elements": [self.element(b, part in self.tinted) for b in boxes]}, f, separators=(",", ":"))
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


def backblast():
    """Sawn-off: somebody bolted a rocket's two nozzles to it. Red paint, hazard stripes, copper, fins, a gauge that goes mad."""
    g = Gun("backblast", 12)
    g.mat("red", g.speck((176, 38, 30), 0.12))
    g.mat("cream", g.speck((226, 212, 180), 0.08))
    g.mat("copper", g.speck((190, 108, 62), 0.14))
    g.mat("steel", g.speck((92, 94, 102), 0.12))
    g.mat("dark", g.speck((30, 28, 32), 0.12))
    g.mat("hazard", lambda x, y: (236, 184, 40) if (x + y) // 5 % 2 else (28, 26, 28))
    g.mat("hot", g.speck((250, 250, 250), 0.08))
    g.mat("dial", g.speck((240, 236, 220), 0.03))
    g.mat("needle", lambda x, y: (220, 30, 24))
    g.tinted |= {"coils", "throat"}
    F = "front"
    # --- two nozzles, each a stack of square rings that open towards the front
    for z0, z1, r in ((-11.6, -10.4, 0.62), (-12.6, -11.6, 0.72), (-13.6, -12.6, 0.86), (-14.6, -13.6, 1.02)):
        for a, b, m in ((r, r * 0.62, "copper"), (r * 0.62, r, "copper")):       # a square and a cross: nearly round
            for s in (-1, 1):
                c = s * 0.78 + (s * (r - 0.62) * 0.55)
                if z0 > -14.6:
                    g.box(F, m, c - a, 9.1 - b, z0, c + a, 9.1 + b, z1)
    for s in (-1, 1):                                                              # the open mouth
        c, r = s * 1.0, 1.02
        for x0, y0, x1, y1 in ((-r, r * 0.72, r, r), (-r, -r, r, -r * 0.72), (-r, -r * 0.72, -r * 0.74, r * 0.72), (r * 0.74, -r * 0.72, r, r * 0.72)):
            g.box(F, "steel", c + x0, 9.1 + y0, -14.9, c + x1, 9.1 + y1, -13.6)
        g.box("throat", "hot", c - 0.74, 8.38, -13.75, c + 0.74, 9.82, -13.65)
    # --- hoops round both barrels, and between them the bare metal that heats up
    for z in (-10.4, -7.3, -4.2):
        g.box(F, "copper", -1.55, 8.25, z, 1.55, 10.05, z + 0.5)
        g.both(F, "steel", 1.5, 8.7, z + 0.05, 1.72, 9.3, z + 0.45)
    for z in (-9.85, -6.75):
        for k in range(4):
            g.both("coils", "hot", 0.12, 8.42, z + k * 0.62, 1.42, 9.86, z + k * 0.62 + 0.4)
    # --- fins, swept back
    for s in (("y", 22.5),):
        g.both(F, "red", 1.5, 8.85, -5.6, 3.3, 9.1, -3.4, (s[0], -s[1], (1.5, 9.0, -4.4)))
        g.both(F, "cream", 3.2, 8.82, -5.3, 3.6, 9.13, -3.2, (s[0], -s[1], (1.5, 9.0, -4.4)))
    g.box(F, "red", -0.14, 6.4, -9.8, 0.14, 8.4, -7.6, ("x", -22.5, (0, 8.4, -8.6)))
    # --- behind the hinge: striped cheeks, a bottle of something on the right, and the gauge on the left
    R = "rear"
    g.both(R, "hazard", 1.0, 7.4, 1.6, 1.24, 9.2, 5.6)
    g.box(R, "red", -2.5, 7.2, 1.2, -1.3, 8.4, 5.8)
    g.box(R, "red", -2.4, 7.1, 1.4, -1.4, 8.5, 5.6)
    g.box(R, "cream", -2.54, 7.16, 3.0, -1.26, 8.44, 3.7)
    g.box(R, "copper", -2.1, 7.55, 0.4, -1.7, 8.05, 1.3)
    g.box(R, "copper", -2.05, 7.9, 0.0, -1.75, 9.0, 0.45)
    g.box(R, "copper", 1.0, 9.0, 2.3, 1.5, 9.4, 2.7)
    g.box(R, "copper", 1.3, 8.9, 2.2, 2.6, 10.0, 2.8)
    g.box(R, "copper", 1.42, 8.78, 2.24, 2.48, 10.12, 2.76)
    g.box(R, "dial", 1.42, 8.95, 2.76, 2.48, 9.95, 2.86)
    g.box(R, "needle", 2.26, 9.05, 2.83, 2.44, 9.85, 2.9)                       # the red part of the scale
    for x, y in ((2.0, 9.85), (1.55, 9.45), (1.68, 9.74), (1.68, 9.12)):
        g.box(R, "dark", x - 0.04, y - 0.04, 2.83, x + 0.04, y + 0.04, 2.9)
    g.box("needle", "dark", 1.91, 9.4, 2.9, 1.99, 9.88, 2.96)
    g.box("needle", "needle", 1.86, 9.36, 2.92, 2.04, 9.54, 2.99)
    g.write()


def quartermaster():
    """AK-47: a supply sergeant's own. An ammunition box with two nixie tubes on it, valves on the handguard, wire everywhere."""
    g = Gun("quartermaster", 47)
    g.mat("olive", g.speck((88, 96, 54), 0.12))
    g.mat("deep", g.speck((54, 60, 38), 0.12))
    g.mat("brass", g.speck((196, 156, 74), 0.12))
    g.mat("copper", g.speck((204, 112, 58), 0.1, True))
    g.mat("black", g.speck((34, 34, 32), 0.12))
    g.mat("stencil", g.speck((222, 214, 176), 0.1))
    g.mat("wire", g.glow((255, 232, 170), (255, 132, 40)))
    g.mat("green", g.glow((220, 255, 220), (70, 255, 110)))
    g.mat("glass", lambda x, y: (190, 215, 225) if x % 16 > 3 else (250, 252, 255), 46)
    F = "frame"
    # --- the box on the left of the receiver
    g.box(F, "olive", 0.95, 6.5, 2.4, 2.9, 8.7, 8.4)
    g.box(F, "deep", 0.9, 8.5, 2.2, 3.05, 8.78, 8.6)
    g.box(F, "brass", 2.88, 7.6, 3.4, 3.06, 8.62, 3.9)
    g.box(F, "brass", 2.88, 7.6, 6.9, 3.06, 8.62, 7.4)
    for y in (6.95, 7.35):
        g.box(F, "stencil", 2.86, y, 4.5, 2.94, y + 0.2, 6.3)
    g.box(F, "black", 1.25, 8.0, 8.36, 1.95, 8.55, 8.56)
    g.box("lamp", "green", 1.35, 8.1, 8.5, 1.85, 8.48, 8.68)
    g.box(F, "black", 1.35, 8.1, 8.5, 1.85, 8.48, 8.6)
    g.box(F, "stencil", 2.15, 6.9, 8.36, 2.65, 8.2, 8.46)
    # --- the two tubes: brass foot, glass, brass cap, facing the one who shoots
    g.box(F, "deep", 0.75, 8.55, 3.3, 3.85, 8.8, 5.0)
    for x in (2.95, 1.5):
        g.box(F, "brass", x - 0.66, 8.78, 3.5, x + 0.66, 9.0, 4.8)
        g.box(F, "black", x - 0.5, 9.0, 3.72, x + 0.5, 10.85, 3.78)               # behind the figure, so that it reads by day
        g.box(F, "brass", x - 0.5, 10.85, 3.66, x + 0.5, 11.0, 4.64)
        g.box(F, "brass", x - 0.14, 11.0, 4.0, x + 0.14, 11.22, 4.3)
        g.box("glass", "glass", x - 0.62, 9.0, 3.54, x + 0.62, 10.9, 4.76)
    # --- valves on the left of the handguard
    g.box(F, "deep", 0.95, 9.2, -9.4, 1.75, 9.45, -2.7)
    for i in range(4):
        z = -3.4 - i * 1.7
        g.box(F, "brass", 1.0, 9.45, z - 0.36, 1.7, 9.65, z + 0.36)
        g.box("wires", "wire", 1.29, 9.65, z - 0.06, 1.41, 10.6, z + 0.06)
        g.box("wires", "wire", 1.2, 10.1, z - 0.2, 1.5, 10.2, z + 0.2)
        g.box("glass", "glass", 1.05, 9.65, z - 0.31, 1.65, 10.75, z + 0.31)
        g.box(F, "brass", 1.2, 10.75, z - 0.16, 1.5, 10.88, z + 0.16)
    g.box(F, "copper", 1.5, 8.9, -2.9, 1.75, 9.15, 2.4)                           # the cable from the box
    # --- a coil round the barrel
    for i in range(7):
        z = -15.9 + i * 0.85
        g.box(F, "copper", -0.68, 7.9, z, 0.68, 9.3, z + 0.42)
    g.box(F, "black", -0.6, 7.98, -16.0, 0.6, 9.2, -10.4)
    # --- a whip aerial on the right
    g.box(F, "black", -1.5, 8.2, 0.6, -0.9, 9.2, 1.5)
    g.box(F, "black", -1.28, 9.2, 0.98, -1.12, 14.8, 1.14, ("x", 22.5, (-1.2, 9.2, 1.0)))
    g.box(F, "brass", -1.36, 14.7, 0.9, -1.04, 15.1, 1.22, ("x", 22.5, (-1.2, 9.2, 1.0)))
    # --- magazine: a stencilled label
    g.both("mag", "stencil", 0.62, 4.2, -0.9, 0.7, 5.6, 1.2)
    g.both("mag", "deep", 0.66, 4.5, -0.5, 0.74, 4.75, 0.8)
    g.both("mag", "deep", 0.66, 5.0, -0.5, 0.74, 5.25, 0.3)
    g.write()


def strands(g, part, z0, steps, r, dz, thick, cx=0.0, cy=0.0, rungs=False):
    """Two strands wound round an axis along z, a sixteenth of a turn at a time."""
    for i in range(steps):
        a, z = math.radians(i * 22.5), z0 + i * dz
        for k, m in ((0, "green"), (1, "pink")):
            x, y = cx + math.cos(a + k * math.pi) * r, cy + math.sin(a + k * math.pi) * r
            g.box(part, m, x - thick, y - thick, z, x + thick, y + thick, z + dz * 1.15)
        if rungs and i % 3 == 0:
            deg = (i * 22.5 + 45) % 180 - 45        # lying (up to 45 degrees off) or standing
            w, h, t = (r, thick * 0.6, deg) if deg <= 45 else (thick * 0.6, r, deg - 90)
            g.box(part, "rung", cx - w, cy - h, z + dz * 0.3, cx + w, cy + h, z + dz * 0.75, ("z", t, (cx, cy, z)) if t else None)


def double_helix():
    """MP5: out of a laboratory. White enamel, a specimen in a glass tube on its side, two glowing strands turning round the barrel."""
    g = Gun("double_helix", 55)
    g.mat("white", g.speck((224, 228, 226), 0.04))
    g.mat("grey", g.speck((120, 128, 132), 0.08))
    g.mat("dark", g.speck((34, 38, 42), 0.1))
    g.mat("green", g.glow((236, 255, 214), (112, 246, 60)))
    g.mat("pink", g.glow((255, 226, 246), (250, 54, 190)))
    g.mat("rung", g.speck((206, 226, 236), 0.05))
    g.mat("glass", lambda x, y: (196, 236, 226) if x % 16 > 3 else (250, 255, 252), 52)
    F = "frame"
    # --- round the barrel: two rings on three struts (the strands between them turn: WonderParts, about x 0, y 10.9)
    for z in (-9.7, -15.7):
        for a, b in ((2.0, 1.4), (1.4, 2.0)):
            for x0, y0, x1, y1 in ((-a, b - 0.3, a, b), (-a, -b, a, -b + 0.3)):
                g.box(F, "white", x0, 10.9 + y0, z, x1, 10.9 + y1, z + 0.55)
            for s in (-1, 1):
                g.box(F, "white", min(s * a, s * (a - 0.3)), 10.9 - b, z, max(s * a, s * (a - 0.3)), 10.9 + b, z + 0.55)
        g.box(F, "dark", -2.06, 10.7, z + 0.1, 2.06, 11.1, z + 0.45)
    g.both(F, "grey", 1.86, 10.76, -15.5, 2.02, 11.04, -9.5)
    g.box(F, "grey", -0.18, 8.9, -15.5, 0.18, 9.1, -9.5)
    strands(g, "strands", -3.05, 10, 1.5, 0.6, 0.17)
    # --- the specimen: a glass tube on the left of the receiver, on two white cradles
    for z in (-1.0, 5.6):
        g.box(F, "white", 0.95, 9.5, z, 2.95, 10.5, z + 0.5)
        g.box(F, "dark", 1.0, 9.4, z + 0.1, 2.9, 9.52, z + 0.4)
    g.box(F, "white", 1.05, 9.95, -1.0, 2.85, 12.05, -0.5)
    g.box(F, "grey", 0.9, 9.6, -0.6, 1.15, 10.0, 6.6)
    g.box("glass", "glass", 1.2, 10.1, -0.5, 2.7, 11.9, 6.3)
    strands(g, "specimen", -3.3, 12, 0.56, 0.55, 0.1, rungs=True)
    # --- a badge with the two colours, a pipette for a front sight guard, a hose to the barrel
    g.box(F, "white", 1.0, 8.2, 2.6, 1.3, 9.5, 5.4)
    g.box("glow", "green", 1.28, 8.5, 2.9, 1.36, 9.2, 3.9)
    g.box("glow", "pink", 1.28, 8.5, 4.1, 1.36, 9.2, 5.1)
    g.box(F, "dark", 1.6, 9.9, -9.4, 1.95, 10.25, -1.1)
    g.both(F, "white", 0.98, 9.6, -7.6, 1.3, 11.4, -2.0)
    g.both(F, "grey", 1.26, 10.3, -7.2, 1.36, 10.6, -2.4)
    # --- magazine: a window down its side, the culture in it
    g.both("mag", "white", 0.5, 1.4, -1.5, 0.66, 5.2, 1.5)
    g.both("mag", "green", 0.6, 1.9, -0.5, 0.7, 4.7, 0.2)
    g.write()


def rebound():
    """M870: a scrapyard crane. Safety yellow, a big blue horseshoe magnet round the muzzle, nine lamps for nine pellets."""
    g = Gun("rebound", 870)
    g.mat("yellow", g.speck((236, 180, 28), 0.09))
    g.mat("black", g.speck((34, 32, 30), 0.12))
    g.mat("blue", g.speck((34, 74, 196), 0.09))
    g.mat("silver", g.speck((206, 212, 220), 0.07))
    g.mat("stripe", lambda x, y: (238, 184, 30) if (x + y) // 5 % 2 else (30, 28, 28))
    g.mat("wire", g.speck((198, 108, 54), 0.1, True))
    g.mat("rubber", g.speck((52, 50, 52), 0.1, True))
    g.mat("shell", g.speck((206, 60, 40), 0.07))
    g.mat("brass", g.speck((214, 172, 82), 0.08))
    g.mat("hot", g.glow((255, 250, 220), (255, 146, 40)))
    # --- the magnet, drawn 12 further forward (models end at -16): a horseshoe open to the front
    M = "magnet"
    g.box(M, "blue", -1.7, 7.5, -8.4, 1.7, 9.85, -7.2)
    for a in (1, -1):
        g.box(M, "blue", *sorted3(a * 1.4, 7.6, -9.6, a * 3.2, 9.75, -7.9))
        g.box(M, "blue", *sorted3(a * 2.5, 7.6, -13.2, a * 4.0, 9.75, -9.0))
        g.box(M, "silver", *sorted3(a * 2.47, 7.57, -15.2, a * 4.03, 9.78, -13.2))
        g.box(M, "wire", *sorted3(a * 2.41, 7.5, -12.4, a * 4.1, 9.86, -10.2))
        for z in (-12.2, -11.5, -10.8):
            g.box(M, "brass", *sorted3(a * 2.37, 7.46, z, a * 4.14, 9.9, z + 0.22))
        g.box("tips", "hot", *sorted3(a * 2.6, 7.7, -15.3, a * 3.9, 9.65, -15.18))
    g.box(M, "black", -1.0, 7.3, -7.4, 1.0, 9.7, -6.4)
    # --- striped collar and jib along the barrel, below the line of sight
    F = "frame"
    g.both(F, "stripe", 0.95, 8.3, -15.6, 1.2, 9.6, -2.2)
    g.both(F, "black", 1.15, 8.75, -15.4, 1.3, 9.15, -2.4)
    # --- five shells in a rack on the left, and the lamps, facing whoever shoots
    g.box(F, "black", 0.8, 6.9, 1.4, 1.02, 8.4, 6.6)
    for i in range(5):
        z = 1.65 + i * 0.96
        g.box("shell%d" % i, "shell", 1.0, 7.3, z, 1.5, 8.6, z + 0.6)
        g.box("shell%d" % i, "brass", 0.98, 6.8, z - 0.03, 1.54, 7.35, z + 0.63)
    g.box(F, "yellow", 1.2, 7.6, -1.2, 3.7, 10.1, -0.4)
    g.box(F, "black", 1.36, 7.76, -0.42, 3.54, 9.94, -0.3)
    g.box(F, "yellow", 0.8, 8.2, -1.1, 1.3, 9.2, -0.5)
    for i in range(9):
        x, y = 1.76 + i % 3 * 0.69, 8.16 + i // 3 * 0.69
        g.box(F, "silver", x - 0.25, y - 0.25, -0.32, x + 0.25, y + 0.25, -0.26)
        g.box(F, "black", x - 0.19, y - 0.19, -0.27, x + 0.19, y + 0.19, -0.22)
    # --- the pump: a bellows that goes with the hand, with a bright handle under it
    for i in range(6):
        z = -14.0 + i * 1.3
        g.box("pump", "rubber" if i % 2 else "yellow", -1.2, 6.45, z, 1.2, 8.25, z + 0.95)
    g.box("pump", "silver", -0.9, 6.2, -14.3, 0.9, 6.5, -6.4)
    # --- stock: warning stripes
    g.both(F, "stripe", 0.72, 3.4, 19.2, 0.95, 6.9, 21.4)
    g.write()


def constellation():
    """SPR-15: an observatory. Night blue and silver, two rings turning round the barrel, a chart that shows your own stars."""
    g = Gun("constellation", 15)
    stars = random.Random(3)
    g.mat("night", lambda x, y: (232, 238, 255) if stars.random() < 0.012 else (22 + y // 6, 26 + y // 5, 66 + y))
    g.mat("silver", g.speck((198, 206, 226), 0.07))
    g.mat("dark", g.speck((18, 20, 38), 0.1))
    g.mat("brass", g.speck((214, 180, 104), 0.08))
    g.mat("moon", g.speck((238, 236, 222), 0.07))
    g.mat("blue", g.glow((236, 242, 255), (96, 136, 255)))
    F = "frame"
    # --- a ring round the origin (WonderParts turns two of them, one inside the other, about the barrel)
    for name, r, m in (("ring", 2.1, "silver"), ("ring2", 1.6, "brass")):
        s = r * math.tan(math.radians(22.5))
        for k in range(8):                        # eight sides: four straight, four at 45 degrees
            deg = k * 45
            c = (math.cos(math.radians(deg // 90 * 90)), math.sin(math.radians(deg // 90 * 90)))
            x, y = c[0] * r, c[1] * r
            w, h = (0.1, s) if abs(c[0]) > 0.5 else (s, 0.1)
            g.box(name, m, x - w, y - h, -0.13, x + w, y + h, 0.13, ("z", 45, (0, 0, 0)) if deg % 90 else None)
        for x, y in ((r, 0), (-r, 0), (0, r), (0, -r)):
            g.box(name, "blue", x - 0.17, y - 0.17, -0.17, x + 0.17, y + 0.17, 0.17)
    g.box("moon", "moon", -0.34, -0.34, -0.34, 0.34, 0.34, 0.34)
    g.box("moon", "moon", -0.42, -0.24, -0.24, 0.42, 0.24, 0.24)
    g.box("moon", "moon", -0.24, -0.42, -0.24, 0.24, 0.42, 0.24)
    g.box("moon", "moon", -0.24, -0.24, -0.42, 0.24, 0.24, 0.42)
    # --- the chart on the left: a dark disc in a silver rim, facing whoever shoots
    cx, cy, z = CHART
    for a, b in ((1.5, 0.62), (0.62, 1.5), (1.12, 1.12)):
        g.box(F, "silver", cx - a - 0.12, cy - b - 0.12, z - 0.34, cx + a + 0.12, cy + b + 0.12, z - 0.12)
        g.box(F, "dark", cx - a, cy - b, z - 0.2, cx + a, cy + b, z - 0.04)
    g.box(F, "silver", 0.9, 8.9, z - 0.3, cx - 1.0, 9.5, z - 0.14)
    for x, y in ((0, 1.7), (0, -1.7), (1.7, 0), (-1.7, 0)):
        g.box(F, "brass", cx + x - 0.12, cy + y - 0.12, z - 0.3, cx + x + 0.12, cy + y + 0.12, z)
    # --- night-blue plates with silver edges, crescents on the stock
    for z0, z1 in ((-15.6, -10.6), (-9.8, -4.4)):
        g.both(F, "night", 1.35, 8.5, z0, 1.62, 10.4, z1)
        g.both(F, "silver", 1.4, 10.3, z0 - 0.1, 1.68, 10.5, z1 + 0.1)
        g.both(F, "silver", 1.4, 8.4, z0 - 0.1, 1.68, 8.6, z1 + 0.1)
    for s, (y, zz) in enumerate(((9.9, -14.6), (9.1, -13.0), (9.7, -11.6), (9.2, -8.6), (9.9, -7.0), (8.95, -5.5))):
        g.box("lights", "blue", 1.6, y - 0.12, zz - 0.12, 1.7, y + 0.12, zz + 0.12)
    g.both(F, "night", 0.95, 6.9, 14.6, 1.25, 9.4, 19.4)
    for x0, y0, z0, x1, y1, z1 in ((1.2, 7.4, 16.4, 1.32, 9.0, 16.8), (1.2, 8.7, 16.8, 1.32, 9.05, 17.6), (1.2, 7.35, 16.8, 1.32, 7.7, 17.6)):
        g.both(F, "silver", x0, y0, z0, x1, y1, z1)
    # --- a small telescope on the right
    g.box(F, "silver", -2.3, 9.2, 0.4, -1.3, 10.2, 6.4)
    g.box(F, "brass", -2.42, 9.08, -0.4, -1.18, 10.32, 0.6)
    g.box(F, "brass", -2.2, 9.3, 6.4, -1.4, 10.1, 7.1)
    g.box("lights", "blue", -2.2, 9.3, -0.45, -1.4, 10.1, -0.38)
    # --- magazine: a comet
    g.both("mag", "silver", 0.8, 5.0, 1.7, 0.98, 5.6, 3.7)
    g.both("mag", "blue", 0.84, 5.15, 1.5, 1.02, 5.45, 2.0)
    g.write()


def sorted3(x0, y0, z0, x1, y1, z1):
    return min(x0, x1), y0, z0, max(x0, x1), y1, z1


CHART = (2.75, 9.6, 1.4)        # the middle of Constellation's chart; WonderParts draws the stars on it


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
    # the ten figures of a nixie tube, bent from wire: grey, black behind (added to what is behind them)
    def arc(cx, cy, rx, ry, a, b):
        return [(cx + rx * math.cos(math.radians(a + (b - a) * i / 24)), cy + ry * math.sin(math.radians(a + (b - a) * i / 24))) for i in range(25)]
    figures = [
        [arc(0.5, 0.5, 0.34, 0.42, 0, 360)],
        [[(0.3, 0.22), (0.54, 0.08), (0.54, 0.92)]],
        [arc(0.5, 0.31, 0.32, 0.23, 185, 385) + [(0.16, 0.92), (0.84, 0.92)]],
        [[(0.18, 0.08), (0.8, 0.08), (0.46, 0.4)] + arc(0.48, 0.66, 0.34, 0.26, -90, 150)],
        [[(0.64, 0.92), (0.64, 0.08), (0.14, 0.68), (0.88, 0.68)]],
        [[(0.78, 0.08), (0.26, 0.08), (0.2, 0.46)] + arc(0.48, 0.65, 0.34, 0.27, -140, 145)],
        [[(0.66, 0.08), (0.24, 0.5)] + arc(0.5, 0.66, 0.33, 0.26, 200, 560)],
        [[(0.16, 0.08), (0.84, 0.08), (0.4, 0.92)]],
        [arc(0.5, 0.28, 0.27, 0.2, 0, 360), arc(0.5, 0.7, 0.34, 0.22, 0, 360)],
        [arc(0.5, 0.34, 0.33, 0.26, 0, 360), [(0.82, 0.42), (0.38, 0.92)]],
    ]
    W, H = 64, 128
    sheet = Image.new("L", (W * 10, H), 0)
    for d, lines in enumerate(figures):
        cell = Image.new("L", (W * 4, H * 4), 0)
        draw = ImageDraw.Draw(cell)
        for line in lines:
            pts = [((0.14 + 0.72 * x) * W * 4, (0.06 + 0.88 * y) * H * 4) for x, y in line]
            draw.line(pts, fill=255, width=30, joint="curve")
            for x, y in (pts[0], pts[-1]):
                draw.ellipse((x - 15, y - 15, x + 15, y + 15), fill=255)
        cell = cell.resize((W, H), Image.LANCZOS)
        halo = cell.filter(ImageFilter.GaussianBlur(5)).point(lambda v: min(150, int(v * 0.9)))
        sheet.paste(Image.composite(cell, halo, cell), (d * W, 0))
    Image.merge("RGBA", (sheet, sheet, sheet, Image.new("L", sheet.size, 255))).save(os.path.join(folder, "nixie.png"))
    glow.save(os.path.join(folder, "wonder_glow.png"))
    # 0.144.0: the same two as cut-outs, the light in their alpha, for when a shader is on (WonderParts.glowing): a
    # shader draws anything blended on a held gun behind the gun (Shaders.java)
    white = Image.new("L", sheet.size, 255)
    # cut out, so only the wire itself and not its halo (which only reaches 150)
    Image.merge("RGBA", (white, white, white, sheet.point(lambda v: 255 if v > 160 else 0))).save(os.path.join(folder, "nixie_soft.png"))
    # the glow as a dither: a cut-out keeps alpha * vertex alpha > 0.1, so alpha = 0.1 * light / threshold draws a texel
    # where light * strength beats its 4 x 4 ordered threshold - thinner towards the edge, and as the glow fades
    bayer = [0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5]
    m = 32
    soft = Image.new("RGBA", (m, m))
    for y in range(m):
        for x in range(m):
            d = min(1, ((x - m / 2 + 0.5) ** 2 + (y - m / 2 + 0.5) ** 2) ** 0.5 / (m / 2 - 1))
            light = 0.65 * (1 - d) ** 2.4 + 0.35 * max(0, 1 - d * 3)
            th = (bayer[(y % 4) * 4 + x % 4] + 0.5) / 16
            soft.putpixel((x, y), (255, 255, 255, min(255, round(255 * 0.1 * light / th * 1.6))))
    soft.save(os.path.join(folder, "wonder_glow_soft.png"))
    smoke.save(os.path.join(folder, "wonder_smoke.png"))


if __name__ == "__main__":
    import wonder_set_b, wonder_set_c, wonder_set_d, wonder_set_e, wonder_set_f, wonder_set_g
    for make in wonder_set_b.PARTS + wonder_set_c.PARTS + wonder_set_d.PARTS + wonder_set_e.PARTS + wonder_set_f.PARTS + wonder_set_g.PARTS:
        make()
    spots()
    last_rites()
    backblast()
    quartermaster()
    double_helix()
    rebound()
    constellation()
