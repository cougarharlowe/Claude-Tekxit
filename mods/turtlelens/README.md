# Turtle Lens (Forge 1.12.2 add-on for CC: Tweaked 1.89.2)

Lets ComputerCraft programs, and Claude reading the files on the PC, see through a turtle.
Version 0.3.0, source only: not built or tested in a game yet. 0.2 added machine screens: a computer can read and
work a machine's GUI with nobody there, through a turtle, a Lens Link block or Plethora, and Energy Control
info panels show the same screens. 0.3 adds placing any block of the pack facing the way a plan says.

## The Lens Modem upgrade

Craft a **Turtle Lens** (glass panes around an eye of ender, an ender modem below) and craft it onto a turtle like
a modem. It is a full ender modem (`peripheral.getType` says `modem`, so rednet works), so a mining turtle keeps
its pickaxe on the other side. Extra methods:

| Method | Gives |
| --- | --- |
| `lensPose()` | `{ x, y, z, f, facing, dim, fuel }`: the turtle's true position from the server (f: 0 north .. 3 west) |
| `lensLook([range])` | the first block straight ahead: `{ distance, name, meta, tile, liquid, x, y, z }` |
| `lensScan([radius])` | every non-air block within radius (up to 8): a list of `{ x, y, z, name, meta, tile, liquid }` |
| `lensSketch([opts])` | a picture drawn on the server from block colours: works with nobody online. Saves `world/turtlelens/<id>/<time>-sketch.png` and a `.json` with the block name and distance behind every pixel. Options: `width` 96, `height` 64, `fov` 70, `range` 48, `yaw` (turn right, degrees), `pitch` (up), `scale` 4, `blit` (also return rows for `monitor.blit`, one pixel per character) |
| `lensPhoto([opts])` | a real rendered picture. Returns an id; the turtle gets `lens_photo(id, true, path)` or `lens_photo(id, false, why)`. Needs a player named in `photoPlayers` online within about 110 blocks, whose own game has photos allowed. Options: `width` 640, `height` 360, `fov`, `yaw`, `pitch` |
| `lensInfo()` | version and limits |

A photo borrows that player's view for about four frames (the screen flickers to the turtle's view and back;
an action-bar line says a turtle took a photo). It is off until the player turns it on with the **Turtle Lens**
key (Controls menu, unbound by default) or `allowPhotos=true` in their game's `config/turtlelens.cfg`.
Sketches are spread over several ticks (`sketchRowsPerTick`, default 6 rows) and limited by `cooldownSeconds`.

## Machine screens (0.2)

The lens opens a machine's screen the way a player would (a right-click with an empty hand) but with a stand-in
player that has no client, reads it, and closes it again. The result is the same table everywhere:

```lua
{ block = "ic2:te", name = "Macerator", x, y, z, dim, time, by,
  tile = "...", energy = { stored, capacity }, tanks = { ... }, inventory = { slots, used },
  numbers = { progress = 120, energy = 400, ... },          -- the machine's saved numbers (showSavedNumbers)
  screen = { open = true, mod, guiId, title, container,
             slots = { { slot, x, y, item, meta, count, label }, ... },   -- the machine's slots only
             bars = { { id, value, name }, ... }, progress = 40 } }        -- window bars, progress guess in %
```

Three ways in:

| From | Methods |
| --- | --- |
| A turtle with the Lens Modem | `lensMachine([dir])`, `lensMachineMove(dir, from, to[, count])`, `lensMachinePut(dir, turtleSlot, slot[, count])`, `lensMachineTake(dir, slot, turtleSlot[, count])`, `lensMachineButton(dir, id)`, `lensWatch(dir[, seconds[, everyTicks]])`, `lensUnwatch()`. `dir` is `front`, `up` or `down`; the turtle's own inventory is the buffer. |
| A **Lens Link** block (any computer, wired modem or side) | `view(side)`, `sides()`, `move(side, from, to[, count])`, `put(side, bufferSlot, slot[, count])`, `take(side, slot, bufferSlot[, count])`, `button(side, id)`, `watch(side[, seconds[, everyTicks]])`, `unwatch()`, `buffer()`. The link touches machines on its six sides and has a 9-slot buffer that hoppers and pipes can fill or empty. Recipe: Turtle Lens on top, iron ingot, chest, iron ingot across the middle, comparator below. |
| Plethora (any machine it wraps) | `getScreen()`, `screenMove(from, to[, count])`, `screenButton(id)`, `screenWatch([seconds[, everyTicks]])`. For putting items in or taking them out, use Plethora's own `pushItems` / `pullItems`. |

Slots are numbered as the screen numbers them (the player's inventory part is left out). A refused action returns
`nil` and the reason (slot empty, item doesn't fit, screens turned off, block on the denylist). Every screen is
closed after each call, and anything the stand-in player was left holding goes back to the buffer or drops at the
machine's face, so items are never lost.

Never clicked: blocks on `screenDenylist` (jukebox, note block, bed, comparator, command blocks, signs, ender chest,
spawner, portals, every ComputerCraft block, multipart blocks, our own blocks; add more with `modid:block` or
`modid:*`), blocks with no tile entity, and unloaded chunks. Buttons use Minecraft's standard button message
(`enchantItem`), which covers vanilla and many mods but not machines that send their own packets.

## Placing blocks facing the right way (0.3)

Plain `turtle.place()` already places almost every block in the pack, machines included, but a machine then
faces wherever the turtle happened to look. The Lens Modem adds:

| Method | What it does |
| --- | --- |
| `lensPlace(dir, slot[, opts])` | Places the item in `slot` (1-16) on the `front`, `up` or `down` side. `opts.facing` = `north`, `south`, `east`, `west`, `up` or `down`: where the block's front should point. `opts.top = true` for the upper half (slabs, stairs, trapdoors). `opts.against` = the side it should stick to (torches, levers, seeds on farmland: `against = "down"`). `opts.face` = the face to click when adding to a block already there (an AE2 part onto a cable). `opts.sneak = true`. Returns `{ name, meta, x, y, z, item, used, wanted, facing, facingOk, facingKnown, facingFrom, rotated }` or `nil, reason`. |
| `lensRotate(dir, facing)` | Turns a block that is already there, the way a wrench does. |
| `lensFacing(dir)` | Which way a block faces, and where that was read from (`state:facing` or `machine:getFacing`). |

How it works: a stand-in player stands where the block's front should point and uses the item, so the block's
own placement rules, Forge's place events and protection mods all apply. Most machines face the player who placed
them, so most come out right first time. If the block reports another facing (any facing property of its block
state, or a machine's `getFacing()`), it is turned with `Block.rotateBlock` and checked after every turn, at most
`maxTurns` times. `facingOk = false` means it could not be turned to that side; `facingKnown = false` means the
block does not say which way it faces, so check it by eye once.

Never placed or turned: `placeDenylist` (command blocks, structure blocks, barrier, bedrock, spawners, end portal
frames) and ComputerCraft blocks. Buckets and fluid containers stay with `turtle.place()`.

`world/turtlelens/registry/placeable.json` (written at server start and by `/lens registry`) lists, for every block
state of the pack (`modid:block:meta`), the item that places it (`item`, `itemMeta`), whether that is the block's
own item or another one (`how`: `block` or `item`, e.g. doors, beds, redstone, pipes), and which property says
where it faces. Turtle builders use it to turn a schematic into a shopping list for AE2.

## What each screen means: the screen guide (0.4)

`lensMachine` now says what a machine's screen means, not just its raw numbers:

- each slot gets a `role`: input, fuel, output, battery, upgrade, fluid container, storage, tool or special input;
- bars get names (`cookTime`, `energy`, ...) and, where the pair is known, `progress` in %;
- `meanings` says what each saved number is ("stored energy", "work done on the current item", "which way it faces", ...);
- `fields` lists the values that IC2-style screens keep in step, read straight from the machine;
- `known` is true when the guide has an entry for that screen.

The guide is built from three layers, and later layers win:

1. `assets/turtlelens/screens/guide.json` in the jar: about 500 screens and machines of Tekxit 3.14 Pi, made by a sweep;
2. `world/turtlelens/sweep/learned.json`: from a sweep run on that world;
3. `world/turtlelens/screens-guide.json`: hand fixes, in the same format.

Entries are keyed by screen container class, or by block id for machines with no screen. `/lens guide reload` reads them again.

### `/lens sweep` (operators, test copies only)

`/lens sweep start <x> <y> <z>` tries every block of the pack that holds data, one per tick, at that spot. It places the block, fills its energy, and looks at it the way a lens turtle does. It also tests which items each slot takes, and matches the bars to the screen's own fields, the stored energy or the saved numbers. Then it removes the block.

Results go to `world/turtlelens/sweep/`:

- `results.jsonl`;
- `summary.json`;
- `learned.json`.

Two more commands control a sweep:

- `/lens sweep resume <x> <y> <z>` skips the block that was in progress when a server crashed, and records it as a crash.
- `/lens sweep stop` and `/lens sweep status` do what they say.

`tools/make_guide.py <results.jsonl> <out>` (in this folder) turns the results into the jar's guide.json. It also writes a readable `machines.md` and `machines.csv`.

## Energy Control cards (0.2)

With Energy Control 0.1.16 installed the add-on registers two cards (nothing changes without it):

- **Machine Screen Kit / Card** (id 70): use the kit on a machine, put the card in an info panel. The panel shows
  that machine's screen as text: title, progress, filled slots, bars, energy, saved numbers. A remote card, so
  range upgrades work like on other cards. Kit recipe: paper, redstone, glass pane, comparator (shapeless).
- **Claude's View Card** (id 71): shows the last screen any computer, turtle or Claude looked at, with who looked
  and how long ago. Name the card in the panel (its title) after a channel, for example `turtle-12` or
  `link-240-63-312`, to follow only that one. Recipe: paper, redstone, glass pane, eye of ender (shapeless).

Each card's panel settings pick what to show: slots, bars, energy, saved numbers.

## Live feed (0.2)

Every look, by anyone, is written to `world/turtlelens/live/`:

- `<channel>.json`: the newest view of each channel (`turtle-<id>`, `link-x-y-z`, `plethora-x-y-z`),
  at most once a second
- `latest.json`: the newest view of all
- `events.jsonl`: one line per change, rolled over at 5 MB

A watch re-reads a machine on server ticks and records only changes. Claude reads these files on the PC (on request,
or a PC session can follow `events.jsonl` while the server runs); `liveToConsole=true` also prints each line in the
server console.

## AE2 patterns (0.5)

`lensPattern(dir, recipe)` on a lens turtle, or `pattern(side, recipe)` on a Lens Link (side `nil` = the first encoder it
touches), makes one encoded pattern in an ME **Pattern Terminal** or an AE2 Stuff **Pattern Encoder**, the way a player
does: it shows the recipe in the picture slots, uses one blank pattern from the turtle or link, and hands back the pattern.

```lua
local q = { name = "quark:basalt" }                      -- meta defaults to 0
lens.pattern("front", { inputs = { q, q, false, q, q } })   -- 4 polished basalt; false = empty square, rows left to right
lens.pattern("front", { mode = "processing",
  inputs = { { name = "minecraft:iron_ore" } },
  outputs = { { name = "thermalfoundation:material", meta = 0, count = 2 } } })
lens.put("down", 4, 40)                                  -- pattern from turtle slot 4 into an ME Interface (slots 40 to 75)
```

Optional: `blankSlot`, `intoSlot`, `substitute` (terminal only), and for crafting `outputs` as a check on the result.
It returns `true, info` (`slot`, `outputs`, `target`, ...) or `nil, reason`. `lensPatternInfo(slot)` / `patternInfo(slot)`
reads a pattern you hold. `lua/makepattern.lua` makes a whole list from a file.

- The encoder only does crafting recipes and always allows substitutes. Use a Pattern Terminal for processing.
- Refused, with nothing used: no such recipe, no blank, no room, a pattern already waiting in the terminal, network off,
  or `ae2 security denied` (a Security Terminal card for `[TurtleLens]` without the crafting permission).
- The recipe and mode a player left in the machine are put back afterwards.
- Picture slots (`ghost = true`) refuse `move`, `put` and `take`.
- An ME Interface pushes ingredients into any inventory it touches, a turtle included. Turn the interface towards its
  assembler with a wrench, or keep the turtle away from it while it is crafting.

## Config (`config/turtlelens.cfg`, 0.2 and 0.3 lines)

| Setting | Default | What it does |
| --- | --- | --- |
| `allowScreens` | true | computers may open machine screens at all |
| `allowScreenActions` | true | computers may move items and press buttons (false = read only) |
| `screenDenylist` | see above | blocks never clicked |
| `showSavedNumbers` | true | include the machine's saved numbers in each view |
| `liveFeed` | true | write `world/turtlelens/live/` |
| `liveToConsole` | false | print feed lines in the console |
| `maxWatches` | 16 | watches at once |
| `minWatchTicks` | 10 | fastest re-read |
| `maxWatchSeconds` | 3600 | longest watch |
| `allowPlacing` | true | `lensPlace` and `lensRotate` may be used (0.3) |
| `placeDenylist` | see above | items never placed and blocks never turned (0.3) |
| `maxTurns` | 12 | most turns to get a block facing right (0.3) |
| `allowPatterns` | true | `lensPattern` may make AE2 patterns (0.5) |

## Server side, no Lua needed

- `world/turtlelens/turtles.json`, every 30 s: each loaded turtle (id, label, position, facing, fuel, upgrades)
  and computer (id, label, block, position).
- `world/turtlelens/registry/blocks.json`, `items.json` and `tile_blocks.json` at server start: every block and
  item in the pack. `tile_blocks.json` (machines and containers) copied to the programs' `shared/` folder makes
  turtles refuse to dig any of them.
- Notes for Claude: `/lens pos1`, `/lens pos2` (the block you look at), `/lens note <text>`, `/lens notes`,
  `/lens unnote <id>`; saved in `world/turtlelens/notes.json` with the box and a count of what is in it.
  `/lens turtles` and `/lens registry` write those files right away. `/lens names` writes every item name to `names.json`.

## Building (on the PC)

1. Copy `cc-tweaked-1.12.2-1.89.2.jar`, `plethora-1.12.2-1.2.3.jar` and `EnergyControl-1.12.2-0.1.16.jar` from the
   server's mods folder into `libs/` (the live server has all three since Project Bench 0.11.0). Nothing is
   downloaded for them, and they are never committed (`libs/*.jar` is ignored). Plethora and Energy Control are
   compile-only and optional: without one of them in `libs/`, its part (Plethora screen methods, or the two info
   panel cards) is left out of the jar, and the rest still builds. The add-on runs without either mod installed.
2. Same setup as Project Bench (RetroFuturaGradle 2.0.3, stable_39 mappings, Java 8): `gradle-env.ps1`, then
   `.\gradlew.bat build`. The jar is `build/libs/turtlelens-0.3.0.jar`.
3. Test in the dev client or on the staging server only. Players need the jar too (it adds an item).
4. Photos: set `photoPlayers` in `config/turtlelens.cfg` on the server to the players whose game may render turtle
   photos (empty by default), and `allowPhotos` in that player's own client config.

The Lua side for computers and turtles is in `lua/`: `lens.lua` (look, scan, sketch, photo, place facing a way,
machine screens from a turtle) and `screens.lua` (machine screens through Lens Links and Plethora). Put them on a
computer's path (for example `/lib/`) and `require("lens")`.

It uses CC: Tweaked's internal `WirelessModemPeripheral`, `TileTurtle` and `TileComputerBase` classes. 1.89.2 is
the last release for 1.12.2, so they will not change under it. Every Minecraft, Forge, Plethora and Energy Control
name the 0.2 and 0.3 code calls was checked against stable_39 mappings and those jars' classes; it has only had a syntax
check, never a compile, so expect a few small fixes at the first build.

## Where the ideas come from

- ClaudeCraft (BigPixelLab, MIT, Fabric 1.20.1): its agents take screenshots by briefly making a stand-in entity
  the client camera and reading the frame after the world pass, before the HUD. `lensPhoto` does the same on
  Forge 1.12.2. Its quill notes became `/lens note`, its registry tools the registry dump.
- turtle-control (PrintedScript / ottomated, MIT): a block map from what turtles see. `lensScan` feeds the
  programs' block map.
