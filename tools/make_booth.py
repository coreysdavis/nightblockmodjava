"""The shop booth: one block whose model is the whole three-by-three market booth a shopkeeper stands in - posts, plank
walls, shelves of wares, a counter, a striped canvas roof with a sloping awning and a hanging sign. Same method as the
machines and props (box model, its own painted texture, nothing from vanilla or anyone's pack).

The block sits at the keeper's HEAD (one above the floor they stand on), so the model can reach from the floor to a
roof well above them: a block model may span -16..32 on each axis. The front faces north. The canvas is painted in
greys and tinted in the game with the island's awning colour.

Run from the project folder:  python tools/make_booth.py
Writes  assets/nightblock/models/block/shop_booth.json, textures/block/shop_booth.png, blockstates/shop_booth.json,
        models/item/shop_booth.json and its name into lang/en_us.json
"""
import json, os
import make_machines as mm

mm.S = 256                      # a bigger sheet than the machines': the booth is nine blocks' worth of faces
from make_machines import Machine, mul, SHADE

OUT = mm.OUT
WOOD = (124, 92, 58)
DARKWOOD = (74, 54, 38)
PLANK = (150, 114, 72)
IRON = (70, 72, 80)
BRASS = (210, 170, 78)
GLASS = (255, 210, 110)
ROPE = (168, 146, 100)
CANVAS = (236, 236, 236)
STRIPE = (176, 176, 176)
FLOOR = -16                     # the floor is one block under the block that carries the model


class Booth(Machine):
    def at(self, name, x, y, z, w, h, d, rot=None):
        """y is measured up from the floor."""
        if rot:
            rot = ([rot[0][0], rot[0][1] + FLOOR, rot[0][2]], rot[1], rot[2])
        return self.part(name, x, y + FLOOR, z, w, h, d, rot)

    def wood(self, p, c, lines=4, across=False):
        for f in SHADE:
            r = p.rect(f)
            base = mul(c, SHADE[f])
            self.fill(r, base, 6)
            for y in range(r[3]):
                for x in range(r[2]):
                    k = x if across else y
                    if lines and k % lines == lines - 1:
                        self.put(r, x, y, mul(base, 0.68))
                    elif self.rng.random() < 0.06:
                        self.put(r, x, y, mul(base, 0.8))
            if r[2] >= 4 and r[3] >= 4:
                for (x, y) in ((1, 1), (r[2] - 2, 1), (1, r[3] - 2), (r[2] - 2, r[3] - 2)):
                    self.put(r, x, y, mul(IRON, SHADE[f]))          # nails

    def flat(self, p, c, noise=5):
        for f in SHADE:
            self.fill(p.rect(f), mul(c, SHADE[f]), noise)

    def canvas(self, p, along="x", scallop=False):
        """Striped cloth in greys (the game colours it). Stripes run front to back."""
        for f in SHADE:
            r = p.rect(f)
            for y in range(r[3]):
                for x in range(r[2]):
                    k = x if (along == "x" and f in ("up", "down", "north", "south")) else y if f in ("up", "down") else x
                    c = CANVAS if (k // 4) % 2 == 0 else STRIPE
                    self.put(r, x, y, mul(c, SHADE[f] * self.rng.uniform(0.96, 1.03)))
            if scallop and f in ("north", "south"):
                for x in range(r[2]):                               # a wavy lower edge, cut out
                    if x % 8 in (0, 7):
                        self.px[r[0] + x, r[1] + r[3] - 1] = (0, 0, 0, 0)
                        self.px[r[0] + x, r[1] + r[3] - 2] = (0, 0, 0, 0)
                    elif x % 8 in (1, 6):
                        self.px[r[0] + x, r[1] + r[3] - 1] = (0, 0, 0, 0)


def build():
    m = Booth("shop_booth", "Shop Booth", 4100, light=12)
    tinted = []

    # Four posts, floor to roof.
    for i, (x, z) in enumerate(((-16, -16), (29, -16), (-16, 29), (29, 29))):
        m.wood(m.at("post%d" % i, x, 0, z, 3, 36, 3), DARKWOOD, lines=0)
    # Beams under the roof, front and back, and one along each side.
    m.wood(m.at("beam_front", -13, 33, -16, 42, 3, 2), DARKWOOD, lines=0)
    m.wood(m.at("beam_back", -13, 33, 30, 42, 3, 2), DARKWOOD, lines=0)
    m.wood(m.at("beam_left", -16, 33, -13, 2, 3, 42), DARKWOOD, lines=0)
    m.wood(m.at("beam_right", 30, 33, -13, 2, 3, 42), DARKWOOD, lines=0)

    # Walls: the back, and the two sides as far as the counter.
    m.wood(m.at("wall_back", -13, 0, 30, 42, 33, 2), PLANK, lines=6)
    m.wood(m.at("wall_left", -16, 0, -1, 2, 33, 30), PLANK, lines=6)
    m.wood(m.at("wall_right", 30, 0, -1, 2, 33, 30), PLANK, lines=6)

    # The counter: a thick top on a panelled front, open underneath on the keeper's side.
    top = m.at("counter_top", -16, 13, -16, 48, 3, 13)
    m.wood(top, WOOD, lines=4)
    front = m.at("counter_front", -13, 0, -14, 42, 13, 2)
    m.wood(front, PLANK, lines=7, across=True)
    r = front.rect("north")
    for x in range(r[2]):                                           # a dark rail along the foot and under the top
        m.put(r, x, 0, mul(DARKWOOD, 1.0))
        m.put(r, x, r[3] - 1, mul(DARKWOOD, 0.9))
    for (cx, cy) in ((20, 4), (21, 3), (22, 4), (21, 5), (21, 4)):   # a small gem carved in the middle
        m.put(r, cx, cy + 1, (90, 200, 120) if (cx, cy) != (21, 4) else (170, 240, 190))
    # On the counter: a pair of scales, a stack of coins, a little crate.
    m.flat(m.at("scale_post", 22, 16, -11, 1, 6, 1), BRASS)
    m.flat(m.at("scale_bar", 18, 21, -11, 9, 1, 1), BRASS)
    m.flat(m.at("scale_pan_a", 17, 18, -12, 3, 1, 3), mul(BRASS, 0.85))
    m.flat(m.at("scale_pan_b", 25, 19, -12, 3, 1, 3), mul(BRASS, 0.85))
    coins = m.at("coins", -9, 16, -10, 2, 3, 2)
    m.flat(coins, (92, 204, 124))
    for f in ("north", "south", "east", "west"):
        rr = coins.rect(f)
        for x in range(rr[2]):
            m.put(rr, x, 1, mul((60, 150, 90), SHADE[f]))
    m.wood(m.at("crate", 2, 16, -13, 6, 5, 6), WOOD, lines=3)

    # Shelves on the back wall, with wares.
    for i, y in enumerate((12, 22)):
        m.wood(m.at("shelf%d" % i, -12, y, 25, 40, 1, 5), DARKWOOD, lines=0)
    goods = [(-10, 13, (176, 60, 52)), (-5, 13, (64, 120, 190)), (0, 13, (214, 190, 90)), (9, 13, (120, 170, 80)),
             (15, 13, (170, 90, 170)), (22, 13, (200, 120, 60)),
             (-9, 23, (90, 160, 170)), (-2, 23, (190, 80, 80)), (6, 23, (220, 210, 190)), (13, 23, (110, 110, 190)), (21, 23, (150, 190, 90))]
    for i, (x, y, c) in enumerate(goods):
        w, h = (3, 5) if i % 3 else (4, 4)
        g = m.at("ware%d" % i, x, y, 26, w, h, 3)
        m.flat(g, c)
        for f in ("north", "east", "west", "south"):
            rr = g.rect(f)
            for xx in range(rr[2]):
                m.put(rr, xx, 0, mul((232, 226, 206), SHADE[f]))      # a cork, a lid, a label
            m.put(rr, rr[2] // 2, rr[3] // 2, mul(c, 1.35 * SHADE[f]))
    # Sacks on the floor at the back.
    for i, (x, w) in enumerate(((-12, 7), (18, 8))):
        s = m.at("sack%d" % i, x, 0, 22, w, 7, 7)
        m.flat(s, (172, 150, 106), 9)
        rr = s.rect("up")
        for xx in range(rr[2]):
            m.put(rr, xx, rr[3] // 2, mul(ROPE, 0.8))

    # Two lanterns hung from the front beam, inside the posts.
    for i, x in enumerate((-11, 24)):
        m.flat(m.at("chain%d" % i, x + 1, 30, -15, 1, 3, 1), IRON)
        lan = m.at("lantern%d" % i, x, 25, -16, 3, 5, 3)
        m.flat(lan, IRON)
        for f in ("north", "east", "west", "south"):
            rr = lan.rect(f)
            for yy in (1, 2, 3):
                m.put(rr, 1, yy, GLASS)
    # The sign: a board on two ropes, a green gem on it.
    for i, x in enumerate((2, 13)):
        m.flat(m.at("sign_rope%d" % i, x, 30, -15, 1, 3, 1), ROPE)
    sign = m.at("sign", 0, 23, -16, 16, 7, 1)
    m.wood(sign, DARKWOOD, lines=0)
    for f in ("north", "south"):
        rr = sign.rect(f)
        m.frame(rr, 0, 0, rr[2], rr[3], mul(BRASS, SHADE[f]))
        m.stamp_mid(rr, ["..#..", ".#o#.", "#ooo#", ".#o#.", "..#.."], {"#": (60, 170, 100), "o": (150, 240, 180)})

    # The roof: striped canvas, a roll along the ridge, and an awning sloping down over the counter with a cut edge.
    roof = m.at("roof", -16, 36, -4, 48, 2, 36)
    m.canvas(roof)
    ridge = m.at("ridge", -16, 38, 9, 48, 2, 10)
    m.canvas(ridge)
    awning = m.at("awning", -16, 36, -16, 48, 1, 13, rot=([8, 37, -4], "x", -22.5))
    m.canvas(awning)
    valance = m.at("valance", -16, 28, -16, 48, 4, 1)
    m.canvas(valance, scallop=True)
    tinted += ["roof", "ridge", "awning", "valance"]

    m.save()
    model = m.model()
    model["credit"] = "Nightblock - made with tools/make_booth.py"
    model["render_type"] = "minecraft:cutout"
    for el in model["elements"]:
        if el["name"] in tinted:
            for face in el["faces"].values():
                face["tintindex"] = 0
    # In the hand and in menus it is far bigger than a block: shrink it.
    model["display"] = {"gui": {"rotation": [30, 45, 0], "translation": [0, 1, 0], "scale": [0.24, 0.24, 0.24]},
                        "ground": {"scale": [0.2, 0.2, 0.2]}, "fixed": {"rotation": [0, 180, 0], "scale": [0.3, 0.3, 0.3]},
                        "thirdperson_righthand": {"rotation": [75, 45, 0], "scale": [0.15, 0.15, 0.15]},
                        "firstperson_righthand": {"rotation": [0, 135, 0], "scale": [0.15, 0.15, 0.15]}}
    with open(os.path.join(OUT, "models", "block", "shop_booth.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump(model, f, indent=1)
    with open(os.path.join(OUT, "blockstates", "shop_booth.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"variants": {"facing=%s" % d: ({"model": "nightblock:block/shop_booth", "y": y} if y else {"model": "nightblock:block/shop_booth"})
                                for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}, f)
    with open(os.path.join(OUT, "models", "item", "shop_booth.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"parent": "nightblock:block/shop_booth"}, f)
    lang = os.path.join(OUT, "lang", "en_us.json")
    names = json.load(open(lang, encoding="utf-8"))
    names["block.nightblock.shop_booth"] = "Shop Booth"
    with open(lang, "w", encoding="utf-8", newline="\n") as f:
        json.dump(names, f, indent=2, ensure_ascii=False)
        f.write("\n")
    print("wrote shop_booth:", len(m.parts), "parts")


if __name__ == "__main__":
    build()
