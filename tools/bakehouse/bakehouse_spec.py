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


# ------------------------------------------------------------------ the Foundry's shops (0.184.0)
PAINTS.update({
    "slag": (44, 40, 42), "slag_light": (78, 72, 72), "copper": (178, 98, 66), "copper_green": (84, 142, 118), "shadow": (24, 20, 20), "lamp": (255, 244, 206),
    "steam": (232, 232, 236), "frost": (178, 196, 190), "toy_red": (186, 44, 40), "toy_yellow": (236, 188, 52), "toy_blue": (52, 98, 176), "toy_green": (76, 146, 72),
    "toy_white": (236, 230, 214), "drab": (74, 88, 70), "cast": (142, 134, 124), "cast_dark": (104, 98, 94),
})
GLOW = {"lamp"}


def gear(bone, name, r, cx, cy, z, d, paint, teeth=8, hole="dark"):
    """A cogwheel facing the front."""
    out = wheel(bone, name, r, cx, cy, z, d, paint)
    for i in range(teeth):
        out.append((bone, "%s_t%d" % (name, i), (cx - 1.25, cy + r - 1, z), (2.5, 3.5, d), paint, (0, 0, i * 360.0 / teeth), (cx, cy, z)))
    return out + [(bone, name + "_hub", (cx - 1.5, cy - 1.5, z - 0.4), (3, 3, d + 0.8), hole)]


# The Slag Oven: its iron door, let down across the ground with the rails run out over it; and the trucks of buns, cooling.
SLAG_BONES = {"body": (None, (0, 0, 0)), "door": ("body", (0, 1, 6))}
SLAG_BOXES = [
    ("door", "plate", (-25, 1, 4), (50, 49, 3.5), "iron"), ("door", "rail_a", (-9, 1, 7.5), (2, 48, 1.2), "steel"), ("door", "rail_b", (7, 1, 7.5), (2, 48, 1.2), "steel"),
    ("door", "band_low", (-25, 8, 3), (50, 3, 1), "steel"), ("door", "band_high", (-25, 38, 3), (50, 3, 1), "steel"),
    ("door", "slit", (-10, 27, 3.6), (20, 2.5, 0.5), "ember"), ("door", "slit_b", (-7, 22, 3.6), (14, 1.5, 0.5), "ember"),
    ("door", "handle", (-9, 32, 1.5), (18, 2, 2), "brass"), ("door", "post_a", (-9, 32, 2.5), (2, 2, 2), "brass"), ("door", "post_b", (7, 32, 2.5), (2, 2, 2), "brass"),
    ("body", "hinge_a", (-22, 0, 4), (8, 3, 4), "steel"), ("body", "hinge_b", (14, 0, 4), (8, 3, 4), "steel"),
] + [("door", "rivet%d" % i, (x, y, 3.2), (2, 2, 1), "steel") for i, (x, y) in enumerate((x, y) for x in (-23, -12, 10, 21) for y in (3, 14, 44))] + [
    ("door", "sleeper%d" % i, (-12, 5 + i * 10, 7.3), (24, 3, 0.7), "wood") for i in range(5)]
for _s, _x, _z in (("l", -32, -22), ("r", 32, -10)):
    SLAG_BOXES += [("body", "truck_" + _s, (_x - 9, 5, _z - 11), (18, 8, 22), "rust"), ("body", "rim_" + _s, (_x - 10, 12, _z - 12), (20, 1.5, 24), "iron"),
                   ("body", "coals_" + _s, (_x - 8, 13, _z - 10), (16, 0.8, 20), "ember")]
    SLAG_BOXES += [("body", "truck_%s_wheel%d" % (_s, i), (_x + a, 1.5, _z + c), (2, 5, 5), "steel") for i, (a, c) in enumerate(((-9.5, -9), (7.5, -9), (-9.5, 4), (7.5, 4)))]
    SLAG_BOXES += [("body", "bun_%s%d" % (_s, i), (_x - 7 + (i % 2) * 7.5, 13.5, _z - 9 + (i // 2) * 6.5), (6.5, 4, 5.5), "bread") for i in range(6)]

# The Rust Garden: a pair of steel garden gates, the arch over them, and what grows in the beds either side.
SCRAP_BONES = {"body": (None, (0, 0, 0)), "left": ("body", (-23, 0, 0)), "right": ("body", (23, 0, 0))}
SCRAP_BOXES = [("body", "post_l", (-26, 0, -2), (4, 52, 4), "iron"), ("body", "post_r", (22, 0, -2), (4, 52, 4), "iron"), ("body", "arch", (-26, 50, -1.5), (52, 3, 3), "iron"),
               ("body", "arch_b", (-18, 53, -1.5), (36, 2, 3), "rust")] + gear("body", "crown", 9, 0, 58, -1.5, 3, "rust")
for _b, _g in (("left", -1), ("right", 1)):
    _x0 = -22 if _g < 0 else 0.5
    SCRAP_BOXES += [(_b, _b + "_low", (_x0, 3, -1), (21.5, 2.5, 2), "steel"), (_b, _b + "_mid", (_x0, 20, -1), (21.5, 2, 2), "steel"), (_b, _b + "_top", (_x0, 38, -1), (21.5, 2.5, 2), "steel")]
    SCRAP_BOXES += [(_b, "%s_bar%d" % (_b, i), (_x0 + i * 4.8, 1, -0.7), (1.8, 42 + (i if _g < 0 else 4 - i) * 1.6, 1.4), "iron") for i in range(5)]
    SCRAP_BOXES += gear(_b, _b + "_gear", 6, _x0 + 10.7, 29, -1.8, 2, "rust")
for _i, (_x, _z, _h, _r, _c) in enumerate(((-34, 18, 22, 5, "copper"), (-30, 36, 28, 6, "rust"), (-36, 52, 18, 4, "brass"), (34, 14, 26, 6, "rust"), (30, 32, 18, 4, "brass"), (36, 48, 24, 5, "copper"))):
    SCRAP_BOXES += [("body", "stem%d" % _i, (_x - 0.75, 0, _z + 1), (1.5, _h, 1.5), "copper_green"), ("body", "leaf%d" % _i, (_x, _h * 0.4, _z + 1), (5, 1, 3), "steel", (0, 0, 28), (_x, _h * 0.4, _z)),
                    ("body", "leaf_b%d" % _i, (_x - 5, _h * 0.55, _z + 1), (5, 1, 3), "steel", (0, 0, -28), (_x, _h * 0.55, _z))] + gear("body", "bloom%d" % _i, _r, _x, _h, _z, 1.6, _c, 8, "toy_yellow")

# The Mould Shop: a mould for a person as tall as a house. It opens like a book behind her; shut, she is in it.
MOULD_BONES = {"body": (None, (0, 0, 0)), "left": ("body", (-1, 0, -6)), "right": ("body", (1, 0, -6))}
MOULD_BOXES = [("body", "spine", (-7, 0, -5), (14, 80, 2), "soot"), ("body", "foot", (-10, 0, -6), (20, 3, 10), "iron")]


def person(y):
    """Half the width of the person cast in it, at that height."""
    return 0 if y < 5 else 13 if y < 30 else 20 if y < 34 else 24 if y < 54 else 21 if y < 58 else 6 if y < 62 else 11 if y < 76 else 7 if y < 79 else 0


for _b, _g in (("left", -1), ("right", 1)):
    def _x(a, w, g=_g):
        return a if g > 0 else -a - w
    for _i, (_y, _h, _t) in enumerate(((0, 30, 20), (30, 28, 26), (58, 26, 18))):
        MOULD_BOXES.append((_b, "%s_shell%d" % (_b, _i), (_x(6, _t - 6), _y, -58), (_t - 6, _h, 52), "cast_dark"))
        MOULD_BOXES.append((_b, "%s_band%d" % (_b, _i), (_x(_t, 1.5), _y + _h - 5, -58.6), (1.5, 3, 53), "rust"))
        MOULD_BOXES.append((_b, "%s_heat%d" % (_b, _i), (_x(5.6, 0.5), _y, -44), (0.5, _h, 38), "soot"))
    for _y in range(0, 84, 4):
        _w = person(_y + 2)
        MOULD_BOXES.append((_b, "%s_cast%d" % (_b, _y), (_x(0, 6), _y, -58), (6, 4, 52 - _w), "cast"))
        if _w:
            MOULD_BOXES.append((_b, "%s_glow%d" % (_b, _y), (_x(5.2, 0.5), _y, -6 - _w), (0.5, 4, 1.5), "ember"))
    for _i, _y in enumerate((10, 40, 68)):
        MOULD_BOXES += [(_b, "%s_lug%d" % (_b, _i), (_x(0, 6), _y, -62), (6, 5, 4), "steel"), (_b, "%s_seam%d" % (_b, _i), (_x(0, 0.6), _y - 7, -58.3), (0.6, 6, 0.6), "ember")]

# The Rivet Stand: the hatch of a boiler, round, and riveted like the rest of it.
HATCH_BOXES = disc("door", "rim", 19, -11.4, 2.6, "rust") + disc("door", "plate", 16, -12.4, 4, "steel") + [
    ("door", "slot", (-5, 23, -12.8), (10, 2.5, 0.5), "dark"),
    ("wheel", "hub", (-1.5, 12.5, -15.6), (3, 3, 2.4), "iron"), ("wheel", "spoke_across", (-7, 13.4, -15.2), (14, 1.2, 1), "toy_red"), ("wheel", "spoke_up", (-0.6, 7, -15.2), (1.2, 14, 1), "toy_red"),
    ("wheel", "grip_right", (6.2, 11, -15.6), (1.6, 6, 1.6), "toy_red"), ("wheel", "grip_left", (-7.8, 11, -15.6), (1.6, 6, 1.6), "toy_red"),
    ("wheel", "grip_top", (-3, 20.2, -15.6), (6, 1.6, 1.6), "toy_red"), ("wheel", "grip_foot", (-3, 6.2, -15.6), (6, 1.6, 1.6), "toy_red"),
    ("body", "hinge_low", (-20.5, 5, -11), (3, 6, 3), "iron"), ("body", "hinge_high", (-20.5, 22, -11), (3, 6, 3), "iron"),
    ("body", "gauge", (13, 34, -10), (9, 9, 2), "brass"), ("body", "dial", (14.5, 35.5, -10.4), (6, 6, 0.6), "toy_white"), ("body", "needle", (17, 38, -10.8), (1, 3.5, 0.5), "toy_red", (0, 0, -40), (17.5, 38, -10.5)),
] + [("door", "rivet%d" % i, (math.cos(math.radians(a)) * 13.5 - 1, 16 + math.sin(math.radians(a)) * 13.5 - 1, -13.2), (2, 2, 1), "iron") for i, a in enumerate(range(0, 360, 30))]

# The Scorched Wall: what the flash left on it, and the floodlight that shows it. With the light out there is nothing there.
SCORCH_BONES = {"body": (None, (0, 0, 0)), "shadows": ("body", (0, 0, 7.8)), "lamp": ("body", (44, 58, -46))}


def ring(bone, name, r, cx, cy, z, paint, n=14, t=1.6, d=0.4):
    out = []
    for i in range(n):
        a = math.radians(i * 360.0 / n)
        x, y, l = cx + math.cos(a) * r, cy + math.sin(a) * r, 2 * math.pi * r / n + 0.8
        out.append((bone, "%s%d" % (name, i), (x - t / 2, y - l / 2, z), (t, l, d), paint, (0, 0, i * 360.0 / n), (x, y, z)))
    return out


def line(bone, name, x0, y0, x1, y1, z, t, d, paint):
    n = math.hypot(x1 - x0, y1 - y0)
    return (bone, name, (x0 - t / 2, y0, z), (t, n, d), paint, (0, 0, -math.degrees(math.atan2(x1 - x0, y1 - y0))), (x0, y0, z))


SCORCH_BOXES = ring("shadows", "tyre_a", 9, -46, 11, 7.3, "shadow") + ring("shadows", "tyre_b", 9, -23, 11, 7.3, "shadow") + [
    line("shadows", "bike%d" % i, a, b, c, d, 7.35 + i * 0.03, 1.6, 0.3, "shadow") for i, (a, b, c, d) in enumerate((
        (-46, 11, -40, 22), (-40, 22, -28, 23), (-40, 22, -35, 11), (-35, 11, -28, 23), (-46, 11, -35, 11), (-23, 11, -29, 28), (-40, 22, -41.5, 27)))] + [
    ("shadows", "saddle", (-45, 27, 7.3), (7, 2, 0.4), "shadow"), ("shadows", "bars", (-32, 28, 7.3), (6, 1.6, 0.4), "shadow"),
    # a chair
    ("shadows", "seat", (20, 13, 7.3), (13, 2.5, 0.4), "shadow"), ("shadows", "chair_back", (31, 13, 7.32), (2.2, 19, 0.4), "shadow"), ("shadows", "chair_leg_a", (20.5, 0, 7.32), (2, 14, 0.4), "shadow"),
    ("shadows", "chair_leg_b", (31, 0, 7.34), (2, 14, 0.4), "shadow"), ("shadows", "chair_slat", (28.5, 27, 7.3), (3, 4, 0.4), "shadow"),
    # a ladder
    line("shadows", "ladder_a", 39, 0, 42, 70, 7.3, 2, 0.4, "shadow"), line("shadows", "ladder_b", 49, 0, 52, 70, 7.3, 2, 0.4, "shadow"),
] + [("shadows", "rung%d" % i, (39.5 + i * 0.35, 6 + i * 8, 7.36), (10, 1.6, 0.35), "shadow") for i in range(8)] + [
    # the floodlight
    ("body", "pole", (42.5, 0, -49), (3, 60, 3), "iron"), ("body", "foot_a", (36, 0, -49), (16, 2, 3), "iron"), ("body", "foot_b", (42.5, 0, -55), (3, 2, 15), "iron"),
    ("body", "case", (34, 54, -50), (20, 14, 9), "drab", (14, 0, 0), (44, 61, -46)), ("body", "glass", (36, 56, -41.4), (16, 10, 0.6), "dark", (14, 0, 0), (44, 61, -46)),
    ("body", "visor", (34, 67, -44), (20, 1.5, 9), "drab", (14, 0, 0), (44, 61, -46)), ("lamp", "light", (36, 56, -41), (16, 10, 0.8), "lamp", (14, 0, 0), (44, 61, -46)),
]

# The Headstrong Smithy: a steam hammer two storeys tall, and him under it. Drawn with the hammer down on his head.
HAMMER_BONES = {"body": (None, (0, 0, 0)), "ram": ("body", (0, 38, -32))}
HAMMER_BOXES = [("ram", "tup", (-10, 38, -42), (20, 15, 20), "steel"), ("ram", "die", (-8, 37.5, -40), (16, 2, 16), "iron"), ("ram", "tup_band", (-10.5, 47, -42.5), (21, 3, 21), "iron"),
                ("ram", "rod", (-3, 53, -35), (6, 41, 6), "steel")]
for _g in (-1, 1):
    _n = "l" if _g < 0 else "r"
    HAMMER_BOXES += [("body", "leg_" + _n, (_g * 33 - 5, 0, -39), (10, 90, 14), "iron", (0, 0, _g * 7), (_g * 33, 0, -32)), ("body", "leg_rib_" + _n, (_g * 33 - 1.5, 0, -41), (3, 90, 18), "slag_light", (0, 0, _g * 7), (_g * 33, 0, -32)),
                     ("body", "shoe_" + _n, (_g * 33 - 9, 0, -44), (18, 5, 24), "iron"), ("body", "guide_" + _n, (_g * 13 - 2, 52, -36), (4, 38, 8), "steel"),
                     ("body", "tie_" + _n, (13 if _g > 0 else -27, 74, -35), (14, 4, 6), "iron")]
HAMMER_BOXES += [("body", "beam", (-28, 86, -42), (56, 8, 20), "iron"), ("body", "beam_band", (-28.5, 89, -42.5), (57, 2, 21), "rust"),
                 ("body", "cylinder", (-11, 94, -43), (22, 26, 22), "slag_light"), ("body", "cyl_side", (-13, 95, -40), (26, 24, 16), "slag_light"), ("body", "cyl_cap", (-13, 118, -45), (26, 3, 26), "iron"),
                 ("body", "cyl_foot", (-13, 94, -45), (26, 3, 26), "iron"), ("body", "steam_pipe", (13, 104, -34), (17, 5, 5), "copper"), ("body", "steam_down", (26, 60, -22), (5, 49, 5), "copper"),
                 ("body", "steam_turn", (26, 104, -34), (5, 5, 17), "copper"), ("body", "lever", (-30, 58, -46), (2, 22, 2), "toy_red", (18, 0, 0), (-29, 58, -45)), ("body", "gauge", (-4, 103, -44), (8, 8, 1.2), "brass"),
                 ("body", "dial", (-2.75, 104.25, -44.5), (5.5, 5.5, 0.6), "toy_white")]
HAMMER_MOVES = {
    "open": {"loop": True, "length": 9.0, "sounds": {0.05: "thump"}, "bones": {"ram": {"position": {0.0: [0, 0, 0], 0.35: [0, 0, 0], 2.2: [0, 26, 0], 8.8: [0, 26, 0], 9.0: [0, 0, 0]}}}},
    "shut": {"loop": False, "hold": True, "length": 0.5, "bones": {"ram": {"position": {0.0: [0, 26, 0], 0.2: [0, 0, 0], 0.32: [0, 2, 0], 0.45: [0, 0, 0]}}}},
}

# The Still: copper pipe wound round the glass she is in, all of it coming down to one bottle; and the steam off it.
COIL_BONES = {"body": (None, (0, 0, 0)), "puff_a": ("body", (-14, 66, -26)), "puff_b": ("body", (12, 66, -38)), "puff_c": ("body", (0, 66, -20)), "drip": ("body", (30, 22, -62))}
COIL_BOXES = []
for _k, _y in enumerate((6, 14, 22, 30, 38, 50, 57)):
    _r, _n = (27, 20) if _y < 50 else (24 if _y == 50 else 19, 18)
    for _i in range(_n):
        _d = _i * 360.0 / _n                       # 0 is the right; 270 the front
        if _y < 50 and 215 < _d < 325:
            continue
        _a = math.radians(_d)
        _cx, _cz, _l = math.cos(_a) * _r, -32 + math.sin(_a) * _r, 2 * math.pi * _r / _n + 1.4
        COIL_BOXES.append(("body", "coil%d_%d" % (_k, _i), (_cx - 2, _y - 2, _cz - _l / 2), (4, 4, _l), "copper_green" if (_i * 7 + _k * 3) % 5 == 0 else "copper", (0, -_d, 0), (_cx, _y, _cz)))
for _g in (-1, 1):
    _x = _g * 22.5
    COIL_BOXES += [("body", "riser%d" % _g, (_x - 2.5, 0, -51), (5, 54, 5), "copper"), ("body", "collar%d" % _g, (_x - 3.5, 42, -52), (7, 3, 7), "brass"), ("body", "collar_low%d" % _g, (_x - 3.5, 2, -52), (7, 3, 7), "brass")]
COIL_BOXES += [("body", "spout", (20, 40, -64), (4, 4, 14), "copper"), ("body", "spout_out", (22, 40, -64), (10, 4, 4), "copper"), ("body", "spout_down", (28, 26, -64), (4, 16, 4), "copper"), ("body", "nozzle", (28.5, 23, -63.5), (3, 3, 3), "brass"),
               ("body", "stand", (24, 0, -68), (12, 6, 12), "slag"), ("body", "bottle", (26, 6, -66), (8, 9, 8), "frost"), ("body", "bottle_neck", (28, 15, -64), (4, 4, 4), "frost"), ("body", "in_it", (26.4, 6.4, -66.3), (7.2, 4, 8.6), "toy_yellow"),
               ("body", "valve_stem", (-24.5, 46, -54), (4, 2, 4), "iron"), ("body", "valve_a", (-29, 46, -56), (13, 2, 2), "toy_red"), ("body", "valve_b", (-23.5, 40.5, -56), (2, 13, 2), "toy_red"),
               ("drip", "drop", (29.2, 20, -62.8), (1.6, 2.4, 1.6), "toy_yellow")]
for _b, _x, _z in (("puff_a", -14, -26), ("puff_b", 12, -38), ("puff_c", 0, -20)):
    COIL_BOXES += [(_b, _b + "_1", (_x - 4, 62, _z - 4), (8, 8, 8), "steam"), (_b, _b + "_2", (_x - 7, 64, _z - 2), (6, 5, 5), "steam"), (_b, _b + "_3", (_x + 1, 66, _z - 5), (6, 6, 6), "steam")]


def _puff(at):
    """Up out of the coils, growing, and gone; each in its turn."""
    t = {0.0: (0, 0.02), 4.0: (0, 0.02)}
    t[at], t[at + 0.5], t[at + 1.6] = (0, 0.02), (7, 0.9), (22, 0.02)
    return {"position": {k: [0, v[0], 0] for k, v in sorted(t.items())}, "scale": {k: [v[1]] * 3 for k, v in sorted(t.items())}}


COIL_MOVES = {
    "open": {"loop": True, "length": 4.0, "bones": {"puff_a": _puff(0.1), "puff_b": _puff(1.3), "puff_c": _puff(2.3), "drip": {
        "position": {0.0: [0, 0, 0], 1.2: [0, 0, 0], 1.5: [0, -7, 0], 1.55: [0, 0, 0], 4.0: [0, 0, 0]}, "scale": {0.0: [0.05] * 3, 1.0: [1] * 3, 1.5: [1] * 3, 1.55: [0.05] * 3, 4.0: [0.05] * 3}}}},
    "shut": {"loop": False, "hold": True, "length": 0.3, "bones": {b: {"scale": {0.0: [0.02] * 3, 0.3: [0.02] * 3}} for b in ("puff_a", "puff_b", "puff_c", "drip")}},
}

# The Pay Office: its door, all frosted glass and rules, and the works clock over it.
OFFICE_BONES = {"body": (None, (0, 0, 0)), "door": ("body", (-9, 0, -9))}
OFFICE_BOXES = [
    ("body", "jamb_left", (-11, 0, -10), (2, 34, 3), "drab"), ("body", "jamb_right", (9, 0, -10), (2, 34, 3), "drab"), ("body", "head", (-12, 34, -10.5), (24, 3, 4), "drab"),
    ("body", "board", (-22, 38, -10), (44, 13, 2), "lacquer"), ("body", "board_rim", (-23, 37, -9.6), (46, 15, 1.6), "brass"),
    ("door", "low", (-9, 0, -10), (18, 14, 2), "drab"), ("door", "stile_left", (-9, 14, -10), (3, 19, 2), "drab"), ("door", "stile_right", (6, 14, -10), (3, 19, 2), "drab"), ("door", "rail", (-6, 30, -10), (12, 3, 2), "drab"),
    ("door", "glass", (-6, 14, -9.4), (12, 16, 0.8), "frost"), ("door", "notice", (-4.5, 18, -9.8), (9, 8, 0.4), "paper"), ("door", "notice_a", (-3, 23.5, -10), (6, 1, 0.3), "red"), ("door", "notice_b", (-3, 21.5, -10), (6, 0.7, 0.3), "ink"),
    ("door", "notice_c", (-3, 20, -10), (4, 0.7, 0.3), "ink"), ("door", "handle", (5.8, 11, -11.6), (1.8, 5, 1.8), "brass"), ("door", "kick", (-8, 1, -10.3), (16, 3, 0.4), "brass"),
]
for _n, (_x, _rows) in enumerate(((-17, ("111", "101", "111", "100", "100")), (-6, ("111", "101", "111", "101", "101")), (5, ("101", "101", "111", "010", "010")))):
    for _r, _row in enumerate(_rows):
        for _c, _v in enumerate(_row):
            if _v == "1":
                OFFICE_BOXES.append(("body", "letter%d_%d%d" % (_n, _r, _c), (-_x - _c * 3 - 3, 47 - _r * 2, -10.6), (3, 2, 0.8), "yellow"))
OFFICE_BOXES += wheel("body", "clock_rim", 13, 0, 66, -10, 3, "brass") + wheel("body", "clock_face", 11, 0, 66, -10.8, 1, "toy_white") + [
    ("body", "tick%d" % i, (-0.6, 74, -11.2), (1.2, 2.4, 0.5), "ink", (0, 0, i * 30), (0, 66, -11)) for i in range(12)] + [
    ("body", "hand_long", (-0.7, 66, -11.6), (1.4, 8.5, 0.5), "ink"), ("body", "hand_short", (-0.8, 66, -11.9), (1.6, 5.5, 0.5), "red", (0, 0, -38), (0, 66, -11.6))]

# The Tinker's Stall: the lid of a toy box, stood up behind him until closing, a big key-handle on the box's side, and what fell out.
TOY_BONES = {"body": (None, (0, 0, 0)), "lid": ("body", (0, 16, -8)), "crank": ("body", (44, 10, -40))}
TOY_BOXES = [("lid", "panel", (-41, 23, -73), (82, 5, 66), "toy_blue"), ("lid", "crest", (-34, 28, -67), (68, 3, 54), "toy_blue"),
             ("lid", "skirt_front", (-41, 16, -73), (82, 8, 3), "toy_yellow"), ("lid", "skirt_back", (-41, 16, -11), (82, 8, 3), "toy_yellow"),
             ("lid", "skirt_left", (-41, 16, -70), (3, 8, 59), "toy_yellow"), ("lid", "skirt_right", (38, 16, -70), (3, 8, 59), "toy_yellow"), ("lid", "hasp", (-4, 13, -75), (8, 10, 2), "brass"),
             # the face painted inside it
             ("lid", "face", (-15, 22.2, -58), (30, 1, 32), "toy_white"), ("lid", "cheek_a", (-13, 21.8, -40), (7, 0.6, 6), "toy_red"), ("lid", "cheek_b", (6, 21.8, -40), (7, 0.6, 6), "toy_red"),
             ("lid", "eye_a", (-9, 21.8, -50), (5, 0.6, 6), "ink"), ("lid", "eye_b", (4, 21.8, -50), (5, 0.6, 6), "ink"), ("lid", "nose", (-3, 20.5, -44), (6, 2, 6), "toy_red"),
             ("lid", "grin", (-9, 21.8, -33), (18, 0.6, 3), "ink"), ("lid", "grin_a", (-11, 21.8, -36), (3, 0.6, 4), "ink"), ("lid", "grin_b", (8, 21.8, -36), (3, 0.6, 4), "ink"),
             ("lid", "hair_a", (-19, 21.6, -56), (5, 1.4, 14), "toy_red"), ("lid", "hair_b", (14, 21.6, -56), (5, 1.4, 14), "toy_red"),
             ("crank", "axle", (40, 8.5, -41.5), (7, 3, 3), "brass"), ("crank", "arm", (45, 8.5, -41.5), (3, 16, 3), "brass"), ("crank", "knob", (45, 21, -42), (9, 4, 4), "toy_red")]
for _i, (_x, _z) in enumerate(((-31, -35), (-31, -60), (28, -30), (26, -58))):
    TOY_BOXES += [("lid", "star%d" % _i, (_x - 3, 21.8, _z - 3), (6, 0.9, 6), "toy_yellow"), ("lid", "star_b%d" % _i, (_x - 3, 21.9, _z - 3), (6, 0.8, 6), "toy_yellow", (0, 45, 0), (_x, 22, _z))]
for _i, (_x, _y, _z, _t, _c) in enumerate(((-36, 0, -90, 12, "toy_red"), (-23, 0, -84, -20, "toy_green"), (-31, 11, -88, 30, "toy_yellow"), (32, 0, -88, 25, "toy_blue"))):
    _p = (_x + 5.5, _y, _z + 5.5)
    TOY_BOXES += [("body", "cube%d" % _i, (_x, _y, _z), (11, 11, 11), "toy_white", (0, _t, 0), _p), ("body", "cube_f%d" % _i, (_x + 1.5, _y + 1.5, _z - 0.4), (8, 8, 11.8), _c, (0, _t, 0), _p),
                  ("body", "cube_s%d" % _i, (_x - 0.4, _y + 1.5, _z + 1.5), (11.8, 8, 8), _c, (0, _t, 0), _p), ("body", "cube_u%d" % _i, (_x + 1.5, _y + 1, _z + 1.5), (8, 10.4, 8), _c, (0, _t, 0), _p)]


# ------------------------------------------------------------------ the Cemetery's shops (0.184.0)
PAINTS.update({
    "soul": (92, 214, 232), "soul_core": (216, 250, 255), "jar_glow": (150, 214, 164), "bone": (212, 204, 180), "bone_dark": (164, 154, 128),
    "linen": (222, 220, 212), "linen_dark": (190, 188, 182), "crape": (32, 29, 38), "crape_light": (52, 47, 62), "slate": (94, 98, 106), "slate_dark": (56, 59, 66),
    "box_wood": (84, 56, 42), "box_dark": (54, 36, 28), "satin": (134, 34, 46), "lily": (238, 236, 226), "lily_shade": (208, 210, 196), "pollen": (214, 164, 46), "stem": (56, 90, 50),
})
GLOW |= {"soul", "soul_core", "jar_glow"}
GLYPHS = {"R": ("110", "101", "110", "101", "101"), "I": ("111", "010", "010", "010", "111"), "P": ("110", "101", "110", "100", "100"),
          "Y": ("101", "101", "111", "010", "010"), "O": ("111", "101", "101", "101", "111"), "U": ("101", "101", "101", "101", "111")}


def letters(bone, name, word, cx, top, z, cell, paint, rot=None, pivot=None):
    """A word on something that faces the front, read from the front (where +x is on the left)."""
    out, x0 = [], cx + (len(word) * 4 - 1) * cell / 2
    for n, ch in enumerate(word):
        for r, row in enumerate(GLYPHS[ch]):
            for c, v in enumerate(row):
                if v == "1":
                    box = (bone, "%s%d_%d%d" % (name, n, r, c), (x0 - (n * 4 + c + 1) * cell, top - (r + 1) * cell, z), (cell, cell, 0.6), paint)
                    out.append(box + (rot, pivot) if rot else box)
    return out


def candle(name, x, y, z, h, flames="flames"):
    return [("body", name, (x - 1.2, y, z - 1.2), (2.4, h, 2.4), "bone"), (flames, name + "_flame", (x - 0.9, y + h + 0.6, z - 0.9), (1.8, 3, 1.8), "soul"),
            (flames, name + "_core", (x - 0.5, y + h + 0.3, z - 1.1), (1, 1.8, 2.2), "soul_core")]


def cloth(bone, name, x0, x1, y0, y1, z, light, dark, step=8, side=False):
    """A hanging cloth in folds, across the front, or (side) along z at x = z."""
    out = []
    for i in range(int((x1 - x0) / step)):
        a, deep = x0 + i * step, 0.9 if i % 2 else 0
        at, size = ((z + deep, y0, a), (1.4, y1 - y0, step)) if side else ((a, y0, z + deep), (step, y1 - y0, 1.4))
        out.append((bone, "%s%d" % (name, i), at, size, dark if i % 2 else light))
    return out


# The Wake Table (block at f -2): the table itself, laid, a candle at every place; the flames go out at closing.
WAKE_BONES = {"body": (None, (0, 0, 0)), "flames": ("body", (0, 14, -48))}
WAKE_BOXES = [("body", "top", (-62, 13, -56), (124, 2, 16), "linen"), ("body", "runner", (-62, 15, -50.5), (124, 0.4, 5), "crape"),
              ("body", "teapot", (15, 15, -52), (6, 5, 6), "slate"), ("body", "spout", (21, 17, -50), (3, 1.4, 1.4), "slate"), ("body", "knob", (17, 20, -50), (2, 1.4, 2), "brass"),
              ("body", "cake_dish", (-26, 15, -53), (10, 1, 10), "linen_dark"), ("body", "cake", (-25, 16, -52), (8, 5, 8), "crape_light"), ("body", "icing", (-25.3, 20, -52.3), (8.6, 1.4, 8.6), "linen")]
for _i in range(8):                                     # the cloth hangs down in front, and at the ends
    WAKE_BOXES.append(("body", "skirt%d" % _i, (-62 + _i * 15.5, 2 + _i % 2, -56.6 - 0.5 * (_i % 2)), (15.5, 12, 1), "linen_dark" if _i % 2 else "linen"))
WAKE_BOXES += [("body", "end_l", (-62.6, 3, -56), (1, 11, 16), "linen_dark"), ("body", "end_r", (61.6, 3, -56), (1, 11, 16), "linen_dark")]
for _i, _x in enumerate((-54, -38, 32, 50)):
    WAKE_BOXES += [("body", "plate%d" % _i, (_x - 3.5, 15, -55), (7, 0.8, 7), "slate"), ("body", "bun%d" % _i, (_x - 1.8, 15.8, -53.4), (3.6, 2.2, 3.6), "bread"),
                   ("body", "cup%d" % _i, (_x + 4.5, 15, -53), (2.6, 2.6, 2.6), "linen")] + candle("candle%d" % _i, _x - 6, 15, -45, 5 + _i % 3 * 2)
WAKE_BOXES += candle("candle_a", 27, 15, -46, 9) + candle("candle_b", -15, 15, -44, 7) + candle("candle_c", 59, 15, -45, 4)
WAKE_MOVES = moves(0.4, flames=("scale", [0.02, 0.02, 0.02], [1, 1, 1]))

# The Weeping Plot (block at f -2): lilies all round her, every one on a bone of its own; they close up at closing.
LILY_BONES, LILY_BOXES, _l = {"body": (None, (0, 0, 0))}, [], {}
for _i, (_x, _z, _h) in enumerate(((-19, -20, 17), (19, -22, 15), (-22, -31, 12), (22, -33, 14), (-18, -42, 10), (19, -44, 11), (-12, -48, 8), (13, -50, 7), (-8, -18, 21), (10, -17, 23), (-21, -12, 20), (21, -11, 19))):
    _b = "lily%d" % _i
    LILY_BONES[_b] = ("body", (_x, _h, _z))
    LILY_BOXES += [("body", "stem%d" % _i, (_x - 0.7, 0, _z - 0.7), (1.4, _h, 1.4), "stem"), ("body", "blade_a%d" % _i, (_x - 0.8, 0, _z - 0.4), (1.6, _h * 0.6, 0.8), "leaf", (0, 0, 24), (_x, 0, _z)),
                   ("body", "blade_b%d" % _i, (_x - 0.8, 0, _z - 0.4), (1.6, _h * 0.5, 0.8), "leaf_light", (0, 0, -28), (_x, 0, _z)), (_b, "throat%d" % _i, (_x - 1.2, _h - 0.5, _z - 1.2), (2.4, 2.4, 2.4), "lily_shade"),
                   (_b, "pollen%d" % _i, (_x - 0.5, _h + 1, _z - 0.5), (1, 5, 1), "pollen")]
    for _n, (_rx, _rz) in enumerate(((-42, 0), (42, 0), (0, 42), (0, -42))):
        LILY_BOXES.append((_b, "petal%d_%d" % (_i, _n), (_x - (1.8 if _rx else 0.5), _h, _z - (0.5 if _rx else 1.8)), (3.6 if _rx else 1, 6.5, 1 if _rx else 3.6), "lily" if _n % 2 else "lily_shade", (_rx, 0, _rz), (_x, _h, _z)))
    _l[_b] = ("scale", [0.34, 1.25, 0.34], [1, 1, 1])
LILY_MOVES = moves(1.4, **_l)

# The Tombcutter's (block at f -2): a finished slab on a rail beside his bench, run across in front of him at closing.
TOMB_BONES = {"body": (None, (0, 0, 0)), "slab": ("body", (0, 0, -64))}
TOMB_BOXES = [("body", "rail_a", (-20, 0, -68), (78, 1.4, 2), "steel"), ("body", "rail_b", (-20, 0, -62), (78, 1.4, 2), "steel"), ("body", "stop_a", (-21, 0, -69), (2, 4, 10), "box_dark"), ("body", "stop_b", (57, 0, -69), (2, 4, 10), "box_dark"),
              ("slab", "bogie", (-16, 1.4, -68), (32, 3, 8), "box_wood"), ("slab", "stone", (-17, 4, -67), (34, 32, 6), "slate"), ("slab", "shoulder", (-14, 36, -67), (28, 4, 6), "slate"), ("slab", "crown", (-9, 40, -67), (18, 3, 6), "slate"),
              ("slab", "line_a", (-11, 14, -67.3), (22, 1.2, 0.6), "slate_dark"), ("slab", "line_b", (-8, 11, -67.3), (16, 1.2, 0.6), "slate_dark")] + letters("slab", "rip", "RIP", 0, 34, -67.4, 2.4, "slate_dark")
TOMB_MOVES = moves(1.6, slab=("position", [0, 0, 0], [39, 0, 0]))

# The Gibbet Stand (block at f -2): the post and arm his cage hangs from, his wares in little cages of their own, and a winch.
GIB_BONES = {"body": (None, (0, 0, 0)), "chain": ("body", (0, 106, -32)), "winch": ("body", (0, 26, 1))}
GIB_BOXES = [("body", "post", (-4, 0, -5), (8, 116, 8), "box_dark"), ("body", "foot_a", (-16, 0, -4), (32, 5, 6), "box_wood"), ("body", "foot_b", (-3, 0, -14), (6, 5, 26), "box_wood"), ("body", "arm", (-3, 108, -40), (6, 6, 40), "box_dark"),
             ("body", "brace", (-2, 88, -4), (4, 30, 4), "box_wood", (-45, 0, 0), (0, 88, -2)), ("body", "cross", (-44, 98, -4), (88, 5, 5), "box_wood"), ("body", "cap", (-5, 116, -6), (10, 2, 10), "iron"),
             ("body", "sheave", (-1.5, 104, -36), (3, 6, 8), "iron"), ("winch", "drum", (-7, 23, -1), (14, 6, 6), "iron"), ("winch", "crank", (7, 25, 1), (2, 9, 2), "rust"), ("winch", "handle", (8, 32, 1), (5, 2, 2), "wood"),
             ("body", "crow", (-26, 103, -4), (5, 5, 8), "feather"), ("body", "crow_head", (-25.5, 107, -7), (4, 4, 4), "feather"), ("body", "crow_beak", (-24.2, 108, -9), (1.4, 1.4, 2), "bone_dark"), ("body", "crow_tail", (-25, 104, 4), (3, 1.4, 5), "feather")]
for _i in range(19):
    GIB_BOXES.append(("chain", "link%d" % _i, ((-1.5, 103 - _i * 3, -32.4) if _i % 2 else (-0.4, 103 - _i * 3, -33.5)), ((3, 3, 0.8) if _i % 2 else (0.8, 3, 3)), "iron"))
for _i, (_x, _y) in enumerate(((-38, 52), (38, 46), (22, 66), (-20, 70))):
    GIB_BOXES += [("body", "line%d" % _i, (_x - 0.6, _y + 14, -2.1), (1.2, 98 - _y - 14, 1.2), "iron"), ("body", "lid%d" % _i, (_x - 6, _y + 13, -7.5), (12, 1.4, 12), "rust"), ("body", "pan%d" % _i, (_x - 6, _y, -7.5), (12, 1.4, 12), "rust")]
    for _n, (_a, _c) in enumerate(((-6, -7.5), (5, -7.5), (-6, 3.5), (5, 3.5), (-0.5, -7.5), (-0.5, 3.5), (-6, -2), (5, -2))):
        GIB_BOXES.append(("body", "bar%d_%d" % (_i, _n), (_x + _a, _y + 1, _c), (1, 12, 1), "iron"))
GIB_BOXES += [("body", "skull", (-41, 54, -4.5), (6, 6, 6), "bone"), ("body", "skull_eye_a", (-40, 56.5, -4.8), (1.6, 1.8, 0.5), "ink"), ("body", "skull_eye_b", (-37.6, 56.5, -4.8), (1.6, 1.8, 0.5), "ink"),
              ("body", "lamp", (35.5, 47.6, -4), (5, 7, 5), "soul"), ("body", "lamp_top", (35, 54.6, -4.5), (6, 1.4, 6), "iron"), ("body", "rope_coil", (18, 67.4, -5), (8, 4, 7), "straw"), ("body", "rope_hole", (20.5, 71.2, -2.8), (3, 0.5, 2.6), "dark")]
for _i in range(5):
    GIB_BOXES += [("body", "arrow%d" % _i, (-23.6 + _i * 1.8, 71.4, -3 + _i % 2 * 2), (0.7, 15, 0.7), "wood"), ("body", "fletch%d" % _i, (-24.2 + _i * 1.8, 83, -3 + _i % 2 * 2), (1.8, 3.6, 0.5), "blue")]
GIB_MOVES = moves(1.0, chain=("scale", [1, 0.44, 1], [1, 1, 1]), winch=("rotation", [720, 0, 0], [0, 0, 0]))

# The Last Likeness: a black curtain over each end of the gallery, hung from its own block, looped up until closing; and the masks.
CURTAIN_BONES = {"body": (None, (0, 0, 0)), "cloth": ("body", (0, 1, 0))}
CURTAIN_BOXES = [("body", "rod", (-42, 1, -1), (84, 2, 2), "brass"), ("body", "tie_l", (-40, -40, -1.6), (5, 2, 4), "brass"), ("body", "tie_r", (35, -40, -1.6), (5, 2, 4), "brass"),
                 ("body", "drape_l", (-40, -64, -1), (4, 65, 2.6), "crape"), ("body", "drape_r", (36, -64, -1), (4, 65, 2.6), "crape")] + cloth("cloth", "fold", -40, 40, -64, 1, -0.8, "crape", "crape_light")
CURTAIN_MOVES = moves(0.9, cloth=("scale", [1, 1, 1], [1, 0.13, 1]))


def mask(n, cx, cy, w, h, mouth, tilt, paint):
    """A death mask on the wall behind."""
    piv, r, z = (cx, cy, 6), (0, 0, tilt), 4.6
    return [("body", "%s_%d" % (part, n), (cx + x, cy + y, z + dz), size, col, r, piv) for part, x, y, dz, size, col in (
        ("face", -w / 2, -h / 2, 0, (w, h, 3.4), paint), ("chin", -w / 2 + 1.5, -h / 2 - 1.5, 0.4, (w - 3, 1.5, 3), paint), ("brow", -w / 2 + 0.6, h / 2 - 3.2, -0.7, (w - 1.2, 1.2, 0.8), paint),
        ("nose", -0.8, -1.2, -1.2, (1.6, 3, 1.4), paint), ("eye_a", -w / 2 + 1.4, 0.2, -0.3, (1.9, 1.5, 0.6), "ink"), ("eye_b", w / 2 - 3.3, 0.2, -0.3, (1.9, 1.5, 0.6), "ink"),
        ("mouth", -mouth[0] / 2, -h / 2 + 1, -0.3, (mouth[0], mouth[1], 0.6), "ink"))]


MASK_BOXES = mask(0, -3.4, 9.6, 7.4, 9.4, (2, 2.4), 5, "linen") + mask(1, 4.4, 4.4, 6.6, 8.4, (3.6, 0.9), -7, "bone")

# The Coffin Forge (block at f -2): four more coffins stood up in a half ring with his in the middle; their lids shut, and one is empty.
RING_BONES, RING_BOXES, _l = {"body": (None, (0, 0, 0))}, [], {}


def coffin(n, cx, cz, turn, hinge, empty):
    a, bone = math.radians(turn), "lid%d" % n
    piv, r = (cx, 0, cz), (0, turn, 0)

    def at(x, z):
        return (cx + x * math.cos(a) + z * math.sin(a), 0, cz - x * math.sin(a) + z * math.cos(a))
    RING_BONES[bone] = ("body", at(9 * hinge, -5))

    def box(b, name, x, y, z, size, col):
        RING_BOXES.append((b, "%s_%d" % (name, n), (cx + x, y, cz + z), size, col, r, piv))
    box("body", "back", -8, 1, 4, (16, 36, 1.4), "box_dark")
    for sg in (-1, 1):
        box("body", "side%d" % sg, 8 * sg - 0.7, 0, -5, (1.4, 30, 10), "box_wood")
        box("body", "neck%d" % sg, 6.4 * sg - 0.7, 30, -5, (1.4, 8, 10), "box_wood")
    box("body", "head", -7, 38, -5, (14, 1.4, 10), "box_wood")
    box("body", "foot", -8, 0, -5, (16, 1.4, 10), "box_wood")
    box("body", "lining", -7.2, 1.4, 3.2, (14.4, 34, 0.9), "satin" if empty else "crape_light")
    if empty:
        box("body", "pillow", -4.5, 27, 1.4, (9, 6, 2), "linen")
        box("body", "plate", -6, 39.6, -4.6, (12, 6, 1), "brass")
        for g in letters("body", "you%d_" % n, "YOU", cx, 45, cz - 5, 0.9, "ink", r, piv):
            RING_BOXES.append(g)
    else:
        box("body", "skull", -3, 27, -2, (6, 6, 6), "bone")
        box("body", "jaw", -2, 25.6, -1.8, (4, 1.4, 4), "bone_dark")
        box("body", "eye_a", -2.2, 29, -2.3, (1.6, 1.8, 0.6), "ink")
        box("body", "eye_b", 0.6, 29, -2.3, (1.6, 1.8, 0.6), "ink")
        box("body", "spine", -0.8, 11, 0.4, (1.6, 15, 1.6), "bone_dark")
        for i in range(4):
            box("body", "rib%d" % i, -4 + i * 0.3, 22 - i * 2.4, -1.4, (8 - i * 0.6, 1.3, 3.4), "bone")
        box("body", "hips", -3, 10, -0.6, (6, 2.4, 3), "bone")
        for sg in (-1, 1):
            box("body", "leg%d" % sg, 2 * sg - 0.8, 1.4, 0, (1.6, 9, 1.6), "bone")
        box("body", "hands", -3.6, 17.4, -2.6, (7.2, 1.5, 1.5), "bone_dark")
    box(bone, "lid_low", -9, 0.6, -6.4, (18, 30, 1.4), "box_wood")
    box(bone, "lid_top", -7.4, 30.6, -6.4, (14.8, 9, 1.4), "box_wood")
    box(bone, "cross_up", -0.9, 14, -7, (1.8, 16, 0.8), "brass")
    box(bone, "cross_on", -3.6, 23.6, -7, (7.2, 1.8, 0.8), "brass")
    _l[bone] = ("rotation", [0, 0, 0], [0, 112 * hinge, 0])


for _n, _c in enumerate(((-26, -33, -24, -1, False), (26, -33, 24, 1, False), (-43, -50, -52, -1, False), (43, -50, 52, 1, True))):
    coffin(_n, *_c)
RING_MOVES = moves(0.7, **_l)

# The Embalmer's (block at f -3): sheets on all four sides of the pavilion, looped up under its roof until closing, and jars on chains.
SHEETS_BONES = {"body": (None, (0, 0, 0)), "cloth": ("body", (0, 64, 0))}
SHEETS_BOXES = cloth("cloth", "front", -40, 40, 1, 64, -80, "linen", "linen_dark") + cloth("cloth", "rear", -40, 40, 1, 64, -1, "linen", "linen_dark") + \
    cloth("cloth", "side_l", -72, -8, 1, 64, -48, "linen", "linen_dark", side=True) + cloth("cloth", "side_r", -72, -8, 1, 64, 46, "linen", "linen_dark", side=True)
for _i, (_x, _y, _z, _in) in enumerate(((-34, 36, -62, "eye"), (-24, 44, -70, "hand"), (33, 38, -66, "eye"), (23, 46, -72, "heart"), (-36, 42, -30, "heart"), (36, 40, -34, "hand"))):
    SHEETS_BOXES += [("body", "jar_line%d" % _i, (_x - 0.4, _y + 10, _z - 0.4), (0.8, 54 - _y, 0.8), "iron"), ("body", "jar%d" % _i, (_x - 3.5, _y, _z - 3.5), (7, 8, 7), "jar_glow"), ("body", "jar_lid%d" % _i, (_x - 3, _y + 8, _z - 3), (6, 1.8, 6), "brass"),
                     ("body", "jar_foot%d" % _i, (_x - 3.8, _y - 0.8, _z - 3.8), (7.6, 1.2, 7.6), "brass")]
    if _in == "eye":
        SHEETS_BOXES += [("body", "ball%d" % _i, (_x - 2, _y + 2, _z - 3.9), (4, 4, 7.8), "lily"), ("body", "iris%d" % _i, (_x - 0.9, _y + 3, _z - 4.1), (1.8, 1.8, 8.2), "blue")]
    elif _in == "heart":
        SHEETS_BOXES += [("body", "heart%d" % _i, (_x - 2, _y + 2.6, _z - 3.9), (4, 2.8, 7.8), "satin"), ("body", "heart_low%d" % _i, (_x - 1, _y + 1.4, _z - 3.8), (2, 1.4, 7.6), "satin")]
    else:
        SHEETS_BOXES += [("body", "palm%d" % _i, (_x - 1.6, _y + 1, _z - 3.8), (3.2, 2.6, 7.6), "skin_c")] + [("body", "finger%d_%d" % (_i, _n), (_x - 1.6 + _n * 1.2, _y + 3.6, _z - 3.8), (0.8, 2 + _n % 2, 7.6), "skin_c") for _n in range(3)]
SHEETS_MOVES = moves(1.0, cloth=("scale", [1, 1, 1], [1, 0.12, 1]))

# The Grave Robber's (block on the back edge of the dig, f -2, y 1): the boards that go over his corner of it.
DIG_BONES = {"body": (None, (0, 0, 0)), "boards": ("body", (0, 0, -24))}
DIG_BOXES = [("boards", "board%d" % _i, (-27 + (_i * 7) % 5, 0.4 + 0.2 * (_i % 2), -41.5 + _i * 6.7), (52 + (_i * 3) % 4, 2, 6.3), "box_wood" if _i % 2 else "wood") for _i in range(5)] + [
    ("boards", "batten_a", (-19, 2.4, -41), (4, 1.4, 32.5), "box_dark"), ("boards", "batten_b", (15, 2.4, -41), (4, 1.4, 32.5), "box_dark"),
    ("body", "spade_shaft", (33, 4, 2), (1.6, 26, 1.6), "wood", (0, 0, -9), (34, 0, 3)), ("body", "spade_grip", (30.8, 29.4, 2), (6, 1.6, 1.6), "wood", (0, 0, -9), (34, 0, 3)), ("body", "spade_blade", (31, -2, 2.2), (6, 8, 1.2), "steel", (0, 0, -9), (34, 0, 3))]
DIG_MOVES = moves(1.0, boards=("position", [0, 0, 0], [0, 0, 32]))

# Mourner's Rest (block at f -3): her veil across the back of the lychgate, and the rest of it, drawn across the front at closing.
VEIL_BONES = {"body": (None, (0, 0, 0)), "left": ("body", (-31, 0, -72)), "right": ("body", (31, 0, -72))}
VEIL_BOXES = [("body", "rail", (-32, 46, -73), (64, 1.6, 1.6), "brass"), ("body", "rail_back", (-32, 46, -13), (64, 1.6, 1.6), "brass")] + cloth("body", "back", -31, 31, 5, 46, -13, "crape", "crape_light", 7.75) + \
    cloth("left", "fold_l", -31, 0, 2, 46, -73, "crape", "crape_light", 7.75) + cloth("right", "fold_r", 0, 31, 2, 46, -73, "crape", "crape_light", 7.75)
VEIL_MOVES = moves(1.2, left=("scale", [1, 1, 1], [0.14, 1, 1.6]), right=("scale", [1, 1, 1], [0.14, 1, 1.6]))

# ------------------------------------------------------------------ the Crypt's shops (0.184.0)
PAINTS.update({
    "tallow": (226, 212, 176), "gilt": (232, 184, 62), "gilt_dark": (176, 126, 36), "saint_blue": (38, 62, 122), "root": (112, 88, 62), "root_dark": (80, 62, 46), "root_pale": (150, 126, 94),
    "cap": (146, 100, 66), "cap_light": (186, 146, 104), "corpse": (96, 196, 236), "sinew": (206, 178, 140), "eye": (250, 238, 140), "sand": (196, 166, 116), "sand_dark": (152, 122, 82),
    "jar_a": (240, 84, 62), "jar_b": (244, 178, 58), "jar_c": (110, 220, 106), "jar_d": (86, 170, 246), "jar_e": (190, 106, 240),
    "clay_a": (92, 46, 40), "clay_b": (98, 76, 44), "clay_c": (54, 78, 52), "clay_d": (46, 62, 86), "clay_e": (72, 50, 88),
})
GLOW |= {"corpse", "eye", "jar_a", "jar_b", "jar_c", "jar_d", "jar_e"}


def staged(length, **bones):
    """Like moves(), each bone in its own part of the closing: name=(channel, shut, open, from, to). Opening runs it backwards."""
    o, s = {}, {}
    for b, (ch, a, z, t0, t1) in bones.items():
        s[b] = {ch: {k: v for k, v in sorted({0.0: z, t0: z, t1: a, length: a}.items())}}
        o[b] = {ch: {k: v for k, v in sorted({0.0: a, round(length - t1, 3): a, round(length - t0, 3): z, length: z}.items())}}
    return {"open": {"loop": False, "hold": True, "length": length, "bones": o}, "shut": {"loop": False, "hold": True, "length": length, "bones": s}}


def taper(name, x, y, z, h, flames="flames"):
    """A tallow candle, burning yellow."""
    return [("body", name, (x - 1.4, y, z - 1.4), (2.8, h, 2.8), "tallow"), (flames, name + "_flame", (x - 0.9, y + h + 0.4, z - 0.9), (1.8, 3.2, 1.8), "fire")]


# The Funeral Oven (block at f -2): burial niches across the back, a loaf baking in each; and the tomb he kneads on.
NICHE_BONES = {"body": (None, (0, 0, 0)), "glow": ("body", (0, 40, 7))}
NICHE_BOXES = [("body", "plinth", (-58, 0, -9), (116, 10, 17), "stone"), ("body", "back", (-56, 10, 6), (112, 68, 2), "soot"), ("body", "cap", (-58, 74, -9), (116, 5, 17), "stone_light"),
               ("body", "crown_a", (-46, 79, -7), (92, 6, 15), "stone"), ("body", "crown_b", (-26, 85, -6), (52, 6, 14), "stone_light"),
               ("body", "tomb", (-37, 0, -55), (74, 12, 14), "stone"), ("body", "lid", (-40, 12, -57), (80, 4, 18), "stone_light"), ("body", "tomb_foot", (-39, 0, -56.5), (78, 3, 17), "stone_light")]
for _i in range(6):
    NICHE_BOXES.append(("body", "post%d" % _i, (-56 + _i * 21.2, 10, -8), (6, 64, 14), "stone_light" if _i % 2 else "stone"))
for _r in range(3):
    if _r:
        NICHE_BOXES.append(("body", "shelf%d" % _r, (-56, 10 + _r * 21.5, -8.6), (112, 4, 15), "stone"))
    for _i in range(5):
        _x, _y, _n = -50 + _i * 21.2, 10 + _r * 21.5 + (4 if _r else 0), "%d_%d" % (_r, _i)
        _h = 17.5 if _r else 21.5
        NICHE_BOXES += [("body", "spring_l" + _n, (_x, _y + _h - 4, -7.4), (4, 4, 13), "stone"), ("body", "spring_r" + _n, (_x + 11.2, _y + _h - 4, -7.4), (4, 4, 13), "stone"),
                        ("glow", "coals" + _n, (_x, _y, -4), (15.2, 1.4, 9.6), "ember"), ("glow", "heat" + _n, (_x, _y + 1.4, 5.2), (15.2, 7, 0.8), "fire")]
        if (_r, _i) == (1, 4):                          # one of them has not been cleared out
            NICHE_BOXES += [("body", "skull", (_x + 3.6, _y + 3, -5), (8, 6, 7), "bone"), ("body", "skull_jaw", (_x + 4.6, _y + 1.4, -4.4), (6, 1.8, 5), "bone_dark"),
                            ("body", "socket_l", (_x + 4.6, _y + 4.4, -5.3), (2, 2, 0.6), "dark"), ("body", "socket_r", (_x + 8.6, _y + 4.4, -5.3), (2, 2, 0.6), "dark")]
        else:
            _w = 10 + (_i + _r) % 2 * 2
            NICHE_BOXES += [("body", "loaf" + _n, (_x + 7.6 - _w / 2, _y + 1.4, -5), (_w, 5, 7), "bread"), ("body", "top" + _n, (_x + 8.6 - _w / 2, _y + 6.4, -4.2), (_w - 2, 1.6, 5.4), "bread"),
                            ("body", "score" + _n, (_x + 7, _y + 7.7, -4.4), (1.2, 0.6, 5.8), "crust_dark")]
for _i, _x in enumerate((-27, 0, 27)):
    NICHE_BOXES += [("body", "cross_v%d" % _i, (_x - 1.2, 3, -55.8), (2.4, 8, 1), "slate"), ("body", "cross_h%d" % _i, (_x - 3.4, 7, -55.8), (6.8, 2, 1), "slate")]
NICHE_MOVES = moves(1.6, glow=("scale", [0.001, 0.001, 0.001], [1, 1, 1]))

# The Root Cellar (block at f -2): shelves of mushrooms, and an arch of roots at f 2 that swings together at closing.
ROOT_BONES = {"body": (None, (0, 0, 0))}
ROOT_BOXES, _l = [], {}
for _n, (_s, _x, _z, _shut, _open, _w) in enumerate(((1, 38, -64, -34, 2, 6), (-1, 38, -61, -31, 3, 6), (1, 27, -67, -13, 8, 5), (-1, 27, -66, -20, 8, 5), (1, 15, -61, -21, 15, 4), (-1, 15, -63, -10, 15, 4))):
    _b, _p = "root%d" % _n, "root_dark" if _n % 2 else "root"
    ROOT_BONES[_b] = ("body", (_s * _x, 92, _z))
    for _i in range(4):                                 # knuckled, and thinner as it goes down
        _t = _w - _i * 0.9
        ROOT_BOXES.append((_b, "%s_%d" % (_b, _i), (_s * _x - _t / 2 + (_i % 2 * 1.6 - 0.8), 92 - (_i + 1) * 22.4, _z - _t / 2), (_t, 23, _t), _p))
        for _k in (-1, 1):
            ROOT_BOXES.append((_b, "%s_hair%d%d" % (_b, _i, _k), (_s * _x - 0.6, 92 - _i * 22.4 - 17, _z - 0.6), (1.2, 10, 1.2), "root_pale", (0, 0, _k * 38), (_s * _x, 92 - _i * 22.4 - 7, _z)))
    _l[_b] = ("rotation", [0, 0, _s * _shut], [0, 0, _s * _open])
for _s in (-1, 1):
    for _i in range(3):                                 # what the arch grows out of
        ROOT_BOXES.append(("body", "foot%d_%d" % (_s, _i), (_s * (44 + _i * 6) - 4, 0, -70 + _i * 4), (8, 92 - _i * 16, 8), "root_dark" if _i % 2 else "root", (0, 0, _s * (3 - _i * 3)), (_s * (44 + _i * 6), 0, -64)))
    for _i, _y in enumerate((13, 33, 53)):              # the shelves
        ROOT_BOXES.append(("body", "shelf%d_%d" % (_s, _i), (58 if _s > 0 else -72, _y, -40), (14, 2, 44), "box_wood"))
        for _k in range(4):
            _x, _z, _c, _h = _s * (62 + (_k * 5 + _i * 3) % 6), -34 + _k * 10.5, (_k + _i) % 3, 4 + (_k * 3 + _i) % 4
            ROOT_BOXES += [("body", "stalk%d_%d_%d" % (_s, _i, _k), (_x - 1, _y + 2, _z - 1), (2, _h, 2), "bone"),
                           ("body", "cap%d_%d_%d" % (_s, _i, _k), (_x - 3.4, _y + 2 + _h, _z - 3.4), (6.8, 2.6, 6.8), ("corpse", "cap", "cap_light")[_c]),
                           ("body", "crown%d_%d_%d" % (_s, _i, _k), (_x - 2.2, _y + 4.6 + _h, _z - 2.2), (4.4, 1.4, 4.4), ("corpse", "cap", "cap_light")[_c])]
    for _z in (-39, 2):
        ROOT_BOXES.append(("body", "stile%d_%d" % (_s, _z), (_s * 65 - 1.5, 0, _z - 1), (3, 58, 2), "box_dark"))
for _i in range(26):                                    # down through the roof
    _x, _z, _h = (_i * 37) % 118 - 59, (_i * 23) % 74 - 70, 5 + (_i * 7) % 15
    ROOT_BOXES.append(("body", "hang%d" % _i, (_x, 95.8 - _h, _z), (1.8, _h, 1.8), ("root", "root_dark", "root_pale")[_i % 3], (0, 0, (_i * 13) % 30 - 15), (_x, 95.8, _z)))
for _i in range(7):
    ROOT_BOXES.append(("body", "beam%d" % _i, (-58, 91 + _i % 2, -68 + _i * 10.5), (116, 4, 4 + _i % 2 * 2), "root_dark" if _i % 2 else "root", (0, (_i * 5) % 12 - 6, 0), (0, 92, -66 + _i * 11)))
ROOT_MOVES = moves(1.8, **_l)

# The Unfinished Wall (block over the counter, f 1, y 2): what closes up round his own piece of wall, and the last bricks.
LAST_BONES, LAST_BOXES, _l = {"body": (None, (0, 0, 0))}, [], {}
for _s in (-1, 1):
    for _i in range(12):
        LAST_BOXES.append(("body", "tooth%d_%d" % (_s, _i), ((17 if _s > 0 else -24.2), -32 + _i * 4, 13 - (_i * 5 % 3) * 0.5), (7.2, 3.7, 6), "bricks" if _i % 5 == 2 else ("slate", "stone_light", "slate")[_i % 3]))
for _i in range(5):
    LAST_BOXES.append(("body", "lintel%d" % _i, (-24 + _i * 9.6, 12, 13 - _i % 2 * 0.5), (9.3, 4.2, 6), "bricks" if _i == 3 else "slate" if _i % 2 else "stone_light"))
for _i, (_x, _y, _w, _h) in enumerate(((-6.4, -8, 6.2, 2.6), (0.2, -8, 6.2, 2.6), (-6.4, -5.2, 3, 2.6), (-3.1, -5.2, 6.2, 2.6), (3.4, -5.2, 3, 2.6), (-6.4, 0.9, 6.2, 3.1), (0.2, 0.9, 6.2, 3.1))):
    _b, _px, _py, _pz = "brick%d" % _i, 16.5, -16 + _i % 4 * 2.7, -5 + _i // 4 * 5
    LAST_BONES[_b] = ("body", (_x, _y, 11))
    LAST_BOXES.append((_b, _b, (_x, _y, 11.2), (_w, _h, 2.4), "bricks" if _i % 3 != 1 else "stone_light"))
    _l[_b] = ("position", [0, 0, 0], [_px - _x, _py - _y, _pz - 11.2], 0.15 + _i * 0.32, 0.6 + _i * 0.32)
LAST_BOXES += [("body", "board", (14, -16.6, -7), (11, 0.6, 10), "box_wood")]
LAST_MOVES = staged(3.0, **_l)

# The Bone Bow (block at f -2): a ribcage as big as the room, its backbone a bow, strung from end to end; a candle on every rib.
RIB_BONES = {"body": (None, (0, 0, 0)), "flames": ("body", (0, 50, -40)), "string_f": ("body", (0, 82, -86)), "string_b": ("body", (0, 82, 4))}
RIB_BOXES = [("string_f", "string_f", (-0.8, 81.2, -86), (1.6, 1.6, 47.5), "sinew"), ("string_b", "string_b", (-0.8, 81.2, -43.5), (1.6, 1.6, 47.5), "sinew"),
             ("body", "nock_f", (-2.4, 79, -88.5), (4.8, 14, 3.6), "bone_dark"), ("body", "nock_b", (-2.4, 79, 3), (4.8, 14, 3.6), "bone_dark")]
for _i in range(12):
    RIB_BOXES += [("body", "vert%d" % _i, (-4.5, 87.5, -87.5 + _i * 7.9), (9, 7, 6.6), "bone" if _i % 2 else "bone_dark"), ("body", "spur%d" % _i, (-1.2, 84.6, -86 + _i * 7.9), (2.4, 3.4, 3.6), "bone")]
_rib = ((4, 91), (32, 88), (54, 75), (64, 52), (63, 28), (53, 10), (42, 2))
for _i in range(6):
    _z = -_i * 16
    for _s in (-1, 1):
        for _k in range(6):
            (_x0, _y0), (_x1, _y1) = _rib[_k], _rib[_k + 1]
            _len, _a = math.hypot(_x1 - _x0, _y1 - _y0), math.degrees(math.atan2(_y1 - _y0, _s * (_x1 - _x0)))
            _t = 5.4 - _k * 0.45
            RIB_BOXES.append(("body", "rib%d_%d_%d" % (_i, _s, _k), (_s * _x0 - 0.8, _y0 - _t / 2, _z - 2), (_len + 1.6, _t, 4), "bone_dark" if (_i + _k) % 3 == 0 else "bone", (0, 0, _a), (_s * _x0, _y0, _z)))
        RIB_BOXES += [("body", "stand%d_%d" % (_i, _s), (_s * 58 - 4, 49, _z - 3), (8, 1.6, 6), "bone_dark")] + taper("taper%d_%d" % (_i, _s), _s * 57, 50.6, _z, 4 + (_i * 2 + (_s > 0)) % 3 * 2)
RIB_MOVES = staged(0.7, flames=("scale", [0.02, 0.02, 0.02], [1, 1, 1], 0.3, 0.6), string_f=("rotation", [0, 0, 0], [19, 0, 0], 0.0, 0.12), string_b=("rotation", [0, 0, 0], [-19, 0, 0], 0.0, 0.12))

# The Gilded Saint (block at f -2): her shrine round her, gold all over, and its two painted doors.
SHRINE_BONES = {"body": (None, (0, 0, 0)), "left": ("body", (-29, 0, -58)), "right": ("body", (29, 0, -58))}
SHRINE_BOXES = [("body", "back", (-31, 0, -14), (62, 66, 3), "saint_blue"), ("body", "roof", (-34, 64, -58), (68, 4, 48), "gilt_dark"), ("body", "lintel", (-36, 62, -60), (72, 7, 5), "gilt"),
                ("body", "gable_a", (-28, 69, -59), (56, 6, 4), "gilt_dark"), ("body", "gable_b", (-20, 75, -59), (40, 6, 4), "gilt"), ("body", "gable_c", (-11, 81, -59), (22, 5, 4), "gilt_dark"),
                ("body", "cross_v", (-1.4, 84, -58.4), (2.8, 11, 2.8), "gilt"), ("body", "cross_h", (-4.4, 89, -58.4), (8.8, 2.8, 2.8), "gilt"), ("body", "jewel", (-3, 74, -60), (6, 6, 1.6), "red"),
                ("body", "altar", (-28, 0, -55), (56, 13, 14), "gilt_dark"), ("body", "altar_top", (-28.5, 13, -56), (57, 3, 16), "gilt"), ("body", "altar_cloth", (-9, 2, -56.4), (18, 14.3, 1), "maroon")]
for _s in (-1, 1):
    SHRINE_BOXES += [("body", "side%d" % _s, (_s * 31 - 2, 0, -57), (4, 64, 46), "gilt_dark"), ("body", "column%d" % _s, (_s * 33 - 3, 0, -61), (6, 62, 6), "gilt"), ("body", "base%d" % _s, (_s * 33 - 4, 0, -62), (8, 5, 8), "gilt_dark"),
                     ("body", "finial%d" % _s, (_s * 33 - 2, 69, -60), (4, 9, 4), "gilt")]
    _b, _x = ("left", -29) if _s < 0 else ("right", 0)
    _c = _x + 14.5
    SHRINE_BOXES += [(_b, _b + "_leaf", (_x, 1, -59.4), (29, 60, 2.4), "gilt")]
    for _f, _z in (("out", -60), ("in", -57.4)):        # the same saint outside and in: robe, face, a disc behind it
        SHRINE_BOXES += [(_b, _b + _f + "_field", (_x + 3, 5, _z), (23, 52, 1), "saint_blue")]
        _q = _z - 0.5 if _f == "out" else _z + 0.5
        SHRINE_BOXES += [(_b, _b + _f + "_disc_a", (_c - 7, 36, _q), (14, 12, 1), "gilt"), (_b, _b + _f + "_disc_b", (_c - 5, 34, _q), (10, 16, 1), "gilt")]
        _q = _q - 0.4 if _f == "out" else _q + 0.4
        SHRINE_BOXES += [(_b, _b + _f + "_robe", (_c - 6, 8, _q), (12, 20, 1), "maroon" if _s < 0 else "white"), (_b, _b + _f + "_chest", (_c - 4.5, 28, _q), (9, 8, 1), "maroon" if _s < 0 else "white"),
                         (_b, _b + _f + "_face", (_c - 3, 37, _q), (6, 8, 1), "dark"), (_b, _b + _f + "_hem", (_c - 6, 8, _q - 0.2), (12, 1.6, 1.4), "gilt")]
    SHRINE_BOXES.append((_b, _b + "_ring", ((-3.4 if _s < 0 else 1.4), 28, -61), (2, 4, 1.4), "brass"))
SHRINE_MOVES = moves(1.5, left=("rotation", [0, 0, 0], [0, 118, 0]), right=("rotation", [0, 0, 0], [0, -118, 0]))

# The Five Jars (block at f -2): five plinths in a half ring behind her, a jar lit up on each; they go out one at a time.
JAR_BONES, JAR_BOXES, _l = {"body": (None, (0, 0, 0))}, [], {}
for _i, (_x, _z, _h) in enumerate(((-51, -34, 17), (-34, -2, 31), (0, 0, 46), (34, -2, 31), (51, -34, 17))):
    _c, _b = "abcde"[_i], "light%d" % _i
    JAR_BONES[_b] = ("body", (_x, _h + 8, _z))
    JAR_BOXES += [("body", "foot%d" % _i, (_x - 8, 0, _z - 8), (16, 4, 16), "sand_dark"), ("body", "plinth%d" % _i, (_x - 6.5, 4, _z - 6.5), (13, _h - 7, 13), "sand"), ("body", "slab%d" % _i, (_x - 8, _h - 3, _z - 8), (16, 3, 16), "sand_dark"),
                  ("body", "glyph_a%d" % _i, (_x - 3, _h * 0.5, _z - 7), (6, 1.6, 1), "clay_" + _c), ("body", "glyph_b%d" % _i, (_x - 1, _h * 0.5 - 4, _z - 7), (2, 9, 1), "clay_" + _c),
                  ("body", "jar%d" % _i, (_x - 6, _h + 1.5, _z - 6), (12, 13, 12), "clay_" + _c), ("body", "jar_foot%d" % _i, (_x - 4.5, _h, _z - 4.5), (9, 1.5, 9), "clay_" + _c), ("body", "neck%d" % _i, (_x - 5, _h + 14.5, _z - 5), (10, 2, 10), "brass"),
                  ("body", "head%d" % _i, (_x - 4, _h + 16.5, _z - 4), (8, 7, 8), "sand"), ("body", "ear_l%d" % _i, (_x - 5, _h + 21, _z - 1), (2, 5 if _i % 2 else 2, 2), "sand_dark"), ("body", "ear_r%d" % _i, (_x + 3, _h + 21, _z - 1), (2, 5 if _i % 2 else 2, 2), "sand_dark"),
                  ("body", "eye_l%d" % _i, (_x - 2.8, _h + 19.6, _z - 4.4), (1.8, 1.4, 0.8), "dark"), ("body", "eye_r%d" % _i, (_x + 1, _h + 19.6, _z - 4.4), (1.8, 1.4, 0.8), "dark"),
                  (_b, "lit%d" % _i, (_x - 6.4, _h + 2.5, _z - 6.4), (12.8, 10.5, 12.8), "jar_" + _c), ("body", "strap_a%d" % _i, (_x - 6.8, _h + 7, _z - 6.8), (13.6, 1.4, 13.6), "brass")]
    _l[_b] = ("scale", [0.02, 0.02, 0.02], [1, 1, 1], 0.1 + _i * 0.55, 0.3 + _i * 0.55)
JAR_MOVES = staged(2.8, **_l)

# The Chattering Wall (block at f -2): skulls from floor to roof on either side of the shopkeeper's twelve, and above them; every eye goes out at once.
SKULL_BONES = {"body": (None, (0, 0, 0)), "eyes": ("body", (0, 48, -30)), "chat_a": ("body", (0, 0, 0)), "chat_b": ("body", (0, 0, 0)), "chat_c": ("body", (0, 0, 0))}
SKULL_BOXES = [("body", "backing", (-72, 0, -27), (144, 96, 3), "dark")]
_n = 0
for _r in range(10):
    for _k in range(-7, 7):
        _x, _y = _k * 9.6 + 4.8, max(1.8, -0.5 + _r * 10)
        if abs(_x) < 20 and _y < 49:                    # his own
            continue
        _n += 1
        _j, _t = (_n * 7) % 5 * 0.4 - 0.8, (0, (_n * 11) % 17 - 8, (_n * 5) % 9 - 4)
        _p, _at = ("bone", "bone", "bone_dark")[_n % 3], (_x, _y + 3, -31)
        _b = {3: "chat_a", 11: "chat_b", 17: "chat_c"}.get(_n % 23, "body")
        SKULL_BOXES += [("body", "skull%d" % _n, (_x - 4, _y + 0.2, -34 + _j), (8, 6, 7), _p, _t, _at), (_b, "jaw%d" % _n, (_x - 2.9, _y - 1.7, -33.4 + _j), (5.8, 2, 5), "bone_dark" if _p == "bone" else "bone", _t, _at),
                        ("body", "socket_l%d" % _n, (_x - 3, _y + 2, -34.3 + _j), (2.2, 2, 0.6), "dark", _t, _at), ("body", "socket_r%d" % _n, (_x + 0.8, _y + 2, -34.3 + _j), (2.2, 2, 0.6), "dark", _t, _at),
                        ("eyes", "eye_l%d" % _n, (_x - 2.4, _y + 2.5, -34.6 + _j), (1, 1, 0.6), "eye", _t, _at), ("eyes", "eye_r%d" % _n, (_x + 1.4, _y + 2.5, -34.6 + _j), (1, 1, 0.6), "eye", _t, _at)]


def _chatter(at):
    """A word or two, and quiet again."""
    t = {0.0: [0, 0, 0], at: [0, 0, 0], 6.0: [0, 0, 0]}
    for i in range(1, 9):
        t[round(at + i * 0.12, 2)] = [0, -1.5 if i % 2 else 0, 0]
    return {"position": dict(sorted(t.items()))}


SKULL_MOVES = {
    "open": {"loop": True, "length": 6.0, "bones": {"eyes": {"scale": {0.0: [1, 1, 1], 6.0: [1, 1, 1]}}, "chat_a": _chatter(0.4), "chat_b": _chatter(1.7), "chat_c": _chatter(3.9)}},
    "shut": {"loop": False, "hold": True, "length": 0.1, "bones": dict({b: {"position": {0.0: [0, 0, 0], 0.1: [0, 0, 0]}} for b in ("chat_a", "chat_b", "chat_c")}, eyes={"scale": {0.0: [1, 1, 1], 0.1: [0.001, 0.001, 0.001]}})},
}


# ------------------------------------------------------------------ the destinations' keepers
PAINTS.update({"livery": (44, 74, 60), "livery_trim": (112, 128, 92), "stable": (104, 74, 46), "stable_dark": (64, 44, 30), "canvas": (188, 164, 116), "canvas_dark": (142, 118, 78),
               "boot_black": (30, 27, 30), "boot_tan": (134, 82, 44), "boot_plum": (92, 38, 62), "coat_a": (70, 76, 96), "coat_b": (112, 58, 40), "coat_c": (104, 88, 118), "tack": (92, 52, 30), "loaf": (198, 136, 66)})

# The Livery (block at f -1; the front of it is z -40): the Coachman's own opening in the middle and two loose boxes either
# side, a lower door on each and an upper one hinged along its top. Three of the boxes are taken, by the last coach's passengers:
# boots under the door, a nosebag where the face would be, a hat on top. The fourth is empty, and swept. (+x is on the left, seen from in front.)
LIVERY_BONES = {"body": (None, (0, 0, 0)), "top_mid": ("body", (0, 46, -39))}
LIVERY_BOXES = [
    ("body", "header", (-88, 45, -40), (176, 3, 4), "stable_dark"),
    ("body", "coach_low", (-24, 1, -39.6), (48, 16, 1.6), "livery"), ("body", "coach_rail", (-24, 16, -40.2), (48, 2.4, 3), "livery_trim"), ("body", "coach_foot", (-24, 1, -40), (48, 2.4, 0.6), "livery_trim"),
    ("top_mid", "leaf", (-23.6, 19, -39.4), (47.2, 26.6, 1.6), "livery"), ("top_mid", "rim_low", (-23.6, 19, -40), (47.2, 2.6, 0.7), "livery_trim"), ("top_mid", "rim_top", (-23.6, 43, -40), (47.2, 2.6, 0.7), "livery_trim"),
    ("top_mid", "strap_a", (-16, 19, -40.4), (3, 26, 0.7), "iron"), ("top_mid", "strap_b", (13, 19, -40.4), (3, 26, 0.7), "iron"),
    ("top_mid", "strap_c", (-16, 19, -37.9), (3, 26, 0.7), "iron"), ("top_mid", "strap_d", (13, 19, -37.9), (3, 26, 0.7), "iron"),
]
for _s in (-1, 1):                                      # posts, the partitions beside him, and the ends of the row
    for _n, (_x, _w) in enumerate(((26, 4), (56, 4), (86, 4))):
        LIVERY_BOXES.append(("body", "post%d_%d" % (_n, _s > 0), (_s * _x - _w / 2, 0, -40.6), (_w, 45, 4.6), "stable_dark"))
        LIVERY_BOXES.append(("body", "wall%d_%d" % (_n, _s > 0), (_s * _x - 1.2, 0, -36), (2.4, 48, 44), "stable"))
# A horseshoe over the middle, as big as a cartwheel, points up.
for _i in range(9):
    _a = 180 + (_i - 4) * 32
    LIVERY_BOXES.append(("body", "shoe%d" % _i, (-2.6, 67.5, -40), (5.2, 5, 2.4), "steel" if _i % 2 else "iron", (0, 0, _a), (0, 61, -39)))
# What is for sale, or hung up: loaves on a string and a bridle inside his posts, stirrups out on one, and a coil of rope further along.
LIVERY_BOXES += [("body", "string", (19.7, 22, -37), (0.6, 23, 0.6), "canvas_dark")] + [("body", "loaf%d" % _i, (16.6, 23 + _i * 6, -39), (6.8, 4.4, 4.6), "loaf", (0, 0, 8 - 9 * _i), (20, 25 + _i * 6, -37)) for _i in range(3)]
LIVERY_BOXES += [("body", "strap%d" % _i, (_x, 26, -37), (1.4, 19, 1.4), "tack") for _i, _x in enumerate((-22.6, -17.4))] + [
    ("body", "brow", (-22.6, 38, -37.4), (6.6, 1.8, 1.8), "tack"), ("body", "nose", (-22.6, 30, -37.4), (6.6, 1.8, 1.8), "tack"), ("body", "bit", (-23.4, 25.4, -37.6), (8.2, 1.4, 1.4), "steel"),
    ("body", "ring_a", (-24, 24, -37.8), (2.4, 4, 1.8), "brass"), ("body", "ring_b", (-16.8, 24, -37.8), (2.4, 4, 1.8), "brass")]
for _i in range(8):
    LIVERY_BOXES.append(("body", "rope%d" % _i, (54.4, 35.4, -42), (3.2, 1.6, 1.6), "canvas", (0, 0, _i * 45), (56, 32, -41)))
LIVERY_BOXES += [("body", "peg", (55.2, 35, -42.4), (1.6, 1.6, 2), "iron")]
for _i, _x in enumerate((-28.6, -26)):
    LIVERY_BOXES += [("body", "leather%d" % _i, (_x + 0.8, 27, -41.6), (1, 11, 0.8), "tack"), ("body", "iron_a%d" % _i, (_x, 23, -41.8), (0.7, 4, 1), "steel"), ("body", "iron_b%d" % _i, (_x + 1.9, 23, -41.8), (0.7, 4, 1), "steel"),
                     ("body", "tread%d" % _i, (_x, 22.4, -42), (2.6, 0.8, 1.6), "steel")]


def loose_box(n, x, who):
    """One stand, 26 wide, its middle at x. who: None for the empty one, or (boots, coat, hat, how tall)."""
    top = "top%d" % n
    LIVERY_BONES[top] = ("body", (x, 46, -39))
    out = [("body", "low%d" % n, (x - 13, 7, -39.6), (26, 13, 1.6), "livery"), ("body", "low_rail%d" % n, (x - 13, 18.6, -40.2), (26, 2, 2.4), "livery_trim"), ("body", "low_foot%d" % n, (x - 13, 7, -40), (26, 1.8, 0.6), "livery_trim"),
           ("body", "bolt%d" % n, (x - 12.4, 14.6, -41), (6, 1.6, 1.2), "iron"),
           (top, "leaf%d" % n, (x - 12.8, 21, -39.4), (25.6, 24.6, 1.6), "livery"), (top, "rim_a%d" % n, (x - 12.8, 21, -40), (25.6, 2, 0.7), "livery_trim"), (top, "rim_b%d" % n, (x - 12.8, 43.4, -40), (25.6, 2, 0.7), "livery_trim"),
           (top, "strap_a%d" % n, (x - 9, 21, -40.4), (2.4, 24, 0.7), "iron"), (top, "strap_b%d" % n, (x + 6.6, 21, -40.4), (2.4, 24, 0.7), "iron"),
           (top, "strap_c%d" % n, (x - 9, 21, -37.9), (2.4, 24, 0.7), "iron"), (top, "strap_d%d" % n, (x + 6.6, 21, -37.9), (2.4, 24, 0.7), "iron"),
           ("body", "plate%d" % n, (x - 7, 11, -40.2), (14, 5, 0.7), "brass")]
    if who is None:
        out += [("body", "back%d" % n, (x - 13, 0, 5), (26, 48, 1), "stable"), ("body", "straw%d" % n, (x - 13, 0, -37), (26, 2.4, 42), "straw")]
        for i, (a, b, t) in enumerate(((-8, -30, 25), (3, -24, -40), (-4, -12, 60), (6, -34, 10), (-10, -18, -15))):
            out.append(("body", "wisp%d" % i, (x + a, 2.2, b), (9, 0.8, 0.8), "yellow", (0, t, 0), (x + a + 4, 2.4, b)))
        out += [("body", "hook%d" % n, (x - 0.8, 40, 2.6), (1.6, 1.6, 2.6), "iron"),                              # a nosebag on its hook, clean and flat, waiting
                ("body", "loop_a%d" % n, (x - 4.6, 29, 3.6), (1, 12, 1), "tack", (0, 0, -20), (x, 41, 4)), ("body", "loop_b%d" % n, (x + 3.6, 29, 3.6), (1, 12, 1), "tack", (0, 0, 20), (x, 41, 4)),
                ("body", "bag%d" % n, (x - 6, 17, 2.6), (12, 13, 2.2), "canvas"), ("body", "bag_rim%d" % n, (x - 6.5, 28.6, 2.2), (13, 2, 2.8), "tack")]
        return out
    boot, coat, hat, tall = who
    feet = "feet%d" % n
    LIVERY_BONES[feet] = ("body", (x, 0, -33))
    out += [("body", "gloom%d" % n, (x - 13, 0, -23), (26, 48, 1), "dark"), ("body", "muck%d" % n, (x - 13, 0, -37), (26, 0.6, 14), "canvas_dark")]
    for i, (a, b, w) in enumerate(((0.6, 13.8, 4.6), (-5.4, 13.8, 4.8), (-4, 12, 8))):                                 # a name scratched on the plate
        out.append(("body", "name%d_%d" % (n, i), (x + a, b, -40.5), (w, 0.7, 0.5), "ink"))
    for s in (-1, 1):
        c = x + s * 3.6
        out += [(feet, "boot%d_%d" % (n, s > 0), (c - 2.2, 0, -33), (4.4, 11, 5), boot), (feet, "toe%d_%d" % (n, s > 0), (c - 2.2, 0, -37), (4.4, 3.2, 4.4), boot),
                (feet, "sole%d_%d" % (n, s > 0), (c - 2.4, 0, -37.3), (4.8, 0.8, 9.4), "ink"), (feet, "shine%d_%d" % (n, s > 0), (c - 1.2, 3, -36), (2.4, 0.4, 2), "white")]
    y = tall
    out += [(feet, "coat%d" % n, (x - 8.5, 10, -33), (17, y - 10, 7), coat), (feet, "bag%d" % n, (x - 5, y - 1.5, -36.6), (10, 10, 9), "canvas"), (feet, "bag_end%d" % n, (x - 4, y - 3, -36), (8, 2, 7.6), "canvas_dark"),
            (feet, "bag_rim%d" % n, (x - 5.5, y + 7, -37), (11, 1.8, 10), "tack"), (feet, "buckle%d" % n, (x - 1.4, y + 6.8, -37.5), (2.8, 2.2, 0.8), "brass"),
            (feet, "halter%d" % n, (x + 5, y + 7.4, -36.6), (0.9, 0.9, 16), "canvas_dark", (0, 62, -12), (x + 5, y + 7.8, -36))]
    if hat == "top":
        out += [(feet, "brim%d" % n, (x - 6.5, y + 8.8, -37.6), (13, 1, 11.4), "boot_black"), (feet, "crown%d" % n, (x - 4, y + 9.8, -35.6), (8, 7, 7.6), "boot_black"), (feet, "band%d" % n, (x - 4.3, y + 9.8, -35.9), (8.6, 1.6, 8.2), "maroon")]
    elif hat == "bonnet":
        out += [(feet, "brim%d" % n, (x - 6.4, y + 8.6, -38), (12.8, 1.4, 5), "boot_plum"), (feet, "crown%d" % n, (x - 5.6, y + 8.6, -33.6), (11.2, 5, 7), "boot_plum"), (feet, "side_a%d" % n, (x - 6.4, y + 1, -35), (1.4, 9, 6), "boot_plum"),
                (feet, "side_b%d" % n, (x + 5, y + 1, -35), (1.4, 9, 6), "boot_plum"), (feet, "bow%d" % n, (x - 3, y - 2.4, -37.4), (6, 2.6, 1.2), "white")]
    else:
        out += [(feet, "peak%d" % n, (x - 5, y + 8.6, -39), (10, 1, 4), "coat_b"), (feet, "crown%d" % n, (x - 5.8, y + 8.6, -36), (11.6, 3.2, 9), "coat_b")]
    return out


LIVERY_BOXES += loose_box(0, 71, ("boot_tan", "coat_a", "cap", 27)) + loose_box(1, 41, ("boot_black", "coat_c", "top", 27)) + loose_box(2, -41, None) + loose_box(3, -71, ("boot_plum", "coat_b", "bonnet", 24))


def _drops(order, wait=0.42, fall=0.28):
    """At closing the upper doors drop shut one after another, his last; each passenger steps back just before its own."""
    o, s, end, sounds = {}, {}, 0.3 + wait * (len(order) - 1) + 0.5 + fall + 0.4, {}
    for i, b in enumerate(order):
        t = 0.3 + i * wait + (0.4 if i == len(order) - 1 else 0)
        s[b] = {"rotation": {0.0: [97, 0, 0], round(t, 2): [97, 0, 0], round(t + fall, 2): [0, 0, 0], round(t + fall + 0.09, 2): [5, 0, 0], round(t + fall + 0.17, 2): [0, 0, 0]}}
        sounds[round(t + fall, 2)] = "clap"
        u = 0.1 + (len(order) - 1 - i) * 0.16
        o[b] = {"rotation": {0.0: [0, 0, 0], round(u, 2): [0, 0, 0], round(u + 0.5, 2): [100, 0, 0], round(u + 0.65, 2): [97, 0, 0]}}
        feet = b.replace("top", "feet")
        if feet in LIVERY_BONES:
            s[feet] = {"position": {0.0: [0, 0, 0], round(max(0.02, t - 0.24), 2): [0, 0, 0], round(t, 2): [0, 0, 4]}}
            o[feet] = {"position": {0.0: [0, 0, 4], round(u + 0.5, 2): [0, 0, 4], round(u + 0.8, 2): [0, 0, 0]}}
    return {"open": {"loop": False, "hold": True, "length": 1.6, "bones": o}, "shut": {"loop": False, "hold": True, "length": round(end, 2), "sounds": sounds, "bones": s}}


LIVERY_MOVES = _drops(["top3", "top0", "top2", "top1", "top_mid"])


PAINTS.update({"hide": (206, 194, 172), "hide_dark": (62, 42, 34), "horn": (196, 180, 140), "hoof": (40, 34, 32), "lining": (92, 30, 32), "rib": (214, 202, 170), "muzzle": (176, 126, 112), "joint": (158, 70, 56),
               "stave": (134, 88, 50), "stave_dark": (92, 58, 34), "stave_light": (156, 106, 62), "cork": (190, 150, 100), "ale": (206, 138, 44), "froth": (240, 232, 208), "flush": (206, 112, 92)})

# The Last of the Herd (block at f -1): an ox, still on its feet, with the Drover's stall inside it. Seen from below it is ribs,
# with the joints and a lantern hung from them. The other drovers' hats are on its horns. Its eyes are shut till it kneels.
OX_BONES = {"body": (None, (0, 0, 0)), "trunk": ("body", (0, 50, 20)), "head": ("trunk", (0, 80, -24)), "lids": ("head", (0, 87.6, -48)), "lips": ("head", (0, 69, -56))}
OX_TEETH = [("head", "tooth%d_%d" % (_j, _i), (-7.4 + _i * 2.52, 66 if _j else 63.4, -58.7), (2.1, 2.5 if _j else 2.2, 0.8), "white") for _i in range(6) for _j in (0, 1)]
OX_BOXES = [
    ("trunk", "front", (-31, 66, -24), (62, 28, 2), "hide"), ("trunk", "front_a", (19, 48, -24), (12, 18, 2), "hide"), ("trunk", "front_b", (-31, 48, -24), (12, 18, 2), "hide"), ("trunk", "rump", (-31, 48, 22), (62, 46, 2), "hide"), ("trunk", "back", (-31, 94, -24), (62, 2, 48), "hide"), ("trunk", "back_top", (-25, 96, -23), (50, 2.4, 46), "hide"),
    ("trunk", "hump", (-15, 98, -22), (30, 5, 18), "hide"), ("trunk", "in_front", (-29.6, 66.2, -22), (59.2, 27.6, 0.4), "lining"), ("trunk", "cut_a", (18.4, 48, -23.8), (0.8, 18, 2.2), "lining"), ("trunk", "cut_b", (-19.2, 48, -23.8), (0.8, 18, 2.2), "lining"), ("trunk", "cut_top", (-19, 65.4, -23.8), (38, 0.8, 2.2), "lining"), ("trunk", "in_rump", (-29.6, 48.2, 21.6), (59.2, 45.6, 0.4), "lining"), ("trunk", "in_back", (-29.6, 93.4, -22), (59.2, 0.6, 44), "lining"),
    ("trunk", "spine", (-3, 90, -22), (6, 3.4, 44), "rib"), ("trunk", "tail", (-1.5, 58, 24), (3, 36, 2), "hide"), ("trunk", "tuft", (-2.5, 50, 23.8), (5, 9, 2.6), "hide_dark"),
    ("trunk", "patch_f", (-31.4, 66, -24.4), (20, 28.4, 0.8), "hide_dark"), ("trunk", "patch_f2", (19, 48, -24.4), (12.4, 26, 0.8), "hide_dark"), ("trunk", "patch_b", (-6, 98.2, 2), (24, 0.5, 16), "hide_dark"), ("trunk", "patch_r", (-20, 62, 23.6), (24, 24, 0.8), "hide_dark"),
    # The counter before it: a plank on two bales.
    ("body", "plank", (-24, 14, -40), (48, 2.4, 15), "stable"), ("body", "bale_a", (-23, 0, -39), (23, 14, 13), "straw"), ("body", "bale_b", (0, 0, -39), (23, 14, 13), "straw"),
    ("trunk", "chain", (-0.4, 64, -9.4), (0.8, 26, 0.8), "iron"), ("trunk", "lantern", (-3, 55, -12), (6, 8, 6), "lamp"), ("trunk", "lantern_cap", (-3.6, 63, -12.6), (7.2, 1.6, 7.2), "iron"), ("trunk", "lantern_foot", (-3.6, 53.6, -12.6), (7.2, 1.4, 7.2), "iron"),
]
for _s in (-1, 1):
    OX_BOXES += [("trunk", "flank%d" % (_s > 0), (30 if _s > 0 else -32, 48, -24), (2, 47, 48), "hide"), ("trunk", "in_flank%d" % (_s > 0), (29.6 if _s > 0 else -30, 48.2, -22), (0.4, 45.4, 44), "lining"),
                 ("trunk", "hip%d" % (_s > 0), (_s * 21 - 5, 97, 8), (10, 5, 11), "hide"), ("trunk", "patch_s%d" % (_s > 0), (31.6 if _s > 0 else -32.4, 60, -14 if _s > 0 else -2), (0.8, 30, 22), "hide_dark")]
    for _i in range(5):                                  # its ribs, inside and out: it has not been fed
        _z = -19 + _i * 9
        OX_BOXES += [("trunk", "rib%d_%d" % (_i, _s > 0), (_s * 28.4 - 1.3, 50, _z), (2.6, 42, 2.6), "rib"), ("trunk", "rib_top%d_%d" % (_i, _s > 0), (2 if _s > 0 else -29, 90.6, _z), (27, 2.6, 2.6), "rib"),
                     ("trunk", "gaunt%d_%d" % (_i, _s > 0), (_s * 32 - 0.9, 56, _z), (1.8, 32, 3), "hide")]
    for _i, _z in enumerate((-22, 11)):                  # legs: the trunk comes down over them
        OX_BOXES += [("body", "leg%d_%d" % (_i, _s > 0), (_s * 24 - 4, 6, _z + 1), (8, 44, 8), "hide"), ("body", "knee%d_%d" % (_i, _s > 0), (_s * 24 - 5, 22, _z), (10, 8, 10), "hide"),
                     ("body", "hoof%d_%d" % (_i, _s > 0), (_s * 24 - 5, 0, _z - 0.6), (10, 6, 10.6), "hoof"), ("body", "sock%d_%d" % (_i, _s > 0), (_s * 24 - 4.3, 6, _z + 0.7), (8.6, 7, 8.6), "hide_dark")]
    # Mutton, on hooks from the ribs.
    OX_BOXES += [("trunk", "cord%d" % (_s > 0), (_s * 10.6 - 0.3, 58, -18), (0.6, 33, 0.6), "canvas_dark"), ("trunk", "joint%d" % (_s > 0), (_s * 10.6 - 3, 47, -20.6), (6, 9, 5), "joint"), ("trunk", "shank%d" % (_s > 0), (_s * 10.6 - 1, 55, -19), (2, 5, 2), "rib")]
for _i in range(4):                                      # the ends of its ribs, across the open chest
    for _s in (-1, 1):
        OX_BOXES.append(("trunk", "open%d_%d" % (_i, _s > 0), (19 - (9, 8, 7, 5)[_i] if _s > 0 else -19, 50.4 + _i * 4, -23), ((9, 8, 7, 5)[_i], 2, 2), "rib", (0, 0, -8 * _s), (_s * 19, 51 + _i * 4, -22)))
OX_BOXES += [
    ("trunk", "neck", (-12, 68, -30), (24, 24, 8), "hide"),
    ("head", "skull", (-11, 68, -48), (22, 24, 22), "hide"), ("head", "blaze", (-11.3, 78, -48.3), (9, 14.3, 14), "hide_dark"), ("head", "muzzle", (-9, 62, -58), (18, 14, 12), "muzzle"), ("head", "bridge", (-7, 74, -55), (14, 6, 8), "hide"),
    ("head", "mouth", (-8.4, 62.8, -58.2), (16.8, 6.2, 0.6), "ink"), ("lips", "lip_up", (-9.3, 65.6, -59), (18.6, 3.8, 6), "muzzle"), ("lips", "lip_low", (-9.3, 61.8, -59), (18.6, 3.2, 6), "muzzle"), ("lips", "lip_line", (-9.2, 65, -58.8), (18.4, 0.6, 6), "ink"), ("head", "nostril_a", (3, 70, -58.3), (3.4, 2.6, 0.6), "ink"), ("head", "nostril_b", (-6.4, 70, -58.3), (3.4, 2.6, 0.6), "ink"), ("head", "poll", (-7, 91, -47), (14, 3, 10), "hide_dark"),
    ("head", "strap", (-11.6, 66, -34), (23.2, 26.6, 3), "tack"), ("head", "bell", (-3.5, 60, -36), (7, 7, 6), "brass"), ("head", "bell_lip", (-4.4, 58.6, -36.8), (8.8, 1.8, 7.6), "brass"),
]
for _s in (-1, 1):
    OX_BOXES += [("head", "eye%d" % (_s > 0), (_s * 7.2 - 3.4, 81, -48.8), (6.8, 6, 1), "white"), ("head", "pupil%d" % (_s > 0), (_s * 7.2 - 1, 83, -49.1), (2, 2, 0.6), "ink"),
                 ("lids", "lid%d" % (_s > 0), (_s * 7.2 - 3.8, 80.6, -49.6), (7.6, 7, 1.6), "hide_dark" if _s < 0 else "hide"), ("lids", "lash%d" % (_s > 0), (_s * 7.2 - 3.4, 81.4, -49.9), (6.8, 0.8, 1), "ink"),
                 ("head", "ear%d" % (_s > 0), (11 if _s > 0 else -21, 80, -44), (10, 5, 2.4), "hide_dark", (0, 0, -14 * _s), (_s * 11, 82, -43)),
                 ("head", "horn_a%d" % (_s > 0), (10 if _s > 0 else -24, 87, -47), (14, 4.6, 4.6), "horn"), ("head", "horn_b%d" % (_s > 0), (_s * 22.4 - 2, 90, -46.6), (4, 9, 4), "horn"), ("head", "horn_c%d" % (_s > 0), (_s * 21.6 - 1.2, 98, -46), (2.4, 5, 2.4), "horn")]
for _i, (_x, _y, _p, _b, _w) in enumerate(((22, 99, "boot_tan", "ink", 15), (-22, 99, "boot_black", "maroon", 13), (0, 94, "coat_a", "tack", 14))):
    OX_BOXES += [("head", "brim%d" % _i, (_x - _w / 2, _y, -45 - _w / 2), (_w, 1.2, _w), _p, (0, 0, (-9, 7, 5)[_i]), (_x, _y, -45)), ("head", "crown%d" % _i, (_x - 4, _y + 1, -49), (8, 6, 8), _p, (0, 0, (-9, 7, 5)[_i]), (_x, _y, -45)),
                 ("head", "band%d" % _i, (_x - 4.3, _y + 1, -49.3), (8.6, 1.6, 8.6), _b, (0, 0, (-9, 7, 5)[_i]), (_x, _y, -45))]
OX_BOXES += OX_TEETH
OX_MOVES = {
    "shut": {"loop": False, "hold": True, "length": 4.5, "sounds": {1.0: "knees", 1.9: "belly", 2.5: "chin"}, "bones": {
        "trunk": {"rotation": {0.0: [0, 0, 0], 0.3: [0, 0, 0], 1.0: [-13, 0, 0], 1.2: [-11, 0, 0], 1.9: [0, 0, 0]}, "position": {0.0: [0, 0, 0], 0.3: [0, 0, 0], 1.0: [0, -22, 0], 1.2: [0, -21, 0], 1.9: [0, -46.5, 0], 2.05: [0, -45, 0], 2.2: [0, -46.5, 0]}},
        "head": {"rotation": {0.0: [0, 0, 0], 0.4: [0, 0, 0], 1.0: [12, 0, 0], 1.9: [10, 0, 0], 2.5: [0, 0, 0]}, "position": {0.0: [0, 0, 0], 1.0: [0, 4, 2], 1.9: [0, 8, 10], 2.5: [0, 0.6, 18]}},
        "lids": {"scale": {0.0: [1, 1, 1], 2.9: [1, 1, 1], 3.05: [1, 0.05, 0.05]}}, "lips": {"scale": {0.0: [1, 1, 1], 3.2: [1, 1, 1], 4.4: [1, 0.05, 0.05]}}}},
    "open": {"loop": False, "hold": True, "length": 2.6, "bones": {
        "trunk": {"rotation": {0.0: [0, 0, 0], 0.5: [0, 0, 0], 1.3: [11, 0, 0], 2.2: [0, 0, 0]}, "position": {0.0: [0, -46.5, 0], 0.5: [0, -46.5, 0], 1.3: [0, -28, 0], 2.2: [0, 1, 0], 2.4: [0, 0, 0]}},
        "head": {"position": {0.0: [0, 0.6, 18], 0.3: [0, 0.6, 18], 0.9: [0, 6, 4], 2.0: [0, 0, 0]}},
        "lids": {"scale": {0.0: [1, 0.05, 0.05], 0.2: [1, 0.05, 0.05], 0.4: [1, 1, 1]}}, "lips": {"scale": {0.0: [1, 0.05, 0.05], 0.3: [1, 1, 1]}}}}}

# The Cask (block at f -1): the bar is a great cask sunk to its middle in the floor, the Landlord in the open end of it. The
# regulars are its taps: put in from above, head down, their legs left sticking out of the top. By day the end that shuts it lies turned
# down under the floor; at closing it comes round and up, and the bung goes in.
CASK_R = 38
BAR_BONES = {"body": (None, (0, 0, 0)), "end": ("body", (0, 17, -36.4)), "bung": ("body", (0, 38, -40)), "legs0": ("body", (22, 46, -22)), "legs1": ("body", (-22, 46, -22)), "legs2": ("body", (0, 55, -4))}
BAR_BOXES = [("body", "bar", (-39, 15.6, -41), (78, 2.4, 6), "stave_light"), ("body", "rail", (-36, 4, -42.4), (72, 1.4, 1.4), "brass"), ("body", "hook", (-0.6, 50, -42), (1.2, 7, 1.2), "iron"),
             ("bung", "cork", (-5, 33, -43), (10, 10, 7), "cork"), ("bung", "cork_a", (-6, 34.4, -42.8), (12, 7.2, 6), "cork"), ("bung", "cork_b", (-3.6, 32, -42.8), (7.2, 12, 6), "cork"), ("bung", "eye", (-1.6, 43, -41.6), (3.2, 3.4, 1.4), "iron")]
for _i in range(20):
    _x = -38 + _i * 3.8
    _h = math.sqrt(max(4, 38 ** 2 - (abs(_x + 1.9) + 0.9) ** 2))
    _p = "stave" if _i // 2 % 2 else "stave_light"
    BAR_BOXES += [("body", "low%d" % _i, (_x, 0, -39.4), (3.8, 16, 2), _p), ("end", "plank%d" % _i, (_x, 17, -37.2), (3.8, _h, 1.6), _p), ("body", "back%d" % _i, (_x, 0, 5.6), (3.8, 17 + _h, 1.6), "stave_dark")]
BAR_BOXES += [("end", "batten_a", (-31, 22, -37.8), (62, 3.4, 0.8), "stave_dark"), ("end", "batten_b", (-22, 42, -37.8), (44, 3.4, 0.8), "stave_dark"), ("end", "hole", (-4.4, 33.6, -37.5), (8.8, 8.8, 0.5), "ink")]
for _i in range(15):
    _a = math.radians((_i + 0.5) * 12)
    _cx, _cy, _l = math.cos(_a) * CASK_R, 17 + math.sin(_a) * CASK_R, CASK_R * math.radians(12) + 0.9
    BAR_BOXES.append(("body", "stave%d" % _i, (_cx - 1.4, _cy - _l / 2, -40), (2.8, _l, 48), "stave" if _i % 2 else "stave_light", (0, 0, (_i + 0.5) * 12), (_cx, _cy, 0)))
    for _j, _z in enumerate((-37, -18, 2)):
        _hx, _hy = math.cos(_a) * 39.5, 17 + math.sin(_a) * 39.5
        BAR_BOXES.append(("body", "hoop%d_%d" % (_j, _i), (_hx - 0.5, _hy - _l / 2 - 0.2, _z), (1, _l + 0.4, 3.4), "iron", (0, 0, (_i + 0.5) * 12), (_hx, _hy, _z)))
for _s in (-1, 1):
    BAR_BOXES.append(("body", "foot%d" % (_s > 0), (_s * 38 - 1.4, 0, -40), (2.8, 18, 48), "stave"))


def regular(n, x, skin, hair, coat, drink):
    """One of the regulars: head down, a tap in the mouth, and what is drawn from it standing underneath."""
    return [("body", "shelf%d" % n, (x - 9, 15.6, -36), (18, 2, 14), "stave_dark"),
            ("body", "face%d" % n, (x - 4.5, 27, -28), (9, 10, 9), skin), ("body", "hair%d" % n, (x - 5, 25.6, -28.4), (10, 3, 9.8), hair), ("body", "hair_b%d" % n, (x - 5, 28, -24), (10, 6, 5.4), hair), ("body", "collar%d" % n, (x - 5, 36.6, -28.4), (10, 1.8, 9.6), "white"),
            ("body", "chest%d" % n, (x - 7, 38, -28), (14, 7, 9), coat), ("body", "belt%d" % n, (x - 7.4, 40.6, -28.5), (14.8, 2, 10), "tack"), ("body", "buckle%d" % n, (x - 1.5, 40, -28.9), (3, 3.2, 0.8), "brass"),
            ("body", "eye_a%d" % n, (x - 3.6, 30.4, -28.3), (2.4, 0.9, 0.5), "ink"), ("body", "eye_b%d" % n, (x + 1.2, 30.4, -28.3), (2.4, 0.9, 0.5), "ink"), ("body", "cheek_a%d" % n, (x - 4.2, 32.2, -28.2), (2.2, 1.8, 0.4), "flush"), ("body", "cheek_b%d" % n, (x + 2, 32.2, -28.2), (2.2, 1.8, 0.4), "flush"),
            ("body", "tap%d" % n, (x - 1.1, 33.2, -34), (2.2, 2.2, 6.4), "brass"), ("body", "spout%d" % n, (x - 1.1, 29.6, -34), (2.2, 4, 2.2), "brass"), ("body", "lever%d" % n, (x - 0.6, 35.2, -32.6), (1.2, 4, 1.2), "ink"),
            ("body", "glass%d" % n, (x - 2.4, 17.6, -35.2), (4.8, 6, 4.8), drink), ("body", "froth%d" % n, (x - 2.7, 23.2, -35.5), (5.4, 1.6, 5.4), "froth")]


def upturned(n, x, z, y, cloth, boot, lean):
    out = []
    for s in (-1, 1):
        r, p = (0, 0, lean + s * 7), (x, y, z)
        out += [("legs%d" % n, "leg%d_%d" % (n, s > 0), (x + s * 3.4 - 2.6, y - 4, z - 2.6), (5.2, 20, 5.2), cloth, r, p), ("legs%d" % n, "boot%d_%d" % (n, s > 0), (x + s * 3.4 - 2.9, y + 15, z - 2.9), (5.8, 6, 5.8), boot, r, p),
                ("legs%d" % n, "toe%d_%d" % (n, s > 0), (x + s * 3.4 - 2.9, y + 18, z - 7.4), (5.8, 3, 5), boot, r, p), ("legs%d" % n, "sole%d_%d" % (n, s > 0), (x + s * 3.4 - 3, y + 21, z - 7.6), (6, 0.8, 10.6), "ink", r, p)]
    return out + [("body", "collar_top%d" % n, (x - 8, y - 2.4, z - 4.6), (16, 3, 9.2), "iron", (0, 0, 0 if x == 0 else -math.copysign(33, x)), (x, y - 1, z))]


BAR_BOXES += regular(0, 22, "skin_a", "hair_b", "coat_a", "ale") + regular(1, -22, "skin_b", "hair_c", "coat_b", "maroon") + upturned(0, 22, -22, 48, "coat_a", "boot_black", -8) + upturned(1, -22, -22, 48, "coat_b", "boot_tan", 8) + upturned(2, 0, -4, 60, "coat_c", "boot_plum", 3)


def _kick(t0, sign):
    return {"rotation": {0.0: [0, 0, 0], t0: [0, 0, 0], round(t0 + 0.12, 2): [24 * sign, 0, 6], round(t0 + 0.26, 2): [-22 * sign, 0, -6], round(t0 + 0.4, 2): [18 * sign, 0, 5], round(t0 + 0.55, 2): [-12 * sign, 0, -3], round(t0 + 0.75, 2): [0, 0, 0]}}


BAR_MOVES = {
    "shut": {"loop": False, "hold": True, "length": 3.2, "sounds": {0.3: "roll", 1.5: "knock", 2.2: "cork"}, "bones": {
        "end": {"rotation": {0.0: [0, 0, 180], 0.3: [0, 0, 180], 1.5: [0, 0, -4], 1.65: [0, 0, 0]}},
        "bung": {"position": {0.0: [0, 14, -3], 1.6: [0, 14, -3], 1.95: [0, 0, -8], 2.1: [0, 0, -8], 2.2: [0, 0, 0]}},
        "legs0": _kick(2.24, 1), "legs1": _kick(2.32, -1), "legs2": _kick(2.4, 1)}},
    "open": {"loop": False, "hold": True, "length": 1.8, "bones": {
        "end": {"rotation": {0.0: [0, 0, 0], 0.5: [0, 0, 0], 1.7: [0, 0, 180]}}, "bung": {"position": {0.0: [0, 0, 0], 0.15: [0, 0, -8], 0.5: [0, 14, -3]}}}}}

PAINTS.update({"bronze": (150, 104, 56), "bronze_dark": (104, 70, 42), "bronze_green": (92, 128, 104), "timber": (74, 56, 46), "timber_light": (104, 80, 62), "shingle": (58, 56, 66), "dead": (168, 162, 158), "nail": (92, 78, 84),
               "earth": (92, 66, 48), "earth_dark": (66, 47, 37), "earth_light": (116, 86, 60), "paw": (222, 134, 132), "paw_dark": (178, 96, 100), "claw": (220, 208, 180), "pelt": (52, 45, 52),
               "case": (70, 44, 40), "case_light": (104, 66, 52), "pipe": (232, 220, 186), "pipe_dark": (198, 180, 140), "lip": (176, 92, 86), "throat": (52, 14, 20),
               "lidskin": (198, 160, 146), "lidskin_dark": (164, 122, 114), "brow": (60, 46, 42), "sclera": (238, 232, 220), "vein": (190, 70, 66), "iris": (92, 156, 214), "iris_dark": (50, 98, 160), "wet": (206, 98, 98), "robe": (48, 46, 56),
               "greatcoat": (58, 60, 78), "greatcoat_dark": (40, 41, 56), "greatcoat_light": (84, 88, 110), "old_bone": (214, 204, 178), "old_bone_dark": (176, 164, 136)})


PLAIN = {"lidskin", "lidskin_dark", "wet", "sclera", "iris", "iris_dark", "brow", "pipe", "earth", "earth_dark", "earth_light"}      # no darker edge: pieces that are to run into each other
PAINTS.update({"candle_light": (255, 214, 116), "candle_tip": (250, 152, 58)})
GLOW |= {"candle_light", "candle_tip"}
GLYPHS.update({"F": ("111", "100", "110", "100", "100"), "N": ("110", "101", "101", "101", "101"), "E": ("111", "100", "110", "100", "111"), " ": ("000",) * 5})


def hoop(bone, name, r, y, h, t, paint, n=16, cz=-16, other=None):
    """A ring of flat pieces round an upright line: one course of a bell."""
    w = 2 * r * math.tan(math.pi / n) + 0.3
    return [(bone, "%s%d" % (name, i), (-w / 2, y, cz - r), (w, h, t), other if other and i % 4 == 1 else paint, (0, i * 360 / n, 0), (0, 0, cz)) for i in range(n)]


# The Passing Bell (block at f -1): the Sexton hangs in his belfry on the rope of a great bell. The ringers before him are still in
# it: their boots hang out from under it. At night the coffin that is his counter is let down, the bell comes down over him, and
# the fingers come out from under the rim. The bell is drawn as it stands at night, on the floor.
BELL_UP = 60
BELL_BONES = {"body": (None, (0, 0, 0)), "bell": ("body", (0, 60, -16)), "feet": ("bell", (0, 30, -16)), "fingers": ("bell", (0, 0, -16)), "coffin": ("body", (0, 8, -33)), "hauls": ("body", (0, 128, -16))}
BELL_BOXES = []
for _i, (_y, _h, _r, _t, _p, _q) in enumerate(((0, 4, 23, 3, "bronze", None), (4, 5, 21.6, 3, "bronze_dark", None), (9, 8, 20, 3, "bronze", "bronze_green"), (17, 10, 18.6, 3, "bronze", None), (27, 3, 19, 3, "bronze_dark", None),
                                                 (30, 10, 17.6, 3, "bronze", "bronze_green"), (40, 6, 16.2, 3.4, "bronze", None), (46, 3, 16.6, 6, "bronze_dark", None), (49, 4, 12.4, 6, "bronze", "bronze_green"), (53, 4, 8, 8, "bronze", None))):
    BELL_BOXES += hoop("bell", "c%d_" % _i, _r, _y, _h, _t, _p, other=_q)
BELL_BOXES += [("bell", "crown_a", (-7, 57, -18), (3, 6, 4), "bronze_dark"), ("bell", "crown_b", (4, 57, -18), (3, 6, 4), "bronze_dark"), ("bell", "stock", (-14, 62, -20), (28, 5, 8), "timber"), ("bell", "strap_a", (-9, 61.6, -20.4), (2, 5.8, 8.8), "iron"), ("bell", "strap_b", (7, 61.6, -20.4), (2, 5.8, 8.8), "iron"),
               ("hauls", "haul_a", (-12, 66, -16.6), (1.2, 62, 1.2), "canvas_dark"), ("hauls", "haul_b", (10.8, 66, -16.6), (1.2, 62, 1.2), "canvas_dark")]
for _i, (_x, _z, _c, _b, _l) in enumerate(((-10, -21, "coat_c", "boot_tan", 2), (9.5, -22, "coat_b", "boot_black", 5), (1, -6, "coat_a", "boot_plum", 0))):
    for _s in (-1, 1):                                   # drawn 17 higher than they hang, up inside
        _k = 1.5 * _s
        BELL_BOXES += [("feet", "shin%d_%d" % (_i, _s > 0), (_x + _s * 2.7 - 2.2, 7 - _l, _z - 2.2), (4.4, 26, 4.4), _c), ("feet", "boot%d_%d" % (_i, _s > 0), (_x + _s * 2.7 - 2.5, 3 - _l + _k, _z - 2.5), (5, 7, 5), _b),
                       ("feet", "toe%d_%d" % (_i, _s > 0), (_x + _s * 2.7 - 2.5, 1.6 - _l + _k, _z - 6), (5, 3.4, 8.5), _b, (18, 0, 0), (_x, 3 - _l, _z)), ("feet", "sole%d_%d" % (_i, _s > 0), (_x + _s * 2.7 - 2.6, 0.8 - _l + _k, _z - 6.1), (5.2, 1, 8.7), "ink", (18, 0, 0), (_x, 3 - _l, _z))]
for _g, _a in enumerate((-62, -24, 20, 58, 180)):        # a hand's worth of fingers, five times
    for _i in range(4):
        _d = _a + (_i - 1.5) * 7
        _h = (4.4, 5.6, 5.8, 4.6)[_i]
        BELL_BOXES += [("fingers", "f%d_%d" % (_g, _i), (-1.1, -0.2, -40.8), (2.2, _h, 2.2), "dead", (0, _d, 0), (0, 0, -16)), ("fingers", "n%d_%d" % (_g, _i), (-0.8, _h - 2.2, -41.1), (1.6, 1.8, 0.5), "nail", (0, _d, 0), (0, 0, -16))]
# the frame, and its roof
for _s in (-1, 1):
    for _n, _z in enumerate((-40, 0)):
        BELL_BOXES += [("body", "post%d_%d" % (_n, _s > 0), (_s * 35.5 - 4, 0, _z), (8, 128, 8), "timber"), ("body", "pad%d_%d" % (_n, _s > 0), (_s * 35.5 - 4.5, 0, _z - 0.4), (9, 6, 8.8), "slate_dark"),
                       ("body", "brace%d_%d" % (_n, _s > 0), (_s * 26 - 2, 106, _z + 2), (4, 24, 4), "timber_light", (0, 0, 42 * _s), (_s * 26, 118, _z + 4))]
    BELL_BOXES += [("body", "side%d" % (_s > 0), (_s * 35.5 - 3, 122, -40), (6, 7, 48), "timber_light"), ("body", "rail%d" % (_s > 0), (_s * 35.5 - 2, 24, -34), (4, 4, 36), "timber_light"), ("body", "board%d" % (_s > 0), (_s * 36 - 1, 0, -33), (2, 24, 34), "timber"),
                   ("body", "hook%d" % (_s > 0), (_s * 30 - 0.6 + _s, 47, -38), (3, 1.2, 1.2), "iron"), ("body", "lamp%d" % (_s > 0), (_s * 29.4 - 2.4, 37, -40), (4.8, 6.6, 4.8), "lamp"), ("body", "lamp_cap%d" % (_s > 0), (_s * 29.4 - 3, 43.4, -40.6), (6, 1.8, 6), "iron"), ("body", "lamp_foot%d" % (_s > 0), (_s * 29.4 - 3, 35.8, -40.6), (6, 1.4, 6), "iron"), ("body", "lamp_ring%d" % (_s > 0), (_s * 29.4 - 0.5, 45, -38), (1, 2.4, 1), "iron")]
BELL_BOXES += [("body", "beam_f", (-40, 122, -39.4), (80, 7, 6), "timber_light"), ("body", "beam_b", (-40, 122, 1), (80, 7, 6), "timber_light"), ("body", "beam_m", (-40, 128, -20), (80, 6, 8), "timber"), ("body", "back", (-32, 0, 7), (64, 44, 1.4), "timber"), ("body", "back_rail", (-32, 44, 5.6), (64, 4, 3), "timber_light"),
               ("body", "grave", (-32, 0, -41), (64, 0.3, 17), "ink"), ("body", "grave_f", (-33, 0, -42), (66, 1.6, 1.6), "earth_light"),
               ("coffin", "box", (-29, 1, -40), (58, 12, 14), "box_wood"), ("coffin", "box_mid", (6, 1, -40.8), (12, 12, 15.6), "box_wood"), ("coffin", "lid", (-30, 13, -40.4), (60, 2.4, 14.8), "box_dark"), ("coffin", "lid_mid", (5, 13, -41.2), (14, 2.4, 16.4), "box_dark"),
               ("coffin", "plate", (-6, 5, -40.5), (12, 5, 0.6), "gilt"), ("coffin", "cross_a", (-24, 15.2, -34), (26, 0.5, 2), "gilt_dark"), ("coffin", "cross_b", (-6, 15.2, -37), (2, 0.5, 8), "gilt_dark")]
for _i, _x in enumerate((-22, 21)):
    BELL_BOXES += [("coffin", "strap%d" % _i, (_x, 0.6, -40.9), (2.4, 15.2, 15.8), "canvas"), ("coffin", "grip%d" % _i, (_x - 2, 7, -42), (6.4, 1.2, 1.2), "brass")]
for _i in range(6):
    BELL_BOXES.append(("body", "roof%d" % _i, (-43 + _i * 7.4, 129 + _i * 4, -43 + _i * 4.2), (86 - _i * 14.8, 4.2, 54 - _i * 8.4), "shingle" if _i % 2 else "slate_dark"))
_UP = [0, BELL_UP, 0]
BELL_MOVES = {
    "shut": {"loop": False, "hold": True, "length": 5.6, "sounds": {0.1: "lower", 1.0: "winch", 1.9: "winch", 2.9: "toll"}, "bones": {
        "coffin": {"position": {0.0: [0, 0, 0], 0.2: [0, 0, 0], 1.2: [0, -17, 0]}},
        "bell": {"position": {0.0: _UP, 0.9: _UP, 1.5: [0, 44, 0], 1.8: [0, 44, 0], 2.4: [0, 26, 0], 2.55: [0, 26, 0], 2.9: [0, 0, 0], 3.0: [0, 0.8, 0], 3.1: [0, 0, 0]}, "rotation": {0.0: [0, 0, 0], 0.9: [0, 0, 0], 1.5: [0, 0, 2.5], 2.2: [0, 0, -2], 2.7: [0, 0, 0]}},
        "hauls": {"scale": {0.0: [1, 0.03, 1], 0.9: [1, 0.03, 1], 1.5: [1, 0.29, 1], 1.8: [1, 0.29, 1], 2.4: [1, 0.58, 1], 2.55: [1, 0.58, 1], 2.9: [1, 1, 1]}},
        "feet": {"position": {0.0: [0, -17, 0], 1.4: [0, -17, 0], 2.4: [0, 0, 0]}},
        "fingers": {"position": {0.0: [0, 30, 0], 4.2: [0, 30, 0], 4.25: [0, -6, 0], 5.4: [0, 0, 0]}, "scale": {0.0: [0.4, 0.05, 0.4], 4.2: [0.4, 0.05, 0.4], 4.3: [1, 1, 1]}}}},
    "open": {"loop": False, "hold": True, "length": 3.0, "bones": {
        "coffin": {"position": {0.0: [0, -17, 0], 2.0: [0, -17, 0], 2.9: [0, 0, 0]}},
        "bell": {"position": {0.0: [0, 0, 0], 0.5: [0, 0, 0], 1.2: [0, 24, 0], 1.4: [0, 24, 0], 2.2: _UP}}, "hauls": {"scale": {0.0: [1, 1, 1], 0.5: [1, 1, 1], 1.2: [1, 0.61, 1], 1.4: [1, 0.61, 1], 2.2: [1, 0.03, 1]}}, "feet": {"position": {0.0: [0, 0, 0], 1.6: [0, 0, 0], 2.4: [0, -17, 0]}},
        "fingers": {"position": {0.0: [0, 0, 0], 0.4: [0, -6, 0], 0.45: [0, 30, 0]}, "scale": {0.0: [1, 1, 1], 0.4: [1, 1, 1], 0.45: [0.4, 0.05, 0.4]}}}}}

# The Hill (block at f -1): the Digger's shop is a hole in a hill of grave dirt, and something under it holds the hole open, by the
# edges, from inside. At night it pulls it to.
HILL_BONES = {"body": (None, (0, 0, 0)), "left": ("body", (20, 30, -37)), "right": ("body", (-20, 30, -37))}
HILL_BOXES = []
_r = __import__("random").Random(4812)
for _i in range(15):                                     # the hill, course by course, round the hole
    _y = _i * 4
    _o = 40 * math.sqrt(max(0.05, 1 - (_y / 64) ** 2.4))
    _in = 24 if _y < 28 else 24 * math.sqrt(max(0, 1 - ((_y - 26) / 24) ** 2)) if _y < 48 else 0
    for _s in (-1, 1):
        _n = 3 if _in else 4
        for _k in range(_n):
            _a, _b = _in + (_o - _in) * _k / _n, _in + (_o - _in) * (_k + 1) / _n
            _z = -34.5 + _k * _k * 1.3 + _y * 0.10 + _r.random() * 2.2
            _w = _b - _a + (0.8 if _k == _n - 1 else 0.3)
            HILL_BOXES.append(("body", "h%d_%d_%d" % (_i, _k, _s > 0), (_a if _s > 0 else -_a - _w, _y, _z), (_w, 4.2, 8 - _z - _y * 0.06 - _k), ("earth", "earth", "earth_dark", "earth_light")[_r.randrange(4)]))
HILL_BOXES += [("body", "back", (-25, 0, 1), (50, 50, 5), "earth_dark"), ("body", "root_a", (-9, 36, -32), (2, 13, 2), "root", (0, 0, 9), (-8, 49, -31)), ("body", "root_b", (13, 38, -30), (1.6, 10, 1.6), "root_dark", (0, 0, -14), (14, 48, -29)), ("body", "root_c", (4, 40, -10), (2, 9, 2), "root"),
               ("body", "lamp_cord", (-0.4, 44, -30.4), (0.8, 8, 0.8), "iron"), ("body", "lamp", (-2.6, 37.5, -32.6), (5.2, 6, 5.2), "lamp"), ("body", "lamp_cap", (-3.2, 43.2, -33.2), (6.4, 1.6, 6.4), "iron"), ("body", "lamp_foot", (-3.2, 36.4, -33.2), (6.4, 1.2, 6.4), "iron"),
               ("body", "bank", (-39, 0, -39), (78, 7, 14), "earth"), ("body", "bank_b", (-33, 7, -38.4), (66, 6.6, 13), "earth_dark"), ("body", "plank_a", (-31, 13.4, -40.4), (62, 2.2, 7.4), "box_wood"), ("body", "plank_b", (-29, 13.4, -32.8), (60, 2.2, 7.4), "box_dark"), ("body", "clod_a", (-37, 6, -41), (9, 5, 7), "earth_light"), ("body", "clod_b", (28, 6, -41), (8, 4, 6), "earth_dark"), ("body", "bone_a", (12, 5, -39.6), (12, 1.8, 1.8), "old_bone", (0, 0, 14), (18, 6, -39)), ("body", "bone_b", (10.6, 3, -39.8), (2.6, 3.6, 2.4), "old_bone", (0, 0, 14), (18, 6, -39)),
               ("body", "spade", (31, 20, -34), (1.8, 40, 1.8), "wood", (10, 0, -8), (32, 20, -33)), ("body", "spade_top", (28.6, 59, -34.2), (6.6, 2, 2.2), "wood", (10, 0, -8), (32, 20, -33))]
for _i, (_x, _y, _z, _t, _w) in enumerate(((-20, 50, -14, 17, 17), (13, 53, -8, -11, 15), (-3, 57, -2, 4, 13))):    # the stones it has come up under
    HILL_BOXES += [("body", "stone%d" % _i, (_x - _w / 2, _y - 6, _z), (_w, 22, 4), "slate", (0, 0, _t), (_x, _y, _z)), ("body", "stone_top%d" % _i, (_x - _w / 2 + 2, _y + 16, _z), (_w - 4, 3, 4), "slate", (0, 0, _t), (_x, _y, _z)),
                   ("body", "cut_a%d" % _i, (_x - 0.9, _y + 3, _z - 0.4), (1.8, 11, 0.6), "slate_dark", (0, 0, _t), (_x, _y, _z)), ("body", "cut_b%d" % _i, (_x - 3.4, _y + 9, _z - 0.4), (6.8, 1.8, 0.6), "slate_dark", (0, 0, _t), (_x, _y, _z))]
HILL_BOXES += [("body", "shut_in", (-39, 28, -22), (20, 9, 11), "box_wood", (0, 14, 16), (-28, 32, -16)), ("body", "shut_in_lid", (-39.6, 36.6, -22.6), (20.6, 1.8, 12.2), "box_dark", (0, 14, 16), (-28, 32, -16))]
for _s, _side in ((1, "left"), (-1, "right")):           # drawn shut: the edges meet at x 0
    def _bx(x, w):
        return x if _s > 0 else -x - w
    for _i in range(8):                                  # the flap of earth
        _y = 15.6 + _i * 4
        _w = 24 if _i < 5 else (23, 20, 16)[_i - 5]
        for _k in range(2):
            HILL_BOXES.append((_side, "e%s%d_%d" % (_side, _i, _k), (_bx(_k * _w / 2, _w / 2 + 0.2), _y, -36.6 - _r.random() * 1.4), (_w / 2 + 0.2, 4.1, 4.6), ("earth", "earth_light", "earth_dark")[(_i + _k) % 3 if _r.random() < 0.6 else 0]))
    HILL_BOXES += [(_side, "palm" + _side, (_bx(-0.2, 5), 17, -38.6), (5, 27, 9), "paw_dark"), (_side, "wrist" + _side, (_bx(1, 7), 19, -31), (7, 22, 30), "pelt")]
    for _i in range(5):                                  # and what has hold of it
        _y, _l = 17.4 + _i * 5.4, (9, 12, 13, 12, 9)[_i]
        _tilt = (_i - 2) * 6 * _s
        _piv = (_bx(2, 0), _y + 2, -39)
        HILL_BOXES += [(_side, "finger%s%d" % (_side, _i), (_bx(0, _l), _y, -41.6), (_l, 4.6, 4.4), "paw", (0, 0, _tilt), _piv), (_side, "knuckle%s%d" % (_side, _i), (_bx(_l * 0.45, 3.4), _y - 0.4, -42.4), (3.4, 5.4, 4), "paw_dark", (0, 0, _tilt), _piv),
                       (_side, "claw%s%d" % (_side, _i), (_bx(_l - 0.4, 7), _y + 0.7, -41.8), (7, 3.2, 3), "claw", (0, 0, _tilt), _piv), (_side, "tip%s%d" % (_side, _i), (_bx(_l + 6.2, 3.4), _y + 1.3, -41.2), (3.4, 2, 3), "claw", (0, 0, _tilt), _piv)]
_HL, _HR = [18, 0, 0], [-18, 0, 0]
HILL_MOVES = {
    "shut": {"loop": False, "hold": True, "length": 2.6, "sounds": {0.3: "haul", 1.1: "haul", 2.2: "earth"}, "bones": {
        "left": {"position": {0.0: _HL, 0.3: _HL, 0.8: [13, 0, 0], 1.1: [14, 0, 0], 2.2: [0, 0, 0]}, "rotation": {0.0: [0, 0, 0], 0.7: [0, 0, 3], 2.2: [0, 0, 0]}},
        "right": {"position": {0.0: _HR, 0.45: _HR, 1.0: [-15, 0, 0], 1.25: [-16, 0, 0], 2.2: [0, 0, 0]}, "rotation": {0.0: [0, 0, 0], 0.9: [0, 0, -3], 2.2: [0, 0, 0]}}}},
    "open": {"loop": False, "hold": True, "length": 1.4, "bones": {
        "left": {"position": {0.0: [0, 0, 0], 0.3: [1.5, 0, 0], 0.5: [1, 0, 0], 1.3: _HL}}, "right": {"position": {0.0: [0, 0, 0], 0.4: [-1.5, 0, 0], 0.6: [-1, 0, 0], 1.4: _HR}}}}}

# The Evening Service (block at f -1): an organ, and its pipes are candles, and the candles have mouths. The Chaplain stands at the keys.
# At night the middle pipes come down in front of him one after another, their lights go out, and then all of them close their mouths.
ORGAN_BONES = {"body": (None, (0, 0, 0)), "lights": ("body", (0, 60, -30))}
ORGAN_BOXES = []


def pipe(bone, n, x, y, z, w, h, my, lips, flame):
    """A candle that is an organ pipe: a round of wax, a mouth in it at my (its lips a bone of their own), and a light on top."""
    c = w * 0.62
    out = [(bone, "p%s" % n, (x - w / 2, y, z - c / 2), (w, h, c), "pipe"), (bone, "q%s" % n, (x - c / 2, y, z - w / 2), (c, h, w), "pipe"), (bone, "r%s" % n, (x - w * 0.42, y, z - w * 0.42), (w * 0.84, h, w * 0.84), "pipe"),
           (bone, "foot%s" % n, (x - w * 0.46, y - 0.2, z - w * 0.46), (w * 0.92, 2, w * 0.92), "pipe_dark"),
           (bone, "drip_a%s" % n, (x - w * 0.45, y + h - w * 1.3, z - w / 2 - 0.3), (w * 0.24, w * 1.3, 1), "white"), (bone, "drip_b%s" % n, (x + w * 0.12, y + h - w * 0.8, z - w / 2 - 0.3), (w * 0.22, w * 0.8, 1), "white"),
           (bone, "wick%s" % n, (x - 0.4, y + h, z - 0.4), (0.8, 2, 0.8), "ink"),
           (flame, "fl%s" % n, (x - w * 0.17, y + h + 1.2, z - w * 0.17), (w * 0.34, w * 0.75, w * 0.34), "candle_light"), (flame, "ft%s" % n, (x - w * 0.09, y + h + 1.2 + w * 0.75, z - w * 0.09), (w * 0.18, w * 0.35, w * 0.18), "candle_tip")]
    mw, mh, f = w * 0.7, w * 1.05, z - w / 2
    out += [(bone, "lip_ring%s" % n, (x - mw / 2 - 0.5, my - 0.6, f - 0.5), (mw + 1, mh + 1.2, 1), "lip"), (bone, "throat%s" % n, (x - mw / 2 + 0.2, my + 0.2, f - 0.8), (mw - 0.4, mh - 0.4, 0.8), "throat"),
            (bone, "teeth%s" % n, (x - mw / 2 + 0.5, my + mh - 1.5, f - 1.1), (mw - 1, 1.2, 0.8), "white"), (bone, "tongue%s" % n, (x - mw / 4, my + 0.3, f - 1.1), (mw / 2, 1.4, 0.8), "lip"),
            (lips, "wax%s" % n, (x - mw / 2 - 0.7, my - 0.8, f - 1.5), (mw + 1.4, mh + 1.6, 1.2), "pipe"), (lips, "shut%s" % n, (x - mw / 2, my + mh / 2 - 0.9, f - 1.9), (mw, 1.8, 0.8), "lip"), (lips, "line%s" % n, (x - mw / 2 + 0.2, my + mh / 2 - 0.2, f - 2.1), (mw - 0.4, 0.5, 0.8), "throat")]
    return out


for _i in range(7):
    _x, _h = (_i - 3) * 6.5, (36, 40, 45, 50, 45, 40, 36)[_i]
    ORGAN_BONES.update({"pipe%d" % _i: ("body", (_x, 16, -34)), "flame%d" % _i: ("pipe%d" % _i, (_x, 16 + _h, -34)), "lips%d" % _i: ("pipe%d" % _i, (_x, 33.5, -37))})
    ORGAN_BOXES += pipe("pipe%d" % _i, "m%d" % _i, _x, 16, -34, 6.4, _h, 30 + (0, 1.5, 3, 4.5, 3, 1.5, 0)[_i], "lips%d" % _i, "flame%d" % _i)
ORGAN_BONES["lips_s"] = ("body", (0, 40, -40))
for _s in (-1, 1):
    ORGAN_BOXES += pipe("body", "big%d" % (_s > 0), _s * 32, 20, -32, 11, 58, 38, "lips_s", "lights") + pipe("body", "mid%d" % (_s > 0), _s * 36, 20, -20, 7.6, 72, 60, "lips_s", "lights")
    ORGAN_BOXES += [("body", "plinth%d" % (_s > 0), (_s * 32 - 8, 0, -40), (16, 18, 48), "case"), ("body", "plinth_cap%d" % (_s > 0), (_s * 32 - 8.6, 18, -40.6), (17.2, 2.4, 49), "case_light"), ("body", "panel%d" % (_s > 0), (_s * 32 - 5, 4, -40.6), (10, 10, 0.8), "case_light"),
                    ("body", "side%d" % (_s > 0), (_s * 38 - 1.5, 20, -14), (3, 38, 22), "case"), ("body", "stile%d" % (_s > 0), (_s * 25 - 1.6, 0, -39), (3.2, 60, 5), "case_light"), ("body", "finial%d" % (_s > 0), (_s * 25 - 2.4, 60, -39.6), (4.8, 4, 6), "gilt_dark")]
for _i in range(9):                                      # at his back
    _x = (_i - 4) * 5
    ORGAN_BOXES += [("body", "back%d" % _i, (_x - 2.2, 10, 1), (4.4, 38 + abs(_i - 4) * 3, 4), "pipe_dark"), ("body", "slot%d" % _i, (_x - 1.4, 20 + abs(_i - 4) * 1.5, 0.7), (2.8, 3.4, 0.6), "throat")]
ORGAN_BOXES += [("body", "back", (-38, 0, 5), (76, 58, 3), "case"), ("body", "cornice", (-26, 57, -31), (52, 4, 38), "case"), ("body", "cornice_f", (-24, 56, -31.6), (48, 5, 1.6), "case_light"),
                ("body", "desk", (-24, 0, -38), (48, 11, 14), "case"), ("body", "desk_top", (-24, 13.2, -33), (48, 2.4, 9), "case_light"), ("body", "desk_in", (-24, 10, -34), (48, 4, 9), "case"), ("body", "keybed", (-24, 10.4, -41), (48, 1.6, 8), "case_light"), ("body", "desk_panel", (-19, 2, -38.6), (38, 7, 0.8), "satin")]
for _i in range(18):                                     # the keys are teeth
    ORGAN_BOXES.append(("body", "key%d" % _i, (-23.2 + _i * 2.6, 12, -41.6), (2.2, 1.6, 8.4), "tooth"))
    if _i % 7 not in (2, 6) and _i < 17:
        ORGAN_BOXES.append(("body", "black%d" % _i, (-21.5 + _i * 2.6, 13.4, -38), (1.4, 1, 4.8), "ink"))
_ORDER, _PUP = [3, 1, 5, 0, 6, 2, 4], [0, 45, 0]
_os, _oo, _osnd = {}, {}, {}
for _n, _i in enumerate(_ORDER):
    _t = round(0.3 + _n * 0.42, 2)
    _os["pipe%d" % _i] = {"position": {0.0: _PUP, _t: _PUP, round(_t + 0.3, 2): [0, 0, 0], round(_t + 0.36, 2): [0, 1, 0], round(_t + 0.44, 2): [0, 0, 0]}}
    _os["flame%d" % _i] = {"scale": {0.0: [1, 1, 1], round(_t + 0.3, 2): [1, 1.4, 1], round(_t + 0.42, 2): [0.02, 0.02, 0.02]}}
    _os["lips%d" % _i] = {"scale": {0.0: [0.02, 0.02, 0.02], 4.0: [0.02, 0.02, 0.02], 4.02: [1, 0.05, 1], 4.3: [1, 1, 1]}}
    _oo["pipe%d" % _i] = {"position": {0.0: [0, 0, 0], round(0.3 + _n * 0.12, 2): [0, 0, 0], round(0.9 + _n * 0.12, 2): _PUP}}
    _oo["flame%d" % _i] = {"scale": {0.0: [0.02, 0.02, 0.02], round(1.0 + _n * 0.12, 2): [0.02, 0.02, 0.02], round(1.15 + _n * 0.12, 2): [1, 1, 1]}}
    _oo["lips%d" % _i] = {"scale": {0.0: [1, 1, 1], 0.2: [1, 0.05, 1], 0.22: [0.02, 0.02, 0.02]}}
    _osnd[round(_t + 0.3, 2)] = "pipe%d" % _n
_os["lips_s"] = {"scale": {0.0: [0.02, 0.02, 0.02], 4.0: [0.02, 0.02, 0.02], 4.02: [1, 1, 0.05], 4.3: [1, 1, 1]}}
_oo["lips_s"] = {"scale": {0.0: [1, 1, 1], 0.2: [1, 1, 1], 0.22: [0.02, 0.02, 0.02]}}
_osnd[4.1] = "hush"
ORGAN_MOVES = {"shut": {"loop": False, "hold": True, "length": 4.4, "sounds": _osnd, "bones": _os}, "open": {"loop": False, "hold": True, "length": 2.2, "bones": _oo}}

# The Eye (block at f -1): there is something under the chapel, and the Vigil sits in its eye and keeps it open, with two sticks and
# some help. At night the sticks go, and the lid comes down over him. Under it, it dreams. The lid is drawn shut.
EYE_Y, EYE_Z, EYE_R, EYE_W = 27, -17, 25, 35
EYE_BONES = {"body": (None, (0, 0, 0)), "lid": ("body", (0, EYE_Y, EYE_Z)), "dream": ("lid", (0, EYE_Y, EYE_Z)), "prop_l": ("body", (27, 20, -32)), "prop_r": ("body", (-27, 20, -32)), "hands": ("body", (0, 66, -30))}
EYE_BOXES = []


def _er(x):
    return EYE_R * math.sqrt(max(0.02, 1 - (x / EYE_W) ** 2))


for _i in range(20):
    _x = -40 + _i * 4
    _c = _x + 2
    _top = 14 + 56 * math.sqrt(max(0, 1 - (_c / 42) ** 2))
    _in = EYE_Y + _er(_c) + 0.6 if abs(_c) < 33 else 0
    _front = -39 + (_c / 40) ** 2 * 13
    _low = 14.4 + 9 * (_c / 33) ** 2                      # the lower lid, up to the corners
    _p = "lidskin"
    if _in:
        EYE_BOXES += [("body", "over%d" % _i, (_x, _in, _front), (4, max(2, _top - _in), 46 - _front - 40), _p), ("body", "crease%d" % _i, (_x, _in, _front - 1.4), (4, 3.4, 5), "lidskin_dark"), ("body", "under%d" % _i, (_x, 0, _front + 0.8), (4, _low + 0.4, 14), _p),
                      ("body", "rim%d" % _i, (_x, _low, _front - 0.4), (4, 1.4, 4), "wet"), ("body", "bag%d" % _i, (_x, _low - 9 + abs(_c) * 0.05, _front - 0.5), (4, 1.6, 3), "lidskin_dark")]
        if abs(_c) < 34:                                 # the lid, round as what is under it
            _rr = _er(_c)
            for _k in range(7):
                _a = -24 + 13.6 * (_k + 0.5)
                _h = 2 * _rr * math.tan(math.radians(6.8)) + 0.7
                EYE_BOXES.append(("lid", "l%d_%d" % (_i, _k), (_x, EYE_Y - _h / 2, EYE_Z - _rr), (4, _h, 2.4), "lidskin_dark" if _k in (0, 4) else "lidskin", (_a, 0, 0), (_c, EYE_Y, EYE_Z)))
            if _i % 2 == 0:
                EYE_BOXES += [("lid", "lash%d" % _i, (_c - 0.8, EYE_Y - 1, EYE_Z - _rr - 7), (1.6, 1.6, 8), "ink", (-26, 0, 0), (_c, EYE_Y, EYE_Z)), ("lid", "lash_b%d" % _i, (_c - 0.6, EYE_Y + 0.6, EYE_Z - _rr - 10.4), (1.2, 1.2, 4), "ink", (-26, 0, 0), (_c, EYE_Y, EYE_Z))]
            if _i % 3 == 1:
                EYE_BOXES.append(("body", "lash_low%d" % _i, (_c - 0.5, _low - 3.6, _front - 1), (1, 4, 1), "ink", (40, 0, _c * 0.7), (_c, _low + 0.4, _front - 0.4)))
        EYE_BOXES.append(("body", "hair%d" % _i, (_x - 0.4, _top - 8 - (_i % 3), _front - 2.4), (4.4, 6 + _i % 3, 4), "brow", (0, 0, -_c * 0.5), (_c, _top - 5, _front)))
    else:
        EYE_BOXES.append(("body", "corner%d" % _i, (_x, 0, _front), (4, _top, 8 - _front), _p))
EYE_BOXES += [("body", "white", (-34, 8, 3), (68, 36, 3), "sclera"), ("body", "white_top", (-24, 44, 3), (48, 13, 3), "sclera"), ("body", "back", (-36, 0, 6), (72, 42, 2), "lidskin_dark"), ("body", "back_top", (-26, 42, 6), (52, 16, 2), "lidskin_dark"), ("body", "corner_a", (30, 14, -29), (4.4, 29, 35), "lidskin_dark"), ("body", "corner_b", (-34.4, 14, -29), (4.4, 29, 35), "lidskin_dark"), ("body", "floor", (-36, 0, -24), (72, 0.6, 28), "wet")]
EYE_BOXES += wheel("body", "iris", 24, 0, 30, 2.2, 1, "iris_dark") + wheel("body", "iris_in", 22, 0, 30, 1.6, 1, "iris") + wheel("body", "pupil", 12, 0, 30, 1, 1, "ink") + [("body", "glint", (9, 39, 0.8), (4, 4, 0.8), "white")]
for _i, (_x, _y, _l, _t) in enumerate(((22, 38, 12, 24), (23, 26, 11, -14), (-34, 36, 12, -20), (-34, 24, 12, 16), (25, 32, 9, 4), (-34, 30, 10, -3))):
    EYE_BOXES.append(("body", "vein%d" % _i, (_x, _y, 2.6), (_l, 0.9, 0.6), "vein", (0, 0, _t), (_x + _l / 2, _y, 3)))
for _i, (_y, _h) in enumerate(((-7, 2), (-5, 2), (-3, 6), (3, 2), (5, 2))):     # where it is looking, under the lid
    _w = (7, 11, 14, 11, 7)[_i]
    EYE_BOXES.append(("dream", "d%d" % _i, (-_w / 2, EYE_Y + 3 + _y, EYE_Z - EYE_R - 1.5), (_w, _h, 3), "lidskin"))
for _s, _b in ((1, "prop_l"), (-1, "prop_r")):
    EYE_BOXES += [(_b, "stick" + _b, (_s * 27 - 1.1, 19.4, -33.4), (2.2, 21, 2.2), "wood"), (_b, "head" + _b, (_s * 27 - 1.7, 38.6, -34), (3.4, 4.6, 3.4), "red")]
    _hx = _s * 9.5                                       # somebody helping: over the brow, and hold of the lid
    EYE_BOXES += [("hands", "sleeve%d" % (_s > 0), (_hx - 4, 61, -44.4), (8, 14, 6), "robe"), ("hands", "arm%d" % (_s > 0), (_hx - 4, 69, -42), (8, 7, 34), "robe"), ("hands", "cuff%d" % (_s > 0), (_hx - 4.5, 59.6, -44.9), (9, 2.6, 7), "robe"), ("hands", "back%d" % (_s > 0), (_hx - 3.4, 54.6, -44.4), (6.8, 6, 3), "dead")]
    for _i in range(4):
        EYE_BOXES += [("hands", "f%d_%d" % (_i, _s > 0), (_hx - 3.6 + _i * 1.9, 49.4 + (_i in (0, 3)), -44.2), (1.5, 6, 2.2), "dead"), ("hands", "g%d_%d" % (_i, _s > 0), (_hx - 3.6 + _i * 1.9, 49.2 + (_i in (0, 3)), -42.4), (1.5, 1.6, 5), "dead")]
_dream = {0.0: [0, 0, 0], 3.0: [0, 0, 0]}
_t = 3.0
for _v in (24, -22, -20, 18, 20, -8, 26, -26, 4, 0):
    _dream[round(_t + 0.5, 2)] = _dream[round(_t, 2)]
    _dream[round(_t + 0.68, 2)] = [0, _v, 0]
    _t += 0.68
_LUP = [104, 0, 0]
EYE_MOVES = {
    "shut": {"loop": False, "hold": True, "length": round(_t + 0.2, 2), "sounds": {0.35: "snap", 0.75: "snap", 1.9: "lid"}, "bones": {
        "prop_l": {"rotation": {0.0: [0, 0, 0], 0.2: [0, 0, 0], 0.6: [0, 0, -88]}, "scale": {0.0: [1, 1, 1], 0.7: [1, 1, 1], 0.72: [0.02, 0.02, 0.02]}}, "prop_r": {"rotation": {0.0: [0, 0, 0], 0.6: [0, 0, 0], 1.0: [0, 0, 88]}, "scale": {0.0: [1, 1, 1], 1.1: [1, 1, 1], 1.12: [0.02, 0.02, 0.02]}},
        "hands": {"position": {0.0: [0, 0, 0], 0.9: [0, 0, 0], 1.2: [0, -5, 0], 1.45: [0, 7, 0], 1.7: [0, 5, 0]}},
        "lid": {"rotation": {0.0: _LUP, 0.5: _LUP, 0.8: [84, 0, 0], 1.0: [90, 0, 0], 1.3: [66, 0, 0], 1.9: [0, 0, 0], 2.05: [3, 0, 0], 2.2: [0, 0, 0]}}, "dream": {"rotation": _dream}}},
    "open": {"loop": False, "hold": True, "length": 1.8, "bones": {
        "lid": {"rotation": {0.0: [0, 0, 0], 0.3: [14, 0, 0], 0.45: [0, 0, 0], 1.2: _LUP}}, "hands": {"position": {0.0: [0, 5, 0], 0.9: [0, 5, 0], 1.3: [0, 0, 0]}},
        "prop_l": {"scale": {0.0: [0.02, 0.02, 0.02], 1.4: [0.02, 0.02, 0.02], 1.5: [1, 1, 1]}}, "prop_r": {"scale": {0.0: [0.02, 0.02, 0.02], 1.6: [0.02, 0.02, 0.02], 1.7: [1, 1, 1]}}}}}

# The Family Coat (block at f -1): there is one coat, and all of the family are in it. The three who serve stand inside it; the rest look
# out of the collar, each a different way. At night it is buttoned up, from outside, by its own sleeves, and they all look at you.
COAT_BONES = {"body": (None, (0, 0, 0)), "flap_l": ("body", (23, 36, -36)), "flap_r": ("body", (-23, 36, -36)), "arm_l": ("body", (36, 39, -42)), "arm_r": ("body", (-36, 39, -42))}
COAT_BOXES = [("body", "back", (-38, 0, 4), (76, 62, 4), "greatcoat"), ("body", "lining", (-24, 0, 2.6), (48, 60, 1.6), "satin"), ("body", "yoke", (-34, 57, -34), (68, 8, 40), "greatcoat"), ("body", "yoke_top", (-27, 65, -31), (54, 5, 34), "greatcoat"), ("body", "yoke_in", (-24, 56, -33), (48, 1.4, 36), "satin"),
              ("body", "tomb", (-30, 0, -38.4), (60, 12.6, 14), "slate"), ("body", "tomb_foot", (-32, 0, -40), (64, 3, 16), "slate_dark"), ("body", "tomb_lid", (-31, 12.6, -40.4), (62, 3, 16.4), "slate_dark"),
              ("body", "collar_b", (-19, 69, -4), (38, 14, 4), "greatcoat_dark"), ("body", "collar_f", (-10, 68, -33), (20, 3, 4), "greatcoat_dark"), ("body", "chain", (-12, 66, -35.4), (24, 1.2, 1.2), "gilt")]
COAT_BOXES += letters("body", "one", "FOR ONE", 0, 10.4, -38.9, 1.3, "slate_dark")
for _s in (-1, 1):
    def _bx(x, w):
        return x if _s > 0 else -x - w
    _q = "%d" % (_s > 0)
    COAT_BOXES += [("body", "side" + _q, (_bx(23, 15), 3, -34), (15, 56, 40), "greatcoat"), ("body", "side_in" + _q, (_bx(22.2, 1), 0, -33), (1, 57, 36), "satin"), ("body", "hem" + _q, (_bx(22.6, 16.2), 0, -34.8), (16.2, 4, 41), "greatcoat_dark"), ("body", "pocket" + _q, (_bx(26, 9), 16, -35), (9, 2.6, 1.4), "greatcoat_light"),
                   ("body", "collar_s" + _q, (_bx(16, 4), 68, -31), (4, 13, 30), "greatcoat_dark", (0, 0, -12 * _s), (_s * 18, 68, -16)), ("body", "lapel" + _q, (_bx(16, 8), 47, -37.4), (8, 19, 2.4), "greatcoat_light", (0, 0, 14 * _s), (_s * 20, 57, -36)),
                   ("body", "cap" + _q, (_bx(29, 13), 51, -40), (13, 14, 24), "greatcoat"), ("body", "upper" + _q, (_bx(31, 10.4), 36, -42), (10.4, 22, 14), "greatcoat")]
    for _i in range(3):                                  # the front of it, in folds
        COAT_BOXES.append(("flap_l" if _s > 0 else "flap_r", "fold%s%d" % (_q, _i), (_bx(_i * 7.8 - (0.6 if _i == 0 else 0), 8.2), 15.4, -37.4 + (_i % 2) * 1.2), (8.2, 43, 3), "greatcoat" if _i % 2 else "greatcoat_dark"))
    _a = "arm_l" if _s > 0 else "arm_r"
    COAT_BOXES += [(_a, "fore" + _q, (_bx(31, 10.6), 13, -46), (10.6, 28, 8), "greatcoat"), (_a, "cuff" + _q, (_bx(30.4, 11.8), 12, -46.6), (11.8, 6, 9.2), "greatcoat_dark"), (_a, "wrist" + _q, (_bx(34, 4.4), 8, -44), (4.4, 6, 4), "old_bone_dark"), (_a, "hand" + _q, (_bx(32, 8.4), 5.6, -44.4), (8.4, 4, 4.4), "old_bone")]
    for _i in range(4):
        COAT_BOXES.append((_a, "digit%s%d" % (_q, _i), (_bx(32 + _i * 2.2, 1.6), 0.6 - (_i in (1, 2)), -44), (1.6, 6, 2.6), "old_bone"))
for _i in range(4):
    COAT_BOXES += [("flap_l", "button%d" % _i, (1.4, 20 + _i * 9.6, -38.8), (4, 4, 1.6), "gilt"), ("flap_l", "eyelet%d" % _i, (2.7, 21.3 + _i * 9.6, -39.1), (1.4, 1.4, 0.6), "ink")]


def relation(n, x, y, z, w, h, turn, tilt, bone="old_bone"):
    """A head of the family: a skull on its own bone, its eyes lit only at night. turn, tilt: which way it looks by day."""
    b, e = "kin%d" % n, "look%d" % n
    COAT_BONES[b], COAT_BONES[e] = ("body", (x, y, z)), (b, (x, y + h * 0.55, z - w / 2))
    f, s, k = z - w / 2, w * 0.27, y + h * 0.44
    out = [(b, "neck%d" % n, (x - w * 0.16, y - 12, z - w * 0.12), (w * 0.32, 13, w * 0.3), "old_bone_dark"), (b, "skull%d" % n, (x - w / 2, y + h * 0.24, f), (w, h * 0.76, w), bone), (b, "jaw%d" % n, (x - w * 0.38, y, f + 0.3), (w * 0.76, h * 0.26, w * 0.7), "old_bone_dark"), (b, "nose%d" % n, (x - w * 0.08, y + h * 0.33, f - 0.2), (w * 0.16, h * 0.12, 0.5), "ink"),
           (b, "mouth%d" % n, (x - w * 0.36, y + h * 0.17, f - 0.1), (w * 0.72, h * 0.1, 0.6), "ink")]
    out += [(b, "tooth%d_%d" % (n, i), (x - w * 0.34 + i * w * 0.14, y + h * 0.17, f - 0.3), (w * 0.1, h * 0.12, 0.6), "white") for i in range(5)]
    for i in (-1, 1):
        out += [(b, "socket%d_%d" % (n, i > 0), (x + i * w * 0.24 - s / 2, k, f - 0.25), (s, h * 0.24, 0.6), "ink"), (e, "lit%d_%d" % (n, i > 0), (x + i * w * 0.24 - s * 0.24, k + h * 0.07, f - 0.6), (s * 0.48, h * 0.1, 0.5), "soul_core")]
    return out, b, e, [tilt, turn, 0]


_kin = [relation(0, 0, 72, -20, 13, 14, 38, -6), relation(1, 15, 71, -24, 11, 12, -70, 4), relation(2, -15, 72, -24, 11.5, 12.5, 64, 8), relation(3, 9, 86, -9, 11, 12, -34, -12, "bone"), relation(4, -9, 85, -9, 11, 12, 105, 0),
        relation(5, 0, 99, -7, 8, 8.6, -52, 10, "white"), relation(6, 26, 69, -14, 9, 10, -112, 0, "bone"), relation(7, -26, 69, -14, 9, 10, 120, -5)]
for _k in _kin:
    COAT_BOXES += _k[0]
COAT_BOXES += [("kin0", "hat", (-6, 85.4, -26), (12, 13, 12), "ink"), ("kin0", "brim", (-9, 84.6, -29), (18, 1.6, 18), "ink"), ("kin0", "band", (-6.3, 86.2, -26.3), (12.6, 2.4, 12.6), "satin"),
               ("kin2", "bonnet", (-21.6, 77, -28.6), (13.2, 9, 11.2), "purple"), ("kin2", "frill", (-22, 84.6, -31), (14, 1.6, 13), "linen"), ("kin1", "cap", (9, 81.6, -30), (12, 3.6, 12), "coat_b"), ("kin1", "peak", (9.6, 81.6, -33.6), (10.8, 1.2, 4), "coat_b"),
               ("kin3", "hair", (3, 95, -15), (12, 4.6, 12), "hair_c"), ("kin3", "bun", (6, 98, -9), (6, 5, 6), "hair_c"), ("kin5", "bow", (-4.4, 107, -8), (4, 3.4, 2), "red"), ("kin5", "bow_b", (0.4, 107, -8), (4, 3.4, 2), "red"), ("kin4", "cap4", (-14.6, 94.6, -14.6), (11.2, 3, 11.2), "linen_dark"), ("kin4", "tassel", (-11, 97, -6), (4, 3, 8), "linen_dark")]
_cs = {"flap_l": {"scale": {0.0: [0.16, 1, 1], 0.4: [0.16, 1, 1], 1.0: [1, 1, 1]}}, "flap_r": {"scale": {0.0: [0.16, 1, 1], 0.6: [0.16, 1, 1], 1.2: [1, 1, 1]}},
       "arm_l": {"rotation": {0.0: [0, 0, 0], 0.4: [-8, 0, 8], 1.4: [0, 0, -84], 1.7: [0, 0, -78], 1.9: [0, 0, -84], 2.2: [0, 0, -78], 2.4: [0, 0, -84]}},
       "arm_r": {"rotation": {0.0: [0, 0, 0], 0.5: [-8, 0, -8], 1.5: [0, 0, 102], 1.8: [0, 0, 96], 2.0: [0, 0, 102], 2.3: [0, 0, 96], 2.5: [0, 0, 102]}}}
_co = {"flap_l": {"scale": {0.0: [1, 1, 1], 0.7: [1, 1, 1], 1.2: [0.16, 1, 1]}}, "flap_r": {"scale": {0.0: [1, 1, 1], 0.6: [1, 1, 1], 1.1: [0.16, 1, 1]}}, "arm_l": {"rotation": {0.0: [0, 0, -84], 0.9: [0, 0, 0]}}, "arm_r": {"rotation": {0.0: [0, 0, 102], 1.0: [0, 0, 0]}}}
for _n, (_, _b, _e, _w) in enumerate(_kin):
    _t = round(2.7 + _n * 0.13, 2)
    _cs[_b] = {"rotation": {0.0: _w, _t: _w, round(_t + 0.16, 2): [0, 0, 0]}}
    _cs[_e] = {"scale": {0.0: [0.02, 0.02, 0.02], round(_t + 0.2, 2): [0.02, 0.02, 0.02], round(_t + 0.26, 2): [1, 1, 1]}}
    _co[_b] = {"rotation": {0.0: [0, 0, 0], 0.6: [0, 0, 0], round(1.0 + _n * 0.1, 2): _w}}
    _co[_e] = {"scale": {0.0: [1, 1, 1], 0.4: [1, 1, 1], 0.46: [0.02, 0.02, 0.02]}}
COAT_MOVES = {"shut": {"loop": False, "hold": True, "length": 4.0, "sounds": {0.5: "cloth", 1.0: "cloth", 1.9: "button", 2.4: "button", 2.8: "bones", 3.3: "bones"}, "bones": _cs}, "open": {"loop": False, "hold": True, "length": 2.0, "bones": _co}}

# ------------------------------------------------------------------ the Garden's destinations (0.186.0)
PAINTS.update({"clip": (62, 96, 50), "clip_dark": (46, 74, 40), "clip_light": (88, 126, 62), "marble": (206, 204, 194), "marble_dark": (166, 164, 156), "terracotta": (164, 88, 58), "terracotta_dark": (126, 64, 44), "blade": (178, 184, 194), "blade_dark": (124, 130, 142),
               "cabbage": (118, 160, 88), "cabbage_dark": (84, 126, 66), "cabbage_vein": (208, 224, 170), "parsnip": (226, 212, 176), "parsnip_dark": (188, 168, 126), "soil": (58, 42, 34), "soil_light": (78, 58, 44), "shed": (126, 104, 76), "shed_dark": (92, 74, 54),
               "hull": (92, 84, 66), "hull_dark": (68, 62, 50), "hull_light": (122, 112, 86), "husk_a": (204, 176, 150), "husk_b": (170, 130, 104), "husk_c": (188, 190, 170), "husk_d": (222, 200, 176), "chitin": (128, 70, 56), "stalk_eye": (255, 240, 190),
               "pumpgreen": (74, 100, 84), "pumpgreen_dark": (52, 72, 62), "drowned": (148, 178, 176), "drowned_dark": (108, 138, 140), "shirt": (196, 198, 186), "weed": (52, 74, 56),
               "deep0": (18, 62, 74), "deep1": (26, 82, 94), "deep2": (38, 106, 114), "deep3": (58, 134, 138), "deep4": (120, 190, 184)})
GLOW |= {"stalk_eye", "deep0", "deep1", "deep2", "deep3", "deep4"}
PLAIN |= {"clip", "clip_dark", "clip_light", "soil", "soil_light", "parsnip", "parsnip_dark", "deep0", "deep1", "deep2", "deep3", "deep4", "husk_a", "husk_b", "husk_c", "husk_d"}


def ball(bone, name, r, x, y, z, paint, other=None):
    """A thing clipped round."""
    a, b = r, r * 0.68
    return [(bone, "%s%d" % (name, i), (x - w, y - h, z - d), (2 * w, 2 * h, 2 * d), p) for i, (w, h, d, p) in enumerate(((a, b, b, paint), (b, a, b, other or paint), (b, b, a, paint)))]


def cabbage(bone, name, r, x, y, z):
    """y: where it sits. A heart, and leaves about it."""
    out = ball(bone, name + "_h", r * 0.86, x, y + r * 0.86, z, "cabbage")
    for i in range(8):                                   # laid open, the inner four standing higher
        inner = i % 2
        a, d, h, lean = i * 45 + 8, r * (0.74 if inner else 0.8), r * (1.45 if inner else 1.05), -10 if inner else -34
        out += [(bone, "%s_l%d" % (name, i), (x - r * 0.5, y + 0.4, z - d), (r, h, 1), "cabbage" if inner else "cabbage_dark", (lean, a, 0), (x, y, z)),
                (bone, "%s_t%d" % (name, i), (x - r * 0.32, y + 0.4 + h, z - d), (r * 0.64, 1.2, 1), "cabbage" if inner else "cabbage_dark", (lean, a, 0), (x, y, z)),
                (bone, "%s_v%d" % (name, i), (x - 0.6, y + 0.4, z - d - 0.4), (1.2, h * 0.9, 0.6), "cabbage_vein", (lean, a, 0), (x, y, z))]
    return out


# The Row (block at f -1): the Grower's cabbages stand in beds with glass fronts, and under each is what it grows on. At night there is
# one more bed between them: his. Then they all settle, one after another.
ROW_BONES = {"body": (None, (0, 0, 0)), "bed": ("body", (0, 0, -36)), "root0": ("body", (30.5, 42, -34)), "root1": ("body", (-30.5, 42, -34)), "root2": ("bed", (0, 42, -34))}
ROW_BOXES = []


def rooted(n, x, y, k):
    """A body of root, hung from the soil's top at y; k its size. Arms folded, knees up, and it goes to threads at the feet."""
    b, z = "root%d" % n, -36.4
    q = lambda name, dx, dy, w, h, d, p, r=None: (b, "%s%d" % (name, n), (x + dx * k - w * k / 2, y - (dy + h) * k, z - d * k / 2), (w * k, h * k, d * k), p) + (((0, 0, r), (x + dx * k, y - dy * k, z)) if r is not None else ())
    out = [q("neck", 0, 0, 4, 5, 4, "parsnip"), q("shoulders", 0, 4, 13, 4, 5, "parsnip"), q("chest", 0, 7, 10, 8, 5.4, "parsnip"), q("waist", 0, 15, 8, 4, 5, "parsnip"), q("hips", 0, 18, 10, 4, 5.6, "parsnip"),
           q("arm_a", -6, 5, 3, 10, 3.6, "parsnip_dark", 10), q("arm_b", 6, 5, 3, 10, 3.6, "parsnip_dark", -10), q("fore_a", -6.4, 14, 3, 10, 3, "parsnip", 126), q("fore_b", 6.4, 13, 3, 10, 3, "parsnip", -126)]
    for s, t in ((-1, "a"), (1, "b")):
        out += [q("thigh_" + t, s * 3, 20, 3.8, 9, 5, "parsnip", s * 16), q("shin_" + t, s * 5, 28, 3, 7, 3.8, "parsnip", -s * 24), q("foot_" + t, s * 2, 33, 3.4, 2.4, 4.4, "parsnip_dark"),
                q("thread_" + t, s * 2.6, 35, 0.9, 5, 0.9, "parsnip_dark", s * 14), q("thread2_" + t, s * 1.2, 35, 0.8, 4, 0.8, "parsnip", -s * 12), q("hair_" + t, s * 7, 11, 0.7, 5, 0.7, "parsnip_dark", s * 58), q("hair2_" + t, s * 4, 17, 0.7, 5, 0.7, "parsnip_dark", s * 64)]
    return out


def bed(bone, n, x0, w, top, z=-39.6):
    """A bed with a glass front: soil behind, a frame, the shine on the glass."""
    out = [(bone, "soil%d" % n, (x0, 0, -34.4), (w, top, 12), "soil"), (bone, "sill%d" % n, (x0 - 0.4, 0, z), (w + 0.8, 3, 18), "shed_dark"), (bone, "head%d" % n, (x0 - 0.4, top - 1.6, z), (w + 0.8, 2.4, 2.2), "shed"), (bone, "crumb%d" % n, (x0 + 1, top - 0.6, -37), (w - 2, 1.6, 14), "soil_light")]
    out += [(bone, "stile%d_%d" % (n, i), (x0 - 0.4 if i == 0 else x0 + w - 1.8, 0, z), (2.2, top + 0.8, 18), "shed") for i in (0, 1)]
    r = __import__("random").Random(490 + n)
    out += [(bone, "clod%d_%d" % (n, i), (x0 + 2 + r.random() * (w - 7), 4 + r.random() * (top - 9), -35), (1.6 + r.random() * 2.4, 1.4 + r.random() * 1.4, 1), "soil_light") for i in range(9)]
    return out


ROW_BOXES += bed("body", 0, 21, 19, 44) + bed("body", 1, -40, 19, 44) + rooted(0, 30.5, 43, 1.0) + rooted(1, -30.5, 43, 0.9) + cabbage("body", "head0", 8.4, 30.5, 44.4, -30) + cabbage("body", "head1", 7.4, -30.5, 44.4, -30)
ROW_BOXES += bed("bed", 2, -20.6, 41.2, 48, -39) + rooted(2, 0, 47, 1.12) + cabbage("bed", "head2", 10.4, 0, 48.4, -29)
ROW_BOXES += [("body", "counter", (-21, 0, -40.4), (42, 3, 15), "shed_dark"), ("body", "counter_soil", (-20, 3, -38), (40, 9.4, 12), "soil"), ("body", "counter_top", (-21, 13, -40.6), (42, 2.4, 15.4), "shed"), ("body", "counter_rail", (-21, 11.6, -40.2), (42, 1.6, 2), "shed_dark"),
              ("body", "back", (-39, 0, 4), (78, 62, 2), "shed_dark"), ("body", "beam", (-41, 60, -40), (82, 4, 5), "shed"), ("body", "ridge", (-41, 72.6, -19), (82, 3, 6), "shed_dark"), ("body", "cord", (-0.4, 52, -31), (0.8, 9, 0.8), "canvas_dark"), ("body", "lamp", (-2.8, 45, -33.2), (5.6, 6.4, 5.6), "lamp"), ("body", "lamp_cap", (-3.4, 51.2, -33.8), (6.8, 1.6, 6.8), "iron"), ("body", "lamp_foot", (-3.4, 43.8, -33.8), (6.8, 1.4, 6.8), "iron")]
for _i in range(5):                                      # seedlings, under the counter
    _x = -16 + _i * 8
    ROW_BOXES += [("body", "seed%d" % _i, (_x - 1.3, 6.4, -39), (2.6, 4.4, 1.6), "parsnip"), ("body", "seed_leg_a%d" % _i, (_x - 1.5, 3.8, -39), (1, 3, 1.2), "parsnip_dark", (0, 0, -8), (_x - 1, 6, -39)), ("body", "seed_leg_b%d" % _i, (_x + 0.5, 3.8, -39), (1, 3, 1.2), "parsnip_dark", (0, 0, 8), (_x + 1, 6, -39)),
                  ("body", "seed_arm_a%d" % _i, (_x - 2.9, 7.6, -39), (1.8, 0.9, 1.1), "parsnip_dark", (0, 0, 24), (_x - 1, 9, -39)), ("body", "seed_arm_b%d" % _i, (_x + 1.1, 7.6, -39), (1.8, 0.9, 1.1), "parsnip_dark", (0, 0, -24), (_x + 1, 9, -39))]
for _s in (-1, 1):
    ROW_BOXES += [("body", "post%d" % (_s > 0), (_s * 38.5 - 2, 0, 0), (4, 62, 4), "shed"), ("body", "strut%d" % (_s > 0), (_s * 39 - 1.4, 44, -39), (2.8, 17, 2.8), "shed"), ("body", "side%d" % (_s > 0), (_s * 39 - 1, 0, -24), (2, 46, 30), "shed_dark"),
                  ("body", "roof_f%d" % (_s > 0), (-41 if _s < 0 else 0, 64, -42), (41, 2, 27), "shed" if _s > 0 else "shed_dark", (-22, 0, 0), (0, 64, -42)), ("body", "roof_b%d" % (_s > 0), (-41 if _s < 0 else 0, 64, -17), (41, 2, 26), "shed_dark", (20, 0, 0), (0, 64, 9)), ("body", "gable_a%d" % (_s > 0), (_s * 39 - 1, 62, -36), (2, 5, 38), "shed_dark"), ("body", "gable_b%d" % (_s > 0), (_s * 39 - 1, 67, -26), (2, 4, 18), "shed_dark")]


def _settle(t, sign):
    return {"rotation": {0.0: [0, 0, 0], t: [0, 0, 0], round(t + 0.1, 2): [0, 0, 7 * sign], round(t + 0.24, 2): [0, 0, -6 * sign], round(t + 0.4, 2): [0, 0, 4 * sign], round(t + 0.6, 2): [0, 0, 0]}, "scale": {0.0: [1, 1, 1], t: [1, 1, 1], round(t + 0.2, 2): [1.06, 0.93, 1], round(t + 0.6, 2): [1, 1, 1]}}


ROW_MOVES = {
    "shut": {"loop": False, "hold": True, "length": 4.6, "sounds": {0.2: "haul", 1.1: "haul", 2.0: "earth", 2.7: "stir", 3.2: "stir", 3.8: "stir"}, "bones": {
        "bed": {"position": {0.0: [0, -72, 0], 0.2: [0, -72, 0], 1.0: [0, -36, 0], 1.15: [0, -37, 0], 2.0: [0, 0, 0], 2.1: [0, -1, 0], 2.2: [0, 0, 0]}},
        "root2": _settle(3.8, 1), "root0": _settle(2.7, -1), "root1": _settle(3.2, 1)}},
    "open": {"loop": False, "hold": True, "length": 1.6, "bones": {"bed": {"position": {0.0: [0, 0, 0], 0.2: [0, 0, 0], 1.6: [0, -72, 0]}}}}}

# The Cast-offs (block at f -1): the Ferryman's hut, under the hull of a boat. What he wears he grows out of, and he has kept the others:
# they hang on a rail, smallest first. At night they are drawn along it, and are the curtain; and something looks out of the middle one.
HUSK_X, HUSK_DAY = (26, 13, 0, -13, -26), (36.5, 31.5, 26.5, -28.5, -35)
HUT_BONES = {"body": (None, (0, 0, 0)), "stalks": ("body", (0, 44, -36))}
HUT_BOXES = []


def husk(n, x, long, skin, coat, legs, hair):
    """An empty person on a hook: flat, unlaced down the front, holes for the eyes and the mouth."""
    b, k, z = "husk%d" % n, long / 40, -38
    HUT_BONES[b] = ("body", (x, 56, z))
    top = 53 - 1
    q = lambda name, dx, dy, w, h, d, p, dz=0.0, r=None: (b, "%s%d" % (name, n), (x + dx * k - w * k / 2, top - (dy + h) * k, z + dz), (w * k, h * k, d), p) + (((0, 0, r), (x + dx * k, top - dy * k, z)) if r is not None else ())
    out = [(b, "ring%d" % n, (x - 1.2, 54.6, z - 0.6), (2.4, 2.4, 1.2), "brass"), (b, "hook%d" % n, (x - 0.5, 51, z), (1, 4, 1), "iron"),
           q("head", 0, 0, 9, 10, 1.6, skin), q("hair", 0, -0.6, 9.8, 3, 2, hair, -0.2), q("hair_s", -4.2, 2, 1.6, 5, 2, hair, -0.2), q("hair_t", 4.2, 2, 1.6, 5, 2, hair, -0.2), q("eye_a", -2.2, 3.6, 2.4, 2.8, 0.6, "ink", -0.4), q("eye_b", 2.2, 3.6, 2.4, 2.8, 0.6, "ink", -0.4), q("mouth", 0, 7, 3, 2.8, 0.6, "ink", -0.4),
           q("neck", 0, 9.6, 3.6, 2.4, 1.2, skin, 0.2), q("yoke", 0, 11.4, 12, 2.4, 1.8, coat), q("trunk", 0, 13, 10, 12, 1.6, coat), q("slit", 0, 12, 2, 12, 0.6, "ink", -0.4),
           q("arm_a", -5.4, 12, 3, 13, 1.5, coat, 0.1, -7), q("arm_b", 5.4, 12, 3, 13, 1.5, coat, 0.1, 7), q("hand_a", -7, 24.4, 3.2, 4.6, 1.2, skin, 0.2, -4), q("hand_b", 7, 24.4, 3.2, 4.6, 1.2, skin, 0.2, 4),
           q("leg_a", -2.6, 24.6, 4.6, 12, 1.4, legs, 0, -2), q("leg_b", 2.6, 24.6, 4.6, 12, 1.4, legs, 0, 2), q("foot_a", -3, 36.4, 4, 3.6, 1.2, skin, 0), q("foot_b", 3, 36.4, 4, 3.6, 1.2, skin, 0)]
    return out + [q("lace%d_" % i, 0, 13.4 + i * 3, 3.6, 0.8, 0.6, "canvas", -0.8, 18 if i % 2 else -18) for i in range(4)]


for _n, (_l, _a, _b, _c, _d) in enumerate(((25, "husk_d", "coat_b", "drab", "hair_b"), (29, "husk_b", "straw", "coat_a", "hair_a"), (35, "husk_a", "blue", "canvas_dark", "hair_c"), (32, "husk_c", "green", "stable_dark", "hair_a"), (36, "husk_d", "coat_c", "boot_black", "hair_b"))):
    HUT_BOXES += husk(_n, HUSK_X[_n], _l, _a, _b, _c, _d)
for _s in (-1, 1):                                       # its eyes, through the eyes of the middle one
    HUT_BOXES += [("stalks", "stalk%d" % (_s > 0), (_s * 1.95 - 0.7, 46.9, -44.5), (1.4, 1.4, 8), "chitin"), ("stalks", "ball%d" % (_s > 0), (_s * 1.95 - 1.9, 45.7, -47.5), (3.8, 3.8, 3.8), "ink"),
                  ("stalks", "lit%d" % (_s > 0), (_s * 1.95 - 0.9, 46.7, -47.9), (1.8, 1.8, 0.6), "stalk_eye")]
    HUT_BOXES += [("body", "post%d" % (_s > 0), (_s * 38 - 2, 0, -36), (4, 58, 4), "hull_dark"), ("body", "post_b%d" % (_s > 0), (_s * 38 - 2, 0, 2), (4, 58, 4), "hull_dark"), ("body", "oar%d" % (_s > 0), (_s * 35 - 0.8, 0, 0), (1.6, 58, 1.6), "wood", (0, 0, 5 * _s), (_s * 35, 0, 0)), ("body", "blade%d" % (_s > 0), (_s * 35 - 2.4, 42, 0.4), (4.8, 16, 0.8), "wood", (0, 0, 5 * _s), (_s * 35, 0, 0))]
    HUT_BOXES += [("body", "side%d_%d" % (_i, _s > 0), (_s * 39 - 0.8, 0.4 + _i * 9.4, -33), (1.6, 9.4, 36), "hull_dark" if _i % 2 else "hull") for _i in range(6)]
HUT_BOXES += [("body", "back%d" % _i, (-38, 0.4 + _i * 9.4, 4.4), (76, 9.4, 1.6), "hull_dark" if _i % 2 else "hull") for _i in range(6)]
HUT_BOXES += [("body", "rail", (-38, 55.2, -38), (76, 1.2, 1.2), "brass"), ("body", "gunwale", (-41, 57, -40), (82, 3.4, 48), "hull_light"), ("body", "strake_a", (-39, 60.4, -38), (78, 4, 44), "hull"), ("body", "strake_b", (-35, 64.4, -35), (70, 4, 38), "hull_dark"), ("body", "strake_c", (-29, 68.4, -31), (58, 3.4, 30), "hull"), ("body", "strake_d", (-20, 71.8, -26), (40, 2.6, 20), "hull_dark"), ("body", "keel", (-37, 72.4, -17.4), (74, 3.4, 2.8), "hull_light"), ("body", "stem_a", (36.4, 60, -17.4), (2.8, 15.8, 2.8), "hull_light"), ("body", "stem_b", (-39.2, 60, -17.4), (2.8, 15.8, 2.8), "hull_light"),
              ("body", "hole", (6, 62, -38.4), (9, 2.4, 0.8), "ink"), ("body", "patch", (-22, 61, -38.6), (9, 3.4, 0.8), "canvas_dark"),
              ("body", "crate_a", (-23, 0, -39), (22, 13, 13), "stable"), ("body", "crate_b", (1, 0, -39), (22, 13, 13), "stable"), ("body", "crate_m", (-1.4, 0, -39.3), (2.8, 13, 13.3), "stable_dark"), ("body", "plank", (-25, 13, -40.4), (50, 2.4, 15.6), "hull_light"), ("body", "cord", (15, 47, -27.4), (0.8, 10, 0.8), "iron"), ("body", "lamp", (12.4, 40, -30), (6, 6.8, 6), "lamp"), ("body", "lamp_cap", (11.8, 46.6, -30.6), (7.2, 1.6, 7.2), "iron"), ("body", "lamp_foot", (11.8, 38.8, -30.6), (7.2, 1.4, 7.2), "iron")]
for _i in range(3):
    HUT_BOXES += [("body", "slat_a%d" % _i, (-23.4, 1.4 + _i * 4, -39.5), (22.8, 2.4, 0.8), "stable_dark"), ("body", "slat_b%d" % _i, (0.6, 1.4 + _i * 4, -39.5), (22.8, 2.4, 0.8), "stable_dark")]
_hs, _ho = {}, {}
for _n in range(5):
    _d = [HUSK_DAY[_n] - HUSK_X[_n], 0, (-1.2, 0.6, 2.4, 0.4, -1.2)[_n]]
    _t = (1.5, 1.2, 0.9, 1.3, 1.6)[_n]
    _w = 1 if HUSK_DAY[_n] > 0 else -1
    _hs["husk%d" % _n] = {"position": {0.0: _d, 0.3: _d, _t: [0, 0, 0]}, "scale": {0.0: [0.42, 1, 1], 0.3: [0.42, 1, 1], _t: [1, 1, 1]}, "rotation": {0.0: [0, 0, 0], 0.4: [0, 0, 9 * _w], _t: [0, 0, 7 * _w], round(_t + 0.35, 2): [0, 0, -6 * _w], round(_t + 0.75, 2): [0, 0, 3 * _w], round(_t + 1.15, 2): [0, 0, 0]}}
    _ho["husk%d" % _n] = {"position": {0.0: [0, 0, 0], 0.4: [0, 0, 0], 1.3: _d}, "scale": {0.0: [1, 1, 1], 0.4: [1, 1, 1], 1.3: [0.42, 1, 1]}, "rotation": {0.0: [0, 0, 0], 0.5: [0, 0, -8 * _w], 1.4: [0, 0, 5 * _w], 1.8: [0, 0, 0]}}
_hs["stalks"] = {"position": {0.0: [0, 0, 10], 3.0: [0, 0, 10], 3.7: [0, 0, 3], 4.0: [0, 0, 3.6], 4.6: [0, 0, 0]}, "scale": {0.0: [0.02, 0.02, 0.02], 2.98: [0.02, 0.02, 0.02], 3.0: [1, 1, 1]}, "rotation": {0.0: [0, 0, 0], 4.6: [0, 0, 0], 5.0: [0, 6, 0], 5.6: [0, -6, 0], 6.0: [0, 0, 0]}}
_ho["stalks"] = {"position": {0.0: [0, 0, 0], 0.25: [0, 0, 10]}, "scale": {0.0: [1, 1, 1], 0.25: [1, 1, 1], 0.27: [0.02, 0.02, 0.02]}}
HUT_MOVES = {"shut": {"loop": False, "hold": True, "length": 6.0, "sounds": {0.3: "rail", 0.7: "rail", 1.1: "rail", 1.6: "cloth", 3.1: "wet"}, "bones": _hs}, "open": {"loop": False, "hold": True, "length": 1.8, "bones": _ho}}

# The Clipped (block at f -1): the Topiary's arbour, and two guests of the house in pots. She keeps their heads tidy: they are hedge. At
# night the great shears over the arch come together, through both of them, and the heads go in the baskets. By morning they have grown.
CLIP_PIVOT = (0, 63, -38)
CLIP_BONES = {"body": (None, (0, 0, 0)), "blade_l": ("body", CLIP_PIVOT), "blade_r": ("body", CLIP_PIVOT), "gate_l": ("body", (25, 16, -30)), "gate_r": ("body", (-25, 16, -30)), "guest0": ("body", (32, 36, -26)), "guest1": ("body", (-32, 36, -26))}
CLIP_BOXES = [("body", "back", (-40, 0, 1), (80, 62, 5), "clip_dark"), ("body", "lintel", (-40, 56, -34), (80, 13, 40), "clip"), ("body", "lintel_in", (-26, 54, -32), (52, 3, 34), "clip_dark"), ("body", "lintel_top", (-34, 69, -30), (68, 4, 32), "clip_light"),
              ("body", "plinth", (-26, 0, -40), (52, 3, 15), "marble_dark"), ("body", "die", (-24, 3, -38.6), (48, 9.6, 12), "marble"), ("body", "cap", (-26, 12.6, -40.4), (52, 2.8, 15.6), "marble"), ("body", "swag_a", (-19, 8.4, -39.4), (14, 1.8, 1), "marble_dark"), ("body", "swag_b", (5, 8.4, -39.4), (14, 1.8, 1), "marble_dark"), ("body", "swag_c", (-5, 6.6, -39.4), (10, 1.8, 1), "marble_dark")]
CLIP_BOXES += ball("body", "top_a", 6, 31, 76, -14, "clip_light", "clip") + ball("body", "top_b", 6, -31, 76, -14, "clip_light", "clip")
for _i, (_x, _y) in enumerate(((-29, 58), (-13, 65), (17, 64), (30, 57), (-36, 64), (8, 58))):
    CLIP_BOXES.append(("body", "sprig%d" % _i, (_x, _y, -34.8), (5, 4, 1.2), "clip_light"))
for _s, _side in ((1, "l"), (-1, "r")):
    def _bx(x, w):
        return x if _s > 0 else -x - w
    _b, _z = "blade_" + _side, -40.6 if _s > 0 else -39
    # drawn shut, points down; the handles over the pivot
    CLIP_BOXES += [(_b, "steel" + _side, (_bx(0, 7), 29, _z), (7, 34, 1.4), "blade"), (_b, "edge" + _side, (_bx(-0.6, 1.4), 24, _z - 0.1), (1.4, 38, 1.2), "white"), (_b, "taper" + _side, (_bx(0, 4.4), 22, _z), (4.4, 8, 1.4), "blade"), (_b, "point" + _side, (_bx(0, 2), 17, _z), (2, 6, 1.4), "blade"), (_b, "spine" + _side, (_bx(6, 1.8), 31, _z - 0.3), (1.8, 32, 2), "blade_dark"), (_b, "neck" + _side, (_bx(-1.4, 7), 60, _z), (7, 6, 1.6), "blade_dark"),
                   (_b, "tang" + _side, (_bx(-5, 2.4), 64, _z), (2.4, 9, 1.6), "blade_dark"), (_b, "grip" + _side, (_bx(-6, 4.4), 72, _z - 1), (4.4, 15, 3.6), "maroon"), (_b, "ferrule" + _side, (_bx(-6.3, 5), 71, _z - 1.3), (5, 2, 4.2), "brass"),
                   ("body", "hedge" + _side, (_bx(27, 13), 0, -20), (13, 58, 24), "clip"), ("body", "hedge_f" + _side, (_bx(37.4, 3), 0, -34), (3, 58, 16), "clip_dark"), ("body", "jamb" + _side, (_bx(25, 2.6), 0, -20), (2.6, 58, 22), "clip_dark")]
    for _i in range(6):                                  # the hedge that shuts behind the shears
        CLIP_BOXES += [("gate_" + _side, "g%s%d" % (_side, _i), (_bx(0, 24.4), 15.4 + _i * 6.8, -34 + (_i % 2) * 0.8), (24.4, 7, 4), ("clip", "clip_dark", "clip_light")[(_i * 2 + (_s > 0)) % 3 if _i % 3 else 0])]
    _g, _n, _x = "guest%d" % (_s < 0), "%d" % (_s < 0), _s * 32
    _coat, _shade = ("coat_a", "lacquer") if _s > 0 else ("purple", "maroon")
    CLIP_BOXES += [("body", "pot" + _n, (_x - 7, 0, -33), (14, 12, 13), "terracotta"), ("body", "pot_rim" + _n, (_x - 8, 10.6, -34), (16, 3.4, 15), "terracotta_dark"), ("body", "pot_soil" + _n, (_x - 6.8, 13.6, -32.8), (13.6, 0.8, 12.6), "soil"),
                   ("body", "waist" + _n, (_x - 5, 14, -30), (10, 7, 7), _coat), ("body", "chest" + _n, (_x - 6, 20, -30.6), (12, 12, 8), _coat), ("body", "shoulders" + _n, (_x - 7, 28.6, -30), (14, 4, 7), _coat), ("body", "front" + _n, (_x - 2, 20, -31.1), (4, 12, 1), "white"), ("body", "sash" + _n, (_x - 6.3, 18.6, -31), (12.6, 2.4, 8.6), _shade),
                   ("body", "arm_a" + _n, (_x - 8.4, 19, -29.4), (3, 13, 5), _coat, (0, 0, -4), (_x - 7, 31, -27)), ("body", "arm_b" + _n, (_x + 5.4, 19, -29.4), (3, 13, 5), _coat, (0, 0, 4), (_x + 7, 31, -27)), ("body", "fore" + _n, (_x - 7, 18.4, -33.4), (14, 3, 3), _coat), ("body", "hands" + _n, (_x - 2.6, 18, -34), (5.2, 3.6, 3.6), "white"),
                   ("body", "collar" + _n, (_x - 3.4, 32, -29.6), (6.8, 2.4, 6.4), "white"), ("body", "neck" + _n, (_x - 1.7, 33, -28), (3.4, 3, 3.4), "skin_a"), ("body", "cut" + _n, (_x - 1.7, 35.9, -28), (3.4, 0.4, 3.4), "lining"), ("body", "tie" + _n, (_x - 2.6, 31, -31.6), (5.2, 2, 1), _shade),
                   ("body", "basket" + _n, (_x - 7.4, 0, -46.6), (14.8, 6, 12), "straw"), ("body", "basket_in" + _n, (_x - 6.4, 5.6, -45.6), (12.8, 0.6, 10), "stable_dark"), ("body", "basket_rim" + _n, (_x - 7.8, 4.6, -47), (15.6, 1.2, 12.8), "canvas_dark")]
    CLIP_BOXES += [(_g, "stem" + _n, (_x - 1.4, 36, -27.8), (2.8, 3, 2.8), "root")] + ball(_g, "ball" + _n, 6.6, _x, 43.4, -26.4, "clip_light", "clip") + ([(_g, "hat", (_x - 7, 48.6, -33.4), (14, 1.2, 14), "lacquer"), (_g, "hat_top", (_x - 4.4, 49.6, -30.8), (8.8, 4, 8.8), "lacquer")] if _s > 0 else [(_g, "comb_a", (_x - 5, 47.6, -31), (10, 2.6, 2), "pearl"), (_g, "comb_b", (_x - 3, 49.8, -31), (6, 1.6, 2), "pearl")])
CLIP_BOXES += [("body", "bolt", (-2.6, 60.4, -42), (5.2, 5.2, 2), "brass"), ("body", "bracket", (-4, 61, -38), (8, 4, 6), "iron")]
_BL, _BR = [0, 0, 68], [0, 0, -68]
_fall = lambda t, s: {"position": {0.0: [0, 0, 0], t: [0, 0, 0], round(t + 0.12, 2): [-2 * s, 1.5, -5], round(t + 0.5, 2): [0, -31, -14], round(t + 0.6, 2): [0, -29.4, -14], round(t + 0.7, 2): [0, -31, -14]}, "rotation": {0.0: [0, 0, 0], t: [0, 0, 0], round(t + 0.5, 2): [-64, 0, 24 * s]}}
CLIP_MOVES = {
    "shut": {"loop": False, "hold": True, "length": 3.2, "sounds": {0.95: "snip", 1.45: "drop", 1.7: "drop", 2.0: "leaves"}, "bones": {
        "blade_l": {"rotation": {0.0: _BL, 0.3: [0, 0, 76], 0.75: [0, 0, 78], 1.0: [0, 0, 0], 1.08: [0, 0, 4], 1.2: [0, 0, 0]}}, "blade_r": {"rotation": {0.0: _BR, 0.3: [0, 0, -76], 0.75: [0, 0, -78], 1.0: [0, 0, 0], 1.08: [0, 0, -4], 1.2: [0, 0, 0]}},
        "guest0": _fall(0.86, 1), "guest1": _fall(1.1, -1),
        "gate_l": {"scale": {0.0: [0.02, 1, 0.5], 1.5: [0.02, 1, 0.5], 2.4: [1, 1, 1]}}, "gate_r": {"scale": {0.0: [0.02, 1, 0.5], 1.6: [0.02, 1, 0.5], 2.5: [1, 1, 1]}}}},
    "open": {"loop": False, "hold": True, "length": 3.0, "bones": {
        "blade_l": {"rotation": {0.0: [0, 0, 0], 0.4: [0, 0, 0], 1.3: _BL}}, "blade_r": {"rotation": {0.0: [0, 0, 0], 0.4: [0, 0, 0], 1.3: _BR}},
        "gate_l": {"scale": {0.0: [1, 1, 1], 0.9: [0.02, 1, 0.5]}}, "gate_r": {"scale": {0.0: [1, 1, 1], 0.9: [0.02, 1, 0.5]}},
        "guest0": {"scale": {0.0: [0.02, 0.02, 0.02], 1.3: [0.02, 0.02, 0.02], 2.6: [1.1, 1.1, 1.1], 2.9: [1, 1, 1]}}, "guest1": {"scale": {0.0: [0.02, 0.02, 0.02], 1.5: [0.02, 0.02, 0.02], 2.8: [1.1, 1.1, 1.1], 3.0: [1, 1, 1]}}}}}

# The Sluice (block at f -1, three wide: it stands in the Pump House's doorway): the Pumper stops pumping for the night. The gate comes
# down, the room behind it fills, and those who stopped before him come up to the glass.
SLUICE_BONES = {"body": (None, (0, 0, 0)), "gate": ("body", (0, 14, -40)), "water": ("body", (0, 14, -33)), "wheel": ("body", (0, 85, -45)), "needle": ("body", (0, 62, -46)), "float0": ("body", (-11.5, 34, -36)), "float1": ("body", (0.5, 34, -36)), "float2": ("body", (12, 34, -36))}
SLUICE_BOXES = [("water", "deep%d" % _i, (-20.4, 14 + _y, -33.4), (40.8, _h, 1.6), "deep%d" % _i) for _i, (_y, _h) in enumerate(((0, 8), (8, 10), (18, 10), (28, 9.4), (37.4, 2.6)))]
SLUICE_BOXES += [("body", "trough", (-22, 0, -41), (44, 12.6, 14), "pumpgreen"), ("body", "trough_rim", (-23, 12.6, -42), (46, 2.6, 3), "pumpgreen_dark"), ("body", "trough_top", (-22, 12.6, -39), (44, 2, 12), "pumpgreen_dark"), ("body", "trough_band_a", (-22.4, 3, -41.4), (44.8, 1.6, 1), "pumpgreen_dark"),
                 ("body", "lintel", (-24, 54, -44), (48, 5, 11), "pumpgreen"), ("body", "lintel_lip", (-24.4, 53, -44.6), (48.8, 1.6, 11.8), "pumpgreen_dark"), ("body", "head", (-26, 95, -45), (52, 5, 13), "pumpgreen"), ("body", "head_cap", (-27, 100, -46), (54, 2, 15), "pumpgreen_dark"), ("body", "screw", (-1.4, 58, -37), (2.8, 38, 2.8), "blade_dark"),
                 ("body", "axle", (-1.4, 83.6, -46), (2.8, 2.8, 9), "iron"), ("body", "pipe_a", (28, 0, -12), (6, 74, 6), "copper"), ("body", "pipe_b", (-34, 0, -12), (6, 74, 6), "copper"), ("body", "pipe_c", (-34, 68, -11.6), (68, 6, 5.4), "copper"), ("body", "flange_a", (27, 30, -13), (8, 3, 8), "copper_green"), ("body", "flange_b", (-35, 44, -13), (8, 3, 8), "copper_green")]
SLUICE_BOXES += wheel("body", "dial", 8, 0, 62, -45, 1, "brass") + wheel("body", "face", 6.5 and 6, 0, 62, -45.4, 0.6, "white") + [("body", "red", (-5, 63.4, -45.7), (3, 1.6, 0.4), "red"), ("body", "red_b", (-4.2, 65, -45.7), (2.4, 1.6, 0.4), "red"), ("needle", "hand", (-0.5, 61.4, -46), (1, 5.6, 0.5), "ink"), ("needle", "boss", (-1, 61, -46.2), (2, 2, 0.6), "ink")]
for _i in range(6):
    SLUICE_BOXES.append(("wheel", "spoke%d" % _i, (-0.8, 85, -46), (1.6, 8, 1.6), "red", (0, 0, _i * 60), (0, 85, -45)))
for _i in range(12):
    SLUICE_BOXES.append(("wheel", "rim%d" % _i, (-2.4, 92.4, -46.2), (4.8, 1.8, 2), "red", (0, 0, _i * 30), (0, 85, -45)))
SLUICE_BOXES += [("gate", "bar_b", (-20.4, 14.6, -41), (40.8, 3, 2.4), "iron"), ("gate", "bar_t", (-20.4, 51, -41), (40.8, 3.4, 2.4), "iron"), ("gate", "bar_m", (-20.4, 33.4, -40.8), (40.8, 1.6, 1.8), "iron"), ("gate", "upright_a", (-6.4, 15, -40.8), (1.6, 38, 1.8), "iron"), ("gate", "upright_b", (5.4, 15, -40.8), (1.6, 38, 1.8), "iron"),
                 ("gate", "shine_a", (-17, 40, -39.6), (1, 9, 0.4), "deep4", (0, 0, -24), (-17, 44, -39)), ("gate", "shine_b", (-14.6, 38, -39.6), (0.8, 12, 0.4), "deep4", (0, 0, -24), (-14, 44, -39)), ("gate", "shine_c", (10, 22, -39.6), (0.8, 8, 0.4), "deep3", (0, 0, -24), (10, 26, -39))]
for _s in (-1, 1):
    SLUICE_BOXES += [("body", "guide%d" % (_s > 0), (_s * 22 - 2, 0, -44), (4, 97, 11), "pumpgreen"), ("gate", "end%d" % (_s > 0), (_s * 19 - 1.5, 14.6, -41), (3, 39.6, 2.4), "iron")]
    SLUICE_BOXES += [("body", "rivet%d_%d" % (_i, _s > 0), (_s * 22 - 0.9, 6 + _i * 11, -44.7), (1.8, 1.8, 1), "brass") for _i in range(9)]
    SLUICE_BOXES += [("body", "drip%d" % (_s > 0), (_s * 14 - 0.4, 47, -42.6), (0.8, 5, 0.8), "deep4")]


def drowner(n, x, top, k, coat, legs, hair, tilt):
    """One of those who stopped: hung in the water, chin down, hair up."""
    b, z = "float%d" % n, -36.4
    q = lambda name, dx, dy, w, h, d, p, dz=0.0, r=None: (b, "%s%d" % (name, n), (x + dx * k - w * k / 2, top - (dy + h) * k, z - d / 2 + dz), (w * k, h * k, d), p) + (((0, 0, r), (x + dx * k, top - dy * k, z)) if r is not None else ())
    out = [q("face", 0, 0, 7.4, 8, 4, "drowned"), q("eyes_a", -1.8, 3.6, 1.8, 1.6, 0.6, "ink", -2.1), q("eyes_b", 1.8, 3.6, 1.8, 1.6, 0.6, "ink", -2.1), q("mouth", 0, 6, 2.2, 1.4, 0.6, "ink", -2.1), q("cap", 0, -1, 8, 2.4, 4.4, hair),
           q("neck", 0, 8, 3, 1.6, 2.4, "drowned_dark"), q("trunk", 0, 9.4, 9, 9, 4, coat), q("tail", 0, 18, 8, 2.4, 3.6, coat), q("arm_a", -5.2, 9.8, 2.6, 9, 3, coat, 0, -26), q("arm_b", 5.2, 9.8, 2.6, 9, 3, coat, 0, 30), q("hand_a", -9.4, 17.6, 2.4, 3.6, 2, "drowned", 0, -12), q("hand_b", 10, 17.2, 2.4, 3.6, 2, "drowned", 0, 14),
           q("leg_a", -2.2, 19.6, 3.4, 11, 3, legs, 0, -4), q("leg_b", 2.2, 19.6, 3.4, 9.4, 3, legs, 0.4, 7), q("foot_a", -3, 30.4, 2.6, 4, 2.4, "drowned", 0, -4), q("foot_b", 3.4, 28.8, 2.6, 4, 2.4, "drowned", 0.4, 8)]
    return out + [q("lock%d_" % i, -3 + i * 1.5, -5.6 + abs(i - 2), 1, 5.6, 1.4, hair, 0.3, (i - 2) * -10) for i in range(5)]


SLUICE_BOXES += drowner(0, -11.5, 44, 0.8, "shirt", "coat_a", "weed", 0) + drowner(1, 0.5, 47, 0.86, "coat_b", "stable_dark", "ink", 0) + drowner(2, 12, 42, 0.76, "shirt", "drab", "hair_a", 0)
_GUP, _DN = [0, 40, 0], [0, -62, 0]
SLUICE_MOVES = {
    "shut": {"loop": False, "hold": True, "length": 9.4, "sounds": {0.2: "winch", 0.8: "winch", 1.4: "gate", 1.8: "fill", 2.6: "fill", 3.6: "bubbles", 4.6: "bubbles"}, "bones": {
        "wheel": {"rotation": {0.0: [0, 0, 0], 0.2: [0, 0, 0], 1.4: [0, 0, -420]}},
        "gate": {"position": {0.0: _GUP, 0.2: _GUP, 0.8: [0, 18, 0], 0.9: [0, 18, 0], 1.4: [0, 0, 0]}},
        "water": {"scale": {0.0: [1, 0.02, 0.4], 1.6: [1, 0.02, 0.4], 1.7: [1, 0.05, 1], 3.6: [1, 1, 1]}}, "needle": {"rotation": {0.0: [0, 0, -110], 1.6: [0, 0, -110], 3.4: [0, 0, 40], 3.6: [0, 0, 28], 3.8: [0, 0, 36]}},
        "float0": {"position": {0.0: _DN, 2.8: _DN, 4.6: [0, 1.5, 0], 5.6: [0, -1, 0], 7.0: [0, 1, 0], 8.4: [0, 0, 0]}, "rotation": {0.0: [0, 0, 5], 5.0: [0, 0, 5], 7.0: [0, 0, -4], 9.0: [0, 0, 0]}},
        "float1": {"position": {0.0: _DN, 3.3: _DN, 5.4: [0, 1.5, 0], 6.6: [0, -1, 0], 8.0: [0, 0, 0]}, "rotation": {0.0: [0, 0, -6], 5.4: [0, 0, -6], 7.4: [0, 0, 3], 9.2: [0, 0, 0]}},
        "float2": {"position": {0.0: _DN, 3.0: _DN, 5.0: [0, 2, 0], 6.2: [0, -1, 0], 7.6: [0, 1, 0], 9.0: [0, 0, 0]}, "rotation": {0.0: [0, 0, 7], 5.0: [0, 0, 7], 7.0: [0, 0, -3], 9.0: [0, 0, 0]}}}},
    "open": {"loop": False, "hold": True, "length": 2.6, "bones": {
        "float0": {"position": {0.0: [0, 0, 0], 1.0: _DN}}, "float1": {"position": {0.0: [0, 0, 0], 0.9: _DN}}, "float2": {"position": {0.0: [0, 0, 0], 1.0: _DN}},
        "water": {"scale": {0.0: [1, 1, 1], 0.2: [1, 1, 1], 1.4: [1, 0.05, 1], 1.45: [1, 0.02, 0.4]}}, "needle": {"rotation": {0.0: [0, 0, 36], 1.4: [0, 0, -110]}},
        "gate": {"position": {0.0: [0, 0, 0], 1.4: [0, 0, 0], 2.5: _GUP}}, "wheel": {"rotation": {0.0: [0, 0, 0], 1.4: [0, 0, 0], 2.5: [0, 0, 360]}}}}}

# ------------------------------------------------------------------ the Foundry's destinations (0.186.0)
# All four are three wide (x -24..24): each stands in an opening of the building it is in, its front a hair before the wall's.
PAINTS.update({"tin": (176, 180, 186), "tin_dark": (134, 138, 146), "tin_light": (210, 214, 218), "tin_gold": (196, 160, 84), "tin_gold_dark": (150, 118, 58), "tin_red": (176, 42, 40), "tin_cream": (236, 224, 188), "pale_skin": (206, 184, 164), "overall": (72, 88, 112), "overall_dark": (54, 66, 86),
               "crib": (74, 98, 92), "crib_dark": (50, 68, 64), "crib_light": (98, 126, 118), "satin_red": (150, 34, 44), "card": (232, 224, 200), "hair_black": (36, 30, 34),
               "office": (208, 198, 164), "office_dark": (172, 160, 126), "office_green": (46, 78, 64), "office_green_dark": (34, 58, 48), "cut": (178, 48, 52), "cut_dark": (138, 32, 40), "marrow": (236, 226, 202), "sig_red": (255, 66, 48),
               "crust_iron": (52, 46, 48), "crust_iron_b": (64, 56, 56), "firebrick": (92, 58, 48), "firebrick_dark": (66, 42, 38), "headiron": (86, 84, 90), "headiron_dark": (58, 56, 62), "caught_iron": (138, 128, 126), "molten": (255, 150, 48), "molten_light": (255, 222, 120), "molten_dark": (226, 92, 28)})
GLOW |= {"sig_red", "molten", "molten_light", "molten_dark"}
PLAIN |= {"tin", "tin_gold", "cut", "cut_dark", "crust_iron", "crust_iron_b", "molten", "molten_light", "molten_dark", "satin_red"}
for _c, _g in {"H": ("101", "101", "111", "101", "101"), "A": ("010", "101", "111", "101", "101"), "D": ("110", "101", "101", "101", "110"), "S": ("011", "100", "010", "001", "110"), "L": ("100", "100", "100", "100", "111")}.items():
    GLYPHS.setdefault(_c, _g)


def drum(bone, name, r, x0, w, cy, cz, paint, other=None):
    """A roll lying across the front."""
    return [(bone, "%s%d" % (name, i), (x0, cy - r, cz - r * 0.42), (w, 2 * r, 2 * r * 0.42), (other or paint) if i % 2 else paint, (i * 45, 0, 0), (0, cy, cz)) for i in range(4)]


# The Tin (block at f -1): the Cook serves out of an opened tin as tall as the hatch, and the rest of the shift are packed in it behind
# him, head to foot. At night the key turns, the lid rolls down again, and somebody in there knocks.
TIN_BONES = {"body": (None, (0, 0, 0)), "lid": ("body", (0, 63, -40)), "roll": ("body", (0, 63, -42)), "dent0": ("body", (12, 31, -40)), "dent1": ("body", (-11, 29, -40)), "dent2": ("body", (1, 23, -40))}
TIN_BOXES = [("body", "back", (-22, 0, 5), (44, 66, 1.6), "tin_gold"), ("body", "top", (-23, 65, -39), (46, 2, 45), "tin"), ("body", "top_in", (-21, 63.6, -36), (42, 1.4, 40), "tin_gold_dark"), ("body", "floor", (-22, 0, -38), (44, 1, 43), "tin_gold_dark"),
             ("body", "strip", (-22, 1, -39.6), (44, 12.4, 1.6), "tin_red"), ("body", "strip_rim", (-22, 0, -40.4), (44, 1.6, 2), "tin_light"), ("body", "strip_top", (-22, 13, -41), (44, 2.4, 3), "tin_light"), ("body", "serve", (-22, 13.6, -39), (44, 1.8, 13), "tin"),
             ("body", "head_rim", (-22, 63, -40.4), (44, 4, 2.4), "tin_light"), ("body", "lamp", (-2.4, 55.6, -31), (4.8, 5, 4.8), "lamp"), ("body", "lamp_cap", (-3, 60.4, -31.6), (6, 3.4, 6), "iron")]
TIN_BOXES += letters("body", "brand", "HANDS", 0, 11.8, -40.2, 1.5, "tin_cream") + letters("body", "in", "IN", 5.6, 3.9, -40.2, 0.5, "tin_cream") + letters("body", "oil", "OIL", -4, 3.9, -40.2, 0.5, "tin_cream")
for _s in (-1, 1):
    TIN_BOXES += [("body", "side%d" % (_s > 0), (_s * 22.8 - 1, 0, -38), (2, 66, 44), "tin"), ("body", "side_in%d" % (_s > 0), (_s * 21.5 - 0.4, 1, -37), (0.8, 63, 42), "tin_gold"), ("body", "rim%d" % (_s > 0), (_s * 22.4 - 1.6, 0, -40.6), (3.2, 67, 2.6), "tin_light"),
                  ("body", "corner%d" % (_s > 0), (_s * 20 - 1.6, 60, -39.8), (3.2, 3.4, 1.6), "tin"), ("body", "corner_b%d" % (_s > 0), (_s * 20 - 1.6, 15, -39.8), (3.2, 2.4, 1.6), "tin")]


def packed(n, x, up, skin, hair, coat, legs):
    """One of the shift, flat on their back in the tin: head up, or head down."""
    out, z = [], -1.0
    def q(name, dx, y, w, h, d, p, dz=0.0):                # y from the feet
        out.append(("body", "%s%d" % (name, n), (x + (dx if up else -dx) - w / 2, (1.4 + y) if up else (62.6 - y - h), z + dz), (w, h, d), p))
    q("boots", 0, 0, 9, 5, 6, "boot_black", -1); q("legs", 0, 5, 9, 20, 5, legs); q("split", 0, 5, 0.8, 17, 0.6, "ink", -0.3); q("trunk", 0, 25, 10, 20, 5.4, coat, -0.4); q("bib", 0, 30, 6, 10, 0.6, legs, -0.8)
    q("arm_a", -3.9, 26, 2.4, 17, 2, coat, -1.6); q("arm_b", 3.9, 26, 2.4, 17, 2, coat, -1.6); q("hand_a", -2.6, 24, 3.6, 3, 2, skin, -1.8); q("hand_b", 2.6, 24, 3.6, 3, 2, skin, -1.8)
    q("neck", 0, 45, 4, 2, 4, skin); q("face", 0, 47, 8, 9, 5, skin, -0.6); q("hair", 0, 54, 8.6, 3, 5.4, hair, -0.8); q("eye_a", -2, 50.4, 2, 2, 0.5, "white", -0.9); q("eye_b", 2, 50.4, 2, 2, 0.5, "white", -0.9); q("pupil_a", -2, 50.9, 0.9, 1, 0.5, "ink", -1.1); q("pupil_b", 2, 50.9, 0.9, 1, 0.5, "ink", -1.1); q("mouth", 0, 48.2, 3, 1, 0.5, "ink", -0.9)
    return out


for _n, (_a, _b, _c, _d) in enumerate((("pale_skin", "hair_a", "tin_cream", "overall"), ("skin_b", "hair_black", "coat_b", "overall_dark"), ("pale_skin", "hair_b", "overall", "drab"), ("skin_a", "hair_c", "tin_cream", "overall_dark"))):
    TIN_BOXES += packed(_n, 16 - _n * 10.7, _n % 2 == 0, _a, _b, _c, _d)
TIN_BOXES += drum("roll", "curl", 4.6, -20.5, 41, 63, -42, "tin_light", "tin") + [("roll", "slot", (-21, 62.4, -42.6), (47, 1.2, 1.2), "iron"), ("roll", "shank", (24, 61.8, -43), (6, 2.4, 2), "iron"), ("roll", "bow_a", (29, 56.4, -43), (2, 13, 2), "iron"), ("roll", "bow_b", (35, 56.4, -43), (2, 13, 2), "iron"), ("roll", "bow_c", (29, 67.4, -43), (8, 2, 2), "iron"), ("roll", "bow_d", (29, 56.4, -43), (8, 2, 2), "iron")]
TIN_BOXES += [("lid", "sheet", (-20.8, 15.4, -40), (41.6, 47.6, 1.2), "tin"), ("lid", "badge", (-13, 38, -40.4), (26, 21, 0.6), "tin_red"), ("lid", "badge_b", (-15, 41, -40.3), (30, 15, 0.5), "tin_red"), ("lid", "face", (-6, 41, -40.9), (12, 12, 0.6), "tin_cream"), ("lid", "cap", (-7, 52, -41.1), (14, 4, 0.8), "overall"), ("lid", "peak", (-8, 51, -41.4), (16, 1.4, 1), "overall_dark"),
              ("lid", "wink_a", (-4, 47.6, -41.2), (2.4, 2.4, 0.5), "ink"), ("lid", "wink_b", (1.6, 47.6, -41.2), (2.4, 2.4, 0.5), "ink"), ("lid", "smile", (-3.6, 43.2, -41.2), (7.2, 1.2, 0.5), "ink"), ("lid", "smile_a", (-4.6, 44.2, -41.2), (1.2, 1.4, 0.5), "ink"), ("lid", "smile_b", (3.4, 44.2, -41.2), (1.2, 1.4, 0.5), "ink")]
for _i in range(4):
    TIN_BOXES.append(("lid", "score%d" % _i, (-18, 18 + _i * 4.6, -40.4), (36, 1, 0.6), "tin_dark"))
for _n, (_x, _y, _r) in enumerate(((12, 31, 6), (-11, 29, 7), (1, 23, 5))):     # what knocks
    TIN_BOXES += wheel("dent%d" % _n, "bump%d" % _n, _r, _x, _y, -41, 1.2, "tin_dark", 1) + wheel("dent%d" % _n, "bump_b%d" % _n, _r - 2, _x, _y, -42.2, 1.4, "tin", 1) + wheel("dent%d" % _n, "bump_c%d" % _n, _r - 4, _x, _y, -43.2, 1.2, "tin_light", 1)


def _knock(t):
    return {"scale": {0.0: [0.02, 0.02, 0.02], t: [0.02, 0.02, 0.02], round(t + 0.07, 2): [1.15, 1.15, 1.5], round(t + 0.2, 2): [1, 1, 1]}, "position": {0.0: [0, 0, 4], t: [0, 0, 4], round(t + 0.07, 2): [0, 0, 0]}}


TIN_MOVES = {
    "shut": {"loop": False, "hold": True, "length": 5.2, "sounds": {0.2: "key", 0.7: "key", 1.2: "key", 1.7: "key", 2.2: "lidshut", 3.2: "bang", 3.9: "bang", 4.3: "bang"}, "bones": {
        "lid": {"scale": {0.0: [1, 0.02, 1], 0.2: [1, 0.02, 1], 2.2: [1, 1, 1]}},
        "roll": {"position": {0.0: [0, 0, 0], 0.2: [0, 0, 0], 2.2: [0, -47, 0.6]}, "rotation": {0.0: [0, 0, 0], 0.2: [0, 0, 0], 2.2: [900, 0, 0]}, "scale": {0.0: [1, 1, 1], 0.2: [1, 1, 1], 2.2: [1, 0.42, 0.42]}},
        "dent0": _knock(3.2), "dent1": _knock(3.9), "dent2": _knock(4.3)}},
    "open": {"loop": False, "hold": True, "length": 1.8, "bones": {
        "dent0": {"scale": {0.0: [1, 1, 1], 0.2: [0.02, 0.02, 0.02]}, "position": {0.0: [0, 0, 0], 0.2: [0, 0, 4]}}, "dent1": {"scale": {0.0: [1, 1, 1], 0.2: [0.02, 0.02, 0.02]}, "position": {0.0: [0, 0, 0], 0.2: [0, 0, 4]}}, "dent2": {"scale": {0.0: [1, 1, 1], 0.2: [0.02, 0.02, 0.02]}, "position": {0.0: [0, 0, 0], 0.2: [0, 0, 4]}},
        "lid": {"scale": {0.0: [1, 1, 1], 0.2: [1, 1, 1], 1.8: [1, 0.02, 1]}}, "roll": {"position": {0.0: [0, -47, 0.6], 0.2: [0, -47, 0.6], 1.8: [0, 0, 0]}, "rotation": {0.0: [900, 0, 0], 0.2: [900, 0, 0], 1.8: [0, 0, 0]}, "scale": {0.0: [1, 0.42, 0.42], 0.2: [1, 0.42, 0.42], 1.8: [1, 1, 1]}}}}}

# The Crib (block at f -1): the Cribman keeps everybody in drawers, and serves from the gap where some are pushed back. At night they are
# run out past him, one at a time, until there is no gap. Then the long one opens a little. It has a card on it already.
CRIB_BONES = {"body": (None, (0, 0, 0))}
CRIB_BOXES = [("body", "back", (-23, 0, 4), (46, 92, 3), "crib_dark"), ("body", "shelf", (-22, 54, -38), (44, 2.4, 42), "crib_dark"), ("body", "mid", (-22, 69.4, -38), (44, 2, 42), "crib_dark"), ("body", "crown", (-25, 91, -41), (50, 4, 49), "crib"), ("body", "crown_b", (-23, 95, -38), (46, 2, 43), "crib_dark"),
              ("body", "plinth", (-24, 0, -39.4), (48, 3, 12), "crib_dark"), ("body", "tray", (-21.6, 3.6, -41.4), (43.2, 9.4, 14), "crib_light"), ("body", "tray_in", (-20, 4.6, -41.8), (40, 7.4, 0.6), "crib"), ("body", "bench", (-23.6, 13, -41), (47.2, 2.4, 15), "box_wood"),
              ("body", "lamp", (-2.4, 46.6, -33), (4.8, 5, 4.8), "lamp"), ("body", "lamp_cap", (-3, 51.4, -33.6), (6, 2.8, 6), "iron")]
for _s in (-1, 1):
    CRIB_BOXES += [("body", "side%d" % (_s > 0), (_s * 23 - 1, 0, -39.6), (2, 92, 46), "crib"), ("body", "stile%d" % (_s > 0), (_s * 22.8 - 1.2, 0, -40.6), (2.4, 92, 2), "crib_light"), ("body", "tray_pull%d" % (_s > 0), (_s * 11 - 3, 8.6, -43), (6, 1.6, 1.8), "brass"), ("body", "tray_card%d" % (_s > 0), (_s * 11 - 3, 5.2, -42.2), (6, 2.6, 0.5), "card")]


def drawer(bone, n, x, y, w, h, z0, z1, card=True):
    """A drawer seen from the front (its front at z0), open at the top, running back to z1."""
    d = z1 - z0
    out = [(bone, "front%s" % n, (x - w / 2, y, z0), (w, h, 1.8), "crib_light"), (bone, "panel%s" % n, (x - w / 2 + 1, y + 1, z0 - 0.4), (w - 2, h - 2, 0.6), "crib"), (bone, "base%s" % n, (x - w / 2 + 1, y + 0.6, z0 + 1), (w - 2, 1, d - 1), "box_dark"),
           (bone, "wall_a%s" % n, (x - w / 2 + 0.6, y + 0.6, z0 + 1), (1, h * 0.7, d - 1), "crib_dark"), (bone, "wall_b%s" % n, (x + w / 2 - 1.6, y + 0.6, z0 + 1), (1, h * 0.7, d - 1), "crib_dark"), (bone, "pull%s" % n, (x - 2.4, y + h * 0.3, z0 - 2), (4.8, 1.4, 1.8), "brass")]
    return out + ([(bone, "card%s" % n, (x - 3.4, y + h * 0.56, z0 - 0.8), (6.8, 3, 0.5), "card"), (bone, "ink%s" % n, (x - 2.4, y + h * 0.56 + 1.1, z0 - 1), (4.4, 0.7, 0.4), "ink")] if card else [])


_AJAR = (9, 5, 12, 6, 11, 8)
for _n in range(6):                                       # over his head: these stand open by day
    _x, _y = 14.6 - (_n % 3) * 14.6, 56.6 + (_n // 3) * 14.8
    CRIB_BONES["up%d" % _n] = ("body", (_x, _y, -39))
    CRIB_BOXES += drawer("up%d" % _n, "u%d" % _n, _x, _y, 13.8, 12.4, -39.4, -16)
    _b, _t = "up%d" % _n, _y + 12.4
    if _n == 0:                                           # a hand, over the edge
        CRIB_BOXES += [(_b, "palm", (_x - 4, _t - 3, -37), (8, 4, 6), "pale_skin")] + [(_b, "finger%d" % _i, (_x - 4 + _i * 2.1, _t + 0.2, -41), (1.7, 1.6, 5), "pale_skin") for _i in range(4)] + [(_b, "finger_t%d" % _i, (_x - 4 + _i * 2.1, _t - 4 + (_i in (1, 2)) * -0.8, -41.2), (1.7, 4.6, 1.5), "pale_skin") for _i in range(4)]
    elif _n == 1:                                         # hair
        CRIB_BOXES += [(_b, "scalp", (_x - 5, _t - 4, -37), (10, 6, 9), "hair_a")] + [(_b, "lock%d" % _i, (_x - 5 + _i * 2.6, _t - 7 - (_i % 2) * 2, -40.8), (2, 9 + (_i % 2) * 2, 1.4), "hair_a") for _i in range(4)] + [(_b, "lock_t%d" % _i, (_x - 5 + _i * 2.6, _t + 0.4, -40.8), (2, 1.6, 6), "hair_a") for _i in range(4)]
    elif _n == 2:                                         # somebody's head, as far as the eyes
        CRIB_BOXES += [(_b, "brow", (_x - 4.4, _t - 6, -36.6), (8.8, 11, 8.6), "skin_b"), (_b, "browhair", (_x - 4.8, _t + 3.6, -37), (9.6, 3, 9.4), "hair_black"), (_b, "look_a", (_x - 3.4, _t + 0.4, -37), (2.4, 2.4, 0.6), "white"), (_b, "look_b", (_x + 1, _t + 0.4, -37), (2.4, 2.4, 0.6), "white"), (_b, "pup_a", (_x - 2.6, _t + 0.4, -37.4), (1, 1.6, 0.6), "ink"), (_b, "pup_b", (_x + 1.8, _t + 0.4, -37.4), (1, 1.6, 0.6), "ink")]
    elif _n == 3:                                         # a foot
        CRIB_BOXES += [(_b, "sole", (_x - 3, _t - 6, -34), (6, 12, 4), "pale_skin")] + [(_b, "toe%d" % _i, (_x - 3 + _i * 1.25, _t + 5.6 - _i * 0.3, -34.6), (1.1, 1.8, 3), "pale_skin") for _i in range(5)]
    elif _n == 4:                                         # teeth
        CRIB_BOXES += [(_b, "plate", (_x - 4.4, _t - 2, -36), (8.8, 2.4, 6), "lip")] + [(_b, "tooth%d" % _i, (_x - 4.2 + _i * 1.7, _t + 0.2, -36.4), (1.4, 2.6, 1.4), "white") for _i in range(5)]
    else:                                                 # an arm, folded to fit
        CRIB_BOXES += [(_b, "sleeve", (_x - 4, _t - 4, -35), (4, 10, 4.4), "overall"), (_b, "elbow", (_x - 4, _t + 4, -35), (9, 3.6, 4.4), "overall")]
_RUN = {"a": (14.6, 41.6), "b": (0, 41.6), "c": (-14.6, 41.6), "e": (14.6, 16), "f": (0, 16), "g": (-14.6, 16)}
for _k, (_x, _y) in _RUN.items():                         # and these are the ones that are run out past him
    CRIB_BONES["run_" + _k] = ("body", (_x, _y, 3.6))
    CRIB_BOXES += drawer("run_" + _k, _k, _x, _y, 13.8, 12, -39.4, 3.6)
CRIB_BONES["run_d"] = ("body", (0, 28.8, 3.6))
CRIB_BOXES += drawer("run_d", "d", 0, 28.8, 43, 12, -39.4, 3.6, False) + [("run_d", "lining", (-20, 30.4, -37), (40, 1, 40), "satin_red"), ("run_d", "pillow", (12, 31, -35), (7, 2.4, 20), "white"), ("run_d", "bigcard", (-11, 30.4, -40.4), (22, 9, 0.6), "card")] + letters("run_d", "you", "YOU", 0, 39, -40.8, 1.4, "ink")
CRIB_BOXES = [b for b in CRIB_BOXES if b[1] != "pulld"] + [("run_d", "pull_l", (13, 34, -41.6), (5, 1.6, 1.8), "brass"), ("run_d", "pull_r", (-18, 34, -41.6), (5, 1.6, 1.8), "brass")]
_cs, _co = {}, {}
for _n in range(6):
    _t = 0.2 + _n * 0.13
    _cs["up%d" % _n] = {"position": {0.0: [0, 0, -_AJAR[_n]], round(_t, 2): [0, 0, -_AJAR[_n]], round(_t + 0.16, 2): [0, 0, 0]}}
    _co["up%d" % _n] = {"position": {0.0: [0, 0, 0], round(0.7 + _n * 0.12, 2): [0, 0, 0], round(1.0 + _n * 0.12, 2): [0, 0, -_AJAR[_n]]}}
_order, _csnd = ("e", "c", "f", "a", "g", "b"), {0.3: "drawer", 0.6: "drawer", 0.9: "drawer"}
for _i, _k in enumerate(_order):
    _t = round(1.2 + _i * 0.26, 2)
    _cs["run_" + _k] = {"scale": {0.0: [1, 1, 0.03], _t: [1, 1, 0.03], round(_t + 0.22, 2): [1, 1, 1.03], round(_t + 0.3, 2): [1, 1, 1]}}
    _co["run_" + _k] = {"scale": {0.0: [1, 1, 1], round(0.3 + _i * 0.08, 2): [1, 1, 1], round(0.6 + _i * 0.08, 2): [1, 1, 0.03]}}
    _csnd[round(_t + 0.2, 2)] = "drawer"
_cs["run_d"] = {"scale": {0.0: [1, 1, 0.03], 2.9: [1, 1, 0.03], 3.4: [1, 1, 1]}, "position": {0.0: [0, 0, 0], 4.2: [0, 0, 0], 5.6: [0, 0, -13]}}
_co["run_d"] = {"scale": {0.0: [1, 1, 1], 0.3: [1, 1, 1], 0.7: [1, 1, 0.03]}, "position": {0.0: [0, 0, -13], 0.3: [0, 0, 0]}}
_csnd.update({3.4: "drawer", 4.3: "creak"})
CRIB_MOVES = {"shut": {"loop": False, "hold": True, "length": 5.6, "sounds": _csnd, "bones": _cs}, "open": {"loop": False, "hold": True, "length": 1.8, "bones": _co}}

# The Six-Fifteen (block at f -1): it went through the Foreman, and it went through his office. Where the office is cut it is as he is
# inside. The shutters come down in slices too, from one side and the other; then the train goes by, and none of it is quite in line.
OFFICE_BONES = {"body": (None, (0, 0, 0)), "s1": ("body", (0, 16, -16)), "s2": ("body", (0, 30, -16)), "s3": ("body", (0, 44, -16)), "s4": ("body", (0, 58, -16)), "sh1": ("s1", (20, 16, -39)), "sh2": ("s2", (-20, 30, -39)), "sh3": ("s3", (20, 44, -39)), "arm": ("s4", (15, 97, -22)), "eye": ("s4", (15, 97, -26))}
OFFICE_BOXES = [("body", "base", (-24, 0, -40.4), (48, 13.6, 14), "office_green"), ("body", "base_rail", (-24.4, 11, -41), (48.8, 2.6, 1.4), "office_green_dark"), ("body", "base_foot", (-24.4, 0, -41), (48.8, 2.6, 1.4), "office_green_dark"), ("body", "base_skin", (-24.2, 13, -40.8), (48.4, 1.2, 14.8), "office"),
                ("body", "base_back", (-24, 0, 3), (48, 15, 3), "office_dark"), ("body", "base_floor", (-24, 0, -27), (48, 0.8, 31), "office_green_dark"), ("body", "base_cut", (-23.2, 13.6, -39.8), (46.4, 1.6, 12.8), "cut")]
OFFICE_BOXES += wheel("body", "bone_a", 3, 16, -33.4, 14.8, 0.9, "marrow", 1, True) + wheel("body", "core_a", 1.4 and 1, 16, -33.4, 15.4, 0.6, "cut_dark", 1, True) + wheel("body", "bone_b", 3, -16, -33.4, 14.8, 0.9, "marrow", 1, True) + wheel("body", "core_b", 1, -16, -33.4, 15.4, 0.6, "cut_dark", 1, True)
for _i in range(5):
    OFFICE_BOXES.append(("body", "groove%d" % _i, (-19 + _i * 9, 3, -40.8), (1, 7.6, 0.6), "office_green_dark"))
for _n in (1, 2, 3):
    _b, _y = "s%d" % _n, 2 + 14 * _n
    for _s in (-1, 1):
        OFFICE_BOXES += [(_b, "jamb%d%d" % (_n, _s > 0), (_s * 22 - 2.4, _y, -40.8), (4.8, 12, 46), "office"), (_b, "jamb_cut%d%d" % (_n, _s > 0), (_s * 22 - 1.8, _y + 12, -40.2), (3.6, 2, 45), "cut"), (_b, "jamb_bone%d%d" % (_n, _s > 0), (_s * 22 - 1, _y + 12.3, -41), (2, 1.4, 1.4), "marrow"),
                         (_b, "jamb_in%d%d" % (_n, _s > 0), (_s * 19.4 - 0.4, _y + 12.3, -38), (0.8, 1.4, 42), "cut_dark"), (_b, "trim%d%d" % (_n, _s > 0), (_s * 20.4 - 1, _y, -41.4), (2, 12, 1), "office_green")]
    OFFICE_BOXES += [(_b, "wall%d" % _n, (-20, _y, 3), (40, 12, 3), "office_dark"), (_b, "wall_cut%d" % _n, (-20, _y + 12, 3.4), (40, 2, 2.4), "cut")]
    OFFICE_BOXES += [(_b, "wall_bone%d_%d" % (_n, _i), (-14 + _i * 12, _y + 12.3, 2.8), (3, 1.4, 1), "marrow") for _i in range(3)]
    _h = "sh%d" % _n                                      # its shutter
    OFFICE_BOXES += [(_h, "slat%d_%d" % (_n, _i), (-20, _y + _i * 3, -39.6 - (_i % 2) * 0.6), (40, 3, 1.8), "office_green" if _i % 2 else "office_green_dark") for _i in range(4)]
    OFFICE_BOXES += [(_h, "slat_cut%d" % _n, (-20, _y + 12, -39), (40, 2, 3), "cut")] + [(_h, "slat_bone%d_%d" % (_n, _i), (-15 + _i * 12, _y + 12.2, -39.5), (3.4, 1.6, 1), "marrow") for _i in range(3)]
OFFICE_BOXES += [("s4", "fascia", (-24.4, 58, -41.4), (48.8, 9, 47), "office"), ("s4", "fascia_in", (-20, 57.6, -36), (40, 0.6, 38), "office_dark"), ("s4", "board", (-17, 59.4, -42.2), (34, 6.4, 1), "office_green_dark"), ("s4", "eave", (-27, 67, -46), (54, 2.4, 54), "office_green"), ("s4", "roof", (-23, 69.4, -40), (46, 4, 42), "slate"), ("s4", "roof_b", (-17, 73.4, -33), (34, 4, 28), "slate_dark"),
                 ("s4", "lamp", (-2.4, 51, -31), (4.8, 4.4, 4.8), "lamp"), ("s4", "lamp_cap", (-3, 55.2, -31.6), (6, 2.6, 6), "iron")]
OFFICE_BOXES += [("s4", "valance%d" % _i, (-27 + _i * 6, 65.8 - (_i % 2) * 0.4, -46.2), (6, 2, 1), "office" if _i % 2 else "office_green") for _i in range(9)]
OFFICE_BOXES += [("s4", "sign%d" % _i, (_x, _y, -42.8), (_w, _h, 0.6), "office") for _i, (_x, _y, _w, _h) in enumerate((   # 6 15
    (8, 60, 1.2, 5.2), (4.4, 60, 1.2, 2.8), (4.4, 60, 4.8, 1), (4.4, 62, 4.8, 1), (4.4, 64.2, 4.8, 1), (-1, 60, 1.2, 5.2), (-0.2, 64, 1.2, 1), (-7, 60, 1.2, 2.8), (-7, 60, 4.8, 1), (-7, 62, 4.8, 1), (-7, 64.2, 4.8, 1), (-3.4, 62, 1.2, 3.2)))]
OFFICE_BOXES += [("s4", "post", (13.6, 76, -23.4), (2.8, 28, 2.8), "white"), ("s4", "post_cap", (13, 104, -24), (4, 3, 4), "red"), ("s4", "post_iron", (13, 76, -24), (4, 3, 4), "iron"), ("arm", "blade", (-13, 95, -25.6), (26, 5, 1.2), "red"), ("arm", "blade_bar", (-7, 95, -26), (3, 5, 0.6), "white"), ("arm", "spect", (15, 93.6, -25.8), (7, 8, 1.4), "iron")] + wheel("eye", "lens", 3, 15, 88, -27, 1.4, "sig_red", 1) + wheel("s4", "lens_back", 4, 15, 88, -25.6, 1.6, "iron", 1)
for _s in (-1, 1):                                        # what was left on the platform
    _x = -15 + _s * 3.4
    OFFICE_BOXES += [("body", "boot%d" % (_s > 0), (_x - 2.4, 0, -50), (4.8, 4, 8.4), "boot_black"), ("body", "ankle%d" % (_s > 0), (_x - 2.4, 4, -46), (4.8, 5, 4.6), "boot_black"), ("body", "bootcut%d" % (_s > 0), (_x - 1.9, 9, -45.6), (3.8, 0.6, 3.8), "cut"), ("body", "bootbone%d" % (_s > 0), (_x - 0.8, 9.2, -44.5), (1.6, 1, 1.6), "marrow")]
_off = lambda t, x: {"position": {0.0: [0, 0, 0], 2.2: [0, 0, 0], round(2.2 + t, 2): [x * 1.5, 0, 0], round(2.4 + t, 2): [-x * 0.5, 0, 0], round(2.7 + t, 2): [x, 0, 0]}}
_back = lambda x: {"position": {0.0: [x, 0, 0], 0.5: [0, 0, 0]}}
_run = lambda t: {"scale": {0.0: [0.02, 1, 1], t: [0.02, 1, 1], round(t + 0.3, 2): [1, 1, 1]}}
_unrun = lambda t: {"scale": {0.0: [1, 1, 1], t: [1, 1, 1], round(t + 0.4, 2): [0.02, 1, 1]}}
OFFICE_MOVES = {
    "shut": {"loop": False, "hold": True, "length": 3.6, "sounds": {0.4: "shutter", 0.9: "shutter", 1.4: "shutter", 1.9: "signal", 2.2: "train"}, "bones": {
        "sh1": _run(0.2), "sh2": _run(0.7), "sh3": _run(1.2), "s1": _off(0.3, 3.4), "s2": _off(0.2, -4), "s3": _off(0.1, 3), "s4": _off(0.05, -3.4),
        "arm": {"rotation": {0.0: [0, 0, 42], 1.7: [0, 0, 42], 1.9: [0, 0, -4], 2.05: [0, 0, 3], 2.2: [0, 0, 0]}}, "eye": {"scale": {0.0: [0.02, 0.02, 0.02], 1.9: [0.02, 0.02, 0.02], 1.95: [1, 1, 1]}}}},
    "open": {"loop": False, "hold": True, "length": 1.8, "bones": {
        "s1": _back(3.4), "s2": _back(-4), "s3": _back(3), "s4": _back(-3.4), "sh1": _unrun(0.6), "sh2": _unrun(0.8), "sh3": _unrun(1.0),
        "arm": {"rotation": {0.0: [0, 0, 0], 0.4: [0, 0, 0], 0.8: [0, 0, 42]}}, "eye": {"scale": {0.0: [1, 1, 1], 0.4: [1, 1, 1], 0.45: [0.02, 0.02, 0.02]}}}}}

# The Runner (block at f -1): the iron comes down to the Tapper through two heads of it. At night he tips the ladle and lets it run:
# it falls across the front in a sheet, and goes dark, and is a wall. There is somebody in the wall.
RUNNER_BONES = {"body": (None, (0, 0, 0)), "ladle": ("body", (0, 84, -14)), "fall": ("body", (0, 84, -30)), "sheet": ("body", (0, 52, -38)), "eyes": ("body", (0, 52.6, -47)), "caught": ("body", (0, 15, -39))}
RUNNER_BOXES = [("body", "back", (-22, 0, 4), (44, 70, 3), "firebrick_dark"), ("body", "sill", (-22, 0, -40), (44, 12.6, 14), "firebrick"), ("body", "sill_cap", (-23, 12.6, -41), (46, 2.8, 2), "headiron_dark"), ("body", "sill_top", (-22, 12.6, -34), (44, 2.8, 8), "headiron_dark"), ("body", "gutter", (-21, 12.6, -39), (42, 1.6, 5), "molten"), ("body", "gutter_b", (-15, 13.4, -38), (9, 1.2, 3), "molten_light"), ("body", "gutter_c", (3, 13.4, -38), (12, 1.2, 3), "molten_light"),
                ("body", "trough", (-24, 57, -44), (48, 10, 20), "headiron"), ("body", "trough_lip", (-25, 65.4, -45), (50, 2.4, 22), "headiron_dark"), ("body", "trough_iron", (-21, 67.2, -41), (42, 1, 14), "molten"), ("body", "tie", (-24, 57, -24), (48, 6, 30), "firebrick_dark")]
for _s in (-1, 1):
    RUNNER_BOXES += [("body", "pier%d" % (_s > 0), (_s * 21.4 - 2.6, 0, -40.6), (5.2, 58, 46), "firebrick"), ("body", "stay%d" % (_s > 0), (_s * 21 - 1.6, 67, -16), (3.2, 19, 4), "headiron_dark"), ("body", "pin%d" % (_s > 0), (_s * 20.5 - 2.5, 82, -16), (5, 4, 4), "brass")]
    RUNNER_BOXES += [("body", "band%d_%d" % (_i, _s > 0), (_s * 21.4 - 3, 6 + _i * 16, -41.2), (6, 3, 40), "headiron_dark") for _i in range(3)]
RUNNER_BOXES += wheel("ladle", "pot_a", 14, 0, -14, 74, 4, "headiron_dark", 4, True) + wheel("ladle", "pot_b", 16, 0, -14, 78, 18, "headiron", 4, True) + wheel("ladle", "pot_c", 14, 0, -14, 95.4, 1, "molten", 4, True) + [("ladle", "spout", (-4, 92, -34), (8, 4, 8), "headiron_dark"), ("ladle", "spout_in", (-2.6, 95.4, -34.4), (5.2, 1, 12), "molten"), ("ladle", "hoop", (-17, 86, -15.6), (34, 3, 3.2), "brass")]
RUNNER_BOXES += [("fall", "stream", (-2.2, 67, -31), (4.4, 23, 3), "molten"), ("fall", "stream_b", (-1, 67, -31.6), (2, 23, 1), "molten_light")]
for _n, _x in enumerate((14.4, -14.4)):                  # the two it comes through
    RUNNER_BONES["tongue%d" % _n] = ("body", (_x, 49, -44))
    RUNNER_BONES["cool%d" % _n] = ("body", (_x, 15, -44))
    RUNNER_BOXES += [("body", "skull%d" % _n, (_x - 5.4, 49, -47), (10.8, 13, 9), "headiron"), ("body", "chin%d" % _n, (_x - 4, 44.6, -46.4), (8, 2, 7), "headiron"), ("body", "cheek_a%d" % _n, (_x - 5, 45, -46), (1.6, 5, 7), "headiron"), ("body", "cheek_b%d" % _n, (_x + 3.4, 45, -46), (1.6, 5, 7), "headiron"), ("body", "maw%d" % _n, (_x - 3.4, 46.4, -44), (6.8, 3, 4), "molten"),
                     ("body", "brow%d" % _n, (_x - 5.6, 56.4, -48), (11.2, 2, 1.6), "headiron_dark"), ("body", "nose%d" % _n, (_x - 1, 51, -48.6), (2, 4.4, 2), "headiron"), ("body", "socket_a%d" % _n, (_x - 4.2, 53, -47.4), (2.8, 3, 0.6), "ink"), ("body", "socket_b%d" % _n, (_x + 1.4, 53, -47.4), (2.8, 3, 0.6), "ink"),
                     ("eyes", "glare_a%d" % _n, (_x - 3.6, 53.6, -47.8), (1.6, 1.8, 0.6), "molten_light"), ("eyes", "glare_b%d" % _n, (_x + 2, 53.6, -47.8), (1.6, 1.8, 0.6), "molten_light"), ("body", "drip%d" % _n, (_x - 0.8, 42.6 - _n % 2, -44.6), (1.6, 3, 1.2), "molten"),
                     ("tongue%d" % _n, "run%d" % _n, (_x - 2.6, 15, -44.6), (5.2, 33, 5), "molten"), ("tongue%d" % _n, "run_b%d" % _n, (_x - 1.2, 15, -45.2), (2.4, 33, 1), "molten_light"),
                     ("cool%d" % _n, "rope%d" % _n, (_x - 3.2, 15, -45.8), (6.4, 26, 6.8), "crust_iron"), ("cool%d" % _n, "rope_foot%d" % _n, (_x - 4.6, 15, -46.4), (9.2, 4, 7.4), "crust_iron_b")]
RUNNER_BOXES += [("sheet", "iron", (-19, 14.6, -38.4), (38, 42, 1.6), "molten")] + [("sheet", "streak%d" % _i, (-17 + _i * 5.4, 14.6, -38.8), (1.8, 42, 0.6), "molten_light" if _i % 2 else "molten_dark") for _i in range(7)]
_plates = ((-19, 15, 13, 13), (-5.4, 15, 12, 10), (7.2, 15, 12, 14), (-19, 28.6, 10, 14), (9.6, 29.6, 9.6, 12), (-19, 43.2, 14, 13), (-4.4, 47, 11, 9.4), (7.2, 42.2, 12, 14.4), (-8.4, 25.6, 17.4, 21))
for _n, (_x, _y, _w, _h) in enumerate(_plates):
    RUNNER_BONES["plate%d" % _n] = ("body", (_x + _w / 2, _y + _h / 2, -39))
    RUNNER_BOXES.append(("plate%d" % _n, "plate%d" % _n, (_x, _y, -40), (_w, _h, 1.8), "crust_iron_b" if _n % 2 else "crust_iron"))
RUNNER_BOXES += [("caught", _k, _a, _b, "caught_iron") for _k, _a, _b in (("c_head", (-4.4, 43, -45), (8.8, 10, 6)), ("c_neck", (-1.8, 41, -43), (3.6, 3, 4)), ("c_chest", (-7, 28, -43.6), (14, 13.4, 5)), ("c_waist", (-5, 22, -42.6), (10, 6.4, 4)), ("c_leg_a", (-5.4, 15, -42.4), (4.6, 8, 3.4)), ("c_leg_b", (0.8, 15, -42.4), (4.6, 8, 3.4)))]
for _s in (-1, 1):                                        # and reaches
    RUNNER_BOXES += [("caught", "c_arm%d" % (_s > 0), (_s * 7.4 - 1.8, 35, -51), (3.6, 4, 11), "caught_iron"), ("caught", "c_palm%d" % (_s > 0), (_s * 7.4 - 2.4, 34.4, -54), (4.8, 5, 3), "caught_iron")]
    RUNNER_BOXES += [("caught", "c_finger%d_%d" % (_i, _s > 0), (_s * 7.4 - 2.4 + _i * 1.3, 38.6 - (_i in (0, 3)) * 0.8, -57 + (_i in (0, 3)) * 0.8), (1, 1.4, 3.6), "caught_iron") for _i in range(4)] + [("caught", "c_thumb%d" % (_s > 0), (_s * 4.6 - 0.6, 35, -55.6), (1.2, 1.3, 2.8), "caught_iron")]
RUNNER_BOXES += [("caught", "c_eye_a", (-3.2, 48, -45.4), (2.2, 2, 0.6), "molten_light"), ("caught", "c_eye_b", (1, 48, -45.4), (2.2, 2, 0.6), "molten_light"), ("caught", "c_mouth", (-2, 44, -45.4), (4, 3, 0.6), "molten")]
_pour = lambda t: {"scale": {0.0: [1, 0.02, 1], t: [1, 0.02, 1], round(t + 0.35, 2): [1, 1, 1], 3.6: [1, 1, 1], 4.0: [0.6, 1, 0.6]}}
_rs = {"ladle": {"rotation": {0.0: [0, 0, 0], 0.1: [0, 0, 0], 0.7: [-26, 0, 0], 2.8: [-26, 0, 0], 3.6: [0, 0, 0]}}, "fall": {"scale": {0.0: [0.02, 0.02, 0.02], 0.55: [0.02, 0.02, 0.02], 0.57: [1, 0.02, 1], 0.8: [1, 1, 1], 2.8: [1, 1, 1], 3.0: [0.1, 1, 0.1], 3.02: [0.02, 0.02, 0.02]}},
       "tongue0": _pour(1.1), "tongue1": _pour(0.95), "sheet": {"scale": {0.0: [1, 0.02, 1], 1.4: [1, 0.02, 1], 2.0: [1, 1, 1]}}, "eyes": {"scale": {0.0: [0.02, 0.02, 0.02], 0.9: [0.02, 0.02, 0.02], 1.0: [1, 1, 1]}},
       "caught": {"position": {0.0: [0, 0, 18], 4.6: [0, 0, 18], 5.2: [0, 0, 8], 5.6: [0, 0, 9], 6.4: [0, 0, 0]}, "scale": {0.0: [0.02, 0.02, 0.02], 4.58: [0.02, 0.02, 0.02], 4.6: [1, 1, 1]}}}
_ro = {"ladle": {"rotation": {0.0: [0, 0, 0]}}, "fall": {"scale": {0.0: [0.02, 0.02, 0.02]}}, "sheet": {"scale": {0.0: [1, 1, 1], 0.8: [1, 1, 1], 1.6: [1, 0.02, 1]}}, "eyes": {"scale": {0.0: [1, 1, 1], 1.4: [0.02, 0.02, 0.02]}}, "caught": {"position": {0.0: [0, 0, 0], 0.4: [0, 0, 18]}, "scale": {0.0: [1, 1, 1], 0.4: [1, 1, 1], 0.42: [0.02, 0.02, 0.02]}}}
for _n in range(2):
    _t = round(3.3 + _n * 0.15, 2)
    _rs["cool%d" % _n] = {"scale": {0.0: [0.02, 0.02, 0.02], _t: [0.02, 0.02, 0.02], round(_t + 0.02, 2): [1, 0.02, 1], round(_t + 0.8, 2): [1, 1, 1]}}
    _ro["cool%d" % _n] = {"scale": {0.0: [1, 1, 1], 0.7: [1, 0.02, 1], 0.72: [0.02, 0.02, 0.02]}}
    _ro["tongue%d" % _n] = {"scale": {0.0: [0.6, 1, 0.6], 0.8: [0.6, 1, 0.6], 1.5: [0.6, 0.02, 0.6]}}
for _n in range(len(_plates)):
    _t = round(2.6 + (_n * 5 % 9) * 0.16, 2)
    _rs["plate%d" % _n] = {"scale": {0.0: [0.02, 0.02, 0.02], _t: [0.02, 0.02, 0.02], round(_t + 0.7, 2): [1, 1, 1]}}
    _ro["plate%d" % _n] = {"scale": {0.0: [1, 1, 1], round(0.1 + _n * 0.05, 2): [1, 1, 1], round(0.5 + _n * 0.05, 2): [0.02, 0.02, 0.02]}}
RUNNER_MOVES = {"shut": {"loop": False, "hold": True, "length": 6.4, "sounds": {0.2: "winch", 0.7: "molten", 1.4: "molten", 2.7: "quench", 3.4: "quench", 4.9: "groan"}, "bones": _rs}, "open": {"loop": False, "hold": True, "length": 1.8, "bones": _ro}}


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
    "slag_door": {"bones": SLAG_BONES, "boxes": SLAG_BOXES, "bounds": (10, 5, 1), "animations": moves(1.0, door=("rotation", [0, 0, 0], [-90, 0, 0]))},
    "scrap_gate": {"bones": SCRAP_BONES, "boxes": SCRAP_BOXES, "bounds": (12, 6, 2), "animations": moves(1.0, left=("rotation", [0, 0, 0], [0, 100, 0]), right=("rotation", [0, 0, 0], [0, -100, 0]))},
    "person_mould": {"bones": MOULD_BONES, "boxes": MOULD_BOXES, "bounds": (12, 7, 2), "animations": moves(1.8, left=("rotation", [0, 0, 0], [0, 88, 0]), right=("rotation", [0, 0, 0], [0, -88, 0]))},
    "boiler_hatch": {"bones": VAULT_BONES, "boxes": HATCH_BOXES, "bounds": (8, 4, 1), "animations": VAULT_ANIMATIONS},
    "wall_shadows": {"bones": SCORCH_BONES, "boxes": SCORCH_BOXES, "bounds": (12, 6, 2), "animations": moves(0.15, shadows=("scale", [0.001, 0.001, 0.001], [1, 1, 1]), lamp=("scale", [0.001, 0.001, 0.001], [1, 1, 1]))},
    "steam_hammer": {"bones": HAMMER_BONES, "boxes": HAMMER_BOXES, "bounds": (10, 9, 4), "animations": HAMMER_MOVES},
    "still_coils": {"bones": COIL_BONES, "boxes": COIL_BOXES, "bounds": (10, 7, 3), "animations": COIL_MOVES},
    "office_door": {"bones": OFFICE_BONES, "boxes": OFFICE_BOXES, "bounds": (5, 6, 2), "animations": moves(0.7, door=("rotation", [0, 0, 0], [0, 108, 0]))},
    "toybox_lid": {"bones": TOY_BONES, "boxes": TOY_BOXES, "bounds": (14, 7, 2), "animations": moves(0.9, lid=("rotation", [0, 0, 0], [98, 0, 0]), crank=("rotation", [0, 0, 0], [720, 0, 0]))},
    # the Cemetery's
    "wake_table": {"bones": WAKE_BONES, "boxes": WAKE_BOXES, "bounds": (12, 4, 1), "animations": WAKE_MOVES},
    "plot_lilies": {"bones": LILY_BONES, "boxes": LILY_BOXES, "bounds": (8, 4, 1), "animations": LILY_MOVES},
    "tomb_slab": {"bones": TOMB_BONES, "boxes": TOMB_BOXES, "bounds": (12, 5, 1), "animations": TOMB_MOVES},
    "gibbet_arm": {"bones": GIB_BONES, "boxes": GIB_BOXES, "bounds": (10, 9, 4), "animations": GIB_MOVES},
    "gallery_curtain": {"bones": CURTAIN_BONES, "boxes": CURTAIN_BOXES, "bounds": (8, 10, -2), "animations": CURTAIN_MOVES},
    "death_masks": {"bones": ONE, "boxes": MASK_BOXES, "bounds": (3, 3, 1), "animations": STILL},
    "coffin_ring": {"bones": RING_BONES, "boxes": RING_BOXES, "bounds": (12, 5, 1), "animations": RING_MOVES},
    "embalm_sheets": {"bones": SHEETS_BONES, "boxes": SHEETS_BOXES, "bounds": (14, 6, 2), "animations": SHEETS_MOVES},
    "dig_boards": {"bones": DIG_BONES, "boxes": DIG_BOXES, "bounds": (8, 5, 1), "animations": DIG_MOVES},
    "mourning_veil": {"bones": VEIL_BONES, "boxes": VEIL_BOXES, "bounds": (12, 5, 1), "animations": VEIL_MOVES},
    # the Crypt's
    "burial_ovens": {"bones": NICHE_BONES, "boxes": NICHE_BOXES, "bounds": (12, 7, 2), "animations": NICHE_MOVES},
    "root_arch": {"bones": ROOT_BONES, "boxes": ROOT_BOXES, "bounds": (12, 7, 2), "animations": ROOT_MOVES},
    "last_bricks": {"bones": LAST_BONES, "boxes": LAST_BOXES, "bounds": (6, 5, 0), "animations": LAST_MOVES},
    "rib_room": {"bones": RIB_BONES, "boxes": RIB_BOXES, "bounds": (14, 7, 2), "animations": RIB_MOVES},
    "saint_shrine": {"bones": SHRINE_BONES, "boxes": SHRINE_BOXES, "bounds": (12, 7, 2), "animations": SHRINE_MOVES},
    "five_jars": {"bones": JAR_BONES, "boxes": JAR_BOXES, "bounds": (12, 6, 2), "animations": JAR_MOVES},
    "skull_wall": {"bones": SKULL_BONES, "boxes": SKULL_BOXES, "bounds": (12, 7, 2), "animations": SKULL_MOVES},
    # the destinations'
    "livery_doors": {"bones": LIVERY_BONES, "boxes": LIVERY_BOXES, "bounds": (14, 7, 2), "animations": LIVERY_MOVES},
    "last_ox": {"bones": OX_BONES, "boxes": OX_BOXES, "bounds": (10, 9, 3), "animations": OX_MOVES},
    "great_cask": {"bones": BAR_BONES, "boxes": BAR_BOXES, "bounds": (10, 8, 2), "animations": BAR_MOVES},
    "passing_bell": {"bones": BELL_BONES, "boxes": BELL_BOXES, "bounds": (10, 14, 4), "animations": BELL_MOVES},
    "grave_hill": {"bones": HILL_BONES, "boxes": HILL_BOXES, "bounds": (10, 8, 2), "animations": HILL_MOVES},
    "wax_organ": {"bones": ORGAN_BONES, "boxes": ORGAN_BOXES, "bounds": (10, 11, 3), "animations": ORGAN_MOVES},
    "kept_eye": {"bones": EYE_BONES, "boxes": EYE_BOXES, "bounds": (10, 8, 2), "animations": EYE_MOVES},
    "family_coat": {"bones": COAT_BONES, "boxes": COAT_BOXES, "bounds": (10, 10, 3), "animations": COAT_MOVES},
    "planted_row": {"bones": ROW_BONES, "boxes": ROW_BOXES, "bounds": (10, 10, 1), "animations": ROW_MOVES},
    "castoff_hut": {"bones": HUT_BONES, "boxes": HUT_BOXES, "bounds": (10, 8, 2), "animations": HUT_MOVES},
    "clipped_guests": {"bones": CLIP_BONES, "boxes": CLIP_BOXES, "bounds": (10, 9, 2), "animations": CLIP_MOVES},
    "night_sluice": {"bones": SLUICE_BONES, "boxes": SLUICE_BOXES, "bounds": (10, 12, 2), "animations": SLUICE_MOVES},
    "shift_tin": {"bones": TIN_BONES, "boxes": TIN_BOXES, "bounds": (10, 9, 2), "animations": TIN_MOVES},
    "body_crib": {"bones": CRIB_BONES, "boxes": CRIB_BOXES, "bounds": (10, 11, 2), "animations": CRIB_MOVES},
    "cut_office": {"bones": OFFICE_BONES, "boxes": OFFICE_BOXES, "bounds": (10, 13, 2), "animations": OFFICE_MOVES},
    "iron_runner": {"bones": RUNNER_BONES, "boxes": RUNNER_BOXES, "bounds": (10, 12, 2), "animations": RUNNER_MOVES},
}
