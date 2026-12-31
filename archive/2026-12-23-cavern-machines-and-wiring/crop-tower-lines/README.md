# Lines for the crop tower and the grassoline plant (Dec 30 2026, plan only)

Checked against the version 7 plan files of Dec 30 06:24 UTC.

- `cells-to-change.csv`: every cell that differs from `cav7-grassoline-1-racks`, `cav7-grassoline-2-machines`, `cav7-crop-tower-2..5` and the glass floor: what the plan has now, what goes there instead, and which line it belongs to.
- `leave-open.csv`: the part of it where the plan has marble, basalt, lights or soil. Turtles should leave these open.

Why
- In the plan every duct in the two racks ends at a marble post, so no machine is connected to the next bay, the tanks or the bridge. The west rack has no power line.
- The tower's cable, ME cable and water pipe end at the foot of the tree with nothing feeding them. The three ME interfaces between the seed chests (258,45,240 / 244 / 248) have no cable.
- The arboretum's old west wall (x259) held the service wall. It is gone, so the cabinet at x259, z275 to 277 stands free and needs 24 marble panel around it.

How it runs now
- Power: one fluxduct line along the middle of each rack (x264 and x280, y47), up through the north posts at z268. The cell bank at the south gate gets its own feed from the floor.
- Items: one itemduct net along the back of the west rack. Machines only take what they can use. Put a bioblend filter on the four crucible joints.
- Biocrude: x264, y45 and y49, from the crucibles to the stills and the two tall tanks at x267.
- Grassoline: back of the stills, over the bridge, down to the dynamos and the two tall tanks at x276.
- Water: ender tank in the north post of the east rack (279,45,268), lines at x280, y45 and y49.
- Tower power: RF comes to 266,43,239. Energy Converters: RF consumer 267,43,239, bridge 268,43,239, EU producer (low voltage) 268,44,239 right under the BatBox. The LV transformer at 268,45,240 becomes plain copper cable: a redstone signal next to a transformer turns 32 EU into 128 EU, which destroys the Crop-Matrons.
- Tower ME: 12 channels start at 269,45,241, so the first 10 blocks up the tree must be dense cable. 15 channels with the seed chests.
- Tower water: ender tank 271,45,240 through the floor into the tank at 270,45,240.

Not tested in game: the recipes, the converter's voltage setting, how much EU the matrons draw.

Dec 30 06:38 UTC: the design thread put all of this into the version 7 plan files and the turtle lists. Left for Cougar when the lines go in:
- 12 deck blocks at y44 stand already and come out where a line comes up: 264,44,271; 265,44,268; 258,44,248; 267,44,293; 275,44,293 and the 7 cells of the floor 2 swap list.
- Glass stays out at 267,59,294 and 268,59,294 for the turtle lane.
- Bundled cable (264,44,271; 280,44,271; 272,44,240) can't be stored in a plan file, so those cells look open.
