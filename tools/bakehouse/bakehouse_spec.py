"""The Bakehouse's two models (0.182.0): the great bread oven at the back of the room, and the heavy front door.

Model units are pixels, 16 to a block. x across (right +), y up, z front (-) to back (+); the front faces north, which
in the game is the way the bakehouse faces (towards whoever comes). Each model's own block is at x, z 0 (-8..8).

The oven fills three blocks by three (-24..24 on x and z) round its block, behind the baker: a stone plinth with a
firewood store and an ash door, a brick body and a stepped dome, an arched mouth with a fire in it, an iron oven door
hinged at its foot (down and open while the shop is open, shut when it shuts, a slit of fire still showing), a
hearth ledge with loaves cooling on it, bread niches in its flanks, a flue up into the chimney, and a peel leaning on it.

The door hangs in the one-block doorway in the bakehouse's front wall: oak planks under iron bands, a barred grille,
a ring pull, hinged on its left, with a stone arch and a keystone round the opening outside. It stands open inwards
all day and swings shut when the shop shuts.

A box: (bone, name, (x, y, z) of its low corner, (w, h, d), paint[, (rx, ry, rz) degrees, (px, py, pz) pivot]).
Paints: bricks, brick_dark, stone, stone_light, iron, steel, brass, oak, wood, dark, soot, fire, ember, bread, log_end.
"""
import math

# ------------------------------------------------------------------ the oven

OVEN_BONES = {
    "body": (None, (0, 0, 0)),
    "oven_door": ("body", (0, 11, -23.5)),
}

OVEN_BOXES = [
    # the plinth, its firewood store and its ash door
    ("body", "plinth", (-24, 0, -24), (48, 8, 48), "stone"),
    ("body", "plinth_cap", (-24.5, 8, -24.5), (49, 2, 49), "stone_light"),
    ("body", "wood_store", (-19, 1, -24.3), (14, 6, 0.3), "dark"),
] + [("body", "log%d" % i, (-18.5 + i * 3.3, 1.2, -25), (2.8, 2.8, 1.2), "log_end") for i in range(4)] + [
    ("body", "log%d" % (4 + i), (-16.8 + i * 3.3, 4.0, -25), (2.8, 2.8, 1.2), "log_end") for i in range(3)] + [
    ("body", "ash_door", (6, 2, -24.4), (8, 5, 0.4), "iron"),
    ("body", "ash_handle", (9, 4, -25.2), (2, 1, 0.8), "steel"),
    # the body and the dome, each course stepped in
    ("body", "body", (-22, 10, -21), (44, 16, 42), "bricks"),
    ("body", "dome1", (-21, 26, -20), (42, 5, 40), "bricks"),
    ("body", "dome2", (-19, 31, -18), (38, 4, 36), "bricks"),
    ("body", "dome3", (-16, 35, -15), (32, 4, 30), "bricks"),
    ("body", "dome4", (-12, 39, -11), (24, 3, 22), "brick_dark"),
    ("body", "dome5", (-7, 42, -6), (14, 2, 12), "brick_dark"),
    ("body", "soot", (-9, 26, -20.3), (18, 5, 0.3), "soot"),
    ("body", "soot_low", (-8, 23, -21.3), (16, 3, 0.3), "soot"),
    # the mouth: the fire inside, the embers under it, the arch round it and the keystone
    ("body", "fire", (-8, 11, -21.2), (16, 11, 0.2), "fire"),
    ("body", "embers", (-8, 11, -21.4), (16, 2, 0.3), "ember"),
    ("body", "jamb_left", (-11, 10, -23), (3, 13, 2), "brick_dark"),
    ("body", "jamb_right", (8, 10, -23), (3, 13, 2), "brick_dark"),
    ("body", "lintel", (-11, 23, -23), (22, 3, 2), "brick_dark"),
    ("body", "keystone", (-2, 24, -23.6), (4, 5, 2.6), "stone_light"),
    # the hearth ledge in front, two loaves cooling at its ends
    ("body", "ledge", (-12, 10, -27), (24, 2, 6), "stone_light"),
    ("body", "loaf_left", (-11.5, 12, -26.5), (4, 2.5, 3), "bread"),
    ("body", "loaf_right", (7.5, 12, -26), (4, 2.5, 3), "bread"),
    # bread niches in the flanks, loaves on their sills
    ("body", "niche_left", (-22.3, 14, -7), (0.3, 8, 14), "dark"),
    ("body", "niche_right", (22, 14, -7), (0.3, 8, 14), "dark"),
    ("body", "nloaf_l1", (-23.8, 14, -6), (2, 3, 5), "bread"),
    ("body", "nloaf_l2", (-23.8, 14, 0), (2, 3, 5), "bread"),
    ("body", "nloaf_r1", (21.8, 14, -5), (2, 3, 5), "bread"),
    ("body", "nloaf_r2", (21.8, 17, 1), (2, 2.5, 4), "bread"),
    # iron ties through the body, their plates on the flanks
    ("body", "tie_left_a", (-22.6, 23, -16), (0.6, 2, 4), "iron"),
    ("body", "tie_left_b", (-22.6, 23, 12), (0.6, 2, 4), "iron"),
    ("body", "tie_right_a", (22, 23, -16), (0.6, 2, 4), "iron"),
    ("body", "tie_right_b", (22, 23, 12), (0.6, 2, 4), "iron"),
    # the flue, up into the chimney
    ("body", "flue", (-4, 44, -4), (8, 18, 8), "bricks"),
    ("body", "flue_cap", (-5, 60, -5), (10, 4, 10), "brick_dark"),
    # the peel, leaning on the plinth at the front right
    ("body", "peel_handle", (16, 0, -26), (1, 34, 1), "wood", (0, 0, -8), (16.5, 0, -25.5)),
    ("body", "peel_blade", (13.5, 34, -26.3), (6, 8, 0.6), "wood", (0, 0, -8), (16.5, 0, -25.5)),
    # the oven door, hinged at its foot
    ("oven_door", "door_plate", (-8, 11, -24.5), (16, 11, 1), "iron"),
    ("oven_door", "door_slit", (-4, 15, -24.7), (8, 1, 0.2), "ember"),
    ("oven_door", "door_handle", (-3, 19, -26), (6, 1, 1.5), "steel"),
    ("oven_door", "door_post_l", (-3, 19, -25.5), (1, 1, 1), "steel"),
    ("oven_door", "door_post_r", (2, 19, -25.5), (1, 1, 1), "steel"),
]

# open: the door down on the ledge, the fire showing; shut: up in the mouth.
OVEN_ANIMATIONS = {
    "open": {"loop": False, "hold": True, "length": 0.6, "bones": {
        "oven_door": {"rotation": {0.0: [0, 0, 0], 0.45: [-96, 0, 0], 0.6: [-92, 0, 0]}},
    }},
    "shut": {"loop": False, "hold": True, "length": 0.5, "bones": {
        "oven_door": {"rotation": {0.0: [-92, 0, 0], 0.4: [3, 0, 0], 0.5: [0, 0, 0]}},
    }},
}

# ------------------------------------------------------------------ the door

DOOR_BONES = {
    "body": (None, (0, 0, 0)),
    "door": ("body", (-7.5, 0, 0)),
}

DOOR_BOXES = [
    # the stone arch round the opening, outside, and the step
    ("body", "jamb_left", (-10, 0, -9.5), (2.5, 33, 3), "stone"),
    ("body", "jamb_right", (7.5, 0, -9.5), (2.5, 33, 3), "stone"),
    ("body", "lintel", (-10, 32, -9.5), (20, 4, 3), "stone"),
    ("body", "keystone", (-2, 32.5, -10.5), (4, 5, 1.5), "stone_light"),
    ("body", "step", (-9, 0, -12), (18, 1.5, 3), "stone_light"),
    # the door: planks, three iron bands outside and in, a barred grille, a ring pull
    ("door", "planks", (-7.5, 0, -1.5), (15, 31, 3), "oak"),
] + [("door", "band_out%d" % i, (-7.5, y, -2.0), (15, 2, 0.5), "iron") for i, y in enumerate((4, 14, 25))] + [
    ("door", "band_in%d" % i, (-7.5, y, 1.5), (15, 2, 0.5), "iron") for i, y in enumerate((4, 14, 25))] + [
    ("door", "grille", (-3, 18.5, -1.7), (6, 5, 0.2), "dark"),
] + [("door", "bar%d" % i, (-2.5 + i * 2, 18.5, -2.3), (1, 5, 0.6), "iron") for i in range(3)] + [
    ("door", "knocker_plate", (2.5, 12.5, -2.2), (3, 3, 0.4), "iron"),
    ("door", "ring", (3, 10.5, -2.9), (2, 3, 0.8), "brass"),
]

# The door stands open inwards; at closing it swings to, overshoots a hair and settles.
DOOR_ANIMATIONS = {
    "open": {"loop": False, "hold": True, "length": 1.2, "bones": {
        "door": {"rotation": {0.0: [0, 0, 0], 1.2: [0, -100, 0]}},
    }},
    "shut": {"loop": False, "hold": True, "length": 0.45, "bones": {
        "door": {"rotation": {0.0: [0, -100, 0], 0.35: [0, 2, 0], 0.45: [0, 0, 0]}},
    }},
}

# ------------------------------------------------------------------ the round doors (0.184.0)
# They hang outside, over a doorway one block by two: the Brewer's cask lid and the Collector's vault door. Each is hinged
# at its left edge and swings right round, to lie flat against the front of its place while the shop is open.


def disc(bone, name, r, z, d, paint, cy=16, step=2):
    """A round plate made of strips, centred on the doorway; nothing of it goes below the floor."""
    out = []
    for i, y in enumerate(range(-r, r, step)):
        half = round((r * r - min(abs(y), abs(y + step)) ** 2) ** 0.5 * 2) / 2 if y < 0 < y + step else round((r * r - (min(abs(y), abs(y + step)) + step / 2) ** 2) ** 0.5 * 2) / 2
        lo, hi = max(0, cy + y), cy + y + step
        if hi > lo and half > 0:
            out.append((bone, "%s%d" % (name, i), (-half, lo, z), (half * 2, hi - lo, d), paint))
    return out


ROUND_BONES = {"body": (None, (0, 0, 0)), "door": ("body", (-18.5, 0, -8.6))}

CASK_BOXES = disc("door", "hoop", 19, -11, 2.2, "iron") + disc("door", "staves", 17, -11.6, 3.4, "oak") + [
    ("door", "batten_low", (-15, 7, -12.4), (30, 3, 0.8), "wood"),
    ("door", "batten_high", (-15, 26, -12.4), (30, 3, 0.8), "wood"),
    ("door", "hatch", (-4, 18.5, -11.9), (8, 5, 0.3), "dark"),
] + [("door", "bar%d" % i, (-3 + i * 2.5, 18.5, -12.4), (1, 5, 0.6), "iron") for i in range(3)] + [
    ("door", "bung", (-1.5, 12, -13), (3, 3, 1.4), "brass"),
    ("door", "handle", (12, 13, -13.4), (1.5, 6, 1.8), "iron"),
    ("body", "hinge_low", (-20, 7, -10), (2.5, 4, 2), "iron"),
    ("body", "hinge_high", (-20, 24, -10), (2.5, 4, 2), "iron"),
]

VAULT_BONES = dict(ROUND_BONES, wheel=("door", (0, 14, -14)))

VAULT_BOXES = disc("door", "rim", 19, -11.4, 2.6, "brass") + disc("door", "plate", 17, -12.6, 4.2, "steel") + disc("door", "boss", 9, -13.4, 0.8, "iron") + [
    ("door", "slot", (-4, 25.4, -12.9), (8, 2.2, 0.3), "dark"),
    ("wheel", "hub", (-1.5, 12.5, -15.6), (3, 3, 2.2), "brass"),
    ("wheel", "spoke_across", (-7, 13.4, -15.2), (14, 1.2, 1), "brass"),
    ("wheel", "spoke_up", (-0.6, 7, -15.2), (1.2, 14, 1), "brass"),
    ("wheel", "grip_right", (6.2, 12.6, -16), (1.6, 2.8, 2), "steel"),
    ("wheel", "grip_left", (-7.8, 12.6, -16), (1.6, 2.8, 2), "steel"),
    ("wheel", "grip_top", (-1.4, 20.2, -16), (2.8, 1.6, 2), "steel"),
    ("wheel", "grip_foot", (-1.4, 6.2, -16), (2.8, 1.6, 2), "steel"),
    ("body", "hinge_low", (-20.5, 5, -11), (3, 6, 3), "steel"),
    ("body", "hinge_high", (-20.5, 22, -11), (3, 6, 3), "steel"),
    ("body", "frame_left", (-10, 0, -8.8), (2, 33, 0.8), "brass"),
    ("body", "frame_right", (8, 0, -8.8), (2, 33, 0.8), "brass"),
    ("body", "frame_top", (-10, 32, -8.8), (20, 2, 0.8), "brass"),
] + [("door", "bolt%d" % i, (x - 1, y - 1, -13), (2, 2, 0.5), "brass") for i, (x, y) in enumerate(((-13, 16), (13, 16), (-9, 26), (9, 26), (-9, 6), (9, 6)))]

CASK_ANIMATIONS = {
    "open": {"loop": False, "hold": True, "length": 1.4, "bones": {"door": {"rotation": {0.0: [0, 0, 0], 1.25: [0, 176, 0], 1.4: [0, 172, 0]}}}},
    "shut": {"loop": False, "hold": True, "length": 0.8, "bones": {"door": {"rotation": {0.0: [0, 172, 0], 0.7: [0, -1, 0], 0.8: [0, 0, 0]}}}},
}
VAULT_ANIMATIONS = {
    "open": {"loop": False, "hold": True, "length": 2.0, "bones": {
        "wheel": {"rotation": {0.0: [0, 0, 0], 0.6: [0, 0, 270]}},
        "door": {"rotation": {0.0: [0, 0, 0], 0.6: [0, 0, 0], 2.0: [0, 172, 0]}}}},
    "shut": {"loop": False, "hold": True, "length": 1.8, "bones": {
        "door": {"rotation": {0.0: [0, 172, 0], 1.1: [0, 0, 0]}},
        "wheel": {"rotation": {0.0: [0, 0, 270], 1.2: [0, 0, 270], 1.8: [0, 0, 0]}}}},
}

# ------------------------------------------------------------------ the Old Road's own shops (0.184.0)
# Plain paints: a colour with a little noise on it (make_bakehouse.py, bakehouse_blend.py).
PAINTS = {
    "crust": (206, 142, 66), "crust_dark": (158, 96, 40), "berry": (74, 26, 66), "berry_light": (122, 44, 98), "feather": (22, 22, 30),
    "yellow": (226, 176, 48), "white": (222, 216, 200), "red": (158, 34, 32), "blue": (54, 88, 140), "straw": (196, 164, 82),
    "paper": (218, 206, 172), "paper_old": (186, 166, 122), "ink": (30, 24, 26), "skin_a": (196, 146, 112), "skin_b": (138, 94, 68),
    "skin_c": (150, 162, 130), "hair_a": (70, 44, 28), "hair_b": (150, 74, 34), "hair_c": (92, 92, 98), "rust": (120, 66, 40),
    "purple": (92, 50, 108), "lacquer": (28, 26, 30), "maroon": (104, 26, 30), "green": (72, 118, 60),
}


def wheel(bone, name, r, cx, cy, z, d, paint, step=2, flat=False):
    """A round plate anywhere: upright, facing the front, or flat, facing up (then cy is its z and z its y)."""
    out = []
    for i, y in enumerate(range(-r, r, step)):
        half = round((r * r - (y + step / 2) ** 2) ** 0.5 * 2) / 2
        if half > 0:
            out.append((bone, "%s%d" % (name, i), (cx - half, z, cy + y) if flat else (cx - half, cy + y, z), (half * 2, d, step) if flat else (half * 2, step, d), paint))
    return out


def cartwheel(bone, name, r, cx, cy, z, flat=False):
    out = wheel(bone, name + "_tyre", r, cx, cy, z, 2, "iron", flat=flat) + wheel(bone, name + "_rim", r - 1, cx, cy, z - 0.3, 2.6, "wood", flat=flat)
    out += wheel(bone, name + "_gap", r - 3, cx, cy, z - 0.5, 3, "dark", flat=flat)
    a, b = (r - 2) * 2, 2
    for n, (w, h) in enumerate(((a, b), (b, a))):
        out.append((bone, name + "_spoke%d" % n, (cx - w / 2, z - 0.8, cy - h / 2) if flat else (cx - w / 2, cy - h / 2, z - 0.8), (w, 3.6, h) if flat else (w, h, 3.6), "wood"))
    out.append((bone, name + "_hub", (cx - 2, z - 1.4, cy - 2) if flat else (cx - 2, cy - 2, z - 1.4), (4, 4.8, 4) if flat else (4, 4, 4.8), "brass"))
    return out


ONE = {"body": (None, (0, 0, 0))}
STILL = {"open": {"loop": False, "hold": True, "length": 0.1, "bones": {"body": {"rotation": {0.0: [0, 0, 0]}}}},
         "shut": {"loop": False, "hold": True, "length": 0.1, "bones": {"body": {"rotation": {0.0: [0, 0, 0]}}}}}


def moves(length, **bones):
    """open and shut for bones that go from shut (first) to open (second): name=(channel, shut, open)."""
    o, s = {}, {}
    for b, (ch, a, z) in bones.items():
        o[b] = {ch: {0.0: a, length: z}}
        s[b] = {ch: {0.0: z, length: a}}
    return {"open": {"loop": False, "hold": True, "length": length, "bones": o}, "shut": {"loop": False, "hold": True, "length": length, "bones": s}}


# The Blackbird Pie: the missing slice, on its own by the way in until closing; and the birds up on the crust.
def bird(i, x, y, z, turn):
    p = (x, y, z)
    b = [((-2.5, 2, -3.5), (5, 5, 8), "feather"), ((-2, 6, -6), (4, 4, 4), "feather"), ((-0.5, 7.2, -8.5), (1, 1, 2.6), "yellow"),
         ((-2.2, 7.8, -5), (4.4, 1, 1), "yellow"), ((-1.5, 4.5, 4), (3, 1.2, 5), "feather"), ((-1.5, 0, 0), (1, 2, 1), "yellow"), ((0.5, 0, 0), (1, 2, 1), "yellow")]
    return [("body", "bird%d_%d" % (i, n), tuple(p[k] + o[k] for k in range(3)), s, c, (0, turn, 0), p) for n, (o, s, c) in enumerate(b)]


PIE_BONES = {"body": (None, (0, 0, 0)), "slice": ("body", (0, 0, -11))}
PIE_BOXES = [
    ("slice", "base", (-13, 0, -14.5), (26, 3, 6.5), "crust_dark"),
    ("slice", "filling", (-12, 3, -13.5), (24, 22, 5.5), "berry"),
    ("slice", "lid", (-14, 25, -15.5), (28, 5, 7.5), "crust"),
    ("slice", "glaze", (-11, 30, -14.5), (22, 1, 5.5), "crust_dark"),
] + [("slice", "crimp%d" % i, (-14 + i * 5, 27, -16.3), (3, 4.5, 2), "crust") for i in range(6)] + [
    ("slice", "berry%d" % i, (x, y, -14.3), (3.5, 3.5, 1.5), "berry_light") for i, (x, y) in enumerate(((-9, 6), (-2, 5), (6, 8), (-6, 13), (2, 14), (8, 17), (-10, 19), (-2, 20)))
] + bird(0, -30, 80, 42, 25) + bird(1, 27, 80, 36, -40) + bird(2, -12, 80, 24, -10) + bird(3, 38, 80, 62, 80)

# The Flat Mason: the great roller that did it, and the barrier across the mended road.
ROLLER_BOXES = [("body", "drum%d" % i, (-20, 18 + y, -h), (40, 3, h * 2), "stone") for i, (y, h) in
                enumerate((y, round((324 - (y + 1.5) ** 2) ** 0.5 * 2) / 2) for y in range(-18, 18, 3))] + [
    ("body", "axle", (-25, 16, -2), (50, 4, 4), "iron"),
    ("body", "arm_left", (-25, 16.5, -2), (3, 3, 30), "wood"),
    ("body", "arm_right", (22, 16.5, -2), (3, 3, 30), "wood"),
    ("body", "handle", (-25, 16.5, 26), (50, 3, 3), "wood"),
    ("body", "stain", (-9, 1, -18.3), (12, 9, 1), "rust"),
]
BARRIER_BONES = {"body": (None, (0, 0, 0)), "arm": ("body", (0, 17, 0))}
BARRIER_BOXES = [
    ("body", "post", (-3, 0, -3), (6, 21, 6), "white"), ("body", "post_cap", (-3.5, 21, -3.5), (7, 2, 7), "red"),
    ("body", "rest", (62, 0, -2), (4, 14, 4), "white"),
    ("arm", "weight", (-11, 13, -2.5), (8, 8, 5), "iron"),
] + [("arm", "bar%d" % i, (-3 + i * 8, 15, -4.5), (8, 4, 2), "red" if i % 2 else "white") for i in range(9)] + [
    ("arm", "sign", (24, 5, -5), (18, 10, 1), "yellow"), ("arm", "sign_line", (27, 9.5, -5.4), (12, 2, 0.5), "ink"),
]

# The Archery Green: a straw butt with a night's practice in it.
BUTT_BOXES = wheel("body", "straw", 15, 0, 17, -2, 6, "straw") + wheel("body", "white", 12, 0, 17, -2.6, 1, "white") + wheel(
    "body", "blue", 9, 0, 17, -3, 1, "blue") + wheel("body", "red", 6, 0, 17, -3.4, 1, "red") + wheel("body", "gold", 3, 0, 17, -3.8, 1, "yellow", step=1) + [
    ("body", "leg_left", (-10, 0, 0), (2, 30, 2), "wood", (0, 0, 8), (-9, 0, 1)),
    ("body", "leg_right", (8, 0, 0), (2, 30, 2), "wood", (0, 0, -8), (9, 0, 1)),
    ("body", "leg_back", (-1, 0, 3), (2, 28, 2), "wood", (12, 0, 0), (0, 28, 4)),
]
for _i, (_x, _y, _a, _b) in enumerate(((-7, 20, 8, 5), (4, 25, -6, -8), (1, 13, 10, 3), (9, 14, -4, -12), (-3, 8, 12, 9))):
    BUTT_BOXES += [("body", "shaft%d" % _i, (_x, _y, -15), (1, 1, 12), "wood", (_a, _b, 0), (_x, _y, -3)),
                   ("body", "flight%d" % _i, (_x - 1, _y - 1, -16), (3, 3, 2.5), "white" if _i % 2 else "red", (_a, _b, 0), (_x, _y, -3))]


# The Wall of Faces: posters over the whole hoarding (its middle a block further back than its wings), and the blank sheet.
def poster(i, cx, cy, z):
    import random
    r = random.Random(900 + i)
    a, piv, k = r.choice((-5, -3, -1, 0, 2, 4, 6)), (cx, cy, z), i
    skin, hair = r.choice(("skin_a", "skin_b", "skin_c")), r.choice(("hair_a", "hair_b", "hair_c"))
    wide = r.choice((6, 7, 8))
    b = [((-6.5, -8, 0), (13, 16, 0.5), "red" if k % 9 == 4 else "paper_old" if k % 3 else "paper"), ((-4.5, 5.6, -0.3), (9, 1.2, 0.4), "ink"),
         ((-wide / 2, -4, -0.5), (wide, 8, 0.6), skin), ((-2.4, 0.6, -0.8), (1.6, 1.6, 0.4), "ink"), ((0.8, 0.6, -0.8), (1.6, 1.6, 0.4), "ink"),
         ((-1.6, -2.4, -0.8), (3.2, r.choice((0.6, 1.0, 1.8)), 0.4), "ink"), ((-3.5, -6.6, -0.3), (7, 0.8, 0.4), "ink")]
    b.append(((-wide / 2 - 0.5, 3, -0.8), (wide + 1, r.choice((1.5, 2.2)), 0.9), hair))
    return [("body", "p%d_%d" % (i, n), (cx + o[0], cy + o[1], z + o[2]), s, c, (0, 0, a), piv) for n, (o, s, c) in enumerate(b)]


POSTER_BOXES = []
for _i, (_c, _r) in enumerate((c, r) for c in range(-3, 4) for r in range(4)):
    if abs(_c) == 2 and _r in (1, 2):
        # The newest: fresh paper with no face drawn on it. The game hangs a player's own there (Shopfronts.faces).
        _y = 8 + _r * 16
        POSTER_BOXES += [("body", "new%d" % _i, (_c * 16 - 7, _y - 7.8, -8.8), (14, 15.6, 0.5), "white"),
                         ("body", "new_top%d" % _i, (_c * 16 - 5, _y + 5.4, -9.1), (10, 1.4, 0.4), "red"),
                         ("body", "new_foot%d" % _i, (_c * 16 - 4, _y - 6.6, -9.1), (8, 1, 0.4), "ink")]
        continue
    POSTER_BOXES += poster(_i, _c * 16, (7.5 if _r == 0 else 57) if abs(_c) == 2 else 10 + _r * 17.5, 7.2 if abs(_c) <= 1 else -8.8)
SHEET_BONES = {"body": (None, (0, 0, 0)), "sheet": ("body", (0, 63, 0))}
SHEET_BOXES = [
    ("body", "roll", (-23.5, 60, -8.5), (47, 4, 4), "paper_old"),
    ("sheet", "paper", (-23, 1, -7), (46, 62, 1), "paper"),
    ("sheet", "eye_left", (-13, 38, -7.4), (9, 2, 0.5), "ink"), ("sheet", "eye_right", (4, 38, -7.4), (9, 2, 0.5), "ink"),
    ("sheet", "lash_a", (-14.5, 40, -7.4), (2, 2, 0.5), "ink"), ("sheet", "lash_b", (12.5, 40, -7.4), (2, 2, 0.5), "ink"),
    ("sheet", "mouth", (-6, 24, -7.4), (12, 2, 0.5), "ink"),
] + [("sheet", "drip%d" % i, (x, y, -7.5), (2, h, 0.6), "white") for i, (x, y, h) in enumerate(((-20, 40, 18), (-17, 48, 12), (18, 36, 22), (0, 50, 10)))]

# The Mantrap Forge: two jaws either side of the way in, leaning back until closing, when they meet in the middle.
def jaw(side):
    bone, sg = ("left", -1) if side < 0 else ("right", 1)
    pts, out = [(30, 2), (30, 14), (26, 26), (17, 36), (3, 41)], []
    for i in range(4):
        (x0, y0), (x1, y1) = pts[i], pts[i + 1]
        n = math.hypot(x1 - x0, y1 - y0)
        a = math.degrees(math.atan2((x1 - x0) * sg, y1 - y0))
        out.append((bone, "%s_arm%d" % (bone, i), (x0 * sg - 2.5, y0 - 1, -3), (5, n + 2, 6), "rust" if i % 2 else "iron", (0, 0, -a), (x0 * sg, y0, 0)))
    for i, (x, y) in enumerate(((30, 7), (29, 17), (25, 27)) if side < 0 else ((30, 12), (27, 22), (20, 32))):
        for n, (l, h) in enumerate(((x - 20, 5), (x - 11, 3.4), (x - 3, 1.8))):
            out.append((bone, "%s_tooth%d_%d" % (bone, i, n), ((-x if side < 0 else x - l), y - h / 2, -h / 2), (l, h, h), "steel"))
    return out


TRAP_BONES = {"body": (None, (0, 0, 0)), "left": ("body", (-30, 2, 0)), "right": ("body", (30, 2, 0))}
TRAP_BOXES = jaw(-1) + jaw(1) + [
    ("body", "base_left", (-36, 0, -6), (14, 3, 12), "iron"), ("body", "base_right", (22, 0, -6), (14, 3, 12), "iron"),
    ("body", "sill", (-22, 0, -1.5), (44, 0.8, 3), "rust"),
    ("body", "spring_left", (-40, 1, -4), (6, 7, 8), "steel"), ("body", "spring_right", (34, 1, -4), (6, 7, 8), "steel"),
]

# The Leech Wagon: its side, in two halves (the lower lets down as the counter, the upper props up over it), and its wheels.
WAGON_BONES = {"body": (None, (0, 0, 0)), "lower": ("body", (0, 0, 7)), "upper": ("body", (0, 44, 7))}
WAGON_BOXES = [
    ("body", "lintel", (-25, 44, 5), (50, 4, 3), "purple"), ("body", "sill", (-25, -3, 4), (50, 3, 4), "wood"),
    ("lower", "flap_low", (-23.5, 0, 5), (47, 15, 2), "purple"), ("lower", "low_trim", (-23.5, 13, 4.6), (47, 2, 0.5), "brass"),
    ("lower", "low_band", (-23.5, 1, 4.6), (47, 1.5, 0.5), "brass"),
    ("upper", "flap_high", (-23.5, 15.5, 5), (47, 28, 2), "purple"), ("upper", "high_trim", (-23.5, 41, 4.6), (47, 2, 0.5), "brass"),
    ("upper", "sign_leech", (-10, 26, 4.2), (20, 5, 1), "lacquer"), ("upper", "sign_head", (8, 25, 3.8), (6, 7, 1.5), "red"),
    ("upper", "sign_eye", (10, 28.5, 3.4), (2, 2, 0.6), "white"), ("upper", "sign_tail", (-14, 29, 4.2), (5, 3, 1), "lacquer"),
] + cartwheel("body", "wl", 13, -36, -3, 0) + cartwheel("body", "wr", 13, 36, -3, 0)

# Stand and Deliver: the coach's door, standing open out of its flank, and the wheels it has in the air.
COACH_BONES = {"body": (None, (0, 0, 0)), "door": ("body", (-24, 0, -9))}
COACH_BOXES = [
    ("door", "panel", (-24, 0, -10), (48, 32, 2), "maroon"), ("door", "rail_low", (-24, 0, -10.5), (48, 2, 3), "brass"),
    ("door", "rail_high", (-24, 30, -10.5), (48, 2, 3), "brass"), ("door", "rail_mid", (-24, 14, -10.5), (48, 1.5, 0.6), "brass"),
    ("door", "window", (-15, 18, -10.4), (30, 10, 2.8), "dark"), ("door", "curtain_l", (-15, 18, -10.6), (6, 10, 3.2), "red"),
    ("door", "curtain_r", (9, 18, -10.6), (6, 10, 3.2), "red"), ("door", "crest", (-4, 4, -10.8), (8, 8, 1), "brass"),
    ("door", "crest_in", (-2.5, 5.5, -11.1), (5, 5, 0.6), "lacquer"), ("door", "handle", (18, 9, -12), (2, 5, 2), "brass"),
    ("body", "axle", (-35, 48, 30), (70, 3, 4), "iron"), ("body", "strut", (-3, 48, 26), (6, 5, 12), "wood"),
    ("body", "lamp_left", (-41, 34, -12), (6, 9, 4), "brass"), ("body", "lamp_right", (35, 34, -12), (6, 9, 4), "brass"),
] + cartwheel("body", "wl", 14, -34, 32, 53, flat=True) + cartwheel("body", "wr", 14, 34, 32, 53, flat=True)

MODELS = {
    "bakehouse_oven": {"bones": OVEN_BONES, "boxes": OVEN_BOXES, "animations": OVEN_ANIMATIONS, "bounds": (4, 5, 2)},
    "bakehouse_door": {"bones": DOOR_BONES, "boxes": DOOR_BOXES, "animations": DOOR_ANIMATIONS, "bounds": (2, 3, 1)},
    "cask_door": {"bones": ROUND_BONES, "boxes": CASK_BOXES, "animations": CASK_ANIMATIONS, "bounds": (8, 4, 1)},
    "vault_door": {"bones": VAULT_BONES, "boxes": VAULT_BOXES, "animations": VAULT_ANIMATIONS, "bounds": (8, 4, 1)},
    "pie_door": {"bones": PIE_BONES, "boxes": PIE_BOXES, "bounds": (10, 8, 3), "animations": moves(1.2, slice=("position", [0, 0, 0], [-34, 0, 0]))},
    "stone_roller": {"bones": ONE, "boxes": ROLLER_BOXES, "bounds": (6, 4, 1), "animations": STILL},
    "road_barrier": {"bones": BARRIER_BONES, "boxes": BARRIER_BOXES, "bounds": (10, 6, 2), "animations": moves(0.9, arm=("rotation", [0, 0, 0], [0, 0, 82]))},
    "archery_butt": {"bones": ONE, "boxes": BUTT_BOXES, "bounds": (3, 3, 1), "animations": STILL},
    "wall_posters": {"bones": ONE, "boxes": POSTER_BOXES, "bounds": (8, 6, 2), "animations": STILL},
    "blank_sheet": {"bones": SHEET_BONES, "boxes": SHEET_BOXES, "bounds": (4, 5, 2), "animations": moves(0.8, sheet=("scale", [1, 1, 1], [1, 0.02, 1]))},
    "mantrap_jaws": {"bones": TRAP_BONES, "boxes": TRAP_BOXES, "bounds": (8, 6, 2), "animations": moves(0.35, left=("rotation", [0, 0, 0], [0, 0, 52]), right=("rotation", [0, 0, 0], [0, 0, -52]))},
    "wagon_side": {"bones": WAGON_BONES, "boxes": WAGON_BOXES, "bounds": (8, 6, 1), "animations": moves(0.9, lower=("rotation", [0, 0, 0], [-90, 0, 0]), upper=("rotation", [0, 0, 0], [78, 0, 0]))},
    "coach_door": {"bones": COACH_BONES, "boxes": COACH_BOXES, "bounds": (8, 7, 2), "animations": moves(0.5, door=("rotation", [0, 0, 0], [0, 112, 0]))},
}
