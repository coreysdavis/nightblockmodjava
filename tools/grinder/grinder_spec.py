"""The Grinder's model (0.180.0): every box, which bone it hangs on and how it is painted.

Model units are pixels, 16 to a block. x across (right +), y up, z front (-) to back (+); the front faces north.
The footprint is three blocks by three (-24..24 on x and z) round the middle block, its floor at y 0.
grinder_blend.py builds a Blender scene from this (tools/grinder/grinder.blend, to be hand-finished) and reads the boxes
back out of it; make_grinder.py paints them and writes the GeckoLib model, animations, texture and glow mask.

A box: (bone, name, (x, y, z) of its low corner, (w, h, d), paint[, (rx, ry, rz) degrees, (px, py, pz) pivot]).
Paints: bricks, iron, plate, copper, brass, steel, dark, lava, fire, grate, screen, lamp_cold, lamp_hot, glow, tooth.
"""
import math

# bone: (parent, pivot)
BONES = {
    "body": (None, (0, 0, 0)),
    "shaft_front": ("body", (0, 41, -5)),
    "shaft_back": ("body", (0, 41, 5)),
    "flywheel": ("body", (25.5, 30, 0)),
    "ram": ("body", (0, 49, 7)),
    "lamp_cold": ("body", (5, 32, -17)),
    "lamp_hot": ("body", (5, 32, -17)),
}

BOXES = [
    # the plinth and the lava trough in front
    ("body", "plinth", (-24, 0, -24), (48, 6, 48), "bricks"),
    ("body", "trough_front", (-23, 6, -24), (46, 4, 2), "iron"),
    ("body", "trough_left", (-23, 6, -22), (2, 4, 6), "iron"),
    ("body", "trough_right", (21, 6, -22), (2, 4, 6), "iron"),
    ("body", "lava", (-21, 6, -22), (42, 3, 6), "lava"),
    # the firebox, its mouth behind a grate
    ("body", "firebox", (-18, 6, -16), (36, 16, 30), "bricks"),
    ("body", "mouth", (-9, 8, -16.5), (18, 9, 0.5), "fire"),
] + [("body", "grate%d" % i, (-9 + i * 3, 8, -17.5), (1, 9, 1), "steel") for i in range(7)] + [
    ("body", "grate_top", (-10, 17, -17.5), (20, 1, 1.5), "iron"),
    # the crusher housing, copper bands round it
    ("body", "housing", (-20, 22, -16), (40, 14, 32), "plate"),
    ("body", "band_low", (-20.5, 24, -16.5), (41, 2, 33), "copper"),
    ("body", "band_high", (-20.5, 32, -16.5), (41, 2, 33), "copper"),
    # the control panel on its front
    ("body", "panel", (-7, 23, -17.5), (14, 11, 1.5), "brass"),
    ("body", "screen", (-5, 26, -18), (7, 5, 0.5), "screen"),
    ("lamp_cold", "lamp_cold", (4, 31, -18), (2, 2, 1), "lamp_cold"),
    ("lamp_hot", "lamp_hot", (4, 31, -18.2), (2, 2, 1.2), "lamp_hot"),
    # the hopper: four walls round the open bed, a lip round the top
    ("body", "hopper_front", (-18, 36, -14), (36, 8, 3), "plate"),
    ("body", "hopper_back", (-18, 36, 11), (36, 8, 3), "plate"),
    ("body", "hopper_left", (-18, 36, -11), (3, 8, 22), "plate"),
    ("body", "hopper_right", (15, 36, -11), (3, 8, 22), "plate"),
    ("body", "lip_front", (-20, 44, -16), (40, 2, 3), "copper"),
    ("body", "lip_back", (-20, 44, 13), (40, 2, 3), "copper"),
    ("body", "lip_left", (-20, 44, -13), (3, 2, 26), "copper"),
    ("body", "lip_right", (17, 44, -13), (3, 2, 26), "copper"),
    ("body", "bed", (-15, 36, -11), (30, 0.5, 22), "dark"),
    # the ram's frame at the back of the bed
    ("body", "post_left", (-10, 36, 9), (2, 24, 2), "steel"),
    ("body", "post_right", (8, 36, 9), (2, 24, 2), "steel"),
    ("body", "beam", (-11, 58, 8), (22, 3, 4), "iron"),
    ("ram", "ram_head", (-7, 46, 3), (14, 6, 8), "iron"),
    ("ram", "ram_rod", (-1, 52, 6), (2, 6, 2), "steel"),
    # the smokestacks at the back corners
    ("body", "stack_left", (-20, 6, 16), (6, 54, 6), "copper"),
    ("body", "stack_right", (14, 6, 16), (6, 54, 6), "copper"),
] + [("body", "ring_%s_%d" % (side, y), (x - 0.5, y, 15.5), (7, 2, 7), "dark")
     for side, x in (("left", -20), ("right", 14)) for y in (20, 34, 48)] + [
    ("body", "cap_left", (-21, 58, 15), (8, 3, 8), "iron"),
    ("body", "cap_right", (13, 58, 15), (8, 3, 8), "iron"),
    ("body", "flue_left", (-19, 60.5, 17), (4, 0.5, 4), "glow"),
    ("body", "flue_right", (15, 60.5, 17), (4, 0.5, 4), "glow"),
    # the chute on the left, where Gravecrete comes out, and its tray
    ("body", "chute", (-27, 14, -4), (8, 2, 8), "iron", (0, 0, -25), (-20, 15, 0)),
    ("body", "chute_side_a", (-27, 16, -4.5), (8, 2, 0.5), "iron", (0, 0, -25), (-20, 15, 0)),
    ("body", "chute_side_b", (-27, 16, 4), (8, 2, 0.5), "iron", (0, 0, -25), (-20, 15, 0)),
    ("body", "tray", (-24, 6, -5), (5, 2, 10), "plate"),
    # the flywheel's axle out of the housing
    ("body", "axle", (20, 28, -2), (4, 4, 4), "steel"),
]


def _shaft(bone, z, offset):
    out = []
    for i in range(8):
        x = -15 + offset + i * 4
        out.append((bone, "%s_disc%d" % (bone, i), (x, 36.5, z - 4.5), (2, 9, 9), "steel"))
        out.append((bone, "%s_disc%db" % (bone, i), (x, 36.5, z - 4.5), (2, 9, 9), "steel", (45, 0, 0), (x + 1, 41, z)))
        out.append((bone, "%s_tooth%d" % (bone, i), (x, 45, z - 1 + (i % 2) * 2 - 1), (2, 2, 2), "tooth"))
    out.append((bone, "%s_core" % bone, (-16, 40, z - 1), (32, 2, 2), "dark"))
    return out


def _flywheel():
    out = [("flywheel", "hub", (24, 28, -2), (3, 4, 4), "iron")]
    for k in range(4):
        out.append(("flywheel", "spoke%d" % k, (24.5, 21.5, -1), (2, 17, 2), "steel", (k * 45, 0, 0), (25.5, 30, 0)))
    for k in range(8):
        a = math.radians(k * 45)
        cy, cz = 30 + 8.5 * math.cos(a), 8.5 * math.sin(a)
        out.append(("flywheel", "rim%d" % k, (24, cy - 1, cz - 3.75), (3, 2, 7.5), "iron", (-k * 45, 0, 0), (25.5, cy, cz)))
    return out


BOXES += _shaft("shaft_front", -5, 0) + _shaft("shaft_back", 5, 2) + _flywheel()

# GeckoLib animations: bone -> channel -> {time: value}. "running" loops; "cold" holds still; "grind" plays when fed.
ANIMATIONS = {
    "cold": {"loop": True, "length": 1.0, "bones": {
        "lamp_hot": {"scale": {0.0: [0, 0, 0]}},
    }},
    "running": {"loop": True, "length": 2.0, "bones": {
        "lamp_cold": {"scale": {0.0: [0, 0, 0]}},
        "shaft_front": {"rotation": {0.0: [0, 0, 0], 1.0: [-180, 0, 0], 2.0: [-360, 0, 0]}},
        "shaft_back": {"rotation": {0.0: [0, 0, 0], 1.0: [180, 0, 0], 2.0: [360, 0, 0]}},
        "flywheel": {"rotation": {0.0: [0, 0, 0], 1.0: [-180, 0, 0], 2.0: [-360, 0, 0]}},
        "ram": {"position": {0.0: [0, 0, 0], 0.5: [0, 3, 0], 0.85: [0, 3.5, 0], 1.0: [0, -3, 0], 1.15: [0, -2.5, 0], 1.5: [0, 0, 0],
                             2.0: [0, 0, 0]}},
    }},
    "grind": {"loop": False, "length": 0.8, "bones": {
        "lamp_cold": {"scale": {0.0: [0, 0, 0]}},
        "body": {"position": {0.0: [0, 0, 0], 0.1: [0.4, 0, 0], 0.2: [-0.4, 0.2, 0], 0.3: [0.3, 0, 0], 0.4: [-0.3, 0, 0], 0.6: [0.1, 0, 0],
                              0.8: [0, 0, 0]}},
        "shaft_front": {"rotation": {0.0: [0, 0, 0], 0.8: [-540, 0, 0]}},
        "shaft_back": {"rotation": {0.0: [0, 0, 0], 0.8: [540, 0, 0]}},
        "ram": {"position": {0.0: [0, 0, 0], 0.2: [0, 3.5, 0], 0.3: [0, -3, 0], 0.5: [0, 3.5, 0], 0.6: [0, -3, 0], 0.8: [0, 0, 0]}},
    }},
}
