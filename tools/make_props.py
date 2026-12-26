"""The props: decoration blocks for the Cemetery (graveyard) and the Old Road (0.27.0), as box models with their own painted textures (same method
as the machines: nothing from vanilla, nothing from anyone else's pack). The front of each faces north.

Run from the project folder:  python tools/make_props.py
Writes  assets/nightblock/models/block/<name>.json, textures/block/<name>.png, blockstates/<name>.json,
        models/item/<name>.json, the names into lang/en_us.json,
        src/main/java/dev/nightblock/PropList.java   (names, light and the box each one fills)
"""
import json, math, os, random
import make_machines as mm
from make_machines import Machine, mul, mix, SHADE

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "src", "main", "resources", "assets", "nightblock")
JAVA = os.path.join(HERE, "..", "src", "main", "java", "dev", "nightblock", "PropList.java")

STONE = (104, 108, 116)
DARK = (74, 77, 86)
PALE = (150, 152, 150)
MOSS = (84, 112, 60)
EARTH = (92, 66, 46)
WOOD = (86, 62, 42)
BONE = (214, 206, 180)
IRON = (52, 54, 60)
RUST = (120, 72, 44)
WAX = (226, 214, 184)
FLAME = (255, 196, 84)
FLESH = (112, 138, 104)
BLACK = (30, 30, 36)
THORN = (70, 58, 46)


class Prop(Machine):
    def model(self):
        m = super().model()
        m["credit"] = "Nightblock - made with tools/make_props.py"
        return m

    # ---- materials: each paints all six faces of a part
    def stone(self, p, c=STONE, moss=0.3, cracks=1):
        for f in SHADE:
            r = p.rect(f)
            base = mul(c, SHADE[f])
            self.fill(r, base, 7)
            for _ in range(r[2] * r[3] // 8):
                self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mul(base, self.rng.uniform(0.78, 1.18)))
            if r[2] >= 3 and r[3] >= 3:
                for x in range(r[2]):
                    self.put(r, x, 0, mul(base, 1.16))
                for y in range(r[3]):
                    self.put(r, r[2] - 1, y, mul(base, 0.8))
            if f not in ("up", "down"):
                for x in range(r[2]):
                    for k in range(self.rng.randint(0, max(0, int(r[3] * moss * 2)))):
                        if self.rng.random() < 0.75:
                            self.put(r, x, r[3] - 1 - k, mul(MOSS, SHADE[f] * self.rng.uniform(0.8, 1.15)))
            elif f == "up" and moss > 0:
                for _ in range(int(r[2] * r[3] * moss * 0.5)):
                    self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mul(MOSS, self.rng.uniform(0.85, 1.15)))
            for _ in range(cracks if r[2] * r[3] >= 24 else 0):
                x, y = self.rng.randrange(r[2]), 0
                while y < r[3] and self.rng.random() < 0.85:
                    self.put(r, x, y, mul(base, 0.5))
                    x = max(0, min(r[2] - 1, x + self.rng.choice((-1, 0, 0, 1))))
                    y += 1

    def plain(self, p, c, noise=6, grain=None):
        for f in SHADE:
            r = p.rect(f)
            base = mul(c, SHADE[f])
            self.fill(r, base, noise)
            if grain == "wood":
                for x in range(0, r[2], 3):
                    for y in range(r[3]):
                        if self.rng.random() < 0.8:
                            self.put(r, x, y, mul(base, 0.72))
                for _ in range(r[2] * r[3] // 14):
                    self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mul(base, 0.6))
            elif grain == "rust":
                for _ in range(r[2] * r[3] // 5):
                    self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mul(RUST, SHADE[f] * self.rng.uniform(0.8, 1.1)))
            elif grain == "earth":
                for _ in range(r[2] * r[3] // 5):
                    self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mul(base, self.rng.uniform(0.65, 1.25)))
                for _ in range(r[2] * r[3] // 16):
                    self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mul(MOSS, SHADE[f]))
            elif grain == "bone":
                for _ in range(r[2] * r[3] // 9):
                    self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mul(base, self.rng.uniform(0.8, 0.95)))
                if r[2] >= 3 and r[3] >= 3:
                    for x in range(r[2]):
                        self.put(r, x, r[3] - 1, mul(base, 0.72))

    def glow(self, p, c):
        for f in SHADE:
            r = p.rect(f)
            for y in range(r[3]):
                for x in range(r[2]):
                    edge = x in (0, r[2] - 1) or y in (0, r[3] - 1)
                    self.put(r, x, y, mul(c, 0.82 if edge and r[2] > 2 else 1.0 + self.rng.uniform(-0.05, 0.08)))

    def carve(self, p, rows, face="north", dy=0, shade=0.5):
        """Lines cut into a face: '#' is a cut."""
        r = p.rect(face)
        x0 = (r[2] - len(rows[0])) // 2
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch == "#":
                    self.put(r, x0 + i, 1 + dy + j, mul(STONE, shade * SHADE[face]))

    def skull_face(self, p, face="north"):
        r = p.rect(face)
        w, h = r[2], r[3]
        dark = mul(BLACK, 1.0)
        ey = max(1, h // 3)
        for ex in (max(0, w // 4 - 0), w - 1 - w // 4):
            self.put(r, ex, ey, dark)
            if w >= 5:
                self.put(r, ex - (1 if ex > w // 2 else -1) * 0, ey + (1 if h >= 5 else 0), dark)
        self.put(r, w // 2, ey + 1 + (1 if h >= 5 else 0), mul(BLACK, 1.6))
        for x in range(1, w - 1):
            if x % 2 == 1:
                self.put(r, x, h - 1, dark)

    def box(self):
        """The box it fills, for its outline and for what bumps into it (rotations are not followed)."""
        x0 = max(0, min(p.x for p in self.parts))
        z0 = max(0, min(p.z for p in self.parts))
        x1 = min(16, max(p.x + p.w for p in self.parts))
        z1 = min(16, max(p.z + p.d for p in self.parts))
        y1 = min(32, max(p.y + p.h for p in self.parts))
        # Not thinner than 4 either way: it has to be easy to hit.
        if x1 - x0 < 4:
            x0, x1 = max(0, (x0 + x1) / 2 - 2), min(16, (x0 + x1) / 2 + 2)
        if z1 - z0 < 4:
            z0, z1 = max(0, (z0 + z1) / 2 - 2), min(16, (z0 + z1) / 2 + 2)
        return [x0, 0, z0, x1, y1, z1]


# ---------------------------------------------------------------- props bigger than a block (0.71.0)
# A Big prop is drawn whole, in model units around its master block (the master's own cell is 0..16 on each axis, the
# front faces north), as large as it should be. A block model may only reach one block past its own cell, so the
# drawing is cut into 3x3x3-block slices: the master carries the slice it sits in (or nothing), and a hidden "piece"
# block in the middle cell of each other slice carries that one. Every cell the drawing touches becomes a part of the
# prop (Props.BigProp: break any of it and all of it goes).

# Which way a face's texture runs: (u axis, u sign, v axis, v sign), axes 0 x, 1 y, 2 z - as vanilla's own uvs.
FACE_UV = {"down": (0, 1, 2, -1), "up": (0, 1, 2, 1), "north": (0, -1, 1, -1), "south": (0, 1, 1, -1),
           "west": (2, 1, 1, -1), "east": (2, -1, 1, -1)}
LOW = {0: "west", 1: "down", 2: "north"}
HIGH = {0: "east", 1: "up", 2: "south"}


def _num(v):
    v = round(v, 4)
    return int(v) if float(v).is_integer() else v


class Big(Prop):
    def __init__(self, name, title, seed, light=0, size=256, grid=None):
        super().__init__(name, title, seed, light)
        from PIL import Image
        self.size = size
        self.img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        self.px = self.img.load()
        self.cutout = False
        self.solid = []          # collision boxes, model units
        self.grid = grid         # force the slices' offsets (blocks, per axis 0..2); None: fewest slices
        self.watcher = False     # its pieces turn to look at the nearest player at night (the scarecrow's head)

    def part(self, name, x, y, z, w, h, d, rot=None, solid=True):
        S = self.size
        W, H = 2 * (w + d), d + h
        if self.cx + W > S:
            self.cx, self.cy, self.row = 0, self.cy + self.row, 0
        assert self.cy + H <= S, self.name + ": texture full at " + name
        p = mm.Part(name, x, y, z, w, h, d, self.cx, self.cy, rot)
        self.cx += W
        self.row = max(self.row, H)
        self.parts.append(p)
        if solid and w >= 1 and h >= 1 and d >= 1:
            self.solid.append((x, y, z, x + w, y + h, z + d))
        return p

    def card(self, name, x, y, z, w, h, along="x", rot=None):
        """A flat sheet (zero thick), painted on both sides, see-through where unpainted."""
        self.cutout = True
        return self.part(name, x, y, z, w if along == "x" else 0, h, 0 if along == "x" else w, rot, solid=False)

    def card_faces(self, p):
        return ("north", "south") if p.d == 0 else ("west", "east")

    def holes(self, p, chance, faces=("north", "south", "east", "west")):
        """Knocks see-through holes in painted faces (rot, rust, torn cloth)."""
        self.cutout = True
        for f in faces:
            r = p.rect(f)
            for y in range(r[3]):
                for x in range(r[2]):
                    if self.rng.random() < chance:
                        self.px[r[0] + x, r[1] + y] = (0, 0, 0, 0)

    # ---- geometry out
    def _elements(self):
        els = []
        for p in self.parts:
            faces = {}
            for f in SHADE:
                r = p.rect(f)
                if r[2] > 0 and r[3] > 0:
                    faces[f] = r
            els.append({"name": p.name, "lo": [p.x, p.y, p.z], "hi": [p.x + p.w, p.y + p.h, p.z + p.d], "faces": faces, "rot": p.rot})
        return els

    @staticmethod
    def _split(el, axis, cut):
        lo, hi = el["lo"], el["hi"]
        if not lo[axis] + 1e-6 < cut < hi[axis] - 1e-6:
            return [el]
        out = []
        for a, b in ((lo[axis], cut), (cut, hi[axis])):
            nlo, nhi = list(lo), list(hi)
            nlo[axis], nhi[axis] = a, b
            faces = {}
            for f, r in el["faces"].items():
                if f == LOW[axis] and a != lo[axis]:
                    continue
                if f == HIGH[axis] and b != hi[axis]:
                    continue
                ua, us, va, vs = FACE_UV[f]
                u0, v0, uw, vh = r
                if ua == axis:
                    u0, uw = u0 + ((a - lo[axis]) if us > 0 else (hi[axis] - b)), b - a
                elif va == axis:
                    v0, vh = v0 + ((a - lo[axis]) if vs > 0 else (hi[axis] - b)), b - a
                faces[f] = (u0, v0, uw, vh)
            out.append(dict(el, lo=nlo, hi=nhi, faces=faces))
        return out

    @staticmethod
    def _span(lo, hi, off):
        """The slices (n) a stretch lo..hi crosses, slices at 3n+off blocks (each 3 blocks around that)."""
        base = (off - 1) * 16
        return math.floor((lo - base) / 48), math.floor((hi - 1e-6 - base) / 48)

    def _offsets(self, els):
        if self.grid:
            return list(self.grid)
        offs = []
        for axis in range(3):
            best = None
            for off in (0, 1, 2):
                ns, ok = set(), True
                for e in els:
                    n0, n1 = self._span(e["lo"][axis], max(e["hi"][axis], e["lo"][axis] + 1e-3), off)
                    if e["rot"] and n0 != n1:
                        ok = False
                    ns.update(range(n0, n1 + 1))
                if axis == 1 and min(3 * n + off for n in ns) < 0:
                    ok = False
                if ok and (best is None or len(ns) < best[0]):
                    best = (len(ns), off)
            assert best, self.name + ": a turned part crosses a slice on axis %d whichever way it is cut" % axis
            offs.append(best[1])
        return offs

    def layout(self):
        """Slices: {anchor (blocks): [elements, in that anchor's own model units]}; cells: every cell it touches."""
        els = self._elements()
        offs = self._offsets(els)
        chunks = {}
        for e in els:
            pieces = [e]
            if not e["rot"]:
                for axis in range(3):
                    base = (offs[axis] - 1) * 16
                    n0, n1 = self._span(e["lo"][axis], e["hi"][axis], offs[axis])
                    for n in range(n0 + 1, n1 + 1):
                        cut = base + 48 * n
                        pieces = [q for p in pieces for q in self._split(p, axis, cut)]
            for p in pieces:
                a = tuple(3 * self._span((p["lo"][i] + p["hi"][i]) / 2, (p["lo"][i] + p["hi"][i]) / 2 + 1e-3, offs[i])[0] + offs[i] for i in range(3))
                if e["rot"]:
                    a = tuple(3 * self._span(p["lo"][i], p["hi"][i], offs[i])[0] + offs[i] for i in range(3))
                q = dict(p, lo=[p["lo"][i] - 16 * a[i] for i in range(3)], hi=[p["hi"][i] - 16 * a[i] for i in range(3)])
                if p["rot"]:
                    o = p["rot"][0]
                    q["rot"] = ([o[i] - 16 * a[i] for i in range(3)], p["rot"][1], p["rot"][2])
                for i in range(3):
                    assert -16 <= q["lo"][i] and q["hi"][i] <= 32, "%s: %s is out of its slice %s" % (self.name, p["name"], a)
                chunks.setdefault(a, []).append(q)
        cells = set()
        for e in els:
            rng = []
            for i in range(3):
                lo, hi = e["lo"][i], e["hi"][i]
                if hi - lo < 2:
                    c = math.floor((lo + hi) / 2 / 16)
                    rng.append(range(c, c + 1))
                else:
                    rng.append(range(math.floor((lo + 1) / 16), math.floor((hi - 1) / 16) + 1))
            for x in rng[0]:
                for y in rng[1]:
                    for z in rng[2]:
                        cells.add((x, y, z))
        cells.update(chunks)
        cells.discard((0, 0, 0))
        assert all(c[1] >= 0 for c in cells), self.name + ": reaches under the ground"
        return chunks, sorted(cells, key=lambda c: (c[1], c[2], c[0]))

    def _json(self, els, gui=None):
        k = 16.0 / self.size
        out = []
        for e in els:
            faces = {f: {"uv": [round(r[0] * k, 4), round(r[1] * k, 4), round((r[0] + r[2]) * k, 4), round((r[1] + r[3]) * k, 4)], "texture": "#t"}
                     for f, r in e["faces"].items()}
            el = {"name": e["name"], "from": [_num(v) for v in e["lo"]], "to": [_num(v) for v in e["hi"]], "faces": faces}
            if e["rot"]:
                el["rotation"] = {"origin": [_num(v) for v in e["rot"][0]], "axis": e["rot"][1], "angle": e["rot"][2]}
            out.append(el)
        m = {"credit": "Nightblock - made with tools/make_props.py", "ambientocclusion": False,
             "textures": {"t": "nightblock:block/" + self.name, "particle": "nightblock:block/" + self.name}, "elements": out}
        if self.cutout:
            m["render_type"] = "minecraft:cutout"
        if gui:
            m["display"] = {"gui": {"rotation": [30, 45, 0], "scale": [gui] * 3},
                            "ground": {"translation": [0, 3, 0], "scale": [gui * 0.4] * 3},
                            "fixed": {"rotation": [0, 180, 0], "scale": [gui * 0.8] * 3},
                            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [gui * 0.5] * 3},
                            "firstperson_righthand": {"rotation": [0, 135, 0], "scale": [gui * 0.5] * 3}}
        return m

    def icon(self):
        """The whole thing shrunk into one block's reach, for its item."""
        els = self._elements()
        lo = [min(e["lo"][i] for e in els) for i in range(3)]
        hi = [max(e["hi"][i] for e in els) for i in range(3)]
        ext = max(hi[i] - lo[i] for i in range(3))
        s = min(1.0, 46.0 / ext)
        mid = [(lo[i] + hi[i]) / 2 for i in range(3)]

        def t(v, i):
            return (v - mid[i]) * s + 8

        out = []
        for e in els:
            q = dict(e, lo=[t(e["lo"][i], i) for i in range(3)], hi=[t(e["hi"][i], i) for i in range(3)])
            if e["rot"]:
                q["rot"] = ([t(e["rot"][0][i], i) for i in range(3)], e["rot"][1], e["rot"][2])
            out.append(q)
        return self._json(out, gui=round(0.625 * 16 / max(16.0, ext * s), 3))

    def piece_name(self, a):
        return "%s_%s" % (self.name, "_".join(("n%d" % -v) if v < 0 else str(v) for v in a))

    def save_big(self, out):
        """Writes the texture, the master's model, each piece's model and the item's; returns (cells, boxes, pieces)."""
        chunks, cells = self.layout()
        os.makedirs(os.path.join(out, "models", "block"), exist_ok=True)
        self.img.save(os.path.join(out, "textures", "block", self.name + ".png"))
        pieces = []
        for a, els in chunks.items():
            name = self.name if a == (0, 0, 0) else self.piece_name(a)
            if a != (0, 0, 0):
                pieces.append(a)
            with open(os.path.join(out, "models", "block", name + ".json"), "w", encoding="utf-8", newline="\n") as f:
                json.dump(self._json(els), f, indent=1)
        if (0, 0, 0) not in chunks:
            with open(os.path.join(out, "models", "block", self.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
                json.dump(self._json([]), f, indent=1)
        with open(os.path.join(out, "models", "item", self.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(self.icon(), f, indent=1)
        boxes = [b for b in self.solid]
        return cells, boxes, sorted(pieces, key=lambda c: (c[1], c[2], c[0]))


RIP = ["#.#.#.#", ".......", "######.", ".......", "####...", ".......", "#####.."]
CROSS = ["..#..", "#####", "..#..", "..#..", "..#.."]
RUNES = ["#.##.#", "......", "##.#.#", "......", "#.#.##", "......", ".##.#.", "......", "#.#..#"]


def headstone_round():
    m = Prop("headstone_round", "Rounded Headstone", 201, 0)
    m.stone(m.part("base", 3, 0, 6, 10, 2, 5), DARK, 0.5)
    slab = m.part("slab", 4, 2, 7, 8, 9, 3)
    m.stone(slab, STONE, 0.25)
    m.stone(m.part("shoulder", 5, 11, 7, 6, 2, 3), STONE, 0)
    m.stone(m.part("crown", 6, 13, 7, 4, 1, 3), STONE, 0)
    m.carve(slab, RIP, dy=1)
    return m


def headstone_cross():
    m = Prop("headstone_cross", "Stone Cross", 202, 0)
    m.stone(m.part("plinth", 4, 0, 5, 8, 2, 6), DARK, 0.5)
    m.stone(m.part("step", 5, 2, 6, 6, 2, 4), STONE, 0.3)
    m.stone(m.part("shaft", 7, 4, 7, 2, 14, 2), PALE, 0.15, 0)
    m.stone(m.part("arms", 3, 12, 7, 10, 2, 2), PALE, 0, 0)
    return m


def headstone_broken():
    m = Prop("headstone_broken", "Broken Headstone", 203, 0)
    m.stone(m.part("base", 3, 0, 6, 10, 2, 5), DARK, 0.5)
    m.stone(m.part("stump", 4, 2, 7, 8, 4, 3), STONE, 0.3, 2)
    m.stone(m.part("jag", 4, 6, 7, 3, 2, 3), STONE, 0, 1)
    m.stone(m.part("jag2", 9, 6, 7, 2, 1, 3), STONE, 0, 0)
    top = m.part("fallen", 5, 0, 1, 7, 2, 4, ([8, 0, 3], "y", 22.5))
    m.stone(top, STONE, 0.4, 1)
    m.carve(top, CROSS, face="up")
    return m


def headstone_leaning():
    m = Prop("headstone_leaning", "Leaning Headstone", 204, 0)
    m.plain(m.part("earth", 3, 0, 5, 10, 1, 7), EARTH, 8, "earth")
    slab = m.part("slab", 4, 1, 7, 8, 11, 2, ([8, 1, 8], "x", -22.5))
    m.stone(slab, STONE, 0.3, 2)
    m.stone(m.part("cap", 5, 12, 7, 6, 2, 2, ([8, 1, 8], "x", -22.5)), STONE, 0, 0)
    m.carve(slab, CROSS, dy=1)
    return m


def urn():
    m = Prop("urn", "Funeral Urn", 209, 0)
    m.stone(m.part("pedestal", 4, 0, 4, 8, 3, 8), DARK, 0.5)
    m.stone(m.part("column", 5, 3, 5, 6, 5, 6), STONE, 0.2)
    m.stone(m.part("cap", 4, 8, 4, 8, 1, 8), STONE, 0, 0)
    green = (86, 120, 108)
    m.plain(m.part("foot", 6, 9, 6, 4, 1, 4), mul(green, 0.8), 5, "rust")
    belly = m.part("belly", 5, 10, 5, 6, 4, 6)
    m.plain(belly, green, 5, "rust")
    m.plain(m.part("neck", 6, 14, 6, 4, 2, 4), mul(green, 0.9), 5)
    m.plain(m.part("lid", 5, 16, 5, 6, 1, 6), green, 5, "rust")
    m.plain(m.part("knob", 7, 17, 7, 2, 1, 2), mul(green, 1.2), 4)
    return m


def gargoyle():
    m = Prop("gargoyle", "Gargoyle", 211, 0)
    m.stone(m.part("plinth", 3, 0, 3, 10, 4, 10), DARK, 0.5)
    m.stone(m.part("haunches", 3, 4, 8, 10, 3, 5), STONE, 0.15, 1)
    m.stone(m.part("body", 4, 4, 4, 8, 6, 7), STONE, 0.05, 1)
    head = m.part("head", 5, 9, 1, 6, 5, 5)
    m.stone(head, STONE, 0, 0)
    m.stone(m.part("jaw", 6, 7, 0, 4, 2, 3), STONE, 0, 0)
    m.stone(m.part("horn_left", 5, 14, 4, 1, 2, 1), PALE, 0, 0)
    m.stone(m.part("horn_right", 10, 14, 4, 1, 2, 1), PALE, 0, 0)
    m.stone(m.part("wing_left", 1, 6, 9, 3, 10, 1, ([4, 6, 9], "y", 22.5)), DARK, 0, 1)
    m.stone(m.part("wing_right", 12, 6, 9, 3, 10, 1, ([12, 6, 9], "y", -22.5)), DARK, 0, 1)
    r = head.rect("north")
    for ex in (1, 4):
        m.put(r, ex, 1, (200, 40, 30))
        m.put(r, ex, 2, mul(BLACK, 1.0))
    for x in range(1, 5):
        m.put(r, x, 4, mul(BLACK, 1.0))
    return m


def skull_pile():
    m = Prop("skull_pile", "Pile of Skulls", 212, 0)
    spots = [("a", 2, 0, 3, 5, 5, 5, None), ("b", 9, 0, 2, 5, 5, 5, None), ("c", 5, 0, 9, 5, 5, 5, None),
             ("d", 11, 0, 9, 4, 4, 4, None), ("e", 1, 0, 10, 3, 3, 3, None), ("top", 5, 5, 4, 5, 5, 5, ([8, 5, 7], "y", 22.5))]
    for name, x, y, z, w, h, d, rot in spots:
        p = m.part(name, x, y, z, w, h, d, rot)
        m.plain(p, mul(BONE, m.rng.uniform(0.86, 1.0)), 5, "bone")
        m.skull_face(p, "north")
    return m


def ribcage():
    m = Prop("ribcage", "Ribcage", 213, 0)
    m.plain(m.part("earth", 2, 0, 2, 12, 1, 12), EARTH, 8, "earth")
    m.plain(m.part("spine", 7, 1, 4, 2, 2, 10), BONE, 5, "bone")
    for i, z in enumerate((5, 8, 11)):
        tall = 7 - i
        m.plain(m.part("rib_l%d" % i, 3, 1, z, 1, tall, 1), BONE, 5, "bone")
        m.plain(m.part("rib_lt%d" % i, 3, 1 + tall, z, 3, 1, 1), BONE, 5, "bone")
        m.plain(m.part("rib_r%d" % i, 12, 1, z, 1, tall, 1), BONE, 5, "bone")
        m.plain(m.part("rib_rt%d" % i, 10, 1 + tall, z, 3, 1, 1), BONE, 5, "bone")
    skull = m.part("skull", 6, 1, 0, 4, 4, 4, ([8, 1, 2], "y", 22.5))
    m.plain(skull, BONE, 5, "bone")
    m.skull_face(skull, "north")
    return m


def grave_lantern():
    m = Prop("grave_lantern", "Grave Lantern", 214, 12)
    m.stone(m.part("foot", 5, 0, 6, 6, 1, 6), DARK, 0.4, 0)
    m.plain(m.part("pole", 7, 1, 8, 2, 17, 2), IRON, 5, "rust")
    m.plain(m.part("arm", 7, 18, 3, 2, 1, 7), IRON, 5, "rust")
    m.plain(m.part("chain", 7.5, 15, 4.5, 1, 3, 1), IRON, 4)
    m.plain(m.part("cap", 6, 14, 3, 4, 1, 4), IRON, 5, "rust")
    m.glow(m.part("glass", 6.5, 10, 3.5, 3, 4, 3), (150, 236, 230))
    m.plain(m.part("base", 6, 9, 3, 4, 1, 4), IRON, 5, "rust")
    return m


def votive_candles():
    m = Prop("votive_candles", "Votive Candles", 215, 10)
    m.stone(m.part("slab", 3, 0, 3, 10, 1, 10), DARK, 0.3, 0)
    for i, (x, z, h) in enumerate(((4, 4, 6), (7, 6, 4), (10, 4, 7), (5, 9, 3), (9, 10, 5))):
        c = m.part("candle%d" % i, x, 1, z, 2, h, 2)
        m.plain(c, mul(WAX, m.rng.uniform(0.88, 1.0)), 4)
        for f in ("north", "south", "east", "west"):
            r = c.rect(f)
            for _ in range(2):
                dx = m.rng.randrange(r[2])
                for y in range(m.rng.randint(1, max(1, h - 1))):
                    m.put(r, dx, y, mul(WAX, 1.08 * SHADE[f]))
        m.glow(m.part("flame%d" % i, x + 0.5, 1 + h, z + 0.5, 1, 2, 1), FLAME)
    m.plain(m.part("melt", 6, 1, 3, 3, 1, 2), WAX, 4)
    return m


def briar():
    m = Prop("briar", "Grave Briar", 216, 0)
    stems = [("s1", 7, 0, 7, 2, 11, 2, ([8, 0, 8], "z", 22.5)), ("s2", 4, 0, 8, 1, 12, 1, ([4, 0, 8], "z", -22.5)),
             ("s3", 10, 0, 5, 1, 10, 1, ([10, 0, 5], "x", 22.5)), ("s4", 6, 0, 10, 1, 8, 1, ([6, 0, 10], "x", -22.5)),
             ("s5", 11, 0, 10, 1, 9, 1, ([11, 0, 10], "z", 22.5)), ("arch", 3, 8, 7, 10, 1, 1, None),
             ("arch2", 6, 5, 4, 1, 1, 9, None), ("low", 2, 2, 5, 11, 1, 1, ([8, 2, 5], "y", 22.5))]
    for name, x, y, z, w, h, d, rot in stems:
        m.plain(m.part(name, x, y, z, w, h, d, rot), mul(THORN, m.rng.uniform(0.85, 1.15)), 7)
    for i, (x, y, z) in enumerate(((5, 9, 7), (10, 9, 7), (6, 6, 6), (6, 6, 11), (3, 3, 5), (9, 3, 4), (12, 5, 10), (8, 11, 8))):
        m.plain(m.part("thorn%d" % i, x, y, z, 1, 1, 1), mul(THORN, 0.6), 3)
    for i, (x, y, z) in enumerate(((4, 9, 6), (9, 6, 5), (11, 7, 9))):
        m.plain(m.part("berry%d" % i, x, y, z, 2, 1, 2), (128, 28, 36), 8)
    return m


def grasping_hand():
    m = Prop("grasping_hand", "Grasping Hand", 217, 0)
    m.plain(m.part("mound", 3, 0, 3, 10, 2, 10), EARTH, 8, "earth")
    m.plain(m.part("mound_top", 5, 2, 5, 6, 1, 6), mul(EARTH, 1.1), 8, "earth")
    lean = ([8, 3, 8], "z", -22.5)
    m.plain(m.part("forearm", 7, 3, 7, 2, 6, 2, lean), FLESH, 6)
    m.plain(m.part("palm", 6, 9, 7, 4, 3, 2, lean), FLESH, 6)
    for i, (x, h) in enumerate(((6, 2), (7, 4), (8, 4), (9, 3))):
        m.plain(m.part("finger%d" % i, x, 12, 7, 1, h, 1, lean), mul(FLESH, 0.92), 5)
    m.plain(m.part("thumb", 10, 10, 7, 2, 1, 1, lean), mul(FLESH, 0.92), 5)
    m.plain(m.part("cuff", 6, 3, 6, 4, 1, 4), (70, 62, 80), 6)
    return m


def raven_post():
    m = Prop("raven_post", "Raven Post", 218, 0)
    m.plain(m.part("post", 7, 0, 7, 2, 13, 2), WOOD, 6, "wood")
    m.plain(m.part("bar", 3, 10, 7, 10, 1, 2), mul(WOOD, 0.9), 6, "wood")
    m.plain(m.part("body", 6, 13, 6, 4, 3, 5), BLACK, 5)
    head = m.part("head", 7, 15, 4, 2, 3, 3)
    m.plain(head, mul(BLACK, 1.15), 5)
    m.plain(m.part("beak", 7.5, 16, 3, 1, 1, 1), (92, 86, 70), 3)
    m.plain(m.part("tail", 7, 13, 11, 2, 1, 3, ([8, 13, 11], "x", -22.5)), BLACK, 5)
    for f in ("east", "west"):
        r = head.rect(f)
        m.put(r, 1 if f == "west" else r[2] - 2, 1, (214, 44, 36))
    return m


def iron_railing():
    m = Prop("iron_railing", "Bent Iron Railing", 219, 0)
    m.plain(m.part("rail_low", 0, 2, 7, 16, 1, 2), IRON, 5, "rust")
    m.plain(m.part("rail_high", 0, 11, 7, 16, 1, 2), IRON, 5, "rust")
    for i, x in enumerate((1, 4, 7, 10, 13)):
        rot = ([x, 2, 8], "x", 22.5) if i == 3 else None
        m.plain(m.part("bar%d" % i, x, 0, 7.5, 1, 14, 1, rot), IRON, 5, "rust")
        m.plain(m.part("spike%d" % i, x, 14, 7.5, 1, 2, 1, rot), mul(IRON, 1.7), 4)
    return m


# ---------------------------------------------------------------- the Old Road (0.27.0)
# What is left beside a road out of a kingdom that fell: milestones, signposts, carts nobody came back for.

OAK = (112, 84, 54)
ROPE = (168, 140, 92)
CLOTH = (96, 64, 52)
STRAW = (190, 162, 92)
EMBER = (255, 120, 40)
ASH = (70, 66, 64)
CANVAS = (150, 136, 108)
STEEL = (120, 124, 132)


def milestone():
    m = Prop("milestone", "Milestone", 301, 0)
    m.plain(m.part("earth", 3, 0, 4, 10, 1, 8), EARTH, 8, "earth")
    stone = m.part("stone", 5, 1, 6, 6, 10, 4)
    m.stone(stone, PALE, 0.35, 1)
    m.stone(m.part("cap", 5.5, 11, 6.5, 5, 2, 3), PALE, 0.2, 0)
    m.carve(stone, ["###", "...", "#.#", "...", ".#.", "...", "###"], dy=1)
    return m


def wheel_part(m, name, x, y, z, rot=None, size=10):
    # A cart wheel standing on its edge: rim pieces round a hub (in the x-y plane, one thick).
    h = size // 2
    m.plain(m.part(name + "_hub", x + h - 1, y + h - 1, z, 2, 2, 2, rot), IRON, 4, "rust")
    m.plain(m.part(name + "_top", x + 2, y + size - 1, z + 0.5, size - 4, 1, 1, rot), OAK, 5, "wood")
    m.plain(m.part(name + "_bot", x + 2, y, z + 0.5, size - 4, 1, 1, rot), OAK, 5, "wood")
    m.plain(m.part(name + "_l", x, y + 2, z + 0.5, 1, size - 4, 1, rot), OAK, 5, "wood")
    m.plain(m.part(name + "_r", x + size - 1, y + 2, z + 0.5, 1, size - 4, 1, rot), OAK, 5, "wood")
    m.plain(m.part(name + "_sh", x + h - 0.5, y + 1, z + 0.5, 1, size - 2, 1, rot), mul(OAK, 0.85), 4)
    m.plain(m.part(name + "_sv", x + 1, y + h - 0.5, z + 0.5, size - 2, 1, 1, rot), mul(OAK, 0.85), 4)


def cart_wheel():
    m = Prop("cart_wheel", "Cart Wheel", 305, 0)
    lean = ([8, 0, 8], "x", -22.5)
    wheel_part(m, "w", 2, 0, 8, lean, 12)
    m.stone(m.part("stone", 9, 0, 3, 4, 2, 3), STONE, 0.4, 0)
    return m


def crates():
    m = Prop("crates", "Abandoned Crates", 307, 0)
    for i, (x, y, z, s, rot) in enumerate(((1, 0, 2, 8, None), (8, 0, 6, 7, None), (3, 8, 3, 6, ([6, 8, 6], "y", 22.5)))):
        c = m.part("crate%d" % i, x, y, z, s, s, s, rot)
        m.plain(c, mul(OAK, m.rng.uniform(0.85, 1.05)), 6, "wood")
        for f in SHADE:
            r = c.rect(f)
            for k in range(r[2]):
                m.put(r, k, 0, mul(WOOD, 0.8 * SHADE[f]))
                m.put(r, k, r[3] - 1, mul(WOOD, 0.8 * SHADE[f]))
            for k in range(r[3]):
                m.put(r, 0, k, mul(WOOD, 0.8 * SHADE[f]))
                m.put(r, r[2] - 1, k, mul(WOOD, 0.8 * SHADE[f]))
                if k < r[2]:
                    m.put(r, k, k, mul(WOOD, 0.75 * SHADE[f]))
    return m


def grain_sacks():
    m = Prop("grain_sacks", "Grain Sacks", 308, 0)
    for i, (x, y, z, w, h, d, rot) in enumerate(((2, 0, 3, 6, 6, 5, None), (8, 0, 4, 6, 5, 6, ([11, 0, 7], "y", 22.5)),
                                                    (4, 6, 4, 6, 5, 5, ([7, 6, 6], "y", -22.5)))):
        s = m.part("sack%d" % i, x, y, z, w, h, d, rot)
        m.plain(s, mul(CANVAS, m.rng.uniform(0.85, 1.0)), 7)
        m.plain(m.part("tie%d" % i, x + w / 2 - 1, y + h, z + d / 2 - 1, 2, 1, 2, rot), ROPE, 4)
    m.plain(m.part("spill", 1, 0, 10, 5, 1, 4), STRAW, 8)
    return m


def travelers_pack():
    m = Prop("travelers_pack", "Traveller's Pack", 313, 0)
    m.plain(m.part("pack", 4, 0, 5, 7, 8, 5, ([7, 0, 7], "x", -22.5)), CLOTH, 6)
    m.plain(m.part("flap", 4, 6, 4, 7, 2, 6, ([7, 0, 7], "x", -22.5)), mul(CLOTH, 0.85), 5)
    m.plain(m.part("strap", 6.5, 1, 4.5, 2, 6, 1, ([7, 0, 7], "x", -22.5)), mul(WOOD, 0.8), 4)
    m.plain(m.part("bedroll", 3, 8, 7, 9, 3, 3, ([7, 0, 7], "x", -22.5)), (110, 102, 80), 6)
    m.plain(m.part("staff", 11, 0, 3, 1, 1, 13, ([11, 0, 9], "y", 22.5)), WOOD, 5, "wood")
    m.plain(m.part("cup", 1, 0, 9, 2, 2, 2), IRON, 4, "rust")
    return m


def campfire_ring():
    m = Prop("campfire_ring", "Cold Campfire", 314, 6)
    for i, (x, z) in enumerate(((2, 6), (4, 3), (8, 2), (11, 4), (12, 8), (10, 11), (6, 12), (3, 10))):
        m.stone(m.part("stone%d" % i, x, 0, z, 3, 2, 3), STONE, 0.3, 0)
    m.plain(m.part("ash", 5, 0, 5, 6, 1, 6), ASH, 8)
    m.plain(m.part("log1", 4, 1, 7, 8, 1, 2, ([8, 1, 8], "y", 22.5)), mul(WOOD, 0.6), 5, "wood")
    m.plain(m.part("log2", 7, 1, 4, 2, 1, 8, ([8, 1, 8], "y", 22.5)), mul(WOOD, 0.55), 5, "wood")
    m.glow(m.part("ember", 7, 1, 7, 2, 1, 2), EMBER)
    return m


def cairn():
    m = Prop("cairn", "Waymarker Cairn", 318, 0)
    for i, (x, y, z, s) in enumerate(((3, 0, 4, 8), (5, 4, 5, 6), (6, 8, 6, 4), (7, 11, 7, 3), (11, 0, 10, 3))):
        m.stone(m.part("stone%d" % i, x, y, z, s, 4 if s > 4 else 3, s, ([8, y, 8], "y", 22.5) if i % 2 else None),
                mul(STONE, m.rng.uniform(0.85, 1.1)), 0.35, 0)
    return m


def broken_fence():
    m = Prop("broken_fence", "Broken Fence", 319, 0)
    m.plain(m.part("post_l", 1, 0, 7, 2, 12, 2), WOOD, 6, "wood")
    m.plain(m.part("post_r", 13, 0, 7, 2, 9, 2, ([14, 0, 8], "x", 22.5)), WOOD, 6, "wood")
    m.plain(m.part("rail_top", 1, 9, 7.5, 9, 2, 1), OAK, 6, "wood")
    m.plain(m.part("rail_low", 1, 4, 7.5, 14, 2, 1, ([2, 5, 8], "z", -22.5)), OAK, 6, "wood")
    m.plain(m.part("plank", 6, 0, 3, 8, 1, 2, ([10, 0, 4], "y", 22.5)), mul(OAK, 0.8), 6, "wood")
    return m


ROAD_SMALL = [milestone, cart_wheel, crates, grain_sacks, travelers_pack, campfire_ring, cairn, broken_fence]


BOARD = (204, 196, 180)


def board_chair():
    m = Prop("board_chair", "Coffin-Board Chair", 401, 0)
    for i, (x, z) in enumerate(((3, 3), (11, 3), (3, 11), (11, 11))):
        m.plain(m.part("leg%d" % i, x, 0, z, 2, 7, 2), mul(BOARD, 0.85), 6, "wood")
    m.plain(m.part("seat", 2, 7, 2, 12, 2, 12), BOARD, 6, "wood")
    m.plain(m.part("back", 2, 9, 12, 12, 13, 2), BOARD, 6, "wood")
    m.plain(m.part("rail", 4, 18, 11, 8, 2, 1), mul(BOARD, 0.9), 6, "wood")
    return m


def board_table():
    m = Prop("board_table", "Coffin-Board Table", 402, 0)
    for i, (x, z) in enumerate(((1, 1), (13, 1), (1, 13), (13, 13))):
        m.plain(m.part("leg%d" % i, x, 0, z, 2, 13, 2), mul(BOARD, 0.85), 6, "wood")
    m.plain(m.part("top", 0, 13, 0, 16, 2, 16), BOARD, 6, "wood")
    m.plain(m.part("brace", 2, 5, 7, 12, 1, 2), mul(BOARD, 0.8), 6, "wood")
    return m


def board_bench():
    m = Prop("board_bench", "Coffin-Board Bench", 403, 0)
    for i, x in enumerate((1, 13)):
        m.plain(m.part("leg%d" % i, x, 0, 4, 2, 6, 8), mul(BOARD, 0.85), 6, "wood")
    m.plain(m.part("seat", 0, 6, 3, 16, 2, 10), BOARD, 6, "wood")
    return m


FURNITURE = [board_chair, board_table, board_bench]


# ---------------------------------------------------------------- at full size (0.71.0)
# The Cemetery's and the Old Road's big things, as big as they ought to be (Big: see above). Units are sixteenths of a
# block around the master's cell (0..16); the front faces north (-z). Nothing bloody, nobody hanged: empty cages,
# hidden faces, dark doorways, things that are not quite where they were.

RUNE = (150, 214, 206)
FADED_RED = (120, 52, 46)


def masonry(m, p, c=STONE, moss=0.08, course=8, cracks=2):
    """Dressed stone: the stone, then mortar courses and staggered joints on the sides."""
    m.stone(p, c, moss, cracks)
    for f in ("north", "south", "east", "west"):
        r = p.rect(f)
        if r[3] < course + 2:
            continue
        joint = mul(c, 0.55 * SHADE[f])
        for j, y in enumerate(range(r[3] - 1, -1, -course)):
            for x in range(r[2]):
                if m.rng.random() < 0.92:
                    m.put(r, x, y, joint)
            for x in range((j % 2) * course, r[2], course * 2):
                for yy in range(max(0, y - course + 1), y):
                    m.put(r, x, yy, joint)


def scrape(m, p, face, x, y, w, h, c=STONE):
    """A worn-away patch where a name was."""
    r = p.rect(face)
    for j in range(h):
        for i in range(w):
            m.put(r, x + i, y + j, mul(c, m.rng.uniform(1.05, 1.3) * SHADE[face]))


def dark(m, p, face, x, y, w, h):
    r = p.rect(face)
    for j in range(h):
        for i in range(w):
            m.put(r, x + i, y + j, mul(BLACK, m.rng.uniform(0.5, 0.8)))


def bars(m, name, x0, x1, y0, y1, z, step=3, c=IRON, rot=None, solid=True):
    """An iron grille in the x-y plane: uprights every few units with spikes, and two rails."""
    for i, x in enumerate(range(int(x0), int(x1), step)):
        m.plain(m.part("%s_bar%d" % (name, i), x, y0, z, 1, y1 - y0, 1, rot, solid=False), c, 5, "rust")
        m.plain(m.part("%s_spike%d" % (name, i), x, y1, z, 1, 3, 1, rot, solid=False), mul(c, 1.5), 4)
    for j, y in enumerate((y0 + 3, (y0 + y1) // 2, y1 - 3)):
        m.plain(m.part("%s_rail%d" % (name, j), x0, y, z - 0.5, x1 - x0, 1, 2, rot, solid=False), c, 5, "rust")
    if solid:
        m.solid.append((x0, y0, z - 1, x1, y1, z + 2))


def wheel_yz(m, name, x, y, z, size=18, broken=False):
    """A cart wheel on its edge, side-on (in the y-z plane, two thick): rim, spokes and hub."""
    h = size // 2
    m.plain(m.part(name + "_hub", x - 1, y + h - 2, z + h - 2, 4, 4, 4), IRON, 4, "rust")
    m.plain(m.part(name + "_top", x, y + size - 2, z + 3, 2, 2, size - 6), OAK, 5, "wood")
    m.plain(m.part(name + "_bot", x, y, z + 3, 2, 2, size - 6), OAK, 5, "wood")
    m.plain(m.part(name + "_f", x, y + 3, z, 2, size - 6, 2), OAK, 5, "wood")
    if not broken:
        m.plain(m.part(name + "_b", x, y + 3, z + size - 2, 2, size - 6, 2), OAK, 5, "wood")
    for k, (yy, zz) in enumerate(((1, 2), (size - 3, 2), (1, size - 4), (size - 3, size - 4))):
        m.plain(m.part("%s_c%d" % (name, k), x, y + yy, z + zz, 2, 2, 2), mul(OAK, 0.9), 4, "wood")
    m.plain(m.part(name + "_sv", x + 0.5, y + 2, z + h - 0.5, 1, size - 4, 1), mul(OAK, 0.85), 4)
    m.plain(m.part(name + "_sh", x + 0.5, y + h - 0.5, z + 2, 1, 1, size - 4), mul(OAK, 0.85), 4)


# ---- the Cemetery

def big_obelisk():
    m = Big("obelisk", "Obelisk", 205)
    masonry(m, m.part("plinth", 1, 0, 1, 14, 6, 14), DARK, 0.3, 6)
    m.stone(m.part("base", 2, 6, 2, 12, 4, 12), STONE, 0.2, 1)
    s1 = m.part("shaft1", 4, 10, 4, 8, 20, 8)
    m.stone(s1, mul(PALE, 0.8), 0.06, 3)
    m.stone(m.part("shaft2", 5, 30, 5, 6, 12, 6), mul(PALE, 0.8), 0.03, 2)
    m.stone(m.part("tip", 6, 42, 6, 4, 4, 4), mul(PALE, 0.8), 0, 0)
    m.stone(m.part("point", 7, 46, 7, 2, 2, 2), mul(PALE, 0.8), 0, 0)
    m.carve(s1, RUNES, dy=2)
    scrape(m, s1, "north", 1, 13, 6, 4, mul(PALE, 0.8))      # the name, rubbed out
    return m


def big_ring_cross():
    m = Big("ring_cross", "Ringed Cross", 206)
    masonry(m, m.part("plinth", 2, 0, 3, 12, 5, 10), DARK, 0.3, 5)
    m.stone(m.part("step", 4, 5, 5, 8, 3, 6), STONE, 0.2, 0)
    m.stone(m.part("shaft", 6.5, 8, 7, 3, 37, 3), STONE, 0.05, 2)
    m.stone(m.part("arms", 0, 32, 7, 16, 3, 3), STONE, 0.02, 1)
    for name, x, y, w, h in (("ring_top", 3, 41, 10, 2), ("ring_bottom", 3, 26, 4, 2), ("ring_bottom2", 10, 26, 3, 2),
                             ("ring_left", 2, 27, 2, 14), ("ring_right", 12, 32, 2, 9)):
        m.stone(m.part(name, x, y, 7, w, h, 3), STONE, 0, 0)
    # The piece of the ring that cracked away, lying at its foot.
    m.stone(m.part("fallen_ring", 11, 0, 0, 2, 2, 6, ([12, 0, 3], "y", 22.5)), STONE, 0.4, 0)
    return m


def big_mourner():
    m = Big("mourner_statue", "The Mourner", 210, size=512)
    masonry(m, m.part("plinth", 1, 0, 1, 30, 8, 30), DARK, 0.15, 8)
    m.stone(m.part("plinth_top", 2, 8, 2, 28, 3, 28), STONE, 0.2, 1)
    hem = m.part("hem", 5, 11, 6, 22, 4, 20)
    m.stone(hem, STONE, 0.15, 1)
    robe = m.part("robe", 6, 15, 7, 20, 20, 18)
    m.stone(robe, STONE, 0.1, 3)
    for f in ("north", "south", "east", "west"):                   # the folds
        r = robe.rect(f)
        for x in range(1, r[2], 3):
            for y in range(2, r[3]):
                m.put(r, x, y, mul(STONE, 0.6 * SHADE[f]))
    m.stone(m.part("body", 8, 35, 9, 16, 10, 14), STONE, 0.04, 1)
    m.stone(m.part("shoulders", 6, 42, 9, 20, 4, 14), STONE, 0.02, 1)
    # Both forearms raised, both hands over the face, under a deep hood.
    m.stone(m.part("arm_l", 9, 38, 6, 5, 9, 4), STONE, 0.02, 0)
    m.stone(m.part("arm_r", 19, 38, 6, 5, 9, 4), STONE, 0.02, 0)
    hands = m.part("hands", 11, 46, 5, 10, 5, 3)
    m.stone(hands, PALE, 0, 0)
    r = hands.rect("north")
    for y in range(r[3]):
        m.put(r, r[2] // 2, y, mul(PALE, 0.7))
    for i, x in enumerate((7, 23)):
        m.stone(m.part("drape%d" % i, x, 40, 9, 2, 15, 13), mul(STONE, 0.9), 0.02, 0)
    hood = m.part("hood", 9, 44, 9, 14, 13, 13)
    m.stone(hood, mul(STONE, 0.9), 0.02, 1)
    dark(m, hood, "north", 2, 1, 10, 12)                          # under the hood: shadow, and nothing else
    m.stone(m.part("brow", 10, 55, 7, 12, 3, 3), mul(STONE, 0.9), 0, 0)
    m.stone(m.part("hood_peak", 12, 57, 11, 8, 4, 9), mul(STONE, 0.9), 0, 0)
    m.stone(m.part("hood_tip", 14, 61, 14, 4, 2, 5), mul(STONE, 0.9), 0, 0)
    m.stone(m.part("wreath", 11, 11, 2, 10, 2, 3), DARK, 0.6, 0)
    for i, (x, z) in enumerate(((12, 3), (16, 2), (19, 3))):
        m.plain(m.part("dead_flower%d" % i, x, 13, z, 1, 3, 1, solid=False), THORN, 4)
    return m


def big_sarcophagus():
    m = Big("sarcophagus", "Sarcophagus", 207)
    masonry(m, m.part("base", 0, 0, 1, 32, 3, 14), DARK, 0.3, 3, 1)
    chest = m.part("chest", 2, 3, 2, 28, 9, 12)
    m.stone(chest, STONE, 0.15, 2)
    for x0 in (2, 11, 20):                                         # carved panels
        m.frame(chest.rect("north"), x0, 2, 7, 5, mul(STONE, 0.6))
    dark(m, chest, "up", 0, 0, 4, 12)                              # the gap where the lid has slid
    lid = m.part("lid", 5, 12, 1, 27, 3, 14)
    m.stone(lid, PALE, 0.05, 1)
    r = lid.rect("west")                                           # scratches on its edge, from inside
    for k in range(5):
        x = m.rng.randrange(1, r[2] - 1)
        for y in range(r[3]):
            m.put(r, x + (y % 2), y, mul(BLACK, 1.4))
    m.stone(m.part("effigy", 9, 15, 5, 14, 2, 6), PALE, 0, 0)
    m.stone(m.part("effigy_head", 23, 15, 6, 4, 3, 4), PALE, 0, 0)
    m.stone(m.part("effigy_hands", 14, 17, 6, 3, 1, 4), PALE, 0, 0)
    return m


def big_coffin():
    m = Big("coffin", "Old Coffin", 208)
    m.plain(m.part("earth", 0, 0, 1, 32, 1, 14), EARTH, 8, "earth")
    box = m.part("box", 2, 1, 3, 28, 6, 10)
    m.plain(box, WOOD, 6, "wood")
    dark(m, box, "up", 1, 1, 26, 8)
    lid = m.part("lid", 3, 7, 2, 28, 1, 11, ([3, 7, 2], "y", 22.5))
    m.plain(lid, mul(WOOD, 1.15), 6, "wood")
    m.plain(m.part("nail", 25, 8, 6, 1, 3, 1, solid=False), IRON, 3)
    m.plain(m.part("handle_l", 8, 3, 2, 3, 1, 1, solid=False), IRON, 3, "rust")
    m.plain(m.part("handle_r", 21, 3, 2, 3, 1, 1, solid=False), IRON, 3, "rust")
    return m


def gargoyle_pillar():
    m = Big("gargoyle_pillar", "Gargoyle on a Pillar", 220)
    masonry(m, m.part("pillar", 3, 0, 3, 10, 28, 10), DARK, 0.15, 7)
    m.stone(m.part("capital", 2, 28, 2, 12, 3, 12), STONE, 0.1, 0)
    m.stone(m.part("haunches", 3, 31, 8, 10, 4, 5), STONE, 0.1, 1)
    m.stone(m.part("body", 4, 31, 4, 8, 7, 7), STONE, 0.05, 1)
    head = m.part("head", 5, 37, 0, 6, 5, 5, ([8, 37, 2], "y", 22.5))      # turned to watch the path
    m.stone(head, STONE, 0, 0)
    m.stone(m.part("jaw", 6, 35, 0, 4, 2, 3, ([8, 37, 2], "y", 22.5)), STONE, 0, 0)
    m.stone(m.part("horn_l", 5, 42, 3, 1, 3, 1), PALE, 0, 0)
    m.stone(m.part("horn_r", 10, 42, 3, 1, 3, 1), PALE, 0, 0)
    m.stone(m.part("wing_l", 0, 34, 9, 4, 12, 1, ([4, 34, 9], "y", 22.5)), DARK, 0, 1)
    m.stone(m.part("wing_r", 12, 34, 9, 4, 12, 1, ([12, 34, 9], "y", -22.5)), DARK, 0, 1)
    r = head.rect("north")
    for ex in (1, 4):
        m.put(r, ex, 1, (200, 40, 30))
    return m


def buried_giant_hand():
    m = Big("buried_giant_hand", "Buried Giant's Hand", 221, size=512)
    m.plain(m.part("mound", -16, 0, -16, 48, 2, 48), EARTH, 8, "earth")
    m.plain(m.part("mound2", -10, 2, -8, 36, 2, 34), mul(EARTH, 1.06), 8, "earth")
    for i, (x, z, ang) in enumerate(((-14, -12, 22.5), (20, -14, -22.5), (-12, 20, -22.5), (22, 22, 22.5))):
        m.stone(m.part("flag%d" % i, x, 2, z, 8, 2, 7, ([x + 4, 2, z + 3], "y", ang)), STONE, 0.3, 0)
    HAND = mul(PALE, 0.78)
    m.stone(m.part("wrist", 0, 4, 1, 16, 16, 14), HAND, 0.12, 3)
    m.stone(m.part("palm", -2, 20, -1, 20, 10, 15), HAND, 0.06, 3)
    for i, (x, w, h, z, curl) in enumerate(((-2, 5, 14, 0, 3), (4, 5, 15, -1, 4), (10, 5, 15, 0, 3), (15, 4, 10, 2, 2))):
        m.stone(m.part("finger%d" % i, x, 30, z, w, h, 5), HAND, 0.03, 1)
        m.stone(m.part("tip%d" % i, x, 30 + h, z - curl, w, 3, 5), HAND, 0, 0)
    m.stone(m.part("thumb", 18, 18, 6, 5, 8, 5), HAND, 0.05, 1)
    m.stone(m.part("thumb_tip", 20, 26, 5, 5, 8, 5), HAND, 0, 0)
    m.stone(m.part("rubble", 16, 4, -6, 6, 3, 5), STONE, 0.4, 0)
    return m


def mausoleum_front():
    m = Big("mausoleum_front", "Mausoleum", 222, size=512)
    masonry(m, m.part("step1", -16, 0, 0, 48, 3, 32), DARK, 0.2, 3, 2)
    masonry(m, m.part("step2", -12, 3, 3, 40, 3, 29), DARK, 0.2, 3, 2)
    body = m.part("body", -12, 6, 10, 40, 48, 22)
    masonry(m, body, mul(STONE, 0.86), 0.08, 8, 3)
    dark(m, body, "north", 12, 18, 16, 30)                          # the doorway: pure black
    for i, x in enumerate((-11, 21)):
        m.stone(m.part("col_base%d" % i, x - 1, 6, 3, 8, 3, 8), PALE, 0.2, 0)
        shaft = m.part("col%d" % i, x, 9, 4, 6, 41 if i == 0 else 30, 6)
        m.stone(shaft, mul(PALE, 0.85), 0.1, 2)
        if i == 0:
            m.stone(m.part("col_cap%d" % i, x - 1, 50, 3, 8, 4, 8), PALE, 0, 0)
    m.stone(m.part("col_broken", 21, 0, -6, 6, 6, 8, ([24, 0, -2], "y", 22.5)), mul(PALE, 0.85), 0.3, 1)  # the top of the other
    frame = m.part("door_frame", -2, 6, 8, 20, 32, 2)
    m.stone(frame, PALE, 0.05, 1)
    dark(m, frame, "north", 3, 2, 14, 30)
    m.plain(m.part("door", 9, 6, 7, 8, 28, 1, ([17, 6, 8], "y", -45), solid=False), mul(IRON, 1.2), 5, "rust")
    plate = m.part("name_plate", -2, 40, 8, 20, 6, 2)
    m.stone(plate, PALE, 0.05, 0)
    scrape(m, plate, "north", 2, 1, 16, 4, PALE)
    m.stone(m.part("wreath", 5, 38, 7, 6, 6, 1, solid=False), DARK, 0.7, 0)
    masonry(m, m.part("entablature", -16, 54, 2, 48, 6, 30), DARK, 0.1, 6, 1)
    for i, (x, w, y) in enumerate(((-10, 36, 60), (-4, 24, 64), (2, 12, 68))):
        m.stone(m.part("pediment%d" % i, x, y, 3, w, 4, 28), mul(STONE, 0.8), 0.15, 1)
    m.stone(m.part("finial", 6, 72, 13, 4, 6, 4), PALE, 0.1, 0)
    for i, (x, z) in enumerate(((-14, -3), (26, -4), (-8, -5))):
        m.stone(m.part("rubble%d" % i, x, 0, z, 4, 2, 3, solid=False), STONE, 0.3, 0)
    return m


def lychgate():
    m = Big("lychgate", "Lychgate", 223, size=512)
    for i, (x, z) in enumerate(((-14, 1), (-14, 11), (26, 1), (26, 11))):
        m.plain(m.part("post%d" % i, x, 0, z, 4, 42, 4), WOOD, 6, "wood")
    for i, x in enumerate((-15, 25)):
        masonry(m, m.part("footing%d" % i, x, 0, 0, 6, 4, 16), DARK, 0.3, 4, 0)
    for i, z in enumerate((1, 11)):
        m.plain(m.part("beam%d" % i, -16, 42, z, 48, 4, 4), mul(WOOD, 0.9), 6, "wood")
    for i, (y, z, d) in enumerate(((46, -3, 22), (50, 0, 16), (54, 3, 10))):
        roof = m.part("roof%d" % i, -16, y, z, 48, 4, d)
        m.plain(roof, mul(DARK, 0.9), 6, "wood")
        m.holes(roof, 0.04, ("north", "south"))
    m.plain(m.part("ridge", -16, 58, 6, 48, 3, 4), mul(WOOD, 0.7), 6, "wood")
    # The bell under the roof, cracked and hanging askew.
    m.plain(m.part("bell_chain", 7.5, 38, 7.5, 1, 4, 1, solid=False), IRON, 3)
    m.plain(m.part("bell", 5, 30, 5, 6, 8, 6, ([8, 38, 8], "x", 22.5), solid=False), (98, 88, 52), 6, "rust")
    m.plain(m.part("bell_lip", 4, 30, 4, 8, 2, 8, ([8, 38, 8], "x", 22.5), solid=False), (82, 72, 44), 6, "rust")
    plank = m.part("plank", -10, 34, 0, 30, 4, 1, ([5, 36, 0], "z", 22.5), solid=False)
    m.plain(plank, OAK, 6, "wood")
    r = plank.rect("north")
    for x in range(3, r[2] - 3, 3):
        m.put(r, x, 1, mul(BLACK, 1.2))
        m.put(r, x + 1, 2, mul(BLACK, 1.2))
    return m


def hanging_tree():
    m = Big("hanging_tree", "The Crow Tree", 224, light=7, size=512)
    BARK = (46, 40, 38)
    for i, (x, z, w, d) in enumerate(((-6, 5, 10, 6), (12, 4, 10, 6), (5, -6, 6, 10), (4, 12, 6, 10))):
        m.plain(m.part("root%d" % i, x, 0, z, w, 4, d), mul(BARK, 0.9), 6, "wood")
    for i, (x, y, z, w, h, d) in enumerate(((1, 0, 1, 14, 16, 14), (3, 16, 2, 11, 18, 11), (5, 34, 4, 9, 18, 9), (6, 52, 5, 6, 12, 6))):
        m.plain(m.part("trunk%d" % i, x, y, z, w, h, d), BARK, 7, "wood")
    branches = (("b1", 14, 44, 6, 16, 4, 4), ("b1up", 26, 48, 6, 4, 12, 4), ("b2", -14, 50, 4, 20, 4, 4), ("b2down", -14, 40, 4, 4, 10, 4),
                ("b3", 7, 58, -14, 4, 4, 20), ("b3up", 7, 62, -14, 4, 14, 4), ("b4", 4, 40, 12, 4, 4, 18), ("b4up", 4, 44, 26, 4, 12, 4),
                ("top1", 7, 64, 7, 3, 16, 3), ("top2", 9, 80, 5, 2, 12, 2), ("top3", 2, 70, 9, 2, 10, 2), ("top4", 14, 66, 9, 2, 14, 2),
                ("twig1", 28, 60, 7, 2, 10, 2), ("twig2", -16, 54, 5, 2, 8, 2), ("twig3", 8, 76, -15, 2, 8, 2), ("twig4", 5, 56, 28, 2, 8, 2))
    for name, x, y, z, w, h, d in branches:
        m.plain(m.part(name, x, y, z, w, h, d, solid=name.startswith("b")), mul(BARK, m.rng.uniform(0.85, 1.1)), 6, "wood")
    # Empty cages, and one lantern somebody keeps lit.
    for i, (x, y, z) in enumerate(((21, 26, 5), (-15, 22, 3))):
        m.plain(m.part("chain%d" % i, x + 3, y + 12, z + 3, 1, 44 - y - 12 + (6 if i else 0), 1, solid=False), IRON, 3)
        for k, (dx, dz) in enumerate(((0, 0), (6, 0), (0, 6), (6, 6))):
            m.plain(m.part("cage%d_%d" % (i, k), x + dx, y, z + dz, 1, 12, 1, solid=False), IRON, 4, "rust")
        m.plain(m.part("cage%d_top" % i, x, y + 12, z, 7, 1, 7, solid=False), IRON, 4, "rust")
        m.plain(m.part("cage%d_floor" % i, x, y, z, 7, 1, 7, solid=False), IRON, 4, "rust")
    m.plain(m.part("lantern_chain", 5.5, 34, 27.5, 1, 6, 1, solid=False), IRON, 3)
    m.plain(m.part("lantern_cap", 4, 33, 26, 4, 1, 4, solid=False), IRON, 4, "rust")
    m.glow(m.part("lantern", 4.5, 28, 26.5, 3, 5, 3, solid=False), (150, 236, 230))
    for i, (x, y, z) in enumerate(((22, 48, 6), (-10, 54, 4))):
        m.plain(m.part("raven%d" % i, x, y, z, 3, 3, 4, solid=False), BLACK, 5)
        head = m.part("raven%d_head" % i, x + 0.5, y + 2, z - 2, 2, 2, 2, solid=False)
        m.plain(head, mul(BLACK, 1.2), 4)
        m.put(head.rect("north"), 0, 0, (214, 44, 36))
    return m


def grave_bell():
    m = Big("grave_bell", "Grave Bell", 225)
    m.plain(m.part("mound", 1, 0, 1, 14, 2, 14), EARTH, 8, "earth")
    for i, x in enumerate((1, 13)):
        m.plain(m.part("post%d" % i, x, 0, 6, 2, 42, 3), WOOD, 6, "wood")
    m.plain(m.part("bar", 1, 40, 6, 14, 2, 3), mul(WOOD, 0.9), 6, "wood")
    m.plain(m.part("roof", 0, 42, 4, 16, 2, 7), mul(DARK, 0.9), 6, "wood")
    m.plain(m.part("roof_ridge", 2, 44, 6, 12, 2, 3), mul(WOOD, 0.7), 6, "wood")
    m.plain(m.part("bell", 5, 30, 5, 6, 9, 6), (98, 88, 52), 6, "rust")
    m.plain(m.part("bell_lip", 4, 29, 4, 8, 2, 8), (82, 72, 44), 6, "rust")
    m.plain(m.part("hanger", 7, 39, 7, 2, 1, 2), IRON, 3)
    # Its rope runs down into the grave: for whoever is in it to pull, if they wake.
    m.plain(m.part("rope", 7.5, 2, 7.5, 1, 27, 1, solid=False), ROPE, 4)
    dark(m, m.parts[0], "up", 5, 5, 4, 4)
    return m


def open_grave():
    m = Big("open_grave", "Open Grave", 226)
    pit = m.part("pit", 1, 0, 1, 14, 2, 20)
    m.plain(pit, mul(OAK, 0.6), 6, "wood")
    dark(m, pit, "up", 2, 2, 10, 16)
    m.plain(m.part("mound", 0, 0, 21, 16, 6, 11), EARTH, 8, "earth")
    m.plain(m.part("mound_top", 2, 6, 23, 12, 3, 7), mul(EARTH, 1.08), 8, "earth")
    m.plain(m.part("shovel_handle", 9, 8, 26, 1, 22, 1, ([9, 8, 26], "x", -22.5), solid=False), OAK, 4, "wood")
    m.plain(m.part("shovel_grip", 7, 29, 26, 5, 1, 1, ([9, 8, 26], "x", -22.5), solid=False), OAK, 4, "wood")
    m.plain(m.part("shovel_blade", 7.5, 6, 25.5, 4, 5, 1, ([9, 8, 26], "x", -22.5), solid=False), STEEL, 4, "rust")
    m.stone(m.part("marker", 2, 0, 31, 6, 10, 1, ([5, 0, 31], "x", 22.5)), STONE, 0.3, 0)
    return m


def cemetery_gate():
    m = Big("cemetery_gate", "Cemetery Gate", 227, size=512)
    for i, x in enumerate((-16, 24)):
        masonry(m, m.part("pillar%d" % i, x, 0, 3, 8, 52, 10), mul(STONE, 0.8), 0.1, 6, 2)
        m.stone(m.part("cap%d" % i, x - (1 if i else 0), 52, 2, 9, 4, 12), DARK, 0.1, 0)
        m.stone(m.part("ball%d" % i, x + 1, 56, 5, 6, 6, 6), PALE, 0.2, 0)
    bars(m, "left", -8, 8, 1, 44, 7.5)
    bars(m, "right", 8, 24, 1, 44, 7.5, rot=([24, 0, 8], "y", -45), solid=False)       # swung off its hinge
    m.plain(m.part("arch", -8, 54, 7, 32, 2, 2, solid=False), IRON, 5, "rust")
    for i, x in enumerate((-6, 0, 6, 12, 18)):
        m.plain(m.part("arch_bar%d" % i, x + 1, 49, 7.5, 1, 5, 1, solid=False), IRON, 5, "rust")
    return m


# ---- the Old Road

def big_signpost():
    m = Big("signpost", "Old Signpost", 302)
    for i, (x, z, s) in enumerate(((3, 4, 6), (9, 8, 5), (4, 10, 4))):
        m.stone(m.part("stone%d" % i, x, 0, z, s, 3, s), STONE, 0.4, 0)
    m.plain(m.part("post", 6.5, 0, 6.5, 3, 44, 3), WOOD, 6, "wood")
    for i, (y, ang, z) in enumerate(((38, 22.5, 5), (33, -22.5, 9.5), (28, 0, 5))):
        arm = m.part("board%d" % i, -2, y, z, 20, 4, 1, ([8, y, z], "y", ang) if ang else None, solid=False)
        m.plain(arm, mul(OAK, m.rng.uniform(0.8, 1.0)), 6, "wood")
        r = arm.rect("north")
        for x in range(2, r[2] - 2):                              # the names, scratched out
            if m.rng.random() < 0.7:
                m.put(r, x, 1 + (x % 2), mul(BLACK, 1.3))
    down = m.part("board_down", 5, 12, 5, 4, 16, 1, solid=False)   # and one points into the ground
    m.plain(down, mul(OAK, 0.75), 6, "wood")
    m.plain(m.part("top", 6, 44, 6, 4, 2, 4), mul(WOOD, 0.8), 5)
    return m


def big_wayshrine():
    m = Big("wayshrine", "Wayside Shrine", 303, light=9)
    masonry(m, m.part("plinth", 3, 0, 3, 10, 4, 10), DARK, 0.3, 4, 0)
    masonry(m, m.part("pillar", 5, 4, 5, 6, 20, 6), STONE, 0.15, 5, 1)
    m.stone(m.part("ledge", 2, 24, 3, 12, 2, 11), DARK, 0.2, 0)
    m.stone(m.part("back", 2, 26, 12, 12, 13, 2), STONE, 0.2, 1)
    m.stone(m.part("side_l", 2, 26, 4, 2, 13, 8), STONE, 0.2, 0)
    m.stone(m.part("side_r", 12, 26, 4, 2, 13, 8), STONE, 0.2, 0)
    m.stone(m.part("roof", 1, 39, 2, 14, 3, 13), DARK, 0.3, 0)
    m.stone(m.part("roof2", 3, 42, 4, 10, 2, 9), DARK, 0.2, 0)
    m.stone(m.part("finial", 7, 44, 7, 2, 4, 2), PALE, 0, 0)
    saint = m.part("saint", 5, 26, 7, 6, 11, 4)
    m.stone(saint, PALE, 0, 1)
    scrape(m, saint, "north", 1, 0, 4, 3, PALE)                    # its face, worn smooth
    m.plain(m.part("candle", 7, 26, 4, 2, 3, 2, solid=False), WAX, 4)
    m.glow(m.part("flame", 7.5, 29, 4.5, 1, 2, 1, solid=False), FLAME)
    for i, (x, z) in enumerate(((4, 1), (10, 2), (7, 0.5))):
        m.stone(m.part("pebble%d" % i, x, 0, z, 2, 1, 2, solid=False), PALE, 0, 0)
    return m


def big_broken_cart():
    m = Big("broken_cart", "Broken Cart", 304)
    tilt = ([16, 4, 8], "z", -22.5)
    floor = m.part("floor", 3, 6, -12, 26, 2, 40, tilt)
    m.plain(floor, OAK, 6, "wood")
    m.plain(m.part("side_l", 3, 8, -12, 2, 8, 40, tilt), mul(OAK, 0.9), 6, "wood")
    m.plain(m.part("side_r", 27, 8, -12, 2, 8, 26, tilt), mul(OAK, 0.9), 6, "wood")
    m.plain(m.part("back", 5, 8, 26, 22, 8, 2, tilt), mul(OAK, 0.85), 6, "wood")
    m.plain(m.part("axle", 0, 3, 14, 32, 2, 2), IRON, 4, "rust")
    wheel_yz(m, "wheel", 0, 0, 6)
    m.plain(m.part("wheel_down", 18, 0, 14, 14, 2, 14, ([25, 0, 21], "y", 22.5)), mul(OAK, 0.8), 5, "wood")
    for i, x in enumerate((9, 21)):
        m.plain(m.part("shaft%d" % i, x, 1, -16, 2, 2, 6, solid=False), WOOD, 5, "wood")
    m.plain(m.part("crate", 18, 0, -14, 9, 8, 8, ([22, 0, -10], "y", 22.5)), mul(OAK, 1.05), 6, "wood")
    m.plain(m.part("sack", 3, 0, -15, 8, 6, 6, solid=False), CANVAS, 8)
    m.plain(m.part("sack2", 10, 0, -9, 6, 4, 6, ([13, 0, -6], "y", 22.5), solid=False), mul(CANVAS, 0.9), 8)
    return m


def big_road_lamp():
    m = Big("road_lamp", "Road Lamp", 306, light=14)
    masonry(m, m.part("foot", 4, 0, 4, 8, 4, 8), DARK, 0.3, 4, 0)
    m.plain(m.part("pole", 7, 4, 7, 2, 40, 2), IRON, 5, "rust")
    m.plain(m.part("collar", 6, 18, 6, 4, 2, 4), IRON, 5, "rust")
    m.plain(m.part("arm", 7, 40, 1, 2, 2, 7, solid=False), IRON, 5, "rust")
    m.plain(m.part("curl", 7, 42, 7, 2, 3, 2), IRON, 5, "rust")
    m.plain(m.part("chain", 7.5, 36, 3.5, 1, 4, 1, solid=False), IRON, 3)
    m.plain(m.part("cap", 4, 35, 1, 6, 1, 6, solid=False), IRON, 5, "rust")
    m.glow(m.part("glass", 5, 28, 2, 4, 7, 4, solid=False), (156, 236, 214))       # a cold, blue-green flame
    m.plain(m.part("base", 4, 27, 1, 6, 1, 6, solid=False), IRON, 5, "rust")
    return m


def big_well():
    m = Big("old_well", "Old Well", 311, size=512)
    for name, x, z, w, d in (("wall_n", -12, -12, 40, 6), ("wall_s", -12, 22, 40, 6), ("wall_w", -12, -6, 6, 28), ("wall_e", 22, -6, 6, 28)):
        masonry(m, m.part(name, x, 0, z, w, 14, d), mul(STONE, 0.85), 0.25, 5, 2)
    m.plain(m.part("pit", -6, 0, -6, 28, 10, 28, solid=False), BLACK, 3)
    for i, x in enumerate((-10, 22)):
        m.plain(m.part("post%d" % i, x, 14, 6, 4, 28, 4), WOOD, 6, "wood")
    for i, (y, z, d) in enumerate(((40, -8, 32), (44, -3, 22), (47, 5, 6))):
        roof = m.part("roof%d" % i, -16, y, z, 48, 4 if i < 2 else 1, d)
        m.plain(roof, mul(WOOD, 0.75), 6, "wood")
    m.plain(m.part("axle", -6, 32, 7, 28, 3, 3, solid=False), OAK, 5, "wood")
    m.plain(m.part("crank", 26, 28, 8, 2, 7, 1, solid=False), IRON, 4, "rust")
    m.plain(m.part("rope_coil", 4, 31.5, 6.5, 8, 4, 4, solid=False), ROPE, 5)
    m.plain(m.part("rope", 7.5, 6, 7.5, 1, 26, 1, solid=False), ROPE, 4)       # down into nothing
    return m


def big_hitching_post():
    m = Big("hitching_post", "Hitching Post", 312)
    for i, x in enumerate((2, 27)):
        m.plain(m.part("post%d" % i, x, 0, 6, 3, 16, 3), WOOD, 6, "wood")
    m.plain(m.part("rail", 0, 12, 6.5, 32, 3, 2), OAK, 6, "wood")
    m.plain(m.part("ring", 14, 9, 6, 3, 3, 1, solid=False), IRON, 3, "rust")
    m.plain(m.part("rope", 15, 2, 5.5, 1, 7, 1, ([15, 9, 6], "z", 22.5), solid=False), ROPE, 4)
    return m


def big_toll_barrier():
    m = Big("toll_barrier", "Toll Barrier", 313)
    m.plain(m.part("post", -14, 0, 4, 6, 24, 8), WOOD, 6, "wood")
    m.plain(m.part("weight", -16, 14, 5, 4, 6, 6, solid=False), mul(STONE, 0.8), 6)
    pole = m.part("pole", -10, 18, 6.5, 42, 3, 3, ([-10, 19, 8], "z", 22.5), solid=False)
    m.plain(pole, BONE, 4)
    for f in ("north", "south", "up", "down"):
        r = pole.rect(f)
        for x in range(0, r[2], 8):
            for k in range(4):
                for y in range(r[3]):
                    m.put(r, x + k, y, mul(FADED_RED, SHADE[f]))
    m.plain(m.part("rest", 27, 0, 6, 3, 10, 4), WOOD, 6, "wood")
    m.plain(m.part("rest_fork", 26, 10, 6, 5, 2, 4), WOOD, 6, "wood")
    m.solid.append((-10, 18, 6, 32, 21, 10))
    return m


def big_inn_sign():
    m = Big("inn_sign", "Inn Sign", 314)
    m.stone(m.part("foot", -1, 0, 5, 6, 3, 6), STONE, 0.4, 0)
    m.plain(m.part("post", 0, 0, 6, 4, 46, 4), WOOD, 6, "wood")
    m.plain(m.part("arm", 0, 40, 7, 30, 3, 2), OAK, 6, "wood")
    m.plain(m.part("brace", 2, 30, 7, 14, 2, 2, ([4, 30, 8], "z", 45), solid=False), OAK, 6, "wood")
    for i, x in enumerate((9, 25)):
        m.plain(m.part("chain%d" % i, x, 34, 7.5, 1, 6, 1, solid=False), IRON, 3)
    board = m.part("board", 6, 17, 7.5, 22, 17, 1)
    m.plain(board, mul(OAK, 0.9), 6, "wood")
    for f in ("north", "south"):                                    # its picture, faded to a blank face
        r = board.rect(f)
        cx, cy = r[2] / 2, r[3] / 2
        for y in range(r[3]):
            for x in range(r[2]):
                if ((x - cx) / 6.5) ** 2 + ((y - cy) / 6.0) ** 2 < 1:
                    m.put(r, x, y, mul(BONE, SHADE[f] * m.rng.uniform(0.85, 0.95)))
    return m


def big_fallen_column():
    m = Big("fallen_column", "Fallen Column", 315)
    for i, (x, w, rot) in enumerate(((-16, 14, None), (-1, 14, ([6, 0, 8], "y", 22.5)), (14, 13, None))):
        d = m.part("drum%d" % i, x, 0, 2, w, 12, 12, rot)
        m.stone(d, mul(PALE, 0.85), 0.25, 2)
        for f in ("north", "south", "up"):                          # fluting
            r = d.rect(f)
            for y in range(1, r[3], 3):
                for xx in range(r[2]):
                    m.put(r, xx, y, mul(PALE, 0.6 * SHADE[f]))
    m.stone(m.part("capital", 27, 0, 0, 5, 15, 16), STONE, 0.2, 1)
    m.stone(m.part("chip", 12, 0, -2, 3, 2, 3, solid=False), PALE, 0.2, 0)
    return m


def big_knight_statue():
    m = Big("knight_statue", "The Stone Knight", 316, size=512)
    masonry(m, m.part("plinth", 0, 0, 0, 32, 10, 32), DARK, 0.2, 5, 2)
    m.stone(m.part("plinth_top", 1, 10, 1, 30, 2, 30), STONE, 0.2, 1)
    for i, x in enumerate((7, 18)):
        m.stone(m.part("leg%d" % i, x, 12, 12, 7, 24, 8), STONE, 0.1, 2)
        m.stone(m.part("boot%d" % i, x - 0.5, 12, 10, 8, 4, 10), DARK, 0.2, 0)
    m.stone(m.part("body", 6, 34, 10, 20, 20, 12), STONE, 0.05, 3)
    m.stone(m.part("belt", 5, 36, 9, 22, 3, 14), DARK, 0.1, 0)
    for i, x in enumerate((1, 23)):
        m.stone(m.part("pauldron%d" % i, x, 50, 9, 8, 6, 13), PALE, 0.05, 1)
        m.stone(m.part("arm%d" % i, x + 2, 38, 9, 5, 12, 6), STONE, 0.05, 0)
    m.stone(m.part("hands", 11, 34, 4, 10, 5, 6), STONE, 0, 0)
    m.stone(m.part("blade", 14.5, 12, 5.5, 3, 22, 3), mul(PALE, 1.05), 0, 0)
    m.stone(m.part("guard", 9, 39, 5.5, 14, 2, 3), PALE, 0, 0)
    m.stone(m.part("pommel", 14.5, 41, 5.5, 3, 3, 3), PALE, 0, 0)
    helm = m.part("helm", 10, 54, 9, 12, 10, 12)
    m.stone(helm, STONE, 0.02, 1)
    dark(m, helm, "north", 2, 0, 8, 8)                              # cracked open: empty inside
    m.stone(m.part("helm_top", 22, 12, 2, 9, 5, 8, ([26, 12, 6], "y", 22.5)), STONE, 0.3, 1)    # the rest of it, fallen
    shield = m.part("shield", 0, 12, 20, 3, 18, 11, ([0, 12, 25], "z", 22.5))
    m.stone(shield, PALE, 0.3, 2)
    return m


def big_stone_bench():
    m = Big("stone_bench", "Stone Bench", 317)
    for i, x in enumerate((3, 24)):
        m.stone(m.part("leg%d" % i, x, 0, 4, 5, 8, 8), DARK, 0.4, 0)
    m.stone(m.part("seat", 1, 8, 3, 18, 3, 10), STONE, 0.3, 2)
    m.stone(m.part("seat_broken", 19, 5, 3, 12, 3, 10, ([19, 8, 8], "z", -22.5)), STONE, 0.3, 1)
    return m


def big_weapon_rack():
    m = Big("weapon_rack", "Old Weapon Rack", 320)
    m.plain(m.part("foot", 1, 0, 5, 30, 3, 6), WOOD, 6, "wood")
    for i, x in enumerate((2, 27)):
        m.plain(m.part("post%d" % i, x, 3, 6, 3, 28, 4), WOOD, 6, "wood")
    m.plain(m.part("bar", 2, 24, 7, 28, 3, 2), OAK, 6, "wood")
    m.plain(m.part("bar_low", 2, 7, 7, 28, 2, 2), OAK, 6, "wood")
    for i, x in enumerate((8, 12, 16, 24)):                       # one slot empty
        rot = ([x, 3, 9], "z", 22.5) if i == 2 else None
        m.plain(m.part("shaft%d" % i, x, 3, 9.5, 1, 30, 1, rot, solid=False), mul(WOOD, 0.9), 4, "wood")
        m.plain(m.part("head%d" % i, x - 0.5, 33, 9, 2, 4, 2, rot, solid=False), STEEL, 4, "rust")
    shield = m.part("shield", 26, 10, 2, 6, 12, 2, solid=False)
    m.plain(shield, mul(STEEL, 0.8), 6, "rust")
    m.put(shield.rect("north"), 2, 5, mul(BLACK, 1.2))
    return m


def covered_wagon():
    m = Big("covered_wagon", "Covered Wagon", 321, light=10, size=512)
    for i, (x, z) in enumerate(((-12, -12), (-12, 12), (26, -12), (26, 12))):
        wheel_yz(m, "wheel%d" % i, x, 0, z, 18, broken=(i == 2))
    bed = m.part("bed", -9, 10, -14, 34, 4, 44)
    m.plain(bed, OAK, 6, "wood")
    for i, x in enumerate((-10, 24)):
        m.plain(m.part("side%d" % i, x, 14, -14, 2, 8, 44), mul(OAK, 0.9), 6, "wood")
    m.plain(m.part("inside", -8, 14, 26, 32, 24, 2, solid=False), BLACK, 3)
    for i, (x, y, w, h) in enumerate(((-10, 22, 2, 16), (24, 22, 2, 16), (-8, 38, 32, 4), (-4, 42, 24, 4))):
        c = m.part("canvas%d" % i, x, y, -10, w, h, 36)
        m.plain(c, CANVAS, 10)
        m.holes(c, 0.05 if i < 2 else 0.03, ("east", "west", "up"))
    for i, z in enumerate((-11, 25)):                              # the hoops, showing at the ends
        m.plain(m.part("hoop%d" % i, -9, 40, z, 32, 2, 1, solid=False), WOOD, 5, "wood")
    m.plain(m.part("flap", -8, 26, -11, 8, 12, 1, ([-8, 38, -11], "y", 22.5), solid=False), mul(CANVAS, 0.85), 10)
    m.plain(m.part("tongue", 6, 8, -16, 4, 2, 2, solid=False), WOOD, 5, "wood")
    m.plain(m.part("hook", 7.5, 33, -13, 1, 5, 1, solid=False), IRON, 3)
    m.plain(m.part("lantern_cap", 6, 32, -14.5, 4, 1, 4, solid=False), IRON, 4, "rust")
    m.glow(m.part("lantern", 6.5, 26, -14, 3, 6, 3, solid=False), FLAME)
    return m


def scarecrow():
    m = Big("scarecrow", "Scarecrow", 322, grid=(0, 0, 0))
    m.watcher = True
    m.plain(m.part("post", 7, 0, 7, 2, 44, 2), WOOD, 6, "wood")
    m.plain(m.part("crossbar", 0, 24, 7, 16, 2, 2), WOOD, 6, "wood")
    coat = m.part("coat", 3, 12, 5, 10, 18, 6)
    m.plain(coat, mul(CLOTH, 0.9), 10)
    m.holes(coat, 0.06)
    for i, x in enumerate((0, 13)):
        sleeve = m.part("sleeve%d" % i, x, 18, 6, 3, 8, 4, solid=False)
        m.plain(sleeve, mul(CLOTH, 0.8), 10)
        m.holes(sleeve, 0.12)
        m.plain(m.part("straw%d" % i, x + 0.5, 15, 7, 2, 3, 2, solid=False), STRAW, 10)
    m.plain(m.part("straw_low", 5, 9, 7, 6, 3, 2, solid=False), STRAW, 10)
    head = m.part("head", 3, 32, 3, 10, 10, 10)
    m.plain(head, (150, 128, 92), 9)
    r = head.rect("north")                                         # stitched eyes and a stitched mouth
    for (ex, ey) in ((2, 3), (6, 3)):
        m.put(r, ex, ey, mul(BLACK, 1.0))
        m.put(r, ex + 1, ey + 1, mul(BLACK, 1.0))
        m.put(r, ex + 1, ey, mul(BLACK, 1.0))
        m.put(r, ex, ey + 1, mul(BLACK, 1.0))
    for x in range(2, 8):
        m.put(r, x, 7, mul(BLACK, 1.2))
        if x % 2:
            m.put(r, x, 6, mul(BLACK, 1.2))
            m.put(r, x, 8, mul(BLACK, 1.2))
    m.plain(m.part("neck", 5, 30, 5, 6, 2, 6), ROPE, 6)
    m.plain(m.part("brim", 1, 42, 1, 14, 1, 14, solid=False), mul(WOOD, 0.6), 6)
    m.plain(m.part("crown", 4, 43, 4, 8, 4, 8, solid=False), mul(WOOD, 0.55), 6)
    m.plain(m.part("crow", 13, 26, 6, 3, 3, 4, solid=False), BLACK, 5)
    return m


def gibbet():
    m = Big("gibbet", "Gibbet", 323, size=512)
    m.stone(m.part("stones", -1, 0, 3, 10, 3, 10), STONE, 0.4, 0)
    m.plain(m.part("post", 1, 0, 5, 5, 34, 6), mul(WOOD, 0.85), 7, "wood")
    m.plain(m.part("post_top", 2, 34, 5, 5, 26, 6), mul(WOOD, 0.85), 7, "wood")
    m.plain(m.part("arm", 2, 56, 6, 29, 4, 4), mul(WOOD, 0.85), 7, "wood")
    m.plain(m.part("brace", 6, 46, 7, 14, 2, 2, ([6, 46, 8], "z", 45), solid=False), mul(WOOD, 0.75), 6, "wood")
    m.plain(m.part("chain", 23, 42, 7.5, 1, 14, 1, solid=False), IRON, 3)
    # The cage hangs empty.
    for k, (dx, dz) in enumerate(((0, 0), (11, 0), (0, 11), (11, 11), (5.5, 0), (5.5, 11), (0, 5.5), (11, 5.5))):
        m.plain(m.part("cage_bar%d" % k, 18 + dx, 22, 2 + dz, 1, 18, 1, solid=False), IRON, 4, "rust")
    for k, y in enumerate((22, 31, 40)):
        for j, (x, z, w, d) in enumerate(((18, 2, 12, 1), (18, 13, 12, 1), (18, 2, 1, 12), (29, 2, 1, 12))):
            m.plain(m.part("cage_ring%d_%d" % (k, j), x, y, z, w, 1, d, solid=False), IRON, 4, "rust")
    m.plain(m.part("cage_floor", 18, 22, 2, 12, 1, 12, solid=False), mul(IRON, 0.8), 4, "rust")
    m.plain(m.part("cage_top", 20, 41, 4, 8, 1, 8, solid=False), IRON, 4, "rust")
    m.solid.append((18, 22, 2, 30, 41, 14))
    return m


def fallen_tree():
    m = Big("fallen_tree", "Fallen Tree", 324, size=512)
    BARK = (58, 48, 40)
    m.plain(m.part("trunk", -20, 0, 2, 36, 14, 12), BARK, 7, "wood")
    m.plain(m.part("trunk2", 16, 0, 3, 28, 11, 10), mul(BARK, 0.95), 7, "wood")
    splinters = m.part("splinters", 44, 0, 4, 4, 9, 8, solid=False)
    m.plain(splinters, (150, 128, 96), 8, "wood")
    plate = m.part("root_plate", -32, 0, 0, 10, 28, 16)
    m.plain(plate, EARTH, 8, "earth")
    for i, (x, y, z, w, h, d) in enumerate(((-26, 26, 4, 2, 6, 2), (-28, 18, -0.5, 2, 2, 6), (-30, 4, 13, 2, 10, 4), (-24, 0, 14, 6, 2, 2),
                                            (-31, 28, 9, 2, 4, 2), (-22, 22, 1, 4, 2, 2))):
        m.plain(m.part("root%d" % i, x, y, z, w, h, d, solid=False), mul(BARK, 0.8), 6, "wood")
    for i, (x, h) in enumerate(((2, 14), (26, 12), (34, 8))):
        m.plain(m.part("branch%d" % i, x, 11 + (i == 0) * 3, 6, 2, h, 2, solid=False), mul(BARK, 0.9), 6, "wood")
        m.plain(m.part("twig%d" % i, x - 3, 11 + h, 6, 5, 2, 2, solid=False), mul(BARK, 0.9), 6, "wood")
    return m


def standing_stones():
    m = Big("standing_stones", "Standing Stones", 325, light=3)
    s1 = m.part("stone1", -14, 0, 3, 9, 30, 9, ([-10, 0, 8], "z", 22.5))
    m.stone(s1, mul(DARK, 1.1), 0.2, 3)
    s2 = m.part("stone2", 1, 0, 2, 14, 30, 11)
    m.stone(s2, mul(DARK, 1.15), 0.15, 4)
    s2b = m.part("stone2_top", 1.5, 31, 2, 13, 14, 11)              # cracked across, the top a little askew
    m.stone(s2b, mul(DARK, 1.15), 0.1, 3)
    s3 = m.part("stone3", 21, 0, 4, 9, 24, 8)
    m.stone(s3, mul(DARK, 1.1), 0.25, 2)
    for p in (s1, s2, s2b, s3):
        r = p.rect("north")
        for y in range(4, r[3] - 4, 5):
            x = m.rng.randrange(2, max(3, r[2] - 4))
            for k, (dx, dy) in enumerate(((0, 0), (1, 0), (1, 1), (1, 2), (0, 2))):
                if m.rng.random() < 0.8:
                    m.put(r, x + dx, y + dy, mul(RUNE, 0.75))
    return m


CEMETERY_BIG = [big_obelisk, big_ring_cross, big_mourner, big_sarcophagus, big_coffin, gargoyle_pillar, buried_giant_hand,
                mausoleum_front, lychgate, hanging_tree, grave_bell, open_grave, cemetery_gate]
ROAD_BIG = [big_signpost, big_wayshrine, big_broken_cart, big_road_lamp, big_well, big_hitching_post, big_toll_barrier, big_inn_sign,
            big_fallen_column, big_knight_statue, big_stone_bench, big_weapon_rack, covered_wagon, scarecrow, gibbet, fallen_tree,
            standing_stones]


# ---------------------------------------------------------------- the moon (0.140.0)
# What lies outside the moon's craters: a flying saucer that came down hard, and its crew, who did not get far. Green,
# big-eyed and long past caring; no blood, nothing torn, the way the scarecrows and gibbets keep it.

HULL = (178, 184, 194)
UNDER = (104, 108, 120)
ALIEN = (112, 186, 92)
EYE = (14, 16, 20)
SAUCER_LIGHT = (130, 255, 160)
GLASS = (150, 214, 186)
REGOLITH_C = (178, 178, 184)


def hull(m, p, c=HULL, seams=6):
    """Riveted panels: the metal, panel seams every few units, and scorch where it came down."""
    m.plain(p, c, 5)
    for f in SHADE:
        r = p.rect(f)
        base = mul(c, SHADE[f])
        for x in range(0, r[2], seams):
            for y in range(r[3]):
                m.put(r, x, y, mul(base, 0.84))
        for _ in range(r[2] * r[3] // 40):
            m.put(r, m.rng.randrange(r[2]), m.rng.randrange(r[3]), mul(base, m.rng.uniform(0.35, 0.6)))


def quarters(m, name, x, y, z, w, h, d, rot, c=HULL):
    """A turned slab cut at x 0 and z 0, so no piece crosses a slice of the big prop (a turned part may not)."""
    xs = [v for v in (x, 0, x + w) if x <= v <= x + w]
    zs = [v for v in (z, 0, z + d) if z <= v <= z + d]
    xs, zs = sorted(set(xs)), sorted(set(zs))
    for i in range(len(xs) - 1):
        for j in range(len(zs) - 1):
            hull(m, m.part("%s_%d%d" % (name, i, j), xs[i], y, zs[j], xs[i + 1] - xs[i], h, zs[j + 1] - zs[j], rot), c)


def alien(m, x, y, z, rot=None, slump=None, prefix="a"):
    """A small green figure, front to the north: a big head with black eyes on a thin body. Its corner is x, y, z (feet)."""
    m.plain(m.part(prefix + "_leg0", x + 0.5, y, z + 1, 1, 5, 1, rot), mul(ALIEN, 0.85), 5)
    m.plain(m.part(prefix + "_leg1", x + 2.5, y, z + 1, 1, 5, 1, rot), mul(ALIEN, 0.85), 5)
    m.plain(m.part(prefix + "_body", x, y + 5, z + 0.5, 4, 5, 2, rot), ALIEN, 6)
    m.plain(m.part(prefix + "_arm0", x - 1, y + 3, z + 1, 1, 6, 1, rot), mul(ALIEN, 0.9), 5)
    m.plain(m.part(prefix + "_arm1", x + 4, y + 3, z + 1, 1, 6, 1, rot), mul(ALIEN, 0.9), 5)
    head = m.part(prefix + "_head", x - 1, y + 10, z - 0.5, 6, 5, 5, slump or rot)
    m.plain(head, mul(ALIEN, 1.08), 6)
    r = head.rect("north")
    for ex in (0, 4):                                             # big almond eyes
        m.put(r, ex, 2, EYE)
        m.put(r, ex + 1, 2, EYE)
        m.put(r, ex + (1 if ex == 0 else 0), 3, EYE)
    m.put(r, 1, 1, mul(EYE, 2.5))                                 # a glint
    m.put(r, 5, 1, mul(EYE, 2.5))
    return head


def impaled_alien():
    m = Prop("impaled_alien", "Impaled Alien", 401, 0)
    m.plain(m.part("dust", 3, 0, 3, 10, 1, 10), REGOLITH_C, 8, "earth")
    # a shard of the saucer's frame driven into the ground, through the poor thing, and out the top
    m.plain(m.part("spike", 7.5, 0, 7.5, 1, 29, 1), mul(HULL, 0.8), 4, "rust")
    m.plain(m.part("spike_tip", 7.5, 29, 7.5, 1, 2, 1), mul(HULL, 1.1), 3)
    alien(m, 6, 9, 7, slump=([8, 19, 8], "x", -22.5))
    return m


def alien_head_pike():
    m = Prop("alien_head_pike", "Alien Head on a Pike", 402, 0)
    m.plain(m.part("dust", 4, 0, 4, 8, 1, 8), REGOLITH_C, 8, "earth")
    m.plain(m.part("pike", 7.5, 0, 7.5, 1, 20, 1), mul(HULL, 0.8), 4, "rust")
    head = m.part("head", 5, 18, 5.5, 6, 5, 5, ([8, 18, 8], "z", 22.5))
    m.plain(head, mul(ALIEN, 1.05), 6)
    r = head.rect("north")
    for ex in (0, 4):
        m.put(r, ex, 2, EYE)
        m.put(r, ex + 1, 2, EYE)
        m.put(r, ex + (1 if ex == 0 else 0), 3, EYE)
    return m


def crashed_saucer():
    m = Big("crashed_saucer", "Crashed Saucer", 403, light=6, size=512)
    tilt = ([8, 14, 8], "z", 22.5)
    # the furrow it dug coming down, piled up on its low side
    m.plain(m.part("furrow", -30, 0, -10, 24, 4, 36), REGOLITH_C, 8, "earth")
    m.plain(m.part("furrow2", -36, 0, -6, 8, 2, 28), mul(REGOLITH_C, 0.95), 8, "earth")
    # the disc: three crossed slabs make it round enough, the underside darker
    quarters(m, "rim_a", -24, 10, -12, 64, 6, 40, tilt)
    quarters(m, "rim_b", -12, 10, -24, 40, 6, 64, tilt)
    quarters(m, "rim_c", -20, 10, -20, 56, 6, 56, tilt)
    quarters(m, "belly", -10, 5, -10, 36, 5, 36, tilt, UNDER)
    quarters(m, "upper", -12, 16, -12, 40, 5, 40, tilt)
    quarters(m, "upper2", -6, 21, -6, 28, 3, 28, tilt)
    # the dome, cracked open
    dome = m.part("dome", 0, 24, 0, 17, 10, 17, tilt)
    m.glow(dome, GLASS)
    m.holes(dome, 0.18, ("north", "south", "east", "west", "up"))
    m.plain(m.part("seat", 5, 24, 5, 6, 4, 6, tilt, solid=False), UNDER, 4)
    # the light ring round the rim: some still on, most gone dark
    for i, (lx, lz) in enumerate(((-24, 6), (39, 6), (6, -24), (6, 39), (-18, -16), (32, -16), (-18, 30), (32, 30))):
        on = i in (1, 4, 6)
        m.glow(m.part("light%d" % i, lx, 12, lz, 2, 3, 2, tilt, solid=False), SAUCER_LIGHT if on else mul(UNDER, 0.6))
    # a fin torn half off, and the antenna, bent, with one of the crew on it
    hull(m, m.part("fin", 30, 18, 4, 3, 14, 8, ([31, 18, 8], "x", 22.5)), HULL)
    m.plain(m.part("antenna", 22, 24, 22, 1, 23, 1), mul(HULL, 0.8), 4, "rust")
    m.glow(m.part("antenna_tip", 21.5, 46, 21.5, 2, 2, 2, solid=False), SAUCER_LIGHT)
    alien(m, 20, 30, 21.5, slump=([22, 40, 23], "x", -22.5), prefix="crew")
    # bits of it scattered in the dust
    hull(m, m.part("panel", 36, 0, -14, 10, 1, 7, ([41, 0, -10], "y", 22.5)), HULL)
    hull(m, m.part("panel2", -4, 0, 40, 6, 2, 8), UNDER)
    return m

MOON_SMALL = [impaled_alien, alien_head_pike]
MOON_BIG = [crashed_saucer]


# ---------------------------------------------------------------- the impaled (0.140.0)
# The normal world's answer to the moon's crew: what is left on the stakes and pikes along the Old Road and in the
# Cemetery. These ones bleed (the moon's aliens do not).

BLOOD = (132, 14, 16)
BLOOD_DARK = (72, 8, 10)
RAG = (78, 68, 58)
ROT = (104, 122, 92)


def bleed(m, p, chance=0.4, faces=("north", "south", "east", "west"), up=False, length=(2, 10)):
    """Blood running down a part's sides: streaks from the top (or, up=True, pooled at the bottom)."""
    for f in faces:
        r = p.rect(f)
        for x in range(r[2]):
            if m.rng.random() > chance:
                continue
            n = min(r[3], m.rng.randint(*length))
            for k in range(n):
                y = (r[3] - 1 - k) if up else k
                c = BLOOD if k < n * 0.6 else BLOOD_DARK
                m.put(r, x, y, mul(c, SHADE[f] * m.rng.uniform(0.85, 1.15)))


def pool(m, name, x, z, w, d):
    p = m.part(name, x, 0, z, w, 1, d)
    m.plain(p, BLOOD_DARK, 6)
    r = p.rect("up")
    for _ in range(r[2] * r[3] // 3):
        m.put(r, m.rng.randrange(r[2]), m.rng.randrange(r[3]), mul(BLOOD, m.rng.uniform(0.8, 1.2)))
    return p


def rotten_face(m, head, face="north"):
    """Hollow eyes with blood under them, and a slack dark mouth."""
    r = head.rect(face)
    w, h = r[2], r[3]
    for ex in (1, w - 3):
        m.put(r, ex, 2, EYE)
        m.put(r, ex + 1, 2, EYE)
        m.put(r, ex, 3, BLOOD_DARK)
        m.put(r, ex + 1, 4, BLOOD)
    for x in range(w // 2 - 1, w // 2 + 1):
        m.put(r, x, h - 2, EYE)
        m.put(r, x, h - 1, BLOOD_DARK)


def impaled_corpse():
    m = Prop("impaled_corpse", "Impaled Corpse", 411, 0)
    pool(m, "pool", 3, 3, 10, 10)
    stake = m.part("stake", 7, 0, 7, 2, 30, 2)
    m.plain(stake, WOOD, 6, "wood")
    bleed(m, stake, 0.9, length=(10, 24))
    m.plain(m.part("tip", 7.5, 30, 7.5, 1, 2, 1), mul(BLOOD, 0.9), 4)
    for i, x in enumerate((5.5, 8.5)):
        leg = m.part("leg%d" % i, x, 6, 7, 2, 8, 2)
        m.plain(leg, RAG, 8)
        bleed(m, leg, 0.5, length=(2, 6))
    torso = m.part("torso", 5, 14, 6, 6, 8, 4)
    m.plain(torso, RAG, 9)
    bleed(m, torso, 0.7, length=(3, 8))
    for i, x in enumerate((3.5, 10.5)):
        arm = m.part("arm%d" % i, x, 11, 7, 2, 10, 2)
        m.plain(arm, ROT, 7)
        bleed(m, arm, 0.3, up=True, length=(1, 3))
    head = m.part("head", 5, 22, 5, 6, 6, 6, ([8, 22, 8], "x", -22.5))
    m.plain(head, ROT, 8)
    rotten_face(m, head)
    bleed(m, head, 0.4, up=True, length=(1, 2))
    return m


def head_on_pike():
    m = Prop("head_on_pike", "Head on a Pike", 412, 0)
    pool(m, "pool", 4, 4, 8, 8)
    pike = m.part("pike", 7.5, 0, 7.5, 1, 22, 1)
    m.plain(pike, WOOD, 6, "wood")
    bleed(m, pike, 1.0, length=(6, 18))
    head = m.part("head", 5, 20, 5, 6, 6, 6)
    m.plain(head, ROT, 8)
    rotten_face(m, head)
    bleed(m, head, 0.7, up=True, length=(1, 3))
    m.plain(m.part("hair", 5, 26, 5, 6, 1, 6), (40, 34, 30), 8)
    return m


def pike_row():
    m = Big("pike_row", "Row of Pikes", 413)
    for i, x in enumerate((-14, 28)):
        m.plain(m.part("post%d" % i, x, 0, 6, 3, 18, 3), mul(WOOD, 0.85), 6, "wood")
    rail = m.part("rail", -14, 14, 6.5, 45, 2, 2)
    m.plain(rail, mul(WOOD, 0.8), 6, "wood")
    bleed(m, rail, 0.25, length=(1, 2))
    for i, (x, h) in enumerate(((-7, 40), (7, 44), (21, 38))):
        pool(m, "pool%d" % i, x - 3, 3, 8, 8)
        pike = m.part("pike%d" % i, x, 0, 7, 1, h, 1)
        m.plain(pike, WOOD, 6, "wood")
        bleed(m, pike, 1.0, length=(8, 24))
        head = m.part("head%d" % i, x - 2.5, h - 2, 4.5, 6, 6, 6)
        m.plain(head, mul(ROT, (0.9, 1.0, 1.08)[i]), 8)
        rotten_face(m, head)
        bleed(m, head, 0.7, up=True, length=(1, 3))
    m.plain(m.part("skull", 12, 0, 1, 4, 4, 4, solid=False), BONE, 5, "bone")
    return m

IMPALED_SMALL = [impaled_corpse, head_on_pike]
IMPALED_BIG = [pike_row]


FACINGS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def _state(model, y):
    return {"model": "nightblock:block/" + model, "y": y} if y else {"model": "nightblock:block/" + model}


def big_row(m, lang, out=None):
    """Writes a Big prop's texture, models and blockstates and its lang lines; returns its row for a BIG list in Java."""
    out = out or OUT
    cells, boxes, pieces = m.save_big(out)
    for a in pieces:
        pn = m.piece_name(a)
        if m.watcher:
            st = {"variants": {"facing=%s,look=%s" % (d, l): _state(pn, y) for d, _ in FACINGS for l, y in FACINGS}}
        else:
            st = {"variants": {"facing=" + d: _state(pn, y) for d, y in FACINGS}}
        with open(os.path.join(out, "blockstates", pn + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(st, f)
        lang["block.nightblock." + pn] = m.title
    with open(os.path.join(out, "blockstates", m.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"variants": {"facing=" + d: _state(m.name, y) for d, y in FACINGS}}, f)
    lang["block.nightblock." + m.name] = m.title
    return '            {"%s", %d, new int[][]{%s}, new float[][]{%s}, new int[][]{%s}, %s},' % (
        m.name, m.light, ", ".join("{%d, %d, %d}" % c for c in cells),
        ", ".join("{" + ", ".join("%sF" % _num(v) for v in b) + "}" for b in boxes),
        ", ".join("{%d, %d, %d}" % c for c in pieces), "true" if m.watcher else "false")


def build():
    small = [headstone_round(), headstone_cross(), headstone_broken(), headstone_leaning(), urn(), gargoyle(), skull_pile(), ribcage(),
             grave_lantern(), votive_candles(), briar(), grasping_hand(), raven_post(), iron_railing()] \
        + [f() for f in ROAD_SMALL] + [f() for f in FURNITURE] + [f() for f in MOON_SMALL] + [f() for f in IMPALED_SMALL]
    big = [f() for f in CEMETERY_BIG + ROAD_BIG + MOON_BIG + IMPALED_BIG]
    mm.OUT = OUT
    lang_path = os.path.join(OUT, "lang", "en_us.json")
    with open(lang_path, encoding="utf-8") as f:
        lang = json.load(f)
    rows, brows = [], []
    for m in small + big:
        if m in big:
            brows.append(big_row(m, lang))
        else:
            m.save()
            with open(os.path.join(OUT, "models", "item", m.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
                json.dump({"parent": "nightblock:block/" + m.name}, f)
            b = m.box()
            rows.append('            {"%s", %d, %s},' % (m.name, m.light, ", ".join("%sF" % (int(v) if float(v).is_integer() else v) for v in b)))
        with open(os.path.join(OUT, "blockstates", m.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump({"variants": {"facing=" + d: _state(m.name, y) for d, y in FACINGS}}, f)
        lang["block.nightblock." + m.name] = m.title
    with open(lang_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write("\n")
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write("package dev.nightblock;\n\n/**\n * Written by tools/make_props.py. ALL: each one-block prop's name, its light, and the box it fills (in sixteenths of a\n"
                " * block, front to the north). BIG (0.71.0): name, light, the cells it fills besides the master's (blocks, front to the\n"
                " * north), its collision boxes (model units around the master), the cells holding a piece of its model, and whether\n"
                " * those pieces turn to watch the nearest player at night.\n */\n"
                "final class PropList {\n    private PropList() {}\n\n    static final Object[][] ALL = {\n" + "\n".join(rows) + "\n    };\n\n"
                "    static final Object[][] BIG = {\n" + "\n".join(brows) + "\n    };\n}\n")
    print("wrote", len(small), "small and", len(big), "big props")


if __name__ == "__main__":
    build()
