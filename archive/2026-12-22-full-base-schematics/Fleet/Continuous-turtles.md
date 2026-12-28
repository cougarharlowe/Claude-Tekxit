# Keep twenty turtles productive without babysitting them

**Build the next version around verified changes to the world.** Whenever a turtle frees a standing space, refresh the nearby work list. Whenever it encounters a hazard, record an exclusion that the whole fleet respects. AI chooses priorities and proposes changes. A local service owns work, traffic, inventory and recovery. It should keep processing the approved backlog through an AI outage.

This is a design proposal and runbook for Tekxit-update. The operating scripts and the Minecraft save were left unchanged. The 21 tests in [dispatch_lab.py](dispatch_lab.py) exercise policy examples offline.

## Where I would start

| Evidence from this fleet | What I would change first | Pass condition |
|---|---|---|
| The original map still treats all 7,369 completed cuts as solid. A read-only comparison found 2,746 possible next cells above them. | Refresh changed chunks and their neighbors, then regenerate the standing spaces and routes. | A completed cut can expose a new job without a manual map rebuild. The original approval mask stays fixed. |
| 1,185 empty manifests, all reporting zero stock. | Share a single work list across workers. Park the planner when nothing changed. | One idle report per state change. No empty job folders. |
| Two turtles stopped at the same coordinate, X235 Y45 Z302. It now reads as air. | Give choke points a physical occupancy check, queue and temporary closure. | The second turtle is held upstream. A clear probe can reopen the passage. |
| Both recovery jobs reported “dock unreachable” and subsequently returned to work. | Separate the recovery starting point from the permanent home and independently confirm arrival. | A return route beginning in the field can finish successfully at the correct bay. |

The [event summary](Recorded-run.txt) covers 56 acknowledged orders, 45 stone jobs and 11 basalt jobs. It records 20 home positions. The [saved-region comparison](Map-evidence.txt) matched all 7,369 stone targets and all 1,550 basalt targets. These are historical observations. The controller status and inventory file predate the map check. No process exit cause was established.

The 2,746 candidates passed an initial filter only. Of those, 2,501 were at Y58, 137 at Y48, 90 at Y49 and 18 at Y44. Recheck the full water margin, supports, current chunk loading, original scope, route and equipment before any become tasks. A cell can be in a design and still be unsafe to change.

## The operating loop

1. **Approve a version.** Record the world, dimension, plan version, allowed coordinates, exact permitted action and before/after block states. Record exclusions separately. Keep design previews, surveys and approved jobs in different directories. A new drawing cannot authorize work.
2. **Build one work list.** Read the latest save plus newer turtle observations. Diff only the approved cells. Classify each as done, reachable, waiting on another cell, waiting for stock, obstructed, unsafe or unknown. Keep the reason, evidence timestamp and next event that could change it.
3. **Prepare a complete trip.** Reserve cells, standing spaces, materials, a route home and a compatible dock in a single local transaction. Reject a placement if it could close another turtle’s exit. Recheck the turtle, cargo, fuel and departure gate before sending.
4. **Issue one stable job ID.** Persist the order before contacting the hub. The hub response is a relay receipt. Require a matching turtle acknowledgement with worker ID, boot ID, job ID and revision. Repeated delivery of the same order returns the last checkpoint without executing the action twice.
5. **Verify each edit.** Compare the observed block and metadata with the expected old state. If it is already correct, count it once. On a mismatch, skip and report the exact position. After acting, inspect again before advancing. Persist the last confirmed action and current pose.
6. **Reconcile the trip.** Check the physical home, expected chest, unload result, active job, terminal log and saved targets. Distinguish a late save from an incorrect block. Release the worker for the next compatible job after reconciliation. Leave only unresolved cells on hold.
7. **Sleep until evidence changes.** Events include a completed job, fresh region, newly loaded chunk, confirmed material delivery, lane reopening or operator change. A low-rate watchdog checks for missed events. Recovery must be possible after a cold start using the same records.

### Make idle time cheap

In `homebrew/turtle-tasks/fleet/lanes.py`, exposure uses the saved `lanes.npz` air mask before the live target check. The planner can reject new standing spaces before it ever looks at the current block. Keep the original approved target set immutable. Maintain a second, replaceable map of observations. When a chunk changes, recompute that chunk plus a halo wide enough for the existing six-block fluid check, including across chunk borders. Invalidate routes crossing changed cells. Publish the replacement only after a consistent read. Keep unknown cells closed.

In `rolling.py`, run this refresh once for the fleet. Compute a work fingerprint from approval version, affected chunk revisions, stock state, loaded chunks and outstanding reservations. Keep the last empty result in memory and in a small journal. Skip duplicate work while the fingerprint is unchanged. Back off idle checks from 15 seconds toward five minutes and wake immediately on evidence. A new map revision should reopen eligible work even when the previous retry timer is still running.

### Schedule long trips with a short finishing pass

The measured median hub interval was 14 seconds and the minimum was 8.8 seconds. Preserve the existing eight-second launch floor initially. Model time per move, turn, edit, restock and unload from the last few successful jobs by zone. Choose trips by verified edits per minute including return time. Spread predicted arrivals across free docking slots. Recalculate periodically as server speed changes.

- Use the existing 153–272 target range for bulk jobs when stock and space support it. Start the last sweep when no bulk sections remain. The present 90-cell minimum can hide every smaller patch. Group short patches along a shared dry route. Permit smaller local trips after their travel and risk checks pass.
- Start planning a replacement at roughly 75% progress. Keep it tentative until actual fuel, position, cargo and the gate are reconfirmed. Do not queue a second executable order on a busy turtle.
- For a later version, allow one nearby continuation when a worker is already at the site and a verified return remains possible. Recheck fuel, free slots, job ownership and exit after the extension. Cap uninterrupted field time. Never extend into a new approval area.
- Use all 20 workers when the work is independent. If a single throat or restock point is saturated, send other workers to independent zones. Measure completed edits per minute and time blocked per route. Twenty moving turtles can still produce very little work.

## Traffic and recovery

Keep the current outward trunk X232 Y72 to shaft X235 Z317 and inbound shaft X235 Z318 to trunk X234 Y74. Treat the shared turns, lower junction and dock approaches as separate contested resources. The current return time is an estimate and the worker waits at most 60 seconds. Add a positive entry grant at the last open staging cell. Reserve the exit before letting a turtle enter the shaft. Give returning workers first access to the shared dock throat, with age-based priority for waiting departures.

Hold a reservation until the tail clears the exit. A timeout means ownership is uncertain. A second worker must observe clearance or receive an independently confirmed location before entering. For head-on traffic, the lower-priority worker retreats only to a reserved, freshly checked pull-off. Limit replanning to two attempts per obstruction, then quarantine the cell and route other work around it.

| Symptom | First response | Condition to resume |
|---|---|---|
| No movement but heartbeat continues | Read the last reason. Separate deliberate gate waits, blocked motion and ME waits. Inspect the next cell without digging. | Occupant clears or a checked alternate air path is available. |
| Several workers stop at one coordinate | Close the junction globally and stop new arrivals. Check for entities, unloaded chunks, changed terrain and position errors. | One supervised probe crosses and exits successfully. |
| Worker stops reporting | Check server tick progress and chunk coverage before declaring a turtle lost. Keep the job and route reserved. | Reconcile boot ID, position, last completed step, cargo and job. |
| Hub timeout after send | Mark delivery uncertain. Read hub and worker evidence using the original order ID. | Confirm receipt or prove no delivery before resending the same ID. |
| Fuel or inventory runs low | End edits while a reserve remains. Return on the assigned inbound path or hold at a safe position. | Verified unload and refuel, then a new route budget. |
| Wrong bay, full chest or partial kit | Freeze that bay. Compare expected contents with actual transfers. | Reconcile exact counts before releasing the reservation. |
| Liquid, gravity block, cable, torch support or unknown machine | Stop edits in the affected zone and mark neighboring cells uncertain. Preserve the current barrier. | New survey, hazard check and explicit release for any changed scope. |
| Job says complete but save disagrees | Wait for a newer relevant chunk revision. Keep other independent work going. | Matching block state or an explicit repair ticket for the specific discrepancies. |
| Return route starts away from home | In recovery, compare the destination with the stored home. `pass.py` slices the route while the old completion test compares against `route[1]`. | Final coordinates match the stored home, the dock is recognized and inventory is reconciled. |

**Loss of authority must stop edits.** If the location is unknown, stop movement too. If position and return path are both reliable, request a safe return. Avoid reversing into departure traffic. The existing `STOP` file blocks future dispatch. It does not recall active workers. The current lane template checks `nodig.flag` at work cells and skips subsequent edits. Do not assume older jobs honor it. A future emergency hold should be checked before every move, edit and retry.

## Keep material shortages local

Track available stock as confirmed ME quantity less committed but uncollected allocations. Track loaded cargo separately. A timeout is unknown supply. A fresh successful query returning no polished basalt is a shortage. Keep raw Quark basalt, polished Quark basalt and Chisel variants in different buckets. For this build, the exact requested fill is `quark:basalt@1`. The current blanket cutoff below 100 can block a useful small fill. Permit exact partial kits for finishing trips only after a verified pickup.

Reserve an inbound unloading slot before launch. Report missing, extra and rejected items for each transfer. On shortage, continue independent approved dry work. Restore lighting and inspect finished surfaces as separate approved stages. Never remove a support until the lighting replacement and safe access are arranged. Keep perimeter mining, pond and waterfall margins, the nether wart ravine, machinery, reactor, redstone and cables outside automatic expansions.

## AI handoff

Use one persistent local scheduler with a durable journal, such as SQLite. AI submits a small declarative request and receives progress or an exception packet. The local validator accepts only known actions, approved coordinates and the exact schematic revision. Worker code stays versioned. Do not execute free-form Lua from a chat response.

A minimal proposal could look like this. It is deliberately a dry run.

```json
{
  "mode": "preview",
  "objective": "finish eligible interior patches",
  "scope": "existing approved interior only",
  "actions": ["verified_dry_stone_up", "verified_polished_basalt_down"],
  "worker_limit": 20,
  "on_unknown": "hold",
  "on_no_work": "wait_for_change"
}
```

Persist each job revision, affected cells, worker and boot ID, sequence number, reservation owner, last known pose, fuel and cargo, route, acknowledgements, waiting reason and verification evidence. Reject stale revisions. One worker can own at most one active job. A fenced owner token prevents an old controller from issuing valid edits after restart. On scheduler restart, reconcile active and uncertain work before allocating fresh work.

Send AI a compact exception packet with the failed coordinate, expected and observed states, surrounding hazards, last confirmed move, current inventory, competing claims and two attempted recoveries. Batch repeat reports by coordinate. Ask for human input only when the fix would change the approved build, disturb a protected area or choose between conflicting designs.

## Rollout and acceptance

1. Run [diagnose.py](diagnose.py) and [map_check.py](map_check.py) from this folder inside the project. They read existing files. The map check imports the project's fleet modules and requires NumPy. The bundled reports preserve the original findings if the world is unavailable.
2. Run `python dispatch_lab.py` offline. Add replay cases for power loss after a move, a stale saved chunk, duplicate receipts, a paid kit with a lost reply, a closed exit, a real fluid boundary and a source block above gravel. The lab models decisions only.
3. Shadow the running planner with no writes to hub files. Compare offered work, rejected reasons and route occupancy. Require zero overlapping active claims, zero edits outside the approval mask, zero blind retries and no duplicate empty folders.
4. In a copied test world, try one worker, then two sharing a junction, five on mixed work, and finally twenty. Interrupt one after pickup and another after an edit. Test restart before scaling up. A successful test leaves every block reconciled, every item accounted for and every turtle home or explicitly held.
5. Track verified cells per hour, return delay, travel fraction, stock waits, oldest pending acknowledgement, time since last useful progress and quarantined cells. One alert per new incident is enough. A healthy parked fleet with a clear reason is an acceptable result.

