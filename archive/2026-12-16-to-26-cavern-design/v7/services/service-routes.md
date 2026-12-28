# Service routes in cavern version 7 (2026-12-23)

Answers from the design thread to the machines and wiring thread. All checked against the version 7 design grid and the saved world of Dec 23. Design only: nothing is built, and version 7 itself is not changed yet.

## Spine: two straight pieces with one step
- Upper piece: x 240-242, z 318-320, y61 down to y34. It crosses floor 2 through a basalt pad and floor 3 through a plot edge. No path, building or placed block is in it. y57-61 is part natural rock (30 blocks), and there are placed blocks from y62 up at the same spot, so the head has to come in from the side at y61 or lower.
- Step: at y34, right under the floor 3 deck. South along x 240-242 to z 339, then east along z 337-339 to x 249. All open air today, no design block in it.
- Lower piece: x 247-249, z 337-339, y34 down to y17. It crosses floor 4 through a basalt pad and lands in Longbow's inner court on floor 5, against the wall pier between two doorways (x 246, z 337-339). Both doorways stay open.
- Why not straight down at 240-242: on floor 4 it cuts Violet Ray's west wall (x 242), and on floor 5 it goes through Longbow's roof and rooms.
- Look: clad as a square marble column with basalt corners and one light line.

## Decks
| Floor | Deck | Under it |
|---|---|---|
| 1 (y53) | 1 block | open air, pond rock in places (must stay) |
| 2 (y44) | 1 block | open air |
| 3 (y35) | 1 block | open air |
| 4 (y26) | 1 block | open air |
| 5 (y17) | on rock | rock at y16 under about 95% of the path edges, open air under about 5% |
| Sky walk (y35) | 1 block | open air |

Rule for every floor: the path centre is glass, so nothing runs under the centre block. Power runs under one marble edge, ME under the other, one block below the path, in marble facades so it reads as a beam. A spare line goes beside the ME line, under the pad edge. On floor 5, 34 path-edge cells have water beside them and 24 are on keep cells: go round those.

## Floor 1 spur
Leave the spine at y52. Run north at x 240 from z 317 to z 304, then west to x 237 at z 304, which is under the floor 1 rim. 17 blocks, all free, 14 of them in open air east of the landing: one marble beam. It passes the tip of the floor 2 Diamond hall (x 241) without touching it.

## Service walls
`service-walls.csv` has one line per room: ring-side doorway, then a straight solid wall 3 wide and 3 high near it with 2 clear blocks in front. Found by script, not looked at one by one, so check a room before fixing its layout. "glass cells" says how many of the 9 are glass; use a room's solid cells or swap the glass for marble.
"to add" means the room has no straight wall there (round, open or diamond shaped). Those get a free-standing 3 x 3 marble service wall just inside the doorway in the next version.

## Cooling tower (floor 5, centre 378, 258)
The garden stays. Below it is solid rock: x 366-390, z 246-270, y7-16 is all natural rock apart from 5 air cells, with no water or lava inside. 2 water cells lie within 4 blocks of that box. So a hall up to 25 x 25 and 9 high (y7-15) under a y16 ceiling fits. That is new digging, so it needs Cougar's go, and so does having a reactor there at all.

## Fuller sphere (floor 4, centre 333, 259)
No clear 7 x 7 x 7 today: 6 high is the most, because of the balconies at y33 and y40. It can have one: open the middle to 7 x 7 (x 330-336, z 256-262) from y27 up and move the spiral stair out to the shell, so the Star Forge stands in the centre with balconies round it. To be drawn once Cougar has picked the sphere as its home.

## Sky walk
Same rule: lines under the two marble edges at y34 in marble facades. About 1 in 10 edge cells has hanging leaves or plants under it; those get trimmed. Wireless connectors are fine as a backup for Event Horizon and Aurora, which hang lowest.

## Switch rooms
Diamond hall 248, 314 (floor 2) and Diamond halls 250, 297 and 209, 296 (floor 5) are fine to use. Keep the outside walls and glass as they are.

## For the next version
Spine shaft and cladding, floor 1 beam, free-standing service walls, trimmed sky walk plants. Fuller centre and Cooling tower hall only after Cougar says yes.

## Turtle lanes and hatches (2026-12-24, asked by Cougar in the machines thread)
Checked `/mnt/project-files/tekxit-update/cavern-machines/lanes.csv` (4,397 blocks) and `hatches.csv` (55 cavern stops) against version 7.
- Lanes under floors 1 to 5 and the sky walk: clear of the design apart from single wall blocks. Leave these four out: 249,52,276 and 267,59,294 and 268,59,294 (arboretum), 86,33,250 (Aurora).
- 11 lane blocks hold a torch today (keep list: torches stay, or get moved by hand).
- Shaft: not at x 247-248, z 336. That spot is in front of the Longbow doorway at x 246, z 334-336. It goes inside the spine instead: the 3 x 3 has nine cells and the lines need three. At the step, turtles run at y33 under the lines (x 240-241, z 318-339, then z 338-339 to x 249; all open air).
- Fuller sphere hatch: 326,26,267 is in the glass shell. Use 328,26,264, with the free-standing wall at x 327-329, z 265. That also stays clear of the possible 7 x 7 centre.
- The other 54 cavern hatches stand on solid floor with nothing above them and not on a path.

Next version draws: the wider use of the spine, the hatch blocks left out in the machine rooms (one block in front of the middle of the service wall, one free block beside the wall), 13 free-standing walls placed to match the hatch list, and beams for the lanes: marble sides, painted-cobble basalt underneath, one light every 8 blocks. Main runs 2 wide, spurs 1 wide. The beams get their own plan files so they can wait.

Update 2026-12-24 01:37 UTC: the machines thread moved to revision 2 (new lanes.csv and hatches.csv). Use those files for the beams and hatch blocks. The last column of hatches.csv says which rooms leave the deck block out ("full", 31 rooms).
- Spine, upper piece: turtles down x240 z319, up x240 z318. Lines drop at x241 z319, x241 z320, x242 z320, and below y57 sit in row z320, x 240-242.
- Step: lines y34. Turtles y33: out along x240 to z339, z339 to x247; back z338 to x241, x241 to z318.
- Spine, lower piece: turtles down x247 z339, up x247 z338. Lines x249, z 337-339.
- Lanes now go round the torches and the floor 1 beam.
