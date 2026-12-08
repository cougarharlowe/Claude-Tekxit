# Project Bench

A Minecraft 1.12.2 Forge mod for our Tekxit 3.14 Pi server. Survey a build, simulate its fluid
flow on a hologram above the Project Bench, and rebuild it anywhere from a Blueprint that shows
the build as ghost blocks (the core ideas of Schematica, written from scratch here).

Plan: https://claude.ai/artifact/QGqMohwqTNWLTMzAUPDEqY

## Items

| Item | Recipe (ore dictionary names, change with CraftTweaker) | What it does |
|---|---|---|
| Project Bench | hardened glass x3, advanced circuit x2, diamond gear, steel x2, redstone block | Stage 1: lists saved surveys. Later: screen, hologram, flow simulation, blueprint printing. |
| Surveyor's Tool | diamond, basic circuit x2, compass, steel | Right-click a block: corner 1. Sneak + right-click: corner 2. Right-click the air: name and save. Sneak + right-click the air: clear. |
| Blank Blueprint | paper x4, blue dye x4, basic circuit | Printed into a Blueprint at the bench (printing also costs 1 basic circuit per 4,096 blocks). |
| Blueprint | printed at the bench | Stage 2: place it to show the build as ghost blocks. |

Surveys are saved on the server in `world/projectbench/surveys/NAME.pbs` (gzip NBT: palette of
registry name + meta, one index per block, tile entity data with relative positions).

## Stages

1. Build tools, Surveyor's Tool, survey saving, bench block, items, recipes. **(this)**
2. Bench screen: pick a survey, print a Blueprint (costs circuits). Blueprint placement as ghost
   blocks: move, rotate, mirror, layers, colours for missing / wrong / extra blocks, material list.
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
