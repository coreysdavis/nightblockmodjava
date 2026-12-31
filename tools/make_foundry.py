"""The Foundry's props (0.67.0): a works that killed its shift and kept running without them. Scorched, rusted, leaking,
left mid-shift; the light is furnace-harsh orange and a sickly green where things leak. Same method as tools/make_garden.py
(and tools/make_props.py before it): box models with their own painted textures, nothing from vanilla or anyone else's
pack. The front of each faces north.

Eleven stand on one block (some reach into the block above). Four are bigger: the model sits on one block (the
"master") and reaches out over its neighbours; invisible Garden Part blocks fill the other cells it needs to bump into.
Their cells and collision boxes are written into FoundryList.java for Props to use.

Run from the project folder:  python tools/make_foundry.py
Writes  assets/nightblock/models/block/<name>.json, textures/block/<name>.png, blockstates/<name>.json,
        models/item/<name>.json, the names into lang/en_us.json,
        src/main/java/dev/nightblock/FoundryList.java
"""
import json, math, os
import make_garden as mg          # sets make_machines.S = 256
import make_machines as mm
import make_props as mp
from make_machines import mul, mix, SHADE

OUT = mp.OUT
JAVA = os.path.join(mp.HERE, "..", "src", "main", "java", "dev", "nightblock", "FoundryList.java")

# ---- the foundry's colours: soot, scorched iron, rust, cold slag, furnace orange, and the green of whatever leaks
SOOT = (34, 32, 32)
IRONF = (66, 66, 70)
IRONL = (96, 96, 100)
RUSTF = (100, 58, 38)
RUSTD = (84, 48, 32)
CHARW = (46, 36, 30)
OLDWOOD = (84, 64, 46)
LEATHER = (88, 58, 40)
BRICK = (104, 56, 46)
FIREBRICK = (132, 92, 70)
COAL = (28, 28, 30)
SLAG = (255, 128, 30)
SLAGHOT = (255, 196, 90)
CRUST = (52, 40, 34)
ACID = (156, 232, 74)
SLUDGE = (78, 118, 40)
LAMP = (246, 200, 104)
PAPER = (188, 178, 150)
HELMET = (156, 128, 52)
ASHG = (112, 108, 104)
BLACK = (18, 18, 20)
REDZ = (168, 40, 32)


class FPart(mm.Part):
    """A part whose size may be fractional: its texture takes whole pixels (rounded up), its box the true size."""
    def rect(self, face):
        u, v = self.u, self.v
        w, h, d = (0 if s == 0 else max(1, math.ceil(s)) for s in (self.w, self.h, self.d))
        return {"west": (u, v + d, d, h), "north": (u + d, v + d, w, h), "east": (u + d + w, v + d, d, h),
                "south": (u + 2 * d + w, v + d, w, h), "up": (u + d, v, w, d), "down": (u + d + w, v, w, d)}[face]


class Foundry(mg.Garden):
    def part(self, name, x, y, z, w, h, d, rot=None):
        tw, th, td = (0 if s == 0 else max(1, math.ceil(s)) for s in (w, h, d))
        p = super().part(name, x, y, z, tw, th, td, rot)
        q = FPart(name, x, y, z, w, h, d, p.u, p.v, rot)
        self.parts[-1] = q
        return q

    def model(self):
        m = super().model()
        m["credit"] = "Nightblock - made with tools/make_foundry.py"
        return m

    # ---- materials
    def metal(self, p, c=IRONF, rust=0.25, soot=0.3):
        """Old iron: rust spots, soot climbing from the foot and hanging under the top edge."""
        for f in SHADE:
            r = p.rect(f)
            self.fill(r, mul(c, SHADE[f]), 5)
            for _ in range(int(r[2] * r[3] * rust * 0.4)):
                self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mul(RUSTF if self.rng.random() < 0.6 else RUSTD, SHADE[f] * self.rng.uniform(0.8, 1.1)))
            if f in ("up", "down"):
                continue
            for x in range(r[2]):
                for k in range(self.rng.randint(0, max(0, int(r[3] * soot)))):
                    self.put(r, x, r[3] - 1 - k, mul(SOOT, SHADE[f] * self.rng.uniform(0.8, 1.2)))
                if self.rng.random() < soot:
                    self.put(r, x, 0, mul(SOOT, SHADE[f]))

    def rivet_row(self, p, faces, y, step=3, c=None):
        for f in faces:
            r = p.rect(f)
            for x in range(1, r[2] - 1, step):
                self.put(r, x, y if y >= 0 else r[3] + y, c or mul(IRONL, SHADE[f] * 1.2))

    def band(self, p, y, c=IRONF):
        for f in ("north", "east", "south", "west"):
            r = p.rect(f)
            for x in range(r[2]):
                self.put(r, x, y, mul(c, SHADE[f] * 0.8))

    def slag(self, p, crust=0.35, hot=SLAG):
        """Metal not yet cold: bright under a broken black crust."""
        for f in SHADE:
            r = p.rect(f)
            for y in range(r[3]):
                for x in range(r[2]):
                    self.put(r, x, y, mix(hot, SLAGHOT, self.rng.uniform(0, 0.5)) if self.rng.random() > crust * 0.4 else mul(hot, 0.8))
            for _ in range(int(r[2] * r[3] * crust * 0.35)):
                x, y = self.rng.randrange(r[2]), self.rng.randrange(r[3])
                for dx, dy in ((0, 0), (1, 0), (0, 1), (1, 1)):
                    if self.rng.random() < 0.8:
                        self.put(r, x + dx, y + dy, mul(CRUST, self.rng.uniform(0.8, 1.2)))

    def acid(self, p):
        for f in SHADE:
            r = p.rect(f)
            for y in range(r[3]):
                for x in range(r[2]):
                    self.put(r, x, y, mix(SLUDGE, ACID, self.rng.uniform(0.45, 1.0)))
            for _ in range(r[2] * r[3] // 8):
                self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mix(ACID, (230, 255, 170), 0.5))

    def coal(self, p):
        for f in SHADE:
            r = p.rect(f)
            for y in range(r[3]):
                for x in range(r[2]):
                    self.put(r, x, y, mul(COAL, SHADE[f] * self.rng.uniform(0.7, 1.5)))
            for _ in range(r[2] * r[3] // 12):
                self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mul((92, 92, 100), SHADE[f]))

    def charred(self, p, c=CHARW, embers=0.0):
        self.plain(p, c, 6, "wood")
        for f in SHADE:
            r = p.rect(f)
            for _ in range(int(r[2] * r[3] * 0.25)):
                self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mul(SOOT, self.rng.uniform(0.7, 1.1)))
            for _ in range(int(r[2] * r[3] * embers)):
                self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mix(SLAG, CRUST, self.rng.uniform(0, 0.4)))

    def bricks(self, p, c=BRICK, soot=0.4):
        for f in SHADE:
            r = p.rect(f)
            self.fill(r, mul(c, SHADE[f]), 6)
            for y in range(r[3]):
                for x in range(r[2]):
                    if y % 4 == 3 or (x + (4 if (y // 4) % 2 else 0)) % 8 == 7:
                        self.put(r, x, y, mul(c, SHADE[f] * 0.62))
            if f not in ("up", "down"):
                for x in range(r[2]):
                    for k in range(self.rng.randint(0, max(0, int(r[3] * soot)))):
                        self.put(r, x, k, mul(SOOT, SHADE[f] * self.rng.uniform(0.9, 1.4)))


# ---------------------------------------------------------------- one block

def spilled_crucible():
    m = Foundry("spilled_crucible", "Spilled Crucible", 801, 6)
    for i, x in enumerate((1, 13)):
        m.metal(m.part("upright%d" % i, x, 0, 7, 2, 11, 2))
        m.metal(m.part("foot%d" % i, x - 1, 0, 5, 4, 1, 6))
    m.metal(m.part("pins", 3, 9, 7.5, 10, 1, 1), IRONL)
    pot = m.part("pot", 4, 5, 4, 8, 8, 8, ([8, 9, 8], "x", -45))
    m.metal(pot, (82, 76, 74), 0.3, 0.6)
    m.slag(m.part("melt", 5, 12.5, 5, 6, 1, 6, ([8, 9, 8], "x", -45)), 0.5)
    # the pour froze where it fell: a hanging tongue, and a puddle with its skin cracked
    m.slag(m.part("tongue", 7, 1, 1.5, 2, 7, 2), 0.4)
    m.slag(m.part("pool", 3, 0, 0, 10, 1, 5), 0.6)
    m.slag(m.part("splash", 1, 0, 3, 3, 1, 2), 0.7)
    return m


def mould_tray():
    m = Foundry("mould_tray", "Mould Tray", 802, 4)
    tray = m.part("tray", 1, 0, 2, 14, 2, 12)
    m.metal(tray, IRONF, 0.3, 0.2)
    for i in range(6):
        x, z = 2 + (i % 3) * 4.5, 3 + (i // 3) * 5.5
        mould = m.part("mould%d" % i, x, 2, z, 4, 2, 4.5)
        m.metal(mould, (56, 56, 60), 0.2, 0.1)
        r = mould.rect("up")
        hot = i == 4
        for y in range(1, r[3] - 1):
            for xx in range(1, r[2] - 1):
                c = mix(SLAG, SLAGHOT, 0.3) if hot else mul((150, 146, 140), m.rng.uniform(0.8, 1.0))
                m.put(r, xx, y, c)
    # the one nobody tipped out is still hot; the tongs that were reaching for it are on the floor
    m.slag(m.part("hot_ingot", 11.5, 3.6, 9.5, 2, 0.5, 2.5), 0.1)
    m.metal(m.part("tong_a", 2, 0, 14.2, 11, 1, 1, ([2, 0, 14.5], "y", 22.5)), IRONL, 0.4, 0)
    m.metal(m.part("tong_b", 2, 0.5, 14.2, 11, 1, 1, ([2, 0, 14.5], "y", -22.5)), IRONL, 0.4, 0)
    return m


def struck_anvil():
    m = Foundry("struck_anvil", "Anvil Left Mid-Strike", 803, 3)
    m.charred(m.part("stump", 3, 0, 3, 10, 6, 10), embers=0.03)
    m.metal(m.part("base", 5, 6, 6, 6, 2, 4), IRONF, 0.15, 0.2)
    m.metal(m.part("waist", 6, 8, 6.5, 4, 2, 3), IRONF, 0.15, 0)
    face = m.part("face", 3, 10, 5.5, 10, 3, 5)
    m.metal(face, (74, 74, 80), 0.1, 0)
    m.metal(m.part("horn", 0, 10.5, 6.5, 3, 2, 3), (74, 74, 80), 0.1, 0)
    m.metal(m.part("heel", 13, 11, 6.5, 2, 2, 3), (74, 74, 80), 0.1, 0)
    # the blade being drawn out on it never cooled all the way
    blade = m.part("blade", 4, 13, 7, 8, 0.6, 2, ([8, 13, 8], "y", 22.5))
    m.slag(blade, 0.15, hot=mix(SLAG, REDZ, 0.45))
    # and the hammer, dropped where it was swung from
    m.metal(m.part("hammer_head", 11, 6, 2, 3, 2, 2), IRONL, 0.2, 0)
    m.plain(m.part("hammer_haft", 6, 6.5, 2.5, 6, 1, 1, ([11, 6.5, 3], "y", 22.5)), OLDWOOD, 5, "wood")
    return m


def stokers_heap():
    m = Foundry("stokers_heap", "Stoker's Heap", 804, 0)
    for i, (o, s, h) in enumerate(((2, 13, 3), (3.5, 10, 3), (5, 7, 3), (6.5, 4, 2))):
        m.coal(m.part("layer%d" % i, o + 1, 3 * i, o + 1, s, h, s))
    # the shovel is still in it, where the stoker stood it
    m.metal(m.part("blade", 9, 7, 7, 4, 5, 1, ([11, 9, 7.5], "z", -22.5)), IRONL, 0.4, 0.2)
    m.plain(m.part("shaft", 10.5, 11, 7, 1, 12, 1, ([11, 9, 7.5], "z", -22.5)), OLDWOOD, 5, "wood")
    m.plain(m.part("grip", 9.5, 22, 7, 3, 1, 1, ([11, 9, 7.5], "z", -22.5)), OLDWOOD, 5, "wood")
    # and the boots, side by side, empty
    for i, x in enumerate((0.5, 3.5)):
        m.plain(m.part("sole%d" % i, x, 0, 0, 2.5, 1, 4), mul(LEATHER, 0.5), 5)
        m.plain(m.part("leg%d" % i, x, 1, 1.5, 2.5, 4, 2.5), mul(LEATHER, 0.75), 6, "earth")
        m.plain(m.part("toe%d" % i, x, 1, 0, 2.5, 1.5, 1.5), mul(LEATHER, 0.7), 5)
    return m


def leaking_drum():
    m = Foundry("leaking_drum", "Leaking Drum", 805, 5)
    drum = m.part("drum", 3, 0, 4, 10, 13, 10)
    m.metal(drum, mix(RUSTF, IRONF, 0.7), 0.45, 0.3)
    for y in (2, 10):
        m.band(drum, y, RUSTD)
    m.metal(m.part("rim", 2.5, 13, 3.5, 11, 1, 11), RUSTD, 0.5, 0)
    # a split seam down the front, and what comes out of it
    r = drum.rect("north")
    x = 5
    for y in range(1, 11):
        m.put(r, x, y, mix(ACID, (230, 255, 170), 0.3) if y > 3 else BLACK)
        m.put(r, x + 1, y, BLACK if y < 6 else mix(SLUDGE, ACID, 0.7))
        x += m.rng.choice((0, 0, 1, -1)) if 3 < x < 7 else 0
    for y in range(6, r[3]):
        m.put(r, 5 + (y % 2), y, mix(SLUDGE, ACID, 0.8))
    m.acid(m.part("pool", 2, 0, 0, 11, 0.5, 5))
    m.acid(m.part("run", 7, 0, 4, 2, 0.6, 1))
    # the lid, kicked off
    m.metal(m.part("lid", 10, 0, 0, 6, 1, 6, ([13, 0, 3], "y", 22.5)), RUSTD, 0.5, 0)
    return m


def pressure_valve():
    m = Foundry("pressure_valve", "Pressure Valve", 806, 0)
    m.metal(m.part("flange", 4, 0, 4, 8, 2, 8), IRONF, 0.4, 0.3)
    pipe = m.part("pipe", 5.5, 2, 5.5, 5, 10, 5)
    m.metal(pipe, mix(RUSTF, IRONF, 0.7), 0.45, 0.25)
    m.metal(m.part("collar", 5, 9, 5, 6, 2, 6), IRONF, 0.3, 0)
    m.metal(m.part("elbow", 0, 9, 5.5, 5.5, 5, 5), mix(RUSTF, IRONF, 0.7), 0.45, 0.15)
    m.metal(m.part("stem", 7.5, 12, 7.5, 1, 4, 1), IRONL, 0.2, 0)
    # the wheel valve, red paint gone to rust
    for i, (x, z, w, d) in enumerate(((4, 4, 8, 1), (4, 11, 8, 1), (4, 4, 1, 8), (11, 4, 1, 8), (4, 7.5, 8, 1), (7.5, 4, 1, 8))):
        m.metal(m.part("wheel%d" % i, x, 16, z, w, 1, d), mix(REDZ, RUSTD, 0.5), 0.4, 0)
    # the gauge: needle hard against the pin in the red
    gauge = m.part("gauge", 6, 5, 4, 4, 4, 1.5)
    m.metal(gauge, IRONF, 0.2, 0)
    r = gauge.rect("north")
    m.fill((r[0] + 0, r[1] + 0, r[2], r[3]), (196, 190, 170), 3)
    for (x, y) in ((0, 0), (3, 0), (0, 3), (3, 3)):
        m.put(r, x, y, mul(IRONF, 0.9))
    for (x, y) in ((2, 0), (3, 1)):
        m.put(r, x, y, REDZ)
    for (x, y) in ((1, 2), (2, 1)):
        m.put(r, x, y, BLACK)
    return m


def shift_clock():
    m = Foundry("shift_clock", "Shift Clock", 807, 0)
    # a board on two legs: the clock on the left, the card rack on the right
    for i, x in enumerate((1, 13)):
        m.charred(m.part("leg%d" % i, x, 0, 11, 2, 19, 2), OLDWOOD)
    board = m.part("board", 1, 5, 12, 14, 14, 1)
    m.plain(board, mul(OLDWOOD, 0.75), 5, "wood")
    case = m.part("case", 1.5, 11, 8, 7, 7, 4)
    m.metal(case, (64, 60, 56), 0.3, 0.1)
    r = case.rect("north")
    # the dial; its hands stopped at the end of a shift that did not end
    for y in range(1, 6):
        for x in range(1, 6):
            if (x - 3) ** 2 + (y - 3) ** 2 <= 5:
                m.put(r, x, y, mul((212, 204, 178), m.rng.uniform(0.9, 1.0)))
    for (x, y) in ((3, 1), (3, 2), (3, 3), (4, 3)):
        m.put(r, x, y, BLACK)
    m.metal(m.part("lever", 8.5, 13, 9, 1, 1, 2), IRONL, 0.2, 0)
    m.metal(m.part("slot", 2.5, 9.5, 8.5, 5, 1.5, 3.5), IRONF, 0.3, 0.1)
    # the card rack: every slot full, nobody clocked out
    rack = m.part("rack", 9.5, 6, 10.5, 5, 11, 1.5)
    m.plain(rack, mul(OLDWOOD, 0.55), 4, "wood")
    for row, y in enumerate((9, 12.5, 16)):
        for i in range(2):
            c = m.part("card%d_%d" % (row, i), 10 + i * 2.2, y, 10.2, 1.8, 1.5 + 0.5 * ((i + row) % 2), 0.4)
            m.plain(c, mul(PAPER, 0.85 - 0.08 * ((i + row) % 2)), 4)
    # one card on the ground
    m.plain(m.part("dropped", 2, 0, 2, 2, 0.3, 3, ([3, 0, 3.5], "y", 22.5)), PAPER, 4)
    return m


def empty_pegs():
    m = Foundry("empty_pegs", "Empty Pegs", 808, 0)
    for i, x in enumerate((0, 14)):
        m.charred(m.part("leg%d" % i, x, 0, 13, 2, 22, 2), OLDWOOD)
    board = m.part("board", 1, 8, 14, 14, 13, 1)
    m.plain(board, OLDWOOD, 6, "wood")
    rb = board.rect("north")
    for k, x in enumerate((1, 6, 11)):               # a name plate above each peg, the names worn off
        for dx in range(3):
            m.put(rb, x + dx, 1, mul(PAPER, 0.8))
        m.put(rb, x + 1, 1, mul(BLACK, 3))
    for k, x in enumerate((2.5, 7.5, 12.5)):
        m.metal(m.part("peg%d" % k, x, 17, 11.5, 1, 1, 2.5), IRONL, 0.3, 0)
    # two aprons hung up for the next shift, and a helmet
    for k, x in enumerate((1, 11)):
        ap = m.part("apron%d" % k, x, 6, 12.2, 4, 11, 1)
        m.plain(ap, mul(LEATHER, 0.7), 6, "earth")
        ra = ap.rect("north")
        for y in range(ra[3]):
            for xx in range(ra[2]):
                if m.rng.random() < 0.18 + y * 0.03:
                    m.put(ra, xx, y, mul(SOOT, m.rng.uniform(0.9, 1.3)))
        m.plain(m.part("strap%d" % k, x + 1.5, 16, 12, 1, 1.5, 0.5), mul(LEATHER, 0.5), 4)
    hel = m.part("helmet", 5.5, 13, 9.5, 5, 3, 5)
    m.metal(hel, HELMET, 0.25, 0.45)
    m.metal(m.part("brim", 5, 13, 9, 6, 0.5, 6), HELMET, 0.25, 0.3)
    m.plain(m.part("chinstrap", 7.5, 10, 11.5, 1, 3, 0.5), mul(LEATHER, 0.5), 4)
    # their gloves, dropped under the pegs
    m.plain(m.part("glove", 6, 0, 10, 4, 1, 3, ([8, 0, 11], "y", 22.5)), mul(LEATHER, 0.8), 5, "earth")
    return m


def derailed_cart():
    m = Foundry("derailed_cart", "Derailed Ore Cart", 809, 0)
    for i, x in enumerate((2, 13)):
        m.metal(m.part("rail%d" % i, x, 0, 0, 1, 1, 16, ([x, 0, 8], "y", 22.5) if i else None), IRONL, 0.5, 0)
    for z in (1, 6, 11):
        m.charred(m.part("tie%d" % z, 1, 0, z, 14, 0.5, 2), OLDWOOD)
    rot = ([3, 1, 8], "z", 22.5)
    body = m.part("body", 3, 1.5, 3, 10, 7, 10, rot)
    m.metal(body, mix(RUSTF, IRONF, 0.75), 0.4, 0.35)
    for y in (1, 5):
        m.band(body, y, mul(IRONF, 0.7))
    for f in ("north", "east", "south", "west"):     # the dark rim along its mouth
        rb = body.rect(f)
        for x in range(rb[2]):
            m.put(rb, x, 0, mul(SOOT, 1.4))
    m.coal(m.part("load", 4, 7.6, 4, 8, 0.5, 8, rot))
    for i, z in enumerate((3.5, 10.5)):
        m.metal(m.part("wheel_l%d" % i, 2.5, 0.5, z, 1, 3, 3), IRONF, 0.3, 0)
    m.metal(m.part("wheel_r", 12, 5.5, 3.5, 1, 3, 3, rot), IRONF, 0.3, 0)
    # the one that came off, and the ore that spilled
    m.metal(m.part("lost_wheel", 11, 0, 0, 4, 1, 4), IRONF, 0.3, 0)
    for i, (x, z, c) in enumerate(((1, 13, (150, 118, 96)), (4, 13.5, COAL), (6, 12.5, (160, 96, 70)), (0, 10, COAL))):
        m.plain(m.part("ore%d" % i, x, 0, z, 2, 2, 2), c, 12, "earth")
    return m


def cage_lamp():
    m = Foundry("cage_lamp", "Cage Lamp", 810, 11)
    m.metal(m.part("foot", 4, 0, 6, 8, 1, 8), IRONF, 0.3, 0.2)
    m.metal(m.part("post", 7, 1, 9, 2, 22, 2), IRONF, 0.35, 0.2)
    m.metal(m.part("arm", 7, 21, 2, 2, 2, 8), IRONF, 0.35, 0)
    m.metal(m.part("hanger", 7.5, 18, 3.5, 1, 3, 1), IRONL, 0.2, 0)
    m.metal(m.part("cap", 5, 17, 1.5, 6, 1, 5), IRONF, 0.3, 0)
    m.metal(m.part("base", 5, 11, 1.5, 6, 1, 5), IRONF, 0.3, 0)
    bulb = m.part("bulb", 6.5, 12, 2.5, 3, 5, 3)
    m.glow(bulb, LAMP)
    for f in SHADE:                      # soot streaking the glass, a crack
        r = bulb.rect(f)
        for _ in range(2):
            m.put(r, m.rng.randrange(r[2]), m.rng.randrange(r[3]), mix(LAMP, SOOT, 0.55))
    for i, (x, z) in enumerate(((5, 1.5), (10, 1.5), (5, 5.5), (10, 5.5))):
        m.metal(m.part("bar%d" % i, x, 12, z, 1, 5, 1), IRONF, 0.3, 0)
    m.metal(m.part("belt", 5, 14.5, 1.5, 6, 0.5, 5), IRONF, 0.3, 0)
    return m


def breathing_bellows():
    m = Foundry("breathing_bellows", "Breathing Bellows", 811, 0)
    for i, (x, z) in enumerate(((2, 5), (12, 5), (2, 11), (12, 11))):
        m.charred(m.part("leg%d" % i, x, 0, z, 2, 5, 2), OLDWOOD)
    m.charred(m.part("bed", 1, 5, 4, 14, 1, 9), OLDWOOD)
    m.charred(m.part("bottom_board", 2, 6, 4, 12, 1, 10), OLDWOOD)
    bag = m.part("bag", 3, 7, 5, 10, 4, 9)
    m.plain(bag, LEATHER, 7, "earth")
    for f in ("north", "east", "west", "south"):
        r = bag.rect(f)
        for x in range(r[2]):
            m.put(r, x, 1, mul(LEATHER, SHADE[f] * 0.55))
            m.put(r, x, 3, mul(LEATHER, SHADE[f] * 0.55))
    m.charred(m.part("top_board", 2, 11, 4, 12, 1, 11, ([8, 11, 4], "x", 22.5)), OLDWOOD)
    m.charred(m.part("handle", 6, 12.5, 14, 4, 1, 3, ([8, 11, 4], "x", 22.5)), OLDWOOD)
    m.metal(m.part("nozzle", 7, 7, 0, 2, 2, 5), IRONF, 0.4, 0.5)
    m.plain(m.part("ash", 4, 0, 0, 8, 0.5, 4), ASHG, 10, "earth")
    return m


SMALL = [spilled_crucible, mould_tray, struck_anvil, stokers_heap, leaking_drum, pressure_valve, shift_clock,
         empty_pegs, cage_lamp]
# 0.72.0: derailed_cart and breathing_bellows are drawn at full size below (XL).


# ---------------------------------------------------------------- bigger than a block

def great_ladle():
    m = Foundry("great_ladle", "Great Ladle", 821, 12)
    for i, x in enumerate((-15, 28)):
        p = m.part("post%d" % i, x, 0, 4, 3, 29, 4)
        m.metal(p, IRONF, 0.3, 0.35)
        m.rivet_row(p, ("north",), -1, 3)
        m.metal(m.part("knee%d" % i, x - 1, 0, 2, 5, 3, 8), IRONF, 0.3, 0.5)
    m.metal(m.part("beam", -16, 29, 3, 48, 3, 6), IRONF, 0.35, 0.2)
    m.metal(m.part("pin_l", -12, 18, 5, 6, 2, 2), IRONL, 0.4, 0)
    m.metal(m.part("pin_r", 22, 18, 5, 6, 2, 2), IRONL, 0.4, 0)
    pivot = ([8, 19, 6], "x", -22.5)
    bowl = m.part("bowl", -6, 8, -4, 28, 18, 20, pivot)
    m.metal(bowl, (72, 64, 60), 0.45, 0.55)
    m.band(bowl, 3, RUSTD)
    m.band(bowl, 14, RUSTD)
    m.slag(m.part("melt", -5, 25.6, -3, 26, 1, 18, pivot), 0.4)
    m.metal(m.part("lip", -7, 24, -6, 30, 3, 3, pivot), (64, 58, 54), 0.4, 0.4)
    # the pour froze where it fell, and went across the floor
    m.slag(m.part("stream", 5, 1, -9, 5, 20, 3), 0.3)
    m.slag(m.part("heap", 1, 0, -14, 12, 7, 8), 0.45)
    m.slag(m.part("spill", -15, 0, -16, 46, 4, 15), 0.55)
    # the skimmer they were holding, dropped across it
    m.charred(m.part("skimmer", -13, 4, -6, 22, 1, 1, ([-2, 4, -6], "y", 22.5)), CHARW)
    m.metal(m.part("skimmer_head", -14, 4, -9, 2, 1, 5, ([-2, 4, -6], "y", 22.5)), IRONF, 0.4, 0.4)
    m.metal(m.part("chain", 7.5, 26, 5.5, 1, 3, 1), IRONL, 0.3, 0)
    cells = [(a, 0, b) for a in (-1, 0, 1) for b in (-1, 0)] + [(-1, 1, 0), (1, 1, 0)]
    boxes = [(-15, 0, -16, 31, 4, -1), (-15, 0, 2, -10, 32, 10), (27, 0, 2, 32, 32, 10), (1, 0, -14, 13, 7, -6),
             (-6, 4, -8, 22, 22, 12)]
    m.big = (cells, boxes)
    return m


def ember_furnace():
    m = Foundry("ember_furnace", "Ember Furnace", 822, 13)
    body = m.part("body", 1, 0, 2, 30, 18, 28)
    m.bricks(body, BRICK, 0.5)
    m.metal(m.part("plinth", 0, 0, 1, 32, 3, 30), IRONF, 0.3, 0.6)
    m.metal(m.part("cap", 3, 18, 4, 26, 3, 24), IRONF, 0.35, 0.3)
    chim = m.part("chimney", 17, 21, 15, 8, 11, 8)
    m.bricks(chim, mul(BRICK, 0.85), 0.9)
    m.metal(m.part("chimney_band", 16.5, 27, 14.5, 9, 2, 9), RUSTD, 0.5, 0.2)
    # the mouth: the fire was never put out
    mouth = m.part("mouth", 8, 4, 1.5, 16, 11, 1)
    m.slag(mouth, 0.25)
    r = mouth.rect("north")
    for x in range(0, r[2], 3):
        for y in range(r[3]):
            m.put(r, x, y, mul(SOOT, 1.2))
    for x in range(r[2]):
        m.put(r, x, 0, mul(SOOT, 1.2))
        m.put(r, x, r[3] - 1, mul(SOOT, 1.2))
    m.metal(m.part("arch", 6, 15, 0.5, 20, 3, 2), IRONF, 0.3, 0.4)
    fr = body.rect("north")                          # soot licking up the bricks above the mouth
    for x in range(6, 24):
        for y in range(0, 9 - abs(x - 15) // 2):
            if m.rng.random() < 0.8:
                m.put(fr, x, y, mul(SOOT, m.rng.uniform(0.8, 1.3)))
    # the door, hanging open on one hinge
    m.metal(m.part("door", 23, 4, 0, 9, 11, 1, ([32, 4, 1], "y", -45)), IRONF, 0.3, 0.4)
    # the stoker's scuttle, still full
    m.metal(m.part("scuttle", 1, 0, -6, 6, 4, 5), RUSTD, 0.5, 0.3)
    m.coal(m.part("scuttle_coal", 1.5, 4, -5.5, 5, 0.6, 4))
    m.metal(m.part("poker", -1, 0, -2, 1, 1, 14, ([0, 0, 5], "y", 22.5)), IRONL, 0.3, 0)
    cells = [(1, 0, 0), (0, 0, 1), (1, 0, 1), (0, 1, 0), (1, 1, 0), (0, 1, 1), (1, 1, 1)]
    boxes = [(0, 0, 1, 32, 18, 31), (3, 18, 4, 29, 21, 28), (17, 21, 15, 25, 32, 23)]
    m.big = (cells, boxes)
    return m


def burst_pipe_run():
    m = Foundry("burst_pipe_run", "Burst Pipe Run", 823, 6)
    for i, x in enumerate((-13, 5, 23)):
        for j, z in enumerate((4, 10)):
            m.metal(m.part("leg%d_%d" % (i, j), x + 1, 0, z, 2, 14, 2), IRONF, 0.4, 0.3)
        m.metal(m.part("saddle%d" % i, x, 14, 3, 4, 2, 10), IRONF, 0.4, 0.2)
    pipe_c = mix(RUSTF, IRONF, 0.7)
    m.metal(m.part("pipe_l", -16, 16, 5, 24, 6, 6), pipe_c, 0.55, 0.1)
    m.metal(m.part("pipe_r", 12, 16, 5, 20, 6, 6), pipe_c, 0.55, 0.1)
    for i, x in enumerate((-6, 14, 26)):
        m.metal(m.part("flange%d" % i, x, 15, 4, 2, 8, 8), IRONF, 0.4, 0.1)
    # the joint that gave: torn lips, and green running out
    m.metal(m.part("torn_a", 8, 17, 5, 2, 5, 6, ([8, 19, 8], "z", -22.5)), RUSTD, 0.6, 0.2)
    m.metal(m.part("torn_b", 10, 15.5, 5.5, 2, 5, 5, ([12, 18, 8], "z", 22.5)), RUSTD, 0.6, 0.2)
    m.acid(m.part("gush", 9.5, 1, 7, 2, 16, 2))
    m.acid(m.part("pool", 1, 0, 1, 18, 0.5, 13))
    m.acid(m.part("drip", 25, 1, 7.5, 1, 14, 1))
    m.acid(m.part("pool2", 22, 0, 5, 6, 0.5, 5))
    # the valve that would have shut it, chained shut the wrong way
    m.metal(m.part("valve_stem", -3, 22, 7, 2, 4, 2), IRONL, 0.3, 0)
    for i, (x, z, w, d) in enumerate(((-6, 4, 8, 1), (-6, 11, 8, 1), (-6, 4, 1, 8), (1, 4, 1, 8), (-2.5, 4, 1, 8))):
        m.metal(m.part("wheel%d" % i, x, 26, z, w, 1, d), mix(REDZ, RUSTD, 0.5), 0.4, 0)
    m.metal(m.part("chain", -3, 21, 4.5, 1, 6, 1), IRONL, 0.2, 0)
    m.metal(m.part("lock", -3.5, 19, 4, 2, 3, 1), (150, 130, 60), 0.3, 0)
    cells = [(-1, 0, 0), (1, 0, 0), (-1, 1, 0), (0, 1, 0), (1, 1, 0)]
    boxes = [(-16, 14, 4, 32, 22, 12), (-13, 0, 3, -9, 16, 13), (5, 0, 3, 9, 16, 13), (23, 0, 3, 27, 16, 13), (-6, 22, 4, 2, 27, 12)]
    m.big = (cells, boxes)
    return m


def shift_lockers():
    m = Foundry("shift_lockers", "Shift Lockers", 824, 0)
    LOCK = (70, 82, 78)

    def door(p, n, hand=False):
        m.metal(p, LOCK, 0.4, 0.35)
        r = p.rect("north")
        for y in (3, 5, 7):                       # vents
            for x in range(2, r[2] - 2):
                m.put(r, x, y, mul(BLACK, 2.0))
        for x in range(2, 6):                     # a number plate, the number scratched off
            m.put(r, x, 10, mul(PAPER, 0.75))
        m.put(r, r[2] - 2, 16, IRONL)
        m.put(r, r[2] - 2, 17, IRONL)
        for _ in range(3):                        # dents
            x, y = m.rng.randrange(1, r[2] - 1), m.rng.randrange(12, r[3] - 1)
            m.put(r, x, y, mul(LOCK, 0.55))
        if hand:                                  # a sooty hand, flat on the door, as if holding it shut
            for (x, y) in ((2, 15), (3, 14), (4, 14), (5, 15), (2, 16), (3, 16), (4, 16), (5, 16), (3, 17), (4, 17),
                           (1, 13), (2, 12), (3, 11), (4, 11), (5, 12), (6, 14)):
                m.put(r, x, y, mul(SOOT, 1.1))

    m.metal(m.part("plinth", 0, 0, 5, 32, 2, 11), IRONF, 0.3, 0.5)
    for i, x in enumerate((0, 8, 24)):
        door(m.part("locker%d" % i, x, 2, 6, 8, 28, 10), i, hand=i == 1)
    # number three hangs open; someone's things are still in it
    m.metal(m.part("back3", 16, 2, 14, 8, 28, 2), mul(LOCK, 0.3), 0.2, 0.2)
    m.metal(m.part("top3", 16, 28, 6, 8, 2, 8), LOCK, 0.3, 0.2)
    m.metal(m.part("shelf3", 16, 21, 6, 8, 1, 8), mul(LOCK, 0.8), 0.3, 0)
    m.metal(m.part("helmet", 17.5, 22, 8, 5, 3, 5), HELMET, 0.25, 0.45)
    m.metal(m.part("brim", 17, 22, 7.5, 6, 0.5, 6), HELMET, 0.25, 0.3)
    m.metal(m.part("tin", 17, 2, 9, 5, 3, 3), (120, 110, 96), 0.4, 0.1)
    m.metal(m.part("tin_handle", 18.5, 5, 10, 2, 1, 1), IRONL, 0.2, 0)
    m.plain(m.part("coat", 18, 8, 12, 5, 12, 1.5), mul(LEATHER, 0.6), 6, "earth")
    door(m.part("door3", 16, 2, 5, 8, 28, 1, ([16, 2, 6], "y", -45)), 3)
    m.metal(m.part("cornice", 0, 30, 5.5, 32, 1, 11), IRONF, 0.3, 0.2)
    cells = [(1, 0, 0), (0, 1, 0), (1, 1, 0)]
    boxes = [(0, 0, 5, 32, 31, 16)]
    m.big = (cells, boxes)
    return m


BIG = [great_ladle, ember_furnace, burst_pipe_run, shift_lockers]


# ---------------------------------------------------------------- 0.72.0: full size (make_props.Big, any number of blocks)

class FBig(mp.Big):
    """A Foundry drawing at full size: make_props.Big with the Foundry's materials."""
    creepers = mg.Garden.creepers
    leafy = mg.Garden.leafy
    metal = Foundry.metal
    rivet_row = Foundry.rivet_row
    band = Foundry.band
    slag = Foundry.slag
    acid = Foundry.acid
    coal = Foundry.coal
    charred = Foundry.charred
    bricks = Foundry.bricks


def xl_breathing_bellows():
    """A forge bellows two blocks long. Nobody works it, and still, now and then, it breathes."""
    m = FBig("breathing_bellows", "Breathing Bellows", 811, size=512)
    for i, (x, z) in enumerate(((1, 2), (28, 2), (1, 12), (28, 12))):
        m.charred(m.part("leg%d" % i, x, 0, z, 3, 7, 3), OLDWOOD)
    m.charred(m.part("bed", 0, 7, 1, 32, 2, 15), OLDWOOD)
    bag = m.part("bag", 4, 9, 2, 26, 7, 13)
    m.plain(bag, LEATHER, 7, "earth")
    for f in ("north", "east", "west", "south"):
        r = bag.rect(f)
        for x in range(r[2]):
            for y in (1, 3, 5):
                m.put(r, x, y, mul(LEATHER, SHADE[f] * 0.5))
    rs = bag.rect("north")                          # patched where it split, more than once
    for (x, y, w) in ((5, 2, 4), (14, 4, 5), (20, 1, 3)):
        for k in range(w):
            m.put(rs, x + k, y, mul(PAPER, 0.55))
    m.charred(m.part("top_board", 3, 16, 1, 28, 2, 15), OLDWOOD)
    m.charred(m.part("handle", 30, 17, 6, 2, 2, 5), OLDWOOD)
    m.charred(m.part("handle_bar", 31, 17, 4, 1, 1, 9), OLDWOOD, 0)
    m.metal(m.part("nozzle", -6, 10, 6, 10, 4, 4), IRONF, 0.4, 0.5)
    m.metal(m.part("nozzle_tip", -9, 11, 7, 3, 2, 2), IRONL, 0.4, 0.6)
    m.plain(m.part("ash", -12, 0, 2, 12, 1, 12), ASHG, 10, "earth")
    for i, (x, z) in enumerate(((-10, 4), (-5, 9), (-8, 11))):
        m.slag(m.part("ember%d" % i, x, 1, z, 1, 1, 1), 0.2)
    return m


def xl_derailed_cart():
    """An ore cart off its rails at the end of a track that goes nowhere. Long scratches on its side, from inside."""
    m = FBig("derailed_cart", "Derailed Ore Cart", 809, size=512)
    for i, x in enumerate((2, 13)):
        m.metal(m.part("rail%d" % i, x, 0, -10, 1, 1, 42), IRONL, 0.5, 0)
    for z in range(-9, 32, 6):
        m.charred(m.part("tie%d" % (z + 9), 0, 0, z, 16, 1, 2), OLDWOOD)
    m.charred(m.part("buffer", 0, 1, 29, 16, 6, 3), OLDWOOD)       # the end of the line
    rot = ([3, 1, 12], "z", 22.5)
    body = m.part("body", 2, 3, 3, 14, 11, 20, rot)
    m.metal(body, mix(RUSTF, IRONF, 0.75), 0.4, 0.35)
    for y in (1, 8):
        m.band(body, y, mul(IRONF, 0.7))
    for f in ("east", "west"):
        rb = body.rect(f)
        for (x0, y0) in ((4, 2), (7, 3), (10, 2)):              # four long scratches, side by side
            for k in range(6):
                m.put(rb, x0 + k // 2, y0 + k, mul(IRONL, 1.3))
    for f in ("north", "east", "south", "west"):
        rb = body.rect(f)
        for x in range(rb[2]):
            m.put(rb, x, 0, mul(SOOT, 1.4))
    m.coal(m.part("load", 3, 13, 4, 12, 1, 18, rot))
    for i, z in enumerate((5, 17)):
        m.metal(m.part("wheel_l%d" % i, 1, 1, z, 1, 5, 5), IRONF, 0.3, 0)
    m.metal(m.part("wheel_r", 15, 6, 5, 1, 5, 5, rot), IRONF, 0.3, 0)
    m.metal(m.part("lost_wheel", 16, 0, 22, 5, 1, 5), IRONF, 0.3, 0)
    for i, (x, z, c) in enumerate(((17, 12, (150, 118, 96)), (20, 15, COAL), (18, 6, (160, 96, 70)), (22, 9, COAL), (19, 18, COAL))):
        m.plain(m.part("ore%d" % i, x, 0, z, 3, 2, 3), c, 12, "earth")
    return m


def smokestack_stump():
    """What is left of a great chimney: two blocks wide, six high, broken off. It is warm inside. Something glows down there."""
    m = FBig("smokestack_stump", "Smokestack Stump", 823, light=6, size=512)
    m.bricks(m.part("plinth", -2, 0, -2, 36, 6, 36), mul(BRICK, 0.85), 0.2)
    for i, (x, z, w, d, h) in enumerate(((0, 0, 32, 5, 88), (0, 27, 32, 5, 80), (0, 5, 5, 22, 84), (27, 5, 5, 22, 70))):
        m.bricks(m.part("wall%d" % i, x, 6, z, w, h, d), BRICK, 0.6)
    m.bricks(m.part("jag0", 6, 90, 0, 10, 4, 5), BRICK, 0.9)        # broken teeth along the top
    m.bricks(m.part("jag1", 0, 88, 5, 5, 6, 8), BRICK, 0.9)
    m.metal(m.part("band0", -1, 30, -1, 34, 2, 34), IRONF, 0.6, 0.5)
    m.metal(m.part("band1", -1, 62, -1, 34, 2, 34), IRONF, 0.6, 0.5)
    m.slag(m.part("glow", 5, 6, 5, 22, 2, 22), 0.5)                 # embers at the bottom of the flue
    m.metal(m.part("door", 10, 6, -1, 12, 12, 1), IRONF, 0.5, 0.6)  # the clean-out door, ajar
    rd = m.parts[-1].rect("north")
    m.fill((rd[0] + 3, rd[1] + 3, 6, 6), mul(SLAG, 0.55), 2)
    for k, y in enumerate(range(10, 78, 8)):                        # a ladder up the side, rungs missing
        if k in (3, 6):
            continue
        m.metal(m.part("rung%d" % k, 31, y, 12, 3, 1, 8), IRONL, 0.6, 0)
    for i, z in enumerate((11, 20)):
        m.metal(m.part("rail%d" % i, 33, 8, z, 1, 72, 1), IRONF, 0.6, 0)
    m.plain(m.part("rubble", 34, 0, 20, 6, 3, 12), mul(BRICK, 0.8), 10, "earth")
    return mg.shift(m, -8, -8)


def crane_hook():
    """A wall crane, its arm out over nothing, its hook hanging empty and swinging a little."""
    m = FBig("crane_hook", "Crane Hook", 824, size=512)
    m.metal(m.part("foot", -14, 0, 2, 12, 3, 12), IRONF, 0.4, 0.4)
    p = m.part("mast", -11, 3, 5, 6, 72, 6)
    m.metal(p, IRONF, 0.35, 0.3)
    m.rivet_row(p, ("north", "south"), 2, 3)
    m.metal(m.part("jib", -12, 70, 6, 44, 4, 4), IRONF, 0.35, 0.2)
    m.metal(m.part("brace", -8, 58, 7, 3, 12, 2), IRONF, 0.35, 0.2)
    m.metal(m.part("brace2", -5, 62, 7, 10, 3, 2), IRONF, 0.35, 0.2)
    m.metal(m.part("counter", -16, 64, 4, 5, 8, 8), mul(IRONF, 0.7), 0.5, 0.5)
    m.metal(m.part("trolley", 22, 66, 5, 6, 4, 6), IRONF, 0.5, 0.4)
    for y in range(24, 66, 3):
        m.metal(m.part("chain%d" % y, 24, y, 7, 2, 2, 2), IRONL, 0.5, 0)
    m.metal(m.part("block", 22, 18, 5, 6, 6, 6), IRONF, 0.5, 0.4)
    m.metal(m.part("hook_shank", 24, 12, 7, 2, 6, 2), IRONL, 0.5, 0)
    m.metal(m.part("hook_curve", 24, 9, 4, 2, 3, 5), IRONL, 0.5, 0)
    m.metal(m.part("hook_tip", 24, 11, 3, 2, 4, 2), IRONL, 0.5, 0)
    m.plain(m.part("helmet", 18, 0, 14, 6, 3, 6), HELMET, 6, "rust")     # dropped right under it
    m.solid[:] = [b for b in m.solid if not (b[0] >= 18 and b[1] >= 6)]
    return m


def half_buried_gear():
    """A cogwheel three blocks across, sunk to its axle in the ground, as if it had fallen out of the sky."""
    m = FBig("half_buried_gear", "Half-Buried Gear", 825, size=512)
    R, cx, w = 22, 8, 6
    z = 5
    for y in range(0, R, 4):                     # the wheel's visible half, in rows
        half = int((R * R - (y + 2) ** 2) ** 0.5)
        m.metal(m.part("rim%d" % y, cx - half, y, z, 2 * half, 4, w), mul(IRONF, 1.05), 0.55, 0.2)
    # spokes cut through it: holes painted dark, and a hub
    m.metal(m.part("hub", cx - 5, 0, z - 2, 10, 6, w + 4), IRONL, 0.4, 0)
    for k in range(-3, 4):                       # teeth round the top
        a = math.pi / 2 + k * math.pi / 8
        tx, ty = cx + (R + 2) * math.cos(a), (R + 2) * math.sin(a)
        if ty < 3:
            continue
        m.metal(m.part("tooth%d" % (k + 3), int(round(tx)) - 2, int(round(ty)) - 2, z, 4, 4, w), IRONF, 0.6, 0.2)
    for f in ("north", "south"):
        for p in m.parts:
            if p.name.startswith("rim") and p.name != "rim0":
                r = p.rect(f)
                for x in range(r[2]):
                    if (x // 5) % 3 == 1:
                        for y in range(r[3]):
                            m.put(r, x, y, mul(SOOT, 1.2))
    m.plain(m.part("mound_n", -16, 0, 1, 48, 2, 4), ASHG, 10, "earth")
    m.plain(m.part("mound_s", -16, 0, 11, 48, 2, 4), ASHG, 10, "earth")
    return m


XL = [xl_breathing_bellows, xl_derailed_cart, smokestack_stump, crane_hook, half_buried_gear]


def num(v):
    return "%sF" % (int(v) if float(v).is_integer() else v)


def build():
    small = [f() for f in SMALL]
    big = [f() for f in BIG]
    mm.OUT = OUT
    lang_path = os.path.join(OUT, "lang", "en_us.json")
    with open(lang_path, encoding="utf-8") as f:
        lang = json.load(f)
    srows, brows = [], []
    for m in small + big:
        for p in m.parts:       # a block model may not reach past -16..32 on any axis (turned parts are not checked)
            assert all(-16 <= v <= 32 for v in (p.x, p.y, p.z, p.x + p.w, p.y + p.h, p.z + p.d)), (m.name, p.name)
        m.save()
        state = {"variants": {"facing=" + d: ({"model": "nightblock:block/" + m.name, "y": y} if y else {"model": "nightblock:block/" + m.name})
                              for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}
        with open(os.path.join(OUT, "blockstates", m.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(state, f)
        with open(os.path.join(OUT, "models", "item", m.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump({"parent": "nightblock:block/" + m.name}, f)
        lang["block.nightblock." + m.name] = m.title
        if m.big:
            cells, boxes = m.big
            for c in cells:
                assert abs(c[0]) <= 1 and abs(c[2]) <= 1 and 0 <= c[1] <= 1, (m.name, c)
            brows.append('            {"%s", %d, new int[][]{%s}, new float[][]{%s}},' % (
                m.name, m.light, ", ".join("{%d, %d, %d}" % c for c in cells),
                ", ".join("{" + ", ".join(num(v) for v in b) + "}" for b in boxes)))
        else:
            srows.append('            {"%s", %d, %s},' % (m.name, m.light, ", ".join(num(v) for v in m.box())))
    for f in XL:
        brows.append(mp.big_row(f(), lang))
    with open(lang_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write("\n")
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write("package dev.nightblock;\n\n/**\n * Written by tools/make_foundry.py: the Foundry's props. Rows as GardenList's: SMALL is name, light, the box it fills\n"
                " * in sixteenths of a block (front to the north); BIG is name, light, the cells it fills besides its own (x, y, z in\n"
                " * blocks, front to the north), and its collision boxes in model units.\n */\n"
                "final class FoundryList {\n    private FoundryList() {}\n\n    static final Object[][] SMALL = {\n" + "\n".join(srows) + "\n    };\n\n"
                "    static final Object[][] BIG = {\n" + "\n".join(brows) + "\n    };\n}\n")
    print("wrote", len(small), "small,", len(big), "big and", len(XL), "full-size foundry props")


if __name__ == "__main__":
    build()
