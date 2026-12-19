"""The shop booth: one block whose model is the whole three-by-three market booth a shopkeeper stands in - posts, plank
walls, shelves of wares, a counter, a striped canvas roof with a sloping awning and a hanging sign. Same method as the
machines and props (box model, its own painted texture, nothing from vanilla or anyone's pack).

The block sits at the keeper's HEAD (one above the floor they stand on), so the model can reach from the floor to a
roof well above them: a block model may span -16..32 on each axis. Since 0.34.0 the booth is a block taller than
that reach, so it is cut in two (shop_booth on the head block, shop_booth_top on the block above), and the pub sign
that hangs out in front of a post is a third model (shop_booth_sign). All three are the one Shop Booth block, told
apart by its "part" property, and share one texture. The front faces north. The canvas is painted in
greys and tinted in the game with the island's awning colour.

Run from the project folder:  python tools/make_booth.py
Writes  assets/nightblock/models/block/shop_booth.json, shop_booth_top.json, shop_booth_sign.json, textures/block/shop_booth.png, blockstates/shop_booth.json,
        models/item/shop_booth.json and its name into lang/en_us.json
"""
import json, os
import make_machines as mm

mm.S = 512                      # a big sheet: the booth is a dozen blocks' worth of faces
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


LIFT = 16                       # 0.34.0: the booth is a block taller, so the keeper is not hidden under the awning


def build():
    m = Booth("shop_booth", "Shop Booth", 4100, light=12)
    tinted = []
    sign_parts = []
    L = LIFT

    # Four posts, floor to roof.
    for i, (x, z) in enumerate(((-16, -16), (29, -16), (-16, 29), (29, 29))):
        m.wood(m.at("post%d" % i, x, 0, z, 3, 36 + L, 3), DARKWOOD, lines=0)
    # Beams under the roof, front and back, and one along each side.
    m.wood(m.at("beam_front", -13, 33 + L, -16, 42, 3, 2), DARKWOOD, lines=0)
    m.wood(m.at("beam_back", -13, 33 + L, 30, 42, 3, 2), DARKWOOD, lines=0)
    m.wood(m.at("beam_left", -16, 33 + L, -13, 2, 3, 42), DARKWOOD, lines=0)
    m.wood(m.at("beam_right", 30, 33 + L, -13, 2, 3, 42), DARKWOOD, lines=0)

    # Walls: the back, and the two sides as far as the counter.
    m.wood(m.at("wall_back", -13, 0, 30, 42, 33 + L, 2), PLANK, lines=6)
    m.wood(m.at("wall_left", -16, 0, -1, 2, 33 + L, 30), PLANK, lines=6)
    m.wood(m.at("wall_right", 30, 0, -1, 2, 33 + L, 30), PLANK, lines=6)

    # The counter: a thick top between the front posts (not through them: their faces would flicker) on a
    # panelled front, open underneath on the keeper's side.
    top = m.at("counter_top", -13, 13, -16, 42, 3, 13)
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

    # Shelves on the back wall, with wares: three now that the booth is taller.
    for i, y in enumerate((12, 22, 32)):
        m.wood(m.at("shelf%d" % i, -12, y, 25, 40, 1, 5), DARKWOOD, lines=0)
    goods = [(-10, 13, (176, 60, 52)), (-5, 13, (64, 120, 190)), (0, 13, (214, 190, 90)), (9, 13, (120, 170, 80)),
             (15, 13, (170, 90, 170)), (22, 13, (200, 120, 60)),
             (-9, 23, (90, 160, 170)), (-2, 23, (190, 80, 80)), (6, 23, (220, 210, 190)), (13, 23, (110, 110, 190)), (21, 23, (150, 190, 90)),
             (-11, 33, (200, 170, 70)), (-4, 33, (120, 70, 150)), (4, 33, (80, 150, 110)), (11, 33, (190, 110, 90)), (19, 33, (100, 140, 200))]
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

    # Two lanterns hung from the front beam, inside the posts and behind the valance (not flush with it).
    for i, x in enumerate((-11, 24)):
        m.flat(m.at("chain%d" % i, x + 1, 30 + L, -13, 1, 3, 1), IRON)
        lan = m.at("lantern%d" % i, x, 25 + L, -14, 3, 5, 3)
        m.flat(lan, IRON)
        for f in ("north", "east", "west", "south"):
            rr = lan.rect(f)
            for yy in (1, 2, 3):
                m.put(rr, 1, yy, GLASS)

    # The roof: striped canvas, a roll along the ridge, and an awning sloping down over the counter with a cut edge.
    # The awning's sides are kept just inside the posts: flush with them they flickered.
    roof = m.at("roof", -16, 36 + L, -4, 48, 2, 36)
    m.canvas(roof)
    ridge = m.at("ridge", -16, 38 + L, 9, 48, 2, 10)
    m.canvas(ridge)
    awning = m.at("awning", -15.5, 36 + L, -16, 47, 1, 13, rot=([8, 37 + L, -4], "x", -22.5))
    m.canvas(awning)
    valance = m.at("valance", -13, 28 + L, -16, 42, 4, 1)
    m.canvas(valance, scallop=True)
    tinted += ["roof", "ridge", "awning", "valance"]

    # The sign, hung like a pub sign: an iron arm out of the left front post, the board edge-on to the counter so it
    # reads from the side and does not hide the keeper. It is its own block, one in front of that post and two up
    # (coordinates here are that block's own: the post is just behind it, at x 0..3).
    arm = m.part("sign_arm", 1, 12, 2, 1, 1, 14)
    m.flat(arm, IRON)
    brace = m.part("sign_brace", 1, 6, 12, 1, 1, 8, rot=([1.5, 9, 16], "x", 45))
    m.flat(brace, IRON)
    for i, z in enumerate((4, 12)):
        m.flat(m.part("sign_ring%d" % i, 1, 10, z, 1, 2, 1), ROPE)
    board = m.part("sign", 0.5, 1, 3, 2, 9, 11)
    m.wood(board, DARKWOOD, lines=0)
    for f in ("east", "west"):
        rr = board.rect(f)
        m.frame(rr, 0, 0, rr[2], rr[3], mul(BRASS, SHADE[f]))
        m.stamp_mid(rr, ["..#..", ".#o#.", "#ooo#", ".#o#.", "..#.."], {"#": (60, 170, 100), "o": (150, 240, 180)})
    sign_parts += ["sign_arm", "sign_brace", "sign_ring0", "sign_ring1", "sign"]

    m.save()
    model = m.model()
    model["credit"] = "Nightblock - made with tools/make_booth.py"
    model["render_type"] = "minecraft:cutout"
    for el in model["elements"]:
        if el["name"] in tinted:
            for face in el["faces"].values():
                face["tintindex"] = 0

    # A block model reaches at most a block past its own on every side, and the booth is now four blocks tall: it is
    # cut in two, the lower half on the block at the keeper's head and the upper half on the block above it.
    lower, upper, sign = [], [], []
    for el in model["elements"]:
        if el["name"] in sign_parts:
            sign.append(el)
            continue
        y0, y1 = el["from"][1], el["to"][1]
        if y1 <= 32:
            lower.append(el)
        elif y0 >= 0:
            upper.append(shift(el, -16))
        else:
            a, b = cut(el, 16)
            lower.append(a)
            upper.append(shift(b, -16))

    display = {"gui": {"rotation": [30, 45, 0], "translation": [0, 1, 0], "scale": [0.24, 0.24, 0.24]},
               "ground": {"scale": [0.2, 0.2, 0.2]}, "fixed": {"rotation": [0, 180, 0], "scale": [0.3, 0.3, 0.3]},
               "thirdperson_righthand": {"rotation": [75, 45, 0], "scale": [0.15, 0.15, 0.15]},
               "firstperson_righthand": {"rotation": [0, 135, 0], "scale": [0.15, 0.15, 0.15]}}
    for name, els in (("shop_booth", lower), ("shop_booth_top", upper), ("shop_booth_sign", sign)):
        out = {k: v for k, v in model.items() if k != "elements"}
        out["elements"] = els
        out["display"] = display          # in the hand and in menus it is far bigger than a block: shrink it
        with open(os.path.join(OUT, "models", "block", name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(out, f, indent=1)
    with open(os.path.join(OUT, "blockstates", "shop_booth.json"), "w", encoding="utf-8", newline="\n") as f:
        variants = {}
        for part, model_name in (("lower", "shop_booth"), ("upper", "shop_booth_top"), ("sign", "shop_booth_sign")):
            for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
                v = {"model": "nightblock:block/" + model_name}
                if y:
                    v["y"] = y
                variants["facing=%s,part=%s" % (d, part)] = v
        json.dump({"variants": variants}, f)
    with open(os.path.join(OUT, "models", "item", "shop_booth.json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"parent": "nightblock:block/shop_booth"}, f)
    lang = os.path.join(OUT, "lang", "en_us.json")
    names = json.load(open(lang, encoding="utf-8"))
    names["block.nightblock.shop_booth"] = "Shop Booth"
    with open(lang, "w", encoding="utf-8", newline="\n") as f:
        json.dump(names, f, indent=2, ensure_ascii=False)
        f.write("\n")
    print("wrote shop_booth: %d parts, %d lower, %d upper, %d sign" % (len(m.parts), len(lower), len(upper), len(sign)))


def shift(el, dy):
    el = json.loads(json.dumps(el))
    el["from"][1] += dy
    el["to"][1] += dy
    if "rotation" in el:
        el["rotation"]["origin"][1] += dy
    return el


def cut(el, at):
    """Two pieces of a box, below and above the height at. Side faces keep their share of the picture; the faces
    where it was cut are dropped (each would sit against the other piece)."""
    y0, y1 = el["from"][1], el["to"][1]
    t = (y1 - at) / (y1 - y0)                 # the share of the height above the cut (a face's uv runs top down)
    lo, hi = json.loads(json.dumps(el)), json.loads(json.dumps(el))
    lo["to"][1] = at
    hi["from"][1] = at
    lo["name"] += "_low"
    hi["name"] += "_high"
    del lo["faces"]["up"]
    del hi["faces"]["down"]
    for f in ("north", "south", "east", "west"):
        u0, v0, u1, v1 = el["faces"][f]["uv"]
        mid = round(v0 + (v1 - v0) * t, 4)
        hi["faces"][f]["uv"] = [u0, v0, u1, mid]
        lo["faces"][f]["uv"] = [u0, mid, u1, v1]
    return lo, hi


if __name__ == "__main__":
    build()
