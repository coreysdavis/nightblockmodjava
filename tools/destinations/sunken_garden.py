"""The Sunken Garden's destinations (each is also a DestinationDef in Defaults, under the Sunken Garden's zone).

Water is a ground tile here: one block deep, so anyone can wade it (and so can the Bog Walkers). Big props (the Garden's
XL ones, 0.72.0) need dry ground under the whole 3 x 3 round their marker, so they are never drawn on water.
"""
from destmap import *


def ragged(m, spots):
    """Bites out of the rim, so the plate does not read as a square."""
    for x, z in spots:
        m.put("ground", x, z, VOID)


def disc(m, layer, cx, cz, r, v):
    for x in range(cx - r, cx + r + 1):
        for z in range(cz - r, cz + r + 1):
            if (x - cx) ** 2 + (z - cz) ** 2 <= r * r + r:
                m.put(layer, x, z, v)


def kitchen_garden():
    """The Kitchen Garden (one cell): a walled vegetable garden whose drains gave out. The merchant works from the
    potting shed against the north wall, behind the old potting bench, looking out down the middle walk. The south
    beds have flooded and are walled off by a hedge; the ways in are the west and east gates and a gap in the south
    wall where the water got in."""
    m = Map(20, 20)
    m.rect("ground", 0, 0, 19, 19, GROUND)
    ragged(m, [(0, 0), (19, 0), (0, 19), (19, 19), (1, 0), (0, 1), (18, 19), (19, 18)])
    # The garden wall, 3 high, with the west and east gates (the causeway clears a 5-wide way through either).
    m.box("walls", 0, 0, 19, 19, WALL)
    m.rect("height", 0, 0, 19, 19, None)
    for x, z in [(0, 0), (19, 0), (0, 19), (19, 19), (1, 0), (0, 1), (18, 19), (19, 18)]:
        m.put("walls", x, z, None)
    for z in range(8, 13):
        m.put("walls", 0, z, None)
        m.put("walls", 19, z, None)
    for x in range(1, 19):
        m.put("height", x, 0, H(3))
    for z in range(1, 19):
        m.put("height", 0, z, H(3 if z % 5 else 2))
        m.put("height", 19, z, H(3 if z % 4 else 2))
    # The south wall gave way where the water came in: a gap and rubble.
    for x in range(1, 19):
        m.put("height", x, 19, H(2 if x % 3 else 3))
    for x in range(8, 12):
        m.put("walls", x, 19, None)
        m.put("height", x, 19, None)
    m.put("ground", 7, 19, RUBBLE)
    m.put("ground", 12, 18, RUBBLE)
    # The middle walk, west gate to east gate, and the walk south to the gap.
    m.rect("ground", 0, 9, 19, 11, PATH)
    m.rect("ground", 9, 12, 10, 19, PATH)
    # The potting shed against the north wall: boards inside, walls 4 high, an opening on the walk. The merchant's
    # booth (3 wide, 4 deep) fills the middle of it; the bench and pots stand either side.
    m.rect("ground", 6, 1, 14, 6, FLOOR)
    m.box("walls", 5, 0, 15, 7, WALL)
    m.rect("height", 5, 0, 15, 0, H(4))
    for z in range(1, 8):
        m.put("height", 5, z, H(4))
        m.put("height", 15, z, H(4))
    for x in range(6, 15):
        m.put("height", x, 7, H(3))
    for x in range(8, 13):
        m.put("walls", x, 7, None)  # the shed's open front
        m.put("height", x, 7, None)
        m.put("ground", x, 7, FLOOR)
    m.put("walls", 6, 7, LOWWALL)  # a sill, the potting bench outside the window
    m.put("height", 6, 7, None)
    m.put("walls", 14, 7, LOWWALL)
    m.put("height", 14, 7, None)
    m.mark("shop", 10, 2, facing="s")
    m.mark("vending", 7, 1, facing="s")  # in the shed's west corner when it is a machine instead
    m.mark("prop", 13, 2, name="nightblock:abandoned_tools")
    m.mark("prop", 6, 5, name="nightblock:wilted_pot")
    m.mark("prop", 14, 5, name="nightblock:drowned_basket")
    m.mark("lamp", 7, 5)
    m.mark("lamp", 13, 5)
    # Gun boards on the shed's front wall, either side of the opening, over the walk.
    m.mark("weapon_wall", 7, 8, facing="s")
    m.mark("weapon_wall", 13, 8, facing="s")
    # North-west: cold frames along the wall, the chest tucked behind them.
    m.rect("ground", 1, 1, 4, 7, GROUND)
    m.mark("prop", 2, 5, name="cold_frame", big="true", facing="e")
    m.mark("prop", 3, 2, name="nightblock:dead_skep")
    m.mark("chest", 1, 2, facing="e")
    m.mark("prop", 1, 7, name="nightblock:thorn_trellis")
    # North-east: the old willow that cracked the wall.
    m.mark("prop", 17, 3, name="dead_willow", big="true", facing="w")
    m.mark("prop", 18, 7, name="nightblock:thorn_trellis")
    # The flooded south beds, walled off from the walk by a hedge, two beds of water with a ridge between.
    m.rect("walls", 1, 12, 8, 12, HEDGE)
    m.rect("walls", 11, 12, 18, 12, HEDGE)
    m.rect("height", 1, 12, 18, 12, H(2))
    m.rect("height", 9, 12, 10, 12, None)
    m.rect("ground", 2, 14, 7, 17, WATER)
    m.rect("ground", 12, 14, 17, 17, WATER)
    m.rect("ground", 3, 15, 4, 15, GROUND)
    m.rect("ground", 15, 16, 16, 16, GROUND)
    m.mark("prop", 8, 14, name="nightblock:drowned_trough", facing="e")
    m.mark("prop", 11, 16, name="nightblock:waiting_bench", facing="w")
    m.mark("prop", 4, 15, name="nightblock:wilted_pot")
    m.mark("lamp", 8, 17)
    # A stone planter in the middle of each walk, just past the strip the game keeps open inside every gate (5 wide,
    # 4 deep): the walks stay straight, you pass it either side and can shoot over it, and a swarm shoving someone
    # along a walk shoves them into it (0.86.0; since 0.83.0 the causeways outside have rails as well).
    m.rect("walls", 6, 10, 7, 10, LOWWALL)
    m.rect("walls", 12, 10, 13, 10, LOWWALL)
    m.put("walls", 10, 14, LOWWALL)  # the south walk is two wide: the planter takes one, the other is the way past
    # Lamps at the gates and on the walk.
    m.mark("prop", 1, 8, name="nightblock:corpse_light_lamp")
    m.mark("prop", 18, 8, name="nightblock:corpse_light_lamp")
    m.mark("prop", 4, 8)
    m.mark("prop", 16, 8)
    m.mark("tree", 16, 16, feature="minecraft:azalea_tree")  # on the ridge in the east bed
    # The ways in.
    m.mark("entrance", 0, 10)
    m.mark("entrance", 19, 10)
    m.mark("entrance", 10, 19)
    # Monsters: out of the flooded beds behind the hedge, and the corners behind the shed.
    m.mark("spawn", 2, 18)
    m.mark("spawn", 17, 18)
    m.mark("ambush", 1, 1)
    m.mark("ambush", 18, 1)
    m.mark("ambush", 1, 13)
    m.mark("ambush", 18, 13)
    m.save("kitchen_garden", {"cell": 28, "gap": 8})


def willow_mere():
    """The Willow Mere (two cells): the ornamental lake that drowned the lower garden. A stone causeway runs out to
    the island and its fallen gazebo; stepping stones go on to the east shore. The merchant hires out of the boathouse
    on the north shore, looking out over the water from the quay; the boats are long gone."""
    m = Map(48, 20)
    m.rect("ground", 0, 0, 47, 19, GROUND)
    ragged(m, [(0, 0), (1, 0), (0, 1), (47, 19), (46, 19), (47, 18), (0, 19), (1, 19), (0, 18), (47, 0),
               (20, 0), (21, 0), (22, 0), (26, 19), (27, 19), (0, 5), (47, 15)])
    # The mere: a wide sheet of water, shallow (one block), with ragged shores.
    m.rect("ground", 7, 8, 43, 17, WATER)
    m.rect("ground", 12, 6, 27, 7, WATER)
    for x, z in [(7, 8), (7, 9), (8, 8), (43, 17), (42, 17), (43, 16), (7, 17), (8, 17), (7, 16), (43, 8), (43, 9),
                 (12, 6), (13, 6), (27, 6), (26, 6), (18, 17), (19, 17), (33, 17)]:
        m.put("ground", x, z, GROUND)
    # The island and its gazebo.
    disc(m, "ground", 24, 12, 3, GROUND)
    m.rect("ground", 20, 11, 28, 13, GROUND)
    m.mark("prop", 24, 12, name="gazebo_ruin", big="true", facing="s")
    m.mark("prop", 22, 14, name="nightblock:waiting_bench", facing="n")
    m.mark("prop", 26, 10, name="nightblock:corpse_light_lamp")
    m.mark("tree", 22, 10, feature="minecraft:swamp_oak")
    # The causeway from the west gate to the island; stepping stones on to the east shore.
    m.rect("ground", 0, 9, 6, 11, PATH)
    m.rect("ground", 7, 10, 20, 11, PATH)
    for x in range(30, 43, 2):
        m.put("ground", x, 11 if x % 4 else 12, PATH)
    m.rect("ground", 43, 9, 47, 11, PATH)
    # The north entrance comes down past the willow to the west shore.
    m.rect("ground", 9, 0, 11, 8, PATH)
    m.mark("prop", 5, 4, name="dead_willow", big="true", facing="e")
    m.mark("prop", 15, 3, name="nightblock:thorn_trellis")
    # The boathouse on the north shore: walls 4 high on three sides, the quay to the west of the slip, the slip open
    # to the mere. The merchant's booth stands on the quay facing the water.
    m.rect("ground", 31, 1, 35, 6, FLOOR)
    m.rect("ground", 36, 1, 40, 7, WATER)
    m.box("walls", 30, 0, 41, 7, WALL)
    m.rect("walls", 31, 7, 40, 7, None)
    m.rect("ground", 31, 7, 35, 7, FLOOR)
    m.put("walls", 30, 7, WALL)
    m.put("walls", 41, 7, WALL)
    m.rect("height", 30, 0, 41, 0, H(4))
    for z in range(0, 8):
        m.put("height", 30, z, H(4 if z < 6 else 3))
        m.put("height", 41, z, H(4 if z < 6 else 2))
    m.put("walls", 30, 3, None)  # a side door off the shore walk
    m.put("height", 30, 3, None)
    m.put("ground", 30, 3, FLOOR)
    m.rect("ground", 36, 8, 40, 8, FLOOR)  # the jetty board across the slip's mouth
    m.mark("shop", 33, 2, facing="s")
    m.mark("lamp", 31, 6)
    m.mark("lamp", 35, 6)
    m.mark("prop", 35, 1, name="nightblock:drowned_basket")
    m.mark("prop", 31, 1, name="nightblock:abandoned_tools")
    # Gun boards on the boathouse's west wall, over the shore walk.
    m.mark("weapon_wall", 29, 1, facing="w")
    m.mark("weapon_wall", 29, 5, facing="w")
    # The shore walk along the north of the mere, from the north path to the boathouse.
    m.rect("ground", 12, 4, 29, 5, PATH)
    m.rect("ground", 28, 3, 29, 6, PATH)
    m.rect("ground", 42, 1, 44, 8, PATH)  # and round the boathouse's back to the east shore
    # A vending machine stands out on the island, if one comes.
    m.mark("vending", 24, 15, facing="s")
    # The south shore: a broken garden wall (the tide wall) and a reed thicket, hiding the far side.
    m.rect("walls", 10, 18, 17, 18, WALL)
    m.rect("height", 10, 18, 17, 18, H(2))
    m.put("height", 12, 18, H(3))
    m.put("height", 15, 18, H(1))
    m.rect("walls", 31, 18, 40, 18, HEDGE)
    m.rect("walls", 2, 13, 5, 16, HEDGE)
    m.rect("walls", 44, 13, 46, 15, HEDGE)
    m.mark("prop", 22, 18, name="tide_wall", big="true", facing="n")
    m.mark("prop", 33, 17, name="nightblock:drowned_trough", facing="n")
    m.mark("prop", 3, 8, name="nightblock:corpse_light_lamp")
    m.mark("prop", 45, 7, name="nightblock:corpse_light_lamp")
    m.mark("tree", 19, 17, feature="minecraft:swamp_oak")
    m.mark("chest", 46, 2, facing="w")
    m.mark("lamp", 9, 1)
    m.mark("lamp", 46, 12)
    # The ways in.
    m.mark("entrance", 0, 10)
    m.mark("entrance", 47, 10)
    m.mark("entrance", 10, 0)
    # Monsters: the south shore behind the wall and thicket, behind the boathouse, behind the willow.
    m.mark("spawn", 13, 19)
    m.mark("spawn", 45, 17)
    m.mark("ambush", 2, 3)
    m.mark("ambush", 46, 5)
    m.mark("ambush", 3, 17)
    m.mark("ambush", 37, 19)
    m.save("willow_mere", {"cell": 28, "gap": 8})


def drowned_parterre():
    """The Drowned Parterre (four cells): the great formal garden of a house that is no longer there. Hedged walks wind
    in from four gates to a drowned angel in a round pool; the quarters around it are a little maze, a flooded rose
    garden, a sunk lawn under a dead willow and a ring of topiary round the gazebo. Along the north, up two steps, the
    orangery: the merchant keeps shop in its middle, looking out of the door straight down the walk to the angel."""
    m = Map(48, 48)
    m.rect("ground", 0, 0, 47, 47, GROUND)
    ragged(m, [(0, 0), (1, 0), (0, 1), (2, 0), (47, 0), (46, 0), (47, 1), (0, 47), (1, 47), (0, 46), (47, 47), (46, 47),
               (47, 46), (45, 47), (24, 0), (25, 0), (0, 22), (0, 23), (47, 27), (47, 28), (30, 47), (31, 47)])
    # The boundary hedge, 3 high, broken by the four gates (north at x 10, east at z 10, south at x 38, west at z 38).
    m.box("walls", 1, 1, 46, 46, HEDGE)
    for a in range(8, 13):
        m.put("walls", a, 1, None)
        m.put("walls", 46, a, None)
    for a in range(36, 41):
        m.put("walls", a, 46, None)
        m.put("walls", 1, a, None)
    # The ring walk inside the hedge, and the gate walks onto it.
    m.box("ground", 3, 13, 44, 44, PATH)
    m.box("ground", 4, 14, 43, 43, PATH)
    m.rect("ground", 9, 0, 11, 13, PATH)
    m.rect("ground", 36, 9, 47, 11, PATH)
    m.rect("ground", 43, 9, 44, 13, PATH)
    m.rect("ground", 37, 44, 39, 47, PATH)
    m.rect("ground", 0, 37, 3, 39, PATH)
    # The terrace along the north, two up, with steps down in the middle and at the east end; the orangery on it.
    m.rect("elevation", 14, 2, 35, 10, H(2))
    m.rect("ground", 14, 2, 35, 10, PATH)
    m.rect("elevation", 22, 11, 26, 11, H(1))  # the middle steps
    m.rect("ground", 22, 11, 26, 12, PATH)
    m.rect("elevation", 36, 7, 36, 11, H(1))  # the east steps, off the east gate's walk
    m.rect("ground", 36, 7, 36, 11, PATH)
    m.rect("elevation", 13, 8, 13, 10, H(1))  # and the west steps, off the north gate's walk
    m.rect("ground", 12, 8, 13, 10, PATH)
    m.rect("walls", 14, 10, 21, 10, LOWWALL)  # a balustrade along the terrace's edge
    m.rect("walls", 27, 10, 35, 10, LOWWALL)
    # The orangery: walls 4 high, tall windows (low sills) along the south, the door in the middle, boards inside,
    # two drowned planting beds and the merchant between them.
    m.rect("ground", 16, 3, 32, 7, FLOOR)
    m.box("walls", 15, 2, 33, 8, WALL)
    for x in range(17, 32, 3):
        if 21 <= x <= 27:
            continue
        m.put("walls", x, 8, LOWWALL)  # windows
    for x in range(22, 27):
        m.put("walls", x, 8, None)  # the door
        m.put("ground", x, 8, FLOOR)
    m.put("walls", 15, 5, None)  # a broken pane at the west end, onto the terrace
    m.put("ground", 15, 5, FLOOR)
    m.rect("ground", 17, 4, 20, 6, WATER)
    m.put("ground", 18, 5, GROUND)  # the orange tree's tub, an island in its bed
    m.rect("ground", 28, 4, 31, 6, WATER)
    m.mark("shop", 24, 4, facing="s")
    m.mark("prop", 17, 3, name="nightblock:wilted_pot")
    m.mark("prop", 31, 3, name="nightblock:wilted_pot")
    m.mark("prop", 21, 7, name="nightblock:waiting_bench", facing="e")
    m.mark("prop", 27, 7, name="nightblock:waiting_bench", facing="w")
    m.mark("lamp", 21, 3)
    m.mark("lamp", 27, 3)
    m.mark("tree", 18, 5, feature="minecraft:azalea_tree")
    # Gun boards on the orangery's front, either side of the door; a machine at the terrace's east end.
    m.mark("weapon_wall", 19, 9, facing="s")
    m.mark("weapon_wall", 28, 9, facing="s")
    m.mark("vending", 34, 4, facing="e")  # back to the orangery's end wall
    m.mark("prop", 34, 8, name="weeping_cherub", big="true", facing="w")  # a row of three along the terrace
    # The great walk from the steps to the angel, and on south to the ring.
    m.rect("ground", 23, 13, 25, 44, PATH)
    m.rect("ground", 4, 28, 43, 29, PATH)  # and the cross walk, west to east
    # The angel's pool.
    disc(m, "ground", 24, 28, 5, PATH)
    disc(m, "ground", 24, 28, 4, WATER)
    m.rect("ground", 23, 27, 25, 29, GROUND)
    m.mark("prop", 24, 28, name="drowned_angel", big="true", facing="n")
    for x, z in [(22, 22), (26, 22), (22, 34), (26, 34)]:
        m.mark("prop", x, z, name="strangled_pillar", big="true", facing="e")  # each a row of three along the walk
    # North-west quarter: a little maze of hedges (2 high), the chest in its heart.
    m.box("walls", 6, 16, 20, 26, HEDGE)
    m.rect("height", 6, 16, 20, 26, H(2))
    for x in range(6, 21):
        for z in range(16, 27):
            if m.layers["walls"][z * m.w + x] is None:
                m.put("height", x, z, None)
    maze = [
        "###############",
        "#.....#.......#",
        "#.###.#.#####.#",
        "#.#...#.#...#.#",
        "#.#.###.#.#.#..",
        "#.#.....#.#...#",
        "#.#######.###.#",
        "#.........#...#",
        "#####.#####.###",
        "#.....#.......#",
        "###.###########",
    ]
    for j, row in enumerate(maze):
        for i, c in enumerate(row):
            x, z = 6 + i, 16 + j
            if c == "#":
                m.put("walls", x, z, HEDGE)
                m.put("height", x, z, H(2))
            else:
                m.put("walls", x, z, None)
                m.put("height", x, z, None)
                m.put("ground", x, z, GROUND)
    m.mark("chest", 11, 19, facing="s")
    m.mark("prop", 10, 19, name="nightblock:dead_skep")
    # North-east quarter: the rose garden, its beds flooded, low box hedges round them.
    for bx in (28, 36):
        for bz in (16, 22):
            m.box("walls", bx, bz, bx + 5, bz + 4, HEDGE)
            m.rect("height", bx, bz, bx + 5, bz + 4, H(1))
            m.rect("ground", bx + 1, bz + 1, bx + 4, bz + 3, WATER)
            m.put("walls", bx + 2, bz + 4, None)
            m.put("height", bx + 2, bz + 4, None)
    for bx in (28, 36):
        for bz in (16, 22):
            for x in range(bx + 1, bx + 5):
                for z in range(bz + 1, bz + 4):
                    m.put("height", x, z, None)
    m.mark("prop", 34, 20, name="overgrown_topiary", big="true", facing="s")
    m.mark("prop", 42, 25, name="nightblock:thorn_trellis")
    # South-west quarter: the sunk lawn, gone to marsh, a dead willow over it.
    m.rect("ground", 6, 32, 20, 42, WATER)
    for x, z in [(6, 32), (7, 32), (6, 33), (20, 42), (19, 42), (20, 41)]:
        m.put("ground", x, z, GROUND)
    m.rect("ground", 9, 35, 13, 39, GROUND)  # a hummock
    m.mark("prop", 11, 37, name="dead_willow", big="true", facing="e")
    m.rect("ground", 14, 37, 22, 37, PATH)  # a duckboard path out to it
    m.rect("walls", 6, 31, 12, 31, HEDGE)
    m.rect("walls", 16, 31, 21, 31, HEDGE)
    m.rect("height", 6, 31, 21, 31, H(2))
    m.rect("walls", 21, 31, 21, 36, HEDGE)
    m.rect("walls", 21, 38, 21, 42, HEDGE)
    m.rect("height", 21, 31, 21, 42, H(2))
    m.put("height", 21, 37, None)
    m.mark("prop", 13, 35, name="nightblock:drowned_trough", facing="w")
    # South-east quarter: the gazebo in a ring of topiary.
    m.mark("prop", 36, 37, name="gazebo_ruin", big="true", facing="n")
    for x, z in [(32, 33), (40, 33), (31, 37), (41, 37), (32, 41), (40, 41)]:
        m.mark("prop", x, z, name="overgrown_topiary", big="true", facing="n")
    m.rect("walls", 27, 31, 44, 31, HEDGE)
    m.rect("height", 27, 31, 44, 31, H(2))
    for x in range(34, 39):
        m.put("walls", x, 31, None)
        m.put("height", x, 31, None)
    m.mark("prop", 36, 34, name="nightblock:waiting_bench", facing="s")
    m.mark("prop", 43, 40, name="nightblock:corpse_light_lamp")
    # Lamps round the ring walk and the pool.
    for x, z in [(5, 15), (42, 15), (5, 42), (42, 42), (22, 19), (26, 37)]:
        m.mark("lamp", x, z)
    for x, z in [(12, 15), (35, 42), (5, 30), (42, 27)]:
        m.mark("prop", x, z)
    m.mark("tree", 5, 5, feature="minecraft:swamp_oak")
    m.mark("tree", 41, 4, feature="minecraft:swamp_oak")
    m.mark("tree", 3, 8, feature="minecraft:azalea_tree")
    # The ways in.
    m.mark("entrance", 10, 0)
    m.mark("entrance", 47, 10)
    m.mark("entrance", 38, 47)
    m.mark("entrance", 0, 38)
    # Monsters: out of the far corners, the maze, the marsh, behind the gazebo's topiary - none in the counter's view.
    m.mark("spawn", 4, 45)
    m.mark("spawn", 44, 45)
    m.mark("ambush", 7, 25)
    m.mark("ambush", 7, 41)
    m.mark("ambush", 43, 36)
    m.mark("ambush", 3, 3)
    m.save("drowned_parterre", {"cell": 28, "gap": 8})

def pump_house():
    """The Pump House (1 cell, 0.144.0): a little brick pump house over the garden's old well, still pumping. Its roof
    has fallen in and its walls stand ragged. A long stone trough runs in front of it, fed from a spout, shallow enough
    to wade, and its overflow runs off east and down a mossy channel into the drowned lawn. The keeper sells through the
    pump house door. The old well in the east yard, a pipe out of the ground by the trough, ferns and moss. In from the
    south, or from the east."""
    m = Map(20, 20)
    m.rect("ground", 0, 0, 19, 19, GROUND)
    ragged(m, [(0, 0), (1, 0), (0, 1), (19, 0), (18, 0), (19, 1), (0, 19), (1, 19), (0, 18), (19, 19), (18, 19), (19, 18), (12, 0), (0, 13)])
    # The pump house: brick, ragged at the top where the roof came down, boards inside, the door south.
    m.rect("ground", 4, 3, 8, 7, FLOOR)
    m.box("walls", 3, 2, 9, 8, WALL)
    m.box("height", 3, 2, 9, 8, H(5))
    for (x, z), hh in [((3, 2), 3), ((4, 2), 4), ((9, 4), 3), ((9, 5), 2), ((7, 2), 4), ((3, 6), 4)]:
        m.put("height", x, z, H(hh))
    for x in (5, 6, 7):
        m.put("walls", x, 8, None)
        m.put("height", x, 8, None)
    m.mark("shop", 6, 7, facing="s")
    m.mark("prop", 4, 3, name="minecraft:water_cauldron[level=3]")
    m.mark("prop", 8, 3, name="minecraft:barrel")
    m.mark("prop", 4, 5, name="pressure_valve", facing="e")   # the pump's works
    # The trough: a low stone kerb round a line of water in front of the house, a spout at its west end.
    m.box("walls", 2, 10, 13, 12, LOWWALL)
    m.rect("ground", 3, 11, 13, 11, WATER)
    m.put("walls", 13, 11, None)   # where it spills over into the channel
    m.mark("prop", 2, 11, name="drowned_trough")
    # The overflow: east along the house's yard, then down the mossy channel to the south rim.
    m.rect("ground", 14, 11, 16, 11, WATER)
    m.rect("ground", 16, 12, 16, 18, WATER)
    m.rect("ground", 15, 13, 15, 17, RUBBLE)
    m.rect("ground", 17, 13, 17, 17, RUBBLE)
    for x, z in [(15, 11), (16, 18)]:
        m.mark("prop", x, z, name="minecraft:lily_pad")
    # The path: up from the south gate to the door, round the trough's west end; in from the east over a stone bridge.
    m.rect("ground", 6, 13, 8, 19, PATH)
    m.rect("ground", 5, 9, 9, 9, PATH)
    m.rect("ground", 1, 9, 1, 13, PATH)
    m.rect("ground", 14, 6, 19, 7, PATH)
    m.rect("ground", 10, 8, 14, 8, PATH)
    # The old well the pump draws on, east of the house; buckets and cauldrons by the trough.
    m.mark("prop", 14, 3, name="old_well")
    m.mark("prop", 10, 13, name="minecraft:water_cauldron[level=3]")
    m.mark("prop", 9, 13, name="minecraft:cauldron")
    m.mark("prop", 4, 14, name="wilted_pot")
    m.mark("prop", 12, 17, name="drowned_basket")
    # Ferns and moss everywhere the water reaches.
    for x, z in [(2, 15), (3, 17), (18, 9), (11, 2), (1, 5)]:
        m.mark("prop", x, z, name="minecraft:fern")
    for x, z in [(4, 16), (13, 9), (2, 7), (18, 12)]:
        m.mark("prop", x, z, name="minecraft:moss_carpet")
    m.mark("chest", 2, 17, facing="e")
    for x, z in [(10, 9), (2, 9), (13, 18), (17, 5)]:
        m.mark("lamp", x, z)
    # The ways in: from the south up the path, and from the east.
    m.mark("entrance", 7, 19)
    m.mark("entrance", 19, 6)
    # Monsters: one at the north-east rim; ambushes behind the house (west and north), behind the well and down the
    # channel. The door looks down the path; the house's own walls hide the rest.
    m.mark("spawn", 17, 2)
    m.mark("ambush", 1, 3)
    m.mark("ambush", 6, 0)
    m.mark("ambush", 18, 15)
    m.mark("ambush", 10, 4)
    # The Cartridge Press, driven by a wheel in the overflow (PressPlaces.waterWheel).
    m.mark("press", 13, 15, facing="w", metal="diamond", setting="water_wheel")
    m.save("pump_house", {"cell": 28, "gap": 8})


MAPS = [kitchen_garden, willow_mere, drowned_parterre, pump_house]
