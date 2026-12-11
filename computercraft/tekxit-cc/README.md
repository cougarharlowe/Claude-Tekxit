# Tekxit ComputerCraft: base programs, turtle fleet and Turtle Lens

Programs for a Tekxit 3.14 Pi server (Minecraft 1.12.2, CC: Tweaked 1.89.2, Plethora 1.2.3 tested on the
test copy). Claude reads and writes plain files in the computers' folders on the PC
(`world/computercraft/computer/<id>/`), so nothing is opened to the network.

Nothing here is installed anywhere yet. Putting programs into a computer folder on the real server, building the
add-on, or adding a mod each needs the owner's OK.

## What is in here

| Folder | What it is |
| --- | --- |
| `lib/` | Shared code: `json`, `store` (atomic files, config merge), `log`, `proto` (fleet messages), `mailbox` (Claude's requests), `asks` (questions for Claude), `lens` (Turtle Lens wrapper), `screens` (machine screens through Lens Links and Plethora), `capture` |
| `base/` | The base computer: `main.lua` loads the modules in `config.default.lua`; your changes go in `/config.lua` |
| `base/modules/` | `status` (readings, alerts, status.json, history.csv), `rules` (redstone rules with hysteresis), `remote` (Claude's requests), `ae2` (craft, deliver to ender pouch, keep stocked; needs Plethora), `map` (block map from turtles), `fleet` (turtle jobs), `chat` (`!base`, `!claude` in chat; needs Plethora chat recorder), `display` (monitor), `screens` (machine screens in status.json and the `screen` order), `plans` (world plans on a Projection Bench, the `plan` order) |
| `base/adapters/` | One file per machine type: Energy Control info panels, Extreme Reactors reactor and turbine, Draconic reactor and flux gate, AE2 through Plethora, generic energy, fluid and inventory |
| `turtle/` | The turtle agent: `nav` (position saved after every move, safe digging), `safety` (what may be broken), `inv` (fuel, unloading into an ender chest), `worldmap` (what it saw), jobs `dig_box`, `go_to`, `go_home` |
| `apps/` | `ask` (talk to Claude from any computer, mirrored to a monitor) and `note` (leave a note for Claude about a place) |
| `shared/blocks.json` | Block name patterns: natural (may dig), protected (never dig), liquids |
| `planner/plan_room.py` | Turns a room design (`rooms/*.json`) into turtle jobs plus a report; checks the box against the base scan when given one |
| (Turtle Lens) | The add-on source lives in `mods/turtlelens/` on branch `claude/project-thread-v27m5o` |
| `tests/` | `lua5.1 tests/run.lua` from this folder: a fake ComputerCraft and a block-world turtle simulator (102 checks) |

## Talking to the base computer

Claude drops a request into the base computer's `inbox/` folder and reads the answer from `outbox/`:

```json
{ "id": "craft-paper-1", "kind": "craft", "args": { "item": "minecraft:paper", "count": 64, "deliver": "pouch" } }
```

The answer is `outbox/<time>-<id>.json` with `ok`, `result`, `output` and `error`. Kinds (each can be switched off
in `remote.allow`): `ping`, `status`, `action` (switch a named output), `reactor`, `craft`, `deliver`, `stock`,
`job` (queue a turtle job), `fleet` (list, pause, resume, recall, cancel, ping), `map` (blocks the turtles saw in a
box), `lens` (ask a turtle for a picture or scan), `screen` (read or work a machine's screen: ops `list`, `view`,
`move`, `put`, `take`, `button`, `watch`), `plan` (world plans on a Projection Bench: ops `list`, `info`, `show`,
`hide`, `layers`, `progress`, `todo`, `project`, `reload`), and `shell` / `lua` (off unless allowed).

The base computer also writes `status.json` every few seconds and `history.csv` every minute, which is what Claude
reads to follow your progress.

## World plans (Project Bench 0.7)

Claude's plans sit on the server in `world/projectbench/plans/` (`NAME.pbs` or `NAME.schematic`, plus `NAME.json`
with the plan's x y z), already lined up where they go. Put a **Projection Bench** next to the base computer (or on
its wired network) and the `plans` module can turn any of them on and off as ghosts in the world, step through layers
and count what is built:

```json
{ "id": "show-dock", "kind": "plan", "args": { "op": "show", "name": "turtle-dock" } }
{ "id": "dock-left", "kind": "plan", "args": { "op": "todo", "name": "turtle-dock", "limit": 20, "kinds": "missing" } }
```

Shown plans get a progress check every minute (`plans = { every = 60, watch = { ... } }` in `/config.lua`), which
lands in `status.json` under `plans` (done, total, percent, missing, wrong, extra).

## Machine screens

With the Turtle Lens add-on 0.2, the base computer can read and work machine screens with nobody there: through
**Lens Link** blocks next to machines (`lens_link_0:north`) or any machine Plethora wraps. List the machines you
want followed in `/config.lua`:

```lua
screens = { every = 30, watch = { "lens_link_0:north", "ic2_macerator_0" } }
```

Their one-line summaries go into `status.json` under `screens`, and every look also lands in the add-on's live feed
(`world/turtlelens/live/`), which Claude reads and the Energy Control "Claude's View" card shows on a panel.
Turtles do the same with `lens.machine()`, `lens.move()`, `lens.put()`, `lens.take()`, `lens.button()` and
`lens.watch()` on the machine in front of them.

With Turtle Lens 0.3, `lens.place(dir, slot, { facing = "north" })` places any block of the pack facing the way a
plan says (machines are turned until they face right), `lens.rotate(dir, facing)` turns one that is already there
and `lens.facing(dir)` reads it. Without the add-on, `lens.place` falls back to `turtle.place` (facing not chosen).

## Turtles

A turtle needs a pickaxe on one side and an ender modem (or the Turtle Lens) on the other, an ender chest set to
the dump pouch colours in slot 16 (its loot goes into AE2 through an ME Interface or Import Bus on the other ender
chest), and fuel in slot 15. Set its home in `/config.lua`:

```lua
return { home = { x = 252, y = 40, z = 307, f = 2 }, baseId = 5 }   -- f: 0 north, 1 east, 2 south, 3 west
```

It saves its position after every move and carries on after a reboot. It only digs blocks that match `natural`,
never `protected` ones or any block with a tile entity (when `shared/tile_blocks.json` from the Turtle Lens
registry dump is present), and only inside its job's box. Anything else stops it and it reports to the base.

At start it checks its saved position against the Turtle Lens (exact) or GPS, and reports any correction.
Each turtle names itself (Basalt-12, Quartz-7 ...). It reports notable blocks it saw (ores, liquids, machines)
for the block map; `mapSurvey = true` makes it also look up, down and ahead after each move.

## Asking Claude in game

- `ask` on any computer: type a question; it is saved in `asks/<id>.json`. Claude writes `answers/<id>.json`
  (kept short enough for the screen) the next time you message the thread. The answer appears on the screen.
- `!claude <question>` in chat (Plethora chat recorder on the base computer): same, and the answer is said in chat.
- `note pos1`, `note pos2`, `note add dig a 9x9 room here`: notes with a place, in `notes/notes.json`.
  With the Turtle Lens add-on, `/lens pos1`, `/lens pos2`, `/lens note <text>` do the same from chat with no
  computer and no GPS.

## Installing (after the typed OK)

1. Base computer: copy `lib/`, `base/`, `shared/` and `apps/` into its folder and `startup.base.lua` as
   `startup.lua`. Copy `lib/`, `turtle/` and `shared/` into its `fleetcode/` folder too: turtles download their
   programs from the base computer at start (`turtle/update.lua`), so updating the base updates every turtle.
2. Each turtle: copy `lib/`, `turtle/`, `shared/` and `startup.turtle.lua` as `startup.lua` once, plus its
   `/config.lua`.
3. Any other computer or pocket computer: `lib/` and `apps/`.

## Credits

Ideas taken from four open projects (MIT); the code here is our own:

- ClaudeCraft (BigPixelLab): agent-eye screenshots by switching the client camera, notes with marked areas for
  the agent, registry browsing. Became the Turtle Lens photo, `/lens note` and the registry dump.
- turtle-control (PrintedScript, a fork of ottomated's turtle-gambit): a block map built from what turtles
  inspect, turtle names, request ids. Became `worldmap`, `map` and turtle names.
- cc-ai (RareMojo): an in-game chat screen for an AI with the API key kept on the PC. Became `ask`, `asks` and
  `!claude` answers in chat.
- craftos-mcp (craftos-mcp contributors): a CC: Tweaked emulator with a test harness and turtle timing notes.
  The planner's time estimate uses its timing (each move, dig or turn holds a turtle 8 ticks, 0.4 s). It only
  supports Minecraft 1.18.2 and newer, so our tests keep their own small simulator.

## Where this came from

Written by Claude for a private Tekxit 3.14 Pi server. Base-specific room designs and plans are kept out of this
public copy. Run the tests with `lua5.1 tests/run.lua` from this folder.
