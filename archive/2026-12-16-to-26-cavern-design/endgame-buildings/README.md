# Grand buildings for the endgame machines (Dec 25, 2026)

For review only. Cougar asked on Dec 25 (08:28 UTC): "ok i mean more so pf extravagent buildings as you built before, i like some of these rooms but focus on the big buildings housing them. make them grand and decorative". The rule from the rooms still holds: "dont add those into our plan yet let me review them and I can place them".

So nothing here is in the version 7 cavern plan, the turtle lists, the game's plan folder or the world. Cougar decides which buildings stay and where they go.

Review page (3D view, keep / change / skip, map to place them): https://claude.ai/artifact/UaN54ZWsLSjoebo9S6Hs5F

## The buildings

| Plan | Building | Machines | After | Width x depth x height | Blocks |
|---|---|---|---|---|---|
| gb01-star-basilica | The Star Basilica | Star Forge | Hagia Sophia | 59 x 72 x 39 | 21,645 |
| gb02-dragon-keep | The Dragon Keep | Draconic Reactor | Wat Sam Phran | 67 x 71 x 40 | 18,025 |
| gb03-crystal-palace | The Crystal Palace | Assembly Line, Cleanroom | Crystal Palace, London | 89 x 64 x 29 | 19,172 |
| gb04-fire-ziggurat | The Fire Ziggurat | Hyperalloy Foundry | Ziggurat of Ur | 65 x 72 x 39 | 20,543 |
| gb05-snowflake-palace | The Snowflake Palace | Cryogenic Mixer, Cryogenic Liquefier | Ice palaces of Saint Paul | 67 x 76 x 31 | 14,568 |
| gb06-palm-house | The Palm House | Bio-Reactor | Palm House, Kew | 81 x 63 x 27 | 10,338 |
| gb07-water-palace | The Water Palace | Electrolytic Cell | Palace of Fine Arts | 71 x 68 x 31 | 12,274 |
| gb08-engine-house | The Engine House | Chemical Power Plant | F-1 rocket engine | 67 x 51 x 34 | 16,402 |
| gb09-palace-of-winds | The Palace of Winds | Air Separation Plant | Hawa Mahal | 63 x 56 x 40 | 13,008 |
| gb10-alchemists-palace | The Alchemist's Palace | Distillation Tower, Chemical Reactor | Royal Pavilion | 69 x 56 x 38 | 15,885 |
| gb11-prism-baths | The Prism Baths | Ore Leacher, Laser Drill | Pantheon | 45 x 80 x 37 | 15,795 |
| gb12-sail-port | The Sail Port | Micro Miner Launch Station | Sydney Opera House | 77 x 73 x 32 | 16,481 |
| gb13-sun-colosseum | The Sun Colosseum | Draconic Energy Core tier 8 | Colosseum | 65 x 77 x 34 | 18,840 |
| gb14-ring-temple | The Ring Temple | Draconic Fusion | Temple of Heaven | 65 x 81 x 39 | 16,966 |
| gb15-atom-house | The Atom House | Alchemistry fission and fusion | Atomium | 61 x 76 x 39 | 11,271 |
| gb16-star-observatory | The Star Observatory | Combination Crafting, 9x9 table | Griffith Observatory | 85 x 68 x 34 | 13,272 |
| gb17-quantum-cube | The Quantum Cube | Quantum Quarry, Quantum Bridge | Grande Arche | 57 x 70 x 39 | 19,042 |

Sizes include forecourt, gardens and moats. Those may be trimmed when a building is placed.

## Files

- `plans/`: 34 Project Bench plans, two per building. `gb01-star-basilica.pbs` is the building, `gb01-star-basilica-machines.pbs` its machines with hatches and control computers.
- `endgame-building-plans.zip`: the same 34 files in one download.
- `buildings.csv`: size, height, block counts, computers, hatch sizes and the parts to place by hand, one line per building.
- `blocks.csv`: every block with its name and count, per plan.
- `source/`: the scripts and the review page (`source/web`). They need the rooms' kit (`../endgame-rooms/source`). Order: `gcheck.py module:function` (walks and lights a building), `gfits.py` (spots on floors 1 to 5), `gexport.py data|stills` (page data and pictures), `gtexts.py` (words), `bplans.py <folder>` (these plans). `shot.py module:function camera` makes a quick picture.

## Loading one

1. Put the two files of a building where the Project Bench load screen (Numpad /) looks for plans, and load them.
2. The stored position is only a placeholder: middle of the building at x 0, z 0, floor at y 64. Move the plan before building anything.
3. Both files of a building have the same box, so give them the same position and turn and they line up.
4. All front doors face south until you turn the plan.
5. The floor takes the place of the deck: y 53 on floor 1, 44 on floor 2, 35 on floor 3, 26 on floor 4, 17 on floor 5. Some gardens, pools and cables go below that (column `lowest`).

In the files, structure_void means leave the cell alone. Air means it has to stay open: the hatch under a control computer and the cuts for cables.

## Before building

- Marble: since Dec 26 Cougar wants Chisel marble dent (`chisel:marble` 11) on the edges of paths and Chisel marble panel (`chisel:marble1` 2) for other white blocks. The plans here still say Quark's polished marble; change it when writing the building version.
- The plans name real polished basalt and sea lanterns so that the ghost shows the right look. The real basalt is used up, so the building version needs the painted cobble and painted glowstone from the cavern plan. Write that version, at the real position, once a spot is picked.
- Gold, copper, draconium and other costly blocks are decoration. Cobble painted to match should do (not tried yet).
- By hand, because they must face the right way: see `place_by_hand` in `buildings.csv` (core stabilizers, reactor stabilizers and injector, fusion injectors, fission and fusion controllers, quarry actuators, laser drills, quantum ring).
- The bigger Modular Machinery hatches can only be crafted after the server and the game have been restarted once (`mm-hatches.zs`).
- Draconic reactor (gb02): with the server's settings a failure blows up 50 to 350 blocks. Better far from the cavern and the base.

## Checked

- Every plan file was read back and matches the design cell for cell.
- Every Modular Machinery machine in the plan files matches the shape file of the server test.
- In every building: way from the front to every controller and service wall, headroom, light 8 or more on every floor, stair, terrace and roof cell, and no loose parts apart from the small sun over the star forge (gb01) and the ore drifting under the quarry (gb17).
- Fit against version 7, column by column, all four turns (forecourts and gardens left out): gb09 fits on floors 2 to 5 (7 spots on floor 2 and 21 on floor 5 touch no building). gb07 has 5 spots on floor 4. All others only fit on floor 5 and take the place of smaller buildings there. gb03 (89 wide) has only two places there, around x 60 z 288 and x 386 z 270, with the ledge outside its walls cut back a little.

- How many can stand at the same time (`gpack.py`, 3 blocks between them, random tries, so a better answer may exist): 10 on floor 5 if everything that hangs over that floor stays and only the smaller buildings on the ground go, plus gb09 on floor 2 and gb07 on floor 4, so 12 of the 17. It is 14 if Event Horizon, Aurora, Nautilus and Signal Crown may be cut into as well. Those 10 together: gb01 (324, 146, turn 0), gb03 (386, 266, 1), gb04 (64, 300, 2), gb05 (215, 108, 2), gb06 (369, 348, 1), gb10 (284, 419, 3), gb11 (117, 400, 3), gb15 (365, 187, 3), gb16 (227, 440, 2), gb17 (332, 394, 0).

## Not checked

- No building has been loaded in a world.
- Which way the quantum ring lies, and data values 0 and 1 of the reactor parts.
- Bench and lantern direction, and whether the fire bowls come lit.

## Reading Cougar's picks

The page stores them in its database, collection `buildings`, one document per building (`gb01` to `gb17`): `v` keep, change or skip; `n` note; `p` = floor `f`, middle of the building `x` `z` in world coordinates, `t` quarter turns clockwise (0 door south, 1 west, 2 north, 3 east); `u` time.
