# Project Bench

A Minecraft 1.12.2 Forge mod for our Tekxit 3.14 Pi server. Survey a build, simulate its fluid
flow on a hologram above the Project Bench, and rebuild it anywhere from a Blueprint that shows
the build as ghost blocks (the core ideas of Schematica, written from scratch here).

Plan: https://claude.ai/artifact/QGqMohwqTNWLTMzAUPDEqY

## Items

| Item | Recipe (ore dictionary names, change with CraftTweaker) | What it does |
|---|---|---|
| Project Bench | hardened glass x3, advanced circuit x2, diamond gear, steel x2, redstone block | Screen: pick a saved survey, print it to a Blueprint. Later: hologram, flow simulation. |
| Surveyor's Tool | diamond, basic circuit x2, compass, steel | Right-click a block: corner 1. Sneak + right-click: corner 2. Right-click the air: name and save. Sneak + right-click the air: clear. |
| Blank Blueprint | paper x4, blue dye x4, basic circuit | Printed into a Blueprint at the bench (printing also costs 1 basic circuit per 4,096 blocks). |
| Blueprint | printed at the bench | Right-click a block: place its ghost there (right-click again to move). Sneak + right-click: turn. Right-click the air: controls and material list. Arrow keys / Page Up / Page Down move it, [ ] step through layers. |

Ghost colours: see-through block = still to build, red = wrong block, orange = right block facing
the wrong way, pink outline = something in the way, nothing = done. Ghosts show for every placed
blueprint in your inventory and are rebuilt only when a block inside them changes.

Surveys are saved on the server in `world/projectbench/surveys/NAME.pbs` (gzip NBT: palette of
registry name + meta, one index per block, tile entity data with relative positions).

## Stages

1. Build tools, Surveyor's Tool, survey saving, bench block, items, recipes. (0.1.0, built)
2. Bench screen: pick a survey, print a Blueprint (costs circuits). Blueprint placement as ghost
   blocks: move, rotate, mirror, layers, colours for missing / wrong / extra blocks, material list. **(0.2.0, this)**
3. Hologram above the bench: rotatable 3D view of a survey in the refinery map's style.
4. Flow simulation: mB/t and per-hour totals for BuildCraft refinery parts and Railcraft tanks,
   bottlenecks in red (rules ported from the refinery planner's model.js).
5. Editor on the bench: drag and drop parts, draw pipes and connections, undo.
6. Import and export plans to the web refinery editor.
7. Go live (only after the owner types OK in the project thread).

Ideas for later: printer (builds a blueprint from a chest or AE2), editing by clicking the
floating hologram, parts from every mod in the pack.

## Building (on the host PC)

Needs a Java 17+ JDK to run Gradle (Java 21 recommended); Gradle compiles the mod for Java 8.

```
cd mods\projectbench
gradlew.bat build          # jar in build\libs\projectbench-<version>.jar
gradlew.bat runClient      # dev game with only this mod
gradlew.bat runServer      # dev server with only this mod
```

Build scripts come from CleanroomMC's TemplateDevEnv (MIT, see LICENSE-TEMPLATE-MIT).
Textures are our own.
