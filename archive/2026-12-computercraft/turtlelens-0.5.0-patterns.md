# Turtle Lens 0.5.0: making AE2 patterns

Status (2026-12-13): built and tested on the lens test copy only. Not yet on your real server, your game or the friends' zip.

## Warning about 0.4.0, the version on your server now

Don't use `lensMachineTake` or `lensMachinePut` on the AE2 Stuff Pattern Encoder until 0.5.0 is installed.
- On the test copy, taking from its preview slot gave 3 free patterns without using any blanks.
- Putting an iron ingot into a recipe slot destroyed the ingot.

0.5.0 refuses both.

## What works

- **AE2 Pattern Terminal:** crafting and processing patterns.
- **AE2 Stuff Pattern Encoder:** crafting patterns only.
- **Who can do it:** a lens turtle, or a computer next to a Lens Link block.
- **Autocrafting check:** I put the polished basalt pattern into an ME Interface and ordered 4. AE2 used 4 raw basalt and returned 4 polished.

## Duplication checks

Blank and encoded patterns were counted before and after each test.

| Test | Blanks | Patterns |
|---|---|---|
| Each single pattern | -1 | +1 |
| 20 in a row, on each machine | -20 | +20 |
| No blank, no such recipe, or no room | 0 | 0 |
| Terminal already holding a finished pattern | 0 | 0 |
| Taking from or putting into the picture (ghost) slots | 0 | 0 |
| Security card without crafting permission, or no power | 0 | 0 |

The turtle's basalt and iron were never used up.

Not tested:
- a player having the same machine open at the same time
- a server crash mid-pattern
- your real ME network
- the new version in a game client

## The 6 patterns

These assume a turtle facing the Pattern Terminal, with blank patterns in its inventory.

```lua
local lens = dofile("lens.lua")
local function it(n, m) return { name = n, meta = m or 0 } end
local q, p = it("quark:basalt"), it("quark:basalt", 1)
local b, i = it("quark:world_stone_bricks", 3), it("minecraft:iron_ingot")
lens.pattern("front", { inputs = { q,q,false, q,q } })  -- 4 polished basalt
lens.pattern("front", { inputs = { p,p,false, p,p } })  -- 4 basalt bricks
lens.pattern("front", { inputs = { b,b,b } })           -- 6 slabs
lens.pattern("front", { inputs = { b,false,false, b,b,false, b,b,b } })  -- 8 stairs
lens.pattern("front", { inputs = { i,i,i, i,i,i } })    -- 16 iron bars
lens.pattern("front", { mode = "processing", inputs = { it("minecraft:iron_ore") },
  outputs = { { name = "thermalfoundation:material", count = 2 } } })  -- 2 iron dust
lens.put("down", 4, 40)  -- pattern in turtle slot 4 into an ME Interface below (pattern slots 40-75)
```

## In your base

- **Turtle spot:** a lens turtle at 236,65,324 facing east, towards the Pattern Terminal, covers all 6 patterns. For the Pattern Encoder (237,62,323) the spot is 236,62,323 facing east. I haven't checked that either spot is empty.
- **Keep turtles off ME Interfaces while they craft:** an interface pushes ingredients into any inventory it touches, a turtle included. That stalled the first test craft. Pointing the interface at its Molecular Assembler with a wrench fixes it.
- **Security:** no Security Terminal turned up in the part of the base I scanned, so nothing there should block this.

## Correction to the 0.4.0 notes

The 0.4.0 notes said 7 machines were checked with a real turtle. Only 6 were recorded: furnace, IC2 macerator, IC2 generator, EIO SAG Mill, EIO Alloy Smelter and AE2 Inscriber.

## To install

With the server and your game closed, type: "yes, put Turtle Lens 0.5.0 on my real server, game and friends' zip"

Files on your PC:
- jar: homebrew\turtlelens\builds\turtlelens-0.5.0.jar
- test notes: homebrew\turtlelens\staging-test\pattern-0.5.0.md
