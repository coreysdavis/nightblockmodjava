"""The Crypt's key machine (0.187.0): a steel skull like the ones on the skull doors, its crown sawn off to make a
crucible. It leans over a stone slab, opens its jaw and pours molten copper into the key cut in the mould.

Units, axes and paints as in tools/press/press_spec.py: pixels, front to the north (-z), a footprint of -24..24.
"""
TILT, TP = (28, 0, 0), (0, 16, -11)              # the mould lies tipped towards whoever stands before it
BONES = {
    "body": (None, (0, 0, 0)),
    "lever": ("body", (23, 24, -4)),
    "skull": ("body", (0, 38, -3)),
    "jaw": ("skull", (0, 28, 1)),
    "eyes": ("skull", (0, 36, -13)),
    "melt": ("skull", (0, 34, -4)),
    "ingots": ("skull", (0, 42, -4)),
    "stream": ("body", (0, 27, -10)),
    "hot": ("body", (0, 17, -11)),
    "key": ("body", (0, 17, -11)),
}
BOXES = [
    ("body", "plinth", (-24, 0, -22), (48, 5, 44), "stone"),
    ("body", "step", (-23, 5, -21), (46, 2, 42), "terracotta"),
    # the slab, a fire behind bars in its front
    ("body", "slab", (-15, 7, -19), (30, 5, 18), "stone"),
    ("body", "slab_band", (-15.5, 10.5, -19.5), (31, 2, 19), "terracotta"),
    ("body", "grate_dark", (-9, 7, -19.3), (18, 3.5, 0.4), "dark"),
    ("body", "coals", (-8, 7, -19.7), (16, 2, 0.6), "molten"),
    # the back wall with its arch
    ("body", "wall", (-21, 7, 10), (42, 43, 8), "stone"),
    ("body", "wall_cap", (-23, 50, 8), (46, 4, 12), "terracotta"),
    ("body", "wall_top", (-19, 54, 10), (38, 2, 8), "stone"),
    ("body", "recess", (-12, 16, 9.6), (24, 32, 0.5), "dark"),
    # pillars and the axle the skull hangs on
    ("body", "pillar_left", (-22, 7, -8), (7, 36, 18), "stone"),
    ("body", "pillar_right", (15, 7, -8), (7, 36, 18), "stone"),
    ("body", "foot_left", (-23, 7, -9), (9, 4, 19), "terracotta"),
    ("body", "foot_right", (14, 7, -9), (9, 4, 19), "terracotta"),
    ("body", "collar_left", (-23, 41, -9), (9, 3, 19), "terracotta"),
    ("body", "collar_right", (14, 41, -9), (9, 3, 19), "terracotta"),
    ("body", "axle", (-16, 36.5, -4.5), (32, 3, 3), "iron"),
    ("body", "axle_cap_left", (-16, 35, -6), (2, 6, 6), "steel"),
    ("body", "axle_cap_right", (14, 35, -6), (2, 6, 6), "steel"),
    # the mould
    ("body", "mould_bed", (-13, 11, -18), (26, 4, 14), "stone", TILT, TP),
    ("body", "mould_rest", (-12, 12, -10), (24, 3, 9), "stone"),
    ("body", "mould", (-12, 15, -17.5), (24, 1.6, 13), "iron", TILT, TP),
    # the skull: a pan with a face
    ("skull", "pan", (-9, 30, -13), (18, 3, 17), "steel"),
    ("skull", "face", (-9, 32, -14), (18, 11, 3), "steel"),
    ("skull", "back", (-9, 32, 2), (18, 11, 3), "steel"),
    ("skull", "side_left", (-10, 32, -12), (3, 11, 15), "steel"),
    ("skull", "side_right", (7, 32, -12), (3, 11, 15), "steel"),
    ("skull", "rim_front", (-9.5, 43, -14.5), (19, 1.2, 3), "copper"),
    ("skull", "rim_back", (-9.5, 43, 2.5), (19, 1.2, 3), "copper"),
    ("skull", "rim_left", (-10.5, 43, -11.5), (3, 1.2, 14), "copper"),
    ("skull", "rim_right", (7.5, 43, -11.5), (3, 1.2, 14), "copper"),
    ("skull", "brow", (-8.5, 39.5, -15), (17, 2, 1.5), "steel"),
    ("skull", "socket_left", (-7.5, 34, -14.4), (6, 5.5, 0.6), "dark"),
    ("skull", "socket_right", (1.5, 34, -14.4), (6, 5.5, 0.6), "dark"),
    ("skull", "nose", (-1, 30.8, -14.4), (2, 3, 0.6), "dark"),
    ("skull", "cheeks", (-6.5, 27, -13), (13, 5, 10), "steel"),
    ("skull", "throat", (-5, 27, -13.3), (10, 2.5, 0.5), "dark"),
    ("skull", "run_left", (-5.5, 37.5, -14.7), (1, 6, 0.6), "copper"),
    ("skull", "run_right", (5, 40, -14.7), (1, 4, 0.6), "copper"),
    ("jaw", "jaw_bone", (-6, 21, -12.5), (12, 3, 12), "steel"),
    ("jaw", "jaw_left", (-7, 21, -4), (2, 8, 5), "steel"),
    ("jaw", "jaw_right", (5, 21, -4), (2, 8, 5), "steel"),
    ("eyes", "eye_left", (-6, 35.5, -14.8), (3, 3, 0.6), "molten"),
    ("eyes", "eye_right", (3, 35.5, -14.8), (3, 3, 0.6), "molten"),
    ("melt", "pool", (-7, 33, -11), (14, 8, 13), "molten"),
    ("stream", "pour", (-1.5, 16.4, -11.5), (3, 10, 3), "molten"),
    ("stream", "pour_foot", (-2.5, 16.4, -12.5), (5, 1, 5), "molten"),
    # the lever, a thigh bone for a handle
    ("lever", "boss", (22, 22, -6), (2, 4, 4), "iron"),
    ("lever", "arm", (22.3, 24, -4.7), (1.4, 12, 1.4), "iron"),
    ("lever", "bone", (22, 35, -5), (2, 9, 2), "bone"),
    ("lever", "knuckle", (21.5, 43.5, -5.7), (3, 2.5, 3.4), "bone"),
    # candles
    ("body", "candle_a", (-21, 7, -19), (3, 6, 3), "wax"),
    ("body", "candle_b", (-18, 7, -16), (2, 3, 2), "wax"),
    ("body", "candle_c", (18, 7, -19), (3, 4, 3), "wax"),
    ("body", "flame_a", (-20, 13, -18), (1, 2, 1), "flame"),
    ("body", "flame_b", (-17.5, 10, -15.5), (1, 2, 1), "flame"),
    ("body", "flame_c", (19, 11, -18), (1, 2, 1), "flame"),
]
for _i, _x in enumerate(range(-5, 5, 2)):
    BOXES.append(("skull", "tooth%d" % _i, (_x, 25, -13.4), (1.6, 2.2, 1.2), "bone"))
    BOXES.append(("jaw", "low%d" % _i, (_x, 24, -12.9), (1.6, 1.4, 1.2), "bone"))
for _i, _x in enumerate((-7, -3.5, 0, 3.5, 7)):
    BOXES.append(("body", "bar%d" % _i, (_x - 0.5, 7, -20.2), (1, 4, 0.8), "steel"))
# one skull at either end of the wall's cap
for _s in (-1, 1):
    BOXES.append(("body", "cap_skull%d" % _s, (_s * 18 - 2.5, 54, 8.5), (5, 4, 5), "bone"))
    BOXES.append(("body", "cap_eye_a%d" % _s, (_s * 18 - 1.8, 55.5, 8.2), (1.2, 1.2, 0.4), "dark"))
    BOXES.append(("body", "cap_eye_b%d" % _s, (_s * 18 + 0.6, 55.5, 8.2), (1.2, 1.2, 0.4), "dark"))
# ingots that drop into the crown when somebody pays for a key
for _i, (_x, _z, _r) in enumerate([(-3, -6, 10), (1, -3, -30), (-1, -7, 70)]):
    BOXES.append(("ingots", "ingot%d" % _i, (_x - 2.5, 42 + 3 * _i, _z), (5, 2, 2.6), "copper", (0, _r, 0), (_x, 43 + 3 * _i, _z + 1.3)))


def key(grow, y, h, paint, bone, tag):
    """The key lying in the mould: a skull for its bow, two teeth. The same shape is the cut, the hot copper and the key."""
    parts = [(-10, -14.5, 6, 6), (-9, -8.5, 4, 1.5), (-4, -12.6, 13, 2.2), (4, -10.4, 1.8, 3), (7.2, -10.4, 1.8, 3.8)]
    for i, (x, z, w, d) in enumerate(parts):
        BOXES.append((bone, "%s%d" % (tag, i), (x - grow, y, z - 2 - grow), (w + 2 * grow, h, d + 2 * grow), paint, TILT, TP))


key(0.5, 16.4, 0.3, "dark", "body", "cut")
key(0.2, 16.5, 0.5, "molten", "hot", "hot")
key(0, 16.6, 1.2, "copper", "key", "key")
for _i, _x in enumerate((-8.8, -5.8)):
    BOXES.append(("key", "key_eye%d" % _i, (_x - 0.6, 17.7, -14.8), (1.3, 0.3, 1.5), "dark", TILT, TP))

HIDE, SHOW = [0, 0, 0], [1, 1, 1]
OFF = {n: {"scale": {0.0: HIDE}} for n in ("ingots", "stream", "hot", "key")}


def idle(full):
    v = SHOW if full else HIDE
    b = dict(OFF, eyes={"scale": {0.0: v}}, melt={"scale": {0.0: v}})
    if full:                                        # it sways a little, heavy with copper
        b["skull"] = {"rotation": {0.0: [0, 0, 0], 1.5: [1.5, 0, 0], 3.0: [0, 0, 0]}}
        b["melt"] = {"scale": {0.0: SHOW, 1.0: [1, 1.05, 1], 2.0: [1, 0.97, 1], 3.0: SHOW}}
    return {"loop": True, "length": 3.0, "bones": b}


def cast(paid):
    b = {
        "lever": {"rotation": {0.0: [0, 0, 0], 0.35: [75, 0, 0], 3.4: [75, 0, 0], 4.0: [0, 0, 0], 6.0: [0, 0, 0]}},
        "skull": {"rotation": {0.0: [0, 0, 0], 1.5: [0, 0, 0], 1.62: [-6, 0, 0], 1.9: [15, 0, 0], 2.3: [13.5, 0, 0], 2.8: [15.5, 0, 0], 3.3: [15, 0, 0], 3.9: [0, 0, 0], 6.0: [0, 0, 0]}},
        "jaw": {"rotation": {0.0: [0, 0, 0], 1.5: [0, 0, 0], 1.85: [32, 0, 0], 3.3: [32, 0, 0], 3.45: [-3, 0, 0], 3.55: [0, 0, 0], 6.0: [0, 0, 0]}},
        "stream": {"scale": {0.0: HIDE, 1.88: [1, 0, 1], 2.02: SHOW, 2.3: [1.15, 1, 1.15], 2.6: [0.9, 1, 0.9], 3.0: SHOW, 3.2: [0.4, 1, 0.4], 3.3: HIDE, 6.0: HIDE}},
        "hot": {"scale": {0.0: HIDE, 2.0: [0, 1, 0], 3.1: SHOW, 3.6: SHOW, 4.3: [1, 0, 1], 4.32: HIDE, 6.0: HIDE}},
        "key": {"scale": {0.0: HIDE, 3.28: HIDE, 3.3: SHOW, 5.6: SHOW, 5.7: HIDE, 6.0: HIDE},
                "position": {0.0: [0, 0, 0], 4.4: [0, 0, 0], 5.0: [0, 7, -9], 6.0: [0, 8, -9]},
                "rotation": {0.0: [0, 0, 0], 4.4: [0, 0, 0], 5.0: [45, 0, 0], 6.0: [45, 0, 0]}},
        "eyes": {"scale": {0.0: HIDE if paid else SHOW, 1.1: HIDE if paid else SHOW, 1.6: [1.4, 1.4, 1], 3.0: SHOW, 3.4: HIDE, 6.0: HIDE}},
        "melt": {"scale": {0.0: HIDE if paid else SHOW, 0.8: HIDE if paid else SHOW, 1.4: SHOW, 1.9: SHOW, 3.3: [1, 0, 1], 3.35: HIDE, 6.0: HIDE}},
        "ingots": {"scale": {0.0: HIDE, 6.0: HIDE}},
    }
    if paid:
        b["ingots"] = {"scale": {0.0: SHOW, 1.0: SHOW, 1.1: HIDE, 6.0: HIDE},
                       "position": {0.0: [0, 14, 0], 0.45: [0, -2, 0], 0.55: [0, 0, 0], 0.65: [0, -2, 0], 1.0: [0, -8, 0], 6.0: [0, -8, 0]}}
    return {"loop": False, "length": 6.0, "bones": b}


ANIMATIONS = {"full": idle(True), "empty": idle(False), "cast": cast(False), "cast_paid": cast(True)}
