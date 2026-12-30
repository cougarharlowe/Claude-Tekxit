# Tekxit schematic library

Open [Start here](index.html) after extracting the archive. The library works locally. No server, AI session or live controller is required to review a design. Project Bench is required for in-game use of native surveys.

## Pick a set

| Folder | Contents | Purpose |
|---|---|---|
| Individual / Pad-Works | Four original buildings | Arc Foundry, Trident Works, Split Refinery and Seed Vault |
| Individual / Orbital-Works | 32 numbered buildings | Sixteen have proposed deck positions. The other sixteen use neutral preview origins. |
| Individual / Floors | Seven floor files | Y53, Y44, Y35 and the east and west halves of Y26 and Y17 |
| Combined / Project-Bench | 26 smaller native surveys | Thirteen cavern sections across five floors and thirteen more for five display rows |
| Combined / Masters | Twelve Alpha schematics | Five assembled floors, five display rows and two complete archives |
| Reference | Equipment, paths and materials | Local and world coordinates, ME channel estimates and commissioning checks |
| Fleet | Operations guide, two diagnostics, reports and 21 offline tests | Future orchestration and fault recovery |
| Views | Local interactive previews and concept art | Open cavern-atlas.html for the latest designs and pad-studio.html for the first collection |
| Source | Design data, original visualization fragments, generator snapshots and historical references | Original source files retain their old project paths. Only Tools/combine.py is intended for portable reassembly. |

## Combined layouts

**Cavern** preserves the proposed world coordinates of five patterned decks and sixteen assigned structures. The other twenty designs would overlap if combined at their original preview coordinates. **Exhibition** lays them out in five separate rows east of the model. This placement is for a design study only. Those display coordinates have no clearance in the live world.

- [Cavern master](Combined/Masters/cavern-all-five.schematic) contains 279,112 targets.
- [Full collection master](Combined/Masters/all-43-with-exhibition.schematic) contains all 457,475 targets, including the display area.
- [Catalog](Catalog.csv) lists the minimum occupied corner, bounds and block count of every set. [Membership](Combined/Membership.json) identifies source groups. [Exhibition](Combined/Exhibition.csv) records the relocated lots. Combined bounds trim unused outer margins. Original files retain their stored origins.
- [Per-file material counts](Combined/Materials-per-file.csv) are alternatives. Count either the master or its sections. Counting both would double the totals.

**Use the native sections in Project Bench.** The two full masters exceed the local import ceiling of 4,194,304 cells. They are for compatible offline tooling and preservation. The 26 combined native sections each stay within 262,144 total cells and below 40,000 non-ignored targets. The Alpha format uses SchematicaMapping, AddBlocks and ProjectBenchOrigin. An editor that ignores these tags can misread modded blocks or placement. Do not paste these files into a live world with a tool that treats structure void as a real placement.

## Preview in a test copy

1. Back up the test world. Start with `Combined/Project-Bench/cavern-y53/cavern-y53-01.pbs`. Copy that one file into the test server's `world/projectbench/surveys` folder. Keep the archived library outside the world folder.
2. Use `/pbplan list` and then `/pbplan show cavern-y53-01 184 53 234`. Check the stair opening and the proposed Meridian location. Hide it with `/pbplan hide cavern-y53-01`.
3. For a multi-section floor, use the individual minimum X/Y/Z values in the catalog for each part. To move the assembly as one, apply the same X/Y/Z offset to every part. Avoid moving every part to the same corner. Review one section at a time to stay under the renderer budget.
4. Inspect live conflicts before planning construction. The schematics are architectural models. Colored blocks represent several machines, paths or services. The ME diagrams are proposed connections. Functional machinery, energy, actual cable routes and multiblock clearances require separate checks.

All published individual and combined entries use structure void for unused cells. Historical survey inputs in Source have separate reference suffixes and a zipped copy. They contain old clearance instructions, including explicit air. Never load the historical source as a construction job. Earlier visualizations are retained for comparison. The latest atlas supersedes their placement suggestions.

## Check or rebuild

- `python Tools/verify.py` checks the distributed files in place with Python 3. Keep files in the original directory structure.
- To rebuild the combined exports from the saved individual plans, work in a duplicate folder. Run `python Tools/combine.py` with Python 3.10+ and NumPy. It rewrites the derived plans and catalogs in that duplicate. Existing checksums then describe the original distribution.
- The individual plans are byte-for-byte copies. Combined exports were decoded and compared with their source block sets. Matching coordinates and block states do not prove live build clearance.

