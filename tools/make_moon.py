"""The moon's blocks (0.140.0): moon rock and regolith, and the moon dust both break into. Painted here from scratch.
Run from the project folder: python tools/make_moon.py"""
import json, math, os, random
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
A = os.path.join(HERE, "..", "src", "main", "resources", "assets", "nightblock")
D = os.path.join(HERE, "..", "src", "main", "resources", "data", "nightblock")


def clamp(v):
    return max(0, min(255, int(v)))


def stone(seed, base, spread, craters, dark):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            v = base + rng.randint(-spread, spread)
            px[x, y] = (clamp(v), clamp(v), clamp(v + 4), 255)
    for _ in range(craters):                                   # little pits: a dark bowl with a pale lip below
        cx, cy, r = rng.randint(1, 14), rng.randint(1, 14), rng.choice((1, 1, 2))
        for y in range(16):
            for x in range(16):
                d = math.hypot((x - cx + 16) % 16 if abs(x - cx) > 8 else x - cx, y - cy)
                if d <= r - 0.3:
                    c = px[x, y]
                    px[x, y] = (clamp(c[0] - dark), clamp(c[1] - dark), clamp(c[2] - dark + 2), 255)
                elif d <= r + 0.7 and y > cy:
                    c = px[x, y]
                    px[x, y] = (clamp(c[0] + 18), clamp(c[1] + 18), clamp(c[2] + 18), 255)
    return img


def dust_item():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    rng = random.Random(77)
    for y in range(16):
        for x in range(16):
            # a small heap: wider at the bottom
            w = (y - 5) * 0.75
            if y >= 6 and abs(x - 7.5) <= w and y <= 13:
                v = 196 - (y - 6) * 6 + rng.randint(-14, 14)
                px[x, y] = (clamp(v), clamp(v), clamp(v + 8), 255)
    for x, y in ((3, 4), (11, 3), (6, 2), (12, 7)):            # a few motes drifting off it
        px[x, y] = (230, 230, 240, 255)
    return img


def earth():
    """The Earth seen from the moon in a Nightblock night: a dark ball split by glowing lava cracks, the faint ghosts of
    land under them, and a thin red ring of light where the sun shines through its air from behind (an eclipse)."""
    S, C, R = 256, 127.5, 92
    rng = random.Random(1999)
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    px = img.load()
    # the land: a few blobs of noise, dark brown on near-black sea
    blobs = [(rng.uniform(-70, 70), rng.uniform(-70, 70), rng.uniform(18, 40)) for _ in range(14)]
    for y in range(S):
        for x in range(S):
            dx, dy = x - C, y - C
            d = math.hypot(dx, dy)
            if d <= R:
                limb = math.sqrt(max(0.0, 1 - (d / R) ** 2))
                land = sum(max(0.0, 1 - math.hypot(dx - bx, dy - by) / br) for bx, by, br in blobs)
                land += 0.15 * math.sin(x * 0.31) * math.sin(y * 0.27)
                if land > 0.55:
                    c = (34, 22, 18)
                else:
                    c = (8, 12, 22)
                k = 0.35 + 0.65 * limb
                n = rng.uniform(0.85, 1.15)
                px[x, y] = (clamp(c[0] * k * n), clamp(c[1] * k * n), clamp(c[2] * k * n), 255)
            elif d <= R + 9:
                # the red ring, brightest just off the edge and fading out
                t = (d - R) / 9
                a = (1 - t) ** 1.6
                px[x, y] = (clamp(230 * (0.6 + 0.4 * (1 - t))), clamp(40 + 50 * (1 - t) ** 3), clamp(18), clamp(255 * a))
    # the cracks: the edges between broken plates (Voronoi cells), jagged by a little noise; most edges glow, a
    # few are dark seams, and the glow is hottest where they meet
    seeds = []
    while len(seeds) < 13:
        sx, sy = rng.uniform(C - R, C + R), rng.uniform(C - R, C + R)
        if math.hypot(sx - C, sy - C) < R * 0.95:
            seeds.append((sx, sy))
    lit = {}
    glow = {}
    for y in range(S):
        for x in range(S):
            d = math.hypot(x - C, y - C)
            if d > R:
                continue
            jx = x + 3.2 * math.sin(y * 0.37 + 1.3) + 1.6 * math.sin(y * 1.1 + x * 0.3)
            jy = y + 3.2 * math.sin(x * 0.41 + 0.7) + 1.6 * math.sin(x * 0.9 - y * 0.2)
            ds = sorted((math.hypot(jx - sx, jy - sy), i) for i, (sx, sy) in enumerate(seeds))
            gap = ds[1][0] - ds[0][0]
            pair = (min(ds[0][1], ds[1][1]), max(ds[0][1], ds[1][1]))
            if pair not in lit:
                lit[pair] = rng.random() < 0.8
            if gap < 3.2 and lit[pair]:
                h = (1 - gap / 3.2) ** 1.4
                if len(ds) > 2 and ds[2][0] - ds[0][0] < 6:
                    h = min(1.0, h * 1.35)          # a junction
                glow[(x, y)] = h
            elif gap < 1.2:
                glow[(x, y)] = -1                   # a dark seam
    for (x, y), h in glow.items():
        if h < 0:
            r, g, b, a = px[x, y]
            px[x, y] = (r // 3, g // 3, b // 3, 255)
            continue
        limb = math.sqrt(max(0.0, 1 - (math.hypot(x - C, y - C) / R) ** 2))
        h *= 0.45 + 0.55 * limb
        r, g, b, a = px[x, y]
        hot = (255, 150 + 90 * h, 60 + 120 * max(0.0, h - 0.7) / 0.3) if h > 0.7 else (255, 90 + 80 * h, 20)
        px[x, y] = (clamp(r + (hot[0] - r) * h), clamp(g + (hot[1] - g) * h), clamp(b + (hot[2] - b) * h), 255)
    return img


def write(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f)


def build():
    tex = os.path.join(A, "textures")
    os.makedirs(os.path.join(tex, "block"), exist_ok=True)
    os.makedirs(os.path.join(tex, "item"), exist_ok=True)
    stone(501, 116, 10, 5, 34).save(os.path.join(tex, "block", "moon_rock.png"))
    stone(502, 178, 8, 3, 22).save(os.path.join(tex, "block", "moon_regolith.png"))
    dust_item().save(os.path.join(tex, "item", "moon_dust.png"))
    os.makedirs(os.path.join(tex, "environment"), exist_ok=True)
    earth().save(os.path.join(tex, "environment", "earth.png"))
    for b, n in (("moon_rock", (1, 1)), ("moon_regolith", (1, 2))):
        write(os.path.join(A, "blockstates", b + ".json"), {"variants": {"": {"model": "nightblock:block/" + b}}})
        write(os.path.join(A, "models", "block", b + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": "nightblock:block/" + b}})
        write(os.path.join(A, "models", "item", b + ".json"), {"parent": "nightblock:block/" + b})
        write(os.path.join(D, "loot_tables", "blocks", b + ".json"), {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [
            {"type": "minecraft:item", "name": "nightblock:moon_dust", "functions": [
                {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": n[0], "max": n[1]}}]}]}]})
    write(os.path.join(A, "models", "item", "moon_dust.json"), {"parent": "minecraft:item/generated", "textures": {"layer0": "nightblock:item/moon_dust"}})
    lang_path = os.path.join(A, "lang", "en_us.json")
    with open(lang_path, encoding="utf-8") as f:
        lang = json.load(f)
    lang.update({"block.nightblock.moon_rock": "Moon Rock", "block.nightblock.moon_regolith": "Regolith", "item.nightblock.moon_dust": "Moon Dust"})
    with open(lang_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write("\n")
    print("moon blocks written")


if __name__ == "__main__":
    build()
