"""Paints the Stonewarden and the Frostwarden (0.38.0) from scratch, no outside art.
Run from the project folder:  python tools/make_wardens.py
UV layouts match WardenModels.java (both 128x64). Each also gets a "_eyes" glow layer.
"""
import os, random
from PIL import Image

OUT = "src/main/resources/assets/nightblock/textures/entity"
os.makedirs(OUT, exist_ok=True)


class Box:
    """A model cube's footprint on the texture: texOffs(u, v), size w (x), h (y), d (z)."""
    def __init__(self, u, v, w, h, d):
        self.u, self.v, self.w, self.h, self.d = u, v, w, h, d
    def top(self):    return (self.u + self.d, self.v, self.w, self.d)
    def bottom(self): return (self.u + self.d + self.w, self.v, self.w, self.d)
    def right(self):  return (self.u, self.v + self.d, self.d, self.h)
    def front(self):  return (self.u + self.d, self.v + self.d, self.w, self.h)
    def left(self):   return (self.u + self.d + self.w, self.v + self.d, self.d, self.h)
    def back(self):   return (self.u + 2 * self.d + self.w, self.v + self.d, self.w, self.h)
    def faces(self):  return [self.top(), self.bottom(), self.right(), self.front(), self.left(), self.back()]
    def sides(self):  return [self.right(), self.front(), self.left(), self.back()]


class Tex:
    def __init__(self, w, h, seed):
        self.img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
        self.px = self.img.load()
        self.rng = random.Random(seed)
        self.w, self.h = w, h

    def put(self, x, y, c):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[x, y] = (max(0, min(255, int(c[0]))), max(0, min(255, int(c[1]))), max(0, min(255, int(c[2]))), 255)

    def clear(self, x, y):
        if 0 <= x < self.w and 0 <= y < self.h:
            self.px[x, y] = (0, 0, 0, 0)

    def fill(self, rect, c, noise=10, edge=0.86):
        x0, y0, w, h = rect
        for y in range(h):
            for x in range(w):
                n = self.rng.randint(-noise, noise)
                k = edge if (y == h - 1 or x == w - 1) and (w > 2 and h > 2) else 1.0
                self.put(x0 + x, y0 + y, ((c[0] + n) * k, (c[1] + n) * k, (c[2] + n) * k))

    def box(self, b, c, noise=10):
        for f in b.faces():
            self.fill(f, c, noise)

    def dot(self, rect, x, y, c):
        self.put(rect[0] + x, rect[1] + y, c)

    def stamp(self, rect, rows, pal):
        """rows: strings; '.' leaves the pixel, ' ' makes it transparent, other chars look up pal."""
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch == '.':
                    continue
                if ch == ' ':
                    self.clear(rect[0] + x, rect[1] + y)
                else:
                    self.put(rect[0] + x, rect[1] + y, pal[ch])

    def speckle(self, rect, c, count):
        for _ in range(count):
            self.dot(rect, self.rng.randrange(rect[2]), self.rng.randrange(rect[3]), c)

    def crack(self, rect, c, length):
        """A wandering hairline crack."""
        x, y = self.rng.randrange(rect[2]), self.rng.randrange(rect[3])
        for _ in range(length):
            self.dot(rect, x, y, c)
            x = max(0, min(rect[2] - 1, x + self.rng.choice((-1, 0, 1))))
            y = max(0, min(rect[3] - 1, y + self.rng.choice((0, 1, 1))))

    def save(self, name):
        self.img.save(os.path.join(OUT, name + ".png"))


def dark(c, k=0.6):
    return (c[0] * k, c[1] * k, c[2] * k)


def glow(name, w, h, spots):
    t = Tex(w, h, 1)
    for x, y, c in spots:
        t.put(x, y, c)
    t.save(name + "_eyes")


# ---------------------------------------------------------------- Stonewarden
def stonewarden():
    stone, crack, moss = (108, 104, 98), (60, 57, 55), (78, 102, 56)
    pale = (138, 134, 126)
    iron, rivet, rust = (68, 72, 80), (150, 156, 166), (124, 76, 42)
    amber, ember = (255, 176, 46), (200, 96, 20)
    t = Tex(128, 64, 381)
    spots = []

    head, helm = Box(0, 0, 8, 8, 8), Box(32, 0, 9, 3, 9)
    stone_ = Box(84, 0, 12, 12, 3)
    torso, chest, belt = Box(0, 16, 16, 14, 10), Box(52, 16, 14, 8, 2), Box(52, 26, 12, 3, 11)
    arm, fist, pauldron, leg = Box(0, 40, 6, 18, 6), Box(24, 40, 7, 6, 7), Box(52, 40, 8, 5, 8), Box(84, 40, 6, 11, 6)

    # stone parts, cracked and mossy
    for b in (head, torso, arm, leg):
        t.box(b, stone, 12)
        for f in b.sides():
            for _ in range(max(1, f[2] * f[3] // 40)):
                t.crack(f, crack, 5)
            t.speckle(f, dark(stone, 0.8), f[2] * f[3] // 8)
    for f in torso.sides() + [torso.top()]:
        t.speckle((f[0], f[1], f[2], max(1, f[3] // 3)), moss, f[2] // 2)
    t.fill(torso.top(), stone, 12)
    t.speckle(torso.top(), moss, 30)

    # the face: a heavy brow, an amber slit for eyes and a grille of a mouth
    hf = head.front()
    t.stamp(hf, ["........",
                 "........",
                 "........",
                 "cccccccc",
                 "caac.aac",
                 "cccccccc",
                 ".cdcdcd.",
                 "........"], {"c": crack, "a": amber, "d": (30, 28, 28)})
    for x in (1, 2, 5, 6):
        spots.append((hf[0] + x, hf[1] + 4, amber))
    # the iron helm with rivets, and a ridge down the middle
    t.box(helm, iron, 8)
    for f in helm.sides():
        t.fill((f[0], f[1] + 2, f[2], 1), dark(iron, 0.7), 4)
        for x in range(1, f[2], 3):
            t.dot(f, x, 1, rivet)
        t.speckle(f, rust, 3)
    ht = helm.top()
    for y in range(ht[3]):
        t.dot(ht, 4, y, dark(iron, 0.7))
    t.speckle(ht, rust, 6)

    # the chest plate: riveted iron round a glowing rune
    t.box(chest, iron, 8)
    cf = chest.front()
    for x in range(cf[2]):
        t.dot(cf, x, 0, rivet if x % 3 == 1 else dark(iron, 0.8))
        t.dot(cf, x, cf[3] - 1, rivet if x % 3 == 1 else dark(iron, 0.7))
    t.speckle(cf, rust, 8)
    rune = ["..............",
            "..............",
            "......aa......",
            ".....a..a.....",
            "....a.ee.a....",
            ".....a..a.....",
            "......aa......",
            ".............."]
    t.stamp(cf, rune, {"a": amber, "e": ember})
    for y, row in enumerate(rune):
        for x, ch in enumerate(row):
            if ch in "ae":
                spots.append((cf[0] + x, cf[1] + y, amber if ch == "a" else ember))
    # a leather belt with an iron buckle
    t.box(belt, (74, 52, 36), 8)
    bf = belt.front()
    t.fill((bf[0] + 5, bf[1], 2, 3), rivet, 6)

    # the headstone on its back: pale, rounded at the top, a carved ring-cross, moss along the top
    t.box(stone_, pale, 10)
    for f in (stone_.front(), stone_.back()):
        for (x, y) in ((0, 0), (1, 0), (0, 1), (11, 0), (10, 0), (11, 1)):
            t.clear(f[0] + x, f[1] + y)
        t.speckle((f[0] + 2, f[1], 8, 2), moss, 6)
        for _ in range(3):
            t.crack(f, dark(pale, 0.6), 4)
    bk = stone_.back()
    t.stamp(bk, ["............",
                 "............",
                 ".....cc.....",
                 "....cccc....",
                 "...c.cc.c...",
                 "..cccccccc..",
                 "...c.cc.c...",
                 "....cccc....",
                 ".....cc.....",
                 ".....cc.....",
                 "............",
                 "............"], {"c": dark(pale, 0.55)})
    for f in (stone_.right(), stone_.left()):
        t.clear(f[0], f[1])
        t.clear(f[0] + f[2] - 1, f[1])
    t.speckle(stone_.top(), moss, 14)

    # arms: stone, darker towards the fists; the fists bound in iron across the knuckles
    for f in arm.sides():
        t.fill((f[0], f[1] + 14, f[2], 4), dark(stone, 0.85), 10)
    t.box(fist, dark(stone, 0.9), 12)
    for f in fist.sides():
        t.fill((f[0], f[1] + 1, f[2], 2), iron, 6)
        t.dot(f, 1, 1, rivet)
        t.dot(f, f[2] - 2, 1, rivet)
        t.crack(f, crack, 3)
    t.fill(fist.bottom(), dark(stone, 0.7), 8)
    # pauldrons: rusty iron plates with a rim
    t.box(pauldron, iron, 8)
    for f in pauldron.sides():
        t.fill((f[0], f[1] + f[3] - 1, f[2], 1), dark(iron, 0.6), 4)
        t.dot(f, f[2] // 2, 1, rivet)
        t.speckle(f, rust, 4)
    t.speckle(pauldron.top(), rust, 10)
    t.dot(pauldron.top(), 3, 3, rivet)
    t.dot(pauldron.top(), 4, 4, rivet)
    # legs: stone with darker feet and a bit of moss round the ankles
    for f in leg.sides():
        t.fill((f[0], f[1] + 9, f[2], 2), dark(stone, 0.75), 8)
        t.speckle((f[0], f[1] + 7, f[2], 2), moss, 3)
    t.fill(leg.bottom(), dark(stone, 0.6), 6)

    t.save("stonewarden")
    glow("stonewarden", 128, 64, spots)


# ---------------------------------------------------------------- Frostwarden
def frostwarden():
    ice, deep, frost = (164, 216, 238), (92, 156, 198), (228, 244, 252)
    robe, trim, shade = (44, 72, 120), (118, 168, 216), (26, 40, 70)
    face, eye = (16, 22, 38), (150, 240, 255)
    t = Tex(128, 64, 517)
    spots = []

    head, hood = Box(0, 0, 8, 8, 8), Box(0, 16, 9, 9, 9)
    torso, mantle = Box(36, 16, 8, 12, 6), Box(64, 0, 12, 3, 8)
    robe_, arm = Box(0, 34, 10, 14, 8), Box(36, 34, 3, 13, 3)
    spike, crown_s, crown_t = Box(48, 34, 2, 5, 2), Box(56, 34, 1, 3, 1), Box(60, 34, 1, 4, 1)
    crystal, shard = Box(64, 16, 4, 6, 4), Box(80, 16, 3, 3, 3)

    # the face in the hood's shadow: dark, two pale eyes
    t.box(head, face, 4)
    hf = head.front()
    for x in (2, 5):
        t.dot(hf, x, 4, eye)
        spots.append((hf[0] + x, hf[1] + 4, eye))
    t.dot(hf, 2, 5, dark(eye, 0.5))
    t.dot(hf, 5, 5, dark(eye, 0.5))
    spots += [(hf[0] + 2, hf[1] + 5, dark(eye, 0.5)), (hf[0] + 5, hf[1] + 5, dark(eye, 0.5))]

    # the hood: deep blue edged in frost, open at the front
    t.box(hood, robe, 8)
    for f in hood.sides():
        t.speckle(f, frost, f[2] * f[3] // 14)
    t.speckle(hood.top(), frost, 20)
    fr = hood.front()
    for y in range(fr[3]):
        for x in range(fr[2]):
            if 2 <= x <= 6 and 2 <= y:
                t.clear(fr[0] + x, fr[1] + y)
            elif x in (1, 7) and y >= 1 or y == 1 and 1 <= x <= 7:
                t.put(fr[0] + x, fr[1] + y, trim)
    t.fill((fr[0], fr[1], fr[2], 1), frost, 6)

    # crown of icicles
    for b in (crown_s, crown_t):
        t.box(b, ice, 6)
        for f in b.sides():
            t.dot(f, 0, 0, frost)

    # the body: ice armour with a deep-ice belt and a little rune that glows
    t.box(torso, ice, 10)
    for f in torso.sides():
        t.fill((f[0], f[1] + 9, f[2], 2), deep, 6)
        t.speckle(f, frost, f[2] * f[3] // 10)
    tf = torso.front()
    rune = ["........",
            "...ff...",
            "..f..f..",
            "...ff...",
            "....f...",
            "...ff..."]
    t.stamp(tf, rune, {"f": deep})
    for y, row in enumerate(rune):
        for x, ch in enumerate(row):
            if ch == "f":
                spots.append((tf[0] + x, tf[1] + y, trim))
    # the mantle: frost fur with ice along its edge
    t.box(mantle, frost, 8)
    for f in mantle.sides():
        t.fill((f[0], f[1] + 2, f[2], 1), ice, 6)
        for x in range(0, f[2], 2):
            t.dot(f, x, 2, deep)
    t.speckle(mantle.top(), ice, 30)
    # shoulder spikes
    t.box(spike, ice, 8)
    for f in spike.sides():
        t.dot(f, 0, 0, frost)
        t.fill((f[0] + 1, f[1], 1, f[3]), deep, 4)

    # the robe: deep blue, a frost stripe down the front, icicles along the hem
    t.box(robe_, robe, 8)
    for f in robe_.sides():
        t.fill((f[0], f[1], f[2], 1), shade, 4)
        t.fill((f[0], f[1] + 11, f[2], 1), trim, 6)
        t.speckle(f, frost, f[2] * f[3] // 16)
        for x in range(f[2]):
            n = t.rng.choice((0, 1, 1, 2))
            for y in range(12, 14):
                if y >= 14 - (2 - n):
                    t.clear(f[0] + x, f[1] + y)
                else:
                    t.put(f[0] + x, f[1] + y, frost if y == 12 else ice)
    rf = robe_.front()
    t.fill((rf[0] + 4, rf[1] + 1, 2, 10), trim, 6)
    t.fill(robe_.bottom(), shade, 4)

    # arms: blue sleeves to the elbow, ice hands
    t.box(arm, ice, 8)
    for f in arm.sides():
        t.fill((f[0], f[1], f[2], 7), robe, 6)
        t.fill((f[0], f[1] + 7, f[2], 1), frost, 4)
    t.fill(arm.top(), robe, 6)

    # the frost crystal and its shard: bright, and glowing all over
    t.box(crystal, (190, 244, 255), 8)
    for f in crystal.sides():
        t.fill((f[0] + 1, f[1], 1, f[3]), frost, 4)
        t.dot(f, 0, 0, deep)
    t.box(shard, (236, 252, 255), 6)
    for b in (crystal, shard):
        for f in b.faces():
            for y in range(f[3]):
                for x in range(f[2]):
                    p = t.px[f[0] + x, f[1] + y]
                    if p[3]:
                        spots.append((f[0] + x, f[1] + y, (p[0] * 0.7, p[1] * 0.85, p[2])))

    t.save("frostwarden")
    glow("frostwarden", 128, 64, spots)


stonewarden()
frostwarden()
print("warden skins written to", OUT)
