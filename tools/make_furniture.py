"""Wooden furniture (0.77.0): the coffin-board chair, table and bench (make_props.py) again in every plank wood, with the
game's own plank textures on them - oak_chair, spruce_table, cherry_bench and so on. Same shapes, same boxes; they drop
themselves when broken, like the coffin-board ones, but carry no wisps.

Run from the project folder, after make_props.py (it reads the board_* models):  python tools/make_furniture.py
Writes  assets/nightblock/models/block/<wood>_<kind>.json, blockstates/, models/item/, the names into lang/en_us.json,
        data/nightblock/loot_tables/blocks/ and recipes/ (the board recipe with that wood's planks), the axe tag.
The woods are Props.WOODS in Java: keep the two lists the same.
"""
import json
import os

HERE = os.path.dirname(os.path.abspath(__file__))
RES = os.path.join(HERE, "..", "src", "main", "resources")
ASSETS = os.path.join(RES, "assets", "nightblock")
DATA = os.path.join(RES, "data", "nightblock")

WOODS = ["oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo", "crimson", "warped"]
KINDS = {"chair": "Chair", "table": "Table", "bench": "Bench"}
FACINGS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def title(wood):
    return " ".join(w.capitalize() for w in wood.split("_"))


def uv(face, lo, hi):
    """The game's own UVs for a face of the box lo..hi, slid back within 0..16 where the box reaches outside the block."""
    x0, y0, z0 = lo
    x1, y1, z1 = hi
    r = {"up": [x0, z0, x1, z1], "down": [x0, 16 - z1, x1, 16 - z0], "north": [16 - x1, 16 - y1, 16 - x0, 16 - y0],
         "south": [x0, 16 - y1, x1, 16 - y0], "west": [z0, 16 - y1, z1, 16 - y0], "east": [16 - z1, 16 - y1, 16 - z0, 16 - y0]}[face]
    for a in (0, 1):
        lo_, hi_ = r[a], r[a + 2]
        d = -lo_ if lo_ < 0 else (16 - hi_ if hi_ > 16 else 0)
        r[a], r[a + 2] = lo_ + d, hi_ + d
    return [round(v, 4) for v in r]


def write(path, obj, indent=1):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=indent)


def build():
    lang_path = os.path.join(ASSETS, "lang", "en_us.json")
    with open(lang_path, encoding="utf-8") as f:
        lang = json.load(f)
    tag_path = os.path.join(RES, "data", "minecraft", "tags", "blocks", "mineable", "axe.json")
    with open(tag_path, encoding="utf-8") as f:
        tag = json.load(f)
    n = 0
    for kind, kt in KINDS.items():
        with open(os.path.join(ASSETS, "models", "block", "board_" + kind + ".json"), encoding="utf-8") as f:
            board = json.load(f)
        with open(os.path.join(DATA, "recipes", "board_" + kind + ".json"), encoding="utf-8") as f:
            recipe = json.load(f)
        for wood in WOODS:
            name = "%s_%s" % (wood, kind)
            tex = "minecraft:block/%s_planks" % wood
            # The board model's shapes, each face showing the part of the plank texture it covers (moved back onto the
            # texture where a part reaches above the block: the chair's back).
            els = []
            for e in board["elements"]:
                faces = {f: {"uv": uv(f, e["from"], e["to"]), "texture": "#t"} for f in e["faces"]}
                el = {"name": e["name"], "from": e["from"], "to": e["to"], "faces": faces}
                if "rotation" in e:
                    el["rotation"] = e["rotation"]
                els.append(el)
            model = {"credit": "Nightblock - made with tools/make_furniture.py", "ambientocclusion": False,
                     "textures": {"t": tex, "particle": tex}, "elements": els}
            if "display" in board:
                model["display"] = board["display"]
            write(os.path.join(ASSETS, "models", "block", name + ".json"), model)
            write(os.path.join(ASSETS, "models", "item", name + ".json"), {"parent": "nightblock:block/" + name}, None)
            write(os.path.join(ASSETS, "blockstates", name + ".json"),
                  {"variants": {"facing=" + d: ({"model": "nightblock:block/" + name, "y": y} if y else {"model": "nightblock:block/" + name})
                                for d, y in FACINGS}}, None)
            write(os.path.join(DATA, "loot_tables", "blocks", name + ".json"),
                  {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "nightblock:" + name}],
                                                         "conditions": [{"condition": "minecraft:survives_explosion"}]}]}, 2)
            r = json.loads(json.dumps(recipe))
            r["key"]["B"] = {"item": "minecraft:%s_planks" % wood}
            r["result"]["item"] = "nightblock:" + name
            r["group"] = "nightblock_" + kind
            write(os.path.join(DATA, "recipes", name + ".json"), r, 2)
            lang["block.nightblock." + name] = "%s %s" % (title(wood), kt)
            if "nightblock:" + name not in tag["values"]:
                tag["values"].append("nightblock:" + name)
            n += 1
    with open(lang_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write("\n")
    write(tag_path, tag, 2)
    print("wrote", n, "pieces of wooden furniture")


if __name__ == "__main__":
    build()
