"""The Night Bone's item picture: a pale bone gone blue-grey in the moonlight, with a small glowing crescent worn into
its middle. 16x16, painted here pixel by pixel (nothing from vanilla or anyone's pack).

Run from the project folder:  python tools/make_night_bone.py
Writes  assets/nightblock/textures/item/night_bone.png
"""
import os
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src", "main", "resources", "assets", "nightblock",
                   "textures", "item", "night_bone.png")
PAL = {
    "o": (44, 40, 64),      # outline
    "d": (126, 132, 170),   # shade
    "b": (192, 198, 226),   # bone
    "h": (238, 242, 255),   # highlight
    "m": (110, 190, 255),   # the crescent
    "g": (190, 236, 255),   # the crescent's bright edge
}
ROWS = [
    "          oo    ",
    "         ohho oo",
    "         ohbboho",
    "          obbbbo",
    "         obbbdo ",
    "        obbdddo ",
    "       obbdoo   ",
    "      ogmdo     ",
    "     obmgo      ",
    "   oobbdo       ",
    " obbbbdo        ",
    "ohbbbdo         ",
    "obbddbo         ",
    " oo obdo        ",
    "     oo         ",
    "                ",
]


def build():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(ROWS):
        for x, ch in enumerate(row):
            if ch != " ":
                px[x, y] = PAL[ch] + (255,)
    img.save(OUT)
    print("wrote", os.path.normpath(OUT))


if __name__ == "__main__":
    build()
