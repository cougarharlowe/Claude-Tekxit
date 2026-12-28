# Known problems: your re-added Tekxit 3 mods on Tekxit 3.14 Pi 1.1.013

Researched 2026-10-19 from bug trackers, changelogs and mod source code. Each finding was then checked by a second reviewer who tried to disprove it. The server already boots cleanly, so this list covers problems that show up **during play**. Search coverage ran thin toward the end, so treat this as the documented issues, not proof that nothing else exists.

## Fix before friends join (security)
| Mod | Problem | Fix |
|---|---|---|
| **BDLib 1.14.3.12** (needed by AE2 Stuff) | **Remote code execution ("BleedingPipe", 2023).** Any connected client can run code on the server, and a hostile server can do the same to clients. The BDLib author says old builds must not run on servers. | Update to **BDLib 1.14.4.1** on the server and every client. |
| **Recurrent Complex 1.4.8.2** | **Regular players can make themselves admin (op).** It can also write files outside its folder. | Update to **Recurrent Complex 1.4.8.7** (Aug 2026, "Important security update", compatible with old saves). |

## Chest Transporter: recommend dropping it (Pi replaced it with Carry On)
- **Repeatable dupe:** picking up any YABBA barrel or antibarrel gives you the full barrel and also drops a spare empty one. It's open on these exact versions and was never fixed.
- **Client crash:** picking up a mob spawner on the server crashes the player's game (a bug in its interaction with MineColonies).
- **Stuck debuffs:** slowness and mining fatigue can stay on after you put the chest down.
- Before removing it, make sure nobody is carrying a chest in a transporter, because that chest is deleted along with the mod.

## Safe bug-fix updates (same mod ID, no world changes)
- **Reforged 0.7.5 → 0.7.9:** in 0.7.5, muskets and crossbows get stuck reloading in multiplayer, Infinity doesn't work, crossbow bolts do no damage and blowgun darts are infinite. Item names are unchanged.
- **Energy Control 0.1.8 → 0.1.16** (the last 0.1.x): fixes crashes with kits on unknown blocks and on BuildCraft pipes, and alarm crashes. **Don't** go to 0.3.x, because it breaks existing cards.
- Optional: **Extreme Reactors 0.4.5.68 + ZeroCore 0.1.2.9**, which fixes power taps not updating. Not urgent.

## Config fixes
- **Placebo "Fast Shapeless Recipes" = false:** with it on, the ProjectRed Project Bench can crash and wipe its contents.
- **ProjectRed Teleposer:** it crashes a dedicated server as soon as an item sits on it while powered. None are placed in your world. Remove its recipe with CraftTweaker.
- **Universal Tweaks "Mitigate Steam Reactor Crash" = true:** stops a server crash in Extreme Reactors steam reactors. Your reactor looks passive (RF tap), but keep it on anyway.
- **Basic Nether Ores:** leave "Register Copper and Tin Items" = true. Turning it off deletes BNO copper and tin already in the world.

## Things to check in the world
- **Recurrent Complex `reccomplex-structuredata.dat`** grows forever and has crashed Tekxit 3 servers with out-of-memory errors. Check its size.
- **YABBA antibarrels** have no size limit. A very full one can crash clients when opened. Check your 2 antibarrels.
- **Growthcraft grape vines** can crash the server on random tick in later Growthcraft versions. 4.2.0 isn't confirmed either way, and you have 18 grape blocks, so test it.

## Tell players
- **AE2 Stuff:** wireless connectors can lose their link after restarts (re-link or replace them). Use quantum bridges or P2P for important links. Keep AE2 Stuff machines in the same chunk as the security terminal, or off secured networks, because they can pop off as items on chunk load. The Advanced Inscriber can get stuck holding its presses, especially with acceleration cards. Link power cost rises with distance squared (100 blocks ≈ 10,000 AE/t).
- **Dungeon Tactics:** Fade Leaf flowers can teleport away horses (dismount first). The Master Hammer's smash destroys items lying on the ground. DT ore clusters can't be melted in the Tinkers smeltery.
- **ProjectRed:** big routed pipe networks drop FPS. The Auto Crafting Bench doesn't wear down crafting tools such as IC2 cutters.
- **Growthcraft:** empty bottles into OpenBlocks tanks one at a time, because a whole stack loses fluid.
- **Reforged** (until updated): iron and gold battleaxe recipes clash with Thermal hammers.

## Already handled
Hwyla and Xaero's: Pi's client already includes them, so the server now uses Pi's exact versions and they're out of the add-ons. Clients must **never downgrade** Xaero's, because newer versions change the map data format.
