# Tekxit lag review and the BuildCraft pipe fix

Dec 12, 2026 · Cougar  Harlowe

Your server is healthy: 20 TPS, with 6 to 8 ms used of each 50 ms tick at your refinery. The lag you feel is mostly your game drawing tanks, pipes and machines. The BuildCraft pipe fix cannot damage your world, because it saves nothing new and can be switched off. On your real refinery it targets the exact junction that starves your mixed heavy heater of lava, but it hasn't been tested there yet, and two other problems will stop the refinery sooner.

## The pipe fix in plain words

The fix changes one thing: how a junction pipe shares fluid between its exits. It is fix F10 in our fix mod 0.5.0, and it runs only on the server.

**How a BuildCraft fluid pipe works.** Each pipe has 7 small compartments: one in the middle and one at each of its 6 sides. Every tick, fluid moves from the entrance sides into the middle, from the middle out to the exit sides, and from the exit sides into the next block. Each pipe type has a per-tick limit.

Each side also remembers which way fluid last went through it, for 3 seconds (60 ticks). A side that just sent fluid out won't take fluid in, and the other way round. After 3 quiet seconds it can flow either way again. This is how BuildCraft decides direction, since pipes have no arrows.

**What goes wrong at a junction.** When the middle hands fluid to several exits, BuildCraft gives each exit a fixed slice: its free room times (fluid in the middle ÷ (the pipe's limit × the number of exits)). An exit that is nearly full takes almost nothing, and its unused slice is not passed to the other exits. It stays in the middle until the next tick, so the junction moves less than its limit.

Example: a junction that moves 20 mB per tick, with 20 mB in the middle and three exits.

| Exits | Stock BuildCraft | With the fair split |
| --- | --- | --- |
| A and B empty, C nearly full (2 mB room) | A 6, B 6, C 1: 13 mB moves, 7 waits | A 10, B 9, C 1: all 20 mB moves |
| All three empty | 6 each: 18 mB moves, 2 waits | 7, 7, 6: all 20 mB moves |

**Part 1, fair split (ON on your server).** It hands the middle's fluid out by how much room each exit has, then gives any leftover to exits that still have room. Everything else stays BuildCraft's: the same per-tick limit, the same exits allowed (gold and other pipe rules still apply), the same random order and the same 3-second direction memory.

**Part 2, longer direction memory (OFF on your server).** It kept a side from turning around for 10 seconds after it last flowed, instead of BuildCraft's 3. It made the refinery slower in testing, so it is set to 0 (`buildcraft.fluidPipeDirectionMemoryTicks=0`).

**Where it stands.** Fix mod 0.5.0 went into your real server's mods folder on Dec 11 in the afternoon, replacing 0.4.1. The server hasn't been started since, so the fix isn't running yet; it starts at the next server start. Players don't need it in their game for it to work.

**Why fluid seems to stop at random.** Reading BuildCraft's code, a pipe stops for three reasons: the machine or tank at the end is full, so the line backs up; a side that just changed direction waits up to 3 seconds; or the pipe is at its per-tick limit. The fair split only helps the third, and only at junctions.

## Why the test results were mixed

The two parts did different things: the longer direction memory made the test refinery about 21% slower, and the fair split changed nothing measurable. Each run restored the same backup of the test copy, ran your refinery for about 10.5 minutes with a test player standing there, and compared the tanks before and after (Dec 11).

**These runs used an older refinery, not yours.** The test copy has its own world, with 4 distillers, 9 heat exchangers and a 3-block mixed heavy heater. Your real refinery has 14 distillers, 13 heat exchangers and a 5-block heater. So the runs show how each part of the fix behaves, not what it does for you; your real refinery is in the next section.

| Run | Crude used (mB/tick) | Residue made | Dense fuel stored | Gas stored | Server tick |
| --- | --- | --- | --- | --- | --- |
| No pipe fix, run 1 | 3.68 | 0.598 | 0.736 | 1.54 | 6.8 to 8.1 ms |
| No pipe fix, run 2 | 3.73 | 0.600 | 0.729 | 1.54 | 7.1 to 6.5 ms |
| Both parts on | **2.92** | **0.361** | **0.443** | **1.24** | 6.9 to 6.3 ms |
| Fair split only (your server) | 3.68 | 0.605 | 0.729 | 1.53 | 6.8 to 5.9 ms |

The two runs without the fix differ by only 1.5%, so the 21% drop is real, not noise. All four ran at 20 TPS with no errors from the fix.

**Why the longer memory hurt.** It blocked fluid from turning around in a pipe. That turning around is how BuildCraft drains a branch that leads to a full machine and sends the fluid to one with room. With it blocked, one lava heater ran dry and two distillers sat full and stuck. In those 10 minutes it stopped about 200,000 to 300,000 turn-arounds every 5 minutes, which shows how much your refinery leans on them.

**Why the fair split changed nothing there.** The test refinery is held back by full pipes and machines, not by junctions, and a fairer share of a full line is still a full line. Your real refinery is different: its main lava junction is capped at exactly BuildCraft's even-split limit, which is what the fair split removes.

**A correction.** Earlier I said the fix pushed about 100,000 mB more through junctions every 5 minutes. That was wrong to read as extra output. The counter compares each tick with what BuildCraft's even split would have moved at that moment (64,000 to 106,000 mB per 5 minutes); the refinery's output did not go up.

**The light fuel warning was about the test refinery.** In your real world, light fuel reaches its black hole tank at 266,65,324, which holds 2.03 million mB.

## Test on a copy of your real world (Dec 12)

This replaces the older test above. We copied your real world (saved Dec 11) and ran your refinery on it for 20 minutes per run at 20 TPS, with nobody online: twice on original BuildCraft and twice with the pipe fix.

|  | Original BuildCraft | Pipe fix |
| --- | --- | --- |
| Lava reaching the refinery | 9.1 mB/t | 11.8 mB/t, about 30% more |
| Main lava pipe use | 16.5 of 20 mB/t | 19.2 of 20 mB/t |
| 5-block heat exchanger out of lava | 8 of 22 checks | 2 of 22 checks |
| Heat exchanger 259,64,312 out of lava | 14 of 22 checks | 9 of 22 checks |
| Gas left after the engines | 9.07 mB/t | 9.07 mB/t |
| Light and dense fuel | 6.7 mB/t | 6.6 mB/t |
| Server time per tick | 2.7 ms | 2.5 to 3.1 ms |
| Logged errors | 225 to 226 | 225 |

**Keep the fix.** It moves lava better and keeps the heat exchangers fed, with no new errors or lag. It doesn't make more fuel yet, because the four middle distillers (x 262 and 268, y 64, z 297 and 301) ran flat out in every run.

Two fixes were also tried on the copy. A black hole tank in place of the bottom residue tank at 261,64,324 took residue at once and drained the backed-up line. A 1-1-1 ender tank set to output beside the lava tank valve at 266,64,330 turned the lava tank from losing about 12 mB/t to gaining about 9, but it took all of pump 1's lava, so the other 1-1-1 lines ran dry. Pump 1 measured 22.2 mB/t, the most its four redstone engines can give.

## Your real refinery: what limits it

Your 5-block mixed heavy heater does run out of lava, but residue and the lava supply will stop the refinery sooner. From a copy of your real world, last saved Dec 11 at 06:33, plus averages since Dec 9.

1. **Residue has about an hour of running left.** The cool residue tanks at 261,64-74,324 are full (176,000 mB), so both residue heaters (258,64,324 and 272,64,324) have stopped. Hot residue is filling its pipes, with about 67,000 mB of room left. The residue black hole tank at 274,63,316 isn't connected to anything. Fix: swap the bottom cool residue tank at 261,64,324 for a black hole tank, so the heat exchanger next to it empties straight into it (BuildCraft tanks don't drain into pipes by themselves, so a void pipe underneath won't work). That also restarts the two residue heaters, which saves lava.
2. **The lava tank has about 2.8 hours of running left.** It fell from 3.81 million to 0.91 million mB since Dec 9, about 4.5 mB/t. Only about 5 mB/t comes back in, because the ender tank line at 284,62,336 also feeds 10 geothermal generators and the machines at x 279 and 289. At full speed the refinery needs about 21 mB/t of lava (19 once the residue heaters run again). Fix: bring in more lava, or take the generators off that line. Better pipes alone only empty the tank faster.
3. **Lava to the 5-block heater (265,64,303).** In the save it had no lava at all, and the six final distillers were empty. At full speed the north lava line needs about 13 mB/t (8 for the two crude heaters, 5 for this one) but gets about 9: 6 through the junction at 271,61,318, which is exactly BuildCraft's even-split limit, plus 3 from your extra line at 271,61,314. Lava was also flowing backwards at 265,61,310, toward the heater at 259,64,312.
   - Start the server with the fair split. It removes that limit, and by the numbers the line could then get 13 to 15 mB/t. Watch this heater.
   - If it still runs dry, give it its own lava line from the tank to 265,64,304 and disconnect it from the junction at 265,61,311. This is the surest fix, since its lava can't flow off to other heaters.
   - Or make the trunk (269,61,330 to 271,61,319) and the junctions at 271,61,318, 271,61,311 and 265,61,311 gold pipe.
4. **Then add one middle distiller.** Over the last 9 hours you averaged 7.0 mB/t of crude. The four middle distillers (x 262 and 268, y 64, z 297 and 301) were all running flat out with full inputs, and they cap you at 8. A fifth takes you to 10, where your crude pipe and the two crude heaters also top out. More machines after the 5-block heater won't help: the six final distillers can take 11.25 mB/t but get about 5.

Also: the engine at 273,64,309 is off (fuel, but no redstone signal), so the distiller at 272,64,309 has no power. Check the lever at 274,64,309.

## Can it break your world

No: I found nothing in it that can damage your save, and it can be switched off or removed at any time with nothing left behind. The one real risk is a server crash from a bug, which the tests didn't show. Checked by reading the fix's code side by side with BuildCraft 8.0.0's own pipe code.

| Question | Answer |
| --- | --- |
| Does it change the save? | No. It adds no blocks or items and saves nothing of its own. Pipes save the same values as before: how much fluid each compartment holds and its direction timer. |
| What if I remove it later? | Pipes load as normal BuildCraft pipes, with the fluid still in them, and go back to the even split. Nothing in the world depends on it. |
| Can it create or delete fluid? | No. It takes out of the middle only what an exit actually accepted, and the per-tick limit is unchanged. Pipes can't fill past their size. |
| Can it crash the server? | Only through a bug in it. If one threw an error during a pipe's tick, Minecraft stops the server with a "ticking block entity" crash and you'd lose the minutes since the last autosave. None showed up in four test runs. It only loads with BuildCraft exactly 8.0.0, so a BuildCraft update switches it off rather than breaking. |
| What changes in play? | Junctions share by room instead of evenly. If one exit is fuller than another, the emptier exit now gets more. Nothing else: item pipes, engines, quarries and other mods' pipes and ducts are untouched. |
| Does it cost lag? | Each fluid pipe does a few extra checks per tick and holds three tiny number lists. Tick times in the tests were the same or a little lower with it. |

**Not proven yet.**

- It has never run on your real server.
- The exact jar on your server has never been started anywhere. It was rebuilt 26 seconds after the last test, only to make the direction-memory setting default to off. The pipe code itself was finished before all four tests, and the fair-split-only run used the same setting.
- The fair split was tested once, for about 10.5 minutes, at your refinery only.

**Before and after the first start.** Back up the world first (the old 0.4.1 jar and its settings are already saved in `homebrew\backups\live-before-homebrewfixes-0.5.0-20261211`). After the start, the server log should show `[F10] BuildCraft fluid pipes: direction memory 0 ticks, fair split true`.

**To undo it.** Set `buildcraft.fluidPipeFix=false` in `config\homebrewfixes.cfg` and restart (the line appears after the first start), or put the 0.4.1 jar and settings back from that backup.

## Where the server's time goes

No mod is a lag problem on the server: the busiest one, BuildCraft, takes under 3% of its time, and the whole server uses about a fifth of what it has.

*Chart: At your refinery no mod takes more than 2.7% of server time (spark profile of the test copy's server thread, Dec 7 2026 at 20:34, a player at the refinery)*

**While new chunks load** (flying far, Dec 7 at 20:43), Fluidlogged API rose to 4.9% and Draconic Evolution, ComputerCraft, Chocolate Quest and NetherEx to about 1 to 2% each. That is world loading and generation, and it fades once you stop moving.

**With nobody online** (Dec 10) the server ticks in 3.6 ms with about 1 GB of live memory and 90 chunks loaded.

**On your real server** (Dec 8 to 11, six sessions, from its memory log): no full memory clean-ups, pauses of 12 to 31 ms on average and 109 ms at most, and at most about 2.2 GB in use after a clean-up out of 8 GB. "Can't keep up" appeared 0 to 2 times per session, almost always at start-up or when you joined, plus once on Dec 9 when you travelled a long way.

These profiles come from the test copy. Your real server has never been profiled while you play, so a 5-minute spark profile there is the next measurement worth having.

## Where your game's time goes

The stutter you feel comes from your game, not the server: a third of each frame goes to drawing machines, tanks and pipes. From 60 samples of your game at your base on Dec 11 with a 32x Sphax pack, so each figure could be off by 10 points.

| Mod | Share of samples | What is slow | Fix |
| --- | --- | --- | --- |
| Railcraft | 12% | Every tank wall block re-checks the whole tank every frame, even off screen | Our client fix hbfpsfixes (built, not installed, not yet tried in game) |
| BuildCraft | 10% | Fluid pipes draw animated fluid | Set `enableAnimatedSprites=false` in your game's BuildCraft config (fluids stop animating in pipes) |
| CodeChicken Lib | 7% | Draws Ender Storage, Forge Multipart and Wireless Redstone blocks | Nothing cheap; fewer in view helps |
| Xaero's maps | 5% | Minimap redraws | Newer versions exist (World Map 1.47.0); update only with friends, since everyone needs the same jars |
| Botania | 5% | Mana and wand overlays | Leave |
| AE2 | 3% | Cables and drives | Leave |

Two more causes are not mods:

- **Mipmaps.** Your options file has Mipmap Levels back at 4, and the 64x pack makes the texture sheet the largest size the game allows. Mipmaps OFF fixed your 1 FPS before.
- **Animated textures (8%).** These update in bursts that feel like stutter. Sphax lite or static avoids them.

Your game's memory should be 6 to 8 GB with the G1 Java settings, not 10 to 18 GB. Your options now also list the TKX and StarBench packs, so the numbers may have shifted since Dec 11.

## Every mod in the pack

No mod needs removing or rewriting for lag. Of the 197 jars on your server, the ones below either showed up in a measurement or have something worth doing; every other mod is listed underneath it. Costs are shares of server time (spark, test copy, Dec 7 and 10) or of your game's frame (Dec 11).

| Mod | Measured cost | Status |
| --- | --- | --- |
| BuildCraft 8.0.0 | Server 1.8 to 2.7%, game 10% | Fixed by us: finished quarries release their chunks (F2, F3), fair pipe split (F10). In your game, fluid animation in pipes can go off |
| Ender IO 5.3.72, EnderCore | Server 0.4 to 2.0% | Fine |
| Railcraft 12.1 beta-8, Railway Depot Worker | Server 0.6 to 1.3%, game 12% | Tanks: hbfpsfixes in your game. Its World Spikes keep your refinery loaded, which is intended |
| Fluidlogged API 3.3.3 | Server under 1.1%, 4.9% while chunks load | Fixed by us (F8; it was 4.3% at your base). Never remove: fluid inside blocks would vanish. Optional: stop its config download at every start |
| Draconic Evolution, Brandon's Core | 2.2% only while new chunks load | Fine. Hard mode changes recipes, not lag |
| CC: Tweaked, Plethora, Turtle Lens, Project Bench | CC 0.1 to 1.1%; our two mods never in the top list | Fine. Keep base programs from checking things every tick |
| Industrial Foregoing, Tesla Core Lib | Server 0.3 to 0.9% | Fine |
| Thermal Dynamics and the Thermal family | Server 0.4 to 0.6% | Fine |
| Extra Utilities 2, XU2 Patcher | Server 0.3 to 0.5% | Fine. Indexers over many chests use extra memory |
| Chocolate Quest Repoured | Server 0 to 0.9% | Dungeon cache cut from 108 to 31 MB (setting) |
| NetherEx | Up to 0.8% while chunks load | Fixed by us (F5) |
| Animania (base, Extra, Farm) | Not in the top list since the settings | Fixed by us (F1: start-up 31 s to 14 s); animals don't sleep, spawn limit 20 |
| Hyxcate, Expanded Events | Not in the top list | Fixed by us (F6: no packet on every chunk load) |
| Ruins | Not in the top list | Fixed by us (F4: no work in the 11 dimensions it's off in) |
| Simply Jetpacks 2 | Not in the top list | Fixed by us (F7: forgets dead players) |
| YDM's Weaponmaster | Crashed the test game on disconnect | Fixed in fix mod 0.4.2 and later; your game still has 0.4.1 |
| CodeChicken Lib, Ender Storage, Forge Multipart, Wireless Redstone | Game 7% | Fine |
| Xaero's World Map, Minimap, XaeroLib | Game 5% | Fine; newer versions exist, updated only with friends |
| Botania | Game 5% | Fine |
| AE2 Extended Life, AE2 Stuff, BDLib | Game 3% | Fine |
| Universal Tweaks | Not in the top list | Optional: Crafting Cache off (it has no size limit) |
| Galacticraft | Not in the top list | Stations not kept loaded (setting) |
| Weirding Gadget | Holds chunks while its owner is away | Cut from 48 to 6 in-game hours (setting) |
| FTB Quests, FTBLib | The 599-quest book froze start-up once | Fixed in the book (fewer links); fine since |
| iChunUtil | None, and no mod needs it | Can be removed, from the server and every game at once (needs your OK) |

**Never in the measured top list, nothing to do:**

- **Tech and machines:** IC2 Classic 1.5.15, IC2C Extras, Gravisuit Classic, IC2 Classic Tweaker, Advanced Solars, Extreme Reactors, ZeroCore, Just Enough Reactors, Thermal Expansion, Thermal Foundation, CoFH Core, Redstone Arsenal, Redstone Flux, Integration Foregoing, IF Patcher, Energy Control, Energy Converters, NVL's Force Fields, OpenBlocks Reopened, ProjectRed (5 jars), MrTJPCore, RSWires, QuackLib, MCMultiPart, Modular Machinery CE, ContentTweaker, PackagedAuto, PackagedExCrafting, PackagedAvaritia, Extended Crafting, Avaritia, Alchemistry, AlchemyLib, Deep Mob Learning, Item Filters.
- **Storage and building:** Iron Chests (netherite), YABBA, Worse Barrels, Backpack, Carry On, BiblioCraft Reshelved, MrCrayfish's Furniture, LittleTiles, LittleFrames, CreativeCore, Chisel, CTM, Cosmetic Armor, Baubles, Bogo Sorter.
- **World and dimensions:** Twilight Forest, The Aether, Atum, Dimensional Doors, Traverse, Redwoods, Oceanic Expanse, Battle Towers, BTFixes, Recurrent Complex, IvToolkit, Wild Caves 4, Netherending Ores, Basic Nether Ores, Gravel Ores, Oreberries, Regrowth, Future MC, CoFH World, Natura Legacy, Pam's HarvestCraft, Growthcraft, Village Names, Quark RotN, MineColonies, Structurize, Nature's Compass, HT's TreeChop, LibraryEx.
- **Mobs and gear:** Infernal Mobs, Rebirth of the Mobs, Trumpet Skeleton, Eyes in the Darkness, Chococraft, Balkon's WeaponMod and Expansion, Dungeon Tactics, Reforged, Tinkers' Antique, Tinkers' Addons, Mantle, Hexxit Gear, Harken Scythe, LegendGear Returns, Asgard Shield, Reliquary, Better Invisibility, OffLawn Legacy, Soul Shards Respawn, Enchanting Plus, Quick Homes, Quick Teleports, Player Plates, LemonSkin, GeckoLib, CraftStudio API.
- **Fix and speed-up mods:** our fix mod 0.5.0, VintageFix, StellarCore, BlahajASM, Alfheim, MixinBooter, MixinBootstrap, ConfigAnytime, Red Core, ChickenASM, Valkyrie, Entity Purger, Sledgehammer, Reach Fix, Too Many Efficiency Losses, PackCrashInfo, RoughlyEnoughIDs, spark, Placebo.
- **Libraries and guides:** CraftTweaker, mXparser, Had Enough Items, Patchouli, Guidebook, Bookshelf, Cucumber, GunpowderLib, WanionLib, UniDict, InstantUnify, YARCF, ModularUI, AutoRegLib, Forgelin, JRFTL, Hwyla, Base 3.14.0, plus the six libraries Forge unpacks on its own (night-config, AutoConfig, AutoSave and others).

**Your game only** (Technic, not on the server): Nothirium's buffer pool can grow to several GB outside Java's memory over a long session, which shows as the game process growing. The earlier plan's fix is an update to Naughthirium 3.0.0 or a small cap in our mod; worth it only if your game's memory keeps climbing.

## What to do, in order

The biggest gains are in your game, and the first one is yours to click.

1. **Mipmaps OFF** in your game's Video Settings. No OK needed; it's your setting.
2. **Back up the world, then start the real server** and check the log for the F10 line. The fair split starts working then.
3. **Fix residue and lava first**, before you play for long: swap the bottom residue tank at 261,64,324 for a black hole tank, then put a 1-1-1 ender tank set to output at 266,64,330 and get pump 2 running with a standard World Spike. The first two were tested on a copy of your world (see "Test on a copy of your real world" above).
4. **Install hbfpsfixes in your game** for the Railcraft tanks. It only runs on your PC, and friends can add it or not. Type "yes, install hbfpsfixes in my game".
5. **Turn off pipe fluid animation** in your game's BuildCraft config. Type "yes, turn off BuildCraft fluid animation in my game".
6. **Put fix mod 0.5.0 in your game and the friends' zip**, for the Weaponmaster disconnect crash fix. Type "yes, put fix mod 0.5.0 in my game and the friends' zip".
7. **Take a 5-minute spark profile** on the real server while you play at your base, before changing anything else for server lag.
8. **Optional settings** on the real server: Fluidlogged's `downloadModConfigs=IGNORE_UPDATES` (start-up only), Universal Tweaks' Crafting Cache off, and removing iChunUtil (from every game too). Each needs your typed OK.

## Sources

- [BuildCraft 8.0.x PipeFlowFluids.java](https://github.com/BuildCraft/BuildCraft/blob/8.0.x-1.12.2/common/buildcraft/transport/pipe/flow/PipeFlowFluids.java), the stock fluid pipe code the fix changes.
- Fix mod 0.5.0 source and the Dec 11 pipe test logs, read on your PC (`homebrew\patch-mod`, `pipe-ab.sh` runs pipeA, pipeA2, pipeB, pipeBfair).
- spark profiles of the test copy (Dec 7, Dec 10), your real server's memory logs (Dec 8 to 11) and the 60-sample game profile (Dec 11).
- [Homebrew Tekxit: mod-by-mod rebuild plan](https://claude.ai/artifact/CYdyzrX1nvcSQ6CDcMsszH) and [BuildCraft on Tekxit](https://claude.ai/artifact/3Ed5weiXc64d5ynMSpbYft), the earlier reviews this one builds on.
