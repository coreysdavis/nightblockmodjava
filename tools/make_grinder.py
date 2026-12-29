"""The Grinder (0.180.0): a coal-fired crusher on the Foundry's Tapping Floor, and Gravecrete, the block it makes.
The Grinder: a brick firebox with a grate, an iron drum housing with two toothed drums showing through a slot, and a
hopper on top. Gravecrete: dark cement packed with pale chips of bone. Painted here from scratch.
Run from anywhere: python tools/make_grinder.py"""
import json, os, random

import make_machines as mm
from make_machines import Machine, SHADE, mul, mix
from PIL import Image

OUT = mm.OUT
BRICK, IRON, DARK, RUST, BONE = (110, 58, 46), (64, 64, 72), (30, 28, 32), (120, 72, 44), (214, 204, 178)


def bricks(m, r, c, shade):
    for y in range(r[3]):
        for x in range(r[2]):
            mortar = y % 3 == 2 or (x + (3 if (y // 3) % 2 else 0)) % 6 == 5
            m.put(r, x, y, tuple(v * (0.55 if mortar else 1.0) * shade + m.rng.randint(-6, 6) for v in c))


def grinder():
    m = Machine("grinder", "Grinder", 61, light=9)
    fire = m.part("firebox", 1, 0, 1, 14, 9, 14)
    for f in SHADE:
        bricks(m, fire.rect(f), BRICK, SHADE[f])
    r = fire.rect("north")
    for y in range(4):                                     # the grate, coals behind it
        for x in range(8):
            c = mix((255, 210, 120), (200, 60, 24), y / 3.0)
            if m.rng.random() < 0.2:
                c = (255, 244, 200)
            m.put(r, 3 + x, 3 + y, c)
    m.frame(r, 2, 2, 10, 6, IRON)
    for x in (4, 6, 8, 10):
        m.box(r, x, 3, 1, 4, mul(IRON, 0.8), 2)
    drum = m.part("housing", 0, 9, 2, 16, 10, 12)
    m.skin(drum, IRON, 6)
    for f in ("north", "south", "east", "west"):
        m.rivets(drum.rect(f), mul(IRON, 1.5), 0)
    r = drum.rect("north")
    m.box(r, 2, 3, 12, 4, DARK, 2)                         # the slot, and the drums' teeth in it
    for x in range(2, 14, 2):
        m.box(r, x, 3, 1, 2, mul(IRON, 1.7), 3)
        m.box(r, x + 1, 5, 1, 2, mul(IRON, 1.7), 3)
    for x in range(1, 15, 3):                              # rust streaks down the front
        if m.rng.random() < 0.6:
            m.box(r, x, 7, 1, 3, RUST, 8)
    hop = m.part("hopper", 2, 19, 3, 12, 6, 10)
    m.skin(hop, mul(IRON, 0.9), 6)
    m.box(hop.rect("up"), 1, 1, 10, 8, DARK, 3)
    lip = m.part("hopper_lip", 1, 25, 2, 14, 2, 12)
    m.skin(lip, mul(IRON, 1.2), 5)
    m.box(lip.rect("up"), 1, 1, 12, 10, (24, 22, 24), 2)
    flue = m.part("flue", 12, 19, 12, 3, 12, 3)
    m.skin(flue, mul(RUST, 0.8), 8)
    m.skin(m.part("crank_axle", 16, 13, 7, 1, 2, 2), mul(IRON, 1.3))
    m.skin(m.part("crank", 16, 10, 7, 1, 7, 1), mul(IRON, 1.1))
    m.save()


def gravecrete():
    rng = random.Random(62)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            g = 70 + rng.randint(-9, 9)
            px[x, y] = (g, g + 2, g + 6, 255)
    for _ in range(14):                                    # chips of bone in the cement
        x, y = rng.randrange(16), rng.randrange(16)
        c = mul(BONE, rng.uniform(0.75, 1.0))
        px[x, y] = c + (255,)
        if rng.random() < 0.5:
            px[(x + 1) % 16, y] = mul(c, 0.85) + (255,)
    x, y = 3, 2                                            # one hairline crack
    for _ in range(9):
        px[x, y] = (40, 40, 44, 255)
        x, y = x + rng.choice((0, 1)), y + 1
    for i in range(16):                                    # a cast edge, as poured in a mould
        for a, b in ((i, 0), (0, i)):
            r, g, bl, _ = px[a, b]
            px[a, b] = (min(255, r + 14), min(255, g + 14), min(255, bl + 14), 255)
        for a, b in ((i, 15), (15, i)):
            r, g, bl, _ = px[a, b]
            px[a, b] = (r - 16, g - 16, bl - 16, 255)
    img.save(os.path.join(OUT, "textures", "block", "gravecrete.png"))


def write(path, obj, indent=1):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=indent, ensure_ascii=False)
        f.write("\n")


def build():
    grinder()
    gravecrete()
    for folder in ("blockstates", os.path.join("models", "item")):
        with open(os.path.join(OUT, folder, "hen_house.json"), encoding="utf-8") as f:
            text = f.read().replace("hen_house", "grinder")
        write(os.path.join(OUT, folder, "grinder.json"), json.loads(text))
    write(os.path.join(OUT, "blockstates", "gravecrete.json"), {"variants": {"": {"model": "nightblock:block/gravecrete"}}})
    write(os.path.join(OUT, "models", "block", "gravecrete.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": "nightblock:block/gravecrete"}})
    write(os.path.join(OUT, "models", "item", "gravecrete.json"), {"parent": "nightblock:block/gravecrete"})
    data = os.path.join(OUT, "..", "..", "data")
    write(os.path.join(data, "nightblock", "loot_tables", "blocks", "gravecrete.json"), {"type": "minecraft:block", "pools": [{"rolls": 1,
          "entries": [{"type": "minecraft:item", "name": "nightblock:gravecrete"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, 2)
    lang = os.path.join(OUT, "lang", "en_us.json")
    names = json.load(open(lang, encoding="utf-8"))
    names["block.nightblock.grinder"] = "Grinder"
    names["block.nightblock.gravecrete"] = "Gravecrete"
    write(lang, names, 2)
    for tag, name in ((os.path.join(data, "tacz", "tags", "blocks", "interact_key", "whitelist.json"), "nightblock:grinder"),
                      (os.path.join(data, "minecraft", "tags", "blocks", "mineable", "pickaxe.json"), "nightblock:gravecrete")):
        text = open(tag, encoding="utf-8").read()
        t = json.loads(text)
        if name not in t["values"]:
            t["values"].append(name)
            one_line = "\n" not in text.strip()
            with open(tag, "w", encoding="utf-8", newline="\n") as f:
                f.write(json.dumps(t) if one_line else json.dumps(t, indent=2) + "\n")


if __name__ == "__main__":
    build()
