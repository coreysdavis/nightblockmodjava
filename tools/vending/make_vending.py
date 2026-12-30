"""The animated vending machines' game files (0.183.0), from the boxes vending_blend.py read out of the .blend files.

Run from the repo root, after vending_blend.py:  python tools/vending/make_vending.py
Writes, for each machine: geo/block/<model>.geo.json, animations/block/<model>.animation.json, textures/block/<model>.png
and <model>_glowmask.png (GeckoLib; the glow mask lights the tonic, the heart and the lamp). The machine's flat model
(models/block/<model>.json, from make_machines.py) stays: it is still the item's picture and the block's particles;
only the block standing in the world is drawn from the geo.
"""
import json, math, os, random, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.join(HERE, "..", "..")
A = os.path.join(REPO, "src", "main", "resources", "assets", "nightblock")
sys.path.insert(0, HERE)
import vending_spec as spec  # noqa: E402

ENAMEL, ENAMEL_DARK, BRASS, STEEL = (112, 22, 26), (74, 14, 18), (176, 128, 56), (128, 132, 142)
DARK, VELVET, SHELF, TONIC, BLOOD = (16, 10, 12), (40, 8, 12), (78, 52, 32), (176, 20, 28), (92, 6, 10)
FACES = ("north", "south", "east", "west", "up", "down")
SHADE = {"up": 1.1, "north": 1.0, "south": 0.8, "east": 0.88, "west": 0.88, "down": 0.6}


def clamp(c):
    return tuple(max(0, min(255, int(v))) for v in c)


def mix(a, b, t):
    return clamp(a[i] + (b[i] - a[i]) * t for i in range(3))


def face_size(size, f):
    w, h, d = (max(1, math.ceil(v - 1e-6)) for v in size)
    return {"north": (w, h), "south": (w, h), "east": (d, h), "west": (d, h), "up": (w, d), "down": (w, d)}[f]


def paint(px, glow, x0, y0, w, h, kind, f, rng):
    k = SHADE[f]

    def put(x, y, c, g=False):
        px[x0 + x, y0 + y] = clamp(c) + (255,)
        if g:
            glow[x0 + x, y0 + y] = clamp(c) + (255,)

    for y in range(h):
        for x in range(w):
            n = rng.randint(-6, 6)
            if kind in ("enamel", "enamel_dark", "panel"):
                base = ENAMEL_DARK if kind == "enamel_dark" else ENAMEL
                chip = rng.random() < 0.035                            # enamel chipped to the rusting steel under it
                grime = 0.82 + 0.18 * (y / max(1, h - 1)) if f in ("north", "south", "east", "west") else 1.0
                c = (96, 60, 44) if chip else [v * k * grime + n for v in base]
                if kind == "panel" and f == "north" and 1 <= x <= 3 and y in (1, 2, 4, 5, 7, 8):
                    c = mix((210, 190, 160), (120, 100, 80), rng.random() * 0.4)   # three buttons, their glass gone milky
                put(x, y, c)
            elif kind == "brass":
                put(x, y, [v * k * (1.25 if x in (0, w - 1) or y in (0, h - 1) else 0.85) + n for v in BRASS])
            elif kind in ("steel", "plate"):
                c = [v * k * (1.2 if x == 0 or y == 0 else 1.0) + n for v in STEEL]
                if kind == "plate" and f == "north" and x == w // 2 and 0 < y < h - 1:
                    c = (12, 10, 10)                                   # the coin slot
                put(x, y, c)
            elif kind == "dark":
                put(x, y, [v + n // 3 for v in DARK])
            elif kind == "velvet":
                put(x, y, [v * (0.8 if x % 3 == 0 else 1.0) + n // 2 for v in VELVET])
            elif kind == "glass":
                # mostly nothing: a few streaks and specks of grime so it reads as glass
                # the window is only seven texels across, so a glint is one faint texel wide; the back face stays clear,
                # or it would show through, mirrored
                streak = x == w - 2 - y // 3 and 1 <= y <= 4
                if f == "north" and streak:
                    px[x0 + x, y0 + y] = (220, 230, 236, 70)
                else:
                    px[x0 + x, y0 + y] = (0, 0, 0, 0)
            elif kind == "shelf":
                put(x, y, [v * k * (0.85 if (x + y) % 4 == 0 else 1.0) + n for v in SHELF])
            elif kind == "tonic":
                # red tonic in thick glass: a pale label band, a glint; it glows a little in the dark
                if f in ("up", "down"):
                    put(x, y, [v * 0.7 for v in TONIC], True)
                elif y == h // 2:
                    put(x, y, (196, 178, 150))
                else:
                    put(x, y, mix(TONIC, (240, 70, 70), 0.35) if x == 0 else [v * k + n for v in TONIC], True)
            elif kind == "heart":
                put(x, y, mix((235, 40, 52), (170, 14, 28), rng.random() * 0.6), True)
            elif kind == "lamp":
                put(x, y, mix((255, 220, 130), (255, 160, 60), rng.random()), True)
            elif kind == "blood":
                put(x, y, [v + n // 2 for v in BLOOD])
            else:
                put(x, y, (255, 0, 255))


def mirror_x(v):
    return [-v[0], v[1], v[2]]


def write(path, obj, indent=1):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=indent, ensure_ascii=False)
        f.write("\n")


def build(name, model, seed):
    data = json.load(open(os.path.join(REPO, "build", "vending", name + ".json"), encoding="utf-8"))
    rects = []
    for i, b in enumerate(data["boxes"]):
        for f in FACES:
            rects.append((i, f) + face_size(b["size"], f))
    W = 128
    at, x, y, row = {}, 0, 0, 0
    for i, f, w, h in sorted(rects, key=lambda r: -r[3]):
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
    rng = random.Random(seed)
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
    # Parents before children, as GeckoLib reads them.
    order, seen = [], set()

    def visit(n):
        if n in seen:
            return
        p = bones[n].get("parent")
        if p:
            visit(p)
        seen.add(n)
        order.append(bones[n])
    for n in bones:
        visit(n)
    bw, bh, off = model["bounds"]
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.nightblock." + name, "texture_width": W, "texture_height": H,
                        "visible_bounds_width": bw, "visible_bounds_height": bh, "visible_bounds_offset": [0, off, 0]},
        "bones": order}]}
    write(os.path.join(A, "geo", "block", name + ".geo.json"), geo)
    img.save(os.path.join(A, "textures", "block", name + "_anim.png"))
    gpath = os.path.join(A, "textures", "block", name + "_anim_glowmask.png")
    if glow.getbbox():                      # GeckoLib refuses a glow mask with nothing lit in it
        glow.save(gpath)
    elif os.path.exists(gpath):
        os.remove(gpath)
    anims = {}
    for an, a in model["animations"].items():
        bs = {}
        for bone, chans in a["bones"].items():
            bs[bone] = {ch: {("%.2f" % t): (mirror_x(v) if ch == "position" else [-v[0], -v[1], v[2]] if ch == "rotation" else v)
                             for t, v in keys.items()} for ch, keys in chans.items()}
        entry = {"animation_length": a["length"], "bones": bs}
        if a.get("loop"):
            entry["loop"] = True
        elif a.get("hold"):
            entry["loop"] = "hold_on_last_frame"
        anims["animation.%s.%s" % (name, an)] = entry
    write(os.path.join(A, "animations", "block", name + ".animation.json"), {"format_version": "1.8.0", "animations": anims})
    print("%s: %d bones, %d boxes, texture %dx%d" % (name, len(bones), len(data["boxes"]), W, H))


if __name__ == "__main__":
    for seed, (name, model) in enumerate(spec.MODELS.items()):
        build(name, model, 1820 + seed)
