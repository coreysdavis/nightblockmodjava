"""The Hallow Lamp (0.118.0): model, texture, item, loot. Run from the project folder: python tools/make_hallow_lamp.py
A bronze foot and cage round a pale blue flame, with a ring on top."""
import json, os, random
from PIL import Image

R = "src/main/resources/assets/nightblock/"
rng = random.Random(8)
img = Image.new("RGBA", (32, 32), (0, 0, 0, 0))
px = img.load()


def fill(x, y, w, h, c, n=8):
    for j in range(h):
        for i in range(w):
            k = rng.randint(-n, n)
            px[x + i, y + j] = tuple(max(0, min(255, v + k)) for v in c) + (255,)


fill(0, 0, 16, 16, (122, 92, 52))                  # bronze
for i in range(16):
    for y in (0, 5, 10, 15):
        px[i, y] = (92, 66, 36, 255)
for _ in range(14):
    px[rng.randrange(16), rng.randrange(16)] = (96, 148, 132, 255)          # verdigris
for y in range(16):                                 # the flame, hottest in the middle
    for x in range(16):
        d = abs(x - 7.5) / 8 + abs(y - 9) / 14
        c = (238, 252, 255) if d < 0.35 else (166, 226, 255) if d < 0.7 else (92, 168, 232)
        px[16 + x, y] = c + (255,)
fill(0, 16, 16, 16, (168, 134, 78))                # polished
for i in range(16):
    px[i, 16] = (206, 176, 112, 255)
    px[i, 31] = (110, 82, 44, 255)
img.save(R + "textures/block/hallow_lamp.png")

BRONZE, FLAME, BRIGHT = (0, 0), (16, 0), (0, 16)


def box(a, b, at, glow=False):
    f = {}
    for side, (w, h) in {"north": (b[0] - a[0], b[1] - a[1]), "south": (b[0] - a[0], b[1] - a[1]), "east": (b[2] - a[2], b[1] - a[1]),
                         "west": (b[2] - a[2], b[1] - a[1]), "up": (b[0] - a[0], b[2] - a[2]), "down": (b[0] - a[0], b[2] - a[2])}.items():
        ox, oy = (16 - w) / 2, (16 - h) / 2
        f[side] = {"uv": [(at[0] + ox) / 2, (at[1] + oy) / 2, (at[0] + ox + w) / 2, (at[1] + oy + h) / 2], "texture": "#t"}
    e = {"from": a, "to": b, "faces": f}
    if glow:
        e["shade"] = False
        e["forge_data"] = {"block_light": 15, "sky_light": 15}
    return e


parts = [box([4, 0, 4], [12, 1, 12], BRIGHT), box([5, 1, 5], [11, 2, 11], BRONZE), box([7, 2, 7], [9, 3, 9], BRONZE),
         box([5, 3, 5], [11, 4, 11], BRIGHT), box([6.5, 4, 6.5], [9.5, 8, 9.5], FLAME, True), box([7.25, 8, 7.25], [8.75, 10, 8.75], FLAME, True)]
for x in (5, 10):
    for z in (5, 10):
        parts.append(box([x, 4, z], [x + 1, 11, z + 1], BRONZE))
parts += [box([4.5, 11, 4.5], [11.5, 12, 11.5], BRIGHT), box([6, 12, 6], [10, 13, 10], BRONZE),
          box([6.5, 13, 7.5], [7.25, 15, 8.5], BRIGHT), box([8.75, 13, 7.5], [9.5, 15, 8.5], BRIGHT), box([6.5, 15, 7.5], [9.5, 15.75, 8.5], BRIGHT)]
model = {"credit": "Nightblock - made with tools/make_hallow_lamp.py", "parent": "minecraft:block/block", "ambientocclusion": False,
         "textures": {"t": "nightblock:block/hallow_lamp", "particle": "nightblock:block/hallow_lamp"}, "elements": parts}


def put(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=1)
        f.write("\n")


put(R + "models/block/hallow_lamp.json", model)
put(R + "models/item/hallow_lamp.json", {"parent": "nightblock:block/hallow_lamp"})
put(R + "blockstates/hallow_lamp.json", {"variants": {"": {"model": "nightblock:block/hallow_lamp"}}})
put("src/main/resources/data/nightblock/loot_tables/blocks/hallow_lamp.json", {"type": "minecraft:block", "pools": [
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "nightblock:hallow_lamp"}]}]})
put(R + "models/item/goo_glob.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "nightblock:item/goo_glob"}})
for m in ("spitter", "broodmother", "broodling", "lanternjaw", "hollow", "grave_knight", "rattler", "gravebow"):
    put(R + "models/item/%s_spawn_egg.json" % m, {"parent": "minecraft:item/template_spawn_egg"})
