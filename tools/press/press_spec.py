"""The Cartridge Press's model (0.183.0): every box, which bone it hangs on and how it is painted.

Units and box layout as in tools/grinder/grinder_spec.py: pixels, x across, y up, z front (-) to back (+), front to the
north, a footprint of -24..24. It must stay under 64 high: the Crypt's side rooms are four blocks high.
Paints: stone, terracotta, iron, copper, brass, steel, dark, bone, wood, molten, wax, flame, eye.
"""
SHELLS = 5

# bone: (parent, pivot)
BONES = {
    "body": (None, (0, 0, 0)),
    "ram": ("body", (0, 40, 0)),
    "screw": ("ram", (0, 48, 0)),
    "wheel": ("body", (0, 61, 0)),
    "eyes": ("body", (0, 55.5, -11)),
}
for _i in range(SHELLS):
    BONES["shell%d" % _i] = ("body", (-6 + _i * 3, 24, -4))

BOXES = [
    # a stepped tomb of a plinth
    ("body", "plinth", (-24, 0, -24), (48, 6, 48), "stone"),
    ("body", "step", (-23, 6, -23), (46, 2, 46), "terracotta"),
    # the bed the ram comes down on, with its brass die
    ("body", "bed", (-12, 8, -8), (24, 12, 16), "stone"),
    ("body", "bed_band", (-12.5, 17, -8.5), (25, 2, 17), "terracotta"),
    ("body", "die", (-10, 20, -7), (20, 2, 14), "brass"),
    # two pillars and the beam over them
    ("body", "pillar_left", (-20, 8, -5), (7, 44, 10), "stone"),
    ("body", "pillar_right", (13, 8, -5), (7, 44, 10), "stone"),
    ("body", "foot_left", (-21, 8, -6), (9, 4, 12), "terracotta"),
    ("body", "foot_right", (12, 8, -6), (9, 4, 12), "terracotta"),
    ("body", "collar_left", (-21, 46, -6), (9, 3, 12), "terracotta"),
    ("body", "collar_right", (12, 46, -6), (9, 3, 12), "terracotta"),
    ("body", "beam", (-22, 52, -7), (44, 7, 14), "iron"),
    ("body", "beam_band_left", (-17, 51.5, -7.5), (3, 8, 15), "copper"),
    ("body", "beam_band_right", (14, 51.5, -7.5), (3, 8, 15), "copper"),
    ("body", "beam_cap", (-4, 59, -4), (8, 1, 8), "brass"),
    # steel rails the ram runs in
    ("body", "rail_left", (-13, 20, -1.5), (2, 32, 3), "steel"),
    ("body", "rail_right", (11, 20, -1.5), (2, 32, 3), "steel"),
    # the skull on the beam: brow, cheeks, sockets, nose, teeth
    ("body", "skull", (-5, 52.5, -11), (10, 8, 4), "bone"),
    ("body", "skull_brow", (-5.5, 57.5, -11.5), (11, 2, 1), "bone"),
    ("body", "socket_left", (-4, 54.5, -11.2), (3, 3, 0.4), "dark"),
    ("body", "socket_right", (1, 54.5, -11.2), (3, 3, 0.4), "dark"),
    ("body", "nose", (-0.5, 53, -11.2), (1, 1.5, 0.4), "dark"),
    ("body", "jaw", (-3.5, 49, -10.5), (7, 3.5, 3), "bone"),
    ("eyes", "eye_left", (-3.5, 55, -11.6), (2, 2, 0.5), "eye"),
    ("eyes", "eye_right", (1.5, 55, -11.6), (2, 2, 0.5), "eye"),
    # the ram: a heavy head, its steel stamp, the screw that drives it
    ("ram", "ram_head", (-10.5, 34, -7), (21, 9, 14), "iron"),
    ("ram", "ram_band", (-11, 37, -7.5), (22, 3, 15), "copper"),
    ("ram", "stamp", (-8, 31, -5), (16, 3, 10), "steel"),
    ("screw", "screw_core", (-2, 43, -2), (4, 16, 4), "steel"),
    # the balance arm on top that spins the screw
    ("wheel", "arm", (-13, 60.5, -1.5), (26, 2, 3), "iron"),
    ("wheel", "ball_left", (-17, 60, -2.5), (5, 3.5, 5), "brass"),
    ("wheel", "ball_right", (12, 60, -2.5), (5, 3.5, 5), "brass"),
    ("wheel", "boss", (-2.5, 60, -2.5), (5, 3.5, 5), "copper"),
    # the pot of molten copper behind, and its spout to the die
    ("body", "pot", (-10, 8, 10), (20, 14, 12), "iron"),
    ("body", "pot_lip", (-11, 22, 9), (22, 2, 1.5), "copper"),
    ("body", "pot_lip_back", (-11, 22, 21.5), (22, 2, 1.5), "copper"),
    ("body", "pot_lip_left", (-11, 22, 10.5), (1.5, 2, 11), "copper"),
    ("body", "pot_lip_right", (9.5, 22, 10.5), (1.5, 2, 11), "copper"),
    ("body", "molten", (-9.5, 22, 10.5), (19, 1, 11), "molten"),
    ("body", "spout", (-2, 21, 6.5), (4, 1, 4), "copper"),
    ("body", "spout_run", (-1, 22, 6), (2, 0.6, 3.5), "molten"),
    # copper pipes up the outside of the pillars
    ("body", "pipe_left", (-23, 8, -2), (3, 42, 4), "copper"),
    ("body", "pipe_right", (20, 8, -2), (3, 42, 4), "copper"),
    ("body", "pipe_back_left", (-23, 10, 2), (3, 4, 12), "copper"),
    ("body", "pipe_back_right", (20, 10, 2), (3, 4, 12), "copper"),
    ("body", "pipe_in_left", (-20, 10, 11), (10, 4, 3), "copper"),
    ("body", "pipe_in_right", (10, 10, 11), (10, 4, 3), "copper"),
    # the chute, and the open coffin the rounds roll into
    ("body", "chute", (-8, 15, -16), (16, 1, 9), "steel", (30, 0, 0), (0, 16, -11)),
    ("body", "chute_side_left", (-9, 15, -16), (1, 3, 9), "iron", (30, 0, 0), (0, 16, -11)),
    ("body", "chute_side_right", (8, 15, -16), (1, 3, 9), "iron", (30, 0, 0), (0, 16, -11)),
    ("body", "coffin_floor", (-13, 8, -23), (26, 1, 9), "wood"),
    ("body", "coffin_front", (-13, 9, -23), (26, 4, 1), "wood"),
    ("body", "coffin_back", (-13, 9, -15), (26, 2, 1), "wood"),
    ("body", "coffin_left", (-14, 8, -23), (1, 5, 9), "wood"),
    ("body", "coffin_right", (13, 8, -23), (1, 5, 9), "wood"),
    ("body", "coffin_cross", (-1, 9.5, -23.4), (2, 3, 0.4), "bone"),
    ("body", "coffin_cross_bar", (-2, 11, -23.4), (4, 1, 0.4), "bone"),
    # candles at the front corners
    ("body", "candle_a", (-21, 8, -21), (3, 6, 3), "wax"),
    ("body", "candle_b", (-18, 8, -18), (2, 3, 2), "wax"),
    ("body", "candle_c", (18, 8, -21), (3, 4, 3), "wax"),
    ("body", "candle_d", (17, 8, -17), (2, 7, 2), "wax"),
    ("body", "flame_a", (-20, 14, -20), (1, 2, 1), "flame"),
    ("body", "flame_b", (-17.5, 11, -17.5), (1, 2, 1), "flame"),
    ("body", "flame_c", (19, 12, -20), (1, 2, 1), "flame"),
    ("body", "flame_d", (17.5, 15, -16.5), (1, 2, 1), "flame"),
]
# the screw's thread
for _y in range(44, 59, 2):
    BOXES.append(("screw", "thread%d" % _y, (-2.8, _y, -2.8), (5.6, 0.8, 5.6), "dark", (0, (_y * 23) % 90, 0), (0, _y, 0)))
# rounds already lying in the coffin
for _i, (_x, _z, _r) in enumerate([(-10, -21, 10), (-7, -19, -30), (-3, -20.5, 70), (1, -18.5, 15), (4, -21, -20), (8, -19, 50), (-9, -17, 85), (6, -16.8, 5)]):
    BOXES.append(("body", "spent%d" % _i, (_x, 9 + (_i % 2) * 0.4, _z), (1.6, 1.6, 4), "brass", (0, _r, 0), (_x + 0.8, 9.8, _z + 2)))
    BOXES.append(("body", "spent_tip%d" % _i, (_x + 0.3, 9.3 + (_i % 2) * 0.4, _z - 1.2), (1, 1, 1.2), "copper", (0, _r, 0), (_x + 0.8, 9.8, _z + 2)))
# the rounds a stamp makes: they stand on the die and slide down the chute
for _i in range(SHELLS):
    _x = -6 + _i * 3
    BOXES.append(("shell%d" % _i, "shell%d_case" % _i, (_x - 1, 22, -6), (2, 2, 4), "brass"))
    BOXES.append(("shell%d" % _i, "shell%d_tip" % _i, (_x - 0.6, 22.4, -7.5), (1.2, 1.2, 1.5), "copper"))

HIDE, SHOW = [0, 0, 0], [1, 1, 1]


def _roll(i):
    """Out from under the ram once it lifts, down the chute, a bounce, and still in the coffin until the next one."""
    t = 0.3 + 0.1 * ((i * 2) % SHELLS)
    return {"scale": {0.0: HIDE, t - 0.02: HIDE, t: SHOW, t + 1.05: SHOW, t + 1.15: HIDE, 2.0: HIDE},
            "position": {0.0: [0, 0, 0], t: [0, 0, 0], t + 0.12: [0, 0, -3], t + 0.34: [0, -9, -11], t + 0.42: [0, -7.5, -12.5],
                         t + 0.52: [0, -12, -14], 2.0: [0, -12, -14]},
            "rotation": {0.0: [0, 0, 0], t: [0, 0, 0], t + 0.34: [0, 0, 180 + 40 * i], t + 0.52: [0, 20 * i - 40, 360], 2.0: [0, 20 * i - 40, 360]}}


# "idle" and "empty" loop; "wind" plays while F is held (16 ticks), "slam" and "roll" when it stamps.
ANIMATIONS = {
    "idle": {"loop": True, "length": 1.0, "bones": {"eyes": {"scale": {0.0: HIDE}}}},
    "wind": {"loop": False, "length": 1.0, "bones": {
        "ram": {"position": {0.0: [0, 0, 0], 0.8: [0, 8, 0], 1.0: [0, 8, 0]}},
        "screw": {"rotation": {0.0: [0, 0, 0], 0.8: [0, 540, 0], 1.0: [0, 540, 0]}, },
        "wheel": {"rotation": {0.0: [0, 0, 0], 0.8: [0, 540, 0], 1.0: [0, 540, 0]}},
        "eyes": {"scale": {0.0: HIDE, 0.2: [0.4, 0.4, 1], 0.8: SHOW, 1.0: SHOW}},
    }},
    "slam": {"loop": False, "length": 0.75, "bones": {
        "ram": {"position": {0.0: [0, 8, 0], 0.13: [0, -8.9, 0], 0.18: [0, -7.5, 0], 0.23: [0, -8.9, 0], 0.35: [0, -8.9, 0], 0.75: [0, 0, 0]}},
        "screw": {"rotation": {0.0: [0, 540, 0], 0.13: [0, 0, 0], 0.75: [0, 0, 0]}},
        "wheel": {"rotation": {0.0: [0, 540, 0], 0.13: [0, 0, 0], 0.75: [0, -180, 0]}},
        "body": {"position": {0.0: [0, 0, 0], 0.12: [0, 0, 0], 0.15: [0, -0.6, 0], 0.2: [0.3, 0.3, 0], 0.26: [-0.2, 0, 0], 0.34: [0, 0, 0]}},
        "eyes": {"scale": {0.0: SHOW, 0.13: [1.3, 1.3, 1], 0.4: SHOW, 0.75: HIDE}},
    }},
    "empty": {"loop": True, "length": 1.0, "bones": {"shell%d" % i: {"scale": {0.0: HIDE}} for i in range(SHELLS)}},
    "roll": {"loop": False, "length": 2.0, "bones": {"shell%d" % i: _roll(i) for i in range(SHELLS)}},
}
