"""The Gunsmith (a two-block machine: a workbench with a vise, a rifle in its cradle and a pegboard of sights and
grips) and the Attachment Case (a small hard-shell case, the item that drops from specials and bosses). Same method as
the machines: box models, textures painted here from scratch, nothing from vanilla or anyone's pack.

Run from the project folder:  python tools/make_gunsmith.py
Writes  assets/nightblock/models/block/gunsmith.json, attachment_case.json, their textures in textures/block,
        blockstates/gunsmith.json, models/item/gunsmith.json, models/item/attachment_case.json and the names in
        lang/en_us.json
"""
import json, os
import make_machines as mm
from make_machines import Machine, mul, mix, SHADE, DARK, STEEL

OUT = mm.OUT
WOOD = (132, 92, 56)
DARKWOOD = (78, 56, 40)
PEG = (176, 140, 96)
GUNMETAL = (58, 62, 72)
BRASS = (214, 170, 76)
GLASS = (120, 200, 255)
RED = (230, 60, 60)
OLIVE = (86, 98, 58)


def planks(m, p, c, every=3):
    for f in SHADE:
        r = p.rect(f)
        for y in range(r[3]):
            for x in range(r[2]):
                k = 0.66 if (y if f not in ("up", "down") else x) % every == every - 1 else 1.0
                n = m.rng.randint(-5, 5)
                m.put(r, x, y, tuple(v * k * SHADE[f] + n for v in c))


def gunsmith():
    m = Machine("gunsmith", "Gunsmith (attachments for the gun in your hand)", 61, light=7)
    # The bench: four legs, a thick top, a drawer front with brass pulls.
    for i, (x, z) in enumerate(((0, 1), (14, 1), (0, 13), (14, 13))):
        m.skin(m.part("leg%d" % i, x, 0, z, 2, 10, 2), DARKWOOD, 4)
    drawers = m.part("drawers", 1, 5, 2, 14, 5, 11)
    planks(m, drawers, WOOD, every=5)
    r = drawers.rect("north")
    m.frame(r, 0, 0, 7, 5, mul(DARKWOOD, 0.9))
    m.frame(r, 7, 0, 7, 5, mul(DARKWOOD, 0.9))
    for x in (3, 10):
        m.put(r, x, 2, BRASS)
        m.put(r, x + 1, 2, BRASS)
    m.skin(m.part("shelf", 1, 1, 3, 14, 1, 10), DARKWOOD, 4)
    top = m.part("top", 0, 10, 1, 16, 2, 14)
    planks(m, top, mul(WOOD, 1.1), every=4)
    m.rivets(top.rect("north"), mul(DARK, 1.6), 0)

    # A vise at the front left.
    m.skin(m.part("vise_base", 1, 12, 2, 4, 2, 4), GUNMETAL, 5)
    jaw = m.part("vise_jaw", 1, 14, 2, 4, 3, 1)
    m.skin(jaw, mul(GUNMETAL, 1.2), 5)
    m.skin(m.part("vise_jaw_back", 1, 14, 5, 4, 3, 1), mul(GUNMETAL, 1.2), 5)
    m.skin(m.part("vise_screw", 2, 15, 0, 1, 1, 2), STEEL, 3)
    m.skin(m.part("vise_handle", 0, 15, 0, 4, 1, 1), BRASS, 4)

    # A rifle in its cradle along the bench: steel barrel, wooden stock, a scope on top.
    m.skin(m.part("cradle_a", 6, 12, 7, 1, 2, 3), DARKWOOD, 3)
    m.skin(m.part("cradle_b", 13, 12, 7, 1, 2, 3), DARKWOOD, 3)
    barrel = m.part("barrel", 3, 14, 8, 8, 1, 1)
    m.skin(barrel, GUNMETAL, 3)
    receiver = m.part("receiver", 10, 13, 7, 3, 3, 3)
    m.skin(receiver, mul(GUNMETAL, 0.9), 4)
    stock = m.part("stock", 13, 13, 7, 3, 2, 3)
    m.skin(stock, mul(WOOD, 0.9), 5)
    m.skin(m.part("mag", 11, 11, 8, 1, 2, 1), mul(GUNMETAL, 0.8), 3)
    scope = m.part("scope", 9, 16, 8, 4, 1, 1)
    m.skin(scope, DARK, 3)
    for f in ("east", "west"):
        m.put(scope.rect(f), 0, 0, GLASS)

    # Bits on the bench: a tin of screws, a red-dot sight waiting to go on.
    tin = m.part("tin", 6, 12, 2, 2, 1, 2)
    m.skin(tin, STEEL, 3)
    m.put(tin.rect("up"), 0, 0, BRASS)
    m.put(tin.rect("up"), 1, 1, BRASS)
    dot = m.part("red_dot", 9, 12, 3, 2, 2, 2)
    m.skin(dot, DARK, 3)
    m.put(dot.rect("north"), 0, 0, RED)

    # The pegboard behind, floor of the bench to near the top of the second block, with what hangs on it.
    board = m.part("pegboard", 0, 12, 15, 16, 18, 1)
    for f in SHADE:
        rr = board.rect(f)
        m.fill(rr, mul(PEG, SHADE[f]), 5)
        if f == "north":
            for y in range(1, rr[3], 3):
                for x in range(1, rr[2], 3):
                    m.put(rr, x, y, mul(PEG, 0.55))
            m.frame(rr, 0, 0, rr[2], rr[3], mul(DARKWOOD, 1.0))
    # Hanging: a long scope, a grip, a silencer, a stock, a sign with a crosshair.
    hang = [("hang_scope", 2, 25, 6, 2, DARK), ("hang_silencer", 9, 25, 5, 1, mul(GUNMETAL, 1.3)),
            ("hang_grip", 3, 19, 1, 4, mul(GUNMETAL, 1.1)), ("hang_stock", 11, 17, 3, 4, mul(WOOD, 0.85))]
    for name, x, y, w, h, c in hang:
        p = m.part(name, x, y, 14, w, h, 1)
        m.skin(p, c, 3)
        m.put(p.rect("north"), 0, 0, mul(c, 1.5))
    m.skin(m.part("hang_scope_lens", 1, 25, 14, 1, 2, 1), GLASS, 2)
    for x in (4, 11):
        m.skin(m.part("peg%d" % x, x, 28 if x == 4 else 22, 14, 1, 1, 1), STEEL, 2)
    sign = m.part("sign", 5, 20, 14, 5, 5, 1)
    m.skin(sign, DARK, 3)
    m.stamp_mid(sign.rect("north"), ["..#..", "..#..", "##o##", "..#..", "..#.."], {"#": RED, "o": (255, 230, 120)})
    # A lamp on an arm over the bench.
    m.skin(m.part("lamp_arm", 7, 29, 9, 1, 1, 6), GUNMETAL, 2)
    lamp = m.part("lamp", 6, 26, 8, 3, 3, 3)
    m.skin(lamp, mul(GUNMETAL, 1.1), 3)
    m.box(lamp.rect("down"), 0, 0, 3, 3, (255, 236, 170), 6)
    return m


def case():
    m = Machine("attachment_case", "Attachment Case", 62, light=0)
    shell = m.part("shell", 2, 0, 4, 12, 5, 8)
    for f in SHADE:
        r = shell.rect(f)
        m.fill(r, mul(OLIVE, SHADE[f]), 6)
        if f in ("north", "south", "east", "west"):
            for x in range(r[2]):
                m.put(r, x, 2, mul(OLIVE, 0.6 * SHADE[f]))          # where the lid meets the body
        if f == "up":
            m.frame(r, 0, 0, r[2], r[3], mul(OLIVE, 0.8))
            m.stamp_mid(r, ["..#..", "..#..", "##o##", "..#..", "..#.."], {"#": (232, 226, 200), "o": RED})
    for i, x in enumerate((3, 10)):
        latch = m.part("latch%d" % i, x, 1, 3, 2, 2, 1)
        m.skin(latch, STEEL, 3)
    m.skin(m.part("handle_l", 5, 5, 7, 1, 1, 2), DARK, 2)
    m.skin(m.part("handle_r", 10, 5, 7, 1, 1, 2), DARK, 2)
    m.skin(m.part("handle", 5, 6, 7, 6, 1, 2), DARK, 3)
    return m


def write(path, obj):
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=1)


def build():
    g = gunsmith()
    g.save()
    c = case()
    c.save()
    model = c.model()
    model["display"] = {"gui": {"rotation": [30, 225, 0], "translation": [0, 1.5, 0], "scale": [1.0, 1.0, 1.0]},
                        "ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
                        "fixed": {"rotation": [0, 180, 0], "scale": [0.8, 0.8, 0.8]},
                        "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [0.45, 0.45, 0.45]},
                        "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]}}
    write(os.path.join(OUT, "models", "block", "attachment_case.json"), model)
    write(os.path.join(OUT, "models", "item", "attachment_case.json"), {"parent": "nightblock:block/attachment_case"})
    write(os.path.join(OUT, "blockstates", "gunsmith.json"),
          {"variants": {"facing=%s" % d: ({"model": "nightblock:block/gunsmith", "y": y} if y else {"model": "nightblock:block/gunsmith"})
                        for d, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    write(os.path.join(OUT, "models", "item", "gunsmith.json"),
          {"parent": "nightblock:block/gunsmith",
           "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, -4, 0], "scale": [0.4, 0.4, 0.4]},
                       "ground": {"translation": [0, 2, 0], "scale": [0.2, 0.2, 0.2]},
                       "fixed": {"translation": [0, -4, 0], "scale": [0.4, 0.4, 0.4]},
                       "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2, 0], "scale": [0.25, 0.25, 0.25]},
                       "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [0.3, 0.3, 0.3]},
                       "firstperson_lefthand": {"rotation": [0, 225, 0], "scale": [0.3, 0.3, 0.3]}}})
    lang = os.path.join(OUT, "lang", "en_us.json")
    names = json.load(open(lang, encoding="utf-8"))
    names["block.nightblock.gunsmith"] = "Gunsmith"
    names["item.nightblock.attachment_case"] = "Attachment Case"
    with open(lang, "w", encoding="utf-8", newline="\n") as f:
        json.dump(names, f, indent=2, ensure_ascii=False)
        f.write("\n")
    print("wrote gunsmith (%d parts) and attachment_case (%d parts)" % (len(g.parts), len(c.parts)))


if __name__ == "__main__":
    build()
