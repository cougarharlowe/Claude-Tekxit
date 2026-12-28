# Custom Tekxit 3.14 Pi server: test boot results (2026-10-18)

**Server:** `Desktop\Tekxit-update\Tekxit-3.14-Pi-custom\` holds stock Pi 1.1.013 (137 jars) plus 29 jars from your old server, 166 in total. Its world has been converted.
**Backups:** `Desktop\Tekxit-update\world-pristine-copy\` (unconverted and never booted). Your original `Claude Tekxit` folder is untouched. Forge also made an automatic `world-20261018-014828.zip` before converting.

## Mods added back on top of Pi
Extreme Reactors + ZeroCore, Just Enough Reactors, Basic Nether Ores, Growthcraft, Dungeon Tactics, ProjectRed (5 jars) + MrTJPCore, YABBA + FTBLib, AE2Stuff + bdlib, Reforged, Energy Control, Chest Transporter, Recurrent Complex + IvToolkit, Tinkers' Addons, RSWires + QuackLib + MCMultiPart, iChunUtil, and your own Hwyla, Xaero's Minimap and Xaero's World Map. None of them had to be dropped. Their old configs were copied over only where Pi had no config of its own.

## Boot
It started on the first try with no crash, finished loading in 134 s, ran for about 2 minutes, then saved and stopped cleanly. The leftover log noise comes from stock Pi itself or from old IC2 recipe-book entries, and is harmless.

## Removed at the "missing" prompt (18 entries, no blocks)
7 BuildCraft gears (BuildCraft 8 moved them), 5 Natura kamas, the Railcraft stone carver, the Traverse crag_cliffs biome, a CreativeCore sit entity, 2 EnderIO capacitor keys and 4 furniture sounds. Railcraft also renamed its iron and steel tank gauges to railcraft:glass.

## What survived (compared before and after against the original world)
- Every re-added mod kept everything: the **reactor is complete**, plus 26.3M nether ores, Growthcraft, all 299 Dungeon Tactics barrels, 12/12 ProjectRed lamps, 4/4 AE2Stuff machines, 2/2 YABBA antibarrels and all their stored items.
- Iron chests lost 0 and AE2 drives lost 0. The DimDoors dimensions, Twilight Forest, Deep Dark, Nether and End all match block for block.
- **The only loss:** 165 Railcraft steel-tank gauge blocks became Railcraft glass. All tank fluids are still there (lava, oil and fuels), with only a 19 mB buffer gone. **The tanks may need re-forming in game.**
- So far only the chunks loaded during the test have converted. The rest convert the first time they load, through the same code path.

## Still to decide: duplicate nether ores in new chunks
Basic Nether Ores and Pi's Netherending Ores both generate nether ores. Ores that already exist stay either way. To stop doubling up, turn off generation in one of them (`config\BasicNetherOres\` or `config\cofh\world\nether_*netherendingores*.json`).

## Players
Every player needs the Pi 1.1.013 client **plus the 29 jars** in `Desktop\Tekxit-update\client-addons\`. See the README there. Without them, players can't join. Technic can delete extra jars when the pack updates.

## Still as before
In server.properties, `online-mode=false`, the Hamachi IP `<hamachi-ip>` and the old MOTD are unchanged.

## Go-live prep (2026-10-19)
- **Backup** of the converted world, made before go-live: `Desktop\Tekxit-update\backups\world-converted-20261018-2126\` (2,811 files, verified).
- **Nether ores:** Netherending Ores is the only NEO generator here, configured through CoFH World JSONs. The 9 ores that duplicate Basic Nether Ores were renamed to `*.json.disabled`: coal, iron, gold, copper, tin, lapis, redstone, diamond and emerald. The 8 ores BNO doesn't have are still on: platinum, uranium, zinc, aluminum, certus quartz, nickel, silver and lead. NEO has no End ores in this build. The config backups are in `backups\config-before-golive\`. (An earlier attempt set BNO's spawn chances to 0 and blanked server-ip. Both edits were reverted from backup before anything ran with them, and the world was untouched.)
- **Client add-ons:** the Pi 1.1.013 client already ships Hwyla, Xaero's Minimap and Xaero's World Map, so they were removed from the add-ons, which are now **26 jars**. On the server, those three were replaced with the Pi client's exact versions (Hwyla 1.8.26-b42, Xaero's Minimap 25.3.13, World Map 1.40.16, plus XaeroLib 1.1.0), which brings the server to 167 jars. Shareable zip: `Desktop\Tekxit-update\Tekxit-3.14-Pi-custom-client-addons.zip` (28 MB).
- **Your Technic** (data in `Downloads\Technic`): Tekxit 3.14 Pi is installed but at **1.0.980**, not 1.1.013. Tekxit 3 1.3 is installed too.
- **Verification boot:** no missing-block prompt; it finished starting in 30 s and stopped cleanly.
- **Hamachi:** the service and app are running, but the Hamachi network adapter is missing or turned off, so the PC has no 25.x address.
- **Live:** the server is running in a console window titled "Tekxit 3.14 Pi server", **bound to 127.0.0.1 (this PC only)**. server.properties is already set back to <hamachi-ip>, which takes effect on the next restart.

## Security and bug-fix updates (applied to the live server 2026-10-19)
Tested on a separate staging copy of the server, booted from the converted-world backup so it repeats exactly what the live server will do. The only missing entries were Chest Transporter's 2 lists, as expected, and there were no errors from the updated mods or CraftTweaker.
| Mod | Old → new | Why | SHA1 |
|---|---|---|---|
| BDLib | 1.14.3.12 → 1.14.4.1 | BleedingPipe remote code execution | 6cb8cb1edc2897cf30f5071b04c29a2482d2b109 |
| Recurrent Complex | 1.4.8.2 → 1.4.8.7 | players could make themselves op | 9b7eee3f3a71cb20a27490860812cd3ababc4258 |
| Energy Control | 0.1.8 → 0.1.16 | crash fixes | eb79aa5c416d4041076dd485816f65dfcf94daca |
| Reforged | 0.7.5 → 0.7.9 | reloading and damage fixes in multiplayer | aa995db59bb7e5e110f4ae51d91555596a18e4c9 |
| Chest Transporter | removed | YABBA barrel dupe, spawner crash (no stored chests were lost) | |
Config changes: Placebo "Fast Shapeless Recipes" set to false, and the ProjectRed Teleposer recipe removed (`scripts\claude-fixes.zs`).

**To apply:** type `stop` in the server window, then run `Desktop\Tekxit-update\staged-fixes\apply-fixes.bat` (it backs up first and refuses to run while the server is on). Start the server with ServerWindows.bat, and type `/fml confirm` at both prompts **only if** each list shows nothing but `chesttransporter` entries.
**Friends' zip:** `Desktop\Tekxit-update\Tekxit-3.14-Pi-custom-client-addons-v2.zip` (25 jars). The old v1 zip is out of date.

## Technic launcher (2026-10-19)
- **Crash:** Technic updated itself on 2026-10-11 to build 1170, which crashes on Java 8u202 (`NoSuchFieldError TCP_KEEPIDLE`). Fix: the `Launch Technic (fixed Java)` desktop shortcut starts it on Java 8u431. System Java is unchanged.
- **Downloads blocked (fixed 2026-10-19):** Avast Web Shield's HTTPS scanning re-signed connections, and Java rejected its certificate ("PKIX path building failed"). Cougar turned Web Shield off; the launcher then ran with 0 PKIX/SSL errors. If Web Shield is turned back on, Technic downloads break again unless `C:\Program Files\Java\jre1.8.0_431\bin\javaw.exe` is excepted.
- Active launcher data: `Downloads\Technic`. Tekxit 3.14 Pi is a non-Solder pack with one published version, 1.1.013; installed is 1.0.980, so pressing Play updates it.
- **Client backup before the update:** `Desktop\Tekxit-update\backups\technic-client-before-1.1.013-20261019-0000\` (saves incl. both worlds and two 2024 FML zips, Xaero maps and waypoints, config, options.txt, servers.dat; 6.7 GB, file counts and bytes verified). The first copy attempt landed inside `Desktop\Claude Tekxit` by mistake (new items only, nothing overwritten); those copies were moved into the backup folder and the old folder is back to its original 27 items.
- **Add-ons installer:** `Desktop\Tekxit-update\install-client-addons.bat` copies the v2 jars into the pack's mods folder. It refuses unless the pack is on 1.1.013, backs up mods first, and never overwrites a jar with a different version (reports mod-id clashes instead).

## Client update (2026-10-19)
- Tekxit 3.14 Pi in Technic is now on **1.1.013** (163 jars, matching the official client zip by SHA1). Saves, Xaero maps and waypoints, options.txt and servers.dat came through unchanged.
- The 25 v2 add-on jars were installed with `install-client-addons.bat` (0 clashes), so the client has 188 jars and matches the server. The mods folder was backed up first to `backups\technic-client-mods-before-addons-20261019-000626\`.
- **Memory:** the launcher was set to 14 GB, which doesn't fit alongside the 10 GB server on a 32 GB PC. Recommended: 6 GB (at most 8 GB while the server runs), set in Launcher Options > Java Settings. Minecraft runs on Technic's 64-bit Java 1.8.0_51.
- Join with Direct Connect to `localhost` until Hamachi's adapter is back.
- The old single-player `world` was played on Pi 1.0.980, which shipped Energy Control 0.3.2 and Growthcraft 4.2.2.1; the add-ons use 0.1.16 and 4.2.0 to match the server, so those mods' blocks may not survive in that save. It's in the client backup.

## Fixes applied to the live server (2026-10-19, 00:15 local)
- Cougar stopped the server (clean save). `apply-fixes.bat` ran with exit 0; its backup is `backups\pre-fixes-20261019-000955\` (mods, scripts, configs, server.properties).
- Restarted with `ServerWindows.bat`. Both FML prompts listed only Chest Transporter (`chesttransporter:chests`, then its 8 chest items) and Cougar confirmed them. Forge's automatic backup: `Tekxit-3.14-Pi-custom\world-20261019-001332.zip` (2.0 GB). Started in 223 s with no errors from bdlib, AE2 Stuff, Recurrent Complex, Reforged, Energy Control or CraftTweaker.
- Running bound to **127.0.0.1:25565** because Hamachi's adapter is still missing. server.properties is back to `server-ip=<hamachi-ip>`, so **the next restart fails to bind until Hamachi holds that address**.
- Server and client now carry the same mod set (Pi 1.1.013 plus the 25 v2 jars).
- Undo: stop the server and copy back from `backups\pre-fixes-20261019-000955\`.
