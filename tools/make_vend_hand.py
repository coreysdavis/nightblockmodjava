"""The hand inside the vending screen (0.156.0): it hangs from the top of the machine and holds what you picked. Six
fingers, each with a joint too many. Four poses from open to shut, each in two layers: fingers behind the goods, and the
two in front of them. Our own paint.

Run from the project folder:  python tools/make_vend_hand.py
"""
import math
from PIL import Image

W, H, POSES = 128, 80, 4
OUT = "src/main/resources/assets/nightblock/textures/gui/vend_hand.png"
SKIN, SHADOW, NAIL, EDGE = (206, 200, 186), (120, 112, 112), (52, 40, 40), (38, 32, 38)


def mix(a, b, t):
    return tuple(int(x + (y - x) * t) for x, y in zip(a, b))


def limb(px, x0, y0, x1, y1, r0, r1, dim, grow=0.0, col=None):
    """One bone: a tapering rod lit from the upper left, or its outline when grow is set."""
    dx, dy = x1 - x0, y1 - y0
    n = max(1e-6, dx * dx + dy * dy)
    m = max(r0, r1) + grow + 1
    for y in range(int(min(y0, y1) - m), int(max(y0, y1) + m) + 1):
        for x in range(int(min(x0, x1) - m), int(max(x0, x1) + m) + 1):
            if not (0 <= x < W and 0 <= y < H):
                continue
            t = max(0.0, min(1.0, ((x - x0) * dx + (y - y0) * dy) / n))
            r = r0 + (r1 - r0) * t
            ox, oy = x - x0 - dx * t, y - y0 - dy * t
            if ox * ox + oy * oy > (r + grow) ** 2:
                continue
            if grow:
                px[x, y] = EDGE + (255,)
            else:
                side = (ox * 0.8 + oy * 0.6) / max(0.5, r)
                shade = 0 if side < -0.25 else 0.3 if side < 0.35 else 0.62
                c = mix(col or SKIN, SHADOW, shade)
                px[x, y] = tuple(int(v * dim) for v in c) + (255,)


def finger(px, base, spread, length, shut, dim):
    """Four bones: out, down, and in at the tips the more it is shut."""
    s = 1 if spread >= 0 else -1
    a = [spread + s * 16 * (1 - shut), spread * 0.45 + s * 14 * (1 - shut), -spread * 0.25 * shut + s * 8 * (1 - shut), -s * (18 + 34 * shut) * shut + s * 4 * (1 - shut)]
    parts = [0.30, 0.30, 0.23, 0.17]
    pts, (x, y) = [base], base
    for k, p in zip(a, parts):
        x += math.sin(math.radians(k)) * length * p
        y += math.cos(math.radians(k)) * length * p
        pts.append((x, y))
    r = [4.4, 3.5, 3.0, 2.5, 1.3]
    for i in range(4):
        limb(px, *pts[i], *pts[i + 1], r[i], r[i + 1], dim, 1.2)
    for i in range(4):
        limb(px, *pts[i], *pts[i + 1], r[i], r[i + 1], dim, 0, NAIL if False else None)
    for i in (1, 2, 3):                                  # the knuckles
        limb(px, pts[i][0], pts[i][1], pts[i][0] + 0.1, pts[i][1], r[i] + 0.7, r[i] + 0.7, dim * 0.93)
    x0, y0, x1, y1 = *pts[3], *pts[4]                    # the nail, long and dark
    limb(px, x0 + (x1 - x0) * 0.55, y0 + (y1 - y0) * 0.55, x1 + (x1 - x0) * 0.2, y1 + (y1 - y0) * 0.2, 1.7, 0.7, dim, 0, NAIL)


sheet = Image.new("RGBA", (W * 2, H * POSES), (0, 0, 0, 0))
for pose in range(POSES):
    shut = pose / (POSES - 1)
    back, front = Image.new("RGBA", (W, H), (0, 0, 0, 0)), Image.new("RGBA", (W, H), (0, 0, 0, 0))
    b, f = back.load(), front.load()
    for bx, sp, ln in ((55, -24, 62), (73, 22, 60), (61, -8, 58), (67, 8, 56)):
        finger(b, (bx, 20), sp, ln, shut, 0.66)
    for bx, sp, ln in ((50, -50, 66), (78, 50, 66)):
        finger(f, (bx, 17), sp, ln, shut, 1.0)
    for g in (1.2, 0):                                   # the wrist and the back of the hand
        limb(f, 64, -6, 64, 8, 7.5, 6.5, 1.0, g)
        limb(f, 56, 15, 72, 15, 8.5, 8.5, 1.0, g)
    for x in (55, 61, 67, 73):                           # its cords
        limb(f, 64 + (x - 64) * 0.3, 5, x, 19, 0.5, 0.5, 0.72)
    sheet.paste(back, (0, H * pose))
    sheet.paste(front, (W, H * pose))
sheet.save(OUT)
