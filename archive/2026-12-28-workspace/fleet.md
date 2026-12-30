# Cavern fleet · How to check a job

[Workspace handoff](README.md) · [December 27 platform notes](../notes/2026-12-27-cavern-platforms-state.md) · [Schematic review](../2026-12-23-schematic-review/FINDINGS.md)

**A dispatched cell stays unconfirmed until a fresh save shows the intended block change.** A hub acknowledgment means the job was sent. A return trip can fail after the work succeeded. Check work and travel separately before reassigning anything.

## Identify the controller first

| Component | How to recognize it | Where to check |
|---|---|---|
| PC lane controller | `homebrew/turtle-tasks/fleet/rolling.py`, generated `lane.lua` tasks and reserved cells | Check timestamps on `lane_status.json`, batch `map.json` and the dispatch journal. Compare the worker's `where.txt`, pending move and task history. |
| Turtle Lens 0.6.0 | Server-side route search, cell reservations, give-way requests and a shared job program | The fleet file records each turtle's state and reason. Compare it with local worker status and the job history. |
| Later `job.lua` 0.6.1 revision | Separate Lua update for the 0.6.0 module, with `jobstart.lua`, dock restocking and retry rounds | Check which copy startup actually runs. The local source tip includes this revision. The 0.6.0 jar filename alone cannot identify a disk override. |

Use one dispatcher for a work area. Old bounded waves, the rolling controller and the shared job program have different reservation and stop behaviour.

### When work stops

1. **Check evidence freshness.** Older plans can still mark a finished excavation as solid. The lane controller now compares compressed chunk contents, including writes within a single second, and checks saved loading tickets. An unstable read holds new orders. Saved state can lag a turtle's own observations.
2. **Check delivery and ownership.** A `.lua.pending` file means delivery is uncertain. Compare hub inbox and outbox, worker position and job records. Keep a reservation while the worker may still own it. A timeout alone cannot settle ownership.
3. **Check the route and supply.** Look for a blocked return lane, a fuel shortage, a full inventory or missing materials. Ender dumping needs the worker's own chest in slot 16. A physical dead end, an unfuelled blocker or a water-protected wall may leave no safe passing move.
4. **Interpret the stop mechanism.** For rolling lanes, `STOP` prevents new launches. A job-specific `.map-hold` suspends remaining edits and permits a return on a clear route. A hard stop in the field can still require manual recovery. For shared jobs, stop and resume operate between cells and progress is checkpointed every 16 cells.
5. **Verify before another run.** Review each target against a fresh save and account for any worker still away. Keep floor replacements in stock before a swap. Protect placed stone explicitly because plain stone can look natural to a dig filter.

The PC dry-lane planner uses a six-block fluid margin and a one-block sensitive-block margin. The separate Lens rules used a water distance of three in the test notes. Preserve the applicable guards and check the current rules for each job. The [historical platform notes](../notes/2026-12-27-cavern-platforms-state.md) describe earlier exceptions and two crashes involving water. Avoid bulk edits through water.

## What the tests covered

- Earlier offline lane checks recorded 28 Python tests and six Lua simulations passing. A simulated 20-worker run assigned 2,223 cuts and 1,204 placements using simulated stock. Those numbers describe assignments only. See the [earlier recovery guide](../2026-12-22-full-base-schematics/Fleet/Continuous-turtles.md) for background. The dynamic map work followed that guide.
- The [Lens route review](../docs/2026-12-23%20Turtle%20Lens%20and%20turtle%20review.md) recorded 14/14 head-on passes in natural rock and 7/7 six-turtle passes using the route test program. The older traffic program still failed its six-turtle trial on the newer jar. A separate 0.6.0 dig resumed after restart and finished 54/54 cells.
- The local `homebrew/turtlelens/staging-test/job-0.6.1.md` describes up to six later rounds for busy cells, 15 seconds apart, and a default 300-second dock wait. Its test-results section was empty at this review. Verify actual dock supply, restart and stop/resume behaviour before relying on this revision.

## Basalt and painted stone

The [full schematic library](../2026-12-22-full-base-schematics/) includes 26 smaller Project Bench sections for builds whose masters exceed the import limits. Check which palette a section expects before ordering.

- A 2×2 grid of four `stoneBasalt` inputs makes four polished Quark basalt blocks (`quark:basalt`, metadata 1). The local recipe analysis also identifies Chisel raw basalt (`chisel:basalt2`, metadata 7) as an eligible input. Verify the output in the target pack before encoding a large order.
- A Nether quarry was proposed as a source of raw Quark basalt (metadata 0). The proposed path uses a Magmatic Dynamo, FE Consumer, Energy Bridge and MJ Producer, then a filtered buffer and cross-dimensional storage. The proposal carries no evidence of installation.
- Ender IO painted stone retains paint in item data. Project Bench 0.11.2 compares the block identity and will flag painted cobble under a real basalt plan. A plan calling for painted stone cannot distinguish the intended paint. Isolate stock by paint if using that approach. See the local `homebrew/analysis/paint-check-20261223/REPORT.md`.
