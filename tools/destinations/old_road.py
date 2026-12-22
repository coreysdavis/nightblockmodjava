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



def crooked_lantern():
    """The Crooked Lantern (the Old Road): a tavern and its yard, two cells long. The road comes in at the yard, past
    the barn; the tavern's door opens on a long common room, and the merchant keeps the bar at its far end, facing the
    door. A kitchen behind the bar, a back yard and a lane south; a beer garden round the well."""
    m = Map(48, 20)
    m.rect("ground", 0, 0, 47, 19, GROUND)
    for x, z in [(0, 0), (1, 0), (0, 1), (47, 0), (47, 1), (0, 19), (1, 19), (0, 18), (47, 19), (46, 19),
                 (14, 0), (15, 0), (30, 0), (31, 0), (24, 19), (25, 19), (0, 5), (47, 6), (47, 7)]:
        m.put("ground", x, z, VOID)
    # The road in from the west to the tavern door, and the track north through the barn.
    m.rect("ground", 0, 9, 21, 11, PATH)
    m.rect("ground", 9, 0, 11, 8, PATH)
    for x in (3, 8, 14, 19):
        m.put("ground", x, 12, RUBBLE)
    # The barn, north-west: wooden walls three high, doors north and an open front of fence on the road side.
    m.rect("ground", 3, 2, 17, 6, FLOOR)
    m.box("walls", 2, 1, 18, 7, WALL)
    m.rect("height", 2, 1, 18, 7, H(3))
    for x in range(9, 12):
        m.put("walls", x, 1, None)  # the barn doors north
        m.put("height", x, 1, None)
    for x in range(3, 18):
        m.put("walls", x, 7, FENCE if x not in (8, 9, 10, 11, 12) else None)
        m.put("height", x, 7, None)
    m.mark("prop", 5, 4, name="covered_wagon", big="true", facing="e")  # the drovers' wagon, put up for the night
    m.mark("prop", 15, 2, name="minecraft:hay_block")
    m.mark("prop", 16, 2, name="minecraft:hay_block")
    m.mark("prop", 17, 2, name="minecraft:hay_block")
    m.mark("prop", 17, 3, name="minecraft:hay_block")
    m.mark("prop", 14, 5, name="hitching_post", big="true", facing="s")
    m.mark("lamp", 8, 6)
    m.mark("lamp", 12, 6)
    # The tavern: a common room with the bar at its east end, the kitchen behind it. Walls 4 high; the north wall
    # has fallen low in places, the south wall has windows a step high you can shoot (or climb) over.
    m.rect("ground", 22, 2, 45, 13, FLOOR)
    m.box("walls", 21, 1, 46, 14, WALL)
    for z in (9, 10, 11):
        m.put("walls", 21, z, None)  # the front door, at the end of the road
    for x, hh in [(23, 2), (24, 3), (28, 2), (29, 1), (33, 3), (41, 2)]:
        m.put("height", x, 1, H(hh))
    for x in (26, 27, 31, 32):
        m.put("height", x, 14, H(1))  # the windows
    m.box("walls", 38, 1, 38, 14, WALL)  # between the bar and the kitchen
    for z in (11, 12):
        m.put("walls", 38, z, None)
    # The bar: the merchant behind it at the far end of the room, facing the door; barrels either side for the counter.
    m.mark("shop", 36, 7, facing="w")
    for z in (3, 4, 10):
        m.mark("prop", 35, z, name="minecraft:barrel[facing=up]")
    m.mark("prop", 37, 2, name="minecraft:barrel[facing=west]")
    m.mark("prop", 37, 13, name="minecraft:barrel[facing=west]")
    # The stage in the north-west corner, a step up, where the jukebox of the house would be: the vending spot.
    m.rect("elevation", 22, 2, 26, 5, H(1))
    m.mark("vending", 23, 3, facing="s")
    m.mark("lamp", 26, 5)
    # The hearth on the north wall, and tables about the room.
    m.mark("prop", 31, 2, name="minecraft:campfire[facing=south]")
    m.mark("prop", 30, 2, name="minecraft:cobblestone")
    m.mark("prop", 32, 2, name="minecraft:cobblestone")
    for x, z in [(27, 8), (31, 5), (30, 11), (25, 12)]:
        m.mark("prop", x, z, name="board_table")
    for x, z, f in [(26, 8, "e"), (28, 8, "w"), (31, 6, "n"), (29, 11, "e"), (31, 11, "w"), (25, 11, "s")]:
        m.mark("prop", x, z, name="board_chair", facing=f)
    m.mark("lamp", 22, 13)
    m.mark("lamp", 34, 13)
    # Gun boards on the inside of the south wall, between the windows.
    m.mark("weapon_wall", 29, 13, facing="n")
    m.mark("weapon_wall", 24, 13, facing="n")
    # The kitchen: the cooking fire, the stores, the landlord's chest; the back door south.
    m.mark("prop", 45, 6, name="minecraft:smoker[facing=west]")
    m.mark("prop", 45, 7, name="minecraft:furnace[facing=west]")
    for x, z in [(44, 2), (45, 2), (45, 3), (39, 13), (45, 12)]:
        m.mark("prop", x, z, name="minecraft:barrel[facing=up]")
    m.mark("chest", 40, 2, facing="s")
    m.mark("lamp", 42, 8)
    for x in (40, 41, 42):
        m.put("walls", x, 14, None)
    # The back yard behind the kitchen, fenced, with a broken cart; the lane out south.
    m.rect("ground", 37, 15, 46, 18, RUBBLE)
    m.rect("ground", 37, 15, 41, 19, PATH)
    m.box("walls", 35, 15, 47, 19, FENCE)
    for x in range(36, 42):
        m.put("walls", x, 19, None)
    m.rect("walls", 40, 15, 42, 15, None)
    m.mark("prop", 44, 17, name="broken_cart", big="true", facing="w")
    m.mark("prop", 43, 15, name="crates")
    m.mark("prop", 45, 15, name="grain_sacks")
    m.mark("lamp", 42, 16)
    # The beer garden, south-west: a low wall round it, the well, benches and tables, an old oak.
    m.box("walls", 1, 13, 20, 18, LOWWALL)
    for x in (9, 10, 11):
        m.put("walls", x, 13, None)
    m.mark("prop", 5, 16, name="old_well", big="true", facing="n")
    m.mark("prop", 12, 15, name="stone_bench", big="true", facing="s")
    m.mark("prop", 14, 17, name="board_table")
    m.mark("prop", 13, 17, name="board_chair", facing="e")
    m.mark("prop", 15, 17, name="board_chair", facing="w")
    m.mark("tree", 18, 15)
    m.mark("lamp", 8, 14)
    # The sign at the yard, lamps along the road, odds and ends.
    m.mark("prop", 19, 8, name="inn_sign", big="true", facing="s")
    m.mark("lamp", 4, 8)
    m.mark("lamp", 20, 12)
    m.mark("prop", 1, 12)
    m.mark("prop", 16, 12)
    # Three ways in: the road from the west, the track through the barn, the lane behind the kitchen.
    m.mark("entrance", 0, 10)
    m.mark("entrance", 10, 0)
    m.mark("entrance", 38, 19)
    # Monsters: from the corners of the map at any time; and while someone is inside - from behind the wagon in the
    # barn, out of the kitchen, from behind the cart in the back yard, from behind the oak in the beer garden.
    m.mark("spawn", 2, 17)
    m.mark("spawn", 46, 16)
    m.mark("ambush", 3, 2)
    m.mark("ambush", 43, 4)
    m.mark("ambush", 46, 18)
    m.mark("ambush", 19, 17)
    m.save("crooked_lantern", {"cell": 28, "gap": 8})


def drovers_camp():
    """The Drovers' Camp (the Old Road): one cell, a hollow in the rocks where the cattle drovers stopped and never
    went on. Two wagons drawn up under the crag, a peddler's stall between them looking down the track; a fire in the
    south-west, stores in a nook of rock in the south-east. The track crosses it, and a path comes up from the south."""
    m = Map(20, 20)
    m.rect("ground", 0, 0, 19, 19, GROUND)
    for x, z in [(0, 0), (1, 0), (0, 1), (19, 0), (18, 0), (19, 1), (0, 19), (19, 19), (0, 18), (19, 18), (7, 0), (12, 0)]:
        m.put("ground", x, z, VOID)
    # The track west to east, the path up from the south, trodden ground before the stall.
    m.rect("ground", 0, 9, 19, 11, PATH)
    m.rect("ground", 9, 12, 11, 19, PATH)
    m.rect("ground", 7, 7, 13, 8, RUBBLE)
    # The crag, north: a band of rock behind the stall and wagons, high in the middle, running down both sides.
    for x in range(2, 18):
        m.put("walls", x, 1, ROCK)
        m.put("height", x, 1, H(4 if 6 <= x <= 13 else 3))
    for z in range(2, 7):
        m.put("walls", 1, z, ROCK)
        m.put("walls", 18, z, ROCK)
        m.put("height", 1, z, H(3 if z < 5 else 2))
        m.put("height", 18, z, H(3 if z < 5 else 2))
    m.put("walls", 2, 2, ROCK)
    m.put("walls", 17, 2, ROCK)
    # The stall under the crag between the two wagons, facing down the path south.
    m.mark("shop", 10, 4, facing="s")
    m.mark("prop", 5, 4, name="covered_wagon", big="true", facing="s")
    m.mark("prop", 15, 4, name="covered_wagon", big="true", facing="s")
    m.mark("lamp", 8, 7)
    m.mark("lamp", 12, 7)
    # Gun boards hung on the crag's side walls, either end of the camp.
    m.mark("weapon_wall", 2, 6, facing="e")
    m.mark("weapon_wall", 17, 6, facing="w")
    # The fire, south-west: a ring of logs to sit on, an outcrop at its back.
    m.mark("prop", 5, 15, name="minecraft:campfire")
    m.mark("prop", 5, 13, name="minecraft:stripped_oak_log[axis=x]")
    m.mark("prop", 3, 15, name="minecraft:stripped_oak_log[axis=z]")
    m.mark("prop", 7, 15, name="minecraft:stripped_oak_log[axis=z]")
    m.mark("prop", 5, 17, name="travelers_pack")
    for z in (12, 13, 14):
        m.put("walls", 1, z, ROCK)
    m.put("walls", 2, 13, ROCK)
    m.put("height", 1, 13, H(4))
    m.mark("tree", 2, 17, feature="minecraft:birch")
    # The stores, south-east, in a nook of rock: crates and sacks, the vending spot facing the fire across the path.
    for z in range(13, 18):
        m.put("walls", 18, z, ROCK)
    for x in (16, 17):
        m.put("walls", x, 18, ROCK)
    m.put("walls", 15, 13, ROCK)
    m.put("height", 15, 13, H(2))
    m.mark("vending", 15, 15, facing="w")
    m.mark("prop", 17, 14, name="crates")
    m.mark("prop", 17, 16, name="grain_sacks")
    m.mark("prop", 16, 17, name="crates")
    m.mark("lamp", 13, 17)
    # The signpost where the path meets the track.
    m.mark("prop", 13, 12, name="signpost", big="true", facing="s")
    m.mark("prop", 6, 8)
    m.mark("prop", 14, 8)
    # Three ways in: the track west and east, the path from the south.
    m.mark("entrance", 0, 10)
    m.mark("entrance", 19, 10)
    m.mark("entrance", 10, 19)
    # Monsters: up the gullies at the south corners at any time; while someone is in the camp, from behind the
    # wagons, behind the outcrop by the fire and the rocks of the stores.
    m.mark("spawn", 1, 17)
    m.mark("spawn", 19, 4)
    m.mark("ambush", 2, 3)
    m.mark("ambush", 17, 3)
    m.mark("ambush", 0, 13)
    m.mark("ambush", 19, 15)
    m.save("drovers_camp", {"cell": 28, "gap": 8})


MAPS = [waystation, crooked_lantern, drovers_camp]
