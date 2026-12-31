# Cavern machines: wiring, turtle lanes, hatches and controls (updated Dec 25 2026)

Plan only, nothing built. Full plan: https://claude.ai/artifact/KgzFPfam3MXP7xLMYvnFeG
3D model of every line: https://claude.ai/artifact/4wE94BCpk4UpUMFGu5Lwa7

- blueprints/ (README inside) and wiring-blueprints.zip: Project Bench plans, one per floor and system.
- source/: the scripts that traced the lines and drew the model.

- hatches.csv: 18 stops in the existing base (B1 to B18) and 55 in the cavern. For the cavern, x y z is the deck block to leave out, one block in front of the middle of the service wall (free-standing walls: about 2.5 blocks inside the doorway).
- Dec 30: stop 2 is the crop tower and grassoline plant (same hatch 260,44,276, same lane). `crop-tower-lines/` has the lines inside both buildings and what must change in the version 7 plan. Its cabinet stands free now and needs 24 marble panel.
- Dec 26: stop 2 is now the arboretum room on floor 2 (hatch 260,44,276). lanes.csv is REVISION 4: its lane runs under floor 2 and the floor 1 spur is gone; 249,52,276 no longer has to be left out. The map picture is older.
- lanes.csv, revision 3 (Dec 25): 34 lane blocks that sat in a power, ME, fluid or control line were moved (lanes-rev2.csv is the old one; the map picture still shows it). Three new glass blocks to leave out: 161,33,230; 190,24,315; 200,24,314. Every lane block, main run (2 wide) or spur (1 wide). For main runs only the first lane is listed; the second sits beside it (a free side cell exists for every one).
- turtle-lanes-map.png, control-cabinet.png: the two pictures in the plan.

Shaft (revision 2, inside the service spine, agreed with the design thread):
- Upper piece, y 58 to 34: down x240 z319, up x240 z318. Opens straight into the x240 hallway trench at y59.
- Step at y33 under the service lines: out along x240 to z339, then z339 east to x247; back along z338 west to x241, then x241 north to z318.
- Lower piece, y 32 to 15: down x247 z339, up x247 z338.
- Service lines keep the other cells. Upper: they cross the trench at y61, drop at x241 z320, x242 z320 and x241 z319, and below y57 shift into the z320 row (x240, 241, 242). Step at y34. Lower: x249, z337 to 339.
Checked against the Dec 23 region file and the version 7 plan layers. Rules used: no digging placed blocks, dug rock at least 3 from water or lava, nothing in the pond and IC2 reactor rock (x 223-257, z 269-305), glass avoided above lanes.
Glass blocks to leave out: 86,33,250 (Aurora), 267,59,294 and 268,59,294 (arboretum wall, base lane).
Lanes go round every torch in the Dec 23 save. The floor 1 lane stays off the floor 1 power and ME beam (x240 z304-317, y52).
hatches.csv, last column: full = room computer over a missing deck block (31 cavern rooms), small = deck block stays, remote desk = Signal Crown.
Floor 5 lanes at y15 pass close to garden ponds, so dig them before the ponds are filled.
