# Crop tower and grassoline plant (Dec 30 2026)

Cougar's ask (typed Dec 29, 9:08 PM PST): analyze the plan open on the screen (`arboretum-open`), make it fit the base, grassoline plant on the bottom floor, IC2 crop farm in the building north of the arboretum, keep the tree, as much crop infrastructure as possible, clear rock and mushrooms inside the borders, show the result first, then it goes into the main plan.

STATUS: approved Dec 30 06:10 UTC and merged into version 7 (see ../v7/README.md). Skeleton, tree and design blocks are being built by turtles (Cougar, 06:22 UTC): for-turtles/build/. Glass, machines, lines and crops are left to Cougar. Rock rule: for-turtles/README.md.

- Review page (private): https://claude.ai/artifact/CBgsErYDxguMumRE2qcKkx, copy in `page/`
- SECOND VERSION (Cougar typed Dec 29, 9:51 PM PST: "Keep the old exterior design for the crop tower and arboreteum and use your reworked plan for the underside and inside of it. I just want to keep the steel tank wall painted cobble stone as the bracing metal accent."). The first version is in `first-version-20261230.zip`
- `plans/`: Project Bench files. `cav7-outer-1-steel-frame` = only cobble painted as STEEL TANK WALL (railcraft:tank_steel_wall); every other `enderio:block_painted_stone` in these plans is painted as polished basalt. `cav7-outer-2-glass-and-lamps`, `cav7-outer-3-leaves`, `cav7-crop-tower-*`, `cav7-grassoline-*` are new; the rest replace a version 7 file of the same name; `layers.csv` lists them
- Merge (done): removed from version 7: `cav7-kept-v4-bio-1-eden`, `cav7-kept-v4-bio-2-spheres`, `cav7-kept-v4-bio-circles`, `cav7-arboretum-1-shell`, `cav7-arboretum-6-walls` (the last two are replaced by the outer files). `cav7-kept-v4-bio-spiral` is replaced by a smaller file
- `crops.csv`: what grows on each of the 650 spots (a plan file can't hold the seed)
- `deck-changes.csv`: every floor 1 and floor 2 deck cell that changes against version 7. Give it to the turtle thread before merging
- `for-turtles/`: rock and mushroom clearing lists (already handed over)
- `source/`: scripts, run next to the version 7 source

Tower: steel frame x256-282, z237-257, glass one block inside it, y45-76. Levels y44 (seed lab), y53 (feed), y62 (hallway), y71 (metal crops). Tree trunk centre 269,245 holds the lines: LV cable x268, ME x269, water x270. Arboretum room: walls x253/x285, z260/z294.

Not tested in game: the bioblend recipe in the Sequential Fabricator, crop growth rates, machine facing (set by hand). Crop-Matrons are LV only (32 EU); 128 EU destroys them.
