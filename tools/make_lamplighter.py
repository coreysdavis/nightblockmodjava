"""Paints the Lamplighter (0.161.0), what is left of the lights he puts out, and a flare's glow. All our own.
Run from the project folder:  python tools/make_lamplighter.py      UV layout: LamplighterModel.java (128x128).
"""
import json, math, os, random
from PIL import Image

A = "src/main/resources/assets/nightblock/"
OUT = A + "textures/entity/"
rng = random.Random(161)
img = Image.new("RGBA", (128, 128)); px = img.load()
lit = Image.new("RGBA", (128, 128)); lt = lit.load()
eye = Image.new("RGBA", (128, 128)); ey = eye.load()
COAT, SEAM, IRON, EDGE, SKIN, GLASS = (30, 31, 40), (16, 17, 24), (44, 50, 52), (92, 98, 94), (190, 182, 168), (22, 26, 34)
BRASS, WOOD = (150, 112, 52), (70, 48, 34)


def faces(u, v, w, h, d):
    return {"top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d), "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
            "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h)}


def box(u, v, w, h, d, paint, noise=.05):
    for n, (x0, y0, fw, fh) in faces(u, v, w, h, d).items():
        for y in range(fh):
            for x in range(fw):
                c = paint(n, x, y, fw, fh)
                if c:
                    k = {"top": 1.12, "bottom": 0.7}.get(n, 1) + rng.uniform(-noise, noise)
                    px[x0 + x, y0 + y] = tuple(max(0, min(255, int(q * k))) for q in c) + (255,)


# The pane in front: a face pressed against the glass, the mouth as wide as it goes. The other panes: the back of a head.
FACE = ("..sss..",
        ".sssss.",
        ".#s.s#.",
        "s##s##s",
        ".sssss.",
        ".s###s.",
        "..###..",
        "..###..")


def pane(n, x, y, w, h):
    if n in ("top", "bottom"): return IRON
    if x in (0, w - 1) and n != "front": return EDGE if y % 3 else IRON
    if n == "front":
        c = FACE[y][x]
        return SKIN if c == "s" else (6, 5, 8) if c == "#" else GLASS
    return tuple(int(q * 0.55) for q in SKIN) if 1 < x < w - 2 and 1 < y < h - 2 else GLASS


box(0, 0, 7, 8, 7, pane, .03)
for n, (x0, y0, w, h) in faces(0, 0, 7, 8, 7).items():
    if n in ("top", "bottom"): continue
    for y in range(h):
        for x in range(w):
            d = math.hypot(x - 3, y - 4) / 5
            fire = (255, int(224 - 90 * d), int(120 - 90 * d), 255)
            if n == "front":
                c = FACE[y][x]
                lt[x0 + x, y0 + y] = (30, 8, 4, 255) if c == "#" else (255, 236, 170, 255) if c == "s" else (255, 176, 60, 255)
            elif 0 < x < w - 1: lt[x0 + x, y0 + y] = fire
fx, fy, _, _ = faces(0, 0, 7, 8, 7)["front"]
for x in (1, 5): ey[fx + x, fy + 3] = (150, 170, 190, 255)

box(28, 0, 10, 2, 10, lambda n, x, y, w, h: EDGE if n not in ("top", "bottom") and y == h - 1 or n == "top" and (x in (0, w - 1) or y in (0, h - 1)) else IRON)
box(68, 0, 8, 1, 8, lambda n, x, y, w, h: BRASS if n not in ("top", "bottom") else IRON)
box(100, 0, 5, 3, 5, lambda n, x, y, w, h: (8, 8, 10) if n not in ("top", "bottom") and y == 1 and x % 2 else IRON)
box(120, 0, 2, 2, 2, lambda n, x, y, w, h: BRASS)


def coat(n, x, y, w, h):
    if n == "front":
        if x in (w // 2 - 1, w // 2):                         # it stands open on the ribs of a starved man
            if 5 < y < 15: return SKIN if y % 2 == 0 else (60, 42, 44)
            return SEAM
        if x in (w // 2 - 2, w // 2 + 1): return (48, 50, 62)
        if x == w // 2 + 2 and y % 4 == 2: return BRASS
    if n == "back" and x in (w // 2 - 1, w // 2): return SEAM
    return COAT if (x * 5 + y * 3) % 11 else SEAM


box(0, 16, 8, 19, 5, coat)
box(54, 42, 10, 5, 7, lambda n, x, y, w, h: (48, 50, 62) if n not in ("top", "bottom") and y == h - 1 else (38, 40, 50) if (x + y) % 5 else SEAM)


def skirt(n, x, y, w, h):
    if n in ("top", "bottom"): return SEAM
    if y >= h - 1 - (x * 7 % 4): return None                   # the hem is in rags
    if y > h - 6: return (40, 38, 42) if (x + y) % 3 else (56, 50, 48)     # mud and ash
    return SEAM if x % 4 == 0 else COAT


box(26, 16, 5, 17, 7, skirt)
box(50, 16, 3, 8, 3, lambda n, x, y, w, h: SKIN if (y % 2 or n != "front") else (140, 116, 108))
for u in (62, 74): box(u, 16, 3, 13, 3, lambda n, x, y, w, h: (24, 24, 30) if (x + y) % 4 else (36, 36, 44))
box(86, 16, 3, 16, 3, lambda n, x, y, w, h: COAT if x else SEAM)
box(98, 16, 2, 16, 2, lambda n, x, y, w, h: BRASS if y == 12 and x == 0 else COAT if y < 13 else SKIN)
box(106, 16, 3, 4, 3, lambda n, x, y, w, h: SKIN if (x + y) % 3 else (166, 152, 138))
box(118, 16, 1, 5, 1, lambda n, x, y, w, h: SKIN if y < h - 1 else (20, 16, 18))
box(0, 42, 1, 64, 1, lambda n, x, y, w, h: BRASS if y % 16 == 3 else WOOD)
box(4, 42, 5, 4, 5, lambda n, x, y, w, h: (6, 6, 8) if n == "bottom" else EDGE if n != "top" and y == h - 1 else (58, 62, 62))
box(24, 42, 3, 2, 3, lambda n, x, y, w, h: BRASS)
box(36, 42, 3, 2, 6, lambda n, x, y, w, h: (20, 18, 20))
img.save(OUT + "lamplighter.png"); lit.save(OUT + "lamplighter_lit.png"); eye.save(OUT + "lamplighter_eyes.png")

g = Image.new("RGBA", (64, 64)); q = g.load()
for y in range(64):
    for x in range(64):
        d = math.hypot(x - 31.5, y - 31.5) / 31.5
        k = max(0, 1 - d) ** 2.4
        q[x, y] = (int(255 * k),) * 3 + (255,)
g.save(OUT + "flare_glow.png")

# ---- the lights he leaves behind
B = A + "textures/block/"
CHAR, ASH, SOOT = (34, 30, 30), (92, 88, 86), (58, 52, 52)


def noisy(c, n=8): return tuple(max(0, min(255, v + rng.randint(-n, n))) for v in c) + (255,)


t = Image.new("RGBA", (16, 16)); p = t.load()
for y in range(6, 16):
    for x in (7, 8): p[x, y] = noisy((104, 78, 48) if y > 10 else (70, 54, 40) if y > 8 else CHAR, 6)
p[7, 6] = ASH + (255,)
t.save(B + "snuffed_torch.png")
t = Image.new("RGBA", (16, 16)); p = t.load()              # laid out as the lantern's own model wants it
for y in range(2, 9):
    for x in range(6): p[x, y] = noisy(EDGE if x in (0, 5) or y in (2, 8) else (18, 18, 22), 5)
for y in range(9, 15):
    for x in range(6): p[x, y] = noisy(IRON, 5)
for y in range(0, 2):
    for x in range(1, 5): p[x, y] = noisy(EDGE, 5)
for y in range(1, 12):
    for x in range(11, 14):
        if (x != 12) == (y % 4 in (0, 1)): p[x, y] = noisy(EDGE, 5)
t.save(B + "snuffed_lantern.png")
t = Image.new("RGBA", (16, 16)); p = t.load()
for y in range(16):
    for x in range(16): p[x, y] = noisy(CHAR if (x * 7 + y * 3) % 5 and (x - y) % 7 else SOOT, 6)
for _ in range(9): p[rng.randrange(16), rng.randrange(16)] = ASH + (255,)
t.save(B + "snuffed_block.png")


def write(path, o):
    with open(A + path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(o, f, indent=1); f.write("\n")


N = "nightblock:block/"
for name, parent, key in (("snuffed_torch", "template_torch", "torch"), ("snuffed_wall_torch", "template_torch_wall", "torch"),
                          ("snuffed_lantern", "template_lantern", "lantern"), ("snuffed_lantern_hanging", "template_hanging_lantern", "lantern")):
    write("models/block/" + name + ".json", {"parent": "minecraft:block/" + parent, "render_type": "minecraft:cutout",
                                             "textures": {key: N + ("snuffed_torch" if key == "torch" else "snuffed_lantern")}})
write("models/block/snuffed_block.json", {"parent": "minecraft:block/cube_all", "textures": {"all": N + "snuffed_block"}})
write("models/block/flare_glow.json", {"textures": {"particle": "minecraft:block/redstone_block"}})
write("blockstates/snuffed_torch.json", {"variants": {"": {"model": N + "snuffed_torch"}}})
write("blockstates/snuffed_block.json", {"variants": {"": {"model": N + "snuffed_block"}}})
write("blockstates/flare_glow.json", {"variants": {"": {"model": N + "flare_glow"}}})
write("blockstates/snuffed_wall_torch.json", {"variants": {"facing=" + f: dict({"model": N + "snuffed_wall_torch"}, **({"y": y} if y else {}))
                                                           for f, y in (("east", 0), ("south", 90), ("west", 180), ("north", 270))}})
write("blockstates/snuffed_lantern.json", {"variants": {"hanging=false": {"model": N + "snuffed_lantern"}, "hanging=true": {"model": N + "snuffed_lantern_hanging"}}})
write("models/item/lamplighter_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
lang = A + "lang/en_us.json"
names = json.load(open(lang, encoding="utf-8"))
names.update({"entity.nightblock.lamplighter": "Lamplighter", "item.nightblock.lamplighter_spawn_egg": "Lamplighter Spawn Egg", "entity.nightblock.flare": "Flare",
              "block.nightblock.snuffed_torch": "Snuffed Torch", "block.nightblock.snuffed_wall_torch": "Snuffed Torch", "block.nightblock.snuffed_lantern": "Snuffed Lantern",
              "block.nightblock.snuffed_block": "Snuffed Light", "block.nightblock.flare_glow": "Flare Light"})
with open(lang, "w", encoding="utf-8", newline="\n") as f:
    json.dump(names, f, indent=2, ensure_ascii=False); f.write("\n")
