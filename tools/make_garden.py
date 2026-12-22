"""The Sunken Garden's props (0.66.0): a garden that drowned and rotted with nobody left to tend it. Same method as
tools/make_props.py (box models with their own painted textures, nothing from vanilla or anyone else's pack); leaves,
vines and thorns are flat cards with see-through gaps (cutout). The front of each faces north.

Eleven stand on one block (some reach a little into the block above, as the obelisk does). Four are bigger: the model
sits on one block (the "master") and reaches out over its neighbours (a block model may span -16..32 on each axis);
invisible Garden Part blocks fill the other cells it needs to bump into. Their cells and collision boxes are written
into GardenList.java for Props to use.

Run from the project folder:  python tools/make_garden.py
Writes  assets/nightblock/models/block/<name>.json, textures/block/<name>.png, blockstates/<name>.json,
        models/item/<name>.json, the names into lang/en_us.json,
        src/main/java/dev/nightblock/GardenList.java
"""
import json, math, os
import make_machines as mm

mm.S = 256                       # the big pieces need a bigger sheet
import make_props as mp
from make_machines import mul, mix, SHADE

OUT = mp.OUT
JAVA = os.path.join(mp.HERE, "..", "src", "main", "java", "dev", "nightblock", "GardenList.java")

# ---- the drowned garden's colours: moss-black, drowned green-grey, bone-pale, cold blue-green light
GSTONE = (96, 104, 96)
GDARK = (62, 70, 64)
SLIME = (70, 92, 52)
MURK = (44, 58, 48)
SCUM = (86, 104, 56)
STEM = (34, 36, 30)
DEADLEAF = (60, 66, 46)
GREYLEAF = (104, 110, 96)
PALE = (206, 202, 182)
ROOT = (66, 52, 40)
ROOTPALE = (176, 168, 146)
ROTWOOD = (72, 60, 46)
DAMPWOOD = (88, 76, 58)
CLAY = (118, 80, 62)
VERDIGRIS = (64, 98, 86)
IRONG = (46, 52, 50)
RUSTG = (104, 72, 50)
CLOTH = (88, 76, 86)
PAGE = (196, 188, 160)
STRAW = (120, 104, 62)
CHAR = (40, 34, 28)
COLD = (150, 236, 206)
FOG = (178, 190, 180)
BLACK = (22, 24, 22)


class Garden(mp.Prop):
    cutout = False
    big = None              # for the big ones: (cells, collision boxes), in north-facing model units

    def model(self):
        m = super().model()
        m["credit"] = "Nightblock - made with tools/make_garden.py"
        for el in m["elements"]:
            for f in list(el["faces"]):
                uv = el["faces"][f]["uv"]
                if uv[0] == uv[2] or uv[1] == uv[3]:
                    del el["faces"][f]
        if self.cutout:
            m["render_type"] = "minecraft:cutout"
        if self.big:
            m["display"]["gui"]["scale"] = [0.22, 0.22, 0.22]
            m["display"]["gui"]["translation"] = [0, 0, 0]
            m["display"]["ground"]["scale"] = [0.12, 0.12, 0.12]
        return m

    # ---- cards: a flat sheet, painted on both faces, see-through between the strokes
    def card(self, name, x, y, z, w, h, along="x", rot=None):
        self.cutout = True
        return self.part(name, x, y, z, w if along == "x" else 0, h, 0 if along == "x" else w, rot)

    def card_faces(self, p):
        return ("north", "south") if p.d == 0 else ("west", "east")

    def creepers(self, p, n, stem=STEM, leaf=DEADLEAF, thorns=0.0, droop=True, flowers=None, top_only=False, start=None):
        """Stems that wander down (or up) a card, with leaves, thorns, and now and then a dead flower."""
        faces = self.card_faces(p)
        r0 = p.rect(faces[0])
        w, h = r0[2], r0[3]
        strokes = []
        for i in range(n):
            x = start[i % len(start)] if start else self.rng.randrange(w)
            y = 0 if droop else h - 1
            length = self.rng.randint(h // 2, h) if not top_only else self.rng.randint(2, max(3, h // 3))
            for k in range(length):
                strokes.append((x, y, "s"))
                if self.rng.random() < 0.55:
                    strokes.append((x + self.rng.choice((-1, 1)), y, "l"))
                if thorns and self.rng.random() < thorns:
                    strokes.append((x + self.rng.choice((-1, 1)), y + self.rng.choice((-1, 0)), "t"))
                if flowers and self.rng.random() < 0.05:
                    strokes.append((x, y, "f"))
                x = max(0, min(w - 1, x + self.rng.choice((-1, 0, 0, 0, 1))))
                y += 1 if droop else -1
                if not 0 <= y < h:
                    break
        for f in faces:
            r = p.rect(f)
            sh = 1.0 if f in ("north", "west") else 0.85
            for x, y, kind in strokes:
                c = {"s": stem, "l": leaf, "t": mul(PALE, 0.7), "f": flowers or PALE}[kind]
                self.put(r, x, y, mul(c, sh * self.rng.uniform(0.85, 1.12)))

    # ---- materials
    def wood(self, p, c=ROTWOOD, rot=0.25):
        self.plain(p, c, 6, "wood")
        for f in SHADE:
            r = p.rect(f)
            for _ in range(int(r[2] * r[3] * rot * 0.3)):
                self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mul(SLIME, SHADE[f] * self.rng.uniform(0.7, 1.0)))

    def iron(self, p, c=IRONG):
        for f in SHADE:
            r = p.rect(f)
            self.fill(r, mul(c, SHADE[f]), 5)
            for _ in range(r[2] * r[3] // 3):
                self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mul(VERDIGRIS if self.rng.random() < 0.6 else RUSTG, SHADE[f] * self.rng.uniform(0.8, 1.1)))

    def leafy(self, p, c=DEADLEAF, holes=0.0):
        """A shaggy lump of dead leaves."""
        for f in SHADE:
            r = p.rect(f)
            for y in range(r[3]):
                for x in range(r[2]):
                    if holes and self.rng.random() < holes and f not in ("up", "down"):
                        continue
                    k = self.rng.uniform(0.62, 1.15)
                    self.put(r, x, y, mul(c if self.rng.random() < 0.8 else GREYLEAF, SHADE[f] * k))
            for _ in range(r[2] * r[3] // 10):
                self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mul(STEM, 1.0))
        if holes:
            self.cutout = True

    def water(self, p, c=MURK, ghost=None):
        for f in SHADE:
            r = p.rect(f)
            self.fill(r, mul(c, SHADE[f]), 4)
            if f == "up":
                for _ in range(r[2] * r[3] // 4):
                    x, y = self.rng.randrange(r[2]), self.rng.randrange(r[3])
                    for k in range(self.rng.randint(1, 4)):
                        self.put(r, x + k, y, mul(SCUM, self.rng.uniform(0.8, 1.1)))
                if ghost:
                    ghost(r)

    def stained(self, p, c=GSTONE, line=None, moss=0.35):
        """Garden stone; below line (in model units from the part's foot) it is darker, as if long under water."""
        self.stone(p, c, moss, 1)
        if line is None:
            return
        for f in ("north", "east", "south", "west"):
            r = p.rect(f)
            cut = r[3] - int(line)
            for y in range(max(0, cut), r[3]):
                for x in range(r[2]):
                    px = self.px[r[0] + x, r[1] + y]
                    self.put(r, x, y, mul(mix(px[:3], MURK, 0.45), 0.85))
            if 0 <= cut < r[3]:
                for x in range(r[2]):
                    self.put(r, x, cut, mul(BLACK, 1.4))
                    if self.rng.random() < 0.5 and cut + 1 < r[3]:
                        self.put(r, x, cut + 1, mul(SLIME, 0.8))


# ---------------------------------------------------------------- one block

def wilted_pot():
    m = Garden("wilted_pot", "Wilted Pot", 701, 0)
    pot = m.part("pot", 4, 0, 4, 8, 7, 8)
    m.plain(pot, CLAY, 7, "earth")
    m.carve(pot, ["...#", "..#.", ".##.", "#..."], "north", 1, 0.5)
    m.plain(m.part("rim", 3, 6, 3, 10, 2, 10), mul(CLAY, 1.08), 6)
    m.plain(m.part("soil", 4, 7, 4, 8, 1, 8), (36, 32, 26), 5, "earth")
    for i, (along, x, z) in enumerate((("x", 3, 8), ("z", 8, 3))):
        c = m.card("stems%d" % i, x, 8, z, 10, 11, along)
        m.creepers(c, 4, STEM, DEADLEAF, droop=False, start=[2, 4, 6, 8])
    # one pale flower left, hung on its stem, turned to face you
    m.plain(m.part("bloom", 7, 14, 6, 3, 3, 1, ([8, 15, 7], "x", -22.5)), PALE, 5)
    r = m.parts[-1].rect("north")
    m.put(r, 1, 1, mul(BLACK, 2.0))
    m.plain(m.part("bloom_stem", 8, 10, 7, 1, 5, 1), STEM, 3)
    return m


def drowned_trough():
    m = Garden("drowned_trough", "Drowned Trough", 702, 0)
    m.stained(m.part("trough", 1, 0, 4, 14, 7, 8), GSTONE, 3, 0.4)
    m.stone(m.part("lip_n", 0, 6, 3, 16, 2, 2), GDARK, 0.5, 0)
    m.stone(m.part("lip_s", 0, 6, 11, 16, 2, 2), GDARK, 0.5, 0)
    w = m.part("water", 2, 7, 5, 12, 0, 6)
    def ghost(r):  # a pale shape just under the scum
        for (x, y) in ((5, 2), (6, 2), (7, 3), (6, 3), (5, 3)):
            m.put(r, x, y, mix(MURK, PALE, 0.35))
    m.water(w, ghost=ghost)
    # a pale root, shaped like a hand, just breaking the surface
    m.plain(m.part("palm", 5, 7, 6, 4, 1, 3), ROOTPALE, 6, "bone")
    for i, (x, h) in enumerate(((5, 4), (6.5, 5), (8, 4))):
        m.plain(m.part("finger%d" % i, x, 7, 6, 1, h, 1, ([x, 7, 6.5], "x", -22.5)), ROOTPALE, 6, "bone")
    m.plain(m.part("thumb", 9, 7, 8, 1, 2, 1, ([9, 7, 8], "z", -22.5)), ROOTPALE, 6, "bone")
    c = m.card("weed", 1, 0, 3.9, 14, 7, "x")
    m.creepers(c, 4, SLIME, SCUM, droop=True, top_only=True)
    return m


def thorn_trellis():
    m = Garden("thorn_trellis", "Thorn Trellis", 703, 0)
    m.wood(m.part("post_l", 0, 0, 7, 2, 16, 2), ROTWOOD)
    m.wood(m.part("post_r", 14, 0, 7, 2, 14, 2, ([15, 0, 8], "z", -22.5)), ROTWOOD)
    for i, y in enumerate((3, 8, 13)):
        rot = ([8, y, 8], "z", 22.5) if i == 2 else None
        m.wood(m.part("rail%d" % i, 1, y, 7.5, 14, 1, 1, rot), DAMPWOOD)
    for i, x in enumerate((5, 10)):
        m.wood(m.part("slat%d" % i, x, 0, 7.5, 1, 15 - 4 * i, 1), DAMPWOOD)
    for i, z in enumerate((6.9, 9.1)):
        c = m.card("thorns%d" % i, 0, 0, z, 16, 16, "x")
        m.creepers(c, 6, STEM, mul(GREYLEAF, 0.8), thorns=0.35, droop=i == 0)
    return m


def strangled_pillar():
    m = Garden("strangled_pillar", "Strangled Pillar", 704, 0)
    m.stained(m.part("base", 3, 0, 3, 10, 3, 10), GDARK, 3)
    col = m.part("column", 4, 3, 4, 8, 18, 8)
    m.stained(col, GSTONE, 7, 0.45)
    m.carve(col, ["#.#.#", ".....", "#.#.#"], "north", 2, 0.6)
    m.stone(m.part("capital", 3, 21, 3, 10, 2, 10), GSTONE, 0.5, 0)
    # the urn has split open and a root fist has burst out of it
    m.plain(m.part("urn_l", 4, 23, 4, 4, 6, 8, ([6, 23, 8], "z", 22.5)), CLAY, 7, "earth")
    m.plain(m.part("urn_r", 8, 23, 4, 4, 6, 8, ([10, 23, 8], "z", -22.5)), CLAY, 7, "earth")
    m.plain(m.part("fist", 6, 24, 6, 4, 5, 4), ROOT, 7, "wood")
    for i, (x, z) in enumerate(((5.5, 5.5), (9.5, 5.5), (7.5, 9.5))):
        m.plain(m.part("knuckle%d" % i, x, 28, z, 1, 3, 1), ROOT, 6, "wood")
    # roots coiling down the column
    for i, (x, y, z, h) in enumerate(((3, 14, 6, 9), (5, 6, 3, 15), (12, 4, 8, 17), (9, 10, 12, 12), (3, 3, 10, 9))):
        m.plain(m.part("root%d" % i, x, y, z, 1, h, 1), ROOT, 6, "wood")
    m.plain(m.part("wrap0", 3, 18, 3, 10, 1, 1), ROOT, 6, "wood")
    m.plain(m.part("wrap1", 3, 9, 12, 10, 1, 1), ROOT, 6, "wood")
    c = m.card("ivy", 3.9, 4, 3, 10, 19, "z")
    m.creepers(c, 4, STEM, DEADLEAF, droop=True)
    return m


def waiting_bench():
    m = Garden("waiting_bench", "Waiting Bench", 705, 0)
    for i, (x, z) in enumerate(((1, 4), (1, 11), (14, 4), (14, 11))):
        m.iron(m.part("leg%d" % i, x, 0, z, 1, 7, 1))
    for i, x in enumerate((0, 15)):
        c = m.card("scroll%d" % i, x + 0.5, 0, 3, 10, 7, "z")
        r1, r2 = c.rect("west"), c.rect("east")
        for r in (r1, r2):
            for (px, py) in ((1, 6), (2, 5), (3, 5), (4, 6), (4, 7), (3, 7), (6, 6), (7, 5), (8, 5), (8, 6), (2, 2), (3, 1), (4, 1), (5, 2), (6, 2), (7, 1)):
                m.put(r, px, py - 1, mul(VERDIGRIS, 0.9))
    for i, z in enumerate((3, 6, 9)):
        rot = ([8, 7, z], "x", 22.5) if i == 1 else None
        m.wood(m.part("plank%d" % i, 0, 6.5 if i == 1 else 7, z, 16, 1, 3, rot), DAMPWOOD, 0.4)
    for i, x in enumerate((1, 14)):
        m.iron(m.part("back_post%d" % i, x, 7, 12, 1, 9, 1))
    m.iron(m.part("back_bar0", 1, 10, 12, 14, 1, 1))
    m.iron(m.part("back_bar1", 1, 15, 12, 14, 1, 1))
    # a shawl left on it, gone to mould, and an open book nobody came back for
    m.plain(m.part("shawl", 9, 8, 3, 5, 1, 7), CLOTH, 6, "earth")
    m.plain(m.part("shawl_hang", 9, 3, 2, 5, 6, 1), CLOTH, 6, "earth")
    book = m.part("book", 3, 8.5, 5, 4, 1, 3, ([5, 8, 6], "y", 22.5))
    m.plain(book, PAGE, 5)
    r = book.rect("up")
    for y in range(3):
        for x in (0, 2):
            m.put(r, x + (y % 2), y, mul(BLACK, 3.0))
    m.plain(m.part("cover", 2.5, 7.5, 4.5, 5, 1, 4, ([5, 8, 6], "y", 22.5)), (52, 34, 34), 4)
    return m


def overgrown_topiary():
    m = Garden("overgrown_topiary", "Overgrown Topiary", 706, 0)
    tub = m.part("tub", 3, 0, 3, 10, 6, 10)
    m.wood(tub, ROTWOOD)
    for f in SHADE:
        if f in ("up", "down"):
            continue
        r = tub.rect(f)
        for x in range(r[2]):
            m.put(r, x, 1, mul(IRONG, SHADE[f]))
            m.put(r, x, 4, mul(IRONG, SHADE[f]))
    m.leafy(m.part("body", 4, 6, 5, 8, 10, 6))
    m.leafy(m.part("shoulder_l", 2.5, 12, 5.5, 2, 4, 5, ([3.5, 12, 8], "z", 22.5)))
    m.leafy(m.part("shoulder_r", 11.5, 12, 5.5, 2, 4, 5, ([12.5, 12, 8], "z", -22.5)))
    head = m.part("head", 5, 16, 4, 6, 6, 6, ([8, 16, 7], "x", -22.5))
    m.leafy(head)
    r = head.rect("north")
    for (x, y) in ((1, 2), (4, 2)):  # two dark hollows where a face would be
        m.put(r, x, y, BLACK)
    for i, (x, z, along) in enumerate(((4, 4.5, "x"), (11.5, 5, "z"), (3.5, 6, "z"))):
        c = m.card("shag%d" % i, x, 8, z, 8, 14, along)
        m.creepers(c, 3, STEM, DEADLEAF, droop=True, top_only=True)
    return m


def weeping_cherub():
    m = Garden("weeping_cherub", "Weeping Cherub", 707, 0)
    PALE = mix((206, 202, 182), GSTONE, 0.55)
    m.stained(m.part("plinth", 3, 0, 3, 10, 4, 10), GDARK, 2)
    m.stone(m.part("body", 5, 4, 6, 6, 7, 5), PALE, 0.35, 0)
    m.stone(m.part("arm_l", 4, 6, 5, 2, 4, 2, ([5, 10, 6], "x", -22.5)), PALE, 0.3, 0)
    m.stone(m.part("arm_r", 10, 6, 5, 2, 4, 2, ([11, 10, 6], "x", -22.5)), PALE, 0.3, 0)
    m.stone(m.part("wing_l", 2, 7, 10, 4, 6, 1, ([5, 8, 10], "y", 22.5)), PALE, 0.4, 0)
    m.stone(m.part("wing_r", 10, 7, 10, 4, 6, 1, ([11, 8, 10], "y", -22.5)), PALE, 0.4, 0)
    head = m.part("head", 5, 11, 5, 6, 6, 6)
    m.stone(head, PALE, 0.25, 0)
    # face worn smooth; dark water stains run from where the eyes were
    r = head.rect("north")
    m.fill((r[0], r[1] + 1, r[2], r[3] - 2), mul(PALE, 0.95), 2)
    for x in (1, 4):
        for y in range(2, 6):
            m.put(r, x, y, mul(MURK, 0.9 if y > 2 else 0.6))
    body = m.parts[1].rect("north")
    for x in (1, 4):
        for y in range(0, 4):
            m.put(body, x, y, mul(MURK, 0.9))
    return m


def corpse_light_lamp():
    m = Garden("corpse_light_lamp", "Corpse-Light Lamp", 708, 9)
    m.iron(m.part("foot", 5, 0, 5, 6, 2, 6))
    m.iron(m.part("post", 7, 2, 7, 2, 19, 2, ([8, 2, 8], "x", 22.5)))
    m.iron(m.part("arm", 7, 20, 1, 2, 2, 7))
    m.iron(m.part("hook", 7.5, 17, 2.5, 1, 3, 1))
    m.iron(m.part("cap", 5, 16, 1, 6, 1, 5))
    bell = m.part("bell", 5.5, 11, 1.5, 5, 5, 4)
    m.glow(bell, mix(COLD, FOG, 0.4))
    for f in SHADE:  # cracks in the glass
        r = bell.rect(f)
        x = m.rng.randrange(r[2])
        for y in range(r[3]):
            if m.rng.random() < 0.7:
                m.put(r, x, y, mul(IRONG, 1.0))
            x = max(0, min(r[2] - 1, x + m.rng.choice((-1, 0, 1))))
    m.glow(m.part("wick", 7, 12, 3, 2, 3, 1), COLD)
    return m


def drowned_basket():
    m = Garden("drowned_basket", "Drowned Basket", 709, 0)
    m.wood(m.part("post", 7, 0, 9, 2, 25, 2), ROTWOOD)
    m.wood(m.part("crook", 7, 25, 3, 2, 2, 8), ROTWOOD)
    m.wood(m.part("crook_tip", 7, 22, 3, 2, 3, 1), ROTWOOD)
    m.iron(m.part("chain", 7.5, 17, 4.5, 1, 5, 1))
    basket = m.part("basket", 4, 12, 1, 8, 5, 7)
    m.plain(basket, mul(STRAW, 0.6), 6, "wood")
    m.water(m.part("muck", 4.5, 16.5, 1.5, 7, 0, 6), (44, 40, 30))
    for i, (x, z, w, along) in enumerate(((3, 0.9, 10, "x"), (12.1, 1, 7, "z"))):
        c = m.card("ivy%d" % i, x, 3, z, w, 15, along)
        m.creepers(c, 3, STEM, mul(DEADLEAF, 0.75), droop=True)
    # drips under it
    for i, (x, z) in enumerate(((6, 3), (9, 5))):
        m.plain(m.part("drip%d" % i, x, 9 - i * 2, z, 1, 1, 1), MURK, 2)
    return m


def abandoned_tools():
    m = Garden("abandoned_tools", "Abandoned Tools", 710, 0)
    can = m.part("can", 2, 0, 5, 7, 5, 5, ([5, 0, 7], "y", 22.5))
    m.iron(can, mix(VERDIGRIS, RUSTG, 0.4))
    m.iron(m.part("spout", 8, 1, 6, 6, 1, 1, ([8, 1, 6], "y", 22.5)), mix(VERDIGRIS, RUSTG, 0.4))
    m.iron(m.part("rose", 13, 0, 4.5, 1, 3, 3, ([8, 1, 6], "y", 22.5)), mix(VERDIGRIS, RUSTG, 0.4))
    m.iron(m.part("handle", 3, 5, 6.5, 4, 1, 1, ([5, 0, 7], "y", 22.5)), mix(VERDIGRIS, RUSTG, 0.4))
    # the spade, still stuck where it was pushed in
    m.iron(m.part("blade", 10, 0, 11, 3, 4, 1), RUSTG)
    m.wood(m.part("shaft", 11, 4, 11, 1, 12, 1, ([11.5, 4, 11.5], "x", -22.5)), DAMPWOOD)
    m.wood(m.part("grip", 10, 15, 11, 3, 1, 1, ([11.5, 4, 11.5], "x", -22.5)), DAMPWOOD)
    glove = m.part("glove", 3, 0, 11, 4, 1, 3)
    m.plain(glove, mul(CLOTH, 0.9), 6, "earth")
    for i, x in enumerate((3, 4.25, 5.5)):
        m.plain(m.part("finger%d" % i, x, 0, 14, 1, 1, 2), mul(CLOTH, 0.9), 6, "earth")
    return m


def dead_skep():
    m = Garden("dead_skep", "Dead Skep", 711, 0)
    for i, (x, z) in enumerate(((3, 3), (12, 3), (3, 12), (12, 12))):
        m.wood(m.part("leg%d" % i, x, 0, z, 1, 5 if i != 1 else 4, 1), ROTWOOD)
    m.wood(m.part("stand", 2, 5, 2, 12, 1, 12, ([8, 5, 8], "z", 0)), ROTWOOD)
    for i, (o, h, s, rot) in enumerate(((3, 3, 10, None), (4, 3, 8, None), (5, 2, 6, ([8, 12, 8], "z", 22.5)), (6, 2, 4, ([8, 12, 8], "z", 22.5)))):
        layer = m.part("coil%d" % i, o, 6 + sum((3, 3, 2)[:i]), o, s, h, s, rot)
        m.plain(layer, mix(STRAW, CHAR, 0.55), 6)
        for f in SHADE:
            r = layer.rect(f)
            for x in range(r[2]):
                m.put(r, x, r[3] - 1, mul(CHAR, 0.8))
    r = m.parts[-4].rect("north")  # the dark mouth, gone silent
    for x in range(4, 6):
        m.put(r, x, 1, BLACK)
        m.put(r, x, 2, BLACK)
    return m


SMALL = [wilted_pot, drowned_trough, thorn_trellis, waiting_bench,
         corpse_light_lamp, drowned_basket, abandoned_tools, dead_skep]
# 0.72.0: strangled_pillar, overgrown_topiary and weeping_cherub are drawn at full size below (XL); their one-block
# drawings above are kept only for reference.


# ---------------------------------------------------------------- bigger than a block

def stagnant_fountain():
    m = Garden("stagnant_fountain", "Stagnant Fountain", 721, 0)
    m.stained(m.part("rim_w", -16, 0, -16, 3, 8, 48), GSTONE, 5)
    m.stained(m.part("rim_e", 29, 0, -16, 3, 8, 48), GSTONE, 5)
    m.stained(m.part("rim_n1", -13, 0, -16, 16, 8, 3), GSTONE, 5)
    m.stained(m.part("rim_n2", 9, 0, -16, 20, 8, 3), GSTONE, 5)
    m.stained(m.part("rim_gap", 3, 0, -16, 6, 5, 3), GDARK, 3)       # a broken notch in the rim
    m.stained(m.part("rim_s", -13, 0, 29, 42, 8, 3), GSTONE, 5)
    m.stone(m.part("chunk", -4, 3, 20, 4, 3, 4, ([-2, 3, 22], "y", 22.5)), GDARK, 0.4, 0)

    def ghost(r):  # something pale and long lying just under the surface
        for y in range(10, 30):
            for x in range(5 + y // 6, 9 + y // 6):
                if m.rng.random() < 0.55:
                    m.put(r, x, y, mix(MURK, PALE, 0.25))
        for (x, y) in ((6, 7), (7, 7), (8, 7), (6, 8), (8, 8), (7, 9)):
            m.put(r, x, y, mix(MURK, PALE, 0.3))
    m.water(m.part("water", -13, 6, -13, 42, 0, 42), ghost=ghost)
    for i, (x, z, s) in enumerate(((-9, 18, 6), (14, -8, 5), (20, 20, 4), (-6, -6, 4))):
        pad = m.part("pad%d" % i, x, 6.2, z, s, 0, s, ([x, 6.2, z], "y", 22.5 * (i % 2)))
        m.leafy(pad, mul(SCUM, 0.8))
    m.stained(m.part("pedestal", 4, 0, 4, 8, 12, 8), GDARK, 6)
    m.stone(m.part("bowl", 2, 12, 2, 12, 3, 12), GSTONE, 0.6, 1)
    # the figure on it has lost its head; the head lies in the water, half under
    m.stone(m.part("figure", 5, 15, 5, 6, 9, 5), PALE, 0.45, 1)
    m.stone(m.part("shoulders", 4, 22, 5, 8, 2, 5), PALE, 0.45, 0)
    m.stone(m.part("neck", 7, 24, 6.5, 2, 1, 2), mul(PALE, 0.8), 0.2, 0)
    head = m.part("head", 18, 3, 16, 5, 5, 5, ([20, 5, 18], "z", 45))
    m.stone(head, PALE, 0.5, 0)
    r = head.rect("north")
    for (x, y) in ((1, 1), (3, 1)):
        m.put(r, x, y, mul(MURK, 0.8))
        m.put(r, x, y + 1, mul(MURK, 0.8))
    c = m.card("weed", 2, 4, 1.9, 12, 11, "x")
    m.creepers(c, 4, SLIME, SCUM, droop=True)
    cells = [(a, 0, b) for a in (-1, 0, 1) for b in (-1, 0, 1)] + [(0, 1, 0)]
    boxes = [(-16, 0, -16, -13, 8, 32), (29, 0, -16, 32, 8, 32), (-16, 0, -16, 32, 8, -13), (-16, 0, 29, 32, 8, 32),
             (-13, 0, -13, 29, 6, 29), (2, 0, 2, 14, 15, 14), (5, 15, 5, 11, 24, 10)]
    m.big = (cells, boxes)
    return m


def bramble_arch():
    m = Garden("bramble_arch", "Bramble Arch", 722, 0)
    m.wood(m.part("post_l", -15, 0, 5, 3, 30, 6), ROTWOOD)
    m.wood(m.part("post_r", 28, 0, 5, 3, 30, 6), ROTWOOD)
    m.wood(m.part("beam", -16, 30, 4, 48, 2, 8), DAMPWOOD)
    m.wood(m.part("knee_l", -14, 24, 6, 10, 2, 4, ([-12, 26, 8], "z", -45)), ROTWOOD)
    m.wood(m.part("knee_r", 22, 24, 6, 10, 2, 4, ([30, 26, 8], "z", 45)), ROTWOOD)
    for i, x in enumerate((-12, -4, 4, 12, 20)):
        m.wood(m.part("rib%d" % i, x, 29, 4, 2, 1, 8), ROTWOOD)
    # dead wisteria and thorns: drapes nearly closed, the middle left just open enough to get through
    for i, z in enumerate((4.9, 11.1)):
        for j, (x0, w, st) in enumerate(((-15, 15, None), (17, 15, None), (0, 16, "mid"))):
            c = m.card("drape%d_%d" % (i, j), x0, 2 if st is None else 18, z, w, 30 if st is None else 14, "x")
            if st is None:
                m.creepers(c, 9, STEM, mul(GREYLEAF, 0.7), thorns=0.25, droop=True, flowers=mul(PALE, 0.8))
            else:
                m.creepers(c, 7, STEM, mul(GREYLEAF, 0.7), thorns=0.2, droop=True, flowers=mul(PALE, 0.8), start=list(range(0, 16, 2)))
    for i, x in enumerate((-15.1, 31.1)):
        c = m.card("post_thorns%d" % i, x, 0, 5, 6, 30, "z")
        m.creepers(c, 3, STEM, DEADLEAF, thorns=0.4, droop=False)
    cells = [(-1, 0, 0), (1, 0, 0), (-1, 1, 0), (0, 1, 0), (1, 1, 0)]
    boxes = [(-15, 0, 5, -12, 32, 11), (28, 0, 5, 31, 32, 11), (-16, 30, 4, 32, 32, 12)]
    m.big = (cells, boxes)
    return m


def tide_wall():
    m = Garden("tide_wall", "Tide-Marked Wall", 723, 0)
    TIDE = 15
    m.stained(m.part("left", -16, 0, 4, 16, 28, 8), GSTONE, TIDE, 0.25)
    m.stone(m.part("left_cap", -16, 28, 3, 15, 2, 10), GDARK, 0.6, 0)
    m.stained(m.part("niche_foot", 0, 0, 4, 16, 6, 8), GSTONE, TIDE)
    m.stained(m.part("niche_l", 0, 6, 4, 4, 14, 8), GSTONE, TIDE - 6)
    m.stained(m.part("niche_r", 12, 6, 4, 4, 14, 8), GSTONE, TIDE - 6)
    m.stained(m.part("niche_back", 4, 6, 8, 8, 14, 4), GDARK, TIDE - 6)
    m.stone(m.part("niche_top", 0, 20, 4, 16, 3, 8), GSTONE, 0.4, 1)
    m.stone(m.part("niche_sill", 3, 6, 3, 10, 1, 2), GDARK, 0.5, 0)       # where a statue stood: only its feet are left
    m.stone(m.part("feet", 6, 7, 4, 4, 2, 3), PALE, 0.4, 0)
    m.stained(m.part("right", 16, 0, 4, 16, 13, 8), GSTONE, TIDE, 0.3)
    m.stone(m.part("tooth0", 17, 13, 5, 5, 5, 6), GSTONE, 0.4, 0)
    m.stone(m.part("tooth1", 24, 13, 4, 4, 3, 7, ([26, 13, 8], "z", 22.5)), GSTONE, 0.4, 0)
    m.stone(m.part("rubble", 22, 0, 0, 5, 3, 4, ([24, 0, 2], "y", 22.5)), GDARK, 0.4, 0)
    for i, (x, w, h, y) in enumerate(((-15, 14, 24, 4), (1, 14, 16, 6), (17, 12, 10, 3))):
        c = m.card("ivy%d" % i, x, y, 3.9, w, h, "x")
        m.creepers(c, 5, STEM, DEADLEAF, droop=True)
    cells = [(-1, 0, 0), (0, 0, 0), (1, 0, 0), (-1, 1, 0), (0, 1, 0)]
    boxes = [(-16, 0, 4, 32, 13, 12), (-16, 0, 4, 0, 28, 12), (0, 0, 4, 16, 23, 12), (16, 0, 4, 28, 18, 12)]
    m.big = (cells, boxes)
    return m


def cold_frame():
    m = Garden("cold_frame", "Cold Frame", 724, 0)
    m.wood(m.part("front", 0, 0, 1, 32, 4, 2), ROTWOOD)
    m.wood(m.part("back", 0, 0, 13, 32, 8, 2), ROTWOOD)
    m.wood(m.part("end_w", 0, 0, 3, 2, 6, 10), ROTWOOD)
    m.wood(m.part("end_e", 30, 0, 3, 2, 6, 10), ROTWOOD)
    m.wood(m.part("mid", 15, 0, 3, 2, 6, 10), ROTWOOD)
    m.plain(m.part("soil", 2, 0, 3, 28, 3, 10), (40, 36, 30), 5, "earth")
    for i, x in enumerate((3, 17)):
        c = m.card("seedlings%d" % i, x, 3, 8, 12, 5, "x")
        m.creepers(c, 6, mul(GREYLEAF, 0.9), mul(PALE, 0.75), droop=False)
    # the lid: fogged glass, cracked, and pressed against it from inside, grey leaves like little hands
    lid = m.part("lid", 0, 7, 1, 32, 1, 14, ([16, 8, 15], "x", -22.5))
    m.cutout = True
    for f in SHADE:
        r = lid.rect(f)
        for y in range(r[3]):
            for x in range(r[2]):
                edge = x in (0, r[2] - 1, r[2] // 2) or y in (0, r[3] - 1)
                if edge:
                    m.put(r, x, y, mul(ROTWOOD, SHADE[f]))
                elif m.rng.random() < 0.38:
                    m.put(r, x, y, mul(mix(FOG, MURK, 0.35), SHADE[f] * m.rng.uniform(0.85, 1.05)))
        if f in ("up", "down"):
            for (cx, cy) in ((6, 5), (21, 7), (11, 9)):
                for (dx, dy) in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1), (-1, -1), (1, -1), (-2, -1), (2, -1)):
                    m.put(r, cx + dx, cy + dy, mul(PALE, 0.7))
            x, y = 24, 1
            while y < r[3] - 1:
                m.put(r, x, y, mul(BLACK, 1.5))
                x += m.rng.choice((-1, 0, 1))
                y += 1
    cells = [(0, 0, 0), (1, 0, 0)]
    boxes = [(0, 0, 1, 32, 8, 15)]
    m.big = (cells, boxes)
    return m


BIG = [stagnant_fountain, bramble_arch, tide_wall, cold_frame]


# ---------------------------------------------------------------- 0.72.0: full size (make_props.Big, any number of blocks)

def shift(m, dx, dz):
    """Moves a whole drawing over (model units), so it sits in fewer 3x3x3 slices."""
    for p in m.parts:
        p.x += dx
        p.z += dz
        if p.rot:
            o = p.rot[0]
            p.rot = ([o[0] + dx, o[1], o[2] + dz], p.rot[1], p.rot[2])
    m.solid[:] = [(b[0] + dx, b[1], b[2] + dz, b[3] + dx, b[4], b[5] + dz) for b in m.solid]
    return m


class GBig(mp.Big):
    """A Garden drawing at full size: make_props.Big with the Garden's materials."""
    creepers = Garden.creepers
    wood = Garden.wood
    iron = Garden.iron
    leafy = Garden.leafy
    water = Garden.water
    stained = Garden.stained


def xl_strangled_pillar():
    m = GBig("strangled_pillar", "Strangled Pillar", 704)
    m.stained(m.part("base", 1, 0, 1, 14, 4, 14), GDARK, 4)
    col = m.part("column", 3, 4, 3, 10, 30, 10)
    m.stained(col, GSTONE, 12, 0.45)
    m.carve(col, ["#.#.#.#", ".......", "#.#.#.#", "......."], "north", 6, 0.6)
    m.stone(m.part("capital", 1, 34, 1, 14, 3, 14), GSTONE, 0.5, 0)
    # the urn on top has split open, and a fist of root has burst up out of it
    m.plain(m.part("urn_l", 2, 37, 3, 6, 6, 10), CLAY, 7, "earth")
    m.plain(m.part("urn_r", 9, 37, 3, 5, 5, 10), CLAY, 7, "earth")
    m.plain(m.part("shard", 13, 37, 1, 3, 2, 3), CLAY, 6, "earth")
    m.plain(m.part("fist", 5, 39, 5, 6, 6, 6), ROOT, 7, "wood")
    for i, (x, z) in enumerate(((5, 5), (7, 5), (9, 5), (5, 9))):
        m.plain(m.part("knuckle%d" % i, x, 45, z, 2, 3, 2), ROOT, 6, "wood")
    # roots strangling the column, all the way down into the ground
    for i, (x, y, z, h) in enumerate(((2, 4, 6, 33), (6, 4, 2, 30), (13, 4, 9, 33), (9, 6, 13, 28), (2, 4, 11, 20), (11, 4, 2, 18))):
        m.plain(m.part("root%d" % i, x, y, z, 1, h, 1), ROOT, 6, "wood")
    for i, (y, z) in enumerate(((30, 2), (21, 13), (12, 2))):
        m.plain(m.part("wrap%d" % i, 2, y, z, 12, 1, 1), ROOT, 6, "wood")
    for i, (x, z) in enumerate(((-2, 4), (14, 6), (5, 14))):
        m.plain(m.part("foot_root%d" % i, x, 0, z, 4, 1, 2), ROOT, 6, "wood")
    c = m.card("ivy", 2.9, 6, 3, 10, 30, "z")
    m.creepers(c, 4, STEM, DEADLEAF, droop=True)
    return m


def xl_overgrown_topiary():
    """It was clipped into a person once. It has grown since, and it stoops, as if it were listening."""
    m = GBig("overgrown_topiary", "Overgrown Topiary", 706)
    tub = m.part("tub", 1, 0, 1, 14, 8, 14)
    m.wood(tub, ROTWOOD)
    for f in SHADE:
        if f in ("up", "down"):
            continue
        r = tub.rect(f)
        for x in range(r[2]):
            m.put(r, x, 1, mul(IRONG, SHADE[f]))
            m.put(r, x, 6, mul(IRONG, SHADE[f]))
    m.leafy(m.part("legs", 4, 8, 5, 8, 10, 6))
    m.leafy(m.part("body", 3, 18, 4, 10, 14, 8))
    m.leafy(m.part("arm_l", 0, 16, 5, 3, 14, 5))
    m.leafy(m.part("arm_r", 13, 16, 5, 3, 14, 5))
    m.leafy(m.part("hand_l", 0, 13, 4, 3, 3, 4))
    m.leafy(m.part("hand_r", 13, 13, 4, 3, 3, 4))
    m.leafy(m.part("shoulders", 2, 30, 3, 12, 4, 9))
    head = m.part("head", 4, 34, 1, 8, 8, 8)     # pushed forward over its chest: stooping
    m.leafy(head)
    r = head.rect("north")
    for (x, y) in ((2, 3), (5, 3), (2, 4), (5, 4)):  # two dark hollows where a face would be
        m.put(r, x, y, BLACK)
    for i, (x, z, along, y, h) in enumerate(((3, 3.9, "x", 14, 20), (13.5, 5, "z", 10, 24), (2.5, 6, "z", 12, 22), (4, 0.9, "x", 30, 12))):
        c = m.card("shag%d" % i, x, y, z, 10 if along == "x" else 8, h, along)
        m.creepers(c, 3, STEM, DEADLEAF, droop=True, top_only=True)
    return m


def xl_weeping_cherub():
    """A stone child on a tall plinth, hands over its face. Dark water runs from under its fingers."""
    m = GBig("weeping_cherub", "Weeping Cherub", 707)
    STONEP = mix(PALE, GSTONE, 0.55)
    m.stained(m.part("foot", 1, 0, 1, 14, 3, 14), GDARK, 3)
    plinth = m.part("plinth", 3, 3, 3, 10, 18, 10)
    m.stained(plinth, GSTONE, 9)
    m.carve(plinth, ["#####", "#...#", "#.#.#", "#...#", "#####"], "north", 5, 0.6)
    m.stone(m.part("plinth_top", 2, 21, 2, 12, 2, 12), GSTONE, 0.5, 0)
    m.stone(m.part("legs", 4, 23, 5, 8, 5, 6), STONEP, 0.35, 0)
    body = m.part("body", 4, 28, 5, 8, 9, 6)
    m.stone(body, STONEP, 0.35, 0)
    m.stone(m.part("arm_l", 3, 31, 4, 2, 8, 3), STONEP, 0.3, 0)
    m.stone(m.part("arm_r", 11, 31, 4, 2, 8, 3), STONEP, 0.3, 0)
    m.stone(m.part("wing_l", -3, 30, 10, 7, 12, 2), STONEP, 0.45, 0)
    m.stone(m.part("wing_r", 12, 30, 10, 7, 12, 2), STONEP, 0.45, 0)
    m.stone(m.part("wingtip_l", -5, 36, 10, 2, 8, 2), STONEP, 0.45, 0)
    m.stone(m.part("wingtip_r", 19, 36, 10, 2, 8, 2), STONEP, 0.45, 0)
    head = m.part("head", 4, 37, 4, 8, 8, 8)
    m.stone(head, STONEP, 0.25, 0)
    hands = m.part("hands", 4, 38, 3, 8, 4, 1)
    m.stone(hands, mul(STONEP, 0.95), 0.2, 0)
    r = hands.rect("north")
    for x in (1, 3, 5):
        for y in range(r[3]):
            m.put(r, x, y, mul(STONEP, 0.75))
    # the water runs from under its hands down the body and the plinth
    for x in (2, 5):
        for y in range(r[3] - 1, r[3]):
            m.put(r, x, y, mul(MURK, 0.9))
        rb = body.rect("north")
        for y in range(rb[3]):
            m.put(rb, x + 1, y, mul(MURK, 0.85 + 0.1 * (y % 2)))
        rp = plinth.rect("north")
        for y in range(0, rp[3], 2):
            m.put(rp, x + 2, y, mul(MURK, 0.8))
    return m


def drowned_angel():
    """A great angel standing in black water to the knees. Its head is bowed so far you can't see its face."""
    m = GBig("drowned_angel", "Drowned Angel", 725, size=512)
    STONEP = mix(PALE, GSTONE, 0.4)
    m.stained(m.part("pool_w", -6, 0, -6, 3, 5, 44), GSTONE, 4)
    m.stained(m.part("pool_e", 35, 0, -6, 3, 5, 44), GSTONE, 4)
    m.stained(m.part("pool_n", -3, 0, -6, 38, 5, 3), GSTONE, 4)
    m.stained(m.part("pool_s", -3, 0, 35, 38, 5, 3), GSTONE, 4)
    m.water(m.part("water", -3, 4, -3, 38, 0, 38))
    for i, (x, z, sz) in enumerate(((-1, 2, 6), (24, 28, 5), (28, -1, 4))):
        m.leafy(m.part("pad%d" % i, x, 4.2, z, sz, 0, sz), mul(SCUM, 0.8))
    m.stained(m.part("plinth", 6, 0, 8, 20, 10, 16), GDARK, 10)
    robe = m.part("robe", 8, 10, 11, 16, 26, 10)
    m.stained(robe, STONEP, 14, 0.4)
    for x in (2, 5, 9, 12):                                   # folds
        rr = robe.rect("north")
        for y in range(rr[3]):
            m.put(rr, x, y, mul(STONEP, 0.82))
    m.stone(m.part("chest", 9, 36, 12, 14, 12, 9), STONEP, 0.35, 1)
    m.stone(m.part("shoulders", 7, 46, 12, 18, 4, 9), STONEP, 0.35, 0)
    m.stone(m.part("arm_l", 6, 30, 13, 3, 17, 5), STONEP, 0.3, 0)
    m.stone(m.part("arm_r", 23, 30, 13, 3, 17, 5), STONEP, 0.3, 0)
    m.stone(m.part("hands", 11, 28, 10, 10, 4, 3), STONEP, 0.2, 0)   # clasped low, in front
    m.stone(m.part("neck", 13, 48, 12, 6, 2, 5), mul(STONEP, 0.9), 0.2, 0)
    head = m.part("head", 11, 44, 7, 10, 10, 9)                       # bowed: hung forward over the chest
    m.stone(head, STONEP, 0.3, 0)
    hood = m.part("hood", 10, 49, 7, 12, 7, 11)
    m.stone(hood, mul(STONEP, 0.92), 0.4, 1)
    rh = head.rect("north")
    m.fill((rh[0] + 1, rh[1] + 2, rh[2] - 2, rh[3] - 2), mul(BLACK, 1.6), 3)
    # wings: tall, folded half shut, one broken at the tip
    for i, x in enumerate((2, 26)):
        m.stone(m.part("wing%d" % i, x, 24, 20, 4, 44, 6), STONEP, 0.45, 1)
        m.stone(m.part("wing_mid%d" % i, x + (3 if i == 0 else -2), 40, 19, 3, 30, 5), STONEP, 0.45, 0)
    m.stone(m.part("wing_broken", 24, 2, 30, 6, 3, 9), STONEP, 0.45, 1)   # the fallen tip, at its feet
    for i, (x, w) in enumerate(((7, 18),)):
        c = m.card("weed%d" % i, x, 4, 10.9, w, 20, "x")
        m.creepers(c, 6, SLIME, SCUM, droop=True)
    m.solid[:] = [b for b in m.solid if b[4] - b[1] > 0.5]
    return shift(m, -8, -8)


def dead_willow():
    """A willow that drowned standing. Its long strands still hang, grey, all the way to the ground."""
    m = GBig("dead_willow", "Dead Willow", 726, size=512)
    BARK = (58, 52, 44)
    m.wood(m.part("trunk", 1, 0, 1, 14, 50, 14), BARK, 0.15)
    m.wood(m.part("trunk_top", 2, 50, 2, 12, 12, 12), BARK, 0.15)
    for i, (x, z, w, d) in enumerate(((-8, 4, 9, 6), (15, 6, 9, 5), (5, -7, 6, 8), (6, 15, 5, 9))):
        m.wood(m.part("root%d" % i, x, 0, z, w, 4, d), mul(BARK, 0.9), 0.1)
    # a knot that looks a little like a mouth, low on the trunk
    r = m.parts[0].rect("north")
    for (x, y) in ((5, 30), (6, 30), (7, 30), (8, 30), (6, 31), (7, 31), (5, 29), (8, 29), (6, 20), (9, 21)):
        m.put(r, x, y, mul(BLACK, 1.3))
    limbs = (("w", -16, 58, 4, 17, 4, 6), ("e", 15, 60, 6, 17, 4, 6), ("n", 5, 56, -16, 6, 4, 17), ("s", 4, 62, 15, 6, 4, 17),
             ("up", 5, 62, 5, 5, 18, 5), ("nw", -12, 66, -10, 12, 3, 4), ("se", 14, 70, 12, 14, 3, 4))
    for name, x, y, z, w, h, d in limbs:
        m.wood(m.part("limb_" + name, x, y, z, w, h, d), BARK, 0.1)
    m.wood(m.part("crown", -4, 78, -4, 24, 4, 24), mul(BARK, 0.95), 0.1)
    # curtains of grey strands from the crown and the limbs nearly to the ground
    strands = [(-16, 18, -15.9, 48, "x"), (-16, 12, 31.9, 48, "x"), (-15.9, 20, -16, 48, "z"), (31.9, 14, -16, 48, "z"),
               (-6, 40, -6, 28, "x"), (-6, 34, 22, 28, "x"), (-6, 38, -6, 28, "z"), (22, 36, -6, 28, "z")]
    for i, (x, y, z, w, along) in enumerate(strands):
        top = 80
        c = m.card("strands%d" % i, x, y, z, w, top - y, along)
        m.creepers(c, 18, mul(GREYLEAF, 0.75), mul(GREYLEAF, 0.6), droop=True, start=list(range(0, w, 3)))
    m.solid[:] = [b for b in m.solid if b[1] < 60 and b[4] - b[1] > 2]
    return m


def gazebo_ruin():
    """A garden gazebo, half fallen in. You can walk inside it. The bench in there faces the wall."""
    m = GBig("gazebo_ruin", "Gazebo Ruin", 727, size=512)
    m.stained(m.part("floor", -14, 0, -14, 44, 3, 44), GSTONE, 2)
    m.stone(m.part("step", 2, 0, -16, 12, 2, 2), GDARK, 0.5, 0)
    pillars = ((-12, -12, 44), (26, -12, 44), (-12, 26, 44), (26, 26, 20))    # the last one snapped
    for i, (x, z, h) in enumerate(pillars):
        p = m.part("pillar%d" % i, x, 3, z, 4, h, 4)
        m.stained(p, mul(PALE, 0.85), 10, 0.5)
    m.stone(m.part("broken_top", 14, 3, 25, 10, 4, 4), mul(PALE, 0.85), 0.5, 1)     # its top lies where it fell
    for i, (x, z, w, d) in enumerate(((-13, -13, 42, 6), (-13, -13, 6, 42), (-13, 23, 22, 6), (23, -13, 6, 22))):
        m.stone(m.part("lintel%d" % i, x, 47, z, w, 3, d), GSTONE, 0.5, 1)
    m.stone(m.part("roof0", -10, 50, -10, 36, 3, 20), GDARK, 0.7, 1)        # what is left of the roof: the north half
    m.stone(m.part("roof1", -4, 53, -6, 24, 3, 14), GDARK, 0.7, 0)
    m.stone(m.part("finial", 6, 56, 2, 4, 6, 4), GDARK, 0.5, 0)
    m.stone(m.part("fallen_slab", 4, 3, 18, 16, 3, 10), GDARK, 0.7, 1)       # the south half lies on the floor
    m.stone(m.part("fallen_slab2", 18, 3, 6, 8, 5, 9), GDARK, 0.7, 1)
    # the bench, facing the wall
    for i, x in enumerate((-8, 6)):
        m.iron(m.part("bench_leg%d" % i, x, 3, -9, 2, 5, 6))
    m.wood(m.part("bench_seat", -9, 8, -9, 18, 2, 6), DAMPWOOD, 0.4)
    m.iron(m.part("bench_back", -9, 10, -9, 18, 6, 1))
    for i, (x, z, along, w, h) in enumerate(((-12.1, -12, "z", 40, 40), (29.1, -12, "z", 22, 36), (-12, -12.1, "x", 40, 42))):
        c = m.card("vines%d" % i, x, 50 - h, z, w, h, along)
        m.creepers(c, 9, STEM, DEADLEAF, thorns=0.2, droop=True, flowers=mul(PALE, 0.8))
    m.solid[:] = [b for b in m.solid if not (b[1] >= 50)]
    return m


XL = [xl_strangled_pillar, xl_overgrown_topiary, xl_weeping_cherub, drowned_angel, dead_willow, gazebo_ruin]


def part_model():
    """The invisible Garden Part: nothing to draw, but breaking it shows the fountain's stone."""
    with open(os.path.join(OUT, "models", "block", "garden_part.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"textures": {"particle": "nightblock:block/stagnant_fountain"}}, f)
    with open(os.path.join(OUT, "blockstates", "garden_part.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"variants": {"": {"model": "nightblock:block/garden_part"}}}, f)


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
            brows.append('            {"%s", %d, new int[][]{%s}, new float[][]{%s}},' % (
                m.name, m.light, ", ".join("{%d, %d, %d}" % c for c in cells),
                ", ".join("{" + ", ".join(num(v) for v in b) + "}" for b in boxes)))
        else:
            srows.append('            {"%s", %d, %s},' % (m.name, m.light, ", ".join(num(v) for v in m.box())))
    for f in XL:
        brows.append(mp.big_row(f(), lang))
    part_model()
    lang["block.nightblock.garden_part"] = "Garden Ruin"
    with open(lang_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write("\n")
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write("package dev.nightblock;\n\n/**\n * Written by tools/make_garden.py: the Sunken Garden's props. SMALL rows are as PropList's (name, light, the box it fills\n"
                " * in sixteenths of a block, front to the north). BIG rows: name, light, the cells it fills besides its own\n"
                " * (x, y, z in blocks, front to the north; the master's own cell included), and its collision boxes in model units.\n */\n"
                "final class GardenList {\n    private GardenList() {}\n\n    static final Object[][] SMALL = {\n" + "\n".join(srows) + "\n    };\n\n"
                "    static final Object[][] BIG = {\n" + "\n".join(brows) + "\n    };\n}\n")
    print("wrote", len(small), "small,", len(big), "big and", len(XL), "full-size garden props")


if __name__ == "__main__":
    build()
