"""The road barricade (one frame across the road, see Gates.java): timber posts and a header with iron caps, a sill, six
layers of planks that come off one by one, splintered stubs where they were, and the board that hangs in an empty frame.
Our own drawing, nothing from vanilla or anyone's pack.

The frame is as wide as the road, so it is made of cells: each block of it shows its slice, picked in the blockstate
(multipart) by "row" (0-2 up, 3 the footing under a low verge), "part" (0 left end, 1 between, 2 the middle one, 3 right
end), "col" (its place in the planks' pattern of four) and "boards" (how many of the six are on, the same in all of it).

Run from the project folder:  python tools/make_barricade.py
Writes  models/block/barricade/*.json, blockstates/night_barricade.json, textures/block/night_barricade.png
"""
import json, os, random, shutil
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "src", "main", "resources", "assets", "nightblock")
MODELS = os.path.join(OUT, "models", "block", "barricade")
T = 64
rng = random.Random(63)
img = Image.new("RGBA", (T, T), (0, 0, 0, 255))
px = img.load()

WOOD, TIMBER, IRON, RAW = (134, 96, 62), (92, 64, 42), (104, 110, 118), (206, 168, 112)


def mul(c, k):
    return tuple(max(0, min(255, int(v * k))) for v in c) + (255,)


def grain(x0, y0, w, h, c, along="x", edge=True):
    n = h if along == "x" else w
    tone = [rng.uniform(0.86, 1.1) for _ in range(n)]
    for y in range(h):
        for x in range(w):
            i, j = (y, x) if along == "x" else (x, y)
            k = tone[i] * rng.uniform(0.95, 1.05)
            if (j * 7 + i * 13) % 29 < 3:
                k *= 0.84
            if edge and i == 0:
                k *= 1.14
            if edge and i == n - 1:
                k *= 0.72
            px[x0 + x, y0 + y] = mul(c, k)


# Eight boards, 32 long and 5 high, each with its own colour, worn ends and two nails at either end.
for b in range(8):
    x0, y0 = (b % 2) * 32, (b // 2) * 5
    c = tuple(v * k for v, k in zip(WOOD, [(1, 1, 1), (.88, .86, .84), (1.1, 1.06, 1), (.96, .98, 1.04), (.8, .8, .8), (1.04, 1, .92), (.92, .9, .94), (1.14, 1.12, 1.08)][b]))
    grain(x0, y0, 32, 5, c)
    for y in range(5):
        for x in (0, 31):
            px[x0 + x, y0 + y] = mul(c, 0.6)
    for x in (3, 28):
        for y in (1, 3):
            px[x0 + x, y0 + y] = mul(IRON, 1.35)
            px[x0 + x, y0 + y + (1 if y == 3 else 0)] = mul(IRON, 1.1 if y == 1 else 0.6)
    k = rng.randrange(9, 22)
    for dx, dy, s in ((0, 2, .5), (1, 2, .6), (0, 1, .75), (1, 3, .75), (-1, 2, .75)):
        px[x0 + k + dx, y0 + dy] = mul(c, s)
grain(0, 20, 64, 8, TIMBER)                       # timber lying down
grain(0, 28, 8, 16, TIMBER, "y")                  # timber standing up
for y in range(8):                                # sawn end
    for x in range(8):
        d = max(abs(x - 3.5), abs(y - 3.5))
        px[8 + x, 28 + y] = mul(TIMBER, 1.35 if int(d) % 2 else 1.05)
grain(8, 36, 8, 8, RAW)                           # fresh splinters
for y in range(16):                               # iron
    for x in range(16):
        k = rng.uniform(0.86, 1.06) * (1.25 if y == 0 or x == 0 else 0.7 if y == 15 or x == 15 else 1)
        px[16 + x, 28 + y] = mul(IRON if rng.random() > 0.08 else (122, 82, 56), k)
grain(48, 28, 16, 16, TIMBER)                     # the footing: stacked timbers
for x in range(16):
    for y in (0, 5, 10, 15):
        px[48 + x, 28 + y] = mul(TIMBER, 0.45)
# The board in an empty frame: a hammer, a plank and an emerald.
grain(32, 28, 16, 10, (214, 190, 146))
for x in range(16):
    for y in range(10):
        if x in (0, 15) or y in (0, 9):
            px[32 + x, 28 + y] = mul(TIMBER, 0.9)
ART = ["................",
       "................",
       "..hhhh.....g....",
       "..hhhh....glg...",
       "...ww..+.gllgg..",
       "...ww.+++glggg..",
       "...ww..+..ggd...",
       "...ww......d....",
       "................",
       "................"]
INK = {"h": (70, 74, 82), "w": (112, 70, 38), "+": (60, 44, 34), "g": (30, 176, 84), "l": (150, 244, 178), "d": (14, 112, 54)}
for y, row in enumerate(ART):
    for x, ch in enumerate(row):
        if ch in INK:
            px[32 + x, 28 + y] = INK[ch] + (255,)

LAY, UP, END, RAWP, IRONP, FOOT, SIGN = (0, 20, 64, 8), (0, 28, 8, 16), (8, 28, 8, 8), (8, 36, 8, 8), (16, 28, 16, 16), (48, 28, 16, 16), (32, 28, 16, 10)


def uv(r, w, h, du=0):
    w, h = min(max(w, 0.5), r[2]), min(max(h, 0.5), r[3])
    u0 = r[0] + min(du, r[2] - w)
    return [round(v * 16 / T, 4) for v in (u0, r[1], u0 + w, r[1] + h)]


def box(lo, hi, tex, ends=None, rot=None, du=0, skip=(), over=None):
    """A box: tex on every side (stretched nowhere, cut from the region's corner); ends: the texture of its two x ends."""
    w, h, d = (hi[i] - lo[i] for i in range(3))
    size = {"north": (w, h), "south": (w, h), "up": (w, d), "down": (w, d), "east": (d, h), "west": (d, h)}
    faces = {}
    for f, (a, b) in size.items():
        if f in skip:
            continue
        r = (over or {}).get(f) or (ends if ends and f in ("east", "west") else tex)
        faces[f] = {"uv": uv(r, a, b, du if r is tex else 0), "texture": "#t"}
    e = {"from": [round(v, 3) for v in lo], "to": [round(v, 3) for v in hi], "faces": faces}
    if rot:
        e["rotation"] = {"origin": rot[0], "axis": rot[1], "angle": rot[2]}
    return e


parts = []


def model(name, els, **when):
    with open(os.path.join(MODELS, name + ".json"), "w", encoding="utf-8", newline="\n") as f:
        json.dump({"credit": "Nightblock - made with tools/make_barricade.py", "ambientocclusion": False,
                   "textures": {"t": "nightblock:block/night_barricade", "particle": "nightblock:block/night_barricade"},
                   "elements": els}, f, separators=(",", ":"))
    show(name, **when)


def show(name, **when):
    when = {k: "|".join(str(x) for x in v) if isinstance(v, (list, tuple, range)) else str(v) for k, v in when.items()}
    for axis in "xz":
        ap = {"model": "nightblock:block/barricade/" + name}
        if axis == "z":
            ap["y"] = 90
        parts.append({"when": dict(when, axis=axis), "apply": ap})


shutil.rmtree(MODELS, ignore_errors=True)
os.makedirs(MODELS)
SIDES = ("north", "south", "up", "down")

# ---- what always stands
model("sill", [box((0, 0, 4), (16, 2, 12), LAY, skip=("east", "west"))], row=0)
model("header", [box((0, 2, 5.5), (16, 8, 10.5), LAY, skip=("east", "west"))], row=2)
model("spike", [box((6, 8, 6), (10, 9, 10), IRONP), box((7, 9, 7), (9, 12, 9), IRONP), box((7.5, 12, 7.5), (8.5, 14, 8.5), IRONP)], row=2, part=[1, 2])
model("footing", [box((0, 0, 3), (16, 16, 13), FOOT)], row=3)
for side, x, p in (("left", 2, 0), ("right", 8, 3)):
    cx = x + 3
    model("post_%s_0" % side, [
        box((x, 0, 5), (x + 6, 16, 11), UP, skip=("up",)),
        box((x - .5, 3, 4.5), (x + 6.5, 6, 11.5), IRONP),
        box((cx - 1.5, -1, 4), (cx + 1.5, 21, 7), UP, rot=([cx, 21, 5.5], "x", 22.5)),
        box((cx - 1.5, -1, 9), (cx + 1.5, 21, 12), UP, rot=([cx, 21, 10.5], "x", -22.5))], row=0, part=p)
    model("post_%s_1" % side, [box((x, 0, 5), (x + 6, 16, 11), UP, skip=("up", "down")), box((x - .5, 8, 4.5), (x + 6.5, 10, 11.5), IRONP)], row=1, part=p)
    model("post_%s_2" % side, [
        box((x, 0, 5), (x + 6, 11, 11), UP, skip=("down",)),
        box((x - .5, 3, 4.5), (x + 6.5, 7, 11.5), IRONP),
        box((x - .7, 11, 4.3), (x + 6.7, 12.5, 11.7), IRONP),
        box((x + 1, 12.5, 6), (x + 5, 14.5, 10), IRONP), box((x + 2, 14.5, 7), (x + 4, 18, 9), IRONP),
        box((x + 2.5, 18, 7.5), (x + 3.5, 20.5, 8.5), IRONP)], row=2, part=p)

# ---- the planks: (row, y, face of the frame, how many boards must be on for it to be there); the last come off first
PLANKS = [(0, 2.6, "north", 1), (0, 7.8, "south", 2), (0, 13.0, "north", 4), (1, 2.4, "south", 3), (1, 8.2, "north", 5)]
N = 6
for k, (row, y, face, need) in enumerate(PLANKS):
    nudge = [(rng.uniform(-.45, .45), rng.uniform(0, .5)) for _ in range(2)]
    for col in range(4):
        board, half = ((col + k) // 2) % 2, (col + k) % 2
        dy, dz = nudge[board]
        v = (k * 2 + board) % 8
        tex = ((v % 2) * 32 + half * 16, (v // 2) * 5, 16, 5)
        z0, z1 = (3.4 - dz, 5) if face == "north" else (11, 12.6 + dz)
        # North faces are read right to left, so their half of the board is the other one.
        other = ((v % 2) * 32 + (1 - half) * 16, (v // 2) * 5, 16, 5)
        els = [box((0, y + dy, z0), (16, y + dy + 4.6, z1), tex, ends=END, over={"north": other})]
        if half:   # an iron strap over the joint with the next board
            a, b = (2.5, 5.2) if face == "north" else (10.8, 13.5)
            model("strap_%d_%d" % (k + 1, col), [box((14.4, y - .8, a), (17.6, y + 5.4, b), IRONP)], row=row, col=col, part=[0, 1, 2], boards=range(need, N + 1))
        model("plank_%d_%d" % (k + 1, col), els, row=row, col=col, boards=range(need, N + 1))
    for side, p in (("left", 0), ("right", 3)):
        dy, dz = nudge[k % 2]
        z0, z1 = (3.4 - dz, 5) if face == "north" else (11, 12.6 + dz)
        long, tex = 9 + rng.uniform(0, 2.5), (((k * 2) % 2) * 32, ((k * 2) % 8 // 2) * 5, 16, 5)
        els = []
        for i, (lo, hi, more) in enumerate(((0, 1.5, 1.2), (1.5, 3.2, 3.6), (3.2, 4.6, .2))):
            a, b = 0, long + more
            c = b + 1.4
            if side == "right":
                a, b, c = 16 - b, 16, 16 - c
            els.append(box((a, y + dy + lo, z0), (b, y + dy + hi, z1), tex))
            els.append(box((min(b, c) if side == "left" else c, y + dy + lo + .3, z0 + .4), (max(b, c) if side == "left" else a, y + dy + hi - .3, z1 - .4), RAWP))
        model("stub_%d_%s" % (k + 1, side), els, row=row, part=p, boards=range(0, need))
# The braces slung across the front, one way and then the other.
for col, angle, z in ((1, 22.5, 1.6), (3, -22.5, 1.3)):
    lay = (0, 15, 32, 5)
    els = [box((-14, 13.8, z), (8, 18.4, z + 1.6), lay, ends=END, rot=([8, 16, 8], "z", angle), skip=("east",)),
           box((8, 13.8, z), (30, 18.4, z + 1.6), (32, 15, 32, 5), ends=END, rot=([8, 16, 8], "z", angle), skip=("west",))]
    model("brace_%d" % col, els, row=0, col=col, part=[1, 2], boards=N)

# ---- the empty frame
sign = [box((1, -10, 7.2), (15, -1, 8.8), LAY, over={"north": SIGN, "south": SIGN}),
        box((3, -1, 7.6), (3.8, 2, 8.4), IRONP), box((12.2, -1, 7.6), (13, 2, 8.4), IRONP)]
for f in ("north", "south"):
    sign[0]["faces"][f]["uv"] = [8, 7, 12, 9.5]
model("sign", sign, row=2, part=2, boards=0)
model("debris", [box((-6, .1, -1), (13, 1.6, 3.6), (0, 0, 32, 5), ends=RAWP, rot=([8, 1, 2], "y", 22.5)),
                 box((4, .1, 13.4), (22, 1.7, 18), (32, 5, 32, 5), ends=RAWP, rot=([8, 1, 15], "y", -22.5))], row=0, part=2, boards=0)
model("dangling", [box((9, -11, 3.6), (13.4, 7, 5.3), UP, over={"down": RAWP}, rot=([11.2, 5, 4.4], "z", -22.5)),
                   box((10.6, 4.4, 3), (11.8, 5.6, 3.7), IRONP)], row=2, part=3, boards=0)

img.save(os.path.join(OUT, "textures", "block", "night_barricade.png"))
with open(os.path.join(OUT, "blockstates", "night_barricade.json"), "w", encoding="utf-8", newline="\n") as f:
    json.dump({"multipart": parts}, f, indent=1)
print(len(os.listdir(MODELS)), "models,", len(parts), "blockstate parts")
