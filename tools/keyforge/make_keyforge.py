"""The key machine's game files (0.187.0), from the boxes keyforge_blend.py read out of keyforge.blend, and the Skull Key's icon.

Run from the repo root, after keyforge_blend.py:  python tools/keyforge/make_keyforge.py
Painted with the Cartridge Press's paints (tools/press/make_press.py), so that the two look like one maker's work.
"""
import json, os, random, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
sys.path.insert(0, os.path.join(HERE, "..", "press"))
import keyforge_spec as spec  # noqa: E402
import make_press as mp  # noqa: E402

g, A, D = mp.g, mp.A, mp.D


def model():
    data = json.load(open(os.path.join(g.REPO, "build", "keyforge", "boxes.json"), encoding="utf-8"))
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
    px, gp, rng = img.load(), glow.load(), random.Random(87)
    bones = {}
    for bn in data["bones"]:
        bones[bn["name"]] = {"name": bn["name"], "pivot": g.mirror_x(bn["pivot"]), "cubes": []}
        if bn["parent"]:
            bones[bn["name"]]["parent"] = bn["parent"]
    for i, b in enumerate(data["boxes"]):
        uv = {}
        for f in g.FACES:
            u, v, w, h = at[(i, f)]
            mp.paint(px, gp, u, v, w, h, b["paint"], f, rng)
            uv[f] = {"uv": [u, v], "uv_size": [w, h]}
        (fx, fy, fz), (sx, sy, sz) = b["from"], b["size"]
        cube = {"origin": [-(fx + sx), fy, fz], "size": [sx, sy, sz], "uv": uv}
        rot = b.get("rotation") or [0, 0, 0]
        if any(abs(r) > 1e-3 for r in rot):
            cube["pivot"] = g.mirror_x(b["pivot"])
            cube["rotation"] = [rot[0], -rot[1], rot[2]]        # a mirrored x leaves turns about x as they are
        bones[b["bone"]]["cubes"].append(cube)
    g.write(os.path.join(A, "geo", "block", "key_forge.geo.json"), {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.nightblock.key_forge", "texture_width": W, "texture_height": H,
                        "visible_bounds_width": 5, "visible_bounds_height": 6, "visible_bounds_offset": [0, 2, 0]},
        "bones": list(bones.values())}]})
    img.save(os.path.join(A, "textures", "block", "key_forge.png"))
    glow.save(os.path.join(A, "textures", "block", "key_forge_glowmask.png"))
    anims = {}
    for name, a in spec.ANIMATIONS.items():
        bs = {bone: {ch: {("%.2f" % t): (g.mirror_x(v) if ch == "position" else [v[0], -v[1], v[2]] if ch == "rotation" else v)
                          for t, v in keys.items()} for ch, keys in chans.items()} for bone, chans in a["bones"].items()}
        anims["animation.key_forge." + name] = dict({"animation_length": a["length"], "bones": bs}, **({"loop": True} if a["loop"] else {}))
    g.write(os.path.join(A, "animations", "block", "key_forge.animation.json"), {"format_version": "1.8.0", "animations": anims})
    print("key_forge: %d bones, %d boxes, texture %dx%d" % (len(bones), len(data["boxes"]), W, H))


ICON = [
    "................",
    "..ooooo.........",
    ".ohhhhho........",
    "ohhmmmmmo.......",
    "ohoomoodo.......",
    "ohoomoodo.......",
    "ohmmommdo.......",
    ".ommmmmo........",
    ".omomomoho......",
    "..ooooohmho.....",
    "......oohmho....",
    "........ohmho...",
    ".......ohohmho..",
    "........omohmo..",
    ".........ohodo..",
    "..........o.o...",
]


def icon():
    pal = {"o": (52, 24, 20, 255), "h": (246, 164, 116, 255), "m": (206, 112, 72, 255), "d": (146, 72, 50, 255), "k": (52, 24, 20, 255)}
    im = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, r in enumerate(ICON):
        for x, c in enumerate(r):
            if c in pal:
                im.putpixel((x, y), pal[c])
    im.save(os.path.join(A, "textures", "item", "skull_key.png"))
    g.write(os.path.join(A, "models", "item", "skull_key.json"), {"parent": "item/generated", "textures": {"layer0": "nightblock:item/skull_key"}})


def files():
    g.write(os.path.join(A, "models", "block", "key_forge.json"), {"textures": {"particle": "nightblock:block/key_forge"}})
    for name in ("key_forge", "key_forge_part"):
        g.write(os.path.join(A, "blockstates", name + ".json"), {"variants": {"": {"model": "nightblock:block/key_forge"}}})
    lang = os.path.join(A, "lang", "en_us.json")
    names = json.load(open(lang, encoding="utf-8"))
    names["block.nightblock.key_forge"] = names["block.nightblock.key_forge_part"] = "Skull Key Crucible"
    names["item.nightblock.skull_key"] = "Skull Key"
    g.write(lang, names, 2)
    tag = os.path.join(D, "tacz", "tags", "blocks", "interact_key", "whitelist.json")
    t = json.load(open(tag, encoding="utf-8"))
    t["values"] += [v for v in ("nightblock:key_forge", "nightblock:key_forge_part") if v not in t["values"]]
    g.write(tag, t, 2)


if __name__ == "__main__":
    model()
    icon()
    files()
