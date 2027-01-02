"""Nightblock's machines: perk vending machines, the weapon upgrade machine and the mystery box.
Every model is a handful of boxes (Minecraft block-model elements, up to two blocks tall) and every texture is painted
here from scratch - no vanilla art, nothing taken from anyone else's model pack.

Run from this folder:  python make_machines.py
Writes  out/models/block/<name>.json   Minecraft block models (front faces north)
        out/textures/block/<name>.png  128x128 textures
        out/preview.json               the same boxes, for the Blender preview script
"""
import json, math, os, random
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
# Run from the project folder (python tools/make_machines.py): writes straight into the mod's assets.
# Set NB_MACHINES_OUT to write somewhere else (the Blender preview reads <out>/preview.json).
OUT = os.environ.get("NB_MACHINES_OUT") or os.path.join(HERE, "..", "src", "main", "resources", "assets", "nightblock")
PREVIEW = os.environ.get("NB_MACHINES_OUT") or os.path.join(HERE, "..", "build", "machines")
S = 128                                    # texture size in pixels; one pixel = one model unit (16 per block)
SHADE = {"up": 1.12, "north": 1.0, "east": 0.84, "west": 0.84, "south": 0.72, "down": 0.55}


def mul(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c)


def mix(a, b, t):
    return tuple(int(a[i] + (b[i] - a[i]) * t) for i in range(3))


class Part:
    def __init__(self, name, x, y, z, w, h, d, u, v, rot=None):
        self.name, self.x, self.y, self.z, self.w, self.h, self.d, self.u, self.v, self.rot = name, x, y, z, w, h, d, u, v, rot

    def rect(self, face):
        u, v, w, h, d = self.u, self.v, self.w, self.h, self.d
        return {"west": (u, v + d, d, h), "north": (u + d, v + d, w, h), "east": (u + d + w, v + d, d, h),
                "south": (u + 2 * d + w, v + d, w, h), "up": (u + d, v, w, d), "down": (u + d + w, v, w, d)}[face]


class Machine:
    def __init__(self, name, title, seed, light=7):
        self.name, self.title, self.light = name, title, light
        self.img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
        self.px = self.img.load()
        self.rng = random.Random(seed)
        self.parts = []
        self.cx = self.cy = self.row = 0

    # ---- geometry
    def part(self, name, x, y, z, w, h, d, rot=None):
        W, H = 2 * (w + d), d + h
        if self.cx + W > S:
            self.cx, self.cy, self.row = 0, self.cy + self.row, 0
        assert self.cy + H <= S, self.name + ": texture full at " + name
        p = Part(name, x, y, z, w, h, d, self.cx, self.cy, rot)
        self.cx += W
        self.row = max(self.row, H)
        self.parts.append(p)
        return p

    # ---- paint
    def put(self, r, x, y, c):
        if 0 <= x < r[2] and 0 <= y < r[3]:
            self.px[r[0] + x, r[1] + y] = (max(0, min(255, int(c[0]))), max(0, min(255, int(c[1]))), max(0, min(255, int(c[2]))), 255)

    def clear(self, r, x, y):
        """A see-through pixel (only for a machine with cutout set)."""
        if 0 <= x < r[2] and 0 <= y < r[3]:
            self.px[r[0] + x, r[1] + y] = (0, 0, 0, 0)

    def fill(self, r, c, noise=5):
        for y in range(r[3]):
            for x in range(r[2]):
                n = self.rng.randint(-noise, noise)
                self.put(r, x, y, (c[0] + n, c[1] + n, c[2] + n))

    def bevel(self, r, c, noise=5):
        self.fill(r, c, noise)
        if r[2] < 3 or r[3] < 3:
            return
        for x in range(r[2]):
            self.put(r, x, 0, mul(c, 1.22))
            self.put(r, x, r[3] - 1, mul(c, 0.66))
        for y in range(r[3]):
            self.put(r, 0, y, mul(c, 1.12))
            self.put(r, r[2] - 1, y, mul(c, 0.74))

    def box(self, r, x, y, w, h, c, noise=4):
        for j in range(h):
            for i in range(w):
                n = self.rng.randint(-noise, noise)
                self.put(r, x + i, y + j, (c[0] + n, c[1] + n, c[2] + n))

    def frame(self, r, x, y, w, h, c):
        for i in range(w):
            self.put(r, x + i, y, c)
            self.put(r, x + i, y + h - 1, c)
        for j in range(h):
            self.put(r, x, y + j, c)
            self.put(r, x + w - 1, y + j, c)

    def glass(self, r, x, y, w, h, tint=(46, 62, 92)):
        for j in range(h):
            for i in range(w):
                c = mix(mul(tint, 0.7), mul(tint, 1.25), j / max(1, h - 1))
                if (i + j) % 7 == 2 or (i + j) % 7 == 3 and j < h // 2:
                    c = mix(c, (210, 230, 255), 0.35)
                self.put(r, x + i, y + j, c)

    def stamp(self, r, x, y, rows, pal):
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch in pal:
                    self.put(r, x + i, y + j, pal[ch])

    def stamp_mid(self, r, rows, pal, dy=0):
        self.stamp(r, (r[2] - len(rows[0])) // 2, (r[3] - len(rows)) // 2 + dy, rows, pal)

    def skin(self, p, c, noise=5, faces=("up", "north", "east", "west", "south", "down")):
        for f in faces:
            self.bevel(p.rect(f), mul(c, SHADE[f]), noise)

    def rivets(self, r, c, inset=1):
        for x, y in ((inset, inset), (r[2] - 1 - inset, inset), (inset, r[3] - 1 - inset), (r[2] - 1 - inset, r[3] - 1 - inset)):
            self.put(r, x, y, c)

    def vents(self, r, x, y, w, rows, c):
        for j in range(rows):
            for i in range(w):
                self.put(r, x + i, y + 2 * j, c)

    def bottles(self, r, x, y, w, h, colours, cap=(232, 232, 226)):
        """Shelves of little bottles inside a window."""
        shelf = 4
        for row, yy in enumerate(range(y + 1, y + h - 2, shelf)):
            for k, xx in enumerate(range(x + 1, x + w - 1, 3)):
                c = colours[(row + k) % len(colours)]
                self.put(r, xx, yy, cap)
                self.box(r, xx, yy + 1, 2, 2, c, 3)
                self.put(r, xx + 1, yy, mul(c, 0.7))
            for i in range(w):
                self.put(r, x + i, yy + 3, (26, 28, 36))

    # ---- output
    # 0.109.0: each face is copied into its own cell of the saved texture with a border of PAD pixels that repeat its
    # edge. Painted as one tight net, a face sat against its neighbours and against empty (black) pixels, and seen from
    # a distance the game's smaller copies of the texture (mipmaps) blended those into its edges: the seams shimmered.
    PAD = 8

    def packed(self):
        """The saved texture, its size and where each face went: {(part index, face): (u, v, w, h)}."""
        if getattr(self, "_packed", None):
            return self._packed
        P = self.PAD
        cells = [(i, f, p.rect(f)) for i, p in enumerate(self.parts) for f in SHADE]
        order = sorted(cells, key=lambda c: -(max(1, c[2][3]) + 2 * P))
        for size in (128, 256, 512, 1024):
            at, x, y, row, ok = {}, 0, 0, 0, True
            for i, f, r in order:
                w, h = max(1, r[2]) + 2 * P, max(1, r[3]) + 2 * P
                if x + w > size:
                    x, y, row = 0, y + row, 0
                if y + h > size or w > size:
                    ok = False
                    break
                at[(i, f)] = (x + P, y + P, r[2], r[3])
                x += w
                row = max(row, h)
            if ok:
                break
        img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
        out = img.load()
        for i, f, r in cells:
            u, v, w, h = at[(i, f)]
            sw, sh = max(1, r[2]), max(1, r[3])
            for yy in range(-P, sh + P):
                for xx in range(-P, sw + P):
                    sx = r[0] + min(max(xx, 0), sw - 1)
                    sy = r[1] + min(max(yy, 0), sh - 1)
                    if 0 <= sx < S and 0 <= sy < S:
                        out[u + xx, v + yy] = self.px[sx, sy]
        self._packed = (img, size, at)
        return self._packed

    def model(self):
        els = []
        img, size, at = self.packed()
        k = 16.0 / size
        for i, p in enumerate(self.parts):
            faces = {}
            for f in SHADE:
                r = at[(i, f)]
                faces[f] = {"uv": [round(r[0] * k, 4), round(r[1] * k, 4), round((r[0] + r[2]) * k, 4), round((r[1] + r[3]) * k, 4)], "texture": "#t"}
            el = {"name": p.name, "from": [p.x, p.y, p.z], "to": [p.x + p.w, p.y + p.h, p.z + p.d], "faces": faces}
            if p.rot:
                el["rotation"] = {"origin": p.rot[0], "axis": p.rot[1], "angle": p.rot[2]}
            els.append(el)
        tall = max(p.y + p.h for p in self.parts) > 16
        gui = 0.36 if tall else 0.6
        extra = {"render_type": "minecraft:cutout"} if getattr(self, "cutout", False) else {}
        return {"credit": "Nightblock - made with devtools/machines/make_machines.py", "ambientocclusion": False, **extra,
                "textures": {"t": "nightblock:block/" + self.name, "particle": "nightblock:block/" + self.name},
                "elements": els,
                "display": {"gui": {"rotation": [30, 45, 0], "translation": [0, -3.2 if tall else 0, 0], "scale": [gui, gui, gui]},
                            "ground": {"translation": [0, 3, 0], "scale": [0.25, 0.25, 0.25]},
                            "fixed": {"rotation": [0, 180, 0], "scale": [0.4, 0.4, 0.4]},
                            "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.3, 0.3, 0.3]},
                            "firstperson_righthand": {"rotation": [0, 135, 0], "scale": [0.3, 0.3, 0.3]}}}

    def save(self):
        os.makedirs(os.path.join(OUT, "models", "block"), exist_ok=True)
        os.makedirs(os.path.join(OUT, "textures", "block"), exist_ok=True)
        tex = os.path.join(OUT, "textures", "block", self.name + ".png")
        self._packed = None
        img, size, at = self.packed()
        img.save(tex)
        with open(os.path.join(OUT, "models", "block", self.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(self.model(), f, indent=1)
        return {"name": self.name, "title": self.title, "texture": tex.replace("\\", "/"), "size": size, "light": self.light,
                "parts": [{"name": p.name, "from": [p.x, p.y, p.z], "to": [p.x + p.w, p.y + p.h, p.z + p.d],
                           "rot": p.rot, "faces": {f: list(at[(i, f)]) for f in SHADE}} for i, p in enumerate(self.parts)]}


# ---------------------------------------------------------------- emblems (7 pixels square unless noted)
HEART = [".##.##.", "#o#####", "#######", "#######", ".#####.", "..###..", "...#..."]
SHIELD = ["#######", "#ooo###", "#o#####", "#######", ".#####.", "..###..", "...#..."]
CROSS = ["...#...", ".#####.", ".#...#.", "##.o.##", ".#...#.", ".#####.", "...#..."]
BOLT = ["....##.", "...##..", "..##...", ".#####.", "...##..", "..##...", ".##...."]
GEM = ["..###..", ".#o###.", "#o#####", "#######", ".#####.", "..###..", "...#..."]
WINGS = ["#..o..#", "##.#.##", "#######", ".#####.", "..###..", "...#...", "...#..."]
CHEVRON = ["...#...", "..###..", ".##.##.", "##.#.##", "..###..", ".##.##.", "##...##"]
HAND = [".#.#.#.", ".#.#.#.", ".#####.", "######.", ".#####.", "..####.", "..###.."]
QUESTION = [".####.", "##..##", "....##", "...##.", "..##..", "......", "..##.."]

DARK = (30, 30, 38)
STEEL = (118, 124, 134)


def emblem_pal(c):
    return {"#": c, "o": mix(c, (255, 255, 255), 0.6)}


# ---------------------------------------------------------------- chassis: cabinet with a marquee (Vigor, Deadeye)
def cabinet(name, title, seed, body, trim, glow, emblem, drinks, target=False):
    m = Machine(name, title, seed)
    plinth = m.part("plinth", 1, 0, 3, 14, 2, 11)
    bh = 20 if target else 23
    cab = m.part("body", 1, 2, 3, 14, bh, 11)
    m.skin(plinth, DARK)
    m.skin(cab, body)
    f = cab.rect("north")
    # window with shelves of bottles (viewer's left), buttons and coin slot (viewer's right)
    m.frame(f, 1, 1, 9, bh - 10, mul(trim, 0.8))
    m.glass(f, 2, 2, 7, bh - 12)
    m.bottles(f, 2, 2, 7, bh - 12, drinks)
    for j, c in enumerate(drinks + [trim]):
        m.box(f, 11, 2 + 2 * j, 2, 1, c, 2)
    m.box(f, 11, 10, 2, 3, DARK, 2)
    m.put(f, 11, 11, (220, 200, 90)); m.put(f, 12, 11, (220, 200, 90))
    # delivery hatch
    m.box(f, 2, bh - 7, 8, 4, (18, 18, 24), 2)
    m.frame(f, 1, bh - 8, 10, 6, mul(trim, 0.8))
    m.vents(f, 11, bh - 7, 2, 3, mul(body, 0.55))
    for face in ("east", "west"):
        r = cab.rect(face)
        m.box(r, 2, 3, r[2] - 4, 2, mul(trim, SHADE[face]), 3)
        m.stamp(r, (r[2] - 7) // 2, 8, emblem, emblem_pal(mul(trim, SHADE[face])))
        m.vents(r, 2, bh - 5, r[2] - 4, 2, mul(body, 0.5))
    m.vents(cab.rect("south"), 3, 4, 8, 6, mul(body, 0.45))
    tray = m.part("tray", 6, 5, 2, 8, 2, 1)
    m.skin(tray, trim)
    coin = m.part("coin", 2, 8, 2, 3, 8, 1)
    m.skin(coin, STEEL)
    cf = coin.rect("north")
    m.box(cf, 1, 1, 1, 3, DARK, 0)
    m.put(cf, 1, 6, glow)
    if target:
        cap = m.part("cap", 1, 22, 3, 14, 2, 11)
        m.skin(cap, trim)
        disc = m.part("target", 4, 24, 7, 8, 8, 2)
        m.skin(disc, mul(trim, 0.9))
        ring = ["..####..", ".#wwww#.", "#wwrrww#", "#wrwwrw#", "#wrwwrw#", "#wwrrww#", ".#wwww#.", "..####.."]
        for face in ("north", "south"):
            m.stamp(disc.rect(face), 0, 0, ring, {"#": mul(body, 0.8 * SHADE[face]), "w": mul((244, 236, 214), SHADE[face]), "r": mul((206, 52, 44), SHADE[face])})
            m.put(disc.rect(face), 0, 0, mul(trim, 0.9)); m.put(disc.rect(face), 7, 0, mul(trim, 0.9))
        scope = m.part("scope", 0, 12, 5, 1, 3, 8)
        m.skin(scope, DARK)
        m.put(scope.rect("north"), 0, 1, glow)
    else:
        sign = m.part("sign", 1, 25, 2, 14, 7, 12)
        m.skin(sign, mul(body, 0.8))
        for face in ("north", "south"):
            r = sign.rect(face)
            m.box(r, 1, 1, 12, 5, mul(DARK, 1.2), 2)
            m.stamp_mid(r, emblem, emblem_pal(glow))
            for x in (1, 2, 11, 12):
                m.box(r, x, 2, 1, 3, trim if x in (1, 12) else glow, 2)
        for face in ("east", "west"):
            r = sign.rect(face)
            m.box(r, 1, 2, r[2] - 2, 3, mul(trim, SHADE[face]), 3)
    return m.save()


# ---------------------------------------------------------------- chassis: armoured locker (Ironskin)
def locker(name, title, seed, body, trim, glow, emblem):
    m = Machine(name, title, seed)
    plinth = m.part("plinth", 1, 0, 3, 14, 2, 11)
    m.skin(plinth, DARK)
    cab = m.part("body", 1, 2, 3, 14, 26, 11)
    m.skin(cab, body, 7)
    f = cab.rect("north")
    for y in (0, 8, 20):
        for x in range(1, 13, 3):
            m.put(f, x, y + 1, mul(body, 0.55))
    m.box(f, 2, 3, 10, 4, (18, 20, 28), 2)          # view slit with three flasks behind bars
    for x in (3, 6, 9):
        m.box(f, x, 4, 2, 2, glow, 6)
    for x in (2, 5, 8, 11):
        m.box(f, x, 3, 1, 4, mul(trim, 0.9), 2)
    m.box(f, 3, 21, 8, 3, (16, 16, 22), 2)          # hatch
    m.frame(f, 2, 20, 10, 5, trim)
    for face in ("east", "west", "south"):
        r = cab.rect(face)
        m.rivets(r, mul(body, 0.5), 1)
        m.box(r, 1, 12, r[2] - 2, 1, mul(trim, SHADE[face]), 2)
    for x in (0, 15):
        plate = m.part("plate", x, 8, 4, 1, 15, 9)
        m.skin(plate, trim, 6)
        for face in ("east", "west"):
            m.rivets(plate.rect(face), STEEL, 1)
    boss = m.part("boss", 4, 9, 2, 8, 9, 1)
    m.skin(boss, mul(body, 1.15))
    bf = boss.rect("north")
    m.frame(bf, 0, 0, 8, 9, trim)
    m.stamp(bf, 0, 1, [" " + r for r in emblem], emblem_pal(glow))
    crest = m.part("crest", 3, 28, 4, 10, 3, 9)
    m.skin(crest, trim)
    m.box(crest.rect("north"), 2, 1, 6, 1, glow, 4)
    lamp = m.part("lamp", 7, 31, 7, 2, 1, 2)
    m.skin(lamp, glow)
    return m.save()


# ---------------------------------------------------------------- chassis: capsule globe on a pedestal (Swift)
def globe(name, title, seed, body, trim, glow, emblem, capsules):
    m = Machine(name, title, seed)
    base = m.part("base", 3, 0, 3, 10, 2, 10)
    m.skin(base, mul(body, 0.7))
    col = m.part("column", 4, 2, 4, 8, 12, 8)
    m.skin(col, body)
    f = col.rect("north")
    m.stamp(f, 0, 1, emblem, emblem_pal(glow))
    m.box(f, 2, 9, 4, 2, (16, 18, 24), 1)
    m.frame(f, 1, 8, 6, 4, trim)
    for face in ("east", "west", "south"):
        r = col.rect(face)
        m.box(r, 1, 2, r[2] - 2, 1, mul(trim, SHADE[face]), 2)
        m.box(r, 1, 9, r[2] - 2, 1, mul(trim, SHADE[face]), 2)
    collar = m.part("collar", 3, 14, 3, 10, 2, 10)
    m.skin(collar, trim)
    ball = m.part("globe", 2, 16, 2, 12, 11, 12)
    for face in ("north", "east", "west", "south"):
        r = ball.rect(face)
        m.glass(r, 0, 0, r[2], r[3], (70, 110, 130))
        for row, y in enumerate(range(r[3] - 3, 3, -2)):   # a heap of capsules, narrower towards the top
            for x in range(1 + row, r[2] - 2 - row, 2):
                if row and m.rng.random() < 0.2:
                    continue
                c = m.rng.choice(capsules)
                m.box(r, x, y, 2, 2, mul(c, SHADE[face]), 4)
                m.put(r, x, y, mix(c, (255, 255, 255), 0.6))
                m.put(r, x + 1, y + 1, mul(c, 0.7 * SHADE[face]))
        m.frame(r, 0, 0, r[2], r[3], mul(trim, 0.9 * SHADE[face]))
    m.glass(ball.rect("up"), 0, 0, 12, 12, (70, 110, 130))
    m.fill(ball.rect("down"), mul(trim, 0.6))
    cap = m.part("cap", 3, 27, 3, 10, 3, 10)
    m.skin(cap, body)
    m.box(cap.rect("north"), 1, 1, 8, 1, glow, 3)
    knob = m.part("knob", 6, 30, 6, 4, 2, 4)
    m.skin(knob, trim)
    return m.save()


# ---------------------------------------------------------------- chassis: prize grabber (Scavenger)
def grabber(name, title, seed, body, trim, glow, emblem):
    m = Machine(name, title, seed)
    cab = m.part("cabinet", 1, 0, 2, 14, 11, 12)
    m.skin(cab, body)
    f = cab.rect("north")
    m.stamp(f, 1, 2, emblem, emblem_pal(glow))
    m.box(f, 9, 3, 4, 5, (16, 18, 22), 1)            # prize door
    m.frame(f, 8, 2, 6, 7, trim)
    for face in ("east", "west", "south"):
        r = cab.rect(face)
        m.box(r, 1, 1, r[2] - 2, 1, mul(trim, SHADE[face]), 2)
        m.vents(r, 2, 5, r[2] - 4, 2, mul(body, 0.5))
    ledge = m.part("ledge", 2, 9, 0, 12, 2, 2)
    m.skin(ledge, trim)
    up = ledge.rect("up")
    m.put(up, 3, 0, (200, 40, 40)); m.put(up, 8, 0, glow); m.put(up, 10, 0, (240, 240, 240))
    stick = m.part("stick", 10, 11, 0, 1, 2, 1)
    m.skin(stick, (200, 40, 40))
    tank = m.part("glass", 2, 11, 3, 12, 14, 10)
    for face in ("north", "east", "west", "south"):
        r = tank.rect(face)
        m.glass(r, 0, 0, r[2], r[3], (50, 84, 70))
        for _ in range(22):                            # emerald heap
            x = m.rng.randrange(1, r[2] - 2)
            y = r[3] - 3 - int(abs(m.rng.gauss(0, 1.8)))
            c = m.rng.choice([(60, 210, 110), (40, 170, 90), (110, 240, 150), (240, 200, 70)])
            m.box(r, x, y, 2, 2, mul(c, SHADE[face]), 3)
            m.put(r, x, y, (220, 255, 230))
        if face == "north":                            # the claw
            m.box(r, 5, 0, 2, 5, STEEL, 2)
            m.stamp(r, 3, 5, ["#....#", "#....#", ".#..#."], {"#": STEEL})
        m.frame(r, 0, 0, r[2], r[3], mul(trim, SHADE[face]))
    m.fill(tank.rect("up"), mul(trim, 0.6)); m.fill(tank.rect("down"), mul(trim, 0.6))
    roof = m.part("roof", 1, 25, 2, 14, 4, 12)
    m.skin(roof, body)
    for face in ("north", "east", "west", "south"):
        r = roof.rect(face)
        for x in range(1, r[2] - 1, 2):
            m.put(r, x, 2, glow if (x // 2) % 2 else trim)
    sign = m.part("sign", 4, 29, 5, 8, 3, 6)
    m.skin(sign, trim)
    m.stamp(sign.rect("north"), 2, 0, ["#.#.", "####", ".#.#"], {"#": mul(body, 0.7)})
    return m.save()


# ---------------------------------------------------------------- chassis: glass dome on a pedestal (Second Wind)
def dome(name, title, seed, body, trim, glow, emblem):
    m = Machine(name, title, seed)
    base = m.part("base", 2, 0, 2, 12, 3, 12)
    m.skin(base, trim)
    ped = m.part("pedestal", 3, 3, 3, 10, 9, 10)
    m.skin(ped, body)
    for face in ("north", "east", "west", "south"):
        r = ped.rect(face)
        m.stamp(r, (r[2] - 7) // 2, 1, emblem, emblem_pal(mul(trim, SHADE[face])))
    rim = m.part("rim", 2, 12, 2, 12, 2, 12)
    m.skin(rim, trim)
    bell = m.part("dome", 3, 14, 3, 10, 13, 10)
    flame = ["...o...", "..oyo..", "..oyo..", ".oyyyo.", ".oywyo.", "oyywyyo", "oywwwyo", ".oywyo.", "..ooo.."]
    for face in ("north", "east", "west", "south"):
        r = bell.rect(face)
        m.glass(r, 0, 0, r[2], r[3], (96, 92, 70))
        m.stamp(r, (r[2] - 7) // 2, 3, flame, {"o": mul((255, 170, 40), SHADE[face]), "y": mul((255, 226, 120), SHADE[face]), "w": (255, 252, 236)})
        m.frame(r, 0, 0, r[2], r[3], mul(trim, SHADE[face]))
    m.glass(bell.rect("up"), 0, 0, 10, 10, (96, 92, 70))
    m.fill(bell.rect("down"), mul(trim, 0.6))
    cap = m.part("cap", 4, 27, 4, 8, 2, 8)
    m.skin(cap, trim)
    fin = m.part("finial", 7, 29, 7, 2, 3, 2)
    m.skin(fin, glow)
    for x in (0, 13):
        wing = m.part("wing", x, 15, 7, 3, 8, 2)
        m.skin(wing, body)
        for face in ("north", "south"):
            r = wing.rect(face)
            for y in range(1, 7, 2):
                m.box(r, 0, y, 3, 1, mul(trim, SHADE[face]), 2)
    return m.save()


# ---------------------------------------------------------------- chassis: shell-loading press (Quickhands)
def press(name, title, seed, body, trim, glow, emblem):
    """A grimy loading press: racks of shells behind a cracked window, a crank on the side, a hand lit on top."""
    m = Machine(name, title, seed)
    plinth = m.part("plinth", 1, 0, 3, 14, 2, 11)
    m.skin(plinth, DARK)
    cab = m.part("body", 1, 2, 3, 14, 23, 11)
    m.skin(cab, body, 7)
    f = cab.rect("north")
    # window (rows 2..13): three racks of shells, red hulls on brass heads
    m.frame(f, 1, 2, 12, 12, mul(trim, 0.75))
    m.glass(f, 2, 3, 10, 10, (34, 38, 40))
    for row, y in enumerate((4, 8)):
        for x in range(3, 11, 2):
            hull = (150, 30, 28) if (x + row) % 3 else (118, 26, 24)
            m.box(f, x, y, 1, 2, hull, 6)
            m.put(f, x, y + 2, (196, 156, 70))
        for i in range(2, 12):
            m.put(f, i, y + 3, (22, 22, 26))
    m.put(f, 9, 5, (190, 200, 196)); m.put(f, 10, 6, (190, 200, 196))   # a crack across the glass
    # loading tray and the slot the shells come out of
    m.box(f, 2, 16, 10, 3, (14, 14, 18), 2)
    m.frame(f, 1, 15, 12, 5, trim)
    m.put(f, 6, 17, glow); m.put(f, 7, 17, glow)
    # grime: rust running down from the window and the slot
    for x, y0, n in ((2, 14, 6), (5, 14, 3), (11, 14, 7), (4, 20, 3), (9, 20, 2)):
        for j in range(n):
            m.put(f, x, y0 + j, mix(mul(body, 0.7), (92, 46, 30), 0.55 - 0.06 * j))
    for face in ("west", "south"):
        r = cab.rect(face)
        m.rivets(r, mul(body, 0.5), 1)
        m.vents(r, 2, 4, r[2] - 4, 4, mul(body, 0.5))
    er = cab.rect("east")
    m.rivets(er, mul(body, 0.5), 1)
    m.box(er, 3, 8, 5, 5, mul(trim, 0.7 * SHADE["east"]), 3)       # the crank's plate
    axle = m.part("axle", 15, 12, 7, 1, 1, 2)
    m.skin(axle, STEEL)
    arm = m.part("arm", 16, 9, 7, 1, 7, 1)
    m.skin(arm, mul(trim, 0.9), 6)
    knob = m.part("knob", 16, 8, 6, 2, 2, 2)
    m.skin(knob, (40, 30, 26))
    tray = m.part("tray", 3, 3, 2, 10, 1, 1)
    m.skin(tray, trim)
    sign = m.part("sign", 1, 25, 2, 14, 7, 12)
    m.skin(sign, mul(body, 0.8))
    for face in ("north", "south"):
        r = sign.rect(face)
        m.box(r, 1, 1, 12, 5, mul(DARK, 1.1), 2)
        m.stamp_mid(r, emblem, emblem_pal(glow))
        for x in (1, 12):
            m.box(r, x, 2, 1, 3, trim, 2)
    for face in ("east", "west"):
        r = sign.rect(face)
        m.box(r, 1, 2, r[2] - 2, 3, mul(trim, SHADE[face]), 3)
    return m.save()


# ---------------------------------------------------------------- the weapon upgrade machine
def amplifier(name, title, seed, body, trim, glow, glow2):
    m = Machine(name, title, seed, light=10)
    base = m.part("base", 0, 0, 1, 16, 9, 14)
    m.skin(base, body, 6)
    f = base.rect("north")
    m.box(f, 3, 1, 10, 3, (12, 10, 18), 1)           # the slot the weapon goes into
    m.frame(f, 2, 0, 12, 5, trim)
    m.box(f, 4, 2, 8, 1, glow, 10)
    for face in ("east", "west", "south"):
        r = base.rect(face)
        m.vents(r, 2, 2, r[2] - 4, 3, mul(body, 0.45))
        m.rivets(r, mul(trim, 1.6))
    tray = m.part("tray", 3, 3, 0, 10, 1, 1)
    m.skin(tray, STEEL)
    for x in (0, 13):
        py = m.part("pylon", x, 9, 3, 3, 17, 10)
        m.skin(py, trim, 5)
        for face in ("north", "east", "west", "south"):
            r = py.rect(face)
            for y in range(2, 15, 3):
                m.box(r, 1, y, max(1, r[2] - 2), 1, mul(glow if (y // 3) % 2 else glow2, SHADE[face]), 8)
    core = m.part("core", 4, 9, 4, 8, 15, 8)
    for face in SHADE:
        r = core.rect(face)
        for y in range(r[3]):
            for x in range(r[2]):
                t = (m.rng.random() + ((x * 3 + y * 2) % 9) / 9.0) / 2
                c = mix(glow, glow2, t)
                if m.rng.random() < 0.12:
                    c = (255, 255, 255)
                m.put(r, x, y, c)
        m.frame(r, 0, 0, r[2], r[3], mul(trim, 1.5))
    hood = m.part("hood", 0, 24, 2, 16, 5, 12)
    m.skin(hood, body, 6)
    hf = hood.rect("north")
    m.box(hf, 2, 1, 12, 3, (14, 12, 22), 1)
    m.stamp(hf, 5, 0, [r[:6] for r in CHEVRON[:5]], emblem_pal(glow))
    for x in (2, 13):
        m.put(hf, x, 2, glow2)
    for x in (4, 10):
        coil = m.part("coil", x, 29, 6, 2, 3, 4)
        m.skin(coil, STEEL)
        m.box(coil.rect("up"), 0, 1, 2, 2, glow, 6)
    return m.save()


# ---------------------------------------------------------------- the mystery box, shut and open
def mystery(name, title, seed, opened):
    m = Machine(name, title, seed, light=12 if opened else 4)
    wood, band, glow = (74, 52, 38), (214, 170, 60), (120, 230, 255)
    body = m.part("body", 1, 0, 3, 14, 8, 10)
    m.skin(body, wood, 8)
    for face in ("north", "east", "west", "south"):
        r = body.rect(face)
        for y in (2, 5):
            for x in range(r[2]):
                m.put(r, x, y, mul(wood, 0.62 * SHADE[face]))
        for x in (0, 1, r[2] - 2, r[2] - 1):
            m.box(r, x, 0, 1, r[3], mul(band, SHADE[face] * (0.8 if x in (1, r[2] - 2) else 1.0)), 4)
        if face in ("north", "south"):
            m.stamp_mid(r, QUESTION, {"#": mul(band, 1.1 * SHADE[face])}, 1 if face == "north" and not opened else 0)
        else:
            m.stamp_mid(r, [".#.", "###", ".#."], {"#": mul(glow, SHADE[face])})
    top = body.rect("up")
    if opened:
        m.box(top, 1, 1, 12, 8, (10, 14, 22), 1)
        # A quarter of a pixel proud of the box top (0.109.0): level with it, the two fought and flickered.
        light = m.part("light", 2, 7.25, 4, 12, 1, 8)
        for face in SHADE:
            r = light.rect(face)
            for y in range(r[3]):
                for x in range(r[2]):
                    m.put(r, x, y, mix(glow, (255, 255, 255), m.rng.random() * 0.8))
        m.stamp_mid(light.rect("up"), [row[::-1] for row in QUESTION[::-1]], {"#": (255, 255, 255)})
    lid = m.part("lid", 1, 8, 3, 14, 3, 10, rot=([8, 8, 13], "x", 45) if opened else None)
    m.skin(lid, mul(wood, 1.1), 8)
    for face in SHADE:
        r = lid.rect(face)
        for x in (0, 1, r[2] - 2, r[2] - 1):
            m.box(r, x, 0, 1, r[3], mul(band, SHADE[face]), 4)
    m.stamp_mid(lid.rect("up"), [row[::-1] for row in QUESTION[::-1]], {"#": band})
    if opened:
        m.box(lid.rect("down"), 2, 1, 10, 8, mul(glow, 0.5), 10)
    else:
        latch = m.part("latch", 7, 7, 2, 2, 2, 1)
        m.skin(latch, band)
        m.put(latch.rect("north"), 0, 0, glow); m.put(latch.rect("north"), 1, 0, glow)
    for x, z in ((1, 3), (13, 3), (1, 11), (13, 11)):
        pass                                           # sits flat: no feet, so it reads as a crate from above
    return m.save()


# ---------------------------------------------------------------- gun boards: a chalk outline of a weapon type
GUNS = {
    "pistol": ["..............", ".###########..", ".############.", ".###########..", ".####.##......", ".###..#.......", ".###..........", ".###.........."],
    "smg": ["..............", "...########...", "##############", "##.#########..", "#..##..##.....", "...##..##.....", ".......##.....", ".......##....."],
    "shotgun": ["..............", "..............", "...###########", "##############", "####..####....", "###...........", "##............", ".............."],
    "rifle": ["............#.", "...###########", "##############", "####.###.##...", "###..##.......", "##...###......", "......###.....", ".............."],
    "sniper": ["....######....", ".....#..#.....", "...###########", "###########...", "####.##....#..", "###..#....#.#.", "##............", ".............."],
    "heavy": [".....###......", "...###########", "##############", "####.######.#.", "###..#####.#.#", "##...#####....", ".....#####....", ".............."],
    "launcher": ["..............", "#.........###.", "##############", "#..#..#...###.", "...#..#.......", "...#..........", "..............", ".............."],
}


def gunboard(name, title, seed, art, wall=False):
    """A board at eye height (0.51.0): the standing one sits on a gun_board_post; the wall one (wall=True) hangs flat
    against the block behind it, with no legs."""
    m = Machine(name, title, seed, light=0)
    wood, slate, chalk = (112, 78, 50), (34, 38, 46), (232, 234, 226)
    z = 14 if wall else 7
    for x in (() if wall else (1, 13)):
        post = m.part("post", x, 0, 7, 2, 4, 2)
        m.skin(post, mul(wood, 0.8), 7)
    board = m.part("board", 0, 4, z, 16, 11, 2)
    m.skin(board, wood, 7)
    for face in ("north", "south"):
        r = board.rect(face)
        m.box(r, 1, 1, 14, 9, mul(slate, SHADE[face] + 0.15), 3)
        rows = art if face == "north" else [row[::-1] for row in art]
        for j, row in enumerate(rows):
            for i, ch in enumerate(row):
                if ch == "#":
                    n = m.rng.randint(-14, 6)
                    m.put(r, 1 + i, 1 + j, (chalk[0] + n, chalk[1] + n, chalk[2] + n))
        for x in (2, 4, 6):                              # a chalk scribble where the price would be
            m.put(r, x if face == "north" else 15 - x, 9, mul(chalk, 0.75))
    ledge = m.part("ledge", 2, 4, z - 1, 12, 1, 1)
    m.skin(ledge, mul(wood, 1.15), 6)
    m.box(ledge.rect("up"), 2, 0, 3, 1, (240, 240, 236), 2)      # a stick of chalk
    return m.save()


def gunboard_post():
    """The legs under a standing gun board (0.51.0): two tall posts and a brace, so the board above is at eye height."""
    m = Machine("gun_board_post", "Gun board post", 39, light=0)
    wood = (112, 78, 50)
    for x in (1, 13):
        m.skin(m.part("post", x, 0, 7, 2, 16, 2), mul(wood, 0.8), 7)
    m.skin(m.part("brace", 3, 6, 7, 10, 2, 2), mul(wood, 0.9), 7)
    return m.save()


# ---------------------------------------------------------------- relic stands: one per permanent (shard) upgrade
STAR = ["...#...", "...#...", "#######", ".#####.", "..###..", ".##.##.", ".#...#."]
STONE = (62, 64, 76)
GOLD = (240, 204, 84)
IRON = (196, 200, 208)


def gem(m, p, c):
    for f in SHADE:
        r = p.rect(f)
        for y in range(r[3]):
            for x in range(r[2]):
                t = ((x + y) % 5) / 5.0
                m.put(r, x, y, mul(mix(mul(c, 0.72), mix(c, (255, 255, 255), 0.5), t), SHADE[f]))
        if r[2] >= 3 and r[3] >= 3:
            m.frame(r, 0, 0, r[2], r[3], mul(c, 0.6 * SHADE[f]))


def top_fortune(m, accent, glow):
    for x, y, z, w, h, d in ((6, 15, 6, 4, 11, 4), (10, 15, 8, 3, 6, 3), (3, 15, 8, 3, 5, 3), (7, 15, 10, 3, 4, 3), (8, 15, 3, 3, 7, 3)):
        gem(m, m.part("crystal", x, y, z, w, h, d), (60, 210, 110))


def top_vitality(m, accent, glow):
    m.skin(m.part("stand", 7, 15, 7, 2, 1, 2), mul(GOLD, 0.6))
    apple = m.part("apple", 5, 16, 5, 6, 6, 6)
    m.skin(apple, (244, 190, 56), 6)
    for f in ("north", "east", "west", "south"):
        r = apple.rect(f)
        m.box(r, 1, 1, 2, 2, mul((255, 240, 170), SHADE[f]), 3)
        m.put(r, 0, 0, mul(GOLD, 0.6)); m.put(r, 5, 0, mul(GOLD, 0.6)); m.put(r, 0, 5, mul(GOLD, 0.5)); m.put(r, 5, 5, mul(GOLD, 0.5))
    m.skin(m.part("stem", 7, 22, 7, 2, 2, 2), (96, 64, 40))
    m.skin(m.part("leaf", 9, 23, 7, 3, 1, 2), (80, 180, 70))


def top_second_wind(m, accent, glow):
    body = m.part("figure", 6, 15, 6, 4, 8, 4)
    m.skin(body, (236, 226, 196))
    m.box(body.rect("north"), 1, 2, 2, 3, GOLD, 3)
    head = m.part("head", 5, 23, 5, 6, 5, 6)
    m.skin(head, GOLD)
    f = head.rect("north")
    m.put(f, 1, 2, DARK); m.put(f, 4, 2, DARK); m.box(f, 2, 3, 2, 1, mul(GOLD, 0.6), 0)
    for x in (1, 10):
        wing = m.part("wing", x, 18, 7, 5, 7, 2)
        m.skin(wing, (246, 246, 240))
        for face in ("north", "south"):
            r = wing.rect(face)
            for y in range(1, 6, 2):
                m.box(r, 0, y, 5, 1, mul((200, 206, 220), SHADE[face]), 2)


def top_head_start(m, accent, glow):
    block = m.part("gift", 4, 15, 4, 8, 8, 8)
    gem(m, block, (56, 200, 104))
    for f in ("north", "east", "west", "south"):
        m.box(block.rect(f), 3, 0, 2, 8, mul(GOLD, SHADE[f]), 4)
    up = block.rect("up")
    m.box(up, 3, 0, 2, 8, GOLD, 4); m.box(up, 0, 3, 8, 2, GOLD, 4)
    m.skin(m.part("bow", 5, 23, 6, 6, 2, 4), GOLD)
    m.skin(m.part("knot", 7, 24, 7, 2, 2, 2), mul(GOLD, 0.75))


def top_provisions(m, accent, glow):
    basket = m.part("basket", 3, 15, 4, 10, 5, 8)
    wick = (150, 104, 58)
    for f in SHADE:
        r = basket.rect(f)
        for y in range(r[3]):
            for x in range(r[2]):
                m.put(r, x, y, mul(wick, SHADE[f] * (1.12 if (x + y) % 2 else 0.82)))
    m.box(basket.rect("up"), 1, 1, 8, 6, (60, 40, 26), 3)
    loaf = m.part("loaf", 4, 20, 5, 8, 3, 4)
    m.skin(loaf, (206, 146, 74), 6)
    for x in (1, 3, 5):
        m.box(loaf.rect("up"), x, 1, 1, 2, (240, 210, 150), 2)
    torch = m.part("torch", 11, 20, 9, 2, 7, 2)
    m.skin(torch, (104, 72, 44))
    for f in ("north", "east", "west", "south", "up"):
        r = torch.rect(f)
        m.box(r, 0, 0, 2, 2, (255, 214, 90), 8)
        m.put(r, 0, 0, (255, 250, 220))


def top_armorer(m, accent, glow):
    m.skin(m.part("post", 7, 15, 7, 2, 4, 2), (104, 72, 44))
    torso = m.part("plate", 4, 19, 6, 8, 8, 4)
    m.skin(torso, IRON, 6)
    for face in ("north", "south"):
        r = torso.rect(face)
        m.box(r, 3, 0, 2, 2, mul(DARK, 1.4), 0)                 # neck
        m.box(r, 1, 6, 6, 1, mul(accent, 0.7 * SHADE[face]), 3)
        m.box(r, 3, 2, 2, 4, mul(IRON, 1.15 * SHADE[face]), 3)
    for x in (2, 12):
        m.skin(m.part("shoulder", x, 24, 6, 2, 3, 4), mul(IRON, 0.85), 6)
    helm = m.part("helm", 5, 27, 5, 6, 5, 6)
    m.skin(helm, IRON, 6)
    f = helm.rect("north")
    m.box(f, 1, 2, 4, 1, DARK, 0); m.box(f, 2, 3, 2, 2, DARK, 0)


def top_lucky(m, accent, glow):
    m.skin(m.part("stem", 7, 15, 7, 2, 5, 2), (50, 120, 50))
    leaf = (86, 190, 70)
    for x, y in ((3, 20), (8, 20), (3, 25), (8, 25)):
        p = m.part("leaf", x, y, 7, 5, 5, 2)
        m.skin(p, leaf, 6)
        for face in ("north", "south"):
            r = p.rect(face)
            m.box(r, 1, 1, 3, 3, mul((140, 232, 110), SHADE[face]), 4)
            m.put(r, 2, 2, mul((220, 255, 200), SHADE[face]))
    m.skin(m.part("heart", 7, 24, 6, 2, 2, 4), GOLD)


def relic(name, title, seed, accent, glow, topper):
    m = Machine(name, title, seed, light=6)
    base = m.part("base", 1, 0, 1, 14, 3, 14)
    m.skin(base, mul(STONE, 0.8), 7)
    col = m.part("column", 3, 3, 3, 10, 10, 10)
    m.skin(col, STONE, 7)
    for face in ("north", "east", "west", "south"):
        r = col.rect(face)
        m.frame(r, 0, 0, 10, 10, mul(accent, 0.85 * SHADE[face]))
        m.stamp(r, 1, 1, [" " + row for row in STAR], emblem_pal(mul(GOLD, SHADE[face])))
        m.box(r, 2, 8, 6, 1, mul(glow, SHADE[face]), 6)
    cap = m.part("cap", 2, 13, 2, 12, 2, 12)
    m.skin(cap, accent)
    m.box(cap.rect("up"), 2, 2, 8, 8, mul(STONE, 0.7), 5)
    topper(m, accent, glow)
    return m.save()


# ---------------------------------------------------------------- gun workshops: one per kind of gun upgrade
def planks(m, r, c, shade, every=3):
    for y in range(r[3]):
        for x in range(r[2]):
            k = 0.62 if y % every == every - 1 else 1.0
            n = m.rng.randint(-5, 5)
            m.put(r, x, y, tuple(v * k * shade + n for v in c))


def bricks(m, r, c, shade):
    for y in range(r[3]):
        for x in range(r[2]):
            mortar = y % 3 == 2 or (x + (3 if (y // 3) % 2 else 0)) % 6 == 5
            n = m.rng.randint(-6, 6)
            m.put(r, x, y, tuple(v * (0.58 if mortar else 1.0) * shade + n for v in c))


def bullets(m, r, x, y, n, c):
    for i in range(n):
        m.box(r, x + 3 * i, y + 1, 2, 4, c, 3)
        m.put(r, x + 3 * i, y, mul(c, 0.8)); m.put(r, x + 3 * i + 1, y, mul(c, 0.8))


def stockpile(name, title, seed):
    m = Machine(name, title, seed, light=3)
    olive, cream, brass = (92, 106, 62), (224, 216, 180), (216, 172, 70)
    crate = m.part("crate", 1, 0, 2, 14, 10, 12)
    for f in SHADE:
        planks(m, crate.rect(f), olive, SHADE[f])
        m.rivets(crate.rect(f), mul(DARK, 1.2), 0)
    bullets(m, crate.rect("north"), 3, 2, 3, cream)
    top = m.part("crate_top", 3, 10, 3, 10, 8, 10)
    for f in SHADE:
        planks(m, top.rect(f), mul(olive, 1.14), SHADE[f])
    bullets(m, top.rect("north"), 2, 1, 2, cream)
    m.box(top.rect("up"), 1, 1, 8, 8, (30, 34, 26), 3)
    for x, z in ((4, 4), (7, 4), (10, 4), (5, 8), (9, 8)):
        shell = m.part("shell", x, 18, z, 2, 6, 2)
        m.skin(shell, brass, 5)
        for f in ("north", "east", "west", "south", "up"):
            m.box(shell.rect(f), 0, 0, 2, 2, mul((150, 152, 162), SHADE[f]), 4)
        for f in ("north", "east", "west", "south"):
            m.box(shell.rect(f), 0, 5, 2, 1, mul(brass, 0.6 * SHADE[f]), 2)
    belt = m.part("belt", 0, 6, 5, 1, 9, 6)
    m.skin(belt, DARK)
    for y in range(1, 8, 2):
        m.box(belt.rect("west"), 1, y, 4, 1, brass, 4)
    m.skin(m.part("lamp", 13, 10, 5, 2, 2, 2), (150, 255, 170))
    return m.save()


def ember(name, title, seed):
    m = Machine(name, title, seed, light=11)
    brick, iron = (128, 66, 52), (60, 60, 70)
    body = m.part("furnace", 1, 0, 2, 14, 12, 12)
    for f in SHADE:
        bricks(m, body.rect(f), brick, SHADE[f])
    f = body.rect("north")
    for y in range(7):                                        # the fire mouth
        for x in range(8):
            c = mix((255, 244, 170), (236, 84, 30), 1 - y / 6.0)
            if m.rng.random() < 0.15:
                c = (255, 255, 230)
            m.put(f, 3 + x, 3 + y, c)
    m.frame(f, 2, 2, 10, 9, iron)
    for x in (5, 8):
        m.box(f, x, 3, 1, 7, iron, 2)
    hood = m.part("hood", 0, 12, 1, 16, 3, 14)
    m.skin(hood, iron, 6)
    chimney = m.part("chimney", 9, 15, 8, 5, 13, 5)
    for face in SHADE:
        bricks(m, chimney.rect(face), mul(brick, 0.85), SHADE[face])
    rim = m.part("rim", 8, 28, 7, 7, 2, 7)
    m.skin(rim, iron)
    m.box(rim.rect("up"), 1, 1, 5, 5, (255, 150, 50), 16)
    m.skin(m.part("anvil_foot", 3, 15, 4, 4, 2, 4), mul(iron, 0.8))
    m.skin(m.part("anvil", 1, 17, 3, 8, 3, 5), mul(iron, 1.5), 6)
    blade = m.part("blade", 2, 20, 5, 6, 1, 1)
    for face in SHADE:
        r = blade.rect(face)
        for x in range(r[2]):
            for y in range(r[3]):
                m.put(r, x, y, mix((255, 240, 160), (240, 96, 40), x / max(1, r[2] - 1)))
    return m.save()


def tempest(name, title, seed):
    m = Machine(name, title, seed, light=12)
    metal, copper, glow = (50, 54, 70), (196, 114, 62), (120, 232, 255)
    base = m.part("base", 2, 0, 2, 12, 5, 12)
    m.skin(base, metal, 6)
    for f in ("north", "east", "west", "south"):
        r = base.rect(f)
        m.box(r, 2, 2, r[2] - 4, 1, mul(glow, SHADE[f]), 8)
        m.rivets(r, mul(metal, 1.7))
    coil = m.part("coil", 6, 5, 6, 4, 19, 4)
    for f in SHADE:
        r = coil.rect(f)
        for y in range(r[3]):
            for x in range(r[2]):
                m.put(r, x, y, mul(copper, SHADE[f] * (1.18 if y % 2 else 0.74)))
    for x, y, w in ((3, 9, 10), (4, 15, 8), (5, 20, 6)):
        ring = m.part("ring", x, y, x, w, 2, w)
        m.skin(ring, STEEL, 6)
        for f in ("north", "east", "west", "south"):
            r = ring.rect(f)
            for i in range(1, r[2] - 1, 2):
                m.put(r, i, 0, mul(glow, SHADE[f]))
    orb = m.part("orb", 5, 24, 5, 6, 6, 6)
    for f in SHADE:
        r = orb.rect(f)
        for y in range(r[3]):
            for x in range(r[2]):
                c = mix(glow, (255, 255, 255), m.rng.random())
                if m.rng.random() < 0.1:
                    c = (255, 240, 120)
                m.put(r, x, y, c)
        m.frame(r, 0, 0, r[2], r[3], mul(glow, 0.7))
    for x, z in ((2, 2), (13, 2), (2, 13), (13, 13)):
        rod = m.part("rod", x, 5, z, 1, 12, 1)
        m.skin(rod, STEEL)
        for f in ("north", "east", "west", "south", "up"):
            m.put(rod.rect(f), 0, 0, glow)
    return m.save()


def wonder_engine(name, title, seed):
    """The Eclipse Nexus (Eclipse weapons, 0.140.0): a black basalt plinth carved with the moon's phases, a tray lit by a
    thin shaft of moonlight, and over it a floating blood moon - a lunar eclipse, the Earth's shadow across the moon."""
    m = Machine(name, title, seed, light=13)
    basalt, rim, silver = (30, 30, 40), (48, 48, 62), (190, 198, 214)
    moon, corona, flare = (226, 230, 238), (246, 238, 214), (255, 206, 140)
    night = (8, 8, 14)
    base = m.part("base", 1, 0, 1, 14, 3, 14)
    m.skin(base, basalt, 4)
    for f in ("north", "east", "west", "south"):                 # a silver lip, and the moon's phases carved round it
        r = base.rect(f)
        m.box(r, 0, 0, r[2], 1, mul(silver, SHADE[f] * 0.8), 5)
        phases = [(0, 0, 0), (1, 0, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1), (0, 0, 1)]
        for k, ph in enumerate(phases):
            x0 = 1 + k * 2
            if x0 + 1 >= r[2]:
                break
            for i, lit in enumerate(ph[:2]):
                m.put(r, x0 + i, 2, mul(moon, SHADE[f] * 0.9) if (lit or ph[2]) and (k % 3 != 0 or i) else mul(rim, SHADE[f]))
    step = m.part("step", 3, 3, 3, 10, 3, 10)
    m.skin(step, rim, 4)
    for f in ("north", "east", "west", "south"):
        r = step.rect(f)
        m.box(r, 0, 0, r[2], 1, mul(silver, SHADE[f] * 0.6), 4)
    column = m.part("column", 5, 6, 5, 6, 8, 6)
    m.skin(column, basalt, 3)
    for f in ("north", "east", "west", "south"):                 # a slit of cold light up each side
        r = column.rect(f)
        for y in range(1, r[3] - 1):
            c = mix(moon, (150, 170, 220), y / r[3])
            m.put(r, 2, y, mul(c, SHADE[f]))
            m.put(r, 3, y, mul(c, SHADE[f] * 0.85))
        m.frame(r, 0, 0, r[2], r[3], mul(rim, SHADE[f]))
    tray = m.part("tray", 2, 14, 3, 12, 2, 10)
    m.skin(tray, rim, 4)
    for f in ("north", "east", "west", "south"):
        r = tray.rect(f)
        m.box(r, 0, 0, r[2], 1, mul(silver, SHADE[f]), 5)
    r = tray.rect("up")
    m.box(r, 1, 1, r[2] - 2, r[3] - 2, night, 2)                 # where the gun lies, in a pool of moonlight
    for y in range(3, 7):
        for x in range(3, 9):
            m.put(r, x, y, mix(night, (196, 120, 100), 0.55 - 0.12 * abs(y - 4.5) - 0.06 * abs(x - 5.5)))
    shaft = m.part("shaft", 7.5, 16, 7.5, 1, 3, 1)
    for f in SHADE:
        m.fill(shaft.rect(f), (206, 140, 118), 3)
    # a lunar eclipse: the Earth's round shadow over the moon, turning most of it the colour of old copper and blood,
    # with one pale sliver still lit. One round disc (see-through corners, so the model is cut out).
    m.cutout = True
    cx, cy, cz, D = 8, 23, 8, 11
    lit, rust, blood, umbra = (222, 222, 226), (150, 58, 40), (104, 24, 26), (46, 10, 16)
    craters = [(3, 3, 1.3), (7, 4, 1.0), (5, 7, 1.6), (8, 8, 0.9), (2, 6, 0.8), (6, 2, 0.7)]
    def moon_at(x, y):
        c = (D - 1) / 2
        r = math.hypot(x - c, y - c)
        if r > c + 0.45:
            return None
        sd = math.hypot(x - (c + 2.4), y - (c + 1.9))          # the Earth's shadow, larger than the moon, low and right
        edge = 7.4
        if sd < edge - 1.2:
            t = max(0.0, min(1.0, sd / (edge - 1.2)))
            col = mix(umbra, mix(blood, rust, max(0.0, t - 0.55) * 2.2), t ** 0.8)
        elif sd < edge:
            col = mix(rust, lit, (sd - (edge - 1.2)) / 1.2 * 0.85)  # the soft edge of the shadow
        else:
            col = lit
        for kx, ky, kr in craters:
            if math.hypot(x - kx, y - ky) < kr:
                col = mul(col, 0.8)
        return mul(col, 1.0 - 0.22 * (r / c) ** 3)               # the moon's edge a little darker
    moon_disc = m.part("moon", cx - D / 2, cy - D / 2, cz - 0.5, D, D, 1)
    for f in SHADE:
        r = moon_disc.rect(f)
        for y in range(r[3]):
            for x in range(r[2]):
                if f in ("north", "south"):
                    col = moon_at(x if f == "north" else D - 1 - x, y)
                elif f in ("east", "west"):                       # edge-on: only the middle of the rim is there
                    col = mul(rust, 0.8) if abs(y - (D - 1) / 2) < 2 else None
                else:
                    col = mul(rust if f == "down" else lit, 0.8) if abs(x - (D - 1) / 2) < 2 else None
                if col is None:
                    m.clear(r, x, y)
                else:
                    m.put(r, x, y, col)
    for x, y, z in ((2.5, 27, 8), (13, 19, 7.5), (3.5, 18, 8.5), (12, 29, 8)):
        mote = m.part("mote", x, y, z, 1, 1, 1)
        m.skin(mote, moon, 3)
    return m.save()


def build():
    out = [
        cabinet("perk_vigor", "Vigor", 11, (184, 46, 54), (238, 222, 204), (255, 128, 138), HEART,
                [(214, 52, 62), (246, 120, 130), (150, 24, 40)]),
        locker("perk_ironskin", "Ironskin", 12, (98, 110, 130), (58, 64, 78), (130, 196, 255), SHIELD),
        cabinet("perk_deadeye", "Deadeye", 13, (216, 122, 38), (62, 44, 34), (255, 222, 96), CROSS,
                [(246, 170, 50), (255, 222, 96), (190, 84, 24)], target=True),
        globe("perk_swift", "Swift", 14, (42, 170, 190), (240, 242, 250), (255, 240, 120), BOLT,
              [(255, 240, 120), (250, 250, 255), (90, 220, 240), (255, 170, 60)]),
        grabber("perk_scavenger", "Scavenger", 15, (50, 142, 72), (222, 182, 62), (130, 255, 170), GEM),
        dome("perk_second_wind", "Second Wind", 16, (236, 228, 204), (220, 172, 52), (255, 250, 204), WINGS),
        press("perk_quickhands", "Quickhands", 19, (72, 76, 66), (160, 124, 62), (255, 170, 70), HAND),
        amplifier("amplifier", "Amplifier (weapon upgrades)", 17, (74, 52, 114), (42, 38, 58), (255, 112, 240), (110, 236, 255)),
        mystery("mystery_box", "Mystery Box", 18, False),
        mystery("mystery_box_open", "Mystery Box (open)", 18, True),
    ] + [gunboard("gun_board_" + k, "Gun board: " + k, 30 + i, art) for i, (k, art) in enumerate(GUNS.items())] \
      + [gunboard("gun_board_" + k + "_wall", "Gun board on a wall: " + k, 30 + i, art, True) for i, (k, art) in enumerate(GUNS.items())] \
      + [gunboard_post()]
    for art in GUNS.values():
        assert all(len(row) == 14 for row in art) and len(art) == 8, art
    out += [
        relic("relic_fortune", "Fortune", 41, (60, 190, 110), (150, 255, 190), top_fortune),
        relic("relic_vitality", "Vitality", 42, (220, 70, 80), (255, 150, 160), top_vitality),
        relic("relic_second_wind", "Second Wind (permanent)", 43, (236, 200, 90), (255, 246, 190), top_second_wind),
        relic("relic_head_start", "Head Start", 44, (70, 150, 220), (160, 214, 255), top_head_start),
        relic("relic_provisions", "Provisions", 45, (200, 140, 70), (255, 214, 130), top_provisions),
        relic("relic_armorer", "Armorer", 46, (150, 160, 176), (214, 226, 244), top_armorer),
        relic("relic_lucky", "Lucky", 47, (120, 200, 70), (200, 255, 150), top_lucky),
        stockpile("upgrade_stockpile", "Stockpile (bigger ammo reserve)", 51),
        ember("upgrade_ember", "Ember Forge (shots set monsters alight)", 52),
        tempest("upgrade_tempest", "Tempest Coil (shots arc to a second monster)", 53),
        wonder_engine("wonder_engine", "Eclipse Nexus (Eclipse weapons)", 54),
    ]
    os.makedirs(PREVIEW, exist_ok=True)
    with open(os.path.join(PREVIEW, "preview.json"), "w", encoding="utf-8") as f:
        json.dump(out, f)
    print("wrote", len(out), "machines to", OUT)


if __name__ == "__main__":
    build()
