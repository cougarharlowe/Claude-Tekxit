# Cavern floors, version 6 (2026-12-23)

Design only. Nothing here is loaded or built in the world. Page: https://claude.ai/artifact/5sdF45fSFvhjWLgmMaVE6E (version 5 kept at https://claude.ai/artifact/VER8Ba7BpKjuqzvxkTGQ5f).

New since version 5: floor 1 is a full circle (y53, radius 37, centre 221, 271); an arboretum stands over the rubber farm at base level y62 with the same shape mirrored below it (y48 to y76); bio domes A and B, their circles and the round stair moved 10 blocks north. Floors 4, 5 and the sky walk are copied cell by cell from version 5.

- `plans/layers/*.pbs`: 71 plan layers with world positions in `plans/layers.csv`. `plans/assets/*.pbs`: 21 single pieces. `plans/blocks.csv`: counts.
- `for-turtles/`: basalt keep list and dig lists.
- `source/`: generator. Order: `place.py`, `carry.py`, `flights1.py`, `build.py`, `check.py`, `tours.py`, `plans.py out6`, `export.py`, `keep.py`, `stills3.py a|b|c`, `stills2.py a|c`, `pagedata.py`, `tpage.mjs`. It imports version 5's design files for floors 4 and 5.
- Checked: all files read back identical, 0 cells on placed blocks, 0 touching water, over 99% of floor walkable, arboretum reachable from floor 1. Not checked: loading in game, power, ME channels.
