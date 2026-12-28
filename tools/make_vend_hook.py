"""The butcher's hook inside the vending screen (0.158.0): it hangs on its chain from the top of the machine and what you
picked hangs from it. Two layers side by side: chain and shank behind the goods, the bend and the point in front.
Our own paint.

Run from the project folder:  python tools/make_vend_hook.py
"""
import math, random
from PIL import Image

W, H = 32, 64
OUT = "src/main/resources/assets/nightblock/textures/gui/vend_hook.png"
IRON, DARK, LIGHT, RUST, EDGE = (128, 126, 130), (66, 63, 70), (206, 205, 208), (128, 66, 40), (22, 18, 22)
rng = random.Random(158)
CX, CY, R = 15.5, 48.5, 8.0


def put(px, x, y, c):
    if 0 <= x < W and 0 <= y < H:
        px[x, y] = c + (255,)


def rod(px, pts, radii):
    """A bent iron rod along these points: a dark edge, then metal lit from the upper left, rust here and there."""
    for grow in (1.1, 0):
        for (x, y), r in zip(pts, radii):
            for j in range(int(y - r - 2), int(y + r + 3)):
                for i in range(int(x - r - 2), int(x + r + 3)):
                    dx, dy = i - x, j - y
                    if dx * dx + dy * dy > (r + grow) ** 2:
                        continue
                    if grow:
                        put(px, i, j, EDGE)
                    else:
                        side = (dx * 0.8 + dy * 0.6) / max(r, 0.6)
                        put(px, i, j, LIGHT if side < -0.45 else IRON if side < 0.35 else DARK)


def rusty(img):
    px = img.load()
    for _ in range(26):
        x, y = rng.randrange(W), rng.randrange(H)
        for i, j in ((x, y), (x + 1, y), (x, y + 1)):
            if 0 <= i < W and 0 <= j < H and px[i, j][3] and px[i, j][:3] in (IRON, DARK):
                px[i, j] = RUST + (255,)


back, front = Image.new("RGBA", (W, H), (0, 0, 0, 0)), Image.new("RGBA", (W, H), (0, 0, 0, 0))
b, f = back.load(), front.load()
for k, y in enumerate(range(-3, 27, 6)):               # the chain: links seen flat and edge on by turns
    if k % 2 == 0:
        ring = [(CX + 3 * math.cos(a / 12 * math.pi), y + 4 + 4 * math.sin(a / 12 * math.pi)) for a in range(24)]
        rod(b, ring, [0.9] * 24)
    else:
        rod(b, [(CX, y + t * 0.5) for t in range(17)], [1.0] * 17)
eye = [(CX + 3.2 * math.cos(a / 12 * math.pi), 29 + 3.2 * math.sin(a / 12 * math.pi)) for a in range(24)]
rod(b, eye, [1.3] * 24)
rod(b, [(CX, 32 + t * 0.5) for t in range(18)], [1.9] * 18)          # the shank
# The bend: from the shank round underneath and up to the point.
bend = []
for k in range(40):
    a = math.radians(-90 + 250 * k / 39)
    bend.append((CX + R * math.cos(a) * 0.95, CY + R * math.sin(a)))
rod(f, bend, [1.9 if k < 26 else 1.9 - 1.5 * (k - 26) / 13 for k in range(40)])
rusty(back)
rusty(front)
sheet = Image.new("RGBA", (W * 2, H), (0, 0, 0, 0))
sheet.paste(back, (0, 0))
sheet.paste(front, (W, 0))
sheet.save(OUT)
