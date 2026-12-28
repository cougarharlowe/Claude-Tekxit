# BuildCraft on Tekxit: forks, rebuilds and lag fixes

Oct 22, 2026 · Cougar  Harlowe

## Short answer

There is no better BuildCraft for 1.12.2 to switch to. You already run the newest official build (8.0.0, April 2025), and every fork either targets newer Minecraft or deletes machines your world uses. The lag BuildCraft adds on your server comes from what is built and kept loaded, plus a few wasteful habits in its code, and both can be fixed without losing anything.

- Four finished quarries owned by PlayerName still keep 100 chunks loaded day and night, and each one is claimed twice because of a bug in BuildCraft's chunk-claim code.
- The main oil refinery (537 pipes, 27 heat exchangers, 4 distillers, 33 running engines) runs around the clock because four Railcraft world spikes keep it loaded.
- Every pipe and engine does work and marks its chunk for saving on every tick, even when it is idle.

Your test server already holds 20 TPS with nobody online, so this is headroom for when people play rather than an emergency. The cheapest wins are one server setting and one game setting; a spark profile then shows whether code patches are worth it.

## What BuildCraft is doing on your server now

A read-only count of the test copy of your world on 22 Oct found 837 BuildCraft blocks that tick, almost all of them in your base around x 240–280, z 300–340. BuildCraft's settings are identical on the test and live servers.

| What | Count | Where and state |
| --- | --- | --- |
| Pipes | 607 | 537 inside the refinery; 469 are fluid pipes (270 cobblestone, 176 stone); 44 item stacks and 4,414 mB of fluid in transit |
| Engines | 67 | 46 redstone (37 switched on), 17 combustion (15 on), 4 Stirling (all on) |
| Heat exchangers | 27 | all in the refinery |
| Distillers | 4 | all in the refinery |
| Oil springs | 101 | 19 of them in dimension 7 |
| Tanks | 19 |  |
| Pumps | 5 | 2 on Nether lava, 3 idle or empty |
| Quarries | 5 | 4 finished 63×63 quarries at about x 3,937, z 5,359 (PlayerName's); 1 still digging at 711, −198 |
| Auto workbenches | 2 |  |

The world has no builders, fillers, architect tables, robots, assembly or laser tables, refineries, mining wells, flood gates or zone planners. So the builder and robot code, the usual suspect in old BuildCraft lag threads, never runs on your server.

Two areas stay loaded with nobody online:

| Area | Kept loaded by | Chunks | What runs there all day |
| --- | --- | --- | --- |
| Finished quarries | the 4 quarries themselves, each claimed twice (8 claims) | 100 (5×5 per quarry) | 4 idle quarries; PlayerName's passive world spike also sits inside this area |
| Main refinery | 4 Railcraft world spikes | about 36 | 537 pipes, 27 heat exchangers, 4 distillers, 28 redstone and 5 combustion engines |

The quarry that is still digging has no chunk claim, so it only digs while someone is nearby.

## Forks and rebuilds for 1.12.2

None of the forks is a safe swap for your world: the 1.12.2 ones remove machines you have built, and the active ones only run on newer Minecraft, which a modded world can't move to.

| Project | Minecraft | State | Fits your world? |
| --- | --- | --- | --- |
| [BuildCraft 8.0.0](https://mod-buildcraft.com/buildcraft-800.html) (official, AlexIIL and team) | 1.12.2 | Newest official build, 2 Apr 2025; its only speed item is "wire optimisation" | Already installed |
| [BC Remastered](https://www.curseforge.com/minecraft/mc-mods/bc-remastered) (flyingperson23) | 1.12.2 | Fork of BuildCraft 8, last file Mar 2026 | No. Everything runs on RF, the heat and distilling system is gone (your 27 heat exchangers and 4 distillers), and builders, robots and several tables are missing |
| [RF-Craft](https://moddex.gg/mod/flyingperson-bc-fork) (flyingperson23) | 1.12.2 | Fork of 7.99.24, last update Jan 2021, replaced by BC Remastered | No |
| [Buildcraft Fluxified](https://www.curseforge.com/minecraft/mc-mods/buildcraft-fluxified) (furtabs) | 1.12.2 add-on | 1.0.0, Aug 2021 | No. It only switches power to RF; nothing about lag |
| [BuildCraft Community Edition](https://www.curseforge.com/minecraft/mc-mods/buildcraft-community-edition) | 1.19.2 to 1.21 | Active; 1.12.2 is not supported | No. Your world can't move to newer Minecraft |

Rebuilding BuildCraft ourselves is allowed. Its 1.12.2 code is [MPL-2.0](https://github.com/BuildCraft/BuildCraft), so unlike Railcraft or IC2 Classic we may build a changed jar and share it with friends, as long as the changed source is shared too. Block and item names would stay the same, so the world loads unchanged. Still, the handful of fixes worth making fit in our own patch mod, which leaves the official jar alone and carries the other planned fixes too.

## Where BuildCraft lag comes from

Reading BuildCraft 8.0.0's own source (the 8.0.x-1.12.2 branch) next to the count above points at four causes; the costs in milliseconds are not measured yet and need the spark profile.

| Source | What the code does | What it means on your server |
| --- | --- | --- |
| Quarry chunk claims ([quarry](https://raw.githubusercontent.com/BuildCraft/BuildCraft/8.0.x-1.12.2/common/buildcraft/builders/tile/TileQuarry.java), [claims](https://raw.githubusercontent.com/BuildCraft/BuildCraft/8.0.x-1.12.2/common/buildcraft/lib/chunkload/ChunkLoaderManager.java)) | A quarry claims every chunk under its frame when placed or loaded and lets go only when it is broken. Finishing the hole releases nothing. On world load the claim list is wiped for all dimensions at once, so a quarry can end up holding a second claim | 4 finished quarries keep 100 chunks loaded with 8 claims, exactly what the count found |
| Pipes ([pipe block](https://raw.githubusercontent.com/BuildCraft/BuildCraft/8.0.x-1.12.2/common/buildcraft/transport/tile/TilePipeHolder.java)) | Every pipe runs every tick with no shortcut when empty, creates a small new array each tick, and marks its chunk as changed every tick. Network updates go out one message per change (a to-do in the code) | About 12,000 pipe updates a second, 537 pipes of them in always-loaded chunks, and every pipe chunk rewritten at each autosave |
| Engines ([engine](https://raw.githubusercontent.com/BuildCraft/BuildCraft/8.0.x-1.12.2/common/buildcraft/lib/engine/TileEngineBase_BC8.java)) | Every tick each engine looks up to 3 blocks ahead for something to power (2 to 3 times while running) and marks its chunk as changed. [Issue #4393](https://github.com/BuildCraft/BuildCraft/issues/4393) measured 100–150 µs per redstone engine per tick, even idle; still open | 67 engines. If that figure holds, the 46 redstone engines cost about 5–7 ms of each 50 ms tick (an estimate, not measured) |
| Your game ([issue #3924](https://github.com/BuildCraft/BuildCraft/issues/3924), [settings](https://raw.githubusercontent.com/BuildCraft/BuildCraft/8.0.x-1.12.2/common/buildcraft/core/BCCoreConfig.java)) | BuildCraft animates about 60 fluid textures (oil, fuel and their hot variants); AlexIIL says weaker PCs struggle with this. Items in pipes are rotated as they render | Lower FPS near the refinery; setting `enableAnimatedSprites` turns the animation off |

One setting people often suggest does nothing in 8.0.0: `updateFactor` (how often pipes send updates) is read from the config file, but as far as the source shows the code never applies it, so changing it has no effect.

## Fixes ranked

The first two rows are settings anyone can undo by changing the value back; the patches only make sense if the spark profile shows pipes and engines costing real time.

| # | Fix | Kind | What it saves | Trade-off or risk | Who decides |
| --- | --- | --- | --- | --- | --- |
| 1 | Server: `chunkLoadLevel = none` in BuildCraft's main config | Setting | The finished quarries' 100 chunks unload (the 9 under PlayerName's spike stay) | Quarries dig only while a player or a world spike is near. The one quarry still digging has no claim today, so play doesn't change | You, tested on the test server first |
| 2 | Every game: `enableAnimatedSprites = false`, `itemRenderRotation = disabled` | Setting | FPS near oil, fuel and the refinery | Oil and fuel textures stop moving; items in pipes don't spin | You; goes into the config set for friends |
| 3 | Pick up the 4 finished quarries in game | In game | The same 100 chunks for good, without fix 1 | They are PlayerName's machines | PlayerName |
| 4 | Patch: a quarry lets go of its chunks when it finishes, and world load no longer creates a second claim | Patch mod | Keeps quarry chunk loading for future quarries without the waste | Low; about half a day | You (build tools and where the code lives) |
| 5 | Patch: empty pipes skip their tick and stop marking chunks as changed; reuse the array | Patch mod | Most of the 12,000 pipe updates a second, and shorter autosaves | Medium: pipe contents must still save, so it gets tested with items and fluid in transit | You, after the profile |
| 6 | Patch: engines remember what they power and skip work while switched off | Patch mod | Up to several ms per tick, if issue #4393's figure holds | Low to medium | You, after the profile |
| 7 | Swap the refinery's 4 world spikes for Railcraft personal world spikes | In game | The refinery stops ticking while its owner is offline | It only produces fuel while that player is on | Whoever owns the refinery |

Not worth doing: switching to a fork (see above), rewriting BuildCraft (fixes 4 to 6 give the same gain for a fraction of the work), or changing `updateFactor`.

## Recommended plan

Start with fixes 1 and 2 on the test server and test game, measure, and only then decide on patches. Nothing below touches your real server, your Technic install or the world until you OK it.

1. **Settings on the test copy.** Back up, set `chunkLoadLevel = none` on the test server and the two game settings in the prepared test-game config, boot, and check that the 8 quarry claims are gone. Needs your typed OK in the thread, since it changes config files.
2. **Profile.** A 3-minute spark profile of the test server with nobody online, before and after step 1. It was skipped today because Counter-Strike 2 was using 10.6 GB, and an 8 GB test server would compete with your game. Needs a time when you aren't playing.
3. **Patches, if the profile shows pipes or engines costing more than about 2 ms a tick.** Fixes 4 to 6 go into our own patch mod (step 4 of the [main plan](https://claude.ai/artifact/CYdyzrX1nvcSQ6CDcMsszH)). Needs your OK for build tools and for where the patch mod's code lives.
4. **Players.** Ask PlayerName about the finished quarries (fix 3), and the refinery's owner about personal world spikes (fix 7).

Moving any of this to the real server waits for the same "real server or test copy" decision that is already open.

## Sources

- [BuildCraft 8.0.0 changelog](https://mod-buildcraft.com/buildcraft-800.html)
- [BuildCraft source, 8.0.x-1.12.2 branch](https://github.com/BuildCraft/BuildCraft) (quarry, chunk claims, pipe block, engine and settings files linked above)
- [Issue #4393: redstone engines, busy pipes and assembly tables](https://github.com/BuildCraft/BuildCraft/issues/4393)
- [Issue #3924: animated fluid textures and FPS](https://github.com/BuildCraft/BuildCraft/issues/3924)
- [Issue #3616: BuildCraft FPS impact](https://github.com/BuildCraft/BuildCraft/issues/3616)
- [BC Remastered](https://www.curseforge.com/minecraft/mc-mods/bc-remastered), [RF-Craft](https://moddex.gg/mod/flyingperson-bc-fork), [Buildcraft Fluxified](https://www.curseforge.com/minecraft/mc-mods/buildcraft-fluxified), [BuildCraft Community Edition](https://www.curseforge.com/minecraft/mc-mods/buildcraft-community-edition)
- Census of the test world, 22 Oct: `Desktop\Tekxit-update\homebrew\analysis\buildcraft-census-20261022.md` on your PC
