# Tekxit fix mod: edge cases and crash risks

Nov 18, 2026 · Cougar  Harlowe

## Short answer

No crash paths were found, and only one of the eight fixes changes anything you could notice in play. That change saves power rather than costing you anything.

- **Crashes:** each fix was read against the code of the mod it changes. No other mod in the pack patches the same code. Every test start and your 10-minute session showed zero errors from the fix mod.
- **The one visible change:** your 4 finished quarries near 3937, 5359 no longer keep their area loaded. Everything there (10 running engines, 2 Ender IO transceivers, a passive World Spike) only served those quarries, and it draws power from your base and gaseous fuel from your refinery while loaded. With the fix, that area sleeps until you go there.
- **Quarries still digging behave exactly as before**, including when they run out of power.
- **Two quick checks** need you in game (section 4).

## How the fix mod protects itself

The fix mod is built so that most failures switch a fix off rather than crash the server. Four guards do that, and three kinds of risk remain.

| Guard | What it does | What happens if something is wrong |
| --- | --- | --- |
| Version gate | Each fix loads only if its target mod is present at the exact version it was tested on | A mod update or removal turns that fix off; that mod runs as it does without the fix mod |
| Optional patches | Every patch is marked optional | A patch that cannot attach is skipped with a warning in the log; the server keeps starting (0.2.1's advancement helper did exactly this, harmlessly) |
| One switch per fix | `config\homebrewfixes.cfg` on the server | Turning a switch off returns that mod to normal behaviour at the next start |
| Server only | Nothing is installed on players' games | Friends' games are untouched; removing the fix mod is deleting one file |

What the guards do not cover:

- **A bug inside a fix's own code.** The fix runs inside the other mod's code, so an error there can stop a server tick like any mod bug would. Checked: every fix tests for a missing world or player before using it, runs only on the server, and produced no errors in any test run.
- **Two mods patching the same method.** Two fixes (F2 BuildCraft tickets, F8 Fluidlogged collisions) replace a whole method. If another mod in the pack also patches that method, one loses or the server fails at start. Checked: a scan of every jar in the pack found no other mod touching any of the eight patched classes.
- **Intended changes a player can notice.** Some fixes change behaviour on purpose, mostly F3, which lets finished or idle quarries stop keeping their area loaded. Section 3 says what you would see.

## Fix by fix

Seven of the eight fixes change nothing you would see. F3 is the exception, and it gets its own part below the table. Findings come from reading each fix against the target mod's code and from the test-copy runs; the in-game checks still open are marked.

| Fix | What you would notice | Edge cases checked | Verdict |
| --- | --- | --- | --- |
| F1 Animania advancements | Nothing; advancements load once per start instead of 14 times | The skipped method only handles advancements. A vanilla /reload still ends with all 1,851. Worst case if another mod swapped advancements without changing the count: some Animania add-on advancements missing until a restart (not known to happen) | Safe |
| F2 BuildCraft chunk tickets | Nothing; one ticket per quarry instead of two | Tickets are cleared per dimension, so a dimension unloading no longer wipes the others. A machine removed while the server was off has its ticket released, as before | Safe |
| F3 Finished quarries release their area | Your 4 finished quarries stop keeping their area loaded after 60 s | A digging quarry that runs out of power or has full output never counts as idle and keeps its chunks, as before. While released, skipped spots are left untouched, so no blocks are marked mined and no frames break | Intended change, see below |
| F3c Quarry cleanup on unload | Nothing; stops a slow memory leak | A reloaded chunk builds a fresh quarry with its listener. The fix writes nothing into quarry data | Safe |
| F4 Ruins | Nothing; ruins still generate in the Overworld, Nether and End | Every caller already handles the missing handler. The Ruins info stick does nothing in the 11 dimensions without ruins. Allowing a new dimension later needs a restart, as before | Safe |
| F5 NetherEx villages | Nothing; no failed disk lookup every tick | Pigtificate villages load their saved data with the world and keep reputation, doors and ticking | Safe |
| F6 Hyxcate moon and meteors | Nothing expected; less network traffic while exploring | Still synced on join, dimension change, respawn and every moon, sun or meteor change. If a rare path skipped a sync, the sky could look wrong until the next one | Safe; check in game |
| F7 Simply Jetpacks | Nothing | A portal trip keeps the same player and the mod already resets keys on dimension change, so a jetpack can't cut out mid-flight. Only dead or replaced players are dropped | Safe |
| F8 Fluidlogged collisions | Nothing expected; less work per moving mob | Same two lookups on the same chunks, which are confirmed loaded first, so it can't load or generate chunks | Safe; check in game |

### Your finished quarries' area

Everything in the area of the 4 finished quarries (x 3871 to 4003, z 5293 to 5425) serves those quarries and nothing else. It holds 12 BuildCraft iron engines (10 running), 4 Thermal water generators, ducts, 4 crystal chests, a natural spider spawner, 2 Ender IO transceivers and your passive World Spike. Today the quarries keep all of it loaded, so it keeps pulling power and fuel for quarries with nothing left to dig.

| Link | From | To | Carries |
| --- | --- | --- | --- |
| Quarry Power | Base transceiver (224, 70, 336) | Quarry area | Power |
| Quarry Fuel (gaseous) | Refinery transceiver (278, 60, 330) | Quarry area | Gaseous fuel |
| Quarry resources | Quarry area | Base transceiver (224, 70, 336) | Mined items |
| Quarry Resources 2 | Quarry area and tree farm (281, 65, 276) | Base transceiver (214, 72, 336) | Items |

Nothing at your base is fed only through this area. Your Main Power link (base to the refinery, the tree farm and the area at -825, 1207) does not pass through it.

The World Spike needs a note. A passive spike holds its area loaded whenever it is on, and it burns fuel while it does (it has 570,699 left). It switches on only when its own chunk loads. Today the quarries load that chunk at every start, so the spike runs non-stop. With the fix, after a restart it stays off until you go there, then holds the area until the next restart. This comes from Railcraft's code and the saved chunk tickets; it has not been watched in game.

What you gain: base power and refinery fuel stop going to finished quarries, 10 engines stop burning, the spike saves fuel, and about 100 fewer chunks are loaded (158 to 66 at start). What you lose: nothing found. If you place a new quarry there later, it loads the area again as soon as it has work.

## What still needs testing with a player

Four checks need someone in game, on the test copy (Play-Tekxit-test.bat, name PlayerName); about 15 minutes in all. The server can't fake them: Forge 1.12 has no console command to keep a chunk loaded without a player.

1. **Walk-through (F8):** walk through water, briefly into lava, a cobweb, soul sand, a pressure plate and a waterlogged block. Each should act exactly as usual.
2. **Sky (F6):** during a blood moon or another lunar event, go to another dimension and come back. The sky should still show the event.
3. **Digging quarry losing power (F3):** at the quarry at 711, -198, cut its engines' redstone, walk more than 200 blocks away for 2 minutes, come back and switch the engines on. It should resume at once. The code says it keeps its chunks the whole time; this confirms it.
4. **Finished-quarry area (F3):** after a restart, fly to 3937, 5359. The World Spike should switch back on and nothing there should look broken.

Not yet tested at all: long sessions with several players online.

## Before it goes on the real server

No code changes are needed: version 0.3.0 can go live as it is, with every switch on.

- [ ] Run the four checks above on the test copy.
- [ ] Keep F3 for the finished quarries (recommended), or set `buildcraft.quarryIdleRelease=false` in `config\homebrewfixes.cfg` to keep that area running as it does today.
- [ ] Optional, in game: break the finished quarries and engines, or switch off the spike, to stop them using fuel even when you visit.
- [ ] Back up the real server first. Its first start with the fix also clears the doubled BuildCraft tickets.

To undo, delete the one jar: the fix mod adds no blocks or items and writes nothing into the world, so everything returns to normal at the next start.
