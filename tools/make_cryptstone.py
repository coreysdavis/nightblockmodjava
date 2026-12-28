"""The Crypt's building blocks (0.172.0, CryptBlocks.java), from the crypt concept art: big pitted grey-blue stone, the same
stone damp and cracked, square flags for floors, terracotta trim, and carved terracotta. Painted here at the game's own
16 x 16 in the colours of tools/make_crypt.py's props, nothing from anyone else's pack. The stone, the damp stone and the flags have
several faces each, picked by where the block stands, so a wall does not repeat.

Run from the project folder:  python tools/make_cryptstone.py
Writes  assets/nightblock/textures/block/, models/block/ (on the game's own parents), blockstates/, models/item/, the names
        into lang/en_us.json, data/nightblock/loot_tables/blocks/, and the pickaxe and walls tags.
"""
import json, os, random
from PIL import Image
from make_charred import A, D, M, write

STONE, TERRA = (103, 115, 123), (156, 84, 62)


def clamp(c):
    return tuple(max(0, min(255, int(round(v)))) for v in c)


class Face:
    def __init__(self, seed):
        self.r = random.Random(seed)
        self.px = [[(0, 0, 0)] * 16 for _ in range(16)]

    def put(self, x, y, c):
        self.px[y % 16][x % 16] = c          # round the edge: every face joins onto the next

    def mul(self, x, y, k):
        self.put(x, y, tuple(v * k for v in self.px[y % 16][x % 16]))

    def stone(self, x0, y0, w, h, c, pits=1):
        """One dressed stone: soft mottling, a light edge above and to the left, a dark one below and to the right."""
        k = self.r.uniform(0.98, 1.02)
        for y in range(y0, y0 + h):
            for x in range(x0, x0 + w):
                self.put(x, y, tuple(v * k * self.r.uniform(0.965, 1.035) for v in c))
        for _ in range(w * h // 16):          # worn patches, two pixels across
            x, y, q = self.r.randrange(x0, x0 + w - 1), self.r.randrange(y0, y0 + h), self.r.choice((0.92, 1.07))
            self.mul(x, y, q)
            self.mul(x + 1, y, q)
        for x in range(x0, x0 + w):
            self.mul(x, y0, 1.17)
            self.mul(x, y0 + h - 1, 0.84)
        for y in range(y0 + 1, y0 + h - 1):
            self.mul(x0, y, 1.08)
            self.mul(x0 + w - 1, y, 0.9)
        for _ in range(pits):                 # a pit: dark, with a lit lower lip
            if w > 5 and h > 5:
                x, y = self.r.randrange(x0 + 2, x0 + w - 3), self.r.randrange(y0 + 2, y0 + h - 3)
                self.mul(x, y, 0.72)
                self.mul(x + 1, y, 0.78)
                self.mul(x, y + 1, 1.12)

    def joint(self, cells, c):
        for x, y in cells:
            self.put(x, y, tuple(v * self.r.uniform(0.94, 1.06) for v in c))

    def crack(self, x, y, n):
        for _ in range(n):
            self.mul(x, y, 0.66)
            self.mul(x + 1, y, 1.1)
            y += 1
            x += self.r.choice((-1, 0, 0, 1))

    def save(self, name):
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                img.putpixel((x, y), clamp(self.px[y][x]) + (255,))
        img.save(os.path.join(A, "textures", "block", name + ".png"))


def wall(name, seed, cut0, cut1, damp=False):
    """Two courses of big stones. The upright joints wander from face to face; the level ones always meet."""
    f = Face(seed)
    c = tuple(v * 0.88 for v in STONE) if damp else STONE
    dark = tuple(v * 0.52 for v in c)
    for row, cut in ((0, cut0), (8, cut1)):
        f.stone(cut + 1, row, 15, 7, c, 2)
        f.joint([(x, row + 7) for x in range(16)] + [(cut, row + y) for y in range(7)], dark)
    if damp:
        for _ in range(3):                    # water has run down it
            x, y, n = f.r.randrange(16), f.r.randrange(8), f.r.randrange(4, 9)
            for k in range(n):
                f.mul(x, y + k, 0.89)
        for _ in range(9):                    # and something green has taken to it, low down
            x, y = f.r.randrange(16), f.r.choice((5, 6, 13, 14))
            f.put(x, y, (62, 80, 66))
        f.crack(f.r.randrange(3, 13), 1 if cut0 > 8 else 9, 5)
    f.save(name)


def flag(name, seed, worn=False):
    f = Face(seed)
    f.stone(0, 0, 15, 15, tuple(v * 0.94 for v in STONE), 4)
    f.joint([(15, i) for i in range(16)] + [(i, 15) for i in range(16)], tuple(v * 0.5 for v in STONE))
    if worn:
        f.crack(4, 2, 6)
        for x, y in ((0, 0), (1, 0), (0, 1), (14, 14), (13, 14)):
            f.mul(x, y, 0.6)
    f.save(name)


def trim(name, seed, cut):
    f = Face(seed)
    for row, off in ((0, cut), (8, cut + 8)):
        f.stone(off + 1, row, 15, 7, TERRA, 1)
        f.joint([(x, row + 7) for x in range(16)] + [(off, row + y) for y in range(7)], tuple(v * 0.5 for v in TERRA))
    f.save(name)


CARVED = ["################",
          "#..............#",
          "#.####....####.#",
          "#.#..........#.#",
          "#.#.##.##.##.#.#",
          "#.#.#......#.#.#",
          "#....#.##.#....#",
          "#.....#..#.....#",
          "#.....#..#.....#",
          "#....#.##.#....#",
          "#.#.#......#.#.#",
          "#.#.##.##.##.#.#",
          "#.#..........#.#",
          "#.####....####.#",
          "#..............#",
          "################"]


def carved(name, seed):
    """Cut deep: every groove is dark, with the light catching its lower edge."""
    f = Face(seed)
    f.stone(0, 0, 16, 16, tuple(v * 0.92 for v in TERRA), 0)
    for y in range(16):
        for x in range(16):
            if CARVED[y][x] == "#":
                f.put(x, y, tuple(v * 0.5 * f.r.uniform(0.95, 1.05) for v in TERRA))
            elif y and CARVED[y - 1][x] == "#":
                f.mul(x, y, 1.16)
    f.save(name)


NAMES = {"crypt_stone": "Crypt Stone", "crypt_stone_stairs": "Crypt Stone Stairs", "crypt_stone_slab": "Crypt Stone Slab",
         "crypt_stone_wall": "Crypt Stone Wall", "damp_crypt_stone": "Damp Crypt Stone", "crypt_flagstone": "Crypt Flagstone",
         "crypt_terracotta": "Terracotta Trim", "crypt_terracotta_stairs": "Terracotta Trim Stairs",
         "crypt_terracotta_slab": "Terracotta Trim Slab", "carved_terracotta": "Carved Terracotta"}


def stairs_state(n):
    out, rot = {}, {"east": 0, "south": 90, "west": 180, "north": 270}
    for facing in rot:
        for half in ("bottom", "top"):
            for shape in ("inner_left", "inner_right", "outer_left", "outer_right", "straight"):
                y = rot[facing] - (90 if shape.endswith("left") else 0) + (90 if half == "top" and shape != "straight" else 0)
                v = {"model": M(n + ("_" + shape[:5] if shape != "straight" else ""))}
                if half == "top":
                    v["x"] = 180
                if y % 360:
                    v["y"] = y % 360
                if len(v) > 1:
                    v["uvlock"] = True
                out["facing=%s,half=%s,shape=%s" % (facing, half, shape)] = v
    return {"variants": out}


def build():
    mb, bs, mi = (os.path.join(A, *p) for p in (("models", "block"), ("blockstates",), ("models", "item")))
    wall("crypt_stone", 1, 4, 11); wall("crypt_stone_1", 2, 9, 2); wall("crypt_stone_2", 3, 13, 6)
    wall("damp_crypt_stone", 4, 11, 5, True); wall("damp_crypt_stone_1", 5, 3, 9, True)
    flag("crypt_flagstone", 6); flag("crypt_flagstone_1", 7); flag("crypt_flagstone_2", 8, True)
    trim("crypt_terracotta", 9, 3); carved("carved_terracotta", 10)
    for n, more, weight in (("crypt_stone", 2, 1), ("damp_crypt_stone", 1, 1), ("crypt_flagstone", 2, 2), ("crypt_terracotta", 0, 1), ("carved_terracotta", 0, 1)):
        vs = [n] + ["%s_%d" % (n, i + 1) for i in range(more)]
        for v in vs:
            write(os.path.join(mb, v + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": M(v)}})
        states = [{"model": M(v), "weight": 1 if i == len(vs) - 1 else weight} for i, v in enumerate(vs)] if more else {"model": M(n)}
        write(os.path.join(bs, n + ".json"), {"variants": {"": states}})
    for n in ("crypt_stone", "crypt_terracotta"):
        t = {"bottom": M(n), "top": M(n), "side": M(n)}
        for s, parent in (("_stairs", "stairs"), ("_stairs_inner", "inner_stairs"), ("_stairs_outer", "outer_stairs"), ("_slab", "slab"), ("_slab_top", "slab_top")):
            write(os.path.join(mb, n + s + ".json"), {"parent": "minecraft:block/" + parent, "textures": t})
        write(os.path.join(bs, n + "_stairs.json"), stairs_state(n + "_stairs"))
        write(os.path.join(bs, n + "_slab.json"), {"variants": {"type=bottom": {"model": M(n + "_slab")}, "type=top": {"model": M(n + "_slab_top")}, "type=double": {"model": M(n)}}})
    w = "crypt_stone_wall"
    for s, parent in (("_post", "template_wall_post"), ("_side", "template_wall_side"), ("_side_tall", "template_wall_side_tall"), ("_inventory", "wall_inventory")):
        write(os.path.join(mb, w + s + ".json"), {"parent": "minecraft:block/" + parent, "textures": {"wall": M("crypt_stone")}})
    parts = [{"when": {"up": "true"}, "apply": {"model": M(w + "_post")}}]
    for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        for h, s in (("low", "_side"), ("tall", "_side_tall")):
            parts.append({"when": {d: h}, "apply": dict({"model": M(w + s), "uvlock": True}, **({"y": y} if y else {}))})
    write(os.path.join(bs, w + ".json"), {"multipart": parts})
    lang_path = os.path.join(A, "lang", "en_us.json")
    with open(lang_path, encoding="utf-8") as f:
        lang = json.load(f)
    for n, title in NAMES.items():
        write(os.path.join(mi, n + ".json"), {"parent": M(n + ("_inventory" if n == w else ""))})
        lang["block.nightblock." + n] = title
        drop = {"type": "minecraft:item", "name": "nightblock:" + n}
        if n.endswith("_slab"):
            drop["functions"] = [{"function": "minecraft:set_count", "count": 2, "add": False, "conditions": [
                {"condition": "minecraft:block_state_property", "block": "nightblock:" + n, "properties": {"type": "double"}}]}, {"function": "minecraft:explosion_decay"}]
        write(os.path.join(D, "nightblock", "loot_tables", "blocks", n + ".json"), {"type": "minecraft:block", "pools": [
            {"rolls": 1, "entries": [drop], "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, 2)
    with open(lang_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write("\n")
    for tag, vals in (("mineable/pickaxe", list(NAMES)), ("walls", [w])):
        p, t = os.path.join(D, "minecraft", "tags", "blocks", tag + ".json"), {"replace": False, "values": []}
        if os.path.exists(p):
            with open(p, encoding="utf-8") as f:
                t = json.load(f)
        t["values"] += [i for i in ("nightblock:" + v for v in vals) if i not in t["values"]]
        write(p, t)
    print("wrote the crypt's blocks:", ", ".join(NAMES))


if __name__ == "__main__":
    build()
