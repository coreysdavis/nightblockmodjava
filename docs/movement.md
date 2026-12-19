# Movement: why a night is something you run through

The wave-survival games Nightblock borrows from reward a player who keeps moving: leading the crowd round in a loop,
side-stepping a swing, running to the thing that just dropped. Standing in one spot works for a few rounds and then
stops working. This page says **if** that is really designed in, **why** it works, **how** it is put into numbers,
what Nightblock's rules are, and how every monster on the roster measures against them.

Run `/nb mobs audit` at any time for the table at the bottom, measured on whatever is installed (other mods'
monsters included). It is saved as `config/nightblock/movement-audit.txt`.

## 1. If: is it designed in?

Yes. It is not one rule but several small ones that all push the same way. The numbers below marked **[script]**
were read for this page from the Black Ops 1 zombie scripts (a community copy of them: the game can override some
from a data table, so treat them as the defaults). Those marked **[memory]** are well-known values that were not
re-checked here.

| What | Value | Source |
|---|---|---|
| Zombies alive at once | 24 | [script] `zombie_ai_limit` |
| Time between spawns | 2.0 s, 5% shorter each round, never under 0.08 s | [script] |
| Zombie speed | a roll of `8 x round + 0..35`: 35 or less walks, 70 or less runs, more sprints | [script] |
| Zombie reach | 64 units (about 1.6 m) | [script] `meleeAttackDist` |
| Zombie hit | 50 | [script] `meleeDamage` |
| Player health | 100 (250 with the health perk), all of it back a few seconds after the last hit | [memory] |
| Who a zombie chases | the nearest player by walking distance, looked at again every 1 to 3 s | [script] |
| A zombie left behind, unseen for 5 s | removed and sent in again near the players | [script] |
| A zombie touching a player who has not moved 60 units in 5 s | kills that player outright | [script] |
| Player speeds | running 190 units/s, sprint 1.5x, backwards 0.7x, sideways 0.8x | [memory] |
| A dropped power-up | gone after about 30 s | [memory] |

## 2. Why: what those numbers do together

1. **The speed ladder.** Early zombies are slower than a player walking backwards, so round 1 forgives everything.
   By the middle rounds they are faster than a player backing up but slower than one running forwards. So the one
   thing that stops working is the natural thing: backing away while shooting. To be safe you must turn round and run.
2. **Two hits, then a rest.** One hit is half your health and it all comes back if you get a few seconds clear. So a
   single mistake costs nothing, and two close together cost everything. Being touched by a crowd is two hits at
   once; being clipped while running past one zombie is nothing.
3. **A swing is a commitment.** A zombie has to get within reach and then swing, and the swing only connects if
   you are still there when it finishes. A walker's swing can be stepped round. That is the whole of "juking".
4. **Only 24 at a time.** However big the round, the crowd in front of you has a size you can see and lead. Kill the
   front of it and the back fills in from somewhere else.
5. **They come from all round, to where you are.** Spawns are at the edges of the area you are in, in every
   direction, so a corner is not a back wall for long. Stragglers are brought forward, so running a long way buys a
   breather and nothing more.
6. **They follow the nearest player.** So the crowd strings out behind whoever leads it (the "train"), and a second
   player can pull part of it away.
7. **The map pays you to move.** The random box moves, the perks and wall guns are in different rooms, and a
   power-up lies where the zombie died and is gone in half a minute.
8. **Special enemies break habits.** Fast fragile dogs on their own rounds cannot be outrun and must be shot on the
   move. Later specials deny ground (gas, fire), break a train (something that arrives in front of you) or flush a
   corner.

The camper's problem is the sum of these: the crowd reaches full size in front of a fixed spot, every swing connects
because the target never moves, and two connect at once.

## 3. How it translates to Minecraft

A player covers **4.32 blocks a second walking, 5.61 sprinting**, and cannot sprint backwards. So Minecraft already has
the first half of the speed ladder built in: backing away is a walk.

**A mob's speed attribute counts twice.** Its pace goes with the *square* of the attribute:
`blocks per second = 43.17 x attribute x attribute`. A zombie's 0.23 is 2.28 blocks a second. This was measured on the
dev server for this page (zombie 2.28, Runner 5.10 against a predicted 5.14). It means a `speedMult` of 1.25 is not a
quarter faster, it is 56% faster, and a Speed II potion effect nearly doubles a mob's pace.

| Tier | Pace (blocks/s) | Against the player |
|---|---|---|
| shambler | under 3.0 | you can back away from it |
| walker | 3.0 to 4.32 | you can still back away, just |
| runner | 4.32 to 5.33 | catches you backing up; you must turn and sprint |
| chaser | over 5.33 | cannot be outrun; must be fought |

What vanilla Minecraft does **not** have is the swing. A mob's hit lands the instant it is within reach, so there is
nothing to dodge. And a mob keeps the target it was given, so there is no train to pull.

## 4. Nightblock's rules

| # | Rule | How it is kept |
|---|---|---|
| M1 | **Swing.** A night monster's hit lands 8 ticks (0.4 s) after it reaches you, and only if you are then no further away than you were plus 0.75 blocks. Standing still always gets you hit. | code: `swingWindupTicks`, `swingGrace` |
| M2 | **Hit cap.** No ordinary hit takes more than 5 / 7 / 9 of a player's 20 health (common / special / boss, growing 3% a night), whatever the monster carries. That is at least 4 / 3 / 2-and-a-bit hits to go down. Slams and blasts are not "ordinary": they have their own warning. | code: `hitCap`, the `plan...MaxHit` settings |
| M3 | **Nothing on legs keeps up more than 5.33 blocks/s** (95% of a sprint), so turning and running always works. The one exception is a *fragile chaser*: dead in 1.5 s of shooting and hitting for 3 or less. | audit |
| M4 | **A common monster of nights 1 and 2 is no faster than a walk**, so the first nights forgive backing away. | audit |
| M5 | **Anything that hurts an area warns for a second or more** and can be walked out of in that time. | audit (bomber fuse, slam wind-up) |
| M6 | **A buff never breaks M3.** A Wailer's scream gives the strongest speed-up that keeps a monster at or under 5.0 blocks/s, or none. | code: `wailerMaxPace` |
| M7 | **They go for the better catch.** A monster turns to another player who is 1.6 times the better target (nearer; a helped player counts for less). | code: `retargetAdvantage` |
| M8 | **Running away buys a breather, not the night.** A monster more than 40 blocks behind its player for about 6 s turns up near them again. | code: `farRespawnDistance` |
| M9 | **The crowd has a size.** At most `4 + 2 x night + 2 x players` alive, never more than 28; one arrives every 1.5 s, at least 7 blocks from every player, on any side. | already so |

For the hidden helper: monsters swinging at a helped player take 2 ticks longer per assist level
(`assistSwingTicksPerLevel`), on top of going for them less and clawing and leaping at them more slowly. A wider window
is not something anybody can see.

Compared with the original, Nightblock is deliberately softer on M2 (a quarter of your health for a common hit, not a
half) and M9 (a smaller crowd early). The shape is the same.

## 5. The roster against the rules

Measured by `/nb mobs audit` on version 0.35.0, built-in monsters only. Health and hit are for the first night each
one appears. "Hit" is what it would do uncapped.

| Monster | Role | Night | Health | Hit | Pace | Tier | Verdict |
|---|---|---|---|---|---|---|---|
| zombie | common | 1 | 20 | 3.0 | 2.28 | shambler | ok |
| Leaper | common | 2 | 17.6 | 2.1 | 3.89 | walker | ok after change (was 5.14) |
| Rotter | common | 3 | 31.2 | 3.2 | 2.28 | shambler | ok |
| Marksman | special | 4 | 26 | arrows | 2.70 | shambler | ok; arrows are not led, so strafing is missed |
| Runner | special | 4 | 15.6 | 2.6 | 5.14 | runner | ok after change (was 6.22, faster than a sprint) |
| Bloater | special | 5 | 28 | blast | 2.70 | shambler | ok; 1.5 s fuse, stops if you get away |
| Brute | special | 6 | 75 | 5.5 | 1.65 | shambler | ok |
| Butcher | special | 7 | 38.4 | 13.9 | 5.29 | runner | ok now the cap holds its hit to 8.3 (was 70% of your health at near sprint speed) |
| Hexer | special | 8 | 44.2 | potions | 2.70 | shambler | ok |
| Reaper | special | 10 | 57 | 9.1 | 3.89 | walker | ok, hit held to 8.9 |
| Bomber | special | 3 | 16.8 | blast | 3.86 | walker | ok; 1.5 s fuse and it slows itself |
| Rotgut | special | 4 | 33.8 | 3.3 | 1.85 | shambler | ok; the cloud is where it died, not where you are |
| Wailer | special | 5 | 33.6 | 2.7 | 1.85 | shambler | ok after change: its scream took a Leaper to 10 blocks/s and a Runner to 12 |
| Gravecaller | special | 7 | 48 | 2.8 | 1.46 | shambler | ok |
| Night Hound | pack | 3 | 12 | 3.0 | 6.07 | chaser | ok as the fragile chaser: dead in 0.9 s, on its own nights |
| Juggernaut | boss | 5 | 140 | 9.0 | 2.49 | shambler | ok; slam warns for 1.25 s |
| Reaper King | boss | 10 | 266 | 7.6 | 3.15 | walker | ok |
| Bonewalker (Cemetery) | common | 1 | 20 | 6.0 | 3.89 | walker | ok, hit held to 5.0 |
| Risen (Cemetery) | common | 1 | 20 | 3.0 | 2.28 | shambler | ok |
| Shroud (Cemetery) | special | 3 | 24 | arrows | 2.70 | shambler | see below |
| Bog Walker (Garden) | common | 1 | 24 | 3.0 | 2.28 | shambler | ok |
| Mossback (Garden) | special | 3 | 43.2 | 3.2 | 1.65 | shambler | ok |
| Sproutling (Garden) | common | 2 | 11 | 2.2 | 4.16 | walker | ok after change (was 5.66, faster than a sprint) |
| Stoker (Foundry) | common | 1 | 28 | 6.5 | 2.28 | shambler | ok, hit held to 5.0 |
| Ironclad (Foundry) | special | 3 | 38.4 | 3.5 | 1.65 | shambler | ok |
| Riveter (Foundry) | special | 4 | 31.2 | bolts | 5.29 | runner | ok; it shoots rather than closes |

Every melee monster on the list now swings (M1), which is the change that matters most: before it, none of them
could be dodged.

### What changed in 0.35.0

- **The swing** (M1) and **the hit cap** (M2) for every night monster, other mods' included.
- **Leaper** `speedMult` 1.15 to 1.0, **Runner** 1.1 to 1.0, **Sproutling** 1.05 to 0.9. An existing `mobs.json` gets
  the new value only where it still has the old one.
- **Wailer's scream** no longer makes anything faster than 5.0 blocks/s (M6).
- **Retargeting** (M7) and **the far respawn** (M8).
- `/nb mobs audit`.

### Not settled

- **Shroud** (a stray): its arrows slow a player for 30 seconds. A long slow works against all of the above. It is
  left as it is for now; the choice is whether the Cemetery should have one thing that punishes being hit that way.
- **Ranged monsters** are only checked for pace. That a strafing player is missed is true of vanilla skeletons and
  pillagers, but has not been measured, and other mods' shooters may lead their target.
- **Other mods' monsters** were not on the dev server for this audit. M1, M2, M6, M7 and M8 apply to them in code;
  M3 and M4 need `/nb mobs audit` run with the mods installed. Some of them have attacks with their own wind-up, which
  the swing now adds to.
- **How the swing feels** has only been tested with a stand-in player (still: hit every second; stepping away as the
  monster arrives: 22 swings, no damage). Whether 0.4 s and 0.75 blocks are right for real hands, and a five-year-old's,
  is for play to say: `swingWindupTicks` and `swingGrace` in `settings.json`.
- Things the original does that Nightblock does not: spawns do not come faster on later nights, and common monsters
  do not get faster with the nights (the roster adds runners instead).
