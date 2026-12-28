"""The no man's land over the Crypt (0.173.0): the crucified, the caged, and the ground that hates you.

Its own script, not make_props.py: running that again would undo later touches to the older props.
"""
import json, os, random, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import make_props as mp
from make_props import Big, mul, WOOD, ROPE, IRON, BONE, ROT, RAG, BLOOD_DARK, EYE

A = mp.OUT
JAVA = os.path.join(mp.HERE, "..", "src", "main", "java", "dev", "nightblock", "NoMansList.java")
SKIN = mul(ROT, 0.92)
TIMBER = mul(WOOD, 0.62)
HOLLOW = (26, 14, 16)


def ribs(m, body, face="north"):
    """Opened from the breastbone down: a dark hollow with the ribs still across it."""
    r = body.rect(face)
    w, h = r[2], r[3]
    for y in range(2, h - 1):
        for x in range(2, w - 2):
            m.put(r, x, y, HOLLOW if y % 3 else mul(BONE, 0.85))


def nail(m, name, x, y, z):
    m.plain(m.part(name, x, y, z, 1, 1, 2, solid=False), mul(IRON, 0.7), 4, "rust")


def bowed(m, x, y, z, rot):
    """No face to see: the hair has fallen over it, and the mouth hangs open far too long underneath."""
    head = m.part("head", x, y, z, 7, 8, 7, rot, solid=False)
    m.plain(head, SKIN, 7)
    r = head.rect("north")
    for ex in (1, 4):
        for k in range(2):
            m.put(r, ex + k, 2, EYE)
            m.put(r, ex + k, 3, EYE)
    for yy in range(5, 8):
        for xx in range(2, 5):
            m.put(r, xx, yy, EYE)
    jaw = m.part("jaw", x + 1, y - 4, z, 5, 3, 5, rot, solid=False)
    m.plain(jaw, mul(SKIN, 0.85), 6)
    r = jaw.rect("up")
    for xx in range(1, 4):
        for zz in range(1, 4):
            m.put(r, xx, zz, HOLLOW)
    m.plain(m.part("hair", x - 0.5, y + 4, z + 1, 8, 5, 7, rot, solid=False), (38, 32, 30), 6)


def crucified():
    m = Big("crucified", "Crucified", 731, size=512)
    m.plain(m.part("mound", 2, 0, 3, 12, 3, 12), (58, 46, 38), 8)
    m.plain(m.part("post", 6, 0, 8, 4, 62, 4), TIMBER, 7, "wood")
    m.plain(m.part("beam", -15, 46, 8.5, 46, 4, 3), TIMBER, 7, "wood")
    m.plain(m.part("rope0", 5, 45, 7.5, 6, 6, 5, solid=False), ROPE, 7)
    body = m.part("body", 3.5, 28, 4, 9, 17, 4, solid=False)
    m.plain(body, SKIN, 7)
    ribs(m, body)
    m.plain(m.part("rags", 3, 23, 3.5, 10, 7, 5, solid=False), RAG, 9)
    # Its arms were pulled until they reached the ends of the beam: half as long again as they ought to be.
    for i, (x, rot) in enumerate(((-13, ([4, 45, 6], "z", 0)), (12, ([12, 45, 6], "z", 0)))):
        m.plain(m.part("arm%d" % i, x, 45, 5.5, 17, 3, 3, solid=False), SKIN, 7)
        hx = -15 if i == 0 else 28
        m.plain(m.part("hand%d" % i, hx, 44, 5, 3, 5, 3, solid=False), mul(SKIN, 0.8), 6)
        nail(m, "nail%d" % i, hx + 1, 46, 4)
        for k in range(3):
            m.plain(m.part("finger%d_%d" % (i, k), hx + k * 1.0, 40 - k % 2, 5.5, 1, 4 + k % 2, 1, solid=False), mul(SKIN, 0.7), 5)
    for i, x in enumerate((4, 8.5)):
        m.plain(m.part("leg%d" % i, x, 9, 5 + i * 0.4, 3, 15, 3, solid=False), mul(SKIN, 0.92), 7)
        m.plain(m.part("foot%d" % i, x, 6, 3.5 + i * 0.4, 3, 3, 5, solid=False), mul(SKIN, 0.75), 6)
    nail(m, "nail_feet", 7.5, 8, 3)
    bowed(m, 4.5, 44, 1, ([8, 46, 5], "x", -22.5))
    return m


def crucified_inverted():
    m = Big("crucified_inverted", "Crucified, Upside Down", 732, size=512)
    m.plain(m.part("mound", 1, 0, 3, 14, 3, 12), (58, 46, 38), 8)
    m.plain(m.part("post", 6, 0, 8, 4, 60, 4), TIMBER, 7, "wood")
    m.plain(m.part("beam", -10, 18, 8.5, 36, 4, 3), TIMBER, 7, "wood")
    body = m.part("body", 3.5, 21, 4, 9, 17, 4, solid=False)
    m.plain(body, RAG, 9)
    m.plain(m.part("hips", 3.5, 38, 4, 9, 6, 4, solid=False), mul(RAG, 0.8), 8)
    for i, x in enumerate((4, 8.5)):
        m.plain(m.part("leg%d" % i, x, 44, 5, 3, 12, 3, solid=False), SKIN, 7)
    m.plain(m.part("rope", 3.5, 52, 4.5, 9, 3, 8, solid=False), ROPE, 7)
    for i, x in enumerate((-9, 12.5)):
        m.plain(m.part("arm%d" % i, x, 19, 5.5, 12, 3, 3, solid=False), SKIN, 7)
        nail(m, "nail%d" % i, -8 if i == 0 else 23, 20, 4)
    # A sack over the head, tied, with something pushing out against it from inside: the shape of a scream.
    sack = m.part("sack", 3.5, 10, 2.5, 9, 11, 8, solid=False)
    m.plain(sack, (142, 124, 94), 7)
    r = sack.rect("north")
    for x in range(2, 7):
        for y in range(2, 7):
            m.put(r, x, y, BLOOD_DARK if 2 < x < 6 and 2 < y < 6 else (104, 88, 66))
    m.plain(m.part("tie", 3, 19, 2, 10, 2, 9, solid=False), ROPE, 6)
    return m


def gibbet_full():
    m = mp.gibbet()
    m.name, m.title = "gibbet_full", "Occupied Gibbet"
    body = m.part("body", 20, 26, 6, 8, 10, 4, solid=False)
    m.plain(body, RAG, 8)
    ribs(m, body)
    m.plain(m.part("hips", 20, 23, 4, 8, 3, 6, solid=False), mul(RAG, 0.8), 7)
    head = m.part("skull_head", 20.5, 35, 2.5, 6, 6, 6, ([24, 36, 6], "z", 22.5), solid=False)
    m.plain(head, mul(BONE, 0.95), 6)
    r = head.rect("north")
    for ex in (1, 4):
        m.put(r, ex, 2, EYE); m.put(r, ex, 3, EYE)
    for x in range(1, 5):
        m.put(r, x, 5, EYE)
    # Legs through the floor of the cage, and one arm out between the bars, reaching down for whoever passes.
    for i, x in enumerate((20.5, 24.5)):
        m.plain(m.part("leg%d" % i, x, 9 + 3 * i, 4, 3, 14 - 3 * i, 3, solid=False), SKIN, 7)
    m.plain(m.part("reach", 25, 16, -1, 3, 18, 3, solid=False), SKIN, 7)
    for k in range(4):
        m.plain(m.part("claw%d" % k, 24.6 + k * 0.9, 11 + k % 2, -1 + (k % 3) * 0.7, 1, 5, 1, solid=False), mul(SKIN, 0.7), 5)
    return m


def empty_cross():
    """What the Crucified leaves: the timber, the ropes hanging undone, and dark marks where it was held."""
    m = Big("empty_cross", "Empty Cross", 733, size=512)
    m.plain(m.part("mound", 2, 0, 3, 12, 3, 12), (58, 46, 38), 8)
    post = m.part("post", 6, 0, 8, 4, 62, 4)
    m.plain(post, TIMBER, 7, "wood")
    beam = m.part("beam", -15, 46, 8.5, 46, 4, 3)
    m.plain(beam, TIMBER, 7, "wood")
    for x0 in (0, 43):
        for x in range(3):
            for y in range(1, 4):
                m.put(beam.rect("north"), x0 + x, y, BLOOD_DARK)
    m.plain(m.part("rope0", 5, 45, 7.5, 6, 6, 5, solid=False), ROPE, 7)
    m.plain(m.part("rope1", 5.5, 33, 7, 1, 12, 1, solid=False), ROPE, 7)
    m.plain(m.part("rope2", 9.5, 37, 7, 1, 8, 1, solid=False), ROPE, 7)
    return m


BIG = [crucified, crucified_inverted, gibbet_full, empty_cross]


def walker():
    """The skin of the Crucified: the prop's body, box for box (CrucifiedModel)."""
    r = random.Random(734)
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    shade = {"up": 1.0, "down": 0.72, "north": 1.0, "south": 0.95, "west": 0.9, "east": 0.9}

    def box(u, v, w, h, d, c, noise):
        rects = {"up": (u + d, v, w, d), "down": (u + d + w, v, w, d), "west": (u, v + d, d, h), "north": (u + d, v + d, w, h),
                 "east": (u + d + w, v + d, d, h), "south": (u + 2 * d + w, v + d, w, h)}
        for f, (x0, y0, W, H) in rects.items():
            for y in range(H):
                for x in range(W):
                    n = r.randint(-noise, noise)
                    im.putpixel((x0 + x, y0 + y), tuple(max(0, min(255, int(k * shade[f]) + n)) for k in c) + (255,))
        return rects

    def put(rect, x, y, c):
        im.putpixel((rect[0] + x, rect[1] + y), tuple(int(k) for k in c) + (255,))

    head = box(0, 0, 7, 8, 7, SKIN, 7)["north"]
    for ex in (1, 4):
        for k in range(4):
            put(head, ex + k % 2, 2 + k // 2, EYE)
    for y in range(5, 8):
        for x in range(2, 5):
            put(head, x, y, EYE)
    box(28, 0, 8, 5, 7, (38, 32, 30), 6)
    jaw = box(0, 15, 5, 3, 5, mul(SKIN, 0.85), 6)["up"]
    for x in range(1, 4):
        for z in range(1, 4):
            put(jaw, x, z, HOLLOW)
    body = box(0, 23, 9, 17, 4, SKIN, 7)["north"]
    for y in range(2, 16):
        for x in range(2, 7):
            put(body, x, y, HOLLOW if y % 3 else mul(BONE, 0.85))
    box(26, 12, 10, 7, 5, RAG, 9)
    box(26, 24, 3, 17, 3, SKIN, 7)
    box(38, 24, 3, 15, 3, mul(SKIN, 0.92), 7)
    box(26, 44, 3, 3, 5, mul(SKIN, 0.75), 6)
    box(42, 44, 3, 5, 3, mul(SKIN, 0.8), 6)
    box(50, 24, 1, 5, 1, mul(SKIN, 0.7), 5)
    box(50, 32, 1, 1, 6, mul(IRON, 0.7), 4)
    im.save(os.path.join(A, "textures", "entity", "crucified_walker.png"))


def dirt(name, seed, bits):
    """Black grave earth, damp red under it, with bone coming up through it."""
    r = random.Random(seed)
    im = Image.new("RGB", (16, 16))
    base = [[r.choice((0, 0, 0, 1, 2)) for _ in range(8)] for _ in range(8)]
    for y in range(16):
        for x in range(16):
            c = ((44, 33, 33), (35, 26, 28), (58, 38, 36))[base[y // 2][x // 2]]
            k = r.uniform(0.96, 1.04)
            im.putpixel((x, y), tuple(int(v * k) for v in c))
    for shape in bits:
        ox, oy = r.randrange(2, 9), r.randrange(2, 9)
        for y, row in enumerate(shape):
            for x, ch in enumerate(row):
                if ch != ".":
                    im.putpixel((ox + x, oy + y), (186, 176, 150) if ch == "#" else (112, 98, 84))
    im.save(os.path.join(A, "textures", "block", name + ".png"))


TEETH = ["#.#.#", "#o#o#", "o...o"]
FINGER = ["#....", "o#...", "..#o.", "...##"]


def write(p, o):
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(o, f, indent=1)
        f.write("\n")


def build():
    p = os.path.join(A, "lang", "en_us.json")
    with open(p, encoding="utf-8") as f:
        lang = json.load(f)
    rows = []
    for f in BIG:
        m = f()
        rows.append(mp.big_row(m, lang))
        write(os.path.join(A, "models", "item", m.name + ".json"), {"parent": "nightblock:block/" + m.name})
    names = ["cursed_gravedirt", "cursed_gravedirt_1", "cursed_gravedirt_2", "cursed_gravedirt_3"]
    for i, n in enumerate(names):
        dirt(n, 40 + i, ((), (), (TEETH,), (FINGER,))[i])
        write(os.path.join(A, "models", "block", n + ".json"), {"parent": "minecraft:block/cube_all", "textures": {"all": "nightblock:block/" + n}})
    write(os.path.join(A, "blockstates", "cursed_gravedirt.json"), {"variants": {"": [dict({"model": "nightblock:block/" + n, "weight": (14, 14, 1, 1)[i]}, **({"y": y} if y else {}))
          for i, n in enumerate(names) for y in (0, 90, 180, 270)]}})
    write(os.path.join(A, "models", "item", "cursed_gravedirt.json"), {"parent": "nightblock:block/cursed_gravedirt"})
    walker()
    lang["entity.nightblock.crucified_walker"] = "The Crucified"
    lang["item.nightblock.crucified_walker_spawn_egg"] = "The Crucified Spawn Egg"
    write(os.path.join(A, "models", "item", "crucified_walker_spawn_egg.json"), {"parent": "minecraft:item/template_spawn_egg"})
    lang["block.nightblock.cursed_gravedirt"] = "Cursed Gravedirt"
    lang.pop("block.nightblock.quicklime", None)
    with open(p, "w", encoding="utf-8", newline="\n") as f:
        json.dump(lang, f, indent=2, ensure_ascii=False)
        f.write("\n")
    with open(JAVA, "w", encoding="utf-8", newline="\n") as f:
        f.write("package dev.nightblock;\n\n/** Written by tools/make_nomans.py: what stands in the no man's land over the Crypt. Rows as PropList.BIG. */\n"
                "final class NoMansList {\n    private NoMansList() {}\n\n    static final Object[][] BIG = {\n" + "\n".join(rows) + "\n    };\n}\n")
    print("wrote", len(BIG), "props")


if __name__ == "__main__":
    build()
