# Homebrew Tekxit: a leaner pack without the memory build-up

Written 2026-10-19 for Cougar's custom Tekxit 3.14 Pi 1.1.013 server (166 jars) and client (188 jars).

## The short answer

**Yes, a homebrew version is possible, but not by opening and editing 188 mod jars.** Most of them are closed, compiled code, several licences forbid sharing modified copies, and almost none of them is the problem. The realistic version is: change settings, update a handful of mods, and, only where a real leak is proven, add one small patch mod of our own that fixes it at runtime without touching anyone else's jar.

**Most of the "memory keeps building" you see is probably not a leak.** Three things in the current setup make memory climb on their own:

1. **The game is set to 18 GB.** Technic only sets a maximum, so Java starts small and grows toward 18 GB during a session. Java 8 rarely gives that memory back to Windows, so Task Manager shows it climbing and staying high even when nothing leaks. 6 GB is plenty for this pack.
2. **The server reserves 10 GB at start** (`-Xms10G -Xmx10G`), and Windows fills that in as the server touches it. Its start script also has no garbage-collector setting, so Java 8 uses its old default collector, which does long full clean-ups.
3. **Both run on one 32 GB PC.** Over a session, 18 GB plus 10 GB plus Java's own overhead plus Windows can add up to more than 32 GB, so Windows starts paging Java's memory to disk. That causes long freezes that feel like a slow build-up.

**Real leaks do exist in a few mods in this pack**, and Universal Tweaks already fixes the known ones. I checked the server's settings and those fixes are all switched on. Two things I found matter more:

4. **Some of Pi's speed-up mods have no settings file in your game yet.** Your config folder matches Pi 1.1.013 exactly (corrected 2026-10-21: an earlier version of this plan said it was still from 2024). But Pi doesn't ship settings for StellarCore, BlahajASM, VintageFix or Universal Tweaks' newer split files. They're created with defaults the first time you launch, and those defaults include the conflicts in Step 2.
5. **About 15 chunk loaders keep parts of the world loaded permanently**: 8 from BuildCraft (quarries or builders) and 8 Railcraft World Spikes, one of them in the Nether. Loaded chunks stay in memory with everything in them, and the Nether can never unload while one is there.

## What "editing a mod" can mean, from safest to riskiest

| Level | What it is | When we'd use it |
|---|---|---|
| 1. Settings | Change a mod's config file. No code. | Always first. Covers most known 1.12.2 leaks. |
| 2. Update | Swap in a newer release or maintained fork of the same mod. | When a fix exists upstream. Tested on the staging copy first, like today's security fixes. |
| 3. Our patch mod | One small jar of our own (built on MixinBooter, which Pi already has) that changes a specific bug inside another mod while the game runs. The other mod's jar stays untouched. | Only for a leak we've proven with a memory snapshot. Friends add one extra jar. |
| 4. Rebuild an open-source mod | Download its source, fix it, compile it. | Rarely. Only open-source mods whose licence allows it. ProjectRed and MrTJPCore are written in Scala and need an old Java 8 toolchain, so even those are days of work. |
| 5. Remove a mod | Take it out. | Last resort. Its blocks and items vanish from the world. |

What we won't do: decompile and edit closed mods. It breaks licences, old build tools fail on them, and it's guesswork without a snapshot showing the leak.

## The plan, step by step

### Step 0: Measure (one evening to set up, then one normal play session)

- **Add spark** (the 1.12.2 version, "Spark Unforged" 1.11.140, open source) to the server and your client. It shows what's actually in memory.
  - Server console: `/spark heapsummary` about 30 minutes after start and again after 3 to 4 hours of normal play, then compare. `/spark gcmonitor` shows each clean-up.
  - Client: the same commands, probably as `/sparkc`.
  - Allocation profiling (`--alloc`) doesn't work on Windows. The heap summaries are what matter.
- **Turn on garbage-collector logging** (flags in Step 1). The test for a real leak is simple: the memory still in use *right after* each full clean-up keeps rising hour after hour. If it levels off, there's no leak.
- **Leave a memory dump behind automatically** if Java ever runs out (`-XX:+HeapDumpOnOutOfMemoryError`; this costs nothing until it happens).
- **In Task Manager**, add the "Commit size" column under Details and watch that, not the default "Memory" column.
- **Logs to search afterwards:** `debug.log` for "may have leaked" (Forge's warning that a dimension wasn't freed; it isn't in latest.log) and any log for "LEAK:" (network memory that wasn't released). Today's check of every server log found none of these, nor any out-of-memory error, but those runs were short and nobody was online.

Until Hamachi works, the measuring run uses the server on this PC only.

### Step 1: Java and memory settings (about an hour, easy to undo)

**Your client (Technic):**
- Launcher Options > Java Settings > Memory: **6 GB**.
- Same page, "Minecraft Java Version": switch from the bundled 2015 Java (8u51) to a current Java 8 (Eclipse Temurin 8, free). Your Radeon RX 6900 XT has no problem with that.

**The server:** a new start script next to the old one (the old one stays as a fallback):
- A current Java 8 JDK (Temurin 8u504 or newer) instead of Oracle 8u202. Oracle's later Java 8 updates have licence limits; Temurin doesn't, and the JDK also includes the tools to take memory snapshots.
- **8 GB instead of 10 GB** while your game runs on the same PC (server 8 + client 6 + overhead ≈ 18 GB, leaving ~13 GB for Windows).
- The G1 collector with tuned settings, plus logging:

```
java -Xms8G -Xmx8G -XX:+UseG1GC -XX:+UnlockExperimentalVMOptions -XX:+ParallelRefProcEnabled
 -XX:MaxGCPauseMillis=200 -XX:+DisableExplicitGC -XX:+AlwaysPreTouch -XX:G1NewSizePercent=30
 -XX:G1MaxNewSizePercent=40 -XX:G1HeapRegionSize=8M -XX:G1ReservePercent=20 -XX:G1HeapWastePercent=5
 -XX:G1MixedGCCountTarget=4 -XX:InitiatingHeapOccupancyPercent=15 -XX:G1MixedGCLiveThresholdPercent=90
 -XX:G1RSetUpdatingPauseTimePercent=5 -XX:SurvivorRatio=32 -XX:MaxTenuringThreshold=1
 -Xloggc:logs/gc-%t.log -XX:+PrintGCDetails -XX:+PrintGCDateStamps -XX:+UseGCLogFileRotation
 -XX:NumberOfGCLogFiles=10 -XX:GCLogFileSize=20M -XX:+HeapDumpOnOutOfMemoryError -XX:HeapDumpPath=logs
 -Dlog4j.configurationFile=log4jformattingfix.xml -jar forge-1.12.2-14.23.5.2860.jar nogui
```

(One line in the real script.) `AlwaysPreTouch` makes the server take its full 8 GB at start, so any later growth stands out. The `InitiatingHeapOccupancyPercent` value gets tuned after the first log.

### Step 2: Fix the settings (1 to 2 hours, tested on the staging copy first)

**Already fine on the server** (checked today): Universal Tweaks' leak fixes for MrTJPCore, CB Multipart, Simply Jetpacks and CodeChicken Lib's network buffers are all on, as are "Dimension Unload" (frees empty dimensions) and the client "World Additions" leak fix. BlahajASM's `onDemandAnimatedTextures` is correctly off for Nothirium. Iron Chests, Ender IO and BiblioCraft have their Universal Tweaks fixes on too.

**Your game's settings:** add the settings files Pi doesn't ship (StellarCore, BlahajASM, VintageFix and Universal Tweaks, with the values below) plus the add-on mods' configs from the server, keeping your own minimap, waypoint and key settings. Without that, your game creates them on first launch with the conflicts below switched on. A ready set is in `Desktop\Tekxit-update\homebrew\client-config-v3\` (not applied yet). Friends who updated the same way need the same config files, so they'd go into the next add-ons zip.

**Conflicts between Pi's own speed-up mods** (both sides of each pair are on):
- StellarCore "ParallelModelLoader" vs VintageFix's on-demand models (`dynamic_resources`): turn StellarCore's off, since VintageFix's is the big memory saver in your game.
- StellarCore "ResourceExistStateCache" vs VintageFix `resourcepacks`: StellarCore says to pick one; turn StellarCore's off.
- "ResourceLocationCanonicalization" is on in both StellarCore and BlahajASM: StellarCore says to turn BlahajASM's off.
- After updating StellarCore to 1.6.4 (Step 3), its new "NBTTagCompoundMapImprovements" clashes with two BlahajASM NBT options, so one side gets turned off then.

**Tinkers' Construct:** Universal Tweaks' Tinkers fixes are on (Pi's default), but Tinkers' Antique already includes them and warns that UT's versions can break things. Turn off the fixes (duplication, offhand shuriken, ore dictionary cache, particles, projectile despawning) on the staging copy and test tools and smeltery. Leave "Tool Customization" on: it's a balance setting, not a fix Antique replaces.

**Advancements:** "Disable Advancements" is on in staging. Tested 2026-10-21: it stops advancement checks while playing, but not the startup errors (107 broken advancement ids, about 1,500 log lines, unchanged). "Mute Advancement Errors" would hide those lines. The test also showed all 1,851 advancements being loaded 14 times per start, apparently once per dimension, which is worth a closer look. Some guide books can hide pages behind achievements, so check those in the play session.

**Chunk loaders:** walk through the 15 permanent ones with your friends. Railcraft World Spikes sit at roughly (28, 98), (280, 288), (280, 306), (240, 288), (224, 336) and (1817, 5170), plus one player's passive spike at (3937, 5358), all in the overworld, and one at (297, 1794) in the Nether. The 8 BuildCraft tickets are probably quarries or builders. Remove any that are no longer needed, especially the Nether one.

### Step 3: Updates (one at a time, same jars on server and every client)

| Mod | Now | Update to | Why |
|---|---|---|---|
| StellarCore | 1.5.22 | 1.6.4 | Newer fixes; needs ConfigAnytime 2.0+ (pack has 3.0) |
| VintageFix | 0.7.0 | 0.7.2 | Newer model-memory fixes |
| Had Enough Items (JEI) | 4.31.1 | 4.36.1 | Lists memory optimizations |
| Universal Tweaks | 1.19.1 | 1.21.0 (optional) | No memory changes since 1.19.1; the toggles above matter more |
| Chocolate Quest Repoured | 2.7.1b | 2.8.0B (optional) | Its big memory bug was already fixed before 2.7.1b |
| Tinkers' Antique | 2.13.0.206 | 2.13.0.209 (optional) | Bug fixes |

**Don't update MixinBooter to 11.x** without testing: 11.0 removed things older mods rely on. **Don't add** FoamFix, Phosphor, OptiFine, another ASM mod (LoliASM, CensoredASM, FermiumASM), Celeritas/Vintagium or AI Improvements. Each one clashes with, or duplicates, something Pi already has.

### Step 4: Our own patch mod (only for a leak Step 0 proves)

If the snapshots show something still piling up after Steps 1 to 3, a memory snapshot opened in Eclipse Memory Analyzer shows exactly which object is holding it and through which mod. The fix is then a few lines in our patch mod that clear that reference when a player leaves or a dimension unloads.
- Tools: CleanroomMC's mod template (free), IntelliJ, a recent JDK for building. The result still runs on the pack's Java 8.
- Effort: about a day to set up the first time, then a few hours to a couple of days per leak. Expect 0 to 3 of them.

### Step 5: Getting the same pack to friends

Every mod change from Steps 0 to 4 has to be on every client too. Two ways:
- **A custom Technic pack** (can be hidden): we host a zip, friends install it like Tekxit. Simple, but every update re-downloads the whole zip, and the zip redistributes every jar ourselves.
- **Prism Launcher + packwiz** (better long term): friends' launchers download each mod from its original site and update automatically, and only our own files (patch mod, configs) are hosted by us. About a day to set up.

### Optional, much later: Cleanroom

Cleanroom is a newer version of Forge 1.12.2 that runs on modern Java. Someone has already put Tekxit 3.14 Pi on it ("Tekxit 3.14 Pi(e) Re(d)fluxed", made with the Pi author's permission), but it's still alpha and needs mod swaps. Expect weeks of testing. It wouldn't fix a real leak; it only makes Java better at handing memory back.

## Rough effort

| Step | Time | Changes for friends |
|---|---|---|
| 0. Measure | 1 evening + 1 play session | spark on clients is optional |
| 1. Java and memory | ~1 hour | Each friend sets 6 GB and current Java 8 |
| 2. Settings | 1 to 2 hours | New config files in the add-ons |
| 3. Updates | 1 to 2 hours plus testing | New jars in the add-ons |
| 4. Patch mod | 1 day + hours to days per leak | One extra jar |
| 5. Packaging | Half a day to a day | New install once, then automatic |

## Mod by mod

**Key:** **Keep** = no known memory problem in what we checked. **Setting** = a config change from Step 2. **Update** = Step 3. **Watch** = known risk; check it in the Step 0 measurements before doing anything. **Add** = new.

A note on coverage: the mods with a known issue below were checked against their bug trackers and fix-mod changelogs. A deeper web check of every remaining mod was cut off twice by a usage limit, so for those "Keep" means nothing is known against them. They only get a closer look if the measurements point at them.

### Speed-up and fix mods (server and client)

| Mod | Plan | Why |
|---|---|---|
| Universal Tweaks 1.19.1 | **Setting** | Its leak fixes are already on for the server. Your game needs the client-config-v3 files. Tinkers' toggles and advancements (Step 2). Update optional. |
| StellarCore 1.5.22 | **Setting**, **Update** 1.6.4 | Turn off the three options that clash with VintageFix and BlahajASM. |
| BlahajASM 5.32 | **Setting** | Already the latest and set right on the server. Your game needs Pi's config so `onDemandAnimatedTextures` stays off for Nothirium. |
| VintageFix 0.7.0 | **Update** 0.7.2 | Keep its on-demand models on; it's the biggest client memory saver. |
| MixinBooter 10.7, _MixinBootstrap 1.1.0, ConfigAnytime 3.0 | Keep | Loaders other mods need. Don't move MixinBooter to 11.x untested. |
| Alfheim 1.6, Red Core 0.7.1, Valkyrie 0.3-dev-5 | Keep | Lighting and rendering speed-ups. Alfheim is the latest; don't add Phosphor. |
| RoughlyEnoughIDs 2.3.1 | Keep | Required; the world was converted with it. |
| Sledgehammer 2.0.26 | Keep | Fixes a chunk crash, a ProjectRed exploit and search-tree reloading. |
| Too Many Efficiency Losses 1.4.0.0, BTFixes 1.2.2, ReachFix 1.1.3, Placebo 1.6.1, Pack Crash Info | Keep | Small fix mods. |
| Entity Purger 1.2.4 | Watch | Review what it clears if items or mobs pile up. |
| **spark (Spark Unforged 1.11.140)** | **Add** | For measuring (Step 0). |
| Clumps | Add (optional) | Merges XP orbs if there are XP farms. |

### Tech, power and storage

| Mod | Plan | Why |
|---|---|---|
| ProjectRed (5 jars) 4.9.4.120 + MrTJPCore 2.1.4.43 | Keep | UT's MrTJPCore player leak fix is already on. These are the final versions; the old "frames duplicate machines" bug was fixed by updating. |
| Forge Multipart CBE + CodeChicken Lib | Keep | UT's CB Multipart player leak fix and CodeChicken packet leak fix are already on. |
| Simply Jetpacks 2 | Keep | UT's player leak fix is on (your game needs Pi's config for it). Its Mekanism and Immersive Engineering achievements error at start because those mods aren't in the pack. |
| Ender IO 5.3.72 + EnderCore | Keep | UT's Ender IO fixes are on. |
| Iron Chests (netherite fork), Worse Barrels | Keep | UT's crystal chest renderer replacement is on. |
| BiblioCraft Reshelved | Keep | UT's 11 BiblioCraft fixes are on. |
| Railcraft 12.1.0-beta-8 + Railway Depot Worker | **Watch** | 8 World Spikes keep chunks loaded permanently (Step 2). Tanks and locomotives also had a network-memory leak; a fix was written after 12.0.0, and whether this beta has it is unverified. No "LEAK:" lines in any log so far. |
| Galacticraft 4.0.7 | **Watch** | Planets and space stations are separate dimensions; check they unload when empty. Keep liquid-grating flow off. |
| Tinkers' Antique + Mantle + Tinkers' Addons | **Setting** | Antique already fixes Tinkers' world leak; turn UT's Tinkers toggles off (they're on now). |
| Extreme Reactors + ZeroCore + Just Enough Reactors | Keep | UT's steam-reactor crash fix stays on (already set). |
| IC2 Classic 1.5.14 + IC2 Classic Tweaker, Advanced Solars | Keep | 142 of the startup errors are IC2 recipe achievements; Step 2's advancement setting removes them. |
| BuildCraft 8.0.0 | **Watch** | 8 chunk-loading tickets in the overworld (Step 2). Its achievements also error because Pi removed its gears; same fix as IC2. |
| Applied Energistics 2 (UEL) 0.56.7, AE2 Stuff 0.7.0.4 + BDLib 1.14.4.1 | Keep | No confirmed leak. AE2 Stuff wireless links can drop after restarts (a known bug, not memory). |
| CoFH Core/World, Thermal Foundation/Expansion/Dynamics, Redstone Arsenal, Redstone Flux | Keep | StellarCore's CoFH and Thermal fixes are on by default. |
| Industrial Foregoing + IF Patcher + Integration Foregoing + Tesla Core Lib | Keep | UT has an IF dupe fix. |
| YABBA + FTBLib | Keep | StellarCore speeds up FTBLib's inventory code. |
| Extra Utilities 2 + XU2 Patcher | Keep | The patcher already fixes its bugs. |
| CC: Tweaked, Ender Storage, Wireless Redstone CBE, Energy Control 0.1.16, Energy Converters, NVL Force Fields, OpenBlocks Reopened, MCMultiPart, RSWires, QuackLib | Keep | |
| LittleTiles + LittleFrames + CreativeCore | Keep | The client already has the Nothirium patch for LittleTiles. |
| UniDict, Instant Unify, WanionLib, JRFTL, GunpowderLib, YARCF | Keep | |
| MrCrayfish Furniture Rebuilt, Chisel + CTM, Carry On, Backpack | Keep | |

### Worlds, dimensions and structures

| Mod | Plan | Why |
|---|---|---|
| Twilight Forest 3.15.1 (fork) | **Watch** | An older version had a report of memory staying high after leaving the dimension; it's unclear if that was ever fixed. Check debug.log for "may have leaked". |
| Aether Legacy, Atum, NetherEx + LibraryEx, Dimensional Doors | **Watch** | Each adds dimensions; check they unload when empty. |
| Weirding Gadget | **Watch** | A chunk loader: loaded chunks stay in memory and stop their dimension from unloading. |
| MineColonies + Structurize | **Watch** | Colonies are heavy on entities and AI if one exists. |
| Recurrent Complex 1.4.8.7 + IvToolkit | Watch | Its structure data grows with exploration by design, but yours is 702 bytes. The "Volts" fork changes structure placement, so it's not worth switching. |
| Chocolate Quest Repoured 2.7.1b | Keep | Its big memory bug was fixed long before this version. Update to 2.8.0B optional. |
| Battle Towers + BTFixes, Ruins | Keep | |
| Netherending Ores, Basic Nether Ores, Gravel Ores, Oreberries | Keep | |
| Oceanic Expanse, Redwoods, Traverse, Natura Legacy, Wild Caves 4, Village Names | Keep | Biggest structure file is vanilla Mineshaft.dat at 2.8 MB; fine. |
| Regrowth, Hyxcate, Future MC, Quark (Rebirth of the Night), Fluidlogged API, Nature's Compass | Keep | |
| Pam's HarvestCraft, Growthcraft 4.2.0, TreeChop, Botania (CEu fork) | Keep | StellarCore auto-cleans Botania's mana network (on by default). |

### Mobs, combat and gameplay

| Mod | Plan | Why |
|---|---|---|
| Animania (base, extra, farm) + CraftStudio API | **Watch** | Animal pens pile up entities; UT's AI options and Entity Purger help if they do. |
| Had Enough Items 4.31.1 | **Update** 4.36.1 | Memory optimizations. |
| iChunUtil 7.2.2 | Keep | Its known memory leak only happens with CustomNPCs, which isn't in the pack. |
| ChocoCraft, Infernal Mobs, rotm, Eyes in the Darkness, Trumpet Skeleton | Keep | |
| Hexxit Gear, Dungeon Tactics, Legend Gear Returns, Harken Scythe, Balkon's WeaponMod + Expansion, Weapon Master, Reforged 0.7.9, Asgard Shield, Better Invisibility, Off Lawn | Keep | Dungeon Tactics has 3 harmless achievement errors. |
| Reliquary, Soul Shards Respawn, Expanded Events, Quick Homes, Quick Teleports, Cosmetic Armor, Player Plates, LemonSkin, Enchanting Plus, Baubles | Keep | |
| CraftTweaker2, Bogo Sorter + ModularUI, GeckoLib, AutoRegLib, Bookshelf, Patchouli, Guidebook, Forgelin Continuous | Keep | Libraries and our fix scripts. |
| Hwyla, Xaero's Minimap + World Map + XaeroLib | Keep | No reports of growth found. |

### Client-only (your game and friends' games)

| Mod | Plan | Why |
|---|---|---|
| Nothirium + Naughthirium + LittleTiles patch | Keep | Needs BlahajASM's `onDemandAnimatedTextures` off. |
| Entity Culling + RenderLib, Particle Culling | Keep | Speed (FPS), not memory. |
| MemoryTester, Key Binding Patch, Controlling, Custom Main Menu, Default Settings, Default World Generator, Durability Show, Dypsis, Enchantment Descriptions, JEI plugins, JEI Area Fixer, Loot Capacitor Tooltips, Modern Splash, More Overlays, ReAuth, ToroHealth | Keep | |

## What needs your OK before anything changes

- Downloading spark and Java 8 (Temurin) onto your PC.
- A new server start script (the old one stays) and test runs on the staging copy.
- Any config change, which goes to the staging copy first and to the live server only when it's stopped.
- Your own launcher setting: memory to 6 GB (you change this one yourself).

## Sources (main ones)

- Universal Tweaks feature list (leak fixes, dimension unload, advancements): https://github.com/ACGaming/UniversalTweaks
- StellarCore options and conflicts: https://github.com/NovaEngineering-Source/StellarCore/blob/master/ExampleConfiguration.cfg
- LoliASM/BlahajASM options: https://github.com/LoliKingdom/LoliASM/blob/master/src/main/java/zone/rong/loliasm/config/LoliConfig.java
- Technic launcher memory and Java args: https://github.com/TechnicPack/LauncherV3/blob/master/src/main/java/net/technicpack/minecraftcore/launch/MinecraftLauncher.java
- Java 8 default collector (Parallel, not G1): https://docs.oracle.com/javase/8/docs/technotes/guides/vm/gctuning/parallel.html
- Java 8 G1 only returns memory at a full clean-up: https://openjdk.org/jeps/346
- Server flags and GC logging: https://docs.papermc.io/paper/aikars-flags
- spark for 1.12.2: https://www.curseforge.com/minecraft/mc-mods/spark-unforged and https://spark.lucko.me/docs/Command-Usage
- Railcraft network leak: https://github.com/Railcraft/Railcraft/issues/1859
- Twilight Forest memory report: https://github.com/TeamTwilight/twilightforest/issues/902
- Chocolate Quest Repoured memory bug: https://github.com/TeamChocoQuest/ChocolateQuestRepoured/issues/236
- Recurrent Complex structure data: https://github.com/Ivorforce/RecurrentComplex/blob/master/src/main/java/ivorius/reccomplex/world/gen/feature/WorldStructureGenerationData.java
- Mod patching with MixinBooter: https://github.com/CleanroomMC/MixinBooter and template https://github.com/CleanroomMC/TemplateDevEnv
- Cleanroom and modpack prep: https://cleanroommc.com/wiki/end-user-guide/preparing-your-modpack
- Licences: Railcraft https://github.com/GTNewHorizons/Railcraft, IC2 https://modrinth.com/mod/industrial-craft, CurseForge pack rules https://support.curseforge.com/support/solutions/articles/9000197908
- Temurin Java 8: https://adoptium.net/ ; Oracle Java 8 licence FAQ: https://www.oracle.com/java/technologies/javase/jdk-faqs.html
