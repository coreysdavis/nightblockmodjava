"""Night traps (0.59.0): GeckoLib models, animations, textures, glow masks and item icons.

Run from the repo root:  python tools/make_traps.py
Every trap is one iron plate (bone "base") with a lamp (bone "lamp", glows) and the moving part (bone "blades").
While set, the blades sit sunk in the plate (only their tips show) and the lamp pulses; "fire" shoots them up,
holds, sinks them back and leaves the lamp dark; "rearm" pops the lamp back on with a little twitch.
"""
import json, os, random
from PIL import Image

A = 'src/main/resources/assets/nightblock/'
W = H = 64


def cube(origin, size, uv, rot=None, pivot=None):
    c = {"origin": origin, "size": size, "uv": uv}
    if rot:
        c["rotation"] = rot
        c["pivot"] = pivot
    return c


BASE = [cube([-7, 0, -7], [14, 1, 14], [0, 0])] + [cube([x, 1, z], [2, 1, 2], [0, 16]) for x in (-7, 5) for z in (-7, 5)]
LAMP = [cube([-1, 1, 4], [2, 1, 2], [8, 16])]

# kind: (blades cubes, extra base cubes, rise in pixels, how far it sinks while set, lamp colour, slit cells on the top face)
SPIKES = [(x, z) for x in (-5, -1, 3) for z in (-5, -1, 3)]
KINDS = {
    "gnasher_plate": dict(
        blades=[cube([x, 1, z], [2, 5, 2], [16, 16]) for x, z in SPIKES] + [cube([x + 0.5, 6, z + 0.5], [1, 2, 1], [24, 16]) for x, z in SPIKES],
        extra=[], sink=6, lamp=(255, 50, 36),
        slits=[(x + 7 + i, z + 7 + j) for x, z in SPIKES for i in (0, 1) for j in (0, 1)]),
    "rime_plate": dict(
        blades=[cube([-1, 1, -1], [2, 7, 2], [16, 16])]
               + [cube([dx - 1, 1, dz - 1], [2, 5, 2], [24, 16], rot=[rx, 0, rz], pivot=[dx, 1, dz])
                  for dx, dz, rx, rz in ((3, 0, 0, -22), (-3, 0, 0, 22), (0, 3, 22, 0), (0, -3, -22, 0))],
        extra=[], sink=7, lamp=(110, 215, 255),
        slits=[(7 + i, 7 + j) for i in (-1, 0) for j in (-1, 0)] + [(7 + dx + i, 7 + dz + j) for dx, dz in ((3, 0), (-3, 0), (0, 3), (0, -3)) for i in (-1, 0) for j in (-1, 0)]),
    "arc_plate": dict(
        blades=[cube([-5, 1, -1], [1, 8, 1], [16, 16]), cube([4, 1, -1], [1, 8, 1], [16, 16]),
                cube([-6, 9, -2], [3, 1, 3], [20, 16]), cube([3, 9, -2], [3, 1, 3], [20, 16])],
        extra=[cube([-2, 1, -2], [4, 2, 4], [32, 16])], sink=8, lamp=(255, 240, 110),
        slits=[(2, 6), (11, 6), (1, 5), (3, 5), (1, 7), (3, 7), (10, 5), (12, 5), (10, 7), (12, 7)]),
    "cinder_plate": dict(
        blades=[cube([x, 1, -1], [2, 3, 2], [16, 16]) for x in (-4, -1, 2)],
        extra=[], sink=2, lamp=(255, 130, 24),
        slits=[(x + 7 + i, 6 + j) for x in (-4, -1, 2) for i in (0, 1) for j in (0, 1)]),
}


def geo(name, k):
    bones = [
        {"name": "root", "pivot": [0, 0, 0]},
        {"name": "base", "parent": "root", "pivot": [0, 0, 0], "cubes": BASE + k["extra"]},
        {"name": "lamp", "parent": "root", "pivot": [0, 1.5, 5], "cubes": LAMP},
        {"name": "blades", "parent": "root", "pivot": [0, 1, 0], "cubes": k["blades"]},
    ]
    return {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.nightblock." + name, "texture_width": W, "texture_height": H,
                        "visible_bounds_width": 2, "visible_bounds_height": 2, "visible_bounds_offset": [0, 0.5, 0]},
        "bones": bones}]}


def keys(d):
    return {f"{t:.2f}": {"vector": v} for t, v in d}


def anims(name, k):
    s = k["sink"]
    down = [0, -s, 0]
    blades_fire = {"position": keys([(0, down), (0.06, [0, 1, 0]), (0.15, [0, 0, 0]), (0.9, [0, 0, 0]), (1.5, down)])}
    if name == "rime_plate":
        blades_fire["scale"] = keys([(0, [1, 1, 1]), (0.1, [1.25, 1.25, 1.25]), (0.25, [1, 1, 1])])
    if name == "arc_plate":
        blades_fire["rotation"] = keys([(t, [0, (12 if i % 2 else -12) if t < 0.8 else 0, 0]) for i, t in enumerate([0.1, 0.2, 0.3, 0.4, 0.5, 0.6, 0.7, 0.8])])
    if name == "cinder_plate":
        blades_fire["position"] = keys([(0, down), (0.06, [0, 1, 0]), (0.12, [0, 0, 0]), (0.2, [0, 0.5, 0]), (0.28, [0, 0, 0]),
                                        (0.36, [0, 0.5, 0]), (0.44, [0, 0, 0]), (1.0, [0, 0, 0]), (1.5, down)])
    return {"format_version": "1.8.0", "geckolib_format_version": 2, "animations": {
        "armed": {"loop": True, "animation_length": 2.0, "bones": {
            "blades": {"position": keys([(0, down), (2.0, down)])},
            "lamp": {"scale": keys([(0, [1, 1, 1]), (1.0, [1.3, 1.8, 1.3]), (2.0, [1, 1, 1])])}}},
        "fire": {"loop": "hold_on_last_frame", "animation_length": 1.5, "bones": {
            "blades": blades_fire,
            "lamp": {"scale": keys([(0, [1, 1, 1]), (0.05, [0, 0, 0]), (1.5, [0, 0, 0])])}}},
        "rearm": {"animation_length": 0.5, "bones": {
            "blades": {"position": keys([(0, down), (0.12, [0, -s + 1, 0]), (0.25, down), (0.5, down)])},
            "lamp": {"scale": keys([(0, [0, 0, 0]), (0.3, [1.6, 1.6, 1.6]), (0.5, [1, 1, 1])])}}},
    }}


def jitter(c, rnd, n=8):
    return tuple(max(0, min(255, v + rnd.randint(-n, n))) for v in c) + (255,)


def fill(img, box, col, rnd, n=8):
    x0, y0, x1, y1 = box
    for y in range(y0, y1):
        for x in range(x0, x1):
            img.putpixel((x, y), jitter(col, rnd, n))


def texture(name, k):
    rnd = random.Random(name)
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    iron, rim, rust, hole = (60, 58, 66), (92, 90, 100), (110, 52, 30), (16, 14, 18)
    if name == "rime_plate":
        iron, rim = (66, 74, 86), (120, 140, 160)
    # plate: all faces iron with rust flecks, top face gets a lighter rim and the slits the blades come up through
    fill(img, (0, 0, 56, 15), iron, rnd)
    for _ in range(40):
        x, y = rnd.randrange(0, 56), rnd.randrange(0, 15)
        img.putpixel((x, y), jitter(rust, rnd, 12))
    for i in range(14):
        for (x, y) in ((14 + i, 0), (14 + i, 13), (14, i), (27, i)):
            img.putpixel((x, y), jitter(rim, rnd, 6))
    for (x, z) in k["slits"]:
        img.putpixel((14 + x, z), (hole[0], hole[1], hole[2], 255))
    if name == "cinder_plate":   # a scorched grate round the vents
        for x in range(2, 12):
            for z in (4, 9):
                img.putpixel((14 + x, z), jitter((30, 26, 24), rnd, 4))
    fill(img, (0, 16, 8, 19), (130, 128, 138), rnd, 6)   # corner bolts
    lc = k["lamp"]
    for y in range(16, 19):
        for x in range(8, 16):
            c = tuple(min(255, int(v * (0.85 + 0.15 * rnd.random()))) for v in lc) + (255,)
            img.putpixel((x, y), c)
            glow.putpixel((x, y), c)
    # blades
    if name == "gnasher_plate":
        fill(img, (16, 16, 24, 23), (165, 165, 176), rnd, 10)
        for x in range(16, 24):
            img.putpixel((x, 18), jitter((120, 30, 26), rnd, 10))   # old blood near the top of each shaft
        fill(img, (24, 16, 28, 19), (210, 210, 220), rnd, 6)
        img.putpixel((25, 16), (140, 24, 20, 255))
    elif name == "rime_plate":
        fill(img, (16, 16, 24, 25), (170, 220, 242), rnd, 14)
        fill(img, (24, 16, 32, 23), (140, 200, 232), rnd, 14)
        for _ in range(10):
            img.putpixel((rnd.randrange(16, 32), rnd.randrange(16, 25)), (235, 250, 255, 255))
    elif name == "arc_plate":
        fill(img, (16, 16, 20, 25), (196, 112, 60), rnd, 10)
        fill(img, (20, 16, 32, 20), (214, 214, 226), rnd, 6)
        fill(img, (32, 16, 48, 22), (184, 100, 52), rnd, 8)
        for x in range(32, 48, 2):
            for y in range(20, 22):
                img.putpixel((x, y), jitter((90, 46, 22), rnd, 6))
    elif name == "cinder_plate":
        fill(img, (16, 16, 24, 21), (44, 40, 42), rnd, 6)
        for x in range(18, 20):       # the hot mouth on top of each vent
            for y in range(16, 18):
                img.putpixel((x, y), jitter((255, 120, 20), rnd, 10))
                glow.putpixel((x, y), img.getpixel((x, y)))
    os.makedirs(A + "textures/entity", exist_ok=True)
    img.save(A + f"textures/entity/{name}.png")
    glow.save(A + f"textures/entity/{name}_glowmask.png")


def icon(name, k):
    """16x16 item icon: the plate seen from above, three-quarter tilt, with its blades showing and the lamp lit."""
    rnd = random.Random(name + "icon")
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    iron, rim = (60, 58, 66), (100, 98, 108)
    if name == "rime_plate":
        iron, rim = (66, 74, 86), (130, 150, 170)
    edge = tuple(int(v * 0.45) for v in iron) + (255,)
    for y in range(6, 15):
        for x in range(1, 15):
            border = y in (6, 14) or x in (1, 14)
            img.putpixel((x, y), edge if border else jitter(rim if y == 7 else iron, rnd, 6))
    for x in range(2, 14):
        img.putpixel((x, 13), jitter((40, 38, 44), rnd, 4))   # front lip in shade
    lc = k["lamp"] + (255,)
    img.putpixel((7, 12), lc)
    img.putpixel((8, 12), lc)
    if name == "gnasher_plate":
        for x, top in ((3, 3), (7, 1), (11, 3), (5, 5), (9, 5)):
            for y in range(top, 10):
                img.putpixel((x, y), (200, 200, 212, 255) if y > top else (230, 230, 240, 255))
            img.putpixel((x, top + 2), (130, 26, 22, 255))
    elif name == "rime_plate":
        for x, top, w in ((7, 1, 2), (4, 4, 1), (11, 4, 1)):
            for y in range(top, 10):
                for i in range(w):
                    img.putpixel((x + i, y), (180, 230, 250, 255) if (x + y + i) % 3 else (235, 250, 255, 255))
    elif name == "arc_plate":
        for x in (3, 12):
            for y in range(2, 10):
                img.putpixel((x, y), (200, 116, 62, 255))
            for i in (-1, 0, 1):
                img.putpixel((x + i, 1), (220, 220, 232, 255))
        for x, y in ((5, 3), (6, 4), (7, 3), (8, 4), (9, 3), (10, 4)):
            img.putpixel((x, y), (255, 245, 140, 255))
        for x in range(6, 10):
            for y in range(8, 11):
                img.putpixel((x, y), (184, 100, 52, 255) if x % 2 else (100, 50, 24, 255))
    elif name == "cinder_plate":
        for x in (3, 7, 11):
            for y in range(7, 10):
                img.putpixel((x, y), (44, 40, 42, 255))
                img.putpixel((x + 1, y), (44, 40, 42, 255))
            img.putpixel((x, 6), (255, 130, 24, 255))
            img.putpixel((x + 1, 6), (255, 200, 60, 255))
            img.putpixel((x, 4), (255, 150, 30, 200))
            img.putpixel((x + 1, 2), (255, 90, 20, 160))
    img.save(A + f"textures/item/{name}.png")


if __name__ == "__main__":
    os.makedirs(A + "geo", exist_ok=True)
    os.makedirs(A + "animations", exist_ok=True)
    for name, k in KINDS.items():
        with open(A + f"geo/{name}.geo.json", "w", newline="\n") as f:
            json.dump(geo(name, k), f, indent=1)
        with open(A + f"animations/{name}.animation.json", "w", newline="\n") as f:
            json.dump(anims(name, k), f, indent=1)
        texture(name, k)
        icon(name, k)
    print("traps written:", ", ".join(KINDS))
