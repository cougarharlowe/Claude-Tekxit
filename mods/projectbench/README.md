# Project Bench

A Minecraft 1.12.2 Forge mod for our Tekxit 3.14 Pi server. Survey a build, simulate its fluid
flow on a hologram above the Project Bench, and rebuild it anywhere from a Blueprint that shows
the build as ghost blocks. The survey and ghost parts look and work like Schematica: its screens,
colours, keys and F3 lines are ported from Schematica's MIT-licensed source (see Credits).

Plan: https://claude.ai/artifact/QGqMohwqTNWLTMzAUPDEqY

## Items

| Item | Recipe (ore dictionary names, change with CraftTweaker) | What it does |
|---|---|---|
| Project Bench | hardened glass x3, advanced circuit x2, diamond gear, steel x2, redstone block | Screen: pick a saved survey, print it to a Blueprint. Later: hologram, flow simulation. |
| Projection Bench | hardened glass, advanced circuit x2, diamond gear, steel x2, glowstone | Half-height projector. Right-click: pick a saved survey and it shows above the bench as a turning 3D hologram. Settings: on/off, block colours or hologram blue, size (1-8 blocks), turn (15° steps, Shift 90°), spin (off/slow/fast), layers (cut-away view), height. Everyone nearby sees the same hologram. |
| Surveyor's Tool | diamond, basic circuit x2, compass, steel | Right-click a block: red point. Sneak + right-click: blue point. Right-click the air (or Numpad *): save screen. Sneak + right-click the air: clear. |
| Blank Blueprint | paper x4, blue dye x4, basic circuit | Printed into a Blueprint at the bench (printing also costs 1 basic circuit per 4,096 blocks; free in creative). |
| Blueprint | printed at the bench | Right-click a block: place its ghost there (right-click again to move). Sneak + right-click: turn. Right-click the air (or Numpad -): control screen. |
| Planning Document | paper x3, blue dye (shapeless) | A plan of machines and pipes, like the refinery map page. Right-click: open the map screen and edit it. |
| Planning Bench | paper x2, blue dye, planks x4, basic circuit | Drafting table. Right-click with a Planning Document: lay it on the bench. Right-click: open it on the map screen. Sneak + right-click with an empty hand: take it back. Edits save into the document when the screen closes. |
| Simulation Station | hardened glass, advanced circuit x2, gold gear, steel x2, redstone | Put a Planning Document in and the plan floats above it in 3D: machines as glowing boxes, pipes in the colour of what they carry with the flow running along them, bottlenecks pulsing red, the headline on top. Look at a machine for its name and numbers. Right-click: the map screen with the numbers (read-only); its View menu turns or spins the 3D view. |

### Plans in place, switched from a computer (0.7.0)

A plan made outside the game (by `plan2build.py`, which writes `.pbs` files) carries the world
corner it was drawn for. Drop it into `world/projectbench/surveys/` and it shows up as ghost blocks
right where it belongs, for everyone, with no blueprint and no lining up. A newer copy of the file
replaces the shown one within 5 seconds. Cells a plan leaves alone are `minecraft:structure_void`,
which every part of Project Bench skips; blocks from mods that aren't installed are skipped the
same way. What is shown is saved with the world (`data/projectbench_plans.dat`).

**From a computer** (CC: Tweaked) next to a Projection Bench, peripheral type `projection_bench`:

| Method | Does |
|---|---|
| `list()` | every plan on the server |
| `info(name)` | size, `origin` (where it belongs), block count, missing mods |
| `show(name [, x, y, z])` | show it at its own corner, or with its low corner at x y z |
| `hide(name)`, `hideAll()` | stop showing |
| `shown()` | what is shown, where, which layers |
| `layer(name, "all"\|"single"\|"below", n)` | layers counted from the plan's bottom |
| `progress(name)` | `{total, done, missing, wrong, wrongFacing, shouldBeEmpty, unloaded}` |
| `next(name [, n])` | up to n cells still to do, bottom first: `{x, y, z, kind, block, meta}`, kind = place, replace, turn or dig |
| `project(name)` | the bench's own small hologram |
| `materials(name)` | `{["mod:block:meta"] = count}` still to place, e.g. to order from AE2 |
| `save(name, x1, y1, z1, x2, y2, z2)` | survey a box into a new plan |
| `rotate(name, axis)`, `flip(name, axis)` | a turned or flipped copy; returns its name |
| `replace(name, from, to)` | swap a block everywhere in the plan |
| `items(name)` | `{["mod:item@damage"] = count}` items still needed (empty cells and wrong blocks), in Plethora's `findItem` form for AE2 |
| `export(name)` | the shown plan as a turtle build job (`build bench`), in world coordinates |
| `snapshot(name [, note])`, `snapshots(name)`, `undo(name [, snapshot])` | save the world in the plan's box; put it back |
| `watch(name, on)`, `ghost(name, on)` | drift watch on/off; draw the ghost or not (the plan stays placed) |
| `status()` | every shown plan with its `progress` (for a build board) |
| `marks()`, `addZone(name, x1,y1,z1, x2,y2,z2)`, `addWaypoint(name, x,y,z [, colour])`, `addLabel(name, text, x,y,z)`, `removeMark(name)` | no-dig zones, waypoints, labels |
| `fromLayout(name [, layout])`, `layouts()` | a Planning Bench layout as a placeable plan |

Alerts arrive as the event `projectbench_alert` (kind, plan, text) on every computer next to a bench:
kind is `done`, `whole`, `drift` or `zone`.

Errors come back as `nil, "message"`. `lua/plans.lua` is a ready-made program (`plans show brain`).
Operators can do the same with `/pbplan list | shown | show | hide | layer | progress | next`.

### Base automation (0.10.0)

- **Undo (snapshots):** `/pbplan snapshot <plan>` saves the world inside the plan's box
  (planserver does this by itself before a turtle starts); `/pbplan undo <plan> [snapshot]` puts
  back every block that changed, after saving the present state as a new snapshot (so an undo can
  be undone). Undo never touches computers, turtles or no-dig zones. A container it replaces drops
  what it holds; a container it puts back comes back empty, so nothing is doubled. Snapshots are in
  `<world>/projectbench/snapshots/<plan>/` and are never deleted.
- **No-dig zones:** `/pbmark zone <name> x1 y1 z1 x2 y2 z2`. Turtles, quarries and any other machine
  that breaks blocks as a fake player can't break a block inside (players still can); an attempt
  raises an alert. `build bench` turtles also plan around them. Drawn as red boxes.
- **Drift watch:** `/pbplan watch <plan> on`. The server checks watched plans in turn (one every
  `watchSeconds`, default 10) and raises an alert when it is finished, when a finished build stops
  matching (with where and what), and when it is whole again. `/pbplan ghost <plan> off` stops
  drawing a ghost but keeps it placed and watched. Alerts go to operators in chat, to
  `<world>/projectbench/alerts.log`, and to computers (planwatch shows them).
- **Easy place** (key, unbound by default; or `easyPlace` in the config): right-click where a ghost
  block belongs and the right block goes there from your inventory, facing the right way, whatever
  you hold; right-click into the air places the first ghost block along your view. While it is on
  you can't place a block where the plan wants something else.
- **Waypoints and labels:** `/pbmark waypoint <name> [x y z] [colour]` (a beam and its name with the
  distance, seen from far and through walls), `/pbmark label <name> x y z <text>`, `/pbmark list`,
  `/pbmark remove <name>`. Every ghost also shows its name and % done above it. The markers key
  hides them. Turtles: `goto <waypoint>` (flies over, never digs).
- **Build board:** `lua/board.lua` on a computer with a monitor and a wireless modem (the command
  deck): each plan's % done bar, what is left and the items it needs most, each turtle's job,
  position, state and fuel, and the newest alerts.
- **Machine-line plans:** `/pbplan fromdoc <name>` turns the Planning Document in your hand (or on a
  Planning Bench within 8 blocks) into a one-layer plan: every machine and pipe on its own block,
  everything else left alone. `/pbplan fromdoc <name> refinery` uses the built-in refinery layout.
  Pipes are BuildCraft's pipe block with the right pipe item for each, so materials, AE2 orders,
  the printer, easy place and turtles all use the right pipes. Which block each machine becomes is
  in `assets/projectbench/sim/blocks.json`; put a copy in `config/projectbench/blocks.json` to change it.

### Turtles and AE2 (0.9.0)

- `lua/planserver.lua` on the computer next to the bench (wireless modem) hands turtles the plan that is
  shown, where it is shown: on the turtle, `build bench <plan>` (GPS, or `build bench <plan> x y z facing`).
  Inside the plan's box the turtle only touches cells the plan sets; between its start and the plan it
  digs natural rock only.
- When the turtle starts it sends the whole list of what the plan still needs to the depot
  (`depot.lua` next to AE2, Plethora). The depot has AE2 craft whatever is short, and answers with what
  is in stock, being crafted and missing. `planserver order <plan>` does the same by hand, and
  `planserver need <plan>` just lists it.
- `/pbplan items <plan>` and `/pbplan job <plan>` show the same from chat.

### Everything else from Schematica (0.8.0)

- **Printer** (control screen button or the Toggle Printer key): places the blocks of every ghost in
  reach from your inventory, facing the right way (Schematica's placement rules), copies sign text
  and command block commands, swaps items into the allowed hotbar slots, and in creative can break
  blocks in the way. Settings as in Schematica: placeDelay, timeout, placeDistance, placeInstantly,
  destroyBlocks, destroyInstantly, placeAdjacent, swapSlots.
- **Load** (Numpad /): pick a `.schematic` (Schematica, MCEdit, WorldEdit), a structure block `.nbt`
  or a `.pbs` from `.minecraft/schematics`; it goes to the server and shows where you stand (or at its
  own corner). Server limits: loadEnabled, playerQuotaKilobytes. Files dropped into the server's
  `world/projectbench/surveys/` are imported too (originals go to `surveys/imported/`).
- **Download**: `/pbplan download NAME` saves the plan as `NAME.schematic` in your schematics folder.
- **Rotate around any axis and flip across any axis** (control screen, or `/pbplan rotate|flip`):
  the turns that change blocks make a copy, `NAME_t1`, as Schematica changes its loaded copy.
- **Commands** (Schematica's save, list, remove, replace, download): `/pbplan save NAME x1 y1 z1 x2 y2 z2`,
  `list`, `delete` (moves to `surveys/removed/`), `replace NAME from to`, `download`, plus `materials`.
- **Pick Block key** on a ghost block, **entities** (item frames, paintings, armour stands) kept in
  surveys and schematic files, **renderDistance**, **extraAirBlocks**, the material list's sort
  remembered, and the server's printerEnabled / saveEnabled / loadEnabled switches.

### Screens (Schematica layouts)

- **Save** (Surveyor's Tool): Red point / Blue point buttons move a point to where you stand, X Y Z
  fields set them exactly, ON/OFF shows or hides the selection box, name + Save stores the survey.
- **Control** (Blueprint): Move blueprint X Y Z fields; Unload; ALL / Layers / All below with the
  layer number; Hide / Show; Move here; Flip (West or North axis); Rotate (Up or Down; Shift turns
  the other way); Materials; Printer (off, for a later stage).
- **Materials**: every block the build needs with placed/total, Available and Missing from your
  inventory, Sort by name or amount, Save to file (`.minecraft/projectbench/dumps`).

### The map screen (Planning Document, Planning Bench, Simulation Station)

The refinery map page in game, folded into menus so the plan gets the room:

- **Top bar:** plan name, **Map** / **Flow chart** tabs, **Totals ▾** (a drop-down with mB/t and
  per hour, made, used and net for each fluid, item and power), **Done**.
- **Headline:** "Distiller B sets the pace", and a red **N bottlenecks ▾** drop-down that jumps to
  each one.
- **Toolbar:** **Add ▾** (opens the machine list on the left, folded by group; hover a name for
  what it is), **Move**, **Pipe** (drag through the blocks, or click a start and an end; joining a
  pipe makes a junction) with its tier drop-down while it is on (BuildCraft cobblestone to diamond,
  wooden, void, or another mod's pipe with no limit), **Erase**, **Turn** (R), **Undo** (Ctrl+Z),
  **Plan ▾** (counts, Load a ready-made plan, Clear). On a narrow screen the last ones fold into
  **More ▾**. Right side: **Turn map ↻** (V; the N dial in the corner always points north),
  **View ▾** and **Fit**.
- **View ▾:** machine names, flow numbers, "What the shapes mean" (a legend), turn, zoom, fit, and
  **Text and button size** (same as the game, smaller, smallest). On GUI scale 3 or more the screen
  draws one step smaller than the game so the map and chart have room. At a Simulation Station it
  also turns or slowly spins the 3D projection over the station.
- **Which is which:** every machine has its name beside it (or inside when it fits; names never
  cover another machine or name, zoom in to see the crowded ones), heat exchangers are orange with
  arrows in the flow direction, distillers have a thick border, engines are grey, tanks take the
  colour of what they hold, bottlenecks get a red marker off their corner. Pipe numbers sit where
  they don't cover anything.
- Click a machine or pipe for its details panel on the right (mode, settings, on/off, name, faster
  pipe, "add a second one beside it" for a bottleneck; × closes it).
- **Flow chart:** left to right in the order things flow, boxes large enough to read, the chart
  fits the screen's height and scrolls sideways with the mouse wheel (Ctrl+wheel zooms, drag to
  look around). Pipe joints sit in the gaps between columns; numbers never sit on a box.

**Load** puts in a ready-made plan (the refinery from the map page, on its real blocks). Plans hold
up to 200 machines and 400 pipes.

In the Simulation Station's 3D projection, look at a machine (first person) and it lights up white
with a tag: its name, how hard it runs and what is wrong with it, if anything.

The numbers use BuildCraft 8's own rules (from its MPL-2.0 source): distiller 6 MJ/t, heat
exchanger 5/10/20 mB/t by length, fluid pipes 10/20/40/80 mB/t, engines and fuels as in the mod.
The machine list is generated by `tools/buildcraft_catalog.py`; the refinery plan by
`tools/refinery_template.py` from the map page.

### Keys (Options, Controls, "Project Bench")

Save survey = Numpad *, Manipulate blueprint = Numpad -. Unbound until you set them, as in
Schematica: Next Layer, Previous Layer, Toggle All/Layer Mode, Toggle Rendering, Move here, and
one-block moves (away, towards, left, right, up, down).

### Colours (Schematica's)

Ghost blocks are solid by default (config `enableAlpha` makes them see-through). Overlays:
light blue = still to place, red = wrong block, orange = right block facing the wrong way,
purple = a block where the build has air. Selection: red point box, blue point box, green
selection box. The placed blueprint has a purple frame. F3 shows "[Project Bench]" lines with
the blueprint's position, layer and the block it wants where you are looking.

Surveys are saved on the server in `world/projectbench/surveys/NAME.pbs` (gzip NBT: palette of
registry name + meta, one index per block, tile entity data with relative positions).

## Stages

1. Build tools, Surveyor's Tool, survey saving, bench block, items, recipes. (0.1.0, built)
2. Bench screen: pick a survey, print a Blueprint (costs circuits). Blueprint placement as ghost
   blocks: move, rotate, mirror, layers, colours for missing / wrong / extra blocks, material list. (0.2.0)
   Then Schematica's look and feel, own textures, free printing in creative. (0.3.0)
3. Projection Bench: rotatable 3D hologram of a survey (OpenComputers' projector art and
   hologram look). (0.4.0)
4. Flow simulation: mB/t and per-hour totals for BuildCraft refinery parts and Railcraft tanks,
   bottlenecks in red (rules ported from the refinery planner's model.js). Simulation Station
   with the plan in 3D and the flow running. (0.5.0)
5. Editor: the refinery map page on the Planning Bench, drag and drop machines, draw pipes,
   undo, ready-made refinery plan. (0.5.0)
5b. Plans in place: generated plans shown at their own coordinates for everyone, switched on and off
   from ComputerCraft or /pbplan, with build progress and a next-blocks list for turtles. (0.7.0)
5c. The rest of Schematica: printer, loading and downloading schematic files, every rotation and
   flip, its commands, pick block, entities, its settings. **(0.8.0, this)**
6. Import and export plans to the web refinery editor.
7. Go live (only after the owner types OK in the project thread).

Ideas for later: printer (builds a blueprint from a chest or AE2), editing by clicking the
floating hologram, parts from every mod in the pack.

## Building (on the host PC)

Gradle 9.7 with RetroFuturaGradle 2.0.3 needs Java 25 to run; it compiles the mod with a Java 8 toolchain.

```
cd mods\projectbench
gradlew.bat build          # jar in build\libs\projectbench-<version>.jar (needs libs\cc-tweaked-1.12.2-1.89.2.jar from the pack)
gradlew.bat runClient      # dev game with only this mod
gradlew.bat runServer      # dev server with only this mod
```

## Credits

- Schematica by Jadran "Lunatrius" Kotnik, MIT licence (LICENSE-SCHEMATICA-MIT). Screen layouts,
  overlay colours, keys, the numeric field and the material list are ported from its 1.12.2
  source (github.com/Lunatrius/Schematica, LunatriusCore). Files with ported code say so at the top.
- OpenComputers by Florian "Sangar" Nücke: the Projection Bench's textures and the hologram's
  scan-line texture are OpenComputers' public-domain (CC0) art, and HologramRenderer follows its
  MIT-licensed hologram renderer (LICENSE-OPENCOMPUTERS).
- Build scripts from CleanroomMC's TemplateDevEnv (MIT, LICENSE-TEMPLATE-MIT).
- Machine and pipe numbers in `sim/buildcraft.json` come from BuildCraft 8's source (MPL-2.0);
  no BuildCraft code or art is included.
- Textures are our own, drawn by the scripts in `art/` (`python3 art/textures.py src/main/resources/assets/projectbench`,
  `python3 art/planning.py src/main/resources/assets/projectbench`
  and `python3 art/gui.py src/main/resources/assets/projectbench/textures/gui/project_bench.png`,
  `python3 art/gui_projector.py src/main/resources/assets/projectbench/textures/gui/projection_bench.png`, needs Pillow).


## 0.11.0: planlink, edit mode, take edits
- **Programs inside the jar.** Any computer next to a Projection Bench sees them in `projectbench/`.
  `projectbench/install` copies them onto the computer; `projectbench/install disk` copies them to a floppy (then `disk/install` on a turtle).
- **planlink** (bench computer, wireless modem): reads numbered command lines from `inbox` in its folder on the server
  (`world/computer/<id>/inbox`), answers in `outbox`, writes `state.json` every 30 s, and runs planserver alongside.
  `projectbench/planlink install` makes it start with the computer. Commands: list, shown, status, show, hide, layer, progress,
  items, snapshot, undo, watch, ghost, edit, takeedits, history, zone, waypoint, label, marks, fromlayout, order, build, halt, turtles, say.
- **buildd** (turtle): waits for `build` orders from planlink and runs `build bench <plan>`; `halt` stops it. `buildd install` starts it with the turtle.
- **Edit mode** `/pbplan edit <plan> on|off`: blocks players place or break inside the shown plan change the plan at once (saved within a second).
  The old version is kept in `surveys/history/` first; every change is logged in `projectbench/edits/<plan>.log`.
- **Take edits** `/pbplan takeedits <plan> [save-as]`: everything in the plan's box that changed since edit mode went on (players, turtles, anything)
  goes into the plan, or into a new plan. `/pbplan history <plan>` lists old versions.
- build.lua routes around turtles, mobs and protected blocks in its way instead of stopping.
- For testing only: `config/projectbench/devtest-keeploaded.txt` ("x z" per line) keeps those chunks ticking with nobody online. Leave it absent on real servers.
