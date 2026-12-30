# Go-live plan: make the real pack ready to play (2026-12-09)

Checked read-only on the PC 2026-12-09 ~07:00 UTC:
- Real server `Tekxit-3.14-Pi-custom`: unchanged since 2026-10-19 (no step 2, no fix mod, no quest book). server-ip=<hamachi-ip> (Hamachi), port 25565, online-mode=false.
- Test copy `staging-server`: RUNNING since 2026-12-08 02:03 local (GC log still writing). PlayerName last saved there 2026-12-07 23:19 local.
- Fix mod: 0.4.1 built (patch-mod\build), never booted anywhere; 0.3.0 is what staging runs.

## What the PC job does after Cougar's typed OK
0. Check nobody is online on the test copy (`list`), then stop it cleanly. Never touch the real server while running.
1. Backups (dated, sha256): real server folder (whole, incl. world) -> `Desktop\Tekxit-update\backups\live-before-golive-<date>`; Technic pack `Downloads\Technic\modpacks\tekxit-314-official-1122` (mods, config, scripts, resourcepacks, options.txt; no auth files) -> `backups\technic-before-golive-<date>`.
2. Fix mod check: put homebrewfixes-0.4.1 on the test copy, boot with nobody online, compare errors with the 0.3.0 boot (expect "9 fixes applied", ERROR ~173). If anything is worse, use 0.3.0.
3. Real server, by diffing staging against live (mods, config, scripts, resourcepacks/book, start script):
   - 11 step 2 jars + step 2 settings, forge.cfg disableVersionCheck=true
   - fix mod jar + config\homebrewfixes.cfg
   - spark, ServerWindows-G1.bat (pointed at Temurin 8 in homebrew\java, 8 GB, G1); old ServerWindows.bat kept
   - quest book (only if Cougar chose it): endgame mods (Extended Crafting, Cucumber, Avaritia, Modular Machinery CE, ContentTweaker + Base, Draconic Evolution + Brandon's Core, Deep Mob Learning, Alchemistry + AlchemyLib), FTB Quests + Item Filters, ftblib autocreate_mp=true, scripts\questline-*.zs, config\modularmachinery, extendedcrafting.cfg, the book, the Advanced Solar Panels.zs edit
   - NOT: Project Bench (not play-tested), TestBot data, test world edits
   - World: DECISION (Cougar, card, 2026-12-09 07:00 UTC): keep the real server's world. Do NOT copy the test copy's world.
   - server-ip -> 127.0.0.1 until Hamachi works (never blank). Note in server.properties how to switch back to <hamachi-ip>.
4. Boot the real server once with nobody online, compare errors and boot time with staging, stop it. Answer any FML "missing" prompt only if it lists nothing but expected entries; otherwise stop and report.
5. Technic pack: same client-side jars as the server (server-only ones like spark optional), the fix mod (client part: F8 sound reload), FTB Quests etc., StarBench resource pack enabled, client-config-v3. Launcher memory and Java args: Cougar changes himself.
6. Friends' zip `Desktop\Tekxit-update\Tekxit-homebrew-friends-<date>.zip`: every jar the real server has beyond stock Pi 1.1.013 client, plus configs/scripts/resource pack, with an INSTALL.txt. Replaces the v2 add-on zip.
7. Waypoints (Cougar typed 2026-12-09 07:02 UTC: "make sure to bring over my waypoints as well"): after the Technic backup, copy the 43 waypoints from the old Tekxit 3 install's `XaeroWaypoints\Multiplayer_<hamachi-ip>` into the Pi install's XaeroWaypoints for the address he joins by (localhost / 127.0.0.1, and <hamachi-ip> for when Hamachi works). Prefer copying per address over changing differentiateByServerAddress. Never downgrade Xaero.
8. Player profile (Cougar 07:02: "make sure my player profile is correct"): live file for PlayerName = offline UUID <uuid-A> (A, Dec 2025, level 52). Card asks A (keep) vs B (2021 <uuid-B>, level 705, from tekxit server dump\OG tekxit server). Default: keep A, verify it loads at 233, 64, 323 with its inventory on the check boot (read-only NBT check, no client). If B is chosen: server stopped, back up playerdata/advancements/stats, copy B (.dat + .cosarmor) over A's names.
9. Report to `Desktop\Tekxit-update\go-live\results.md`.

## Cougar does himself
- Technic: Launcher Options > Java Settings: memory 6 GB; Java arguments: `-XX:+UseG1GC -XX:+UnlockExperimentalVMOptions -XX:G1NewSizePercent=20 -XX:G1ReservePercent=20 -XX:MaxGCPauseMillis=50 -XX:G1HeapRegionSize=16M`
- Start the real server with ServerWindows-G1.bat, then Technic > Multiplayer > Direct Connect `localhost`.
- Hamachi for friends.
