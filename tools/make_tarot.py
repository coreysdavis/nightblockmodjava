"""The tarot cards (0.171.0): eight pictures twice over, a back and an icon. Drawn large, brought down to 64 x 104 and
held to a few flat colours, like a woodcut. A reversed card is black paper, and something in its picture is wrong; the game
hangs it upside down. Our own drawings. Run from the project folder: python tools/make_tarot.py [sheet.png]"""
import math, os, sys
from PIL import Image, ImageDraw

W, H, K = 64, 104, 8
OUT = 'src/main/resources/assets/nightblock/textures/tarot'
BONE, INK, RED, GOLD, GREY, DARK, SHADE = (226, 214, 184), (18, 14, 16), (176, 24, 28), (206, 150, 44), (112, 100, 92), (40, 30, 34), (178, 162, 130)


class Card:
    def __init__(self, rev):
        self.rev = rev
        self.paper, self.ink = (INK, BONE) if rev else (BONE, INK)
        self.hot = RED if rev else GOLD
        self.mid = GREY if rev else SHADE
        self.im = Image.new('RGB', (W * K, H * K), self.paper)
        self.d = ImageDraw.Draw(self.im)

    def pts(self, p): return [(x * K, y * K) for x, y in p]
    def poly(self, p, c=None): self.d.polygon(self.pts(p), fill=c or self.ink)
    def line(self, p, w=1.6, c=None):
        self.d.line(self.pts(p), fill=c or self.ink, width=int(w * K), joint='curve')
        for x, y in p: self.dot(x, y, w / 2, c)
    def dot(self, x, y, r, c=None, ry=None):
        ry = ry or r
        self.d.ellipse([(x - r) * K, (y - ry) * K, (x + r) * K, (y + ry) * K], fill=c or self.ink)
    def ring(self, x, y, r, w=1.4, c=None): self.d.ellipse([(x - r) * K, (y - r) * K, (x + r) * K, (y + r) * K], outline=c or self.ink, width=int(w * K))
    def box(self, x0, y0, x1, y1, c=None): self.d.rectangle([x0 * K, y0 * K, x1 * K - 1, y1 * K - 1], fill=c or self.ink)
    def rays(self, x, y, r0, r1, n, w=1.2, c=None, a0=0.0, span=360):
        for i in range(n):
            a = math.radians(a0 + span * i / n)
            self.line([(x + math.cos(a) * r0, y + math.sin(a) * r0), (x + math.cos(a) * r1, y + math.sin(a) * r1)], w, c)
    def eye(self, x, y, r=2.2, c=None):
        self.poly([(x - r * 1.5, y), (x, y - r), (x + r * 1.5, y), (x, y + r)], BONE)
        self.dot(x, y, r * 0.62, c or RED)
    def skull(self, x, y, r, jaw=True, eye=None):
        self.dot(x, y, r, BONE)
        self.box(x - r * .62, y + r * .5, x + r * .62, y + r * (1.5 if jaw else 1.1), BONE)
        for s in (-1, 1): self.dot(x + s * r * .42, y + r * .12, r * .3, INK); 
        if eye:
            for s in (-1, 1): self.dot(x + s * r * .42, y + r * .12, r * .14, eye)
        self.poly([(x, y + r * .38), (x - r * .16, y + r * .72), (x + r * .16, y + r * .72)], INK)
        for i in (-1, 0, 1): self.line([(x + i * r * .3, y + r * .95), (x + i * r * .3, y + r * 1.45)], r * .1, INK)

    def frame(self):
        for a in ((0, 0, W, 4), (0, H - 4, W, H), (0, 0, 4, H), (W - 4, 0, W, H)): self.box(*a, self.paper)
        self.d.rectangle([0, 0, W * K - 1, H * K - 1], outline=self.ink, width=K)
        self.d.rectangle([2 * K, 2 * K, (W - 2) * K - 1, (H - 2) * K - 1], outline=self.hot, width=K)
        for x in (3, W - 6):
            for y in (3, H - 6): self.box(x, y, x + 3, y + 3, self.hot)

    def done(self):
        self.frame()
        small = self.im.resize((W, H), Image.BOX)
        pal = [BONE, INK, RED, GOLD, GREY, DARK, SHADE]
        px = small.load()
        for y in range(H):
            for x in range(W): px[x, y] = min(pal, key=lambda c: sum((a - b) ** 2 for a, b in zip(c, px[x, y])))
        return small.convert('RGBA')


def hanged_man(c):
    c.box(10, 10, 54, 14); c.box(11, 10, 15, 96); c.box(49, 10, 53, 96)          # the gallows
    for y in (24, 44, 66, 84): c.line([(15, y), (18, y - 4)], 1.4); c.line([(49, y + 5), (46, y + 1)], 1.4)
    c.line([(32, 14), (32, 27)], 1.4, c.hot)
    c.line([(32, 27), (32, 47)], 4.4)                                             # the leg he hangs by, the other crossed
    c.line([(33, 47), (43, 38), (32, 34)], 4)
    c.poly([(26, 45), (38, 45), (40, 66), (24, 66)])
    if c.rev:
        c.line([(25, 64), (19, 76), (22, 88)], 3.4); c.line([(39, 64), (45, 76), (42, 88)], 3.4)      # reaching
        for s in (-1, 1):
            for k in (-2.4, 0, 2.4): c.line([(32 + s * 10, 87), (32 + s * 10 + k, 93)], 1.1)
        c.dot(32, 76, 8.4)                                                        # hung upside down, so he looks at you upright
        for s in (-1, 1): c.dot(32 + s * 3.6, 78, 2.5, INK); c.dot(32 + s * 3.6, 78, 1.1, RED)
        c.poly([(25.5, 73), (38.5, 73), (36, 69.6), (28, 69.6)], INK)              # and he is grinning
        for x in (28, 30.6, 33.4, 36): c.line([(x, 70), (x, 72.8)], .9, BONE)
    else:
        c.line([(25, 64), (20, 56), (27, 52)], 3); c.line([(39, 64), (44, 56), (37, 52)], 3)
        c.rays(32, 77, 11, 15.5, 14, 1.5, c.hot); c.dot(32, 77, 10, c.hot); c.dot(32, 76, 7.4, BONE); c.ring(32, 76, 7.4, 1.1)
        for s in (-1, 1): c.line([(32 + s * 5, 78), (32 + s * 2, 78)], 1.1)
        c.line([(30, 73), (34, 73)], 1.1)


def moon(c):
    if c.rev:
        c.dot(32, 30, 20, BONE); c.dot(24, 25, 3.4, INK); c.dot(40, 25, 3.4, INK); c.dot(24, 25, 1.3, RED); c.dot(40, 25, 1.3, RED)
        c.dot(32, 38, 11, INK, 8)                                                  # its mouth
        for i in range(7):
            x = 23.5 + i * 2.85
            e = 6.6 * math.sqrt(max(0, 1 - ((x - 32) / 11) ** 2))
            c.poly([(x - 1.4, 38 - e - 1.2), (x + 1.4, 38 - e - 1.2), (x, 38 - e + 4)], BONE); c.poly([(x - 1.4, 38 + e + 1.2), (x + 1.4, 38 + e + 1.2), (x, 38 + e - 4)], BONE)
        c.line([(32, 47), (32, 60)], 1.5, RED); c.dot(32, 61, 1.8, RED)
    else:
        c.rays(32, 30, 22, 26, 20, 1.5, c.hot); c.dot(32, 30, 20, c.hot); c.dot(39, 27, 17, BONE)
        c.line([(21, 24), (24.5, 25)], 1.5); c.poly([(21.6, 28), (27, 33), (22, 34)], c.ink); c.line([(23, 38), (27, 39)], 1.3)
    for s in (-1, 1):                                                              # a dog and a wolf
        X = lambda x: 32 + s * (32 - x)
        c.poly([(X(8), 92), (X(9), 76), (X(14), 68), (X(15), 60), (X(18), 64), (X(25), 58), (X(23), 66), (X(20), 71), (X(22), 80), (X(21), 92)])
        c.dot(X(18), 65.5, .9, c.hot if c.rev else BONE)
    c.poly([(29, 72), (35, 72), (43, 98), (21, 98)], c.hot if not c.rev else c.mid)
    if not c.rev: c.line([(32, 74), (32, 97)], 1.2, BONE)
    c.box(4, 92, 60, 100)


def tower(c):
    c.poly([(20, 90), (22, 36), (42, 36), (44, 90)])
    if c.rev:
        c.poly([(16, 38), (17, 16), (22, 26), (26, 14), (32, 25), (38, 14), (42, 26), (47, 16), (48, 38)])       # its crown is a jaw
        c.dot(32, 36, 13, INK, 7)
        for i in range(6):
            x = 21.5 + i * 4.2
            c.poly([(x - 1.8, 30), (x + 1.8, 30), (x, 36.5)]); c.poly([(x - 1.8, 43.5), (x + 1.8, 43.5), (x, 37)])
        for x, y in ((27, 53), (37, 58), (27, 68), (37, 75)): c.dot(x, y, 4, INK); c.eye(x, y, 2.6)
        for s in (-1, 1): c.line([(32 + s * 10, 60), (32 + s * 19, 52), (32 + s * 21, 66)], 2.6); [c.line([(32 + s * 21, 66), (32 + s * 21 + k, 71)], 1.1) for k in (-2.6, 0, 2.6)]
        c.line([(32, 38), (32, 50)], 2.4, RED)
    else:
        for i in range(4): c.box(20 + i * 6.7, 30, 24 + i * 6.7, 37)
        c.box(20, 35, 44, 40)
        for x, y in ((27, 48), (34, 60), (27, 72)): c.box(x, y, x + 4, y + 7, c.hot)
        c.poly([(29, 90), (29, 82), (32, 79), (35, 82), (35, 90)], c.hot)
        c.rays(32, 20, 5.5, 11, 12, 1.5, c.hot); c.dot(32, 20, 5, c.hot)
        for y in (46, 56, 66, 76, 86): c.line([(23, y), (26, y)], .9, BONE); c.line([(38, y - 4), (42, y - 4)], .9, BONE)
        for s in (-1, 1): c.line([(32 + s * 24, 88), (32 + s * 14, 74)], 1.4); c.line([(32 + s * 17, 88), (32 + s * 17, 80)], 1.2)      # propped and mended
    c.poly([(4, 100), (4, 90), (16, 87), (48, 87), (60, 90), (60, 100)])


def hermit(c):
    c.poly([(26, 14), (40, 22), (45, 60), (49, 92), (12, 92), (17, 50), (18, 26)])
    c.line([(12, 16), (12, 94)], 2)
    c.poly([(24, 20), (33, 23), (35, 35), (28, 41), (21, 34)], INK if c.rev else DARK)
    c.line([(38, 40), (50, 36)], 5); c.line([(51, 36), (51, 43)], 1)
    if c.rev:
        for x, y, r in ((27, 28, 1.9), (31.5, 33, 1.4), (25, 34.5, 1.2)): c.dot(x, y, r, RED)       # too many eyes in there
        c.dot(51, 52, 7.6, BONE); c.dot(51, 52, 4.6, RED); c.dot(51, 52, 2.1, INK)                 # the lantern is an eye
        c.line([(51, 60), (50, 70)], 1.1, RED)
        for x, y in ((23, 56), (36, 52), (29, 68), (40, 72), (21, 80), (34, 84)): c.poly([(x - 4, y), (x, y - 2.4), (x + 4, y), (x, y + 2.4)], INK); c.dot(x, y, 1.1, RED)
    else:
        c.poly([(22, 34), (28, 32), (34, 35), (30, 54), (26, 47)], BONE); c.dot(26, 28, 1); c.dot(31, 29, 1)
        c.dot(26, 28, 1, BONE); c.dot(31, 29, 1, BONE)
        c.rays(51, 51, 8, 11, 12, 1.4, c.hot); c.poly([(46, 47), (51, 42.5), (56, 47), (56, 57), (46, 57)]); c.box(48, 48, 54, 55, c.hot)
        for a in ((24, 58, 21, 90), (30, 60, 31, 90), (37, 52, 41, 90)): c.line([a[:2], a[2:]], 1, BONE)
    c.box(4, 92, 60, 100)


def death(c):
    if c.rev:
        c.skull(32, 26, 15, eye=RED)
        c.line([(24, 20), (20, 14)], 1, INK)
        for x, top, t in ((12, 66, -1), (22, 58, 0), (33, 63, .6), (43, 56, .3), (53, 68, 1.4)):    # what comes up out of the ground
            c.line([(x, 96), (x + t, top)], 3.6)
            c.dot(x + t, top, 3.4)
            for i, k in enumerate((-4, -1.6, 1.2, 3.8)): c.line([(x + t + k * .6, top), (x + t + k * 1.35, top - (6 if i in (1, 2) else 4.6))], 1.5)
        c.line([(4, 90), (60, 90)], 2.4, RED); c.box(4, 91, 60, 100, DARK)
    else:
        c.rays(32, 88, 20, 26, 26, 1.5, c.hot, 180, 180); c.dot(32, 90, 18, c.hot)
        c.poly([(24, 32), (40, 32), (46, 60), (50, 90), (14, 90), (18, 60)])
        c.dot(32, 25, 11); c.skull(32, 25, 7.8)
        for y in (42, 48, 54): c.line([(26, y), (32, y + 2), (38, y)], 1.4, BONE)
        c.line([(50, 14), (46, 90)], 2); c.poly([(51, 14), (36, 9), (18, 12), (9, 22), (20, 17), (36, 15), (50, 19)])
        c.box(4, 90, 60, 100)
        for x in (14, 24, 40, 50): c.line([(x, 90), (x, 85)], 1.2, c.hot if x in (24, 40) else c.ink); c.dot(x, 84, 2, RED)


def devil(c):
    for s in (-1, 1):
        X = lambda v: 32 + s * v
        c.poly([(X(8), 44), (X(27), 26), (X(25), 42), (X(27), 56), (X(18), 54), (X(12), 64)], c.mid)            # wings
        c.poly([(X(4), 20), (X(9), 10), (X(18), 6), (X(20), 15), (X(14), 14), (X(10), 24)])                       # horns
        c.line([(X(9), 48), (X(18), 58), (X(15), 72)], 4.4)
        c.line([(X(7), 78), (X(11), 90)], 5.6)
    c.poly([(21, 42), (43, 42), (41, 64), (44, 82), (20, 82), (23, 64)])
    c.poly([(22, 20), (42, 20), (40, 34), (32, 43), (24, 34)])
    if c.rev:
        for s in (-1, 1): c.poly([(32 + s * 2, 28), (32 + s * 8, 24), (32 + s * 7, 29)], RED)
        c.dot(32, 62, 9.4, INK, 12)                                                                              # he is all mouth
        for i in range(5):
            y = 53.5 + i * 4.2
            e = 9.4 * math.sqrt(max(0, 1 - ((y - 62) / 12) ** 2))
            for s in (-1, 1): c.poly([(32 + s * (e + 1), y - 1.8), (32 + s * (e + 1), y + 1.8), (32 + s * (e - 5), y)])
        c.dot(32, 62, 2.4, RED, 6)
        for s in (-1, 1): [c.line([(32 + s * 15, 71), (32 + s * 15 + k, 77)], 1.3) for k in (-3, 0, 3)]
    else:
        for s in (-1, 1): c.poly([(32 + s * 2.5, 28.5), (32 + s * 7.5, 26), (32 + s * 6.5, 29.5)], c.hot)
        c.line([(28, 35), (32, 36.5), (36, 35)], 1.2, BONE)
        c.dot(47, 73, 5.4, c.hot); c.ring(47, 73, 5.4, 1.1); c.dot(17, 73, 5.4, c.hot); c.ring(17, 73, 5.4, 1.1)      # paying up
        for x, y in ((20, 90), (27, 92), (35, 91), (43, 90), (31, 87), (39, 86)): c.dot(x, y, 3.2, c.hot, 2); 
        for s in (-1, 1): c.line([(32, 48), (32, 74)], 1.1, BONE); c.line([(25, 54 + s * 3), (39, 54 + s * 3)], .9, BONE)
    c.box(4, 92, 60, 100)


def priestess(c):
    for x, dark in ((8, True), (47, False)):                                       # between two pillars
        c.box(x, 18, x + 9, 92, c.ink if dark else c.mid); c.box(x - 2, 12, x + 11, 18); c.box(x - 2, 88, x + 11, 93)
    c.poly([(23, 44), (41, 44), (46, 92), (18, 92)])
    c.poly([(20, 30), (24, 16), (32, 11), (40, 16), (44, 30), (43, 50), (21, 50)])
    c.dot(32, 31, 8, BONE, 10); c.ring(32, 31, 8.2, .8, INK)
    if c.rev:
        for s in (-1, 1):                                                          # her eyes and mouth are sewn
            c.line([(32 + s * 1.6, 28), (32 + s * 6, 28)], 1, INK)
            for k in (2.2, 3.8, 5.4): c.line([(32 + s * k, 26.6), (32 + s * k, 29.6)], .8, RED)
        c.line([(27, 36.5), (37, 36.5)], 1.1, INK)
        for x in (28, 30, 32, 34, 36): c.line([(x, 34.4), (x, 38.8)], .9, RED)
        for px in (12.5, 51.5):                                                    # and the pillars listen
            for y in (27, 42, 57, 72):
                c.dot(px, y, 4.6, BONE, 6); c.dot(px + .4, y - .6, 2.9, INK, 4); c.line([(px - .6, y - 2.4), (px + 1.2, y), (px - .6, y + 2)], 1.1, BONE)
        c.line([(32, 41), (32, 88)], 1.2, INK)
        c.dot(32, 62, 5, INK); c.dot(32, 62, 2.2, RED)
    else:
        for s in (-1, 1): c.line([(32 + s * 2, 29), (32 + s * 5, 29)], 1.2, INK)
        c.line([(30, 37), (34, 37)], 1.1, INK)
        c.line([(43, 60), (36, 48), (32.6, 40), (32.4, 34.6)], 2.6, BONE); c.line([(43, 60), (36, 48)], 3.6)              # hush
        c.poly([(23, 15), (32, 9), (41, 15), (41, 18), (23, 18)], c.hot); c.dot(32, 8.6, 3, c.hot)
        c.line([(24, 78), (40, 62)], 2.4, BONE); c.line([(24, 78), (21, 81)], 3, c.hot)                                    # a knife in her lap
        c.dot(26, 84, 1.4, c.hot); c.dot(38, 84, 1.4, c.hot)
    c.box(4, 93, 60, 100)


def chariot(c):
    for s in (-1, 1):
        X = lambda v: 32 + s * v
        c.line([(X(19), 12), (X(19), 46)], 2)
        c.ring(X(23), 72, 12, 2.6); c.rays(X(23), 72, 1, 11, 8, 1.4, None, 22)
        if c.rev:
            for i in range(10):
                a = math.radians(i * 36)
                c.poly([(X(23) + math.cos(a - .16) * 11.5, 72 + math.sin(a - .16) * 11.5), (X(23) + math.cos(a + .16) * 11.5, 72 + math.sin(a + .16) * 11.5), (X(23) + math.cos(a) * 17, 72 + math.sin(a) * 17)], RED)
    c.poly([(13, 12), (32, 8), (51, 12), (51, 17), (13, 17)], RED if c.rev else None)
    c.poly([(24, 30), (40, 30), (45, 48), (19, 48)])
    c.poly([(14, 46), (50, 46), (46, 66), (18, 66)], c.mid); c.line([(14, 46), (50, 46)], 2)
    if c.rev:
        c.poly([(27, 30), (37, 30), (36, 24), (28, 24)])                             # nobody is driving: the neck ends
        c.dot(32, 23.4, 4.3, RED, 1.8); c.dot(32, 23.2, 1.5, BONE, .9)
        c.line([(20, 46), (24, 60)], 1.2, RED); c.line([(44, 46), (40, 60)], 1.2, RED)
    else:
        c.dot(32, 24, 6, BONE); c.ring(32, 24, 6, 1); c.dot(30, 24.4, .9); c.dot(34, 24.4, .9); c.line([(30.4, 27), (33.6, 27)], .9)
        c.poly([(26, 20), (25, 13), (29, 17), (32, 11.5), (35, 17), (39, 13), (38, 20)], c.hot)
        c.rays(32, 56, 3.5, 6.5, 8, 1.2, c.hot); c.dot(32, 56, 3, c.hot)
    for s in (-1, 1):                                                                 # the horses, head on
        x = 32 + s * 10
        col = BONE if c.rev or s < 0 else GREY
        c.poly([(x - 5, 66), (x - 4.4, 58), (x - 1.8, 64), (x + 1.8, 64), (x + 4.4, 58), (x + 5, 66), (x + 5.6, 74), (x + 3.4, 90), (x, 93), (x - 3.4, 90), (x - 5.6, 74)], INK)
        c.poly([(x - 3.8, 67), (x + 3.8, 67), (x + 4.4, 74), (x + 2.6, 89), (x, 91.4), (x - 2.6, 89), (x - 4.4, 74)], col)
        for t in (-1, 1):
            c.dot(x + t * 2.7, 74, 1.9 if c.rev else 1.1, INK); c.dot(x + t * 1.2, 87, .7, INK)
            if c.rev: c.dot(x + t * 2.7, 74, .8, RED)
        if c.rev:
            for k in (-1.6, 0, 1.6): c.line([(x + k, 82), (x + k, 90)], .7, INK)
    c.box(4, 95, 60, 100)


def back():
    c = Card(True)
    c.box(5, 5, 59, 99, DARK)
    for y in range(-60, 170, 8): c.line([(5, y), (59, y + 54)], 1, INK); c.line([(59, y), (5, y + 54)], 1, INK)
    c.dot(32, 52, 19, INK); c.ring(32, 52, 19, 1.4, RED); c.rays(32, 52, 19, 24, 16, 1.4, RED)
    c.poly([(16, 52), (24, 43), (32, 40), (40, 43), (48, 52), (40, 61), (32, 64), (24, 61)], BONE)
    c.dot(32, 52, 8.4, RED); c.dot(32, 52, 2.6, INK, 7.4)
    return c.done()


os.makedirs(OUT, exist_ok=True)
ALL = [hanged_man, moon, tower, hermit, death, devil, priestess, chariot]
sheet = Image.new('RGB', ((W + 6) * 8 * 3, (H + 6) * 2 * 3), (60, 64, 70))
for i, f in enumerate(ALL):
    for rev in (True, False):
        c = Card(rev); f(c); im = c.done()
        im.save(f'{OUT}/{f.__name__}{"_reversed" if rev else ""}.png')
        sheet.paste((im.rotate(180) if rev else im).convert('RGB').resize((W * 3, H * 3), 0), ((3 + i * (W + 6)) * 3, (3 + (0 if rev else H + 6)) * 3))
b = back(); b.save(f'{OUT}/back.png')
icon = Image.new('RGBA', (32, 32)); icon.paste(b.crop((8, 28, 56, 76)).resize((18, 18), Image.BOX), (7, 7))
from PIL import ImageDraw as D
i2 = Image.new('RGBA', (32, 32)); d = D.Draw(i2); d.rectangle([6, 1, 25, 30], fill=BONE + (255,)); d.rectangle([7, 2, 24, 29], fill=RED + (255,)); d.rectangle([8, 3, 23, 28], fill=INK + (255,))
d.polygon([(9, 16), (15, 10), (16, 10), (22, 16), (16, 22), (15, 22)], fill=BONE + (255,)); d.ellipse([12, 12, 19, 19], fill=RED + (255,)); d.rectangle([15, 12, 16, 19], fill=INK + (255,))
i2.save('src/main/resources/assets/nightblock/textures/item/tarot_card.png')
if len(sys.argv) > 1: sheet.save(sys.argv[1])
