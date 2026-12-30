"""The animated vending machines (0.183.0). The pilot: Vigor's cabinet.

Model units are pixels, 16 to a block. x across, y up, z front (-) to back (+); the front faces north, which in the game
is the way the machine faces. The machine's block is at x, z 0 (-8..8); it is two blocks tall (y 0..32), the same
footprint as the flat model it replaces (a plinth, a cabinet, a sign on top).

Vigor: an old oxblood-enamel tonic cabinet. Behind its glass, three shelves of red tonic that glows a little in the dark,
against dark velvet; on the right a panel of buttons and a coin slot with a lamp; below, a hatch with a steel flap,
and something red that never quite stops dripping from its lip. On top, a sign with a heart in it that beats.

Idle (loops): the heart beats, lub-dub, and a drop gathers on the hatch's lip and falls.
Vend (once, when somebody buys): the coin lamp flares and the cabinet shudders; the front bottle on the top shelf tips
off it and drops behind the glass, the flap swings up and it is there in the hatch; it is taken, the flap drops shut, and
the bottle is back on its shelf as if it had never gone. The heart flares as the bottle lands.

A box: (bone, name, (x, y, z) of its low corner, (w, h, d), paint[, (rx, ry, rz) degrees, (px, py, pz) pivot]).
Paints: enamel, enamel_dark, brass, steel, dark, velvet, glass, shelf, tonic, heart, lamp, blood, panel, plate.
"""

# ------------------------------------------------------------------ Vigor

VIGOR_BONES = {
    "cabinet": (None, (0, 0, 0)),
    "drop": ("cabinet", (-3.25, 20.6, -3.75)),
    "flap": ("cabinet", (-2.5, 7, -5.1)),
    "heart_flare": ("cabinet", (0, 28.5, -6.2)),
    "heart": ("heart_flare", (0, 28.5, -6.2)),
    "lamp": ("cabinet", (3.5, 15.5, -5.4)),
    "drip": ("cabinet", (-2.5, 3.9, -5.5)),
}

_BOTTLE_X = (-5.65, -3.25 - 0.8, -1.65)        # left edges of the three bottles on a shelf


def _bottles():
    out = []
    for s, y in enumerate((9.0, 13.6, 17.6, 20.6)):
        for b, x in enumerate(_BOTTLE_X):
            if s == 3 and b == 1:
                continue                         # the front bottle on the top shelf is the one that drops
            out.append(("cabinet", "bottle_%d_%d" % (s, b), (x, y, -2.7), (1.6, 3, 1.6), "tonic"))
            out.append(("cabinet", "cork_%d_%d" % (s, b), (x + 0.4, y + 3, -2.3), (0.8, 0.8, 0.8), "shelf"))
    return out


VIGOR_BOXES = [
    # the plinth and the shell: back, sides, top, the floor of the window
    ("cabinet", "plinth", (-7, 0, -5), (14, 2, 11), "dark"),
    ("cabinet", "plinth_lip", (-7.3, 1.6, -5.3), (14.6, 0.6, 11.6), "steel"),
    ("cabinet", "back", (-7, 2, 5), (14, 23, 1), "enamel"),
    ("cabinet", "side_left", (-7, 2, -5), (1, 23, 10), "enamel"),
    ("cabinet", "side_right", (6, 2, -5), (1, 23, 10), "enamel"),
    ("cabinet", "top", (-7, 24, -5), (14, 1, 10), "enamel_dark"),
    ("cabinet", "inner_floor", (-6, 2, -4), (12, 7, 9), "dark"),
    ("cabinet", "velvet", (-6, 9, 4.6), (7, 15, 0.4), "velvet"),
    ("cabinet", "velvet_side", (0.8, 9, -4), (0.4, 15, 8.6), "velvet"),
    # the front: below the window, round the hatch; above it; the button panel to the right
    ("cabinet", "front_foot", (-6, 2, -5), (12, 2, 1), "enamel"),
    ("cabinet", "front_left", (-6, 4, -5), (1, 3, 1), "enamel"),
    ("cabinet", "front_right", (0, 4, -5), (6, 3, 1), "enamel"),
    ("cabinet", "front_sill", (-6, 7, -5), (12, 2, 1), "enamel"),
    ("cabinet", "front_head", (-6, 22, -5), (7, 2, 1), "enamel"),
    ("cabinet", "panel", (1, 9, -5), (5, 13, 1), "panel"),
    # the hatch: dark inside, a brass rim
    ("cabinet", "hatch_back", (-5, 4, -3.6), (5, 3, 0.3), "dark"),
    ("cabinet", "hatch_floor", (-5, 4, -5), (5, 0.3, 1.4), "dark"),
    ("cabinet", "hatch_rim", (-5.4, 3.6, -5.3), (5.8, 0.4, 0.3), "brass"),
    # brass round the window, and the glass
    ("cabinet", "trim_left", (-6.4, 8.6, -5.4), (0.5, 14, 0.5), "brass"),
    ("cabinet", "trim_right", (0.6, 8.6, -5.4), (0.5, 14, 0.5), "brass"),
    ("cabinet", "trim_top", (-6.4, 22.1, -5.4), (7.5, 0.5, 0.5), "brass"),
    ("cabinet", "trim_bottom", (-6.4, 8.6, -5.4), (7.5, 0.5, 0.5), "brass"),
    ("cabinet", "glass", (-6, 9, -4.7), (7, 13, 0.2), "glass"),
    # the shelves
    ("cabinet", "shelf_1", (-6, 13, -3.0), (6.8, 0.6, 7.6), "shelf"),
    ("cabinet", "shelf_2", (-6, 17, -3.0), (6.8, 0.6, 7.6), "shelf"),
    ("cabinet", "shelf_3", (-6, 20, -3.0), (6.8, 0.6, 7.6), "shelf"),
] + _bottles() + [
    # the button panel's coin slot and its lamp
    ("cabinet", "coin_plate", (2.3, 11, -5.3), (2.4, 3, 0.3), "plate"),
    ("lamp", "lamp", (3, 15, -5.5), (1, 1, 0.4), "lamp"),
    # the sign: a dark board in an enamel frame, brass plates at its ends, and the heart
    ("cabinet", "sign", (-7, 25, -6), (14, 7, 12), "enamel_dark"),
    ("cabinet", "sign_board", (-6, 25.5, -6.2), (12, 6, 0.3), "dark"),
    ("cabinet", "sign_board_back", (-6, 25.5, 5.9), (12, 6, 0.3), "dark"),
    ("cabinet", "plate_left", (-5.5, 27, -6.4), (1.5, 3, 0.3), "brass"),
    ("cabinet", "plate_right", (4, 27, -6.4), (1.5, 3, 0.3), "brass"),
    ("heart", "heart_r0a", (-2.5, 30, -6.5), (2, 1, 0.3), "heart"),
    ("heart", "heart_r0b", (0.5, 30, -6.5), (2, 1, 0.3), "heart"),
    ("heart", "heart_r1", (-3.5, 28, -6.5), (7, 2, 0.3), "heart"),
    ("heart", "heart_r2", (-2.5, 27, -6.5), (5, 1, 0.3), "heart"),
    ("heart", "heart_r3", (-1.5, 26.2, -6.5), (3, 0.8, 0.3), "heart"),
    ("heart", "heart_r4", (-0.5, 25.6, -6.5), (1, 0.6, 0.3), "heart"),
    # the bottle that drops, and the flap over the hatch
    ("drop", "drop_bottle", (-4.05, 20.6, -4.4), (1.6, 3, 1.2), "tonic"),
    ("drop", "drop_cork", (-3.65, 23.6, -4.2), (0.8, 0.8, 0.8), "shelf"),
    ("flap", "flap", (-5, 4, -5.4), (5, 3, 0.3), "steel"),
    ("flap", "flap_pull", (-3, 4.4, -5.8), (1, 0.5, 0.4), "brass"),
    # the drop on the hatch's lip
    ("drip", "drip", (-2.8, 3.1, -5.8), (0.6, 0.8, 0.6), "blood"),
    # and what it has left on the plinth
    ("cabinet", "stain", (-3.6, 2.21, -5.6), (2.4, 0.05, 1.4), "blood"),
]

_FALL = -16.3                                    # from the top shelf to the hatch's floor

VIGOR_ANIMATIONS = {
    "idle": {"loop": True, "length": 3.2, "bones": {
        "heart": {"scale": {0.0: [1, 1, 1], 0.1: [1.18, 1.18, 1], 0.22: [1, 1, 1], 0.34: [1.12, 1.12, 1], 0.5: [1, 1, 1],
                            1.6: [1, 1, 1], 1.7: [1.18, 1.18, 1], 1.82: [1, 1, 1], 1.94: [1.12, 1.12, 1], 2.1: [1, 1, 1], 3.2: [1, 1, 1]}},
        "drip": {"scale": {0.0: [0.2, 0.2, 0.2], 1.8: [1, 1.2, 1], 2.15: [1, 1.4, 1], 2.4: [0.6, 1, 0.6], 2.45: [0, 0, 0], 3.2: [0.2, 0.2, 0.2]},
                 "position": {0.0: [0, 0, 0], 2.15: [0, -0.3, 0], 2.4: [0, -1.8, 0], 2.45: [0, -1.8, 0], 2.5: [0, 0, 0], 3.2: [0, 0, 0]}},
        "lamp": {"scale": {0.0: [1, 1, 1], 0.05: [0.6, 0.6, 1], 0.1: [1, 1, 1], 2.6: [1, 1, 1], 2.65: [0.7, 0.7, 1], 2.7: [1, 1, 1], 3.2: [1, 1, 1]}},
    }},
    "vend": {"loop": False, "length": 2.5, "bones": {
        "cabinet": {"position": {0.0: [0, 0, 0], 0.05: [0.25, 0, 0], 0.1: [-0.25, 0, 0], 0.15: [0.2, 0.1, 0], 0.2: [-0.15, 0, 0],
                                 0.25: [0.1, 0, 0], 0.3: [0, 0, 0], 1.05: [0, 0, 0], 1.08: [0, -0.15, 0], 1.14: [0, 0, 0], 2.5: [0, 0, 0]}},
        "lamp": {"scale": {0.0: [1, 1, 1], 0.08: [2.2, 2.2, 1.4], 0.25: [1.4, 1.4, 1], 0.4: [2, 2, 1.2], 0.6: [1, 1, 1], 2.5: [1, 1, 1]}},
        "drop": {"rotation": {0.0: [0, 0, 0], 0.45: [0, 0, 0], 0.6: [-12, 0, 0], 0.9: [-18, 0, 6], 1.05: [0, 0, 0], 1.12: [4, 0, -3],
                              1.2: [0, 0, 0], 2.5: [0, 0, 0]},
                 "position": {0.0: [0, 0, 0], 0.6: [0, 0, -0.3], 0.75: [0, -3.0, -0.3], 0.9: [0, -9.0, -0.3], 1.05: [0, _FALL, -0.3],
                              1.12: [0, _FALL + 0.4, -0.3], 1.2: [0, _FALL, -0.3], 2.29: [0, _FALL, -0.3], 2.3: [0, 0, 0], 2.5: [0, 0, 0]},
                 "scale": {0.0: [1, 1, 1], 1.85: [1, 1, 1], 2.0: [0, 0, 0], 2.3: [0, 0, 0], 2.45: [1.1, 1.1, 1.1], 2.5: [1, 1, 1]}},
        "flap": {"rotation": {0.0: [0, 0, 0], 1.15: [0, 0, 0], 1.4: [-80, 0, 0], 1.95: [-80, 0, 0], 2.15: [6, 0, 0], 2.25: [0, 0, 0], 2.5: [0, 0, 0]}},
        "heart_flare": {"scale": {0.0: [1, 1, 1], 1.05: [1, 1, 1], 1.15: [1.6, 1.6, 1], 1.5: [1, 1, 1], 2.5: [1, 1, 1]}},
    }},
}

MODELS = {
    "perk_vigor": {"bones": VIGOR_BONES, "boxes": VIGOR_BOXES, "animations": VIGOR_ANIMATIONS, "bounds": (2, 3, 1)},
}
