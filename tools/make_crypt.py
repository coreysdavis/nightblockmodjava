"""The Crypt's props (0.172.0): the halls under the dead. Grey-blue stone gone smooth with damp, trimmed in old terracotta
brick; skull-faced balusters, candles everywhere that nobody living lights, bones put away neatly on shelves. Same method
as tools/make_foundry.py: box models with their own painted textures, nothing from vanilla or anyone else's pack. The
front of each faces north.

Run from the project folder:  python tools/make_crypt.py
Writes  assets/nightblock/models/block/<name>.json, textures/block/<name>.png, blockstates/<name>.json,
        models/item/<name>.json, the names into lang/en_us.json,
        src/main/java/dev/nightblock/CryptList.java
"""
import json, os
import make_foundry as mf
import make_garden as mg
import make_machines as mm
import make_props as mp
from make_machines import mul, mix, SHADE

OUT = mp.OUT
JAVA = os.path.join(mp.HERE, "..", "src", "main", "java", "dev", "nightblock", "CryptList.java")

# ---- the crypt's colours: cold grey-blue stone, terracotta trim, bone, wax, candle flame, verdigris on old bronze
STONE = (112, 118, 124)
STONED = (88, 94, 102)
STONEL = (138, 144, 148)
TERRA = (156, 84, 62)
TERRAD = (124, 64, 48)
BONE = (214, 204, 178)
BONED = (170, 158, 132)
WAX = (226, 218, 196)
FLAME = (255, 196, 92)
FLAMEH = (255, 236, 170)
SOCKET = (26, 22, 24)
IRON = (58, 58, 64)
BRONZE = (96, 116, 92)
DUST = (150, 146, 136)
GLOW = (110, 210, 190)


class Crypt(mf.Foundry):
    def model(self):
        m = super().model()
        m["credit"] = "Nightblock - made with tools/make_crypt.py"
        # 0.172.0: candle flames glow in the dark instead of taking the room's light (as tools/make_undercroft.py does).
        assert len(m["elements"]) == len(self.parts)
        for e, part in zip(m["elements"], self.parts):
            if part.name.endswith("_f"):
                e["forge_data"] = {"block_light": 15, "sky_light": 15}
                e["shade"] = False
        return m

    # ---- materials
    def stone(self, p, c=STONE, blocks=True, damp=0.25):
        """Dressed stone: big blocks with thin dark joints, darker where the damp climbs from the foot."""
        for f in SHADE:
            r = p.rect(f)
            self.fill(r, mul(c, SHADE[f]), 5)
            if blocks and f not in ("up", "down"):
                for y in range(r[3]):
                    for x in range(r[2]):
                        if (r[3] - 1 - y) % 5 == 4 or (x + (3 if ((r[3] - 1 - y) // 5) % 2 else 0)) % 7 == 6:
                            self.put(r, x, y, mul(c, SHADE[f] * 0.72))
            if f not in ("up", "down"):
                for x in range(r[2]):
                    for k in range(self.rng.randint(0, max(0, int(r[3] * damp)))):
                        self.put(r, x, r[3] - 1 - k, mul(STONED, SHADE[f] * self.rng.uniform(0.75, 0.95)))
            for _ in range(r[2] * r[3] // 30):
                self.put(r, self.rng.randrange(r[2]), self.rng.randrange(r[3]), mul(STONEL, SHADE[f]))

    def terra(self, p, c=TERRA):
        """Terracotta trim: little bricks, worn at the edges."""
        self.bricks(p, c, 0.05)

    def skull_face(self, p, face="north", bone=BONE):
        """A skull carved or set in the face: two sockets, a nose, teeth."""
        r = p.rect(face)
        w, h = r[2], r[3]
        cx, cy = w // 2, h // 2
        for y in range(max(0, cy - 3), min(h, cy + 3)):
            for x in range(max(0, cx - 3), min(w, cx + 3)):
                self.put(r, x, y, mul(bone, self.rng.uniform(0.85, 1.0)))
        for dx in (-2, 1):
            for yy in (cy - 2, cy - 1):
                if 0 <= cx + dx < w and 0 <= yy < h:
                    self.put(r, cx + dx, yy, SOCKET)
                if 0 <= cx + dx + 1 < w and 0 <= yy < h:
                    self.put(r, cx + dx + 1, yy, SOCKET)
        if 0 <= cy < h:
            self.put(r, cx, cy, SOCKET)
        for x in range(cx - 2, cx + 2, 2):
            if 0 <= x < w and 0 <= cy + 2 < h:
                self.put(r, x, cy + 2, mul(SOCKET, 2.0))

    def bone(self, p):
        self.plain(p, BONE, 8)

    def wax(self, p):
        self.plain(p, WAX, 4)
        for f in ("north", "east", "south", "west"):
            r = p.rect(f)
            for _ in range(2):
                x = self.rng.randrange(r[2])
                for y in range(self.rng.randint(1, r[3])):
                    self.put(r, x, y, mul(WAX, 1.08))

    def flame(self, p):
        for f in SHADE:
            r = p.rect(f)
            for y in range(r[3]):
                for x in range(r[2]):
                    self.put(r, x, y, mix(FLAME, FLAMEH, self.rng.uniform(0, 0.7) if y < r[3] // 2 else self.rng.uniform(0, 0.2)))

    def candle(self, name, x, y, z, h=4):
        self.wax(self.part(name, x, y, z, 1, h, 1))
        self.flame(self.part(name + "_f", x, y + h, z, 1, 1, 1))


class CryptBig(mp.Big):
    """A Crypt drawing at full size."""
    creepers = mg.Garden.creepers
    leafy = mg.Garden.leafy
    bricks = mf.Foundry.bricks
    metal = mf.Foundry.metal
    stone = Crypt.stone
    terra = Crypt.terra
    skull_face = Crypt.skull_face
    bone = Crypt.bone
    wax = Crypt.wax
    flame = Crypt.flame
    candle = Crypt.candle


# ---------------------------------------------------------------- one block

def candle_stand():
    """A skull-faced post with a terracotta collar and a knot of candles on top, burning for nobody."""
    m = Crypt("candle_stand", "Crypt Candle Stand", 901, 12)
    m.stone(m.part("foot", 4, 0, 4, 8, 2, 8))
    post = m.part("post", 5, 2, 5, 6, 8, 6)
    m.stone(post, STONE, False, 0.15)
    m.skull_face(post)
    m.terra(m.part("collar", 4, 10, 4, 8, 2, 8))
    m.stone(m.part("dish", 3.5, 12, 3.5, 9, 1, 9), STONEL, False, 0)
    for i, (x, z, h) in enumerate(((5, 5, 4), (9, 6, 3), (6, 9, 2), (9, 9, 4), (7, 7, 5))):
        m.candle("c%d" % i, x, 13, z, h)
    m.wax(m.part("drip", 3.5, 9, 6, 1, 3, 1))
    return m


def skull_baluster():
    """One post of a balustrade: stone, a skull set in it, a terracotta cap."""
    m = Crypt("skull_baluster", "Skull Baluster", 902, 0)
    m.terra(m.part("base", 3, 0, 3, 10, 2, 10))
    body = m.part("body", 4, 2, 4, 8, 10, 8)
    m.stone(body, STONE, False, 0.2)
    m.skull_face(body)
    m.skull_face(body, "south")
    m.terra(m.part("cap", 3, 12, 3, 10, 2, 10))
    m.stone(m.part("knob", 6, 14, 6, 4, 2, 4), STONEL, False, 0)
    return m


def ossuary_niche():
    """A niche in a wall slab, skulls put away in it in a neat row, long bones stacked beneath."""
    m = Crypt("ossuary_niche", "Ossuary Niche", 903, 0)
    m.stone(m.part("back", 0, 0, 12, 16, 16, 4))
    m.stone(m.part("sill", 0, 0, 7, 16, 2, 5), STONED, False, 0)
    m.terra(m.part("lintel", 0, 14, 7, 16, 2, 5))
    for i, x in enumerate((0, 14)):
        m.stone(m.part("jamb%d" % i, x, 2, 7, 2, 12, 5), STONE, False, 0.1)
    for i in range(6):
        m.bone(m.part("long%d" % i, 2, 2 + (i % 3), 8 + (i // 3) * 2, 12, 1, 1))
    for i, x in enumerate((2.5, 6.5, 10.5)):
        s = m.part("skull%d" % i, x, 5, 8, 3.5, 3.5, 3.5)
        m.bone(s)
        m.skull_face(s)
    for i, x in enumerate((4.5, 8.5)):
        s = m.part("skull_up%d" % i, x, 9, 9, 3.5, 3.5, 3)
        m.bone(s)
        m.skull_face(s)
    return m


def bone_urn():
    """A terracotta urn with a lid that does not sit right: something long is in the way."""
    m = Crypt("bone_urn", "Bone Urn", 904, 0)
    m.terra(m.part("foot", 5, 0, 5, 6, 1, 6))
    m.terra(m.part("belly", 3, 1, 3, 10, 8, 10))
    m.terra(m.part("neck", 5, 9, 5, 6, 2, 6))
    m.stone(m.part("band", 2.5, 4, 2.5, 11, 1, 11), STONEL, False, 0)
    m.terra(m.part("lid", 4, 11, 4, 8, 1, 8, ([8, 11, 8], "z", 22.5)), TERRAD)
    m.bone(m.part("femur", 9, 10, 7, 1, 6, 1, ([9, 10, 7], "z", -22.5)))
    m.bone(m.part("knuckle", 11, 15, 6.5, 2, 1.5, 2))
    return m


def offering_dish():
    """A low stone dish of wax gone hard over years of candles, three of them still lit."""
    m = Crypt("offering_dish", "Offering Dish", 905, 9)
    m.stone(m.part("dish", 2, 0, 2, 12, 3, 12), STONEL, False, 0.1)
    m.wax(m.part("pool", 3, 3, 3, 10, 1, 10))
    for i, (x, z, h) in enumerate(((5, 5, 3), (9, 6, 2), (7, 9, 4))):
        m.candle("c%d" % i, x, 4, z, h)
    m.wax(m.part("stub", 10, 4, 10, 1, 1, 1))
    m.bone(m.part("coin_bone", 4, 3.5, 10, 3, 0.5, 1))
    return m


def floor_grate():
    """An iron grate in a stone frame. Something pale glows very far down."""
    m = Crypt("floor_grate", "Crypt Grate", 906, 4)
    m.stone(m.part("frame", 0, 0, 0, 16, 2, 16), STONED, False, 0)
    r = m.parts[-1].rect("up")
    m.fill((r[0] + 2, r[1] + 2, r[2] - 4, r[3] - 4), mul(GLOW, 0.35), 4)
    for i in range(4):
        m.metal(m.part("bar%d" % i, 3 + i * 3, 2, 2, 1, 0.5, 12), IRON, 0.35, 0)
    for i, z in enumerate((4, 11)):
        m.metal(m.part("cross%d" % i, 2, 2.2, z, 12, 0.5, 1), IRON, 0.35, 0)
    return m


def tomb_plaque():
    """A carved plaque fallen off a wall and stood against nothing. The name has been chiselled off."""
    m = Crypt("tomb_plaque", "Tomb Plaque", 907, 0)
    p = m.part("plaque", 2, 0, 9, 12, 14, 2, ([8, 0, 10], "x", -22.5))
    m.stone(p, STONEL, False, 0.1)
    r = p.rect("north")
    for x in range(2, r[2] - 2):
        m.put(r, x, 1, mul(TERRA, 0.9))
        m.put(r, x, r[3] - 2, mul(TERRA, 0.9))
    for y in (4, 6, 8):
        for x in range(3, r[2] - 3):
            if m.rng.random() < 0.7:
                m.put(r, x, y, mul(STONED, 0.75))
    m.terra(m.part("rubble", 1, 0, 3, 4, 2, 3))
    return m


SMALL = [candle_stand, skull_baluster, ossuary_niche, bone_urn, offering_dish, floor_grate, tomb_plaque]


# ---------------------------------------------------------------- bigger than a block

def knight_effigy():
    """A tomb two blocks long with a stone knight lying on it, hands folded on his sword. The candles at his feet are lit."""
    m = Crypt("knight_effigy", "Knight's Effigy", 911, 8)
    m.terra(m.part("plinth", 0, 0, 1, 32, 2, 14))
    tomb = m.part("tomb", 1, 2, 2, 30, 8, 12)
    m.stone(tomb)
    for x in (4, 12, 20):
        m.skull_face(tomb, "north")
    m.stone(m.part("lid", 0, 10, 1, 32, 2, 14), STONEL, False, 0)
    # the knight
    m.stone(m.part("feet", 3, 12, 5, 4, 3, 6), STONEL, False, 0)
    m.stone(m.part("legs", 7, 12, 4.5, 9, 3, 7), STONEL, False, 0)
    m.stone(m.part("body", 16, 12, 4, 9, 4, 8), STONEL, False, 0)
    m.stone(m.part("head", 25, 12, 5.5, 4, 4, 5), STONEL, False, 0)
    m.stone(m.part("pillow", 26, 12, 3, 5, 1.5, 10), mul(TERRA, 1.0), False, 0)
    m.metal(m.part("blade", 5, 15, 7.5, 18, 1, 1), (120, 124, 130), 0.1, 0)
    m.metal(m.part("guard", 21, 15, 5.5, 1, 1, 5), BRONZE, 0.2, 0)
    m.stone(m.part("hands", 21, 16, 6.5, 3, 1.5, 3), STONEL, False, 0)
    for i, (x, z, h) in enumerate(((1, 2, 4), (2.5, 4, 3), (1, 12, 5), (2.5, 10, 2))):
        m.candle("c%d" % i, x, 12, z, h)
    m.big = ([(1, 0, 0)], [(0, 0, 1, 32, 12, 15), (3, 12, 4, 29, 16, 12)])
    return m


def ossuary_wall():
    """Shelves of skulls two blocks wide and two high, each in its place, every one of them facing out."""
    m = Crypt("ossuary_wall", "Ossuary Wall", 912, 0)
    m.stone(m.part("back", 0, 0, 12, 32, 32, 4))
    m.terra(m.part("base", 0, 0, 6, 32, 2, 10))
    m.terra(m.part("top", 0, 30, 6, 32, 2, 10))
    for i, x in enumerate((0, 15, 30)):
        m.stone(m.part("side%d" % i, x, 2, 6, 2, 28, 6), STONE, False, 0.1)
    for i, y in enumerate((10, 20)):
        m.stone(m.part("shelf%d" % i, 0, y, 6, 32, 1, 6), STONED, False, 0)
    k = 0
    for y in (2, 11, 21):
        for x0 in (2, 17):
            for j in range(3):
                s = m.part("skull%d" % k, x0 + j * 4.3, y, 7.5, 3.5, 3.5, 3.5)
                m.bone(s)
                m.skull_face(s)
                k += 1
            m.bone(m.part("bones%d" % k, x0, y + 4.5, 7.5, 12, 1, 3))
    m.big = ([(1, 0, 0), (0, 1, 0), (1, 1, 0)], [(0, 0, 6, 32, 32, 16)])
    return m


def crypt_arch():
    """A free-standing arch three blocks wide, stone in terracotta, a skull keystone. Nothing behind it but more dark."""
    m = Crypt("crypt_arch", "Crypt Arch", 913, 6)
    for i, x in enumerate((-16, 26)):
        m.terra(m.part("foot%d" % i, x, 0, 2, 6, 3, 12))
        m.stone(m.part("pier%d" % i, x + 0.5, 3, 2.5, 5, 22, 11))
        m.terra(m.part("band%d" % i, x, 14, 2, 6, 2, 12))
    m.terra(m.part("span", -16, 25, 2, 48, 4, 12))
    m.stone(m.part("haunch0", -10.5, 21, 3, 6, 4, 10), STONE, False, 0)
    m.stone(m.part("haunch1", 20.5, 21, 3, 6, 4, 10), STONE, False, 0)
    key = m.part("keystone", 4, 22, 1, 8, 8, 14)
    m.stone(key, STONEL, False, 0)
    m.skull_face(key)
    m.skull_face(key, "south")
    for i, (x, z, h) in enumerate(((-15, 0, 4), (-13, 0.5, 2), (27, 0, 3), (29, 0.5, 5))):
        m.candle("c%d" % i, x, 0, z, h)
    m.big = ([(-1, 0, 0), (1, 0, 0), (-1, 1, 0), (0, 1, 0), (1, 1, 0)],
             [(-16, 0, 2, -10, 25, 14), (26, 0, 2, 32, 25, 14), (-16, 25, 2, 32, 29, 14), (4, 22, 1, 12, 30, 15)])
    return m


def candelabrum():
    """Iron, taller than a man, seven arms, and every arm has a candle that has never gone out."""
    m = Crypt("candelabrum", "Crypt Candelabrum", 914, 14)
    m.stone(m.part("foot", 3, 0, 3, 10, 2, 10), STONED, False, 0)
    m.metal(m.part("stem", 7, 2, 7, 2, 22, 2), IRON, 0.3, 0)
    m.metal(m.part("knop", 6, 10, 6, 4, 2, 4), BRONZE, 0.2, 0)
    m.metal(m.part("arm", 1, 22, 7, 14, 1, 2), IRON, 0.3, 0)
    m.metal(m.part("arm2", 7, 22, 1, 2, 1, 14), IRON, 0.3, 0)
    for i, (x, z) in enumerate(((1, 7.5), (14, 7.5), (7.5, 1), (7.5, 14))):
        m.metal(m.part("cup%d" % i, x - 0.5, 23, z - 0.5, 2, 1, 2), BRONZE, 0.2, 0)
        m.candle("c%d" % i, x, 24, z, 3)
    m.candle("top", 7.5, 24, 7.5, 5)
    m.big = ([(0, 1, 0)], [(3, 0, 3, 13, 2, 13), (7, 2, 7, 9, 24, 9), (1, 22, 1, 15, 27, 15)])
    return m


BIG = [knight_effigy, ossuary_wall, crypt_arch, candelabrum]


def build():
    small = [f() for f in SMALL]
    big = [f() for f in BIG]
    mm.OUT = OUT
    lang_path = os.path.join(OUT, "lang", "en_us.json")
    with open(lang_path, encoding="utf-8") as f:
        lang = json.load(f)
    srows, brows = [], []
    for m in small + big:
        for p in m.parts:
            assert all(-16 <= v <= 32 for v in (p.x, p.y, p.z, p.x + p.w, p.y + p.h, p.z + p.d)), (m.name, p.name)
        m.save()
        state = {"variants": {"facing=" + d: ({"model": "nightblock:block/" + m.name, "y": y} if y else {"model": "nightblock:block/" + m.name})
                              for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}}
        with open(os.path.join(OUT, "blockstates", m.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(state, f)
        with open(os.path.join(OUT, "models", "item", m.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump({"parent": "nightblock:block/" + m.name}, f)
        lang["block.nightblock." + m.name] = m.title
        if m.big:
            cells, boxes = m.big
            for c in cells:
                assert abs(c[0]) <= 1 and abs(c[2]) <= 1 and 0 <= c[1] <= 1, (m.name, c)
            brows.append('            {"%s", %d, new int[][]{%s}, new float[][]{%s}},' % (
                m.name, m.light, ", ".join("{%d, %d, %d}" % c for c in cells),
                ", ".join("{" + ", ".join(mf.num(v) for v in b) + "}" for b in boxes)))
        else:
            srows.append('            {"%s", %d, %s},' % (m.name, m.light, ", ".join(mf.num(v) for v in m.box())))
    with open(lang_path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write("\n")
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write("package dev.nightblock;\n\n/**\n * Written by tools/make_crypt.py: the Crypt's props. Rows as GardenList's: SMALL is name, light, the box it fills\n"
                " * in sixteenths of a block (front to the north); BIG is name, light, the cells it fills besides its own (x, y, z in\n"
                " * blocks, front to the north), and its collision boxes in model units.\n */\n"
                "final class CryptList {\n    private CryptList() {}\n\n    static final Object[][] SMALL = {\n" + "\n".join(srows) + "\n    };\n\n"
                "    static final Object[][] BIG = {\n" + "\n".join(brows) + "\n    };\n}\n")
    print("wrote", len(small), "small and", len(big), "big crypt props")


if __name__ == "__main__":
    build()
