"""Charred wood (0.81.0, Charred.java): planks, a log, stairs, a slab and a fence, burnt black, for the ruins.
Painted here (16x16, like the game's own wood), nothing from anyone else's pack.

Run from the project folder:  python tools/make_charred.py
Writes  assets/nightblock/textures/block/charred_*.png, blockstates/, models/block/ (on the game's own parents),
        models/item/, the names into lang/en_us.json, data/nightblock/loot_tables/blocks/ and the axe and fence tags.
"""
import json
import os
import random

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "src", "main", "resources")
A = os.path.join(RES, "assets", "nightblock")
D = os.path.join(RES, "data")

CHAR = (34, 28, 26)
SOOT = (20, 17, 17)
ASH = (112, 106, 100)
EMBER = (96, 44, 26)


def clamp(c):
    return tuple(max(0, min(255, int(v))) for v in c)


def jitter(c, r, n):
    k = r.uniform(-n, n)
    return clamp((c[0] + k, c[1] + k, c[2] + k))


def planks(r):
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        board = y // 4
        shift = (board * 5) % 16
        for x in range(16):
            c = jitter(CHAR, r, 7)
            if y % 4 == 3:
                c = SOOT  # the gap between boards
            elif (x + shift) % 16 == 0:
                c = SOOT  # a board's end
            elif r.random() < 0.06:
                c = jitter(ASH, r, 14)  # ash in the grain
            elif r.random() < 0.05:
                c = jitter(EMBER, r, 8)  # wood not quite burnt through
            elif (x * 3 + y * 7 + board) % 11 == 0:
                c = jitter(SOOT, r, 4)  # cracks across the grain
            px[x, y] = c + (255,)
    return img


def log_side(r):
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            # Alligatored charcoal: blocks of char split by deep cracks.
            crack = (x % 4 == 0 and r.random() < 0.8) or ((y + (x // 4) * 3) % 5 == 0 and r.random() < 0.7)
            c = SOOT if crack else jitter((44, 38, 34), r, 9)
            if not crack and r.random() < 0.05:
                c = jitter(ASH, r, 12)
            px[x, y] = c + (255,)
    return img


def log_top(r):
    img = Image.new("RGBA", (16, 16))
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d > 7.2:
                c = SOOT  # the burnt bark
            elif int(d) % 3 == 0:
                c = jitter((52, 44, 38), r, 6)  # the rings
            else:
                c = jitter(CHAR, r, 6)
            if d < 6 and r.random() < 0.07:
                c = jitter(ASH, r, 12)
            px[x, y] = c + (255,)
    return img


def write(path, obj, indent=None):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=indent)


def M(name):
    return "nightblock:block/" + name


def build():
    r = random.Random(79)
    tex = os.path.join(A, "textures", "block")
    planks(r).save(os.path.join(tex, "charred_planks.png"))
    log_side(r).save(os.path.join(tex, "charred_log.png"))
    log_top(r).save(os.path.join(tex, "charred_log_top.png"))
    mb = os.path.join(A, "models", "block")
    P = M("charred_planks")
    write(os.path.join(mb, "charred_planks.json"), {"parent": "minecraft:block/cube_all", "textures": {"all": P}})
    write(os.path.join(mb, "charred_log.json"), {"parent": "minecraft:block/cube_column", "textures": {"end": M("charred_log_top"), "side": M("charred_log")}})
    write(os.path.join(mb, "charred_log_horizontal.json"), {"parent": "minecraft:block/cube_column_horizontal", "textures": {"end": M("charred_log_top"), "side": M("charred_log")}})
    t3 = {"bottom": P, "top": P, "side": P}
    for n, parent in (("charred_stairs", "stairs"), ("charred_stairs_inner", "inner_stairs"), ("charred_stairs_outer", "outer_stairs"),
                      ("charred_slab", "slab"), ("charred_slab_top", "slab_top")):
        write(os.path.join(mb, n + ".json"), {"parent": "minecraft:block/" + parent, "textures": t3})
    for n, parent in (("charred_fence_post", "fence_post"), ("charred_fence_side", "fence_side"), ("charred_fence_inventory", "fence_inventory")):
        write(os.path.join(mb, n + ".json"), {"parent": "minecraft:block/" + parent, "textures": {"texture": P}})
    bs = os.path.join(A, "blockstates")
    write(os.path.join(bs, "charred_planks.json"), {"variants": {"": {"model": P}}})
    write(os.path.join(bs, "charred_log.json"), {"variants": {
        "axis=y": {"model": M("charred_log")},
        "axis=z": {"model": M("charred_log_horizontal"), "x": 90},
        "axis=x": {"model": M("charred_log_horizontal"), "x": 90, "y": 90}}})
    write(os.path.join(bs, "charred_slab.json"), {"variants": {
        "type=bottom": {"model": M("charred_slab")}, "type=top": {"model": M("charred_slab_top")}, "type=double": {"model": P}}})
    # The stairs: the game's own oak_stairs blockstate, pointed at these models.
    stairs = {}
    rot = {"east": 0, "south": 90, "west": 180, "north": 270}
    for facing in ("east", "north", "south", "west"):
        for half in ("bottom", "top"):
            for shape in ("inner_left", "inner_right", "outer_left", "outer_right", "straight"):
                model = M("charred_stairs" + ("_inner" if shape.startswith("inner") else "_outer" if shape.startswith("outer") else ""))
                y = rot[facing]
                if shape.endswith("left"):
                    y -= 90
                if half == "top":
                    if shape.endswith("left") or shape.endswith("right"):
                        y += 90
                    v = {"model": model, "x": 180, "uvlock": True}
                else:
                    v = {"model": model}
                    if y % 360:
                        v["uvlock"] = True
                y %= 360
                if y:
                    v["y"] = y
                stairs["facing=%s,half=%s,shape=%s" % (facing, half, shape)] = v
    write(os.path.join(bs, "charred_stairs.json"), {"variants": stairs})
    write(os.path.join(bs, "charred_fence.json"), {"multipart": [
        {"apply": {"model": M("charred_fence_post")}},
        {"when": {"north": "true"}, "apply": {"model": M("charred_fence_side"), "uvlock": True}},
        {"when": {"east": "true"}, "apply": {"model": M("charred_fence_side"), "y": 90, "uvlock": True}},
        {"when": {"south": "true"}, "apply": {"model": M("charred_fence_side"), "y": 180, "uvlock": True}},
        {"when": {"west": "true"}, "apply": {"model": M("charred_fence_side"), "y": 270, "uvlock": True}}]})
    mi = os.path.join(A, "models", "item")
    names = {"charred_planks": "Charred Planks", "charred_log": "Charred Log", "charred_stairs": "Charred Stairs",
             "charred_slab": "Charred Slab", "charred_fence": "Charred Fence"}
    for n in names:
        write(os.path.join(mi, n + ".json"), {"parent": M(n + ("_inventory" if n == "charred_fence" else ""))})
    lang_path = os.path.join(A, "lang", "en_us.json")
    with open(lang_path, encoding="utf-8") as f:
        lang = json.load(f)
    for n, t in names.items():
        lang["block.nightblock." + n] = t
        drop = {"type": "minecraft:item", "name": "nightblock:" + n}
        if n == "charred_slab":
            drop["functions"] = [{"function": "minecraft:set_count", "count": 2, "add": False,
                                  "conditions": [{"condition": "minecraft:block_state_property", "block": "nightblock:charred_slab",
                                                  "properties": {"type": "double"}}]}, {"function": "minecraft:explosion_decay"}]
        write(os.path.join(D, "nightblock", "loot_tables", "blocks", n + ".json"),
              {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [drop],
                                                     "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, 2)
    with open(lang_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write("\n")
    for tag, vals in (("mineable/axe", list(names)), ("wooden_fences", ["charred_fence"]), ("fences", ["charred_fence"])):
        p = os.path.join(D, "minecraft", "tags", "blocks", tag + ".json")
        t = {"replace": False, "values": []}
        if os.path.exists(p):
            with open(p, encoding="utf-8") as f:
                t = json.load(f)
        for v in vals:
            if "nightblock:" + v not in t["values"]:
                t["values"].append("nightblock:" + v)
        write(p, t, 2)
    print("wrote the charred wood:", ", ".join(names))


if __name__ == "__main__":
    build()
