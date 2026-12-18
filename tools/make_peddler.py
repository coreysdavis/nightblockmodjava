"""
The Peddler: Nightblock's own shopkeeper figure. A short hooded traveller bent under a pack as big as they are, with
a lantern on a crooked staff. Nobody has seen the face: only two warm eyes in the hood.

This script is the one place the figure is described. It writes
  src/main/java/dev/nightblock/PeddlerMesh.java          the boxes (do not edit by hand)
  assets/nightblock/textures/entity/peddler*.png          a skin per colourway, and one glow map for eyes and lantern

Run:  python tools/make_peddler.py
"""
import os, random
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "nightblock", "textures", "entity")
JAVA = os.path.join(ROOT, "src", "main", "java", "dev", "nightblock", "PeddlerMesh.java")
W = H = 128

# name, parent, pivot (from the parent's pivot), box corner (from own pivot), size, puff, rotation (radians)
PARTS = [
    ("robe",      None,        (0, 24, 0),      (-6, -10, -5),   (12, 10, 10), 0.0,  (0, 0, 0)),
    ("torso",     None,        (0, 14, 0),      (-5, -10, -4),   (10, 10, 8),  0.0,  (0.22, 0, 0)),
    ("head",      "torso",     (0, -10, -1),    (-4, -8, -4),    (8, 8, 8),    0.0,  (-0.12, 0, 0)),
    ("hood",      "head",      (0, 0, 0),       (-4, -8, -4),    (8, 8, 8),    0.9,  (0, 0, 0)),
    ("hood_tip",  "head",      (0, -7, 3),      (-2, -2, 0),     (4, 4, 5),    0.0,  (-0.55, 0, 0)),
    ("scarf",     "head",      (0, 0, 0),       (-5, -2, -5),    (10, 3, 10),  0.0,  (0, 0, 0)),
    ("right_arm", "torso",     (-6, -8, 0),     (-2, -1, -2),    (3, 10, 4),   0.0,  (-0.95, 0, 0)),
    ("staff",     "right_arm", (-0.5, 8, 0),    (-0.5, -24, -0.5), (1, 32, 1), 0.0,  (0.73, 0, 0)),
    ("hook",      "staff",     (0, -24, 0),     (-0.5, 0, -5),   (1, 1, 5),    0.0,  (0, 0, 0)),
    ("lantern",   "hook",      (0, 1, -4),      (-1.5, 0, -1.5), (3, 4, 3),    0.0,  (0, 0, 0)),
    ("left_arm",  "torso",     (6, -8, 0),      (-1, -1, -2),    (3, 10, 4),   0.0,  (-0.35, 0, 0)),
    ("pack",      "torso",     (0, -9, 4),      (-6, -3, 0),     (12, 13, 7),  0.0,  (-0.10, 0, 0)),
    ("bedroll",   "pack",      (0, 0, 0),       (-7, -7, 1),     (14, 4, 4),   0.0,  (0, 0, 0)),
    ("crate",     "pack",      (0, 0, 0),       (-4, 1, 7),      (8, 7, 3),    0.0,  (0, 0, 0)),
    ("pot",       "pack",      (7, 1, 3),       (-1.5, 0, -1.5), (3, 3, 3),    0.0,  (0, 0, 0)),
    ("pan",       "pack",      (-6.5, 0, 3),    (-0.5, 0, -2),   (1, 6, 4),    0.0,  (0, 0, 0)),
]

# Colourways: cloak, hood, scarf. The first is the plain Peddler.
LOOKS = {
    "peddler":        ((74, 82, 58),   (52, 58, 44),   (150, 52, 44)),
    "peddler_smith":  ((70, 66, 66),   (44, 42, 44),   (198, 110, 40)),
    "peddler_brewer": ((84, 58, 92),   (56, 40, 66),   (80, 170, 120)),
    "peddler_farmer": ((120, 98, 58),  (90, 72, 44),   (96, 140, 62)),
    "peddler_gunner": ((58, 70, 84),   (40, 48, 60),   (196, 168, 70)),
    "peddler_star":   ((60, 54, 96),   (38, 34, 70),   (230, 214, 130)),
}


def pack_uv():
    """A shelf packer: each box needs 2d+2w by d+h on the sheet."""
    uv, x, y, row = {}, 0, 0, 0
    order = sorted(PARTS, key=lambda p: -(p[4][1] + p[4][2]))
    for name, _, _, _, (w, h, d), _, _ in order:
        fw, fh = 2 * d + 2 * w, d + h
        if x + fw > W:
            x, y, row = 0, y + row + 1, 0
        uv[name] = (x, y)
        x += fw + 1
        row = max(row, fh)
    assert y + row <= H, "sheet too small"
    return uv


UV = pack_uv()
SIZE = {p[0]: p[4] for p in PARTS}


def faces(name):
    u, v = UV[name]
    w, h, d = SIZE[name]
    return {
        "top": (u + d, v, w, d), "bottom": (u + d + w, v, w, d),
        "right": (u, v + d, d, h), "front": (u + d, v + d, w, h),
        "left": (u + d + w, v + d, d, h), "back": (u + 2 * d + w, v + d, w, h),
    }


class Sheet:
    def __init__(self, seed):
        self.img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        self.rng = random.Random(seed)

    def put(self, rect, x, y, c):
        rx, ry, rw, rh = rect
        if 0 <= x < rw and 0 <= y < rh:
            self.img.putpixel((rx + x, ry + y), tuple(max(0, min(255, int(k))) for k in c[:3]) + (255,))

    def hole(self, rect, x, y):
        rx, ry, rw, rh = rect
        if 0 <= x < rw and 0 <= y < rh:
            self.img.putpixel((rx + x, ry + y), (0, 0, 0, 0))

    def fill(self, rect, c, noise=9, shade=True):
        rx, ry, rw, rh = rect
        for y in range(rh):
            for x in range(rw):
                n = self.rng.randint(-noise, noise)
                k = 1.0
                if shade and (x == 0 or x == rw - 1 or y == rh - 1):
                    k = 0.86
                self.put(rect, x, y, [(v + n) * k for v in c])

    def all(self, name, c, noise=9):
        for r in faces(name).values():
            self.fill(r, c, noise)

    def sides(self, name):
        f = faces(name)
        return [f["right"], f["front"], f["left"], f["back"]]

    def row(self, rect, y, c, noise=5):
        for x in range(rect[2]):
            self.put(rect, x, y, [v + self.rng.randint(-noise, noise) for v in c])

    def col(self, rect, x, c, noise=5):
        for y in range(rect[3]):
            self.put(rect, x, y, [v + self.rng.randint(-noise, noise) for v in c])


def dark(c, k=0.7):
    return tuple(v * k for v in c)


def light(c, k=1.25):
    return tuple(min(255, v * k) for v in c)


WRAP = (176, 160, 126)      # bandaged hands
LEATHER = (104, 72, 44)
STRAP = (60, 42, 28)
BRASS = (204, 164, 72)
WOOD = (122, 92, 56)
IRON = (86, 88, 94)
COPPER = (176, 104, 62)
GLASS = (255, 214, 110)
EYE = (255, 196, 84)
VOID = (14, 12, 16)


def paint(cloak, hood, scarf, seed):
    t = Sheet(seed)
    rng = t.rng

    # The robe: a bell of patched cloth with a frayed, darker hem.
    for name in ("robe", "torso"):
        t.all(name, cloak)
    for r in t.sides("robe"):
        t.row(r, r[3] - 1, dark(cloak, 0.55))
        t.row(r, r[3] - 2, dark(cloak, 0.75))
        for x in range(r[2]):                       # the fray
            if rng.random() < 0.3:
                t.hole(r, x, r[3] - 1)
        for x in range(1, r[2], 4):                 # folds
            for y in range(r[3] - 2):
                if rng.random() < 0.8:
                    t.put(r, x, y, dark(cloak, 0.84))
    f = faces("robe")
    for (px, py, c) in ((2, 2, light(cloak, 1.3)), (8, 4, dark(scarf, 0.8))):    # two patches on the front
        for y in range(3):
            for x in range(3):
                t.put(f["front"], px + x, py + y, [v + rng.randint(-6, 6) for v in c])
        t.put(f["front"], px, py, STRAP)
        t.put(f["front"], px + 2, py + 2, STRAP)
    # Torso: a rope belt at the bottom, and the pack's straps crossing the chest.
    for r in t.sides("torso"):
        t.row(r, r[3] - 2, (150, 130, 90))
        t.row(r, r[3] - 1, dark(cloak, 0.7))
    f = faces("torso")
    for y in range(f["front"][3] - 2):
        t.put(f["front"], 1 + (y // 3), y, STRAP)
        t.put(f["front"], f["front"][2] - 2 - (y // 3), y, STRAP)
    t.put(f["front"], 4, 4, BRASS)
    t.put(f["front"], 5, 4, BRASS)
    t.put(f["front"], 5, 8, (150, 130, 90))         # the belt's knot, with one end hanging
    t.put(f["front"], 5, 9, (150, 130, 90))

    # The head is only a shadow with two eyes: the hood stands off it, open at the front.
    t.all("head", VOID, 3)
    f = faces("head")
    for (x, y) in ((1, 3), (2, 3), (5, 3), (6, 3), (1, 4), (2, 4), (5, 4), (6, 4)):
        t.put(f["front"], x, y, EYE)
    for (x, y) in ((2, 4), (5, 4)):
        t.put(f["front"], x, y, (255, 240, 190))
    t.all("hood", hood)
    f = faces("hood")
    for y in range(1, 7):                           # the opening
        for x in range(1, 7):
            t.hole(f["front"], x, y)
    for x in range(8):                              # its rim, a lighter stitched band
        t.put(f["front"], x, 0, light(hood, 1.35))
    for y in range(8):
        t.put(f["front"], 0, y, light(hood, 1.2))
        t.put(f["front"], 7, y, light(hood, 1.2))
    for r in (f["left"], f["right"], f["back"], f["top"]):
        for x in range(2, r[2], 3):
            for y in range(r[3]):
                if rng.random() < 0.6:
                    t.put(r, x, y, dark(hood, 0.85))
    t.all("hood_tip", dark(hood, 0.9))
    t.fill(faces("hood_tip")["back"], scarf)        # a tassel of the scarf's colour at the very end
    t.all("scarf", scarf)
    for r in t.sides("scarf"):
        t.row(r, 1, dark(scarf, 0.75))
        for x in range(0, r[2], 3):
            t.put(r, x, 0, light(scarf, 1.2))

    # Arms: wide sleeves, a darker cuff, and wrapped hands.
    for name in ("right_arm", "left_arm"):
        t.all(name, dark(cloak, 0.92))
        for r in t.sides(name):
            t.row(r, 6, dark(cloak, 0.6))
            for y in (7, 8, 9):
                t.row(r, y, WRAP if y != 8 else dark(WRAP, 0.85))
        t.fill(faces(name)["bottom"], WRAP)

    # The staff: knotty wood, bound with cord where the hand holds it.
    t.all("staff", WOOD)
    for r in t.sides("staff"):
        for y in range(r[3]):
            if y % 5 == 2:
                t.put(r, 0, y, dark(WOOD, 0.7))
        for y in (22, 23, 25, 26):
            t.put(r, 0, y, (150, 130, 90))
    t.all("hook", dark(WOOD, 0.85))
    t.all("lantern", IRON)
    for r in t.sides("lantern"):
        t.put(r, 1, 1, GLASS)
        t.put(r, 1, 2, light(GLASS, 1.1))
    t.fill(faces("lantern")["bottom"], dark(IRON, 0.7))

    # The pack: leather, two buckled straps down the back, pockets on the sides.
    t.all("pack", LEATHER)
    f = faces("pack")
    for x in (2, 9):
        t.col(f["back"], x, STRAP)
        t.put(f["back"], x, 4, BRASS)
    t.row(f["back"], 0, dark(LEATHER, 0.7))
    for r in (f["left"], f["right"]):
        for y in range(6, 12):
            for x in range(1, r[2] - 1):
                t.put(r, x, y, [v + rng.randint(-5, 5) for v in dark(LEATHER, 0.82)])
        t.row(r, 6, STRAP)
        t.put(r, r[2] // 2, 7, BRASS)
    t.fill(f["top"], dark(LEATHER, 0.8))
    # The bedroll: striped blanket, rolled; the ends show the spiral.
    t.all("bedroll", (150, 150, 140))
    f = faces("bedroll")
    for r in (f["front"], f["back"], f["top"], f["bottom"]):
        for x in range(r[2]):
            if x % 4 in (1, 2):
                t.col(r, x, scarf)
        t.col(r, 3, STRAP)
        t.col(r, r[2] - 4, STRAP)
    for r in (f["left"], f["right"]):
        t.fill(r, (130, 130, 120))
        for (x, y) in ((1, 1), (2, 1), (2, 2), (1, 2)):
            t.put(r, x, y, dark((130, 130, 120), 0.7))
    # The crate strapped behind: planks, a darker frame, a stencilled mark.
    t.all("crate", WOOD)
    f = faces("crate")
    r = f["back"]
    for x in range(r[2]):
        t.put(r, x, 0, dark(WOOD, 0.65))
        t.put(r, x, r[3] - 1, dark(WOOD, 0.65))
    for y in range(r[3]):
        t.put(r, 0, y, dark(WOOD, 0.65))
        t.put(r, r[2] - 1, y, dark(WOOD, 0.65))
    for (x, y) in ((3, 2), (4, 2), (3, 3), (4, 3), (3, 4), (4, 4)):
        t.put(r, x, y, scarf)
    t.all("pot", COPPER)
    for r in t.sides("pot"):
        t.row(r, 0, dark(COPPER, 0.7))
        t.put(r, 1, 1, light(COPPER, 1.3))
    t.all("pan", IRON)
    for r in (faces("pan")["left"], faces("pan")["right"]):
        for (x, y) in ((1, 1), (2, 1), (1, 2), (2, 2), (1, 3), (2, 3)):
            t.put(r, x, y, dark(IRON, 0.7))
    return t


def glow():
    """Blank except the eyes and the lantern's glass: drawn again fully lit."""
    img = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    f = faces("head")["front"]
    for (x, y) in ((1, 3), (2, 3), (5, 3), (6, 3), (1, 4), (2, 4), (5, 4), (6, 4)):
        img.putpixel((f[0] + x, f[1] + y), EYE + (255,))
    fs = faces("lantern")
    for k in ("right", "front", "left", "back"):
        r = fs[k]
        img.putpixel((r[0] + 1, r[1] + 1), GLASS + (255,))
        img.putpixel((r[0] + 1, r[1] + 2), GLASS + (255,))
    return img


def num(v):
    return ("%sF" % (float(v),))


def java():
    out = ["package dev.nightblock;", "",
           "import net.minecraft.client.model.geom.PartPose;",
           "import net.minecraft.client.model.geom.builders.CubeDeformation;",
           "import net.minecraft.client.model.geom.builders.CubeListBuilder;",
           "import net.minecraft.client.model.geom.builders.LayerDefinition;",
           "import net.minecraft.client.model.geom.builders.MeshDefinition;",
           "import net.minecraft.client.model.geom.builders.PartDefinition;", "",
           "/** Client only. The Peddler's boxes. Written by tools/make_peddler.py: change it there, not here. */",
           "final class PeddlerMesh {",
           "    private PeddlerMesh() {}", "",
           "    static final String[] LOOKS = {" + ", ".join('"%s"' % k for k in LOOKS) + "};", "",
           "    static LayerDefinition create() {",
           "        MeshDefinition mesh = new MeshDefinition();",
           "        PartDefinition root = mesh.getRoot();"]
    for name, parent, piv, org, size, puff, rot in PARTS:
        u, v = UV[name]
        out.append('        PartDefinition %s = %s.addOrReplaceChild("%s", CubeListBuilder.create().texOffs(%d, %d).addBox(%s, %s, %s, %s, %s, %s, new CubeDeformation(%s)),'
                   % (name, parent or "root", name, u, v, num(org[0]), num(org[1]), num(org[2]), num(size[0]), num(size[1]), num(size[2]), num(puff)))
        out.append("                PartPose.offsetAndRotation(%s, %s, %s, %s, %s, %s));" % tuple(num(x) for x in piv + rot))
    out += ["        return LayerDefinition.create(mesh, %d, %d);" % (W, H), "    }", "}", ""]
    open(JAVA, "w", encoding="utf-8", newline="\n").write("\n".join(out))


if __name__ == "__main__":
    os.makedirs(TEX, exist_ok=True)
    for i, (name, (cloak, hood, scarf)) in enumerate(LOOKS.items()):
        paint(cloak, hood, scarf, 900 + i).img.save(os.path.join(TEX, name + ".png"))
    glow().save(os.path.join(TEX, "peddler_eyes.png"))
    java()
    print("wrote", len(LOOKS), "skins, the glow map and PeddlerMesh.java")
