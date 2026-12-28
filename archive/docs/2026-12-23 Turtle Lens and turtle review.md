# Turtle Lens and turtle review

Dec 23, 2026

Your turtles ran 3,935 jobs since December 11, and 684 of them (17%) stopped early. The December 20 update to their programs nearly ended one big cause, turtles that couldn’t get home. What stops them now is mostly full inventories, missing polished basalt and turtles blocking each other. Turtle Lens itself has one serious bug, and the turtles’ disks could fill up within days of busy digging.

Turtle Lens 0.6.0 fixes these problems. It passed its tests on the test copy and was installed on the real server and in the game on December 23, 2026. It started cleanly on the real server on December 24.

## Turtle Lens 0.6.0 test results

Every case where a turtle can physically get past now passes. The numbers are test runs that finished with every turtle where it should be. The 0.6.0 runs used a small test program on the new server routes, not the shared job program.

| Case | Current turtle code | 0.6.0 |
| --- | --- | --- |
| Two meet head-on in natural rock | 9 of 10 | 14 of 14 |
| Three each way | 0 of 3 | 7 of 7 |
| A wave through the dock column and shaft | 0 of 3 | 7 of 7 |
| Parked turtle in the way | 0 of 2 | 6 of 6 |
| Server restarts mid-job | 0 of 2 | 5 of 5 |
| Placed-wall corridor with a passing spot | Not run | 4 of 4 |
| The same corridor beside water | Not run | 4 of 4 |
| Dead-end tunnel with placed walls or water | 0 | 0 |
| Turtle with no fuel blocking a one-wide tunnel | 0 of 2 | 0 |

In the last two cases nobody can pass, so the turtle waits, says why and keeps trying.

- **Items:** the drying rack that lost a diamond in 0.5.0 keeps it now. Casting tables, basins and pedestals lost nothing either.
- **Supplies:** turtles wait when they’re full, out of blocks or low on fuel, then carry on once supplied.
- **Safety rules:** digging near water, machines, chests, torch blocks and keep zones was refused each time, with the reason.
- **Server load:** no extra load with six turtles working.
- **Current programs:** the dock start-up and traffic code run on it unchanged, and the test world still opens on 0.5.0.
- **Not tested:** land claims, and `/lens` from a player who isn’t an operator. Both need a second player. The shared program’s fill job and several turtles working one deck haven’t been run yet either. Its dig job also takes blocks you placed, which is being fixed.

## What 0.6.0 adds

All the bug fixes below, plus four additions:

1. **One small fleet file.** The mod writes one line per turtle: job, percent done, position, fuel, why it’s stuck, when it was last seen. I’d read about 5 KB per check instead of about 80 KB.
2. **Routes worked out by the server.** The server knows the real blocks, so a turtle can’t plan through a cable that isn’t on its map. It can also reserve the path, so two turtles don’t meet head-on.
3. **One shared program on every turtle.** Jobs become small files of about 1 KB instead of a new 32 KB program each time, and old ones delete themselves. A turtle checks its stock and its emptying space before it leaves, and waits if something is missing instead of stopping.
4. **Safety rules in the mod itself.** Keep zones, no machines, distance from water and no digging out a block that holds a torch would apply to every turtle and every script.

Numbers 2 and 4 belong together: the server can only plan a safe route if it knows what must not be dug.

## Bugs in Turtle Lens 0.5.0

| Bug | What happens in play | Fix |
| --- | --- | --- |
| Looking at a machine can delete an item | The lens clicks a block with an empty hand. If the block hands over its item and has no screen, the item is lost. Casting basins, drying racks, pedestals and display shelves are at risk. | Give the item back, and read those blocks without clicking |
| Opening a machine ignores land claims | A turtle could work a machine inside a friend’s claim | Check claims, as placing already does |
| Anyone can run `/lens` commands | Any player can make the server write a 5.6 MB file | Operators only |
| Looking across a chunk edge loads the next chunk | Extra server work | Check that it’s loaded first |
| Live feed can show an old state | After two quick actions, the second may never be written | Write the last change too |
| Failed placement can duplicate a block | Only if the block’s own code crashes; rare | Check the world before giving the item back |
| Small memory leak | When a dimension unloads | Release it on unload |
| Sketch files pile up | About 293 KB each, never cleaned up | Smaller files, keep only the newest |

## Why jobs stopped

| Cause | Before the Dec 20 update (3,448 jobs) | After it (487 jobs) | What would help |
| --- | --- | --- | --- |
| Inventory full, nowhere to empty | 9 | 50 | Check before leaving, then wait |
| Out of polished basalt | 0 | 35 | Check before leaving, then wait |
| Another turtle in the way | 72 (2%) | 29 (6%) | Step-aside code in every job, reserved paths |
| Blocked by a block or fluid not on the map | About 200 | A few | Server routes |
| Couldn’t get home | 126 | 2 | Mostly fixed |
| Not enough fuel | 75 | 0 | None since the update |
| Out of stone or cobblestone | 36 | 0 | Check before leaving, then wait |
| Stepped aside and lost its route | 11 | 0 | Fixed |
| Stopped on request | 10 | 0 | Nothing to fix |
| Unsure of its position or direction | 7 | 0 | Lens Modems on turtles 1 to 6 |

Supply is the biggest problem now: full inventories and missing basalt caused 85 of roughly 120 stops since the update. Turtles also blocked each other 29 times, but none of those jobs carried the new step-aside code. 26 were floor jobs whose own older code waits 15 seconds and then stops, mostly in the dock column. The 291 jobs that did carry the new code had no such stops. The jobs after the update were mostly floor swaps, so the two periods aren’t a perfect comparison.

The logs don’t show how long each turtle waited for help, or which stops followed a server restart. They also don’t show how often an ender chest was left behind.

Some damage never shows up as a stop. In the last two weeks a turtle dug 14 blocks out of your base wall (put back), 56 torches popped when the block behind them was dug, and 8 stones went missing inside the reactor zone, possibly a turtle. No keep zones are saved on your server, which probably explains the dug blocks. The safety rules would fix that, once you confirm which zones you still want.

## The disks

Each turtle holds 6 to 7.4 MB of old jobs against a 10 MB limit, and grows by 0.5 to 2 MB on a busy day. One finished job has already reported a full disk. There are 2,492 job programs on the turtles, 81 MB in all, and nearly every one is different because each carries its whole route.

About 54 MB of that is finished jobs that could be moved to a folder on your PC while the server is off. Each turtle would drop to about 3 to 4 MB. Nothing has been moved.

## Where the Claude usage goes

- **Checks:** about 80 KB of status files each time. That’s roughly 20,000 tokens by my estimate, against about 1,500 for the new fleet file.
- **One-off programs:** a new script of about 32 KB for almost every job.
- **Pictures and scans:** a chest with 108 slots is described slot by slot, even the empty ones. A short mode would list only what’s in it.

I couldn’t measure the exact tokens per job, so treat those figures as estimates.

## Better equipment

- **Lens Modems for turtles 1 to 6.** They only have wireless modems, so after a restart they can’t tell which way they face. Turtles 7 to 20 already have the lens.
- **Later, if it’s needed:** emptying into the ender chest in one step, so a chest can’t be left behind. I’d count how often that happens first.
