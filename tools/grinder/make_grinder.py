"""The Grinder's game files (0.180.0), from the boxes grinder_blend.py read out of grinder.blend, and Gravecrete.

Run from the repo root, after grinder_blend.py:  python tools/grinder/make_grinder.py
Writes  geo/block/grinder.geo.json, animations/block/grinder.animation.json, textures/block/grinder.png and grinder_glowmask.png
        (GeckoLib; the glow mask lights the lava, the fire, the screen and the hot lamp), the blockstates and empty
        block models of the Grinder and its invisible parts, Gravecrete's texture, model and loot, names and tags.
Everything is painted here from scratch.
"""
import json, math, os, random, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.join(HERE, "..", "..")
A = os.path.join(REPO, "src", "main", "resources", "assets", "nightblock")
D = os.path.join(REPO, "src", "main", "resources", "data")
sys.path.insert(0, HERE)
import grinder_spec as spec  # noqa: E402

BRICK, IRON, PLATE, COPPER, BRASS, STEEL = (104, 54, 42), (56, 56, 64), (72, 74, 82), (184, 98, 58), (176, 122, 52), (128, 132, 142)
DARK, BONE = (22, 20, 24), (214, 204, 178)
GLOWING = {"lava", "fire", "screen", "lamp_hot", "glow"}
FACES = ("north", "south", "east", "west", "up", "down")


def clamp(c):
    return tuple(max(0, min(255, int(v))) for v in c)


def mul(c, k):
    return clamp(v * k for v in c)


def mix(a, b, t):
    return clamp(a[i] + (b[i] - a[i]) * t for i in range(3))


def face_size(size, f):
    w, h, d = (max(1, math.ceil(v - 1e-6)) for v in size)
    return {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}[f]


SHADE = {"up": 1.1, "north": 1.0, "south": 0.8, "east": 0.88, "west": 0.88, "down": 0.6}


def paint(px, glow, x0, y0, w, h, kind, f, rng):
    k = SHADE[f]
    def put(x, y, c, g=False):
        px[x0 + x, y0 + y] = clamp(c) + (255,)
        if g:
            glow[x0 + x, y0 + y] = clamp(c) + (255,)
    for y in range(h):
        for x in range(w):
            n = rng.randint(-6, 6)
            if kind == "bricks":
                mortar = y % 4 == 3 or (x + (4 if (y // 4) % 2 else 0)) % 8 == 7
                put(x, y, [v * (0.5 if mortar else 1.0) * k + n for v in BRICK])
            elif kind in ("iron", "plate"):
                c = IRON if kind == "iron" else PLATE
                edge = x in (0, w - 1) or y in (0, h - 1)
                rivet = kind == "plate" and w > 6 and h > 4 and x % 6 == 2 and y in (1, h - 2)
                put(x, y, [v * k * (1.35 if rivet else 0.8 if edge else 1.0) + n for v in c])
                if kind == "plate" and rng.random() < 0.03:
                    put(x, y, [v * k for v in (110, 66, 40)])          # rust spots
            elif kind == "copper":
                put(x, y, [v * k * (1.2 if y == 0 else 1.0) + n for v in COPPER])
            elif kind == "brass":
                edge = x in (0, w - 1) or y in (0, h - 1)
                put(x, y, [v * k * (1.25 if edge else 0.75) + n for v in BRASS])
            elif kind == "steel":
                put(x, y, [v * k * (1.2 if x == 0 or y == 0 else 1.0) + n for v in STEEL])
            elif kind == "tooth":
                put(x, y, [v * k for v in (220, 224, 230)])
            elif kind == "dark":
                put(x, y, [v + n // 2 for v in DARK])
            elif kind == "lava":
                t = (math.sin(x * 0.9 + y * 0.5) + 1) / 2
                c = mix((255, 200, 70), (220, 70, 20), t * 0.8 + rng.random() * 0.2)
                if rng.random() < 0.08:
                    c = (60, 26, 18)                                    # crust
                put(x, y, c, c != (60, 26, 18))
            elif kind == "fire":
                c = mix((255, 240, 160), (230, 80, 24), y / max(1, h - 1))
                put(x, y, c, True)
            elif kind == "screen":
                c = (30, 40, 36)
                if 0 < y < h - 1 and 0 < x < w - 1:
                    c = (255, 150, 50) if (x + y) % 3 else (255, 210, 120)
                put(x, y, c, c != (30, 40, 36))
            elif kind == "lamp_cold":
                put(x, y, (130, 28, 24))
            elif kind == "lamp_hot":
                put(x, y, (255, 170, 60), True)
            elif kind == "glow":
                put(x, y, mix((255, 180, 80), (200, 60, 20), rng.random()), True)
            else:
                put(x, y, (255, 0, 255))


def mirror_x(v):
    return [-v[0], v[1], v[2]]


def build():
    data = json.load(open(os.path.join(REPO, "build", "grinder", "boxes.json"), encoding="utf-8"))
    rects = []
    for i, b in enumerate(data["boxes"]):
        for f in FACES:
            rects.append((i, f) + face_size(b["size"], f))
    W = 256
    order = sorted(rects, key=lambda r: -r[3])
    at, x, y, row = {}, 0, 0, 0
    for i, f, w, h in order:
        if x + w > W:
            x, y, row = 0, y + row, 0
        at[(i, f)] = (x, y, w, h)
        x += w
        row = max(row, h)
    H = 1
    while H < y + row:
        H *= 2
    img, glow = Image.new("RGBA", (W, H), (0, 0, 0, 0)), Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px, gp = img.load(), glow.load()
    rng = random.Random(65)
    bones = {}
    for bn in data["bones"]:
        bones[bn["name"]] = {"name": bn["name"], "pivot": mirror_x(bn["pivot"]), "cubes": []}
        if bn["parent"]:
            bones[bn["name"]]["parent"] = bn["parent"]
    for i, b in enumerate(data["boxes"]):
        uv = {}
        for f in FACES:
            u, v, w, h = at[(i, f)]
            paint(px, gp, u, v, w, h, b["paint"], f, rng)
            uv[f] = {"uv": [u, v], "uv_size": [w, h]}
        fx, fy, fz = b["from"]
        sx, sy, sz = b["size"]
        cube = {"origin": [-(fx + sx), fy, fz], "size": [sx, sy, sz], "uv": uv}
        rot = b.get("rotation") or [0, 0, 0]
        if any(abs(r) > 1e-3 for r in rot):
            cube["pivot"] = mirror_x(b["pivot"])
            cube["rotation"] = [-rot[0], -rot[1], rot[2]]
        bones[b["bone"]]["cubes"].append(cube)
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.nightblock.grinder", "texture_width": W, "texture_height": H,
                        "visible_bounds_width": 5, "visible_bounds_height": 6, "visible_bounds_offset": [0, 2, 0]},
        "bones": list(bones.values())}]}
    write(os.path.join(A, "geo", "block", "grinder.geo.json"), geo)
    img.save(os.path.join(A, "textures", "block", "grinder.png"))
    glow.save(os.path.join(A, "textures", "block", "grinder_glowmask.png"))
    anims = {}
    for name, a in spec.ANIMATIONS.items():
        bs = {}
        for bone, chans in a["bones"].items():
            bs[bone] = {ch: {("%.2f" % t): (mirror_x(v) if ch == "position" else [-v[0], -v[1], v[2]] if ch == "rotation" else v)
                             for t, v in keys.items()} for ch, keys in chans.items()}
        anims["animation.grinder." + name] = dict({"animation_length": a["length"], "bones": bs}, **({"loop": True} if a["loop"] else {}))
    write(os.path.join(A, "animations", "block", "grinder.animation.json"), {"format_version": "1.8.0", "animations": anims})
    print("grinder: %d bones, %d boxes, texture %dx%d" % (len(bones), len(data["boxes"]), W, H))


def cold():
    """The Grinder with its fire out: whatever glows goes to slag and dead coals, and it has no glow mask."""
    tex = os.path.join(A, "textures", "block", "grinder%s.png")
    img, glow = Image.open(tex % "").convert("RGBA"), Image.open(tex % "_glowmask").convert("RGBA")
    px, gp = img.load(), glow.load()
    rng = random.Random(66)
    for y in range(img.height):
        for x in range(img.width):
            r, g, b, a = gp[x, y]
            if a:
                heat = (r + 2 * g + b) / 1020                    # the brightest places were the last to crust over
                c = mix((34, 30, 32), (74, 64, 62), heat * 0.7 + rng.random() * 0.3)
                px[x, y] = (c if rng.random() > 0.06 else (78, 36, 26)) + (255,)
    img.save(tex % "_cold")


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
    img.save(os.path.join(A, "textures", "block", "gravecrete.png"))


def write(path, obj, indent=1):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=indent, ensure_ascii=False)
        f.write("\n")


def files():
    write(os.path.join(A, "models", "block", "grinder.json"), {"textures": {"particle": "nightblock:block/grinder"}})
    write(os.path.join(A, "blockstates", "grinder.json"), {"variants": {"": {"model": "nightblock:block/grinder"}}})
    # The trough's lava is real terrain (0.180.0): the three parts along the front row hold it as block models, in the game's
    # own lava texture at full brightness, so it looks like a lava pool with or without the shader (which takes it as lava,
    # block id 3). The model's own lava box (42 x 3 x 6 at x -21, y 6, z -22) sits just inside.
    lit = {"block_light": 15, "sky_light": 15, "ambient_occlusion": False}
    for piece, (x0, x1) in ((1, (2.9, 16)), (2, (0, 16)), (3, (0, 13.1))):
        faces = {}
        for f, uv in (("up", [x0, 1.9, x1, 8.1]), ("north", [x0, 6, x1, 9.1]), ("south", [x0, 6, x1, 9.1]),
                      ("east", [1.9, 6, 8.1, 9.1]), ("west", [1.9, 6, 8.1, 9.1])):
            faces[f] = {"uv": uv, "texture": "#lava", "forge_data": dict(lit)}
        write(os.path.join(A, "models", "block", "grinder_trough_%d.json" % piece), {
            "credit": "Nightblock - made with tools/grinder/make_grinder.py", "ambientocclusion": False,
            "textures": {"lava": "minecraft:block/lava_still", "particle": "minecraft:block/lava_still"},
            "elements": [{"name": "lava", "from": [x0, 5.9, 1.9], "to": [x1, 9.1, 8.1], "shade": False, "faces": faces}]})
    variants = {}
    for facing, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
        variants["facing=%s,trough=0" % facing] = {"model": "nightblock:block/grinder"}
        for piece in (1, 2, 3):
            v = {"model": "nightblock:block/grinder_trough_%d" % piece}
            if y:
                v["y"] = y
            variants["facing=%s,trough=%d" % (facing, piece)] = v
    write(os.path.join(A, "blockstates", "grinder_part.json"), {"variants": variants})
    write(os.path.join(A, "blockstates", "gravecrete.json"), {"variants": {"": {"model": "nightblock:block/gravecrete"}}})
    write(os.path.join(A, "models", "block", "gravecrete.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": "nightblock:block/gravecrete"}})
    write(os.path.join(A, "models", "item", "gravecrete.json"), {"parent": "nightblock:block/gravecrete"})
    write(os.path.join(D, "nightblock", "loot_tables", "blocks", "gravecrete.json"), {"type": "minecraft:block", "pools": [{"rolls": 1,
          "entries": [{"type": "minecraft:item", "name": "nightblock:gravecrete"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, 2)
    lang = os.path.join(A, "lang", "en_us.json")
    names = json.load(open(lang, encoding="utf-8"))
    for gone in ("block.nightblock.grinder_panel", "block.nightblock.grinder_teeth"):
        names.pop(gone, None)
    names["block.nightblock.grinder"] = "Grinder"
    names["block.nightblock.grinder_part"] = "Grinder"
    names["block.nightblock.gravecrete"] = "Gravecrete"
    write(lang, names, 2)
    for tag, add, drop in ((os.path.join(D, "tacz", "tags", "blocks", "interact_key", "whitelist.json"), ["nightblock:grinder", "nightblock:grinder_part"],
                            ["nightblock:grinder_panel", "nightblock:grinder_teeth"]),
                           (os.path.join(D, "minecraft", "tags", "blocks", "mineable", "pickaxe.json"), ["nightblock:gravecrete"], [])):
        text = open(tag, encoding="utf-8").read()
        t = json.loads(text)
        vals = [v for v in t["values"] if v not in drop]
        vals += [v for v in add if v not in vals]
        if vals != t["values"]:
            t["values"] = vals
            with open(tag, "w", encoding="utf-8", newline="\n") as f:
                f.write(json.dumps(t) if "\n" not in text.strip() else json.dumps(t, indent=2) + "\n")


if __name__ == "__main__":
    build()
    cold()
    gravecrete()
    files()
