"""What moves on the props, and the Pump House's water wheel (0.186.0). Run it AFTER the tools that draw the props (make_props, make_garden,
make_foundry, make_crypt, make_undercroft, make_nomans): they write each prop whole, and this cuts the moving pieces out by name.

Run from the project folder:  python tools/make_moving_props.py
The whole model (models/block/<prop>.json) is left alone: the item in the inventory is drawn from it.
Writes  models/block/moving/<prop>..._still.json   what stays put, which the blockstates then point at
        models/block/moving/<prop>_<n>...json      the pieces, drawn by PropMotionRenderer
        src/main/java/dev/nightblock/MotionList.java   which piece moves how, and about what point
        the water wheel's own model, item, blockstate and name
"""
import glob, json, math, os, re

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "src", "main", "resources", "assets", "nightblock")
BLOCK = os.path.join(OUT, "models", "block")
MOVING = os.path.join(BLOCK, "moving")
JAVA = os.path.join(HERE, "..", "src", "main", "java", "dev", "nightblock", "MotionList.java")

# prop, pieces (a pattern for the whole name; what its brackets catch makes groups that move apart), motion, axis, how much, seconds, pivot
# Motions (PropMotionRenderer): hang - swings from a point, both ways; hinge - about one axis; spin; look - turns, holds, turns again;
# twitch - now and then curls and lets go; tremble - now and then shakes; blink; flame; breathe - squashes; dip - sinks with breathe; float.
# Pivots: top, bottom, middle, or origin (what the piece was already turned about: a hinge).
CAGE = r"chain|cage_.*"
M = [
    # Hung from something
    ("crane_hook", r"chain\d+|block|hook_.*", "hang", "z", 4, 5.2, "top"),
    ("inn_sign", r"chain\d|board", "hinge", "x", 7, 3.4, "top"),
    ("grave_bell", r"bell|bell_lip|hanger|rope", "hinge", "x", 5, 3.8, "top"),
    ("lychgate", r"bell_chain|bell|bell_lip", "hang", "x", 5, 3.6, "top"),
    ("gibbet", CAGE, "hang", "z", 3.5, 4.8, "top"),
    ("gibbet_full", CAGE + r"|body|hips|leg\d|reach|claw\d|skull_head", "hang", "z", 3, 5.2, "top"),
    ("hanging_tree", r"chain(\d)|cage(\d)_.*", "hang", "z", 4, 4.6, "top"),
    ("hanging_tree", r"lantern.*", "hang", "x", 7, 3.1, "top"),
    ("hanging_tree", r"raven(\d)_head", "look", "y", 50, 2.6, "bottom"),
    ("hanging_tree", r"twig(\d)", "hang", "z", 2.5, 3.7, "bottom"),
    ("road_lamp", r"chain|cap|glass|base", "hang", "z", 5, 3.3, "top"),
    ("grave_lantern", r"chain|cap|glass|base", "hang", "z", 6, 2.9, "top"),
    ("corpse_light_lamp", r"cap|bell|wick", "hang", "z", 6, 3.2, "top"),
    ("cage_lamp", r"hanger|cap|base|bulb|bar\d", "hang", "z", 4, 2.7, "top"),
    ("crypt_lantern", r"roof|glass|post\d|floor|skull", "hang", "x", 3, 3.5, "top"),
    ("covered_wagon", r"lantern.*", "hang", "x", 7, 3.0, "top"),
    ("covered_wagon", r"flap", "hinge", "x", 4, 2.8, "top"),
    ("old_well", r"rope", "hang", "z", 3, 3.9, "top"),
    ("hitching_post", r"rope", "hang", "z", 4, 3.4, "top"),
    ("burst_pipe_run", r"chain|lock", "hang", "x", 5, 2.9, "top"),
    ("drowned_basket", r"chain|basket|muck", "hang", "z", 5, 3.9, "top"),
    ("empty_pegs", r"apron(\d)|strap(\d)", "hinge", "x", 3, 3.3, "top"),
    ("shift_lockers", r"coat", "hang", "z", 3, 3.7, "top"),
    ("great_ladle", r"chain", "hang", "z", 4, 3.1, "top"),
    ("waiting_bench", r"shawl_hang", "hinge", "x", 5, 2.6, "top"),
    ("empty_cross", r"rope([02])", "hang", "x", 5, 3.2, "top"),
    # Leaves, vines and stems
    ("dead_willow", r"strands(\d)", "hang", "x", 2.5, 5.0, "top"),
    ("gazebo_ruin", r"vines(\d)", "hang", "x", 2.5, 4.1, "top"),
    ("bramble_arch", r"drape(\d_\d)", "hang", "x", 4, 3.6, "top"),
    ("wilted_pot", r"stems\d|bloom|bloom_stem", "hang", "z", 4, 3.3, "bottom"),
    ("cold_frame", r"seedlings(\d)", "hang", "z", 3, 2.7, "bottom"),
    ("scarecrow", r"head|brim|crown", "look", "y", 14, 6.5, "bottom"),
    ("scarecrow", r"crow", "look", "y", 60, 2.4, "bottom"),
    ("scarecrow", r"straw_low", "hang", "x", 5, 2.3, "top"),
    # Birds, hands and things that ought to lie still
    ("raven_post", r"head|beak", "look", "y", 55, 2.2, "bottom"),
    ("raven_post", r"tail", "twitch", "x", 16, 3.1, "origin"),
    ("grasping_hand", r"finger(\d)|(thumb)", "twitch", "x", 26, 3.4, "bottom"),
    ("drowned_trough", r"finger(\d)|(thumb)", "twitch", "x", 14, 4.3, "bottom"),
    ("buried_giant_hand", r"finger(\d)|tip(\d)", "twitch", "x", 5, 6.0, "bottom"),
    ("shrouded_dead", r"finger(\d)", "twitch", "x", 14, 7.0, "top"),
    ("coffin", r"lid|nail", "tremble", "z", 0.8, 9.0, "middle"),
    ("sarcophagus", r"lid|effigy.*", "tremble", "y", 0.7, 13.0, "middle"),
    ("urn", r"lid|knob", "tremble", "z", 3, 11.0, "middle"),
    ("bone_urn", r"lid", "tremble", "z", 3, 11.0, "middle"),
    ("ossuary_niche", r"skull(1)", "tremble", "z", 5, 10.0, "bottom"),
    ("ossuary_wall", r"skull(1|7|12|17)", "tremble", "z", 5, 12.0, "bottom"),
    ("skull_pile", r"top", "look", "y", 24, 8.0, "bottom"),
    ("drain_arch", r"eye\d", "blink", "y", 0.92, 4.2, "middle"),
    # Works, doors and wheels
    ("pressure_valve", r"wheel\d", "look", "y", 70, 3.2, "middle"),
    ("burst_pipe_run", r"wheel\d", "look", "y", 45, 4.1, "middle"),
    ("shift_clock", r"lever", "twitch", "x", 24, 4.0, "middle"),
    ("leaking_drum", r"lid", "tremble", "x", 2, 6.0, "middle"),
    ("breathing_bellows", r"bag", "breathe", "y", 0.3, 4.4, "bottom"),
    ("breathing_bellows", r"top_board|handle.*", "dip", "y", 2.1, 4.4, "middle"),
    ("breathing_bellows", r"ember(\d)", "flame", "y", 0.35, 1.1, "bottom"),
    ("ember_furnace", r"door", "hinge", "y", 5, 5.4, "origin"),
    ("shift_lockers", r"door3", "hinge", "y", 6, 6.2, "origin"),
    ("cemetery_gate", r"right_.*", "hinge", "y", 4, 6.6, "origin"),
    ("toll_barrier", r"pole", "hinge", "z", 1.2, 4.6, "origin"),
    ("crashed_saucer", r"antenna.*", "hang", "z", 5, 1.9, "bottom"),
    ("crashed_saucer", r"light(\d)", "flame", "y", 0.25, 1.7, "middle"),
    # Water and weed
    ("stagnant_fountain", r"pad(\d)", "float", "y", 0.5, 3.8, "middle"),
    ("drowned_angel", r"pad(\d)", "float", "y", 0.5, 3.8, "middle"),
    # Flames
    ("votive_candles", r"flame(\d)", "flame", "y", 0.3, 0.9, "bottom"),
    ("wayshrine", r"flame", "flame", "y", 0.3, 0.9, "bottom"),
    ("campfire_ring", r"ember", "flame", "y", 0.2, 1.6, "bottom"),
] + [(p, r"(c\d|top)_f", "flame", "y", 0.3, 0.9, "bottom") for p in ("candle_stand", "offering_dish", "knight_effigy", "crypt_arch", "candelabrum")] + [
    ("candle_cluster", r"fire(\d)", "flame", "y", 0.3, 0.9, "bottom"),
    ("wall_sconce", r"fire(\d?)", "flame", "y", 0.25, 0.8, "bottom"),
]
WHEEL = "water_wheel"


def write(path, o):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(o, f, separators=(",", ":") if "moving" in path else (", ", ": "))
        f.write("\n")


def corners(e, cell):
    """The corners of a piece from its prop's own corner, turned as the piece is."""
    pts = [[(e["from"], e["to"])[i][0], (e["from"], e["to"])[j][1], (e["from"], e["to"])[k][2]] for i in (0, 1) for j in (0, 1) for k in (0, 1)]
    r = e.get("rotation")
    if r and r.get("angle"):
        a, o = math.radians(r["angle"]), r["origin"]
        i, j = {"x": (1, 2), "y": (2, 0), "z": (0, 1)}[r["axis"]]
        for p in pts:
            u, v = p[i] - o[i], p[j] - o[j]
            p[i], p[j] = o[i] + u * math.cos(a) - v * math.sin(a), o[j] + u * math.sin(a) + v * math.cos(a)
    return [[p[n] + 16 * cell[n] for n in range(3)] for p in pts]


def pivot(how, found):
    pts = [q for cell, e in found for q in corners(e, cell)]
    lo, hi = [min(p[i] for p in pts) for i in range(3)], [max(p[i] for p in pts) for i in range(3)]
    mid = [(lo[i] + hi[i]) / 2 for i in range(3)]
    if how == "origin":
        cell, e = next((c, e) for c, e in found if e.get("rotation"))
        return [e["rotation"]["origin"][i] + 16 * cell[i] for i in range(3)], lo, hi
    if how in ("top", "bottom"):                       # the middle of what is up there (a chain), not of the whole
        y = hi[1] if how == "top" else lo[1]
        near = [p for p in pts if abs(p[1] - y) < 1.01]
        return [sum((min(p[i] for p in near), max(p[i] for p in near))) / 2 if i != 1 else y for i in range(3)], lo, hi
    return mid, lo, hi


def split():
    rows = []
    for prop in dict.fromkeys(r[0] for r in M):
        rules = [r for r in M if r[0] == prop]
        files = {}
        for f in glob.glob(os.path.join(BLOCK, prop + "*.json")):
            b = os.path.basename(f)[:-5]
            c = re.fullmatch(re.escape(prop) + r"(?:_(n?\d+)_(n?\d+)_(n?\d+))?", b)
            if c:
                files[b] = [int(v.replace("n", "-")) if v else 0 for v in c.groups()], json.load(open(f, encoding="utf-8"))
        groups, still = {}, {}
        for b, (cell, m) in sorted(files.items()):
            for e in m.get("elements", []):
                for n, r in enumerate(rules):
                    g = re.fullmatch(r[1], e["name"])
                    if g:
                        groups.setdefault((n, next((x for x in g.groups() if x is not None), "")), []).append((b, cell, e))
                        break
                else:
                    still.setdefault(b, []).append(e)
        for n, r in enumerate(rules):
            assert any(k[0] == n for k in groups), (prop, r[1], "matches nothing")
        moved = {b for g in groups.values() for b, _, _ in g}
        for b in moved:
            m = files[b][1]
            write(os.path.join(MOVING, b + "_still.json"), {k: v for k, v in m.items() if k not in ("elements", "display")} | {"elements": still.get(b, [])})
            p = os.path.join(OUT, "blockstates", b + ".json")
            s = json.load(open(p, encoding="utf-8"))
            for v in s["variants"].values():
                v["model"] = "nightblock:block/moving/" + b + "_still"
            write(p, s)
        for i, (k, g) in enumerate(sorted(groups.items())):
            _, _, motion, axis, amp, secs, how = rules[k[0]]
            at, lo, hi = pivot(how, [(c, e) for _, c, e in g])
            parts = []
            for b in sorted({b for b, _, _ in g}):
                name = "%s_%d%s" % (prop, i, b[len(prop):])
                write(os.path.join(MOVING, name + ".json"), {k: v for k, v in files[b][1].items() if k not in ("elements", "display")}
                      | {"elements": [e for q, _, e in g if q == b]})
                parts.append((name, files[b][0]))
            rows.append((prop, motion, axis, amp, secs, at, max(hi[j] - lo[j] for j in range(3)), 1, parts))
    return rows


def wheel():
    """The water wheel: sixteen sides, two rims with paddles between, eight spokes. Drawn small enough for a block model; the renderer makes it 3 times
    that. Real size, in sixteenths: 54 from the hub to a paddle's edge."""
    SCALE, els = 3.0, []

    def beam(name, tex, u0, u1, v0, v1, z0, z1, deg):
        """A box u along and v out from the hub, turned deg about it. Cut in blocks' lengths, so that the wood is not stretched."""
        deg %= 360
        quarter = round(deg / 90) % 4
        rest = deg - 90 * round(deg / 90)
        n = max(1, math.ceil((u1 - u0) / 16))
        for i in range(n):
            a, b = u0 + (u1 - u0) * i / n, u0 + (u1 - u0) * (i + 1) / n
            x0, y0, x1, y1 = [(a, v0, b, v1), (-v1, a, -v0, b), (-b, -v1, -a, -v0), (v0, -b, v1, -a)][quarter]
            w, h, d = min(16, x1 - x0), min(16, y1 - y0), min(16, z1 - z0)
            e = {"name": "%s_%d" % (name, i), "from": [round(8 + v / SCALE, 4) for v in (x0, y0, z0)], "to": [round(8 + v / SCALE, 4) for v in (x1, y1, z1)],
                 "faces": {f: {"uv": [0, 0, round(p, 2), round(q, 2)], "texture": tex} for f, p, q in
                           (("north", w, h), ("south", w, h), ("east", d, h), ("west", d, h), ("up", w, d), ("down", w, d))}}
            if rest:
                e["rotation"] = {"origin": [8, 8, 8], "axis": "z", "angle": rest}
            els.append(e)

    half = 46 * math.tan(math.pi / 16)
    for s, z in enumerate((-7, 4)):
        for k in range(16):
            beam("rim%d_%d" % (s, k), "#rim", -half, half, 40, 46, z, z + 3, k * 22.5)
        for k in range(4):
            beam("spoke%d_%d" % (s, k), "#spoke", -42, 42, -2, 2, z + 0.5 + 0.1 * k, z + 2.1 + 0.1 * k, k * 45)
    for k in range(16):
        beam("paddle%d" % k, "#paddle", -1, 1, 41, 54, -6.5, 6.5, k * 22.5)
    beam("hub", "#hub", -6, 6, -6, 6, -9, 9, 0)
    beam("hub45", "#hub", -6, 6, -6, 6, -8.8, 8.8, 45)
    m = {"credit": "Nightblock - made with tools/make_moving_props.py", "ambientocclusion": False,
         "textures": {"rim": "minecraft:block/dark_oak_planks", "spoke": "minecraft:block/spruce_planks", "paddle": "minecraft:block/spruce_planks",
                      "hub": "minecraft:block/stripped_dark_oak_log", "particle": "minecraft:block/spruce_planks"}, "elements": els}
    write(os.path.join(MOVING, WHEEL + "_0.json"), m)
    write(os.path.join(MOVING, WHEEL + "_still.json"), {"textures": {"particle": "minecraft:block/spruce_planks"}, "elements": []})
    write(os.path.join(OUT, "models", "item", WHEEL + ".json"), {"parent": "nightblock:block/moving/" + WHEEL + "_0",
          "display": {"gui": {"rotation": [15, 25, 0], "scale": [0.42] * 3}, "ground": {"scale": [0.3] * 3}, "fixed": {"scale": [0.45] * 3}}})
    write(os.path.join(OUT, "blockstates", WHEEL + ".json"), {"variants": {"facing=" + f: {"model": "nightblock:block/moving/" + WHEEL + "_still"}
          for f in ("north", "east", "south", "west")}})
    p = os.path.join(OUT, "lang", "en_us.json")
    raw = open(p, encoding="utf-8", newline="").read()
    if '"block.nightblock.%s"' % WHEEL not in raw:
        i = raw.index("{") + 1
        nl = "\r\n" if "\r\n" in raw else "\n"
        ind = re.match(r"\s*", raw[i:]).group(0).replace("\r", "").replace("\n", "") or "  "
        open(p, "w", encoding="utf-8", newline="").write(raw[:i] + nl + ind + '"block.nightblock.%s": "Water Wheel",' % WHEEL + raw[i:])
    # It turns the way the overflow runs; its hub is three and a half blocks over its own block's foot.
    return (WHEEL, "spin", "z", 1, 14.0, [8, 56, 8], 108, SCALE, [(WHEEL + "_0", [0, 0, 0])])


def num(v):
    return ("%.3f" % v).rstrip("0").rstrip(".") + "F"


def main():
    for f in glob.glob(os.path.join(MOVING, "*.json")):
        os.remove(f)
    rows = split() + [wheel()]
    lines = []
    for prop, motion, axis, amp, secs, at, size, scale, parts in rows:
        lines.append('            {"%s", "%s", \'%s\', new float[]{%s}, new String[]{%s}, new int[][]{%s}},' % (
            prop, motion, axis, ", ".join(num(v) for v in [amp, secs] + list(at) + [size, scale]),
            ", ".join('"%s"' % n for n, _ in parts), ", ".join("{%d, %d, %d}" % tuple(c) for _, c in parts)))
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write('''package dev.nightblock;

/** What moves on the props. Made by tools/make_moving_props.py: change it there. */
final class MotionList {
    private MotionList() {}

    /** Prop, motion, axis, {how much, seconds, pivot x, y, z (sixteenths, facing north), size, scale}, its models, the cell each is drawn from. */
    static final Object[][] ALL = {
%s
    };
}
''' % "\n".join(lines))
    print(len(rows), "moving pieces on", len({r[0] for r in rows}), "props")


if __name__ == "__main__":
    main()
