"""The Old Key icon (0.113.0): a 16x16 iron key, drawn here from simple shapes. Writes
src/main/resources/assets/nightblock/textures/item/old_key.png. Run from the project folder: python tools/make_old_key.py"""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, "..", "src", "main", "resources", "assets", "nightblock", "textures", "item", "old_key.png")
OUTLINE, LIGHT, MID, DARK = (30, 28, 32, 255), (204, 202, 194, 255), (146, 142, 136, 255), (88, 84, 82, 255)

body = set()
# The bow: a ring on the left, open in the middle.
for y in range(4, 11):
    for x in range(1, 7):
        dx, dy = x - 3.5, y - 7
        if 1.2 <= (dx * dx + dy * dy) ** 0.5 <= 3.1:
            body.add((x, y))
# The shaft, two pixels thick, out to the right.
for x in range(6, 15):
    body.update({(x, 6), (x, 7)})
# Two teeth hanging below its end.
body.update({(11, 8), (11, 9), (13, 8), (13, 9), (13, 10), (14, 8), (14, 9), (14, 10)})

img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
for (x, y) in body:
    up, down = (x, y - 1) not in body, (x, y + 1) not in body
    img.putpixel((x, y), LIGHT if up else DARK if down else MID)
for y in range(16):
    for x in range(16):
        if (x, y) not in body and any((x + a, y + b) in body for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
            img.putpixel((x, y), OUTLINE)
os.makedirs(os.path.dirname(OUT), exist_ok=True)
img.save(OUT)
print("wrote", OUT)
