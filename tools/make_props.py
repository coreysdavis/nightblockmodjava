"""The props: decoration blocks for the Cemetery (graveyard) and the Old Road (0.27.0), as box models with their own painted textures (same method
as the machines: nothing from vanilla, nothing from anyone else's pack). The front of each faces north.

Run from the project folder:  python tools/make_props.py
Writes  assets/nightblock/models/block/<name>.json, textures/block/<name>.png, blockstates/<name>.json,
        models/item/<name>.json, the names into lang/en_us.json,
        src/main/java/dev/nightblock/PropList.java   (names, light and the box each one fills)
"""
import json, os, random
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


def obelisk():
    m = Prop("obelisk", "Obelisk", 205, 0)
    m.stone(m.part("plinth", 3, 0, 3, 10, 3, 10), DARK, 0.5)
    m.stone(m.part("base", 4, 3, 4, 8, 2, 8), STONE, 0.3)
    s1 = m.part("shaft1", 5, 5, 5, 6, 10, 6)
    m.stone(s1, PALE, 0.12, 1)
    m.stone(m.part("shaft2", 6, 15, 6, 4, 8, 4), PALE, 0, 1)
    m.stone(m.part("tip", 7, 23, 7, 2, 3, 2), PALE, 0, 0)
    m.carve(s1, RUNES[:7], dy=1)
    return m


def ring_cross():
    m = Prop("ring_cross", "Ringed Cross", 206, 0)
    m.stone(m.part("plinth", 4, 0, 5, 8, 2, 6), DARK, 0.5)
    m.stone(m.part("shaft", 7, 2, 7, 2, 21, 2), STONE, 0.12, 0)
    m.stone(m.part("arms", 3, 15, 7, 10, 2, 2), STONE, 0, 0)
    m.stone(m.part("ring_top", 5, 20, 7, 6, 1, 2), STONE, 0, 0)
    m.stone(m.part("ring_bottom", 5, 11, 7, 6, 1, 2), STONE, 0, 0)
    m.stone(m.part("ring_left", 4, 12, 7, 1, 8, 2), STONE, 0, 0)
    m.stone(m.part("ring_right", 11, 12, 7, 1, 8, 2), STONE, 0, 0)
    return m


def sarcophagus():
    m = Prop("sarcophagus", "Sarcophagus", 207, 0)
    m.stone(m.part("base", 1, 0, 4, 14, 2, 8), DARK, 0.5)
    chest = m.part("chest", 2, 2, 5, 12, 5, 6)
    m.stone(chest, STONE, 0.2, 2)
    lid = m.part("lid", 1, 7, 4, 14, 2, 8, ([8, 7, 8], "y", -22.5))
    m.stone(lid, PALE, 0.1, 1)
    m.stone(m.part("ridge", 3, 9, 6, 10, 1, 4, ([8, 7, 8], "y", -22.5)), PALE, 0, 0)
    m.carve(chest, ["#.#.#.#.#"], dy=1)
    return m


def coffin():
    m = Prop("coffin", "Old Coffin", 208, 0)
    m.plain(m.part("earth", 1, 0, 1, 14, 1, 14), EARTH, 8, "earth")
    box = m.part("box", 4, 1, 2, 8, 4, 12)
    m.plain(box, WOOD, 6, "wood")
    r = box.rect("up")
    for y in range(1, r[3] - 1):
        for x in range(1, r[2] - 1):
            m.put(r, x, y, mul(BLACK, m.rng.uniform(0.8, 1.2)))
    lid = m.part("lid", 3, 5, 1, 8, 1, 12, ([4, 5, 2], "y", 22.5))
    m.plain(lid, mul(WOOD, 1.15), 6, "wood")
    skull = m.part("skull", 6, 4, 10, 4, 3, 3)
    m.plain(skull, BONE, 5, "bone")
    m.skull_face(skull, "up")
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


def mourner():
    m = Prop("mourner_statue", "The Mourner", 210, 0)
    m.stone(m.part("plinth", 3, 0, 3, 10, 3, 10), DARK, 0.5)
    robe = m.part("robe", 4, 3, 4, 8, 8, 8)
    m.stone(robe, STONE, 0.3, 2)
    body = m.part("body", 5, 11, 5, 6, 6, 6)
    m.stone(body, STONE, 0.05, 1)
    m.stone(m.part("shoulders", 4, 16, 5, 8, 2, 6), STONE, 0, 0)
    m.stone(m.part("arms", 5, 12, 3, 6, 2, 2), PALE, 0, 0)
    hood = m.part("hood", 5, 18, 4, 6, 6, 6, ([8, 18, 8], "x", 22.5))
    m.stone(hood, STONE, 0, 1)
    # Under the hood: shadow, and nothing else.
    r = hood.rect("north")
    for y in range(1, 6):
        for x in range(2, 4):
            m.put(r, x, y, mul(BLACK, 0.9 + 0.1 * y))
    for x in (1, 4):
        m.put(r, x, 5, mul(BLACK, 1.4))
    # The folds of the robe.
    for f in ("north", "south", "east", "west"):
        r = robe.rect(f)
        for x in range(1, r[2], 2):
            for y in range(r[3] - 3):
                m.put(r, x, y, mul(STONE, 0.62 * SHADE[f]))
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


def signpost():
    m = Prop("signpost", "Old Signpost", 302, 0)
    m.plain(m.part("post", 7, 0, 7, 2, 24, 2), WOOD, 6, "wood")
    for i, (y, ang, zz) in enumerate(((19, 22.5, 6), (15, -22.5, 9), (11, 0, 6))):
        arm = m.part("board%d" % i, 1, y, zz, 14, 3, 1, ([8, y, zz], "y", ang) if ang else None)
        m.plain(arm, mul(OAK, m.rng.uniform(0.85, 1.05)), 6, "wood")
        r = arm.rect("north")
        for x in range(2, r[2] - 2, 2):
            m.put(r, x, 1, mul(BLACK, 1.2))
    m.plain(m.part("top", 6.5, 24, 6.5, 3, 1, 3), mul(WOOD, 0.8), 5)
    return m


def wayshrine():
    m = Prop("wayshrine", "Wayside Shrine", 303, 9)
    m.stone(m.part("plinth", 3, 0, 4, 10, 3, 8), DARK, 0.45)
    m.stone(m.part("back", 3, 3, 9, 10, 12, 3), STONE, 0.3, 1)
    m.stone(m.part("side_l", 3, 3, 5, 2, 10, 4), STONE, 0.3, 0)
    m.stone(m.part("side_r", 11, 3, 5, 2, 10, 4), STONE, 0.3, 0)
    m.stone(m.part("roof", 2, 13, 4, 12, 2, 9), DARK, 0.4, 0)
    m.stone(m.part("ridge", 4, 15, 6, 8, 1, 5), DARK, 0.2, 0)
    m.stone(m.part("icon", 6, 5, 8.5, 4, 6, 1), PALE, 0, 0)
    m.plain(m.part("candle", 7, 3, 6, 2, 3, 2), WAX, 4)
    m.glow(m.part("flame", 7.5, 6, 6.5, 1, 2, 1), FLAME)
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


def broken_cart():
    m = Prop("broken_cart", "Broken Cart", 304, 0)
    tilt = ([2, 0, 8], "z", -22.5)
    bed = m.part("bed", 2, 4, 3, 12, 2, 10, tilt)
    m.plain(bed, OAK, 6, "wood")
    m.plain(m.part("side_n", 2, 6, 3, 12, 3, 1, tilt), mul(OAK, 0.9), 6, "wood")
    m.plain(m.part("side_s", 2, 6, 12, 12, 3, 1, tilt), mul(OAK, 0.9), 6, "wood")
    m.plain(m.part("shaft", 13, 2, 7, 3, 1, 2), WOOD, 5, "wood")
    wheel_part(m, "w", 3, 0, 1)
    m.plain(m.part("sack", 5, 7, 6, 4, 3, 4, tilt), CANVAS, 6)
    m.plain(m.part("lost_wheel", 9, 0, 9, 6, 1, 6), mul(OAK, 0.8), 6, "wood")
    return m


def cart_wheel():
    m = Prop("cart_wheel", "Cart Wheel", 305, 0)
    lean = ([8, 0, 8], "x", -22.5)
    wheel_part(m, "w", 2, 0, 8, lean, 12)
    m.stone(m.part("stone", 9, 0, 3, 4, 2, 3), STONE, 0.4, 0)
    return m


def road_lamp():
    m = Prop("road_lamp", "Road Lamp", 306, 14)
    m.stone(m.part("foot", 5, 0, 5, 6, 2, 6), DARK, 0.4, 0)
    m.plain(m.part("pole", 7, 2, 7, 2, 22, 2), IRON, 5, "rust")
    m.plain(m.part("arm", 7, 23, 2, 2, 1, 7), IRON, 5, "rust")
    m.plain(m.part("hook", 7.5, 21, 2.5, 1, 2, 1), IRON, 4)
    m.plain(m.part("cap", 6, 20, 1, 4, 1, 4), IRON, 5, "rust")
    m.glow(m.part("glass", 6.5, 16, 1.5, 3, 4, 3), (255, 206, 120))
    m.plain(m.part("base", 6, 15, 1, 4, 1, 4), IRON, 5, "rust")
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


def well():
    m = Prop("old_well", "Old Well", 309, 0)
    for name, x, z, w, d in (("wall_n", 1, 1, 14, 3), ("wall_s", 1, 12, 14, 3), ("wall_w", 1, 4, 3, 8), ("wall_e", 12, 4, 3, 8)):
        m.stone(m.part(name, x, 0, z, w, 7, d), STONE, 0.4, 1)
    water = m.part("dark", 4, 0, 4, 8, 5, 8)
    m.plain(water, (20, 26, 34), 4)
    m.plain(m.part("post_w", 2, 7, 7, 2, 12, 2), WOOD, 5, "wood")
    m.plain(m.part("post_e", 12, 7, 7, 2, 12, 2), WOOD, 5, "wood")
    m.plain(m.part("beam", 2, 19, 7, 12, 2, 2), OAK, 5, "wood")
    m.plain(m.part("rope", 7.5, 10, 7.5, 1, 9, 1), ROPE, 4)
    m.plain(m.part("bucket", 6.5, 8, 6.5, 3, 3, 3), mul(OAK, 0.9), 5, "wood")
    m.plain(m.part("roof_l", 0, 20, 5, 8, 1, 6, ([8, 20, 8], "z", 22.5)), DARK, 5)
    m.plain(m.part("roof_r", 8, 20, 5, 8, 1, 6, ([8, 20, 8], "z", -22.5)), DARK, 5)
    return m


def hitching_post():
    m = Prop("hitching_post", "Hitching Post", 310, 0)
    m.plain(m.part("post_l", 1, 0, 7, 2, 10, 2), WOOD, 6, "wood")
    m.plain(m.part("post_r", 13, 0, 7, 2, 10, 2), WOOD, 6, "wood")
    m.plain(m.part("rail", 0, 8, 7, 16, 2, 2), OAK, 6, "wood")
    m.plain(m.part("ring", 6, 5, 6.5, 3, 3, 1), IRON, 4, "rust")
    m.plain(m.part("rope", 10, 3, 7.5, 1, 5, 1, ([10, 8, 8], "z", 22.5)), ROPE, 4)
    return m


def toll_barrier():
    m = Prop("toll_barrier", "Toll Barrier", 311, 0)
    m.stone(m.part("block", 0, 0, 5, 4, 3, 6), DARK, 0.4, 0)
    m.plain(m.part("post", 1, 3, 7, 2, 9, 2), WOOD, 6, "wood")
    arm = m.part("arm", 2, 10, 7, 14, 2, 2, ([2, 11, 8], "z", 22.5))
    m.plain(arm, (180, 170, 150), 5)
    for f in SHADE:
        r = arm.rect(f)
        for x in range(0, r[2], 4):
            for k in range(2):
                for y in range(r[3]):
                    m.put(r, x + k, y, mul((140, 34, 30), SHADE[f]))
    m.stone(m.part("rest", 13, 0, 7, 2, 6, 2), STONE, 0.3, 0)
    return m


def inn_sign():
    m = Prop("inn_sign", "Inn Sign", 312, 0)
    m.plain(m.part("post", 1, 0, 7, 2, 26, 2), WOOD, 6, "wood")
    m.plain(m.part("arm", 1, 24, 7, 13, 2, 2), WOOD, 6, "wood")
    m.plain(m.part("chain_l", 5, 19, 7.5, 1, 5, 1), IRON, 4)
    m.plain(m.part("chain_r", 11, 19, 7.5, 1, 5, 1), IRON, 4)
    board = m.part("board", 4, 11, 7.5, 9, 8, 1, ([8, 19, 8], "x", 22.5))
    m.plain(board, OAK, 6, "wood")
    for face in ("north", "south"):
        r = board.rect(face)
        # A faded tankard.
        for y in range(2, 6):
            for x in range(3, 6):
                m.put(r, x, y, mul(STRAW, 0.8 * SHADE[face]))
        m.put(r, 6, 3, mul(STRAW, 0.7 * SHADE[face]))
        m.put(r, 6, 4, mul(STRAW, 0.7 * SHADE[face]))
        for x in range(3, 6):
            m.put(r, x, 1, mul(WAX, SHADE[face]))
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


def fallen_column():
    m = Prop("fallen_column", "Fallen Column", 315, 0)
    m.stone(m.part("base", 1, 0, 3, 6, 3, 10), PALE, 0.3, 1)
    m.stone(m.part("drum1", 6, 0, 4, 9, 7, 8, ([8, 0, 8], "y", 22.5)), PALE, 0.35, 2)
    m.stone(m.part("drum2", 2, 3, 5, 5, 6, 6), PALE, 0.2, 1)
    m.stone(m.part("chunk", 12, 0, 12, 3, 2, 3), PALE, 0.3, 0)
    return m


def knight_statue():
    m = Prop("knight_statue", "The Old Warden", 316, 0)
    m.stone(m.part("plinth", 3, 0, 3, 10, 3, 10), DARK, 0.5)
    m.stone(m.part("legs", 5, 3, 6, 6, 8, 4), STONE, 0.3, 1)
    body = m.part("body", 4, 11, 5, 8, 8, 6)
    m.stone(body, STONE, 0.15, 1)
    helm = m.part("helm", 5, 19, 5, 6, 6, 6)
    m.stone(helm, STONE, 0.1, 0)
    m.stone(m.part("crest", 7.5, 25, 6, 1, 2, 4), STONE, 0, 0)
    m.stone(m.part("shield", 3, 8, 3, 5, 8, 1), PALE, 0.2, 1)
    m.stone(m.part("sword", 10, 3, 4, 1, 15, 1), PALE, 0, 0)
    m.stone(m.part("guard", 9, 16, 4, 3, 1, 1), PALE, 0, 0)
    r = helm.rect("north")  # the visor
    for x in range(1, 5):
        m.put(r, x, 2, mul(BLACK, 1.0))
    return m


def stone_bench():
    m = Prop("stone_bench", "Stone Bench", 317, 0)
    m.stone(m.part("leg_l", 2, 0, 5, 3, 4, 6), DARK, 0.4, 0)
    m.stone(m.part("leg_r", 11, 0, 5, 3, 4, 6), DARK, 0.4, 0)
    m.stone(m.part("seat", 1, 4, 4, 14, 2, 8), STONE, 0.35, 2)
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


def weapon_rack():
    m = Prop("weapon_rack", "Old Weapon Rack", 320, 0)
    m.plain(m.part("foot", 2, 0, 6, 12, 2, 4), WOOD, 6, "wood")
    m.plain(m.part("post_l", 2, 2, 7, 2, 14, 2), WOOD, 6, "wood")
    m.plain(m.part("post_r", 12, 2, 7, 2, 14, 2), WOOD, 6, "wood")
    m.plain(m.part("bar", 2, 13, 7, 12, 2, 2), OAK, 6, "wood")
    for i, x in enumerate((5, 8, 11)):
        rot = ([x, 2, 8], "z", 22.5) if i == 1 else None
        m.plain(m.part("shaft%d" % i, x, 2, 9, 1, 18, 1, rot), mul(WOOD, 0.9), 4, "wood")
        m.plain(m.part("head%d" % i, x, 20, 9, 1, 3, 1, rot), STEEL, 4, "rust")
    return m


ROAD_PROPS = [milestone, signpost, wayshrine, broken_cart, cart_wheel, road_lamp, crates, grain_sacks, well, hitching_post,
              toll_barrier, inn_sign, travelers_pack, campfire_ring, fallen_column, knight_statue, stone_bench, cairn, broken_fence,
              weapon_rack]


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


def build():
    props = [headstone_round(), headstone_cross(), headstone_broken(), headstone_leaning(), obelisk(), ring_cross(), sarcophagus(),
             coffin(), urn(), mourner(), gargoyle(), skull_pile(), ribcage(), grave_lantern(), votive_candles(), briar(),
             grasping_hand(), raven_post(), iron_railing()] + [f() for f in ROAD_PROPS] + [f() for f in FURNITURE]
    mm.OUT = OUT
    lang_path = os.path.join(OUT, "lang", "en_us.json")
    with open(lang_path, encoding="utf-8") as f:
        lang = json.load(f)
    rows = []
    for m in props:
        m.save()
        state = {"variants": {"facing=" + d: ({"model": "nightblock:block/" + m.name, "y": y} if y else {"model": "nightblock:block/" + m.name})
                              for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}
        with open(os.path.join(OUT, "blockstates", m.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(state, f)
        with open(os.path.join(OUT, "models", "item", m.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump({"parent": "nightblock:block/" + m.name}, f)
        lang["block.nightblock." + m.name] = m.title
        b = m.box()
        rows.append('            {"%s", %d, %s},' % (m.name, m.light, ", ".join("%sF" % (int(v) if float(v).is_integer() else v) for v in b)))
    with open(lang_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write("\n")
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write("package dev.nightblock;\n\n/** Written by tools/make_props.py: each prop's name, its light, and the box it fills (in sixteenths of a block, front to the north). */\n"
                "final class PropList {\n    private PropList() {}\n\n    static final Object[][] ALL = {\n" + "\n".join(rows) + "\n    };\n}\n")
    print("wrote", len(props), "props")


if __name__ == "__main__":
    build()
