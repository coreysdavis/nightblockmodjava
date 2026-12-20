"""Night traps (0.59.0; Gnasher and Rime redesigned in 0.60.0): GeckoLib models, animations, textures, glow masks and item icons.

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


# ---------------------------------------------------------------- 0.60.0 redesigns (art as inspiration only)

def write(name, geo_bones, animations, img, glow, ico):
    with open(A + f"geo/{name}.geo.json", "w", newline="\n") as f:
        json.dump({"format_version": "1.12.0", "minecraft:geometry": [{
            "description": {"identifier": "geometry.nightblock." + name, "texture_width": W, "texture_height": H,
                            "visible_bounds_width": 2, "visible_bounds_height": 2, "visible_bounds_offset": [0, 0.5, 0]},
            "bones": geo_bones}]}, f, indent=1)
    with open(A + f"animations/{name}.animation.json", "w", newline="\n") as f:
        json.dump({"format_version": "1.8.0", "geckolib_format_version": 2, "animations": animations}, f, indent=1)
    img.save(A + f"textures/entity/{name}.png")
    glow.save(A + f"textures/entity/{name}_glowmask.png")
    ico.save(A + f"textures/item/{name}.png")


def lamp_anims(extra_armed, extra_fire, extra_rearm):
    armed = {"lamp": {"scale": keys([(0, [1, 1, 1]), (1.0, [1.3, 1.8, 1.3]), (2.0, [1, 1, 1])])}}
    fire = {"lamp": {"scale": keys([(0, [1, 1, 1]), (0.05, [0, 0, 0]), (1.5, [0, 0, 0])])}}
    rearm = {"lamp": {"scale": keys([(0, [0, 0, 0]), (0.3, [1.6, 1.6, 1.6]), (0.5, [1, 1, 1])])}}
    armed.update(extra_armed); fire.update(extra_fire); rearm.update(extra_rearm)
    return {"armed": {"loop": True, "animation_length": 2.0, "bones": armed},
            "fire": {"loop": "hold_on_last_frame", "animation_length": 1.5, "bones": fire},
            "rearm": {"animation_length": 0.5, "bones": rearm}}


def gnasher():
    """A jaw trap: an open iron frame (the floor shows through) of two toothed halves either side of a hinge bar with
    a trigger pad. When it goes off both halves fold up about the bar and snap shut; then they spring back open."""
    name = "gnasher_plate"
    base = [cube([-1, 0, -4], [2, 1, 8], [0, 0]),
            cube([-1.5, 0, -7], [3, 2, 3], [28, 0]), cube([-1.5, 0, 4], [3, 2, 3], [28, 0]),
            cube([-2, 0.5, -2], [4, 2, 4], [28, 5])]
    lamp = [cube([-1, 2.5, -1], [2, 1, 2], [44, 0])]

    def jaw(side):   # side -1: the left half (x < 0), 1: the right half
        def X(x0, w):
            return x0 if side < 0 else -x0 - w
        cubes = [cube([X(-7, 2), 0, -7], [2, 2, 14], [0, 20]),
                 cube([X(-5, 3), 0, -7], [3, 2, 2], [32, 20]), cube([X(-5, 3), 0, 5], [3, 2, 2], [32, 20])]
        cubes += [cube([X(-7, 1), 2, z], [1, 2, 1], [44, 20]) for z in (-6, -3.5, -1, 1.5, 4)]
        cubes += [cube([X(x, 1), 2, z], [1, 2, 1], [44, 20]) for x in (-5, -3) for z in (-7, 6)]
        return {"name": "jaw_l" if side < 0 else "jaw_r", "parent": "root", "pivot": [side * 1.5, 0.5, 0], "cubes": cubes}

    bones = [{"name": "root", "pivot": [0, 0, 0]},
             {"name": "base", "parent": "root", "pivot": [0, 0, 0], "cubes": base},
             {"name": "lamp", "parent": "root", "pivot": [0, 3, 0], "cubes": lamp},
             jaw(-1), jaw(1)]
    shut = 84

    def jaws(frames):
        return {"jaw_l": {"rotation": keys([(t, [0, 0, a]) for t, a in frames])},
                "jaw_r": {"rotation": keys([(t, [0, 0, -a]) for t, a in frames])}}
    anims = lamp_anims(jaws([(0, 0), (2.0, 0)]),
                       jaws([(0, 0), (0.05, shut + 6), (0.1, shut), (0.9, shut), (1.2, -6), (1.35, 0), (1.5, 0)]),
                       jaws([(0, 0), (0.1, 8), (0.22, 0), (0.5, 0)]))

    rnd = random.Random(name)
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    iron = (88, 86, 92)
    fill(img, (0, 0, 28, 13), (70, 68, 74), rnd, 10)                 # hinge bar
    fill(img, (28, 0, 40, 5), (176, 176, 182), rnd, 8)               # hinge blocks, pale steel
    fill(img, (28, 5, 44, 11), (46, 44, 50), rnd, 6)                 # trigger pad
    for y in range(0, 3):                                             # lamp
        for x in range(44, 52):
            c = (255, 48 + rnd.randint(0, 20), 34, 255)
            img.putpixel((x, y), c); glow.putpixel((x, y), c)
    for box in ((0, 20, 32, 36), (32, 20, 44, 24)):                   # jaws: mottled weathered iron
        fill(img, box, iron, rnd, 18)
        x0, y0, x1, y1 = box
        for _ in range((x1 - x0) * (y1 - y0) // 6):
            img.putpixel((rnd.randrange(x0, x1), rnd.randrange(y0, y1)), jitter((58, 56, 62), rnd, 8))
    fill(img, (44, 20, 48, 23), (196, 196, 204), rnd, 8)             # teeth
    for x in range(44, 48):
        img.putpixel((x, 21), jitter((128, 30, 26), rnd, 10))        # old blood on the points

    ico = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    edge = (36, 34, 40, 255)
    for y in range(5, 15):
        for x in range(1, 15):
            if x in (1, 2, 13, 14) or y in (5, 6, 13, 14):
                ico.putpixel((x, y), edge if (x in (1, 14) or y in (5, 14)) else jitter(iron, rnd, 14))
    for x in (1, 4, 7, 10, 13):
        ico.putpixel((x if x < 14 else 13, 4), (214, 214, 222, 255))
        ico.putpixel((x if x < 14 else 13, 3), (150, 34, 28, 255))
    for y in range(7, 13):
        ico.putpixel((7, y), (70, 68, 74, 255)); ico.putpixel((8, y), (70, 68, 74, 255))
    for x in range(6, 10):
        for y in (8, 9, 10):
            ico.putpixel((x, y), (46, 44, 50, 255))
    ico.putpixel((7, 9), (255, 60, 40, 255)); ico.putpixel((8, 9), (255, 60, 40, 255))
    for y in (5, 6, 13, 14):
        ico.putpixel((7, y), (176, 176, 182, 255)); ico.putpixel((8, y), (176, 176, 182, 255))
    write(name, bones, anims, img, glow, ico)


def rime():
    """A slate plate with a pale ice-steel rim and corner caps, eight collars and a snowflake lamp in the middle.
    When it goes off, tall thin ice needles shoot up out of the collars."""
    name = "rime_plate"
    grid = [(x, z) for x in (-3.5, 0, 3.5) for z in (-3.5, 0, 3.5) if (x, z) != (0, 0)]
    heights = [10, 8, 9, 7, 10, 9, 8, 10]
    base = [cube([-7, 0, -7], [14, 1, 14], [0, 0]),
            cube([-7, 1, -7], [14, 1, 1], [0, 16]), cube([-7, 1, 6], [14, 1, 1], [0, 16]),
            cube([-7, 1, -6], [1, 1, 12], [0, 18]), cube([6, 1, -6], [1, 1, 12], [0, 18])]
    base += [cube([x, 1, z], [2, 2, 2], [30, 16]) for x in (-7, 5) for z in (-7, 5)]
    base += [cube([x - 1.5, 1, z - 1.5], [3, 1, 3], [38, 16]) for x, z in grid]
    lamp = [cube([-1.5, 1, -1.5], [3, 1, 3], [26, 20])]
    blades = []
    for (x, z), h in zip(grid, heights):
        blades.append(cube([x - 1, 1, z - 1], [2, 3, 2], [50, 16]))
        blades.append(cube([x - 0.5, 4, z - 0.5], [1, h, 1], [56, 0]))
    bones = [{"name": "root", "pivot": [0, 0, 0]},
             {"name": "base", "parent": "root", "pivot": [0, 0, 0], "cubes": base},
             {"name": "lamp", "parent": "root", "pivot": [0, 1.5, 0], "cubes": lamp},
             {"name": "blades", "parent": "root", "pivot": [0, 1, 0], "cubes": blades}]
    down = [0, -14, 0]
    anims = lamp_anims({"blades": {"position": keys([(0, down), (2.0, down)])}},
                       {"blades": {"position": keys([(0, down), (0.06, [0, 1, 0]), (0.14, [0, 0, 0]), (0.9, [0, 0, 0]), (1.5, down)])}},
                       {"blades": {"position": keys([(0, down), (0.5, down)])}})

    rnd = random.Random(name)
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    slate, trim, pale = (58, 72, 86), (128, 184, 198), (196, 232, 238)
    fill(img, (0, 0, 56, 15), slate, rnd, 5)
    for i in range(14):                      # faint tile seams on the top face
        for j in range(14):
            if i % 5 == 2 or j % 5 == 2:
                img.putpixel((14 + i, j), jitter((48, 60, 72), rnd, 3))
    for cx, cz in ((3, 9), (10, 3), (9, 10), (4, 4)):   # frost dot patterns on a few tiles
        for dx, dz in ((0, 0), (1, 1), (2, 0), (0, 2), (2, 2)):
            img.putpixel((14 + cx + dx - 1, cz + dz - 1), (150, 228, 246, 255))
    fill(img, (0, 16, 30, 18), trim, rnd, 6)
    fill(img, (0, 18, 26, 31), trim, rnd, 6)
    fill(img, (30, 16, 38, 20), pale, rnd, 6)
    fill(img, (38, 16, 50, 20), (150, 196, 208), rnd, 6)
    for x in range(41, 44):                  # the collar's top shows a dark socket
        img.putpixel((x, 17), (30, 40, 50, 255))
    for x in range(26, 38):                  # the snowflake lamp
        for y in range(20, 24):
            img.putpixel((x, y), (120, 210, 250, 255))
    flake = [(1, 0), (1, 1), (1, 2), (0, 1), (2, 1)]
    for dx, dy in flake:
        img.putpixel((29 + dx, 20 + dy), (250, 254, 255, 255))
    for x in range(26, 38):
        for y in range(20, 24):
            glow.putpixel((x, y), img.getpixel((x, y)))
    for y in range(16, 21):                  # needle shafts, then the needles fading to white at the tip
        for x in range(50, 58):
            img.putpixel((x, y), jitter((120, 196, 230), rnd, 10))
    for y in range(0, 11):
        for x in range(56, 60):
            t = 1 - y / 10
            img.putpixel((x, y), (int(110 + 140 * t), int(200 + 50 * t), 245, 255))

    ico = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(8, 15):
        for x in range(1, 15):
            border = x in (1, 14) or y in (8, 14)
            ico.putpixel((x, y), (*trim, 255) if border else jitter(slate, rnd, 4))
    for x, y in ((1, 8), (14, 8), (1, 14), (14, 14)):
        ico.putpixel((x, y), (*pale, 255))
    for x, top in ((3, 2), (6, 4), (9, 1), (12, 3), (4, 6), (11, 6)):
        for y in range(top, 12):
            ico.putpixel((x, y), (235, 250, 255, 255) if y - top < 2 else (130, 210, 240, 255))
    ico.putpixel((7, 11), (250, 254, 255, 255)); ico.putpixel((8, 11), (120, 210, 250, 255))
    write(name, bones, anims, img, glow, ico)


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
    gnasher()
    rime()
    print("traps written:", ", ".join(KINDS))
