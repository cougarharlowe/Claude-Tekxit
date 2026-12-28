# Project Bench · From a survey to a verified order

[Workspace handoff](README.md) · 28 December 2026

The local **0.13.0** build lets people, turtles and an AE2 depot work from one survey. The live folder still has **0.11.2**. Use matching client and server builds for a test. Check the copied ComputerCraft programs too, since an updated jar can leave old programs running on disk.

## What changed after 0.11.2

| Situation | Behaviour to expect in the local build |
|---|---|
| The last few errors are hidden in a finished wall | Use the blueprint menu on Numpad minus and enable the guide. It highlights a nearby action. Materials can filter shortages and export a shopping list. |
| The plan includes unloaded chunks | Unchecked cells stay in the progress denominator. Visit the plan in its dimension before relying on the total. A powered lever still matches. A stair facing the wrong way needs turning. Missing double slabs cost two slabs. |
| Two ghosts overlap | Choose **Active plan** for local guide, pick block, printer and Easy Place. With all plans visible, the placement helpers skip conflicts, including air against a block. A personal pin follows its slot and survey. Moving the item pauses assistance until reselected. |
| A pipe or cable bundle looks complete | New native `.pbs` surveys record BuildCraft pipe items, AE2 parts and Ender IO conduits with damage values and multiplicity. Existing parts get credit. Check sides, covers, upgrades and machine settings by hand. Re-survey an older build to capture missing detail. |
| A large plan is slow to appear | Search by name or author and inspect the miniature. Local file preview stays local until **Share plan**. The renderer scans 16³ sections over several ticks, including shared edges after edits. The 40,000 detailed-model limit per ghost does not stop counting. |

### Preview before ordering

For a displayed plan named `mill`, `/pbplan preview mill` separates verified needs from unchecked quantities across layers. On a computer attached to a Projection Bench with a modem and a running depot, `planserver preview mill` checks available stock and known patterns without moving items. A known pattern alone cannot establish that ingredients or a CPU are available.

The Lua call `pb.preview("mill")` returns `confirmed` and `unchecked` maps keyed by `mod:item@damage`. `unidentified` counts holders without usable item keys. `pb.progress("mill")` separates `unverified` loaded positions from `unloaded` ones. If an order is wanted, `planserver order mill confirmed` rescans and requests only verified needs. The older order form and `pb.items` combine both categories.

Preserve custom copies of `planserver.lua`, `depot.lua` and `board.lua` before refreshing them from the bench mount. The installer overwrites local copies.

## The planning-screen patch is separate

The [December 25 design review](../docs/2026-12-25%20Project%20Bench%20review%20and%20ideas.md) and [patch with screenshots and test tools](../2026-12-project-bench-art/planning-screens/) cover flow layout, pipe routing, undo, parts and bottleneck advice. The patch targets commit `286976c` (0.6.0). Keep it separate from the 0.13.0 blueprint features until integrated and tested.

Read-only patch checks against the local 0.13.0 working tree on December 28 gave these results.

| Git check | Result |
|---|---|
| `git apply --check` on the full patch | Failed at `mods/projectbench/README.md` and `src/main/resources/assets/projectbench/sim/templates/refinery.json` under the mod. |
| Same check with `--ignore-space-change` | The refinery hunk passed. The README still failed. |
| Same check restricted to `--include='*.java'` | All Java hunks passed the applicability check. Compilation and behaviour with the merged changes remain open. |

For integration, preserve the complete local tree first. In an isolated copy, reconcile both README sections, compare the parsed refinery template before and after, and test the combined UI and solver. The archive pass applied no patch.

## Build and test evidence

The local mod folder is `homebrew/projectbench/src/mods/projectbench/`. Its `README.md` and `REVIEW.md` contain the full player guide and regression notes. The recorded Windows build ran from that folder with a JDK 25 Gradle environment. The isolated Forge server used Java 8.

```powershell
. ../../../gradle-env.ps1
.\gradlew.bat --offline --console=plain build -x downloadFernflower
```

The build depends on the prepared PC cache. The wrapper command includes `checkBlueprints`. Earlier tests recorded the following outcomes.

- A five-cell Forge survey went from 5/5 to 1/5 after changing wool, rotating a stair, powering a lever, removing a double slab and filling an air cell. The order contained one wool and two slabs.
- A 1,048,576-cell test split into 256 sections. One thousand changes inside one section queued one rebuild. Frame rates remain unmeasured.
- Cobalt simulations checked stale and absent replies, stock and pattern lookups, both ordering modes and zero transfers or crafts during preview.
- The local `src/blueprintChecks/forge-smoke.ps1` exercise detected the wrong BuildCraft pipe and credited remaining AE2 and Ender IO parts. A distant plan had five unchecked items and zero confirmed. The run also reported a signature mismatch for the patched AE2 jar and a missing BuildCraft MJ dynamo recipe.

**Still open** — Try overlapping ghosts, slot changes, previews, search and sharing in a graphical client. Measure frame times in a dense build. Compare a real Plethora depot preview with the ME terminal before testing any order.
