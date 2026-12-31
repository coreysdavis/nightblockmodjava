"""The Cartridge Press's game files (0.183.0), from the boxes press_blend.py read out of press.blend.

Run from the repo root, after press_blend.py:  python tools/press/make_press.py
Writes the GeckoLib model, animations, a texture and glow mask for each metal, the blockstates and the empty block model, the names and
the tag for TaCZ's interact key. Painted here from scratch, with the Grinder's metals (tools/grinder/make_grinder.py).
"""
import json, os, random, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, "..", "grinder"))
import press_spec as spec  # noqa: E402
import make_grinder as g  # noqa: E402

REPO, A, D = g.REPO, g.A, g.D
BONE, WOOD = (214, 204, 178), (62, 42, 34)
# One look for each metal, in the colours of the zone it stands in: the Crypt, the Foundry, the Cemetery, the Sunken Garden.
LOOKS = {
    "copper": {"stone": (98, 98, 104), "terracotta": (142, 74, 52), "metal": g.COPPER, "molten": ((255, 214, 120), (236, 104, 40)),
               "flame": ((255, 236, 150), (255, 170, 70)), "eye": (120, 255, 190), "moss": 0},
    "iron": {"stone": (58, 52, 60), "terracotta": (164, 82, 36), "metal": (206, 208, 214), "molten": ((255, 248, 214), (255, 150, 50)),
             "flame": ((255, 226, 130), (255, 130, 40)), "eye": (255, 140, 40), "moss": 0},
    "gold": {"stone": (70, 70, 80), "terracotta": (62, 78, 104), "metal": (244, 194, 58), "molten": ((255, 246, 160), (244, 172, 30)),
             "flame": ((200, 250, 255), (70, 190, 255)), "eye": (90, 200, 255), "moss": 0},
    "diamond": {"stone": (110, 114, 104), "terracotta": (78, 142, 124), "metal": (92, 222, 212), "molten": ((214, 255, 250), (56, 206, 206)),
                "flame": ((255, 236, 150), (255, 170, 70)), "eye": (190, 255, 90), "moss": 0.3},
}
LOOK = LOOKS["copper"]


def paint(px, glow, x0, y0, w, h, kind, f, rng):
    k = g.SHADE[f]

    def put(x, y, c, lit=False):
        px[x0 + x, y0 + y] = g.clamp(c) + (255,)
        if lit:
            glow[x0 + x, y0 + y] = g.clamp(c) + (255,)
    if kind in ("iron", "steel", "dark") or kind == "copper" and LOOK is LOOKS["copper"]:
        g.paint(px, glow, x0, y0, w, h, kind, f, rng)
        return
    for y in range(h):
        for x in range(w):
            n = rng.randint(-5, 5)
            edge = x in (0, w - 1) or y in (0, h - 1)
            if kind == "stone":                                           # big dressed blocks, a chip here and there
                joint = w > 6 and h > 6 and (y % 8 == 7 or (x + (6 if (y // 8) % 2 else 0)) % 12 == 11)
                put(x, y, [v * k * (0.62 if joint else 0.88 if edge else 1.0 if rng.random() > 0.05 else 0.8) + n for v in LOOK["stone"]])
                if LOOK["moss"] and rng.random() < LOOK["moss"] * (2.2 if f == "up" else 1.0 if y < 5 else 0.35):
                    put(x, y, [v * k + n * 2 for v in (84, 118, 52)])
            elif kind == "terracotta":
                put(x, y, [v * k * (0.7 if x % 8 == 7 else 1.15 if y == 0 else 1.0) + n for v in LOOK["terracotta"]])
            elif kind == "copper":
                put(x, y, [v * k * (1.2 if y == 0 else 1.0) + n for v in LOOK["metal"]])
            elif kind == "brass":
                put(x, y, [v * k * (1.25 if y == 0 or x == 0 else 0.85 if edge else 1.0) + n for v in (206, 158, 66)])
            elif kind == "bone":
                put(x, y, [v * k * (0.82 if edge else 1.0) + n for v in BONE])
            elif kind == "wood":
                put(x, y, [v * k * (0.75 if y % 3 == 2 else 1.0) + n for v in WOOD])
            elif kind == "molten":
                put(x, y, g.mix(*LOOK["molten"], rng.random()), True)
            elif kind == "wax":
                put(x, y, [v * k * (1.1 if y == 0 else 1.0) + n for v in (216, 204, 168)])
            elif kind == "flame":
                put(x, y, LOOK["flame"][0 if y else 1], True)
            elif kind == "eye":
                put(x, y, LOOK["eye"], True)
            else:
                raise ValueError(kind)


def build(metal):
    global LOOK
    LOOK, tex = LOOKS[metal], "press" if metal == "copper" else "press_" + metal
    data = json.load(open(os.path.join(REPO, "build", "press", "boxes.json"), encoding="utf-8"))
    W = 256
    rects = [(i, f) + g.face_size(b["size"], f) for i, b in enumerate(data["boxes"]) for f in g.FACES]
    at, x, y, row = {}, 0, 0, 0
    for i, f, w, h in sorted(rects, key=lambda r: -r[3]):
        if x + w > W:
            x, y, row = 0, y + row, 0
        at[(i, f)] = (x, y, w, h)
        x, row = x + w, max(row, h)
    H = 1
    while H < y + row:
        H *= 2
    img, glow = Image.new("RGBA", (W, H), (0, 0, 0, 0)), Image.new("RGBA", (W, H), (0, 0, 0, 0))
    px, gp, rng = img.load(), glow.load(), random.Random(83)
    bones = {}
    for bn in data["bones"]:
        bones[bn["name"]] = {"name": bn["name"], "pivot": g.mirror_x(bn["pivot"]), "cubes": []}
        if bn["parent"]:
            bones[bn["name"]]["parent"] = bn["parent"]
    for i, b in enumerate(data["boxes"]):
        uv = {}
        for f in g.FACES:
            u, v, w, h = at[(i, f)]
            paint(px, gp, u, v, w, h, b["paint"], f, rng)
            uv[f] = {"uv": [u, v], "uv_size": [w, h]}
        (fx, fy, fz), (sx, sy, sz) = b["from"], b["size"]
        cube = {"origin": [-(fx + sx), fy, fz], "size": [sx, sy, sz], "uv": uv}
        rot = b.get("rotation") or [0, 0, 0]
        if any(abs(r) > 1e-3 for r in rot):
            cube["pivot"] = g.mirror_x(b["pivot"])
            cube["rotation"] = [rot[0], -rot[1], rot[2]]        # a mirrored x leaves turns about x as they are
        bones[b["bone"]]["cubes"].append(cube)
    g.write(os.path.join(A, "geo", "block", "press.geo.json"), {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.nightblock.press", "texture_width": W, "texture_height": H,
                        "visible_bounds_width": 5, "visible_bounds_height": 6, "visible_bounds_offset": [0, 2, 0]},
        "bones": list(bones.values())}]})
    img.save(os.path.join(A, "textures", "block", tex + ".png"))
    glow.save(os.path.join(A, "textures", "block", tex + "_glowmask.png"))
    if metal != "copper":
        return                                                            # one model and one set of animations for all
    anims = {}
    for name, a in spec.ANIMATIONS.items():
        bs = {bone: {ch: {("%.2f" % t): (g.mirror_x(v) if ch == "position" else [v[0], -v[1], v[2]] if ch == "rotation" else v)
                          for t, v in keys.items()} for ch, keys in chans.items()} for bone, chans in a["bones"].items()}
        anims["animation.press." + name] = dict({"animation_length": a["length"], "bones": bs}, **({"loop": True} if a["loop"] else {}))
    g.write(os.path.join(A, "animations", "block", "press.animation.json"), {"format_version": "1.8.0", "animations": anims})
    top = max(b["from"][1] + b["size"][1] for b in data["boxes"])
    print("press: %d bones, %d boxes, %s high, texture %dx%d" % (len(bones), len(data["boxes"]), top, W, H))


def files():
    g.write(os.path.join(A, "models", "block", "press.json"), {"textures": {"particle": "nightblock:block/press"}})
    for name in ("press", "press_part"):
        g.write(os.path.join(A, "blockstates", name + ".json"), {"variants": {"": {"model": "nightblock:block/press"}}})
    lang = os.path.join(A, "lang", "en_us.json")
    names = json.load(open(lang, encoding="utf-8"))
    names["block.nightblock.press"] = names["block.nightblock.press_part"] = "Cartridge Press"
    g.write(lang, names, 2)
    tag = os.path.join(D, "tacz", "tags", "blocks", "interact_key", "whitelist.json")
    t = json.load(open(tag, encoding="utf-8"))
    t["values"] += [v for v in ("nightblock:press", "nightblock:press_part") if v not in t["values"]]
    g.write(tag, t, 2)


if __name__ == "__main__":
    for m in LOOKS:
        build(m)
    files()
