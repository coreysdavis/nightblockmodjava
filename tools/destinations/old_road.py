"""The Old Road's destinations (each is also a DestinationDef in Defaults, under the Old Road's zone)."""
from destmap import *


def waystation():
    """The Waystation (the Old Road): a coaching inn fallen into ruin, two cells long. The merchant has set up inside
    the inn's broken hall; the yard has a well among the hedges, a terrace, a shrine nook and a cart yard."""
    m = Map(48, 20)
    m.rect("ground", 0, 0, 47, 19, GROUND)
    # A ragged outline: the corners and some of the rim fall away.
    for x, z in [(0, 0), (1, 0), (0, 1), (47, 0), (46, 0), (47, 1), (0, 19), (1, 19), (0, 18), (47, 19), (46, 19), (47, 18),
                 (12, 0), (13, 0), (27, 0), (28, 19), (29, 19), (0, 4), (47, 15), (20, 19), (21, 19)]:
        m.put("ground", x, z, VOID)
    # The road through, west to east, and the way south from the cart yard.
    m.rect("ground", 0, 9, 47, 11, PATH)
    m.rect("ground", 37, 11, 39, 19, PATH)
    for x in range(2, 46, 7):
        m.put("ground", x, 8, RUBBLE)
    # The inn: walls 4 high, broken down in places; a floor of boards; the door on the yard side.
    m.rect("ground", 29, 2, 44, 6, FLOOR)
    m.box("walls", 28, 1, 45, 7, WALL)
    for x in (36, 37):
        m.put("walls", x, 7, None)  # the door
    for x, hh in [(28, 2), (29, 2), (45, 3), (33, 1), (40, 2), (41, 1)]:
        m.put("height", x, 1, H(hh))
    for z in range(2, 6):
        m.put("height", 45, z, H(3))
    m.put("walls", 45, 4, None)
    m.put("ground", 46, 4, RUBBLE)  # a hole in the end wall, and the rubble out of it
    m.mark("shop", 36, 3, facing="s")  # the merchant, at the back of the hall, facing the door
    m.mark("lamp", 30, 3)
    m.mark("lamp", 43, 3)
    m.mark("prop", 31, 5)
    m.mark("prop", 42, 5)
    # Gun boards hang on the inn's yard wall either side of the door.
    m.mark("weapon_wall", 31, 8, facing="s")
    m.mark("weapon_wall", 42, 8, facing="s")
    # The terrace: a step up, low walls round it, the chest at the back.
    m.rect("elevation", 15, 1, 24, 6, H(1))
    m.rect("ground", 15, 1, 24, 6, FLOOR)
    m.box("walls", 14, 1, 25, 7, LOWWALL)
    for x in (19, 20):
        m.put("walls", x, 7, None)
    m.mark("chest", 23, 2, facing="s")
    m.mark("tree", 16, 2)
    m.mark("lamp", 24, 6)
    # The shrine nook, west of the terrace: walls on three sides, the vending spot inside.
    m.box("walls", 3, 2, 9, 6, WALL)
    for x in range(4, 9):
        m.put("walls", x, 6, None)
    m.rect("ground", 4, 3, 8, 5, FLOOR)
    m.mark("vending", 6, 3, facing="s")
    m.mark("lamp", 4, 5)
    # The garden south-west: hedges round a well.
    m.box("walls", 12, 13, 25, 18, HEDGE)
    for x in (18, 19):
        m.put("walls", x, 13, None)
    m.box("walls", 16, 15, 21, 17, HEDGE)
    for z in (16,):
        m.put("walls", 16, z, None)
    m.rect("ground", 18, 16, 19, 16, WATER)
    m.box("walls", 17, 15, 20, 17, LOWWALL)
    m.rect("walls", 18, 16, 19, 16, None)
    m.put("walls", 17, 16, None)
    m.mark("prop", 14, 15)
    m.mark("prop", 23, 17)
    m.mark("tree", 3, 15)
    m.mark("tree", 9, 17)
    # The cart yard south-east: fences, rubble, a lamp at the gate south.
    m.box("walls", 29, 13, 46, 18, FENCE)
    for x in (37, 38, 39):
        m.put("walls", x, 13, None)
        m.put("walls", x, 18, None)
    m.rect("ground", 31, 14, 35, 17, RUBBLE)
    m.mark("prop", 32, 15, name="", big="true")
    m.mark("prop", 44, 16)
    m.mark("lamp", 36, 17)
    m.mark("lamp", 40, 17)
    # Lamps along the road, and odds and ends.
    for x in (5, 26, 46):
        m.mark("lamp", x, 12)
    m.mark("prop", 12, 8)
    m.mark("prop", 27, 12)
    # The ways in: the road west and east, and south out of the cart yard.
    m.mark("entrance", 0, 10)
    m.mark("entrance", 47, 10)
    m.mark("entrance", 38, 19)
    # Where monsters come in: "spawn" like a road's end, any time; "ambush" only while someone is inside the place -
    # out of the garden's far corner, through the hole in the inn's end wall, from behind the terrace.
    m.mark("spawn", 24, 0)
    m.mark("spawn", 46, 17)
    m.mark("ambush", 2, 17)
    m.mark("ambush", 46, 3)
    m.mark("ambush", 24, 8)
    m.mark("ambush", 33, 16)
    m.save("waystation", {"cell": 28, "gap": 8})


MAPS = [waystation]
