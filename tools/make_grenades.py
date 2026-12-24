"""The grenades (0.99.0): the item pictures of the Frag Grenade and the Disco Hen, the hen's skin (a wind-up tin hen in
dark glasses and a party hat; its boxes are in DiscoHenModel.java) and the Hen House, the vending machine that sells her.
Everything painted here from scratch, nothing from vanilla or anyone's pack.

Run from the project folder:  python tools/make_grenades.py
"""
import json, os, random
from PIL import Image
import make_machines as mm
from make_machines import Machine, mul, mix, SHADE, DARK, STEEL

OUT = mm.OUT
WHITE, CREAM, RED, ORANGE, YELLOW = (238, 236, 228), (214, 208, 192), (206, 48, 44), (240, 150, 40), (250, 214, 74)
PINK, CYAN, BLACK, BRASS = (244, 92, 176), (84, 214, 236), (26, 24, 32), (214, 170, 76)


def icon(name, pal, rows):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != " ":
                img.putpixel((x, y), pal[ch] + (255,))
    img.save(os.path.join(OUT, "textures", "item", name + ".png"))
    with open(os.path.join(OUT, "models", "item", name + ".json"), "w", encoding="utf-8", newline="\n") as f:
        f.write('{"parent": "minecraft:item/generated", "textures": {"layer0": "nightblock:item/%s"}, "display": {'
                '"firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 4.2, 1.13], "scale": [0.4, 0.4, 0.4]}, '
                '"firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 4.2, 1.13], "scale": [0.4, 0.4, 0.4]}, '
                '"thirdperson_righthand": {"translation": [0, 3, 1], "scale": [0.4, 0.4, 0.4]}}}\n' % name)


def icons():
    icon("frag_grenade", {"o": (24, 28, 22), "g": (84, 104, 56), "l": (124, 148, 82), "d": (56, 72, 40), "s": (150, 156, 166), "h": (212, 216, 224), "r": BRASS}, [
        "                ",
        "     oooo  oo   ",
        "    osshho orro ",
        "    ossssoor  ro",
        "     oosshor  ro",
        "     osssshorro ",
        "    ooooooosoo  ",
        "   olldgglohso  ",
        "  ollgdggdgoso  ",
        "  olgddddddoso  ",
        "  oggdggldgoo   ",
        "  oggdggddgo    ",
        "  oddddddddo    ",
        "   ogdggdgo     ",
        "    oddddo      ",
        "     oooo       "])
    icon("disco_hen", {"o": (44, 38, 48), "w": WHITE, "c": CREAM, "r": RED, "y": ORANGE, "k": BLACK, "p": PINK, "t": CYAN, "b": BRASS}, [
        "     oo         ",
        "    otpo        ",
        "    opto        ",
        "   optppo       ",
        "   owwwwo       ",
        "   kkkkko  bb   ",
        " oyokkwko b  b  ",
        " oyywwwwo  bb   ",
        "  orowwwo  b oo ",
        "   rowwwwoob owo",
        "   owwwwwwwwowwo",
        "   owwcccwwwwwo ",
        "   owwwcccwwwo  ",
        "    owwwwwwwo   ",
        "     ooyooyo    ",
        "     oyy oyy    "])


# ---- the hen's skin: the same boxes as DiscoHenModel, u v w h d
BOXES = {"body": (0, 0, 6, 6, 8), "wing": (28, 0, 1, 4, 5), "head": (0, 14, 4, 6, 3), "beak": (14, 14, 4, 2, 2),
         "wattle": (14, 18, 2, 2, 1), "shades": (26, 14, 5, 2, 1), "hat": (38, 14, 3, 2, 3), "tip": (50, 14, 1, 2, 1),
         "key": (0, 24, 5, 3, 1), "shaft": (12, 24, 1, 2, 1), "leg": (16, 24, 1, 4, 1), "foot": (20, 24, 3, 1, 3), "tail": (32, 24, 4, 3, 2)}


def faces(b):
    u, v, w, h, d = b
    return {"west": (u, v + d, d, h), "north": (u + d, v + d, w, h), "east": (u + d + w, v + d, d, h),
            "south": (u + 2 * d + w, v + d, w, h), "up": (u + d, v, w, d), "down": (u + d + w, v, w, d)}


def skin():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    rng = random.Random(99)

    def paint(name, colour):
        for f, (x, y, w, h) in faces(BOXES[name]).items():
            for j in range(h):
                for i in range(w):
                    c = colour(f, i, j, w, h) if callable(colour) else colour
                    n = rng.randint(-4, 4)
                    img.putpixel((x + i, y + j), tuple(max(0, min(255, int(k * SHADE[f]) + n)) for k in c) + (255,))

    # Tin plates: a seam round the middle, rivets, feathers stamped into the sides.
    def tin(f, i, j, w, h):
        if f in ("east", "west", "north", "south"):
            if j == h // 2:
                return mul(CREAM, 0.8)
            if (i + j * 2) % 5 == 0:
                return CREAM
        return WHITE
    paint("body", tin)
    paint("wing", lambda f, i, j, w, h: CYAN if j == h - 1 else PINK if j == h - 2 else WHITE)
    paint("tail", lambda f, i, j, w, h: PINK if j == 0 else CYAN if j == 1 else YELLOW)
    paint("head", WHITE)
    paint("beak", ORANGE)
    paint("wattle", RED)
    paint("shades", lambda f, i, j, w, h: (120, 200, 255) if f == "north" and j == 0 and i in (0, 3) else BLACK)
    paint("hat", lambda f, i, j, w, h: PINK if (i + j) % 2 else CYAN)
    paint("tip", YELLOW)
    paint("key", lambda f, i, j, w, h: mul(BRASS, 0.45) if f in ("north", "south") and j == 1 and i in (1, 3) else BRASS)
    paint("shaft", mul(BRASS, 0.8))
    paint("leg", ORANGE)
    paint("foot", mul(ORANGE, 0.9))
    img.save(os.path.join(OUT, "textures", "entity", "disco_hen.png"))


HEN = ["....t.....", "...ptp....", "...www....", "..kkkkk...", ".yywwww.w.", "..rwwwwwww", "...wwccwww", "...wwwccw.", "....wwww..", "....y..y.."]


def henhouse():
    m = Machine("hen_house", "Hen House (Disco Hens, once a run)", 73, light=10)
    barn, trim = (176, 44, 40), (240, 234, 220)
    m.skin(m.part("base", 0, 0, 1, 16, 2, 14), DARK, 4)
    body = m.part("body", 1, 2, 2, 14, 22, 12)
    for f in SHADE:
        r = body.rect(f)
        for y in range(r[3]):
            for x in range(r[2]):
                k = 0.74 if f not in ("up", "down") and x % 4 == 3 else 1.0      # barn boards
                n = m.rng.randint(-5, 5)
                m.put(r, x, y, tuple(v * k * SHADE[f] + n for v in barn))
    for f in ("east", "west"):                                                    # the white cross on a barn door
        r = body.rect(f)
        m.frame(r, 1, 5, 10, 12, mul(trim, SHADE[f]))
        for i in range(10):
            m.put(r, 1 + i, 5 + i * 11 // 9, mul(trim, SHADE[f]))
            m.put(r, 10 - i, 5 + i * 11 // 9, mul(trim, SHADE[f]))
    r = body.rect("north")
    m.frame(r, 0, 1, 14, 14, trim)
    m.glass(r, 1, 2, 12, 12, (64, 34, 92))
    for x, y, c in ((2, 3, PINK), (11, 4, CYAN), (3, 7, YELLOW), (12, 9, PINK), (2, 11, CYAN)):
        m.put(r, x, y, c)
    m.stamp(r, 2, 3, HEN, {"w": WHITE, "c": CREAM, "r": RED, "y": ORANGE, "k": BLACK, "p": PINK, "t": CYAN})
    m.box(r, 2, 17, 7, 4, BLACK, 2)                                               # the tray, with straw in it
    for x in range(2, 9):
        m.put(r, x, 20, YELLOW if x % 2 else mul(YELLOW, 0.75))
    m.box(r, 11, 16, 2, 1, STEEL, 2)
    m.put(r, 11, 18, (110, 240, 120))
    m.put(r, 12, 18, RED)
    m.skin(m.part("knob", 11, 5, 1, 2, 2, 1), BRASS, 3)
    # The roof, in steps, and a mirror ball under a party hat of lamps.
    m.skin(m.part("eave", 0, 24, 1, 16, 2, 14), (92, 66, 52), 5)
    m.skin(m.part("roof", 2, 26, 1, 12, 2, 14), (108, 78, 60), 5)
    sign = m.part("sign", 3, 24, 0, 10, 3, 1)
    m.skin(sign, BLACK, 2)
    for x in range(10):
        m.put(sign.rect("north"), x, 0 if x % 2 else 2, (PINK, CYAN, YELLOW)[x % 3])
    ball = m.part("ball", 6, 28, 6, 4, 4, 4)
    for f in SHADE:
        rr = ball.rect(f)
        for y in range(rr[3]):
            for x in range(rr[2]):
                m.put(rr, x, y, (CYAN, WHITE, STEEL, PINK, (200, 210, 230))[(x * 2 + y * 3) % 5])
    m.save()


def write(path, obj):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=1)


def build():
    icons()
    skin()
    henhouse()
    # State and item model as the other machines have them.
    for folder in ("blockstates", os.path.join("models", "item")):
        with open(os.path.join(OUT, folder, "gunsmith.json"), encoding="utf-8") as f:
            text = f.read().replace("gunsmith", "hen_house")
        write(os.path.join(OUT, folder, "hen_house.json"), json.loads(text))
    lang = os.path.join(OUT, "lang", "en_us.json")
    names = json.load(open(lang, encoding="utf-8"))
    names.update({"block.nightblock.hen_house": "Hen House", "item.nightblock.frag_grenade": "Frag Grenade", "item.nightblock.disco_hen": "Disco Hen",
                  "entity.nightblock.disco_hen": "Disco Hen", "entity.nightblock.grenade": "Grenade"})
    with open(lang, "w", encoding="utf-8", newline="\n") as f:
        json.dump(names, f, indent=2, ensure_ascii=False)
        f.write("\n")
    tag = os.path.join(OUT, "..", "..", "data", "tacz", "tags", "blocks", "interact_key", "whitelist.json")
    t = json.load(open(tag, encoding="utf-8"))
    if "nightblock:hen_house" not in t["values"]:
        t["values"].append("nightblock:hen_house")
        with open(tag, "w", encoding="utf-8", newline="\n") as f:
            json.dump(t, f, indent=2)
            f.write("\n")


if __name__ == "__main__":
    build()
