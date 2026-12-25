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
| Planning Bench | paper x2, blue dye, planks x4, basic circuit | Drafting table. Right-click with a Planning Document: lay it on the bench. Right-click: open it on the map screen. Sneak + right-click with an empty hand: take it back. Edits save themselves a moment after you make them. |
| Simulation Station | hardened glass, advanced circuit x2, gold gear, steel x2, redstone | Put a Planning Document in and the plan floats above it in 3D: machines as glowing boxes, pipes in the colour of what they carry with the flow running along them, bottlenecks pulsing red, the headline on top. Look at a machine for its name and numbers. Right-click: the map screen with the numbers (read-only); its View menu turns or spins the 3D view. |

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
   with the plan in 3D and the flow running. **(0.5.0, this)**
5. Editor: the refinery map page on the Planning Bench, drag and drop machines, draw pipes,
   undo, ready-made refinery plan. **(0.5.0, this)**
6. Import and export plans to the web refinery editor.
7. Go live (only after the owner types OK in the project thread).

Ideas for later: printer (builds a blueprint from a chest or AE2), editing by clicking the
floating hologram, parts from every mod in the pack.

## Building (on the host PC)

Gradle 9.7 with RetroFuturaGradle 2.0.3 needs Java 25 to run; it compiles the mod with a Java 8 toolchain.

```
cd mods\projectbench
gradlew.bat build          # jar in build\libs\projectbench-<version>.jar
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
