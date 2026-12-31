"""Paints the Stonewarden and the Frostwarden (0.38.0), the Tollkeeper (0.140.0), the Sexton and the Old Gardener (0.141.0), from scratch, no outside art.
Run from the project folder:  python tools/make_wardens.py           (all)
                              python tools/make_wardens.py tollkeeper  (one)
UV layouts match WardenModels.java and GuardianModels.java (all 128x64). Each also gets a "_eyes" glow layer.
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


# ---------------------------------------------------------------- the Tollkeeper (0.140.0)
def tollkeeper():
    coat, coat_hi, coat_lo = (40, 42, 54), (58, 60, 74), (24, 25, 32)
    hood = (28, 27, 32)
    brass, brass_lo, brass_hi, verdigris = (150, 118, 58), (96, 72, 34), (196, 164, 92), (72, 128, 108)
    iron, iron_lo, rivet, rust = (54, 56, 62), (34, 35, 40), (128, 132, 140), (112, 66, 36)
    band = (104, 32, 28)
    skin, skin_lo = (146, 142, 130), (104, 100, 92)
    red, white = (128, 38, 32), (188, 178, 156)
    gold, ember = (255, 214, 120), (255, 150, 60)
    t = Tex(128, 64, 1709)
    spots = []

    head, mask, brim, crown = Box(0, 0, 7, 7, 7), Box(28, 0, 8, 8, 1), Box(48, 0, 11, 1, 11), Box(92, 0, 7, 3, 7)
    body, lockbox, skirt = Box(0, 16, 10, 12, 6), Box(32, 16, 6, 5, 3), Box(52, 16, 11, 9, 7)
    arm, pole, chain, lock, leg = Box(0, 36, 4, 13, 4), Box(16, 36, 2, 2, 20), Box(60, 36, 2, 10, 2), Box(68, 36, 4, 4, 3), Box(84, 36, 4, 12, 4)

    # Under the mask: a dark hood, all you see of his head from the side and behind.
    t.box(head, hood, 6)
    for f in head.sides():
        t.speckle(f, coat_lo, 6)

    # The face: a tarnished coin, round, with two holes for eyes and a slot for a mouth.
    t.box(mask, brass_lo, 6)
    mf = mask.front()
    rows = ["  RRRR  ",
            " RBBBBR ",
            "RBEBBEBR",
            "RBBHBBBR",
            "RBBBBBBR",
            "RBSSSSBR",
            " RBBBBR ",
            "  RRRR  "]
    t.stamp(mf, rows, {"R": brass_lo, "B": brass, "E": (10, 8, 6), "S": (12, 8, 6), "H": brass_hi})
    t.speckle((mf[0] + 1, mf[1] + 1, 6, 6), verdigris, 7)
    t.dot(mf, 2, 1, brass_hi)
    t.dot(mf, 3, 1, brass_hi)
    for (x, y) in ((2, 2), (5, 2)):
        spots.append((mf[0] + x, mf[1] + y, gold))
    for x in range(2, 6):
        spots.append((mf[0] + x, mf[1] + 5, ember))
    bk = mask.back()
    t.stamp(bk, rows, {"R": brass_lo, "B": brass_lo, "E": brass_lo, "S": brass_lo, "H": brass_lo})

    # The hat: a wide iron brim and a crown with a faded red band and a little brass badge.
    t.box(brim, iron, 6)
    t.speckle(brim.top(), rust, 14)
    t.speckle(brim.bottom(), iron_lo, 20)
    t.box(crown, iron, 6)
    for f in crown.sides():
        t.fill((f[0], f[1] + 2, f[2], 1), band, 6)
        t.speckle(f, rust, 2)
    cf = crown.front()
    t.dot(cf, 3, 1, brass_hi)
    t.dot(cf, 3, 2, brass)
    spots.append((cf[0] + 3, cf[1] + 1, (200, 170, 100)))
    t.speckle(crown.top(), rust, 8)

    # The coat: a high collar, a row of brass buttons, worn seams.
    t.box(body, coat, 7)
    for f in body.sides():
        t.fill((f[0], f[1], f[2], 2), coat_lo, 5)
        t.speckle(f, coat_hi, f[2] * f[3] // 12)
        t.speckle(f, coat_lo, f[2] * f[3] // 10)
    bf = body.front()
    for y in range(3, 12, 2):
        t.dot(bf, 4, y, brass)
        t.dot(bf, 5, y, brass_lo)
    for y in range(bf[3]):
        t.dot(bf, 4 if y % 2 else 5, y, coat_lo) if y % 2 == 0 else None
    t.fill(body.top(), coat_lo, 5)

    # The toll box on his chest: riveted iron, a padlock, and a slot for coins that glows a little.
    t.box(lockbox, iron, 6)
    lf = lockbox.front()
    for x in (0, 5):
        t.dot(lf, x, 0, rivet)
        t.dot(lf, x, 4, rivet)
    t.fill((lf[0] + 2, lf[1] + 2, 2, 2), brass, 4)
    t.dot(lf, 2, 3, (14, 10, 8))
    t.speckle(lf, rust, 4)
    lt = lockbox.top()
    for x in range(1, 5):
        t.dot(lt, x, 1, (16, 10, 8))
        spots.append((lt[0] + x, lt[1] + 1, (220, 150, 70)))

    # The skirts of the coat, split at the front and ragged at the hem.
    t.box(skirt, coat, 7)
    for f in skirt.sides():
        t.speckle(f, coat_lo, f[2] * f[3] // 8)
        t.fill((f[0], f[1] + f[3] - 2, f[2], 1), coat_lo, 4)
        for x in range(f[2]):
            if t.rng.random() < 0.45:
                t.clear(f[0] + x, f[1] + f[3] - 1)
            if t.rng.random() < 0.15:
                t.clear(f[0] + x, f[1] + f[3] - 2)
    sf_ = skirt.front()
    for y in range(sf_[3] - 1):
        t.dot(sf_, 5, y, coat_lo)
    t.clear(sf_[0] + 5, sf_[1] + sf_[3] - 1)
    t.clear(sf_[0] + 5, sf_[1] + sf_[3] - 2)

    # Sleeves, and long grey hands.
    t.box(arm, coat, 7)
    for f in arm.sides():
        t.fill((f[0], f[1] + 10, f[2], 3), skin, 6)
        t.fill((f[0], f[1] + 9, f[2], 1), coat_lo, 4)
        t.dot(f, 1, 12, skin_lo)
    t.fill(arm.bottom(), skin_lo, 5)
    t.fill(arm.top(), coat_lo, 4)

    # The toll pole: faded red and white bands, iron at both ends.
    t.box(pole, white, 6)
    for f in (pole.right(), pole.left()):
        for x in range(f[2]):
            if (x // 3) % 2 == 0:
                t.fill((f[0] + x, f[1], 1, f[3]), red, 6)
        t.fill((f[0], f[1], 1, f[3]), iron, 4)
        t.fill((f[0] + f[2] - 1, f[1], 1, f[3]), iron, 4)
        t.speckle(f, (110, 104, 92), 4)
    for f in (pole.top(), pole.bottom()):
        for y in range(f[3]):
            if (y // 3) % 2 == 0:
                t.fill((f[0], f[1] + y, f[2], 1), red, 6)
        t.fill((f[0], f[1], f[2], 1), iron, 4)
        t.fill((f[0], f[1] + f[3] - 1, f[2], 1), iron, 4)
    t.fill(pole.front(), iron, 4)
    t.fill(pole.back(), iron, 4)

    # The chain: links, light and dark; and its padlock, brass gone dull, a keyhole.
    t.box(chain, iron, 4)
    for f in chain.sides():
        for y in range(f[3]):
            t.fill((f[0], f[1] + y, f[2], 1), rivet if y % 2 == 0 else iron_lo, 4)
    t.box(lock, brass_lo, 6)
    kf = lock.front()
    t.fill((kf[0] + 1, kf[1] + 1, 2, 2), brass, 4)
    t.dot(kf, 1, 2, (12, 8, 6))
    t.dot(kf, 2, 1, brass_hi)
    t.speckle(kf, verdigris, 2)

    # Legs: dark breeches and old boots.
    t.box(leg, (34, 32, 36), 6)
    for f in leg.sides():
        t.fill((f[0], f[1] + 8, f[2], 4), (26, 20, 16), 5)
        t.fill((f[0], f[1] + 8, f[2], 1), (46, 36, 28), 4)
    t.fill(leg.bottom(), (18, 14, 12), 4)

    t.save("tollkeeper")
    glow("tollkeeper", 128, 64, spots)


# ---------------------------------------------------------------- the Sexton (0.141.0)
def sexton():
    cloth, cloth_hi, cloth_lo = (30, 28, 34), (46, 43, 50), (16, 15, 19)
    mantle_c, mantle_lo = (52, 50, 54), (34, 32, 36)
    bone, bone_lo, bone_hi = (198, 190, 164), (146, 138, 116), (224, 218, 196)
    wax, wax_lo = (226, 214, 176), (180, 166, 126)
    wood, wood_lo = (92, 66, 40), (62, 44, 26)
    iron, iron_lo, rust, dirt = (70, 72, 76), (40, 41, 45), (112, 70, 40), (66, 50, 34)
    hand, hand_lo = (150, 146, 134), (108, 104, 94)
    flame, soul = (255, 196, 96), (120, 220, 230)
    t = Tex(128, 64, 1883)
    spots = []

    head, face, peak, candle = Box(0, 0, 8, 8, 8), Box(32, 0, 6, 7, 1), Box(48, 0, 4, 3, 5), Box(70, 0, 1, 3, 1)
    mantle, body, skirt = Box(88, 0, 12, 3, 7), Box(0, 16, 10, 12, 6), Box(32, 16, 11, 11, 7)
    lantern, hook = Box(68, 16, 3, 4, 3), Box(80, 16, 1, 4, 1)
    arm, handle, blade, leg = Box(0, 36, 4, 14, 4), Box(16, 36, 1, 1, 22), Box(64, 36, 5, 1, 7), Box(100, 36, 4, 12, 4)

    # The hood: black cloth, frayed; inside it, at the front, deep shadow round the face.
    t.box(head, cloth, 6)
    for f in head.sides():
        t.speckle(f, cloth_hi, 8)
        t.speckle(f, cloth_lo, 10)
    hf = head.front()
    t.fill(hf, (8, 7, 10), 3)
    for x in range(hf[2]):
        t.dot(hf, x, 0, cloth)
    t.box(peak, cloth, 6)
    for f in peak.sides():
        t.speckle(f, cloth_lo, 5)

    # The face: long and pale as old bone, two deep holes with a pin of cold light in each, a thin stitched mouth.
    t.box(face, bone_lo, 5)
    ff = face.front()
    rows = ["BHHHHB",
            "BBBBBB",
            "BEEBEE",
            "BELBEL",
            "BBBBBB",
            "BBNNBB",
            "BSXSXB"]
    t.stamp(ff, rows, {"B": bone, "H": bone_hi, "E": (12, 10, 12), "L": (12, 10, 12), "N": bone_lo, "S": (60, 50, 44), "X": bone_lo})
    t.speckle(ff, bone_lo, 5)
    spots.append((ff[0] + 2, ff[1] + 3, (200, 240, 255)))
    spots.append((ff[0] + 5, ff[1] + 3, (200, 240, 255)))

    # The mantle over his shoulders, wax run down it from the candles.
    t.box(mantle, mantle_c, 6)
    for f in mantle.faces():
        t.speckle(f, mantle_lo, f[2] * f[3] // 6)
    mt = mantle.top()
    for (x, y) in ((1, 3), (2, 3), (1, 4), (10, 3), (9, 4), (10, 4)):
        t.dot(mt, x, y, wax)
    for f in (mantle.front(), mantle.back(), mantle.right(), mantle.left()):
        for x in range(0, f[2], 3):
            if t.rng.random() < 0.5:
                t.dot(f, x, 0, wax_lo)
                t.dot(f, x, 1, wax_lo)

    # Candle stubs, their tips alight.
    t.box(candle, wax, 4)
    for f in candle.sides():
        t.dot(f, 0, 0, (255, 220, 140))
        spots.append((f[0], f[1], flame))
    tp = candle.top()
    t.dot(tp, 0, 0, (255, 220, 140))
    spots.append((tp[0], tp[1], flame))

    # The cassock: black, a row of small dull buttons, a cord at the waist.
    t.box(body, cloth, 7)
    for f in body.sides():
        t.speckle(f, cloth_hi, f[2] * f[3] // 10)
        t.speckle(f, cloth_lo, f[2] * f[3] // 8)
        t.fill((f[0], f[1] + f[3] - 1, f[2], 1), (70, 62, 48), 5)
    bf = body.front()
    for y in range(1, 10, 2):
        t.dot(bf, 5, y, (80, 76, 70))

    # Its long skirts to the floor, ragged at the hem, dirt from the graves.
    t.box(skirt, cloth, 7)
    for f in skirt.sides():
        t.speckle(f, cloth_lo, f[2] * f[3] // 6)
        t.speckle(f, cloth_hi, f[2] * f[3] // 14)
        t.fill((f[0], f[1] + f[3] - 3, f[2], 2), (36, 30, 26), 5)
        for x in range(f[2]):
            if t.rng.random() < 0.5:
                t.clear(f[0] + x, f[1] + f[3] - 1)
            if t.rng.random() < 0.2:
                t.clear(f[0] + x, f[1] + f[3] - 2)
            if t.rng.random() < 0.3:
                t.dot(f, x, f[3] - 3, dirt)

    # Long sleeves, and longer grey hands.
    t.box(arm, cloth, 7)
    for f in arm.sides():
        t.speckle(f, cloth_lo, 6)
        t.fill((f[0], f[1] + 10, f[2], 4), hand, 6)
        t.fill((f[0], f[1] + 10, f[2], 1), cloth_lo, 3)
        t.dot(f, 1, 13, hand_lo)
        t.dot(f, 2, 13, hand_lo)
    t.fill(arm.bottom(), hand_lo, 5)
    t.fill(arm.top(), cloth_lo, 4)

    # The spade: a worn wooden handle, an iron blade gone to rust, earth caked on it.
    t.box(handle, wood, 6)
    for f in handle.sides():
        t.speckle(f, wood_lo, 6)
    t.box(blade, iron, 8)
    for f in blade.faces():
        t.speckle(f, rust, f[2] * f[3] // 3)
        t.speckle(f, iron_lo, f[2] * f[3] // 5)
    for f in (blade.top(), blade.bottom()):
        t.fill((f[0], f[1] + f[3] - 2, f[2], 2), dirt, 8)

    # The lantern: a black iron cage with a cold blue light in it.
    t.box(lantern, iron_lo, 4)
    for f in lantern.sides():
        t.dot(f, 1, 1, soul)
        t.dot(f, 1, 2, soul)
        spots.append((f[0] + 1, f[1] + 1, soul))
        spots.append((f[0] + 1, f[1] + 2, soul))
    t.box(hook, iron_lo, 3)

    # Legs, mostly hidden: black, and bare grey feet.
    t.box(leg, cloth_lo, 5)
    for f in leg.sides():
        t.fill((f[0], f[1] + 10, f[2], 2), hand_lo, 5)
    t.fill(leg.bottom(), hand_lo, 4)

    t.save("sexton")
    glow("sexton", 128, 64, spots)


def old_gardener():
    moss, moss_hi, moss_lo = (58, 72, 34), (82, 98, 44), (34, 44, 22)
    coat, coat_lo = (66, 58, 40), (42, 36, 24)
    straw, straw_lo, straw_hi, rot = (176, 158, 100), (120, 104, 62), (204, 188, 134), (82, 70, 44)
    bark, bark_lo, bark_hi = (74, 54, 36), (44, 32, 22), (102, 78, 52)
    root, root_lo = (96, 70, 46), (64, 46, 30)
    cap, cap_lo, gill = (150, 60, 42), (104, 40, 30), (214, 200, 160)
    wood, wood_lo = (92, 70, 44), (60, 44, 28)
    rust, rust_lo, iron = (128, 70, 38), (84, 46, 26), (82, 78, 74)
    eye = (190, 255, 120)
    t = Tex(128, 64, 2741)
    spots = []

    head, brim, crown = Box(0, 0, 8, 8, 8), Box(32, 0, 14, 1, 14), Box(88, 0, 8, 4, 8)
    body, skirt, stem, capb, trail = Box(0, 16, 10, 12, 6), Box(32, 16, 11, 11, 7), Box(68, 16, 2, 2, 2), Box(76, 16, 4, 1, 4), Box(92, 16, 1, 6, 1)
    arm, handle, rhead, tines, finger, leg = Box(0, 36, 4, 14, 4), Box(16, 36, 1, 1, 24), Box(66, 36, 9, 1, 1), Box(66, 40, 9, 3, 1), Box(86, 36, 1, 4, 1), Box(100, 36, 4, 12, 4)

    # The head: old bark, ridged and split, moss in the cracks. In front, under the brim, a face of knots with two pale green lights.
    t.box(head, bark, 8)
    for f in head.sides():
        for x in range(0, f[2], 2):
            for y in range(f[3]):
                if t.rng.random() < 0.55:
                    t.dot(f, x, y, bark_lo)
        t.speckle(f, bark_hi, 6)
        t.speckle(f, moss, 4)
    hf = head.front()
    rows = ["dddddddd",
            "dKbbbbKd",
            "bdEbbEdb",
            "bbEbbEbb",
            "bbbKKbbb",
            "bbLbbLbb",
            "bLmmmmLb",
            "bbLLLLbb"]
    t.stamp(hf, rows, {"d": (20, 16, 12), "b": bark, "K": bark_hi, "E": (10, 12, 8), "L": bark_lo, "m": (18, 14, 10)})
    spots.append((hf[0] + 2, hf[1] + 2, eye))
    spots.append((hf[0] + 5, hf[1] + 2, eye))
    spots.append((hf[0] + 2, hf[1] + 3, (120, 200, 80)))
    spots.append((hf[0] + 5, hf[1] + 3, (120, 200, 80)))

    # The hat: straw bleached and rotting, holes through the brim, a dark band round the crown.
    t.box(brim, straw, 12)
    for f in brim.faces():
        t.speckle(f, straw_lo, f[2] * f[3] // 5)
        t.speckle(f, straw_hi, f[2] * f[3] // 10)
        t.speckle(f, rot, f[2] * f[3] // 12)
    for f in (brim.top(), brim.bottom()):
        for _ in range(9):
            t.clear(f[0] + t.rng.randrange(f[2]), f[1] + t.rng.randrange(f[3]))
        for x in range(f[2]):              # frayed at the edge
            if t.rng.random() < 0.35:
                t.clear(f[0] + x, f[1])
            if t.rng.random() < 0.35:
                t.clear(f[0] + x, f[1] + f[3] - 1)
    t.box(crown, straw, 12)
    for f in crown.sides():
        t.speckle(f, straw_lo, 8)
        t.speckle(f, rot, 5)
        t.fill((f[0], f[1] + f[3] - 1, f[2], 1), (46, 34, 24), 4)
    t.speckle(crown.top(), rot, 10)

    # The coat: moss over old brown cloth, gone green almost everywhere, a frayed hem.
    for b in (body, skirt):
        t.box(b, moss, 10)
        for f in b.faces():
            t.speckle(f, coat, f[2] * f[3] // 5)
            t.speckle(f, moss_lo, f[2] * f[3] // 6)
            t.speckle(f, moss_hi, f[2] * f[3] // 12)
    bf = body.front()
    for y in range(2, 11, 3):
        t.dot(bf, 5, y, (40, 30, 20))
    for f in skirt.sides():
        t.fill((f[0], f[1] + f[3] - 2, f[2], 2), coat_lo, 6)
        for x in range(f[2]):
            if t.rng.random() < 0.45:
                t.clear(f[0] + x, f[1] + f[3] - 1)

    # Roots trailing from his hem; root fingers.
    for b in (trail, finger):
        t.box(b, root, 8)
        for f in b.sides():
            t.speckle(f, root_lo, 2)

    # The mushrooms on his shoulders: pale stems, dull red caps with pale spots that glow faintly.
    t.box(stem, gill, 6)
    t.box(capb, cap, 8)
    for f in capb.faces():
        t.speckle(f, cap_lo, 3)
    ct = capb.top()
    for (x, y) in ((0, 1), (2, 0), (3, 2), (1, 3)):
        t.dot(ct, x, y, gill)
        spots.append((ct[0] + x, ct[1] + y, (120, 150, 110)))

    # Long sleeves of moss, bark hands.
    t.box(arm, moss, 10)
    for f in arm.sides():
        t.speckle(f, moss_lo, 8)
        t.speckle(f, coat, 6)
        t.fill((f[0], f[1] + 11, f[2], 3), bark, 6)
        t.dot(f, 1, 12, bark_lo)
    t.fill(arm.bottom(), bark_lo, 5)

    # The rake: a grey old handle, the head rusted through.
    t.box(handle, wood, 6)
    for f in handle.sides():
        t.speckle(f, wood_lo, 8)
    for b in (rhead, tines):
        t.box(b, rust, 10)
        for f in b.faces():
            t.speckle(f, rust_lo, f[2] * f[3] // 3)
            t.speckle(f, iron, f[2] * f[3] // 8)
    tf = tines.front()
    for x in range(1, tf[2], 2):           # gaps between the tines
        for y in range(tf[3]):
            t.clear(tf[0] + x, tf[1] + y)
    tb = tines.back()
    for x in range(1, tb[2], 2):
        for y in range(tb[3]):
            t.clear(tb[0] + x, tb[1] + y)

    # Legs, mostly hidden: dark cloth and root feet.
    t.box(leg, coat_lo, 6)
    for f in leg.sides():
        t.fill((f[0], f[1] + 10, f[2], 2), root_lo, 5)
    t.fill(leg.bottom(), root_lo, 4)

    t.save("old_gardener")
    glow("old_gardener", 128, 64, spots)


def furnace_master():
    leather, leather_lo, leather_hi = (92, 58, 34), (58, 36, 22), (122, 80, 48)
    scorch = (30, 22, 18)
    skin, skin_lo, skin_hi = (122, 84, 64), (82, 54, 40), (150, 108, 84)
    iron, iron_lo, iron_hi = (70, 68, 66), (40, 38, 38), (112, 108, 104)
    soot = (26, 24, 24)
    wood, wood_lo = (78, 56, 36), (50, 36, 24)
    ember, ember_hi = (255, 110, 30), (255, 200, 90)
    t = Tex(128, 64, 9137)
    spots = []

    head, mask, paul, pipe = Box(0, 0, 8, 7, 8), Box(32, 0, 9, 5, 1), Box(52, 0, 6, 4, 8), Box(80, 0, 3, 6, 3)
    body, apron = Box(0, 16, 14, 13, 8), Box(44, 16, 12, 15, 1)
    arm, handle, hhead, leg = Box(0, 37, 6, 15, 6), Box(24, 37, 2, 2, 22), Box(72, 37, 8, 6, 6), Box(100, 37, 6, 12, 6)

    # The head: a bald scalp gone black with soot, mostly hidden behind the mask.
    t.box(head, skin_lo, 8)
    for f in head.faces():
        t.speckle(f, soot, f[2] * f[3] // 3)
        t.speckle(f, skin, f[2] * f[3] // 8)
    # The mask: a riveted iron plate with one glowing slit across the eyes.
    t.box(mask, iron, 8)
    for f in mask.faces():
        t.speckle(f, iron_lo, f[2] * f[3] // 4)
        t.speckle(f, iron_hi, f[2] * f[3] // 10)
    mf = mask.front()
    rows = ["HiiiiiiiH",
            "iSSSSSSSi",
            "iiiiiiiii",
            "iLiLiLiLi",
            "HiiiiiiiH"]
    t.stamp(mf, rows, {"H": iron_hi, "i": iron, "S": (40, 18, 8), "L": iron_lo})
    for x in range(1, 8):
        spots.append((mf[0] + x, mf[1] + 1, ember_hi if 2 <= x <= 6 else ember))

    # The pauldrons: scorched iron, blackened at the edge.
    t.box(paul, iron, 10)
    for f in paul.faces():
        t.speckle(f, iron_lo, f[2] * f[3] // 3)
        t.speckle(f, scorch, f[2] * f[3] // 6)
    # The pipe on his back: a little furnace chimney, glowing in its mouth.
    t.box(pipe, iron_lo, 6)
    for f in pipe.sides():
        t.speckle(f, soot, 6)
    pt = pipe.top()
    t.fill((pt[0] + 1, pt[1] + 1, 1, 1), ember, 0)
    spots.append((pt[0] + 1, pt[1] + 1, ember))

    # The body: huge and bare-chested, scarred by burns, a belt of iron rings.
    t.box(body, skin, 10)
    for f in body.faces():
        t.speckle(f, skin_lo, f[2] * f[3] // 4)
        t.speckle(f, skin_hi, f[2] * f[3] // 10)
        t.speckle(f, soot, f[2] * f[3] // 8)
    for f in body.sides():
        t.fill((f[0], f[1] + f[3] - 3, f[2], 2), iron_lo, 6)
        for x in range(0, f[2], 3):
            t.dot(f, x, f[3] - 3, iron_hi)
    bf = body.front()
    for _ in range(3):
        t.crack(bf, (96, 52, 40), 6)
    # The apron: thick old leather, burned through in places, embers caught in the holes.
    t.box(apron, leather, 10)
    for f in apron.faces():
        t.speckle(f, leather_lo, f[2] * f[3] // 4)
        t.speckle(f, leather_hi, f[2] * f[3] // 10)
        t.speckle(f, scorch, f[2] * f[3] // 7)
    af = apron.front()
    for (x, y) in ((3, 6), (8, 10), (5, 12), (9, 4)):
        t.dot(af, x, y, (60, 24, 10))
        spots.append((af[0] + x, af[1] + y, ember))
    for x in range(af[2]):
        if t.rng.random() < 0.4:
            t.clear(af[0] + x, af[1] + af[3] - 1)

    # Arms like anvils: bare, burned, the forearms wrapped in sooty leather.
    t.box(arm, skin, 10)
    for f in arm.sides():
        t.speckle(f, skin_lo, 10)
        t.speckle(f, soot, 8)
        t.fill((f[0], f[1] + 7, f[2], 7), leather_lo, 8)
        t.speckle((f[0], f[1] + 7, f[2], 7), scorch, 6)
    t.fill(arm.bottom(), skin_lo, 6)

    # The hammer: a long ashwood handle, a head of black iron with a glowing crack.
    t.box(handle, wood, 6)
    for f in handle.sides():
        t.speckle(f, wood_lo, 10)
    t.box(hhead, iron_lo, 8)
    for f in hhead.faces():
        t.speckle(f, soot, f[2] * f[3] // 3)
        t.speckle(f, iron, f[2] * f[3] // 6)
    for f in hhead.sides():
        x, y = 1 + t.rng.randrange(f[2] - 2), 0
        for _ in range(f[3]):
            t.dot(f, x, y, (80, 30, 10))
            spots.append((f[0] + x, f[1] + y, ember))
            x = max(0, min(f[2] - 1, x + t.rng.choice((-1, 0, 1))))
            y += 1

    # Legs: leather breeches and iron-shod boots.
    t.box(leg, leather_lo, 8)
    for f in leg.sides():
        t.speckle(f, scorch, 8)
        t.fill((f[0], f[1] + 8, f[2], 4), iron_lo, 6)
    t.fill(leg.bottom(), iron_lo, 4)

    t.save("furnace_master")
    glow("furnace_master", 128, 64, spots)
    # White-hot (phase two): every part of him glowing, brightest where the skin was lightest.
    hot = Tex(128, 64, 5)
    for y in range(64):
        for x in range(128):
            r, g, b, a = t.px[x, y]
            if a == 0:
                continue
            k = 0.35 + 0.65 * (r + g + b) / (3 * 160)
            hot.put(x, y, (255 * min(1, k), 190 * min(1, k), 110 * min(1, k)))
    hot.save("furnace_master_hot")


def bellringer():
    bronze, bronze_lo, bronze_hi = (146, 98, 48), (98, 64, 30), (188, 134, 72)
    verd, verd_lo = (78, 138, 116), (54, 98, 84)
    robe, robe_lo, robe_hi = (92, 90, 86), (60, 58, 56), (118, 116, 110)
    rope, rope_lo = (150, 122, 80), (104, 82, 52)
    flesh, flesh_lo = (156, 160, 150), (110, 114, 108)
    eye = (230, 240, 200)
    t = Tex(128, 64, 4417)
    spots = []
    crown, shoulder, bell, lip = Box(0, 0, 3, 2, 3), Box(16, 0, 6, 3, 6), Box(40, 0, 8, 4, 8), Box(72, 0, 9, 2, 9)
    body, skirt, clapper = Box(0, 16, 8, 12, 5), Box(26, 16, 9, 12, 6), Box(60, 16, 2, 4, 2)
    arm, coil, ropeb, leg = Box(0, 36, 3, 17, 3), Box(14, 36, 4, 4, 4), Box(32, 36, 1, 14, 1), Box(100, 36, 3, 12, 3)

    # The bell: old bronze gone green in streaks, a crack down the front, the mouth dark with two pale lights in it.
    for b in (crown, shoulder, bell, lip):
        t.box(b, bronze, 10)
        for f in b.faces():
            t.speckle(f, bronze_lo, f[2] * f[3] // 5)
            t.speckle(f, bronze_hi, f[2] * f[3] // 10)
        for f in b.sides():
            for _ in range(max(1, f[2] // 3)):
                x = t.rng.randrange(f[2])
                for y in range(t.rng.randrange(1, f[3] + 1)):
                    t.dot(f, x, y, verd if t.rng.random() < 0.7 else verd_lo)
    bf = bell.front()
    t.fill((bf[0] + 1, bf[1] + 2, 6, 2), (16, 12, 8), 2)
    for x in (2, 5):
        t.dot(bf, x, 2, eye)
        spots.append((bf[0] + x, bf[1] + 2, eye))
    t.crack(bf, (50, 30, 14), 5)
    t.crack(shoulder.front(), (50, 30, 14), 3)
    t.fill(lip.bottom(), (14, 10, 8), 2)          # inside the bell: dark
    t.box(clapper, (206, 200, 186), 6)            # 0.188.0: pale worn iron, to be seen and shot at
    for f in clapper.sides():
        t.fill((f[0], f[1] + f[3] - 1, f[2], 1), (236, 96, 52), 4)

    # The robe: ragged grey, darker at the hem, torn.
    for b in (body, skirt):
        t.box(b, robe, 10)
        for f in b.faces():
            t.speckle(f, robe_lo, f[2] * f[3] // 5)
            t.speckle(f, robe_hi, f[2] * f[3] // 12)
    for f in skirt.sides():
        t.fill((f[0], f[1] + f[3] - 3, f[2], 3), robe_lo, 6)
        for x in range(f[2]):
            if t.rng.random() < 0.5:
                t.clear(f[0] + x, f[1] + f[3] - 1)
            if t.rng.random() < 0.25:
                t.clear(f[0] + x, f[1] + f[3] - 2)
    for f in body.sides():                     # a rope belt
        t.fill((f[0], f[1] + f[3] - 2, f[2], 1), rope_lo, 5)

    # Long sleeves and grey hands; the rope.
    t.box(arm, robe, 10)
    for f in arm.sides():
        t.speckle(f, robe_lo, 10)
        t.fill((f[0], f[1] + 14, f[2], 3), flesh, 6)
        t.dot(f, 1, 16, flesh_lo)
    t.fill(arm.bottom(), flesh_lo, 4)
    for b in (coil, ropeb):
        t.box(b, rope, 8)
        for f in b.sides():
            for y in range(0, f[3], 2):
                for x in range(f[2]):
                    t.dot(f, x, y, rope_lo)
    t.box(leg, robe_lo, 6)

    t.save("bellringer")
    glow("bellringer", 128, 64, spots)


def grave_warden():
    cloak, cloak_lo, cloak_hi = (38, 38, 42), (22, 22, 26), (58, 58, 64)
    iron, iron_lo, rust = (78, 74, 72), (44, 42, 42), (112, 66, 40)
    dark = (16, 18, 22)
    stone, stone_lo, stone_hi, moss = (128, 128, 124), (92, 92, 90), (156, 156, 150), (72, 96, 52)
    leather = (58, 44, 32)
    eye = (170, 225, 255)
    t = Tex(128, 64, 6151)
    spots = []
    head, helm, pole = Box(0, 0, 7, 7, 7), Box(28, 0, 9, 9, 9), Box(64, 0, 1, 1, 26)
    body, cloakb, arm, shield = Box(0, 18, 12, 13, 7), Box(38, 27, 13, 18, 1), Box(0, 38, 5, 14, 5), Box(66, 28, 9, 13, 2)
    blade, tip, leg = Box(88, 28, 1, 5, 1), Box(92, 28, 4, 1, 1), Box(100, 30, 5, 12, 5)

    # The head inside the helm: shadow, and two cold lights.
    t.box(head, dark, 4)
    hf = head.front()
    for x in (2, 4):
        t.dot(hf, x, 3, eye)
        spots.append((hf[0] + x, hf[1] + 3, eye))
    # The helm: a cage of rusted iron straps, open between them.
    t.box(helm, iron, 10)
    for f in helm.faces():
        t.speckle(f, rust, f[2] * f[3] // 4)
        t.speckle(f, iron_lo, f[2] * f[3] // 6)
    for f in helm.sides():
        for y in range(1, f[3] - 1):
            for x in range(f[2]):
                if x % 2 == 1 and y not in (4,):
                    t.clear(f[0] + x, f[1] + y)
    for f in (helm.top(),):
        for y in range(1, f[3] - 1):
            for x in range(1, f[2] - 1):
                if (x + y) % 3:
                    t.clear(f[0] + x, f[1] + y)
    t.fill(helm.bottom(), (0, 0, 0), 0)
    hb = helm.bottom()
    for y in range(hb[3]):
        for x in range(hb[2]):
            t.clear(hb[0] + x, hb[1] + y)

    # 0.188.0: the padlock at the back of the helm: old brass, a black keyhole, glowing faintly round it.
    lock = Box(24, 50, 5, 5, 2)
    t.box(lock, (196, 148, 52), 8)
    lb = lock.back()
    for x, y in ((2, 1), (2, 2), (2, 3), (1, 2), (3, 2)):
        t.dot(lb, x, y, (14, 10, 8))
    for x, y in ((0, 0), (4, 0), (0, 4), (4, 4)):
        t.dot(lb, x, y, (120, 84, 30))
        spots.append((lb[0] + x, lb[1] + y, (255, 214, 110)))

    # The body and cloak: heavy black mourning cloth over a leather jerkin, a ring of keys at the belt.
    t.box(body, cloak, 8)
    for f in body.faces():
        t.speckle(f, cloak_lo, f[2] * f[3] // 4)
        t.speckle(f, cloak_hi, f[2] * f[3] // 10)
    bf = body.front()
    t.fill((bf[0] + 3, bf[1] + 1, 6, 9), leather, 8)
    t.fill((bf[0], bf[1] + 10, bf[2], 1), leather, 4)
    for x in (4, 5, 7):
        t.dot(bf, x, 11, iron)
    t.box(cloakb, cloak_lo, 6)
    for f in cloakb.faces():
        t.speckle(f, cloak, f[2] * f[3] // 5)
    cf = cloakb.front()
    for x in range(cf[2]):
        if t.rng.random() < 0.5:
            t.clear(cf[0] + x, cf[1] + cf[3] - 1)
    cb = cloakb.back()
    for x in range(cb[2]):
        if t.rng.random() < 0.5:
            t.clear(cb[0] + x, cb[1] + cb[3] - 1)

    # Arms in the cloak's sleeves, iron gauntlets.
    t.box(arm, cloak, 8)
    for f in arm.sides():
        t.speckle(f, cloak_lo, 10)
        t.fill((f[0], f[1] + 9, f[2], 5), iron, 8)
        t.speckle((f[0], f[1] + 9, f[2], 5), rust, 4)
    t.fill(arm.bottom(), iron_lo, 4)

    # The tombstone shield: weathered stone, mossy at the foot, a worn cross cut in it, its top corners rounded off.
    t.box(shield, stone, 10)
    for f in shield.faces():
        t.speckle(f, stone_lo, f[2] * f[3] // 4)
        t.speckle(f, stone_hi, f[2] * f[3] // 10)
    for f in (shield.front(), shield.back()):
        t.fill((f[0], f[1] + f[3] - 3, f[2], 3), moss, 10)
        for (x, y) in ((0, 0), (1, 0), (0, 1), (f[2] - 1, 0), (f[2] - 2, 0), (f[2] - 1, 1)):
            t.clear(f[0] + x, f[1] + y)
        for y in range(2, 9):
            t.dot(f, 4, y, stone_lo)
        for x in range(2, 7):
            t.dot(f, x, 4, stone_lo)

    # The grave hook: black iron, rusted at the blade.
    t.box(pole, iron_lo, 6)
    for f in pole.sides():
        t.speckle(f, iron, 10)
    for b in (blade, tip):
        t.box(b, iron, 8)
        for f in b.faces():
            t.speckle(f, rust, 2)

    t.box(leg, cloak_lo, 6)
    for f in leg.sides():
        t.fill((f[0], f[1] + 8, f[2], 4), iron_lo, 6)
    t.fill(leg.bottom(), iron_lo, 4)

    t.save("grave_warden")
    glow("grave_warden", 128, 64, spots)


import sys
if sys.argv[1:] == ["tollkeeper"]:
    tollkeeper()
elif sys.argv[1:] == ["sexton"]:
    sexton()
elif sys.argv[1:] == ["old_gardener"]:
    old_gardener()
elif sys.argv[1:] == ["furnace_master"]:
    furnace_master()
elif sys.argv[1:] == ["bellringer"]:
    bellringer()
elif sys.argv[1:] == ["grave_warden"]:
    grave_warden()
else:
    stonewarden()
    frostwarden()
    tollkeeper()
    sexton()
    old_gardener()
    furnace_master()
    bellringer()
    grave_warden()
print("skins written to", OUT)
