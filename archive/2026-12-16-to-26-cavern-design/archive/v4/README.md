# Cavern floor pads, stairs and biospheres (design, Dec 16 2026)

Design only. Nothing here is built. The plans are meant to go into Project Bench switched OFF.

## Plans (plans/*.json), version 4 (Dec 17 2026): 37 plans

Every floor is 4-5 layer plans that stack without sharing a block. Load or change one layer without touching the others.

| Plan | What |
|---|---|
| cavern-fN-1-pads | Floor N basalt pads: mostly 27x27 squares on one 30-block grid lined up on the hole 225,259; seeded mix of big (2x1, 2x2), small (split in 2 or 4), diagonal and octagon-pod plots |
| cavern-fN-2-paths | Floor N paths (marble/glass/marble), courtyards at ~1/3 of crossroads (square, diamond, garden), pod glass centres |
| cavern-fN-3-plaza | Floor N plaza round the hole (rose window r 16-24; floor 1 square terrace) |
| cavern-fN-4-features | Floor N rim wall, garden planters, spine arches, balconies (no spires) |
| cavern-fN-5-buildings | Floors 3-5: factory shells on plots (sawtooth hall, diamond hall, Shukhov lattice tower, glass-curtain block) |
| cavern-floating | Hexagon floating platforms + every skybridge (platform-to-rim, platform-to-platform, building deck-to-rim) |
| cavern-stairs-f2-to-f1 ... cavern-stairs-f5-to-f4 | Flights for each level (2/3/6/9) |
| cavern-bio-* | The biospheres, round stair, circles and skywalks (unchanged from v2) |

Floors: N=1 y 53, 2 y 44, 3 y 35, 4 y 26, 5 y 17. Floor layers give way where a dome, stair or skywalk owns the cell.

Regenerate one layer only: `ONLY="cavern-f4-2-*" python3 design.py out` (comma-separated fnmatch patterns; other plan files are left as they are). Pad lists: padlists/floor-N.json.

Format: `cells: [x, y, z, paletteIndex, facing?]`. A cell that is not listed means keep what is there.
`palette[i]` gives `block` and `meta`. `facing` (north/south/east/west) is the direction you walk UP a stair.

Block ids to confirm against the Turtle Lens registry dump and the ME stock before converting:
- `basalt` quark:world_stone_bricks meta 3 (known from the hallway scan)
- `glass` (path centre) chisel:glass meta 8, shale glass like the hallways
- `marble` / `rib` chisel marble, placeholder chisel:marble2 meta 7: pick the chisel marble variant he holds most of
- `mstair` placeholder MARBLE_STAIRS: pick a marble stair block that exists in the pack (else a stone brick stair)
- `dglass` minecraft:glass; `dirt`, `stone`, `mossy_cobblestone` vanilla
- `water` is placed by hand with a bucket (147 cells: rain vortex pool + 3x3 ceiling spout, cloud forest summit)
- `air` = must be air (tube doorways cut through dome glass)

## Geometry used

Centre 221,271. Plates y 53/44/35/26 radius 37/68/99/130, floor y 17 radius 161, wall r 192.
Floors 1-2 only north of z 274. Shaft 225,259 radius 13 kept open; N/S spine path at x 223-225 lines
up with the helix doorways. Reactor zone x 223-257 y 52-83 z 269-305 has no cells.
North ceiling y 61, south (under the base) y 42. Pads list with headroom: padlists/floor-N.json.

## Known small overlaps (checked by design.py)

Stair side walls touch the upper plate's rim cell at 4 spots, and 2 skywalk cells sit on plate y 35 at
the spheres' doorway. Both are intended joins.

## Conversion

The PC turns each JSON into a .pbs with plan2build.py (structure_void = keep), puts it in the live world's
plan folder and leaves it switched off (Cougar's standing OK of 2026-12-10 covers the plan folder and on/off only).
Rebuild: `python3 design.py out && python3 render.py out`.
