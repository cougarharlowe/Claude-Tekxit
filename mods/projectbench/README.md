# Project Bench

A Minecraft 1.12.2 Forge mod for our Tekxit 3.14 Pi server. Survey a build, simulate its fluid
flow on a hologram above the Project Bench, and rebuild it anywhere from a Blueprint that shows
the build as ghost blocks. The survey and ghost parts look and work like Schematica: its screens,
colours, keys and F3 lines are ported from Schematica's MIT-licensed source (see Credits).

Plan: https://claude.ai/artifact/QGqMohwqTNWLTMzAUPDEqY

## Building with Project Bench 0.13.0

1. **Choose a plan.** Hold a blueprint, press **Numpad -** and click **Active plan**. You can
   also bind **Choose active plan** under Options → Controls → Project Bench. Select a shared
   plan or personal blueprint by name and coordinates. Only that ghost is shown locally.
   The guide, pick block, Easy Place and printer follow the selection. Under **All visible plans**
   the printer and Easy Place skip conflicting cells, including air against a block. A personal
   pin follows its inventory slot and survey within that dimension. Moving it to a different
   slot pauses assistance until you reselect it or clear the pin. Disconnecting clears pins.
2. **Check the parts.** New surveys record BuildCraft pipes, AE2 cables and bus parts, and
   Ender IO conduit bundles by item and damage. The material list counts individual components,
   including repeated ones, and credits installed parts. The comparison checks machine facing
   and item variants when exposed by the mod. Unreadable matches are unchecked and create
   no repair job. The system compares component counts. Side assignments, network settings,
   upgrades and facades still need manual inspection. Re-survey older builds for full bundle
   counts. A legacy survey can only check the item it recorded. Keep the native `.pbs` for
   the extra part information.
3. **Preview before printing or sharing.** Search the bench by survey name or author. Hover
   over a result for its full name and dimensions. Select it for a rotating miniature, or
   click **Details** for counts. The **Load** screen filters local files by name. **Preview**
   opens a local copy. Only **Share plan** sends the previewed file to the server.
4. **Follow large builds.** The initial scan works in 16 × 16 × 16 sections. The ghost label says
   *scanning* until all sections are counted. Changes queue the affected sections and shared
   edges. The detailed model limit is 40,000 per ghost. Error highlighting and progress
   checking continue past that limit.
5. **Preview a materials order.** Use `/pbplan preview mill` for a shown plan named
   `mill`. The command covers all layers. It separates confirmed needs from unchecked
   quantities. Load the build area to verify distant cells. For a stock check, run
   `planserver preview mill` on a computer next to a Projection Bench with a wireless
   modem and a running depot. This reads stock and pattern availability without exporting
   items or starting crafts. It estimates the craftable shortfall for confirmed amounts.
   It cannot predict ingredient availability, busy CPUs or subsequent changes to stock.
   `planserver order mill confirmed` rescans and orders only verified needs. The existing
   `planserver order mill` and turtle workflow continue to include unchecked quantities.

Install the same jar on client and server. Update copied programs on your computers,
especially `planserver.lua`, `depot.lua` and `board.lua`, then restart the running programs.
The Projection Bench mounts the new copies under `projectbench/`. Back up custom edits
before using `projectbench/install`, which overwrites installed copies.

For ComputerCraft, `pb.preview("mill")` returns `confirmed` and `unchecked` maps keyed by
`mod:item@damage`. The `unidentified` field counts part holders with no usable item key.
The original `pb.items("mill")` still returns one combined map.
`pb.progress("mill").unverified` counts loaded positions where part identity or a required
facing could not be checked. `unloaded` counts positions outside loaded chunks.

## Finishing a build

1. Hold a printed Blueprint and press **Numpad -**. Click **Guide off** once for **Find errors**,
   again for **Find missing**, and again to switch it off. The guide looks across the visible
   layers of the active plans. It outlines one nearby target through
   walls and shows the survey, coordinates and action in the HUD. Gold marks a repair or an
   extra block. Cyan marks an empty spot. It rechecks twice a second within 128 blocks or
   your configured preview range, whichever is smaller. It never modifies the build.
2. Choose **Materials**. Search for an item name or registry ID, or type a mod name such as
   `minecraft`. Click **All items** to show **Shortages**. The sort button cycles through
   name, total amount and largest shortage first. **Recount** refreshes immediately.
3. **Correct / Total** counts material units in your selected layers. **Held** includes the
   offhand. **Adjust** means an installed item can be reused, such as a stair facing the
   wrong way. **Unchecked** covers unloaded cells, positions outside build height, another
   dimension or unreadable part and facing data. Missing quantities exclude unchecked units. An unplaced blueprint lists the
   supplies for the whole selected area. Creative players have no shortages.
4. **Save to file** writes the displayed totals to `projectbench/dumps/projectbench-materials.txt`.
   In Shortages mode **Save shortages** writes the displayed shopping quantities to
   `projectbench/dumps/projectbench-missing.txt`. Both respect your search and replace the
   previous export of that type.

Bind **Cycle guide** and **Open held blueprint materials** in Options → Controls → Project Bench.
The guide also works without a blueprint in hand, including on server-shared builds. The
preview toggle hides all local ghosts and pauses their placement assistance until restored.
The guide starts off when you join a server.

See [the review and test notes](REVIEW.md) for known limits and validation details.

## Items

| Item | Recipe (ore dictionary names, change with CraftTweaker) | What it does |
|---|---|---|
| Project Bench | hardened glass x3, advanced circuit x2, diamond gear, steel x2, redstone block | Screen: pick a saved survey, print it to a Blueprint. Later: hologram, flow simulation. |
| Projection Bench | hardened glass, advanced circuit x2, diamond gear, steel x2, glowstone | Half-height projector. Right-click: pick a saved survey and it shows above the bench as a turning 3D hologram. Settings: on/off, block colours or hologram blue, size (1-8 blocks), turn (15° steps, Shift 90°), spin (off/slow/fast), layers (cut-away view), height. Everyone nearby sees the same hologram. |
| Surveyor's Tool | diamond, basic circuit x2, compass, steel | Right-click a block: red point. Sneak + right-click: blue point. Right-click the air (or Numpad *): save screen. Sneak + right-click the air: clear. |
| Blank Blueprint | paper x4, blue dye x4, basic circuit | Printed into a Blueprint at the bench (printing also costs 1 basic circuit per 4,096 blocks; free in creative). |
| Blueprint | printed at the bench | Right-click a block: place its ghost there (right-click again to move). Sneak + right-click: turn. Right-click the air (or Numpad -): control screen. |
| Planning Document | paper x3, blue dye (shapeless) | A plan of machines and pipes, like the refinery map page. Right-click: open the map screen and edit it. |
| Planning Bench | paper x2, blue dye, planks x4, basic circuit | Drafting table. Right-click with a Planning Document: lay it on the bench. Right-click: open it on the map screen. Sneak + right-click with an empty hand: take it back. Edits save themselves a moment after you make them. |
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

- **Printer** (control screen button or the Toggle Printer key): places blocks from active ghosts in
  reach from your inventory, facing the right way (Schematica's placement rules), copies sign text
  and command block commands, swaps items into the allowed hotbar slots, and in creative can break
  blocks in the way. Settings as in Schematica: placeDelay, timeout, placeDistance, placeInstantly,
  destroyBlocks, destroyInstantly, placeAdjacent, swapSlots.
- **Load** (Numpad /): pick a `.schematic` (Schematica, MCEdit, WorldEdit), a structure block `.nbt`
  or a `.pbs` from `.minecraft/schematics`. Preview it and choose **Share plan** to show it
  on the server where you stand or at its own corner. Uploads keep existing surveys and add a suffix such as `-2` to the new copy.
  Server limits: loadEnabled, playerQuotaKilobytes. Files dropped into the server's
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
  layer number, Hide / Show, Move here, Flip, Rotate (hold Shift to reverse), Materials,
  Guide and Printer.
- **Materials** shows selected layers, supplies and shortages. See the 0.12.0 instructions above.

### The map screen (Planning Document, Planning Bench, Simulation Station)

The refinery map page in game, folded into menus so the plan gets the room:

- **Top bar:** plan name, **Map** / **Flow chart** tabs, **Totals ▾** (a drop-down with mB/t and
  per hour, made, used and net for each fluid, item and power; its last line opens the parts list,
  every machine and every block of pipe the plan takes to build), **Done**.
- **Headline:** "Distiller B sets the pace", and a red **N bottlenecks ▾** drop-down that jumps to
  each one.
- **Toolbar:** **Add ▾** (opens the machine list on the left, folded by group; hover a name for
  what it is; the search field finds a machine by its name or by what it can do, so "lava" offers
  a pump and a source already set to lava), **Move**, **Pipe** with its tier drop-down while it is
  on (BuildCraft cobblestone to diamond, wooden, void, or another mod's pipe with no limit),
  **Erase**, **Turn** (R), **Undo** (Ctrl+Z), **Plan ▾** (counts, Load a ready-made plan, Undo,
  Redo, Clear). On a narrow screen the last ones fold into **More ▾**. Right side: **Turn map ↻**
  (V; the N dial in the corner always points north), **View ▾** and **Fit**.
- **View ▾:** machine names, flow numbers, "What the shapes mean" (a legend), turn, zoom, fit,
  "Keys and mouse" (every key of this screen), and **Text and button size** (same as the game,
  smaller, smallest). On GUI scale 3 or more the screen draws one step smaller than the game so the
  map and chart have room. At a Simulation Station it also turns or slowly spins the 3D projection
  over the station.
- **Moving a machine** (drag it, Shift + arrow keys, Turn, or a new size) takes its pipes along:
  their ends are laid again around other machines, and other pipes go around the machine. Esc in the
  middle of a drag puts it back.
- **Pipes:** click a machine or pipe, then the one it should join. The way and its number of blocks
  show before you click; it keeps a block away from other pipes where it can, because BuildCraft
  pipes join what they touch. A click on a free block fixes a corner there; dragging draws block by
  block. Joining a pipe makes a junction, and where pipes lie over each other it takes the one that
  fits. "Lay again" in a pipe's details finds a new way for it. When the branch at a junction goes,
  the two halves become one pipe again.
- **Copies:** Q, a middle click or Copy in the details picks a machine up with its settings; the next
  click places it with the next name in the row (Cooler 1, Cooler 2). Hold Shift to place several.
  On a pipe, Q takes its type for the Pipe tool.
- **Saving:** edits save themselves a moment after the last one ("Saved" in the top bar), so a crash
  or a server stop doesn't lose them. If someone else changes the plan on the same bench, you see it.
- **Which is which:** every machine has its name beside it (or inside when it fits; names never
  cover another machine or name, zoom in to see the crowded ones), heat exchangers are orange with
  arrows in the flow direction, distillers have a thick border, engines are grey, tanks take the
  colour of what they hold, bottlenecks get a red marker off their corner. Pipe numbers sit where
  they don't cover anything.
- Click a machine or pipe for its details panel on the right (mode, settings, on/off, name, copy; ×
  closes it). For a bottleneck it says what a fix really gives, worked out on a copy of the plan ("A
  second one beside it lifts this from 1.88 to 2.14 mB/t. After that Water in sets the pace."), with a
  button that adds the second machine or the faster pipe. A source that gives all it has counts as a
  bottleneck too, so "Nothing is holding the flow back" means just that.
- **Flow chart** (Tab): left to right in the order things flow. Every line has its own lane, so none
  runs through a machine or on top of another; where two cross, one goes over the other. Pointing at
  a machine lights up its own lines and dims the rest. Fit shows the whole chart, a second press goes
  back to a size that reads well; the wheel moves along it, Ctrl+wheel zooms.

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
gradlew.bat checkBlueprints # Java 8 regression checks, also run as part of build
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
