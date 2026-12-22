"""Makes the destination starter kit: the Tiled tileset (png + tsx) and the example map(s), into
src/main/resources/assets/nightblock/destinations/. The game copies them to config/nightblock/destinations/ on first
start, where they can be opened in Tiled (https://www.mapeditor.org) and changed.

Run: python tools/make_destination_maps.py
"""
import json
import os
import sys

from PIL import Image, ImageDraw

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "nightblock", "destinations")

# Tile ids (0-based, the order Destinations.java reads them in).
TILES = [
    ("ground", (92, 140, 64)), ("path", (196, 170, 120)), ("water", (60, 110, 200)), ("void", (20, 20, 24)),
    ("floor", (140, 100, 60)), ("rubble", (130, 130, 125)),
    ("wall", (70, 70, 78)), ("hedge", (30, 80, 40)), ("fence", (120, 80, 40)), ("rock", (105, 100, 95)),
    ("lowwall", (165, 165, 170)),
] + [("height %d" % n, (230 - n * 20, 200 - n * 14, 60 + n * 18)) for n in range(1, 9)]
GROUND, PATH, WATER, VOID, FLOOR, RUBBLE, WALL, HEDGE, FENCE, ROCK, LOWWALL = range(11)
H = lambda n: 10 + n  # height n (1-8)
COLS = 8
TS = 16


def tileset():
    rows = (len(TILES) + COLS - 1) // COLS
    img = Image.new("RGBA", (COLS * TS, rows * TS), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    for i, (name, col) in enumerate(TILES):
        x, y = (i % COLS) * TS, (i // COLS) * TS
        d.rectangle([x, y, x + TS - 1, y + TS - 1], fill=col + (255,))
        if name == "void":
            d.line([x, y, x + TS - 1, y + TS - 1], fill=(90, 40, 40, 255))
            d.line([x + TS - 1, y, x, y + TS - 1], fill=(90, 40, 40, 255))
        elif name == "fence":
            d.rectangle([x, y + 6, x + TS - 1, y + 9], fill=(70, 45, 20, 255))
        elif name == "hedge":
            for k in range(0, TS, 4):
                d.ellipse([x + k, y + (k * 7) % 12, x + k + 4, y + (k * 7) % 12 + 4], fill=(50, 110, 55, 255))
        elif name == "wall":
            for k in range(2, TS, 5):
                d.line([x, y + k, x + TS - 1, y + k], fill=(50, 50, 55, 255))
        elif name.startswith("height"):
            d.text((x + 4, y + 2), name.split()[1], fill=(0, 0, 0, 255))
        d.rectangle([x, y, x + TS - 1, y + TS - 1], outline=(0, 0, 0, 90))
    img.save(os.path.join(OUT, "nightblock_tiles.png"))
    tiles = "\n".join(
        ' <tile id="%d">\n  <properties>\n   <property name="name" value="%s"/>\n  </properties>\n </tile>' % (i, n)
        for i, (n, _) in enumerate(TILES))
    with open(os.path.join(OUT, "nightblock_tiles.tsx"), "w", newline="\n") as f:
        f.write('<?xml version="1.0" encoding="UTF-8"?>\n'
                '<tileset version="1.10" name="nightblock_tiles" tilewidth="16" tileheight="16" tilecount="%d" columns="%d">\n'
                ' <image source="nightblock_tiles.png" width="%d" height="%d"/>\n%s\n</tileset>\n'
                % (len(TILES), COLS, img.width, img.height, tiles))


class Map:
    def __init__(self, w, h):
        self.w, self.h = w, h
        self.layers = {k: [None] * (w * h) for k in ("ground", "walls", "height", "elevation")}
        self.objects = []

    def put(self, layer, x, z, v):
        if 0 <= x < self.w and 0 <= z < self.h:
            self.layers[layer][z * self.w + x] = v

    def rect(self, layer, x0, z0, x1, z1, v):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                self.put(layer, x, z, v)

    def box(self, layer, x0, z0, x1, z1, v):
        for x in range(x0, x1 + 1):
            self.put(layer, x, z0, v)
            self.put(layer, x, z1, v)
        for z in range(z0, z1 + 1):
            self.put(layer, x0, z, v)
            self.put(layer, x1, z, v)

    def mark(self, kind, x, z, **props):
        self.objects.append((kind, x, z, props))

    def save(self, name, props):
        layers = []
        lid = 1
        for k in ("ground", "elevation", "walls", "height"):
            data = [0 if v is None else v + 1 for v in self.layers[k]]
            layers.append({"id": lid, "name": k, "type": "tilelayer", "width": self.w, "height": self.h, "x": 0, "y": 0,
                           "opacity": 1 if k in ("ground", "walls") else 0.6, "visible": True, "data": data})
            lid += 1
        objs = []
        for i, (kind, x, z, p) in enumerate(self.objects):
            o = {"id": i + 1, "name": kind, "type": kind, "x": x * TS + TS / 2, "y": z * TS + TS / 2, "width": 0, "height": 0,
                 "rotation": 0, "visible": True, "point": True}
            if p:
                o["properties"] = [{"name": a, "type": "string", "value": str(b)} for a, b in p.items()]
            objs.append(o)
        layers.append({"id": lid, "name": "markers", "type": "objectgroup", "draworder": "topdown", "x": 0, "y": 0,
                       "opacity": 1, "visible": True, "objects": objs})
        doc = {"type": "map", "version": "1.10", "tiledversion": "1.10.2", "orientation": "orthogonal", "renderorder": "right-down",
               "width": self.w, "height": self.h, "tilewidth": TS, "tileheight": TS, "infinite": False,
               "nextlayerid": lid + 1, "nextobjectid": len(objs) + 1,
               "properties": [{"name": a, "type": "string", "value": str(b)} for a, b in props.items()],
               "tilesets": [{"firstgid": 1, "source": "nightblock_tiles.tsx"}], "layers": layers}
        with open(os.path.join(OUT, name + ".tmj"), "w", newline="\n") as f:
            json.dump(doc, f, indent=1)


def waystation():
    """The Waystation (the Old Road): a coaching inn fallen into ruin, two cells long. The merchant has set up inside
    the inn's broken hall; the yard has a well among the hedges, a terrace, a shrine nook and a cart yard."""
    m = Map(48, 20)
    m.rect("ground", 0, 0, 47, 19, GROUND)
    # A ragged outline: the corners and some of the rim fall away.
    for x, z in [(0, 0), (1, 0), (0, 1), (47, 0), (46, 0), (47, 1), (0, 19), (1, 19), (0, 18), (47, 19), (46, 19), (47, 18),
                 (12, 0), (13, 0), (27, 0), (28, 19), (29, 19), (0, 4), (47, 15), (20, 19), (21, 19)]:
        m.put("ground", x, z, VOID)
    # The road through, west to east, and the way south from the cart yard.
    m.rect("ground", 0, 9, 47, 11, PATH)
    m.rect("ground", 37, 11, 39, 19, PATH)
    for x in range(2, 46, 7):
        m.put("ground", x, 8, RUBBLE)
    # The inn: walls 4 high, broken down in places; a floor of boards; the door on the yard side.
    m.rect("ground", 29, 2, 44, 6, FLOOR)
    m.box("walls", 28, 1, 45, 7, WALL)
    for x in (36, 37):
        m.put("walls", x, 7, None)  # the door
    for x, hh in [(28, 2), (29, 2), (45, 3), (33, 1), (40, 2), (41, 1)]:
        m.put("height", x, 1, H(hh))
    for z in range(2, 6):
        m.put("height", 45, z, H(3))
    m.put("walls", 45, 4, None)
    m.put("ground", 46, 4, RUBBLE)  # a hole in the end wall, and the rubble out of it
    m.mark("shop", 36, 3, facing="s")  # the merchant, at the back of the hall, facing the door
    m.mark("lamp", 30, 3)
    m.mark("lamp", 43, 3)
    m.mark("prop", 31, 5)
    m.mark("prop", 42, 5)
    # Gun boards hang on the inn's yard wall either side of the door.
    m.mark("weapon_wall", 31, 8, facing="s")
    m.mark("weapon_wall", 42, 8, facing="s")
    # The terrace: a step up, low walls round it, the chest at the back.
    m.rect("elevation", 15, 1, 24, 6, H(1))
    m.rect("ground", 15, 1, 24, 6, FLOOR)
    m.box("walls", 14, 1, 25, 7, LOWWALL)
    for x in (19, 20):
        m.put("walls", x, 7, None)
    m.mark("chest", 23, 2, facing="s")
    m.mark("tree", 16, 2)
    m.mark("lamp", 24, 6)
    # The shrine nook, west of the terrace: walls on three sides, the vending spot inside.
    m.box("walls", 3, 2, 9, 6, WALL)
    for x in range(4, 9):
        m.put("walls", x, 6, None)
    m.rect("ground", 4, 3, 8, 5, FLOOR)
    m.mark("vending", 6, 3, facing="s")
    m.mark("lamp", 4, 5)
    # The garden south-west: hedges round a well.
    m.box("walls", 12, 13, 25, 18, HEDGE)
    for x in (18, 19):
        m.put("walls", x, 13, None)
    m.box("walls", 16, 15, 21, 17, HEDGE)
    for z in (16,):
        m.put("walls", 16, z, None)
    m.rect("ground", 18, 16, 19, 16, WATER)
    m.box("walls", 17, 15, 20, 17, LOWWALL)
    m.rect("walls", 18, 16, 19, 16, None)
    m.put("walls", 17, 16, None)
    m.mark("prop", 14, 15)
    m.mark("prop", 23, 17)
    m.mark("tree", 3, 15)
    m.mark("tree", 9, 17)
    # The cart yard south-east: fences, rubble, a lamp at the gate south.
    m.box("walls", 29, 13, 46, 18, FENCE)
    for x in (37, 38, 39):
        m.put("walls", x, 13, None)
        m.put("walls", x, 18, None)
    m.rect("ground", 31, 14, 35, 17, RUBBLE)
    m.mark("prop", 32, 15, name="", big="true")
    m.mark("prop", 44, 16)
    m.mark("lamp", 36, 17)
    m.mark("lamp", 40, 17)
    # Lamps along the road, and odds and ends.
    for x in (5, 26, 46):
        m.mark("lamp", x, 12)
    m.mark("prop", 12, 8)
    m.mark("prop", 27, 12)
    # The ways in: the road west and east, and south out of the cart yard.
    m.mark("entrance", 0, 10)
    m.mark("entrance", 47, 10)
    m.mark("entrance", 38, 19)
    # Where monsters come in: "spawn" like a road's end, any time; "ambush" only while someone is inside the place -
    # out of the garden's far corner, through the hole in the inn's end wall, from behind the terrace.
    m.mark("spawn", 24, 0)
    m.mark("spawn", 46, 17)
    m.mark("ambush", 2, 17)
    m.mark("ambush", 46, 3)
    m.mark("ambush", 24, 8)
    m.mark("ambush", 33, 16)
    m.save("waystation", {"cell": 28, "gap": 8})


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    tileset()
    waystation()
    print("wrote", os.path.abspath(OUT))
