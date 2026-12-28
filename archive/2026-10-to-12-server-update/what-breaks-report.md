# Tekxit 3 → Tekxit 3.14 Pi 1.1.013: what breaks

Checked 2026-10-18 against your real world (all 8 dimensions scanned, 0 read errors). Your original server folder was not touched. The new server is at `Desktop\Tekxit-update\Tekxit-3.14-Pi-server-with-world\` (Pi server + a **copy** of your world). It has **not** been started yet.

## Where you are now
- Your server is **stock Tekxit 3 v1.2** (all 115 jars match your `tekxit server dump\TKX3-Server-1.2.zip` byte for byte), plus the 3 mods you added yourself.
- Same Minecraft (1.12.2), same Forge (14.23.5.2860) and same Java 8 as Pi, so no new Java is needed. Don't use your jdk-16.

## Mods you added yourself
| Mod | In Pi? | What happens |
|---|---|---|
| Hwyla 1.8.26 | No | The block-info tooltip goes away. Nothing in the world is lost. |
| Xaero's Minimap 23.6.0 | No | Client map only. Players can add it to their own client again. |
| Xaero's World Map 1.32.0 | No | Same as the minimap. Your explored maps stay on each player's PC. |

Your two CraftTweaker scripts are the stock 1.2 ones, so there are no custom recipes to port.

## What actually breaks in your world
These mods are in your world and have **no replacement in Pi**. Their blocks turn into air and their items are deleted.

| Mod | What's in your world | Impact |
|---|---|---|
| **Extreme Reactors** (+ZeroCore) | **One built reactor** (~1.1k blocks: 336 fuel rods, casing, controller, ports, RF tap, computer port) and 584k ore blocks. 932 items in chests, including 461 casings in a crystal chest. | **High.** The reactor and its power are gone. |
| **Basic Nether Ores** | 26.3M nether ore blocks and 1,809 stored items (nether ores, copper and tin ingots) | Medium. It's only worldgen, but stored ingots and ores are lost. |
| **Growthcraft** (all modules) | 1.7M salt ore, 641 beehives, 18 grapes, 4 cellar machines (ferment barrel, fruit press), ~300 items | Low to medium |
| **Dungeon Tactics** | 258k plants and bushes, 299 loot barrels, 4,392 stored items | Medium (stored loot) |
| **ProjectRed** (all modules) | 12 placed lamps, 984 items (824 resources and 148 lamps in a diamond chest) | Low to medium |
| **YABBA** (+FTBLib) | 2 antibarrels | Their **contents are lost** too |
| **AE2Stuff** | 3 inscribers, 1 encoder | Low |
| **Reforged** | 626 stored items (weapons) | Low |
| Energy Control, Chest Transporter, Recurrent Complex, Tinkers' Addons, RSWires | Registered but little or no placed content | Low |

**Player inventories** (7 player files): one player loses 33 Growthcraft rope, 2 heart jars and 2 seeds; one loses a Dungeon Tactics bag of hoarding; one loses an iron ring in their ender chest.

## Safe: kept or swapped for a compatible version
- **Same version:** Thermal (all), CoFH, Extra Utilities 2, Industrial Foregoing, HarvestCraft, Chisel, CC: Tweaked, Forge Multipart, Hexxit Gear, Reliquary, Traverse, Redwoods, Backpacks, Baubles and others.
- **Updated or forked under the same mod ID:** AE2 → AE2 Unofficial Extended Life, Galacticraft Core + Planets → Galacticraft Legacy 4.0.7 (Planets is merged in, so your Galacticraft dimensions stay), Tinkers → Tinkers' Antique, Quark → Quark RotN, Twilight Forest 3.11 → 3.15, Iron Chest → its netherite fork, OpenBlocks → Reopened, BiblioCraft → Reshelved, Furniture → CFM Rebuilt, EnderIO 5.3, Railcraft 12.1 beta, Animania 2.0 (it drops 21 spawn-egg items), Chococraft 3, DimDoors 3.2.3, Natura Legacy, Botania.
  These forks are built as drop-in replacements, and every old block and item name was found in the new jars. That's a string match, though, not a real load test. The test boot (below) is what proves it.
- **Libraries and performance tweaks only**, nothing lost: FoamFix, VanillaFix, RandomPatches, TreeCapitator (Pi has TreeChop), Inventory Sorter (Pi has Bogo Sorter), AppleSkin (Pi has LemonSkin), JEI → HEI, and the others.

## Two things to know before switching
1. **The world converts one way.** Pi includes RoughlyEnoughIDs, which rewrites chunks to its format as they load. After that, the world only runs on Pi. Keep your original folder as the backup (it already is).
2. **The first boot will stop and ask.** Forge lists every missing block and item and waits. Typing `/fml confirm` in the console deletes them, and `/fml cancel` aborts. The Pi start script doesn't skip this, which is good.

## server.properties carried over as-is
`online-mode=false`, the Hamachi IP `<hamachi-ip>`, `level-type=DEFAULT` (correct for your existing world) and your old MOTD. Change any of these you want before going live.

## Before the real switch (in your current world)
- Pull anything valuable out of the reactor area, the crystal chest and the diamond chest, the YABBA antibarrels and Dungeon Tactics barrels. Anything from the mods above can't be saved. Swap it for things that survive, such as Thermal ingots or vanilla items.
- Tell players to dump Growthcraft and Dungeon Tactics items.

## Raw data (on your PC, in `Desktop\Tekxit-update\report\`)
`modid-compare-old-vs-pi.csv`, `old-only-mods-resolution.csv`, `world-usage.csv`, `world-top-tileentities-not-in-pi.csv`, `world-top-blocks-not-in-pi.csv`, `world-stored-items-not-in-pi.csv`, `player-items-not-in-pi.csv`, `world-registry-namespaces.csv`, plus a mod CSV for each pack.
