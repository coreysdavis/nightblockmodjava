"""More of the Crypt (0.172.0), for the Undercroft: its doors and barred arches, what burns on its walls and floors, its
railings, carved panels and drains, the great face in the floor, and one of the dead who was not wrapped well enough.
From the crypt concept art, in tools/make_crypt.py's stone, terracotta and wax. The front of each faces north; what hangs
on a wall has its back to the south edge of its block, so it faces the way a ladder there would.

Run from the project folder:  python tools/make_undercroft.py
Writes  assets/nightblock/models/block/<name>.json (and <name>_x_y_z.json for a tall one's slice), textures/block/<name>.png,
        blockstates/<name>.json, models/item/<name>.json, the names into lang/en_us.json,
        src/main/java/dev/nightblock/UndercroftList.java
"""
import json, math, os
import make_foundry as mf
import make_machines as mm
import make_props as mp
from make_machines import mul, mix, SHADE
from make_crypt import (Crypt, CryptBig, STONE, STONED, STONEL, TERRA, TERRAD, BONE, SOCKET, IRON, BRONZE, FLAME)

OUT = mp.OUT
JAVA = os.path.join(mp.HERE, "..", "src", "main", "java", "dev", "nightblock", "UndercroftList.java")

WOOD = (92, 68, 46)
STEEL = (126, 140, 142)
SKIN = (186, 192, 190)
NAIL = (52, 44, 48)
LINEN = (188, 178, 154)
LINEND = (138, 126, 104)
CORD = (92, 66, 46)
EYE = (246, 240, 206)


class Box(Crypt):
    def model(self):
        m = super().model()
        m["credit"] = "Nightblock - made with tools/make_undercroft.py"
        # What burns is bright however dark the room is (Forge's per-element light).
        assert len(m["elements"]) == len(self.parts)
        for e, p in zip(m["elements"], self.parts):
            if p.name.startswith(("fire", "glass", "eye")):
                e["forge_data"] = {"block_light": 15, "sky_light": 15}
                e["shade"] = False
        return m


def slab(m, p, c, joint=0.7, seam=True):
    """One dressed stone: flat, a lighter edge above, a dark joint round it."""
    for f in SHADE:
        r = p.rect(f)
        m.fill(r, mul(c, SHADE[f]), 5)
        for x in range(r[2]):
            m.put(r, x, 0, mul(c, SHADE[f] * 1.14))
            m.put(r, x, r[3] - 1, mul(c, SHADE[f] * joint))
        for y in range(r[3] if seam else 0):
            m.put(r, 0, y, mul(c, SHADE[f] * 1.05))
            m.put(r, r[2] - 1, y, mul(c, SHADE[f] * joint))


# ---------------------------------------------------------------- on a wall

def sconce(name, title, seed, lit):
    m = Box(name, title, seed, 10 if lit else 0)
    m.metal(m.part("plate", 4, 3, 14.5, 8, 9, 1.5), IRON, 0.2, 0)
    m.metal(m.part("boss", 6, 5, 13.5, 4, 5, 1), mul(IRON, 1.3), 0.1, 0)
    m.metal(m.part("arm", 7, 5, 7, 2, 2, 7), IRON, 0.2, 0)
    m.metal(m.part("cup", 5.5, 6, 5.5, 5, 2, 5), BRONZE, 0.2, 0)
    m.plain(m.part("haft", 6.5, 8, 6.5, 3, 4, 3), WOOD, 6, "wood")
    if lit:
        m.flame(m.part("fire", 5.5, 12, 5.5, 5, 3, 5))
        m.flame(m.part("fire2", 6.5, 15, 6.5, 3, 2, 3))
        m.flame(m.part("fire3", 7, 17, 7.5, 1, 1.5, 1))
    else:
        m.plain(m.part("burnt", 6, 12, 6, 4, 2, 4), (34, 30, 30), 6)
    return m


def wall_sconce():
    return sconce("wall_sconce", "Crypt Torch", 921, True)


def cold_sconce():
    return sconce("cold_sconce", "Burnt-Out Crypt Torch", 921, False)


def crypt_lantern():
    """A heavy iron lantern hung on a bracket, a small skull under it for a weight."""
    m = Box("crypt_lantern", "Crypt Lantern", 922, 12)
    m.metal(m.part("plate", 5, 5, 14.5, 6, 10, 1.5), IRON, 0.2, 0)
    m.metal(m.part("arm", 7, 14, 5, 2, 1.5, 10), IRON, 0.2, 0)
    m.metal(m.part("stay", 7.5, 9, 13, 1, 5, 1), IRON, 0.2, 0)
    m.metal(m.part("roof", 3.5, 12, 3.5, 9, 1.5, 9), mul(IRON, 1.15), 0.15, 0)
    m.flame(m.part("glass", 5, 6, 5, 6, 6, 6))
    for i, (x, z) in enumerate(((4, 4), (11, 4), (4, 11), (11, 11))):
        m.metal(m.part("post%d" % i, x, 6, z, 1, 6, 1), IRON, 0.15, 0)
    m.metal(m.part("floor", 3.5, 4.5, 3.5, 9, 1.5, 9), IRON, 0.15, 0)
    s = m.part("skull", 6, 1, 6, 4, 3.5, 4)
    m.bone(s)
    r = s.rect("north")
    for x in (0, 3):
        m.put(r, x, 1, SOCKET)
    m.put(r, 0, 2, SOCKET)
    m.put(r, 3, 2, SOCKET)
    m.put(r, 1, 3, SOCKET)
    m.put(r, 2, 3, SOCKET)
    return m


def carved_panel():
    """Terracotta faces let into a stone pier, one above another. They stack: a pier as tall as you like."""
    m = Box("carved_panel", "Carved Faces", 923, 0)
    m.stone(m.part("back", 0, 0, 12, 16, 16, 4), STONED, False, 0)
    for i, x in enumerate((0, 13)):
        slab(m, m.part("side%d" % i, x, 0, 10, 3, 16, 2), STONE)
    for i, y in enumerate((0, 8)):
        p = m.part("face%d" % i, 3, y + 0.5, 10.5, 10, 7, 1.5)
        m.plain(p, TERRA, 6)
        r = p.rect("north")
        dark = mul(TERRAD, 0.38)
        for x in (1, 2, 3, 6, 7, 8):          # the sockets
            for yy in (1, 2, 3):
                m.put(r, x, yy, dark)
        m.put(r, 4, 3, dark)
        m.put(r, 5, 3, dark)
        for x in range(2, 8):                 # the mouth, open
            m.put(r, x, 5, dark if x % 2 == 0 else mul(TERRA, 1.25))
    return m


# ---------------------------------------------------------------- on the floor

def candle_cluster():
    """Candles stood straight on the floor in their own spilled wax, thick ones and thin ones."""
    m = Box("candle_cluster", "Floor Candles", 924, 10)
    m.wax(m.part("pool", 2, 0, 3, 11, 0.5, 10))
    m.wax(m.part("pool2", 4, 0, 1.5, 6, 0.75, 13))
    for i, (x, z, w, h) in enumerate(((3, 9, 3, 9), (8, 8, 3, 6), (5, 4, 2, 4), (10, 4, 2, 7), (11, 11, 2, 3), (8, 12, 1, 5))):
        m.wax(m.part("wax%d" % i, x, 0, z, w, h, w))
        f = 1 if w < 3 else 1.5
        m.flame(m.part("fire%d" % i, x + (w - f) / 2, h, z + (w - f) / 2, f, 1.5, f))
    return m


def terra_baluster():
    """A length of the terracotta railing: a stone rail, two turned posts. Pieces side by side make one railing."""
    m = Box("terra_baluster", "Terracotta Railing", 925, 0)
    slab(m, m.part("foot", 0, 0, 4, 16, 2, 8), TERRAD, seam=False)
    for i, x in enumerate((1.5, 9.5)):
        m.plain(m.part("low%d" % i, x + 0.5, 2, 5.5, 4, 2, 5), TERRA, 6)
        m.plain(m.part("belly%d" % i, x, 4, 5, 5, 4, 6), mul(TERRA, 1.08), 6)
        m.plain(m.part("neck%d" % i, x + 1, 8, 6, 3, 2, 4), TERRAD, 6)
        m.plain(m.part("top%d" % i, x + 0.5, 10, 5.5, 4, 2, 5), TERRA, 6)
    slab(m, m.part("rail", 0, 12, 3.5, 16, 3, 9), STONEL, seam=False)
    return m


def drain_arch():
    """A low drain at the foot of a wall. It is not empty."""
    m = Box("drain_arch", "Crypt Drain", 926, 0)
    dark = m.part("dark", 2, 0, 13, 12, 12, 3)
    m.plain(dark, (12, 11, 14), 2)
    for i, x in enumerate((5.5, 9)):          # two eyes, close together, low down
        m.plain(m.part("eye%d" % i, x, 4, 12.5, 1.5, 1, 0.5), EYE, 2)
    slab(m, m.part("jamb0", 0, 0, 10, 3, 8, 6), STONEL)
    slab(m, m.part("jamb1", 13, 0, 10, 3, 8, 6), STONEL)
    slab(m, m.part("haunch0", 1, 7, 10.25, 4, 4, 5.75, ([3, 9, 12], "z", -45)), STONE)
    slab(m, m.part("haunch1", 11, 7, 10.25, 4, 4, 5.75, ([13, 9, 12], "z", 45)), STONE)
    slab(m, m.part("key", 5, 10, 9.75, 6, 4, 6.25), STONEL)
    slab(m, m.part("fill0", 0, 8, 11, 5, 8, 5), STONED)
    slab(m, m.part("fill1", 11, 8, 11, 5, 8, 5), STONED)
    slab(m, m.part("fill2", 5, 14, 11, 6, 2, 5), STONED)
    for i, x in enumerate((4, 7.5, 11)):
        m.metal(m.part("bar%d" % i, x, 0, 11, 1, 10, 1), IRON, 0.5, 0)
    return m


SMALL = [wall_sconce, cold_sconce, crypt_lantern, carved_panel, candle_cluster, terra_baluster, drain_arch]


# ---------------------------------------------------------------- three blocks wide, three high

def ring(m, c, c2):
    """A round arch filling 3 x 3 blocks: jambs, a ring of wedge stones, and stone out to the corners behind it."""
    cx, cy, mid, z, d = 8.0, 24.0, 20.5, 3.0, 12
    for s, x in ((0, -16), (1, 25)):
        for i in range(3):
            proud = 0.4 * (i % 2)
            slab(m, m.part("jamb%d_%d" % (s, i), x, i * 8, z - proud, 7, 8, d), c if i % 2 else c2)
        m.plain(m.part("impost%d" % s, x + 0.5, 22, z + 1, 6, 6, d - 2), mul(c, 0.8), 5)
    for i, a in enumerate((-67.5, -45, -22.5, 0, 22.5, 45, 67.5)):
        t = math.radians(a)
        x, y = cx + mid * math.sin(t), cy + mid * math.cos(t)
        w, h, turn = (7, 10, 22.5 if a > 0 else -22.5) if abs(a) > 60 else (10, 7, -a)
        # Every other stone stands a little prouder, so no two faces lie in one plane.
        proud = 0.4 * (i % 2)
        slab(m, m.part("stone%d" % i, x - w / 2, y - h / 2, z - proud, w, h, d, ([x, y, z + d / 2], "z", turn) if turn else None),
             c2 if i % 2 else c)
    for k, y in enumerate((24, 30, 36, 42)):
        half = math.sqrt(max(0, 21.0 ** 2 - (y + 6 - cy) ** 2)) if y + 6 - cy < 21 else 0
        w = 24 - int(round(half))
        if w > 0:
            for s, x in ((0, -16), (1, 32 - w)):
                m.stone(m.part("fill%d_%d" % (k, s), x, y, 5, w, 6, 9), STONED, True, 0)


class DoorBig(CryptBig):
    """A door: its frame is the prop, and each of its moving parts is a model of its own (block/door/<name>_<part>) that
    CryptDoorsClient draws where it has got to. All of them share the one texture, and the item shows it whole, shut."""
    moving = None
    shown = None

    def part(self, name, *a, **k):
        p = super().part(name, *a, **k)
        p.group = self.moving
        return p

    def _elements(self):
        els = super()._elements()
        if self.shown == "all":
            return els
        return [e for e, p in zip(els, self.parts) if p.group == self.shown]

    def icon(self):
        self.shown = "all"
        try:
            return super().icon()
        finally:
            self.shown = None

    def movers(self):
        """One block down: a model can reach from a block below its own to two above, and these stand three high."""
        os.makedirs(os.path.join(OUT, "models", "block", "door"), exist_ok=True)
        for g in sorted({p.group for p in self.parts if p.group}):
            self.shown = g
            els = []
            for e in self._elements():
                e = dict(e, lo=[e["lo"][0], e["lo"][1] - 16, e["lo"][2]], hi=[e["hi"][0], e["hi"][1] - 16, e["hi"][2]])
                assert all(-16 <= v <= 32 for v in e["lo"] + e["hi"]), (self.name, e["name"])
                if e["rot"]:
                    o = e["rot"][0]
                    e["rot"] = ([o[0], o[1] - 16, o[2]], e["rot"][1], e["rot"][2])
                els.append(e)
            with open(os.path.join(OUT, "models", "block", "door", self.name + "_" + g + ".json"), "w", encoding="utf-8", newline="\n") as f:
                json.dump(self._json(els), f, indent=1)
        self.shown = None


def leaf_rows():
    """The opening's shape as stacked strips: y, height, half width (just reaching in under the ring)."""
    return ((0, 26, 17), (26, 6, 17), (32, 5, 15), (37, 4, 11))


def skull_door():
    """The great door: planks behind a cage of pale steel, and a steel skull with its mouth open where a lock should be.
    Split down the middle, skull and all: "left" is the leaf at the low x, and each half of the jaw hangs by itself."""
    m = DoorBig("skull_door", "Skull Door", 931, 0, 512)
    ring(m, STONE, STONEL)
    black = (14, 13, 16)
    for side in ("left", "right"):
        lo = side == "left"
        m.moving = side

        def at(x, w):                         # x and width as if this were the left half; the right one is its mirror
            return x if lo else 16 - x - w

        for i, (y, h, half) in enumerate(leaf_rows()):
            p = m.part("planks%d" % i, at(8 - half, half), y, 9, half, h, 3)
            m.plain(p, WOOD, 7, "wood")
            for f in ("north", "south"):
                r = p.rect(f)
                for x in range(r[2]):
                    if (x if lo == (f == "south") else r[2] - 1 - x) % 5 == 4:
                        for yy in range(r[3]):
                            m.put(r, x, yy, mul(WOOD, 0.42))
        for i, y in enumerate((3, 28)):
            p = m.part("strap%d" % i, at(-9, 17), y, 8, 17, 3, 5)
            m.metal(p, STEEL, 0.06, 0)
            mf.Foundry.rivet_row(m, p, ("north", "south"), 1, 4, mul(STEEL, 1.35))
        m.metal(m.part("strap2", at(-9, 17), 15, 8, 17, 2, 5), STEEL, 0.06, 0)
        m.metal(m.part("upright", at(7, 1), 0, 8, 1, 41, 5), mul(STEEL, 0.9), 0.06, 0)
        # half a skull
        head = m.part("head", at(1, 7), 14, 5, 7, 11, 4)
        m.metal(head, mul(STEEL, 1.2), 0, 0)
        r = head.rect("north")
        inner = 0 if lo else 6                # the column at the split (a north face runs from high x to low)
        for d in (2, 3, 4, 5):
            for y in range(4, 8):
                m.put(r, abs(inner - d) if lo else 6 - d, y, black)
        for y in (8, 9):
            m.put(r, inner, y, black)
        m.metal(m.part("cheek", at(2, 2), 10, 5.5, 2, 4, 3), STEEL, 0, 0)
        m.plain(m.part("throat", at(4, 4), 5, 7, 4, 9, 1), black, 2)
        for i, x in enumerate((4.5, 6.5)):
            m.metal(m.part("tooth%d" % i, at(x, 1), 12, 5.5, 1, 2, 1), mul(STEEL, 1.35), 0, 0)
        m.moving = "jaw_" + side
        m.metal(m.part("jaw", at(3, 5), 7, 5, 5, 3, 3), mul(STEEL, 1.1), 0, 0)
        m.metal(m.part("low", at(5, 1), 10, 5.5, 1, 1, 1), mul(STEEL, 1.35), 0, 0)
        # what looks out once it wakes
        m.moving = "eyes_" + side
        m.plain(m.part("eye", at(3.5, 1), 18.5, 4.75, 1, 1, 1), EYE, 2)
    m.moving = None
    m.solid = [(-16, 0, 3, 32, 48, 15)]
    return m


def barred(name, title, seed, held):
    m = DoorBig(name, title, seed, 0, 512)
    ring(m, TERRA, mul(TERRA, 1.12))
    m.moving = "bars"
    for i, x in enumerate((-7, -1, 5, 11, 17, 23)):
        top = 24 + math.sqrt(max(0.0, 19.0 ** 2 - (x + 1 - 8) ** 2))
        m.metal(m.part("bar%d" % i, x, 0, 9, 2, int(top), 2), mul(IRON, 1.25), 0.3, 0)
    for i, y in enumerate((8, 28)):
        m.metal(m.part("tie%d" % i, -10, y, 8.5, 36, 2, 3), IRON, 0.3, 0)
    if held:
        m.moving = "upper"
        # One arm out between two bars to the elbow, hanging, the fingers spread; the other hand still has hold.
        m.plain(m.part("upper", 7.5, 25, 4, 3, 3, 10), mul(SKIN, 0.85), 5)
        m.plain(m.part("elbow", 7, 23.5, 3, 4, 4, 4), SKIN, 5)
        m.moving = "fore"
        m.plain(m.part("fore", 7.5, 12, 3.5, 3, 12, 3), mul(SKIN, 0.94), 5)
        m.plain(m.part("hand", 6.5, 8, 3.5, 5, 4, 2), SKIN, 5)
        for i, h in enumerate((4, 5, 5, 4)):
            p = m.part("finger%d" % i, 6.2 + i * 1.55, 8 - h, 3.5 + 0.2 * (i % 2), 1, h, 1)
            m.plain(p, mul(SKIN, 0.94), 5)
            for f in ("north", "south", "east", "west"):
                q = p.rect(f)
                m.put(q, 0, q[3] - 1, NAIL)
        m.plain(m.part("thumb", 11.5, 7, 3.25, 1, 4, 1, ([12, 11, 3.75], "z", 22.5)), mul(SKIN, 0.9), 5)
        m.moving = "grip"
        for i in range(4):
            p = m.part("grip%d" % i, 15.5 + 0.5 * (i in (1, 2)), 17 + i * 2.2, 7.25, 5, 2, 2)
            m.plain(p, mul(SKIN, 0.98 - 0.05 * i), 4)
            q = p.rect("north")
            for x in range(q[2]):
                m.put(q, x, 1, mul(SKIN, 0.62))
            m.put(q, q[2] - 1, 0, NAIL)
        m.plain(m.part("palm", 19.5, 17, 9, 3, 8, 3), mul(SKIN, 0.7), 5)
        m.plain(m.part("reach", 19.5, 18, 12, 3, 4, 3), mul(SKIN, 0.45), 5)
    m.moving = None
    m.solid = [(-16, 0, 3, 32, 48, 15)]
    return m


def barred_arch():
    return barred("barred_arch", "Barred Arch", 932, False)


def held_arch():
    return barred("held_arch", "Barred Arch (Occupied)", 933, True)


# ---------------------------------------------------------------- flat, and lying down

def face_slab():
    """A terracotta face three blocks wide let into the floor in a frame of pale stone. You have to walk over it."""
    m = CryptBig("face_slab", "The Face in the Floor", 934, 0, 512)
    for i, (x, z, w, d) in enumerate(((-16, -16, 48, 6), (-16, 26, 48, 6), (-16, -10, 6, 36), (26, -10, 6, 36))):
        p = m.part("frame%d" % i, x, 0, z, w, 1, d)
        m.fill(p.rect("up"), STONEL, 6)
        for f in ("north", "south", "east", "west", "down"):
            m.fill(p.rect(f), STONED, 4)
        r = p.rect("up")
        for q in range(max(r[2], r[3])):
            if q % 12 == 11:
                for k in range(min(r[2], r[3])):
                    m.put(r, q if r[2] > r[3] else k, k if r[2] > r[3] else q, STONED)
    p = m.part("face", -10, 0, -10, 36, 1, 36)
    for f in SHADE:
        m.fill(p.rect(f), TERRA, 7)
    r = p.rect("up")
    deep, lit = mul(TERRAD, 0.4), mul(TERRA, 1.28)

    def block(x, y, w, h, c):
        for yy in range(y, y + h):
            for xx in range(x, x + w):
                m.put(r, xx, 35 - yy, c)      # the right way up for whoever comes from the front (the north)
                m.put(r, 35 - xx, 35 - yy, c)

    for q in range(36):                       # the border
        for k in (0, 35):
            m.put(r, q, k, deep)
            m.put(r, k, q, deep)
    block(3, 3, 6, 1, deep); block(3, 3, 1, 6, deep); block(5, 5, 4, 1, deep); block(5, 5, 1, 4, deep)      # corner scrolls
    block(3, 32, 6, 1, deep); block(3, 27, 1, 6, deep); block(5, 30, 4, 1, deep); block(5, 27, 1, 4, deep)
    block(8, 9, 8, 2, lit)                    # brows
    block(7, 11, 9, 1, deep)
    block(8, 13, 7, 6, deep)                  # eyes, and what is in them
    block(10, 14, 3, 4, lit)
    block(11, 15, 1, 2, deep)
    block(16, 12, 2, 8, lit)                  # nose
    block(15, 19, 1, 2, deep)
    block(8, 23, 10, 7, deep)                 # the mouth, open, and teeth
    for x in (9, 12, 15):
        block(x, 23, 2, 2, lit)
        block(x, 28, 2, 2, lit)
    m.solid = [(-16, 0, -16, 32, 1, 32)]
    return m


def shrouded_dead():
    """One of the dead, wrapped and corded on a stone slab. The mouth is open under the linen, and one arm has got out."""
    m = CryptBig("shrouded_dead", "The Shrouded Dead", 935, 0, 256)
    m.terra(m.part("foot0", 1, 0, 3, 4, 7, 10))
    m.terra(m.part("foot1", 27, 0, 3, 4, 7, 10))
    slab(m, m.part("slab", 0, 7, 1, 32, 3, 14), STONEL)
    parts = [("feet", 2, 10, 5, 3, 5, 6), ("shins", 5, 10, 5, 7, 3, 6), ("thighs", 12, 10, 4, 6, 4, 8), ("chest", 18, 10, 3, 7, 5, 10),
             ("head", 24.5, 10, 4, 7, 6, 8)]
    for n, x, y, z, w, h, d in parts:
        p = m.part(n, x, y, z, w, h, d)
        for f in SHADE:
            r = p.rect(f)
            m.fill(r, mul(LINEN, SHADE[f]), 5)
            across = f in ("up", "down", "north", "south")
            for q in range(1, r[2] if across else r[3], 3):          # the turns of the cloth
                for k in range(r[3] if across else r[2]):
                    m.put(r, q if across else k, k if across else q, mul(LINEND, SHADE[f]))
        if n == "head":
            r = p.rect("up")                  # a face pressing up through it: two hollows, and the mouth wide open
            m.fill(r, LINEN, 4)
            hollow, deep = mul(LINEND, 0.62), (44, 34, 32)
            for z0 in (1, 5):
                for xx in (4, 5):
                    for yy in (0, 1):
                        m.put(r, xx, z0 + yy, hollow)
            m.put(r, 3, 3, mul(LINEN, 1.12))
            m.put(r, 3, 4, mul(LINEN, 1.12))
            for xx in (1, 2):
                for yy in range(2, 6):
                    m.put(r, xx, yy, deep)
    for i, (x, y, z, h, d) in enumerate(((7, 9.75, 4.5, 4, 7), (14, 9.75, 3.5, 5, 9), (21, 9.75, 2.5, 6, 11))):
        m.plain(m.part("cord%d" % i, x, y, z, 1, h, d), CORD, 6)
    # the arm that got out, over the edge and hanging
    m.plain(m.part("shoulder", 22, 11, 0, 3, 3, 3), mul(LINEN, 0.95), 5)
    m.plain(m.part("arm", 22, 5, -1, 3, 8, 2), SKIN, 5)
    m.plain(m.part("hand", 21, 3, -1, 5, 3, 2), mul(SKIN, 0.95), 5)
    for i, h in enumerate((2, 3, 3, 2)):
        p = m.part("finger%d" % i, 20.8 + i * 1.5, 3 - h, -1 + 0.2 * (i % 2), 1, h, 1)
        m.plain(p, mul(SKIN, 0.92), 4)
        q = p.rect("north")
        m.put(q, 0, q[3] - 1, NAIL)
    m.solid = [(0, 0, 1, 32, 10, 15), (2, 10, 3, 31, 15, 13)]
    return m


BIG = [skull_door, barred_arch, held_arch, face_slab, shrouded_dead]


def build():
    small, big = [f() for f in SMALL], [f() for f in BIG]
    mm.OUT = OUT
    lang_path = os.path.join(OUT, "lang", "en_us.json")
    with open(lang_path, encoding="utf-8") as f:
        lang = json.load(f)
    rows, brows = [], []
    for m in small + big:
        if m in big:
            brows.append(mp.big_row(m, lang))
            if isinstance(m, DoorBig):
                m.movers()
        else:
            m.save()
            with open(os.path.join(OUT, "models", "item", m.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
                json.dump({"parent": "nightblock:block/" + m.name}, f)
            rows.append('            {"%s", %d, %s},' % (m.name, m.light, ", ".join(mf.num(v) for v in m.box())))
        with open(os.path.join(OUT, "blockstates", m.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump({"variants": {"facing=" + d: mp._state(m.name, y) for d, y in mp.FACINGS}}, f)
        lang["block.nightblock." + m.name] = m.title
    with open(lang_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write("\n")
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write("package dev.nightblock;\n\n/**\n * Written by tools/make_undercroft.py: the Undercroft's props. Rows as PropList's: SMALL is name, light, the box it fills\n"
                " * in sixteenths of a block (front to the north); BIG is name, light, the cells it fills besides its own, its collision\n"
                " * boxes in model units, the cells holding a piece of its model, and whether they watch.\n */\n"
                "final class UndercroftList {\n    private UndercroftList() {}\n\n    static final Object[][] SMALL = {\n" + "\n".join(rows) + "\n    };\n\n"
                "    static final Object[][] BIG = {\n" + "\n".join(brows) + "\n    };\n}\n")
    print("wrote", len(small), "small and", len(big), "big undercroft props")


if __name__ == "__main__":
    build()
