"""The Crypt as a dungeon (0.173.0): the quicklime on its roof and the daylight that falls through the holes in it."""
import json, os, random
from PIL import Image

R = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources")
A = os.path.join(R, "assets", "nightblock")


def write(p, o):
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(o, f, indent=1)
        f.write("\n")


def lime(name, seed, pools):
    """Bone-white crust, sunk into round burnt pools with a sick yellow rim: nothing else in the game is this colour."""
    r = random.Random(seed)
    im = Image.new("RGB", (16, 16))
    pits = [(r.randrange(16), r.randrange(16), r.choice((3.2, 4.2))) for _ in range(pools)]
    for y in range(16):
        for x in range(16):
            d = min(((min(abs(x - a), 16 - abs(x - a)) ** 2 + min(abs(y - b), 16 - abs(y - b)) ** 2) ** 0.5 - c for a, b, c in pits), default=9)
            c = (92, 84, 58) if d < -1.4 else (150, 138, 74) if d < -0.4 else (206, 196, 118) if d < 0.6 else (222, 220, 204)
            k = r.uniform(0.97, 1.02)
            im.putpixel((x, y), tuple(min(255, int(v * k)) for v in c))
    im.save(os.path.join(A, "textures", "block", name + ".png"))


def shaft(name, foot):
    r = random.Random(4)
    im = Image.new("RGBA", (16, 16))
    streak = [r.choice((0.55, 0.8, 1.0, 1.15)) for _ in range(16)]
    for x in range(16):
        edge = min(1.0, (min(x, 15 - x) + 1) / 5)
        for y in range(16):
            im.putpixel((x, y), (255, 246, 214, int(46 * edge * streak[x] * ((15 - y) / 15 if foot else 1))))
    im.save(os.path.join(A, "textures", "block", name + ".png"))


def box(a, b):
    return {"from": [a, 0, a], "to": [b, 16, b], "shade": False,
            "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#t"} for f in ("north", "south", "east", "west")}}


if __name__ == "__main__":
    names = ["quicklime", "quicklime_1", "quicklime_2"]
    for i, n in enumerate(names):
        lime(n, 21 + i, (0, 1, 2)[i])
        write(os.path.join(A, "models", "block", n + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": "nightblock:block/" + n}})
    write(os.path.join(A, "blockstates", "quicklime.json"), {"variants": {"": [dict({"model": "nightblock:block/" + n}, **({"y": y} if y else {})) for n in names for y in (0, 90, 180, 270)]}})
    write(os.path.join(A, "models", "item", "quicklime.json"), {"parent": "nightblock:block/quicklime"})
    for n, foot in (("light_shaft", False), ("light_shaft_foot", True)):
        shaft(n, foot)
        write(os.path.join(A, "models", "block", n + ".json"), {"render_type": "minecraft:translucent", "ambientocclusion": False,
              "textures": {"t": "nightblock:block/" + n, "particle": "nightblock:block/" + n}, "elements": [box(-14, 30), box(-7, 23), box(0, 16)]})
    write(os.path.join(A, "blockstates", "light_shaft.json"), {"variants": {"foot=false": {"model": "nightblock:block/light_shaft"}, "foot=true": {"model": "nightblock:block/light_shaft_foot"}}})
    p = os.path.join(A, "lang", "en_us.json")
    with open(p, encoding="utf-8") as f:
        lang = json.load(f)
    lang["block.nightblock.quicklime"] = "Quicklime"
    lang["block.nightblock.light_shaft"] = "Daylight"
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write("\n")
