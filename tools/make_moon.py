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


# The Earth's base picture: a CC0 pixel-art globe (tools/cc0/README.txt), drawn at 4 times its own pixel size.
EARTH_SRC = os.path.join(HERE, "cc0", "earth_umplix.png")
EARTH_SCALE = 4
# its colours, as Nightblock's night has left them: the sea near black, the land scorched, the ice turned to ash
RECOLOUR = {
    (18, 78, 137): (10, 14, 28), (0, 153, 219): (20, 28, 46), (10, 43, 77): (4, 6, 14),
    (99, 199, 77): (92, 52, 30), (62, 137, 72): (64, 36, 24), (38, 92, 66): (36, 21, 15), (137, 222, 118): (116, 64, 34),
    (192, 203, 220): (74, 68, 66), (139, 155, 180): (46, 43, 43), (0, 0, 0): (0, 0, 0), (255, 255, 255): (112, 104, 100),
}
LAVA = [(120, 26, 10), (214, 70, 16), (255, 150, 40), (255, 222, 120)]


def earth():
    """The Earth seen from the moon in a Nightblock night: the CC0 globe darkened, split along its plates by glowing
    lava cracks, with a thin red ring of light where the sun shines through its air from behind (an eclipse). The
    cracks and ring are drawn on the picture's own pixel grid, so it stays crisp pixel art."""
    src = Image.open(EARTH_SRC).convert("RGBA")
    k = EARTH_SCALE
    n = src.size[0] // k
    small = Image.new("RGBA", (n, n), (0, 0, 0, 0))
    sp = small.load()
    for y in range(n):
        for x in range(n):
            r, g, b, a = src.getpixel((x * k + k // 2, y * k + k // 2))
            if a:
                sp[x, y] = RECOLOUR.get((r, g, b), (r // 5, g // 5, b // 5)) + (255,)
    box = small.getbbox()
    cx, cy = (box[0] + box[2] - 1) / 2, (box[1] + box[3] - 1) / 2
    rad = (box[2] - box[0]) / 2
    rng = random.Random(1999)
    # the cracks: the edges between broken plates (Voronoi cells), one pixel wide
    seeds = []
    while len(seeds) < 7:
        x, y = rng.uniform(cx - rad, cx + rad), rng.uniform(cy - rad, cy + rad)
        if math.hypot(x - cx, y - cy) < rad * 0.9:
            seeds.append((x, y))
    lit = {}
    heat = {}
    for y in range(n):
        for x in range(n):
            if sp[x, y][3] == 0:
                continue
            jx = x + 0.8 * math.sin(y * 1.7 + 0.4)
            jy = y + 0.8 * math.sin(x * 1.3 + 1.1)
            ds = sorted((math.hypot(jx - a, jy - b), i) for i, (a, b) in enumerate(seeds))
            pair = (min(ds[0][1], ds[1][1]), max(ds[0][1], ds[1][1]))
            if pair not in lit:
                lit[pair] = rng.random() < 0.7
            if ds[1][0] - ds[0][0] < 0.78:
                if not lit[pair]:
                    c = sp[x, y]
                    sp[x, y] = (c[0] // 3, c[1] // 3, c[2] // 3, 255)
                    continue
                limb = math.sqrt(max(0.0, 1 - (math.hypot(x - cx, y - cy) / rad) ** 2))
                h = 2 + (1 if ds[2][0] - ds[0][0] < 2.2 else 0)     # hottest where cracks meet
                if limb < 0.45:
                    h -= 1
                heat[(x, y)] = h
    for (x, y), h in heat.items():
        sp[x, y] = LAVA[h] + (255,)
    # the eclipse ring, just outside the edge
    for y in range(n):
        for x in range(n):
            if sp[x, y][3]:
                continue
            d = math.hypot(x - cx, y - cy) - rad
            if d < 1.0:
                sp[x, y] = (226, 54, 22, 255)
            elif d < 2.0:
                sp[x, y] = (130, 20, 10, 90)
    return small.resize((n * k, n * k), Image.NEAREST)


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
