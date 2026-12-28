# Homebrew Tekxit: mod-by-mod rebuild plan

Oct 21, 2026 · Cougar  Harlowe

## Short answer

Every one of the pack's mods has been checked or listed below. With nobody online your server holds only 1.07 GB of live data, so the build-up you see happens during play. The likeliest causes, in order: Animania's roughly 12,700 animals, chunks held loaded by quarries, World Spikes and Dimensional Doors, and network buffers that leak outside Java's normal memory. Chocolate Quest's 108 MB is a fixed cache, not a leak.

- **Most of it needs no code:** settings and updates come first and take an evening on the test server.
- **The rest goes into one patch mod of our own:** a single jar that fixes other mods as the game loads. It works on closed-source mods too, and friends can have it. About 20 fixes are planned, from 1 hour to 2 days each.
- **Rebuilding and rewriting:** open-source mods can be rebuilt from their source where a patch isn't enough (Animania's animal AI is the first candidate). Nothing found so far needs a full rewrite, but the plan allows one if the measurements point there.
- **Your world stays safe:** all work happens on the test server and a test copy of the game, and your whole Technic folder is backed up and checked file by file in `Desktop\Tekxit-update\backups\technic-full-20261021-0204\`.
- **Next:** step 1's read-only checks are done (21 Oct); step 2, the settings and updates on the test server, waits for your OK.

## Keeping the world safe

Every change is built and tested on copies, and nothing reaches the real server, the world or your game until you say so.

- **Your Technic folder:** a full copy goes to `Desktop\Tekxit-update\backups\technic-full-<date>\`, checked file by file, with a RESTORE.txt. Only your Technic sign-in files are left out, so after a restore you sign in again.
- **Your server:** your own saves, plus `backups\pre-fixes-20261019-000955\`, the Forge world zip `world-20261019-001332.zip` and the unconverted world in `world-pristine-copy\`.
- **Test server:** `Desktop\Tekxit-update\staging-server\` runs a copy of the world on this PC only (127.0.0.1:25566). Every mod change boots there first.
- **Test game:** homebrew jars and settings are tried against the test server before they go near your Technic install.
- **One change at a time:** each step is a small set of files with its own backup, so any step can be undone on its own.

The world is converted one way by RoughlyEnoughIDs, so a broken change is undone by restoring files, never by downgrading. A rewritten mod that renames or drops a block would delete that block from the world, so every rewrite keeps the original block and item names.

## How each mod gets fixed

Each problem gets the lightest fix that solves it, and a rewrite is used only where the lighter ones can't reach.

| Level | What it is | Works on closed-source mods | Can friends get it | Typical effort |
| --- | --- | --- | --- | --- |
| 1. Setting | Change the mod's config file | Yes | Yes, as a config file | Minutes |
| 2. Update or fork | Swap in a newer release or a maintained fork | Yes | Yes, from the fork's own page | An hour plus testing |
| 3. Our patch mod | One jar of our own that changes another mod's code as the game loads (mixins, through MixinBooter, which Pi already has) | Yes | Yes: it contains only our code | Hours to 2 days per fix |
| 4. Rebuild from source | Copy an open-source mod's code, fix it, compile our own jar | No | Only if its licence allows (MIT, LGPL, GPL; GPL means sharing our source too) | 1 to 5 days per mod |
| 5. Rewrite | Write a new mod that replaces an old one, keeping its block and item names so the world still loads | Yes | Yes: it's our code | Weeks per mod |
| 6. Remove | Take the mod out | Yes | Yes | Minutes, but its blocks vanish from the world |

- **Patch mod first.** Most leaks are one forgotten reference (a map of players, a world kept after unload). A few lines in our patch mod clear it without touching the original jar, so it also works on closed mods and needs no permission.
- **Rebuilds** suit open-source mods that are abandoned and broken in many places. Mods written in Scala (ProjectRed, MrTJPCore) need an old Scala toolchain, which roughly doubles the effort.
- **Rewrites** are for small mods whose whole design is the problem. A rewrite must read the old saved data (block names, tile entity data) exactly, or those blocks are lost.
- **Licence limits:** an "All Rights Reserved" mod can be patched (level 3) but not rebuilt and shared (level 4). Railcraft and IC2 have their own rules; each mod's row in the mod-by-mod section says which levels are open to it.
- **Tools:** CleanroomMC's mod template, IntelliJ and a current JDK for building. The jars still run on the pack's Java 8.

## What the measurements show so far

With nobody online, the server's live data is only 1.07 GB, so whatever builds up happens during play. One mod already stands out at start.

*Chart: Chocolate Quest Repoured holds 108 MB on an empty server, nearly 3× any other mod (spark heap summary, test server boot on 2026-10-21 · top 12 mods by shallow size; Java's own arrays and strings (726 MB) aren't split by mod)*

Memory held by each mod's own objects after a full clean-up, test server, nobody online (MB)

- **Chocolate Quest Repoured** keeps about 3.0 million `PreparableBlockInfo` and 0.7 million `PreparableEmptyInfo` objects in memory with nobody online: block-by-block copies of its dungeon files, cached at start. Its size is fixed, so it isn't a leak, and one setting shrinks it.
- **BlahajASM and MixinBooter** look big because they hold shared bookkeeping (NBT maps, mixin data) for every mod, not because they leak.
- **Java's own arrays and strings** are 68% of the heap and belong to whichever mod holds them. A full memory dump taken during play splits them by mod.
- **Achievements:** 14 dimensions load at start, and for each one Animania throws away the server's list of 1,851 achievements and reads it again from every mod, logging the same 107 broken ones each time. The server log traces every reload to Animania's `AddonHandler.onWorldLoad`. Only one copy stays in memory, so this costs start-up time, plus a lag spike whenever someone enters a dimension that was unloaded while empty, but no memory.
- **Java settings:** the new start script commits 9.0 GB instead of about 11.2 GB, and Java's clean-up pauses stay under 0.1 seconds.

**What the play session will measure:** memory left after each full clean-up over 3 to 4 hours, spark memory summaries at 30 minutes and at the end, a full memory dump if it keeps climbing, and Forge's "may have leaked" warnings when dimensions unload.

## Where memory and lag most likely come from

Ranked by how much each is likely to cost your server. **Confirmed** means it was seen in your own logs, memory summary, world scan or config files. **From the code** means it was read in the mod's source or bug tracker but hasn't been seen on your server yet; the play session confirms or rules those out.

1. **Animania** (confirmed). Your world scan found about 12,700 Animania animals, and your settings have sleep on, a spawn limit of 40 and a breeding limit of 15. Each runs sleep, food and water AI that scans nearby blocks and animals; one bug report shows a single server tick taking 95 seconds. It also re-reads all achievements on every dimension load. **Fix:** settings first (animal sleep off, lower spawn and breeding caps), then a patch so achievements load once (half a day). An optional rebuild that caches and slows down the AI scans is 2 to 4 days; its licence (LGPL) lets friends get it.
2. **Chunks that never unload** (confirmed on your server). Every chunk kept loaded also keeps its animals, machines and dropped items in memory.
   - Your server's 8 BuildCraft claims turned out to be 4 finished quarries, each claimed twice, keeping 100 chunks loaded (details in the BuildCraft doc: https://claude.ai/artifact/3Ed5weiXc64d5ynMSpbYft). Setting `chunkLoadLevel`, or a patch that releases finished quarries (half to 1 day).
   - 8 Railcraft World Spikes are active (7 on the overworld, 1 in the Nether), about 72 chunks. Turn off spikes nobody uses.
   - Your 4 Galacticraft space stations aren't held loaded, but they load at every login and any new station would be held loaded. Two settings.
   - Dimensional Doors loads all of its dimensions whenever its rift data loads, which undoes Universal Tweaks' dimension unloading. Patch, about 1 day.
   - The Weirding Gadget keeps chunks loaded for 48 in-game hours after its owner leaves. None is active now; one setting lowers it to 2 to 6 hours. Forge also keeps 10 recently unloaded chunks per dimension in memory (the default is 0), another one-line setting.
3. **Chocolate Quest Repoured's cache** (confirmed, fixed size). 108 MB from the moment the server starts, but it doesn't grow. **Fix:** `cacheStructureFiles=false` (each dungeon reads its file when it generates, a short pause) or `cachedStructureFilesMaxSize=32`. An upstream fix that cuts this by about 85% is merged but not released, and the licence doesn't let us share our own build, so settings or a patch it is.
4. **Network buffers outside Java's normal memory** (from bug reports). These don't show in the memory summary; they show as the Java process growing past its set size. Suspects: CodeChicken Lib's packets (Universal Tweaks fixes only part of it), AE2's inventory and screen packets (an open bug reported on your exact AE2 version), and CC: Tweaked monitors. **Fix:** one test-server run with Netty's leak detector on names the ones that really leak, then a patch for each (4 to 8 hours each).
5. **BlahajASM's text pool** (checked on your PC, moved down the list). BlahajASM keeps one shared copy of each distinct piece of text in item and block data. Your logs show it empties that pool about 15 times during start-up (5.7 million strings down to 170,000), and the pool isn't among the 200 biggest kinds of object with nobody online. Its NBT maps take a fixed 37 MB. Whether it grows during play is still open, so the play session watches it before any setting changes.
6. **Lists that grow as the world is explored** (from the code; still small on your world).
   - Twilight Forest keeps every structure it has placed in one list and walks the whole list on every mob-spawn check. The Aether does the same with its clouds and dungeons. More exploring means more memory and slower spawning. On your world these files are still small (Twilight Forest 4 MB in total, the Aether 490 bytes), so the patch can wait (half to 1 day each).
   - Hyxcate keeps every meteor aimed at an unloaded chunk forever, saves the list with the world, scans it on every chunk load and sends it to every player. Your saved meteor data is under 0.5 KB per dimension, so nothing has built up yet; patch later (1 to 2 days).
   - Ruins builds its own copy of all its templates for every dimension, including the 11 where it's turned off. Your logs show 1,096 errors from this in dimensions 2 and 688 alone (confirmed). Patch, 2 to 4 hours.
   - Battle Towers checks every tower whenever a new chunk generates. BTFixes 1.2.3 adds a dimension whitelist.
7. **Per-player leftovers** (from the code). Each is small, but they grow with deaths, logins and machines.
   - Simply Jetpacks keeps the old player every time someone dies (1-hour patch).
   - Machines that act as a fake player (Ender IO, Industrial Foregoing, Tinkers and others) each get an achievement tracker that is never removed. Universal Tweaks fixes this only for a mod Pi doesn't have. Nothing shows on disk (all 8 achievement files belong to real players), so the play session checks memory first (half-day patch).
   - A vanilla bug (MC-128547) keeps the last entity hit with an enchanted weapon, and its world, in memory. Pi dropped VanillaFix, which fixed it (1 to 2 hours).
   - Infernal Mobs: your game keeps every infernal mob you have seen until you change dimension, and the server checks its list in a slow way (half to 1 day).
   - Smaller ones: Alfheim's lighting queues never shrink (5 to 14 MB per loaded world), Universal Tweaks' crafting cache never empties, and Ender Storage keeps every frequency ever opened.
8. **Already fixed upstream** (from changelogs). The cheapest wins.
   - IC2 Classic 1.5.14 to 1.5.15: "more memory leaks found in the energy net".
   - Fluidlogged API 3.2.0 to 3.3.3: about 2% of server time was lost even with nobody online; fixed in 3.3.0.
   - StellarCore 1.6.4, VintageFix 0.7.2 (0.7.1 fixes a crash with StellarCore and Tinkers), Botania r1.10-377, BiblioCraft Reshelved 2.5.0, OpenBlocks Reopened 1.8.4, IF Patcher 2.5.0, Natura Legacy 4.6.1, Tinkers' Antique .209 and BTFixes 1.2.3.
9. **Your game itself** (from bug reports). Nothirium's buffer pool never shrinks and can reach several GB outside Java's normal memory. LittleTiles' Nothirium patch keeps a copy of every chunk it has drawn. Xaero's World Map 1.40.16 is missing a cap on loaded map regions and a fix for unclosed files (both in 1.47.0, the last 1.12.2 build). Patchouli may keep the old world after you leave a server. These explain a game that grows while you play even when the server is fine.
10. **Fix mods doing the same job twice** (checked on your PC). The test server already gives each job one owner, from the earlier fixes. The real server still has name pooling on in both BlahajASM and StellarCore, which goes away when the tested setup moves over.

**Ruled out so far:** the achievement reloads hold no extra memory (one copy in the memory test); Sledgehammer's advancement setting didn't stop them (tested); Chocolate Quest's cache doesn't grow; no Weirding Gadget is holding chunks right now; dimensions do unload about a minute after they empty; MemoryTester asks for only 3 GB; no client-only mod is on the server; player files are 2 to 25 KB; InstantUnify runs no timer; and no mod needs iChunUtil.

## Mod by mod

Every mod on your server and in your game, grouped by kind. Versions are the ones you run now; "add-on" marks the 25 old mods added back on top of Pi. The licence decides whether a rebuilt jar can go to friends; our patch mod works for every mod either way. "Nothing found" means the mod's bug tracker and changelog show no memory or lag problem; "not checked yet" mods get a look during the play session if anything points at them.

### Fix and speed-up mods

| Mod | What we found | Plan | Licence |
| --- | --- | --- | --- |
| BlahajASM 5.32 | Pool emptied about 15 times at start (checked); NBT maps a fixed 37 MB | Watch it in the play session; settings or a patch only if it grows | LGPL |
| StellarCore 1.5.22 | Overlaps BlahajASM and Universal Tweaks; parallel random ticking risky on this version; 1.6.4 fixes model memory and a random-tick buffer | Update to 1.6.4, one owner per job, parallel ticking off | LGPL |
| Universal Tweaks 1.19.1 | Crafting cache never empties | Patch (1 to 2 h) | not checked |
| VintageFix 0.7.0 | Its own caches are capped; 0.7.1 fixes a crash with StellarCore and Tinkers | Update to 0.7.2 | LGPL |
| Alfheim 1.6 | Lighting queues never shrink (5 to 14 MB per world) | Patch (2 to 4 h) | MIT |
| MixinBooter 10.7, \_MixinBootstrap 1.1.0, ConfigAnytime 3.0 | 10.7 quietly skips patches on a server that has client-only mods; 11.x breaks other mods | Stay on 10.7; keep client-only mods off the server; try without \_MixinBootstrap on a copy | LGPL |
| Entity Purger 1.2.4 | Rebuilds its name filters for every entity on every sweep (CPU) | Check its config; 1-hour patch | not checked |
| Valkyrie 0.3-dev-5 | Does little under Nothirium | "Bigger Atlas" off; try removing on a copy | not checked |
| Placebo 1.6.1 | Patreon effects download on a thread that never ends (game) | Setting: Patreon Effects off | not checked |
| Sledgehammer 2.0.26 | Its achievement option didn't stop the reloads (tested) | Leave as is | Apache |

Nothing found: RoughlyEnoughIDs 2.3.1 (the world needs it), Red Core 0.7.1, Reach Fix 1.1.3, Too Many Efficiency Losses 1.4.0.0, PackCrashInfo 1.0.1, Forgelin-Continuous 2.3.20.

### Tech and machines

| Mod | What we found | Plan | Licence |
| --- | --- | --- | --- |
| IC2 Classic 1.5.14, Classic Tweaker 1.0.6, Advanced Solars 1.0.8 | 1.5.15 fixes more energy-net memory leaks | Update to 1.5.15; test with Tweaker, Advanced Solars and Energy Control | All rights reserved: update only |
| BuildCraft 8.0.0 | Finished quarries keep their chunks; a claim mix-up can leave chunks claimed by nobody | Setting `chunkLoadLevel`; patch (half to 1 day) | MPL: shareable with source |
| Railcraft 12.1.0-beta-8, Railway Depot Worker 1.10.8 | World Spikes hold 72+ chunks; the game redraws tank fluids from scratch every frame (#1823) | Turn off unused spikes; patches through Railway Depot Worker (1 to 2 days) | Railcraft: no rebuilt jars. Depot Worker: public domain |
| Galacticraft 4.0.7 | Stations load at every login, and new ones would never unload | Settings: static loading and load-on-login off | MIT |
| AE2 Extended Life 0.56.7 | Open buffer leak on screen and inventory packets (#598); subnet loops refresh on every item change (#597) | Leak test, then patch (about 1 day); avoid storage-bus loops between subnets | LGPL: shareable |
| AE2 Stuff 0.7.0.4, BDLib 1.14.4.1 (add-ons) | Wireless links drop after unload or relog; extra network traffic | Swap to AE2 Stuff Unofficial 0.10 on a copy. It removes the Pattern Encoder, and your world has one | MIT |
| Ender IO 5.3.72, EnderCore 0.5.78 | Dark Steel upgrade table costs about 45 MB, fixed size | Port the unmerged fix (PR #5060, about 2 h) | Public domain |
| Extra Utilities 2 1.9.9, XU2 Patcher | Indexer uses lots of memory with many chests (#314, never fixed); mod archived | Go easy on Indexers; patch only if measured | All rights reserved: patch only |
| CodeChicken Lib 3.2.3.358, Forge Multipart CBE, Ender Storage 2.7.0, Wireless Redstone CBE | Packet buffer leak only partly fixed by Universal Tweaks; Ender Storage keeps every frequency ever opened; Wireless Redstone keeps old worlds in lists | Leak test; patches (1 to 8 h each) | LGPL and MIT |
| CC: Tweaked 1.89.2 | Monitor buffer leak (#855), no 1.12 fix | Leak test; patch (2 to 4 h) | CCPL |
| Simply Jetpacks 2 2.2.20.0 | Keeps the old player on every death | Patch (1 h) | MIT |
| ProjectRed 4.9.4.120, MrTJPCore (add-ons) | Circuit blueprint freeze (#1747); keeps the last world it drew in your game | Optional 1-hour patch | MIT, written in Scala (slower to rebuild) |
| Weirding Gadget 2.1.16 | 48 in-game hours of loading after the owner leaves; a name-comparison bug can double its claims | Setting down to 2 to 6 hours; 1-hour fix | LGPL |
| Thermal Foundation, Expansion and Dynamics; CoFH Core; Redstone Arsenal; Redstone Flux | No leaks on record; very large duct networks cost tick time | Measure only | CoFH licence: patch only |
| Industrial Foregoing 1.12.13, IF Patcher 2.4.0, Integration Foregoing 1.11, Tesla Core Lib, GunpowderLib | Nothing on memory | Update IF Patcher to 2.5.0 | IF: MIT. Integration Foregoing: private use only |
| OpenBlocks Reopened 1.8.3.1 | 1.8.4 is out | Update | MIT |
| Energy Control 0.1.16 (add-on) | 0.3.x breaks existing cards | Stays on 0.1.16 | GPL |

Nothing found: Extreme Reactors, ZeroCore and Just Enough Reactors (add-ons), Energy Converters, NVL's Force Fields, RSWires, QuackLib and MCMultiPart (add-ons).

### Storage, building and decoration

| Mod | What we found | Plan | Licence |
| --- | --- | --- | --- |
| MrCrayfish's Furniture Rebuilt 6.9.0 | TV and photo-frame image cache in your game | Update to 6.10.0 and cap image size | GPL |
| LittleTiles 1.5.87, LittleFrames, CreativeCore | Heavy drawing data in your game; LittleFrames image cache (unconfirmed) | Measure the game | LGPL |
| BiblioCraft Reshelved 2.4.7 | 2.5.0 is out | Update | LGPL |
| Iron Chest (netherite fork) 1.0.2 | Same item-drawing issue Universal Tweaks fixes for the original | Check the fix applies | GPL |
| YABBA, FTBLib (add-ons) | Small caches in your game | StellarCore setting | FTBLib: all rights reserved |
| Chisel, CTM | Model memory at load | Keep the StellarCore options and VintageFix | GPL |

Nothing found: Backpack 3.0.2, Carry On, Cosmetic Armor Reworked, Baubles, Worse Barrels, Inventory Bogo Sorter 1.6.2 (1.6.4 is out).

### Dimensions, structures and world generation

| Mod | What we found | Plan | Licence |
| --- | --- | --- | --- |
| Chocolate Quest Repoured 2.7.1b | 108 MB fixed dungeon cache | Setting; patch (2 to 4 h) | Builds can't be shared |
| Dimensional Doors 3.2.3 | Loads all of its dimensions with its rift data | Patch (about 1 day) | MIT |
| Twilight Forest 3.15.1 | Structure list grows and is walked on every spawn check | Patch (half to 1 day) | LGPL |
| The Aether 1.5.4.1 | Clouds and dungeons pile up the same way (#6) | Measure, then patch (about 1 day) | LGPL code |
| Ruins | Templates loaded for every dimension (seen in your logs) | Patch (2 to 4 h) | Own licence: patch only |
| Battle Towers, BTFixes 1.2.2 | Checks every tower on each new chunk; console spam | Update BTFixes to 1.2.3 and limit it to the overworld | BTFixes: MIT |
| Hyxcate 1.2.4, Expanded Events | Meteor list grows forever and is sent to every player | Setting: fewer or no meteors; patch (1 to 2 days) | All rights reserved: patch only |
| Fluidlogged API 3.2.0 | About 2% of server time lost with nobody online | Update to 3.3.3; never remove it (fluids in blocks would vanish) | Own licence |
| Oceanic Expanse 1.2.2 | Shipwrecks spill into ungenerated chunks; Drowned AI loads chunks | Patch (half to 1 day) | MIT |
| Quark RotN r1.6-191, AutoRegLib | Open reports of spill-over world generation and growing player files, causes unknown | Player files are small (checked); watch the log during play; update to r1.6-192 | Own licence |
| MineColonies 0.11.841, Structurize | Each colony keeps a second copy of its save data | Measure only if a colony exists | GPL |
| Botania r1.10-372 | Its known leak is handled by StellarCore | Update to r1.10-377 | Botania licence |
| Natura Legacy 4.5.0 | 4.6.1 adds fixes | Update on a copy | GPL |
| Atum 2.0.20 | Tefnut's Rain arrows lag (#220) | None unless used | All rights reserved |
| Redwoods 1.2.3 | Leaf light diffusion makes generation very slow | Keep it off (default) | MIT |
| Nature's Compass 1.8.5 | Long searches can spike | Lower the maximum search distance | Own licence |

Nothing found: Recurrent Complex 1.4.8.7 and IvToolkit (add-ons), NetherEx and LibraryEx, Traverse, Wild Caves 4, Netherending Ores, Basic Nether Ores (add-on), Gravel Ores, Oreberries, Regrowth, Future MC, CoFH World, Pam's HarvestCraft, HT's TreeChop 0.14.7. Not checked yet: Growthcraft 4.2.0 (add-on), Village Names 4.4.13.

### Mobs, combat and gameplay

| Mod | What we found | Plan | Licence |
| --- | --- | --- | --- |
| Animania 2.0.3.28, Extra and Farm 1.0.2.28 | About 12,700 animals; AI scans; achievement reload on every dimension load | Settings; patch (half a day); optional rebuild (2 to 4 days) | LGPL: shareable |
| Infernal Mobs | Your game never prunes its list; the server checks it slowly | Patch (half to 1 day) | Own licence: patch only |
| Balkon's WeaponMod Legacy 1.24.4, Balkon's Expansion | Registers player data late (3 warnings in your log), a desync risk rather than memory | Small patch | MIT |
| Dungeon Tactics 0.16.9 (add-on) | Broken achievements, repeated by Animania's reloads | Fixed by the Animania patch | All rights reserved |
| Tinkers' Antique 2.13.0.206, Mantle, Tinkers' Addons (add-on) | Antique already carries most Tinkers fixes | Update to .209 | MIT and LGPL |
| iChunUtil 7.2.2 (add-on) | Known leak only with mods you don't have, and no mod in the pack needs it (checked) | Remove in step 5, with your OK | GPL and LGPL |
| GeckoLib 3.0.31 | Possible animation data growth (unconfirmed) | Check in the long-session memory dump | MIT |

Nothing found: Chococraft 3, CraftStudio API, Eyes in the Darkness, Hexxit Gear, Harken Scythe Resharpened, Reliquary, LemonSkin. Not checked yet: Rebirth of the Mobs, Trumpet Skeleton, LegendGear Returns, YDM's Weaponmaster, Reforged 0.7.9 (add-on), Asgard Shield Reloaded, Better Invisibility, OffLawn Legacy, Soul Shards Respawn, Quick Homes, Quick Teleports, Player Plates, Enchanting Plus.

### Libraries, recipes and guides

| Mod | What we found | Plan | Licence |
| --- | --- | --- | --- |
| Had Enough Items 4.31.1 | Buffer leak on cheat-mode give, fixed in later versions | Update | MIT |
| Patchouli 1.0-28 | May keep the old world after you leave a server (reported on a newer version) | Check the 1.12 code; patch (2 h) | not checked |
| InstantUnify 1.1.2 | No timer; it converts items on pickup and harvest (checked) | Nothing | not checked |

Nothing found: CraftTweaker 4.1.20.712, UniDict 3.0.10, WanionLib, YARCF 0.14, ModularUI 3.1.6, Bookshelf. Not checked yet: AutoRegLib, Guidebook 2.9.5, JRFTL 1.1.

### Your game only

These 22 mods plus Hwyla and Xaero's maps are only needed in the game; the client-only ones must stay off the server.

| Mod | What we found | Plan | Licence |
| --- | --- | --- | --- |
| Nothirium 0.4.9-beta, Naughthirium 2.3.0 | Buffer pool never shrinks and can reach several GB | Update Naughthirium to 3.0.0; patch with a cap (2 to 4 h) | All rights reserved: patch only |
| Nothirium LittleTiles patch 1.0 | Keeps a copy of every chunk it has drawn, rebuilt every frame | Remove if Naughthirium 3.0.0 works; otherwise rewrite (2 to 3 h) | MIT |
| Xaero's World Map 1.40.16, Minimap 25.3.13, XaeroLib 1.1.0 | No cap on loaded map regions; unclosed files fixed later | Update to World Map 1.47.0 and Minimap 26.6.0; lower max loaded regions | All rights reserved: update only |
| MemoryTester 0.4.2 | Asks for only 3 GB, so the move to 6 GB is fine (checked) | Nothing | All rights reserved |
| Entity Culling 6.5.0, RenderLib 1.4.5, Particle Culling 1.4.3 | Break MixinBooter's patches if they reach the server | Off the server (checked) | Mixed |
| Custom Main Menu 2.0.9.1 | Only costs memory with slideshow or web images | Check its config | MIT |

Nothing found: Hwyla 1.8.26, Key Binding Patch 1.3.3.3, JEI Area Fixer 2.3.0, Modern Splash 1.3, More Overlays 1.15.1, ReAuth 4.0.7, ToroHealth 11. Not checked yet: Controlling 3.0.12.4, Default Settings 4.0.7, Default World Generator 2.3, Durability Show 5.0.0, Dypsis 1.0.1, Enchantment Descriptions 1.1.20, jcplugin 4.0.4, Loot Capacitor Tooltips 1.3.

## Order of work

Cheapest and safest first, and every step is measured before the next one starts. Everything up to step 5 happens on the test server and a test copy of the game.

| Step | What | Size | Needs your OK |
| --- | --- | --- | --- |
| 1. Read-only checks | Next time your PC is on: BlahajASM's pool size in the boot log, the overlapping StellarCore and Universal Tweaks settings, save-file sizes per dimension (Hyxcate, Aether, Twilight Forest), player file sizes, Battle Towers and MemoryTester settings, what still needs iChunUtil, and that no client-only mod is on the server | An hour | Done 21 Oct |
| 2. Settings and updates | The settings from the tables above, plus the updates: IC2 Classic 1.5.15, Fluidlogged API 3.3.3, StellarCore 1.6.4, VintageFix 0.7.2, Botania, Tinkers' Antique, BTFixes, Quark, BiblioCraft, OpenBlocks, IF Patcher, Furniture, Had Enough Items, Bogo Sorter. Then a test boot and a before-and-after comparison | An evening | Done 21 Oct on the test server: live data with nobody online 1.07 GB to 965 MB, Chocolate Quest's cache 108 MB to 31 MB, start-up 29 s. 11 updates went in; BiblioCraft 2.5.0 crashed start-up and OpenBlocks 1.8.4 broke its own patches, so both stay on their old versions, and Furniture 6.10.0 has no official download |
| 3. Measuring session | The play session already planned, now run on the step 2 setup, plus one run with the network leak detector on | One normal play session | Tests passed 22 Oct: no dependency problems or clashes in any jar; the test server ran 2 hours at full speed with memory flat after the first 45 minutes; a test copy of your game joined it and ran 30 minutes using about 2.3 GB. Next you play on the test copy, then the real move needs your OK |
| 4. Our patch mod | One jar for server and game, built one fix at a time, each tested alone. Order: Animania achievements; BlahajASM pool if step 2 wasn't enough; the per-player leftovers (Simply Jetpacks, fake players, MC-128547, crafting cache); Dimensional Doors and Ruins; Twilight Forest, Aether and Hyxcate lists; Infernal Mobs and Alfheim; the buffer leaks step 3 confirms; then the game-side fixes (Nothirium cap, Patchouli) | 10 to 12 working days if every fix turns out to be needed; step 3 will likely rule some out | Yes: the build tools (a JDK and Gradle, unpacked like Java 8 was, not installed) and where the source code lives |
| 5. Rebuilds and swaps | Only where a patch can't reach: Animania's AI (rebuild, 2 to 4 days), the Ender IO memory fix (2 h), AE2 Stuff Unofficial and Natura Legacy 4.6.1 (swaps tested on a world copy first), removing iChunUtil or the Nothirium LittleTiles patch if nothing needs them | Depends on step 3 | Yes, each one: these can change what's in the world |
| 6. Go live | Back up, then copy the tested setup to the real server and your Technic install, and make a homebrew zip plus installer for friends, like the add-ons zip | An hour | Yes |

A full rewrite of a big mod isn't on the list, because nothing found so far needs more than a patch or a rebuild. If step 3 points at a mod whose design is the problem, the rewrite gets planned then, keeping every block and item name.

**Things to know before you say yes:**

- **Technic and Pi updates:** step 2 replaces some of Pi's own jars. When Pi publishes an update, Technic may put Pi's versions back, so the homebrew pack gets an installer that re-applies it, and the installer refuses to run on a Pi version it wasn't tested with.
- **Friends:** everyone who joins needs the same jars and the patch mod, the same way they need the add-ons zip now.
- **Sharing limits:** mods marked "patch only" or "update only" in the tables can be fixed for you, but rebuilt copies of them can't be handed to friends; the patch mod covers them instead.
- **Still on you from before:** set Technic's memory to 6 GB, and note that Avast Web Shield is back on, which blocks Technic downloads. Hamachi's adapter still blocks friends from joining.
