"""The shared parts of the destination maps: the tile ids, the tileset (png + tsx) and Map, which a zone's file
(tools/destinations/<zone>.py) uses to lay its maps out and save them as Tiled .tmj files. See make_destination_maps.py.
"""
import json
import os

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


