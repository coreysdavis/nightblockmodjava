# Nightblock

A private co-op survival mode for Minecraft Java 1.20.1 (Forge). You start on one block over the void.
By day you mine it, and it keeps coming back as something new. At night the waves come.
No store, no paid perks: everything is earned in play.


## Playing: install and update with one file

Download **[Nightblock-Updater.bat](https://github.com/coreysdavis/nightblockmodjava/raw/main/Nightblock-Updater.bat)**
(right-click > Save link as), keep it anywhere, close Minecraft and double-click it.

- **First time:** it downloads the pack into your Downloads folder and tells you how to import it into CurseForge once
  (Create Custom Profile > Import). Keep the name *Nightblock*.
- **Every time after:** double-click it again. It updates that instance in place, keeping your worlds, settings and
  keys: new mods and textures come from Modrinth (checksum-checked), the old Nightblock jar goes, and the texture
  packs are switched on, so there is no resource-pack prompt to answer.
- **Modrinth App** instead of CurseForge: run `Nightblock-Updater.bat -Modrinth` (the instance must be named Nightblock).
- **A server:** put it in the server folder (next to `server.properties`), stop the server, double-click it. It updates
  the server-side mods only.
- Windows may say "Windows protected your PC" the first time: *More info > Run anyway*. The file is a few lines you
  can read in Notepad; it fetches `tools/update-nightblock.ps1` from this repository each time, so it never goes stale.

## Install

1. Minecraft 1.20.1 with Forge 47.x (built against 47.4.0).
2. Put `nightblock-0.189.0.jar` (in [`dist/`](dist)) in `mods/`, next to Timeless and Classics Zero (TaCZ) and the two
   libraries Nightblock needs, **GeckoLib** and **PlayerAnimator** (since 0.54.0; Nightblock will not start without them).
   Everyone who joins needs all of them, and the same Nightblock version as the host (a 0.189.0 game will not join a server on any other version). None of the three are included here: get them from CurseForge or Modrinth.
   Tested with TaCZ 1.1.6-hotfix, GeckoLib 4.8.6 and PlayerAnimator 1.0.2-rc1+1.20 (all for Forge 1.20.1).
3. **Singleplayer / Open to LAN:** Create New World -> World Type -> **Nightblock**.
   **Dedicated server:** set `level-type=nightblock\:void` in `server.properties` before the first start.
4. Recommended in TaCZ's config (`config/tacz-common.toml`, `[ammo]`): `ExplosiveAmmoDestroysBlock = false`.
5. **Guns that stop firing online (fixed in 0.106.0).** On a server with some lag, TaCZ guns could "jam": the gun
   seemed to fire but nothing happened until you switched guns and back. That is TaCZ re-syncing its shot clock after a
   lag spike and then treating the gun as cooling down. Nightblock now clears the stuck shot time on the server, and
   turns off TaCZ's `ServerShootNetworkCheck` (in the world's `serverconfig/tacz-server.toml`) when the server starts.
   To leave that TaCZ setting alone, set `taczShotNetworkCheck` to `"keep"` in settings.json; Nightblock will not switch
   it back on by itself, so also set it to `true` in that file if you want the check.

Without TaCZ the mod still runs: every gun is swapped for a bow or crossbow so you can try the loop.

### The mod pack (easiest)

The pack sets up everything in one go: Forge, Nightblock, TaCZ, GeckoLib, PlayerAnimator, the **Ashen** textures (dark medieval fantasy) with
Nightblock's own **Nightblock Look** on top (menus, hotbar, title), and the **Nightblock PSX** shader (old-console look,
tuned for Nightblock), all switched on from the first start ([Nightblock's look](#nightblocks-look) below). It comes in
two formats, same contents:

- **CurseForge app:** [`dist/nightblock-pack-0.189.0-curseforge.zip`](dist). Minecraft -> Create Custom Profile ->
  Import -> pick the zip.
- **Prism Launcher / Modrinth App:** [`dist/nightblock-pack-0.189.0.mrpack`](dist). Prism: Add Instance -> Import.
  Modrinth App: + -> Import from file.

- TaCZ, GeckoLib, PlayerAnimator, Ashen, the two mods that run shaders on Forge (Oculus and Embeddium) and Controlling
  with Searchables (0.184.0: a search box on Options > Controls > Key Binds) are not
  inside the files: the launcher fetches them from CurseForge or Modrinth, pinned to the tested versions (the same files
  on both sites). Players' games need Oculus, Embeddium, Controlling and Searchables, the server does not. The server needs GeckoLib and
  PlayerAnimator too.
- Nightblock Look and Nightblock PSX are ours and ride inside both files. The original PSX Shader comes along too, for
  anyone who wants it instead (the CurseForge zip carries it, as it is not on CurseForge; MIT licensed, notice next to it).
- Shader off or on: **K**. If the world turns blank grey after switching it on, press **R** (reloads the shader).
  Options -> Video Settings -> Shader Packs picks another or none; Options -> Resource Packs turns Ashen or Nightblock
  Look off (Nightblock Look must stay above Ashen to show).
- Rebuild it after a new Nightblock version: `python tools/make_pack.py dist/nightblock-X.jar X dist/nightblock-pack-X`.
  The pinned versions are at the top of `tools/make_pack.py`.

| Ashen, no shader | Ashen with the PSX Shader | Night 1 with the shader |
|---|---|---|
| ![Ashen](docs/pack_ashen.png) | ![PSX](docs/pack_psx.png) | ![Night](docs/pack_psx_night.png) |

**Ashen for everyone on a server**, mod pack or not: in `server.properties`

```
resource-pack=https\://cdn.modrinth.com/data/LSmohupN/versions/VE50eCZT/Ashen_16x.zip
resource-pack-sha1=7a5973385b1e566dcaa851aec1d45269872d754b
resource-pack-prompt={"text"\:"Nightblock uses the Ashen textures (dark fantasy). Say yes to get them."}
require-resource-pack=false
```

Each player is asked once when joining (they download it from Modrinth, not from the server).
`require-resource-pack=true` disconnects anyone who says no. A server cannot hand out shaders: those come only with the pack.

![The server asking to use Ashen](docs/pack_server_prompt.png)

Ashen is by its own author (all rights reserved; its page allows using it in a mod pack) and is only ever linked here,
never copied. The PSX Shader is MIT licensed.

### Nightblock's look

Two things of our own go on top of Ashen and the PSX Shader, so the pack looks like Nightblock and not like any pack:

**Nightblock Look** (`resourcepack/Nightblock_Look`), a resource pack that loads above Ashen. Every pixel is painted by
`resourcepack/make_look.py` (Python and PIL: rectangles, noise and the Cinzel typeface the mod already ships); nothing
in it comes from Ashen, from vanilla or from anyone else. It changes:

- the title: **NIGHTBLOCK** in carved capitals with "One block - wave nights" under it, and the word on the loading
  screen, which the pack makes dark (Options -> Accessibility -> Monochrome Logo turns the red one back on);
- the menu background: a night sky of floating islands with lanterns lit, and the Coil's arches out in the haze;
- the stone behind menus and lists;
- buttons (black iron, an ember edge under the mouse), the hotbar and its selected slot;
- the inventory, every chest (and the mod's own menus, which are chests) and the crafting table: a stone panel in an
  iron frame, dark slots, a little night sky behind the player, and pale plates where the game writes a title (the
  game's lettering is dark grey and cannot be recoloured by a pack).

Hearts, armour, furnaces and the other containers stay Ashen's.

**Nightblock Lite and Nightblock High** (0.180.0, `shaderpack/Nightblock`): Nightblock's own shader, written for
the mod, without the old-console look. **Nightblock Lite** is the shader switched on in the packs: the game's own
lighting, plus everything the mod needs from a shader (each zone's look, colder nights, the deeper void, the soft
haze with the Coil kept clear of it, a gun in the hand that is never lost in the dark, the ground mist, glowing eyes
and glowing parts of models, and lava that drifts, glows and shimmers), for any computer. **Nightblock High** adds
shadows from the sun and the moon (the sky's share of the light dims in shadow, so torchlight and Nightblock's dark
nights stay as they are), a glow round every bright light, firelight that flickers a little, and darker corners, for
a strong graphics card. Pick one in Options -> Video Settings -> Shader Packs; Nightblock PSX is still there for the
old-console look. One source makes both: edit `shaderpack/Nightblock/shaders` (defaults in `settings.glsl`) and run
`python tools/make_shaders.py` (`--run` also copies them into the dev client); `tools/make_pack.py` runs it.

![Nightblock Lite and Nightblock High](docs/shaders_lite_high.png)

**Nightblock PSX** (`shaderpack/Nightblock_PSX`), a fork of [PSX Shader](https://modrinth.com/shader/psx-shader) 0.0.6
by serbernus (MIT License, Copyright (c) serbernus; `LICENSE.txt` is inside the zip, and the shader's options screen
has an **About** page saying so). What is changed, all marked "Nightblock" in the files:

| | Before (PSX Shader 0.0.6) | Nightblock PSX |
|---|---|---|
| The Coil | fogged out: never seen | drawn as the game draws it, without fog, by day and at night |
| A gun in the hand | lit like the world: near black at night | keeps at least half its light, no fog, no wobble |
| Nights | the haze's purple, as dark as the game makes it | colder and a little darker; lanterns and fire keep their colour |
| The haze | hard linear fog | eased in at its near edge, full just before its far edge |
| The void | the fog colour | a deeper shade below the horizon |
| Colours | 16 levels per channel, cut twice: dark scenes lose most steps | 24 levels, counted so the dark end keeps its steps, dithered |
| Pixels, wobble, scan lines | 1/4, coarse, strong (darken the picture by an eighth) | 1/3, finer, light and even |
| Lava | the texture, as flat as stone | a dark crust in drifting plates of their own thickness, glowing seams, its light spilling into the air round it, the air shimmering above it (0.146.0) |

Every one of those is an option in Options -> Video Settings -> Shader Packs -> Nightblock PSX -> Shader Pack Settings
(pixelation, colours, dithering, wobble, scan lines; and under **Haze, night and hands**: cold nights, night
brightness, void brightness, soft haze edge, held-item light, Coil without fog, **lava glow**, **heat shimmer**).

**Lava** (0.146.0): `block.properties` gives lava its own id (2), and `gbuffers_terrain` draws it with `lib/lava.glsl`:
plates of crust drift slowly over it, each its own thickness (some cooled near black, some thin and glowing through),
the seams between them bright and pulsing; on a falling stream the crust is thinner. Haze lies on it at less than
half strength, so a pit of lava glows through the dark. It also writes its light into a second buffer, which
`final.fsh` spreads into a soft glow round it and uses to make the air shimmer just above it. Embers are the game's
own lava pops.

**Wonder weapons with a shader on** (0.146.0). A shader draws anything blended (glows, glowing parts, the Nixie
digits) on a gun in your hand with the world's programs, behind the gun, so those were hidden: the Quartermaster's
digits did not show at all, and halos only round the edges of what was in front of them. With a shader in use
(`Shaders.java` asks Oculus, by reflection, so the mod needs neither) those layers on your own held gun are drawn as
cut-outs: the digits from `nixie_soft.png`, glows as a dither from `wonder_glow_soft.png`, lit parts as solid lit
faces. With no shader, and on guns held by others and effects out in the world (which a shader draws fine), nothing
changes. Glass on a held gun is still not seen under a shader. (A gun also sits a little differently in the hand
with a shader on; that is the shader's own hand view, the same for plain TaCZ guns.)

![The Quartermaster's digits and lava, with and without the shader](docs/shader_fixes.png)

| | |
|---|---|
| ![Title](docs/look_menu.png) | ![Inventory](docs/look_inventory.png) |
| ![A chest (the mod's menu)](docs/look_chest.png) | ![The Coil by day](docs/look_coil_day.png) |
| ![The Coil's head at night](docs/look_coil_night.png) | ![A gun at night](docs/look_gun_night.png) |

Before: Ashen and PSX Shader 0.0.6. After: the same with Nightblock Look and Nightblock PSX. Taken in the dev client
(1.20.1, Forge 47.4.0, Oculus 1.8.0, Embeddium 0.3.31, TaCZ 1.1.6). At night the Coil is meant to be all but
invisible, a shade paler than the dark (see [The Coil](#the-coil)): before, it was not there at all.

To change the look: edit `resourcepack/make_look.py` and run `python resourcepack/make_look.py`, or edit the shader
files in `shaderpack/Nightblock_PSX/shaders` (defaults in `settings.glsl`), then rebuild the packs with
`tools/make_pack.py`, which zips both folders into them.

### Zone looks (0.41.0)

Each zone has its own look, and it fades in as you cross into the zone, a few seconds before its name comes up:

| Zone | Grass, leaves, water and haze | With the Nightblock PSX shader |
|---|---|---|
| **The Old Road** | the olive haze it always had, plain green grass | a little warm and faded, like an old photograph |
| **The Cemetery** | cold grey haze, grey-green grass, slate water, pale ash on the air | grey, cold and misty |
| **The Sunken Garden** | green haze, lush grass and leaves, deep green water, spores drifting | green and deep, swaying a little as if under water |
| **The Foundry** | amber haze, dry ochre grass, rusty water, ash on the air | amber, darker shadows, a heat shimmer low on the screen |
| **The Crypt** (0.172.0) | slate-grey haze and sky, ash on the air, cave sounds | cold blue-grey stone in deep shadow, warm only where candlelight falls |

![The four zones with the shader](docs/zones_look.png)

How it works: each zone paints its own biome (`nightblock:old_road`, `cemetery`, `sunken_garden`, `foundry`, in the
mod's data) onto its own pieces of the map as they drift in. Minecraft keeps a biome for every cube of 4 x 4 x 4
blocks, not for a whole chunk, so islands stacked over each other keep their own zones; a cube takes the zone of the
piece of the map it belongs to, by the same rule as the zone banner, and the open void stays the void. A world from
before 0.41.0 gets its zones painted, a couple of pieces a second, the first time it is opened. The colours come
through without any shader, as the game's own biome colours and the mod's haze (which slides to the zone's colour):

![The four zones without a shader](docs/zones_look_noshader.png)

The shader cannot ask the mod anything, so each zone's biome carries a code in its "downfall" (0.11, 0.22, 0.33,
0.44; nothing else uses it in a void world), which Oculus hands to shaders; `shaders.properties` turns it into a
weight per zone that eases from 0 to 1 over about five seconds. Shader options: **Zone Looks** on or off, **Zone Look
Strength**. A zone of zones.json picks its biome with `biome` (above); a new zone's biome needs a data pack with a
biome of its own, and a downfall code the shader knows to get a shader look too.

### Ground mist (0.44.0)

Pale wisps of mist lie on the ground of every zone, about knee high, drifting slowly, coming and going, and thinning
out with distance; the floor, lamps and anything standing in it still show through. Each zone's mist is a paler shade
of its own haze (grey in the Cemetery, green in the Sunken Garden, amber in the Foundry), it thins away at the edge of
an island instead of hanging out over the void, it is lit by daylight and by lamps, and at night it is a dim pale grey.
It lies only on open ground at or below your feet (0.55.0): never on roofs, pillars, chests, machines, slabs or
treetops, and not under cover.

![Ground mist](docs/ground_mist.png)

It is drawn by the mod (soft sheets of mist round the player, a few hundred flat pieces at most), so it shows with or
without a shader. Each zone picks what lies on its ground in zones.json (`groundEffect`, `groundDensity`,
`groundColor`, below): `mist`, `none`, or `sand`, drifting sand that runs low and fast with the wind, for a desert
zone to come. The effect follows the zone's biome ([Zone looks](#zone-looks-0410)), so a zone with `biome` `none`
has no ground effect. The host or server sends each player its zones' choices when they join and on `/nb reload`.
Each player can turn it down or off on their own computer with `groundMist` in settings.json (1 full, 0.5 thinner,
0 off).

## How a run goes

- **Day** - about 7.5 minutes (the morning starts at mid-morning, `dayStartTime` in `settings.json`; 0 is a full vanilla day).
  Mine the block. It moves through phases (Overgrowth, Quarry, Depths, Armory, Inferno, Endless Night). A phase needs both enough blocks mined and enough nights survived: Depths after night 1, Armory after night 3, Inferno after night 6, Endless Night after night 9 (`afterNight` in `phases.json`).
  **Pick a phase (0.37.0):** right-click the block with an empty hand to choose any phase you have already reached, so
  what an earlier one gave (clay, melons, copper, bookshelves) is never gone for good. When a new phase begins, the block
  follows it again (`phaseChoice` in `settings.json` turns the menu off).
  Each phase opens with a chest holding the next station. Every phase still gives dirt and logs now and then, and the
  bench sells dirt, cobblestone and planks, so you never run out of building blocks.
  **Runs begun since 0.137.0:** the home block gives only dirt, grass, clay, logs and a little cobblestone, for ever.
  Stone, coal and ore come from the [source blocks](#source-blocks-0370-tiers-and-bedrock-since-01370) further out. The phases still
  come, one at a time, and their first chests still rise at home; the menu to pick a phase is gone, since it would
  change nothing.
  Break the block you are standing on and the next one is there at once: you stay on top, there is no bedrock under it.
  Players stand in each other on the block, so a teammate in your crosshair does not count: you dig, open the chest
  and use shop boards straight through them (`"throughTeammates": false` in your own `settings.json` turns that off),
  and players do not shove each other aside (`"teammatesDontPush": false` on the server turns that off; it works by
  putting players who have no team in a scoreboard team called `nightblock`). Monsters and animals still shove.
  Loot chests hold at most one weapon (`maxWeaponsPerChest`).
- **Building out (reach-around)** - hold a block, stand at an edge and aim down past it into empty air: right-click puts
  the block against the side of the block under your feet, in the direction you face. Keep right-click held while you
  sneak forward and you lay a straight bridge over the void, one block per step. A normal right-click on a block you can
  see works as always (another player standing in your way does not stop it: on the one block everyone stands in
  each other). A yellow outline shows where the block will go before you click
  (`"reachAroundPreview": false` in your own `settings.json` hides it). `"reachAroundPlacement": false` turns the
  whole thing off.

  ![The outline of the block a right-click would place](docs/reach_outline.png)
- **Animals** - sometimes came out of the block, until 0.159.0 (`farmAnimals`). They appear on a block you have built next to it (never on the block itself,
  so they are not in the way), and one that walks off the edge is put back on the island (`rescueAnimals`).
  Anything dropped over the void stops and hangs at the height of the one block, so nothing is lost off the edge:
  walk (or build) out to it.
- **The pistol and the swipe (0.98.0)** - everybody starts every run with a Glock (`starterWeapon`) or the starting weapon
  they unlocked with stars, and an iron pickaxe, axe and shovel (0.182.0, `starterTools`; each only to somebody without
  one, so a death never doubles them). Ammo for it is on the pistol's board at the first shop (see [Gun boards](#gun-boards)).
  **V swipes with your knife**, whatever is in your hand, guns too: 8 damage, up to two monsters, about once in 0.7
  seconds (the `melee` lines in `settings.json`). The knife comes up in place of the gun for the swing, and the gun
  holds its fire until it is down. V is TaCZ's Melee key, so rebind it under TaCZ in Controls. A gun with a
  bayonet keeps TaCZ's stab.

  ![The swipe on V](docs/swipe.png)
- **The Night Knife as an item (0.53.0)** - no longer handed out; `starterKnife: true` brings it back. With it in hand:
  - **Tap attack:** a quick slash (5 damage), left and right in turn.
  - **Hold attack:** wind up a **heavy** - the longer you hold (about a second for full), the harder it lands
    (7 to 12) - and let go: a wide sweep that **cleaves** through up to three monsters, a little less for each.
  - **Hold use (right-click, or F):** **block**. Hits from in front cost stamina instead of health; the pips under the
    crosshair are your stamina. Run out and the **guard breaks**: the hit gets through and your arms drop for a moment.
  - **Attack while blocking:** **shove** everything close in front back and stagger it (a quarter of your stamina).
  - Every blow that lands freezes the monster for an instant and jolts your view, so you feel it land.
  - **Everyone sees it (0.54.0):** the slashes, the wind-up held back, the sweep, the guard and the shove play on your
    body for the other players (and for you in third person, F5), with PlayerAnimator. The moves are keyframes in
    `assets/nightblock/player_animation/knife.json`. Holding a gun, TaCZ moves the arms as before.

  ![The knife moves from the front: guard, wind-up, heavy, backhand](docs/knife_moves.png)
  - Looking at a block in reach, the knife mines like anything else.
  - All the numbers are the knife and stamina lines in `settings.json`.

  ![Blocking with the Night Knife: the pips under the crosshair are stamina](docs/knife_guard.png)
- **Night 1 is a gentle one** - only plain zombies come (`firstNightMobs`), fewer of them (`firstNightMobMult` 0.7),
  at most 3 at once plus one per extra player (`firstNightMaxAlive`), with a little less health (`firstNightHealthMult`).
- **Night** - starts at dusk, or early when everyone uses a bed or types `/nb ready`. Monsters arrive anywhere on the island
  except the block itself.
  The night does not end until the wave is dead, then the sun comes straight up. Every 5th night has a boss (see below).
- **Special monsters** - a few at a time among the ordinary ones, more of them on later nights. See below.
- **Pack nights** - night 3, 7, 11, ... nothing but Night Hounds arriving on lightning strikes.
  Survive it and everyone's weapons are refilled.
- **Emeralds** - paid for kills (to everyone standing, by default). Spend them at:
  - **Arsenal Bench** - its own screen (0.98.0): the guns you carry, to look over or sell (3 emeralds per weapon tier,
    `weaponSellPerTier`), and helpers, traps, building blocks and supplies to buy. It sells no ammo. See
    [the arsenal](#the-arsenal-0980). It comes out of the block's first phase, and since 0.182.0 about one island in
    three (`islandBenchChance`, `islandBenchArsenalShare`) has an Arsenal Bench or a Relic Shrine standing out in the
    open, to use there or mine and carry home, so nobody has to mine source blocks for one. The island's arrival card
    names it.
  - **Gun boards** on the sky islands: buy a gun off the wall, refill it there later. See [Gun boards](#gun-boards).
  - **Machines** on the sky islands: one vending machine per perk, the **Amplifier** for weapon upgrades, and the
    wandering **Mystery Box**. See [Machines](#machines).
  Nine loose emeralds in your pockets turn into an emerald block by themselves (`emeraldsToBlocks`). Everything that takes
  emeralds takes blocks too and gives change.
- **Pickups** - night mobs sometimes drop Full Ammo, Double Emeralds, One-Shot, Shockwave or Medic.
  Each lies there large and spinning as its own model (an ammunition box, two emeralds, a target, a burning core in
  rings, a heart), and goes off with its own sound, a ring of light rolling out from where it was picked up, sparks
  around every player and a brief wash of colour over the screen (`"screenFlash": false` in your own
  `settings.json` turns the wash off). The Shockwave's ring strikes each monster as it reaches it.

  ![The five pickups](docs/powerups.png)
  ![A pickup going off at night](docs/powerup_ring.png)
- **Walls buy time, not safety** - a monster that cannot get to you claws through whatever is in its way. Cracks
  spread over the block, several monsters on one block work faster, and when it gives it drops as an item, so nothing
  is lost and you mend the wall by day. Planks hold one ordinary monster about 10 seconds on the first night,
  cobblestone 24, obsidian 3 minutes - and every night they claw faster (night 8 is about twice night 1), so the
  shack that saw you through night 2 will not see you through night 10. The home block, machines, stalls, your own
  Nightblock stations and the ground of the sky islands are never clawed, and a monster will not dig out a floor
  that has only the void under it.
- **Nowhere is out of reach** - a monster with nothing to claw (you are across a gap, or up on a platform hanging in
  the air) gathers itself for a second - it stops dead, glows and growls - and leaps at you, up to 14 blocks. They
  come one after another, not all at once, and one stuck right underneath you goes round to a spot it can jump from.
  See [Clawing](#clawing) for the numbers.
- **Keep moving** - a monster's hit is a swing: it lands a moment after the monster reaches you, and only if you are
  still there. Step aside or run and it cuts air; stand still and it always connects. Nothing on legs outruns a sprint
  except the hounds, and no single hit takes more than a set share of your health. The reasoning, the rules and every
  monster measured against them are in [docs/movement.md](docs/movement.md); `/nb mobs audit` measures your own roster.

  ![Cracks spreading over a plank wall from the inside](docs/claw.png)
- **A map that grows** - after each night something drifts in beside what is already there: a piece of old road, or an
  island at the end of one. Nothing touches, so each arrival is a bridge to build. Some roads end at a locked gate.
  See [the map](#the-map-roads-rooms-and-gates).
- **A map that fills itself in** (0.92.0) - press M: every piece of the run in its zone's colour, what is on it, what
  nobody has been to yet, where everybody is, and what the Coil will swallow next. See [the map screen](#the-map-screen-0920).
- **The arsenal's own screen** (0.98.0) - see [the arsenal](#the-arsenal-0980).
- **The test map** (0.97.0, for ops) - every island, destination, structure, road piece, prop and machine side by side on a
  grid, to fly round and inspect; a sign opens an island or a destination in its workshop.
- **A quiet chat** (0.93.0) - news comes on small picture cards, danger stands at the top of the screen until it is over, and
  the chat box is left to people. See [a quiet chat](#a-quiet-chat-0930).
- **Structures, keys, new zones** - after night 5 the Tollkeep drifts in. Find the vault under its tower, beat the
  Tollkeeper, and the team has a key that opens one gate: the Cemetery, the Sunken Garden or the Foundry, each with its
  own paths, islands, monsters and a structure whose secret gives the next key.
  See [zones](#zones-structures-keys-and-what-lies-behind-the-gates).
- **A map with some shape to it** - roads wind, each zone in its own way; the Cemetery's paths are jagged, hilly and
  hemmed in by crags. Some roads, structures and islands take two or three cells.
  See [the map](#the-map-roads-rooms-and-gates).
- **A haunted sky** - a sickly haze by day that turns the colour of a pumpkin as nightfall comes on; at night it
  closes in violet (blood red when a boss or a pack is out), a bell tolls, things whisper, and now and then a pair
  of eyes opens out in the dark. See [Look and music](#look-and-music).

  ![Late afternoon](docs/gloom_dusk.png)
  ![Eyes in the dark](docs/gloom_eyes.png)
- **Its own music** - 30 pieces, all written for it: for the title screen and the day at home, the nights, a night with a
  boss and the pack nights, two each for the Old Road, the Cemetery, the Sunken Garden and the Crypt (their days and their
  nights) and three for the Foundry (its days, its nights and its worst nights), one for each stage of the Coil's fight,
  one for the moon trials, one for a lost run and one for the Coil's end, and ten tunes that open shops play, five of them in a version for each keeper. All of it is
  yours to replace. See [The soundtrack](#the-soundtrack-01310).
- **Stars and emeralds on screen** - the bottom left corner shows the emeralds you carry and your stars
  (`"hudTracker": false` in your own `settings.json` hides it).
- **Going down** - you become a ghost with a marker; a teammate stands at it and holds **F** for 3 seconds to pick you up.
  (F is the gun interact key; it only means "revive" while you are standing at a downed teammate. Before 0.153.0 it was E,
  which opened your inventory too.)
  Everyone is back at dawn. If the whole team is down at once, the run ends.
- **A new run** - a fresh island 2048 blocks away, empty pockets, new starter kit.
- **Shards** - the permanent currency. Earned for every night survived, kept across runs *and* worlds.
  Spend them on permanent upgrades at the star stands on **Star Isle**, and on unlocking a better starting weapon in
  `/nb menu`. See [Star Isle](#star-isle-permanent-upgrades).

Guns use TaCZ's reserve-ammo counter instead of ammo items, so there is no ammo crafting. More ammo comes from the gun's own board,
Full Ammo drops and pack nights. The first shop always has the board for the gun you started with.

**Opening things with a gun in your hand:** in TaCZ, right-click with a gun aims, it does not use blocks.
Look at a station or chest and press TaCZ's interact key (**F** in the Nightblock pack; the game shows `[F] to interact`. Swap to off-hand moves to **Y**; it was on B until 0.184.0; B is the grenade key),
or switch to a non-gun slot and right-click as usual. `/nb menu` always works.

**F is Use, gun or no gun** (0.51.0). Without a gun in your main hand, F does whatever right-click does: open a chest
or a station, place a block, eat, draw a bow; hold F to keep using. So whoever gets used to F with a gun is not thrown
off when they put it away. Right-click still works as before. (F is free in the pack: swap to off-hand is on Y.)

## Hints and tips

Nobody should need this page to play (0.35.0).

- **Hints** come on a card ("Tip"), to one player, at the moment they are of use: how to bring the
  night on when you have stood about in daylight for half a minute, how to trade when you first walk up to a
  shopkeeper, what a gun board is, where stars are spent, that roadside things can be broken, and when a night ends.
  Each is said two or three times at most, never twice within ten minutes, and never again once you have done the
  thing (used a bed or `/nb ready`, traded, bought an upgrade). What you have been told is kept with your stars, so
  it carries over to new runs and worlds. `/nb hints` starts them over for you.
- **Tips** show while you are down, waiting for a friend to pick you up: one line above the hotbar, a new one every
  seven seconds. When a run is lost, everybody gets one on a card (alone, nobody is ever down for long).

![A tip while down](docs/tip.png)

The words are in `config/nightblock/hints.json` (`/nb reload` after editing): `hints` with an `id`, the `text`,
`on` and `times` (how often it is said), and `tips`, a plain list you can add to. When a hint is due is decided by
the mod, by its `id`: `ready`, `night`, `trade`, `gunboard`, `stars`, `props`. `hints: false` and `downTips: false`
in settings.json switch the two off.

**Sort (0.183.0).** The inventory screen (E) has a **Sort** button under the crafting arrow. It joins stacks and puts
the pack in order: guns, their ammo and attachments, grenades, other weapons, tools, emeralds, keys and keepsakes,
food and medicine, odds and ends, then blocks. The hotbar, armour and off hand are left as they are.

**Chest buttons (0.185.0).** With a chest, barrel, ender chest, chest boat or cart, or shulker box open, five small buttons sit by its name: **sort the chest** (the same order as Sort), **put your pack in** (not the hotbar), **put in only what the chest already holds**, **top up the stacks you carry** (hotbar too) from the chest, and **take everything out**. A sixth by "Inventory" sorts your pack without closing the chest. Nightblock's own chest-shaped screens (the Pack Frame, menus) don't get them.

**Bows and crossbows (0.190.0).** A bow or crossbow is as strong a second as the M4A1 (about 44 damage a second over a fight, counting reloads): it shoots no faster than before, but each arrow hits much harder and goes through monsters. A fully drawn arrow does 46, a crossbow bolt 68 (a bolt takes longer to load and shoot again), and each goes through three monsters in a line. Let go early and it is weak: damage goes with the square of the draw, so quick half-pulls do a fraction as much a second. The usual bonuses still stack on top (the weapon's level, Deadeye, the one-shot pickup on everything but bosses), a Power enchantment counts as it would on a plain arrow, and an armoured monster's plating soaks an arrow like a bullet. The Amplifier keeps a bow or crossbow level with the guns: besides the faster draw or Quick Charge, its arrows hit harder (a bow 20%, 25%, 35%; a crossbow 15%, 20%, 20%), so each level is worth about what a gun's is. An arrow is not turned away by a monster that was just hurt, as a bullet is not, but the arrows of one volley (the Sinew's fan of three) hurt each monster only once: the fan reaches more monsters, it does not triple the harm to one. The same for every bow and crossbow, on every map: the Eclipse ones, the special arrows (each works on every monster it goes through, as the Rib Cage's already did) and the bow and crossbow that stand in for guns without TaCZ (those are amplified like guns). A bow's price is unchanged. Arrows hurting a player (friendly fire) do what they always did. Measured with the dev bench, perfect aim at 10 blocks: 1000 health falls in 22.5 s to the bow and to the crossbow (44.5 a second); a night-10 Juggernaut (298 health) in 14.6 s to either, 28.8 s to the test driver's M4A1 (it fires from the hip and misses). Amplified, the bow measured 69, 90 and 113 a second, the crossbow about 63, 83 and 116 (guns: 1.5, 2 and 2.5 times). settings.json: `bowArrowDamage`, `bowDrawCurve`, `crossbowBoltDamage`, `arrowPierce` (monsters past the first), `bowAmpDamage`, `crossbowAmpDamage` - starting guesses, to tune by playing.

**Gnomlings (0.186.0).** Little forest gnomes turn up on grassy ground in the day, in twos and threes, only in the Sunken Garden (since 0.189.0; the Fairy Forest will have them too). They bounce about, follow you, giggle and wave, and now and then one leaves you a gift (berries, rarely an emerald). Hit one and it runs off squealing. About 25 seconds before nightfall they all stop and look up at the sky, then scatter, and one by one they go up in puffs of smoke. **Don't be beside one when its turn comes:** it stays with you, trembling, then turns to you with glowing red eyes for two seconds. Step away and it just puffs off. Stay, and it leaps at your face: a close-up model of its own rushes at the camera in 3D, its jaw drops on two rows of teeth and its hands come up to grab you. No harm done, and it happens to each player at most once a night. settings.json: `gnomes` (on or off), `gnomeScares` (the leap on or off), `gnomeScareChance`, `gnomeScareRange`, `gnomeWarnTicks` (time to step away), `gnomeDuskSeconds`, `gnomeMax`, `gnomeGroupMax`, `gnomeSpawnChance`, `gnomeGiftChance`. Made by tools/make_gnomlings.py (skins and the face) and tools/make_gnome_sounds.py (synthesised, but for two under the Pixabay Content License: the seven giggles, [Cartoon Laugh](https://pixabay.com/sound-effects/film-special-effects-cartoon-laugh-6457/) by JohnsonBrandEditing, and the scream in your face, [Squeaky Jumpscare](https://pixabay.com/sound-effects/horror-squeaky-jumpscare-81079/) by Sapisvr). Test with `/nb debug gnomes`, `/nb debug gnomedusk` and `/nb debug gnomescare`.

**Which version (0.184.0).** The main menu and the pause menu show the Nightblock version in the top left corner. When you join a server, your game tells the server its version: if the two differ, a red card names both versions (the News list on the map says to get the server's), and the server log notes it. (The game only refuses to join outright when the network changed, so two releases with the same network could otherwise play together without anyone noticing.)

## Supply balloons

![A supply balloon hanging beside the block](docs/balloon.png)

From night 2 on, after every night a striped balloon floats down with a crate, at the end of a road that runs off into empty
sky (0.178.0; before that, beside the block). It is on the map and the compass bar while it is there. Right-click the crate to see what it brought: three special weapons, paid for in **shards**, the currency you
keep between runs. What you buy lasts the run. Each player can buy each offer once. When night falls it floats away.

About one balloon in three also carries **full ammo** (0.178.0) for the gun in your hand, magazine and all, once for each
player, at three times what the gun's wall board asks. Settings: `balloonAmmoChance`, `balloonAmmoMult`.

Every balloon carries at least one of Nightblock's own beam weapons (TaCZ has no energy weapons, so these are made for
this mod, with their own look):

| Weapon | Shards | What it does |
|---|---|---|
| **Sparkcaster** (blue and yellow blaster) | 8 | a zap beam: 8 damage to up to three monsters in a line, 60 charges |
| **Frostbloom** (ice-flower wand) | 6 | 5 damage to one monster, and everything within 3 blocks of it is slowed to a crawl for 4 s, 40 charges |
| AA-12, AWP, M249, RPG-7, Minigun, RPK, M320, M107, M95, Golden Desert Eagle | 10 - 20 | rare TaCZ guns (only when TaCZ is installed) |

Beams only hurt monsters: never players, pets, farm animals, golems or Sentry Guns. Their charges show as a bar under the
item and fill up again with a Full Ammo drop or a pack night, like ammo; upgrade levels make them stronger like guns.
Settings: `balloonFirstNight` (0 = no balloons), `balloonEvery`, `balloonOffers`; prices are `balloonShards` in
`weapons.json` (0 = balloons never carry it). `/nb balloon` sends one now.

## Machines

![The machines: Vigor, Ironskin, Deadeye, Swift, Scavenger, Second Wind, the Amplifier and the Mystery Box, shut and open](docs/machines.png)

Perks and weapon upgrades are bought at machines that arrive with the sky islands, so they are something to build
towards. **Vigor's machine moves (0.183.0)**, the first of them: a heart beats on its sign, something red drips from its hatch, and
when you buy, the cabinet shudders, a bottle drops behind the glass into the hatch and is back on its shelf a moment
later. Its model is `tools/vending` (made in Blender, drawn with GeckoLib); the others follow if it is liked. Machines cannot be mined. Models and textures are original, made by `tools/make_machines.py`.

**How to use them:** look at a machine and the bar above your hotbar says what it does and what it costs, before you
pay anything. A gun's Amplifier level shows in its name ("Glock 17 Lv 2": green, then purple, then gold). Empty-handed, right-click it. **Holding a TaCZ gun, press F** (TaCZ's "interact" key): with a gun in
hand, right-click aims instead. Nothing opens a menu: a perk machine gives you its perk, a star stand its next level,
at once if you can pay. The gun stations (the Amplifier, the workshops, the gun boards and the Mystery Box)
work on the gun in your hand: walk up holding it, press F, and if you have the emeralds it happens at once. No menus.
If something is missing (no gun in hand, not enough emeralds, already at the top level) a line over the hotbar says so.

**Hold to buy (0.153.0).** Players kept buying by accident, so the perk vending machines, the Amplifier, the Hen House,
the Mystery Box and the wall guns (buying and refilling) want F, or right-click, **held** for about a second: a bar
fills over the hotbar, ticking as it goes, and the purchase happens when it is full. Let go early and nothing is
bought; keep holding after and nothing more is bought until you let go and press again. Short of emeralds, you are
told at once, without the hold. Menus (the Gunsmith, the Eclipse Nexus) open on a press as
before. Since 0.181.1 Star Isle's **star stands** and the three **gun workshops** want the hold too, with the ring round
what you would get as soon as you look at one (the stand's upgrade, the workshop's gun); until then one press bought. Setting: `holdToBuyTicks` (16 ticks; 0 buys on a press, as before). TaCZ's F does not repeat by itself while
held, so the client sends the use again every 4 ticks while F is held on one of these (`Hold.java`, `ClientHooks`).

**The ring (0.178.0).** Look at anything F has to be held on and a ring stands under the crosshair with a picture of what
you would get and the key itself on it. It fills while you hold and turns green when the thing is yours; a red one means
you cannot pay. It replaces the row of green bars.

The machines: **Vigor** (+4 hearts), **Swift** (move faster), **Ironskin** (take less damage), **Second Wind** (get
back up by yourself, hold up to two), **Deadeye** (more damage), **Scavenger** (more emeralds from kills), **Quickhands** (0.190.0: a
reload takes settings `quickhandsReloadTime` of its time, 0.6 at first, and a shell-by-shell one
`quickhandsShellReloadTime`, 0.45), the
**Amplifier** (weapon upgrades: 3 levels, +50% damage each, full refill) and the three
[gun workshops](#gun-workshops) (**Stockpile**, **Ember Forge**, **Tempest Coil**), and the **Dream Engine**
([wonder weapons](#wonder-weapons-the-dream-engine-0400), 0.40.0).

Which island has which machine changes from run to run: they are dealt out over the run's shop islands, perk machines
on the early ones, the workshops on the later ones, the Amplifier on the second or third. An island has one machine
at most (0.98.0, `machinesPerIsland`), so a run's planned islands bring about half of them; the rest come with the
islands after those. Chat says what an island brought when it arrives, and `/nb islands` (op) lists the whole run.

Perk prices and effects are as before (`perks` in `settings.json`); upgrade prices are `weaponTierCosts`.
Until the Amplifier arrives, weapons cannot be upgraded (`benchUpgrades: true` lets the Arsenal Bench upgrade too).

### Gun workshops

![The Tempest Coil, the Ember Forge and the Stockpile](docs/workshops.png)

Each fits the gun in your hand with one extra, once, for emeralds (it stays on that gun for the run). Hold the gun,
press F on the workshop.

| Workshop | Price | What it does to the weapon |
|---|---|---|
| **Stockpile** | 30 | 50% more spare ammo (and a full refill now) |
| **Ember Forge** | 50 | monsters it hits burn for 3 seconds, 2 damage a second. Only the monster burns: nothing catches fire, so a burning zombie cannot set you alight |
| **Tempest Coil** | 60 | every hit arcs to the nearest other monster within 5 blocks for half the damage |

They work on the beam weapons too. Prices and strengths: `stockpileCost`, `stockpileMult`, `emberCost`,
`emberSeconds`, `emberDamage`, `tempestCost`, `tempestFraction`, `tempestRange` in `settings.json`.

### Wonder weapons: the Dream Engine (0.40.0)

![The Dream Engine making a Glimmer Lance; a Dream Engine in a vault beside its chest; the Bubble Burster lifting a zombie; the Storm Singer](docs/wonders.png)

The **Dream Engine** (a plum pedestal under a golden ring with a swirling dream orb in it) turns the gun in your hand
into a **wonder weapon**, once, for 100 emeralds: hold the gun, press F on the engine. The gun becomes a different
weapon altogether - its own look, its own sounds, its own glowing shots that fly, spread and pierce differently - and
every hit does something no plain gun does. Which wonder weapon you get depends on the kind of gun you bring:

| Bring a... | You get | How it shoots | What each hit does |
|---|---|---|---|
| pistol or sniper rifle | **Glimmer Lance** (gold and plum) | single bolts of starlight, 10 a magazine, each going through up to six monsters, no drop | bursts into starlight: every other monster within 2.5 blocks takes half the hit |
| SMG or shotgun | **Bubble Burster** (sea-blue and pink) | sprays of four slow, glowing bubbles, fully automatic, 24 a magazine | the monster floats up in a bubble for 1.5 seconds and is slowed after; bosses are only slowed |
| rifle, machine gun or launcher | **Storm Singer** (violet) | fast violet bolts, fully automatic, 40 a magazine, each going through two monsters | lightning leaps on to up to three more monsters within 6 blocks, 60% of the hit each |

**Forty-two guns have a wonder weapon of their own** (three from 0.101.0, three from 0.102.0, six each from 0.103.0, 0.104.0, 0.121.0, 0.124.0, 0.127.0 and 0.134.0), whatever their board would give. Their moving parts are drawn
over the gun and follow its slide, barrels and magazine:

| Bring the... | You get | How it looks and handles | What it does |
|---|---|---|---|
| M1911 | **Last Rites** | a funeral pistol: seven candles along the slide (one goes out with each shot), a skull on the hammer, a bell under the barrel; slow, heavy single shots, 7 a magazine | the candles burn blue for the last round, and **that round fires every other shot of the magazine again**, wherever you are aiming by then, bending to a monster close to your aim. Reload early and you lose it |
| Sawn-off Shotgun | **Backblast** | two rocket nozzles, fins and a pressure gauge; the barrels glow after a shot and cool down; 2 shots | a blast that hurts everything within 7 blocks in front and **throws you backward**. Crouch to stay put. It never throws you where there is nothing to land on, and if you still miss every island you are put back |
| AK-47 | **Quartermaster** | an ammunition box with two glowing nixie tubes that count its rounds, valves, wire and an aerial; a slow, steady automatic, 30 a magazine | **every kill puts a fifth of a magazine into your other gun** (the emptiest one you carry); the tubes turn green and show that gun's rounds |
| MP5 | **Double Helix** | out of a laboratory: white enamel, two glowing strands that turn round the barrel, a specimen in a glass tube; fast, light, 40 a magazine | a **green window** on the screen: its spiralling bullets turn towards the monsters inside it, each bullet to another one, so it wears down a whole crowd. Outside the window it is an ordinary gun |
| M870 Shotgun | **Rebound** | a scrapyard crane: a big blue magnet round the muzzle, nine lamps for nine pellets; 5 shells, pumped by hand | the pellets stay where they land, and **the pump calls them back to you through whatever stands between**. Move first and they come another way. Crouch to leave them out (up to 45) and stand up to call them all. After the last shell they wait for the reload |
| SPR-15 | **Constellation** | an observatory: rings and a moon turning round the barrel, and a chart that shows your own stars; single shots, 15 a magazine | **every shot leaves a star** (up to six, for 15 seconds). Stars shot one after another within 12 blocks are joined by a line that hurts and trips monsters crossing it. Shoot the same spot again and the whole figure burns on |
| Glock 17 | **Life Insurance** | a respectable old firm: navy and cream, a wax seal, a dial on a walnut board and an umbrella at the muzzle that opens as your cover grows; single shots, 20 a magazine | **the damage you do pays into a shield** (up to 5 yellow hearts; others see an umbrella of light over you). When the shield breaks it throws back every monster within 5 blocks. It runs out after 12 seconds without a hit |
| P320 | **Ricochet Rabbit** | a white rabbit with long ears that a shot blows back, whiskers, a cotton tail and a carrot; single shots, 14 a magazine | **bullets hop off walls and floors**, up to four times, harder each time, and turn towards a monster as they do |
| CZ-75 | **Locust** | something nested in it: chitin plates, beating wings and a honeycomb; fast and light, 24 a magazine | **every third shot hatches a locust** (up to eight, each a glowing egg in the comb). They circle you for 20 seconds and go for whatever comes within 5 blocks |
| Desert Eagle | **Piledriver** | a building site: a steam hammer on chrome rods that comes down with every shot, hazard stripes, a gauge; slow, 6 a magazine, a hard kick | the monster you hit is **driven into the ones behind it**, and they into the next; into a wall hurts too. Bosses only stagger. Beside an edge it drives them off the island |
| Uzi | **Roadrunner** | a hot rod: three chrome exhausts a side that spit flames, winged wheels, a speedometer; 36 a magazine | **the faster you move, the more it fires and the harder it hits**. Firing it also makes you walk about as fast as a sprint, so keep moving and hold the trigger |
| SKS | **Echo Chamber** | a gramophone: a brass horn at the muzzle, a record on the side, tuning forks; single shots, 10 a magazine | a ghost of the rifle stays where you fired, and **every shot is fired again from there** after two seconds, and at half strength after four, through every monster in the line |
| Beretta 93R | **Trinity** | Cerberus: three hounds' heads round the muzzle with blue, violet and red eyes, chains and bronze; bursts of three, 24 a magazine | each bullet of a burst does its own thing: **the first pulls monsters together, the second chains them to the ground, the third blows up**. Land all three |
| Timeless .50 | **Timekeeper** | a clockmaker's piece in walnut and brass: a clock, turning gears, an hourglass and a pendulum; slow single shots, 8 a magazine | **time runs slowly where the bullet lands**, for 10 seconds: monsters walk at a third of their speed, leaps hang in the air, arrows crawl. Three clocks at once; shoot one again to wind it up. Bosses are slowed less |
| UMP45 | **Snowball** | a snow cannon: a fan at the muzzle, a snow globe, icicles and a striped scarf; automatic, slow snowballs you can watch, 25 a magazine | **the snowballs grow as they fly**, up to a block wide, and hit up to four times as hard from far away. Big ones splash |
| Double Barrel | **Inhale/Exhale** | bellows, a blue and a red trumpet, and a cloud that puffs up its cheeks; 2 shots | **the first barrel breathes monsters in** and holds them in front of you for a few seconds, wherever you turn; **the second blows them away**, harder into walls and off the island. With nothing held, the second is a gust. Bosses hardly move |
| M16A1 | **Spectrum** | pearl and glass: a fan of five crystals (the lit one is next), a rainbow down the side, a prism at the muzzle; automatic, 25 a magazine | red **fire**, yellow **lightning** that leaps, green **acid** (that monster takes a quarter more from everyone), blue **frost**, violet **force**, in that order. **All five on one monster within 5 seconds burst** |
| Springfield 1873 | **The Harvester** | the farm at harvest moon: a jack-o'-lantern, a crow, a scythe's blade and ears of wheat; one heavy shot | **a kill puts the round straight back** and makes the next shot stronger, up to six times (count the golden ears). A shot that does not kill withers it all |
| M4A1 | **Switchboard** | a telephone exchange: a board of lamps and coloured cords, a dial that runs back after a shot, a receiver on its cradle; automatic, 30 a magazine | **crouch and fire to put up a call box**, three at most, for a minute each. From then on your shots come out of the boxes, all of them at once, at what you aim at: round a corner, or from three sides. Where no box can see, the gun shoots as usual |
| Vector .45 | **Overclock** | copper and coolant: a fan, tubes that go from blue to white hot, a bar that shows the heat; fast, 50 a magazine | **keep firing and it runs hotter**: first pulses, then one stream that goes through everything, and from half heat on every other shot is free. Let go and it cools in about a second |
| P90 | **Centipede** | it is alive: legs that run along the gun, feelers, jaws at the muzzle; 50 a magazine | the bullets hang together in **one long centipede that goes wherever you aim** and bites everything it touches. It grows while you fire (24 joints) and shrinks when you stop |
| AA-12 | **Rainmaker** | a weather station: a vane that a shot sets spinning, a barometer, a rain glass that shows what is left, its own small cloud; 8 a magazine | weak pellets, but **a cloud gathers where you aim and rains ten bombs**, half of them on monsters. It does not hurt players or break blocks |
| Golden Deagle | **Midas Touch** | a king's own: white marble, laurels, a golden hand, a crown whose rubies count the statues; single shots, 9 a magazine | **what it kills turns to gold** and stands for 25 seconds. Any player can shoot or knife a statue: it bursts into shards and sets off the statues beside it. Bosses burst at once |
| AUG | **Metronome** | a piano: keys that play, a metronome with a swinging arm, a tuning fork at the muzzle; single shots, 24 a magazine | it ticks, twice a second, and two lines close on your crosshair. **Fire on the beat and every shot is stronger than the last** (eight in a row, up to three times the bonus), and the music fills in; from the fourth on a chord hits the monsters nearby too. Reloading on the beat counts for two. Off the beat you lose two |
| G36K | **Turncoat** | an officer's coat: blue outside, red within, epaulettes, brass buttons, a flag that turns from red to blue; automatic, 30 a magazine | **a monster worn down to 60% of its health changes sides**, four at most. It carries your flag, is healed, and fights the others for 12 seconds (the ring at its feet is its time), then falls and counts as your kill. Bosses never turn, and a turncoat never hurts you or holds up the end of the night |
| SCAR-L | **Hot Potato** | a camp oven: a potato turning behind the grate, a kitchen timer, a stovepipe round the barrel; automatic, 30 a magazine | a hit leaves **a hot potato over a monster's head. It runs into the others to be rid of it**, and every pass makes the bang bigger, up to eight times. It bursts after three to five seconds; four about at once |
| M16A4 | **Jackpot** | a one-armed bandit: three reels that turn with each burst, an arm, a row of bulbs, a coin tray; bursts of three, 30 a magazine | **every burst that hits adds more shots to the next** (cherries, bells, diamonds, sevens). At three sevens a ring of ten extra shots goes with every bullet, and hits burst into coins. A burst that misses starts again |
| QBZ-95 | **Wormhole** | a small black hole kept in a claw, stones that circle into it, five crystals that fill; automatic, 30 a magazine | **every fifth shot opens a hole beside a monster** near your aim, behind a wall or not, and for a bit over a second all your shots come out of it, each through two monsters |
| Type 81 | **Reaper's Garden** | left in a graveyard: vines, a skull for a pot with a hungry little flower in it, six buds, a scythe under the barrel; automatic, 30 a magazine | **where bullets land, plants grow that bite** whatever comes near, six at most, for 14 seconds. Shoot one to water it. What dies beside one makes it bigger |
| HK416D | **Phantom** | a night at the opera: a white mask that watches you, organ pipes, a torn cloak lined in red; automatic, 30 a magazine | its shots **go through walls** and hit half as hard again when they do. While you hold it you see the monsters behind walls as pale ghosts, and the mask's eyes light up |
| G3 | **Glassmaker** | a church window: leaded panes, a rose window whose four colours light up with each hit; single shots, 20 a magazine | **hits turn a monster to stained glass**, and after four its core shows for 9 seconds. Hit the core with any gun or knife, yours or a friend's, and it shatters; the splinters turn the monsters beside it to glass too |
| Mk 14 | **Debt Collector** | a counting house: an abacus whose beads go over, a till with a paper tape, a rubber stamp; single shots, 10 a magazine | its shots hardly hurt, they are **written on a bill over the monster's head, and the sum grows** (up to 60% more). **Reload and all of it is due at once**, stamped PAID. What a dead one still owed goes to the monsters nearest to it |
| M700 | **Marionette** | a toy theatre: red curtains, footlights, a puppet that dances for as long as others do outside; single shots with a bolt, 5 a magazine | **a hit hangs a monster on strings**: for 12 seconds it cannot leave the spot. Four at once, and **what hits one puppet jerks through all of them**. Bosses are only slowed |
| RPK | **Sentry Box** | a toy fort: a guard in a bearskin in his box, a row of brass rounds that shows how many he would get; automatic, 40 a magazine | **reload early and the rounds that were left go to a guard**, who steps out of a sentry box beside you and shoots them for you. Two boxes at most, 25 seconds each; monsters cannot walk through one |
| M320 | **Block Party** | a toy box: a little dance floor that lights up, a mirror ball, toy bricks for shells; 1 shot | fires **five toy blocks that stand as a wall and dance** for 5 seconds. Monsters cannot pass and have to hop along; then the blocks burst one after another. Three walls at once. You can walk through them |
| AWP | **Stasis** | a cold cabinet: rings round the barrel, a butterfly in a jar that stops when something is held; single shots with a bolt, 5 a magazine | **aim through the sights, and a hit holds everything within 5 blocks still** for 5 seconds (the sinking ring is the time left). Hurting one sets only that one free. Fired from the hip it is just a rifle. Bosses are slowed |
| M249 | **Bullet Garden** | a window box of flowers on the side and a watering can that tips when you reload; automatic, 75 a magazine | **bullets that miss are not lost**: each one grows into a flower where it lands (2 seconds to open, up to 80, for 45 seconds). Reload, and every flower that can see a monster within 16 blocks shoots at it. The others wait for the next reload |
| Minigun | **Kaleidoscope** | a brass kaleidoscope on top whose picture turns as you fire, rings of coloured glass round the barrels; no magazine | **keep firing and it opens up**: after 1, 2 and 3 seconds it adds 2, 4 and 6 turning streams of coloured light, mirrored round your aim. Stop, and it winds down again |
| RPG-7 | **Horde Roller** | a gumball machine on the side and a pink rocket; 1 a magazine | a ball of gum that **rolls to monsters and picks them up**, up to 12, growing with each. It bursts after 5 seconds, when it is full, or against a boss; the more it holds, the harder. It turns at edges and walls, so nothing goes over the side |
| SCAR-H | **Black Hole** | a black hole in a cage on the side, light running round it; single shots | slow dark balls that **drag monsters to the line you fired along**, hurt what they touch and close with a last pull. They never pull anything over an edge. Bosses are not moved |
| M107 | **Faultline** | a seismograph whose needle goes wild with each shot, glowing cracks in the barrel; single shots | the hit **splits the ground, and the split runs on** up to 15 blocks away from you, throwing up what stands on it, hardest at the end. It stays open for 3 seconds and slows what crosses it |
| M95 | **Exit Wound** | a little fire exit on the side whose door stands open while a way out is marked; a bolt, 5 a magazine | **crouch and fire to mark a way out** (it stays 40 seconds, with a green beam over it). The next standing shot takes you there as the bolt closes, and hurts what was round you. It only marks safe ground, and does not go if the ground has gone; changing weapons calls it off |

![Switchboard, Overclock, Centipede, Rainmaker, Midas Touch and Metronome at work](docs/wonders-d.png)

![Turncoat, Hot Potato, Jackpot, Wormhole, Reaper's Garden and Phantom at work](docs/wonders-e.png)

![Glassmaker, Debt Collector, Marionette, Sentry Box, Block Party and Stasis at work](docs/wonders-f.png)

![Bullet Garden, Kaleidoscope, Horde Roller, Black Hole, Faultline and Exit Wound at work](docs/wonders-g.png)

**The Minigun fires (0.134.0).** It draws every round from the reserve and has no magazine, and TaCZ would not fire a gun
whose magazine counted nothing, so the trigger did nothing. Miniguns that players already own work again when held.

The wonder weapon keeps the gun's Amplifier level (more damage, as before) and any workshop extras (Stockpile, Ember
Forge, Tempest Coil), and its spare ammo is refilled at its gun's board and by Full Ammo like any gun's. Attachments
it can take stay on and more can be fitted (before 0.101.0 no wonder weapon took any new one); the rest come back to your pockets. Once a wonder weapon, it cannot be changed again.

**Where to find a Dream Engine.** Every zone structure has one in its vault, beside the vault chest (`wonderEngineInVaults`),
and a card says so when a structure drifts in and again when its guardian falls. One more arrives with an island late in
the run (it is in Gilded Isle's machine list, so the deal puts it on one of the later islands). From 0.40.0 an island that
brings a gun machine (the Amplifier, a workshop, the Gunsmith or a Dream Engine) also says so in a line of its own:
"For your guns, on Painter's Isle (40 blocks north-east): Ember Forge. Hold a gun and press F on one."

How it is made: each wonder weapon is a TaCZ gun of Nightblock's own that rides inside the Nightblock jar (TaCZ reads gun
data and displays through Minecraft's data and resource packs, so nothing has to be put in the `tacz` folder). It borrows
the shape and hand movements of one of TaCZ's own guns by name (the Desert Eagle, the P90, the AUG, the M1911, the short double-barrel, the AK-47, the MP5, the M870 and the SPR-15) and nothing of
TaCZ's is copied: the skins (painted on those models' layouts), the inventory pictures, the muzzle flashes, the shot and
reload sounds and the shots' colours are all Nightblock's own, made by `tools/make_wonders.py` (sounds from sine waves
and noise, like the rest of Nightblock's). Prices and what each makes: `wonderCost` and `wonders` in `settings.json`
(each wonder's `boards` or `guns`, `effect` and its numbers: `damage`, `radius`, `fraction`, `jumps`, `seconds`). The parts drawn
over these six are made by `tools/make_wonder_parts.py`.

### The Relic Shrine (its own screen since 0.107.0)

![The Relic Shrine](docs/relic_bench.png)

The Relic Shrine, and `/nb menu` anywhere, is the same kind of screen as the Arsenal Bench: **Upgrades** (how far each is; sold at
Star Isle's stands, or here while there are none), **First gun** (unlock one with stars, and choose what you start with),
**Spares** (another of any workbench the block has given this run, and a pistol for whoever has no gun left) and your **Record**.

**First guns are handguns (0.110.0)**, so a run still starts small: M1911 10 stars, P320 15, Desert Eagle 20, CZ-75 Auto 25,
Springfield 1873 30, Beretta 93R 35, Timeless .50 40 (each gun's `shardCost` in weapons.json). The bigger guns that
were sold here before (MP5, M870, AK-47, AA-12, M249, Minigun) come off the list of whoever had bought one, and their
stars come back, with a line in chat saying so.

### Star Isle (permanent upgrades)

![Star Isle and its star stands](docs/star_isle.png)

Star Isle drifts in after night 5 (`afterNight` in `islands.json`; until 0.97.0 it was there from the start): seven star stands, one for each permanent
upgrade (Fortune, Vitality, Second Wind, Head Start, Provisions, Armorer, Lucky). Right-click a stand to buy its next
level with stars (shards). Prices and levels are as before (`metaUpgrades` in `settings.json`). `/nb menu` still shows
your levels, and still has the starting weapon, Ready for Nightfall, stats and the host's pages; it
sells the upgrades as well until Star Isle has come (so a short run can still spend its stars), when there are no sky
islands, or with `menuUpgrades: true`.

**The Mystery Box** turns up after night 5 (`boxAfterNight`). 100 emeralds a go (`mysteryCrateCost`; 15 before 0.111.0): the lid opens and guns
scroll above it, slowing down until it stops on yours. Press O on the box again to take it: it swaps with the gun in
your hand (empty-handed, it goes into your pockets). The gun traded is the one you held when you paid (0.37.0): switching
to an empty slot before taking it still swaps that gun away, and if it is no longer in your pockets the box asks for it
back. Only the player who paid can take it, and if they do not within 20 seconds (`boxTakeSeconds`) the box keeps it.
Aiming at the floating gun works as well as aiming at the box (0.109.0): an unseen box round the gun takes the F
or the right-click.

**No more shimmering machines (0.109.0).** The machines' textures (perk machines, relics, workshops, gun boards, the
Amplifier, the Dream Engine, the Mystery Box and the Ammo Cache) give every face a border that repeats its own edge,
so seen from afar their seams no longer flicker with the colours next to them; the open box's glowing inside no longer
fights with its top. Made by `tools/make_machines.py`; the prop scripts built on it (props, Garden, Foundry, booths...) get the
same borders the next time they are run, which has not been done yet.

**Emerald blocks count (0.37.0).** The counter in the corner, the shops, the machines and the box all count an emerald
block as nine emeralds. Pay with one and the change comes back as emeralds.

**Bookshelves (0.37.0)** drop as themselves when mined, with or without Silk Touch (and since 0.64.1 a book as well, for the enchanting table), and Mourner's Rest in the Cemetery
sells four for 10 emeralds.

The box is a trade-up on average. It rolls against the gun in your hand: 60% a better weapon (a higher tier), 30% one
of the same tier, 10% a worse one (`boxUpChance`, `boxSameChance`, `boxDownChance`), and never the same gun back. With
a top-tier gun nothing is better, so that 60% goes to the same tier. A gun's Amplifier level comes with it in the swap
(`boxKeepsLevel`); workshop extras stay on the old gun. Over 100,000 rolls each (`/nb debug boxodds` in a dev build):

| Gun in hand | Average tier back | Better | Same tier | Worse |
|---|---|---|---|---|
| none | 2.5 | 100% | | |
| tier 1 (Glock 17) | 2.1 | 66% | 33% | |
| tier 2 (MP5, SKS…) | 2.6 | 60% | 30% | 10% |
| tier 3 (AK-47, P90…) | 3.5 | 60% | 30% | 10% |
| tier 4 (AWP, M249…) | 3.8 | | 90% | 10% | Then the lid closes, and the box may move on (35%, `boxMoveChance`) to
another island or back home (somewhere built beside the block). If nobody uses it all day, it moves at dusk. Chat
says where it went. With nowhere else to go it stays put.

![The Mystery Box has stopped on an SKS](docs/box_roll.png)

Choices (in `settings.json` and `islands.json`):
- `machinePlacement`: `"islands"` (default) builds the machines on the island that brings them. `"items"` drops them
  on the home block instead, for players to place where they like (placed machines cannot be picked up again).
  Worlds without sky islands always get them as items, after the same nights.
- Which machines exist and how many each island gets: `machines` in `islands.json` (block ids such as
  `nightblock:perk_vigor`). With `shuffleIslands: false` each island brings exactly the ones its entry lists.
- `mysteryBox: false` turns the box off.

### Gear (0.140.0, held in hand since 0.141.0)

![The Gear Stand and its first three tools](docs/gear.png)

Everyone can wear **one** tool for getting about. It has a slot of its own beside the hotbar. **X** (under Options > Controls >
Nightblock) takes it in hand like any other item: a click of either button uses it, and the mouse wheel, a number key or X again
puts it away - the wheel goes back to the slot you came from. While you hold it your gun is put away. F or right-click at a
post, a shop or a chest still does what it always does. Everyone can see the tool in your hands, or on your back. It is bought at a **Gear Stand**: the first one stands on
the second island of the run, another further on. Press F at it to turn through all seven things it sells; each costs 25 emeralds and takes the
place of what you wore. At night you keep what you have on (with nothing on, you can still buy one). If the Coil eats you, it
is gone. None of them does any damage, and none grows stronger.

- **Zipline Launcher** - stand on the ground, aim at another island up to 48 blocks away and a line goes up between two posts.
  Aim at the side of an island and the post still goes on top. Anyone can ride it both ways: F at a post, jump or sneak to let
  go. Scroll back to your gun to shoot on the way. Each player can have two lines; a third takes down the oldest. At night monsters close to a post
  pull at it until the line snaps (posts mend by day). Dig a post out to take a line down.
- **Grapple** - pulls you to whatever it bites within 12 blocks (32 before 0.155.0) and up over the edge, also in the middle of a fall (X, then click). Jump or
  sneak lets go early. 5 seconds between shots (8 before 0.180.0).
- **Foam Gun** (0.181.1; the Platform Launcher before) - sprays a pale foam that swells and sets into soft blocks. Aimed
  low it lays a five by five floor where it lands, level with the ground it hits, so it reaches out over a drop (never
  higher than the block under your feet, and never where somebody stands); aimed higher, it puts up a wall five wide and
  three high at the first thing in the way, or 12 blocks off, standing on the ground under it if there is any. Foam has
  no timer: it stays until monsters claw through it (it is as soft as moss) or someone digs it out, and digging gives
  nothing back. Soft blocks you carry feed it, 4 to a shot (dirt, gravel, sand, clay, snow: anything a shovel digs), and
  the gear icon shows how many shots they make; with none it has three in a row, one back every 14 seconds. Settings:
  `foamFloorSize` (5), `foamWallWidth` (5), `foamWallHeight` (3), `foamWallRange` (12), `foamWallPitch` (25 degrees
  down: more is a floor), `foamSoftPerShot` (4), `foamSoftCooldown` (12 ticks).
- **Flare Gun** (0.161.0) - the flare sticks where it lands, in the ground or in a monster, and burns there for 15 seconds (8 in a
  monster); shot into the sky it comes down slowly. While it burns, the night's next monsters arrive around it instead of anywhere
  (never nearer to anyone than usual, and only if it lies within about 32 blocks of the player they are sent to), and monsters near it are seen through walls: put one in front of your
  guns. It is also the sure way to hurt the Lamplighter. Two in a row; one comes back every 25 seconds.

**Gear that is only worn (0.164.0).** Three things for the same slot, for players who would rather not carry a tool. They work by
themselves, and everyone can see them on you.

![Heavy Boots, Pack Frame and Mourner's Bell](docs/worn.png)

- **Heavy Boots** - no blow, slam, blast or crowd moves you, so nothing throws you off an edge. Everything still hurts as much. (Things that
  carry you off on purpose, such as a Pallbearer's or a guardian's grip, still do.)
- **Pack Frame** - a small coffin with 18 more slots for supplies and blocks. X opens it. When your pockets are full, what you walk
  over goes into it. It takes no guns, ammo or emeralds. Take it off at the stand and everything in it comes back to you; if the
  Coil eats you, it is gone with the rest.
- **Mourner's Bell** - tolls when a monster comes up behind you within 10 blocks, from the side it comes from, and a mark low on the
  screen shows which side. Once for each monster, until you have seen it in front of you or 8 seconds have gone by.
- **Miser's Purse** (0.178.0) - 15 emeralds. Swallows every emerald in your pockets, and everything that costs emeralds takes
  from it first. X takes 10 out, to hand over or to feed a Sentry; emeralds in your hand stay there. Taking it off gives them
  all back. Setting: `purseCost`.


Settings: `gear` (off: no stands), `gearStands`, `gearStandRepeatChance`, `ziplineCost`, `grappleCost`, `padsCost`, `ziplines`,
`zipRange`, `zipCooldown`, `zipSpeed`, `zipPostHealth`, `grappleRange`, `grappleCooldown`, `grappleSpeed`, `padRange`,
`padSize`, `padCharges`, `padRecharge`, `padLife`, `flareCost`, `flareCharges`, `flareRecharge`, `flareBurn`, `flareStuckTicks`,
`flareRadius`, `flareArrivals`, `bootsCost`, `frameCost`, `bellCost`, `frameSlots` (9 to 54), `bellRange`. Models: `tools/make_gear.py`. Sounds: `tools/make_gear_sounds.py` and `tools/make_worn_sounds.py`, made from the
recordings listed in `tools/wonder_sources/sources.csv`. Everyone needs 0.141.0 (it will not join a 0.140.0 game).

### The Pallbearer (0.143.0)

![A Pallbearer with three on its hooks](docs/pallbearer.png)

A base up in the sky is no longer out of reach. From night 8 (`carrierFromNight`), a player who stays 20 seconds
(`carrierPerchSeconds`) on something they built that nothing can walk to is sent a **Pallbearer**: a big, slow flyer with a
coffin lid for a back and two or three of the night's ordinary monsters on its hooks. Its horn sounds as it sets out, some 45
blocks off.

- **What counts as out of reach:** a platform, roof or tower top, mostly built by players, with the void or a drop of seven
  blocks or more from the player's feet nearly all round. The lower floors of a house on the ground never do, and neither
  does a platform joined to an island by a bridge or steps, nor one so small that there is no spot 4 blocks
  (`carrierClear`) from every player.
- **Where it lands:** under the open sky only, never inside a room, never by a Hallow Lamp, and on one of the spots farthest
  from the players. Smoke blows out over the spot while it comes down.
- **Shoot it down first:** what it carries falls with it. Over the void that is the end of them all, and whoever shot it gets
  the kills. Sentry Guns shoot at it and at its passengers. After one load it flies off.
- **How many:** one at a time, two from night 14 (`carrierMax`; 0 turns them off), and one every 50 seconds at most. It and
  its passengers are part of the night's count, not extra.

Its model and sounds are ours (`tools/make_pallbearer.py`, `tools/make_pallbearer_sounds.py`). Everyone needs 0.143.0.

### Prestige (0.142.0)

![Hats, capes, trails and glows, and the page at the Relic Shrine](docs/prestige.png)

Every star a player earns (for nights, structures and won runs) also counts towards their next **prestige**. At 100 of them
(`prestigeStars`; 0 turns it off) a card says so, and on the **Prestige** page of the Relic Shrine, or of `/nb menu`, they
choose one thing to wear for good. **The stars stay, and so does everything bought with them:** only the count goes down by
100. Stars that were already spent count too, and a profile from before 0.142.0 starts with what it had earned by then, up to
one prestige.

| Slot | To choose from |
|---|---|
| Hat | Broody Hen, Candle Crown, Bat Ears, Little Moon |
| Hat, over the face (0.188.0) | Sack Mask, Porcelain Face, Deer Skull, Rusted Gas Mask, Crown of Nails, Bandage Wrap |
| Hat, for soldiers and survivors (0.188.0) | Steel Helmet, Beret, Night-Vision Mount, Hockey Mask, Face Bandana, Bloodied Ball Cap |
| Cape | Night Sky Cape, Ember Cape, Moth Wings (they flap) |
| Footsteps | Stardust, Petals, Little Tunes, Sparks |
| Weapon glow | Ghostlight, Emberlight, Starlight: a light around whatever is in hand, gone while you aim |
| Outfit (0.184.0) | Gravekeeper's Coat, Stargazer Robe, Pumpkin Knight, Little Werewolf, Little Dragon, Skeleton Pajamas, Moth Fairy, Night Knight |
| Outfit, horror (0.188.0, rated T and M) | Butcher's Apron, The Hanged, The Drowned, The Flayed, The Cult Robe, The Sack Scarecrow |
| Outfit, military (0.188.0, no real insignia) | Trench Coat Rifleman, Night Raider, Sapper, Field Medic, Mountain Ranger, Paratrooper, Tank Crewman, Officer in Black |
| Outfit, zombie survival (0.188.0) | Riot Scavenger, Hazmat Survivor, Bitten, Garbage Plate, The Last Paramedic, Mall Cop, Prepper, Walking Dead |
| Outfit, horror heroes (0.188.0) | The Final Girl, The Warrant Officer, The Chainsaw Hand, The Paranormal Investigator, The Monster Hunter, The Small-Town Sheriff, The Priest, The Lighthouse Keeper |

One of each slot can be worn at a time, changed on the same page as often as you like, in this run and all later ones. Everyone
sees it; it helps nobody in a fight. A name floats above the hat, hats sit on top of helmets, and an elytra hides a cape. `looks` =
false on a player's own computer draws none of them there. The models are ours (`tools/make_looks.py`). Everyone needs 0.142.0.

![Gravekeeper's Coat, Stargazer Robe, Pumpkin Knight, Little Werewolf](docs/outfits.png)

![Little Dragon, Skeleton Pajamas, Moth Fairy from both sides, Night Knight](docs/outfits2.png)

**The outfit batch (0.188.0)** adds 30 outfits and 12 hats, each for one prestige like the rest, and reworks five of the first
eight: the Gravekeeper wears a wide hat, the Stargazer a tall pointed one and its stars twinkle, the Pumpkin Knight's whole
head is a pumpkin with the candle lit behind the carved face, the Little Werewolf is all fur with a wolf's head for a hood and
long claws, and the Moth Fairy has a dress of gauze. The horror ones are meant for a horror game: blood, rope and rot, rated T
and M. The Drowned drip as they go. The homages are nods to the kinds of hero horror stories have, never a real character's
name, face, logo or costume, and the military ones carry no real army's badge. Big things held or worn on an arm (the
chainsaw, the knife, the bin lid) are not drawn on your own arms in first person, where they would hide the gun. Masks are hats
and take the place of a hood. Made by `tools/make_outfits_horror.py`, `_military.py`, `_survival.py` and `_homage.py`, with
the parts they share in `tools/outfit_kit.py`. Everyone needs 0.188.0 (network 62).

![The first eight, reworked](docs/outfits_fixed.png)

![Horror outfits and hats](docs/outfits_horror.png)

![Military outfits](docs/outfits_military.png)

![Zombie-survival outfits and hats](docs/outfits_survival.png)

![Horror heroes](docs/outfits_heroes.png)

**More than paint.** Every outfit keeps doing one small thing of its own: the Butcher's cleaver drips, the Hazmat mask
hisses and fogs, the Hanged's rope creaks when you stand still, flies find the Walking Dead, the Keeper's lantern smokes.
Each one also reacts to a moment or two of the night: nightfall, a boss or a pack coming out, a kill close by, a long fall, or
running low on health. Eyes catch in the dark, the Scarecrow's grin smoulders, the mall cop's flashlight comes on, the
Bitten's veins light green, the riot visor cracks further, the werewolf howls. And sixteen outfits have a hat that
finishes them (the menu says which): the Hazmat hood taped round the gas mask, a hose from the mask to the rifleman's
bag, straw under the scarecrow's sack, blood run down from a crown of nails. None of it helps in a fight or tells you
anything you couldn't see for yourself, and the sounds are quiet. It all happens on each player's own computer
(`OutfitLife.java`); the pieces are in `tools/outfit_extras.py`.

![Outfits answering nightfall, and outfits with their own hats](docs/outfits_life.png)

**Outfit wear** (off unless you turn it on, on the Relic Shrine's Prestige page, top row). With it on, your outfit takes
the night with you: blood spatters it when you are hurt or kill close by, grime climbs from the boots and burns come as
the hours go on, in three stages from a few spots to filthy. The face and anything lit always stay clean, and it is
all gone at dawn. It is your own choice and everyone sees it; `"outfitWear": false` in settings.json shows every outfit
clean on that computer, whoever turned it on. Only how it looks. The worn paints are made from each outfit's own by
`tools/outfit_wear.py`.

![Outfit wear: early, mid and late in the night](docs/outfits_wear.png)

**Outfits (0.184.0)** go over the player's own skin, and wherever there is no cloth the skin shows: the face always, the hands
or the hair or the shirt with most. The Little Werewolf swaps the legs for a wolf's, in the player's own trousers. Wide and
slim (3-pixel) arms each get sleeves that fit, by themselves: there is one jar for both. You see your own sleeves too, on an
empty hand, the knife and a gun. Coat tails follow the legs, the lantern swings, tails wag and wings beat, faster when you run or jump. Armor under an
outfit protects as ever but is not drawn; take the outfit off to show it. A hat takes the place of a hood, a helm, ears
or feelers (the Little Moon floats, so only the pumpkin gives way to it), and a cape or an elytra that of a tail, wings or the knight's half-cape. Made by `tools/make_outfits.py`: a new outfit is a list of boxes and paint there and a line in `Looks`.

### The Ammo Cache (0.107.0)

![The Ammo Cache, open at night](docs/ammo_cache.png)

An army crate that wanders like the Mystery Box. At **every nightfall** it turns up on another island and its lid opens: until
dawn each player can fill **every gun they carry**, once a night, for nothing. By day it is shut. A card says where it is, and it
is on the map. It comes from the second night on (`ammoCacheAfterNight`); `ammoCache: false` turns it off. If your guns are full
already, it does not use up your turn.

### Grenades (0.99.0)

![A Disco Hen dancing with zombies round her](docs/disco_hen.png)

Throw them with a right-click, or with **B** (0.183.0; Options > Controls > Nightblock to change it) from anywhere in the
hotbar or pack, with a gun still in your hand. Hold B to aim: a dashed line shows where it will fly and bounce, and a ring
where it will go off and how far it reaches (orange for a frag, pink for a hen, pale gold for an Eclipse grenade); let go
to throw. B throws what is in your hand if that is a grenade, otherwise the first one in your pack. They never hurt players, pets or blocks, and the gun in your pocket adds nothing to them.

- **Frag Grenade** - two for 8 emeralds at the Arsenal Bench. It bounces, and goes off two seconds after the throw: 18
  damage and 1.5 more for each night survived, half that at the edge of its 5 blocks, and half again behind a wall.
- **Disco Hen** - a wind-up tin hen in dark glasses and a party hat. She dances where she lands, and for eight seconds every
  monster within 24 blocks leaves the players alone and goes to look. Then she goes off, harder than a frag (28 damage and
  1.5 a night, 6 blocks). Bosses are not fooled. She comes from the **Hen Houses**: two of the run's later planned islands have one, and
  so has about every third island that comes back after that. One hen costs 15 emeralds and there is no limit (0.105.0), but
  each one you buy makes *that* Hen House a tenth dearer *for you*: 15, 17, 18, 20... The Mystery Box also
  comes up with three hens now and then (8%); they do not cost you the gun in your hand.

The settings are `fragDamage`, `fragDamagePerNight`, `fragRadius`, `henHouse`, `henHouses`, `henHouseRepeatChance`, `henCost`, `henCostGrowth`, `henCount`, `boxHenCount`, `henSeconds`, `henRadius`,
`henDamage`, `henBlastRadius` and `boxHenChance` in `settings.json`; the frag's price is in `shop.json`.

### Gun boards

![A gun board on Orchard Isle: "M1911 10 emeralds"](docs/gun_board.png)

Guns are bought "off the wall": chalk boards on the islands' rims, each showing the outline of its kind of gun, with
the gun's name floating above and its price in emeralds under that, in green. Point your crosshair at a board and the line over the
hotbar tells you what the gun is like (0.179.0). Press F on a board (or right-click it) to buy that gun. Use it again while you carry
it to refill its ammo (4 emeralds per weapon tier, `ammoRefillCost`). Everyone starts each run with their starting
weapon, and the first shop, with its boards, stands beside the block from the start.

**The starting pistol's board (0.99.0).** The first shop always has a board for the starting pistol, besides the ones it
is dealt: 8 emeralds for the pistol, 4 for a refill. Someone who starts with another gun, unlocked with stars, refills that
gun at the same board (4 emeralds per tier).

**At eye height** (0.51.0): a board stands on a pair of posts, so the gun outline is level with your eyes; where an
island has a wall at eye height on its rim, the board hangs flat on the wall instead. Which spots round the rim the
boards take changes from run to run, as well as which guns are on them. A board placed by hand against the side of a
block hangs on it; placed on the ground it stands.

![A gun board on its posts, and one hung on a wall](docs/gun_boards_eye_height.png)

Each shop island has two boards (Gilded Isle three). Which guns hang on them changes from run to run, but cheap guns
always come first and the dear ones last: the first island has a pistol-class gun and something light (M1911 10,
Uzi 20, MP5 30), the middle ones the M870 (35), SKS (30), Vector (60) or AK-47 (70), the last ones the M4A1 (70),
P90 (80), AWP (90) or M249 (120). Not every gun is on a wall in every run.

Which guns can turn up: every weapon id in any island's `guns` in `islands.json` (the number an island lists is the
number of boards it gets; `shuffleIslands: false` gives each island exactly its own list). Prices: `buyCost` in `weapons.json`; the board's outline: `board`
(pistol, smg, shotgun, rifle, sniper, heavy, launcher). The Arsenal Bench no longer sells guns
(`benchSellsGuns: true` brings that back; worlds without sky islands keep it). The rarest guns (Minigun, RPG-7, AA-12)
stay in balloons, chests and the Mystery Box.

**Every TaCZ gun (0.37.0).** All of TaCZ's built-in guns are in now. Besides the first sixteen: the P320, CZ-75 Auto,
Beretta 93R, Timeless .50 and a Golden Desert Eagle (box only); the UMP45; a sawn-off and a double-barrel shotgun; the
M16A1, M16A4, SPR-15, AUG, G36K, SCAR-L, SCAR-H, QBZ-95, Type 81, HK416D, G3 and Mk 14; the RPK; the M700, Springfield
1873, M107 and M95 (box and balloons only); and the **M320 grenade launcher**. Any island's gun boards may be dealt
them (`anyBoard` in `weapons.json`), so each run's walls differ more. TaCZ has no flamethrower and no thrown grenades (Nightblock has [its own](#grenades-0990)).

Older worlds: the Perk Shrine and Mystery Crate still work where they stand, but new runs no longer find them in the
phase chests. Islands that arrived before 0.10.0 / 0.11.0 get their machines / gun boards the next morning.

## Sky islands

![Orchard Isle, seen from the home block on day 2](docs/islands.png)

After some nights an island drifts in, with its name floating over it. Getting there means building out to it
(reach-around placement and the bench's dirt help); a few stepping stones on the way give a bridge something to aim at.
Where islands turn up is [the map](#the-map-roads-rooms-and-gates) below.

![Painter's Isle, with Smithy Crag, Crystal Garden and Brewer's Perch behind it](docs/island_variety.png)

**No two runs get the same islands.** There are thirteen designs and a run gets six of them (four shops and two that
are something else), in a different order, with different guns and machines on them (see [Machines](#machines) and
[Gun boards](#gun-boards)). The first is always a shop with guns and a **Moon Amulet** for sale, and stands beside
the block from the start (0.98.0, `startShop`); the others arrive after nights 2, 3, 4, 6 and 8 (the first piece of road
comes after night 1). Each has at most **one machine** on it (`machinesPerIsland`). Each has its
own outline (rugged, long, crescent, two lobes, terraces), its own ground and its own decoration, and the outline is
different every time. Star Isle comes after night 5.

### The arsenal (0.98.0)

![The arsenal: the guns you carry, and the traps](docs/arsenal.png)

Right-click the Arsenal Bench. Down the left are the pages: **My guns**, **Helpers**, **Traps**, **Building**, **Supplies**
(and **Buy guns** with `benchSellsGuns`). In the middle is what is on the page: a green price you can pay, a red one you
cannot, grey for what comes on a later night. On the right is the one you picked, large, with what it does and one button.
For a gun that is its level, its extras, its spare ammo, where more ammo comes from and where the Amplifier is; selling
asks a second time. A double click buys; the arrow keys, Tab and Enter work too.

A page is worked out from the item. To put something elsewhere, give its entry in `shop.json` a `category`: `helpers`,
`traps`, `building` or `supplies`.

### The test map: everything on a grid (0.97.0)

![The test map](docs/test-map.png)

`/nb testmap` (op) takes you, in creative and flying, to a place 8000 blocks north of where the world began, where
everything the game can put in the sky stands side by side with its name in front of it. A band for each zone, the Old
Road's first (southernmost): its props, its islands, its roads (straight, bend, fork, crossroads, stairs, gate), its
structures and their grounds, its destinations with each burnt or ruined alternate next to the standing one. Behind the
zones: furniture, machines, gun boards, the barricade with 6, 3 and 0 planks, and the building blocks.

| Command | What it does |
|---|---|
| `/nb testmap` | goes there. The first time builds it all (some 250 pieces, a few seconds); after that only what is new or has changed |
| `/nb testmap go <name>` | in front of one piece. Tab completes the names |
| `/nb testmap open [name]` | opens an island or a destination (or an alternate) in its workshop: that name, or the nearest. Right-clicking the sign in front of it does the same. `/nb island leave` or `/nb destination leave` comes back to the map, and what you saved is rebuilt there |
| `/nb testmap rebuild [name]` | builds one piece again, or all of them |
| `/nb testmap leave` | back where you came from (after a restart: to the block) |
| `/nb testmap clear` | takes the whole map away |

- Only islands and destinations can be edited: structures, roads and props are made by the mod's code, so they are there to
  look at. **What you change on the map itself is not kept**; only a workshop saves.
- Nothing on it is part of the run: no machine, shop or vault there counts, and the run's map does not show it. But the run
  goes on while you are away, nights included.
- A destination's shop, machine or gun wall is rolled each time one arrives, so none stands here. Its workshop labels where
  they go.
- Islands are shown as one run would grow them; each run grows them a little differently, until they are saved.
- It needs a Nightblock void world.

### The island workshop: build an island by hand

Every island is grown from a recipe (its entry in `islands.json`, or in a zone's `rooms` in `zones.json`). The
workshop lets you take one and finish it by hand, or build one from nothing, or bring one in from a file. Ops only.

| Command | What it does |
|---|---|
| `/nb island edit <name>` | sets that island down in the workshop - a spot 4000 blocks north of where the world began, always the same one - and takes you there in creative, flying. Tab completes the names |
| `/nb island new <name>` | a new island: a bare patch of grass to start from, added to `islands.json` in the same draw as the others (no stall, nothing for sale: add those in the file) |
| `/nb island save` | keeps what stands between the four glass posts as `config/nightblock/islands/<name>.nbt`. From the next run on, that island arrives exactly as built |
| `/nb island import <file>` | sets a structure file from `config/nightblock/islands/` down in the workshop, in place of what is there. Nothing is saved until you save |
| `/nb island revert <name>` | forget the saved build: the island is grown from its recipe again (the file stays) |
| `/nb island leave` | back to where you were, in the game mode you had |

![Star Isle in the workshop](docs/workshop.png)

How it fits together:

- **The middle.** The block under the stall is the island's middle: level with the lanterns in the glass posts. It
  has to be solid. Everything is measured from it, and it is what the bridge-builders aim for.
- **The game's own things are not saved.** The stall's counter, machines, gun boards, the Mystery Box and the chest
  are put on fresh every run (so machines and guns can be dealt out differently each time). The workshop shows them
  where they will stand: machines and boards go two or three blocks out from the middle, on flat ground with air
  above. Build over one of those places and that machine takes the next free one. Saving tells you if none found room.
- **Everything else is yours**: the land, its underside, trees, props, lights, water. After saving, the workshop
  empties itself and puts the island back from the file, so what you are looking at is what will arrive.
- **Size.** 27 by 27 at most, 16 down and 20 up from the middle. Wider than 21 and it will crowd the roads beside it.
- **Files** are the game's own structure format. One saved with a structure block (it lands in
  `<world>/generated/minecraft/structures/`) can be copied into `config/nightblock/islands/` and imported; so can one
  from an outside editor that writes `.nbt` structures. Saving over a file keeps the old one as `<name>.before.nbt`.
  To share a hand-built island, send the `.nbt` and its entry from `islands.json` (`"template"` and `"templateAnchor"`
  are the two lines the workshop adds).
- A saved island ignores its recipe's `shape`, blocks, `tree` and `decor`; its shop, guns, machines, chest, guards
  and animals work as before. Islands already out in the current run do not change: `/nb newrun` to see it arrive.
- It is on the server (or the host), so on a dedicated server the files live in the server's config folder.
- **It turns to face the road (0.73.0).** In the workshop the stall faces south, towards you as you arrive. A saved
  island is turned as it comes so that its south side faces the road it hangs off (or home); its machines' and boards'
  places and its chest turn with it. So build the welcoming side to the south.

### A quiet chat (0.93.0)

![Cards for news, a countdown for danger, and an empty chat](docs/quiet-chat.png)

The chat box is for people talking, and for the answers to typed commands. What the game has to say goes elsewhere:

- **Cards** at the right of the screen, each with a picture, a title and a few words: new places, the Mystery Box, a key,
  a boss, who joined. Three at a time; the rest wait, and urgent ones go first. The same thing twice is one card with a
  count. They wait while you are in a menu.
- **At the top, for as long as it lasts**: what the Coil is about to swallow, with the time left ("GET OFF!", flashing,
  if you are standing on it), and every friend who is down.
- **A line over the hotbar**: the answer to what you just did ("That costs 5 emeralds"). In a shop's window it stands over
  the window.
- **The News button on the map** (M) keeps the last 60, in full, until you leave the world. Other people's advancements
  are only there.

`newsInChat` in settings.json puts it all back in the chat box.

### The map screen (0.92.0)

![The map: two zones, new places in gold, a piece of road the Coil has marked](docs/map-screen.png)

**M** opens it (Options > Controls > Nightblock to change the key); M, E or Esc closes it. Nobody has to carry or fill in
anything: every piece is on it from the moment it drifts in. North is at the top. The game goes on while you look.

- **Colours** are the zones, named in the corner. Roads are darker, places lighter.
- **Pictures** say what a place has: an emerald is a shop, a crossbow guns, a red machine a machine, a star the star
  stands, a zombie's head a nest not cleared yet, a hook a vault not cleared yet, a chest the Mystery Box. Point at a
  place for its story, its machines, and its guns with their prices.
- **Gold and "NEW"**: nobody on the team has set foot there yet.
- **Red with a clock**: the Coil has marked it, and that is the time left. A line at the top says so too, and warns you
  if you are standing on it.
- **An iron door** is a locked gate, with the zone behind it.
- You are the blue marker: the one long, white-tipped point is the way you face, and a beam of light spreads out ahead of it (0.105.0). The others are their faces, wherever they are, with a red edge when down.
- **Click a place** (0.107.0) and a panel opens at the right with everything it has: guns, machines, the shop's goods, with
  prices. What you pick turns on a stand in 3D; drag it to turn it yourself. The **X** closes the panel, until the next click.
- **Click a picture in the legend** and the map glides to the nearest of that sort; click it again for the next one along.
- **The box over the legend finds weapons** by name (and machines and goods): click one, or press Enter for the first. It finds
  what stands on an island now, not what may still come.
- Drag to move it, the wheel zooms, "Find me" goes back to you. When the run has more than one storey, the arrows (or
  Page Up and Page Down) change which one is bright.

- **News** (0.93.0) lists everything the cards have said since you joined, newest first and in full. The wheel scrolls it.
  Since 0.183.0 the cards at the top right are only a picture of what sort of news it is and a title (a pin for a new
  place, a skull for danger, a bell for a guardian, two figures for the team, a chest for loot, a star for a reward, a book
  for a tip...); the full words are here. News about somewhere (a place drifting in, a balloon, the Mystery Box moving, a
  player down) says "Click to mark it on the map": click it and the map goes there and puts your mark on it; click again
  to take the mark off. Its card's **[M]** corner is yellow.

![The map with a place's panel open](docs/map_panel.png)

A run from before the grid has no map; its cards give directions instead. In a run begun before 0.92.0 everything already there counts
as visited, and the machines of its islands are not listed.

### The map: roads, rooms and gates

![A run after four nights: the home block, pieces of old road, islands hanging off their ends](docs/grid.png)

The space around the home block is cut into cells, like the rooms of a dungeon, and everything that drifts in takes a
cell next to something that is already there:

- **Pieces of old road** - a straight, a bend, a fork, a crossroads, or a stairway up or down a level. They are the
  corridors. The first one comes after night 1: a fork with one arm reaching towards home, one pointing off into the
  void, and one ending at a gate.
- **Islands** are the rooms. Each hangs off the end of a road (the first shop off the home block itself). When there is no
  road end to spare, a junction arrives together with the island.
- On nights with no island, another piece of road arrives by itself.

**Nothing touches.** There are 8 blocks of nothing between every piece and the next (`gridGap`), so every new arrival
is a bridge to build - blocks from the home block are what the map costs. A card says what came,
[the map](#the-map-screen-0920) (M) shows where, and junctions carry a lantern you can see at night.

**Not a chequerboard.** Roads do not run ruler-straight from the middle of a cell to its edge: each zone has its own
way of winding (below), the place where a piece's arms meet sits off-centre, and only the ends are where you expect
them, so bridges still line up. And some things are bigger than a cell:

- **Long roads** - about one straight or bend in three arrives as two or three cells in one piece, in a row or round
  a corner, with no gap inside it ("A long stretch of old road, with a bend in it").
- **Grounds** - structures have one or two more cells behind or beside them, joined on by a neck of land: see
  [zones](#zones-structures-keys-and-what-lies-behind-the-gates).
- **Big islands** - a few islands (Meadow Isle, Miner's Tooth, Gravedigger's Yard, The Mire, The Ore Tip) have an
  outlying lobe in the next cell: more of the same ground and ore, across an isthmus.

![Long roads, grounds and big islands from above](docs/shapes.png)

New pieces prefer cells near home, so the map grows as a cluster with the odd long arm. The generator always keeps a
road end pointing at a free cell, and when a level is crowded a stairway takes the road over or under what is in the
way, so the map cannot wall itself in.

![The gates: the Cemetery's, the Sunken Garden's, the Foundry's, and the Cemetery's swinging open](docs/zone_gates.png)

**Gates.** Some roads end at a gate with a name over it: *The Cemetery - Locked, it needs a key*. Each zone has its own
(0.100.0): wrought iron under a skull for the Cemetery, green copper under a flowering bough for the Sunken Garden, riveted
steel with a hand wheel for the Foundry, and a plain one for a zone you add. Use a key and the lock drops and the gate swings open.
Gates of blocks from before are replaced when the world loads. A
locked gate cannot be dug out or clawed down, and the cell behind it stays empty. What opens it is
[a key](#zones-structures-keys-and-what-lies-behind-the-gates).

Monsters do not claw the roads themselves, but anything you build on one is fair game. They do not appear on a road
nobody is near.

| `settings.json` | Default | |
|---|---|---|
| `islandLayout` | `"grid"` | `"drift"` gives the layout from before 0.21.0: each island at its own distance and direction, no roads or gates. Read when a run begins; a run keeps the layout it started with |
| `gridCell` | 28 | size of a cell in blocks |
| `gridGap` | 8 | blocks of nothing between one piece and the next (4 to 12) |
| `gridLevel` | 12 | how far one level is above the next |
| `startShop` | true | the first shop stands beside the block from the start, with a Moon Amulet for sale |
| `openingsMin`, `openingsMax` | 1, 2 | how many small places stand beside the block from the start, besides that shop |
| `zoneShopNight` | 4 | the night after which the first of the start zone's own shops arrives; 0: once the run's other islands are here |
| `machinesPerIsland` | 1 | the most machines an island brings (Star Isle's stands do not count) |
| `foodInChests` | false | food in every chest. Off, only the chests of the block's first phase have any (0.99.0) |
| `healDelaySeconds` | 8 | there is no hunger (0.159.0): this long after you were last hurt you begin to heal by yourself |
| `healEverySeconds` | 3 | half a heart every so many seconds from then on (0 = never) |
| `farmAnimals` | false | cows, sheep, pigs, chickens and the like come out of the block, live on islands and spawn by themselves |
| `leaveSeeds` | true | seeds and saplings a block dropped stay on the ground unless you sneak, or already carry some of the same |
| `animalsPerIsland` | 4 | an island that came with animals gets one more on every odd-numbered day while fewer than this live there (0 = never) |
| `boxAfterNight` | 5 | the Mystery Box turns up after this night |
| `gridRoomDelay` | 1 | islands come this many nights later than `islandNights` says, so the first road comes first |
| `gateChance`, `maxGates` | 0.25, 3 | how often a new piece of road has a gate, and the most locked gates at one time. Gates lead to the zones of `zones.json` that are not open yet |
| `sourceBlocks` | true | source blocks in structures and at zone entrances (see below) |
| `sourceTiers` | true | new runs: home gives earth and wood only, better blocks further out, and sources run out (see below). `false`: the old rules |
| `sourceBlocksEach` | 150 | blocks in a source before it is bedrock (0: they never run out) |
| `sourceIslandChance`, `sourceGrounds` | 0.35, true | how many ordinary islands have a source block; whether each piece of a structure's grounds has one |
| `homeBlocks`, `sourceTierList` | | what home gives, and the tiers: name, distance in blocks, blocks and weights |
| `phaseChoice` | true | right-click the home block with an empty hand to pick any phase already reached |
| `maxSentries` | 3 | Sentry Guns per player at once |
| `maxTamedHounds` | 2 | tamed Night Hounds per player at once (0: no taming; see Night Bones) |
| `sentryDamageMax` | 16 | the most a Sentry Gun's shot can grow to over the nights (0: no limit; 9 in 0.37-0.41) |
| `sentryAmmo`, `sentryRefillCost` | 200, 8 | shots in a Sentry's drum, and emeralds for a full refill |
| `sentryHealth`, `sentryRepairPerIngot`, `sentryRepairCost` | 80, 15, 6 | a Sentry's health, what an iron ingot mends, emeralds for a full mend |
| `sentryDrawCount`, `sentryDrawRadius`, `sentryDrawTicks`, `sentryDrawSeconds` | 2, 8, 40, 6 | monsters a firing Sentry draws onto itself (0: none) |
| `sentryUpgradeCosts` | [30, 60] | emeralds for each level of a Sentry upgrade (the list's length is the top level) |
| `sentryRangePerLevel`, `sentryIntervalPerLevel`, `sentryFrostTicksPerLevel`, `sentryAmmoPerDrum` | 4, 2, 30, 150 | what each upgrade level adds |
| `zoneMonsterShare` | 0.5 | in a zone behind a gate, the share of the monsters sent at a player there that are the zone's own |
| `bonusNights` | 2 | on nights when nothing else arrives, every so-manieth night brings a finished zone a bonus (0: never) |
| `endlessIslands` | true | after the run's planned islands, more keep coming: designs left out first, then repeats ("Name II") |
| `endlessIslandEvery` | 2 | every how many nights an endless island comes, counted from the last planned one |
| `keyStars` | 5 | stars for everyone when a key structure is cleared with no gate left to open |
| `longRoadChance` | 0.3 | how often a straight or a bend arrives as a long piece of two or three cells (0: never) |

A run that was already going when you update keeps its drifting islands; the next run uses the map.

### Zones: structures, keys and what lies behind the gates

![The Tollkeep](docs/tollkeep.png)

The map is made of **zones**. The one around the home block is the Old Road; behind the gates lie the Cemetery, the
Sunken Garden and the Foundry. Every zone has a **structure**: a building that takes a whole cell, with a vault under
it that cannot be seen from above. Find the way into the vault, beat what guards it, and the team has **a key**.

**The Tollkeep** is the first. It drifts in after night 5, at the end of a road like any island: a ruined curtain wall
round a yard, a two-storey tower with a ladder to the roof, a chest on the ground floor. Stand in the tower and the
game says the floor sounds hollow in one corner; a cracked brick with moss round it, and a wisp rising from it, marks
the spot. Dig through and you are in the vault, on its ladder.

![The vault](docs/tollkeep_vault.png)

The vault has a chest (emeralds, diamonds, armour) and a guardian. **The Tollkeeper** wakes the moment
someone is inside, stands still for three seconds so you can back off, and brings guards into the yard (a few more on
later nights, never more than four extra). Clear them all and the team has a key, and everyone gets 3 stars. Nothing
in a structure is protected: you can mine it, and monsters claw through its walls like any others, so it is no safer a
base than one you build. Guards do not burn in daylight.

**A key opens one gate, and only one.** Keys belong to the team, not to a player, and cannot be dropped or lost. While
the team holds one, the gates say *Hold F to use your key*: hold F (or right-click) on the gate and the ring fills, twice as
slowly as buying, while an old brass key slides into the padlock on your side and turns a quarter; let go early and the
key comes out again, unspent (0.181.1; before, it was sneak and right-click). There is a gate to every zone that is still locked (three locked
gates at a time at most), so **the team chooses where to go next**. When a gate opens:

- its bars vanish, and the first piece of the zone behind it drifts in at once, across the usual gap;
- the other gates to that zone lose their bars too and become plain arches: their roads carry on as ordinary roads;
- from then on **something arrives in that zone every night**, an island and a piece of road by turns, and its
  structure on the fourth night. When all of that is there the zone waits for its structure to be cleared;
- the home zone still gets its own islands on their nights.

Each zone's structure gives the key to the next gate. The last one has no gate left to open: it pays everyone 5 extra
stars instead.

![The zones from above](docs/zones.png)

| Zone | Its paths | Its islands | Its structure and the way into its vault |
|---|---|---|---|
| **The Old Road** (home) | mossy stone brick | the islands of `islands.json` | **The Tollkeep**: dig through the cracked brick in the tower floor |
| **The Cemetery** | dark deepslate, headstones, blue lanterns | *Mourner's Rest* (stall: lanterns, candles, deepslate bricks, iron bars, healing, golden apples, a Totem of Undying, bookshelves), *The Ossuary* (a nest of skeletons), *Gravedigger's Yard* (clay, bone and ore), and three of its eight own shops (see "The Cemetery's shops") | **The Hollow Chapel**: climb the belfry and ring the bell, and a carved slab in the chapel floor slides away |
| **The Sunken Garden** | mossy brick, mud brick and prismarine, azaleas and flowers | *The Lily Stall* (moss blocks, scaffolding, glow berries, bone meal, saplings, a water bucket, regeneration, an enchanted golden apple), *The Mire* (a nest of drowned, with a trident in its chest), *Beekeeper's Knoll* (bees, clay, ore), and three of its eight own shops (see "The Sunken Garden's shops") | **The Overgrown Glasshouse**: the way down is an open hole under the big azalea in the back corner; cut the leaves away |
| **The Foundry** | blackstone and copper, chains and cauldrons | *The Tinker's Stall* (blackstone bricks, iron, an iron door, a shield, a crossbow, arrows, a diamond pickaxe), *The Slag Heap* (a nest), *The Ore Tip* (deepslate ores, a little diamond), and three of its eight shops (0.148.0) | **The Great Furnace**: throw its three levers, one in the yard, one behind the barrels in the hall, one on the roof, and an iron plate drops out of the floor |

![The Hollow Chapel](docs/chapel.png)

Stand inside any of them and the game gives a hint. Digging into a vault always works too. The guardians are The
Tollkeeper, The Sexton, The Old Gardener and The Furnace Master: big, named, slow to start, with more health the later
the night. The Furnace Master is a giant and steps out of the furnace into the hall; the others wake in their vaults.

![The Overgrown Glasshouse](docs/glasshouse.png)

![The Great Furnace](docs/furnace.png)

**Monsters of the zones.** A player standing in a zone behind a gate at night gets that zone's own monsters for about
half of what is sent at them: in the Cemetery *Bonewalkers* (skeletons with swords), *Risen* and *Shrouds* (strays);
in the Sunken Garden *Bog Walkers* (drowned), *Mossbacks* (slow, tough, a block of moss for a head) and *Sproutlings*
(small and quick); in the Foundry *Stokers* (husks in chainmail), *Ironclads* (zombies in full iron) and *Riveters*
(crossbowmen). Players in the home zone get the ordinary roster. Pack nights and boss nights are the same everywhere.
They are ordinary entries of `mobs.json` with a `zone`, so the Monster Roster can change or remove them.

**When zones are finished.** A zone is finished when all its islands are there and its structure is cleared. On a
night when nothing else arrives, every second such night brings a bonus to a finished zone instead of a piece of road:
one of the island designs this run did not pick, or the zone's **second structure**. The Old Road's is *The Wayside
Chapel*, the Cemetery's *The Warden's Keep*; they are tougher, and pay in stars (and in a key, if a gate is still
locked).

**How the roads run.** Each zone's paths have their own character:

| Zone | Its paths |
|---|---|
| The Old Road | gentle curves, level |
| The Cemetery | jagged: sharp jogs, a width that comes and goes, slivers of ground sticking out with a headstone at the tip. They climb and dip by up to three blocks (with steps, so they can be walked), there are banks beside the sunken stretches, and crags of bare rock and burial mounds stand beside them, the crags hanging far below the path as well |
| The Sunken Garden | wide, lazy curves, a gentle rise here and there |
| The Foundry | dead straight gantries with right-angle doglegs |

![A cemetery path](docs/cemetery_path.png)

**Grounds.** Most structures take more than one cell: a neck of land leads from the building's yard to its grounds,
through a gap in whatever wall or hedge stands there. Behind a chapel there is a graveyard (rows of graves either side
of a path, dead trees, a crypt with a chest in it); behind a keep a walled bailey (a well, tents, a fire, a butt to
shoot at); behind the glasshouse a walled garden (flower beds, a fountain, a pergola); behind the furnace a slag yard
(heaps of clinker, a crane, a length of track with ore beside it). Where a structure has a second cell of grounds it
is wild country: hills, the stumps of old walls, crags, and a chest somebody left. The Tollkeep has the Outer Bailey;
the Hollow Chapel has the Paupers' Field and the Charnel Yard, so the whole place is three cells long or bent round a
corner. If there is no free cell beside a structure it comes without, or with fewer.

![The Hollow Chapel, its graveyard and the Charnel Yard](docs/grounds.png)

**Graveyard props.** The Cemetery is dressed with nineteen prop blocks of its own: four kinds of headstone (rounded,
leaning, broken, a plain stone cross), a ringed cross, an obelisk, a sarcophagus with its lid askew, an old coffin, a
funeral urn, the Mourner (a hooded statue), a gargoyle, a pile of skulls, a ribcage, a grave lantern and votive
candles (both give light), grave briar, a hand grasping up out of a mound, a raven on a post and a bent iron railing.
They stand beside the Cemetery's paths, at the tips of its slivers, on its mounds and all over the Hollow Chapel's and
the Wayside Chapel's graveyards: headstones on the graves, the Mourner and candles before the crypt, gargoyles on its
roof, a sarcophagus inside.

![The graveyard props](docs/props.png)

**Old Road props.** The Old Road has twenty of its own, the leavings of a road out of a kingdom that fell: a
milestone, an old signpost, a wayside shrine with a candle, a broken cart, a cart wheel, a road lamp, abandoned crates,
grain sacks, an old well, a hitching post, a striped toll barrier, an inn sign with a faded tankard, a traveller's pack
with its bedroll, a cold campfire (its embers still glow), a fallen column, the Old Warden (a stone knight), a stone
bench, a waymarker cairn, a broken fence and an old weapon rack. The lamp, the shrine and the campfire give light. They
stand beside the Old Road's paths (with ferns and long grass between them), and on **every home island**: a worn,
two-wide stretch of the road runs across the island beside the stall, the grass showing through where it is worn away,
and a few of the props stand about it, a road lamp always among them (the `roadside` decoration in `islands.json`).
Breaking one works as for the graveyard props.

![Old Road props: a road lamp, crates, grain sacks, the old well, a hitching post and the toll barrier](docs/road_props.png)

![More of them: an inn sign, a traveller's pack, a cold campfire, a fallen column and the Old Warden](docs/road_props2.png)

![A home island with the Old Road across it; the Old Road's path and its props behind](docs/roadside_island.png)

![The Paupers' Field behind the Hollow Chapel](docs/graveyard.png)

**Break one** (any tool, or a fist; it takes a couple of seconds) and it crumbles: it never drops itself, so they
cannot be farmed by putting them back. About one in three had something small under it (an emerald or two, bones,
arrows, nuggets, a candle, bread; very rarely a golden apple or a diamond). About one in twelve had some*body* under
it: one of that zone's own monsters climbs out, by day or by night, and goes for whoever disturbed it. The rest is
dust. In `settings.json`:

| setting | default | what it does |
|---|---|---|
| `propLootChance` | 0.35 | how often a broken prop gives a find |
| `propMonsterChance` | 0.08 | how often it wakes a monster (0: never - for the very young) |
| `propLoot` | emeralds, bones, ... | the finds: `item`, `min`, `max`, `weight`, like the block phases' loot |

Which props stand in a zone is that zone's `clutter` list in `zones.json` (`"nightblock:obelisk"` and so on, next to
the ordinary blocks; list one twice to see it twice as often). They are in the creative inventory under Functional
Blocks, and `/setblock ~ ~ ~ nightblock:gargoyle[facing=south]` works. Models and textures are original, made by
`tools/make_props.py`.

**Room to grow.** Nothing is ever placed where it would take the last free road end of a zone, or the last free cell
beside a locked gate. If a zone is hemmed in all the same, its next junction comes down in the nearest open space, not
next to anything: a longer bridge that time, and the game says so.

#### Source blocks (0.37.0; tiers and bedrock since 0.137.0)

A **source block** grows back the moment it is mined, like the block at home, with **how much it has left**
over it, only the number, in its tier's colour (since 0.181.1; before, "Iron  120 left"). A tier that never runs out shows
its name instead, and one used up (bedrock now) shows nothing. What it gives depends on how far it is from home, in blocks along the ground:

| Tier | From | Mostly |
|---|---|---|
| Stone and coal | anywhere near | stone, coal, copper, a little iron |
| Iron | 60 | iron, redstone, lapis, some gold |
| Gold | 100 | gold, emerald, quartz, iron, some diamond |
| Diamond | 150 | diamond, gold, emerald, obsidian, now and then ancient debris |

- **The zone decides the rest:** the plain blocks between the ores are the zone's own (blackstone and basalt in the
  Foundry, moss and melons in the Sunken Garden), and what it is known for comes half as often again.
- **Each holds 150 blocks, and is richer the deeper it goes** (about four in ten are ore at first, three in four at the
  end). **Then it is bedrock**, and stays bedrock until the Coil eats it; it grows back full.
- **Where:** in the yard of every structure and on each piece of its grounds, on the first piece of every zone behind a
  gate, and on about a third of ordinary islands (the map says so).
- **The last 90 seconds of the day pay double (0.187.0), but only at Gold and Diamond sources:** whatever you mine there drops twice
  (chests do not). The number over it says `x2`, gold glints round it and it chimes as it starts. The best of the day is out
  there, and so is the dark. Settings: `sourceDuskSeconds` (0: never), `sourceDuskMult`, `sourceDuskTier` (2: from Gold on).
- About one block in twenty is a chest, of the kind the home block's later phases used to give. Mining a source counts
  towards the home block's phases. No animals, and monsters do not claw it.

A run begun before 0.137.0 keeps its old rules to the end.

**In runs begun before 0.137.0** (or with `sourceTiers` off): so that a far-off zone is not a long walk from the only block that gives blocks, there is a
**source block** in the yard of every structure and on the first piece of every zone behind a gate, with its name over it. It
grows back the moment it is mined, like the block at home, as its zone's own blocks (0.37.0, `sourceBlocks` in
`zones.json`): the Old Road logs, stone, coal, iron and hay; the Cemetery deepslate, bone, podzol, soul soil and
bookshelves; the Sunken Garden moss, clay, mud, melons, pumpkins and lapis; the Foundry blackstone, basalt and deepslate
ores, now and then a diamond. No chests, no animals, and mining it does not move the home block's phases on. Monsters
do not claw it.

Zones are `config/nightblock/zones.json`, created on first start. The first entry is the home zone; each of the others
lies behind gates.

| `zones.json` | |
|---|---|
| `name`, `road` | as it stands on gates and in chat ("the Cemetery", "cemetery path") |
| `paving`, `verge`, `rock` | block ids for the road's surface, its rough edge and the rock under it (list one twice to make it twice as common) |
| `stairs`, `post`, `lamp` | the stairs block of stairways, the posts at road ends and the lamp on them |
| `clutter`, `ragged` | things standing on the rough edge (wall blocks make headstones) and how ragged the edge is |
| `path`, `wander` | how its roads run: `smooth` (curves), `jagged` (sharp jogs, ragged width, slivers sticking out), `dogleg` (straight with right-angle jogs) or `straight`; and how far they stray sideways, in blocks (0 to 5) |
| `relief`, `crags` | how far its roads climb and dip, in blocks (0 to 4); and how much bare rock and how many mounds stand beside them (0 to 1) |
| `groundEffect`, `groundDensity`, `groundColor` | what lies on its ground ([Ground mist](#ground-mist-0440)): `mist`, `sand` or `none`; how much (1 normal, 0.5 a little, 2 thick); its colour as `#rrggbb`, or empty for a pale shade of the zone's haze |
| `biome` | the biome painted on its pieces of the map ([Zone looks](#zone-looks-0410)): empty for the default of a zone of that name, `none` to leave the void's, or any biome id |
| `rooms` | the zone's islands, same fields as `islands.json`; they come in this order (the home zone uses `islands.json`) |
| `structure` | `name`, `desc`, `kind` (`keep`, `chapel`, `glasshouse` or `foundry`; its walls are built of the zone's paving), `afterNight` (in a zone behind a gate: nights since it opened), `guardian` (any entity id), `guardianName`, `guardianHealth`, `guardianHealthPerNight`, `guards`, `guardExtraNights`, `chestLoot`, `vaultLoot`, `key`, `stars`, `sourceBlock` |
| `second` | a second structure for when the zone is finished (same fields; `afterNight` is not used), or leave it out |
| in `structure` and `second`: `grounds`, `groundsLoot` | `grounds` is a list of one or two names, one for each further cell the place takes (none: `[]`); `groundsLoot` is what the chest there holds |

A zone added to `zones.json` gets gates of its own and opens with a key like the others; give it a `structure` and
clearing that gives the next key. To give it monsters of its own, add entries to `mobs.json` with `"zone"` set to its
name. An older `zones.json` gets the new zones and structures added once; what it already has is kept.

Shop islands have a **shopkeeper** who sells things the bench does not, for emeralds, and a chest for whoever gets
there first. The keeper stands behind the counter of a little timber booth roofed in the island's colour, with a
lantern at each front corner, facing home so you see the counter as you come over the bridge. **Right-click the
keeper** and a menu comes up with their face and name (0.182.0): **Browse Wares** is their shop; **Tools and Benches** is
what every keeper has under the counter, which is the wooden tools, an Arsenal Bench, a Relic Shrine and, some days, sixteen dirt;
**Talk** gets a line out of them; **Leave** leaves. The mouse, the arrow keys or W and S, and Enter all work, and shutting the
shop brings you back to the menu. They turn to watch you, say a word when you walk up, and cannot be hurt, pushed or
led away; monsters leave them alone. The booth is a [protected area](#protected-areas) for the rest of the run, so
nothing breaks it, and the island's chest stands beside it.

**No hunger, and food as a treat (0.159.0).** There is no food bar: everyone can always run, and you heal slowly by yourself
once you have gone 8 seconds without being hurt. The ring beside the ammo fills while you wait. Potions are still what
heals you while something is chewing on you. Any food can be eaten at any time and gives back 2 hearts, slowly. Four meals
each do one thing until dawn, and only the last one eaten counts:

| Meal | Until dawn |
|---|---|
| steak, mutton or pork chops | healing starts after 4 seconds instead of 8 |
| a slice of cake (put it down; there are seven) | whoever eats one heals faster |
| cooked cod or salmon | you get friends back up faster |
| golden carrots | the good potions you drink last half as long again (not strength or resistance) |

The Funeral Loaf keeps you healing through hits for ten minutes, the Lunch Tin holds a different one of the four meals each
day, and the Shared Pie does what a cake does for everybody within 24 blocks at once. No shop sells pumpkin pie any more
(0.160.0: it did much the same as cake); made at home, it is food like any other. Farm animals no longer come (`farmAnimals`); bees still do.
Flowers drop nothing, and seeds and saplings are left lying unless you sneak (`leaveSeeds`). Props break faster with an axe
(stone props with a pickaxe too). The stations you carry about (Arsenal Bench, Relic Shrine, Perk Shrine, Mystery Box)
come up quickly with either a pickaxe or an axe, Eclipse ones included (0.182.0), though never in one swing.

**Food and animals (0.99.0).** Chests hold no food, golden apples included, except those of the block's first phase; the shops
still sell it. An island that came with animals (Meadow Isle) gets a new one on every odd-numbered day while fewer than four live there.

![A shopkeeper behind the counter of Smithy Crag's booth](docs/shopkeeper.png)

The booth is **one modelled piece** (0.33.0), not a hut of blocks: four posts, plank walls, shelves of wares, sacks, a
counter with scales and a stack of emeralds on it, two lanterns, a hanging sign, and a striped canvas roof with a
sloping awning in the island's awning colour. It is as solid as it looks (unseen barriers stand where its walls,
posts, counter and roof are), and you trade over the counter as before. `boothModel: false` in settings.json builds
it of planks, logs and wool again, as in 0.31.0. It is described in `tools/make_booth.py`. Booths already standing in
a run stay as they are: a new run gets the new ones.

![The booth on Smithy Crag](docs/booth.png)

**Some keepers have a place of their own instead (0.182.0).** The Old Road's eight shops and the Crypt's Knight's
Rest are no longer booths, but somewhere built round their keeper out of blocks and props, seven wide and six deep:

- **Baker's Bluff:** a brick bakehouse you walk into, the first of the walk-in shops. A heavy oak door under iron
  bands, a stone arch and a porch over the step; inside, the baker behind his counter and, against the back wall, a
  great bread oven made in Blender (tools/bakehouse): a stepped brick dome, the fire in its arched mouth, an iron oven
  door down on the hearth ledge while he is open, loaves cooling, a peel leaning on it, its flue up into a smoking
  chimney. When the shop shuts the oven door comes up, the front door swings to, and anybody still inside is put out
  on the step with a word from the baker, so nobody waits out a night in there. Knock on the shut door and he answers
  through the grille, with medicine if there is any. The island's chest is on the step beside the door.
- **Orchard Isle:** no stall. The scarecrow on his post in a ring of four dead trees, carved pumpkins and lanterns
  hung from their branches, windfalls and dead bushes on the ground.
- **Mason's Rock:** no stall. The tower he is bricking himself into, its top still ragged, one gap left at the
  front to trade through. Scaffolding goes up its sides, with mortar tubs and heaps of stone round it.
- **Fletcher's Roost:** a roofed deck a step up with a crow's-nest pole, a rope basket at its rail, archery butts
  either side.
- **Painter's Isle:** an open-air studio on drop cloths. The painter stands in an empty gilt frame, and four easels
  show the faces of whoever is playing (0.184.0): alone, all four are yours; with more than four players they take turns by day.
- **Smithy Crag:** a forge in a cave mouth, lava either side of the hearth lighting the smith from below. An anvil,
  a quench tub and a grindstone stand round it.
- **Brewer's Perch:** a giant cask on its side, made into a room you walk into (0.184.0), with brewing stands and candles
  inside. Its round lid is the door.
- **Gilded Isle:** a cabinet of curiosities, a small dark vault you walk into (0.184.0) through a round vault door, with
  curiosities in glass cases, shelved walls and a glass counter.
- **The Knight's Rest:** no stall. His tomb is all of it, on a dais with candles round it.

![The Old Road's own shops and its inn](docs/shops_road.png)

**The Old Road's own shops have places too (0.184.0)**, and each shuts in its own way:

- **The Blackbird Pie:** a pie the size of a house, with one slice out of it for the way in. Shut: the slice slides back.
- **The Harvest Row:** a lane between sheaves, the wicker man on an unlit bonfire at its end. Shut: it is lit, and fenced off.
- **The Flat Mason:** a stretch of perfect road with the great roller parked on it. Shut: the lamps go out, a barrier comes down.
- **The Archery Green:** a shooting lane of butts stuck with arrows, he the last target. Shut: the lanterns go out, nearest first.
- **The Wall of Faces:** a tall hoarding papered with faces, the four newest those of everybody playing. Shut: a blank sheet comes down over him.
- **The Mantrap Forge:** a forge behind the jaws of a mantrap as big as a cart. Shut: the fire dies and the jaws meet.
- **The Leech Wagon:** a covered wagon, its side let down for a counter, coloured jars lit from behind. Shut: the side folds up.
- **Stand and Deliver:** a coach on its side; he trades out of the door. Shut: the door slams.
- **The Last Inn:** three floors of front, with a hall to walk into: a desk, a wall of keys, and doors up the walls that are far
  too small. Shut: the front door, and one window lights upstairs.

![The Sunken Garden's own shops and its Lily Stall](docs/shops_garden.png)

**So have the Sunken Garden's (0.184.0):**

- **The Proving Mound:** the inside of a giant mushroom, to walk into. Shut: a flap of the red cap folds down over the door.
- **The Hungry Bed:** a flowerpot as big as a room, the last gardener's boots beside it. Shut: the leaves fold in across the front.
- **The Wellhead:** a well under a little roof, a bucket of wares beside it. Shut: she goes down, and the lid goes on.
- **The Reed Blind:** boards through shallow water and tall reeds. They turn a corner, so you find her late. Shut: the one lamp
  goes out and she keeps still.
- **The Moth Room:** a round pavilion hung with gauze, open on three sides, round a caged lantern. Shut: the lantern goes out.
- **The Tidewrack Forge:** a giant shell in a rock pool, a forge in its mouth. Shut: the shell's own spiral door closes.
- **The Quiet Hive:** a six-sided room of honeycomb under a straw roof, to walk into. Shut: wax seals the doorway.
- **The Lantern Pool:** a railed jetty over dark water, him at the end. Shut: his light goes out and very large teeth come up.
- **The Lily Stall:** a small glasshouse full of lilies, to walk into. Shut: the glass door shuts and the lamps go out.

![The Foundry's own shops and its Tinker's Stall](docs/shops_foundry.png)

**And the Foundry's (0.184.0):**

- **The Slag Oven:** an iron oven as big as a shed with him in its mouth, trucks of buns cooling on the rails. Shut: the oven door comes up.
- **The Rust Garden:** a formal garden of scrap: pipes trained like fruit trees, cogs for flowers, beds of slag. Shut: the steel gates close.
- **The Mould Shop:** a mould for a person, tall as a house, open like a book behind her. Shut: the halves close on her.
- **The Rivet Stand:** the inside of a great boiler on its side, one plate missing, to walk into. Shut: a round hatch swings to.
- **The Scorched Wall:** one white wall and one floodlight; a ladder, a chair and a bicycle are only shadows on it, and so is he.
  Shut: the light goes out and they are all gone.
- **The Headstrong Smithy:** a steam hammer two storeys tall that thumps down over his head now and then. Shut: it comes down and rests there.
- **The Still:** copper pipe wound round the glass she is in, all of it dripping into one bottle. Shut: the steam stops and the lamps go out.
- **The Pay Office:** rails to queue between, a bench, a clock and one window, to walk into. Shut: the window's grille and the front door.
- **The Tinker's Stall:** a toy box as big as a shed with its lid up. Shut: he goes down and the lid comes down.

![The Cemetery's own shops and Mourner's Rest](docs/shops_cemetery.png)

**And the Cemetery's (0.184.0)**, every one of them out in the open, since the dead keep shop at night:

- **The Wake Table:** a long table laid for a funeral tea, a candle at every place and one chair pulled out. Shut: the candles go out.
- **The Weeping Plot:** one railed bed as long as a person, her in it among the lilies. Shut: the lilies close and she lies back down.
- **The Tombcutter's:** a stone yard, rows of blank headstones and a finished one on a rail. Shut: the finished one runs across in front of him.
- **The Gibbet Stand:** a crossroads, his cage hung over it and his wares round him in smaller cages. Shut: the cage is winched up two blocks.
- **The Last Likeness:** a gallery with no roof, death masks down both sides, all looking at the middle. Shut: black curtains fall at both ends.
- **The Coffin Forge:** a half ring of coffins stood on end, him in the middle one. One is empty, and says YOU. Shut: the lids close, and his.
- **The Embalmer's:** a pale pavilion on columns, somebody under a sheet and things in jars. Shut: sheets come down between the columns.
- **The Grave Robber's:** an open dig, the finds laid out along its edge. Shut: he ducks, and boards go over his corner of it.
- **Mourner's Rest:** an old lychgate with benches in it and a bank of candles. Shut (at dusk: she keeps day hours): the veil is drawn.

![The Crypt's own shops; the last two pictures are shut](docs/shops_crypt.png)

**And the Crypt's (0.184.0)**, each across the end of its chamber, out in the room with nothing to be shut in:

- **The Funeral Oven:** burial niches used as ovens, a loaf in each, and the tomb it kneads on. Shut: the niches go dark.
- **The Root Cellar:** roots down through the roof, grown into an arch, mushrooms on every shelf. Shut: the roots close across it.
- **The Unfinished Wall:** a wall from side to side, and him built into the gap to the chin. Shut: he sets the last bricks and leaves a slot to look out of.
- **The Bone Bow:** a ribcage as big as a room, strung from end to end, a candle on every rib. Shut: the bow lets go and the candles go out.
- **The Gilded Saint:** kneelers, banks of candles, and her shrine, all gold leaf. Shut: its two painted doors close.
- **The Five Jars:** five plinths in a half ring, each jar lit its own colour. Shut: they go out one at a time.
- **The Chattering Wall:** skulls from floor to roof, twelve of them the shopkeeper. Shut: every eye goes out at once.

The moving pieces are made in Blender (tools/bakehouse). A tree that would stand where one of the larger places does is left out.

**The first nine each shut in their own way too (0.184.0)**, in place of the booth's shutter. The three you walk into shut their doors.
The orchard's lanterns go out, the mason's gap is bricked up but for a slot, boards go up along the fletcher's rail, a dust
sheet hangs in the painter's frame, the smith's fire dies behind an iron gate, and the knight lies down among burned-out
candles. Anybody in the way is put out in front first. Click any part of a shut place to knock. In the cask and the vault
the island's guns hang on the walls inside. Click anywhere over the counter to trade.

Inside a shop's place only the island's chest and the keeper answer a right-click: its barrels, cauldrons, campfires
and anvils are part of the building, so nobody can eat the furniture, scoop out the forge's lava or fill the barrels
with rubbish. Whatever is in your hand (food, guns) still works.

On a sky island the place lays rock under any part that hangs past the island's edge, and the island's chest
stands at its front left corner, or by the door of one you walk into. A place is protected for the run, like a booth, and machines are never set down
inside one. The sixteen shops at destinations have places of their own too (0.186.0). `shopPlaces: false` in settings.json gives every keeper a
booth again. Shops already standing in a run stay as they are.

![The sixteen shops at destinations](docs/destination_shops.png)

**Every trade has a keeper of its own (0.144.0).** They work at the counter until somebody comes within five blocks. Then the
work stops dead, and what is wrong with them shows.

![The eight keepers of the Old Road](docs/keepers.png)

| Shop | Its keeper |
|---|---|
| Baker's Bluff | the **Baker**, kneading; his head comes up off his collar and his jaw stays behind |
| Orchard Isle | the **Gardener**, a scarecrow still on its post, with its crow; its head turns upside down in the shade of the hat |
| Mason's Rock | the **Mason**, who has walled himself in; one brick slides aside |
| Fletcher's Roost | the **Fletcher**, with an arrow in at one eye and out at the back, and a great deal of neck |
| Painter's Isle | the **Painter**, a portrait in a gilt frame for a head, until it sees you |
| Smithy Crag | the **Smith**, whose head is the anvil |
| Brewer's Perch | the **Brewer**, asleep or worse; what is awake is in the glass |
| Gilded Isle | the **Collector**, a gold mask and six hands, so as not to lose count |

An island's `keeper` field picks one by name (`nightblock:smith`); left empty, the island's name decides. Shops already
standing in a run get theirs too. `/nb debug keeper <look>` puts up a booth with one in it. The figures are described in
`tools/make_keepers.py` (`--preview file.png` draws them without the game). The Baker also has a look for the
Foundry (`baker_foundry`), who runs The Slag Oven.

![The Baker at home, in the Cemetery, the Sunken Garden and the Foundry](docs/bakers.png)

**The Cemetery's shops (0.145.0).** Every trade has a dead counterpart there. Each run draws three of the eight, and they
come by turns with the Cemetery's other islands; the ones left out may still turn up as a bonus once the zone is finished.
What the dead have no use for is cheap, what they miss is dear, and each shop has one thing that is sold nowhere else.

![The Cemetery's eight keepers](docs/keepers_cemetery.png)

| Shop | Cheap | Dear | Only here |
|---|---|---|---|
| The Wake Table | bread, cookies, cake | steak, honey, milk | **Funeral Loaf** (12): for ten minutes, being hit does not stop you healing |
| The Weeping Plot | bone meal, beetroot seeds, saplings | carrots, wheat seeds, water | **Corpse Meal** (2 for 12): everything planted within three blocks is ripe at once |
| The Tombcutter's | deepslate and stone bricks, iron bars | glass, ladders, scaffolding | **Burial Wall** (2 for 12): use it on the ground and a brick wall comes up across your way, five wide and three high |
| The Gibbet Stand | arrows, Hangman's Arrows, a bow | a crossbow, leads, a spyglass | **Gibbet Chain** (2 for 10): hangs down up to 24 blocks from an edge, and can be climbed |
| The Last Likeness | black and white dye, candles | red and yellow dye, paintings | **Death Mask** (10): for twenty seconds monsters take you for one of them, until you hit or shoot; guardians are not fooled |
| The Coffin Forge | shovel, axe, shield, boots | helmet, chestplate | **Coffin Nails** (14): mends all the armour, shields and tools you carry; not guns |
| The Embalmer's | healing splash, night vision, slow falling | regeneration, swiftness | **Embalming Fluid** (12): poison, wither, slowness and the like leave you and stay away for three minutes |
| The Grave Robber's | bones, gold, a Totem of Undying | diamonds, golden apples | **Grave Robber's Spade** (25): there is always something under a grave, an urn or old bones broken with it; sixty blocks and it is done |

They are ordinary islands in `zones.json` with the pool `cemetery_shop`; `islandPicks` in `settings.json` says how many come.
Any zone's islands can have a pool now, and settings from before get these shops added.

**The Sunken Garden's shops (0.147.0).** Here whatever lived in the garden has moved in. Three of the eight come in a run,
by turns with the Garden's other islands. What grows or washes up by itself is cheap, what has to be carried in is dear, and
each has one thing sold nowhere else.

![The Sunken Garden's eight keepers](docs/keepers_garden.png)

| Shop | Cheap | Dear | Only here |
|---|---|---|---|
| The Proving Mound | mushroom stew, bread, cake | baked potatoes, chicken, golden carrots | **Rising Bun** (2 for 10): for ninety seconds you jump three blocks high and come down slowly |
| The Hungry Bed | glow berries, jungle saplings, melon seeds, cocoa | potatoes, sweet berries | **Snare Seed** (2 for 10): roots come up five blocks across and hold monsters that walk in, for 45 seconds |
| The Wellhead | mossy and mud bricks, prismarine | glass, iron bars | **Bottomless Bucket** (16): pour out as much water as you like |
| The Reed Blind | bamboo, a fishing rod, poison arrows | a bow, shears | **Patient Reed** (12): for a minute nothing sees you while you stand still; a shot or a blow gives you away for five seconds |
| The Moth Room | green and pink dye, wool, lanterns | glowstone, purple dye | **Eyespot Fan** (16): monsters in front of you run away for a few seconds; sixteen times |
| The Tidewrack Forge | chainmail, an iron sword | iron leggings, a turtle shell, a pickaxe | **Barnacle Soles** (8): for five minutes no blow can push you, not even off an edge |
| The Quiet Hive | honey, honey blocks, regeneration | fire resistance, leaping, healing splash | **Royal Jelly** (14): you and everybody within twelve blocks are healed completely |
| The Lantern Pool | prismarine crystals, a name tag, lapis | diamonds, ender pearls, an enchanted golden apple | **Dredge Net** (20): everything lying about within 48 blocks comes to you, also what hangs over the void; 24 hauls |

Zone guardians and bosses are not fooled by the reed, scared by the fan or held by the roots. The pool is `garden_shop`.
Everyone needs 0.147.0.

**The Foundry's shops (0.148.0).** The works has made parts of its people. Three of the eight come in a run, by turns with the
Foundry's other islands. Stone, metal and heat are cheap, what has to be shipped in is dear, and each has one thing sold
nowhere else.

![The Foundry's eight keepers](docs/keepers_foundry.png)

| Shop | Cheap | Dear | Only here |
|---|---|---|---|
| The Slag Oven | baked potatoes, bread, dried kelp | mutton, apples, milk | **Lunch Tin** (24): a full meal once a day, for as long as you have it |
| The Rust Garden | nether wart, crimson fungus, weeping vines | dirt, wheat seeds, oak saplings | **Slag Sapling** (14): plant it and up comes a tree with iron, copper, coal and a little gold in its crown |
| The Mould Shop | blackstone bricks, iron bars, bricks, cut copper | oak planks, obsidian | **Girder** (2 for 12): use it at an edge and a steel deck runs out ahead of you, two wide and up to 16 blocks long |
| The Rivet Stand | arrows, a crossbow, shears, chains | a bow, Chain Arrows | **Homing Rivet** (14): use it once to mark where you stand, and again, from anywhere, to be pulled back |
| The Scorched Wall | black and orange dye, concrete, torches | blue dye, paintings | **High-Visibility Paint** (6): throw it at a monster; it is blinded, and for ten seconds all the others go for it |
| The Headstrong Smithy | iron, an iron pickaxe and sword, an anvil | an iron chestplate, diamond boots | **Pocket Crucible** (14): smelts all the ore and cooks all the food you carry, at once; eight times |
| The Still | fire resistance, swiftness, water breathing, healing splash | regeneration | **Overtime Tonic** (10): the good potion effects you have now last five minutes longer, not strength or resistance |
| The Pay Office | gold, redstone, a clock | diamonds, netherite scrap, a totem of undying | **Time Card** (16): punch it by day and the night comes two minutes later; once a day |

The pool is `foundry_shop`.

**Shops shut at night (0.148.0).** Half a minute before nightfall a keeper says so and the shutter comes part of the way; at
nightfall it rattles down and slams. A trade under way is finished first (for up to 45 seconds). When the night is won it
goes up again. Each zone has its own: planks at home, a barred gate in the Cemetery, roots that grow over in the Sunken
Garden, a steel roller in the Foundry, a cloth for the Peddler.

![About to shut, shut, a dead keeper by day, and the moth by day](docs/shops_shut.png)

- **The dead keep other hours.** The Cemetery's keepers, and the moth in the Sunken Garden, open two minutes before nightfall,
  stay open all night, and shut shortly after dawn. By day you can see the dead standing behind their gate.
- **Medicine is sold at any hour.** Use a shut shop: if it sells something that heals or cures, a slot opens and it sells you that.
  Otherwise somebody looks out and tells you to go away. Now and then there is a knock from inside as you pass.
- **Machines never shut:** gun boards, ammo, upgrades, vending machines.
- **Settings:** `shopsCloseAtNight` (true), `shopsAlwaysOpen` (a list of island names), `shopsNightMedicine` (true) and
  `shopWarnSeconds` (30). An island's own `hours` field says `day`, `night` or `always`; empty leaves it to its keeper.
- The shutters are drawn by `tools/make_shutters.py`. Their sounds are borrowed from the game for now, under names of their own
  (`nightblock:shutter_steel_slam` and so on), so recordings can take their place.

Everyone needs 0.148.0.

**Keepers for the places of the Old Road and the Cemetery (0.149.0).** The destinations and the zones' first stalls were all
still minded by the Peddler. Ten of the twenty have somebody of their own now, with their own lines; what they sell and what
it costs is as it was.

![The coachman, the drover, the landlord, the innkeeper, the mourner; the sexton, the gravedigger, the chaplain, the vigil, the family](docs/keepers_places.png)

- **The Old Road:** the Waystation's coachman, the Drovers' Camp's drover, the Crooked Lantern's landlord, the Last Inn's innkeeper.
- **The Cemetery:** the Sexton's Lodge, the Gravedigger's Cottage, the Chapel of Rest, the Vigil Chapel and the Tomb Walk, whose keepers
  keep the night hours of the dead; and Mourner's Rest, which stays open by day (she is alive, and sells Moon Amulets).
- A `zones.json` from before gets them by itself, and so does a keeper already standing in a run. A keeper you chose yourself
  (`nightblock:...`) stays.

**And for the places of the Sunken Garden and the Foundry (0.150.0).** The other ten. Every shop there is has a keeper of its own now;
the Peddler only stands in for an island of your own making that names nobody.

![The grower, the ferryman, the topiary, the pump man, the florist; the cook, the crib man, the foreman, the tapper, the tinker](docs/keepers_places2.png)

- **The Sunken Garden:** the Kitchen Garden, the Willow Mere, the Drowned Parterre, the Pump House, the Lily Stall.
- **The Foundry:** the Shift Canteen, the Casting Hall, the Goods Yard, the Tapping Floor, the Tinker's Stall.

**The Old Road's own shops (0.151.0).** The last zone without them: eight, three in a run (`islandPicks`, `road_shop`), with travellers'
prices, their own keepers, and boards nailed across the counter at night. In the zone a run starts in, a zone's own islands
come once the home islands are all here (from about night 10); behind a gate they come as soon as it is open. Everyone needs 0.151.0.

![The baker, the gardener, the mason, the fletcher; the painter, the smith, the brewer, the collector](docs/keepers_road.png)

| Shop | Sold only there | What it does |
|---|---|---|
| The Blackbird Pie | Shared Pie | One pie, and everybody within 24 blocks heals faster until dawn. |
| The Harvest Row | Seed Bed | A five by five vegetable plot, watered and half grown, on any flat ground. |
| The Flat Mason | Rolled-Up Road | For a minute the road lays itself under your feet, over the void too: up to 60 stones. |
| The Archery Green | Goose Feather | Carry it: fall into the void, and it sets you back where you last stood. Once. |
| The Wall of Faces | Wanted Poster | The next 20 night monsters you kill pay an emerald more each. Go down, and it is torn up. |
| The Mantrap Forge | Hobnails | For ten minutes your boots walk up whole blocks without a jump. |
| The Leech Wagon | Cure-All | Something good for five minutes. Nobody can say what. |
| Stand and Deliver | Lost Parcel | One of the things only a shop in another zone sells. |

**A different first day (0.152.0).** The first shop beside the block used to be the same early few. Now any of the run's
shops can be the first (it still sells guns and the Moon Amulet and has a perk machine), and one or two small places stand
beside the block with it, drawn afresh each run. Some only come when the run starts in their zone. At most one of them has
something waiting on it. One side of the block always stays free for the road. Each has one thing in its middle to see from
home: a hanging tree, a gibbet, the dead up to their chests in the mud, a garden party nobody left. They come without a card;
the map lists them. `decor` in `islands.json` has two new words for this: `piece:<prop>` and `dead:<how>`.

| Place | Starts in | What is there |
|---|---|---|
| The Hanging Tree | any zone | a chest (emerald, string, leather) |
| The Drowned Shelf | any zone | a chest (emerald, fishing rod, bucket) |
| The Cinder Step | any zone | a chest (emerald, charcoal), ore in the rock |
| The Paddock | any zone | a chest (emerald, lead, wheat), a cow, a sheep, a chicken |
| The First Grave | any zone | 2 husks; clear them for a chest (emerald, iron sword, iron ingot) |
| The Lookout | any zone | a chest (emerald, spyglass, bow, arrow) |
| The Toadstool | any zone | a chest (emerald, bone meal, red mushroom) |
| The Crystal Splinter | any zone | a chest (emerald, amethyst shard, glass) |
| The Upset Cart | the Old Road | a chest (emerald, oak planks, torch) |
| The Toll Ditch | the Old Road | 2 husks; clear them for a chest (emerald, shield, bread) |
| The Open Hand | the Cemetery | a stone hand, a chest (emerald, iron shovel, candle) |
| The Bone Step | the Cemetery | 2 skeletons; clear them for a chest (emerald, bow, arrow) |
| The Sunk Lawn | the Sunken Garden | a chest (emerald, shears, lily pad) |
| The Web Bower | the Sunken Garden | 2 spiders; clear them for a chest (emerald, string, leather boots) |
| The Slag Heap | the Foundry | a chest (emerald, iron pickaxe), ore in the rock |
| The Quenching Shed | the Foundry | 2 husks; clear them for a chest (emerald, iron helmet, iron ingot) |

The first of the start zone's own shops now arrives after night 4 instead of about night 10. A run begun before 0.152.0
goes on as it was. Settings: `openingsMin`, `openingsMax`, `zoneShopNight`; the places are in `islands.json` with the pool
`opening` (and `zone` for those of one zone).

**Their voices.** Each has its own lines, shown over the hotbar, and a sound name for every one of them
(`nightblock:keeper_smith.line_2`) as well as for a greeting, its shop opening, a sale, a refusal, shutting up shop and its work. None has a
recording yet, so they sound like villagers. A recording takes over by itself, whether it ships in the mod's `sounds.json`
or is a player's own in `nightblock/sounds/keeper_smith/line_2/` (`NAMING.md` there lists every line). What is missing falls
back a step at a time: a line on that keeper's `greet`, a zone's keeper on its trade's, and then the villager.

Every other shop is minded by **the Peddler** (0.32.0): Nightblock's own figure, a short hooded traveller bent under a pack as big as
they are, a lantern on a crooked staff, two warm eyes in the hood and no face. They breathe, watch you, and beckon now
and then.

![The Peddler behind a counter](docs/keeper.png) ![The Peddler from all sides](docs/peddler.png)

Their cloak is the colour of their trade (green-brown for most, tan for farmers, rust for smiths, purple for brewers,
blue for fletchers and gun sellers, indigo for the Gilded Isle); an island's `keeper` field in `islands.json` picks
the trade (a villager profession such as `minecraft:cleric`). `keeperLook: "villager"` in settings.json (then
`/nb reload`) draws keepers as villagers in their trade's clothes instead. The figure is described in one place,
`tools/make_peddler.py`, which writes its boxes and skins. `shopkeepers:
false` in settings.json brings back the old Market Stall block. Islands from before 0.31.0 keep their stall, and an
island with a build saved in the workshop keeps the stall too.

| Shop island | Tends to come | The keeper sells |
|---|---|---|
| **Orchard Isle** (an oak, flowers) | early | saplings, seeds, bone meal, water bucket, sugar cane, carrots, baked potatoes |
| **Baker's Bluff** (hay, pumpkins, a cake) | early | bread, cookies, cake, steak, honey, milk, berries |
| **Mason's Rock** (terraces, ruins) | early | stone bricks, glass, lanterns, ladders, scaffolding, stairs, wool |
| **Fletcher's Roost** (a spruce, archery targets) | early | bow, crossbow, arrows, spectral arrows, spyglass, fishing rod, leads |
| **Painter's Isle** (carpets, colours) | middle | dyes, white terracotta, paintings, flower pots, candles |
| **Smithy Crag** | middle | iron armour, shield, iron pickaxe and axe |
| **Brewer's Perch** (an azalea, a pond) | late | healing splash, regeneration, strength, swiftness, fire resistance |
| **Gilded Isle** | late | a totem, diamonds, bottles o' enchanting |

| Other island | What it is |
|---|---|
| **Meadow Isle** | a wide pasture with cows, sheep, chickens and a pig, and a chest with leads, shears and a bucket |
| **Lost Islet** | a speck of rock high up with a rich chest |
| **Miner's Tooth** | a crag full of ore (coal and iron mostly, a little of everything else), with a pickaxe in the chest |
| **Crystal Garden** | amethyst crystals to look at and to take |
| **The Hollow** | a monsters' nest. It sleeps until someone sets foot on it; then its monsters come out (three husks and a Brute, one more husk for every three nights survived), also by day. Clear them all and a treasure chest appears. The Mystery Box never moves onto a nest that has not been cleared. |

![Crystal Garden](docs/island_crystal.png)

At most one island arrives per night; chat names it, and the map (M) shows where it is and what it brought. Monsters do not
appear on an island or stepping stone nobody is standing on, so a night never ends with a monster stuck out of reach.
A new run starts with one shop.

**Islands never stop coming (0.34.0).** Once the run's six planned islands are all here, one more arrives every
second night for as long as the run lasts: first the designs this run left out, then designs again, as
"Baker's Bluff II", "Baker's Bluff III" and so on, each grown a little differently. A repeat brings a shop and keeper
like the first, guns dealt afresh, and no machines (every machine is already somewhere in the run). `/nb islands`
lists them, marked "(extra)". A run already past its last planned island picks this up at once.

Settings (`settings.json`):
- `islandPicks`: how many designs of each pool come in a run (default `"shop": 4, "feature": 2`).
- `islandNights`: the nights after which they arrive (default `1, 2, 3, 5, 7, 9`; on the map each comes `gridRoomDelay` nights later).
- `shuffleIslands`: deal guns and machines afresh each run (default on).
- `endlessIslands`: keep islands coming after the planned ones (default on); `endlessIslandEvery`: every how many nights (2).
- `islandFirstDistance` / `islandDistanceStep`: how far out the first one is and how much further each next one (14 / 4).
- `steppingStones`: the small rocks on the way (default on).
- `skyIslands: false` turns islands off.

Designs (`islands.json`): name, pool, blocks, size (`radius`: the solid middle; the outline grows a few blocks past
it), `shape` (`round`, `rugged`, `long`, `crescent`, `twin`, `tiered`, `random`), `cells` (1 to 3: how many cells of the map it takes), `decor` (keywords: flowers, bushes,
pond, lanterns, soul_lanterns, ruins, crystals, hay, pumpkins, barrels, cake, cobwebs, bones, torches, targets,
carpets, paint, roots, dripstone, roadside), tree, `ores`, `animals`, `guards` (makes it a nest), `keeper`, what the shop sells (same
fields as `shop.json`) and the chest. An entry with an empty `pool` always comes, after its own `afterNight`, at its
own `distance`, with exactly what it lists (that is how Star Isle works); for pool islands `afterNight` only says
which tend to come early. Add a design of your own and it joins the draw.

Updating from 0.15 or older: `islands.json` is replaced by the new designs once; the old file is kept as
`islands-before-0.16.json`. Islands already standing in a world stay as they are.

`/nb island` brings the next island in now; `/nb islands` lists this run's islands and what is on them (both op).

## Tarot cards (0.171.0)

![The cards at home, a card's page, and all sixteen pictures](docs/tarot.png)

After every third night (`tarotEvery`; 0 turns the cards off) a tarot card is drawn for the whole team, and it comes up
**reversed**: a curse on everybody. It hangs beside the block at home. Right-click it by day and feed it experience, a level
at a time or all you have; what everyone gives goes towards one price. Paid off, the card **turns upright**: the curse is
over, and the team keeps its blessing for the rest of the run. At night the card hangs out of reach, clear of the guns.

A card nobody turned **burns up** at the next draw, and its blessing is gone for this run. **On Hard** (Minecraft's own
difficulty setting) it stays until it is turned, and the next card's curse comes on top. `tarotStays` can be `"hard"`, `"always"` or `"never"`.

| Card | Reversed | Upright |
|---|---|---|
| The Hanged Man | Getting a friend up takes twice as long, and whoever gets up has three hearts | Half as long; everyone gets a self-revive when it turns |
| The Moon | Lights go out one by one at night (a click lights one again) | Monsters standing in lamplight show through walls |
| The Tower | Barricades come down twice as fast | Each barricade nails itself shut again the first time it is torn open in a night |
| The Hermit | With no friend within 12 blocks, hits hurt a quarter more | At night, stand still for 3 seconds and monsters lose you for 10; then not for half a minute |
| Death | One in five of the dead gets up once more, unpaid | The first blow each night that would put you down leaves half a heart |
| The Devil | Every purchase costs half a heart as well | The first 40 emeralds you spend each day come back |
| The High Priestess | Every 30 shots the team fires in a night bring one more monster (up to a third more) | Killing with the knife heals half a heart |
| The Chariot | Monsters are 15% quicker (not bosses) | A kill makes you quicker for five seconds |

No card changes what a gun does. The price is `tarotPrice` (0.8) of the experience the monsters until the next draw are worth, for
as many players as there are. Small cards beside the night bar show what is in force: red edge for a curse, gold for a blessing.
Being swallowed by the Coil still costs a player their own experience, but not what a card was already given. The rest is in
`settings.json` under `tarot*`. Operators: `/nb tarot`, `/nb tarot draw|turn <card>`, `/nb tarot clear`. The pictures are ours
(`tools/make_tarot.py`). Everyone needs 0.171.0.

## Dismemberment (0.154.0)

Where you hit a night monster matters now. Every hit wears on the limb it lands on; worn through, the limb comes off and
the fight changes. Damage numbers are the same as before.

| Lost | What happens |
|---|---|
| **A leg** | It falls and crawls on: low, slow, easy to miss in a crowd. It bleeds out after 20 seconds |
| **An arm** | Its blows are about a third weaker for each, and whatever that hand held is gone |
| **The head** | It drops, as a rule. About one in eight stays up, blind, and strikes at whatever it walks into, other monsters too, until it bleeds out |

- An arm comes off after 45% of the monster's health, a leg after 55%. A shotgun's pellets count 2.2 times, a heavy knife swing 2.5, a sniper
  rifle 1.6, a pistol or SMG 0.7. Damage to the trunk takes nothing off.
- **Armour keeps on what is under it:** leggings or boots the legs, a chestplate the arms, a helmet the head.
- Blasts take one to three limbs with the life. Whoever took the limb is paid when the monster bleeds out.
- So far: zombies, husks, drowned, Risen and Hollow, under any name (Runners, Rotters, Mossbacks...), and the ones below. Bosses never.

**Archers, Brutes, Bombers and Rotguts (0.165.0)**

![Archers, a Brute, a Bomber and a Rotgut in pieces](docs/dismember.png)

| Monster | What it loses |
|---|---|
| **Archers** (Marksman, Shroud, Rattler, Gravebow) | It takes two arms to draw a bow. With either gone the bow goes too, and it runs at you and bites. Without a leg it lies down and goes on shooting. Bone only: no blood |
| **Brute** | Nothing until its plates are shot off. Then each arm lost takes a third off its blows |
| **Bomber** | Without a leg it drags itself to you at half the pace, and still lights its fuse. Left to bleed out it goes off where it lies |
| **Rotgut** | Acid runs out where it is hit, more for a limb, and it leaves a trail of it when it crawls. The pools sting and slow you, and dry up in 5 seconds |

**Hounds, Leapers, Butchers, Riveters and Hexers (0.167.0)**

![A Butcher, a Riveter, two Hexers, two Night Hounds and a Leaper in pieces](docs/dismember2.png)

| Monster | What it loses |
|---|---|
| **Night Hound** | One leg off and it limps after you at little more than half the pace, and no longer leaps. A second puts it on its belly, and it bleeds out |
| **Leaper** | Its legs come off two at a time. The first two end its leaping and slow it; two more and it drags itself along and bleeds out |
| **Butcher** | The arm with the axe takes the axe with it: its blows are half as hard. The other arm only weakens them a little |
| **Riveter** | The rivet gun takes two arms. Without either one it drops it, and comes at you to bite |
| **Hexer** | With one arm it throws half as often and cannot drink to heal itself. With none it comes at you to bite |

Settings: `gore` ("full"; "light": limbs come off, no blood or bone; "off": nothing comes off. The server's decides whether limbs come
off, each player's own how it looks), `limbMobs`, `limbArmShare`, `limbLegShare`, `limbBeastShare` (each leg of a hound, each pair of a Leaper's: 30% of its health), `limbArmWeakens`, `limbCrawlSlow`, `limbBleedSeconds`,
`limbHeadlessChance`, `rotgutLeak` (how wide the Rotgut's acid is, 0 for none). To try it: `/nb limb <monsters> right_arm|left_arm|right_leg|left_leg|head`.

## A cleverer Coffinwright (0.155.0)

It used to fly straight at you, so every walkway came in at the same place. Now, when it leaves the ground, it looks at every side
of the place you stand on. It prefers one that is open, behind your back, and not already bridged or taken by another
Coffinwright, as far as its 40 boards reach. Two at once usually come in on two sides.

- **Towers.** If you are up on something the horde cannot climb, it winds a stair of boards round it, one step a board, until the
  top step stands against your floor. It asks the monsters near it whether they can already walk to you; if they can, it builds
  nothing. Shoot it early, or break the boards (quickest with an axe).
- **Out of the void.** One that floats in over the void goes to the horde first, so its boards start where the monsters stand.
- **It is a ghost:** monsters crowding round it no longer push it off its work.

`coffinwrightFlanks` (on) switches all of it off: then it comes straight at you as before.

In the same version the **Grapple** went from 32 blocks to 12 (`grappleRange`; a settings file that still had 32 is changed, any
other number stays) and the **Platform Launcher** from 3x3 to 7x7 (`padSize`). The zipline is as it was.

## The vending screen (0.156.0)

Every keeper's shop, the Perk Shrine and the Supply Balloon now open as a machine instead of a chest.

- **Along the top** is everything it has. Click one to go straight to it; what you cannot have yet is dark.
- **Behind the glass** the one you picked turns on a butcher's hook, with its neighbours waiting on either side. (0.156.0 had a
  pale hand there; the hook replaced it in 0.158.0.) The big arrows, the mouse wheel, the arrow keys, A and D or Tab turn the carousel. Helpers stand there as themselves.
- **One big button** with the price: green when you can pay, "Not enough" when you cannot, or the night it comes. Enter works
  too. A balloon gun has two buttons, one for stars and one for emeralds.
- When you buy, the hook tips, it falls into the bin and the hook brings the next. The goods are in your pockets at once.

The server does every deal, one at a time, and only while you stand within 8 blocks; knocked further off, the screen shuts.
The Arsenal Bench, Relic Shrine and Gunsmith keep their own screen, and machines that sell one thing are as they were. The
hook: `tools/make_vend_hook.py`. Everyone needs 0.156.0 (it will not join a 0.155.0 game).

## Assist (the hidden handicap)

`/nb assist` opens a slider per player, level 0-8. `/nb assist <player> <level>` does the same from chat.
Only the host or an operator can see or change it, and the player is never told.

The slider sets a baseline, and the mod drifts around it on its own: more help when the player is hurt, swarmed,
recently downed or the last one standing; less when they are healthy and during the day. It eases between values
over several seconds so nothing visibly switches on. The slider screen shows the level in force right now.
Set `assistDynamic` to `false` in `settings.json` for a fixed level.

**Auto reload (0.180.0).** Under the slider is a switch: with it on, that player's gun reloads by itself as soon as it is
empty and they have ammo for it. It is apart from the level (it works with the assist off too), and it is remembered for
them from run to run. `/nb assist <player> autoreload on` or `off` does the same. It leaves TaCZ's own `AutoReload` setting
in the player's files alone; somebody who has switched that on themselves keeps it.

| Per level | Effect |
|---|---|
| every level | about 8% less damage taken, 10% more damage dealt, faster self-healing, monsters pick on them less |
| 1+ | caught and put back, unhurt, when they fall off at night |
| 4+ | put back home, unhurt, when they fall off by day; below that they climb back up at half health like anyone (0.187.0, `assistFallHomeLevel`) |
| 5+ | gets back up once per night for free (twice at 8) |

## Every night a little worse (0.118.0)

![The new monsters](docs/monsters-0118.png)

The horde changes over a run the way the waves of a tower defence game do:

- **Every kind grows.** Each night adds 10% health, 3% damage and now 1% speed (15% at most, and never so fast that a
  sprint does not get away). `healthPerRound`, `damagePerRound`, `speedPerRound`, `speedRoundMax`.
- **Weak kinds thin out.** Plain zombies start to give way on night 6 and are about one monster in twenty by night 16;
  Hollows, then Grave Knights, take their place. In `mobs.json` a kind keeps its whole `weight` until night `fadeFrom`,
  then slides to `fadeFloor` of it by night `fadeTo` (0 = never fades). An older `mobs.json` gets the new monsters and the
  fades once, and keeps everything you changed.
- **A new kind is an event.** At nightfall a card names what is **new tonight**, and one of each is sure to come that night
  (three new kinds a night at most, `newKindsPerNight`). `newKindsCard: false` keeps it a surprise.

Counted from the rosters, the average monster is about 15% tougher than before by night 12, 40% by night 14 and 50% from night 16 on, before the
nightly growth, and pays up to about a quarter more.

## The Hallow Lamp (0.118.0)

Every boss drops one, with a glow round it. Set it down and **no monster appears within 8 blocks** (`lampRadius`): not on the ground, not at a
road's end, not out of the air. Right-click it to see the ring. `bossLamps` is how many a boss drops (0 = none).

- **It cannot be blown up**, not even by a Bomber, and nothing claws it.
- To move it, break it by hand and pick it up.
- Monsters can still **walk** in, and a Broodmother shot inside the ring still bursts there. It keeps a place from being
  where they start, not from being where they go.
- If the Coil eats the island it stands on, the Coil spits it back out by the home block. A boss shot down over the void drops it at the nearest
  player instead.
- Lamps last until the run ends.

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
| **Night Hound** (black, ember stripes) | pack nights | fast, in numbers | back to the wall, or tame one with a Night Bone (see Defences) |
| **Rattler** (bare bones, a rag, a poor bow) | 3 | shoots single arrows, badly; an ordinary monster, not a special | keep moving, or get behind something |
| **Spitter** (violet, a swollen glowing throat) | 5 | glows, then lobs a glob of goo at where you stand: a puddle that slows and stings for a while | keep moving; walk out of the goo |
| **Hollow** (a straw hat, empty eyes) | 7 | nothing clever: about twice as tough as a plain zombie, and it takes the plain zombie's place | better guns |
| **Gravebow** (a tall hooded archer) | 8 | shoots three arrows at once, in a fan | get close or get behind something |
| **Broodmother** (a great sack on her back) | 9 | slow and tough; six Broodlings burst out when she falls | shoot her from far away and be ready |
| **Lanternjaw** (robed, a lit lantern for a jaw) | 12 | a thin light follows you, turns bright and stops moving, then burns along that line half a second later | when the light stops, step aside; it cannot see through a wall |
| **Grave Knight** (iron helm, red tabard) | 13 | the late nights' ordinary monster: tough, hits hard, pays 2 | aim for the head |
| **Eyeball Bats** (a cluster of 8 to 12 winged eyeballs) | 6 | one tight ball, each with 3 health, counted and paid as one monster. They go for Sentry Guns first, then wardens, then you, and each pulls back and slams its eyeball in its own time | one shotgun blast takes a handful; a lone Sentry Gun picks them off one by one and gets battered, two side by side manage |
| **Coffinwright** (a hooded ghost, no legs, long reaching hands) | 6 | floats over the void after you and lays pale coffin boards under itself: a walkway the rest of the horde follows across gaps they could never cross | shoot it down before it reaches you, or break its boards (an axe does it fast) |

![Eyeball Bats](docs/eye-bats.png)

**Eyeball Bats (0.137.0)** fly round walls and over roofs to reach a turret, but leave one that is walled in on every side
after 12 seconds and pick something else. `batsMin`, `batsMax`, `batsPerPlayer` (8, 12 and 2 more for each further player),
`batHealth`, `batSpeed`, `batStrikeTicks`, `batWindupTicks`, `batMachineRange` and `batMachineDamage` (how much harder they
hit machines than players) are in `settings.json`.

![A Spitter's goo on a Sentry Gun; a Lanternjaw burning one from afar](docs/siege.png)

**The moon trial, a gun that freezes comes back by itself, sturdier Sentries, no trapdoor pits, and Lobber shells only dig soil (0.146.0).** Online, a gun could still now and then stop firing until you
switched to another item and back. Now your game notices and fixes it within a fraction of a second: one kind of jam is
cleared on the spot (about a tenth of a second, no animation); otherwise, if you hold or pull the trigger with rounds in
the gun and nothing to stop it (no reload, no bolt, no overheat, no sprint, no knife swipe) and nothing fires for one of
the gun's own shot intervals and a little more (a quarter to a third of a second for most guns), the gun is put away and
drawn again for you, as switching would do. Each time, the server's log gets a line
with what TaCZ's states were on both sides, so the cause can be found and fixed for good. The Lobber Sentry's shells now
blow up soil only: dirt, grass, sand, gravel, paths, farmland, clay, mud, moss and the like; wood, stone, glass and
anything built are left alone (the list is `lobberBlocks` in settings.json, block ids or `#` block tags). Wood it
lands on (logs, planks, wooden stairs, slabs and fences) is not blown up but burnt out: it turns to the charred wood
of the ruins, the same shape and the same way round (`lobberCharsWood`).

Sentry Guns are sturdier and no longer start from nothing when they fall: they have 120 health (was 80), a sixth
upgrade, **Armour Plating** (+60 health a level; 40, 80 and 120 emeralds), and a Sentry that is torn down leaves its
wreck in its owner's pockets, upgrades and all. Set the wreck down again for 25 emeralds, then mend it and fill its
drum (settings: `sentryHealth`, `sentryPlatingPerLevel`, `sentryPlatingCosts`, `sentryWrecks`, `sentryRebuildCost`).
Night monsters no longer walk onto open trapdoors (the game's pathfinding took them for floor), and one that falls on
its own takes no fall damage, so a trapdoor pit can no longer end a night without a fight; a monster a player knocks
off something still takes the fall. The Dream Engine is now the **Eclipse Nexus**, and what it makes are **Eclipse weapons**
(the old names said "dream" for the machine and "wonder" for the guns). An Eclipse weapon's tooltip now says which gun
it was made from, and that gun's wall board refills it and calls it by its own name ("Refill your Stasis") instead of
the gun's. A supply balloon's guns can now be bought with emeralds as well as stars: the emerald price is on
the row beneath (15 emeralds a star unless a gun sets its own; settings: `balloonEmeraldsPerStar`, and
`balloonEmeralds` on a gun in weapons.json).

**The moon trial.** The Eclipse Nexus no longer changes a gun on the spot. Press F on it with a gun
in hand (by day, and not within 45 seconds of nightfall) and you go alone to a crater on the moon, holding only the
Eclipse weapon your gun would become, and have to win the challenge that suits that weapon before the bar at the top
runs out (20 to 35 seconds). There are eight kinds, each with its own crater: **Rush** (a crowd comes across an open
crater), **Down the trench** (a line of monsters in a narrow trench, for weapons that go through things), **The
Brute** (one big, slow, tough monster), **Surrounded** (they rise out of the dust all round you), **Hiding** (they
wait behind rock walls you cannot shoot through straight), **Far away** (glowing monsters up on rock pillars across a
wide crater), **Keep moving** (a fast pack chases you round a ring track; the Quartermaster also gets a plain pistol
for its trick) and **Wave after wave** (three waves, each bigger, for weapons that build up). Which weapon gets which
is in moon-trial-design.md; a weapon's `trial` in wonders.json changes it. Win, and you come home, pay the 100 emeralds, and keep the weapon. Lose
(time runs out, or you go down up there, which is not a real down), and you come home with your old gun and your
emeralds exactly as they were. Trying again the same day costs 10 emeralds more; the next day it is the usual
price. Nothing can be lost on the moon: your inventory is saved before you go, and a crash, a disconnect or a server
restart mid-trial gives it all back the next time you join. Eclipse weapons made before this need no trial. The
hidden handicap gives more time and fewer, weaker monsters.

The moon itself: a black sky thick with stars, and the Earth hanging over the craters, dark and split by glowing lava
cracks, with a thin red ring of light around it (the globe underneath is "Sun, Earth and Moon" by Umplix,
CC0, from OpenGameArt, darkened and cracked by tools/make_moon.py; see tools/cc0/README.txt). Everything weighs less there: jumps go higher, falls are slow, and
nothing is hurt by a fall. The ground is **Regolith** over **Moon Rock**, two new blocks that break into **Moon Dust**,
and any Moon Dust you gather comes home with you (it does nothing yet: it is for amulets and the like later). An
invisible wall rings each crater, and anyone who somehow gets past it is put back where they began. Each visit builds
the crater fresh, so whatever was broken last time is whole again. Just outside the wall lies a crashed flying saucer
with its crew: green aliens run through by shards of their own ship, and one head on a pike (the saucer, the Impaled
Alien and the Alien Head on a Pike are props, in the creative menu with the others). Back on Earth, the same fate
for the night's own: an **Impaled Corpse** on a stake and a **Head on a Pike** now turn up by the Old Road (the head
in the Cemetery too), and now and then a **Row of Pikes** stands beside the road. Unlike the aliens, these bleed. Settings: `moonTrials`,
`trialSeconds` (the Rush, and any kind not listed), `trialKindSeconds`, `trialRetryExtra`, `trialNightMargin`,
`trialRushMonsters`, `trialBruteHealth`, `trialSidearm`, `moonGravityLoss`. An op can try any crater with the held gun,
free: `/nb debug trial <kind>`. The moon is a world of its own (a dimension), so a
single-player world shows Minecraft's "experimental settings" warning once when first opened with 0.146.0; press
Proceed, and it is not asked again. Servers do not show it. F also now works on the Eclipse Nexus with a gun in
hand (it was missing from TaCZ's list of blocks F can use).

**The Toll Bridge: the Tollkeeper's own arena, in the guardians' realm (0.146.0).** The first of the guardians'
new arenas, and the first place in the **guardians' realm**: a world of its own where it is forever the last of the
light, the sky going dark over a blood-red void, with nothing in it but the guardians' arenas. Under a newly built
Tollkeep, the vault no longer wakes anything: a stair winds down from it, inside a stone tower hanging under the
island, and at its foot a mist lies. Step into it (by day; by night it lies still) and you are in the realm, at the
foot of the same stair in a gatehouse, and out of the gatehouse runs a great bridge over nothing (fifteen blocks
wide, forty long) to a dark gatehouse at the far end. **The Tollkeeper** waits at the toll gate halfway along, a
creature of his own now: tall and gaunt in a long coat and an iron hat, a tarnished coin for a face, a toll box on
his chest, a striped toll pole and a chain with a padlock. Walking through the mist in the gatehouse's mouth starts
the fight, by day only (not in the last minute before nightfall, and the night waits while a fight is on; so does the Coil, if it is
hunting that structure: its countdown stops at a minute until the fight is over, and no fight begins in its last ten
seconds, 0.179.0): his name,
his bar, a sting and his own music ("The Toll"). Anyone can come down later to help; nobody inside gets back out
through the mist until it ends. He has three moves, each marked on the ground before it lands so it can be stepped
out of: a **chain sweep** (an arc in front of him), a **pole slam** (a ring) and a **charge** down the bridge (a
lane), after which he stands winded. The job for anyone: shoot or right-click a **toll bell** (one near each end) and he
turns and stamps off towards it, and while he does, hits on his back count for half again as much. He picks someone
else to go after every so often, so everyone gets a turn. At half health he roars: from then on he is quicker and
sweeps twice, his music goes up a gear, his husks come out of the far gatehouse, and the bridge's edges crumble into
the void a stretch at a time (cracks and dust two seconds before). Downs and revives work as at night (the marker is
on the bridge). Fall off and you are caught: back at the mist, down. If everyone inside is down, the team **falls
back**: all wake at the mist with a little health, the bridge is whole again and so is he. Beat him and his toll is
yours: the vault chest stands where he did, with the key and the stars as before. A lodestone in the near gatehouse
takes you back up to the keep's yard, and any Sentries you set down in the realm come back with you, packed up. When
night comes, anyone still in the realm is sent up to the keep. Nothing in the realm can be broken or built on, and
worn gear does not work there; Sentries can be set down as anywhere. Keeps built before 0.146.0 keep their old vault
fight, and so does a keep with water or lava where its stair would go. Settings: the structure's `arena`
("toll_bridge"), `arenaHealth`, `arenaHealthPerNight`; and `arenas`, `arenaHealthPerPlayer` (+60% for each player at
the start beyond the first), `arenaNightMargin`, `arenaRetreatHealth`, `arenaRetargetSeconds`,
`arenaLuredDamageMult`, `arenaBellSeconds`, `arenaHelperSeconds`, `arenaHelperSecondsPhaseTwo`, `arenaHelperMax`,
`arenaHelperEmeralds`, `arenaCrumble`, `arenaPhaseTwoPitch`, `tollSweepDamage`, `tollSlamDamage`, `tollSlamRadius`,
`tollChargeDamage`, `tollChargeLength`, `tollChargeSpeed`. The realm is a world of its own (a dimension), like the
moon. For testing, an op can give the nearest structure the Toll Bridge (or make a beaten one ready again) with
`/nb debug arena`, and set their own self-revives with `/nb debug revives <n>`. Everyone needs 0.146.0 (it will not
join a 0.145.0 game).

**The Sunken Nave: the Sexton's own arena (0.146.0).** The second of the guardians' arenas, under a newly built
Hollow Chapel in the Cemetery, down the same stair and through the same mist into the guardians' realm. Past the
gatehouse lies a buried cathedral nave, huge and dim: two rows of tall pillars (two broken off), a few pews by the
door, open coffins standing in niches along the walls, barred red windows high up with the realm's dusk behind them,
old graves set in the floor, a black runner down the middle to a smashed altar under a round red window, and over
the middle of it all a giant bronze **bell**, hanging on rotten chains. **The Sexton** waits before the altar, a
creature of his own: hunched and long-armed in a ragged black cassock, a pale long face with two pins of cold light
for eyes in a pointed hood, candle stubs burning on his shoulders, a grave-digger's spade and a lantern with a blue
light in it. His own music too ("Grave Light", a funeral waltz with the great bell in it). His moves, each marked
first: a **spade sweep** (an arc), the **grave light** (a pale blue lane on the floor, then a cold light rolls slowly
along it, striking and slowing anyone it passes; pillars and the fallen bell stop it), and **the raising** (he drives
his spade into the floor, the graves he calls glow, and his dead climb out). The job for anyone: **light the four
candle stands** along the walls (right-click; unlit ones twinkle so they are easy to find). When all four burn, his
risen dead crumble, he cowers from the light for a few seconds (hits count for half again as much), and he can raise
no more until the candles gutter out half a minute later; then light them again. At half health he goes back to his
altar and **cuts the bell down**: its shadow spreads on the floor under it for three seconds (get out from under it),
then it crashes down and stays there as a great piece of cover, the lamps die and the candles go out, so the nave is
dark but for the candles you light again. From then on he is quicker. Everything else is as on the Toll Bridge: the
mist, downs, falling back (the bell goes back up, the lamps come on again), the prize chest where he stood, the
lodestone back up to the chapel's yard. Chapels built before 0.146.0 keep their old vault fight. Settings: the
structure's `arena` ("sunken_nave"; existing settings files get it on the Hollow Chapel), and `sextonSpadeDamage`,
`sextonBeamDamage`, `sextonBeamLength`, `sextonBeamSpeed`, `sextonBellDamage`, `sextonCandleSeconds`,
`sextonCowerSeconds`. Any arena can go under any kind of structure: `/nb debug arena sunken_nave` (or `toll_bridge`,
or `root_hall`) gives the nearest structure that one, or turns the one it has into it, for testing (`crucible` too).

**The Root Hall: the Old Gardener's own arena (0.146.0).** The third of the guardians' arenas, under a newly built
Overgrown Glasshouse in the Sunken Garden. Past the gatehouse lies a vast cavern held up by the roots of something
enormous: a dead giant tree in the middle with its bare branches spread under the roof, thick roots coming down from
above like pillars, shafts of pale light falling through cracks in the roof onto little patches of flowers, glowing
berries hanging in the dark, and shallow water over half the floor, where his drowned dead climb out. **The Old
Gardener** waits in front of his tree, a creature of his own: tall and stooped under a rotten straw hat, a face of old
bark with two pale green lights deep under the brim, a long coat gone to moss with roots trailing from its hem,
mushrooms growing on his shoulders, roots for fingers and a rusted rake. His own music too ("Root and Rot": marimba, a
breathy flute, log drums, creaking wood and dripping water). His moves, each marked first: a **rake sweep** (an arc),
**sinking into the roots** (he is gone, and nothing can hurt him; an orange ripple follows someone across the floor,
stops, and he bursts up there), **spore clouds** (green rings on the floor, then clouds that hang there for a while and
sting anyone standing in them) and the **grabbing roots** (a ring under someone; still in it when it closes and the
roots hold you, for five seconds or until a friend right-clicks the roots away). The job for anyone: **the three
sprinkler valves** (right-click each lever by the walls; shut ones twinkle). A running valve rains on its part of the
hall for 25 seconds: it washes his spore clouds away and no new ones can settle there. All three running at once soak
him: he stands spluttering for a few seconds (hits count for half again as much). At half health **the tree wakes**:
its eyes open, and from then on its roots crawl across the floor towards one of you every few seconds, down a marked
path, striking whoever is in the way and staying a while as low walls before they wither. He is quicker then, and his
spores and roots go after more of you at once. Everything else is as in the other arenas. Glasshouses built before
0.146.0 keep their old vault fight. Settings: the structure's `arena` ("root_hall"; existing settings files get it on
the Overgrown Glasshouse), and `gardenerRakeDamage`, `gardenerEmergeDamage`, `gardenerSporeDamage`,
`gardenerSporeSeconds`, `gardenerGrabSeconds`, `gardenerRootDamage`, `gardenerRootSeconds`, `gardenerValveSeconds`,
`gardenerSoakSeconds`.

**The Crucible: the Furnace Master's own arena (0.146.0).** The fourth of the guardians' arenas, under a newly built
Great Furnace in the Foundry. Past the gatehouse lies a deep foundry hall of soot-black stone: a round pit of molten
iron in the middle behind a high iron rail, an iron catwalk round it, a great ladle hanging over it from a crane, furnaces
glowing in the walls and molten iron behind barred windows high up. Across the floor run **channels**: every few
seconds one starts to glow (sparks and a warning hiss: keep off it!), fills with molten iron for a few seconds, and
cools to safe floor again. **The Furnace Master** waits beyond the pit, a creature of his own: huge and broad,
bare-chested and scarred by burns in a scorched leather apron with embers caught in it, an iron smith's mask with one
glowing slit, a little furnace chimney smoking on his back, and a great sledgehammer. His own music too ("Hammer and
Slag": an anvil keeping time, bellows breathing, low brass and a choir). His moves, each marked first: the **hammer
slam** (a ring where it will come down), **thrown slag** (rings where the gobs will land; they set you alight and leave
a little molten iron there for a while) and **kicking the crane** (the ladle runs out along its rails until it hangs
over someone, a ring on the floor under it, and after a moment it tips and pours). The job for anyone: **the two
valves**, one on each side wall. Right-click a valve's lever to shut it; when both are shut at once, steam bursts out:
the channels cool (and stay cool for a while), any molten iron on the floor sets, the ladle runs back over the pit,
and he staggers in the steam for a few seconds (hits count for half again as much). Each valve springs open again after
20 seconds. At half health **the crane's chain snaps**: the ladle's shadow on the pit, then it falls in with a great
wave of heat (keep back from the rail!). After that the channels fill more often, and every so often he glows
**white-hot**: hits count for more then, but standing close scorches you. Everything else is as in the other arenas.
Great Furnaces built before 0.146.0 keep their old vault fight. Settings: the structure's `arena` ("crucible"; existing
settings files get it on the Great Furnace), and `furnaceHammerDamage`, `furnaceSlagDamage`, `furnacePourDamage`,
`furnaceHotBurn`, `furnaceHotSeconds`, `furnaceHotEverySeconds`, `furnaceChannelSeconds`,
`furnaceChannelSecondsPhaseTwo`, `furnaceValveSeconds`, `furnaceCoolSeconds`, `furnaceSteamSeconds`.

**The Belfry: the Bellringer's own arena (0.146.0).** Under the Wayside Chapel on the Old Road. Past the gatehouse lies
the inside of a great bell tower: grey stone walls open to the dusk in tall railed arches, a floor of old boards and
beams, a dark roof, and hanging over the middle on its beams a huge cracked bronze bell. In the four corners hang smaller
bells on posts, ringing by themselves in the wind. **The Bellringer** is a creature of his own: tall and gaunt in a
ragged grey robe, his head a cracked bronze bell with two pale lights deep in its mouth and its clapper hanging out like
a tongue, bell ropes wound round his long arms. His own music too ("The Last Peal": eight bells ringing rounds and
changes over a choir, the great bell underneath). His moves, each marked first: **the toll** (a ring round him: he
strikes his own head and it rings out, pushing you away), **the rope lash** (a lane: whoever it catches is hauled in to
him) and **falling bells** (rings where small bells will crash down; the fallen bells stay a while and are in the way,
or are cover). The job for anyone: **wrap the corner bells**. Right-click a corner bell to wrap it in cloth so it stops
ringing; when all four are quiet at once he staggers, clutching his head, for a few seconds (hits count for half again
as much). The cloths slip off after 25 seconds. At half health **the great bell starts to toll by itself**: a marked
moment, then a ring-shaped wave rolls out across the floor, hurting whoever it catches on the ground and pushing them
outward, so jump it or be far off. He drops more bells at once then too. Settings: the structure's `arena` ("belfry";
existing settings files get it on the Wayside Chapel), and `bellTollDamage`, `bellLashDamage`, `bellDropDamage`,
`bellWaveDamage`, `bellFallenSeconds`, `bellTollSeconds`, `bellWrapSeconds`, `bellStaggerSeconds`.

**The Grave Pit: the Grave Warden's own arena (0.146.0).** Under the Warden's Keep in the Cemetery. Past the gatehouse
lies a walled graveyard open to the sky: rows of graves with their headstones in the earth, lantern posts, dead trees, a
gravel path down the middle, and over a ring of tuff in the middle a gallows-like gantry with a great iron cage hanging
from it on chains. **The Grave Warden** is a creature of his own: a hulking gaoler in a heavy mourning cloak and a
rusted cage of a helm with two cold lights inside it, a whole tombstone strapped to one arm as a shield and a long iron
grave hook in the other. His own music too ("The Long Watch": a slow march of heavy boots and chains, a low horn,
lanterns creaking). His moves, each marked first: **the hook sweep** (an arc in front of him), **the shield bash** (a
lane, then he charges a few steps along it) and **the stamp** (a lane, then headstones burst up out of the ground along
it one after another, knocking you up; they stay a while). The job for anyone: **drop the cage on him**. When he
stands in the ring under the cage (it sparkles and says so), pull either of the two levers on the gantry's posts: the
cage drops, and he is caught in it for a few seconds (hits count for half again as much; shoot through the bars). Anyone
standing under it is pushed out first, so it never lands on a player. Then the cage winds back up and needs a little
while before it can drop again. At half health **the graves start to open**: a grave near someone is marked, then
opens, hurting whoever is on it and letting something out; an open grave slows you and hurts a little while you stand
in it, and closes again after a few seconds (pushing you up out of it). His headstones come in two lanes then.
Settings: the structure's `arena` ("grave_pit"; existing settings files get it on the Warden's Keep), and
`wardenHookDamage`, `wardenBashDamage`, `wardenStoneDamage`, `wardenGraveDamage`, `wardenStoneSeconds`,
`wardenCageSeconds`, `wardenCageRearmSeconds`, `wardenGraveSeconds`, `wardenGraveOpenSeconds`.

**Guardians fight in thirds, with a guard to break (0.181.0).** A guardian's bar now comes in thirds (it has six
notches, so the thirds are easy to see). At two thirds and again at one third he **guards**: the bar turns white and says
what breaks it ("GUARDED: ring both toll bells, quickly"), and nothing gets through, guns and all (hits ring off him with sparks).
Only the arena's job breaks the guard: both toll bells, the four candles, the three sprinklers, both valves, the four corner
bells, or the cage. Then he staggers, and for six seconds every hit counts double. The room's change that used to come
at half health now comes once he is over the first stagger, with a roar; a second roar starts the last third. While he
guards, his helpers keep coming, every six seconds. He has much more health (1000, and 60 more for every night, where it
was 400 and 25; still +60% for each player beyond the first), and his hits count half again as much and are no longer
capped like a night monster's were (that cap kept every hit of his near 5, whatever the move). An Insta-Kill does not
touch him. **The order matters:** each guardian beaten before makes the next one have 20% more health (for two of them);
from the second on his moves come in pairs (one straight after the other) from the middle third, and in the last third
for the first one; from the third on his hits count 20% more and his helpers come in twos; from the fourth on his
warnings are a quarter shorter from the middle third (the last third for the others). A **self-revive** in a fight now
gets you up where you went down (it was back at the mist), or at the mist if you fell. Each arena's own last-third change,
a harder job the second time, weak points and the rest are still to come, one guardian at a time. Existing settings
files get the new health (config version 76). Settings: `arenaGuards` (`false` brings back the old fights),
`arenaStaggerSeconds` (6), `arenaStaggerMult` (2), `arenaGuardHelperSeconds` (6), `arenaDamageMult` (1.5),
`arenaOrderHealthStep` (0.2), `arenaOrderHealthSteps` (2), `arenaOrderDamageMult` (1.2); the structure's `arenaHealth`
and `arenaHealthPerNight`. `/nb debug guardianorder <beaten>` makes the fights count that many guardians beaten before
them.

**The Tollkeeper, finished (0.181.0).** The first guardian built all the way to the new plan, and the one to playtest.
*His guard:* hunched over his toll box, arms locked across it. Ringing one toll bell no longer breaks it: it takes
**both bells, one soon after the other** (within 10 seconds, 8 the second time), so a team splits up, one to each end
of the bridge, or one player runs for it ("Ring the other within 10 seconds!"). A single bell still turns him (his back
counts half again as much) when he is not guarding. *His weak point:* winded after a charge, he stands a moment longer,
and his **toll box hangs open** (its lid falls, his takings glint, a gold sparkle): hits on it from in front count two
and a half times. *Shoot it:* the toll gate now has a **striped pole** raised across the way, hung from the booth by a
chain with a **counterweight**. Shoot the counterweight (it glints now and then) and the pole creaks (its lane marked
red), then crashes across the deck: 5% of his health and a 3-second stagger if he is under it, a hurt for anyone else
who is, and a low wall until it is raised again 25 seconds later. Guns only: it is the grown-ups' job while the
smallest player runs for the bells. *His follower with a job:* every 18 seconds a **Coin-Bearer** comes walking to him,
glowing gold, a sack in hand and a gold helmet on, fighting nobody. If it reaches him, his toll is paid: he heals 6%
(never past the top of the third of his bar he is in). From the third guardian on, two can be about. *The toll is due*
(from the middle third, every 25 seconds or so): a **gold ring** follows someone for two and a half seconds with a
chime, and when it comes due its hit (5 for every player in the fight) is shared out among everyone standing in it.
Alone you take it all; get together. *Warnings from the world:* chains rattle and dust falls before his sweep, coins
hop on the stones where his pole will come down, the stones crack along the way he will charge; from the fifth
guardian on, these are all the warning there is in his last third. *His last third:* the bridge **cracks right across
in two places**, and three seconds later breaks there: two gaps two blocks wide, a jump apart, three stretches with a
bell on each end one. When whoever he is after is across a gap, he **leaps it**: a crouch, a red ring where he will
come down, then down hard. Ringing a bell across a gap brings him over too. Everything is mended after the fight.
**For everyone, in every fight:** marks on the ground are now red (get out of them); a gold ring means get together; a
**violet eye** over your head, with a sound only you hear, means he has just picked you. Settings: `tollWindedTicks`
(30), `tollWeakMult` (2.5), `tollBellWindow` (10), `tollBellWindowSecond` (8), `tollDueDamage` (5), `tollDueRadius` (3),
`tollDueSeconds` (25), `tollPoleDamage` (6), `tollPoleShare` (0.05), `tollPoleStagger` (3), `tollPoleRearmSeconds` (25),
`tollBearerSeconds` (18), `tollBearerHeal` (0.06), `tollLeapDamage` (9).

**The Sexton, finished (0.188.0).** The second guardian built to the Tollkeeper's plan; his fight is about light and dark.
*His guard:* bent low behind his lantern, cold light turning round him. It goes out over the nave as he raises it and
snuffs every candle; lighting **all four candle stands** breaks it. The second time each candle burns for only 22 seconds, so
all four have to be lit within that. *His weak point:* he **swings his lantern like a censer**, three wide arcs from side to
side (stand off, or step to the side it has just left): it blazes while he does and hangs open a moment after, and hits on
it from in front count two and a half times. *Shoot it:* four **wax chandeliers** hang down the middle of the nave. Shot,
one creaks, then pours burning wax: 5% of his health and a 3-second stagger if he is under it, and a pool that burns for
14 seconds, in whose light his dead cannot stand. It is ready again after 25. *His follower with a job:* a **Snuffer**, robed
and glowing, slips out of a coffin whenever a candle burns and goes to put it out; it fights nobody. *His hold* (from the
middle third): a **bright thread** from his lantern to someone, drawn tight over three seconds; get something solid between
(a pillar, the fallen bell) or get far off, and it snaps. *Warnings from the world:* grave dirt spills where his spade will
pass, frost creeps ahead of the grave light. *His last third, the last rites:* his own lantern goes out, and all the light
there is comes from the candles and burning wax. Out of it he is only a pair of eyes and hits on him count half; in it, or
while he is doing something with his lantern, he is seen, and they count a quarter more.

![The Sexton swinging his lantern, his hold on someone, burning wax, and his eyes in the dark](docs/guardian_sexton.png)

Settings: `sextonSwingDamage` (5), `sextonSwingSeconds` (14), `sextonWeakMult` (2.5), `sextonTetherDamage` (9),
`sextonTetherLength` (16), `sextonTetherSeconds` (22), `sextonGutterSeconds` (22), `sextonWaxDamage` (5), `sextonWaxShare`
(0.05), `sextonWaxStagger` (3), `sextonPoolSeconds` (14), `sextonWaxRearmSeconds` (25), `sextonSnufferSeconds` (16),
`sextonDarkMult` (0.5), `sextonLitMult` (1.25).

**The Old Gardener, finished (0.188.0).** The third; his fight is about ground that will not stay the same. *His guard:*
he shuts himself up in a **cocoon of old bark**, only his eyes looking out, and only his spores and roots go on. **All three
valves** running at once open it. The second time, **roots grow over the valves** first: four shots or tugs clear each one.
*His weak point:* the **mushrooms on his shoulders** swell up huge before his spores fly. Hits high on him then count two and
a half times, and three of them **burst the lot on him**: no spores, and a 3-second stagger. *Shoot it:* the four **cracks in
the roof**. Shot, one groans and comes down: 5% of his health and a stagger if he is under it, and pale light four blocks
wide that stays, where flowers come up and **no root of his can grow**: not the grabbing ones, not the crawling ones. *His
follower with a job:* a **Root-Crawler**, a knot of roots on thin legs, goes to a running valve and chokes it shut. *The seed*
(from the middle third): a **gold ring** on someone, its hit shared among everyone in it. *Warnings from the world:* the
ground heaves where something will come up. *His last third:* the **hall floods** from his tree outwards, all but the lit
ground, and wherever he comes up a **wave** runs out over the water: jump it, or stand on dry ground.

![The Old Gardener's mushrooms swelling under his tree, his bark cocoon, and the flooded hall with its lit ground](docs/guardian_gardener.png)

Settings: `gardenerWeakMult` (2.5), `gardenerBurstHits` (3), `gardenerBurstStagger` (3), `gardenerShareDamage` (5),
`gardenerShareRadius` (3), `gardenerShareSeconds` (26), `gardenerRubbleDamage` (6), `gardenerRubbleShare` (0.05),
`gardenerRubbleStagger` (3), `gardenerLightRadius` (4), `gardenerCrawlerSeconds` (16), `gardenerCoverHits` (4),
`gardenerWaveDamage` (5).

**The Furnace Master, finished (0.188.0).** The fourth; his fight is about timing. *The forge beat:* three hammer blows a
second apart, near, further, furthest, each band of floor marked before it is struck: stand off, step in, stay in. *His
guard:* **white-hot all through**, burning whoever is close; shutting **both valves** breaks it. The second time one valve is
out **on the catwalk**, where the pit spits every few seconds. *His weak point:* after his great slam the hammer sticks for
two seconds and the **chimney on his back** roars: hits from behind count two and a half times. *Shoot it:* when his **ladle**
is out over the floor, a shot brings it down where it hangs: 8% of his health and a 4-second stagger if he is under it; it is
hung again after 22 seconds. *His follower with a job:* a **Stoker** carries coal to the pit; each load brings the channels on
a second sooner. *He is coming for you* (from the middle third): the eye over someone, then he charges them white-hot for
five seconds: run, best of all under his own ladle. *Warnings from the world:* embers in the floor before a blow, iron dripping
under the ladle. *His last third:* the crane gives way, the ladle goes into the pit and **the pit overflows**; only islands of
floor stay safe. Both valves set the iron hard for a while.

![The Furnace Master's ladle, his white heat with a Stoker behind him, the overflowing pit, and the hall mended](docs/guardian_furnace.png)

In the guardians' arenas the flames of being on fire now stay low on the screen, so they never hide the fight.

Settings: `furnaceWeakMult` (2.5), `furnaceForgeDamage` (5), `furnaceChaseSeconds` (5), `furnaceChaseEverySeconds` (24),
`furnaceChaseSpeed` (1.75), `furnaceLadleShare` (0.08), `furnaceLadleStagger` (4), `furnaceLadleBackSeconds` (22),
`furnaceStokerSeconds` (20), `furnaceStokeMax` (4), `furnaceSpitSeconds` (4).

**The Bellringer, finished (0.188.0).** The fifth; his fight is about rhythm. *The beat:* he keeps time with a deep knock (and
a small one between), and every blow of his lands on it; it quickens with each third. *The skipping rope:* he swings both ends of
his bell rope round over the floor, and it passes under everyone once a beat, five times: jump it, or stand well back. *His
guard:* his head rings and nothing gets through; **wrap all four bells** to break it. The second time the cloth slips off
sooner. *His weak point:* before he tolls, the **clapper** swings out of his bell of a head: hits on it count double, and three
stop the toll and leave him reeling. *Shoot it:* small bells hang from **rotten beams**; one shot sends a bell down, and on his
head it takes 5% of his health. *His follower with a job:* a **Ringer** climbs in and pulls the cloth off the bells. *It tolls
for you* (two players or more, from the middle third): a gold ring round someone; stand in it together and the hit is shared.
*Warnings from the world:* dust jumping on the boards, dust sifting down where a bell will fall. *His last third:* the **great
bell falls**, and he goes to it and rings it: three waves over the floor to jump.

![The Bellringer's skipping rope, his clapper out before a toll, and ringing the fallen great bell](docs/guardian_bellringer.png)

His beat is his own, at the pace of the fight's music; it is not locked to the song, which starts at its own moment for each
player.

Settings: `bellBeat` (26 ticks), `bellBeatFaster` (3), `bellWeakMult` (2), `bellClapperHits` (3), `bellRopeTurns` (5),
`bellRopeDamage` (3), `bellWrapSecondsLater` (12), `bellWrapSecondsAlone` (18, for one player), `bellBeamShare` (0.05),
`bellBeamStagger` (2), `bellBeamBackSeconds` (25), `bellRingerSeconds` (20), `bellKnellSeconds` (30), `bellKnellDamage` (5),
`bellRingSeconds` (14).

**The Grave Warden, finished (0.188.0).** The sixth; his fight is about baiting. *His charge:* the violet eye over someone,
then he runs at them in a straight line. Baited into a **headstone, a post or a wall**, he is dazed, bent double; baited over
the **dark ring**, he stumbles right under the cage. *His weak point:* the **padlock at the back of his helm**, open while he is
dazed or caged: hits from behind count two and a half times. *His guard:* the tombstone shield; **the cage** breaks it, and the
second time it takes **both levers** within ten seconds. *Shoot it:* **gibbets** hang round the yard; a shot drops one, and on
him it takes 6% of his health and staggers him for three seconds. *His follower with a job:* a **Keyman** climbs out of a grave,
lets him out of the cage early and pushes a held lever back up. *The dead reach for you* (two players or more, from the middle
third): a gold ring; stand in it together. *Warnings from the world:* the earth crumbles along the way a blow will go. *His last
third:* **rows of headstones** rise round the yard, and again closer in; outside them the dead take a little of you each second.
A gap toward the porch always stays open, so nobody is shut in or out.

![The Grave Warden's charge, dazed with his lock open, the ring and the gibbets, and the rows closing in](docs/guardian_warden.png)

Settings: `wardenRushSeconds` (13), `wardenRushDamage` (6), `wardenRushLength` (20), `wardenDazeSeconds` (3.5), `wardenWeakMult`
(2.5), `wardenGibbetShare` (0.06), `wardenGibbetStagger` (3), `wardenGibbetBackSeconds` (30), `wardenLeverSeconds` (10),
`wardenKeymanSeconds` (22), `wardenShareSeconds` (32), `wardenShareDamage` (5), `wardenRowSeconds` (35), `wardenOutsideDamage` (2).

**A guardian's blows land when they say (0.188.0).** Every guardian's marked blows went through the rule that turns a night
monster's hit into a slower swing: they landed about 0.4 seconds late, with one fixed damage whatever the move, without their
knock, and on one player only. Now each lands on its mark, with its own damage and push, on everyone who is in it.

**Lava from the Foundry, water from the Sunken Garden (0.146.0).** Each zone has a new destination with a merchant who
is always there. **The Tapping Floor** (the Foundry, from night 4): the last furnace still tapped, a tall brick stack
with its runner of lava behind iron bars and a step up (nobody walks into it by accident), lava cauldrons beside it, and
the keeper selling through the barred window of his hut: Lava Bucket 10, Fire Resistance 10, Obsidian (4) 12, Flint and
Steel 4, Campfires (2) 5, Polished Blackstone (32) 5, Healing 12. **The Pump House** (the Sunken Garden, from night 2):
a little brick pump house over the old well, a long trough in front of it that spills off down a mossy channel, the
keeper at the door: Water Bucket 4 (the cheapest anywhere), Cauldron 6, Sponge 10, Packed Ice (8) 8, Kelp (16) 3,
Water Breathing 8, Healing 12. Lava and water side by side still make cobblestone, and fire still spreads. Existing
settings files get both places (config version 55).

**The Foundry's molten metal is lava (0.180.0).** The props that spill molten metal (the Spilled Crucible, the Great
Ladle, the Ember Furnace's mouth, the Mould Tray's last ingot, the struck blades and the Smokestack Stump's embers), and
the Grinder's trough, show the game's own animated lava at full brightness: they glow in the dark like a lava pool, and
the Nightblock shader gives them the same drifting crust and glow it gives real lava (`tools/lava_faces.py`).

**The Grinder and Gravecrete (0.180.0).** A coal-fired Grinder stands in the yard of the Tapping Floor, three blocks by
three and taller than a man: a trough of lava and a firebox glowing behind a grate, an iron housing banded in copper with
a brass control panel, a hopper on top where two shafts of interlocking cutter discs wait, a ram on a frame over them, a
flywheel on its side, a chute, and two copper smokestacks. It is one animated model (made in Blender, `tools/grinder`). It
is cold and still until someone holds coal at it and holds F: 4 coal (or charcoal; a coal block counts as nine) fire it for everyone until nightfall: its shafts turn, its ram
thumps, its lamp lights and its stacks smoke. At night its fire is out. While it runs, hold a stack of blocks at it and hold F: it eats the stack with a shudder, and every 8 solid blocks come back
as one **Gravecrete**, dark cement packed with chips of bone, twice as hard as stone to blow up or for monsters to claw
through. Slabs, dirt, sand and gravel count half; what is left over toward the next one is kept for your next go. Wood it
spits back out, and it takes none of the mod's own machines or props. Settings: `grinder` (off: no Grinder),
`grinderCoal`, `grinderBlocks`. Until it is fired, and all night, it looks
cold too: dark slag in the trough instead of lava, dead coals, the panel and lamp off, and no light from it.

**The Cartridge Press (0.183.0).** In one side room off the Crypt's passages stands a press of stone and terracotta: a ram
on a great screw under an iron beam, a skull on the beam, a pot of molten copper behind, and an open coffin half full of
rounds in front. Hold F at it and it turns **copper ingots into ammo**. With a gun in your hands it feeds that gun, with
anything else in them the emptiest gun you carry; the copper can be anywhere in your pack. The screw winds up, the
skull's eyes light, the ram slams down and rounds roll out into the coffin. Each stamp takes 4 ingots and gives a quarter
of that gun's full reserve, so 16 fill an empty one; keep holding and it stamps again, until the gun is full or the
copper runs out. It works by day and by night. Raw copper has to be smelted first. A card marks it on the map when its room
opens, and if the Coil eats that room the Crypt's next passage has a new one. A Crypt that was already open gets one with its next passage too.
It is one animated model (made in Blender, `tools/press`).

Three more stand in the other zones: the same machine in that zone's colours, for a dearer metal that gives more a stamp.

| Metal | Where | A stamp takes | and gives | An empty gun |
|---|---|---|---|---|
| Copper | a side room of the Crypt | 4 ingots | a quarter of a full reserve | 16 |
| Iron | the Foundry's Casting Hall | 4 ingots | a third | 12 |
| Gold | the Cemetery's Chapel of Rest | 4 ingots | half | 8 |
| Diamond | the Sunken Garden's Pump House | 4 diamonds | half | 8 |

Since 0.189.0 diamonds stamp like gold: by the late game players have stacks of diamonds, and it is ammo that is precious.
Bought metal is bought bullets, so no shop sells it cheaper than a wall refill: copper ingots (8 for 8 emeralds) at the
Foundry's Tinker's Stall and the Old Road's Stand and Deliver, never in the Crypt; gold at 6 for 12 and 8 for 16. And near
the bottom of any source block, in every ring, now and then it gives copper ore (`sourceDeepCopper`, 0.08), so copper can
always be had for the Crypt's keys.

![The four presses where they stand](docs/press_places.png)

Each has a place built round it (0.186.0): in the **Crypt** a shrine of skull shelves, a worn copper aisle leading in from the
passage; in the **Casting Hall** it ends the casting line, the tipped ladle's channel running into it, the crane over it and
rails leading away; at the **Chapel of Rest** the breach in the nave is now the arch into a side chapel, a gold window over the
press; at the **Pump House** a great water wheel, always turning in the overflow, drives it. None of it can be broken. (Code: `PressPlaces`; in a map the
`press` marker's `setting` is `casting_line`, `side_chapel` or `water_wheel`, and without one the press stands bare.)

They come with those places, so one that has already drifted in stays without.

**Props that move (0.186.0).** 62 of the props have something on them that moves: signs, cages, lanterns, bells and the crane's hook
swing; candle flames flicker; ravens and the scarecrow look about; the bellows breathe; valves turn; willow strands and vines sway;
fingers twitch; lids rattle; eyes blink in the drains. Stone ones stay still. It is only looks: what they bump into does not move.

![The water wheel and six of the props that move](docs/moving_props.gif)

Which piece moves, and how, is the table at the top of `tools/make_moving_props.py`. Run it after any tool that draws props: they write
each prop whole and this one takes the moving pieces out again. `PropMotionClient` draws them. A press takes only its own metal, and raw
iron and gold have to be smelted too. In a destination's map it is a `press` marker with a `metal` (copper, iron, gold,
diamond) and a `facing`. Settings: `press` (off: none is built), `pressCopper` and `pressShare`, and the same for the others:
`pressIron`, `pressIronShare`, `pressGold`, `pressGoldShare`, `pressDiamond`, `pressDiamondShare`.

**Streams over the void stop (0.146.0).** Water or lava that runs over an island's edge no longer falls for ever into
the void. A stream falls at most 8 blocks; if there is nothing to land on within 32 blocks below it there, it stops and
its end breaks up into spray (mist and drips, or embers and smoke). With something in range below (a lower island, a
ledge) it falls on and lands as ever, so waterfalls between islands still work. Only in the islands' world. Settings:
`fluidFallLimit` (8; 0 falls for ever, as in vanilla) and `fluidLandingRange` (32). This is the mod's first Mixin
(`nightblock.mixins.json`, one small hook into how a fluid spreads downward).

**The way down opens only the proper way (0.146.0).** Under a structure with an arena, the mist at the foot of the stair
lies still until the vault's hatch has been opened as the place asks: the keep's cracked brick dug, the chapel's bell
rung, the foundry's three levers pulled (the glasshouse's hatch under the azalea is open from the start). Digging into
the vault or the stair from the side gets you nowhere ("The mist lies still..."), and the chapel's slab and the
foundry's iron plate cannot be dug out while they are shut. Ringing the bell of a chapel with an arena no longer wakes
the old guardian in its vault.

**Three kinds of Sentry Gun, and nights that fill up faster (0.139.0).** The Sentry Gun now comes in three kinds on
the same tripod, each with its own head. The **Rattler** (green gatling barrels; the old Sentry, 70 emeralds) fires
quick light shots and swings to the next monster at once - best against swarms like Eyeball Bats. The **Thumper** (one
fat gold-banded barrel, 70) fires slow, heavy shots that go through most of an armoured monster's armour and knock
monsters back. The **Lobber** (a blue mortar tube, 90, from night 8) lobs shells up to 28 blocks over walls and blasts
everything within 3 blocks of where they land, but cannot hit anything nearer than 7 blocks; its shells blow up soft
blocks - dirt, grass, sand, wood, your own wooden walls too - but never within 3 blocks of a player or a Sentry, never in
shops or houses, and the blocks drop as items. On one plain monster the Rattler and Thumper do the same damage a second;
what changes is what each is good against, so a mix beats three of one. Ammo, emerald refills, iron mending, health and
the five upgrades are as before (the upgrades scale with the kind). Sentries already standing become Rattlers, and the
shop's Sentry Gun becomes the Rattler at your price, with the other two after it. All their numbers are in
`settings.json` under `sentryKinds` (and `lobberBlockRadius`, `lobberSafeRadius`, `lobberBlockDrops`).
Monsters also come in 8% faster each night than on night 1, up to three times as fast (`spawnRatePerRound`,
`spawnRateMax`), and more may be about at once (`maxAlivePerRound` 3, was 2; `maxAliveCap` 40, was 28): measured with a
maxed player, nights had been paced by how slowly monsters turned up, never more than 13 at once. Night 1 is unchanged.
Everyone needs 0.139.0 (it will not join a 0.138.0 game).

**Spitters and Lanternjaws go for your machines (0.138.0).** Either picks out a Sentry Gun it can see within 28 blocks, or
else a warden, before it bothers with a player. A **Lanternjaw** stops about 19 blocks off, out of a plain Sentry Gun's
range, and burns it for 20 of its 80 health every nine seconds or so: go and get it. A **Spitter** comes nearer, and its goo
eats at the machine and makes a Sentry Gun fire half as fast. **Come within 6 blocks and they turn on you instead**, and a
wall in between hides a machine from both. In `settings.json`: `siegeRange` (0: they only go for players, as before),
`siegePlayerNear`, `siegeHold` (at what part of their range they stop), `beamMachineDamage`, `gooMachineHit`,
`gooMachineDamage`, `gooSentrySlow`.

#### The Coffinwright (0.47.0)

![The Coffinwright, and the walkway it laid to the home island](docs/coffinwright.png)

A ghost with its own model and animations: it bobs as it floats, its wisps ripple and trail behind as it drifts, it
reaches for you, and when it lays a board both arms sweep down to its feet and its hood bows after them. It keeps its
walkway level with the ground it left, stepping up or down one block every other board towards the floor you stand on,
so walking monsters can follow it; a diagonal step gets a corner board so the walkway is never joined only at a
corner. It carries 40 boards (`coffinwrightBoards`); after that it simply drifts after you, cold hands first (its
touch slows you).

Coffin boards do not burn, the horde claws through them in no time, and the ones it lays rot away 5 minutes later
(`coffinBoardLifeTicks`, 6000). It never lays them inside a shop's protected ground.

**Boards are yours to take** (0.48.0): break one yourself (an axe is quickest) and you keep it. Boards *you* put down
never rot. Monsters clawing through them, and rot, leave nothing behind.

- **Furniture:** craft them into a **Coffin-Board Chair** (`B..` / `BBB` / `B.B`), **Table** (`BBB` / `.B.` / `.B.`) or
  **Bench** (`BBB` / `B.B`). Furniture is yours too: break it and you get it back.
  The same three in **every plank wood** (0.77.0): the same patterns with oak, spruce, birch, jungle, acacia, dark oak,
  mangrove, cherry, bamboo, crimson or warped planks make an Oak Chair, a Cherry Table, a Warped Bench and so on, with the
  wood's own look (and no coffin wisps).
- **Players pass through boards.** Walk or jump up into one from below or the side and you go through it; land on top
  and it holds you. **Shift + jump** while standing on a board drops you through it - **but only when there is ground
  (or water) at most 10 blocks below** (`boardDropMaxFall`). Over the void the boards hold you, and you are told so: on
  a sky map nobody learns this one the hard way. Monsters never pass through.

![Coffin-board furniture](docs/board_furniture.png)

Coffin boards and board furniture are spectral (0.49.0, reworked 0.50.0): green ghost-flames drift up out of the wood,
wander and fade, glowing in the dark. However many boards there are, only so many flames are alive at once
(`boardWispMax`, 300; fewer for a few boards, `boardWispPerBlock` 0.4), and they are spread evenly over the ground the
boards cover, out to `boardWispRange` (64 blocks, never past your render distance); the far ones are drawn larger. A
100 x 100 deck of boards is a field of green flames. The game's **Particles** setting counts: *Decreased* shows about a
third of them, *Minimal* none.

![Green ghost-flames over a 100 x 100 deck of coffin boards](docs/board_wisps.png)

**Coldfire** (0.50.0). Coffin boards give no heat - they are no good as fuel - but a furnace burns them all the same, and
what comes out is **Psycoke**: a black lump holding the grave's cold. **Psycoke over a stick makes 4 Coldfire Torches**:
a green flame, a little dimmer than a torch (light 12), and every wave monster within 6 blocks of one **glows**, so it
shows through walls and in the dark (`coldfireRadius`, 0 turns that off).

![Coldfire Torches by board furniture; the zombie near one glows](docs/coldfire.png)

Explosions never break blocks. All the numbers (fuse time, blast size, scream range, armour strength, how often
pack nights come, ...) are in `settings.json`; `"packNightFirst": 0` turns pack nights off and `"specialHints": false`
turns the tips off.


#### After the run (0.49.0)

When everyone is down, the next run no longer starts straight away. Everybody gets the **look back**: the camera
drifts slowly around home and the tiles you opened, one shot after another, while a panel shows how long you held out,
how much the one block gave and how many tiles you opened, and **everyone's kills, downs, revives and emeralds**. The
best gets a title: *Slayer* (most kills), *Lifeline* (most revives), *Magpie* (most emeralds). Press **Ready**; the
next run starts when everyone is ready, or after 90 seconds (`postRunSeconds`). T opens the chat, Esc the pause menu.
Nothing in the world moves meanwhile. `postRunScreen: false` goes back to starting the next run at once.

![The look back after a run](docs/post_run.png)

### Bosses

![Sentry Gun, Brute, Reaper King and Juggernaut](docs/bosses.png)

All five have their own model, skin and entity (`nightblock:juggernaut`, `nightblock:reaper_king`, `nightblock:lamplighter`, `nightblock:choir`, `nightblock:stevedore`).

| Boss | From night | What it does | What to do |
|---|---|---|---|
| **Juggernaut** (iron giant, twice your height, a furnace burning in its chest) | 5 | 100 health behind armour plates that break off; when you are close it glows, winds up for a second and slams the ground: 6 damage and a throw to everyone within 4.5 blocks | back off when it glows, shoot the plates off |
| **Reaper King** (crowned skeleton in a black robe, with a scythe) | 10 | 140 health, its scythe withers you, and it keeps raising Risen | kill it and its Risen drop with it |
| **Lamplighter** (twice a man's height, a street lamp for a head with a face behind the glass) | 10 | 100 health, but nothing hurts him in the dark. He walks to every light and puts it out, and his pole brings the dark down over your eyes | get him into light: see below |
| **The Choir** (five singers sewn into one gown, sharing one hymn book) | 12 | 140 health. While it sings, monsters that die near it get back up; when they all draw breath, a shriek follows: up to 7 damage and slow feet within 9 blocks | shoot the singing heads until their mouths are sewn shut: see below |
| **Stevedore** (a hulk on short legs, with four bodies hung from a beam over his shoulders) | 8 | 130 health. He throws other monsters at you, your Sentry Guns and what you built | shoot the body in his hand, or shoot his arms off: see below |

**The Stevedore (0.177.0).**

![The Stevedore with a zombie in his hand](docs/stevedore.png)

He takes the nearest monster of the night, or one of the four bodies off his beam, holds it over his head for a second and a half
and throws it in a high arc, over walls. An orange ring shows where it will come down. He picks between machines, what players
built and the players themselves, never the same kind twice in a row while there is another. What he throws lands with half its
health and goes on from there; a Night Hound lands unhurt, a Bomber blows up, a Rotgut leaves its cloud, a Broodmother bursts
open and a Wailer screams at once. A landing breaks at most four built blocks, and they drop.

* **Shoot the body in his hand** and he drops it. A Bomber goes off in his face for 12% of his health.
* **Shoot an arm off** (a fifth of his health in hits on that arm) and he throws less far and less often; with both gone he cannot
  throw at all, and comes at you.
* **Close to him** he brings both fists down. He needs open sky, or a roof more than 7 blocks up, to throw: under a low one he walks in.

He comes on boss nights and does not count towards the zone guardians. Settings: everything that begins with `stevedore` in `settings.json`.

**The Lamplighter (0.161.0).**

![The Lamplighter in the dark, at a light, and with a flare in him](docs/lamplighter.png)

He can only be hurt while there is light where he stands, and his own lamp burns while he can be. Every light within 12 blocks
draws him: he walks up to it, holds the bell of his pole over it for two seconds, and it is out. So wait for him at a lamp he has
not reached yet, light one again behind his back (click it), set him on fire, or shoot a flare into him: that he cannot put out.
With no light near him for 25 seconds his own lamp flares up for about five, so he can always be beaten.

Nothing is lost: digging up a light he put out gives what it was, and once he is dead they all come back by themselves. He
leaves shops, machines, Hallow Lamps and lava alone. Settings: `lamplighterLight`, `lamplighterSight`, `lamplighterReach`,
`lamplighterSnuffTicks`, `lamplighterRest`, `lamplighterOwnEvery`, `lamplighterOwnTicks`; how often he comes is his weight in
`mobs.json`. An existing `mobs.json` gets him by itself. Picture and sounds: `tools/make_lamplighter.py`,
`tools/make_lamplighter_sounds.py`.

**The Choir (0.169.0).**

![The Choir pulling two monsters up on red threads, and with three of its mouths sewn shut](docs/choir.png)

Five heads, and each one that sings works for itself: it throws a red thread to a monster that fell within 24 blocks and pulls it
back onto its feet in three and a half seconds, with half its life and all its limbs. So aim decides this fight:

- **Shoot a singing head** (or use the knife on it) and its mouth is sewn shut for 25 seconds. Its eyes open, and follow you. What it
  was pulling up at that moment falls back for good. Fewer singing heads, fewer monsters coming back, and a thinner song.
- **While any head sings, the body hardly feels a thing**: a hit elsewhere does a quarter of its damage. One head takes a tenth of
  the Choir's life at most, so a big gun cannot skip the others.
- **All five shut:** it stands helpless for 9 seconds and takes a quarter more from everything. Then the threads tear, and it shrieks.
- **A monster that lost its head stays down**, as do Eyeball Bats, bosses, and whatever falls into the void or beside a Hallow Lamp.
- **The shriek** needs to see you: when they all draw breath, get behind something.

What comes back is paid for already: no emeralds and no drops the second time. Blasts and Sentry Guns, which nobody aims, reach one of
the heads at half strength, so it can always be beaten. Settings: `choirRadius`, `choirRaiseTicks`, `choirRestTicks`, `choirForgetTicks`,
`choirRaisedHealth`, `choirHeadShare`, `choirBodyShare`, `choirSilentTicks`, `choirHushTicks`, `choirHushMult`, `choirShriekRadius`,
`choirShriekDamage`, `choirShriekEvery`; how often it comes is its weight in `mobs.json`, and an existing `mobs.json` gets it by itself.
Picture and sounds: `tools/make_choir.py`, `tools/make_choir_sounds.py`; the voices are cut from "Epic Endgame Cinematic" by cynicmusic (CC0).

`slam` is an ability like the others, so the roster can give it to any monster, and abilities can be combined with a comma
(the Juggernaut is `"armored,slam"`).


## Islands as arenas (0.70.0)

A sky island with a stall now arrives laid out like a small arena. The stall stands on the far rim, facing the way you come in (the road's end, or home), with the chest beside it. The machines and gun boards stand round the sides, facing the middle, and never in the way between the road and the counter. One set-piece stands to one side of the way to the counter, so it never hides the stall (until 0.173.0 it stood in the middle), after the island's first decoration word: a fountain (pond), a crystal pillar (crystals), a tomb (graves), a broken column (ruins), a scarecrow (hay, pumpkins, targets), a milestone lamp (roadside, lanterns), a planter (flowers, bushes), one of the zone's big props (garden, foundry), or else a brazier. The rest of the decoration keeps to the rim. The tree grows on the rim to the stall's right.

To make room, an island with a stall is at least radius 5 (`arenaRadius` in settings.json, 2-6). Set `islandArenas` to false for the old layout (stall in the middle, facing home). Islands saved in the island workshop keep their saved build. Islands already in a run stay as they were built.

## Destinations: places drawn in Tiled (0.69.0)

A destination is a place in a zone laid out like a game level: a ruined inn with a merchant in its hall, a garden round a well, a cart yard. It takes one to four cells of the map, turns to face the road that reaches it, and always has at least two ways in: the road comes in at one entrance, and new road grows on from the others. On the map (`/nb debug grid`) it shows as `D` (`d` in a zone behind a gate). The Coil can eat one; it comes back after a few nights, like an island.

What it sells is rolled each time it arrives, at spots its map marks:

* a **merchant's stall**, set naturally into the place (the Waystation's is at the back of the inn's hall, facing the door);
* **one vending machine**, picked from the destination's list;
* **up to two weapon walls**, gun boards hung on a wall the map marks;
* or **nothing**: just loot and somewhere to fight.

A destination comes to the end of a road with room for all of it. **Since 0.186.0**, if there is none, it brings one to four pieces
of its own road, as few as will do, to the nearest gap big enough; and if no road can get there, it comes down in the nearest open
space, with a longer bridge to build. Before, it waited, and tried again the next night (the Drowned Parterre, four cells big, the most).
For developers: `/nb debug fitruns <from> <to> <nights> <reach>` plays out many maps in a world to throw away and logs when each came
(reach 4 is the game's; 0 is the old way; -1 open space only).

The first one is **The Waystation** on the Old Road (from night 3): a coaching inn gone to ruin, two cells long, three ways in.

**The Old Road**
* **The Waystation** (from night 3): the coaching inn above; the merchant at the back of its hall.
* **The Drovers' Camp** (from night 5, 0.74.0): one cell, two wagons under a crag with a peddler's stall between them, a fire and a nook of stores; three ways in.
* **The Crooked Lantern** (from night 7, 0.74.0): a tavern, two cells long, the merchant behind the bar at the end of the common room facing the door; a barn you walk through, a kitchen, a back yard and a beer garden round the well; three ways in. Roofed in spruce since 0.77.0 (a build from the destination workshop), with a chimney and a corner fallen in; the barn roofed too since 0.81.0. About one time in three (0.81.0) it arrives **burnt out**: charred rafters, the roofs fallen in, the furniture burnt, the garden oak a black stump.

**The Cemetery** (nights counted from when its gate opens)
* **The Sexton's Lodge** (from night 1, 0.75.0: two cells, three ways in): through a lychgate past the grave bell and the crow tree to the gravedigger's lodge by the burial field; the sexton sells from the back of the lodge, between his coffins. About a third of the time it arrives fallen further into ruin (0.90.0): walls broken down unevenly, cracked and mossy stone, rubble and gravel about, cobwebs in the corners, the sexton still trading inside.
* **The Chapel of Rest** (from night 3, 0.75.0: one cell, two ways in and a breach): a roofless mortuary chapel with pews and the crow tree behind it; a keeper sells candles and holy water from the altar end. About a third of the time it arrives ruined (0.90.0): its walls broken down to stumps and one standing gable, rubble among the pews, the keeper still at the altar.
* **The Gravedigger's Cottage** (from night 4, 0.76.0): the Sexton's Lodge's map again with the lodge in timber instead of stone (coffinwood since 0.82.0, dark oak before), and its own keeper, goods and guns. About a third of the time it arrives burnt out (0.85.0): charred walls fallen in, the roof's posts and rafters black against the sky, the gravedigger trading from the ruin. It has its own copy of the lodge's map (`gravediggers_cottage.tmj`) so the stone lodge never burns.
* **The Tomb Walk** (from night 5, 0.75.0: two cells, three ways in): an avenue of family vaults with a raised green and an obelisk halfway; a candle-keeper sells from the one vault whose gate was left open. About a third of the time it arrives ruined (0.90.0): the vault and the tombs' walls crumbled, rubble on the walks, the candle-keeper still in the vault.
* **The Vigil Chapel** (from night 6, 0.80.0): the Chapel of Rest's map again in timber: coffinwood walls and pews on a dark-oak floor (0.82.0; dark-oak walls and pews on spruce before), with its own keeper, goods and guns. About a third of the time it arrives burnt out (0.88.0): blackened walls fallen in, the gable broken, a charred tie-beam and ridge left over the nave, burnt pews, the keeper still at the altar. It has its own copy of the chapel's map (`vigil_chapel.tmj`) so the stone Chapel of Rest never burns.
* *Coffinwood (0.82.0):* the Cottage and the Vigil Chapel are built of it now. A zones.json written before 0.82.0 keeps its own copies of the two with their dark-oak palettes: to have the coffinwood, set their `palette` to `"wall": "nightblock:coffinwood_planks"` (and for the Vigil Chapel `"floor": "minecraft:dark_oak_planks"`, `"lowwall": "nightblock:coffinwood_slab[type=bottom]"`), or delete them from the Cemetery's `destinations` and they come back with the new ones.

**The Sunken Garden** (nights counted from when its gate opens)
* **The Kitchen Garden** (from night 1, 0.78.0: one cell, three ways in): a walled vegetable garden with cold frames, a dead willow, flooded beds behind a hedge and stone planters to fight from down the middle of its walks (0.86.0); the merchant works from the potting shed against the north wall, looking down the middle walk.
* **The Willow Mere** (from night 3, 0.78.0: two cells, three ways in): a drowned lake with a causeway to an island and its fallen gazebo, stepping stones to the far shore; the merchant sells from the quay inside the boathouse, looking out over the water. Roofed in dark oak since 0.89.0 (a build from the destination workshop); about a third of the time it arrives burnt out, the roof fallen in over the slip.
* **The Drowned Parterre** (from night 6, 0.78.0: four cells, four ways in): a formal garden of hedged walks round a drowned angel, with a little maze (the chest is in it), a flooded rose garden, a marsh under a willow and a gazebo in a ring of topiary; the merchant keeps the orangery on the terrace, looking out of its door down the walk to the angel. A glass roof on spruce rafters since 0.89.0 (a build from the destination workshop); about a third of the time it arrives burnt out: a charred frame with a few panes left.

**The Foundry** (nights counted from when its gate opens)
* **The Shift Canteen** (from night 1, 0.79.0: one cell, two ways in): a brick canteen with a clock-in yard of lockers and a raised coal bank; the cook sells through the serving hatch from the kitchen into the mess. About a third of the time it arrives ruined (0.91.0): its brick walls broken down, brick rubble across the yard, floorboards gone here and there, the cook still at the serving hatch.
* **The Casting Hall** (from night 3, 0.79.0: two cells, three ways in): the roofless pouring shed, with a catwalk along its north wall, the crane hook over the rail bed, the great ladle by the quench tank and the ember furnace on its pouring stage; the merchant works the window of the tool crib, an iron cage in the corner.
* **The Goods Yard** (from night 5, 0.79.0: two cells, three ways in): two railway tracks, the yard road and a railed timber loading platform two blocks up; the foreman sells from his office window on the platform, looking out over the tracks.

### Drawing a destination

Destinations are drawn top-down in **Tiled**, a free map editor (https://www.mapeditor.org). One map square is one block.

1. Start the game once. The starter kit lands in `config/nightblock/destinations/`: `waystation.tmj` (the example), `nightblock_tiles.tsx` and `.png` (the tiles), and `README.txt` (this guide, short).
2. Open `waystation.tmj` in Tiled and save it under a new name, e.g. `millpond.tmj`. The size is set by cells: **20 x 20** for one cell, **48 x 20** for two side by side, **48 x 48** for four (cells of 28 with gaps of 8, the defaults).
3. Paint the layers:
   * **ground**: ground, path, water, floor (boards), rubble, or void (a hole; unpainted squares are void too). The ground takes the zone's own blocks (its verge, paving and rock), so one map suits any zone.
   * **walls**: wall (4 high), hedge (3), rock (3), fence (1), lowwall (1).
   * **height**: a number tile (1-8) over a wall square to set that wall's height.
   * **elevation**: a number tile (1-8) raises the floor there: a terrace, a stage, a platform.
   * **markers** (an object layer; put a point and set its Class): `entrance`, `shop`, `vending`, `weapon_wall`, `chest`, `lamp`, `prop`, `tree`, `spawn`, `ambush`. At night monsters come in at `spawn` markers as they do at the far ends of roads, and at `ambush` markers while someone is inside the destination (half the monsters sent for that player, `destinationAmbushShare`). Hide ambushes behind walls, in doorways and dark corners, out of sight of the shop. A `facing` property (n, e, s, w) turns a marker; otherwise it faces the middle of the map. A `prop` takes a `name` (any prop or block id; empty: one of the zone's props) and `big` = true for the large ones. A `tree` takes a `feature` (e.g. `minecraft:birch`).
4. Put each **entrance** on the middle of a cell's edge (10 squares in from the corner of that cell, in a 20-wide cell). The game lays a causeway from there out to where the road ends. Since 0.83.0 it has a rail down both sides, and a wall across its end until a road or an island meets it (and again if the Coil eats that), so nobody is shoved off it at night. Destinations already standing in a saved run keep their old causeways. `/nb debug destends` lists every end and any gap in its floor or rails.
5. Add it to a zone in `zones.json`, under `destinations`:

```json
{ "name": "The Millpond", "desc": "On its card when it arrives.", "map": "millpond", "afterNight": 4,
  "shopOdds": [0.4, 0.25, 0.25, 0.1],
  "stall": { "keeper": "minecraft:fisherman", "awningBlock": "minecraft:blue_wool", "shop": [ ... ] },
  "vending": ["nightblock:perk_vigor"], "guns": ["m1911"], "chestLoot": [ ... ],
  "palette": { "hedge": "minecraft:azalea_leaves[persistent=true]" } }
```

`shopOdds` are the odds of a stall, a vending machine, weapon walls and nothing (a choice the map has no marker for is never rolled). `palette` swaps any material (ground, path, floor, rubble, water, rock, wall, hedge, fence, lowwall, lamp) for blocks of your own.

6. Try it: `/nb debug destination The Millpond` brings it in now, in its zone; `/nb debug destshop 0`-`3` forces a stall, a vending machine, weapon walls or nothing for the next ones (`-1` rolls again). The map is read again whenever the file changes, so you can draw, save and bring it in again without restarting.

`python tools/make_destination_maps.py` rebuilds the tiles and the shipped maps from code: one file per zone in `tools/destinations/` (`old_road.py` has the Waystation), with the shared parts in `tools/destmap.py`. A destination added to a zone in `Defaults` is offered to existing `zones.json` files once, on the next start (`offeredDestinations` in settings.json keeps track, so one you take out stays out).

### Finishing a destination by hand: the destination workshop (0.73.0)

Draw the layout in Tiled, then finish it in Minecraft: arches, roofs, ivy, broken stairs, anything a map of tiles
cannot say. Ops only.

| Command | What it does |
|---|---|
| `/nb destination edit <name>` | sets the destination down at full size in its own workshop (beside the island workshop) and takes you there in creative: from its saved build if it has one, else from its drawing |
| `/nb destination fresh <name>` | the same, but always from the drawing (to start over after changing the map in Tiled) |
| `/nb destination save` | keeps what stands between the four glass posts, from 14 below the ground to 24 above, as `config/nightblock/destinations/<map>.nbt` (the old one is kept as `<map>.before.nbt`) |
| `/nb destination revert <name>` | back to the drawing (the saved build is kept as `<map>.reverted.nbt`) |

A saved build can ship with the mod (0.77.0): a `<map>.nbt` next to the shipped `.tmj` is unpacked into `config/nightblock/destinations/` like the maps (one you have changed is left alone; after `revert` it stays reverted). The Crooked Lantern ships with its roof this way.

**Alternate builds (0.81.0).** A destination can arrive differently: `/nb destination alternate <alt> <name>` opens an alternate build of it in the workshop (`burnt`, say: it starts from the standing build if there is no such alternate yet), and `/nb destination save` keeps it as `<map>~<alt>.nbt`. Each arrival is then one of its alternates with the odds of the destination's `altOdds` (0.35; it says so in chat: "It has burnt out since anyone last saw it."), else its standing build. A shipped `<map>~burnt.nbt` is unpacked like the others.

**Charred wood (0.81.0)** for burnt-out ruins: Charred Planks, Log, Stairs, Slab and Fence (`nightblock:charred_planks` and so on; Building Blocks tab). They are kept in saved workshop builds, and a destination's `palette` can name them, e.g. `"wall": "nightblock:charred_planks"`, `"fence": "nightblock:charred_fence"`.

**Coffinwood (0.82.0)**: Coffinwood Planks, Log, Stairs and Slab (`nightblock:coffinwood_planks` and so on; Building Blocks tab), pale weathered boards that look like the Coffinwright's coffin boards but are ordinary building wood: they do not rot, you cannot climb up through them, they are as strong as planks, do not burn and make no Psycoke. The Cemetery's timber buildings use them.
| `/nb destination leave` | back to where you were |

- North is the top of the drawing. The yellow labels over the ground are the drawing's markers (ways in, shop,
  vending machine, weapon walls, chests, monster spawn and ambush points). The game puts its own things there every
  run, so they are not saved; to move one, move its marker in Tiled.
- From then on the saved build stands in for the ground, walls, lamps, props and trees the drawing makes, and is
  turned to meet its road exactly as the drawing is. The markers still come from the drawing, so keep the two in step:
  if the map's size changes, the saved build no longer fits and the drawing is used (the log says so).
- Every destination drawn on the same map shares its saved build.

## Blood moons (0.105.0)

![A blood moon over the islands](docs/blood_moon.png)

A **Moon Amulet** by day brings the night, as before. Used again **during** the night it turns the moon red:

- the whole night over again on top of what is left of it, and a boss with it (`bloodMoonCount`, `bloodMoonBosses`);
- monsters come in twice as fast, half as many again at once, and far more of them are special (`bloodMoonSpecials`);
- **every kill pays half again as much** (`bloodMoonPay`), until dawn.

And a **third** amulet, under the blood moon, calls **the Coil** to whatever ground its user is standing on, home included, with
the usual countdown (`coilAmulet`). `bloodMoon: false` leaves the amulet as it was.

## What you build draws them (0.105.0)

The game keeps a heat map of the blocks the players have put down. Near a built-up spot more of the night's monsters come in
(`heatSpawnPull`), though not in the middle of it, and more of them are Bombers and Coffinwrights, the ones that get through and
over things (`heatMonsters`). The [Coil](#when-the-coil-feeds-0450) has an appetite for it too. `heatBlocks` (90) is about how
many blocks make a place count as built up. Nothing keeps monsters away: every spot they could come from before, they still can.

## More players, a harder night (0.105.0)

There were always more monsters for more players, but they came in one at a time, however many guns were waiting. For every
player after the first they now come in 80% faster (`spawnRatePerPlayer`), 6 more may be about at once
(`maxAliveCapPerPlayer`), and ordinary monsters have a quarter more health (`healthPerPlayer`; bosses half again, as before).

## Fair spawns, even out on a limb (0.68.0)

Monsters never appear within `minSpawnDistance` (12 blocks since 0.114.0; it was 7) of a player any more - not when they arrive, not when one
that fell behind or got stuck is sent round again. Before, with nowhere fair in reach (out on a long bridge, up a
tower) the game put them at the farthest spot it had, however close, or right where you stood. Now it looks twice as
far and twice as high, then at the far ends of the roads; and if there is still nowhere to stand, a **Coffinwright**
floats in from the open air instead and builds its own way to you. A stuck monster with nowhere fair to go keeps at it
where it is.
## The Foundry's props (0.67.0)

![The Foundry's one-block props, by day and by night](docs/foundry-props.png)

The Foundry now looks like what it is: a works that killed its shift and kept running without them. Scorched, rusted,
leaking, everything left mid-shift; furnace-orange light, and a sickly green where things leak. Fifteen props, drawn by
`tools/make_foundry.py`, stand beside its walks (the one-block ones, in the zone's `clutter`), on its islands (decor
word `"foundry"`: the Tinker's Stall, the Slag Heap, the Ore Tip) and in the Slag Yard behind the Great Furnace.

- **One block:** Spilled Crucible (the pour froze where it fell, still glowing), Mould Tray (one ingot still hot),
  Anvil Left Mid-Strike, Stoker's Heap (a shovel in the coal, the boots beside it), Leaking Drum (green seeping out),
  Pressure Valve (it hisses steam now and then), Shift Clock (every card still in the rack), Empty Pegs (aprons and a
  helmet hung up for the next shift), Derailed Ore Cart, Cage Lamp (a harsh amber light), Breathing Bellows (nobody
  works them, but now and then they sigh).
- **Bigger than a block:** the Great Ladle (3 x 2; its slag spill burns like a magma block - sneak across it), the
  Ember Furnace (2 x 2, never went out: right-click it holding raw iron, copper or gold and you get the ingot), the Burst
  Pipe Run (3 wide, dripping green) and the Shift Lockers (2 wide, one hanging open). Break any part of one and the
  whole thing goes.

Like the other props they never drop themselves, and there may be a little something under one, or somebody. Older
`zones.json` files get the new props and decor word by themselves (config version 22). The wild grounds behind a
structure only litter graves about in a zone that has the Cemetery's props (the Sunken Garden's wild ground had been
getting obelisks and coffins since 0.66.0).

![The four big ones, by day and by night](docs/foundry-props-big.png)

![In a run, at dusk: the Slag Heap (a Burst Pipe Run and an Ember Furnace), the Ore Tip, the Tinker's Stall and a gantry](docs/foundry-props-run.png)

## The Sunken Garden's props (0.66.0)

![The Sunken Garden's one-block props](docs/garden-props.png)

The Sunken Garden now looks like what it is: a garden that drowned and rotted with nobody left to tend it. Fifteen props,
drawn by `tools/make_garden.py`, stand beside its walks (the one-block ones, in the zone's `clutter`) and on its islands
(decor word `"garden"`: the Lily Stall, the Mire, Beekeeper's Knoll) and in the Walled Garden behind the Glasshouse.

- **One block:** Wilted Pot, Drowned Trough, Thorn Trellis, Strangled Pillar, Waiting Bench, Overgrown Topiary,
  Weeping Cherub, Corpse-Light Lamp (a dim, cold light), Drowned Basket, Abandoned Tools, Dead Skep (break it and one
  cross bee may come out).
- **Bigger than a block:** the Stagnant Fountain (3 x 3; use an empty bucket on it for a water bucket), the Bramble
  Arch (3 wide, 2 tall, you can walk under it), the Tide-Marked Wall (3 wide, up to 2 tall) and the Cold Frame (2 x 1).
  Break any part of one and the whole thing goes.

Like the other props they never drop themselves, and there may be a little something under one, or somebody. Older
`zones.json` files get the new props and decor word by themselves (config version 21).

![The four big ones](docs/garden-props-big.png)

## Easier to read in a fight (0.65.0)

- **Power-up timers:** while Double Emeralds or One-Shot is running, its icon turns beside the night bar at the top of
  the screen with the time it has left (it blinks in the last five seconds). It is no longer tacked onto the bar's text.
- **Lightning you can see:** the Arc Plate and the Storm Singer now throw a real flickering bolt from monster to
  monster, with a flash where it lands, instead of a few tiny sparks.
- **The place-name banner** sits up under the night bar instead of across the middle of the screen.

## Barricades on the roads (0.63.0, one frame since 0.84.0)

![A barricade, whole and broken open](docs/barricade.png)

Half the road arms that run off into empty sky (`barricadeChance`, the same ones all run) have a barricade across
them: one timber frame from verge to verge, boarded up with six planks, between where the monsters come in and you.
Monsters at it pull a plank off the whole frame every two seconds (`barricadeTearTicks`; a crowd up to twice as fast),
and it holds until the last plank is gone. While one is pulling at a barricade it is not sent round it or past it.

- **Bullets go through.** A barricade is a place to shoot from: they stack up behind it while you pick them off.
- **Getting it back:** a broken frame stays standing, with splintered ends, a hanging sign and a label over it. Look at
  any part of it and press **F** (or right-click without a gun) to nail a plank on: 1 emerald each
  (`barricadeBoardCost`), 6 for all of it. Without a gun in your hand you can hold the button down. One plank already
  holds monsters. Not while somebody stands in the opening.
- **Sneak + right-click** to pull a plank off yourself.
- When the map grows past that end of the road, the barricade comes down by itself. Zone gates are never barricaded.
- Barricades of an older save are taken down and put up again as whole frames when you come near them.

### Bombers blow up what you built (0.64.0)

Every block a player puts down is remembered for the run. A Bomber's blast tears out those blocks within 3 blocks of
it (`bomberBlockRadius`): walls, towers, bridges. It never touches the islands, the roads, machines or barricades.
And a Bomber stuck clawing at a wall you built lights its fuse right there (`bomberWallFuse`). So a thick wall only
buys time until a Bomber turns up; a barricade, which only ever loses planks, is the defence that lasts. Blocks placed
before 0.64.0 are not remembered, so they are safe. `bomberBlockRadius` 0 turns it all off.

**Test commands for weapons and music (0.136.0).** `/nb wonders` (operators) gives you every wonder weapon, ready
to fire; what your pockets cannot hold lands at your feet. `/nb wonders <player>` gives them to someone else, and
`/nb wonders <player> <wonder>` gives just one. `/nbsong` says in the chat which song is playing: its name, which set
of music it is from (day, night, a zone, your own files), its file (both, for a piece with an intro and a loop) and how
far in it is, or why nothing is playing. `/nbsong auto` says each new song as it starts, until you type it again. It runs
on your own computer, so anyone can use it.

**A run can start in any zone (0.132.0).** Settings `startZone` picks where each new run begins: `"random"` (the
default: any zone), a zone's name (`"the Cemetery"`), or `""` for the Old Road as before. The home block, the first
islands and the first structure are then that zone's - in the Cemetery the Hollow Chapel is the first vault, and the
Cemetery's monsters come at home - and the Old Road lies behind a gate like the other zones. Its gate is a toll gate of
its own: timber posts on fieldstone, a spiked beam with the toll board hanging under it, plank leaves, lanterns burning a
sick yellow. Behind it come three islands of its own (the Last Inn with a stall, the Crossroads with its guards, the
Roadmenders' Quarry with ore); when the Old Road is home they come there instead, after the run's own islands, and
likewise every zone's own islands come when it is home. A run already going keeps the zone it started in. On the map the
two lines of hints move up over the zone list when the screen is too narrow for both.

**The Gun Flashlight (0.174.0).** A new attachment of Nightblock's own: a small black flashlight that goes in the
laser slot of any gun that takes a laser (pistols and rifles alike), sold at the Gunsmith and found in Attachment
Cases. Fitted to the gun in your hand, it lights whatever you point it at, up to 28 blocks off: a real flashlight's
round spot, with its bright middle and faint rings, cast onto the blocks it reaches. It bends over the floor, a step
or a corner and stops where they shadow it, and it brightens what is under it rather than painting over it. The light
itself is an invisible light block that everyone sees; the spot is drawn for every player's lit flashlight, yours and
your allies'. Its lens glows on the gun. **N** turns it off and on (Controls -> Nightblock to change the key); it goes
out when you put the gun away or go down. The spot's rings come from "Flashlight Cookie Pack" (cookie2) on
OpenGameArt, CC0. Under a shader pack the spot may not be drawn; the light still is.

**Burning things light the dark (0.174.0).** A mob on fire, a blaze, a magma cube, a glow squid, an allay and the
Lamplighter while his lamp burns now light the blocks round them as they move, as a held torch does, so a burning
zombie coming down a black passage lights the walls as it comes. Glowing eyes stay only eyes and light nothing. Only
the 32 nearest within 48 blocks of a player shine at once.

**Falling by day, and a golden hour (0.187.0, not released yet).** Falling off by day is no longer a free trip home with full health:
you climb back up where you last stood, at half health (`fallClimbHealth`; 0: the old way). A Goose Feather still sets you back
unhurt. At night a fall is a down, as before. In the last 90 seconds of the day, Gold and Diamond source blocks drop twice.

**The other guardians, finished (0.188.0, not released yet).** The **Sexton**, the **Old Gardener**, the **Furnace Master**, the **Bellringer** and the **Grave Warden** have the fight the Tollkeeper got in 0.181.0: a
guard only his arena's job breaks, a weak point that opens, something overhead to shoot down on him, a follower with a job,
and a last third that changes the room (see "The Sexton, finished" and the ones after it). The network version is 61: everybody needs 0.188.0 to
join a 0.188.0 server.

**Keys for the Crypt (0.187.0, not released yet).** The Crypt's skull doors want a Skull Key now, and a machine in its new entrance
hall pours them from copper: 9 ingots or a copper block a key, a run's first one free. Nobody gets out of that hall without
one. Monsters no longer turn up behind a skull door that is still shut. The Cartridge Presses' chute slopes down into the coffin
as it was meant to. Everybody needs the same version to join a server.

**Sixteen shops out in the zones, Gnomlings and props that move (0.186.0).** Every shopkeeper at a destination now has a place of
their own instead of a booth, each with its own idea and its own way of shutting at nightfall: the Drover's kneeling ox, the
Family's one long coat, the Pumper's drowned sluice, the Cook's sardine tin and twelve more. They still open to a knock at
night. **Gnomlings** play on grassy ground by day; at dusk they go up in smoke, and one beside you leaps at your face. Each
Cartridge Press stands in a place built round it, the Pump House has a turning water wheel, and 62 props have moving parts.
The Coil's bells can be shot. A destination that finds no room at the end of a road brings some road of its own, so the
Drowned Parterre and others no longer go missing. A run already going keeps the booths and presses it has. The network
version is 59: everybody needs 0.186.0 to join a 0.186.0 server.

**Chest buttons, the Livery and bells you can shoot (0.185.0).** With a chest, barrel or shulker box open, small buttons by its
name sort it, put your pack in, put in only what it already holds, top up what you carry, or take everything. The Coachman
at the Waystation has a place of his own, the Livery, with doors that drop shut one after another. A bullet or an arrow now
rings a bell that matters as a right-click does: the bell that opens a chapel's vault, and the two on the Toll Bridge. A
gate key goes into its lock teeth first. The network version is 58: everybody needs 0.185.0 to join a 0.185.0 server.

**Shops of their own, outfits and shop music (0.184.0).** Every zone's shopkeepers have places of their own instead of a booth,
each shutting in its own way, with a tune for each zone and a version of it for every keeper. Prestige has eight outfits.
Swap to off-hand moves from B to Y, so B only throws grenades. The menus show the Nightblock version, and a red card says so
when yours is not the server's. The pack gains a search box for the key binds (Controlling). Buying at Vigor's machine is no
longer hidden by green sparkles, and a rare permanent freeze is fixed. The network version is 57: everybody needs 0.184.0 to
join a 0.184.0 server.

**Cartridge Presses, a Sort button and quieter news (0.183.0).** Four presses turn metal into ammo: copper in the Crypt, iron
in the Foundry, gold in the Cemetery, diamond in the Sunken Garden. Hold F at one and it slams rounds out for your gun; the
dearer the metal, the more it gives. The inventory screen has a **Sort** button, **B** throws a grenade from any slot and
shows its arc while held, news cards are a symbol and a title, and Vigor's machine moves. A 0.182.0 game will not join a
0.183.0 server.

**Talking to shopkeepers, shops you walk into, and the Coil's eyes (0.182.0).** Right-clicking a shopkeeper brings up a
menu: their wares, tools and benches (wooden tools, an Arsenal Bench, a Relic Shrine, some days dirt), a word with them, or
leave. Eight keepers of the Old Road and the Knight's Rest have places of their own, and Baker's Bluff is a brick house
you walk into. Every keeper's lines are rewritten. The Coil's hit boxes sit on its eyes and along the roof of its mouth and
move with its head, `/nb coil adjust` moves them with sliders, and it bows its head so its eyes can be seen from the
islands. A run starts with iron tools, about one island in three has a bench to mine and carry home, the Foam Gun replaces the
Platform Launcher, and gates, star stands and gun workshops want F held. A 0.181.0 game will not join a 0.182.0 server.

**Guardians fight in thirds, and the Tollkeeper is finished (0.181.0).** Every guardian now has more health (it grows
with each night, and each guardian you have beaten makes the next one tougher and, from the third on, hit harder) and
hits as hard as it should: its blows are no longer softened like an ordinary night mob's. Each fight goes in thirds: at
two thirds and one third of its bar a guardian raises a **guard** that shots only clang off, and only its arena's job
breaks it (the bar says which), then it staggers, taking double, and comes back faster and meaner. A self-revive in a
guardian fight gets you up where you fell, not back at the mist. The **Tollkeeper** is the first guardian built all the
way: both toll bells to break his guard, an open toll box to hit after his charge, a striped pole to shoot down on him,
Coin-Bearers to stop before they pay him, a gold ring to share, and a bridge that breaks in two (see the Toll Bridge).
The other five guardians get theirs next. A 0.180.0 game will not join a 0.181.0 server.

**A shader without the old-console look, the Grinder, and auto reload (0.180.0).** The packs now switch on **Nightblock
Lite**, Nightblock's own shader without the old-console look, for any computer; **Nightblock High** adds shadows, a glow
round lights and flickering firelight for a strong one, and Nightblock PSX is still there (see the top of this page). The
Foundry's molten metal is real lava now, glowing like a lava pool with or without a shader. The Tapping Floor has a
**Grinder**: fire it with coal and feed it blocks, and every 8 come back as one Gravecrete, a blast-proof building block.
The host can switch **auto reload** on for any player from the assist screen. The grapple waits 5 seconds between
shots, not 8, and the Eclipse Axe cleaves charred wood. A 0.179.0 game will not join a 0.180.0 server.

**The Coil fights fair, and a guardian stays beaten (0.179.0).** In the Coil's fight, hiding works: lose its line of sight for
a moment and it loses you, and looks about with its eyes open to be shot. The fog in its realm is thinner, a line tells anyone
far off which way its mouth lies open, and the Coil in the sky is gone while you fight the one below. A lost fight no longer cuts
away: the view goes behind you and you watch its jaws close. A guardian you have beaten stays beaten when the Coil eats its
structure: you keep its key, and the structure comes back already won. The Coil waits for a guardian fight on a structure it is
hunting (see the Old Road). Hitting a cold candle in the Crypt lights it. Only Nightblock's own music plays now. The air drop shows
its prices on its buttons. A 0.178.0 game will not join a 0.179.0 server.

**What a bow is for (0.178.0).** Three fletchers each sell an arrow nobody else has. They hit no harder than any arrow, but
do what no bullet can. They work in a bow or a crossbow (the ones in your other hand are shot first), are spent when they
land, and never hold a guardian.

| Arrow | Sold at | What it does |
|---|---|---|
| **Hangman's Arrow** (4 for 8) | The Gibbet Stand, the Cemetery | hoists what it hits by the neck; it hangs there for six seconds |
| **Chain Arrow** (4 for 10) | The Rivet Stand, the Foundry | chains up to four monsters where it lands to the spot for eight seconds |
| **Hook Arrow** (6 for 8) | The Archery Green, the Old Road | drags what it hits to you, over whatever lies between |

**Reasons to go out (0.178.0).** The Ferryman and the supply balloon land at the end of a road and not at home, and are on
the map and the compass. Gun boards follow distance as source blocks do: nothing over tier 1 nearer than 45 blocks, tier 2
from 45, tier 3 from 90, tier 4 from 140 (`gunBoardFrom`; [] turns it off). Boards already up in a run stay as they are. An
amplified tool keeps its level when it becomes an Eclipse tool, and shears can be amplified. Minecraft's own wandering trader
and pillager patrols no longer come (`vanillaVisitors` true brings them back).
F opens the Crypt's doors and the balloon's crate and works with anything in hand, not only a gun. Fifteen Eclipse guns that
refused bigger magazines take them, the Eclipse Nexus fills the bigger magazine, and changing one no longer costs rounds. The
Gunsmith and the cases no longer offer a part for a slot the gun does not have (`/nb debug parts` checks every gun).

**Back from Eclipse (0.178.0).** Hold F for two seconds at the Eclipse Nexus with an Eclipse gun in hand and it is the gun it
was made from again, with its level, its mods and its share of ammo. Nothing is paid back, and making it Eclipse again costs
the full price. Setting: `wonderUndoTicks` (0 turns it off).

**A boss who throws, and repairs for operators (0.177.0).** The Stevedore comes on boss nights from night 8 and throws other
monsters over your walls (see Bosses). `/nb fix` shows an operator what is stuck in a run and mends it, with no restart and no debug
mode (see the commands). A 0.176.0 game will not join a 0.177.0 server.

**Music for every zone, a compass and plain words (0.176.0).** Each zone has its own music for its days, its ordinary
nights and its boss or Blood Moon nights, and pack nights have a piece of their own; there is music on the title screen,
when a run is lost, for each stage of the Coil's fight and in the moon trials, and an open shop plays its keeper's tune
(`shopMusicVolume`). A compass bar sits above the experience bar: it turns as you do, shows N, E, S and W with marks between,
and your team's pings and your own map marks (`compassBar`). The map has a small compass and a "My way up" button that turns
it to the way you face. Guns, wands and shop items now say in plain words what they do, in the shops, the supply drop, the
Arsenal bench, the gun boards and the tooltip. Magazine upgrades work on Eclipse guns. A Crypt with nowhere to grow breaks a
wall into empty ground rather than getting stuck, and only builds over your things as a last resort. The flashlight key no
longer shares L with Advancements. A 0.175.0 game will not join a 0.176.0 server.

**Small fixes (0.175.0).** A gun is no longer put away and drawn again in plain use: a stuck gun is fixed only after three
trigger pulls in a row fire nothing, or an automatic is held a second with nothing fired. Shops show how many you get as
"x6" by the name and on the picture, not in words. At most two news cards stand at the right. The map's legend folds into
Places, Shopping and Machines (click a heading). The Blood Moon says "+50%" with an emerald. The Ferryman speaks only when
right-clicked, and his boat is longer. Saplings are picked up like anything else (seeds and flowers still need a sneak).
Eclipse grenades are on the Arsenal bench's Supplies page, from nights 2 to 5.

**The Crypt's own shops (0.172.0).** Eight, three in a run (`islandPicks`, `crypt_shop`), behind the Crypt's gate. They shut at night
behind a stone slab. Each keeper works until you come close, and each sells one thing nobody else does:

![The Crypt's keepers](docs/keepers_crypt.png)

| Shop | Keeper | Only sold there |
|---|---|---|
| The Funeral Oven | a shroud, still kneading, with nobody under it | **Grave Bread**: eat it, and the next thing that hits you does nothing |
| The Root Cellar | roots wearing a skeleton | **Corpse Candle**: burns blue while a monster is within 16 blocks |
| The Unfinished Wall | a mason who walled himself in | **Loose Brick**: players walk through it, monsters cannot, but they can claw it down. Stand on it, or sneak to drop through |
| The Bone Bow | a rib cage strung as a bow | **Bone Whistle**: every monster within 32 blocks goes to where it was blown for eight seconds (not guardians); eight uses, half a minute apart |
| The Gilded Saint | a gold statue with somebody inside | **Saint's Eye** (18): hang it on a wall; monsters it sees within 16 blocks can only crawl, and it weeps while it looks |
| The Knight's Rest | a tomb's effigy that sits up to serve | **Effigy**: stone for five seconds; nothing hurts you or hunts you, and you can do nothing |
| The Five Jars | burial jars, each holding a part of her | **Last Breath**: carry it; when you would go down at night you keep your feet ten seconds more, unhurt. Win the night in that time and you live |
| The Chattering Wall | twelve skulls that finish each other's sentences | **Borrowed Skull**: pays for the next perk you buy, one a day |

A world from before 0.172.0 gets the shops added to the Crypt in its zones.json. Everyone needs 0.172.0.

![The Crypt](docs/crypt_dungeon.png)

**The Crypt is one sealed dungeon (0.173.0).** Not islands under the sky any more. Behind the gate a stone landing leads into
a stair house, the steps go down, and the daylight stops. Below lie passages with arched, ribbed ceilings, rooms where they
meet, small side rooms (bones, tombs, a grave gift, something in a drain; some behind a skull door), the three shops as
chambers at the end of a passage, and the Undercroft as the furthest room of all.
- **Every piece joins on.** A passage that leads nowhere yet ends in a walled-up arch. When the next piece arrives, stone
  grinds and the wall comes down. Pieces that meet are always joined, so there are ways round.
- **It begins with an entrance hall (0.187.0).** The only way on is a skull door, and a skull door wants a **Skull Key**. Beside
  it stands the **Skull Key Crucible**: a steel skull like the one on the door, its crown sawn off to melt copper in. Hold F and
  it opens its jaw and pours a key into the mould. The copper for a run's first key is already in it when somebody first comes
  down; after that a key takes **9 copper ingots, or one block of copper** (however green, waxed or not). One key opens one
  door, for everybody, and the door stays open. The Undercroft's door and those of the side rooms want one each. From behind, a
  door opens without one, so nobody is shut in. While the hall's door is locked, monsters come down the stairs, and the roof
  has no holes to drop in by. A Crypt from before 0.187.0 keeps doors that open at a touch. Settings: `keyForge` (false: no
  machine, no keys), `keyCopper` (9).
- **None of its floors, walls or ceilings can be dug**, from inside or out. Only the Coil goes through them; the hole stays
  open to the sky until something new grows there. If it eats the stairs, new ones come before anything else.
- **It is black down there: bring a torch** (a chest at the foot of the stairs has some). In the dark, firelight is warmer,
  reaches further and wavers a little, and a torch in the hand gives its full light. This needs no shader.
- **Here and there the roof has a hole**, with a beam of daylight falling through it. It fades at night. You can drop in;
  there is no way back up but the stairs, or what you build.
- **On top is a no man's land.** Rolling black ground, hills and hollows that run on from piece to piece, and nothing of the
  dungeon to be seen from outside but the stair house. The crucified stand about (some upside down, with a sack tied over
  the head), gibbets with somebody still in them, bodies on stakes, rows of pikes, tombs, stones facing every way, and here
  and there a small mausoleum you can go into, with a chest.
- **The ground is cursed gravedirt**: half a heart a second to stand on (players only), and it cannot be dug. Paths of
  cobble, gravel and trodden earth wander over it, fork, and stop for no reason. They are safe, but there is gravedirt under
  them, so breaking them costs you. A base up there is possible, on your own blocks, and those can be clawed away or blown up.
- At night monsters come at you along the passages, out of sight where there is such a place, never on the roof overhead.

![The entrance hall, a key being poured, and the door taking it](docs/crypt_keys.png)

**The Crucified (0.174.0).** At night, while somebody is up on the no man's land, one of the bodies on the crosses pulls its
nails out and comes down. Nothing shows which one it will be, only the sound of the wood when it has begun. It walks with
its arms still spread. When it draws them back, get out of them: whoever it closes them on it carries to its own cross, to
hang there in its place. You can still shoot while it has you, and so can the others: hurt it enough and it lets go. It
takes the place of one of the night's monsters, one is about at a time, and none comes down within the usual distance of a
player. It leaves an empty cross behind, and a cross you broke by day lets nobody down (only those hanging the right way up
do). Settings: `crucifiedEvery` (800 ticks; 0 for never), `crucifiedRange` (28), `crucifiedReachTicks` (14),
`crucifiedHoldTicks` (130), `crucifiedLetGo` (0.2 of its health), `crucifiedSqueezeMult` (0.25), `crucifiedNailMult` (1.2),
`crucifiedCarrySpeed` (0.95). `/nb debug crucified` brings one down.

![The Crucified](docs/crucified.png)

A run never starts in the Crypt now (zones.json `underground`). The islands it had under the open sky are the Cemetery's: the
Bonehouse (it was the Crypt's Ossuary), the Candle Gallery and the Sealed Stair, two of the three a run (`islandPicks`,
`crypt_grounds`), and the Ossuary Court and the Dry Graves are among the grounds its buildings may have. A world from before
0.173.0 gets all this in its zones.json; a run whose Crypt was already open keeps growing it the old way. `/nb debug dungeon`
checks that nothing leads out and every room can be walked to. Everyone needs 0.173.0.

**The Crypt (0.172.0), the fifth zone.** Behind its own gate (grey stone piers banded in terracotta, a skull in each,
candles burning on top, iron bars like a portcullis) lie the halls under the dead: grey-blue stone trimmed in old
terracotta brick, crypt passages that turn at right angles, candles that nobody living lights. Its props: candle stands
and skull balusters, ossuary niches and bone urns, offering dishes, grates in the floor with something pale far below,
tomb plaques, candle clusters; and at full size a knight's effigy on his tomb, an ossuary wall of skulls, a
free-standing arch, a seven-armed candelabrum and the shrouded dead. Its roads have its own flagstones and terracotta
among the stone bricks, and its own stone steps and posts; candle flames glow in the dark. Its structure is **the Undercroft**, built of the Crypt's own stone and terracotta (they cannot be
dug): a carved face in the yard floor, crypt lanterns at the door, and a windowless hall. A skull door in the stone
screen at its back opens with a Skull Key (0.187.0; before that with a click), and behind it steps go down into a low room under the hall where no daylight
reaches. **It is pitch dark: bring a torch** (there are some in the chest in the hall). Dead sconces on the walls, the
shrouded dead on a slab, something watching from the drain. Four candles were set out down there for the dead and never
lit. Light all four (a right-click does it, no flint needed, and each one you light lights the room a little more) and
the barred arch across the back sinks into the floor: the Ossuarist and his skeletons rise from behind it. The steps are
always a way out. **Its key is the fifth: the Coil now needs five keys.** A world from before 0.172.0 gets the Crypt added to its
zones.json, and a settings.json still asking for four keys asks for five. Its eight shops are described above; the
Crypt's own guardian fight is still to come.

**Light and dark (0.172.0).**
- **Real darkness:** wherever no sky light reaches you (the undercroft, a sealed room, a tunnel), the screen eases down
  to Minecraft's darkest brightness, so unlit places go truly black instead of the grey the brightness slider leaves.
  Lights still shine as they always did. Your brightness setting is not changed or saved.
- **A torch in your hand lights the way:** holding a torch, lantern, glowstone or anything else that shines, in either
  hand, lights the dark around you a little less than the block itself would (an invisible light block goes with you,
  so it works with or without a shader). Settings: `heldLight` (true), `heldLightDim` (2).
- **A faint glow on a high assist:** from assist level 4 a player carries a soft light of their own in the dark, torch
  or not, so a small child is never lost in the black. Settings: `assistGlowLevel` (4; 0 for never), `assistGlowLight`
  (9; a torch is 14).

**The Midwife (0.170.0).** A boss of the boss nights, from night 8: tall and veiled, in a long dark dress and a stained
apron. She will not fight. She keeps away from whoever comes for her, taking the way out that leaves her furthest from
everyone, and strikes only when cornered. Every eight seconds she sets down a sack (four at most); a sack swells, and
unless somebody bursts it within ten seconds three crawlers come out of it, zombies without legs dragging themselves at
you (with gore off, slow zombies). Chase her down, or clear the sacks: when she dies the sacks she left wither. Settings:
`midwifeFlee` (10), `midwifeKeep` (20), `midwifeSackEvery` (160 ticks), `midwifeSacks` (4), `midwifeSackTicks` (200),
`midwifeSackHealth` (10), `midwifeBrood` (3), `midwifeCrawlerHealth` (0.6).

**The Coil Offering (0.170.0).** A bone altar that is never sold: it is found now and then in chests, half the time in a
structure vault's prize chest and one time in ten in any other chest of a structure or island, so it is a lucky find
to spend well. Set it on any island or road but home: the next time the Coil feeds it swallows that piece and nothing else,
instead of choosing for itself. Set it down while the Coil is already hunting somewhere else, and it turns to the
offering and spares what it had marked (home included); you get at least 45 seconds to get off. Once the Coil has turned
to an offering it is taken (red smoke over it): breaking it gives nothing back. Fed an offering, the Coil waits a night
longer before it feeds again. Not at home, not behind a locked gate. Settings: `devourOfferingTurnSeconds` (45) and
`devourOfferingRestNights` (1), `offeringVaultChance` (0.5) and `offeringChestChance` (0.1).

**Eclipse grenades (0.163.0).** One throw of an Eclipse weapon's trick, a cheap way to try it before you buy the
weapon. Sold on the bench's Defences page beside the Frag Grenades; each is thrown the same way (it bounces, and goes
off two seconds later) and then does what its weapon does, where it lies, with that weapon's own effect:

| Grenade | Weapon | What it does | Cost | From night |
|---|---|---|---|---|
| Bubble | Bubble Burster | lifts every monster near it off its feet | 15 | 2 |
| Timekeeper | Timekeeper | a clock on the ground: time runs slowly round it | 20 | 3 |
| Storm | Storm Singer | lightning to the nearest monster, and on from monster to monster | 20 | 3 |
| Seed | Reaper's Garden | three hungry plants grow and bite what comes near | 20 | 3 |
| Stasis | Stasis | everything near it stands still until hurt | 25 | 4 |
| Black Hole | Black Hole | a dark ball drags the crowd in and collapses on them | 30 | 5 |
| Hot Potato (0.170.0) | Hot Potato | a hot potato for the nearest monster; it jumps to whoever it bumps, and bursts | 20 | 3 |
| Block Party (0.170.0) | Block Party | a dancing wall of toy blocks across the throw, bursting one after another | 20 | 3 |
| Marionette (0.170.0) | Marionette | strings up the monsters near it: they cannot leave the spot | 25 | 4 |
| Midas (0.170.0) | Midas Touch | a golden blast; what it kills turns to gold, and a shot bursts the statue | 30 | 5 |

Settings: `eclipseGrenadeRadius` (4.5, how far the Bubble, Storm, Hot Potato, Marionette and Midas ones reach),
`eclipseGrenadeHoleSeconds` (5) and `eclipseGrenadeMidasDamage` (1.25 of a Frag Grenade);
prices and nights in `shop.json`.

**The Amplifier for tools and armour (0.163.0).** The Amplifier now takes more than guns: hold a pickaxe, axe, shovel,
sword or a piece of armour (Eclipse tools too) and hold F on it, and it goes up a level, three in all, for **20, 40 and 70
emeralds**. Each level gives what the best enchantments would, so an enchanting table is never needed, and mends it as
good as new. Nothing already on it is made weaker, and the level shows in its tooltip ("Amplified: level 2 of 3").

| | Level 1 | Level 2 | Level 3 |
|---|---|---|---|
| Pickaxe | Efficiency II | Efficiency IV, Fortune I | Efficiency V, Fortune III |
| Shears (0.178.0) | Efficiency II | Efficiency IV, cuts the webs next to it too | Efficiency V, cuts every web within 2 blocks |
| Bow (0.178.0) | draws a third faster | two thirds faster | twice as fast |
| Crossbow (0.178.0) | Quick Charge I | Quick Charge II | Quick Charge III |
| Axe, shovel | Efficiency II | Efficiency IV | Efficiency V |
| Sword | Sharpness II | Sharpness IV, Knockback I | Sharpness V, Knockback I, Fire Aspect I |
| Armour | Protection I | Protection III | Protection IV |
| Boots | Protection I | Protection III, Feather Falling II | Protection IV, Feather Falling IV |

Everything that wears out also gets Unbreaking I, II and III; Eclipse tools never wear out, so they do not. A tool
keeps its level when the Eclipse Nexus changes it (0.178.0; an Eclipse tool made before that gets its level back). Setting:
`toolAmpCosts` (20, 40, 70).

**The Eclipse bow and crossbow (0.178.0).** Hold a bow or crossbow at the Eclipse Nexus and press F: **100 emeralds**, no moon
trial. Neither hits harder than a plain one; they get more out of each arrow (see "What a bow is for"). They never wear out
and keep their enchantments, Amplifier level and loaded bolt. Holding F there turns them back; nothing is paid back.

- **Sinew**, the bow: two long bones strung with a raw tendon. Fully drawn, it looses three of your arrow in a narrow fan
  and uses up one: a Hangman's Arrow hangs three.
- **Rib Cage**, the crossbow: a spine whose ribs close over the bolt as it is loaded. The bolt goes through up to six
  monsters in a line, and a special arrow works on each: one Hook Arrow drags in the whole line.

Full Ammo gives arrows to whoever carries a bow or crossbow of any kind (before, only a plain, unchanged one counted).
Setting: `eclipseBowCost` (100). Their pictures: `tools/make_eclipse_bows.py`.

**Eclipse tools (0.162.0).** The Eclipse Nexus now takes tools as well as guns: hold a pickaxe, axe, shovel or sword (of
any kind) and press F or right-click it, and it becomes an Eclipse one at once (no moon trial). The better the tool you
bring, the less it costs: **60 emeralds** for wood, 50 for stone, 40 for iron, 35 for gold, 25 for diamond and 15 for
netherite; whatever you bring, the Eclipse tool is the same. The Nexus says the price before you pay. They
look like old, much-used things: weathered iron with a bright worn edge, brass fittings, leather-wrapped hafts, and on the
axe the Nexus's mark, a black disc in a brass ring. An Eclipse tool digs as well as netherite, never wears out, keeps the
enchantments of the tool it was made from, and has a trick on right-click. None of them is any quicker than a bare hand at
Nightblock's machines (the Arsenal Bench, the Mystery Box, the shrines and the rest), so no machine goes by accident:

- **Eclipse Pickaxe:** digs one block at a time, as the one block and the source blocks are best dug, but fast, and a
  source block or the one block it breaks drops twice about one time in three. Right-click (every 15 seconds): the ore
  within 14 blocks shows through the rock, outlined in dull gold, for 10 seconds.
- **Eclipse Axe:** wood, boards and props (not machines) go in one swing. Right-click: it is thrown, spins out through every monster
  in a line (12 harm each), and comes back to your hand.
- **Eclipse Shovel:** earth, sand and gravel go in one swing. Right-click (every 12 seconds): a wall of moon rock three
  wide and two high comes up two steps in front of you, and crumbles after 8 seconds. Breaking it leaves nothing, and it
  will not come up in protected places or off the home world.
- **Eclipse Sword:** right-click sends a pale crescent ahead, cutting every monster within 6 blocks in front of you
  (9 harm each).

Settings: `eclipseToolCostByMaterial` (the prices above), `eclipseToolCost` (40, for a tool of any other material),
`eclipsePickDoubleChance` (0.33), `eclipseAxeDamage` (12), `eclipseSwordDamage` (9),
`eclipseWallSeconds` (8). The four are also in the creative menu.

**The Ferryman (0.157.0).** Beating the last guardian no longer wins the run by itself. Instead, once the team has beaten
its **first** guardian, the Ferryman comes at nightfall on every **odd** night and waits until dawn: a long black boat let down
on two ropes out of the haze at a road's end, another one each time (0.178.0), poled by a tall robed figure whose head is a lantern with a face in its flame.
When everyone who is up stands in his boat for 10 seconds, he takes the team home: the run ends as a win, "YOU GOT AWAY", and
he pays what he said. Downed players go home with the rest.

- **His pay** grows the longer you hold out: nothing for the first key, then **6 stars for each key after it** and **1 star
  for each night survived** since the first guardian fell. Four keys by about night 16 comes to some 28 stars. He says what
  he pays when he lands, and again to anyone who walks up or right-clicks him.
- **Waiting is the gamble:** every night pays more, but every night is harder, and if the whole team goes down the run is
  lost with nothing from him.
- **Where the boat lies:** at the end of a road at least `deadEndMin` (40) blocks from home. The card says how far and which way,
  and he is on the map and the compass bar. The Coil does not eat that piece of road while he is there. `deadEndArrivals`
  false brings him and the balloon back beside the block. The boat lies on level ground, or along the island's edge with part of it over the void; that
  part's floor is held up by hidden barriers until he leaves. Nothing else is built or broken.
- From five keys (four before the Crypt, 0.172.0), the **even** nights bring a way to fight the Coil instead (below).

Settings: `ferryman` (`false` brings back the old win at the dawn after the last guardian), `ferryStarsPerKey` (6),
`ferryStarsPerNight` (1), `ferryVoteSeconds` (10). `/nb debug ferry <keys>` makes him count that many keys (-1: the real
count), for testing.

**The Coil (0.157.0).** Once the team has **five keys** (`coilKeys`; four before 0.172.0 brought the Crypt), a blade of the Coil's breaks off on every **even** night (the
Ferryman has the odd ones) and falls beside the block, point down, taller than a house and humming. When everyone who is up
has stood round it for 10 seconds, it drags the team down to **the Gullet**: a ring of eight small islands over the void,
joined by causeways, each with two standing stones and a bell, which low walls hide from the other islands. The Coil rises out of the void in the middle. The blade goes
at dawn if nobody takes it. While the team is down there, the night above waits for them.

1. **The stare** (the first third of its health). It looks about, then turns its eyes on someone: anyone it can see takes a
   little harm and goes dark at the edges. Hide behind a standing stone. Its eyes can only be hurt while it looks away.
2. **The bites** (the second third). It dives and marks an island in red with a countdown, then comes up under it and eats
   it, causeways and all, and stays up a while to be shot. Get off the red island, or **ring its bell** in time (shoot it or right-click it, from that island): the Coil
   flinches and misses, and stays up longer taking double harm. Each bell rings once. It never eats the last two islands.
   Now and then a monster falls off its spines onto the ring.
3. **The mouth** (the last third). It lays its head beside an island with its jaws open: shoot the soft roof of its mouth
   before the teeth close (30 seconds). When they meet, anyone near its mouth is crushed, and it opens again.

Falling off brings you back on the nearest island with a little harm. Downs and revives work as at night. **Killing it wins
the run**: "THE COIL IS SLAIN" and **75 stars** each. If the whole team is down, the run is **lost** ("THE COIL HAS YOU"), and
each player keeps half of what the Ferryman would have paid. Its health is 3000, and 60% more for each player after the
first. For now its fight plays the Furnace guardian's music, slowed; music of its own is still to come.

Settings: `coilFight` (`false`: no blade), `coilKeys` (5), `coilVoteSeconds` (10), `coilWinStars` (75), `coilHealth` (3000),
`coilHealthPerPlayer` (0.6), `coilStareDamage` (1.0 each half second), `coilBiteSeconds` (12), `coilBiteDamage` (10),
`coilMouthSeconds` (30), `coilCrushDamage` (14), `coilMonstersMax` (4), `coilMusic` (`coil`). `/nb debug coil`
takes everyone straight down to the fight (or says how it stands); `/nb debug coil <percent>` sets the Coil's health.

**The bosses are the guardians (0.130.0).** The run is won by beating the guardian of every zone's main structure -
the Tollkeeper, the Sexton, the Old Gardener and the Furnace Master, the ones that hold the keys - not the Juggernaut
and the Reaper King, which are mini-bosses that come again and again (and are picked at random again). Each guardian
beaten says how many are left ("1 of 4 guardians beaten"); a zone's second structure, which only sometimes comes,
does not count. The rest is as in 0.129.0: see out the night after the last one and the run is won.

**Beat every boss to win; weapons only grow with upgrades (0.129.0).** A run is won when every boss on the roster
(the Juggernaut and the Reaper King, plus any another mod adds) has been beaten at least once: each one beaten is
announced ("1 of 2 bosses"), boss nights bring one not yet beaten when they can, and at the dawn after the last falls
the run ends as a win - "Victory!", "THE RUN IS WON" on the look back, and 25 stars each (`winOnAllBosses`,
`winStars`). Otherwise a run only gets harder until it is lost. Weapons and tools no longer get stronger by themselves:
wonder weapons, frag grenades and Disco Hens, Sentries and night traps hit as hard on night 20 as on night 1 (the
0.128.0 boost is off, and their own per-night growth is 0). They grow through perks and upgrades only: Sentries have a
fifth upgrade, **Heavy Rounds**, +4 damage a shot for each of three levels (40, 80 and 140 emeralds), in place of the
free growth that let three Sentries hold a night alone. Players keep up by speed and tactics.

**About twice as hard once you are kitted out (0.128.0).** Measured from the guns' own numbers: a player's damage per
second goes from about 64 (the starting M1911) to 400-500 (a top rifle or the minigun at Amplifier level 3 with
Deadeye) by about night 15 - some eight times - while monsters gained only 10% health a night, 2.4 times by night 15,
so the game got easier the longer it went. Now monsters gain 22% health and 5% hit a night (were 10% and 3%) and each
night brings 3 more of them (was 2.5): about 1.5 times the work of before on night 5, twice on night 15, and still
climbing after players stop getting stronger. What does not grow with your guns - wonder weapons' blasts and beams,
frag grenades and Disco Hens, sentries, night traps - is scaled up to match, so it hits as hard for its night as it
did (`toolsKeepUp`). The adaptive help for players who are struggling is unchanged. Old settings files still on the
old values are moved to the new ones; `healthPerRound`, `damagePerRound`, `mobsPerRound` put them back.

**Two-tone zones, pings and marks on the map (0.126.0).** Every zone on the map has two colours, the way a strategy
map keeps dozens of sides apart: a muted fill and a contrasting border (the Old Road tan and oxblood, the Cemetery lilac
and bone, the Sunken Garden moss and nightshade, the Foundry rust and steel). Outside the border runs the rim: gold
round new ground, red where the Coil will strike, so a new island still shows its zone. Zones in `zones.json` can set
`mapFill` and `mapBorder` ("#RRGGBB"); others get one of twelve spare pairs, none gold or near-black. On the map,
**right-click** pings a spot for everyone (orange rings and your name, a chime, gone after 15 seconds; a word on screen
for anyone with the map shut), and **shift + right-click** puts down a teal pin only you see (again to take it away; up
to 16, until you leave the world).

**A new HUD, bottom right (0.120.0).** Minecraft's hearts and armour icons, and TaCZ's ammo box, give way to one
corner: the rounds in your gun (and spare) in big numbers, a blue armour bar, a red health bar (a hit's loss fades out
in pale red; absorption shows gold on the end; it pulses when you are low), and the gun in your hand as a white
silhouette, red when it needs reloading. A first go, to be improved like the benches.
0.122.0: your perks as a row of small machines under the health bar, and food as a drumstick in a ring that empties as
you get hungry (it pulses when you are close to starving), with saturation - the hidden store used up first - as a small
upright bar beside it. Minecraft's food bar is gone. (0.159.0: hunger is gone too, and the ring shows healing.)
0.123.0: the corner stands on a dark, slanted plate with a brushed-metal face; the bars and the ammo numbers lean
forward; the gun's fire mode (AUTO, SEMI, BURST) sits over the spare rounds, and the frag grenades and Disco Hens you
carry are counted left of the gun.
0.125.0: the gun is always a pure white silhouette, whatever colours its pack drew its picture in (only in this corner:
the gun in your hand, the Mystery Box and the shops are unchanged). `WHITE_GUN` in `VitalsHud` turns it back.

**Kill pay is split by team size (0.119.0).** Every standing player is still paid for every kill, but each gets a
part of it: 1 / (1 + `extraPlayerMult` x (players - 1)), about 0.6 with two players and 0.36 with four. Each extra
player brings 60% more monsters, so everyone earns about what a solo player would. Before, four players each earned
2.8 times a solo player's money and could buy everything by night 8. Bosses' pay is split the same way.
`splitKillPay: false` puts it back. Ideas for giving new islands a reason to visit are in
[`docs/island-ideas.md`](docs/island-ideas.md).

**Your perks beside your inventory (0.117.0).** Open your inventory and the perks you hold this run stand down its
left side, each as its own machine in small, with its name and what it does (hover for the whole line).

**Hot guns cool in your pockets (0.117.0).** TaCZ only cooled the gun in your hand, so a Minigun put away hot - or
locked by an overheat - came back out just as hot. Put-away guns now cool as fast as they would in hand.

**The money, written down (0.117.0).** At every dawn each player gets a line in `nightblock/economy.csv` (in the
game or server folder): emeralds from kills, from everything else, spent, and still held. Open it in a spreadsheet
after a game night to see how the money really comes and goes.

**Statues no longer come apart in saved builds (0.116.0).** A tall prop in a destination's saved build - the
mourner statue, the knight, the mausoleum, the scarecrow - could come down with its top half turned the wrong way and
off its column, when the build was put down turned (one arrival in four came out right). Its upper pieces and hidden
cells now turn with it. Ones already standing broken stay so until their destination is built again.

**The Gunsmith's new screen, and it buys parts (0.114.0).** Press F on the Gunsmith and it opens the Arsenal's
screen, in steel blue: a page for each slot the gun in your hand has (sights, muzzles, grips, stocks, lasers,
magazines), each part with its price, and one button to fit it or take it off. The last page, **Sell parts**, buys
the loose attachments in your pockets - ones you took off, or found in an Attachment Case - for half their price
(`attachmentSellShare` 0.5), asking twice first. With no gun in hand it opens on that page.

**Stronger blocks hold (0.112.0).** The blast works like TNT's: it spreads out in rays, and every block a ray passes
through weakens it by that block's blast resistance, so what stands behind a strong block is shielded. It hits harder
than TNT (`bomberBlastPower` 6; TNT is 4) but reaches no further than `bomberBlockRadius`. Set off 1.5 blocks from a
wall 3 blocks thick, it takes two layers of dirt, wood or glass, one of cobblestone or iron, and none of obsidian
(nor the wood behind it). Island blocks never break, but they soak up the blast like any other.

## Tuning the knife in your hand (0.62.0)

Type `/knifepose` in chat (it works on any server; only you see it) to open a see-through screen of sliders: on the
left where the knife sits in your fist (left/right, up/down, near/far, tip, turn, roll, size), on the right where your
arm sits under it. The knife in your hand moves as you drag. **Save** keeps your pose in
`config/nightblock-knife.json`, read every time the game starts; **Copy numbers** puts them on the clipboard to send
in, so they can become everyone's default; **Reset** goes back to the built-in pose.

## Monsters come down the roads (0.61.0)

Once the map has roads, most of a night's monsters (70%, `roadArrivalShare`) come in at the far end of a road: an
arm that runs off into empty sky, or up to a zone's gate, 12 to 40 blocks from a player (`roadArrivalMin`,
`roadArrivalMax`). A puff of smoke marks where one arrives. From there they walk in along the road and leap the gaps
you have not bridged. The rest arrive anywhere around you, as before. One left far behind comes back down a road too;
one that gets stuck still turns up near its player, so a road nobody bridged cannot stall the night. Before the first
road there is nowhere to come in from, and monsters arrive as they always did. This is the first step towards gates on
the roads: knowing where the horde comes from is what makes a gate, a trap or a bridge worth placing.

## Late nights: Defences

Later hordes are bigger than one gun can clear, so the Arsenal Bench sells helpers, traps and building blocks:

| For sale | Emeralds | From night | What it is |
|---|---|---|---|
| **Sentry Gun** | 70 | 4 | Nightblock's own turret: a tripod with a red ammo drum (0.42.0). Use the kit on a block; it shoots the nearest night monster it can see within 14 blocks, twice a second, and the head kicks back with every shot. It only ever targets night monsters, your team cannot damage it, its kills pay like yours, and it hits harder every night (4 damage, +0.5 per night, at most 16: `sentryDamageMax`). It needs looking after: see [below](#looking-after-a-sentry-gun-0420). Up to 3 per player at once (`maxSentries`). |
| **Stonewarden** | 60 | 4 | a guardian of grave-stone and iron (0.38.0, [below](#the-wardens)): punches, slams the ground and draws the monsters around it off you |
| **Frostwarden** | 30 | 2 | a hooded sentinel of ice (0.38.0, [below](#the-wardens)): frost bolts that slow monsters down, and a chill that slows everything close by |
| **Gnasher Plate** | 20 | 1 | a night trap (0.59.0, [below](#night-traps-0590)): iron jaws snap shut on whatever steps in |
| **Rime Plate** | 30 | 3 | a night trap: freezes everything close by |
| **Arc Plate** | 40 | 4 | a night trap: its bolt jumps from monster to monster |
| **Cinder Plate** | 30 | 3 | a night trap: sets everything close by alight |
| **Night Bone** | 12 | 3 | offer it to a Night Hound and it might become your pet (see below) |
| Dirt, Cobblestone, Oak Planks | 2 - 3 | 1 | 16 dirt, 32 cobblestone, 32 planks, for building |
| Barricade, Cobwebs, Shield, Golden Apple | 5 - 12 | 1 | eight fences, four webs, a shield, an apple |
| Spike Traps, Barbed Wire, Slime Traps | 8 - 10 | 2 | only shown when **Simply Traps** is installed |
| Basic Turret | 60 | 4 | only shown when **TACZ Turrets** is installed |

![A Sentry Gun: three legs, a gun head with an amber lamp, and the red ammo drum with its glowing gauge](docs/sentry.png)

### Looking after a Sentry Gun (0.42.0)

A Sentry Gun is no longer bought once and forgotten. It hits hard enough to hold a corner on late nights, but only if
someone keeps it going:

- **Ammo.** It carries 200 shots (`sentryAmmo`) and stops when the drum runs dry: it clicks, smokes, and its owner is
  told. The glowing gauges on the drum shrink as it empties, and its name shows the count. **Right-click it holding
  emeralds** to refill it: 8 emeralds for a full drum (`sentryRefillCost`), less if it is only part empty.
- **Monsters fight back.** A firing Sentry is noticed: every two seconds it draws up to two monsters near it onto itself
  for a few seconds (`sentryDraw...`; never bosses). Left alone it gets torn down. It has 80 health (`sentryHealth`);
  **right-click it holding an iron ingot** to mend 15 (`sentryRepairPerIngot`), or mend it fully for emeralds at its panel.
- **Upgrades.** Right-click it **empty-handed** to open its panel: refill, mend, pack it up, and four upgrades of two
  levels each (30 then 60 emeralds, `sentryUpgradeCosts`): **Long Barrel** (+4 range), **Quick Feed** (shoots faster),
  **Frost Rounds** (its hits slow monsters down) and **Bigger Drum** (+150 shots). Packing a Sentry up (sneak +
  right-click, or the panel) keeps its upgrades, ammo and damage in the kit, and the kit's name lists them.

### The wardens

![The Frostwarden and the Stonewarden](docs/wardens.png)

Nightblock's own two defenders (0.38.0; before that the page sold a plain iron golem and snow golem). Bought from the
page, a warden appears next to you and **follows you**. **Right-click it** with an empty hand to have it **hold the spot**
where it stands; right-click it again and it follows you once more. Left behind (another island, a fall), it catches
up. Neither can be hurt by your team, by the other defenders, by falling or by being stuck in a wall, and both heal
slowly while there is nothing to fight. Their kills pay the team.

- **Stonewarden** (150 health, armour 10). It fights night monsters within 10 blocks of its spot (or of you, when it
  follows): its fists hit for 8, +0.6 a night, at most 16. Every 4 seconds, when monsters crowd it, it raises both fists
  and **slams the ground**: everything within 3.5 blocks is hurt, thrown back and slowed. Every 2 seconds it **calls the
  monsters within 8 blocks onto itself**, and for a few seconds they go for it instead of you, so it holds a doorway or
  a bridge while you shoot. It is slow, and a long night wears it down: keep the crowd off it.
- **Frostwarden** (60 health). It floats behind a turning frost crystal and shoots a **frost bolt** at a night monster
  within 14 blocks about every second (2 damage, +0.25 a night, at most 6): the monster is slowed (Slowness II for 4
  seconds) and shivers with frost. Every 5 seconds, when monsters come close, it lets out a **chill**: everything within
  5 blocks is slowed harder for a while. It hardly hurts anything; it makes the horde easy to hit.

Tested in the dev client on night 6 (0.38.0): with one of each holding the home island, they cleared the night between
them without a shot from the player, and the Stonewarden came out of it at a third of its health. The numbers are all
in `settings.json` (`stonewarden...`, `frostwarden...`, `wardenRegenPerSecond`); health and armour apply to wardens
bought after a change. A `shop.json` from before 0.38.0 gets its Iron Guard and Snow Sentry swapped for the wardens.

Up to 3 helpers (wardens) at a time. Anything a helper or another mod's turret kills still pays the team. Helpers and
Sentry Guns are cleared away when a run ends. The page is `shop.json`: any item id from any mod can be sold there
(`item`, `count`, `cost`, `minNight`), or a helper to summon (`summon`: an entity id). Entries whose mod is missing are hidden.

### Night traps (0.59.0)

![Night traps: the Cinder and Arc plates going off; the Rime Plate's ice needles; the Rime and Gnasher set; the Gnasher's jaws shut on a husk's legs](docs/traps.png)

A night trap is an iron plate you put on top of any block. It goes off when a monster steps on it, then resets
itself: the blades sink back, and a click and the lamp lighting up again tell you it is set. While it resets the lamp
is dark. Players, pets, wardens and Sentry Guns never set one off.

| Trap | Resets in | What it does |
|---|---|---|
| **Gnasher Plate** | 2.5 s | an open iron frame of two toothed jaws (0.60.0): they snap shut, deal full damage to everything standing in it, and hold it nearly still until they open again |
| **Rime Plate** | 6 s | tall ice needles shoot out of the plate (0.60.0): everything within 2.5 blocks takes a little damage, is slowed to a crawl for 5 seconds and frosts over |
| **Arc Plate** | 5 s | rods spring up and spark: a strong hit on the monster on the plate, then the bolt jumps on to 3 more within 6 blocks of each other |
| **Cinder Plate** | 4.5 s | the vents breathe fire: everything within 1.8 blocks catches fire for 7 seconds |

Damage grows each night like the Sentry Gun's (5, +0.5 a night, at most 15). Kills pay whoever put the trap down.
Each trap has 30 uses, then crumbles. Right-click one to see how many it has left; right-click it holding emeralds to
top it up (3 uses an emerald); sneak + right-click to pack it up, uses and all. Up to 8 traps per player at once
(`maxTraps`). Traps are cleared away when a run ends. Settings: `maxTraps`, `trapUses`, `trapUsesPerEmerald`,
`trapDamage`, `trapDamagePerNight`, `trapDamageMax`, `gnasherCooldown`, `rimeCooldown`, `arcCooldown`,
`cinderCooldown` (in ticks) and `arcJumps`.

These are the first Nightblock models made with GeckoLib. In 0.60.0 the Gnasher (now an open jaw frame) and the Rime
(ice needles from eight collars round a snowflake lamp) were redrawn, taking ideas from the reference art. The models, animations and textures come from
`tools/make_traps.py`.

### Relic pets (0.190.0)

![The pets and the Pets page](docs/relic_pets.png)

The Relic Shrine has a **Pets** page. A pet is bought **once, with stars** (30 each), and is yours for good, in every run and
every world. It does not come along by itself: each run you **call it with 25 emeralds**, and only at a Relic Shrine that stands
in the world. `/nb menu` shows the page and sells the pet, but cannot call it. One pet each at a time; calling another
sends the first away. None of them fights, and they are never stronger from one run to the next.

| Pet | What it does | What is wrong with it |
|---|---|---|
| **The Blind Dog** | Goes a few steps ahead, to one side of you, and points, growling, toward the nearest special monster or boss within 48 blocks, through walls too. Within 16 blocks it bares its teeth. Once you have looked at the monster yourself it lets it go | Skin has grown over where its eyes should be |
| **The Hand** | Fetches what lies about within 24 blocks, emeralds first, and lays it at your feet. It leaves powerups, things somebody threw down, and things lying nearer to a friend | It is somebody's left hand, with the wedding ring still on |
| **The Lantern Moth** | Flies to the marker of a friend who is down within 40 blocks and hangs its light over it, calling, until they are up. With nobody down it hangs over the nearest powerup. Otherwise it drifts behind your shoulder | It has a person's face, asleep. When somebody goes down, the eyes open |
| **The Pallid Hen** | Lays an ordinary egg every 5 to 10 minutes | It was cut open and sewn shut, and something in it breathes out of time with it |
| **German Shepherd** | Comes along, wags, and loves to be petted (anybody may). Sits when told, or by itself when you stand about | Nothing. It is a good dog |
| **Tuxedo Pit Bull** | The same | Nothing. It is a good dog |

- Right-click your pet to make it wait, and again to bring it along. If you get far away, or go to another place, it turns up
  beside you.
- Players, Sentry Guns and Wardens cannot hurt it, falls do not either, and no shot stops in it. Explosions, fire and lava can.
  If it dies it is gone until the next morning, and then it costs the emeralds again. The **German Shepherd** and the
  **Tuxedo Pit Bull** cannot be hurt by anything.
- It is separate from the Night Hounds below: you can have both.

Settings: `relicPets` (true), `petDogStars` (30), `petHandStars` (30), `petMothStars` (30), `petHenStars` (30), `petShepherdStars` (30), `petPitBullStars` (30), `petCallCost` (25), `petHealth` (30), `petDogRange` (48),
`petHandRange` (24), `petMothRange` (40), `petHenEggSeconds` (300). Skins, pictures and sounds: `tools/make_pets.py`. Everybody needs the same version (network 65).

### Night Bones: a hound of your own (0.39.0)

A **Night Bone** (a pale bone with a little blue moon worn into it) tames a Night Hound, sometimes. Hounds a player kills
drop one now and then (6%, the kills of your own hound and your Sentry Guns included), and the Defences page sells them
from night 3.

- Hold the bone and right-click a wild Night Hound. It always eats the bone, but only gives in one time in four at full
  health. The more hurt it is, the better the chance: about half at half health, three in four when nearly beaten.
- A tamed hound is a pet from then on: calm blue eyes and markings instead of embers, a collar (dye colours it), and
  your name over it. It follows you, sits and stands when you right-click it, heals on meat and slowly by itself (1
  health every 4 seconds), and goes after night monsters within 12 blocks of you. 30 health, 5 damage. It never breeds.
- It is not a monster any more: the night does not wait for it, it counts in no wave, Sentry Guns, Wardens and beams leave
  it alone, and nobody's shot or rocket can hurt it. Monsters it kills pay like the Sentry's do.
- Two hounds each at once (`maxTamedHounds`). With two, another bone is refused and kept. Like Sentry Guns, tamed hounds
  are gone when a run ends.

Settings: `nightBoneDropChance` (0.06), `nightBoneTameChance` (0.25), `nightBoneHurtBonus` (0.5, added in full for a
nearly dead hound), `maxTamedHounds` (2, 0 turns taming off), `tamedHoundHealth` (30), `tamedHoundDamage` (5),
`tamedHoundRegenSeconds` (4, 0: only meat heals it), `tamedHoundGuardRange` (12).

About the turret and trap mods:

- **Simply Traps 1.9** (Modrinth) - loads next to Nightblock, and its traps can be bought. What the traps do to a wave was not measured.
- **TACZ Turrets 4.7.0** (Modrinth) - needs TaCZ 1.2.0 or newer, so it does not load with TaCZ 1.1.6-hotfix. Not tried.
- **K-Turrets, Open Modular Turrets, Silence's Turrets, TONI's Base Defense** are CurseForge-only and were not tried.
  SecurityCraft was not tried either. Any of them can be sold through `shop.json`.

Two things already keep big nights playable: at most 28 monsters are alive at once (`maxAliveCap`, and 6 more for every
player after the first), and only a few specials.

### Monsters from other mods

Install any Forge 1.20.1 monster mod next to Nightblock and its monsters join the nights by themselves. Each one is
placed by its own numbers, so that it turns up when players can afford to deal with it:

- Nightblock reads its health, armour, attack damage and speed, and whether it flies or shoots.
- It works out how many seconds one player needs to shoot it dead on a given night. A player's damage per second is taken as
  `14 + 6 x (night - 1)`: the starting pistol on night 1, an SMG around night 3 (about 26), a rifle around night 6 (44),
  an upgraded rifle around night 10 (68). That is roughly what the emeralds from the nights before pay for.
- Dead within 2 seconds by night 6 at the latest: a **common** monster, from the first night that is true.
  Within 5 seconds: a **special** (only a few alive at once), not before night 3. Anything tougher: a **boss**, on the first
  boss night where 15 seconds is enough, by night 15 at the latest with its health scaled down to fit.
- Its hit is capped so it takes at least four hits (common), three (special) or two and a half (boss) to down a player,
  and its speed is capped at a fast zombie's.
- Emeralds per kill follow how long it takes to kill.

However many monsters a mod adds, they share a fixed part of the night: half of the spawns are Nightblock's own monsters
(`modMonsterShare`), and specials are picked separately from common monsters (`specialShare`), so 150 new entries do not
push the ordinary zombies out or turn every spawn into a special.

`/nb mobs plan <mod>` prints (and saves to `config/nightblock/plan-<mod>.txt`) what every monster of a mod would get and
why. `/nb mobs import [mod]` adds them by hand if you turned the automatic part off (`"autoAddModMonsters": false`).
A monster you remove from the roster is not added again.

Everything can still be changed per monster in the Monster Roster: **`/nb mobs`** (host and operators only):

![The roster menu](docs/roster.png)

- on / off
- role: common, special, boss, or pack night
- ability: any of the tricks above can be given to any monster
- first night, how common, health, damage, speed, emeralds per kill
- **Try it now** - spawns one next to you

![Monsters from other mods in a wave](docs/mod-monsters.png)

Tried with Nightblock 0.5.0 on Forge 47.4.0, all of these loaded together. Every monster that was added was then spawned
as a wave monster next to a test player and checked: is it there, does it stay, does it come for the player, does a
player's hit kill it, are emeralds paid.

| Mod | Added | Notes |
|---|---|---|
| The Box of Horrors 0.0.11.1 (needs GeckoLib, playerAnimator, KuroLib) | 88 of 154 entities | the balancer leaves out 22 by their numbers (12 cannot move, 10 are not hostile or have no health to speak of). 44 more failed the check and are on the skip list |
| Cryptozoologicraft 1.4.0 | 25 of 42 | the rest are animals, water creatures, or failed the check (2) |
| Mutants and Zombies 2.1.0 (needs Advanced Wall Climber API) | 8 | |
| Trevor's Cryptids 1.1.0 | 8 | |
| Undead Nights 3.0.0 | 3 | its own horde nights were not tried alongside Nightblock's |
| Zombie Awareness 1.13.1 (needs CoroUtil) and TACZ-Sound Attracts Zombies | - | load without errors; what they change was not measured |

The skip list (`importSkip` in `settings.json`) holds the 46 that vanish right after spawning, stand still, are props or
decoys, or took no damage from the test player's hit - for example Slender Man, Herobrine, Michael Myers, Freddy Krueger,
the Unown and the Xenomorph. A monster like that would leave a night that never ends. You can still add any of them by
hand in the roster. The check is one short trial per monster, not a played night: a monster that passed can still turn out
awkward, and the roster's on/off switch is one click.

Some of these mods have monsters that are a lot for a five-year-old. To choose them one by one instead, set
`"autoAddModMonsters": false` and add the ones you want in the roster.

Everything you change there is written to `mobs.json` straight away. Nightblock already stops monsters spawning on their
own and decides what comes each night, so you do not need a separate spawn-control mod for that.

If you had an older Nightblock: 0.6.0 replaces `phases.json` with the new phases once (the old file is kept as
`phases-before-0.6.json`), adds the building blocks to `shop.json`, and removes the bedrock under the block of an existing
world. Your `mobs.json` is kept. New monsters are added to it once, the built-in specials and
bosses are switched over to their own models, and monsters from installed mods are added the first time the world starts.

## Commands

| Command | Who | What |
|---|---|---|
| `/nb` or `/nb menu` | all | the Relic Shrine's screen: upgrades, first gun, spares, record |
| `/nb ready` | all | vote to skip to nightfall |
| `/nb hints` | all | show yourself the hints again from the start |
| `/nb stats` | all | run and lifetime numbers |
| `/nb assist [player] [0-8]` | host / op | assist slider |
| `/nb assist <player> autoreload on / off` | host / op | their empty gun reloads by itself |
| `/nb give <weapon> [player]` | op | hand out a configured weapon |
| `/nb shards <player> <amount>` | op | add or remove shards |
| `/nb night start / clear / set <n>` | op | control the night |
| `/nb mobs` | op | the Monster Roster menu |
| `/nb mobs add <entity id>` | op | add a monster to the roster by id |
| `/nb mobs list [mod]` | op | monsters you could add, by mod |
| `/nb mobs plan <mod>` | op | where the balancer would put each monster of a mod, and why |
| `/nb mobs import [mod]` | op | add every suitable monster of a mod (or of all mods) |
| `/nb spawn <name or entity id>` | op | spawn one roster monster now |
| `/nb powerup <type>` | op | trigger a pickup |
| `/nb newrun` | op | end the run and start a fresh island |
| `/nb fix` | op | what looks stuck in this run, and what to do about it (0.177.0; every `/nb fix` works from the server console too, and is written to the log) |
| `/nb fix zone <zone>` | op | brings the next thing to an open zone now, as a night would: its structure when that is due, else an island or a road |
| `/nb fix key [count]` | op | gives the team a key |
| `/nb fix gate <zone>` | op | opens the gate to a locked zone, with no key used |
| `/nb fix beaten <structure>` | op | a structure that is here counts as beaten: its key, its stars for whoever is online, and its place in the count of guardians |
| `/nb fix fight` | op | calls off a guardian fight that hangs: the team wakes at the mist and the guardian is whole again; a fight whose structure is gone from the map is ended too |
| `/nb fix player <name>` | op | brings a player home from wherever they are, back on their feet if they were down |
| `/nb island` | op | bring in the next sky island now (a piece of road once every island is here) |
| `/nb debug press [metal]` | op | puts up a Cartridge Press five blocks in front of you, facing you: copper, iron, gold or diamond |
| `/nb debug grinder` | op | puts up the Foundry's Grinder five blocks in front of you, facing you |
| `/nb debug grid` | op | the map of this run: every cell, level by level |
| `/nb debug road [kind]` | op | bring in a piece of road now (`hall`, `elbow`, `tee`, `cross`, `stairs_up`, `stairs_down`, or `long` for a piece of two or three cells) |
| `/nb debug structure` | op | bring in the next structure now |
| `/nb debug key` | op | give the team a key |
| `/nb debug gotogate` | op | takes you to the front of a locked gate whose zone is known, facing its lock |
| `/nb debug gotoshop` | op | takes you in front of the next island shop in turn, facing its keeper |
| `/nb debug hours <-1..2>` | op | holds every shop open (0), about to shut (1) or shut (2) whatever the hour, for testing shutters and doors; -1 gives it back to the clock |
| `/nb debug guardianmove <move>` | op | the nearest guardian does that move now, at you (the Tollkeeper: `sweep`, `slam`, `charge`, `due`, `leap`; the Sexton: `spade`, `beam`, `swing`, `tether`; the Old Gardener: `rake`, `spores`, `grab`, `sink`, `share`; the Furnace Master: `hammer`, `slag`, `kick`, `forge`, `chase`; the Bellringer: `toll`, `lash`, `drop`, `rope`, `ring`, `share`; the Grave Warden: `hook`, `bash`, `stones`, `rush`, `daze`, `share`; any: `break`, his guard broken) |
| `/nb debug guardianorder <beaten>` | op | guardian fights count that many guardians beaten before them, so the later, harder fights can be tried (-1: the real count) |
| `/nb debug ferry <keys>` | op | the Ferryman counts that many keys (-1: the guardians really beaten) |
| `/nb debug coil [percent]` | op | everyone down to the Coil's fight; with a percent, sets the Coil's health |
| `/nb debug gate` | op | open the first locked gate, as a key would |
| `/nb debug zone` | op | something arrives in every open zone behind a gate |
| `/nb debug bonus` | op | what a quiet night may bring a finished zone: a spare island or a second structure |
| `/nb islands` | op | list this run's islands, their nights, guns and machines |
| `/nb testmap [go\|open\|rebuild\|leave\|clear]` | op | the test map: everything on a grid, to look at or open in a workshop |
| `/nb island edit\|new\|save\|import\|revert\|leave` | op | the island workshop: build islands by hand (see Sky islands) |
| `/nb balloon` | op | send a supply balloon now |
| `/nb box` | op | move the Mystery Box now, if nobody used it today (the dusk rule); says where it is |
| `/nb coil [arches\|below\|head] [bearing]` | op | show the Coil now, far off (see Look and music) |
| `/nb coil adjust` | op | move the hit boxes of the Coil's eyes and mouth with sliders, on a Coil that holds still (0.182.0) |
| `/nb devour [home] [seconds]` | op | the Coil marks a piece of the map (or home) now and eats it after that many seconds |
| `/nb area rod` | op | the Surveyor's Rod, for marking a [protected area](#protected-areas) |
| `/nb area mark <name>` | op | protect the box between the two corners you marked with the rod |
| `/nb area box <from> <to> <name>` | op | protect a box by its corners, typed (`~` works) |
| `/nb area list` / `here` | op | every protected area / the one you are standing in |
| `/nb area remove <name>` / `clear` | op | stop protecting one area / all of them |
| `/nb reload` | op | re-read the config files |

### Protected areas

A protected area is a box nobody can change: no block in it can be broken or placed, by a player, a monster
clawing through, an explosion, a piston, a bucket or a trampling foot, and item frames, paintings and armour stands in
it stay put. Doors, chests, buttons and the machines inside still work. It is for keeping a building whole, such as a
shop or a keeper's house, through every night.

To make one, an op runs `/nb area rod`, **left-clicks** a block for one corner and **right-clicks** a block for
the opposite corner, then names it: `/nb area mark The Old Inn`. Both corner blocks are inside the box. While you
hold the rod, every area nearby shows as a gold outline and the corners you are marking as a pale blue one. Trying to
break or place inside says *This place is protected* above the hotbar.

![Protected areas: the gold outlines, seen while holding the Surveyor's Rod](docs/areas.png)

Areas an op marks are saved with the world and stay where they were marked. Each new run starts somewhere new, so an
area marked in one run keeps guarding that run's spot, not the next one's. The booths of [shopkeepers](#sky-islands) are
protected areas the game makes for one run (`/nb area list` shows them as *this run*); they go when a new run begins. An op in creative mode can still build
inside one, so it can be changed without removing it (`opsBuildInAreas: false` stops that too). `protectedAreas:
false` switches every area off without forgetting them.

Not covered: water or lava flowing in from outside, and fire spreading across from outside.

## Tuning it

Everything is JSON in `config/nightblock/`, created on first start. Edit, then `/nb reload`.

- `settings.json` - wave size and scaling, prices, shard rates, assist strength, perk and upgrade costs, sounds,
  the balancer's numbers (`plan...`), the Sentry Gun's numbers (`sentry...`).
- `mobs.json` - the night roster (the Monster Roster menu edits this file for you). Any entity id works, including mobs
  from other mods: `"special": true` for a capped special, `"boss": true` for boss nights, `"pack": true` for pack nights,
  `"ability"` for one or more of `bomber`, `wailer`, `armored`, `caller`, `bile`, `pounce`, `slam` (comma-separated). A negative `weight` means switched off.
  Entries whose mod is not installed are skipped.
- `shop.json` - the Defences page: items from any mod, or helpers to summon.
- `islands.json` - the sky islands and what their stalls sell.
- `zones.json` - the zones of the map: how their roads look, their islands, their structure.
- `imported.json` - which monsters of other mods have been offered to the roster already (delete it to offer them all again).
- `weapons.json` - every weapon: item id + NBT, crate weight, bench price, shard price for the starting-weapon unlock.
- `phases.json` - what the block turns into, chest loot, the station handed out at each phase.

### Clawing

In `settings.json` (the host's or the server's):

| Setting | Default | What it does |
|---|---|---|
| `clawing` | `true` | `false` turns it off: walls are walls again |
| `clawSpeed` | `1.0` | 2 is twice as fast, 0.5 half |
| `clawNightScale` | `0.15` | how much faster each night after the first |
| `clawBlockedSeconds` | `3.0` | how long a monster makes no headway before it starts |
| `assistClawEasePerLevel` | `0.2` | monsters after a helped player claw this much slower per assist level |
| `leaping` | `true` | `false`: a monster with nothing to claw only comes round another way |
| `leapRange` | `14` | how near it has to be to leap, in blocks |
| `leapWindupTicks` | `20` | the warning before it goes (20 is a second); bosses take twice as long |
| `leapCooldownTicks` | `100` | how long one monster waits between its own leaps |
| `leapGapTicks` | `30` | the least time between two monsters starting a leap at the same player |
| `assistLeapEasePerLevel` | `0.3` | monsters after a helped player wait this much longer between leaps per assist level |

How long a block lasts against one ordinary monster on night 1: 5 seconds per point of hardness for wood, 12 for
stone and metal, 6 for everything else, never less than 1.5 seconds or more than 3 minutes. Up to three monsters can
work on one block; big ones (by health) claw up to four times as fast. A block nobody has touched for 5 seconds
mends. A leap is aimed like a thrown ball: the flattest arc that comes down on you from above with nothing in the
way of the monster's body; if there is no such arc it does not jump. `/nb debug state` shows how many are clawing,
how many blocks have gone and how many leaps there have been.

### Look and music

All of this happens on each player's own computer, and each player sets it in their own `settings.json`:

| Setting | Default | What it does |
|---|---|---|
| `gloom` | `1.0` | the haze, the motes on the air, the bell, wind and whispers: 0.5 is half as thick, 0 is none |
| `gloomNightSight` | `46` | how many blocks you can see into the night's haze |
| `eyesInTheDark` | `true` | the eyes |
| `theCoil` | `true` | the Coil (below). `false` here hides it for this player; `false` on the host or server stops the sightings for everybody |
| `groundMist` | `1.0` | the mist on the ground ([Ground mist](#ground-mist-0440)), on this player's computer: 0.5 thinner, 0 off |
| `zoneBanners` | `true` | the name of a place across the screen (below). `false` here hides it for this player; `false` on the host or server stops it for everybody |
| `fancyFonts` | `true` | the mod's own typefaces for big text ([Lettering](#lettering)). The host's or server's value decides the night titles; a player's own value decides their place banner |
| `protectedAreas` | `true` | [protected areas](#protected-areas) are in force; `false` switches them all off without forgetting them |
| `opsBuildInAreas` | `true` | an op in creative can still build inside a protected area |
| `shopkeepers` | `true` | shop islands get a booth with a shopkeeper; `false`: the old Market Stall block |
| `hints` | `true` | hint cards at the moment they are of use (see Hints and tips) |
| `newsInChat` | `false` | `true`: everything the game says goes in the chat box, as before 0.93.0 (the server decides) |
| `downTips` | `true` | tips on screen while you are down, and one on a card when a run is lost |
| `boothModel` | `true` | a shopkeeper's booth is one modelled piece; `false`: built of blocks as in 0.31.0 |
| `shopPlaces` | `true` | the Old Road's eight keepers and the Knight's Rest have a place of their own (0.182.0); `false`: booths for all |
| `keeperToolCost` / `keeperDirtCost` / `keeperDirtChance` | `1` / `2` / `0.4` | every shopkeeper's wooden tools and sixteen dirt, in emeralds, and how often a keeper has dirt that day (0 to 1); the benches cost `stationSpareCost` |
| `keeperLook` | `"peddler"` | what shopkeepers look like: `"peddler"` (Nightblock's own figure) or `"villager"` |
| `soundtrack` | `true` | `false` gives the game's own music back |
| `musicVolume` | `0.7` | how loud the mod's music is, under the game's Music slider |
| `musicEarlyNights` | `8` | the last night with the first nights' music; the heavier pieces come after it |

#### Entering a place

Walk into another zone and its name fades in across the middle of the screen, pale letters on a dark band with a thin
rule under them, and a bell sounds far off: **The Old Road**, **The Cemetery**, **The Sunken Garden**, **The Foundry**.
Step into a structure's cell and its name comes up the same way (**The Tollkeep**, **The Hollow Chapel**), with a
deeper bell. You see it when you first join, too. The place has to hold for about a second, so walking along a border
does not set it off again and again, and coming back out of a structure into the zone you were already in says nothing.

![The Tollkeep](docs/banner_tollkeep.png)

![The Cemetery](docs/banner_cemetery.png)

#### Lettering

Big text has its own typefaces (0.28.0):

| Where | Typeface |
|---|---|
| Night titles (**Night 3**, **Night 3 Survived**, **Game Over**), a power-up's name, the name of a zone you walk into | Manuskript Gothisch (blackletter) |
| The name of a structure you step into | Cinzel (Roman capitals) |
| The line under a title (**They are coming.**, **+2 stars**) | Imperator (book serif) |
| Chat, hints, counters and other small text | the game's own pixel font |

Blackletter is kept to a few large words, where it reads. A letter a typeface does not have comes out in the game's
font. `fancyFonts: false` in settings.json puts everything back in the pixel font (titles go back to bold capitals).

![Lettering](docs/fonts.png)

The typefaces ship inside the jar, in `assets/nightblock/font/` with their notices: Manuskript Gothisch by Peter
Wiegel (SIL Open Font License, also GPL with font exception), Cinzel by Natanael Gama / The Cinzel Project Authors (SIL
Open Font License), Imperator by Paul Lloyd (listed as "100% Free" on dafont.com; the download has no license file).

#### Where the wonder weapons' sounds come from (0.115.0)

All 45 wonder weapons' own sounds (18 of them since 0.133.0, the last six since 0.135.0) are made by `tools/make_wonder_sounds.py` from synthesis, the author's own recordings and
public domain (CC0) clips:

- [60 CC0 Sci-Fi SFX](https://opengameart.org/content/60-cc0-sci-fi-sfx) by rubberduck (OpenGameArt), CC0
- Industrial Percussion Kit, Risan Church Bells and Pots & Pans Drum Kit by Signature Sounds (signaturesounds.org), CC0
- [VCSL](https://github.com/sgossner/VCSL) by Versilian Studios, CC0

The Disco Hen dances to [Pulsar](https://opengameart.org/content/pulsar-famitracker-2a03) by celestialghost8
(OpenGameArt), CC0. Clip by clip: `tools/wonder_sources/sources.csv`.

#### The Coil

Something lives out in the haze, and it is far too big. Every so often the fog thins in one quarter of the sky and
there it is, for a minute or so, before the fog takes it back:

- **arches** - three loops of a body thicker than an island is wide, up out of the fog and back down into it, thin
  dagger blades leaning back along its spine and sliding along as it goes by, each loop further off than the last;
- **passing below** - a length of it sliding under the islands, down in the void. Look over the edge;
- **the head** (mostly at night) - a neck comes up out of the fog, as high as the sky goes, and a head turns down
  towards the islands: a long narrow skull, a grin of jagged white lips running from the snout back up under small
  white-ringed eyes, needle teeth, a jaw that works slowly as it moves. Partway through, **it turns its face to you
  and stares** - the long dark head end on, its mouth a great V down the front edged with those white lips - and
  then it looks away again.

Since 0.52.0 the head is a modelled 3D head (built in Blender: `tools/coil/make_coil.py` makes
`tools/coil/coil_head.blend` and exports `assets/nightblock/coil/head.bin`), and it is **the same head** that comes up
to eat islands (below): only its size and pose differ. Its neck carries a fan of thin dagger blades, and the blades
along the arches are the same blade, side on.

Since 0.94.0 the head is hand-finished in Blender: a new skull, jaw and eyes, with the teeth, lips and mouth painted by
hand, and a row of spikes down the neck. `coil_head.blend` now holds that hand-made head, so **don't run
`make_coil.py` without `--export-only`**: that rebuilds the old script-made head over it. To change the head, edit the
.blend, keeping each object's `part` property (0 skull, 1 jaw, 2 neck), the `coil_*` material names, the jaw's origin
on its hinge, and the two `coil_eye_L`/`coil_eye_R` empties at the eyes. Then export with
`blender --background --python tools/coil/make_coil.py -- <repo> --export-only`.

Since 0.96.0 the head is not flat colours any more. The game shades every corner of it itself: the skin mottled in
patches of grey-green rot and old bruising, darker on top and paler underneath and in the creases round the mouth; the
lips wet and dark where they meet the teeth, greyer where they meet the skin; the teeth yellow-brown at the gum and pale
at the tips; the mouth deep red at the back. **Vertex Paint wins over that:** paint any mesh of the head in Blender
(Vertex Paint mode, on its active Color Attribute) and export, and wherever you painted shows your colour instead. The
colour the attribute started with (pure black or pure white, whichever covers more of it) counts as not painted, so you
only need to paint the parts you want to change, such as pupils, scars or gums.

By day it is a darker shape in the haze. At night it is all but invisible - a shade paler than the dark - until
silent sheet lightning goes off behind it and it stands there black against the flash. A long, low call comes with
it, from no direction in particular.

![The Coil by day](docs/coil.png)

![The head, at night](docs/coil_head.png)

![Side on](docs/coil_jaw.png) ![Staring](docs/coil_stare.png)

![Lightning behind it](docs/coil_lightning.png)

![Passing below](docs/coil_below.png)

It is painted on the sky, behind everything else, always in the same compass direction for everybody: it has no place
in the world, so nobody can get any nearer to it. It never comes closer - except when it feeds (below). The server decides when and where,
so everybody sees the same thing at the same moment; each player's own computer does the drawing. Nothing in chat
says it is there.

| Setting | Default | What it does |
|---|---|---|
| `theCoil` | `true` | see above |
| `coilMinutes` | `9` | about how many minutes pass between sightings (they come half as often again at night). Read on the host or server |

#### When the Coil feeds (0.45.0)

From night 6, at some dawns, it **marks** a piece of the map - an island
or a piece of road, or two or three side by side - and a countdown at the top of the screen says which. **It never eats more than half
of what has drifted in since it last fed** (0.46.0), so the map always comes out ahead: a quiet stretch with few new
pieces means no feeding at all. Since 0.137.0 it is hungrier as the nights go by: at most every third night
and half the time to begin with, every second night and 65 % from night 12, any night and 80 % from night 18. Everybody sees its head turn
towards the marked ground and stare. Then it dives under the clouds, and the ground shows the countdown: souls rising
off its edges and through it, a red haze thickening over it, a rumble from below that comes louder and closer
together, the length of it sliding past underneath. The countdown stays up until
it rises, and anyone standing there is told to get off.

When the time is up (2:30) its head comes up from under the clouds snout first - the same head that stares from the
sky, now hundreds of blocks long: jagged white lips, needle teeth, a white-ringed eye, dagger blades down its neck -
jaws gaping round the marked ground, and **snaps shut**: every block of it, and everything still standing on it, is
gone, and the head sinks away again. It turns side on to whoever is watching, so the jaws open left and right. What is left is a gap to bridge, and room on the map for new pieces to drift into.

**The bite looks bitten** (0.87.0): the mouthful it takes is a ragged hole ringed with tooth marks and dragged gouges, a
torn crescent of ground hangs there as the head sinks, and then that breaks off in lumps and falls. By the time the
news says it is done, every block of the piece is gone, as before: nothing is left to stand on, and nothing beside, over or
under it that was not marked is touched. The falling blocks are only a picture; they never land on anything. Its neck
comes up out of a bank of fog low in the void, so you never see where it ends; the arches in the sky have one along
their foot too. (The Nightblock PSX shader darkens the haze over it to match the void, so update the pack along with the mod.)

![Bitten: a torn crescent of the Chapel of Rest left hanging, about to break off](docs/coil_bite_torn.png)

![The bite: rising, jaws open round the ground](docs/coil_bite.png) ![Shut](docs/coil_bite_shut.png)

- **Players caught on it are swallowed whole:** they go down, with no marker anyone could reach to revive them (they
  get up with everyone at dawn, or at once by day). **They start over** (0.108.0), by day or by night: everything they
  carry, their ender chest, emeralds, levels, perks and self-revives are gone, and they have what a run begins with. Only
  their stars, and what stars bought, are left. No self-revive saves anybody from it. What is in chests elsewhere stays.
- Pets and wardens bolt to their owner if the owner is somewhere safe; Sentry Guns and anything else go with it.
- **Islands eaten come back:** a design it ate may be dealt again two nights later (`devourReturnNights`), the same
  island or, once the run's own are all out, another one.
- **Source blocks eaten grow back** in their old spot a full day later (`devourSourceReturnTicks`), floating on their
  own. When a new piece drifts into that spot, the floating source block goes (0.46.0).
- **When the map is full** - no room anywhere for a piece the game needs - the next dawn's feeding is a sure thing
  (`devourWhenNoRoom`).
- **No island is safe** (0.105.0): Star Isle and structures are eaten like anything else, an island together with its outlying
  lobes. Star Isle comes again a few nights later, and so does a structure, with its vault shut and the key in it. Only a locked
  gate is left alone.
- **It goes for what you built** (0.105.0): the more blocks the players have put down on a piece, the likelier that is the one.
  With a big base on one of nine pieces it picked the base six times out of ten in a test.
- **You can call it** (0.105.0): a Moon Amulet used under a [blood moon](#blood-moons-01050) brings it to the ground you stand on.
- **Home is on the menu** (0.46.0; one piece among the others since 0.105.0), by day unless somebody calls it: home alone, with a
  **7-minute** countdown (`devourHomeWarnSeconds`) so you can carry what you need over to another island. Chests and
  everything in them go with it. While home is gone you get up, and anyone falling off is put back, on Star Isle (or, when that is gone, the nearest island); the
  home block grows back where it was a full day later, alone in the sky, and you build out from it again. It keeps
  the phase it was on.
- **Workbenches it cannot stomach** (0.46.0): an Arsenal Bench, Relic Shrine, Perk Shrine or Mystery Crate on the
  ground it eats is spat back out onto Star Isle.
- **Spare workbenches** (0.46.0): `/nb menu` has a **Spares** page once the block has given one this run - another
  Arsenal Bench, Relic Shrine and so on for 25 emeralds (`stationSpareCost`). A bench lost to the Coil, the void or a
  night's swallowing is never the end of a run, and a big group can have one each.

| Setting | Default | What it does |
|---|---|---|
| `devour` | `true` | the Coil feeds at all |
| `devourFromNight`, `devourEveryNights`, `devourChance` | 6, 3, 0.5 | from which night, how many nights apart at least, and how likely at a dawn that may |
| `devourSteps` | nights 12, 18 | a quicker pace from later nights: `night`, `everyNights`, `chance`. The last step reached counts; before the first, the settings above. Empty: those, always |
| `devourMaxTiles` | 3 | at most so many pieces side by side |
| `devourWarnSeconds` | 150 | the countdown from marking to the bite |
| `devourMarkWithinTicks` | 6000 | how far into the day the marking may come (it is never right at dawn) |
| `devourReturnNights` | 2 | nights before an eaten island may be dealt again |
| `devourSourceReturnTicks` | 24000 | how long an eaten source block takes to grow back (a full day) |
| `devourWhenNoRoom` | `true` | a full map makes the next feeding certain |
| `devourGrowthShare` | 0.5 | it eats at most this share of the pieces that drifted in since it last fed |
| `devourHome` | `true` | whether it may pick home |
| `devourHeat` | 8 | how much likelier it is to pick what the players have built on (0: it does not care) |
| `devourHomeWarnSeconds` | 420 | the countdown when it is home |
| `stationSpareCost` | 25 | emeralds for a spare workbench in `/nb menu` |

`/nb devour [seconds]` (op) has it mark something now, with that countdown (or, if something is marked already, bite
that much sooner); `/nb devour home [seconds]` has it mark home.

`/nb coil` (op) shows it now; `/nb coil arches`, `/nb coil below` or `/nb coil head` picks which, and a compass
bearing after that picks where, as F3 shows facing: `/nb coil head 180` raises the head in the north (0 south, 90
west, 270 east). Its call is the sound `coil_call`, which can be swapped like any other (below); with `gloom` at 0
the call is silent. With a shader pack installed (Oculus and the like) it may not be drawn: those replace the sky. Nightblock PSX, the
shader in the mod pack, draws it.

#### The soundtrack (0.131.0)

| When | Piece | Name |
|---|---|---|
| Title screen | Nightblock | `music_nightblock` |
| By day, outside the zones | Nightblock | `music_nightblock` |
| Nights 1 to 8, outside the zones | Night Shift | `music_night_shift` |
| Night 9 and later, outside the zones | Last Rites, Bricked In (night about) | `music_last_rites`, `music_bricked_in` |
| By day in the Foundry | Cold Furnace | `music_cold_furnace` |
| A night in the Foundry | Night Shift | `music_night_shift` |
| A night in the Foundry with a boss, a blood moon | White Heat | `music_white_heat` |
| By day in the Cemetery | Pale Ash | `music_pale_ash` |
| A night in the Cemetery | Last Rites | `music_last_rites` |
| By day in the Sunken Garden | Still Water | `music_still_water` |
| A night in the Sunken Garden | Pulled Under | `music_pulled_under` |
| By day on the Old Road | Milestones | `music_milestones` |
| A night on the Old Road | The Toll | `music_the_toll` |
| By day in the Crypt | No Daylight | `music_no_daylight` |
| A night in the Crypt | Bricked In | `music_bricked_in` |
| A night with a boss, a blood moon | Colossus | `music_colossus` |
| A pack night, in any zone | Off the Leash | `music_off_the_leash` |
| The Furnace Master's fight | White Heat | `music_white_heat` |
| The other guardians' fights | Colossus | `music_colossus` |
| The Coil's fight, the stare | The Coil: The Stare | `music_coil_1_stare` |
| The Coil's fight, the bites | The Coil: The Bites | `music_coil_2_bites` |
| The Coil's fight, the mouth | The Coil: The Mouth | `music_coil_3_mouth` |
| The Coil is slain | The Coil: Slain | `music_coil_4_slain` |
| A run is lost | Lights Out | `music_lights_out` |
| A moon trial | Red Ring | `music_red_ring` |
| At an open shop | Everything Must Go | `music_everything_must_go` |
| At an open shop | Last Customer | `music_last_customer` |
| At an open shop | Fresh Today | `music_fresh_today` |
| At an open shop in the Foundry | Clocking Off | `music_clocking_off` |
| At an open shop in the Cemetery | Half Price Plots | `music_half_price_plots` |
| At an open shop in the Sunken Garden | Bring Your Own Bucket | `music_bring_your_own_bucket` |
| At an open shop on the Old Road | Last Coach Left | `music_last_coach_left` |
| At an open shop in the Crypt | Mind the Step | `music_mind_the_step` |
| At the Tinker's in the Foundry | Round and Round | `music_round_and_round` |
| At the Collector's in the Crypt | Do I Hear Four | `music_do_i_hear_four` |

All of it was written for Nightblock and is synthesised, nothing sampled or borrowed (0.179.0; the public domain pieces and
the first tunes that filled the gaps until then are gone). The one tune from elsewhere is the Disco Hen's.
`tools/make_music_cast.py` puts the pieces in and writes `assets/nightblock/music_cast.json`, the list the game goes by.

A few pieces serve in more than one place until those have their own; go from one such place to the other and the piece
plays on. Where a place has two, they take turns, night about. The music follows you into a zone after a few seconds there,
fades over at nightfall and dawn, and changes when a boss arrives or falls. "Outside the zones" is home, out over the void,
in a zone of your own in zones.json, and all through a run with `islandLayout` "drift". A piece has an opening that plays
once and a long part that then repeats; by day outside the zones it plays about twice through, and then it is quiet for 45
to 90 seconds. While a Disco Hen dances near you the music makes way for hers.

When a run is lost, whatever is playing stops dead and Lights Out plays once, under the Game Over title and the look back
after it; then the day's music comes back. It fades out if the next run begins first. A run that is won does not have it,
but one won over the Coil has The Coil: Slain in the same way.

The Coil's fight changes its music with its stages. `coilMusic` in `settings.json` on the server: `coil` is that music,
any other pool of `music_cast.json` (such as `guardian_furnace`) plays through the whole fight.
A moon trial has Red Ring from arriving in the crater until the trial is over; `moonMusic: false` leaves the moon silent.

An open shop plays a tune: its keeper's own if there is one, else its zone's, else one of three, always the same. The
keepers of a zone each have their own version of its tune (`music_shop_` and the keeper: `music_shop_smith_foundry`): the
same melody and tempo, with other instruments, another beat and a twist or two. Walk from one to the next and it changes
over in step, without starting again. It is heard from up to 16 blocks away and only from the
nearest shop. It stops when the shutter comes down, and the zone's music goes down while you are near. It has the game's
Jukebox/Note Blocks slider, and `shopMusicVolume` (0.6; 0 turns it off). Like `moonMusic`, it is each player's own setting.

**A piece for a zone** goes in the table `ZONES` in `tools/make_music_cast.py`, and then
`python tools/make_music_cast.py <the ost folder>` puts it in the game. Its pool says where it plays: the zone's
biome for its days (`foundry`, `cemetery`, `sunken_garden`, `crypt`, `old_road`), that name with `_night` for its nights
(`foundry_night`), that name with `_boss` for its nights with a boss or a blood moon (`foundry_boss`), `boss` for those
of every zone without its own, `day`, `early` and `late` for everywhere outside the zones, `guardian_furnace` and the like for a guardian's fight, `hounds` for the pack nights of every zone, `menu` for the title screen, `moon` for the moon trials, `coil_1` to `coil_3` for the Coil's stages, or `None` while it is not decided, which
leaves it out. A zone without one of these plays what everywhere plays then. A piece can have several pools. Each is two Ogg Vorbis files of one sample rate, `<name>_intro.ogg` and `<name>_loop.ogg`: the
intro plays once, then the loop repeats without a gap until the music changes. The loop follows itself as well as the
intro, so the intro has to end with the same music as the loop does. A piece that plays once, in one file, goes in the
table `ONCE` below it: its pool is `game_over` or `coil_slain`. The shops' tunes are in `SHOPS`: one mono file each, a loop by itself.
Their pool is `shop_` and a keeper's look (`shop_tinker_foundry`), `shop_` and a zone's biome (`shop_foundry`), or `shop`.
Keepers' versions of a zone's tune are in `VERSIONS`, in `shops/<tune>/<keeper>.ogg`, each exactly as long as the tune.

The easy way to use your own music is the [drop-in folders](#your-own-music-and-sound-effects-0430). In `settings.json`
you can also point a name at any other sound: `"sounds": { "music_night": "minecraft:music_disc.pigstep" }` gives every
night that one (`music_day` every day, `music_boss` the boss nights), and any other name in the table swaps that piece only.

The mod's own sound effects (made by `tools/make_sounds.py` from sine waves and noise, nothing recorded or borrowed):
`powerup_shockwave`, `powerup_full_ammo`, `powerup_double`, `powerup_one_shot`, `powerup_medic`, `powerup_drop`,
`perk_buy`, `star_buy`, `workshop_buy`, `box_open`, `revive`, `monster_leap`, `night_bell`, `ambient_whisper`, `ambient_moan`,
`ambient_wind`, `coil_call`. To swap one, either replace
`assets/nightblock/sounds/<name>.ogg` (mono Ogg Vorbis) and rebuild, or point it at any other sound in `settings.json`:
`"sounds": { "powerup_shockwave": "minecraft:entity.generic.explode" }`.

Custom music and sounds: `nightStartSound`, `nightClearSound` and `gameOverSound` take any sound id,
including ones that only exist in a resource pack.

### Your own music and sound effects (0.43.0)

Other people's recordings in Nightblock are public domain, but for the Gnomlings' from Pixabay (free to use in a game,
not to pass on by themselves; credited with the Gnomlings). The public domain ones are credited under
[The soundtrack](#the-soundtrack-01310) and [the wonder weapons' sounds](#where-the-wonder-weapons-sounds-come-from-01150).
Each player can drop their own music and sounds into two folders
in their game folder (the one with `mods/` in it), and hear those in place of the game's:

- `nightblock/music/` - folders `day/`, `night/`, `boss/` (a boss or pack night; empty means your night
  music if you have some, else the game's boss music) and
  `menu/` (the title screen).
- `nightblock/sounds/` - a folder for each of Nightblock's own sounds (`night_bell/`, `box_open/`, `revive/`...), a
  folder for each creature with one for each thing it does (`brute/ambient/`, `brute/hurt/`, `leaper/step/`,
  `sentry/shoot/`, `sentry/empty/`...), and `minecraft/<sound id>/` for any of the game's own sounds.

The folders are made the first time the game starts, each with a **`NAMING.md`** listing every name there is and what it
is for. Each creature has its own names, so giving the Brute a new groan leaves the other monsters as they were.

- Only `.ogg` (Ogg Vorbis) files play. Anything else is skipped, and the game says which files in chat when you join.
  Audacity (free) converts: File > Export Audio > Ogg Vorbis.
- File names do not matter. Several files in one folder: one is picked at random each time (for music, one piece
  after another).
- Sounds in the world should be mono, or you cannot hear where they come from (the game warns about stereo ones).
- Restart, or press F3+T in game, to hear changes. Empty a folder to get the game's sound back.
- It is all on your own computer: nothing is sent to the server or to friends, who hear their own files (or the game's).
  A dedicated server needs nothing.

**The Sound Manager** (`tools/Nightblock-Sounds.bat`, with `nightblock-sounds.ps1` beside it) does the filing for you:
pick a folder with your music and sounds (Ogg, MP3, WAV, FLAC, M4A), choose from a drop-down what each one plays as
(files named like a slot, such as `night_bell02.ogg`, are matched for you; "(not used)" leaves the game's own sound), and
*Install into the game*. With [ffmpeg](https://ffmpeg.org) installed it converts to Ogg and makes sounds in the world mono.
Re-installing clears what it installed last time and keeps one copy of identical files, so updating a song never
leaves the old one behind; files you put in the folders by hand are left alone. Your choices are saved in the folder
(`nightblock-sounds.json`). *Export* packs the used files and your choices into one `.nbsounds` file; on another
computer, *Import* it and it installs there in one go.

To compare before you choose, the second row plays sounds: *Play my file* plays the selected file (or double-click its
name), and *Play the game's sound* plays what a slot sounds like now, the sound your file would replace (the Brute's
hurt is Minecraft's zombie hurt, the night bell is Nightblock's own bell). The slot box follows the row you are on, or
pick any slot in it to browse. Press again for the next variant when the game has several. It reads the sounds straight
from Minecraft's assets and Nightblock's jar, and plays them with ffplay (part of ffmpeg) or Windows Media Player.

Under the hood the folders become a resource pack the game always has on ("Your own sounds and music" in the resource
pack list), so the volume sliders and subtitles work as usual. Timeless and Classics Zero's gun sounds come from its gun
packs, not from here.

Player progress is in `<game folder>/nightblock/profiles/<uuid>.json` - the host's `.minecraft` folder for
singleplayer and LAN, the server folder for a dedicated server.

## Building

`gradlew build` (JDK 17). The jar lands in `build/libs/`.
`gradlew runServer` starts a dev server with `/nb debug ...` test helpers enabled (stand-in players, menu clicks).
