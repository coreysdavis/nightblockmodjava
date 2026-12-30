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

# ------------------------------------------------------------------ the Sunken Garden's shops (0.184.0)
PAINTS.update({
    "cap_red": (166, 34, 30), "cap_spot": (228, 220, 202), "gill": (206, 188, 154), "wax": (208, 142, 34), "wax_light": (242, 190, 78),
    "leaf": (52, 104, 42), "leaf_light": (108, 160, 68), "leaf_in": (172, 56, 82), "shell": (222, 196, 160), "shell_dark": (170, 116, 82),
    "pearl": (236, 220, 212), "tooth": (222, 214, 182), "gum": (92, 34, 46), "frame": (74, 112, 96), "pane_green": (116, 148, 86), "boot": (62, 44, 34),
})

# The Proving Mound: a flap of the mushroom's own cap, propped up over the way in until closing.
MOUND_BONES = {"body": (None, (0, 0, 0)), "flap": ("body", (0, 33, -8))}
MOUND_BOXES = [
    ("body", "brow", (-14, 32, -12), (28, 4, 5), "cap_red"),
    ("flap", "skin", (-13, 1, -12), (26, 31, 3), "cap_red"), ("flap", "swell", (-10, 4, -14), (20, 25, 2), "cap_red"),
    ("flap", "swell_top", (-6, 8, -15.5), (12, 17, 1.5), "cap_red"), ("flap", "hem", (-13, 0, -11.5), (26, 1.5, 3.5), "gill"),
] + [("flap", "gill%d" % i, (-11.5 + i * 4, 2, -9), (1, 29, 1), "gill") for i in range(6)] + [
    ("flap", "spot%d" % i, (x, y, z), (s, s, 1), "cap_spot") for i, (x, y, z, s) in enumerate(((-4, 12, -16.2, 6), (4, 24, -14.8, 4), (-9, 23, -14.8, 4), (6, 6, -14.8, 3), (-12, 9, -12.8, 3), (10, 15, -12.8, 3)))]

# The Quiet Hive: the wax that runs down over the doorway from its lintel.
WAX_BONES = {"body": (None, (0, 0, 0)), "wax": ("body", (0, 34, -9))}
WAX_BOXES = [("body", "lintel", (-12, 32, -11), (24, 5, 4), "wax")] + [
    ("body", "drip%d" % i, (x, 32 - h, -10.6), (2.5, h, 2), "wax_light") for i, (x, h) in enumerate(((-11, 9), (-7, 4), (5, 3), (8.5, 12)))] + [
    ("wax", "seal", (-10, 0, -11), (20, 33, 3), "wax")]
for _r in range(6):
    for _c in range(3 if _r % 2 else 4):
        _x, _y = -9.5 + _c * 5 + (2.5 if _r % 2 else 0), 1.5 + _r * 5.2
        WAX_BOXES += [("wax", "cell%d_%d" % (_r, _c), (_x, _y + 1, -11.7), (4, 2.4, 0.8), "wax_light"), ("wax", "cell_in%d_%d" % (_r, _c), (_x + 0.9, _y, -11.6), (2.2, 4.4, 0.7), "wax_light")]

# The Lily Stall: a glasshouse door, most of its panes gone and two of them green.
GLASS_BONES = {"body": (None, (0, 0, 0)), "door": ("body", (-9, 0, -9))}
GLASS_BOXES = [
    ("body", "jamb_left", (-11, 0, -10), (2, 34, 3), "frame"), ("body", "jamb_right", (9, 0, -10), (2, 34, 3), "frame"), ("body", "head", (-12, 34, -10.5), (24, 3, 4), "frame"),
    ("door", "stile_left", (-9, 0, -10), (2.5, 33, 2), "frame"), ("door", "stile_right", (6.5, 0, -10), (2.5, 33, 2), "frame"),
    ("door", "rail_low", (-6.5, 0, -10), (13, 6, 2), "frame"), ("door", "rail_mid", (-6.5, 18, -10), (13, 2, 2), "frame"), ("door", "rail_high", (-6.5, 31, -10), (13, 2, 2), "frame"),
    ("door", "bar", (-0.75, 6, -9.8), (1.5, 25, 1.6), "frame"), ("door", "pane_a", (-6.5, 6, -9.4), (5.75, 12, 0.6), "pane_green"),
    ("door", "pane_b", (0.75, 20, -9.4), (5.75, 11, 0.6), "pane_green"), ("door", "shard", (0.75, 6, -9.4), (3, 5, 0.6), "pane_green"),
    ("door", "handle", (5.8, 14, -11.4), (1.6, 5, 1.6), "brass"),
]


# The Hungry Bed: the leaves round the pot's rim, laid back in the sun until closing. Each is drawn upright from its foot.
def leaf(bone, x, y, z, length, wide, face):
    """face: the way across it, "x" for a leaf that folds forward or back, "z" for one that folds sideways."""
    out, n = [], 5
    for i in range(n):
        w, h = wide * (0.45, 0.85, 1.0, 0.8, 0.4)[i], length / n
        for part, k, d, c in (("blade", 1.0, 2, "leaf"), ("rib", 0.16, 3, "leaf_light")):
            a = (w * k, h + 0.4, d) if face == "x" else (d, h + 0.4, w * k)
            out.append((bone, "%s_%s%d" % (bone, part, i), (x - a[0] / 2, y + i * h, z - a[2] / 2), a, c))
        if 0 < i < n - 1:
            for s in (-1, 1):
                a = (3, 1.5, 1) if face == "x" else (1, 1.5, 3)
                c = (x + s * (w / 2 + 1), z) if face == "x" else (x, z + s * (w / 2 + 1))
                out.append((bone, "%s_tooth%d_%d" % (bone, i, s), (c[0] - a[0] / 2, y + i * h + h / 2, c[1] - a[2] / 2), a, "tooth"))
    return out


BED_FEET = {"left_a": (-45, 34, -46, "z"), "left_b": (-45, 34, -18, "z"), "right_a": (45, 34, -45, "z"), "right_b": (45, 34, -17, "z"),
            "back_a": (-15, 34, 14, "x"), "back_b": (15, 34, 15, "x"), "front_a": (-19, 0, -91, "x"), "front_b": (19, 0, -94, "x")}
BED_BONES = dict({"body": (None, (0, 0, 0))}, **{k: ("body", v[:3]) for k, v in BED_FEET.items()})
BED_BOXES = sum((leaf(k, v[0], v[1], v[2], 50 if k[0] != "f" else 47, 26 if k[0] != "f" else 32, v[3]) for k, v in BED_FEET.items()), []) + [
    # the last gardener's boots, side by side where he left them
    ("body", "boot_a", (46, 0, -104), (5, 9, 5), "boot"), ("body", "toe_a", (46, 0, -108), (5, 4, 4), "boot"),
    ("body", "boot_b", (53, 0, -103), (5, 9, 5), "boot", (0, -20, 0), (55, 0, -100)), ("body", "toe_b", (53, 0, -107), (5, 4, 4), "boot", (0, -20, 0), (55, 0, -100)),
]
BED_MOVES = moves(1.4, left_a=("rotation", [0, 0, -68], [0, 0, 42]), left_b=("rotation", [0, 0, -60], [0, 0, 50]), right_a=("rotation", [0, 0, 62], [0, 0, -46]),
                  right_b=("rotation", [0, 0, 70], [0, 0, -40]), back_a=("rotation", [-64, 0, 0], [38, 0, 0]), back_b=("rotation", [-56, 0, 0], [46, 0, 0]),
                  front_a=("rotation", [0, 0, -14], [0, 0, 66]), front_b=("rotation", [0, 0, 14], [0, 0, -66]))

# The Wellhead: the well's lid, stood up behind her until closing, and the bucket the wares go up and down in.
LID_BONES = {"body": (None, (0, 0, 0)), "lid": ("body", (0, 16, -8))}
LID_BOXES = wheel("lid", "boards", 24, 0, -32, 16, 3, "wood", step=4, flat=True) + [
    ("lid", "batten_a", (-20, 19, -44), (40, 1.5, 4), "oak"), ("lid", "batten_b", (-20, 19, -24), (40, 1.5, 4), "oak"),
    ("lid", "ring", (-3, 19, -34), (6, 2.5, 1.5), "iron"), ("lid", "ring_b", (-3, 19, -30.5), (6, 2.5, 1.5), "iron"),
    ("body", "hinge", (-6, 14, -9), (12, 2.5, 3), "iron"),
    ("body", "rope", (-34.5, 24, -49.5), (1, 42, 1), "straw"), ("body", "bucket", (-38, 12, -53), (8, 9, 8), "wood"), ("body", "hoop", (-38.4, 14, -53.4), (8.8, 1.5, 8.8), "iron"),
    ("body", "bail_l", (-38, 21, -49.5), (1, 4, 1), "iron"), ("body", "bail_r", (-31, 21, -49.5), (1, 4, 1), "iron"), ("body", "bail", (-38, 25, -49.5), (8, 1, 1), "iron"),
    ("body", "ware_a", (-36.5, 20, -51), (3, 3, 3), "red"), ("body", "ware_b", (-33.5, 20, -48.5), (3, 2, 3), "yellow"),
]


# The Tidewrack Forge: the shell's spire and the lip of its mouth, and the round door it shuts with. Its body is built of blocks.
def across(name, r, cx, cy, cz, d, paint, step=3):
    """A round plate standing on edge, its axis across the front."""
    out = []
    for i, y in enumerate(range(-r, r, step)):
        half = round((r * r - (y + step / 2) ** 2) ** 0.5 * 2) / 2 if r > abs(y + step / 2) else 0
        if half > 0:
            out.append(("body", "%s%d" % (name, i), (cx, cy + y, cz - half), (d, step, half * 2), paint))
    return out


SHELL_BONES = {"body": (None, (0, 0, 0)), "door": ("body", (-25, 0, 5))}
SHELL_BOXES = wheel("door", "plate", 24, 0, 20, -13, 3, "shell_dark", step=3)
_a = 0.0
for _i in range(74):
    _d = 1.5 + _a * 1.15
    _a += 3.0 / max(_d, 3)
    SHELL_BOXES.append(("door", "whorl%d" % _i, (-1.8 + math.cos(_a) * _d, 18.2 + math.sin(_a) * _d, -14), (3.6, 3.6, 1.2), "pearl"))
for _i in range(18):
    _a = math.radians(_i * 20)
    _x, _y = math.cos(_a) * 28, 20 + math.sin(_a) * 27
    SHELL_BOXES.append(("body", "lip%d" % _i, (_x - 2.5, _y - 5.5, -12), (5, 11, 6), "pearl" if _i % 3 else "shell", (0, 0, _i * 20), (_x, _y, 0)))
for _i, (_r, _x, _w) in enumerate(((33, 40, 7), (27, 47, 8), (21, 55, 8), (15, 63, 7), (9, 70, 7), (4, 77, 6))):
    SHELL_BOXES += across("spire%d_" % _i, _r, _x, 14, 40, _w, "shell_dark" if _i % 2 else "shell")
    if _r > 5:
        SHELL_BOXES += across("rib%d_" % _i, _r + 2, _x, 14, 40, 1.5, "pearl", step=4)


# Its block stands in front of the mouth, so that the counter behind it can be clicked.
SHELL_BOXES = [b[:2] + ((b[2][0], b[2][1], b[2][2] + 16),) + b[3:] for b in SHELL_BOXES]

# The Lantern Pool: what he is on the end of. Its teeth lie open round him under the water, and stand up at closing.
def fang(bone, name, x, z, h, w, lean):
    out, lx, lz = [], lean[0], lean[1]
    for i, (a, b, k) in enumerate(((0, 0.42, 1.0), (0.42, 0.34, 0.68), (0.76, 0.24, 0.36))):
        s = w * k
        out.append((bone, "%s_%d" % (name, i), (x + lx * i - s / 2, -6 + h * a, z + lz * i - s / 2), (s, h * b + 0.5, s), "tooth"))
    return out


JAW_BONES = {"body": (None, (0, 0, 0)), "front": ("body", (0, -6, -74)), "back": ("body", (0, -6, -22)), "left": ("body", (-27, -6, -48)), "right": ("body", (27, -6, -48))}
JAW_BOXES = [("front", "gum_f", (-24, -8, -77), (48, 4, 6), "gum"), ("back", "gum_b", (-24, -8, -25), (48, 4, 6), "gum"),
             ("left", "gum_l", (-30, -8, -74), (6, 4, 52), "gum"), ("right", "gum_r", (24, -8, -74), (6, 4, 52), "gum")]
for _i, (_x, _h) in enumerate(((-20, 40), (-10, 32), (0, 36), (10, 32), (20, 40))):
    JAW_BOXES += fang("front", "tf%d" % _i, _x, -74, _h, 7, (0, 0.8)) + fang("back", "tb%d" % _i, _x, -22, _h + 14, 7, (0, -3))
for _i, (_z, _h) in enumerate(((-66, 38), (-54, 46), (-42, 42), (-30, 50))):
    JAW_BOXES += fang("left", "tl%d" % _i, -27, _z, _h, 7, (3, 0)) + fang("right", "tr%d" % _i, 27, _z, _h, 7, (-3, 0))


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
    "mushroom_door": {"bones": MOUND_BONES, "boxes": MOUND_BOXES, "bounds": (4, 5, 2), "animations": moves(0.9, flap=("rotation", [0, 0, 0], [80, 0, 0]))},
    "wax_door": {"bones": WAX_BONES, "boxes": WAX_BOXES, "bounds": (3, 4, 1), "animations": moves(1.6, wax=("scale", [1, 1, 1], [1, 0.02, 1]))},
    "glasshouse_door": {"bones": GLASS_BONES, "boxes": GLASS_BOXES, "bounds": (4, 4, 1), "animations": moves(0.7, door=("rotation", [0, 0, 0], [0, 108, 0]))},
    "bed_leaves": {"bones": BED_BONES, "boxes": BED_BOXES, "bounds": (14, 8, 3), "animations": BED_MOVES},
    "well_lid": {"bones": LID_BONES, "boxes": LID_BOXES, "bounds": (8, 6, 2), "animations": moves(0.8, lid=("rotation", [0, 0, 0], [100, 0, 0]))},
    "shell_door": {"bones": SHELL_BONES, "boxes": SHELL_BOXES, "bounds": (12, 6, 1), "animations": moves(1.0, door=("rotation", [0, 0, 0], [0, 112, 0]))},
    "pool_jaws": {"bones": JAW_BONES, "boxes": JAW_BOXES, "bounds": (14, 6, 1), "animations": moves(0.4, front=("rotation", [0, 0, 0], [-90, 0, 0]), back=("rotation", [0, 0, 0], [90, 0, 0]),
                                                                                                     left=("rotation", [0, 0, 0], [0, 0, 90]), right=("rotation", [0, 0, 0], [0, 0, -90]))},
}
