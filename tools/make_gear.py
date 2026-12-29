"""The gear (0.140.0): the three worn tools, the grapple's claw, the wheel a rider hangs from, the zipline's posts, the
launched platform's boards and the Gear Stand. All boxes and paint of our own, nothing from vanilla or anyone's pack.

Run from the project folder:  python tools/make_gear.py
"""
import json, os

import make_machines as mm
from make_machines import Machine, SHADE, DARK, STEEL, mul, mix

OUT = mm.OUT
RUST, BRASS, ROPE, TEAL, YELLOW = (166, 62, 40), (214, 166, 74), (176, 140, 92), (38, 122, 124), (240, 196, 60)
BONE, IRON, GLOW, CYAN, GRIP = (206, 190, 158), (70, 74, 80), (124, 255, 176), (112, 240, 226), (52, 42, 38)
SIDES = ("north", "east", "west", "south")


def write(path, obj, indent=1):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=indent, ensure_ascii=False)
        f.write("\n")


def box(m, name, x, y, z, w, h, d, c, noise=5, rot=None):
    p = m.part(name, x, y, z, w, h, d, rot)
    m.skin(p, c, noise)
    return p


def lit(m, p, c, faces=SHADE):
    for f in faces:
        m.fill(p.rect(f), c, 6)


def wound(m, p, c):
    """Cord wound round a drum: light and dark turns."""
    for f in SHADE:
        r = p.rect(f)
        for y in range(r[3]):
            for x in range(r[2]):
                m.put(r, x, y, mul(c, SHADE[f] * ((1.12, 0.78)[(x + (y // 3)) % 2])))


def bands(m, p, c, along, faces=("up", "down", "east", "west")):
    """Rings round a tube that lies along z, at these distances from the front."""
    for f in faces:
        r = p.rect(f)
        for a in along:
            for k in range(r[2] if f in ("up", "down") else r[3]):
                if f == "up":
                    m.put(r, k, a, mul(c, SHADE[f]))          # up: v runs from the north edge... painted the same from both ends
                elif f == "down":
                    m.put(r, k, r[3] - 1 - a, mul(c, SHADE[f]))
                elif f == "east":
                    m.put(r, r[2] - 1 - a, k, mul(c, SHADE[f]))
                else:
                    m.put(r, a, k, mul(c, SHADE[f]))


def grapple(m, o=(0, 0, 0)):
    x, y, z = o
    body = box(m, "body", x + 6, y + 6, z + 5, 4, 4, 8, RUST)
    bands(m, body, BRASS, (0, 7))
    box(m, "barrel", x + 7, y + 7, z + 1, 2, 2, 4, STEEL)
    box(m, "muzzle", x + 6, y + 6, z + 1, 4, 4, 1, BRASS)
    for s in (4, 10):
        wound(m, m.part("drum%d" % s, x + s, y + 5, z + 7, 2, 5, 5), ROPE)
    box(m, "hub", x + 3, y + 7, z + 9, 10, 1, 1, BRASS, 3)
    box(m, "grip", x + 7, y + 2, z + 10, 2, 4, 2, GRIP, 4)
    box(m, "sight", x + 7, y + 10, z + 6, 2, 1, 2, DARK, 3)
    claw(m, (x, y, z - 6))


def claw(m, o=(0, 0, 0)):
    x, y, z = o
    box(m, "shank", x + 7, y + 7, z + 5, 2, 2, 3, STEEL)
    box(m, "knuckle", x + 6, y + 6, z + 4, 4, 4, 1, BRASS)
    # Four hooked fingers, spread.
    box(m, "f1", x + 4, y + 7, z + 1, 1, 2, 4, IRON, 5, ([x + 6, y + 8, z + 5], "y", 22.5))
    box(m, "f2", x + 11, y + 7, z + 1, 1, 2, 4, IRON, 5, ([x + 10, y + 8, z + 5], "y", -22.5))
    box(m, "f3", x + 7, y + 11, z + 1, 2, 1, 4, IRON, 5, ([x + 8, y + 10, z + 5], "x", 22.5))
    box(m, "f4", x + 7, y + 4, z + 1, 2, 1, 4, IRON, 5, ([x + 8, y + 6, z + 5], "x", -22.5))


def zipline(m, o=(0, 0, 0)):
    x, y, z = o
    tube = box(m, "tube", x + 6, y + 8, z, 4, 4, 15, TEAL)
    bands(m, tube, YELLOW, (0, 1, 13, 14))
    bore = m.part("bolt", x + 7, y + 9, z - 3, 2, 2, 3)
    m.skin(bore, STEEL)
    box(m, "tip", x + 6, y + 8, z - 4, 4, 4, 1, IRON)
    wound(m, m.part("reel", x + 5, y + 3, z + 5, 6, 5, 5), (112, 120, 128))
    for s in (4, 11):
        box(m, "cheek%d" % s, x + s, y + 3, z + 5, 1, 5, 5, YELLOW)
    box(m, "grip", x + 7, y + 3, z + 11, 2, 5, 2, GRIP, 4)
    lit(m, m.part("lamp", x + 7, y + 12, z + 10, 2, 1, 3), CYAN)


def slats(m, p, c=BONE):
    for f in SHADE:
        r = p.rect(f)
        for yy in range(r[3]):
            for xx in range(r[2]):
                k = 0.62 if (xx if f in ("up", "down", "north", "south") else yy) % 3 == 2 else 1
                n = m.rng.randint(-7, 7)
                m.put(r, xx, yy, tuple(v * k * SHADE[f] + n for v in c))


def pads(m, o=(0, 0, 0)):
    x, y, z = o
    barrel = m.part("barrel", x + 5, y + 5, z + 1, 6, 6, 6)
    slats(m, barrel)
    bands(m, barrel, IRON, (0, 5))
    m.box(barrel.rect("north"), 1, 1, 4, 4, GLOW, 8)
    drum = m.part("drum", x + 4, y + 4, z + 7, 8, 8, 4)
    slats(m, drum)
    for f in ("east", "west", "up", "down"):
        r = drum.rect(f)
        m.box(r, r[2] // 2 - 1, r[3] // 2 - 1, 2, 2, GLOW, 8)
    box(m, "cap", x + 6, y + 6, z + 11, 4, 4, 2, IRON)
    box(m, "grip", x + 7, y + 1, z + 11, 2, 5, 2, GRIP, 4)
    box(m, "fore", x + 7, y + 3, z + 3, 2, 2, 2, GRIP, 4)


ORANGE = (226, 88, 30)


def flare(m, o=(0, 0, 0)):
    """A fat signal pistol: a wide barrel that breaks open over a hinge, a hammer, a hooked grip."""
    x, y, z = o
    barrel = box(m, "barrel", x + 5, y + 7, z + 1, 6, 6, 9, ORANGE)
    bands(m, barrel, STEEL, (0, 1, 8))
    m.box(barrel.rect("north"), 1, 1, 4, 4, (18, 12, 12), 3)
    m.box(barrel.rect("north"), 2, 2, 2, 2, (255, 96, 48), 6)
    box(m, "frame", x + 6, y + 6, z + 9, 4, 6, 4, IRON)
    box(m, "hinge", x + 4, y + 6, z + 8, 8, 2, 2, BRASS, 3)
    box(m, "hammer", x + 7, y + 11, z + 12, 2, 3, 2, STEEL)
    box(m, "bead", x + 7, y + 13, z + 2, 2, 1, 1, BRASS, 3)
    box(m, "guard", x + 7, y + 4, z + 8, 2, 2, 1, IRON, 3)
    box(m, "grip", x + 6, y, z + 11, 4, 7, 3, GRIP, 4, ([x + 8, y + 7, z + 12], "x", -22.5))
    for i in range(3):                                     # spare shells in loops along the side
        box(m, "shell%d" % i, x + 11, y + 8, z + 2 + i * 2, 1, 3, 1, (206, 40, 30), 4)


LEAD, COFFIN, LINING = (92, 98, 108), (74, 44, 32), (126, 26, 30)


def boot(m, o=(0, 0, 0)):
    """An undertaker's boot soled with lead, a coffin nail driven through each side."""
    x, y, z = o
    sole = box(m, "sole", x + 3, y, z + 1, 10, 3, 13, LEAD)
    m.rivets(sole.rect("north"), DARK)
    box(m, "foot", x + 4, y + 3, z + 3, 8, 4, 10, (44, 34, 32))
    box(m, "cap", x + 3, y + 3, z + 1, 10, 3, 4, LEAD)
    shaft = box(m, "shaft", x + 3, y + 7, z + 4, 10, 6, 9, (56, 42, 38))
    box(m, "strap", x + 2, y + 9, z + 3, 12, 2, 11, IRON)
    box(m, "buckle", x + 6, y + 8, z + 2, 4, 4, 1, BRASS)
    for s in (0, 14):
        box(m, "nail%d" % s, x + s, y + 4, z + 7, 2, 1, 1, STEEL, 3)
        box(m, "head%d" % s, x + (0 if s == 0 else 15), y + 3, z + 6, 1, 3, 3, STEEL, 3)


def boots(m):
    boot(m, (-8, 0, 2))
    boot(m, (8, 0, -2))


def frame(m):
    """A small coffin on a carrying frame, its lid roped down over more than it was made for."""
    rows = ((-4, 5, 6), (1, 4, 8), (6, 3, 10), (11, 2, 12), (16, 3, 10), (19, 4, 8))      # from the foot up: y, x, width
    tops = [r[0] for r in rows[1:]] + [21]
    for i, ((y, x, w), top) in enumerate(zip(rows, tops)):
        box(m, "case%d" % i, x, y, 6, w, top - y, 5, COFFIN)
        lid = box(m, "lid%d" % i, x + 1, y, 5, w - 2, top - y, 1, mul(COFFIN, 1.35))
        if 0 < i < 5:                                                     # the lining shows where it will not shut
            box(m, "gap%d" % i, x + w - 1, y, 5, 1, top - y, 1, LINING)
    box(m, "cross", 7, 8, 4, 2, 9, 1, BRASS, 3)
    box(m, "arm", 5, 13, 4, 6, 2, 1, BRASS, 3)
    for y in (3, 17):
        wound(m, m.part("rope%d" % y, 1, y, 4, 14, 1, 8), ROPE)
    for s in (4, 10):
        box(m, "rail%d" % s, s, -5, 11, 2, 28, 1, IRON)
    roll = m.part("roll", 1, 21, 6, 14, 4, 4)
    m.skin(roll, (96, 92, 78), 6)
    for s in (3, 11):
        box(m, "tie%d" % s, s, 20, 5, 1, 6, 6, GRIP, 3)


def bell(m):
    """A black hand bell; what swings in it is a long tooth."""
    black = (48, 48, 56)
    box(m, "lip", 2, 2, 2, 12, 2, 12, BRASS)
    box(m, "skirt", 3, 4, 3, 10, 3, 10, black)
    waist = box(m, "waist", 4, 7, 4, 8, 4, 8, black)
    bands(m, waist, BRASS, (), ())
    box(m, "crown", 5, 11, 5, 6, 1, 6, BRASS)
    box(m, "stem", 7, 12, 7, 2, 4, 2, IRON)
    box(m, "loop", 5, 15, 7, 6, 2, 2, GRIP, 4)
    box(m, "tooth", 6, -1, 6, 4, 4, 4, (226, 214, 184), 6)
    box(m, "root", 7, -3, 7, 2, 2, 2, (190, 160, 120), 6)
    for f in ("north", "south", "east", "west"):                          # a veil's worth of tears down its side
        r = m.parts[2].rect(f) if hasattr(m, "parts") else waist.rect(f)
        for x in (1, 4, 6):
            m.put(r, x, 1, (150, 156, 170))


def purse(m):
    """A skin purse, full, that shuts with a jaw: two rows of teeth for a clasp, and green light behind them."""
    skin, tooth = (150, 104, 84), (232, 222, 192)
    box(m, "belly", 2, 0, 3, 12, 7, 10, skin, 8)
    box(m, "neck", 3, 7, 4, 10, 2, 8, mul(skin, 0.8), 8)
    lit(m, m.part("glow", 4, 9, 5, 8, 3, 6), (70, 230, 110))
    box(m, "gum", 2, 9, 3, 12, 1, 10, (128, 44, 44), 5)
    for z in (3, 12):                                                    # the lower teeth stand, the upper hang from the lip
        for i, x in enumerate((2, 5, 8, 11)):
            box(m, "low%d_%d" % (z, i), x, 10, z, 2, 2, 1, tooth, 5)
    box(m, "lip", 2, 14, 3, 12, 2, 10, (128, 44, 44), 5, ([8, 14, 13], "x", 22.5))
    for i, x in enumerate((3, 6, 9)):
        box(m, "up%d" % i, x, 12, 3, 2, 2, 1, tooth, 5, ([8, 14, 13], "x", 22.5))
    box(m, "strap", 7, 16, 11, 2, 3, 2, GRIP, 4)


def picture(name, title, make, seed, gui, angle=(18, 128, 0), move=(0, 0, 0)):
    m = Machine(name, title, seed)
    make(m)
    m.save()
    write(os.path.join(OUT, "models", "item", name + ".json"), {"parent": "nightblock:block/" + name, "display": {
        "gui": {"rotation": list(angle), "translation": list(move), "scale": [gui] * 3}, "none": {}}})


def trolley(m):
    for s in (6, 9):
        box(m, "cheek%d" % s, s, 5, 5, 1, 6, 6, YELLOW)
    box(m, "wheel", 7, 6, 6, 2, 4, 4, STEEL)
    box(m, "stem", 7, 2, 7, 2, 4, 2, IRON)
    box(m, "bar", 2, 1, 7, 12, 2, 2, GRIP, 4)
    lit(m, m.part("lamp", 7, 11, 7, 2, 1, 2), CYAN)


def posts():
    m = Machine("zip_post", "Zipline post", 142, light=7)
    base = box(m, "base", 3, 0, 3, 10, 2, 10, IRON)
    m.rivets(base.rect("up"), BRASS)
    box(m, "pole", 7, 2, 7, 2, 14, 2, STEEL)
    for i, (x, z, ax, an, w, d) in enumerate(((4, 7, "z", -22.5, 1, 2), (11, 7, "z", 22.5, 1, 2), (7, 4, "x", 22.5, 2, 1), (7, 11, "x", -22.5, 2, 1))):
        box(m, "leg%d" % i, x, 1, z, w, 9, d, YELLOW, 5, ([x + w / 2, 1, z + d / 2], ax, an))
    m.save()
    m = Machine("zip_post_top", "Zipline post, upper half", 143, light=7)
    box(m, "pole", 7, 0, 7, 2, 28, 2, STEEL)
    ring = box(m, "ring", 6, 12, 6, 4, 2, 4, YELLOW)
    m.rivets(ring.rect("north"), DARK)
    for s in (5, 10):
        box(m, "cheek%d" % s, s, 26, 5, 1, 5, 6, YELLOW)
    box(m, "wheel", 6, 27, 6, 4, 4, 4, IRON)
    lit(m, m.part("lamp", 7, 31, 7, 2, 1, 2), CYAN)
    m.save()
    variants = {}
    for half, model in (("lower", "zip_post"), ("upper", "zip_post_top")):
        for face, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270)):
            v = {"model": "nightblock:block/" + model}
            if y:
                v["y"] = y
            variants["facing=%s,half=%s" % (face, half)] = v
    write(os.path.join(OUT, "blockstates", "zip_post.json"), {"variants": variants})


def boards():
    for cracked in (False, True):
        m = Machine("gear_pad" + ("_cracked" if cracked else ""), "Launched platform", 150 + cracked, light=6)
        for i in range(4):
            drop = (0, 2, 1, 0)[i] if cracked else 0
            short = (0, 3, 0, 2)[i] if cracked else 0
            p = m.part("board%d" % i, i * 4, 13 - drop, short if i % 2 else 0, 4 if not cracked else 3, 3, 16 - short)
            for f in SHADE:
                r = p.rect(f)
                for y in range(r[3]):
                    for x in range(r[2]):
                        n = m.rng.randint(-8, 8)
                        k = 0.7 if x == 0 or m.rng.random() < 0.08 else 1
                        c = mix(BONE, (150, 132, 104), 0.35 if i % 2 else 0)
                        m.put(r, x, y, tuple(v * k * SHADE[f] + n for v in c))
                if f == "up":                              # nails, and green light along the seams
                    for y in (1, r[3] - 2):
                        m.put(r, r[2] // 2, y, IRON)
                    for y in range(r[3]):
                        if m.rng.random() < (0.75 if cracked else 0.45):
                            m.put(r, r[2] - 1, y, mul(GLOW, 0.8))
        for z in (2, 12):
            box(m, "strap%d" % z, 0, 12 - (2 if cracked else 0), z, 16, 1 if not cracked else 2, 2, IRON)
        m.save()
    write(os.path.join(OUT, "blockstates", "gear_pad.json"), {"variants": {
        "cracked=false": {"model": "nightblock:block/gear_pad"}, "cracked=true": {"model": "nightblock:block/gear_pad_cracked"}}})


def stand():
    """A tall open locker of four shelves: the zipline launcher, the grapple, the flare gun and, lowest, the platform launcher."""
    m = Machine("gear_stand", "Gear Stand", 160, light=9)
    frame = (58, 66, 74)
    box(m, "foot", 0, 0, 2, 16, 2, 13, DARK)
    back = box(m, "back", 1, 2, 12, 14, 28, 2, frame)
    r = back.rect("north")
    for y in range(1, 27, 3):                                # a peg board
        for x in range(1, 13, 3):
            m.put(r, x, y, mul(frame, 0.45))
    for s in (0, 15):
        side = box(m, "side%d" % s, s, 2, 3, 1, 28, 11, TEAL)
        for f in ("east", "west"):
            q = side.rect(f)
            for y in range(2, 26, 8):
                m.box(q, 2, y, 7, 1, mul(YELLOW, SHADE[f]), 4)
    for y in (8, 15, 22):
        shelf = box(m, "shelf%d" % y, 1, y, 5, 14, 1, 7, STEEL)
        m.box(shelf.rect("north"), 0, 0, 14, 1, CYAN, 6)
    head = box(m, "head", 0, 30, 2, 16, 2, 13, TEAL)
    m.box(head.rect("north"), 2, 0, 12, 1, CYAN, 6)
    m.box(head.rect("north"), 2, 1, 12, 1, YELLOW, 6)
    # top: the zipline launcher, lying along the shelf, its muzzle to the left as you look at it
    tube = box(m, "z_tube", 3, 27, 8, 10, 3, 3, TEAL)
    for f in ("north", "up"):
        for x in (0, 1, 8, 9):
            for y in range(3):
                m.put(tube.rect(f), x, y, YELLOW)
    box(m, "z_bolt", 13, 28, 9, 2, 1, 1, STEEL, 3)
    wound(m, m.part("z_reel", 6, 23, 7, 4, 4, 4), (112, 120, 128))
    box(m, "z_grip", 3, 24, 9, 1, 3, 1, GRIP, 3)
    # below it: the grapple
    body = box(m, "g_body", 3, 18, 8, 6, 3, 3, RUST)
    for x in (0, 5):
        for y in range(3):
            m.put(body.rect("north"), x, y, BRASS)
    box(m, "g_barrel", 9, 19, 9, 3, 1, 1, STEEL, 3)
    wound(m, m.part("g_drum", 4, 17, 7, 4, 4, 1), ROPE)
    box(m, "g_knuckle", 12, 18, 8, 1, 3, 3, BRASS)
    for y in (17, 21):
        box(m, "g_claw%d" % y, 12, y, 9, 3, 1, 1, IRON, 3)
    box(m, "g_grip", 4, 16, 9, 1, 2, 1, GRIP, 3)
    # then the flare gun
    barrel = box(m, "f_barrel", 6, 11, 7, 7, 4, 4, ORANGE)
    for f in ("north", "up"):
        for x in (0, 6):
            for y in range(4):
                m.put(barrel.rect(f), x, y, STEEL)
    m.box(barrel.rect("west"), 1, 1, 2, 2, (255, 96, 48), 6)
    m.box(barrel.rect("east"), 1, 1, 2, 2, (255, 96, 48), 6)
    box(m, "f_frame", 4, 11, 8, 2, 3, 2, IRON, 3)
    box(m, "f_grip", 3, 9, 8, 2, 3, 2, GRIP, 3)
    # bottom: the platform launcher
    barrel = m.part("p_barrel", 8, 2, 7, 5, 5, 4)
    slats(m, barrel)
    drum = m.part("p_drum", 4, 2, 6, 4, 6, 5)
    slats(m, drum)
    m.box(drum.rect("north"), 1, 2, 2, 3, GLOW, 8)
    m.box(barrel.rect("west"), 1, 1, 2, 3, GLOW, 8)
    m.box(barrel.rect("east"), 1, 1, 2, 3, GLOW, 8)
    box(m, "p_grip", 2, 2, 8, 2, 3, 1, GRIP, 3)
    m.save()
    write(os.path.join(OUT, "models", "item", "gear_stand.json"), {"parent": "nightblock:block/gear_stand"})
    write(os.path.join(OUT, "blockstates", "gear_stand.json"), {"variants": {"facing=" + f: ({"model": "nightblock:block/gear_stand", "y": y} if y else {"model": "nightblock:block/gear_stand"})
                                                                            for f, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})


def words():
    lang = os.path.join(OUT, "lang", "en_us.json")
    names = json.load(open(lang, encoding="utf-8"))
    names.update({"key.nightblock.gear": "Hold your gear", "block.nightblock.gear_stand": "Gear Stand", "block.nightblock.zip_post": "Zipline Post", "block.nightblock.gear_pad": "Launched Platform",
                  "item.nightblock.gear_zipline": "Zipline Launcher", "item.nightblock.gear_grapple": "Grapple", "item.nightblock.gear_pads": "Platform Launcher", "item.nightblock.gear_flare": "Flare Gun",
                  "item.nightblock.gear_boots": "Heavy Boots", "item.nightblock.gear_boot": "Heavy Boot", "item.nightblock.gear_frame": "Pack Frame", "item.nightblock.gear_bell": "Mourner's Bell", "item.nightblock.gear_purse": "Miser's Purse",
                  "item.nightblock.gear_claw": "Grapple Claw", "item.nightblock.gear_trolley": "Zipline Wheel"})
    write(lang, names, 2)
    tag = os.path.join(OUT, "..", "..", "data", "tacz", "tags", "blocks", "interact_key", "whitelist.json")
    t = json.load(open(tag, encoding="utf-8"))
    for b in ("nightblock:gear_stand", "nightblock:zip_post"):
        if b not in t["values"]:
            t["values"].append(b)
    write(tag, t, 2)


def hang():
    """The arms of someone on a line: up, holding the bar, the legs swinging a little."""
    def turn(*keys):
        return {"rotation": {"%.2f" % at: list(v) for at, v in keys}}
    write(os.path.join(OUT, "player_animation", "gear.json"), {"format_version": "1.8.0", "animations": {"gear_hang": {"animation_length": 1.6, "loop": True, "bones": {
        "right_arm": turn((0, (-172, 0, 10)), (0.8, (-176, 0, 10)), (1.6, (-172, 0, 10))),
        "left_arm": turn((0, (-172, 0, -10)), (0.8, (-176, 0, -10)), (1.6, (-172, 0, -10))),
        "right_leg": turn((0, (14, 0, 0)), (0.8, (24, 0, 0)), (1.6, (14, 0, 0))),
        "left_leg": turn((0, (26, 0, 0)), (0.8, (12, 0, 0)), (1.6, (26, 0, 0)))}}}})


if __name__ == "__main__":
    picture("gear_zipline", "Zipline Launcher", zipline, 139, 0.78)
    picture("gear_grapple", "Grapple", grapple, 140, 0.78)
    picture("gear_pads", "Platform Launcher", pads, 141, 0.95)
    picture("gear_flare", "Flare Gun", flare, 161, 0.95)
    picture("gear_boots", "Heavy Boots", boots, 163, 0.6)
    picture("gear_boot", "Heavy Boot", boot, 163, 0.9)
    picture("gear_frame", "Pack Frame", frame, 164, 0.55, (12, 205, 0), (0, -1.5, 0))
    picture("gear_bell", "Mourner's Bell", bell, 165, 0.85)
    picture("gear_purse", "Miser's Purse", purse, 166, 0.8)
    picture("gear_claw", "Grapple Claw", claw, 144, 1.1)
    picture("gear_trolley", "Zipline Wheel", trolley, 145, 0.9)
    posts()
    boards()
    stand()
    words()
    hang()
