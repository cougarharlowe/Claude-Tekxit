# Tekxit server project: handover for a later model

Last updated: 2026-11-17 (UTC); go-live note added 2026-12-09. Written for an AI model (or a person) picking this work up with no memory of it. Read sections 1 to 4 before touching anything. Everything here was true when written; verify paths, versions and state on the PC before relying on them, because the owner plays and changes things between sessions.

Companion files:
- `HANDOVER-PC.md` on the owner's PC at `Desktop\Tekxit-update\HANDOVER-PC.md`: the operations runbook (exact commands, folder map, build steps). Its text is reproduced in section 14.
- Reports listed in section 13.


> **UPDATE 2026-12-09 (go-live).** The real server and the owner's Technic game now run the tested setup. Live server `Tekxit-3.14-Pi-custom` has: the 11 step 2 updates and settings, fix mod homebrewfixes 0.4.1 (booted on staging first, same as 0.3.0), forge.cfg disableVersionCheck, `ServerWindows-G1.bat`, the FTB Quests "Tekxit Factory" book with the endgame mods (Extended Crafting, Avaritia, Modular Machinery CE, ContentTweaker, Draconic Evolution, Deep Mob Learning, Alchemistry) and the StarBench resource pack, and Jeffrey Oh with all 7 abilities (MM_Regen/MM_Ender on, his typed OK). The world is the real server's own (owner chose it over the test copy's world). His character stays A (Dec 2025; card answer). server-ip stays <hamachi-ip> (Hamachi); check boot ready in 15 s, no new errors; both servers stopped afterwards. Technic pack matches the server, plus 43 waypoints copied for <hamachi-ip>, localhost and 127.0.0.1. A desktop "Play Tekxit" shortcut starts the live server, waits for Done, then opens Technic (offers play-alone on 127.0.0.1 if Hamachi is off). Friends' zip: `Desktop\Tekxit-update\Tekxit-homebrew-friends-20261208.zip` (replaces the v2 zip). Backups: `backups\live-before-golive-20261208-2304`, `backups\technic-before-golive-20261208-2304`. Report: `Desktop\Tekxit-update\go-live\results.md`; plan: `go-live\go-live-plan.md`. Open: Hamachi adapter shows "Not Present" (owner repairs it himself); owner to pin Technic build 1.1.013, set memory 6 GB + G1 args. Project Bench is NOT in the real pack. Sections 6 and 11 below predate this.

---

## 1. What this project is

Cougar (the owner) runs a modded Minecraft server for himself and a few friends. The world dates from January 2021 and was built on **Tekxit 3 v1.2** (Minecraft 1.12.2, Forge 14.23.5.2860, Java 8, about 118 mods).

Work done so far, in order:
1. **Migration** of the world to **Tekxit 3.14 Pi 1.1.013** (still 1.12.2 Forge, 163 mods, many replaced by community forks) plus the old mods Pi dropped, so the world keeps its content. Done and booted 2026-10-18/19.
2. **Security and bug fixes** for the re-added old mods (2026-10-19).
3. **"Homebrew" leaner pack**: find and fix lag and memory build-up, mod by mod, "even if it means rewriting mods", without endangering the world. Steps 1 and 2 (read-only checks, 11 mod updates and settings) are done on a test copy; step 4 (our own fix mod) is at version 0.3.0 on the test copy.
4. **Side asks**: lost waypoints and character after "moving", which saved character is his, a named mob that died (Jeffrey Oh), whether the migration lost items (section 9), start-up log errors (section 10).

Nothing from step 3 onward has been moved to the real server or to the owner's game yet. That is the main pending decision.

## 2. People, names, communication

- **Cougar**: owner, the only person giving instructions. Local time is US Pacific (UTC-8 in winter, UTC-7 in summer; PC log timestamps are local). Writes short, fast messages with typos; wants results, not process. Often away for hours; his PC sleeps when idle.
- His player name is **PlayerName** (exact capitals matter, see section 6.4).
- Friends' player names seen in the world (2021): left out of this public copy.
- Write to him in plain language: lead with what you need from him or with the answer, give coordinates and numbers, say what was checked versus inferred. Questions must be answerable in one word or one short typed line.
- He has corrected or been affected by these mistakes, so avoid repeating them: claiming "matched the backup" before the comparison was complete; test automation that teleported and kicked him while he was playing (twice, 2026-11-16).

## 3. Where things run

- **The owner's Windows PC** (32 GB RAM) holds everything: the original server, the new server, the test copy, the game client, all backups. All real work happens there through a local agent session ("the PC session").
- **Cloud/chat side** (where this document was written) cannot reach the Tekxit, CurseForge, Modrinth, Forge or Mojang download sites and has no mod jars. It can read raw.githubusercontent.com and Maven Central. So builds, tests, world analysis and downloads all run on the PC.
- **Git repository** `cougarharlowe/Claude-Tekxit`: empty as of 2026-11-17. The fix mod's source has not been pushed; pushing needs the owner's OK.
- **Hamachi**: friends used to connect over Hamachi (server-ip <hamachi-ip>). The Hamachi network adapter on the PC is missing or disabled, so the real server cannot bind to that address and friends cannot join until the owner fixes Hamachi himself.

Key folders (full map in section 14):

| Folder (under `C:\Users\Cougar\`) | What it is | May it change? |
|---|---|---|
| `Desktop\Claude Tekxit` | Original Tekxit 3 v1.2 server and world. The ultimate backup. | **Never** modify or run |
| `Desktop\NewTekxit`, `Desktop\tekxit server dump` (incl. `OG tekxit server`, the 2021 world) | Older copies | **Never** modify or run |
| `Desktop\Tekxit-update\world-pristine-copy` | Unconverted copy of the world taken at migration | **Never** modify or run |
| `Desktop\Tekxit-update\Tekxit-3.14-Pi-custom` | **The real ("live") server**: Pi 1.1.013 + old mods, converted world. Currently OFF. | Only with the owner's typed words naming the change; back up first; never while running |
| `Desktop\Tekxit-update\staging-server` | **Test copy** of the live server (127.0.0.1:25566). All experiments happen here. | Yes, with a backup before each edit |
| `Desktop\Tekxit-update\homebrew` | Tools, Java (Temurin 8 unpacked, not installed), downloads, fix mod source, analysis, test client, backups | Yes |
| `Desktop\Tekxit-update\backups` | Backups (world, configs, Technic) | Add only |
| `Downloads\Technic` | The owner's active Technic launcher data and game install | Read-only unless he OKs a specific change; never touch account/auth files |

## 4. Hard rules (do not break these)

Each rule exists for a reason; the reason is given so you can judge edge cases.

1. **Never modify or run anything in the original folders** (`Desktop\Claude Tekxit`, `NewTekxit`, `tekxit server dump`, `world-pristine-copy`). They are the only way back. Pi converts chunks one way (RoughlyEnoughIDs), so a converted world never opens in Tekxit 3 again.
2. **Back up before every edit**, and say where the backup is.
3. **Never blank `server-ip`** in server.properties. The server runs `online-mode=false` (no account check), so binding to all interfaces could expose an unauthenticated server. Use 127.0.0.1 for local runs.
4. **Do not install software.** Java for testing is an unpacked Temurin 8 zip in `homebrew\java`. Do not change system Java, PATH or file associations: the old server relies on plain `java` being 8u202.
5. **Do not log in to, install or reconfigure Hamachi.** Do not touch antivirus settings or Java trust stores.
6. **Do not touch Technic account or auth files** (`users.json`, `oauth\`, `*ReAuth*.cfg`); never copy access tokens; backups exclude them.
7. **The live server folder and the owner's Technic install change only with the owner's own typed words** in the thread naming the change (for example "yes, edit my real world for Jeffrey"). A tap on a decision card is his decision, but the PC session's safety system refuses writes to the live folder on a tap alone. Never start, stop or kill the live server yourself, and never edit its folder while it runs.
8. **Downloads on the PC need the owner's typed OK** in the thread each time (he has typed e.g. "yes download them"). Verify hashes; keep sources listed.
9. **While any person is online on a server**: read-only only. No teleport, gamemode, time, kick, stop or restart; no chat-visible commands. Check `list` and the log before any restart. The silent read-only queries are in section 14.
10. **Never open a game client, bot or any visible window on his PC** without him agreeing first. The automated test player is called `TestBot`; he once joined under that name and once ended up inside a bot window.
11. **Nothing may endanger the world.** Work on copies. Any rewrite must keep original block and item names. No mod swap or removal without his OK (it can delete blocks or items).
12. **Ask before pushing, merging or opening pull requests.** No model identifiers in anything pushed to a repository.
13. **Privacy**: his email address and account details never go into files, logs, commits or requests to outside services. Profiler output (spark) stays local; do not upload it.
14. **Report honestly.** Say what was measured, what was inferred, what was not checked. If a claim turns out wrong, correct it visibly.

## 5. History and decisions (UTC dates)

- **2026-10-18** Owner chose Tekxit 3.14 Pi 1.1.013 as target (Tekxit 4 is 1.19.2 Fabric and cannot carry modded content). Then: "keep the custom mods and try to bring the world to current state", so the server is Pi plus the old mods Pi dropped (Extreme Reactors + ZeroCore, Just Enough Reactors, Basic Nether Ores, Growthcraft, Dungeon Tactics, ProjectRed, YABBA + FTBLib, AE2 Stuff + BDLib, Reforged, Energy Control, Recurrent Complex + IvToolkit, Tinkers' Addons, RSWires + QuackLib + MCMultiPart, iChunUtil; Hwyla and Xaero's maps come from Pi's client). First boot converted the world cleanly. Removed at Forge's "missing" prompt: 18 registry entries, no blocks (7 BuildCraft gears, 5 Natura kamas, Railcraft stone carver, a Traverse biome, a CreativeCore entity, 2 EnderIO capacitor keys, 4 furniture sounds). **Only known loss at the time: 165 Railcraft steel tank gauge blocks became Railcraft glass** (fluids kept; tanks may need re-forming).
- **2026-10-19** Go-live prep: Netherending Ores that duplicate Basic Nether Ores turned off (8 unique ores still generate). Security fixes applied to live: BDLib 1.14.3.12 -> 1.14.4.1 (BleedingPipe remote code execution), Recurrent Complex 1.4.8.2 -> 1.4.8.7 (players could op themselves), Reforged 0.7.9, Energy Control 0.1.16, Placebo fast shapeless recipes off, Universal Tweaks steam reactor fix, CraftTweaker script removing the ProjectRed Teleposer recipe. **Chest Transporter removed** (owner's choice: barrel dupe, spawner crash). Live server ran 07:15 to 07:17 and was stopped by the owner; it has been OFF since. Technic launcher fixed (shortcut "Launch Technic (fixed Java)" runs it on Java 8u431; Avast Web Shield's HTTPS scanning breaks Java downloads). Owner's client updated to Pi 1.1.013 plus the 25 add-on jars ("v2" zip).
- **2026-10-19 to 10-21** Homebrew plan. Owner chose "Fixes + measure" on the test copy. Temurin 8 and Spark downloaded (typed OK), `ServerWindows-G1.bat` (8 GB, G1, GC logging) added to staging, config fixes applied on staging. Full Technic backup made (25.4 GB).
- **2026-10-21** Mod-by-mod plan delivered. Step 1 (read-only checks) and step 2 (11 updates + settings on staging, typed OK "yes download the next segment") done. Updates: IC2 Classic 1.5.15, Fluidlogged API 3.3.3, StellarCore 1.6.4, VintageFix 0.7.2, Botania r1.10-377, Tinkers' Antique 2.13.0.209, BTFixes 1.2.3, Quark RotN r1.6-192, IF Patcher 2.5.0, Had Enough Items 4.36.1, Bogo Sorter 1.6.4. Left out because they broke: BiblioCraft 2.5.0 (crash with a Universal Tweaks sound fix), OpenBlocks 1.8.4 (NPE in its mixin config), Furniture 6.10.0 (no official download).
- **2026-10-22** Test suite passed on staging (jar scan, 2 h soak, offline test client). BuildCraft deep dive delivered.
- **2026-10-28** Owner reported losing waypoints and character on relog "after moving". Answered 2026-11-16 (section 6.4, 6.5).
- **2026-11-16** Owner: "read through the mods code and try to fix any issues with lag or memory leak issues". Fix mod written and tested on staging (0.1.0 to 0.2.2). Owner played the test copy as himself for 10 minutes. Named mob Jeffrey Oh restored on staging; owner chose "Restore abilities" for the real world, but the write needs his typed line (rule 7).
- **2026-11-17** Fix mod 0.3.0 (Fluidlogged fix). Owner asked for the loss audit, log review and this handover.
- **2026-12-02** Questline book: plan doc "Tekxit factory questline plan" (https://claude.ai/artifact/FZ5VAm6W5VaUCEPp2ApfYh). Owner OK'd (typed) adding six endgame mods and FTB Quests to the TEST COPY only: Extended Crafting 1.5.6 + Cucumber 1.1.3, Avaritia 3.3.0.37, Modular Machinery CE 2.3.2, ContentTweaker 4.10.0 + Base 3.14.0, Draconic Evolution 2.3.28.354 + Brandon's Core 2.4.20.162, Deep Mob Learning 2.6.0, FTB Quests 1202.9.0.15, Item Filters 1.0.4.2 (staging + homebrew\test-client). Staging ftblib.cfg autocreate_mp=true. Boot clean, 20 TPS, heap +52 MB. Item/oredict dump in homebrew\questline\registry. Report homebrew\questline\endgame-mods-results.md. Final quest "The Factory Must Grow", subtitle "Craft the Tekxit Star". Owner: handle test-copy work without pausing; no extra world backups.
- **2026-12-07** Owner asked for the remaining chapters, optional quests for every side mod, and an intertwined endgame. Design in the plan doc section "How the endgame ties together": 7 supply lines, 5 ContentTweaker components, 4 Modular Machinery megastructures (Star Forge last), gates G17-G24, chapters 8 Endgame Tech, 9 Integration, 10 Megafactory, 11 Ascension, plus 8 optional side chapters. The full build spec was sent to the PC session, held until the PC is back online. Results: homebrew\questline\endgame-build-results.md.
- **2026-12-08** Endgame built on the TEST COPY at the owner's typed "turn on the test copy right now and run it all and check for bugs". 387 quests in 22 chapters (Ch 8-11, Beyond the Star, side chapters A-I, 4 loot crates). The EC 9x9 table is renamed "Star Bench" (StarBench resource pack). Alchemistry 1.12.2-42 + AlchemyLib 1.0.12 added after a typed download OK. Chemistry plants and gases added, plus all eight Nomifactory extras (owner tapped "Add all eight"). Final boot 14.6 s, 0 CraftTweaker errors, 5 bugs fixed (worst: the quest book froze the server at load). Staging was left RUNNING for the owner to play; not play-tested yet. The friends' zip list is in homebrew\questline\endgame-build-results.md. Real server and Technic are unchanged.

## 6. Current state (2026-11-17)

### 6.1 Live server (`Tekxit-3.14-Pi-custom`)
- OFF since 2026-10-19 07:17 UTC, saved cleanly. Pi 1.1.013 + old mods + the security fixes. Does **not** have the step 2 updates, the homebrew settings, the fix mod, or the Infernal Mobs change.
- `server.properties`: `server-ip=<hamachi-ip>` (Hamachi), `online-mode=false`. It cannot start until Hamachi holds that address; a local start needs 127.0.0.1 and the owner's OK.
- Start script `ServerWindows.bat` (reserves 10 GB). Its start-up log has about 310 advancement errors that stock Pi also shows; harmless.

### 6.2 Test copy (`staging-server`)
- Stopped. Start with `ServerWindows-G1.bat` (Temurin 8 from `homebrew\java`, 8 GB, G1), binds 127.0.0.1:25566.
- Has: step 2 updates and settings, `homebrewfixes-0.3.0.jar`, Infernal Mobs `MM_Regen` and `MM_Ender` enabled, Jeffrey Oh restored with seven abilities, test-related world edits.
- Its world is a copy of the live converted world; progress made there does not carry over.

### 6.3 Owner's game
- Technic data in `Downloads\Technic`; pack `modpacks\tekxit-314-official-1122` at Pi 1.1.013 plus the 25 v2 add-on jars (188 jars). Memory setting was 18 GB when last seen; 6 GB is recommended (8 GB at most while the server runs), because a huge heap on Java 8 grows before it is collected and looks like a leak.
- To play the test copy he runs `Desktop\Tekxit-update\homebrew\Play-Tekxit-test.bat` and types **PlayerName**. That uses a separate offline test client in `homebrew\test-client`, not Technic.
- A prepared, not applied, client config set: `homebrew\client-config-v3` (+ `DIFFERENCES.txt`).
- Friends need Pi 1.1.013 plus `Desktop\Tekxit-update\Tekxit-3.14-Pi-custom-client-addons-v2.zip` (25 jars). The older v1 zip is unsafe and must not be used.

### 6.4 Characters (offline mode)
The server is `online-mode=false`, so a character file is found by the **offline UUID of the exact, case-sensitive player name**, not by account or IP address.
- **A** = `<uuid-A>.dat`: offline UUID of "PlayerName". In the live world, saved 2025-12-27, level 52, at 233, 64, 323 (his base). This is what loads today.
- **B** = `<uuid-B>.dat`: his 2021 Microsoft-account UUID. Only in `Desktop\tekxit server dump\OG tekxit server`, saved 2021-01-28, level 705.
- An open decision card asks which should load (Keep A recommended / Restore B / Neither). Unanswered. Restoring B means: server stopped, back up `world\playerdata`, `advancements`, `stats`, copy B (and its `.cosarmor`) over A's file names.
- Friends' files in the world are 2021 online UUIDs and will not load in offline mode. Fix when he confirms their current names: copy each file to the offline UUID of the exact name.
- `30fecbe1...` is TestBot (staging only).

### 6.5 Waypoints
Xaero's Minimap files waypoints per server address. The old Tekxit 3 install has 43 waypoints under `XaeroWaypoints\Multiplayer_<hamachi-ip>`; the Pi install has none because he now joins by `localhost`. Offered: copy the folder across and set `differentiateByServerAddress` to false. Needs his typed "yes copy my waypoints".

### 6.6 Jeffrey Oh (named mob)
- A named Infernal Mobs zombie at about 293.7, 63, 367.3 in the overworld (region `r.0.0.mca`, chunk 18,22). No helmet. 2021 abilities: `LifeSteal Regen Vengeance 1UP Blastoff Ender Bulwark`.
- Pi's `config\infernalmobs.cfg` ships `MM_Regen` and `MM_Ender` disabled, which strips those two from existing mobs on load. Without Regen he burns in daylight (Regen heals 2 health/s, sunlight burns about 1/s; from the mod's bytecode). He died on the test copy on 2026-11-16; he is alive with five abilities in the live world.
- Test copy: both abilities enabled in the config, his 2021 ability string written back, confirmed loaded at full health while burning. He only appears when a player is close enough to load his chunk.
- Live world: owner chose "Restore abilities" (2026-11-16 15:10 UTC). Backup made at `Desktop\Tekxit-update\backups\live-before-jeffrey-20261116-0737`. The edit (two config lines, plus his ability string in chunk 18,22) waits for the typed line "yes, edit my real world for Jeffrey". Ender only teleports him when something attacks him (toward the attacker, 15 s cooldown).
- Other named mobs: wolf "jg diff" (-876, 63, 307), a Twilight Forest penguin (-824, 129, 1200).

### 6.7 Other world facts
- Four finished 63x63 BuildCraft quarries (the owner's own) at about 3937, 5359 held 100 chunks loaded through 8 tickets; a fifth quarry at 711, 63, -198 is 46% dug (his, built about 2021-01-27).
- Main refinery at about 240-280, 300-340 is kept loaded by four Railcraft world spikes. About 8 spikes exist in total, one in the Nether.
- Dimensions: overworld, Nether, End, Twilight Forest (7), Galacticraft (-28..-31), DimDoors (684-688), Deep Dark and others; 14 load at boot.

## 7. The fix mod ("Tekxit Homebrew Fixes", modid `homebrewfixes`)

Server-side only (`acceptableRemoteVersions="*"`), so players install nothing. Source and build on the PC at `Desktop\Tekxit-update\homebrew\patch-mod\` (`REPORT.md` there is the detailed record). Current jar: `build\homebrewfixes-0.3.0.jar`, installed only in staging.

Design:
- Mixins loaded through MixinBooter 10.7 (`ILateMixinLoader`), one mixin config per target mod, `"required": false`, `remap=false`, no refmap; SRG names checked with `javap`.
- Each fix activates only for the exact mod version it was tested against, and has its own switch in `config\homebrewfixes.cfg`.
- Built without downloads: `javac` (Temurin 8) against classes dumped by LaunchWrapper (`-Dlegacy.debugClassLoading=true -Dlegacy.debugClassLoadingSave=true`). Gradle was avoided because Avast breaks Java HTTPS and downloads need approval.

| Fix | Target | Root cause | What the fix does | Switch |
|---|---|---|---|---|
| F1 | Animania 2.0.3.28 `AddonHandler.onWorldLoad` | Rebuilds all 1,851 advancements on every dimension load (14 times per boot) | Skips the rebuild when the advancement count is unchanged since Animania's last run | `animania.advancementsOncePerStart` |
| F2 | BuildCraft 8.0.0 `ChunkLoaderManager.rebindTickets` | Clears tickets of all dimensions and looks up the tile before recording the ticket, so every quarry ends up with two tickets | Per-dimension clear, record before lookup, release duplicates | `buildcraft.rebindTicketsFix` |
| F3 | BuildCraft `TileQuarry` | Finished quarries keep their chunks loaded forever; world listener leaks on chunk unload | Release chunks after 60 s idle and re-claim on work; remove listener on unload | `buildcraft.quarryIdleRelease`, `buildcraft.quarryIdleTicks`, `buildcraft.quarryChunkUnloadCleanup` |
| F4 | Ruins 17.2 `RuinsMod.getWorldHandle` | Creates handlers for dimensions Ruins is not allowed in | Returns null for disallowed dimensions | `ruins.skipDisallowedDimensions` |
| F5 | NetherEx 2.2.5 `PigtificateVillageManager.onWorldTick` | Per-tick map-storage file lookup in every world | Skips when no village data exists | `netherex.skipEmptyVillageDataLookups` |
| F6 | Hyxcate (Nyx) 1.2.4 `NyxEvents.onChunkLoad` | Sends a packet to clients on every chunk load | Skips when no cached meteor is in the chunk | `hyxcate.skipChunkLoadPacketWithoutMeteor` |
| F7 | Simply Jetpacks 2.2.20.0 `SyncHandler` | Key-state maps keep dead or logged-out players | Drops them | `simplyjetpacks.dropDeadPlayerKeyStates` |
| F8 | Fluidlogged API 3.3.3 `PluginEntity$Hooks.doBlockCollisions` | Builds a new `ChunkCache` for every moving entity on every move | Same lookups read from the world directly | `fluidlogged.collisionWithoutChunkCache` |

Measured on staging:
- Nobody online: start-up 31 s stock vs about 14 s with the mod; idle tick 4.8 -> 3.5 ms; loaded chunks 158 -> 56; BuildCraft tickets 8 -> 0; log exception lines 943 -> 215; live heap about 965 MB, flat.
- Owner online at his base for 10 minutes (0.2.1): 20 TPS, 9 to 11 ms per tick, heap flat. Too short to say anything about multi-hour sessions or several players.
- F8 with nobody online: Fluidlogged 0.78% -> 0.23% of server time. At his base it was 4.3% before the fix; not yet re-measured with him on.

Not yet verified with a player (ask him to do these on the test copy): walking through cobweb, soul sand, water, lava, pressure plates and waterlogged blocks with F8 on; whether stock BuildCraft also flips the finished quarries' saved `order`/`inversion` values on load (source says yes; needs a player near 3937, 145, 5359 on a boot without the mod).

## 8. Findings worth keeping (so they are not re-investigated)

- **"Memory building up" was mostly settings**, not leaks: Technic at 14 to 18 GB on Java 8, server at fixed 10 GB with the default collector, both on one 32 GB PC. Server on 8 GB G1 idles at about 1 GB live heap.
- Chocolate Quest Repoured's large structure data is a fixed cache (108 MB, cut to 31 MB by setting its cache size to 32), not a leak.
- BuildCraft: no 1.12.2 fork is worth switching to (BC Remastered removes machines the world uses; Community Edition is 1.19+). Pipes and engines cost about 1 to 2% of server time at the base; not worth patching. `updateFactor` in BC 8.0.0's config has no effect.
- Checked and dismissed: MC-128547, Twilight Forest data growth, fake-player advancements growth, Infernal Mobs cleanup cost, BuildCraft `markChunkDirty`, BlahajASM string pool, DimDoors loading all its dimensions at start (they unload after about 15 s).
- Known, not patched: Universal Tweaks crafting cache is unbounded (option: UT "Crafting Cache" = false). Universal Tweaks "Disable Advancements" does not actually disable them.
- Fluidlogged API `downloadModConfigs=KEEP_UPDATED` downloads per-mod config files from its author's GitHub at every start. `IGNORE_UPDATES` stops that with gameplay unchanged; `DISABLED` changes which blocks can be fluidlogged. Not yet raised with the owner.
- Botania r1.10-377 does not load the recipe `botania:manamirrorring`.
- Licences: several mods are all-rights-reserved (IC2 Classic, Extra Utilities 2, Xaero's, CoFH, Railcraft, CQR, Infernal Mobs, Ruins and others), so they get patches through our own mod or official updates only; never redistribute modified jars. BuildCraft is MPL-2.0.
- Keep MixinBooter at 10.7. Keep Energy Control on 0.1.x (0.3.x breaks existing cards). Never downgrade Xaero's maps.

## 9. Did the migration lose anything? (audit of 2026-11-17)

Asked by the owner because "my chests feel a little empty". **Answer: no. The migration did not empty anything.** Read-only comparison; full result on the PC in `homebrew\analysis\world-loss-audit-20261117.md`, per-container CSV `homebrew\analysis\audit-old-vs-live.csv`.

Which save was converted:
- `world-pristine-copy` is byte-identical to `Desktop\Claude Tekxit\world`; `NewTekxit\world` is the same save. `LastPlayed` 2025-12-27 09:13. No newer save of the world exists on the PC.

Before (pristine) versus after (live converted world):
- Containers (tile entities holding items, all dimensions, nested stacks followed): 7,580 compared; 7,564 unchanged, 14 changed, 1 emptied, 1 newly filled. The changed ones are machine activity during the October test boots (mass fabricator, a compacting recycler that emptied, 8 block placers, 2 chests filling with tree-farm output).
- Item totals 786,579 -> 800,129 (the tree farm ran during test boots).
- **True losses:** 13 BuildCraft stone gears (12 in the diamond chest at 217, 64, 331; 1 at 275, 63, 356), 1 HarvestCraft pot, and 59 Railcraft steel tank gauge items in the diamond chest at 217, 64, 333 that became `railcraft:glass` (same slots, a rename by Railcraft). The 165 placed gauges also became glass; tank fluids are intact (lava -38 mB, one valve's buffer). This is Railcraft 12.1's own design, not damage: in its source (`RailcraftBlocks.java`, branch `mc-1.12.2`) `tank_iron_gauge` and `tank_steel_gauge` are registered as `GlassReplacer`, a block that swaps itself for Strengthened Glass, which now serves as the tank window. Steel and iron tank walls and valves are unchanged. Tanks are built or repaired with Strengthened Glass where a gauge used to go. Tank contents in the save: 907,383 mB oil, 2,304,000 light fuel, 2,130,561 dense fuel, 3,456,000 gaseous fuel, 4,000,000 lava. Not yet watched in game.
- Player A's `.dat` and `.cosarmor` byte-identical. Ender Storage 135 stacks / 1,193 items identical. AE2: 3 drives/chests with identical cell data. `world\data` 316 -> 317 files, none missing.
- Blocks: 36 base chunks compared position by position through each world's own FML block table: 1,288,329 same, 1,911 different (trees, fluid flow, gauges). No ID corruption, despite 887 "did not get ID it asked for" warnings at conversion.
- Tile entities world-wide 112,134 -> 111,975 (-165 gauges, 2 renamed, +5 flower pots, +1 sky-stone chest). Entities 223,340 -> 223,352. All 8 named or tamed mobs still present.
- Forge's conversion log (2026-10-18 01:47 local): missing items were Natura kamas, BuildCraft gears, the Railcraft stone carver, an Ender IO capacitor key, furniture sounds. No "Skipping", "Invalid tile" or "wrong location" lines. Registry names gone from level.dat: 38 items (Chest Transporter 8, BuildCraft gears 5, Natura 7, OpenBlocks scaffolding, Railcraft 17), 223 blocks (209 Galacticraft grating variants, 14 Railcraft bricks), 1 entity.

Why the chests may feel emptier (items in containers within about 200 blocks of the base, per save found on the PC):

| Save | Items around the base |
|---|---|
| 2021 (OG world) | 163k to 196k |
| May 2024 backup | 218,117 (fullest) |
| 28 May 2024 | about 180k |
| June 2024 | about 169k |
| July 2024 | about 166k |
| Dec 2025 (the save that was converted) | 171,041 |
| Live converted world | 184,580 |

The drop happened between May 2024 and December 2025, in play on Tekxit 3, before the move: jasper 18.8k -> 0, cobblestone -10.5k, Chisel stones -20k, diamonds 1,403 -> 511, gold ingots 1,370 -> 341, flint, iron ore.

Side finding, dropped items: 113,857 item stacks (210,775 items) are saved in 26,631 overworld chunks, about 4 per chunk. They are scattered exploring leftovers (leaf-decay saplings, mineshaft rails and torches, abandoned dungeon and camp sites, BuildCraft fluid shards at an oil spring near 1064, 6056), not a machine spilling. None is set to never despawn; they wait because items only age while their chunk is loaded, and they despawn within 5 minutes once a player loads the chunk. Growth during the October test boots: +3 stacks. Only 62 stacks lie inside the chunks loaded at the base. Verdict: leave them; a cleanup would gain tens of MB of save size and no measurable lag. Nothing deleted.

## 10. Start-up log review (2026-11-17)

Full result on the PC: `homebrew\analysis\log-review-20261117.md`. Verdict: **no harmful errors** on the test copy or the live server's last run: no chunk or tile entity load errors, no corruption, no fix-mod errors (9 fixes applied).

Test copy with fix mod 0.3.0: 171 ERROR, 477 WARN, 215 exception lines; about 2 min 20 s from launch, "Done" after 15 s of world loading.

| # | Group | Test copy / live (2026-10-19) | Verdict |
|---|---|---|---|
| 1 | Advancements referring to recipes that no longer exist (IC2, Simply Jetpacks with Mekanism/IE) | about 52 vs 832 | Harmless; already cut about 94% on the test copy by the step 2 updates and fix F1 |
| 2 | Recipes naming missing items (Future MC disabled items, `ic2:cable`, blue ice, EU producer, MJ dynamo, Botania mana mirror ring) | 36 / 35 | Harmless |
| 3 | BuildCraft facade "Invalid property" | 11 / 11 | Harmless |
| 4 | Jar signature mismatch notices (Thermal, RedstoneFlux, AE2 UEL, Ender Storage, Carry On, Backpacks, IF Patcher) | 11 / 11 | Harmless |
| 5 | Class not found for optional integrations | 34 / 34 | Harmless |
| 6 | Ender IO `checkModLists` NoSuchMethod | 11 / 11 | Harmless |
| 7 | Client-only particle mixin failing on the server | 5 / 5 | Harmless |
| 8 | Universal Tweaks Alfheim chunk-ban mixin vs Botania | 1 / 1 | Low risk; do **not** toggle that UT option (its own comment says turning it off erases portal data); also in stock Pi |
| 9 | Universal Tweaks BiblioCraft print-press mixin | 1 / 1 | Harmless |
| 10 | HTTPS certificate failures from mods' own web fetches (CraftTweaker, Botania, Quark, iChunUtil) | 6 to 11 / 0 | Harmless; caused by Avast HTTPS scanning |
| 11 | Forge update checks, 28 web requests per start | 28 / 28 | Fixed on the test copy (B1) |
| 12-16 | Kotlin multi-release class read, a weapon mod annotation, Structurize folder, Sledgehammer/Quark too-early mixin, 2 "Can't keep up" during load and shutdown | few | Harmless |

Fix B1 (test copy only): `config\forge.cfg` `disableVersionCheck` false -> true (backup `homebrew\backups\staging-config-before-logfix-20261116-2324`). Update checks 28 -> 0, WARN 477 -> 441; ERROR and exception counts unchanged.

Proposed, not done: the same forge.cfg line on the live server; Fluidlogged `downloadModConfigs` -> `IGNORE_UPDATES`; Technic memory 18 GB -> 6 to 8 GB (in `%APPDATA%\.technic\settings.json`, set through the launcher's Java settings).

Game side (read-only): the test client loads in about 2 min with 184 ERROR / 566 WARN, mostly missing-model and texture noise plus the same recipe groups; no crash. Crash reports in his Technic Pi install date from July 2024 (VanillaFix conflicting with LoliASM, and a NetherEx config error in single player). They are history: that pack's mods folder has no VanillaFix since the 2026-10-19 update (191 jars). Its `logs\latest.log` is also dated July 2024, which is odd if he played through Technic in October; not investigated (he plays the test copy through `Play-Tekxit-test.bat`, which uses its own client).

Incident during this review: one test-copy start hung at "Starting Minecraft server" with Netty blocked opening its loopback socket (a known Windows hang when antivirus or firewall interferes with local connections); the port never opened and nobody could have joined. It was killed and the next start worked. Thread dump: `homebrew\patch-mod\runs\logfix1-threads.txt`. If it recurs, suspect Avast's real-time or web shield; antivirus settings are the owner's call.

## 11. Open items

Waiting on the owner (use these exact lines so the PC's safety system accepts them):
- "yes, edit my real world for Jeffrey": restore Jeffrey's abilities on the live world.
- "yes, add the fix mod to my real server".
- "start test": bring up the test copy so he can play and the remaining checks can be measured.
- "yes copy my waypoints".
- Which character loads as PlayerName (card: Keep A / Restore B / Neither).
- Friends' current player names, to re-key their character files.
- Moving the step 2 updates and settings to the live server and his game (card from 2026-10-21, answered "Not yet" once).
- Technic memory to 6 GB; Hamachi adapter; sending friends the v2 zip.

Not yet asked:
- Pushing the fix mod source and this handover to the repository.
- Fluidlogged `downloadModConfigs` setting; Universal Tweaks crafting cache.
- Applying `client-config-v3` to his game.

Technical follow-ups:
- Long play session measurement (hours, ideally with friends) for memory build-up.
- F8 in-game checks and base measurement; quarry inversion check on stock.
- Later plan steps: remaining patch candidates from the mod-by-mod plan, rebuilds or swaps, a single "homebrew" zip for friends.

## 12. How to work on this project

- **Approvals**: reversible work on the test copy (builds, config edits with backup, boots) can proceed under his standing asks. Anything on the live server, his Technic install, downloads, mod swaps or removals, and repository pushes needs his explicit OK; live writes and downloads need typed words (rule 7, 8).
- **Testing protocol**: change on staging -> boot with nobody online -> compare error counts, tick time, heap -> only then offer it for the live server. Keep older jars and backups so every step can be undone.
- **Measuring**: `forge tps`, spark profiler (output stays local), heap histograms after a forced GC, the G1 GC log. Compare like with like (same loaded chunks, similar entity counts).
- **Chunks and entities only exist while loaded.** A mob or machine "missing" from a console search may just be in an unloaded chunk. Player proximity (view distance 8) or a chunk loader is needed.
- **The PC session** stops when the owner's plan usage limit is hit or the PC sleeps, and resumes later; long jobs should write results to files as they go.
- **Pitfalls met**: PowerShell variable names are case-insensitive (use distinct names and absolute paths); Avast Web Shield breaks Java HTTPS; a "nobody online" script raced the `list` reply; reading a region file while the server runs can show stale data; a chunk with no entities that was never modified is not re-saved, so an unchanged timestamp proves nothing.
- **Wording for the owner**: "test copy" for staging, "real server" for live, "fix mod" for homebrewfixes. He does not need tool names or process detail.

## 13. Index of documents

In the project's shared files (`/mnt/project-files/tekxit-update/`):
- `HANDOVER.md`: this file.
- `what-breaks-report.md`: what plain Pi would have broken (why the old mods were added back).
- `custom-server-results.md`: migration boot results, go-live prep, fixes, Technic launcher notes.
- `old-mods-vs-pi-known-issues.md`: known problems of the re-added mods and player tips.
- `homebrew-pack-plan.md`: first homebrew plan, mod-by-mod table.
- `homebrew\README.md`, `homebrew\memory-by-mod-top40.csv`: heap by mod.

Online documents (owner's account):
- "Homebrew Tekxit: mod-by-mod rebuild plan": https://claude.ai/artifact/CYdyzrX1nvcSQ6CDcMsszH
- "BuildCraft on Tekxit: forks, rebuilds and lag fixes": https://claude.ai/artifact/3Ed5weiXc64d5ynMSpbYft

On the PC (under `Desktop\Tekxit-update\`):
- `HANDOVER-PC.md`: operations runbook.
- `homebrew\patch-mod\REPORT.md`: fix mod record (every version, tests, review answers).
- `homebrew\results.md`: first homebrew test boot.
- `homebrew\analysis\`: `step1-checks-20261021.md`, `mod-inventory.csv`, `memory-by-mod.csv`, `buildcraft-census-20261022.md`, `relog-loss-20261028.md`, `world-loss-audit-20261117.md`, `log-review-20261117.md`.
- `homebrew\tests\20261021\REPORT.md`: jar scan, soak test, test client.
- `homebrew\downloads\step2\SOURCES.txt`: where each updated jar came from, with hashes.
- `report\`: CSVs from the original "what breaks" scan.
- `backups\`: see section 14.

## 14. PC operations runbook

Copy of `Desktop\Tekxit-update\HANDOVER-PC.md` as written on the PC on 2026-11-17. If the two differ, the PC copy is newer. Paths are under `C:\Users\Cougar\` unless absolute.

### 14.1 Folder map
| Folder | What it is | May change? |
|---|---|---|
| `Desktop\Claude Tekxit` | Original Tekxit 3 server; world last saved 2025-12-27 | No: never edit or run |
| `Desktop\NewTekxit` | Identical copy of the original | No |
| `Desktop\tekxit server dump` | Older servers and backups: 2021 "OG" server (character <uuid-B>, level 705), 2024 backups (5_20_24 to 7_1_24), zips | No (read-only) |
| `Downloads\OG tekxit server` | Another copy of the 2021 server | No |
| `Desktop\Tekxit-update\world-pristine-copy` | Byte-identical copy of the original world; the "before" reference | No (read-only) |
| `Desktop\Tekxit-update\Tekxit-3.14-Pi-custom` | Live server (Pi 1.1.013 + custom mods; converted 2026-10-18; server-ip <hamachi-ip>; online-mode=false) | Only with the owner's typed words naming the change; never start it yourself; never blank server-ip |
| `Desktop\Tekxit-update\staging-server` | Test copy (127.0.0.1:25566); the only place changes and tests happen | Yes, backup first; read-only while anyone is online |
| `Desktop\Tekxit-update\homebrew` | Tooling, analysis, backups, fix mod | Yes |
| `homebrew\java\jdk8u504-b01` | Portable Temurin JDK 8 (java, javac, javap, jar, jcmd, jstat); nothing installed | Don't change |
| `homebrew\patch-mod` | Fix mod: src, build.sh, build\*.jar, tools\, runs\, REPORT.md, README.md | Yes |
| `homebrew\analysis` | Reports and raw data | Yes |
| `homebrew\backups` | Staging backups | Add only |
| `homebrew\test-client` | Offline test game client used by Play-Tekxit-test.bat | Yes |
| `Desktop\Tekxit-update\backups` | Large backups (world-converted-20261018-2126, live-before-jeffrey-20261116-0737, technic-*) | Add only |
| `Downloads\Technic` | Owner's real Technic install (`tekxit-314-official-1122` = Pi client, updated to Pi 1.1.013 + add-ons on 2026-10-19, 191 jars, no VanillaFix; its 2024-07-02 crash reports are history. `tekxit-3-official-1122` = Tekxit 3) | No: read-only; never touch auth or settings files |
| `%APPDATA%\.technic` | Launcher settings (memory currently 18 GB) | No |

### 14.2 Hard rules (PC side)
1. Never edit, run or move the originals (Claude Tekxit, NewTekxit, tekxit server dump, world-pristine-copy, OG folders).
2. Live folder and Technic only with the owner's typed words naming the specific change; relayed OKs are not enough. The PC's safety classifier blocks live writes otherwise; if it refuses, stop and ask him, never work around it.
3. Back up before every edit (dated folder plus hashes); verify after.
4. Never blank server-ip.
5. No installs, no system Java or PATH changes, no Hamachi, power or antivirus changes.
6. Never open, copy or print `users.json`, `oauth\*`, `*ReAuth*.cfg` or launcher account and token files.
7. Downloads only with the owner's typed OK.
8. Never move, teleport, kick, change gamemode or time for, or restart while a person is online. While anyone is on staging: read-only only (logs, `list`, `forge tps`, spark, silent `entitydata ... {}`).
9. Never start a game client or bot window without his agreement (TestBot opens a real window on his screen).
10. Report truthfully; keep logs and profiles on the PC.

### 14.3 Running the test copy
- JVM arguments: line 4 of `staging-server\ServerWindows-G1.bat` (Temurin 8u504, `-Xms8G -Xmx8G`, G1, AlwaysPreTouch, DisableExplicitGC, GC log `logs\gc-*.log`).
- Start with the console runner: `bash Desktop/Tekxit-update/homebrew/patch-mod/tools/serve.sh <label>` (keeps running; console log in `patch-mod\runs\<label>-console.log`).
- Send a console command: append a line to `patch-mod\tools\cmd-staging.txt` (read once a second, logged as `>>> cmd`; the file is emptied when the runner starts).
- Who is online: append `list` and wait for the new reply line before acting (replies arrive asynchronously).
- Stop: `stop` only when `list` shows 0; wait for `<<< exit code`.
- Silent read-only queries: `list`; `forge tps`; `time query daytime`; `testforblock X Y Z <block>` ("outside of the world" means the chunk is not loaded); `entitydata @e[type=zombie,x=..,y=..,z=..,r=16,c=1] {}` prints an entity's data unchanged (use position selectors, not names with spaces). Avoid `execute ... say` while anyone is on; it shows in their chat.
- Scripts in `patch-mod\tools`: `measure.sh <label>` (boot, 2 min, tps, heap histogram, 3-min spark, stop; `SOAK_MIN=20` adds a soak); `bootcount.sh <label>` (boot, nobody-online check, stop, error counts); `reload-test.sh` and `noplayer-profile.sh` (no-player tests); `visit-test.sh` and `player-test.sh` (use TestBot, so need his agreement); `quiet-watch.sh` (read-only watch while he plays).
- Chunks and their entities load only near a player or a chunk loader.

### 14.4 Test client and TestBot
- `homebrew\Play-Tekxit-test.bat` (+ `.ps1`): memory check (needs 17 GB free if the server is off), starts staging if needed, asks for a name, launches the offline test client (`homebrew\test-client`) against 127.0.0.1:25566. He types PlayerName. The name prompt defaults to the last name used, which is how he once joined as TestBot.
- `patch-mod\tools\start-bot.ps1`: same client as "TestBot" (UUID 30fecbe1...), no prompts, visible window. Only with his agreement.

### 14.5 Fix mod
- Recommended jar: `patch-mod\build\homebrewfixes-0.3.0.jar` (in staging mods). Older jars 0.1.0, 0.2.0, 0.2.1 (bad F1 companion), 0.2.2 in `build\` and `mods-aside\`.
- Switches in `config\homebrewfixes.cfg`; each mod's mixins load only with the exact tested version. Fixes F1 to F8 as in section 7.
- Build (no Gradle, no downloads):
  1. SRG classes: `bash patch-mod/tools/dump-classes.sh` (one staging boot with `-Dlegacy.debugClassLoading=true -Dlegacy.debugClassLoadingSave=true`; packs `CLASSLOADER_TEMP` into `build\srg-classes.jar`, then deletes it). Already done.
  2. `bash patch-mod/build.sh`: javac target 1.8, `-proc:none`, classpath srg-classes.jar + staging mods + Forge jar + libraries, produces `build\homebrewfixes-<VERSION>.jar` (VERSION from `HomebrewFixes.java`).
- Adding a fix: confirm the bug with `javap -c -p`; write the mixin in `src\main\java\homebrewfixes\mixin\<mod>\` with `remap=false` and SRG names checked with javap against srg-classes.jar; add a mixin json (`"required": false`, plugin `homebrewfixes.HBMixinPlugin`, no refmap); gate it in `HBLateLoader.GATES` (modid + exact version); add the switch to `HBMixinPlugin.KEYS` and `HBConfig.DEFAULTS`; bump VERSION, build, keep old jars.
- Pitfalls: vanilla classes cannot be late-mixed ("loaded too early"); nested classes are written as `BlockPos$PooledMutableBlockPos` (srg-classes.jar has no InnerClasses attributes); `@Shadow` of package-private types does not compile.

### 14.6 Measuring
- `spark profiler start --timeout 180 --thread * --save-to-file` writes `staging-server\config\spark\data\*.sparkprofile`; decode with `python -I patch-mod/tools/spark.py <file> "Server thread" [method]`.
- Heap: `jcmd <pid> GC.class_histogram` (forces a full GC; `GC.run` does nothing because of DisableExplicitGC). GC log: `staging-server\logs\gc-*.log`.
- Python: `C:\ProgramData\anaconda3\python.exe -I`.

### 14.7 NBT tools (`patch-mod\tools`, read-only unless stated)
`forced.py` (chunk tickets, plus the NBT reader), `inv.py` (player inventories), `named.py` (named and tamed entities), `entsnbt.py` (entity to a /summon line), `containers.py` + `diffcontainers.py` (containers and before/after diff), `census.py` (tile entity and entity census), `blockcmp.py` (block compare through each world's FML IDs), `grounditems.py` (dropped items), `saves.py` (save census), `tilecmp.py` (tile entity data compare).
Write tools (staging only unless he OKs live): `restore_entity.py` (copy an entity into a chunk; dry run without `--write`) and `set_infernal.py` (change one entity's InfernalMobsMod string). Both append the chunk at the end of the region file and update the header; server stopped, back up first.

### 14.8 Backup and restore
Copy into `homebrew\backups\<what>-YYYYMMDD-HHMM\` (staging) or `Desktop\Tekxit-update\backups\...` (live) with sha256sum, re-hash after. Restore = copy back with the server stopped. Restore points: `staging-before-patchmod-20261116-0211`, `staging-before-jeffrey-20261116-0711`, `staging-config-before-logfix-20261116-2324`, `live-before-jeffrey-20261116-0737`, `world-converted-20261018-2126`, Forge zips `world-20261018-014828.zip` and `world-20261019-001332.zip` in `Tekxit-3.14-Pi-custom`.

### 14.9 Reports on the PC
`homebrew\results.md` (history), `homebrew\tests\20261021\REPORT.md`, `homebrew\analysis\buildcraft-census-20261022.md`, `relog-loss-20261028.md`, `step1-checks-20261021.md`, `patch-mod\REPORT.md` (F1 to F8, measurements, Jeffrey, player session), `world-loss-audit-20261117.md` + `audit-old-vs-live.csv`, `log-review-20261117.md`, `world-saves-census.txt`.

### 14.10 Staging versus live (2026-11-17)
Live: Pi 1.1.013 + custom mods + the 2026-10-19 fixes, no fix mod, Infernal Mobs Regen/Ender off, Jeffrey with 5 abilities. Staging differs by: the 11 step 2 jars and 19 settings; spark and `ServerWindows-G1.bat`; homebrewfixes 0.3.0; Infernal Mobs Regen/Ender on; Jeffrey with 7 abilities; `forge.cfg` `disableVersionCheck=true`; world changes from the 2026-11-16 test sessions (quarry tickets released, time changed).

### 14.11 Pitfalls met
- PowerShell variable names are case-insensitive (`$d` is `$D`); use distinct names and absolute paths.
- `sed -i` turns CRLF into LF (harmless; compare with `diff --strip-trailing-cr`).
- Importing a tool without a main guard runs it: `forced.py` and `containers.py` use the main guard; the other tools are scripts only, don't import them.
- Avast HTTPS scanning breaks Java TLS (PKIX) and once broke the Technic launcher. A staging boot once hung in Netty's loopback pipe (`sun.nio.ch.PipeImpl`); kill it and restart.
- The PC sleeps; the usage limit stops long runs. Stopping a background task may not kill its child bash or java: check processes and kill your own stale scripts (one once kicked a player).
- The safety classifier refuses live writes without the owner's typed words; that is intended.
- Entities and chunks load only near a player; "not found" may mean "not loaded" (check with `testforblock`).
- Never launch the client while he might be using the PC.
