# Tekxit Homebrew Fixes (homebrewfixes 0.1.0)

A small server-side Forge 1.12.2 mod that fixes lag and memory problems in other mods with Mixin
(through MixinBooter 10.7's late-mixin loader). It never edits another mod's jar. Clients don't need it
(`acceptableRemoteVersions="*"`).

## Fixes in 0.1.0

| id | mod (tested version) | problem | fix | config key |
|---|---|---|---|---|
| F1 | Animania 2.0.3.28 | `AddonHandler.onWorldLoad` clears and re-parses the whole advancement list on every dimension load (14x per boot) | runs once per server start; later dimension loads skip it | `animania.advancementsOncePerStart` |
| F2 | BuildCraft 8.0.0 | `ChunkLoaderManager.rebindTickets` wipes other dimensions' tickets and records tickets after loading the tile, so every quarry gets 2 tickets | per-dimension rebind, ticket recorded first, duplicates and stale tickets released | `buildcraft.rebindTicketsFix` |
| F3a/b | BuildCraft 8.0.0 | quarries chunk-load their whole frame area forever, even when finished | after `quarryIdleTicks` (1200 = 1 min) with no work the ticket is released; reloaded as soon as there is work; while released, the frame re-scan doesn't load chunks back | `buildcraft.quarryIdleRelease`, `buildcraft.quarryIdleTicks` |
| F3c | BuildCraft 8.0.0 | a quarry's world listener is only removed on invalidate, not on chunk unload: the old quarry stays in memory and keeps receiving every block update | the listener is removed (and the quarry unregistered) on chunk unload | `buildcraft.quarryChunkUnloadCleanup` |
| F4 | Ruins 17.2 | a template loader + generator is created for every dimension, including the 11 it never generates in | no handle for dimensions not in that dimension's `allowedDimensions` | `ruins.skipDisallowedDimensions` |

Each target mod's fixes are in their own mixin config and are only queued when that mod is loaded with exactly the
tested version (otherwise a warning is logged and they're skipped). Each fix can be switched off in
`config/homebrewfixes.cfg` (created on first start). The log shows `Applied fix ...` for every fix applied and
`[F1]`...`[F4]` lines when a fix acts.

## Layout
- `src/main/java/homebrewfixes/` mod class, config, late loader (`HBLateLoader`), mixin plugin (`HBMixinPlugin`)
- `src/main/java/homebrewfixes/mixin/<mod>/` the mixins (all `remap = false`, SRG names checked with javap)
- `src/main/resources/` `mcmod.info`, `mixins.homebrewfixes.<mod>.json`
- `build.sh` compiles with the JDK in `homebrew\java\jdk8u504-b01` (Java 8 target, no Gradle, no downloads)
- `tools/` `measure.sh` (boot staging, measure, profile, stop), `runner.py`, `forced.py` (ticket counter)
- `runs/` measurement output; `REPORT.md` results

## Building
The compile classpath needs Minecraft classes with SRG names. These were taken from one staging boot with
`-Dlegacy.debugClassLoading=true -Dlegacy.debugClassLoadingSave=true` (LaunchWrapper saves every transformed class
to `CLASSLOADER_TEMP`), packed into `build/srg-classes.jar`, and the temp folder deleted. Then:

    bash build.sh

Output: `build/homebrewfixes-0.1.0.jar`. Install by copying it into the server's `mods` folder (server only).
