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

### Screens (Schematica layouts)

- **Save** (Surveyor's Tool): Red point / Blue point buttons move a point to where you stand, X Y Z
  fields set them exactly, ON/OFF shows or hides the selection box, name + Save stores the survey.
- **Control** (Blueprint): Move blueprint X Y Z fields; Unload; ALL / Layers / All below with the
  layer number; Hide / Show; Move here; Flip (West or North axis); Rotate (Up or Down; Shift turns
  the other way); Materials; Printer (off, for a later stage).
- **Materials**: every block the build needs with placed/total, Available and Missing from your
  inventory, Sort by name or amount, Save to file (`.minecraft/projectbench/dumps`).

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
   hologram look). **(0.4.0, this)**
4. Flow simulation: mB/t and per-hour totals for BuildCraft refinery parts and Railcraft tanks,
   bottlenecks in red (rules ported from the refinery planner's model.js).
5. Editor on the bench: drag and drop parts, draw pipes and connections, undo.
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
- Textures are our own, drawn by the scripts in `art/` (`python3 art/textures.py src/main/resources/assets/projectbench`
  and `python3 art/gui.py src/main/resources/assets/projectbench/textures/gui/project_bench.png`,
  `python3 art/gui_projector.py src/main/resources/assets/projectbench/textures/gui/projection_bench.png`, needs Pillow).
