# Tekxit Homebrew Fixes 0.1.0: test report (2026-11-16)

Everything was built and tested on **staging-server only**. The live server, its world, Technic and the other protected
folders were not touched. Backup taken first: `homebrew\backups\staging-before-patchmod-20261116-0211`
(mods, config, scripts, world; verified). Built with the JDK already on the PC (javac 8). Nothing was downloaded.
`homebrewfixes-0.1.0.jar` is now in staging's mods folder (remove it to undo).

## Before / after (staging, no players, same world)

| measure | baseline | with fixes, 1st boot | after 20-min soak | 2nd boot (restart) |
|---|---|---|---|---|
| startup ("Done") | 34.6 s (33.2 s on try 1) | **23.2 s** | | **21.2 s** |
| "Loaded 1851 advancements" per boot | 14 | **1** | | 1 |
| mean tick time / TPS (2 min after start) | 4.80 ms / 20 | 4.43 ms / 20 | **4.02 ms** / 20 | **3.57 ms** / 20 |
| server thread busy (3-min spark, 100% − sleep) | 13.4% | 10.1% | | |
| live heap after full GC | 965.9 MB | 965.4 MB | 962.4 MB | 955.6 MB |
| loaded chunks | 158 | 66 | 69 | 56 |
| Forge tickets (all mods) | 16 (BuildCraft 8) | 8 (BuildCraft 4) | | 7 (BuildCraft 0) |
| BuildCraft tickets saved in forcedchunks.dat | 8 | **0** | | 0 |
| Ruins FileHandlers / templates in memory | 14 / 372 | **3 / 93** | | 3 / 93 |
| exception lines in the log | 943 | 215 | | |
| private memory | 9.03 GB | | 9.05 GB | 8.98 GB |

(The heap is pre-allocated (-Xms8G), so "private" barely moves. The real saving is in startup time, tick time and loaded chunks.
The heap figure from the first baseline try was invalid: the start script has -XX:+DisableExplicitGC, so `jcmd GC.run` did nothing. All heap figures here
come from `jcmd GC.class_histogram`, which forces a real full GC.)

Raw data: `runs\baseline-*`, `runs\fixed1-*` (with soak), `runs\fixed2-restart-*`, spark summaries `runs\*-spark.txt`.

## Fixes (all bugs confirmed in the jars' bytecode first)

- **F1 Animania 2.0.3.28** `AddonHandler.onWorldLoad`: on every WorldEvent.Load it clears the shared AdvancementList and re-parses every
  advancement (with hundreds of parse-error stack traces), 14x per boot. Because it rebuilds the whole list, I cancel the handler after
  its first server-side run, instead of only redirecting ForgeHooks.loadAdvancements (that alone would still clear and rebuild).
  The flag resets on server stop. Result: 1 load per boot, 13 skipped, still 1851 Advancement objects. Startup −11 s.
- **F2 BuildCraft 8.0.0** `ChunkLoaderManager.rebindTickets` (@Overwrite): the original starts with `TICKETS.clear()` (all dimensions)
  and records the ticket only after `getTileEntity`, which makes the quarry request a second ticket. The new version removes only this
  dimension's entries, records first, and releases duplicates and stale tickets. Log: "kept 4 (100 chunks), released 4 duplicate".
- **F3a/b BuildCraft** `TileQuarry`: after 1200 ticks without work (the quarry's own "did work" flag, which also stays on while a task waits for power),
  it releases its ticket. On new work it chunk-loads again. While released, `check()` skips positions in unloaded chunks instead of loading
  them back. Log: all 4 finished quarries released after 60 s. Chunks 158 → 66, and on restart they aren't loaded at all.
- **F3c BuildCraft** `TileQuarry.onChunkUnload` (added): removes the world listener and unregisters the quarry. **Not exercised in
  this test**: the 4 quarries' own chunks stay loaded by the Railcraft world-spike tickets nearby, and no player moved around. It applied cleanly.
- **F4 Ruins 17.2** `RuinsMod.getWorldHandle`: returns no handle for dimensions not in that dimension's `ruins.txt` allowedDimensions
  (all callers already handle null). 11 dimensions skipped. 0, -1 and 1 are unchanged.
- **F5 NetherEx 2.2.5** (new, found in the baseline profile): `PigtificateVillageManager.onWorldTick` calls `MapStorage.getOrLoadData`
  every tick for every dimension without village data. That is a `File.exists` on disk each time and was the biggest single mod cost when idle
  (1.35% of the server thread, ~0.65 ms per tick). It now skips dimensions that NetherEx has no data for. NetherEx loads saved data on world load and
  registers newly created data, so this can only skip misses. The cost is gone from the profile.

Gating: each mod's mixins are only queued if that mod is loaded with exactly the tested version; otherwise a warning is logged and they're skipped.
Every fix can be turned off in `config\homebrewfixes.cfg`. No mixin errors.

## Integrity after restart
Quarry tile-entity NBT compared with the backup (`tools\tilecmp.py`): the mid-dig quarry at (711,63,-198) is identical. The 4 finished
quarries differ only in `boxIterator/order/inversion` (the zig-zag direction of a finished quarry's re-created iterator,
NNN↔PPN). Boxes, progress, power and frames are unchanged. Boot 2: no BuildCraft tickets, no errors, all fixes applied again.

## Step 5 claims (bytecode)
| claim | verdict | notes |
|---|---|---|
| Simply Jetpacks SyncHandler | CONFIRMED, minor | key-state HashMaps keyed by EntityPlayer, cleared on logout/dimension change but not on respawn. One stale player object per death until logout. |
| UT UTCraftingCache | CONFIRMED, small | `Int2ObjectLinkedOpenHashMap` with no size cap, keyed only by the grid's hash (collision → wrong recipe possible). ~tens of bytes per distinct grid. |
| DimDoors RiftRegistry.readFromNBT | CONFIRMED (startup cost, not a leak) | loops `DimensionManager.getStaticDimensionIDs()` and calls `server.getWorld(dim)`, which loads **every** dimension at startup (that's why all 14 load). They unload again after ~15 s idle. |
| Infernal Mobs loadedEntityList.contains | CONFIRMED, negligible | every 5 s, one linear scan per rare mob. |
| EnchantmentHelper MC-128547 | REFUTED (already fixed) | in the class as actually loaded (SRG dump), `applyThornEnchantments` nulls the HurtIterator's user/target fields at the end, so no entity is kept. |
| PlayerList fake-player PlayerAdvancements | PLAUSIBLE, not tested | BuildCraft's finished quarries call `unlockAdvancement` every tick (14 world lookups each). F3a stops that once their chunks unload. |
| Hyxcate cachedMeteorPositions | CONFIRMED (lag) | on **every chunk load** it streams the whole set and calls `sendToClients()` unconditionally: a full world-data packet to every player per chunk loaded. Good next fix. |
| Twilight Forest structure scans | REFUTED | every 20 / 100 ticks per player, only inside the TF dimension. |
| BuildCraft pipes/engines markChunkDirty | CONFIRMED, minor | every tick per pipe (549) and engine, but it's the cheap World.markChunkDirty (sets a flag). It makes those chunks re-save every autosave. |

Biggest idle costs now (fixed profile, self time): Railcraft 1.2%, BuildCraft pipes 1.1% + lib 0.7%, Fluidlogged 0.8%, ExtraUtils2 0.5%.

## Candidates for a next batch
1. Hyxcate: only `sendToClients()` when a meteor was actually spawned (simple, clear lag win when exploring).
2. DimDoors: don't force-load all dimensions in RiftRegistry.readFromNBT (riskier: needs testing with pockets).
3. Simply Jetpacks: also clear on respawn. 4. UT crafting cache: cap the size (or turn the option off).

## Files
`src\` (full source, including the mixins in `src\main\java\homebrewfixes\mixin\`), `build.sh`, `README.md`,
`build\homebrewfixes-0.1.0.jar`, `tools\` (measure.sh, runner.py, dump-classes.sh, forced.py, spark.py, tilecmp.py).

---
# Update 2026-11-16 afternoon: 0.2.x, player test, Jeffrey Oh

## Builds (all in homebrew\patch-mod\build\)
- homebrewfixes-0.1.0.jar: F1–F5 (tested this morning)
- homebrewfixes-0.2.0.jar: + F6 Hyxcate chunk-load packet, F7 Simply Jetpacks dead-player keys
- homebrewfixes-0.2.1.jar: + F1 /reload companion as a vanilla AdvancementManager mixin. FAILED ("loaded too early": vanilla class loads before late mixins); retired.
- **homebrewfixes-0.2.2.jar (current, installed on staging)**: F1 now content-based. It skips Animania's handler only while the server's advancement list has the same size as after Animania's last run. All 8 mixins apply; no "loaded too early".

## New fixes
- F6 Hyxcate 1.2.4 NyxEvents.onChunkLoad: cancelled when no cached meteor lies in the loaded chunk. Every other sync path stays: onPlayerJoin (login, dimension change, respawn), lunar/solar event changes, meteor spawn, meteor rock break, meteor detector. cachedMeteorPositions = 0 in every live dimension; it's saved data, so no cap.
- F7 Simply Jetpacks 1.12.2-2.2.20.0 SyncHandler.processKeyUpdate: drops isDead player keys from the 6 key-state maps.
- Not fixed, with reasons:
  - DimDoors RiftRegistry loads all dimensions at start: rift lookups read every dimension's subregistry, so lazy loading needs every accessor patched.
  - UT crafting cache: a correct fix means changing the key; the option can be turned off in UT instead.
  - Fake-player PlayerAdvancements: 2–5 objects, not growing.

## Review answers
- F5 NetherEx: hasData = in-memory map; data is created by EntityPigtificate (getVillageData(world, true)), not by the tick. Correct.
- F4 Ruins: every getWorldHandle caller handles null. Correct.
- F1 /reload: stock and 0.2.2 both have 1851 Advancement objects after /reload (histogram). Same result.

## Player session (a friend, staging, 07:25–07:36, at his base)
- 20 TPS; mean tick 9.1–11.2 ms. No errors, kicks or homebrewfixes warnings.
- Heap after GC flat (1544–1685 MB with the player; mixed GCs 1579 → 1560 → 1544). Live after full GC once he'd left: 1081 MB, 0 player objects left.
- Spark at base: busy 21.8%. Fluidlogged 4.3% (ChunkCache.<init> 3.0%, from fluidlogged_api PluginEntity$Hooks.doBlockCollisions, which builds a new ChunkCache per entity move). Railcraft 1.2%, BuildCraft 1.7% (pipes 1.2%). BuildCraft is not worth patching.
- Fluidlogged 3.3.3 config: fancyFluidEntityCollision=PLAYERS, no option for the collision cache. Note: downloadModConfigs=KEEP_UPDATED makes it fetch configs online at start-up. A patch candidate: use the world directly instead of a new ChunkCache per call. Not built.

## Jeffrey Oh (Infernal Mobs zombie, 293, 63, 367)
- Cause of death this morning: Tekxit Pi's infernalmobs.cfg has MM_Regen and MM_Ender = false (the 2021 pack had them true). Infernal Mobs stripped them on the first Pi load; without Regen he burned in the sun (no helmet).
- Code: MM_Regen +1 health every 500 ms when hurt (2/s, versus about 1/s sun burn). MM_Ender acts only on a hit from an attacker, 15 s cooldown: it teleports toward the attacker (up to ~16 blocks, ±4 sideways, ±8 vertical), cancels that hit and reflects its damage.
- Staging rehearsal: backup homebrew\backups\staging-before-jeffrey-20261116-0711. Regen and Ender set to true. His 2021 entity was written into chunk 722 with tools\restore_entity.py (NBT round-trip verified byte-identical).
  - While the player was there he burned at full health (Fire 152 → 150, health 120.35).
  - The server's own save at 07:37:11 has exactly 1 Jeffrey, 7 abilities, full health.
- Live world: backup at Desktop\Tekxit-update\backups\live-before-jeffrey-20261116-0737 (with SHA256). The edit (tools\set_infernal.py plus 2 cfg lines) was blocked by this PC's permission check. Live files verified unchanged; waiting for Cougar's direct OK.

## Still open
- Quarry boxIterator/order/inversion on stock: needs a player near the quarries (3937, 145, 5359) to load them; no bot or client was allowed this afternoon.

---
# Update 2026-11-16 evening: F8 Fluidlogged (0.3.0)

**F8 Fluidlogged API 3.3.3** `PluginEntity$Hooks.doBlockCollisions(Entity, double)`: @Overwrite, switch `fluidlogged.collisionWithoutChunkCache`, gated to fluidlogged_api 3.3.3.
- **Original behaviour:** for every moving entity on every move, after `world.isAreaLoaded(min, max)`, it built `new ChunkCache(world, min, max, 0)`. It used that cache only for `getBlockState(pos)` and `FluidState.get(cache, pos)`. The collision calls (`isAABBInsideLiquid`, `onEntityCollision`, `onInsideBlock`, IE hook) already got `entity.world`.
- **Why direct world reads behave the same:** inside a box that isAreaLoaded has just confirmed, World.getBlockState and ChunkCache.getBlockState read the same loaded chunk (both give air outside y 0..255). FluidState.get on either goes through the same default `IChunkProvider.getFluidState -> getChunk -> chunk capability`. Server thread only, same iteration order.
- **The fix:** the original method line for line, with `entity.world` instead of the per-call ChunkCache.

No-player profile, staging (Railcraft-loaded refinery area, about 320 mobs/animals/items loaded, 3-min spark each):

| | 0.2.2 | 0.3.0 |
|---|---|---|
| boot | 18.0 s | 15.0 s |
| mean tick | 3.51 ms | 3.41 ms |
| server thread busy | 8.2% | 7.0% |
| Fluidlogged (self, incl. vanilla below it) | 0.78% | 0.23% |
| ChunkCache.<init> | 0.67% | gone |
| live heap after full GC | 962.9 MB | 961.6 MB |
| exception lines in log | 215 | 215 |

With a player at his base this hook was about 4.3% (ChunkCache.<init> 3.0%), so the saving there should be larger.

**Correctness, no player:** the mixin applied, no "Colliding entity" crash reports, entity counts unchanged (322 / 320). Checks that need a player, for Cougar's next session:
- walk through cobweb and soul sand;
- stand on a pressure plate and on tripwire;
- touch cactus, fire and lava;
- stand in a fluidlogged block (e.g. a waterlogged stair or slab) and in a fluid next to one;
- use a nether portal;
- items dropped onto a pressure plate.

**Fluidlogged downloadModConfigs:** KEEP_UPDATED fetches README.txt, versions.jsonc and per-mod whitelist/blacklist/fluidTags.jsonc from raw.githubusercontent.com/jbredwards/Fluidlogged-API-Configs (branch 1.12.2) at every start, into config\fluidlogged_api\internal\<modid>\ (28 mods here). Options:
- **IGNORE_UPDATES:** no downloads; still reads the files already there. Gameplay stays as it is now.
- **DISABLED:** also stops reading those per-mod files. That changes which modded blocks can be fluidlogged.

Cougar's call; nothing changed.

**Recommended jar:** build\homebrewfixes-0.3.0.jar (installed in staging mods; staging stopped). Older jars kept in build\ and mods-aside\.

# Update 2026-12-07 night: C1 sound device recovery (0.4.0, client only)

**Problem:** when the audio output device disappears and comes back (Bluetooth headphones die and reconnect), sound never returns until the game is restarted. LWJGL 2 / Paulscode keep the OpenAL device opened at launch.

## What was built
- `build\homebrewfixes-0.4.0.jar` (sha256 c60bf5a72c3b6300e7e1181c521baba639bfafd3dedcaff430850785ec01a58f). Older jars 0.1.0–0.3.0 are kept in build\. The F1–F8 mixin classes are byte-identical to 0.3.0; only HomebrewFixes, HBConfig, mcmod.info changed, plus the new client classes and a lang file.
- **Key "Reload sound"**, category "Tekxit Homebrew" in Controls, default **F8** (free in the test client's options.txt; Controlling shows any conflict). It calls only `SoundManager.reloadSoundSystem()` (SRG `func_148596_a`, reached via `SoundHandler.field_147694_f`), i.e. the sound half of F3+T, no resource reload. Runs on the client thread (ClientTickEvent). Chat shows "[Homebrew] Sound system reloaded". It refuses (with a chat note) while the sound system is still starting, because reloading then would start a second sound system.
- **Auto-detect (client.autoReloadSound=true):** feasible. The bundled OpenAL is **OpenAL Soft 1.15.1** (Technic `bin\natives\OpenAL64.dll`, WASAPI/"mmdevapi" backend first) and lists `ALC_EXT_disconnect`; its WASAPI thread marks the device disconnected when the endpoint fails ("Failed to get padding"). Every 2 s on the client tick it:
  1. reads `ALC_CONNECTED` (0x313) on the open device; 0 → reload;
  2. re-enumerates outputs (`alcGetString(NULL, ALC_ALL_DEVICES_SPECIFIER)`, OpenAL Soft re-probes on every call; LWJGL returns the first entry, which is Windows' default device) and reloads when it differs from the one seen when the device was opened. If one probe takes > 10 ms the probe interval doubles (max 30 s) so it can't cause stutter;
  3. if the sound system came up silent (no OpenAL device at all, e.g. the only output was gone), retries a reload every 15 s (every 60 s after 20 tries).
  Automatic reloads are debounced to at most one per 5 s, and never run while the sound system is (re)starting. Any error in the watcher turns auto-detect off for that session (logged) and leaves the key working. Log lines start with "Sound reload:" in the client's latest.log.
- Config (`config\homebrewfixes.cfg`, added automatically on next start, existing values kept): `client.autoReloadSound=true`, `client.reloadSoundKey=F8` (LWJGL key name or NONE; only the default, the Controls setting wins once saved).

## Server safety
- Client code is only in `homebrewfixes.client.*` (@SideOnly CLIENT), reached only through `@SidedProxy(clientSide="homebrewfixes.client.HBClientProxy", serverSide="homebrewfixes.HBCommonProxy")`, which FML resolves by class-name string for the running side. `acceptableRemoteVersions="*"` unchanged (clients without the mod can still join).
- Static check: javap of every non-client class in the jar: zero references to `net/minecraft/client`, `org/lwjgl` or `homebrewfixes/client` (the client proxy appears only as an annotation string).
- Load check on the dedicated-server classpath (0.4.0 jar + srg-classes.jar + staging Forge jar + staging libraries, no client jar): loaded HomebrewFixes, created and ran the server proxy and the init handler; `-verbose:class` shows 0 client/LWJGL classes loaded. Staging itself was not started or touched.
- The client names were checked against Forge 14.23.5.2860's own deobfuscation data and javap of the real client jar: SoundHandler.onResourceManagerReload → `SoundManager.a()` = `func_148596_a` (reloadSoundSystem: clears missing-sound list, unload + load); `field_148617_f` = loaded flag; KeyBinding `func_151468_f` = isPressed; Minecraft `func_71410_x`, `func_147118_V`, `field_71439_g`, `field_71456_v`; GuiIngame `func_146158_b`; GuiNewChat `func_146227_a`. Forge's ClientRegistry jar is compiled against obfuscated names, so the key is registered through it reflectively (FML remaps at runtime).

## Build changes
- `tools\RemapClient.java` (compile-time only): remaps the Technic client jar (read only) to SRG names with Forge's mapping → `build\compile-only\client-srg.jar`; with `lwjgl-2.9.4-nightly-20150209.jar` and `deobf-1.12.2.srg` in `build\compile-only\`. build.sh puts these on the classpath (never into the jar) and now copies resources recursively (lang file).
- Source backup before the change: `homebrew\backups\patchmod-src-before-0.4.0-20261207-2314`.

## Install state
- The test client (a friend, javaw pid 1924) and staging were both running at build time, so **nothing was swapped**. The test client's mods folder has no homebrewfixes jar at all yet (it has mixinbooter 10.7, which the mod needs). Staging still has 0.3.0.
- To try it: with the game closed, copy `build\homebrewfixes-0.4.0.jar` into `homebrew\test-client\mods`. For the server side nothing changes; staging can stay on 0.3.0 or get 0.4.0 at its next stop (back up 0.3.0 to mods-aside).

## Not tested (needs Cougar in game)
- Not run in a real client (no game launches without his OK). What to test: start the game with 0.4.0, play some sound, turn the Bluetooth headphones off mid-game → within ~2–5 s chat should say "Sound system reloaded (output device disconnected)" and sound continue on the speakers; turn them back on → "… (default output changed …)" and sound back in the headphones. If nothing happens automatically, press F8. Check `test-client\logs\latest.log` for "Sound reload:" lines.
- Unverified assumption: that OpenAL Soft 1.15.1 lists the Windows default device first. If not, the reconnect case may need F8 (the disconnect case relies on ALC_CONNECTED and does not depend on this).

# Update 2026-12-08: code review → 0.4.1
- Full review of all source; findings, fixes and checks are in `Desktop\Tekxit-update\docs\homebrewfixes\CODE-REVIEW-2026-12-08.md` (docs kept outside the pack folders).
- Fixed: F7 possible ConcurrentModificationException in single player (cleanup now dedicated-server only); config path now from --gameDir (LaunchWrapper minecraftHome); sound reload recovers when the sound loader thread died, needs 2 polls before a "silent" retry, tolerates 2 OpenAL errors; F1/F4 caches reset on server stop.
- `build\homebrewfixes-0.4.1.jar` sha256 3e52870dae9d55ba150e97f09b79939218a428d3fe9e09a0725d15ce5c119d7e. Server-classpath load test: 0 client classes loaded. Not installed anywhere (staging running; test client has no homebrewfixes jar). The 0.4.0 jar in build\ was rebuilt mid-review (different hash from the 2026-12-07 report), never installed; use 0.4.1.

# Update 2026-12-30: 0.5.8 = 0.5.7 + F18 (TD cover edge culling, client) + F19 (TD covers give light)
- Details, javap names and test: `F18-F19-thermal-covers.md` (this folder). (F17 is the Deep Dark portal fix in the separate 0.5.2-portal line; it is not in 0.5.8.)
- F19 tested on an isolated 1 GB server (TD + deps only, `homebrew\coverfix-test`): an old glowstone cover starts glowing after load, add/remove of magma/glowstone/sea lantern covers gives 3/15/15 and back to 0. PASS.
- F18 compiles and its target is checked by bytecode; it is client only and not yet seen in a client.
- Installed on staging (was 0.5.6) and the test client (was 0.4.2) only. Backup/undo: `homebrew\backups\coverfix-058-20261230`.
