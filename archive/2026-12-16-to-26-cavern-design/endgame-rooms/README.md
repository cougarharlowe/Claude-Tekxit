# Rooms for the endgame machines (Dec 25, 2026)

For review only. Cougar asked on Dec 25 (05:04 UTC): "Can you make cool rooms for the endgame multiblocks as well, dont add those into our plan yet let me review them and I can place them. follow our design plan but add some flare based on the machine."

So nothing here is in the version 7 cavern plan, the turtle lists, the game's plan folder or the world. Cougar decides which rooms stay and where they go.

Review page (3D view, keep / change / skip, map to place them): https://claude.ai/artifact/FWXd2jGHR9NYj2rbkAFEQu

## Files

- `plans/`: 44 Project Bench plans, two per room. `er01-star-forge.pbs` is the room, `er01-star-forge-machine.pbs` is the machine with its hatches and the room computer.
- `endgame-room-plans.zip`: the same 44 files in one download.
- `rooms.csv`: size, height, block counts, hatch sizes and the parts to place by hand, one line per room.
- `blocks.csv`: every block with its name and count, per plan.
- `multiblock-facts.md`: the placement rules read from the mod files.
- `source/`: the scripts and the review page. Order: `check.py` (walks every room), `roomplans.py <folder>` (these plans), `mapdata.py`, `fits.py k n`, `texts.py` (the page's data), `export.py` (3D rooms), `final.py` (pictures).

## Loading one

1. Put the two files of a room where the Project Bench load screen (Numpad /) looks for plans, and load them.
2. The stored position is only a placeholder: middle of the room at x 0, z 0, floor at y 64. Move the plan before building anything.
3. Both files of a room have the same box, so give them the same position and turn and they line up.
4. All doors face south until you turn the plan.
5. The room's floor takes the place of the deck: y 53 on floor 1, 44 on floor 2, 35 on floor 3, 26 on floor 4, 17 on floor 5.

In the files, structure_void means leave the cell alone. Air means it has to stay open: the hatch under the room computer and the cuts for cables.

## Before building

- Marble: since Dec 26 Cougar wants Chisel marble dent (`chisel:marble` 11) on the edges of paths and Chisel marble panel (`chisel:marble1` 2) for other white blocks. The plans here still say Quark's polished marble; change it when writing the building version.
- The plans name real polished basalt and sea lanterns so that the ghost shows the right look. The real basalt is used up, so the building version needs the painted cobble and painted glowstone from the cavern plan. Write that version, at the real position, once a spot is picked.
- Gold, copper, draconium and other costly blocks in floors and walls are decoration. Cobble painted to match should do (not tried yet).
- By hand, because they must face the right way: core stabilizers (er15), reactor stabilizers and injector (er16), fusion injectors (er17), fission and fusion controllers (er18), quarry actuators (er20), laser drills (er21), quantum ring (er22). Conveyor belts (er02) too: lay them in the direction the parts travel.
- The bigger Modular Machinery hatches can only be crafted after the server and the game have been restarted once (`mm-hatches.zs`).
- Air Separation Plant and Distillation Tower: all fluid output hatches the same size.
- Draconic reactor (er16): with the server's settings a failure blows up 50 to 350 blocks. Not recommended in the cavern.

## Checked

- Every plan file was read back and matches the design cell for cell.
- Every Modular Machinery machine in the plan files matches the shape file of the server test, turned the way it stands in the room.
- In every room: door to controller walkable, room to stand at the computer, hatches free, light 8 or more on every floor cell, nothing hanging or falling without support.
- Fit against version 7, column by column, all four turns: every room has spots that touch no building. The rooms up to 27 by 27 and 8 high fit on floors 2 to 5 (er13 also on floor 1), er12, er19 and er20 on floors 3 to 5, er01, er15 and er16 on floors 3 to 5, er21 and er22 on every floor.

## Not checked

- No room has been loaded in a world.
- Which way the quantum ring lies, and data values 0 and 1 of the reactor parts.
- Park bench direction, hanging lanterns (er11), and whether the fire bowls (er16, er17) come lit.
- The light of the star blocks was counted as 0, so those rooms may be brighter than planned.

## Reading Cougar's picks

The page stores them in its database, collection `rooms`, one document per room (`er01` to `er22`): `v` keep, change or skip; `n` note; `p` = floor `f`, middle of the room `x` `z` in world coordinates, `t` quarter turns clockwise (0 door south, 1 west, 2 north, 3 east); `u` time.
