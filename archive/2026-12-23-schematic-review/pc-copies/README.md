# Turtle builder and plan schematics (2026-12-10)

One plan file (JSON) makes everything:

```
python -I plan2build.py <plan.json> <outdir>
```

| output | what it is |
|---|---|
| `<name>.schematic` | the exact blocks, for Schematica (ghost blocks in the world) |
| `<name>-highlight.schematic` | each room's shell in its own stained-glass colour, to judge where rooms go |
| `<name>-placement.txt` | the corner to type into Schematica's Move screen, and the turtle start |
| `<name>.plan` | the turtle job for `build.lua` |

The generator warns when a room has no door. A room with no air path back to the turtle's start would wall the turtle out. See the docstring in `plan2build.py` for the plan format. Shapes are box, ellipse and poly (any footprint). Materials are `modid:block[:meta][>facing]`.

## Turtle (`build.lua`)
- **Turtle:** a CC: Tweaked mining turtle. Slot 16 holds an Ender Storage chest (the supply colours). A wireless or ender modem is optional.
- **Order:** it builds bottom-up, and it places each block from above, below or the side, whichever it can reach.
- **Rims first:** within a layer, rim cells that can only be reached from the side go first.
- **Machine facing:** a machine with `>north` etc. is placed from above, with the turtle turned so the machine faces that way, or from the cell in front of it.
- **Where it digs:** it only enters or digs cells that the plan marks as air or as a block, or cells in the travel boxes. It never touches cells marked `-`. It only digs natural blocks; anything else stops it, with the reason in `<name>.log`.
- **Supplies:** it takes items from the supply ender chest, sized for the rest of the current layer, and asks for coal when its fuel is low.
- **Asking for items:** with a modem, it sends `need` messages to `depot.lua`. Without a modem, it logs and prints "waiting for: …".
- **Resuming:** it saves its position to `<name>.pos` after every move. Running the same command again after a restart carries on from there.

## Depot (`depot.lua`, needs Plethora)
- **Setup:** wired modems on an ME Interface and on the supply ender chest, plus a wireless or ender modem on the computer.
- **What it does:** it exports exactly what the turtles ask for from the ME system into the chest. `depot craft` also starts AE2 crafting jobs.
- **Logging:** every turtle report goes to `depot.log`.

## Tests
`sim_build.lua` runs `build.lua` in the offline mock world (from the base scan), using `..\sim\Sim.class` and the CC: Tweaked jar.

The test plan `test-brain.json` has an elliptical brain room, a polygon annex with a doorway, and a north-facing furnace. Result:
- all 2,750 planned cells are right, and nothing outside the plan changed;
- the furnace faces north;
- it made 9 supply requests and burned 64 coal, then came back home.

**Not tested in game yet:**
- how real mod machines choose their facing when a turtle places them;
- AE2 cable parts;
- the peripheral name the Ender Storage chest gets under Plethora.

## Building straight from the shown plan (Project Bench 0.9.0)

- Bench computer: `planserver` (Projection Bench + wireless modem next to it).
- AE2 computer: `depot` (unchanged setup). It now also takes whole-plan orders and has AE2 craft what is short.
- Turtle: `build bench <plan>` (GPS) or `build bench <plan> x y z facing`. It gets the plan as shown in the
  world, orders everything it still needs, then builds as `build <planfile>` does. Inside the plan's box it
  never touches cells the plan leaves alone; on the way there it digs natural rock only.
- `planserver order <plan>` orders by hand; `planserver need <plan>` lists what is still needed.
- Tests: `sim_bench.lua` (turtle from the bench, brain-test: 2,750 cells, 0 wrong, nothing outside changed);
  `sim_build.lua` (file plans, unchanged result); `sim_planwatch.lua` (alerts).
- `build.lua.bak-file-only` is build.lua before this change.

## 0.10.0 additions

- `board` (command deck: monitor + wireless modem), `goto <waypoint>` (turtles), planwatch now also shows
  the server's alerts (drift watch, no-dig zones). planserver snapshots a plan before a turtle starts on it
  and gives turtles the no-dig zones.
- Tests: `sim_bench.lua` now has a no-dig zone across the plan (175 cells, none touched);
  `sim_board.lua` (mock 60 x 20 monitor); `sim_goto.lua` (flies over an 11-high wall).
