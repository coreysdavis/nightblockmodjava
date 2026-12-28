"""The gun flashlight (0.173.0): a TaCZ attachment that goes in the laser slot of any gun that takes one, and lights
the way the gun points (GunLight.java does the light; this makes what you see and what TaCZ needs to know).

Writes, all ours:
  assets/nightblock/geo_models/attachment/gun_flashlight_geo.json   the model (a body, a bezel, a glowing lens)
  assets/nightblock/textures/attachment/uv/gun_flashlight.png       its texture
  assets/nightblock/textures/attachment/slot/gun_flashlight_slot.png the icon in TaCZ's refit screen and our bench
  assets/nightblock/display/attachments/gun_flashlight_display.json
  data/nightblock/index/attachments/gun_flashlight.json
  data/nightblock/data/attachments/gun_flashlight_data.json
  data/tacz/tacz_tags/attachments/pistol_laser.json and ar_laser.json  (TaCZ adds these to its own lists)
and its name in the lang file. Run from the project folder: python tools/make_flashlight.py
"""
import json
import os
import random

from PIL import Image, ImageDraw

RES = "src/main/resources"
NAME = "gun_flashlight"
rng = random.Random(1173)


def write(path, obj):
    path = os.path.join(RES, path)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(obj, f, indent=2)
        f.write("\n")


# ---------------------------------------------------------------- the texture: one 8x8 patch per material
PATCH = {"metal": (0, 0), "black": (8, 0), "knurl": (16, 0), "lens": (24, 0), "clamp": (32, 0)}


def texture():
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    px = im.load()
    for name, (u, v) in PATCH.items():
        for y in range(8):
            for x in range(8):
                if name == "metal":       # worn gunmetal, lighter on top
                    c = 92 - y * 4 + rng.randint(-6, 6)
                    col = (c, c + 2, c + 6)
                elif name == "black":     # anodised black, a thin highlight down one side
                    c = 30 + (14 if x == 1 else 0) + rng.randint(-3, 3)
                    col = (c, c, c + 2)
                elif name == "knurl":     # the grip ring: a fine diamond grid
                    c = 70 if (x + y) % 2 == 0 else 38
                    col = (c, c, c + 3)
                elif name == "lens":      # warm white, brightest in the middle
                    d = abs(x - 3.5) + abs(y - 3.5)
                    col = (255, max(200, 255 - int(d * 7)), max(150, 235 - int(d * 14)))
                else:                     # the rail clamp: dark steel with a screw head
                    c = 55 + rng.randint(-4, 4)
                    col = (c, c + 1, c + 3)
                    if (x, y) in ((5, 3), (5, 4), (6, 3), (6, 4)):
                        col = (120, 122, 126)
                px[u + x, v + y] = col + (255,)
    return im


def slot_icon():
    """The refit icon: the flashlight side on, with its beam."""
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(im)
    for i in range(22):           # the beam, fading out to the left
        a = int(150 * (1 - i / 22))
        d.polygon([(14, 26), (14 - i, 26 - i * 0.55), (14 - i, 38 + i * 0.55), (14, 38)], outline=None)
        d.line([(13 - i, 32 - i * 0.6), (13 - i, 32 + i * 0.6)], fill=(255, 236, 170, a))
    d.rectangle([24, 27, 52, 37], fill=(34, 34, 36, 255))          # body
    d.rectangle([24, 27, 52, 28], fill=(60, 60, 64, 255))          # highlight
    for x in range(40, 46, 2):
        d.line([(x, 27), (x, 37)], fill=(70, 70, 74, 255))         # knurled ring
    d.rectangle([14, 24, 24, 40], fill=(88, 90, 96, 255))          # bezel
    d.rectangle([14, 24, 24, 25], fill=(120, 122, 128, 255))
    d.rectangle([12, 26, 14, 38], fill=(255, 244, 205, 255))       # lens
    d.rectangle([52, 29, 55, 35], fill=(50, 50, 54, 255))          # tail cap
    d.rectangle([28, 20, 46, 26], fill=(60, 61, 64, 255))          # rail clamp
    d.rectangle([40, 21, 42, 23], fill=(130, 132, 136, 255))
    return im


def spot():
    """The beam's round spot where it lands (FlashClient draws it on the blocks it reaches): black is no light, white
    doubles what is there. A hot middle, a darker band, a faint ring, a soft rim, black outside (and along the edge)."""
    import math
    n = 128
    im = Image.new("RGB", (n, n), (0, 0, 0))
    px = im.load()
    for y in range(n):
        for x in range(n):
            r = math.hypot(x + 0.5 - n / 2, y + 0.5 - n / 2) / (n / 2 - 3)
            if r >= 1:
                continue
            hot = math.exp(-(r / 0.28) ** 2) * 0.55          # the bright middle
            body = 0.38 * (1 - r ** 2.2)                      # the spread
            ring = 0.16 * math.exp(-((r - 0.78) / 0.06) ** 2)  # the faint ring a reflector leaves
            rim = min(1.0, (1 - r) / 0.12)                    # a soft edge
            v = (hot + body + ring) * rim
            v *= 1 + 0.04 * math.sin(x * 1.7 + y * 2.3)        # a little unevenness, an old lens
            v = max(0.0, min(1.0, v))
            px[x, y] = (int(255 * v), int(246 * v), int(220 * v))  # a warm white
    # Layered with a real flashlight's cookie (tools/art/flashlight_cookie2_cc0.png: "Flashlight Cookie Pack",
    # cookie2, CC0, OpenGameArt): its rings and smudges over our soft spot, then pushed harder so it reads in the dark.
    art = os.path.join(os.path.dirname(__file__), "art", "flashlight_cookie2_cc0.png")
    if os.path.exists(art):
        c = Image.open(art).convert("L").resize((n - 6, n - 6), Image.LANCZOS)
        cp = c.load()
        for y in range(n):
            for x in range(n):
                r = math.hypot(x + 0.5 - n / 2, y + 0.5 - n / 2) / (n / 2 - 3)
                if r >= 1:
                    px[x, y] = (0, 0, 0)
                    continue
                ours = px[x, y][0] / 255
                theirs = cp[min(n - 7, max(0, x - 3)), min(n - 7, max(0, y - 3))] / 255
                v = 0.25 * ours + 0.9 * theirs
                v = min(1.0, max(0.0, (v - 0.06) * 1.25)) ** 1.15   # more contrast
                v *= min(1.0, (1 - r) / 0.1)
                px[x, y] = (int(255 * v), int(244 * v), int(214 * v))
    return im


# ---------------------------------------------------------------- the model (pixels; forward is -z, down is -y)
def cube(origin, size, mat):
    u, v = PATCH[mat]
    face = {"uv": [u, v], "uv_size": [8, 8]}
    return {"origin": origin, "size": size, "uv": {f: dict(face) for f in ("north", "south", "east", "west", "up", "down")}}


def model():
    base = [
        cube([-0.45, -0.15, -0.55], [0.9, 0.3, 1.1], "clamp"),       # on the rail
        cube([-0.4, -0.95, -0.9], [0.8, 0.8, 1.9], "black"),         # the body
        cube([-0.43, -0.98, 0.3], [0.86, 0.86, 0.25], "knurl"),      # grip ring
        cube([-0.5, -1.05, -1.35], [1.0, 1.0, 0.45], "metal"),       # the head
        cube([-0.3, -0.85, 1.0], [0.6, 0.6, 0.15], "metal"),         # tail cap
        cube([-0.15, -0.4, -0.25], [0.3, 0.3, 0.5], "black"),        # the stem from clamp to body
    ]
    lens = [cube([-0.38, -0.93, -1.39], [0.76, 0.76, 0.05], "lens")]
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {"identifier": "geometry." + NAME, "texture_width": 64, "texture_height": 64,
                            "visible_bounds_width": 2, "visible_bounds_height": 1.5, "visible_bounds_offset": [0, 0.25, 0]},
            "bones": [
                # TaCZ draws its models with up and down swapped (its own lasers turn over at the root the same way),
                # so authored hanging below the rail it is turned over here to hang below it in the game.
                {"name": NAME, "pivot": [0, 0, 0], "rotation": [0, 0, -180]},
                {"name": "base", "parent": NAME, "pivot": [0, -0.5, 0], "cubes": base},
                # TaCZ draws this bone at full brightness: the lens glows in the dark.
                {"name": "light_illuminated", "parent": NAME, "pivot": [0, -0.55, -1.36], "cubes": lens},
            ],
        }],
    }


def main():
    tex = os.path.join(RES, "assets/nightblock/textures/attachment")
    os.makedirs(os.path.join(tex, "uv"), exist_ok=True)
    os.makedirs(os.path.join(tex, "slot"), exist_ok=True)
    texture().save(os.path.join(tex, "uv", NAME + ".png"))
    slot_icon().save(os.path.join(tex, "slot", NAME + "_slot.png"))
    write("assets/nightblock/geo_models/attachment/%s_geo.json" % NAME, model())
    os.makedirs(os.path.join(RES, "assets/nightblock/textures/misc"), exist_ok=True)
    spot().save(os.path.join(RES, "assets/nightblock/textures/misc/flashlight_spot.png"))
    # Clamped, so what falls outside the spot stays black instead of the spot repeating; smoothed, as light is.
    write("assets/nightblock/textures/misc/flashlight_spot.png.mcmeta", {"texture": {"blur": True, "clamp": True}})
    # No "laser" block: TaCZ draws no beam for it. The light is GunLight's.
    write("assets/nightblock/display/attachments/%s_display.json" % NAME, {
        "slot": "nightblock:attachment/slot/%s_slot" % NAME,
        "model": "nightblock:attachment/%s_geo" % NAME,
        "texture": "nightblock:attachment/uv/%s" % NAME,
        # Seen from afar (another player's gun, third person) TaCZ draws only this; it is small enough to be its own.
        "lod": {"model": "nightblock:attachment/%s_geo" % NAME, "texture": "nightblock:attachment/uv/%s" % NAME},
        "adapter": "laser_adapter",
        "sounds": {"install": "tacz:attachments/attachment_general_b", "uninstall": "tacz:attachments/attachment_general_uninstall"},
    })
    write("data/nightblock/index/attachments/%s.json" % NAME, {
        "name": "nightblock.attachment.%s" % NAME,
        "tooltip": "nightblock.attachment.%s.desc" % NAME,
        "display": "nightblock:%s_display" % NAME,
        "data": "nightblock:%s_data" % NAME,
        "type": "laser",
        "sort": 11,
    })
    write("data/nightblock/data/attachments/%s_data.json" % NAME, {"weight": 0.5})
    # TaCZ joins tag files of the same name from every pack, so these only add ours to its own laser lists.
    for tag in ("pistol_laser", "ar_laser"):
        write("data/tacz/tacz_tags/attachments/%s.json" % tag, ["nightblock:" + NAME])
    lang = os.path.join(RES, "assets/nightblock/lang/en_us.json")
    with open(lang, encoding="utf-8") as f:
        names = json.load(f)
    names["nightblock.attachment.%s" % NAME] = "Gun Flashlight"
    names["key.nightblock.flashlight"] = "Gun flashlight on or off"
    names["nightblock.attachment.%s.desc" % NAME] = "Goes where a laser goes. Lights up whatever the gun points at."
    with open(lang, "w", encoding="utf-8", newline="\n") as f:
        json.dump(names, f, indent=2, ensure_ascii=False)
        f.write("\n")
    print("wrote the gun flashlight")


if __name__ == "__main__":
    main()
