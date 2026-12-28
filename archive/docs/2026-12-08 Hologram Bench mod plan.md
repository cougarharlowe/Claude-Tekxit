# Hologram Bench mod: plan and questions

Dec 8, 2026 · Cougar  Harlowe

**In short:** a new Tekxit mod with one block, the Hologram Bench. It floats a rotatable 3D hologram of a planning map above itself, drawn the way the refinery map page draws it (pipes in their fluid colours, machines as labelled boxes, red bottleneck markers). You edit the plan on the bench's screen, the same way the web editor works (drag machines, draw pipes and connections, pick a height layer), and a totals table at the top shows inputs and outputs in mB/t and per hour. When a plan is ready you print it to a Blueprint item, and the blueprint shows the build as see-through ghost blocks in the world, like Schematica, so you build along it. Nothing is built yet; this is the plan, and seven questions at the end decide the details.

## Decisions (Cougar, Dec 8)

- **Surveyor's Tool** does Schematica's job: mark two corners (x y z), save every block in the box. Take it to the **Project Bench** to see the build as a hologram and simulate the flow rate through the whole project, like the refinery map's totals table.
- **Schematics** are saved and can be placed anywhere as a ghost hologram, like Schematica, so a build can be replicated and you can see how to build it.
- **Printer** (auto-building) is kept for later, under Ideas.
- **Expensive:** the bench and the tool cost advanced and basic circuits, and **every blueprint costs circuits** (1 per blank blueprint, plus 1 basic circuit per 4,096 blocks when printing).
- **Build tools run on the host PC** (the standard 1.12.2 template, downloads OK'd); the source lives in the Claude-Tekxit repo. Builds, tests and the dev game run only on the PC, nothing on GitHub.
- The rest uses my picks: edit on the bench screen first, BuildCraft refinery parts and Railcraft tanks first, the map page's look.
- Core Schematica ideas taken over (written fresh, no Schematica code: its licence is non-commercial share-alike): save a box by corners; palette of block names so a schematic works in another world; place, move, rotate and mirror the ghost; a layer view; colours for missing, wrong and extra blocks; a material list against your inventory.

## What you get in game

### 1. The Hologram Bench (block)

- A table-height block. Above it hangs the hologram: a floating 3D model of the current plan, about 2 to 4 blocks wide, scaled to fit.
- **Rotate and zoom:** sneak + scroll wheel rotates it, scroll alone zooms, and a small button row on the bench screen offers top-down, side and isometric views. Each player sees their own rotation, so two people can look from different angles.
- **Height layers:** a slider fades every layer except the one you pick, like the map page's Height selector.
- **Look:** the map page style: pipes as coloured lines in their fluid's colour (oil brown, lava orange, gaseous fuel blue, water cyan), heated fluids with an orange or red glow, machines as labelled boxes, tanks as big tinted squares, bottlenecks as red circles with a number. Hover a part in the hologram to see its stats floating beside it.

### 2. The plan editor (bench screen)

Right-click the bench to open a full-screen editor that works like the web editor:

- Top-down grid, one square per block, with a height selector.
- A parts palette on the side: BuildCraft pipes by type (cobblestone, stone, gold, diamond, void, wooden), distiller, heat exchanger, the engines, Railcraft tanks, and plain blocks.
- **Drag and drop** parts, rotate them with R, draw pipe runs by dragging (they join up automatically), and **draw connections** between machines (the flow chart lines), each tagged with a fluid and a rate.
- Select a box, copy, paste, delete, undo and redo.
- A small 3D preview in the corner that you rotate with the mouse, so you see the result while you edit.
- **The totals table at the top**, exactly the shape you asked for on the map page: for each fluid, mB/t and per hour in and out, with the notes column ("burned by distiller engines", "gas left for your tanks", "your tanks are full"). It's worked out from the recipes and the pipe limits of the parts on the plan, so a too-thin cobblestone pipe or an overloaded distiller shows up as a red bottleneck before you build anything.

### 3. Scan what's already built

A Survey mode on the bench: you mark two corners and the bench reads every block in that box into a plan (the same kind of scan the thread did for your refinery on Dec 7). So you start from your real refinery, move things around in the hologram, and see whether the new layout fixes distiller B.

### 4. Blueprints (ghost blocks)

- On the bench, "Print blueprint" writes the plan to a Blueprint item (a piece of paper with the plan's name).
- Right-click the ground with it to place the ghost: see-through blocks show where everything goes. Sneak + right-click rotates it, arrow keys nudge it one block. It stays put until you pick it up again.
- Colours: **blue** ghost = still to build, **red** = wrong block there, **no ghost** = built correctly. A layer button shows one height at a time so the ghosts don't cover each other.
- A material list on the blueprint's screen: what you still need, and what's in your inventory already.
- Ghosts are only drawn for the player holding or having placed that blueprint; other players don't see them unless they have a copy.

### 5. Share plans with the web editor

Plans save as small JSON files. The bench can export a plan to the server's plans folder and import one from there, in the same format as the web editor on the refinery map page. So you can sketch in the browser at work and load it at the bench at home, or the other way round.

## How it's built

- **A new mod of our own**, separate from the fix mod (Tekxit Homebrew Fixes). The fix mod is server only; this one draws things on screen, so it has to be on every player's game too. Friends need the same jar to join, added to the homebrew zip.
- **Minecraft 1.12.2, Forge 14.23.5.2860**, Java 8, like the rest of the pack. It reads other mods' blocks by their names only (buildcraftfactory:distiller and so on), so it doesn't depend on BuildCraft's code and keeps working if BuildCraft is updated.
- **Plans are saved in the world's data folder**, one file per plan, plus the JSON copies. Adding the mod never changes existing blocks. If it were ever removed, only the benches would vanish.
- **Hologram drawing:** each plan is turned into a cached 3D model once and redrawn from the cache, and rebuilt only when the plan changes, so it costs next to nothing per frame. Plans are capped (for example 64 × 32 × 64 blocks) to keep it that way.
- **Ghost blocks:** drawn with the real block models made see-through, the way Schematica does it; parts whose model can't be drawn that way (some BuildCraft pipes) fall back to a coloured box.
- **Multiplayer:** the server owns the plans and sends them to players who open the bench. Two people editing the same plan see each other's changes; the last edit wins.
- **Rates and recipes:** a data file lists each machine's recipes and each pipe's limit. It starts with the BuildCraft refinery (distiller, heat exchanger, engines, pipes) and Railcraft tanks; more mods can be added to the file later without code changes.

### Build tools

The fix mod was built on your PC with javac alone, against Minecraft's scrambled names, with no downloads. That's fine for small patches but very slow for a mod with screens, models and rendering. The better route is the standard 1.12.2 modding setup (the maintained CleanroomMC / RetroFuturaGradle template), which needs a one-time download of the build tools and Minecraft's development files. That download needs your typed OK. It could run on your PC, or on GitHub from the Claude-Tekxit repo, which would also keep the source safe and build the jar for you.

## Build stages

Each stage is tested on the staging server and the test client only. The live server, your Technic install and the world stay untouched until you type that a stage goes live.

1. **Setup and the Surveyor's Tool** (source written Dec 8, first build on the PC next): build tools, the Surveyor's Tool (corners, a box drawn in the world, saving with a name), the bench block listing saved surveys, Blank Blueprint, recipes, our own textures.
2. **Blueprints as ghost blocks:** the bench screen picks a survey and prints a Blueprint (costs circuits). Place it anywhere; move, rotate, mirror; one layer at a time; blue = to build, red = wrong block, pink = should be air; material list against your inventory.
3. **Hologram above the bench:** the survey as a rotatable 3D model in the map page's style, with height layers and hover stats.
4. **Flow simulation:** mB/t and per-hour totals and red bottlenecks, using the flow rules from the refinery planner (model.js) ported to Java. Checked against your real refinery's numbers.
5. **Editor on the bench:** drag and drop parts, draw pipes and connections, undo, then save as a new schematic.
6. **Web editor link:** import and export the refinery-blueprint file the PC planner already writes.
7. **Go live:** after you've played it on the test copy, the jar goes on the real server, your game and the friends' zip, only on your typed OK.

Stages 2 to 4 are the core; 5 to 7 can come in whatever order you want.

## Things to watch

- **Friends must have the jar.** Like any mod with things on screen, a player without it can't join. One more jar in the zip.
- **Frame rate:** a huge plan or a big ghost blueprint could cost frames. The size cap and the cached model handle that; stage 2 measures it.
- **Other mods' models:** a few blocks may not draw well as ghosts and get a coloured box instead.
- **Accuracy of the rates:** the numbers are as good as the recipe file. The refinery map's numbers were checked against your real refinery, so stage 4 checks the bench's table against those.
- **Overlap with the web editor:** the refinery map page and its web editor stay in the questline thread. This mod reuses their look and their file format rather than making a second version.

## Questions for you

Answered Dec 8, see Decisions at the top.

### Ideas for later

- **Printer:** builds a blueprint by itself from a chest or AE2 network.
- Editing by pointing at the floating hologram in the world.
- Parts from every mod in the pack (Thermal ducts, Ender IO conduits, IC2 machines).
- Export to Schematica's .schematic file for sharing outside the server.
