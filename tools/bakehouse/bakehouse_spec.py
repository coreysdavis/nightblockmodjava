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

MODELS = {
    "bakehouse_oven": {"bones": OVEN_BONES, "boxes": OVEN_BOXES, "animations": OVEN_ANIMATIONS, "bounds": (4, 5, 2)},
    "bakehouse_door": {"bones": DOOR_BONES, "boxes": DOOR_BOXES, "animations": DOOR_ANIMATIONS, "bounds": (2, 3, 1)},
}
