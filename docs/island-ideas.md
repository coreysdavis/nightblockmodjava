# Giving new islands a reason to go (ideas, December 2026)

Playtest note: new islands often feel like they are not giving anyone a reason to go to them. These are ideas to pick
from later; none of them is built yet. Each should stay eerie, gore-free, and playable by a five-year-old with a parent.

## The ideas

1. **One thing only that island has, for a while.** Each new island turns up with a single draw that does not last:
   a perk machine at half price for one night, one free Amplifier level, a wonder-weapon part, a cheap Mystery Box go.
   The arrival card says what it is and how long it stays.

2. **Bounties.** The arrival news names a target on the island: a named special to put down, a locked chest to crack,
   a lost survivor (a villager-like figure) to walk back to the home block. Paid in stars or emeralds.
   Re-uses the news cards, the map icons and the loot tables.

3. **Claiming ground.** Clear an island at dawn (stand on it with no monsters left) and it becomes *safe*: monsters
   no longer start there, and it adds a little to the team's dawn income. Growing the safe ground becomes the
   longer-term goal of a run. Could share code with the Hallow Lamp (0.118.0), which already keeps spawns out of
   a ring.

4. **Rotating stock.** Shops and gun boards on far islands sell what the home island does not, and their stock turns
   over every few nights, so it is worth checking back.

5. **The map pulls you there.** A new island shows a pulsing "?" on the map until somebody sets foot on it. The first
   to arrive gets a small gift: ammo, a handful of emeralds, an Attachment Case.

6. **Night events.** Some nights one island lights a beacon with an objective (hold a spot for a minute, ring a bell,
   carry something home). Doing it pays out and takes the edge off that night: fewer monsters, a Max Ammo, an early
   dawn.

## Where to start

Ideas 1 and 2: both are mostly built from what the game already has (the news cards, the map icons, the loot), and
they give every new island an obvious reason to visit. Idea 3 is the biggest change to how a run feels and is worth a
playtest on its own.

## Related

- Money pacing: kill pay is split by team size since 0.119.0 (`splitKillPay`), and every dawn writes a line per player
  to `nightblock/economy.csv`. Any reward an island gives should be sized against that file's "from kills" column.
