# Build lists (Cougar, Dec 30 06:22 UTC: "Place the skeleton of the buildings first, leave out the glass and just do the tree and other design blocks. I will put in all of the machine.")
Order: build-1-skeleton (5,324), build-2-tree (1,153), build-3-other-design (3,195), build-4-small-things-last (213). Bottom level first, columns y,x,z,block,meta,paint_or_note,plan,now. "now" = the block there in the Dec 29 21:10 PST save (air, or rock from crop-tower-clear-2.csv). 700 cells already hold the right block and are left out.
- build-5-metal-under-crops (152 iron, gold, copper, tin, silver, lead blocks): sits under the dirt of the metal level. Place before the dirt above it, or leave that dirt open.
- leave-open.csv: glass 7,402, crops 650, machines and lines 954 (with the new lines), water 24. Never fill these.
- swap-floor-2-deck.csv (157): deck blocks at y44 that become something else. Take out only with the replacement in hand.
- farm-trees-left-alone.csv (114): leaves and logs of the farm trees stand there, 26 of them in the steel frame at the south side. Not dug, not built.
- skipped-wall-pool-farm.csv (25): design blocks that would sit in the pool's rock. Rock stays.
- materials.csv: count per block and list.
- Stairs: spruce meta 0 east, 1 west, 2 south, 3 north (going up toward that side); marble brick stairs all meta 2. Bark = quark:bark (0 oak, 1 spruce), all sides bark, no axis. Leaf metas 4-6 are vanilla leaves that don't decay (placed by hand = item meta minus 4). Natura and Twilight leaves: test one of each first. "hoe later" = dirt now, farmland when the crops go in.
- Paint: painted stone in outer-1-steel-frame is steel tank wall, all other painted stone polished basalt. Same item id, different paint.

## Changed Dec 30 06:40 UTC: room for the machine lines
The machines thread joined the lines of the grassoline racks and fed the tower from below. 76 cells left build-1-skeleton, 7 left swap-floor-2-deck: ducts and cables go there, so they stay open. Their cells: taken-out-for-lines-20261230.csv. If a block was already placed in one of them, take it out again. 5 more of those cells are floor 2 deck that already stands (264,44,271; 265,44,268; 258,44,248; 267,44,293; 275,44,293): leave them until the lines are laid.
One fern at 271,45,240 is out too (ender tank). 8 post lights moved from y47 to y48 (x264 and x280, z268/272/276/280). New: 24 marble panel round the service cabinet (x258-259, y45-47, z274-278). All old and new blocks: lines-cells-to-change-20261230.csv.
