"""The graveyard props: decoration blocks for the Cemetery, as box models with their own painted textures (same method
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


def build():
    props = [headstone_round(), headstone_cross(), headstone_broken(), headstone_leaning(), obelisk(), ring_cross(), sarcophagus(),
             coffin(), urn(), mourner(), gargoyle(), skull_pile(), ribcage(), grave_lantern(), votive_candles(), briar(),
             grasping_hand(), raven_post(), iron_railing()]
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
