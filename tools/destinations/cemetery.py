"""The Cemetery's destinations (each is also a DestinationDef in Defaults, under the Cemetery's zone).

Every map has a shop marker (the stall), a vending marker on the same spot (in that roll the machine stands where the
keeper would) and two weapon_wall markers beside the way in to it, so every shop roll has a place. Ambushes are kept
behind walls, out of the counter's sight.
"""
from destmap import *


def headstones(m, cells, names=("headstone_round", "headstone_cross", "headstone_leaning", "headstone_broken")):
    """One-block grave markers in a row, cycling through the kinds, all facing the same way."""
    for i, (x, z, f) in enumerate(cells):
        m.mark("prop", x, z, name=names[i % len(names)], facing=f)


def sextons_lodge(name="sextons_lodge"):
    """The Sexton's Lodge: where the gravedigger lived, at the edge of the new burial field, two cells long. The road
    comes in from the west through a lychgate in the old cemetery wall, past the grave bell and the crow tree, and runs
    on east; a path goes north between the grave rows. The sexton still sells to the living from the back of his lodge,
    facing its door, between the coffins he was making."""
    m = Map(48, 20)
    m.rect("ground", 0, 0, 47, 19, GROUND)
    for x, z in [(0, 0), (1, 0), (2, 0), (0, 1), (0, 2), (47, 0), (46, 0), (47, 1), (0, 19), (1, 19), (0, 18), (47, 19),
                 (16, 0), (17, 0), (29, 19), (30, 19), (0, 14), (0, 15), (47, 5), (25, 19), (9, 19), (10, 19)]:
        m.put("ground", x, z, VOID)
    # The road, west to east, with a kink round the statue; and the path north between the grave rows.
    m.rect("ground", 0, 9, 21, 11, PATH)
    m.rect("ground", 20, 10, 47, 12, PATH)
    m.rect("ground", 37, 0, 39, 9, PATH)
    for x, z in [(4, 8), (12, 12), (19, 8), (27, 13), (33, 9), (44, 9)]:
        m.put("ground", x, z, RUBBLE)
    # The old cemetery wall, north and south of the lychgate, broken through in one place (a second way past it).
    for z in list(range(1, 9)) + list(range(12, 19)):
        m.put("walls", 6, z, LOWWALL)
        m.put("height", 6, z, H(2))
    for z in (3, 4):
        m.put("walls", 6, z, None)
        m.put("ground", 6, z, RUBBLE)
        m.put("ground", 7, z, RUBBLE)
    m.mark("prop", 6, 10, name="lychgate", big="true", facing="e")
    # The grave bell on its plinth, north of the road: a step up, a low kerb round it.
    m.rect("elevation", 10, 2, 15, 6, H(1))
    m.rect("ground", 10, 2, 15, 6, PATH)
    m.box("walls", 9, 1, 16, 7, LOWWALL)
    for x in (12, 13):
        m.put("walls", x, 7, None)
    m.mark("prop", 12, 4, name="grave_bell", big="true", facing="s")
    m.mark("prop", 14, 3, name="votive_candles")
    m.mark("prop", 11, 3, name="urn")
    # The crow tree, south of the road, among old leaning stones and briar.
    m.rect("ground", 10, 14, 16, 18, RUBBLE)
    m.mark("prop", 13, 16, name="hanging_tree", big="true", facing="n")
    m.mark("prop", 10, 14, name="raven_post")
    m.mark("prop", 16, 18, name="raven_post")
    headstones(m, [(8, 13, "n"), (8, 16, "n"), (18, 14, "n"), (18, 17, "n")], ("headstone_leaning", "headstone_broken"))
    m.mark("prop", 11, 18, name="briar")
    m.mark("prop", 17, 15, name="briar")
    # A mourner by the road where it kinks.
    m.mark("prop", 22, 14, name="mourner_statue", big="true", facing="n")
    # The burial field: railings round it, a yew hedge along the road, grave rows either side of the north path.
    m.box("walls", 20, 0, 46, 8, FENCE)
    for x in (37, 38, 39):
        m.put("walls", x, 0, None)
        m.put("walls", x, 8, None)
    for x in (21, 22, 45):
        m.put("walls", x, 8, None)
    for x in list(range(24, 36)):
        m.put("walls", x, 8, HEDGE)
        m.put("height", x, 8, H(2))
    for x in (29, 30):
        m.put("walls", x, 8, None)
    headstones(m, [(x, 2, "s") for x in (22, 24, 26, 32, 34)] + [(x, 2, "s") for x in (41, 43)])
    headstones(m, [(x, 5, "s") for x in (22, 26, 28, 34)] + [(x, 5, "s") for x in (41, 45)], ("headstone_cross", "headstone_round"))
    m.mark("prop", 24, 5, name="open_grave", big="true", facing="s")   # fresh dug: the sexton's last work
    m.mark("prop", 43, 5, name="open_grave", big="true", facing="s")
    m.mark("prop", 29, 3, name="sarcophagus", big="true", facing="s")
    m.mark("prop", 36, 6, name="obelisk", big="true")
    m.mark("prop", 40, 6, name="grave_lantern")
    m.mark("prop", 33, 7, name="grasping_hand")
    # The lodge, south of the road: timber walls, the door on the road; a tool room off its west end.
    m.rect("ground", 32, 14, 44, 18, FLOOR)
    m.box("walls", 31, 13, 45, 19, WALL)
    for x in (37, 38, 39):
        m.put("walls", x, 13, None)  # the door
    for z in (14, 15):
        m.put("walls", 35, z, WALL)  # the tool room's partition
    for x, hh in [(31, 2), (32, 3), (45, 2), (44, 3), (41, 2)]:
        m.put("height", x, 13, H(hh))  # the front wall's broken top
    m.put("walls", 45, 16, None)  # a back way out, through the east end
    m.put("ground", 46, 16, RUBBLE)
    m.mark("shop", 38, 17, facing="n")  # the sexton, at the back of the lodge, facing the door
    m.mark("vending", 38, 17, facing="n")
    m.mark("prop", 41, 15, name="coffin", big="true", facing="e")
    m.mark("prop", 33, 17, name="coffin", big="true", facing="n")
    m.mark("lamp", 32, 14)
    m.mark("lamp", 44, 18)
    m.mark("prop", 34, 14, name="grave_lantern")
    m.mark("chest", 44, 14, facing="w")
    # Gun boards hang on the lodge's road front, either side of the door.
    m.mark("weapon_wall", 33, 12, facing="n")
    m.mark("weapon_wall", 43, 12, facing="n")
    # Lamps along the road.
    for x, z in [(3, 12), (18, 12), (27, 9), (36, 9), (46, 13)]:
        m.mark("lamp", x, z)
    m.mark("prop", 25, 15, name="skull_pile")
    m.mark("prop", 2, 6, name="briar")
    # The ways in: the road west and east, and the path north out of the burial field.
    m.mark("entrance", 0, 10)
    m.mark("entrance", 47, 10)
    m.mark("entrance", 38, 0)
    # Monsters: out of the field's far corners at any time; while someone is inside, out of the open grave, from behind
    # the crow tree, behind the lodge's west end, and round its back.
    m.mark("spawn", 3, 2)
    m.mark("spawn", 45, 1)
    m.mark("ambush", 25, 3)
    m.mark("ambush", 14, 18)
    m.mark("ambush", 28, 17)
    m.mark("ambush", 47, 17)
    m.save(name, {"cell": 28, "gap": 8})


def gravediggers_cottage():
    """The Gravedigger's Cottage: the Sexton's Lodge's layout under its own map name, so its workshop builds (the burnt-out
    alternate, gravediggers_cottage~burnt.nbt) belong to it alone and never to the stone lodge. Defaults gives it
    coffinwood walls through its palette."""
    sextons_lodge("gravediggers_cottage")

def tomb_walk():
    """The Tomb Walk: an avenue of family vaults, two cells long, north to south, with a raised green halfway where an
    obelisk stands among the oldest graves. One vault's iron gate was left open: a candle-keeper sells from inside it,
    facing the avenue across from the way east."""
    m = Map(20, 48)
    m.rect("ground", 0, 0, 19, 47, GROUND)
    for x, z in [(0, 0), (1, 0), (0, 1), (19, 0), (18, 0), (19, 1), (0, 47), (1, 47), (0, 46), (19, 47), (18, 47), (19, 46),
                 (0, 20), (0, 21), (19, 26), (19, 27), (0, 29), (19, 15)]:
        m.put("ground", x, z, VOID)
    # The avenue, north to south; the way east; the green, raised a step, round the obelisk.
    m.rect("ground", 8, 0, 12, 47, PATH)
    m.rect("ground", 13, 37, 19, 39, PATH)
    m.rect("elevation", 2, 19, 17, 28, H(1))
    m.rect("ground", 6, 21, 14, 26, PATH)
    m.rect("ground", 9, 23, 11, 24, GROUND)
    m.mark("prop", 10, 23, name="obelisk", big="true")
    m.mark("prop", 7, 19, name="gargoyle_pillar", big="true", facing="n")
    m.mark("prop", 13, 19, name="gargoyle_pillar", big="true", facing="n")
    m.mark("prop", 7, 28, name="gargoyle_pillar", big="true", facing="s")
    m.mark("prop", 13, 28, name="gargoyle_pillar", big="true", facing="s")
    headstones(m, [(3, 20, "e"), (3, 22, "e"), (3, 25, "e"), (3, 27, "e"), (16, 20, "w"), (16, 23, "w"), (16, 25, "w")])
    m.mark("prop", 5, 24, name="ring_cross", big="true", facing="e")
    m.mark("prop", 15, 27, name="grave_lantern")
    m.mark("prop", 4, 19, name="votive_candles")
    # West vaults. The first is sealed but for its door, a sarcophagus inside and the chest behind it.
    m.rect("ground", 2, 3, 5, 6, FLOOR)
    m.box("walls", 1, 2, 6, 7, WALL)
    m.put("walls", 6, 4, None)
    m.put("walls", 6, 5, None)
    m.mark("prop", 3, 4, name="sarcophagus", big="true", facing="e")
    m.mark("chest", 2, 6, facing="e")
    # The second has fallen in.
    m.rect("ground", 2, 11, 5, 15, RUBBLE)
    m.box("walls", 1, 10, 6, 16, WALL)
    for z in (12, 13):
        m.put("walls", 6, z, None)
    for (x, z), hh in [((6, 10), 1), ((6, 11), 2), ((5, 10), 1), ((1, 14), 2), ((1, 15), 1), ((6, 16), 2), ((3, 16), 1)]:
        m.put("height", x, z, H(hh))
    m.put("walls", 4, 10, None)  # a crack out the back
    m.mark("prop", 4, 13, name="skull_pile")
    # The candle-keeper's vault: the biggest, its gate open on the avenue; the keeper at the back, facing it.
    m.rect("ground", 1, 33, 6, 40, FLOOR)
    m.box("walls", 0, 32, 7, 41, WALL)
    m.put("height", 0, 32, H(5))
    m.put("height", 7, 32, H(5))
    m.put("height", 0, 41, H(5))
    m.put("height", 7, 41, H(5))
    for z in (35, 36, 37):
        m.put("walls", 7, z, None)
    m.mark("shop", 2, 36, facing="e")
    m.mark("vending", 2, 36, facing="e")
    m.mark("prop", 1, 33, name="votive_candles")
    m.mark("prop", 6, 33, name="urn")
    m.mark("prop", 1, 40, name="urn")
    m.mark("prop", 6, 40, name="votive_candles")
    m.mark("lamp", 4, 33)
    m.mark("lamp", 4, 40)
    # Gun boards on the vault's front, either side of the gate.
    m.mark("weapon_wall", 8, 33, facing="e")
    m.mark("weapon_wall", 8, 40, facing="e")
    # The west side's south end: open graves and the mourner.
    m.mark("prop", 3, 44, name="open_grave", big="true", facing="e")
    m.mark("prop", 5, 46, name="briar")
    m.mark("prop", 2, 29, name="mourner_statue", big="true", facing="e")
    # East side: a sealed tomb's front against the hedge; a vault north of the way east; graves south of it.
    m.box("walls", 13, 2, 19, 8, HEDGE)
    for z in range(3, 8):
        m.put("walls", 13, z, None)
    m.mark("prop", 16, 5, name="mausoleum_front", big="true", facing="w")
    m.rect("ground", 15, 11, 18, 15, FLOOR)
    m.box("walls", 14, 10, 19, 16, WALL)
    for z in (12, 13):
        m.put("walls", 14, z, None)
    m.mark("prop", 17, 12, name="coffin", big="true", facing="s")
    m.mark("prop", 18, 15, name="grave_lantern")
    m.rect("ground", 15, 42, 18, 45, FLOOR)
    m.box("walls", 14, 41, 19, 46, WALL)
    m.put("walls", 14, 43, None)
    m.put("walls", 14, 44, None)
    m.mark("prop", 16, 43, name="sarcophagus", big="true", facing="s")
    headstones(m, [(15, 31, "w"), (17, 31, "w"), (15, 34, "w"), (17, 34, "w")], ("headstone_cross", "headstone_round", "headstone_broken"))
    m.mark("prop", 16, 30, name="raven_post")
    # Railings along the avenue's edges, broken here and there.
    for z in list(range(0, 2)) + list(range(29, 31)) + list(range(45, 48)):
        m.put("walls", 7, z, FENCE)
    for z in list(range(17, 19)) + list(range(29, 31)):
        m.put("walls", 13, z, FENCE)
    # Lamps down the avenue.
    for x, z in [(7, 9), (13, 9), (7, 17), (13, 35), (7, 44), (13, 41)]:
        m.mark("lamp", x, z)
    # The ways in: the avenue north and south, and east.
    m.mark("entrance", 10, 0)
    m.mark("entrance", 10, 47)
    m.mark("entrance", 19, 38)
    # Monsters: out of the green's far ends at any time; while someone is inside, from the fallen vault, behind the
    # sealed tomb, inside the north-east vault and the south-east one.
    m.mark("spawn", 1, 24)
    m.mark("spawn", 18, 22)
    m.mark("ambush", 3, 12)
    m.mark("ambush", 18, 4)
    m.mark("ambush", 16, 14)
    m.mark("ambush", 17, 44)
    m.save("tomb_walk", {"cell": 28, "gap": 8})


def chapel_of_rest(name="chapel_of_rest"):
    """The Chapel of Rest: a small mortuary chapel, one cell, roofless now, where the dead were laid out before burial.
    Pews either side of the aisle; a breach in its east wall; the crow tree behind it. A keeper sells candles and holy
    water from the altar end, facing the door."""
    m = Map(20, 20)
    m.rect("ground", 0, 0, 19, 19, GROUND)
    for x, z in [(0, 0), (1, 0), (0, 1), (19, 0), (18, 0), (19, 1), (0, 19), (19, 19), (18, 19), (19, 18), (0, 18), (7, 0)]:
        m.put("ground", x, z, VOID)
    # Paths: from the south up to the door; from the west round the chapel's corner.
    m.rect("ground", 9, 13, 11, 19, PATH)
    m.rect("ground", 0, 9, 3, 11, PATH)
    m.rect("ground", 2, 11, 4, 16, PATH)
    m.rect("ground", 4, 14, 9, 16, PATH)
    # The chapel: walls 4 high, a taller gable at the altar end, broken down along the east side.
    m.rect("ground", 6, 3, 13, 11, FLOOR)
    m.box("walls", 5, 2, 14, 12, WALL)
    for x in range(5, 15):
        m.put("height", x, 2, H(5))
    m.put("height", 9, 2, H(6))
    m.put("height", 10, 2, H(6))
    for x in (9, 10, 11):
        m.put("walls", x, 12, None)  # the door
    for z, hh in [(4, 2), (5, 3), (8, 1), (11, 3)]:
        m.put("height", 14, z, H(hh))
    for z in (9, 10):
        m.put("walls", 14, z, None)  # the breach
        m.put("ground", 15, z, RUBBLE)
    m.put("ground", 16, 10, RUBBLE)
    m.put("height", 5, 6, H(2))  # a window, low
    # Pews (low walls) either side of the aisle.
    for z in (8, 10):
        m.rect("walls", 6, z, 8, z, LOWWALL)
        if z == 8 or name == "vigil_chapel":              # the stone chapel's south-east pew made way for the arch
            m.rect("walls", 12, z, 13, z, LOWWALL)
    m.mark("shop", 10, 4, facing="s")  # the keeper at the altar end, facing the door
    m.mark("vending", 10, 4, facing="s")
    m.mark("prop", 6, 3, name="votive_candles")
    m.mark("prop", 13, 3, name="votive_candles")
    m.mark("prop", 7, 6, name="coffin", big="true", facing="s")  # one still laid out on its trestle
    m.mark("lamp", 6, 11)
    m.mark("lamp", 13, 7)
    if name == "vigil_chapel":
        m.mark("chest", 13, 11, facing="w")
    else:
        m.mark("chest", 12, 11, facing="n")
    # Gun boards on the chapel's front, either side of the door.
    m.mark("weapon_wall", 7, 13, facing="s")
    m.mark("weapon_wall", 13, 13, facing="s")
    # The crow tree behind the chapel's east end, and graves all round.
    m.mark("prop", 17, 4, name="hanging_tree", big="true", facing="w")
    m.mark("prop", 16, 7, name="raven_post")
    headstones(m, [(13, 15, "s"), (15, 15, "s"), (17, 15, "s"), (13, 17, "s"), (15, 17, "s"), (17, 13, "s")])
    headstones(m, [(6, 18, "n"), (2, 3, "e"), (2, 6, "e"), (6, 17, "n")], ("headstone_leaning", "headstone_cross"))
    m.mark("prop", 7, 18, name="open_grave", big="true", facing="w")
    m.mark("prop", 1, 13, name="mourner_statue", big="true", facing="e")
    m.mark("prop", 16, 17, name="grave_lantern")
    m.mark("prop", 3, 1, name="briar")
    m.mark("lamp", 8, 13)
    m.mark("lamp", 12, 18)
    # The ways in: south to the door, and west.
    m.mark("entrance", 10, 19)
    m.mark("entrance", 0, 10)
    # Monsters: out of the far corners at any time; while someone is inside, from behind the altar wall, behind the
    # crow tree, round the chapel's west side and from the graves by the door.
    m.mark("spawn", 2, 1)
    m.mark("spawn", 18, 17)
    m.mark("ambush", 11, 1)
    m.mark("ambush", 18, 8 if name == "vigil_chapel" else 14)
    m.mark("ambush", 3, 7)
    m.mark("ambush", 17, 18)
    if name == "chapel_of_rest":
        # The breach is the arch into the Cartridge Press's own side chapel (PressPlaces.sideChapel).
        m.mark("press", 17, 10, facing="w", metal="gold", setting="side_chapel")
    m.save(name, {"cell": 28, "gap": 8})



def vigil_chapel():
    """The Vigil Chapel: the Chapel of Rest's layout under its own map name, so its workshop builds (the burnt-out
    alternate, vigil_chapel~burnt.nbt) belong to it alone and never to the stone chapel. Defaults gives it coffinwood
    walls and pews through its palette."""
    chapel_of_rest("vigil_chapel")


MAPS = [sextons_lodge, gravediggers_cottage, tomb_walk, chapel_of_rest, vigil_chapel]
