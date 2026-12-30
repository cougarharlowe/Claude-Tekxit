# Cavern floors, version 5 (2026-12-23)

Design only. Nothing here is loaded or built in the world.

- `plans/layers/*.pbs`: 66 plan layers, one file each, same format as the schematic library on the PC. Absolute world positions are in `plans/layers.csv` (corner x, y, z and block count).
- `plans/assets/*.pbs`: 21 single pieces to drop anywhere (Fuller sphere, flower dome, moon gate and so on).
- `plans/blocks.csv`: every block with its count. Water is counted as buckets placed by hand.
- `source/`: the generator. Order: `place.py`, `carry.py`, `doors.py`, `build.py`, `check.py`, `plans.py out5`, `export.py`, `tours.py`, `thumbs.py`, `stills2.py`, `pagedata.py`. It reads the version 4 scripts, the world scan copies and the library copies in `../../schematic-review/`; paths at the top of each file point to a cloud folder and must be changed to run it elsewhere.
- `page/`: the review page. `pictures/`: the renders.

Layers per floor (floor 1 has no plot buildings, floor 5 has no rim): `1-plots`, `2-paths`, `3-gardens`, `4-plot buildings`, `5-rim`. Every library building, landmark, stair level and the sky walk is its own file. Layers never share a cell, so one can be redrawn and swapped alone.

Checked: read back identical (all files); 0 cells on placed blocks and 0 touching water in the Dec 23 scan; over 99% of floor cells and every library building except part of Event Horizon reachable on foot.
Not checked: loading in game, power, ME channels, machine spacing, live survey contents.

Notes: loose leaves, logs and flowers at y45 and below on floors 4 and 5 were treated as natural. About 12,000 polished basalt blocks already laid sit where this plan wants paths, gardens or buildings (floor 1: 745, 2: 2,723, 3: 7,197, 4: 1,052, 5: 338).
