# Nightblock

A private co-op survival mode for Minecraft Java 1.20.1 (Forge). You start on one block over the void.
By day you mine it, and it keeps coming back as something new. At night the waves come.
No store, no paid perks: everything is earned in play.

## Install

1. Minecraft 1.20.1 with Forge 47.x (built against 47.4.0).
2. Put `nightblock-0.2.1.jar` (in [`dist/`](dist)) in `mods/`, next to Timeless and Classics Zero (TaCZ).
   Everyone who joins needs both. TaCZ is not included here: get it from CurseForge or Modrinth.
   Tested with TaCZ 1.1.6-hotfix for 1.20.1.
3. **Singleplayer / Open to LAN:** Create New World -> World Type -> **Nightblock**.
   **Dedicated server:** set `level-type=nightblock\:void` in `server.properties` before the first start.
4. Recommended in TaCZ's config (`config/tacz-common.toml`, `[ammo]`): `ExplosiveAmmoDestroysBlock = false`.

Without TaCZ the mod still runs: every gun is swapped for a bow or crossbow so you can try the loop.

## How a run goes

- **Day** - mine the block. It moves through phases (Overgrowth, Quarry, Depths, Armory, Inferno, Endless Night).
  Each phase opens with a chest holding the next station.
  Anything dropped over the void stops and hangs at the height of the one block, so nothing is lost off the edge:
  walk (or build) out to it.
- **Night** - starts at dusk, or early when everyone uses a bed or types `/nb ready`.
  The night does not end until the wave is dead, then the sun comes straight up. Every 5th night has a boss.
- **Emeralds** - paid for kills (to everyone standing, by default). Spend them at:
  - **Arsenal Bench** - the top row shows the weapons you carry: click one to upgrade it (3 levels, +50% damage each),
    refill it or sell it. Below that, Refill All Ammo and the guns for sale.
  - **Mystery Crate** - 15 emeralds for a random weapon.
  - **Perk Shrine** - Vigor, Ironskin, Deadeye, Swift, Scavenger, Second Wind. Perks last for the run.
- **Pickups** - night mobs sometimes drop Full Ammo, Double Emeralds, One-Shot, Shockwave or Medic.
- **Going down** - you become a ghost with a marker; a teammate stands at it and holds **E** for 3 seconds to pick you up.
  (E is your inventory key; it only means "revive" while you are standing at a downed teammate.)
  Everyone is back at dawn. If the whole team is down at once, the run ends.
- **A new run** - a fresh island 2048 blocks away, empty pockets, new starter kit.
- **Shards** - the permanent currency. Earned for every night survived, kept across runs *and* worlds.
  Spend them in `/nb menu` (or at a Relic Shrine) on permanent upgrades and on unlocking a better starting weapon.

Guns use TaCZ's reserve-ammo counter instead of ammo items, so there is no ammo crafting: refill at the bench.

**Opening things with a gun in your hand:** in TaCZ, right-click with a gun aims, it does not use blocks.
Look at a station or chest and press TaCZ's interact key (**O** by default; the game shows `[O] to interact`),
or switch to a non-gun slot and right-click as usual. `/nb menu` always works.

## Assist (the hidden handicap)

`/nb assist` opens a slider per player, level 0-8. `/nb assist <player> <level>` does the same from chat.
Only the host or an operator can see or change it, and the player is never told.

The slider sets a baseline, and the mod drifts around it on its own: more help when the player is hurt, swarmed,
recently downed or the last one standing; less when they are healthy and during the day. It eases between values
over several seconds so nothing visibly switches on. The slider screen shows the level in force right now.
Set `assistDynamic` to `false` in `settings.json` for a fixed level.

| Per level | Effect |
|---|---|
| every level | about 8% less damage taken, 10% more damage dealt, faster self-healing, monsters pick on them less |
| 1+ | caught and put back when they fall off the island |
| 3+ | never goes hungry |
| 5+ | gets back up once per night for free (twice at 8) |

## Commands

| Command | Who | What |
|---|---|---|
| `/nb` or `/nb menu` | all | upgrades, starting weapon, stats, ready-up |
| `/nb ready` | all | vote to skip to nightfall |
| `/nb stats` | all | run and lifetime numbers |
| `/nb assist [player] [0-8]` | host / op | assist slider |
| `/nb give <weapon> [player]` | op | hand out a configured weapon |
| `/nb shards <player> <amount>` | op | add or remove shards |
| `/nb night start / clear / set <n>` | op | control the night |
| `/nb powerup <type>` | op | trigger a pickup |
| `/nb newrun` | op | end the run and start a fresh island |
| `/nb reload` | op | re-read the config files |

## Tuning it

Everything is JSON in `config/nightblock/`, created on first start. Edit, then `/nb reload`.

- `settings.json` - wave size and scaling, prices, shard rates, assist strength, perk and upgrade costs, sounds.
- `mobs.json` - the night roster. Any entity id works, including mobs from other mods:
  add an entry with `"special": true` for a capped special (Left 4 Dead style) or `"boss": true` for boss nights.
  Entries whose mod is not installed are skipped.
- `weapons.json` - every weapon: item id + NBT, crate weight, bench price, shard price for the starting-weapon unlock.
- `phases.json` - what the block turns into, chest loot, the station handed out at each phase.

Custom music and sounds: `nightStartSound`, `nightClearSound` and `gameOverSound` take any sound id,
including ones that only exist in a resource pack.

Player progress is in `<game folder>/nightblock/profiles/<uuid>.json` - the host's `.minecraft` folder for
singleplayer and LAN, the server folder for a dedicated server.

## Building

`gradlew build` (JDK 17). The jar lands in `build/libs/`.
`gradlew runServer` starts a dev server with `/nb debug ...` test helpers enabled (stand-in players, menu clicks).
