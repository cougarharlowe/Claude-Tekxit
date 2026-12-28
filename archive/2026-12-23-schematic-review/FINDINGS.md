# Schematic review: findings so far (handed over 2026-12-23 11:06 UTC)

Read-only review. Nothing on the PC or in the world was changed. "World" = the live r.0.0.mca saved when the server stopped on 2026-12-23.

## The three sets
1. **Claude v4 cavern plans** (37 JSON plans, tekxit-update/cavern-design/plans). CHECKED, results below.
2. **PC library** Desktop\Tekxit-update\schematics (packaged Dec 22 2026, 9 PM Pacific; its individual plans are dated Dec 21-22). NOT checked yet: only its README, Catalog, Exhibition and Map-evidence were read. 7 patterned floors (orbit-y*), 32 Orbital Works buildings (16 with cavern positions, 16 at preview origins), 4 Pad Works, 26 combined Project Bench sections, 12 master .schematic files. Its README says these are architectural models (coloured blocks stand for machines), and that the two full masters exceed Project Bench's import limit. Cougar's own words did not say which set they meant; this one is the newest.
3. **Live Project Bench folder** world\projectbench\surveys: about 270 .pbs files. Old iterations sit beside new ones: cavern-v2, interior-v3/v4, round-v5, lit-v6, entry-v7, deck-v8 (Dec 20, evening Pacific), under-base v3-v11, pillars-*, turtle-dock v1-v5, staircase-*, arc-foundry/trident-works/split-refinery/seed-vault. The three files opened: arc-foundry and deck-v8-3-2 have Author "Codex"; turtle-dock-v5 has "Claude". Which plans are switched on was not checked. None of the 37 v4 plans is in that folder under its own name.

## Results for the v4 cavern plans
Good: all 37 parse; no bad palette entries, duplicates or cells outside their box; counts match; nothing in the reactor zone or within 13 of the shaft. All 20 stair flights can be walked, floor 5 up to floor 1, in a walking simulation over the real world.

Must fix before use:
- **Converter cannot read them.** plan2build.py stops with KeyError 'start' on cavern-f1-1-pads; it expects rooms/blocks/start, the plans use cells/palette.
- **Block ids:** MARBLE_STAIRS (807 cells) is a placeholder; the registry has quark:stone_marble_stairs and quark:stone_marble_bricks_stairs. chisel:marble2:7 was never confirmed.
- **Pad block is out of date.** Plans use quark:world_stone_bricks:3; Cougar chose polished basalt on Dec 20 (quark:basalt:1 in the save).
- **Cougar's own floor is under the plans.** 7,229 pad cells are already polished basalt; about 4,000 more polished basalt cells are where plans want marble or glass.
- **South halves missing.** Floors 1 and 2 stop at z 273, but polished basalt now exists south of it: 595 at y 53 and 2,828 at y 44 (counted inside the plate circles).
- **Tree dome cuts through the rubber farm.** 27 dome cells hold machines, ducts, cables or painted blocks, and saplings are hit too; more of the farm sits inside the dome. The glass tube south of it hits 5 painted blocks.
- **Waterfall keep box** (x210-242 y28-70 z158-192, Cougar: keep the waterfall and its stone): 2,128 plan cells inside, mostly f4-5-buildings 610, f3-1-pads 482, f3-5-buildings 464, floating 259.
- **Floor 5 tower near x 350-370, z 200-220** overlaps about 330 water source blocks at y 40-59, so it reaches into the sea side.

Design faults:
- 336 cells are claimed by two plans with different blocks. bio-circles vs bio-spiral is 139 of them: if the circles' air wins, the round stair is cut between y 51 and y 60.
- Fuller sphere has no doorway; the skywalk stops at its shell.
- Round stair top is one block short of the tube floor at 264,62,250 (z 250 row), and the simulation did not reach the Eden dome floor.
- Bio dome B, Tree dome and Greenhouse interiors were not reached on foot either; cause not traced for each.
- Skywalk walls run into the greenhouse interior. 1,936 of the greenhouse's 2,450 cells are still natural rock.
- Glass-block buildings have upper floors with no stairs in their generator; the lattice towers have none either.
- In the way now: 693 mushroom cells and 120 torches.

Older dig jobs brain-room and command-center: their boxes are already 94% and 91% air, so they look finished or overtaken.

GitHub: only branches and pull request titles were listed (PRs 1 and 2, turtle code and Turtle Lens). Repo contents were not searched for schematics.

## Still unchecked
- Set 2 entirely: fit with the current world, overlaps, blocks, walkability, looks, checksums. Start with positions.json / Catalog.csv and the 7 floors against Cougar's basalt, the waterfall box, the shaft and the turtle dock.
- Set 3: contents, and which old versions could be cleared (needs Cougar's OK).
- Machine clearances, power and ME, for every set.

## Files here
- scripts/: check.py (validity, overlaps), sim.py (walk simulation; add "airwins" for the other overlap order), cmp.py and q.py (against the world), load.py + nb.py (region reader, handles the Palette format), pbs.py (.pbs reader). They use /tmp/rv and /mnt/user-data paths, so adjust those. load.py must run first.
- pc-copies/schematics: README, catalogs, Reference, 5 floor masters + 2 full masters, 7 floors, 32 Orbital Works, two viewers, concept art. Not copied: 26 combined sections, gallery masters, Source beyond a few files.
- pc-copies/projectbench/surveys: 35 of the live plans (deck-v8, Pad Works, staircase, dock v5, review-basalt).
- pc-copies/region/r.0.0.mca (world x 0-511, z 0-511) and analysis/level.dat (block id list, Dec 12 copy).
