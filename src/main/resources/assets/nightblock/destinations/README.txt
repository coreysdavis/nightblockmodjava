Destinations: places drawn in Tiled (0.69.0)

A destination is a place in a zone laid out like a game level: a ruined inn with a merchant in its hall, a garden round a well, a cart yard. It takes one to four cells of the map, turns to face the road that reaches it, and always has at least two ways in: the road comes in at one entrance, and new road grows on from the others. On the map (/nb debug grid) it shows as D (d in a zone behind a gate). The Coil can eat one; it comes back after a few nights, like an island.

What it sells is rolled each time it arrives, at spots its map marks:

* a merchant's stall, set naturally into the place (the Waystation's is at the back of the inn's hall, facing the door);
* one vending machine, picked from the destination's list;
* up to two weapon walls, gun boards hung on a wall the map marks;
* or nothing: just loot and somewhere to fight.

The first one is The Waystation on the Old Road (from night 3): a coaching inn gone to ruin, two cells long, three ways in.

Drawing a destination

Destinations are drawn top-down in Tiled, a free map editor (https://www.mapeditor.org). One map square is one block.

1. Start the game once. The starter kit lands in config/nightblock/destinations/: waystation.tmj (the example), nightblock_tiles.tsx and .png (the tiles), and README.txt (this guide, short).
2. Open waystation.tmj in Tiled and save it under a new name, e.g. millpond.tmj. The size is set by cells: 20 x 20 for one cell, 48 x 20 for two side by side, 48 x 48 for four (cells of 28 with gaps of 8, the defaults).
3. Paint the layers:
   * ground: ground, path, water, floor (boards), rubble, or void (a hole; unpainted squares are void too). The ground takes the zone's own blocks (its verge, paving and rock), so one map suits any zone.
   * walls: wall (4 high), hedge (3), rock (3), fence (1), lowwall (1).
   * height: a number tile (1-8) over a wall square to set that wall's height.
   * elevation: a number tile (1-8) raises the floor there: a terrace, a stage, a platform.
   * markers (an object layer; put a point and set its Class): entrance, shop, vending, weapon_wall, chest, lamp, prop, tree, spawn, ambush. At night monsters come in at spawn markers as they do at the far ends of roads, and at ambush markers while someone is inside the destination (half the monsters sent for that player, destinationAmbushShare). Hide ambushes behind walls, in doorways and dark corners, out of sight of the shop. A facing property (n, e, s, w) turns a marker; otherwise it faces the middle of the map. A prop takes a name (any prop or block id; empty: one of the zone's props) and big = true for the large ones. A tree takes a feature (e.g. minecraft:birch).
4. Put each entrance on the middle of a cell's edge (10 squares in from the corner of that cell, in a 20-wide cell). The game lays a causeway from there out to where the road ends.
5. Add it to a zone in zones.json, under destinations:

json
{ "name": "The Millpond", "desc": "Said in chat when it arrives.", "map": "millpond", "afterNight": 4,
  "shopOdds": [0.4, 0.25, 0.25, 0.1],
  "stall": { "keeper": "minecraft:fisherman", "awningBlock": "minecraft:blue_wool", "shop": [ ... ] },
  "vending": ["nightblock:perk_vigor"], "guns": ["m1911"], "chestLoot": [ ... ],
  "palette": { "hedge": "minecraft:azalea_leaves[persistent=true]" } }


shopOdds are the odds of a stall, a vending machine, weapon walls and nothing (a choice the map has no marker for is never rolled). palette swaps any material (ground, path, floor, rubble, water, rock, wall, hedge, fence, lowwall, lamp) for blocks of your own.

6. Try it: /nb debug destination The Millpond brings it in now, in its zone; /nb debug destshop 0-3 forces a stall, a vending machine, weapon walls or nothing for the next ones (-1 rolls again). The map is read again whenever the file changes, so you can draw, save and bring it in again without restarting.

python tools/make_destination_maps.py rebuilds the tiles and the Waystation map from code.
