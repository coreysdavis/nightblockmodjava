"""Paints the Eclipse bow and crossbow (0.178.0) from scratch, 32x32: Sinew, two long bones strung with a raw tendon, and
Rib Cage, a spine with ribs that stand open and shut over the bolt as it is loaded.
Run from the project folder:  python tools/make_eclipse_bows.py
They lie as the game's own do, so its bow and crossbow poses fit: the arrow points to the top left.
"""
import math
from PIL import Image

OUT = "src/main/resources/assets/nightblock/textures/item/"
N = 32
BONE = ((232, 222, 194), (198, 183, 148), (140, 122, 92))
OLD = ((196, 182, 148), (158, 142, 108), (106, 90, 66))
SINEW = ((206, 98, 84), (156, 50, 46), (98, 26, 30))
IRON = ((170, 168, 160), (112, 110, 108), (62, 60, 62))
DARK = (30, 23, 21, 255)


def curve(a, b, c, n=60):
    return [((1 - t) ** 2 * a[0] + 2 * t * (1 - t) * b[0] + t * t * c[0], (1 - t) ** 2 * a[1] + 2 * t * (1 - t) * b[1] + t * t * c[1])
            for t in (i / n for i in range(n + 1))]


def stroke(img, pts, r0, r1, col, edge=True):
    """A rounded line, r0 thick at its start and r1 at its end, lit from the top left, with its own dark edge."""
    hit = {}
    for y in range(N):
        for x in range(N):
            best = None
            for i, (px, py) in enumerate(pts):
                r = r0 + (r1 - r0) * i / max(1, len(pts) - 1)
                dx, dy = x + .5 - px, y + .5 - py
                d = math.hypot(dx, dy) / r
                if best is None or d < best[0]:
                    best = (d, (dx + dy) / r)
            if best[0] <= 1:
                hit[x, y] = col[0 if best[1] < -.35 else 2 if best[1] > .75 else 1]
    if edge:
        for x, y in list(hit):
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                q = (x + dx, y + dy)
                if q not in hit and 0 <= q[0] < N and 0 <= q[1] < N:
                    img.putpixel(q, DARK)
    for (x, y), c in hit.items():
        img.putpixel((x, y), c + (255,))


def line(a, b, n=40):
    return [(a[0] + (b[0] - a[0]) * i / n, a[1] + (b[1] - a[1]) * i / n) for i in range(n + 1)]


def arrow(img, tail, head):
    stroke(img, line(tail, head), .8, .8, OLD)
    stroke(img, line((head[0] + 1.5, head[1] + 1.5), head), 1.9, .8, IRON)


def bow(name, pull):
    """pull 0: at rest; 1..3: drawn further. The limbs bend in as the tendon goes back."""
    img = Image.new("RGBA", (N, N))
    k = pull / 3
    tip1, tip2 = (3.2 + 2 * k, 28 - 1.5 * k), (28 - 1.5 * k, 3.2 + 2 * k)
    grip = (8.5 + k, 8.5 + k)
    nock = ((tip1[0] + tip2[0]) / 2, (tip1[1] + tip2[1]) / 2)
    if pull:
        nock = (16.5 + 2.3 * pull, 16.5 + 2.3 * pull)
    for t in (tip1, tip2):
        stroke(img, line(t, nock), .75, .75, SINEW, False)
    if pull:
        arrow(img, nock, (nock[0] - 17.5, nock[1] - 17.5))
    for t, bend in ((tip1, (3.5 + k, 15.5)), (tip2, (15.5, 3.5 + k))):
        stroke(img, curve(grip, bend, t), 1.5, 1.35, BONE)
        for o in ((-.9, .5), (.9, -.5)):                                       # the knuckle a bone ends in
            stroke(img, [(t[0] + o[0], t[1] + o[1])], 1.5, 1.5, BONE)
    stroke(img, [(grip[0] - 1.1, grip[1] + 1.1)], 2, 2, BONE)
    stroke(img, [(grip[0] + 1.1, grip[1] - 1.1)], 2, 2, BONE)
    for o in (-1.6, 0, 1.6):                                                   # bound at the joint with the same tendon
        stroke(img, line((grip[0] + o - 1.4, grip[1] - o - 1.4), (grip[0] + o + 1.4, grip[1] - o + 1.4)), .55, .55, SINEW, False)
    img.save(OUT + name + ".png")


def at(a, b):
    """a: up the spine from the butt at the bottom right; b: across it."""
    s = math.sqrt(.5)
    return 29.5 - (a + b) * s, 29.5 - (a - b) * s


def cage(name, shut, loaded=False):
    """shut 0: the ribs stand wide open; 1: closed over the bolt."""
    img = Image.new("RGBA", (N, N))
    back = 23.5 - 11.5 * shut
    tips = [at(25 - 2.5 * shut, side * (14.5 - 1.5 * shut)) for side in (-1, 1)]
    stroke(img, line(at(1, 0), at(31, 0)), 1.5, 1.3, OLD)
    for a in (1.5, 5.5, 9.5):                                                   # vertebrae, bare at the butt
        stroke(img, line(at(a, -1.6), at(a, 1.6)), 1.4, 1.4, OLD)
    if loaded:
        stroke(img, line(at(back, 0), at(35, 0)), .9, .9, SINEW)
        stroke(img, line(at(34, 0), at(39, 0)), 2, .8, IRON)
    for a, reach in ((13, 6), (20, 7.5)):                                       # two pairs of ribs, bowed out and forward
        for side in (-1, 1):
            out = reach - (reach - 3.2) * shut
            stroke(img, curve(at(a, side * 1.2), at(a - .5, side * (reach + 1.5 - 2.5 * shut)), at(a + 4.5, side * out)), 1.15, .7, BONE)
    for side, t in zip((-1, 1), tips):                                          # the front pair are the limbs
        stroke(img, curve(at(30, side), at(31.5, side * 8), t), 1.6, 1.0, BONE)
    stroke(img, [at(30, 0)], 2.1, 2.1, OLD)
    for t in tips:
        stroke(img, line(t, at(back, 0)), .7, .7, SINEW, False)
    img.save(OUT + name + ".png")


if __name__ == "__main__":
    for i, x in enumerate(("", "_0", "_1", "_2")):
        bow("eclipse_bow" + x, i)
    for x, s, l in (("", 0, False), ("_0", .25, False), ("_1", .6, False), ("_2", 1, False), ("_loaded", 1, True)):
        cage("eclipse_crossbow" + x, s, l)
