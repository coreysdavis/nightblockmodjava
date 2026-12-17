# Nightblock

A private co-op survival mode for Minecraft Java 1.20.1 (Forge). You start on one block over the void.
By day you mine it, and it keeps coming back as something new. At night the waves come.
No store, no paid perks: everything is earned in play.

## Install

1. Minecraft 1.20.1 with Forge 47.x (built against 47.4.0).
2. Put `nightblock-0.4.0.jar` (in [`dist/`](dist)) in `mods/`, next to Timeless and Classics Zero (TaCZ).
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
- **Special monsters** - a few at a time among the ordinary ones, more of them on later nights. See below.
- **Pack nights** - night 3, 7, 11, ... nothing but Night Hounds arriving on lightning strikes.
  Survive it and everyone's weapons are refilled.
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

## Special monsters

![The special monsters](docs/specials.png)

Each one has its own model and skin (painted for this mod by `tools/make_textures.py`), glowing eyes so you can pick it out
in the dark, and one trick. Underneath they are zombies, a wolf and a spider, so they walk, sound and fight like you expect.
The first time one turns up in a run, the game says what to do about it.

| Monster | From night | What it does | What to do |
|---|---|---|---|
| **Leaper** (bone-white spider) | 2 | jumps at you from up to 12 blocks away | keep moving |
| **Bomber** (dynamite strapped to its back) | 3 | sprints in, lights a fuse when it is next to you and explodes | shoot it early: shot dead, it blows up where it stands, and that blast kills the monsters around it and pays you for them |
| **Rotgut** (green, swollen belly) | 4 | leaves a poison cloud where it dies | kill it at a distance, do not stand in the green |
| **Wailer** (pale, long hair, hanging jaw) | 5 | screams every 8 seconds; monsters within 10 blocks get faster and stronger for a while | find it first |
| **Brute** (big, rusty plates) | 6 | its armour takes 70% off every hit until it has soaked up enough, then breaks off | keep shooting |
| **Gravecaller** (skull in a purple robe) | 7 | keeps raising "Risen" zombies, up to 4 at a time | kill it and its Risen drop with it |
| **Night Hound** (black, ember stripes) | pack nights | fast, in numbers | back to the wall |

Explosions never break blocks. All the numbers (fuse time, blast size, scream range, armour strength, how often
pack nights come, ...) are in `settings.json`; `"packNightFirst": 0` turns pack nights off and `"specialHints": false`
turns the tips off.

### Monsters from other mods

Install any Forge 1.20.1 monster mod next to Nightblock, then open **`/nb menu` > Monster Roster** (host and operators only;
`/nb mobs` opens it directly).

![The roster menu](docs/roster.png)

The roster lists the monsters that come at night, followed by every monster that could be added - other mods' first.
Click one that is "not used" to add it (it starts as a special, from night 3, so it cannot flood a night), then set:

- on / off
- role: common, special (only a few alive at once), boss, or pack night
- ability: any of the tricks above can be given to any monster
- first night, how common, health, damage, speed, emeralds per kill
- **Try it now** - spawns one next to you

`/nb mobs list` shows how many monsters each installed mod offers, and `/nb mobs list <mod>` their ids.

![Monsters from other mods in a wave](docs/mod-monsters.png)

Tried with Nightblock 0.4.0 on Forge 47.4.0 (all loaded together, each monster added through the roster, spawned as a wave
mob, seen chasing the player, killed, emeralds paid):

| Mod | What was tried | Notes |
|---|---|---|
| Undead Nights 3.0.0 | Horde, Elite and Demolition Zombie | its own horde nights were not tried alongside Nightblock's |
| Mutants and Zombies 2.1.0 (needs Advanced Wall Climber API) | Mutant Brute, Spitter, Crawler, Blister Zombie, Split Head Zombie | |
| Cryptozoologicraft 1.4.0 | Mothman, Wendigo, Sasquatch, Goatman | 42 creatures in all |
| Trevor's Cryptids 1.1.0 | Bonesworth, Good Boy | |
| The Box of Horrors 0.0.11.1 (needs GeckoLib, playerAnimator, KuroLib) | Siren Head, Cartoon Cat, The Rake, Smile Dog, Xenomorph, Werewolf, Demogorgon, Jeff the Killer | 154 entities. Slender Man and Herobrine remove themselves a moment after spawning, so they do not work as wave monsters. Cartoon Cat has 1000 health: turn its health down in the roster. With this mod installed, Minecraft shows an "experimental settings" warning when you create a world. |
| Zombie Awareness 1.13.1 (needs CoroUtil) and TACZ-Sound Attracts Zombies | loads without errors | what they change was not measured |

Some of these mods have monsters that are a lot for a five-year-old. Nothing from another mod joins a night until you add it
in the roster, one monster at a time.

Everything you change there is written to `mobs.json` straight away. Nightblock already stops monsters spawning on their
own and decides what comes each night, so you do not need a separate spawn-control mod for that.

If you had an older Nightblock: your `mobs.json` is kept. New monsters are added to it once, and the built-in specials are
switched over to their new models.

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
| `/nb mobs` | op | the Monster Roster menu |
| `/nb mobs add <entity id>` | op | add a monster to the roster by id |
| `/nb mobs list [mod]` | op | monsters you could add, by mod |
| `/nb spawn <monster>` | op | spawn one roster monster now |
| `/nb powerup <type>` | op | trigger a pickup |
| `/nb newrun` | op | end the run and start a fresh island |
| `/nb reload` | op | re-read the config files |

## Tuning it

Everything is JSON in `config/nightblock/`, created on first start. Edit, then `/nb reload`.

- `settings.json` - wave size and scaling, prices, shard rates, assist strength, perk and upgrade costs, sounds.
- `mobs.json` - the night roster (the Monster Roster menu edits this file for you). Any entity id works, including mobs
  from other mods: `"special": true` for a capped special, `"boss": true` for boss nights, `"pack": true` for pack nights,
  `"ability"` for one of `bomber`, `wailer`, `armored`, `caller`, `bile`, `pounce`. A negative `weight` means switched off.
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
