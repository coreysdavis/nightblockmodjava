"""Paints Nightblock's monster skins from scratch (no vanilla art is used).
Run from the project folder:  python tools/make_textures.py
Layouts follow the vanilla model UVs: humanoid 64x64 (extra parts in the lower half), wolf 64x32, spider 64x32.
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
        """Flat colour with grain, a little darker along the bottom and right edge."""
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

    def bands(self, rect, c, every, offset=0, vertical=False):
        x0, y0, w, h = rect
        for y in range(h):
            for x in range(w):
                if ((x if vertical else y) + offset) % every == 0:
                    self.put(x0 + x, y0 + y, c)

    def save(self, name):
        self.img.save(os.path.join(OUT, name + ".png"))


# humanoid parts
HEAD = Box(0, 0, 8, 8, 8)
HAT = Box(32, 0, 8, 8, 8)
BODY = Box(16, 16, 8, 12, 4)
ARM = Box(40, 16, 4, 12, 4)
LEG = Box(0, 16, 4, 12, 4)


def humanoid(seed, skin, shirt, trousers, sleeve_rows=4, bare_feet=True):
    t = Tex(64, 64, seed)
    t.box(HEAD, skin)
    t.box(BODY, shirt)
    t.box(ARM, skin)
    t.box(LEG, trousers)
    for f in ARM.sides():
        t.fill((f[0], f[1], f[2], sleeve_rows), shirt)
    t.fill(ARM.top(), shirt)
    if bare_feet:
        for f in LEG.sides():
            t.fill((f[0], f[1] + 10, f[2], 2), skin)
        t.fill(LEG.bottom(), skin)
    return t


def eyes(name, w, h, spots):
    """A glow layer: transparent except for the listed (x, y, colour) pixels."""
    t = Tex(w, h, 1)
    for x, y, c in spots:
        t.put(x, y, c)
    t.save(name + "_eyes")


def dark(c, k=0.6):
    return (c[0] * k, c[1] * k, c[2] * k)


def face(t, skin, socket, eye, mouth, teeth=None, eye_row=3, mouth_row=6):
    f = HEAD.front()
    for x in (1, 2, 5, 6):
        t.dot(f, x, eye_row, socket)
    t.dot(f, 2, eye_row, eye)
    t.dot(f, 5, eye_row, eye)
    t.dot(f, 3, eye_row + 1, dark(skin, 0.8))
    t.dot(f, 4, eye_row + 1, dark(skin, 0.8))
    for x in range(2, 6):
        t.dot(f, x, mouth_row, mouth)
    if teeth:
        t.dot(f, 2, mouth_row, teeth)
        t.dot(f, 4, mouth_row, teeth)
    fx, fy = f[0], f[1]
    return [(fx + 2, fy + eye_row), (fx + 5, fy + eye_row)]


# ---------------------------------------------------------------- Bomber
def bomber():
    skin, shirt, trousers = (122, 140, 104), (150, 128, 84), (62, 58, 52)
    red, band, fuse = (176, 44, 36), (58, 30, 26), (222, 202, 124)
    glow = (255, 190, 60)
    t = humanoid(11, skin, shirt, trousers)
    for f in HEAD.sides():
        t.fill((f[0], f[1], f[2], 2), (170, 40, 34), 6)      # bandana
    t.fill(HEAD.top(), (150, 34, 30), 6)
    spots = [(x, y, glow) for x, y in face(t, skin, (30, 26, 22), (250, 200, 80), (40, 20, 18), (214, 206, 180))]
    t.speckle(HEAD.front(), (60, 58, 52), 5)                 # soot
    bf = BODY.front()
    for i in range(8):                                        # strap across the chest
        t.dot(bf, i, 1 + i, (84, 56, 34))
        t.dot(bf, i, 2 + i, (64, 42, 26))
    t.fill((bf[0], bf[1] + 10, 8, 1), (40, 34, 28), 4)       # belt
    pack = Box(0, 32, 8, 10, 4)
    t.box(pack, red, 8)
    for f in pack.sides():
        t.bands(f, dark(red, 0.72), 2, vertical=True)        # separate sticks
        t.fill((f[0], f[1] + 2, f[2], 1), band, 4)
        t.fill((f[0], f[1] + 7, f[2], 1), band, 4)
    t.fill(pack.top(), (206, 180, 120), 8)
    chest = Box(24, 32, 6, 5, 2)
    t.box(chest, red, 8)
    for f in chest.sides():
        t.bands(f, dark(red, 0.72), 2, vertical=True)
        t.fill((f[0], f[1] + 2, f[2], 1), band, 4)
    fz = Box(40, 32, 1, 4, 1)
    t.box(fz, fuse, 6)
    for f in fz.sides():
        t.put(f[0], f[1], (255, 150, 40))
        spots.append((f[0], f[1], (255, 170, 50)))
    spots.append((fz.top()[0], fz.top()[1], (255, 220, 120)))
    t.save("bomber")
    eyes("bomber", 64, 64, spots)


# ---------------------------------------------------------------- Rotgut
def rotgut():
    skin, pants = (118, 168, 72), (84, 62, 84)
    pus, glow = (226, 214, 92), (190, 255, 90)
    t = humanoid(22, skin, skin, pants, sleeve_rows=0)
    spots = [(x, y, glow) for x, y in face(t, skin, (40, 60, 24), (210, 250, 110), (50, 30, 40), (200, 196, 150))]
    t.speckle(HEAD.front(), pus, 3)
    for f in BODY.sides():
        t.speckle(f, dark(skin, 0.75), 8)
        t.speckle(f, pus, 3)
    for f in ARM.sides():
        t.speckle(f, dark(skin, 0.75), 5)
    belly = Box(0, 32, 10, 8, 5)
    t.box(belly, (150, 190, 90), 10)
    bf = belly.front()
    t.stamp(bf, ["..........",
                 "..p....d..",
                 ".....p....",
                 ".d........",
                 "....dd..p.",
                 "..p.dd....",
                 ".......d..",
                 ".........."], {"p": pus, "d": dark(skin, 0.6)})
    spots += [(bf[0] + 2, bf[1] + 1, glow), (bf[0] + 5, bf[1] + 2, glow), (bf[0] + 8, bf[1] + 4, glow), (bf[0] + 2, bf[1] + 5, glow)]
    for f in (belly.left(), belly.right(), belly.top()):
        t.speckle(f, pus, 3)
    boil = Box(30, 32, 3, 2, 3)
    t.box(boil, pus, 12)
    spots.append((boil.top()[0] + 1, boil.top()[1] + 1, glow))
    back = Box(0, 46, 4, 4, 2)
    t.box(back, (150, 190, 90), 10)
    t.speckle(back.back(), pus, 4)
    t.save("rotgut")
    eyes("rotgut", 64, 64, spots)


# ---------------------------------------------------------------- Wailer
def wailer():
    skin, dress, hair, void = (196, 200, 204), (58, 62, 92), (28, 26, 34), (10, 8, 12)
    glow = (150, 220, 255)
    t = humanoid(33, skin, dress, dress, sleeve_rows=7, bare_feet=True)
    f = HEAD.front()
    t.stamp(f, ["hhhhhhhh",
                "hh....hh",
                "h......h",
                ".vv..vv.",
                ".vv..vv.",
                "........",
                "..vvvv..",
                "..vvvv.."], {"h": hair, "v": void})
    spots = [(f[0] + 2, f[1] + 3, glow), (f[0] + 5, f[1] + 3, glow)]
    for s in (HEAD.left(), HEAD.right(), HEAD.back(), HEAD.top()):
        t.fill(s, hair, 6)
    # ragged hem: holes at the bottom of the dress and sleeves
    for s in LEG.sides():
        for x in range(s[2]):
            if t.rng.random() < 0.5:
                t.put(s[0] + x, s[1] + 9, skin)
    for s in BODY.sides():
        t.speckle(s, dark(dress, 0.7), 10)
    jaw = Box(0, 32, 6, 4, 2)
    t.box(jaw, skin, 8)
    t.stamp(jaw.front(), ["vvvvvv",
                          "vvvvvv",
                          "vvvvvv",
                          ".vvvv."], {"v": void})
    hb = Box(16, 32, 8, 10, 1)
    t.box(hb, hair, 6)
    bk = hb.back()
    for x in range(8):                                        # uneven ends
        for y in range(10 - t.rng.randint(0, 3), 10):
            t.clear(bk[0] + x, bk[1] + y)
            t.clear(hb.front()[0] + (7 - x), hb.front()[1] + y)
    t.save("wailer")
    eyes("wailer", 64, 64, spots)


# ---------------------------------------------------------------- Brute
def brute():
    skin, pants = (86, 104, 70), (52, 48, 44)
    iron, rust, rivet = (122, 126, 132), (140, 84, 52), (66, 68, 74)
    glow = (255, 60, 40)
    t = humanoid(44, skin, skin, pants, sleeve_rows=0, bare_feet=False)
    spots = [(x, y, glow) for x, y in face(t, skin, (26, 20, 18), (255, 80, 50), (30, 18, 16), (214, 206, 180))]
    bf = BODY.front()
    t.stamp(bf, ["........",
                 ".s....s.",
                 "..s..s..",
                 "........",
                 "...ss...",
                 "........",
                 ".s......",
                 "..s...s.",
                 "......s.",
                 "........",
                 "bbbbbbbb",
                 "........"], {"s": dark(skin, 0.62), "b": (36, 30, 26)})
    for f in LEG.sides():
        t.fill((f[0], f[1] + 9, f[2], 3), (40, 36, 34), 6)   # boots
    helm = Box(0, 32, 8, 8, 8)
    t.box(helm, iron, 9)
    for f in helm.faces():
        t.speckle(f, rust, 9)
    hf = helm.front()
    t.stamp(hf, ["r......r",
                 "........",
                 "........",
                 ".    ...",
                 "...  ...",
                 "..|..|..",
                 "..|..|..",
                 "r......r"], {"r": rivet, "|": rivet})
    t.clear(hf[0] + 5, hf[1] + 3); t.clear(hf[0] + 6, hf[1] + 3)
    t.put(hf[0] + 3, hf[1] + 3, iron); t.put(hf[0] + 4, hf[1] + 3, iron)
    t.put(hf[0] + 3, hf[1] + 4, iron); t.put(hf[0] + 4, hf[1] + 4, iron)
    t.clear(hf[0] + 1, hf[1] + 3); t.clear(hf[0] + 2, hf[1] + 3)
    plate = Box(32, 32, 8, 12, 4)
    t.box(plate, iron, 9)
    for f in plate.faces():
        t.speckle(f, rust, 10)
    pf = plate.front()
    t.stamp(pf, ["r......r",
                 "........",
                 "...rr...",
                 "..rRRr..",
                 "..rRRr..",
                 "...rr...",
                 "........",
                 "r......r"], {"r": rivet, "R": rust})
    for f in plate.sides():                                   # the plate stops at the ribs
        for y in range(8, 12):
            for x in range(f[2]):
                t.clear(f[0] + x, f[1] + y)
    for u in (0, 22):
        sh = Box(u, 48, 5, 5, 6)
        t.box(sh, iron, 9)
        for f in sh.faces():
            t.speckle(f, rust, 5)
        t.dot(sh.top(), 2, 2, rivet)
    t.save("brute")
    eyes("brute", 64, 64, spots)


# ---------------------------------------------------------------- Gravecaller
def gravecaller():
    bone, robe, trim = (220, 214, 196), (72, 40, 100), (212, 172, 64)
    glow = (120, 255, 140)
    t = humanoid(55, bone, robe, (40, 26, 56), sleeve_rows=0, bare_feet=True)
    f = HEAD.front()
    t.stamp(f, ["........",
                "........",
                ".dd..dd.",
                ".dd..dd.",
                "...dd...",
                "........",
                ".dbdbdb.",
                "..d.d.d."], {"d": (24, 20, 26), "b": bone})
    spots = [(f[0] + 1, f[1] + 3, glow), (f[0] + 2, f[1] + 3, glow), (f[0] + 5, f[1] + 3, glow), (f[0] + 6, f[1] + 3, glow)]
    for s in ARM.sides():
        t.bands((s[0], s[1], s[2], 12), dark(bone, 0.7), 3, offset=1)   # finger / arm bones
    hood = Box(0, 32, 8, 8, 8)
    t.box(hood, robe, 8)
    hf = hood.front()
    t.stamp(hf, ["tttttttt",
                 "t      t",
                 "t      t",
                 "t      t",
                 "t      t",
                 "t      t",
                 "t      t",
                 "tt    tt"], {"t": trim})
    body = Box(32, 32, 8, 12, 4)
    t.box(body, robe, 8)
    bf = body.front()
    t.stamp(bf, ["...tt...",
                 "...tt...",
                 "..t..t..",
                 "..t..t..",
                 "...tt...",
                 "...tt...",
                 "...tt...",
                 "...tt...",
                 "tttttttt",
                 "........",
                 "........",
                 "........"], {"t": trim})
    for u in (0, 16):
        sk = Box(u, 48, 4, 10, 4)
        t.box(sk, robe, 8)
        for s in sk.sides():
            t.fill((s[0], s[1] + 8, s[2], 1), trim, 6)
            for x in range(s[2]):
                if t.rng.random() < 0.4:
                    t.clear(s[0] + x, s[1] + 9)
    for u in (32, 48):
        sl = Box(u, 48, 4, 9, 4)
        t.box(sl, robe, 8)
        for s in sl.sides():
            t.fill((s[0], s[1] + 8, s[2], 1), trim, 6)
    t.save("gravecaller")
    eyes("gravecaller", 64, 64, spots)


# ---------------------------------------------------------------- Risen
def risen():
    skin, rag = (150, 196, 190), (96, 128, 128)
    glow = (200, 255, 250)
    t = humanoid(66, skin, rag, dark(rag, 0.8), sleeve_rows=2)
    spots = [(x, y, glow) for x, y in face(t, skin, (40, 70, 70), (220, 255, 250), (36, 60, 62))]
    for s in BODY.sides() + LEG.sides():
        t.speckle(s, skin, 7)                                 # torn cloth
        t.speckle(s, (70, 60, 44), 5)                          # grave dirt
    t.speckle(HEAD.front(), (70, 60, 44), 4)
    t.save("risen")
    eyes("risen", 64, 64, spots)


# ---------------------------------------------------------------- Night Hound (wolf UVs)
def hound(name="night_hound", ember=(206, 84, 30), glow=(255, 130, 40), eye=(255, 150, 50), mark_glow=(200, 70, 20)):
    fur = (40, 38, 44)
    t = Tex(64, 32, 77)
    head, nose, ear = Box(0, 0, 6, 6, 4), Box(0, 10, 3, 3, 4), Box(16, 14, 2, 2, 1)
    body, mane, leg, tail = Box(18, 14, 6, 9, 6), Box(21, 0, 8, 6, 7), Box(0, 18, 2, 8, 2), Box(9, 18, 2, 8, 2)
    spots = []
    for b in (head, nose, ear, body, mane, leg, tail):
        t.box(b, fur, 7)
    t.fill(nose.front(), (20, 18, 22), 4)
    hf = head.front()
    for x in (1, 4):
        t.dot(hf, x, 2, eye)
        spots.append((hf[0] + x, hf[1] + 2, glow))
    t.dot(hf, 2, 5, (230, 226, 210)); t.dot(hf, 3, 5, (230, 226, 210))    # teeth
    for b in (body, mane):
        for f in b.faces():
            for y in range(f[3]):
                for x in range(f[2]):
                    if (x + 2 * y) % 5 == 0 and t.rng.random() < 0.8:
                        t.put(f[0] + x, f[1] + y, ember)
                        spots.append((f[0] + x, f[1] + y, mark_glow))
    for f in leg.sides():
        t.fill((f[0], f[1] + 6, f[2], 2), (24, 22, 26), 4)
    for f in tail.sides():
        t.fill((f[0], f[1] + 6, f[2], 2), ember, 8)
    t.save(name)
    eyes(name, 64, 32, spots)


def hound_tame():
    """A Night Hound someone tamed with a Night Bone (0.38.0): the embers have cooled to moonlight blue."""
    hound("night_hound_tame", ember=(70, 140, 210), glow=(140, 220, 255), eye=(170, 230, 255), mark_glow=(60, 130, 210))


# ---------------------------------------------------------------- Leaper (spider UVs)
def leaper():
    shell, mark, legc = (206, 196, 170), (140, 30, 30), (70, 50, 44)
    glow = (255, 50, 50)
    t = Tex(64, 32, 88)
    head, neck, body, leg = Box(32, 4, 8, 8, 8), Box(0, 0, 6, 6, 6), Box(0, 12, 10, 8, 12), Box(18, 0, 16, 2, 2)
    t.box(head, shell, 9)
    t.box(neck, dark(shell, 0.8), 9)
    t.box(body, shell, 9)
    t.box(leg, legc, 8)
    for f in leg.sides():
        t.bands(f, dark(legc, 0.6), 4, vertical=True)
    top = body.top()
    t.stamp(top, ["..........",
                  "....mm....",
                  "...mmmm...",
                  "....mm....",
                  ".m..mm..m.",
                  "..mmmmmm..",
                  ".m..mm..m.",
                  "....mm....",
                  "...mmmm...",
                  "..mm..mm..",
                  "..........",
                  ".........."], {"m": mark})
    for f in body.sides():
        t.speckle(f, mark, 8)
    hf = head.front()
    t.stamp(hf, ["........",
                 "........",
                 ".e.ee.e.",
                 "........",
                 "..e..e..",
                 "........",
                 ".ff..ff.",
                 ".f....f."], {"e": (255, 70, 60), "f": (60, 30, 28)})
    spots = [(hf[0] + x, hf[1] + y, glow) for x, y in ((1, 2), (3, 2), (4, 2), (6, 2), (2, 4), (5, 4))]
    t.save("leaper")
    eyes("leaper", 64, 32, spots)


# ---------------------------------------------------------------- Juggernaut (boss)
def juggernaut():
    skin, pants = (70, 74, 82), (38, 36, 40)
    iron, soot, rivet = (88, 90, 98), (34, 32, 36), (52, 54, 60)
    fire, hot, core = (255, 122, 30), (255, 200, 80), (255, 240, 170)
    t = humanoid(101, skin, skin, pants, sleeve_rows=0, bare_feet=False)
    spots = [(x, y, hot) for x, y in face(t, skin, (20, 18, 20), fire, (24, 18, 18), (200, 196, 180))]
    for f in BODY.sides() + ARM.sides():
        t.speckle(f, soot, 9)
        t.speckle(f, dark(skin, 0.7), 6)
    bf = BODY.front()
    t.stamp(bf, ["........",
                 "........",
                 "........",
                 "........",
                 "........",
                 "........",
                 "........",
                 "........",
                 ".s....s.",
                 "..s..s..",
                 "bbbbbbbb",
                 "........"], {"s": dark(skin, 0.6), "b": (26, 22, 22)})
    for f in ARM.sides():                                      # glowing cracks down the arms
        for y in (5, 6, 7):
            t.dot(f, 1 + (y % 2), y, fire)
            spots.append((f[0] + 1 + (y % 2), f[1] + y, fire))
        t.fill((f[0], f[1] + 9, f[2], 3), iron, 8)             # iron fists
    for f in LEG.sides():
        t.fill((f[0], f[1] + 8, f[2], 4), soot, 6)             # boots
    furnace = Box(0, 32, 8, 7, 3)
    t.box(furnace, iron, 8)
    ff = furnace.front()
    t.stamp(ff, ["r......r",
                 ".bbbbbb.",
                 ".bfhfhb.",
                 ".bhchcb.",
                 ".bfhfhb.",
                 ".bbbbbb.",
                 "r......r"], {"r": rivet, "b": soot, "f": fire, "h": hot, "c": core})
    for y in range(2, 5):
        for x in range(2, 6):
            spots.append((ff[0] + x, ff[1] + y, hot if (x + y) % 2 else fire))
    helm = Box(24, 32, 8, 8, 8)
    t.box(helm, iron, 8)
    for f in helm.faces():
        t.speckle(f, soot, 8)
    hf = helm.front()
    t.stamp(hf, ["r..rr..r",
                 "........",
                 "........",
                 ".  ..  .",
                 "........",
                 ".|.||.|.",
                 ".|.||.|.",
                 "r......r"], {"r": rivet, "|": soot})
    for u in (0, 22):
        sh = Box(u, 48, 5, 5, 6)
        t.box(sh, iron, 8)
        for f in sh.faces():
            t.speckle(f, soot, 5)
        t.dot(sh.top(), 2, 1, rivet); t.dot(sh.top(), 2, 4, rivet)
    stack = Box(44, 48, 2, 7, 2)
    t.box(stack, soot, 6)
    t.fill(stack.top(), fire, 20)
    for f in stack.sides():
        t.fill((f[0], f[1], f[2], 1), hot, 16)
        spots += [(f[0] + x, f[1], fire) for x in range(f[2])]
    top = stack.top()
    spots += [(top[0] + x, top[1] + y, hot) for x in range(2) for y in range(2)]
    t.save("juggernaut")
    eyes("juggernaut", 64, 64, spots)


# ---------------------------------------------------------------- Reaper King (boss)
def reaper_king():
    bone, robe, trim, gold = (206, 204, 196), (22, 22, 30), (150, 80, 235), (226, 186, 60)
    glow = (190, 110, 255)
    t = humanoid(111, bone, (40, 38, 44), (30, 28, 34), sleeve_rows=0, bare_feet=True)
    f = HEAD.front()
    t.stamp(f, ["........",
                "........",
                ".dd..dd.",
                ".de..ed.",
                "...dd...",
                "........",
                "dbdbdbdb",
                ".d.d.d.d"], {"d": (16, 14, 20), "b": bone, "e": glow})
    spots = [(f[0] + 2, f[1] + 3, glow), (f[0] + 5, f[1] + 3, glow)]
    for s in HEAD.sides()[0:1] + HEAD.sides()[2:]:
        t.speckle(s, dark(bone, 0.75), 8)
    bf = BODY.front()
    t.stamp(bf, ["bbbbbbbb",
                 "...bb...",
                 "bbbbbbbb",
                 "...bb...",
                 "bbbbbbbb",
                 "...bb...",
                 ".bbbbbb.",
                 "...bb...",
                 "...bb...",
                 "..bbbb..",
                 ".bbbbbb.",
                 "........"], {"b": bone})
    for s in ARM.sides() + LEG.sides():
        t.bands((s[0], s[1], s[2], 12), (36, 34, 40), 3, offset=1)
    crown = Box(0, 32, 8, 3, 8)
    t.box(crown, gold, 10)
    for s in crown.sides():
        for x in range(s[2]):
            if x % 2 == 1:
                t.clear(s[0] + x, s[1])                       # points
        t.dot(s, s[2] // 2, 2, trim)
        spots.append((s[0] + s[2] // 2, s[1] + 2, glow))
    ct = crown.top()
    for y in range(1, 7):
        for x in range(1, 7):
            t.clear(ct[0] + x, ct[1] + y)                     # open crown
    cb = crown.bottom()
    for y in range(8):
        for x in range(8):
            t.clear(cb[0] + x, cb[1] + y)
    body = Box(32, 32, 8, 12, 4)
    t.box(body, robe, 6)
    rf = body.front()
    t.stamp(rf, ["tt    tt",
                 ".t    t.",
                 ".t    t.",
                 ".t    t.",
                 ".tt  tt.",
                 "..t  t..",
                 "..t  t..",
                 "..tttt..",
                 "gggggggg",
                 "...tt...",
                 "...tt...",
                 "...tt..."], {"t": trim, "g": gold})
    for u in (0, 16):
        sk = Box(u, 48, 4, 10, 4)
        t.box(sk, robe, 6)
        for s in sk.sides():
            t.fill((s[0], s[1] + 8, s[2], 1), trim, 6)
            for x in range(s[2]):
                if t.rng.random() < 0.5:
                    t.clear(s[0] + x, s[1] + 9)
    for u in (32, 48):
        sl = Box(u, 48, 4, 9, 4)
        t.box(sl, robe, 6)
        for s in sl.sides():
            t.fill((s[0], s[1], s[2], 1), gold, 8)
            t.fill((s[0], s[1] + 8, s[2], 1), trim, 6)
    t.save("reaper_king")
    eyes("reaper_king", 64, 64, spots)


# ---------------------------------------------------------------- Sentry Gun
def sentry():
    """0.42.0: a tripod turret - three splayed legs, a dark gun head with a short barrel and an amber lamp, and a red
    ammo drum on its back. The drum's two gauges (glow layer) shrink as the ammo runs down. UVs match ClientModels.sentry()."""
    gun, steel, edge = (58, 61, 68), (98, 103, 112), (36, 38, 43)
    red, rib, amber = (192, 54, 42), (128, 30, 30), (255, 186, 40)
    t = Tex(64, 64, 121)
    head, barrel, drum = Box(0, 0, 7, 7, 8), Box(32, 0, 3, 3, 5), Box(0, 16, 10, 7, 7)
    column, leg, foot, gauge, hub = Box(36, 16, 3, 9, 3), Box(48, 16, 2, 13, 2), Box(48, 32, 3, 2, 4), Box(0, 32, 1, 5, 3), Box(0, 42, 5, 3, 5)
    t.box(head, gun, 6)
    for side in (head.right(), head.left()):
        t.fill((side[0] + 2, side[1] + 1, side[2] - 3, side[3] - 2), rib, 6)   # red cheek panels
    hf = head.front()
    t.fill((hf[0], hf[1] + hf[3] - 1, hf[2], 1), edge, 3)
    t.dot(hf, 5, 4, amber)
    t.dot(hf, 5, 5, dark(amber, 0.7))
    t.box(barrel, edge, 4)
    bf = barrel.front()
    t.fill((bf[0] + 1, bf[1] + 1, 1, 1), (12, 12, 14), 0)                     # the bore
    t.box(drum, red, 8)
    for side in drum.sides():
        t.bands(side, rib, 2, 1, vertical=True)
    dt = drum.top()
    t.fill(dt, (150, 154, 160), 6)
    t.fill((dt[0] + 3, dt[1] + 2, 4, 3), (70, 72, 78), 3)                       # hatch
    t.dot(dt, 5, 3, edge)
    t.box(column, steel, 8)
    t.box(hub, gun, 6)
    t.box(leg, steel, 8)
    for side in leg.sides():
        t.fill((side[0], side[1] + 6, side[2], 1), edge, 3)                       # knee joint
    t.box(foot, gun, 5)
    t.box(gauge, amber, 4)
    spots = [(hf[0] + 5, hf[1] + 4, amber), (hf[0] + 5, hf[1] + 5, dark(amber, 0.8))]
    for f in gauge.faces():
        for y in range(f[3]):
            for x in range(f[2]):
                spots.append((f[0] + x, f[1] + y, (255, 196 - 8 * y, 60)))
    t.save("sentry")
    eyes("sentry", 64, 64, spots)
    # the kit's inventory icon
    global OUT
    keep = OUT
    OUT = os.path.join(os.path.dirname(OUT), "item")
    os.makedirs(OUT, exist_ok=True)
    i = Tex(16, 16, 131)
    i.stamp((0, 0, 16, 16), ["                ",
                             "      rrrr      ",
                             "     rRrRrr     ",
                             "  bbgggRrRrr    ",
                             "  bbggaggrrr    ",
                             "     ggggg      ",
                             "       s        ",
                             "      sss       ",
                             "      sss       ",
                             "     s s s      ",
                             "    s  s  s     ",
                             "    s  s  s     ",
                             "   s   s   s    ",
                             "  gg   gg  gg   ",
                             "                ",
                             "                "], {"s": steel, "g": gun, "b": edge, "r": red, "R": rib, "a": amber})
    i.save("sentry_kit")
    OUT = keep


def coffinwright():
    """The Coffinwright (0.47.0): a hooded ghost - see CoffinwrightModel for the boxes. Partly see-through."""
    t = Tex(64, 64, 4711)
    def ap(x, y, c, a):
        if 0 <= x < t.w and 0 <= y < t.h:
            t.px[x, y] = (max(0, min(255, int(c[0]))), max(0, min(255, int(c[1]))), max(0, min(255, int(c[2]))), max(0, min(255, int(a))))
    def afill(rect, c, a, noise=10, fade=0.0, ragged=0):
        x0, y0, w, h = rect
        for y in range(h):
            for x in range(w):
                if ragged and y >= h - ragged and t.rng.random() < (y - (h - ragged) + 1) / (ragged + 1.5):
                    t.clear(x0 + x, y0 + y)
                    continue
                n = t.rng.randint(-noise, noise)
                ap(x0 + x, y0 + y, (c[0] + n, c[1] + n, c[2] + n), a * (1 - fade * y / max(1, h - 1)))
    hood, robe, bone = (30, 28, 36), (190, 196, 204), (176, 170, 160)
    HOODB, BODYB = Box(0, 0, 9, 9, 9), Box(0, 18, 8, 10, 5)
    RA, LA, RF, LF = Box(36, 0, 3, 14, 3), Box(48, 0, 3, 14, 3), Box(36, 18, 3, 5, 1), Box(46, 18, 3, 5, 1)
    T1, T2, T3 = Box(0, 34, 7, 6, 4), Box(24, 34, 5, 6, 3), Box(42, 34, 3, 6, 2)
    for f in HOODB.faces():
        afill(f, hood, 255, 6)
    # The face: a hollow in the hood, nearly black, the rim of the hood pale; a long gaping mouth.
    f = HOODB.front()
    for y in range(9):
        for x in range(9):
            if 1 <= x <= 7 and 2 <= y <= 8:
                ap(f[0] + x, f[1] + y, (6, 5, 9), 255)
            elif y == 1 or x in (0, 8):
                ap(f[0] + x, f[1] + y, (70, 68, 78), 255)
    for x, y in ((2, 4), (6, 4)):
        ap(f[0] + x, f[1] + y, (210, 226, 232), 255)
    for y in (6, 7, 8):
        for x in (4,) if y == 8 else (3, 4, 5):
            ap(f[0] + x, f[1] + y, (2, 1, 2), 255)
    for x in (3, 5):
        ap(f[0] + x, f[1] + 6, (200, 196, 186), 255)
    # Robe: pale, see-through, with darker tatters running down it.
    for fc in BODYB.faces():
        afill(fc, robe, 205, 12)
        for x in range(0, fc[2], 3):
            for y in range(fc[3]):
                if t.rng.random() < 0.5:
                    ap(fc[0] + x, fc[1] + y, (150, 156, 166), 205)
    # The wisps: fading out, ragged at the ends.
    for b, a, rag in ((T1, 190, 0), (T2, 150, 1), (T3, 110, 3)):
        for fc in b.faces():
            afill(fc, robe, a, 14, 0.25, rag if fc in b.sides() else 0)
    # Arms: grey bone wrapped in strips; fingers darkening to black tips.
    for b in (RA, LA):
        for fc in b.faces():
            afill(fc, bone, 255, 10)
        for fc in b.sides():
            for y in range(1, fc[3], 3):
                for x in range(fc[2]):
                    ap(fc[0] + x, fc[1] + y, (120, 116, 112), 255)
    for b in (RF, LF):
        for fc in b.faces():
            afill(fc, (130, 122, 114), 255, 8)
        for fc in b.sides():
            for x in range(fc[2]):
                ap(fc[0] + x, fc[1] + fc[3] - 1, (18, 14, 14), 255)
                ap(fc[0] + x, fc[1] + fc[3] - 2, (60, 52, 48), 255)
    # The shroud behind: a flat ragged sheet, greyer, more see-through.
    for rect in ((0, 46, 9, 16), (9, 46, 9, 16)):
        afill(rect, (150, 154, 164), 160, 14, 0.4, 5)
    t.save("coffinwright")
    e = Tex(64, 64, 1)
    for x, y in ((2, 4), (6, 4)):
        e.put(f[0] + x, f[1] + y, (190, 236, 255))
    e.save("coffinwright_eyes")
    # Its board: pale, axe-cut planks, seams, the odd nail.
    global OUT
    keep = OUT
    OUT = "src/main/resources/assets/nightblock/textures/block"
    b = Tex(16, 16, 99)
    b.fill((0, 0, 16, 16), (204, 196, 180), 8, 1.0)
    for y in (3, 7, 11, 15):
        for x in range(16):
            b.put(x, y, (126, 116, 104))
    for row in range(4):
        x = b.rng.randrange(2, 13)
        for k in range(3):
            b.put(x + k, row * 4 + 1 + (k % 2), (160, 150, 136))
        b.put(b.rng.choice((1, 14)), row * 4 + 1, (70, 70, 76))
    for y in range(16):
        for x in range(16):
            if (x * 7 + y * 3 + (y // 4) * 5) % 11 == 0:
                c = b.px[x, y]
                b.put(x, y, (c[0] - 14, c[1] - 14, c[2] - 12))
    b.save("coffin_board")
    OUT = keep


def coldfire():
    """Coldfire (0.50.0): Psycoke (a cold black lump with a green frost) and the Coldfire Torch (pale coffin-wood, green flame)."""
    import os as _os
    from PIL import Image as _Im
    rng = random.Random(5150)
    base = "src/main/resources/assets/nightblock/textures"
    t = _Im.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            if x in (7, 8) and 8 <= y <= 15:
                c = (196, 188, 172) if x == 7 else (150, 142, 128)
                if y in (11, 14):
                    c = (120, 112, 100)
                t.putpixel((x, y), c + (255,))
    for (x, y, c) in ((7, 6, (210, 255, 200)), (8, 6, (150, 250, 160)), (7, 7, (120, 235, 130)), (8, 7, (70, 200, 100)),
                      (7, 5, (90, 220, 120)), (8, 5, (60, 170, 90))):
        t.putpixel((x, y), c + (255,))
    t.save(_os.path.join(base, "block", "coldfire_torch.png"))
    k = _Im.new("RGBA", (16, 16), (0, 0, 0, 0))
    shape = ["................", "......####......", "....########....", "...##########...", "..############..", "..#############.",
             ".##############.", ".##############.", ".##############.", "..#############.", "..############..", "...##########...",
             "....########....", ".....######.....", "................", "................"]
    for y, row in enumerate(shape):
        for x, ch in enumerate(row):
            if ch != "#":
                continue
            edge = shape[y - 1][x] != "#" or shape[y + 1][x] != "#" or row[x - 1] != "#" or (x + 1 < 16 and row[x + 1] != "#")
            v = rng.randint(22, 40)
            c = (v, v + 4, v + 8)
            if edge and (y < 8 or x < 8):
                c = (90, 200, 140) if rng.random() < 0.6 else (150, 240, 200)
            elif rng.random() < 0.1:
                c = (60, 170, 110)
            elif rng.random() < 0.08:
                c = (70, 74, 84)
            k.putpixel((x, y), c + (255,))
    _os.makedirs(_os.path.join(base, "item"), exist_ok=True)
    k.save(_os.path.join(base, "item", "psycoke.png"))


def night_knife():
    """The Night Knife (0.55.0): a combat knife corner to corner for a handheld item - black grip with two rivets and a
    ghost-green glint in the pommel, a crossguard, a steel blade with a dark fuller, a bright edge and a serrated spine,
    all outlined so it reads in the hand. Drawn along the diagonal: a runs along the knife, d across it."""
    import os as _os
    from PIL import Image as _Im
    img = _Im.new("RGBA", (16, 16), (0, 0, 0, 0))
    C = {"L": (232, 238, 244), "S": (176, 184, 196), "D": (124, 132, 146), "B": (150, 158, 172),
         "G": (86, 86, 96), "g": (140, 140, 152), "H": (52, 50, 56), "h": (80, 78, 86), "R": (160, 160, 168),
         "p": (44, 42, 48), "P": (120, 236, 160), "O": (18, 18, 22)}
    def kind(a, d):
        # a: along the knife (pommel -13 .. tip 12); d: across it (-2 the spine side, +1 the edge side).
        # On a diagonal a pixel is where a + d is odd.
        if -13 <= a <= -12 and -2 <= d <= 1:
            return "P" if (a, d) == (-12, -1) else "p"
        if -11 <= a <= -5 and -1 <= d <= 1:
            if d == 0 and a in (-7, -11): return "R"
            return "h" if d == -1 else "H"
        if -4 <= a <= -3 and -3 <= d <= 3:
            return "g" if d <= -2 else "G"
        lo, hi = {9: (-1, 1), 10: (-1, 1), 11: (-1, 0), 12: (0, 0)}.get(a, (-2, 1))
        if -2 <= a <= 12 and lo <= d <= hi:
            if d == -2:
                return "B" if a % 4 == 3 else None      # the serrated spine: a tooth on every other step
            if d == 1: return "L"
            if d == -1: return "D" if 0 <= a <= 8 else "S"           # the fuller
            return "S"
        return None
    px = {}
    for y in range(16):
        for x in range(16):
            a, d = x - y, x + y - 15
            k = kind(a, d)
            if k: px[(x, y)] = k
    for (x, y), k in px.items():
        img.putpixel((x, y), C[k] + (255,))
    # The outline is never black, as in vanilla's own items: each outline pixel is a dark shade of what it borders
    # (dark steel along the blade, near-black on the grip, deep green by the pommel's glint).
    ring = {}
    for (x, y) in px:
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, y + dy)
            if 0 <= q[0] < 16 and 0 <= q[1] < 16 and q not in px:
                ring.setdefault(q, []).append(C[px[(x, y)]])
    for q, cols in ring.items():
        r, g, b = (sum(c[i] for c in cols) / len(cols) for i in range(3))
        img.putpixel(q, (int(r * 0.42), int(g * 0.42), int(b * 0.46), 255))
    img.save(_os.path.join("src/main/resources/assets/nightblock/textures/item", "night_knife.png"))


def coffinwood():
    """Coffinwood (0.82.0): plain building wood that matches the coffin board, for the Cemetery's timber buildings.
    Planks: the board's pale, axe-cut boards with staggered end joints; log: grey weathered bark round a pale core."""
    global OUT
    keep = OUT
    OUT = "src/main/resources/assets/nightblock/textures/block"
    # Planks: four boards, as the coffin board, but each with an end joint, and a little greyer so a whole wall rests the eye.
    p = Tex(16, 16, 4141)
    p.fill((0, 0, 16, 16), (196, 188, 172), 7, 1.0)
    for y in (3, 7, 11, 15):
        for x in range(16):
            p.put(x, y, (118, 108, 96))
    for row, joint in enumerate((5, 12, 2, 9)):
        y0 = row * 4
        for y in range(y0, y0 + 3):
            p.put(joint, y, (126, 116, 104))
        p.put(joint + 1, y0, (214, 206, 192))
        x = p.rng.randrange(1, 12)
        if abs(x + 1 - joint) < 3:
            x = (x + 6) % 12 + 1
        for k in range(3):
            p.put(x + k, y0 + 1 + (k % 2), (156, 146, 132))
        for nx in (joint - 1, joint + 2):
            if 0 <= nx < 16 and p.rng.random() < 0.6:
                p.put(nx, y0 + 1, (72, 72, 78))
    for y in range(16):
        for x in range(16):
            if (x * 5 + y * 3 + (y // 4) * 7) % 13 == 0:
                c = p.px[x, y]
                p.put(x, y, (c[0] - 12, c[1] - 12, c[2] - 10))
    p.save("coffinwood_planks")
    # Log side: grey weathered bark in long split strips, the pale wood showing through the cracks.
    s = Tex(16, 16, 4242)
    s.fill((0, 0, 16, 16), (150, 144, 134), 9, 1.0)
    for x in range(16):
        shade = s.rng.choice((-14, -6, 0, 6, 10))
        for y in range(16):
            c = s.px[x, y]
            s.put(x, y, (c[0] + shade, c[1] + shade, c[2] + shade))
    for x in (2, 6, 11, 14):
        y0 = s.rng.randrange(16)
        for k in range(s.rng.randrange(6, 12)):
            s.put(x, (y0 + k) % 16, (92, 86, 80))
    for x in (4, 9):
        y0 = s.rng.randrange(16)
        for k in range(4):
            s.put(x, (y0 + k) % 16, (206, 198, 182))
    s.put(8, 5, (70, 66, 64)); s.put(8, 6, (82, 76, 72)); s.put(13, 12, (72, 68, 66))
    s.save("coffinwood_log")
    # Log end: grey bark ring, pale wood with faint growth rings, a split from the heart.
    t = Tex(16, 16, 4343)
    t.fill((0, 0, 16, 16), (200, 192, 176), 6, 1.0)
    for y in range(16):
        for x in range(16):
            if x in (0, 15) or y in (0, 15):
                c = (124, 118, 110) if (x + y) % 3 else (104, 98, 92)
                t.put(x, y, (c[0] + t.rng.randint(-6, 6), c[1] + t.rng.randint(-6, 6), c[2] + t.rng.randint(-6, 6)))
                continue
            r = max(abs(x - 7.5), abs(y - 7.5))
            if int(r) in (2, 4, 6):
                c = t.px[x, y]
                t.put(x, y, (c[0] - 22, c[1] - 22, c[2] - 20))
    for k in range(5):
        t.put(8 + k, 7 - k // 2, (110, 102, 94))
    t.save("coffinwood_log_top")
    OUT = keep


for fn in (bomber, rotgut, wailer, brute, gravecaller, risen, hound, hound_tame, leaper, juggernaut, reaper_king, sentry, coffinwright, coldfire, night_knife, coffinwood):
    fn()
print("textures written to", OUT)
