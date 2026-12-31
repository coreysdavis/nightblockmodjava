"""The Foundry's destinations (each is also a DestinationDef in Defaults, under the Foundry's zone).

The zone supplies the blocks: blackstone bricks for paving and walls, basalt and tuff for the ground, blackstone walls
for posts and railings. Each map's merchant works from a place an ironworks would have had: the canteen's serving
hatch, the tool crib's window, the foreman's office window over the goods yard.
"""
from destmap import *


def ragged(m, cells):
    for x, z in cells:
        m.put("ground", x, z, VOID)


def shift_canteen():
    """The Shift Canteen (1 cell): where the shifts clocked in, changed and ate. A brick canteen across the north; the
    cook sells through the serving hatch from the kitchen into the mess. South of it, the clock-in yard with the lockers
    and a raised coal bank in the corner. In from the south up the yard, or from the east along the canteen wall."""
    m = Map(20, 20)
    m.rect("ground", 0, 0, 19, 19, GROUND)
    ragged(m, [(0, 0), (1, 0), (0, 1), (19, 0), (18, 0), (19, 1), (0, 19), (1, 19), (0, 18), (19, 19), (18, 19), (19, 18), (6, 0), (0, 14)])
    # The yard: paving from the south gate up to the canteen door, and east along the wall.
    m.rect("ground", 9, 10, 11, 19, PATH)
    m.rect("ground", 9, 10, 19, 11, PATH)
    for x, z in [(3, 15), (6, 17), (12, 16), (8, 12)]:
        m.put("ground", x, z, RUBBLE)
    # The canteen: brick walls 4 high, boards inside.
    m.rect("ground", 3, 2, 16, 8, FLOOR)
    m.box("walls", 2, 1, 17, 9, WALL)
    for x in (10, 11):
        m.put("walls", x, 9, None)  # the door from the yard
    for z in (5, 6):
        m.put("walls", 17, z, None)  # the side door east
    m.put("ground", 18, 5, PATH)
    m.put("ground", 18, 6, PATH)
    for x, hh in [(2, 3), (3, 3), (17, 2), (16, 3), (13, 3)]:
        m.put("height", x, 1, H(hh))  # the roofline has gone and the top courses with it
    # The kitchen: the west end, behind a partition; the hatch is the gap the counter fills.
    m.rect("walls", 3, 4, 8, 4, WALL)
    m.rect("walls", 8, 2, 8, 4, WALL)
    for x in (4, 5, 6):
        m.put("walls", x, 4, None)  # the serving hatch
    m.put("walls", 8, 3, None)  # the kitchen's back door, from the mess
    m.mark("shop", 5, 3, facing="s")  # the cook, at the hatch, facing the mess
    m.mark("prop", 7, 2, name="minecraft:smoker", facing="s")
    m.mark("prop", 3, 2, name="minecraft:barrel")
    # The mess: tables and benches, the vending machine in the far corner.
    for x in (11, 14):
        m.mark("prop", x, 4, name="board_bench", facing="s")
        m.mark("prop", x, 5, name="board_table")
        m.mark("prop", x, 6, name="board_bench", facing="n")
    m.mark("vending", 16, 2, facing="s")
    m.mark("prop", 3, 7, name="shift_clock", facing="e")
    m.mark("prop", 16, 8, name="cage_lamp")
    # The gun boards hang on the canteen's yard wall either side of the door.
    m.mark("weapon_wall", 6, 10, facing="s")
    m.mark("weapon_wall", 14, 10, facing="s")
    # The clock-in yard: two banks of lockers on the west, the clock, odds and ends.
    m.mark("prop", 2, 11, name="shift_lockers", facing="e")
    m.mark("prop", 2, 14, name="shift_lockers", facing="e")
    m.mark("prop", 5, 12, name="empty_pegs")
    m.mark("prop", 7, 16, name="leaking_drum")
    m.mark("prop", 4, 17, name="stokers_heap")
    # The coal bank: a platform two high in the south-east, a railing on its yard side, a step up from the path.
    m.rect("elevation", 14, 13, 18, 17, H(2))
    m.rect("ground", 14, 13, 18, 17, RUBBLE)
    m.rect("walls", 14, 13, 14, 17, LOWWALL)
    m.rect("walls", 14, 13, 18, 13, LOWWALL)
    m.put("walls", 14, 15, None)
    m.put("walls", 14, 16, None)
    m.put("elevation", 13, 15, H(1))
    m.put("elevation", 13, 16, H(1))
    m.put("ground", 13, 15, RUBBLE)
    m.put("ground", 13, 16, RUBBLE)
    m.mark("chest", 17, 16, facing="w")
    m.mark("prop", 16, 14, name="stokers_heap")
    m.mark("prop", 17, 14, name="leaking_drum")
    m.mark("lamp", 8, 18)
    m.mark("lamp", 12, 18)
    m.mark("lamp", 18, 9)
    # The ways in: up the yard from the south, and along the wall from the east.
    m.mark("entrance", 10, 19)
    m.mark("entrance", 19, 10)
    # Monsters: one comes in at the north rim; ambushes from behind the canteen (both ends), behind the coal bank and
    # round the lockers. The hatch looks into the mess, so none of them is in its sight.
    m.mark("spawn", 9, 0)
    m.mark("ambush", 1, 4)
    m.mark("ambush", 18, 2)
    m.mark("ambush", 18, 17)
    m.mark("ambush", 1, 12)
    m.save("shift_canteen", {"cell": 28, "gap": 8})


def casting_hall():
    """The Casting Hall (2 cells, west to east): the long shed where iron was poured. The roof fell in long ago. A
    catwalk runs the length of the north wall; the crane hook still hangs over the rail bed; the great ladle stands
    tipped by the quench tank; the ember furnace sits up on its pouring stage at the west end. The tool crib is an iron
    cage in the north-east corner, and the merchant works its window. In by the great doors at either end, or through
    the breach in the south wall."""
    m = Map(48, 20)
    m.rect("ground", 0, 0, 47, 19, GROUND)
    ragged(m, [(0, 0), (1, 0), (0, 1), (47, 0), (46, 0), (47, 1), (0, 19), (1, 19), (47, 19), (46, 19), (47, 18),
               (20, 0), (21, 0), (33, 19), (34, 19), (0, 5)])
    # The road through the great doors, and the yards at either end.
    m.rect("ground", 0, 9, 47, 11, PATH)
    m.rect("ground", 36, 17, 40, 19, RUBBLE)  # the breach, and the brick that fell out of it
    # The shed: walls 5 high round a floor of polished deepslate; the rail bed down the middle is the path.
    m.rect("ground", 7, 3, 40, 8, FLOOR)
    m.rect("ground", 7, 12, 40, 16, FLOOR)
    m.box("walls", 6, 2, 41, 17, WALL)
    m.box("height", 6, 2, 41, 17, H(5))
    for z in range(8, 13):
        m.put("walls", 6, z, None)   # the great doors west
        m.put("walls", 41, z, None)  # and east
        m.put("height", 6, z, None)
        m.put("height", 41, z, None)
    for x in (9, 10, 11):
        m.put("walls", x, 2, None)   # the stokers' door north
        m.put("height", x, 2, None)
    m.rect("ground", 9, 0, 11, 2, PATH)
    for x in (37, 38, 39):
        m.put("walls", x, 17, None)  # the breach
        m.put("height", x, 17, None)
    for x, hh in [(35, 2), (36, 1), (40, 1), (41, 3), (24, 3), (25, 4), (16, 4)]:
        m.put("height", x, 17, H(hh))
    for x, hh in [(28, 4), (29, 3), (30, 4)]:
        m.put("height", x, 2, H(hh))
    # The catwalk: three up along the north wall, a railing on its edge, steps at each end.
    m.rect("elevation", 14, 3, 31, 5, H(3))
    m.rect("ground", 12, 3, 33, 5, FLOOR)
    m.rect("walls", 14, 5, 31, 5, LOWWALL)
    for z in (3, 4):
        m.put("elevation", 12, z, H(1))
        m.put("elevation", 13, z, H(2))
        m.put("elevation", 32, z, H(2))
        m.put("elevation", 33, z, H(1))
    m.mark("chest", 22, 3, facing="s")  # left up on the catwalk by the last shift
    m.mark("prop", 18, 3, name="pressure_valve", facing="s")
    m.mark("prop", 27, 3, name="cage_lamp")
    # The pouring stage at the west end: two up, the ember furnace on it, a step down to the floor.
    m.rect("elevation", 7, 13, 11, 16, H(2))
    m.put("elevation", 12, 14, H(1))
    m.put("elevation", 12, 15, H(1))
    m.mark("prop", 8, 14, name="ember_furnace", facing="e")
    m.mark("prop", 10, 16, name="stokers_heap")
    m.mark("prop", 9, 13, name="breathing_bellows", facing="n")
    # The quench tank, walled low, and the great ladle tipped beside it.
    m.box("walls", 15, 12, 20, 16, LOWWALL)
    m.rect("ground", 16, 13, 19, 15, WATER)
    m.mark("prop", 30, 14, name="great_ladle", facing="n")
    m.mark("prop", 24, 12, name="crane_hook", facing="n")
    # Moulds along the floor under the catwalk; an anvil; a cart off its rails near the east doors.
    for x in (14, 19, 25, 30):
        m.mark("prop", x, 7, name="mould_tray")
    m.mark("prop", 9, 7, name="struck_anvil")
    m.mark("prop", 34, 9, name="derailed_cart", facing="n")
    m.mark("prop", 21, 7, name="spilled_crucible")
    m.mark("prop", 27, 16, name="mould_tray")
    # The tool crib: an iron cage in the north-east corner, against the shed wall. The window is the gap the counter
    # fills; the merchant stands in it facing the shed floor.
    m.rect("walls", 36, 3, 36, 6, FENCE)
    m.rect("walls", 40, 3, 40, 6, FENCE)
    for z in range(3, 7):
        m.put("height", 36, z, H(4))
        m.put("height", 40, z, H(4))
    m.mark("shop", 38, 5, facing="s")
    m.mark("prop", 37, 3, name="empty_pegs", facing="s")
    m.mark("prop", 39, 3, name="empty_pegs", facing="s")
    # The clock-in corner by the stokers' door: the clock and the vending spot.
    m.mark("vending", 7, 4, facing="e")
    m.mark("prop", 7, 6, name="shift_clock", facing="e")
    # Gun boards on the inside of the south wall, facing the floor.
    m.mark("weapon_wall", 12, 16, facing="n")
    m.mark("weapon_wall", 34, 16, facing="n")
    # Outside: the smokestack's stump in the west yard, a gear half-buried in the east yard, lamps at the doors.
    m.mark("prop", 3, 16, name="smokestack_stump")
    m.mark("prop", 45, 4, name="half_buried_gear", facing="e")
    m.mark("prop", 44, 15, name="burst_pipe_run", facing="e")
    for x, z in [(4, 7), (4, 13), (43, 7), (43, 13)]:
        m.mark("lamp", x, z)
    # The ways in: the great doors west and east, and the breach south.
    m.mark("entrance", 0, 10)
    m.mark("entrance", 47, 10)
    m.mark("entrance", 38, 19)
    # Monsters: spawns at the far corners of the yards; ambushes outside the north wall by the stokers' door, outside
    # the south wall, round the back of the tool crib and behind the smokestack - all behind brick from the crib window.
    m.mark("spawn", 1, 2)
    m.mark("spawn", 46, 17)
    m.mark("ambush", 15, 0)
    m.mark("ambush", 22, 18)
    m.mark("ambush", 46, 2)
    m.mark("ambush", 1, 17)
    # The Cartridge Press ends the casting line: the ladle feeds it, the crane stands over it (PressPlaces.castingLine).
    m.mark("press", 24, 15, facing="n", metal="iron", setting="casting_line")
    m.save("casting_hall", {"cell": 28, "gap": 8})


def goods_yard():
    """The Goods Yard (2 cells, north to south): where the finished iron went out by rail. Two tracks on their ballast
    down the west side, the yard road down the middle, and a timber loading platform two up along the east side. The
    foreman's office stands on the platform's north end, and the merchant sells from its window over the yard. A crane
    by the coal heaps, a cart off the rails, the smokestack's stump at the end of the line. In along the yard road from
    the north or the south, or over the level crossing from the west."""
    m = Map(20, 48)
    m.rect("ground", 0, 0, 19, 47, GROUND)
    ragged(m, [(0, 0), (0, 1), (19, 0), (18, 0), (0, 47), (1, 47), (19, 47), (19, 46), (0, 22), (19, 25)])
    # The ballast, two tracks on it (gaps where the line has broken or something has fallen across it).
    m.rect("ground", 2, 1, 7, 46, RUBBLE)
    skip = {(6, z) for z in range(19, 23)} | {(3, z) for z in range(35, 38)} | {(3, z) for z in range(43, 47)} | {(6, 12), (3, 27), (3, 28)}
    for x in (3, 6):
        for z in range(1, 47):
            if (x, z) not in skip:
                m.mark("prop", x, z, name="minecraft:rail")
    # The yard road, and the level crossing west.
    m.rect("ground", 8, 0, 12, 47, PATH)
    m.rect("ground", 0, 37, 8, 39, PATH)
    # The loading platform: timber, two up, the length of the east side; a railing on its yard edge.
    m.rect("elevation", 13, 6, 18, 41, H(2))
    m.rect("ground", 13, 6, 18, 41, FLOOR)
    m.rect("walls", 13, 14, 13, 41, LOWWALL)
    m.rect("walls", 18, 14, 18, 34, LOWWALL)  # and on its back edge: a knock off it is a long fall
    for z in (22, 23):
        m.put("walls", 13, z, None)
        m.put("elevation", 12, z, H(1))  # a step up from the road
    m.rect("elevation", 13, 42, 18, 42, H(1))  # the ramp at the south end
    m.rect("ground", 13, 42, 18, 42, FLOOR)
    # The foreman's office on the platform's north end; its window looks west over the yard.
    m.box("walls", 14, 6, 18, 12, WALL)
    for z in (8, 9, 10):
        m.put("walls", 14, z, None)  # the window: the counter fills it
    m.put("walls", 16, 12, None)     # the door, onto the platform
    m.mark("shop", 15, 9, facing="w")
    m.mark("prop", 17, 7, name="shift_clock", facing="w")
    m.mark("prop", 17, 11, name="minecraft:barrel")
    m.mark("weapon_wall", 14, 13, facing="s")
    m.mark("weapon_wall", 18, 13, facing="s")
    # Along the platform: drums, moulds, the pipe run, a waiting shelter at the south end with the vending spot and chest.
    m.mark("prop", 15, 18, name="leaking_drum")
    m.mark("prop", 16, 19, name="leaking_drum")
    m.mark("prop", 17, 26, name="mould_tray")
    m.mark("prop", 17, 30, name="burst_pipe_run", facing="e")
    m.mark("prop", 15, 34, name="cage_lamp")
    m.rect("walls", 18, 35, 18, 41, WALL)
    m.rect("walls", 16, 35, 17, 35, WALL)
    m.rect("walls", 16, 41, 17, 41, WALL)
    m.mark("vending", 17, 38, facing="w")
    m.mark("chest", 17, 40, facing="w")
    m.mark("prop", 17, 36, name="shift_lockers", facing="s")
    # The west side: slag heaps, the crane over the coal, a gear half sunk, the cart off the rails, the smokestack.
    m.rect("walls", 0, 5, 1, 11, ROCK)
    m.rect("height", 0, 5, 1, 11, H(2))
    m.put("height", 0, 8, H(3))
    m.mark("prop", 1, 16, name="crane_hook", facing="n")
    m.mark("prop", 1, 26, name="half_buried_gear", facing="e")
    m.mark("prop", 6, 20, name="derailed_cart", facing="n")
    m.mark("prop", 3, 36, name="derailed_cart", facing="s")
    m.mark("prop", 2, 44, name="smokestack_stump")
    m.mark("prop", 1, 31, name="stokers_heap")
    m.mark("prop", 1, 32, name="stokers_heap")
    m.mark("prop", 6, 12, name="struck_anvil")
    for z in (3, 17, 33, 45):
        m.mark("lamp", 12, z)
    # The ways in: the yard road north and south, the crossing west.
    m.mark("entrance", 10, 0)
    m.mark("entrance", 10, 47)
    m.mark("entrance", 0, 38)
    # Monsters: spawns at the north-west and south-east corners; ambushes behind the office, behind the platform, at
    # the back of the coal heaps and behind the smokestack. The window faces west, the office's own walls hide the rest.
    m.mark("spawn", 1, 2)
    m.mark("spawn", 18, 46)
    m.mark("ambush", 19, 9)
    m.mark("ambush", 19, 30)
    m.mark("ambush", 0, 13)
    m.mark("ambush", 0, 45)
    m.save("goods_yard", {"cell": 28, "gap": 8})


def tapping_floor():
    """The Tapping Floor (1 cell, 0.144.0): where the furnaces were tapped, and one still is. A tall brick furnace stack on
    the north side with its tap-hole glowing at the foot; a short runner of lava from it, a step up and behind iron bars
    two high, so nobody walks into it; lava cauldrons beside it like buckets waiting. The keeper sells through the barred
    window of a brick hut east of the stack. Slag heaps in the west yard, an anvil, the smokestack's stump. In from the
    south up the yard, or from the west."""
    m = Map(20, 20)
    m.rect("ground", 0, 0, 19, 19, GROUND)
    ragged(m, [(0, 0), (1, 0), (0, 1), (19, 0), (18, 0), (19, 1), (0, 19), (1, 19), (0, 18), (19, 19), (18, 19), (19, 18), (13, 0), (19, 12)])
    # The yard: paving up from the south gate to the runner, and in from the west.
    m.rect("ground", 9, 10, 11, 19, PATH)
    m.rect("ground", 0, 10, 11, 11, PATH)
    for x, z in [(4, 16), (15, 15), (7, 13), (16, 9)]:
        m.put("ground", x, z, RUBBLE)
    # The furnace stack: solid brick, eight high, its top courses fallen on one side.
    m.rect("ground", 6, 1, 12, 3, FLOOR)
    m.rect("walls", 6, 1, 12, 3, WALL)
    m.rect("height", 6, 1, 12, 3, H(8))
    for x, hh in [(6, 6), (12, 7), (11, 8)]:
        m.put("height", x, 1, H(hh))
    m.mark("prop", 9, 3, name="minecraft:magma_block")   # the tap-hole, glowing at the stack's foot
    m.mark("prop", 8, 3, name="minecraft:blast_furnace", facing="s")
    m.mark("prop", 10, 3, name="minecraft:blast_furnace", facing="s")
    # The runner: lava (this map's water) a step up, iron bars two high on both sides and across its end.
    m.rect("elevation", 8, 4, 10, 8, H(1))
    m.rect("ground", 8, 4, 10, 8, FLOOR)
    m.rect("ground", 9, 4, 9, 7, WATER)
    m.rect("walls", 8, 4, 8, 8, FENCE)
    m.rect("walls", 10, 4, 10, 8, FENCE)
    m.rect("walls", 8, 8, 10, 8, FENCE)
    m.rect("height", 8, 4, 10, 8, H(2))
    # Lava cauldrons beside the runner, waiting like buckets; a step up too, so nobody blunders in.
    m.rect("elevation", 5, 5, 7, 7, H(1))
    m.rect("ground", 5, 5, 7, 7, FLOOR)
    for z in (5, 6, 7):
        m.mark("prop", 6, z, name="minecraft:lava_cauldron")
    m.mark("prop", 5, 7, name="minecraft:cauldron")
    # The keeper's hut: brick, four high, east of the stack; the barred window is the gap the counter fills.
    m.rect("ground", 14, 2, 17, 5, FLOOR)
    m.box("walls", 13, 1, 18, 6, WALL)
    for x in (14, 15, 16):
        m.put("walls", x, 6, None)
    m.put("walls", 18, 3, None)   # the hut's back door
    m.put("ground", 19, 3, PATH)
    m.mark("shop", 15, 5, facing="s")
    m.mark("prop", 14, 2, name="minecraft:barrel")
    m.mark("prop", 17, 2, name="empty_pegs", facing="s")   # tongs and ladles on their pegs
    m.mark("prop", 17, 5, name="minecraft:blast_furnace", facing="w")
    # The west yard: slag heaps, an anvil, the smokestack's stump, a mould tray.
    m.rect("elevation", 1, 3, 4, 6, H(1))
    m.rect("elevation", 2, 4, 3, 5, H(2))
    m.rect("ground", 1, 3, 4, 6, RUBBLE)
    m.mark("prop", 2, 4, name="stokers_heap")
    m.mark("prop", 4, 3, name="minecraft:blackstone")
    m.mark("prop", 3, 6, name="minecraft:basalt")
    m.mark("prop", 6, 9, name="struck_anvil", facing="e")
    m.mark("prop", 4, 14, name="smokestack_stump")
    m.mark("prop", 14, 9, name="mould_tray")
    m.mark("prop", 16, 14, name="spilled_crucible")
    m.mark("prop", 13, 17, name="leaking_drum")
    m.mark("chest", 2, 16, facing="e")
    for x, z in [(7, 12), (12, 12), (12, 7), (2, 8)]:
        m.mark("lamp", x, z)
    # The ways in: up the yard from the south, and from the west.
    m.mark("entrance", 10, 19)
    m.mark("entrance", 0, 10)
    # Monsters: one at the north-east rim behind the hut; ambushes behind the stack, behind the hut, round the slag heaps
    # and in the south-east corner. The hut's window looks down the yard, the stack hides the north.
    m.mark("spawn", 17, 18)
    m.mark("ambush", 5, 0)
    m.mark("ambush", 16, 0)
    m.mark("ambush", 1, 2)
    m.mark("ambush", 18, 16)
    m.save("tapping_floor", {"cell": 28, "gap": 8})


MAPS = [shift_canteen, casting_hall, goods_yard, tapping_floor]
