"""The Bakehouse's game files (0.182.0), from the boxes bakehouse_blend.py read out of the .blend files.

Run from the repo root, after bakehouse_blend.py:  python tools/bakehouse/make_bakehouse.py
Writes, for the oven and the door: geo/block/<model>.geo.json, animations/block/<model>.animation.json,
textures/block/<model>.png and <model>_glowmask.png (GeckoLib; the glow mask lights the fire and the embers), their
blockstates and empty block models, and the names. Everything is painted here from scratch.
"""
import json, math, os, random, sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
REPO = os.path.join(HERE, "..", "..")
A = os.path.join(REPO, "src", "main", "resources", "assets", "nightblock")
sys.path.insert(0, HERE)
import bakehouse_spec as spec  # noqa: E402

BRICK, BRICK_DARK, STONE, STONE_LIGHT = (124, 60, 44), (82, 40, 32), (104, 104, 106), (138, 134, 126)
IRON, STEEL, BRASS, OAK, WOOD = (58, 58, 66), (126, 130, 140), (176, 122, 52), (98, 70, 42), (146, 112, 72)
DARK, SOOT, BREAD = (14, 10, 10), (34, 30, 28), (186, 122, 58)
GLOWING = {"fire", "ember"}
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
            n = rng.randint(-7, 7)
            if kind in ("bricks", "brick_dark"):
                base = BRICK if kind == "bricks" else BRICK_DARK
                row = y // 3
                mortar = y % 3 == 2 or (x + (3 if row % 2 else 0)) % 6 == 5
                burnt = rng.random() < 0.06
                c = (78, 72, 64) if mortar else [v * (0.7 if burnt else 1.0) for v in base]
                put(x, y, [v * k + n for v in c])
            elif kind in ("stone", "stone_light"):
                base = STONE if kind == "stone" else STONE_LIGHT
                seam = (y % 8 == 7) or ((x + (5 if (y // 8) % 2 else 0)) % 10 == 9)
                put(x, y, [v * k * (0.72 if seam else 1.0) + n for v in base])
            elif kind == "iron":
                edge = x in (0, w - 1) or y in (0, h - 1)
                rivet = w > 5 and h > 1 and (x % 5 == 2) and y in (0, h - 1) and h > 3
                c = [v * k * (1.4 if rivet else 0.78 if edge else 1.0) + n for v in IRON]
                if rng.random() < 0.05:
                    c = [v * k for v in (104, 62, 38)]                 # rust
                put(x, y, c)
            elif kind == "steel":
                put(x, y, [v * k * (1.2 if x == 0 or y == 0 else 1.0) + n for v in STEEL])
            elif kind == "brass":
                put(x, y, [v * k * (1.25 if x in (0, w - 1) or y in (0, h - 1) else 0.8) + n for v in BRASS])
            elif kind == "oak":
                plank = (x // 4) % 2
                grain = 0.9 if (x % 4 == 3) else 1.0
                put(x, y, [v * k * grain * (0.9 if plank else 1.0) + n for v in OAK])
            elif kind == "wood":
                put(x, y, [v * k * (0.88 if (x + y) % 5 == 0 else 1.0) + n for v in WOOD])
            elif kind == "dark":
                put(x, y, [v + n // 3 for v in DARK])
            elif kind == "soot":
                t = y / max(1, h - 1)
                put(x, y, [v * (0.8 + 0.5 * t) + n for v in SOOT])
            elif kind == "fire":
                t = y / max(1, h - 1)
                c = mix((255, 236, 150), (210, 70, 20), t) if rng.random() > 0.12 else (120, 30, 12)
                put(x, y, c, True)
            elif kind == "ember":
                c = mix((255, 150, 50), (180, 40, 14), rng.random())
                put(x, y, c, True)
            elif kind == "bread":
                crust = y == 0 or rng.random() < 0.15
                put(x, y, [v * k * (0.8 if crust else 1.0) + n for v in BREAD])
            elif kind == "log_end":
                cx, cy = (w - 1) / 2, (h - 1) / 2
                r = math.hypot(x - cx, y - cy)
                c = (84, 60, 36) if f != "north" or r > 1.2 else (176, 140, 90)
                put(x, y, [v + n for v in c])
            elif kind in spec.PAINTS:
                edge = kind not in spec.PLAIN and w > 3 and h > 3 and (x in (0, w - 1) or y == h - 1)
                put(x, y, [v * k * (0.86 if edge else 1.0) + n for v in spec.PAINTS[kind]], kind in spec.GLOW)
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
    data = json.load(open(os.path.join(REPO, "build", "bakehouse", name + ".json"), encoding="utf-8"))
    rects = []
    for i, b in enumerate(data["boxes"]):
        for f in FACES:
            rects.append((i, f) + face_size(b["size"], f))
    W = 256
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
    bw, bh, off = model["bounds"]
    geo = {"format_version": "1.12.0", "minecraft:geometry": [{
        "description": {"identifier": "geometry.nightblock." + name, "texture_width": W, "texture_height": H,
                        "visible_bounds_width": bw, "visible_bounds_height": bh, "visible_bounds_offset": [0, off, 0]},
        "bones": list(bones.values())}]}
    write(os.path.join(A, "geo", "block", name + ".geo.json"), geo)
    img.save(os.path.join(A, "textures", "block", name + ".png"))
    gpath = os.path.join(A, "textures", "block", name + "_glowmask.png")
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
        if a.get("sounds"):
            entry["sound_effects"] = {"%.2f" % t: {"effect": s} for t, s in a["sounds"].items()}
        anims["animation.%s.%s" % (name, an)] = entry
    write(os.path.join(A, "animations", "block", name + ".animation.json"), {"format_version": "1.8.0", "animations": anims})
    write(os.path.join(A, "models", "block", name + ".json"), {"textures": {"particle": "nightblock:block/" + name}})
    print("%s: %d bones, %d boxes, texture %dx%d" % (name, len(bones), len(data["boxes"]), W, H))


DOORS = {"cask_door": "Cask Lid", "vault_door": "Vault Door", "pie_door": "Slice of Pie", "stone_roller": "Stone Roller", "road_barrier": "Road Barrier",
         "archery_butt": "Archery Butt", "wall_posters": "Posters", "blank_sheet": "Blank Sheet", "mantrap_jaws": "Mantrap", "wagon_side": "Wagon Side",
         "coach_door": "Coach Door", "mushroom_door": "Flap of Cap", "wax_door": "Wax Seal", "glasshouse_door": "Glasshouse Door", "bed_leaves": "Hungry Leaves",
         "well_lid": "Well Lid", "shell_door": "Shell Door", "pool_jaws": "Something in the Pool", "slag_door": "Slag Oven Door", "scrap_gate": "Scrap Gate",
         "person_mould": "Mould for a Person", "boiler_hatch": "Boiler Hatch", "wall_shadows": "Shadows on the Wall", "steam_hammer": "Steam Hammer",
         "still_coils": "Still", "office_door": "Pay Office Door", "toybox_lid": "Toy Box Lid",
         "wake_table": "Wake Table", "plot_lilies": "Lilies", "tomb_slab": "Tomb Slab", "gibbet_arm": "Gibbet", "gallery_curtain": "Black Curtain",
         "death_masks": "Death Masks", "coffin_ring": "Coffins", "embalm_sheets": "Sheets", "dig_boards": "Boards", "mourning_veil": "Mourning Veil",
         "burial_ovens": "Burial Ovens", "root_arch": "Roots", "last_bricks": "The Last Bricks", "rib_room": "Ribs", "saint_shrine": "Shrine",
         "five_jars": "Five Jars", "skull_wall": "Wall of Skulls", "livery_doors": "Stable Doors", "last_ox": "Last of the Herd", "great_cask": "Great Cask",
         "passing_bell": "Passing Bell", "grave_hill": "Grave Hill", "wax_organ": "Evening Service", "kept_eye": "The Eye", "family_coat": "Family Coat",
         "planted_row": "The Row", "castoff_hut": "The Cast-offs", "clipped_guests": "The Clipped", "night_sluice": "The Sluice",
         "shift_tin": "The Tin", "body_crib": "The Crib", "cut_office": "The Six-Fifteen", "iron_runner": "The Runner"}


def files():
    write(os.path.join(A, "blockstates", "bakehouse_oven.json"), {"variants": {"": {"model": "nightblock:block/bakehouse_oven"}}})
    write(os.path.join(A, "blockstates", "bakehouse_door.json"), {"variants": {"": {"model": "nightblock:block/bakehouse_door"}}})
    write(os.path.join(A, "blockstates", "bakehouse_part.json"), {"variants": {"": {"model": "nightblock:block/bakehouse_oven"}}})
    for door in DOORS:
        write(os.path.join(A, "blockstates", door + ".json"), {"variants": {"": {"model": "nightblock:block/" + door}}})
    lang = os.path.join(A, "lang", "en_us.json")
    names = json.load(open(lang, encoding="utf-8"))
    names["block.nightblock.bakehouse_oven"] = "Bread Oven"
    names["block.nightblock.bakehouse_door"] = "Bakehouse Door"
    names["block.nightblock.bakehouse_part"] = "Bread Oven"
    for door, called in DOORS.items():
        names["block.nightblock." + door] = called
    write(lang, names, 2)
    # Knocking on a shut door, or trading over a counter (its barrier), with a gun in hand: TaCZ lets these be used past its aiming.
    tag = os.path.join(REPO, "src", "main", "resources", "data", "tacz", "tags", "blocks", "interact_key", "whitelist.json")
    text = open(tag, encoding="utf-8").read()
    t = json.loads(text)
    vals = t["values"] + [v for v in ["nightblock:bakehouse_door", "minecraft:barrier"] + ["nightblock:" + d for d in DOORS] if v not in t["values"]]
    if vals != t["values"]:
        t["values"] = vals
        with open(tag, "w", encoding="utf-8", newline="\n") as f:
            f.write(json.dumps(t) if "\n" not in text.strip() else json.dumps(t, indent=2) + "\n")


if __name__ == "__main__":
    for seed, (name, model) in enumerate(spec.MODELS.items()):
        build(name, model, 182 + seed)
    files()
