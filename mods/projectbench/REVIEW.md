# Project Bench 0.13.0 review

Project Bench lets someone survey a working build, carry its plan to another site and
reconstruct it layer by layer. Its strongest feature is that people, a bank of turtles and
an AE2 depot can all work from the same survey. A single misplaced stair should result in
one instruction to turn it, with no duplicate stair in the shopping list.

## What got in the way

| Player experience | Finding in 0.11.2 | Change in 0.12.0 |
|---|---|---|
| The last few errors are hard to find inside a finished shell. | The overlay counted mismatches, but the player still had to hunt for them. | The optional guide tracks the nearest repair or missing block, outlines it and shows coordinates and the action. It reuses the ghost scan. |
| A distant build can report false progress. | Minecraft 1.12.2's client treats placeholder chunks as loaded by default. Materials also read the current dimension regardless of where the plan was placed. | The client distinguishes unchecked positions. Progress includes these in the denominator. Inspect the area before relying on a shopping list. |
| Shopping trips include unnecessary items. | A powered lever could be flagged on the client despite matching on the server. Stairs facing the wrong way were counted as missing, and server orders could omit replacement wool or the second slab. | BuildCheck shares comparison rules. Power changes are ignored, different item variants need replacement and an existing stair can be adjusted. A double slab consumes two units. |
| Materials sometimes opens empty. | The screen queried the cache only when constructed. | The screen now follows incoming surveys and inventory changes. Search, a shortage filter, a direct key and a shopping-list export cut down the work on large builds. |
| Easy Place can process the same click repeatedly. | The printer called the very Forge event that Easy Place listened to. Cancelling that event still sent the original use packet. | Easy Place handles the physical use input before vanilla dispatch. The actual placement still follows the game's interaction path. This also supports an empty hand. |
| A turned plan can have inaccessible top layers. | The item retained its original dimensions. Mirroring after a quarter turn could also swap the requested world axis. | Turning updates the item summary and control bounds. Turns and mirrors account for prior orientation. Vertical flips swap top and bottom for stairs, trapdoors and single slabs. |
| Uploading a familiar filename could silently replace a shared build. | Uploads saved directly to the requested name. Saves removed the previous file before renaming the temporary one. | Uploads get a free name, and the store requests atomic file replacement. Structure and Alpha imports check volume before allocating the position array. |

Two useful cross-checks were [the wrong-state material report](https://github.com/maruohon/litematica/issues/214)
and [the discussion of locating missing blocks in large builds](https://github.com/maruohon/litematica/discussions/267).
The fixes above follow this mod's own code and Minecraft 1.12.2 behaviour.

## What changed in 0.13.0

| Area | Player-facing change | Scope |
|---|---|---|
| Overlapping ghosts | **Active plan** filters the local preview, guide, pick block, printer and Easy Place. Conflicting cells pause automated placement. | Selection lasts for the session. It leaves shared placements and other players unchanged. |
| Modded variants | BuildCraft pipe items, installed AE2 cable bus parts and Ender IO conduits are compared individually. A partially completed bundle only needs its missing parts. | Comparisons use registry item and damage, with duplicates. Attachment sides, facades and machine configuration still require inspection. Legacy plans can check only recorded items. |
| Finding a plan | Search by name or author and inspect a 3D miniature before printing. Local files can be filtered and previewed before sharing. | Large previews use occupied bins with at most 32 cells on the longest axis. Local upload sends the bytes that were previewed. |
| Large ghosts | Display lists and counts are stored per 16-block section. Edits queue affected sections, including adjoining faces. The renderer skips sections outside the camera view. | Initial scans take several ticks. Each tick allows up to four section rebuilds with a soft 6 ms budget. The 40,000 detailed model limit remains per ghost. |
| Depot orders | `/pbplan preview` and `pb.preview` split verified needs from unchecked amounts. `planserver preview` asks the depot for available stock and patterns. | A preview never transfers or crafts anything. `order <plan> confirmed` requests only fresh verified needs. Existing order calls still include unchecked amounts. |

## Validation

- The Gradle build includes `checkBlueprints` with real Minecraft 1.12.2 block states. It checks
  placement inverses and guide targeting across eight orientations, world-axis flips, layer
  and dimension handling, offhand counts, variant and power changes, duplicate filenames,
  size checks and an Alpha schematic round trip. On this PC the cached Forge setup worked with
  `gradlew.bat --offline build -x downloadFernflower` after loading the project's Gradle environment.
- A separate loopback-only Forge 14.23.5.2860 dev world loaded the release jar with CC: Tweaked.
  A five-cell survey initially returned 5/5. After changing wool colour, turning stairs,
  powering a lever, removing a double slab and filling an air cell, it returned one correct
  cell and one job of each kind. The order was one wool and two slabs.
- The section test partitions 1,048,576 cells into 256 sections. One thousand repeated interior
  edits queued one section. Boundary tests queued two or eight. Frame rates were not measured. The suite also checks pin loss, air and variant conflicts, multipart
  round trips, miniature sampling, search, and confirmed versus unchecked quantities.
- The bundled scripts ran under CC:Tweaked's Cobalt runtime with simulated peripherals.
  Tests covered stock, pattern availability, failed lookups, no response, stale replies,
  chest damage values, zero transfers or crafts in preview, and both ordering modes.
- `src/blueprintChecks/forge-smoke.ps1` runs the packaged jar in a fresh loopback-only Forge
  world with this workspace's CC:Tweaked, BuildCraft, AE2 and Ender IO jars. The test detected
  a gold pipe replacing a stone pipe. Removing an import bus left the AE2 cable credited.
  Removing a power conduit left the item conduit credited. An empty Ender IO holder reported
  one unverified position and two unchecked components. A distant plan returned five unchecked
  items and zero confirmed. The server stopped cleanly. Forge also reported a signature mismatch
  for the pack's patched AE2 jar and a missing BuildCraft MJ dynamo recipe during startup.
- Graphical client interaction, frame times in a dense factory, and a real Plethora depot
  still need in-game verification. Try pinning a blueprint against a conflicting shared
  plan, placing and picking along their boundary, then moving the blueprint to a different
  slot. Check the rotating previews, search and share flow. Compare the depot preview to the
  ME terminal before placing an order.

Use matching client and server builds. Existing surveys remain readable. New native surveys
can include an optional `Parts` field on palette entries. Network packet layouts are unchanged.
See [the player guide](README.md) for controls, commands and updating ComputerCraft programs.
