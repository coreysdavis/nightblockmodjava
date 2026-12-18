"""The five power-up pickups, as small box models with their own painted textures (same method as the machines:
nothing from vanilla, nothing from anyone else's pack). They are items, shown large and spinning where a monster dropped
them.

Run from the project folder:  python tools/make_powerups.py
Writes  assets/nightblock/models/item/powerup_<name>.json, textures/item/powerup_<name>.png
        build/powerups/preview.json   the same boxes, for the Blender preview (devtools/machines/blender_preview.py)
"""
import json, os
import make_machines as mm
from make_machines import Machine, mul, mix, SHADE, gem

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "nightblock")
PREVIEW = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "build", "powerups")
BIG = 1.1      # how large a pickup lies in the world (1 = an ordinary dropped item model of this size)


class Pickup(Machine):
    def model(self):
        m = super().model()
        m["credit"] = "Nightblock - made with tools/make_powerups.py"
        m["textures"] = {"t": "nightblock:item/" + self.name, "particle": "nightblock:item/" + self.name}
        m["display"] = {"gui": {"rotation": [25, 35, 0], "scale": [0.95, 0.95, 0.95]},
                        "ground": {"translation": [0, 2, 0], "scale": [BIG, BIG, BIG]},
                        "fixed": {"rotation": [0, 180, 0], "scale": [0.9, 0.9, 0.9]},
                        "thirdperson_righthand": {"rotation": [0, 0, 0], "translation": [0, 3, 1], "scale": [0.5, 0.5, 0.5]},
                        "firstperson_righthand": {"rotation": [0, 30, 0], "translation": [0, 3, 0], "scale": [0.6, 0.6, 0.6]}}
        return m

    def save(self):
        os.makedirs(os.path.join(OUT, "models", "item"), exist_ok=True)
        os.makedirs(os.path.join(OUT, "textures", "item"), exist_ok=True)
        tex = os.path.join(OUT, "textures", "item", self.name + ".png")
        self.img.save(tex)
        with open(os.path.join(OUT, "models", "item", self.name + ".json"), "w", encoding="utf-8", newline="\n") as f:
            json.dump(self.model(), f, indent=1)
        return {"name": self.name, "title": self.title, "texture": os.path.abspath(tex).replace("\\", "/"), "size": mm.S, "light": self.light,
                "parts": [{"name": p.name, "from": [p.x, p.y, p.z], "to": [p.x + p.w, p.y + p.h, p.z + p.d],
                           "rot": p.rot, "faces": {f: list(p.rect(f)) for f in SHADE}} for p in self.parts]}


def glow(m, p, c, hot=(255, 255, 255)):
    """A lit surface: brightest in the middle of every face."""
    for f in SHADE:
        r = p.rect(f)
        cx, cy = (r[2] - 1) / 2.0, (r[3] - 1) / 2.0
        far = max(1.0, (cx * cx + cy * cy) ** 0.5)
        for y in range(r[3]):
            for x in range(r[2]):
                d = (((x - cx) ** 2 + (y - cy) ** 2) ** 0.5) / far
                m.put(r, x, y, mix(hot, c, min(1.0, d * 1.15)))


def full_ammo():
    """An open ammunition box with a row of rounds standing in it."""
    m = Pickup("powerup_full_ammo", "Full Ammo", 61)
    olive, dark, brass, copper = (96, 112, 62), (58, 70, 40), (222, 180, 74), (196, 112, 62)
    box = m.part("box", 3, 1, 4, 10, 6, 8)
    m.skin(box, olive)
    for f in ("north", "south"):
        r = box.rect(f)
        m.box(r, 1, 2, 8, 1, mul(dark, SHADE[f]), 2)
        m.stamp(r, 3, 3, ["#.#.", "#.#.", "###."], {"#": mul((228, 222, 190), SHADE[f])})
    rim = m.part("rim", 2, 7, 3, 12, 1, 10)
    m.skin(rim, dark)
    for f in ("east", "west"):
        h = m.part("handle_" + f, 2 if f == "west" else 13, 3, 6, 1, 2, 4)
        m.skin(h, (40, 44, 36))
    for i, x in enumerate((4, 7, 10)):
        for j, z in enumerate((5, 9)):
            case = m.part("case%d%d" % (i, j), x, 8, z, 2, 3, 2)
            m.skin(case, brass, 3)
            tip = m.part("tip%d%d" % (i, j), x, 11, z, 2, 2, 2)
            m.skin(tip, copper, 3)
            for f in ("north", "south", "east", "west"):
                r = tip.rect(f)
                m.put(r, 0, 0, mul(copper, 0.55 * SHADE[f]))
                m.put(r, 1, 0, mul(copper, 1.2 * SHADE[f]))
    return m


def double():
    """Two cut emeralds, a big one and a small one leaning on it."""
    m = Pickup("powerup_double", "Double Emeralds", 62, light=9)
    green, gold = (46, 204, 110), (240, 204, 84)
    plate = m.part("plate", 3, 1, 4, 10, 1, 8)
    m.skin(plate, gold, 4)
    for name, x, y, z, w, h in (("big", 4, 2, 6, 5, 9), ("small", 9, 2, 7, 3, 6)):
        body = m.part(name, x, y, z, w, h, w if name == "small" else 4, rot=([x + w / 2.0, y, z + 2], "y", 22.5 if name == "big" else -22.5))
        gem(m, body, green)
        cap = m.part(name + "_cap", x + 1, y + h, z + 1, w - 2, 1, (w if name == "small" else 4) - 2,
                     rot=([x + w / 2.0, y, z + 2], "y", 22.5 if name == "big" else -22.5))
        gem(m, cap, mix(green, (255, 255, 255), 0.35))
    return m


def one_shot():
    """A target with a single golden round straight through the middle."""
    m = Pickup("powerup_one_shot", "One-Shot", 63)
    red, white, brass = (214, 48, 52), (240, 236, 226), (228, 186, 76)
    disc = m.part("disc", 2, 2, 7, 12, 12, 2)
    m.skin(disc, mul(red, 0.8))
    for f in ("north", "south"):
        r = disc.rect(f)
        for y in range(12):
            for x in range(12):
                d = max(abs(x - 5.5), abs(y - 5.5))
                c = red if d > 4.6 else white if d > 2.6 else red if d > 0.6 else (40, 30, 30)
                m.put(r, x, y, mul(c, SHADE[f] + m.rng.uniform(-0.03, 0.03)))
    for i, (x, y) in enumerate(((1, 1), (14, 1), (1, 14), (14, 14))):
        pass
    shell = m.part("round", 7, 7, 1, 2, 2, 11)
    m.skin(shell, brass, 3)
    tip = m.part("round_tip", 7, 7, 12, 2, 2, 3)
    m.skin(tip, (196, 112, 62), 3)
    foot = m.part("foot", 6, 0, 6, 4, 2, 4)
    m.skin(foot, (52, 48, 54))
    return m


def shockwave():
    """A burning core with two rings round it, one lying flat and one standing."""
    m = Pickup("powerup_shockwave", "Shockwave", 64, light=14)
    hot, orange, amber = (255, 246, 190), (255, 150, 40), (255, 206, 84)
    core = m.part("core", 5, 5, 5, 6, 6, 6)
    glow(m, core, orange, hot)
    heart = m.part("heart", 6, 6, 4, 4, 4, 8)
    glow(m, heart, amber, (255, 255, 255))
    heart2 = m.part("heart2", 4, 6, 6, 8, 4, 4)
    glow(m, heart2, amber, (255, 255, 255))
    for name, x, y, z, w, h, d in (("flat_n", 0, 7, 0, 16, 2, 2), ("flat_s", 0, 7, 14, 16, 2, 2),
                                   ("flat_w", 0, 7, 2, 2, 2, 12), ("flat_e", 14, 7, 2, 2, 2, 12)):
        m.skin(m.part(name, x, y, z, w, h, d), orange, 6)
    for name, x, y, z, w, h, d in (("up_b", 2, 1, 7, 12, 2, 2), ("up_t", 2, 13, 7, 12, 2, 2),
                                   ("up_w", 2, 3, 7, 2, 10, 2), ("up_e", 12, 3, 7, 2, 10, 2)):
        m.skin(m.part(name, x, y, z, w, h, d), amber, 6)
    return m


def medic():
    """A big heart, with a white plus on both sides."""
    m = Pickup("powerup_medic", "Medic", 65, light=8)
    pink, white = (240, 78, 122), (255, 250, 246)
    rows = [".##.##.", "#######", "#######", "#######", ".#####.", "..###..", "...#..."]
    for j, row in enumerate(rows):
        i = 0
        while i < 7:
            if row[i] == "#":
                k = i
                while k < 7 and row[k] == "#":
                    k += 1
                thick = 4 if j in (1, 2, 3) else 2
                p = m.part("heart_%d_%d" % (j, i), 1 + 2 * i, 14 - 2 * j, 8 - thick // 2, 2 * (k - i), 2, thick)
                m.skin(p, mix(pink, (255, 200, 214), 0.35 if j == 0 else 0.0), 4)
                i = k
            else:
                i += 1
    for name, x, y, w, h in (("plus_h", 5, 9, 6, 2), ("plus_v", 7, 7, 2, 6)):
        m.skin(m.part(name, x, y, 5, w, h, 6), white, 2)
    return m


def build():
    out = [f().save() for f in (full_ammo, double, one_shot, shockwave, medic)]
    os.makedirs(PREVIEW, exist_ok=True)
    with open(os.path.join(PREVIEW, "preview.json"), "w", encoding="utf-8") as f:
        json.dump(out, f)
    print("wrote", len(out), "pickups")


if __name__ == "__main__":
    build()
