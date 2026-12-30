# Project Bench review and ideas

Dec 25, 2026 · Cougar  Harlowe

**The planning screens are fixed and need one build on your PC.** The part that puts plans in the world, versions 0.7 to 0.13, exists only on your PC. I can’t check or fix that part until its code is on GitHub.

To move it, type this in the thread:

> commit all the Project Bench work and push it to its GitHub branch as one clean commit, with my base coordinates, player names and computer numbers taken out

Then I check 0.7 to 0.13, make the fixes listed below, and give you one line to build and try it.

| Version | Where it is now |
| --- | --- |
| 0.11.2 | On your server and in your game |
| 0.12 and 0.13 | Built on your PC, not installed, never opened in a game window |
| New planning screens | Finished here, not built yet |

## Fixed in the planning screens

These are the screens of the Planning Document, the Planning Bench and the Simulation Station.

| What went wrong | What it does now |
| --- | --- |
| Lines in the flow chart ran through machines and over each other | Every line has its own lane. Point at a machine and only its lines stay bright. |
| A machine you moved left its pipes behind | The pipes follow it and go around other machines. |
| A pipe between two clicks ran straight through machines | It finds a way around them, and shows the route and its length before you click. |
| A crash or server stop lost your edits | Edits save themselves 1.5 seconds after you make them. |
| “Nothing is holding the flow back” showed when a water source had run out | The screen names the source that ran out. |
| A bottleneck didn’t say how much a second machine would help | It gives the new speed, and what holds you back after that. |
| Undo had no way back | Ctrl+Y brings the change back. |
| Every machine had to be set up by hand | Q copies a machine with its settings. Hold Shift to place several. |
| Nothing told you what to gather | Totals has a parts list: every machine and every block of pipe. |
| A refused pipe didn’t say why | The message names the fluid and the machine that doesn’t take it. |
| Two people at one bench overwrote each other | You see the other player’s change, and Undo brings yours back. |

The machine list also has a search field, and View has a list of every key.

*Image: The old flow chart: water, lava and oil lines run through the Lava tank, the coolers and the heaters*

Before: the flow chart in 0.6. Lines run through the machines.

*Image: The new flow chart: every line has its own lane and goes around the machines*

Now: the same plan. Every line goes around the machines. Both pictures come from my stand-in screen, so the letters look different in game.

### Example: your refinery plan

The screen can now walk you through an upgrade. For the refinery plan that comes with the bench, it leads you through these steps:

1. A second Distiller B takes the crude oil used from 3.0 to 3.43 mB/t. After that, the water source beside Cooler 2 gives all of its 20 mB/t.
2. A second water source there takes it to 3.81 mB/t. After that, the cobblestone lava pipe is full at 10 mB/t.
3. A stone lava pipe takes it to 4.0 mB/t, the most that Distiller A can handle.

This is the small refinery from early December, not the 14-distiller one you run now.

*Image: Distiller B picked on the map. The panel says: A second one beside it lifts this from 1.88 to 2.14 mB/t. After that Water in sets the pace.*

Click a bottleneck and the panel says what a second machine gives. The button adds it with its pipes.

## Next: plans in the world

0.12 and 0.13 already add a guide to the nearest wrong or missing block, piece-by-piece counts for pipes and cables, a 3D preview, and an ME order preview that spends nothing. That is from their notes; I haven’t read the code yet.

The fixes below come from what went wrong while building this month. I skip any that 0.12 or 0.13 already solved.

| Fix | Why |
| --- | --- |
| Reload a plan by itself when its file changes | The bench remembers plans by name, so every new version needed a new name. You now have about 270 plan files. |
| Recount only the part that changed | The turtles place blocks all day, and big plans get checked again each time. |
| One status line on screen | It shows the plan you are on, how far it is, what is still unchecked, and whether the guide is on. |
| Explain the ghost colours in game | Red is a wrong block, light blue is missing, purple should be air. Nothing on screen says so. |
| “Get missing from ME” button in Materials | Ordering works from a computer today. |
| “Load this area” button | Parts far away stay unchecked until someone stands near them. |
| Guide from the bottom up, with a key for the next block | You can skip a block you don’t want to place yet. |
| Say so when versions don’t match | Game and server need the same version, and a friend with an old one should see that in plain words. |
| Update the computer programs with one button | It keeps a backup of yours first. |
| Blueprint that doesn’t open | On December 8, a right-click in the air did nothing. Numpad - worked. |

## New feature ideas

**I’d build Painted Plans, Plan Library and Place by Hand first**, because they fit the cavern work you are doing now. To pick, type the names, for example: `build Painted Plans and Plan Library`.

| Idea | What it does | Why it fits you | Size |
| --- | --- | --- | --- |
| **Painted Plans** | Ghosts, counts and ME orders know the paint and colour of a block. | Your cavern floors use about 36,600 painted cobble, and the mod can’t tell basalt paint from steel paint. Your wiring needs two sets of plans because cables look alike. | Large |
| **Plan Library** | Folders, search and an archive for plans, with one switch for a whole group, such as all power lines on floor 4. | You have about 270 plan files already, and 83 cavern layers and 75 wiring plans are waiting to go in. | Medium |
| **Place by Hand** | Carry a building as a ghost, turn it, see in red what it would hit, then fix it there for everyone. It can also take over the spots you pick on the review pages. | You want to place the 22 endgame rooms and the grand buildings yourself. | Medium |
| **Plan Check** | One button before building. It finds two plans on the same block, no-dig zones, fluids, blocks a turtle can’t place, and items your ME can’t craft. | Clashes between stairs, cables and turtle tunnels were found by hand this month. | Medium |
| **What Changed** | Compares two versions of a plan: new, gone and different blocks, plus the extra materials. | The cavern design is at version 7. | Small |
| **Scan to Plan** | Mark a real factory with the Surveyor’s Tool and get it as a Planning Document, with its machines, pipes and settings. | The bench still has your old refinery. The one you run now has 14 distillers. | Medium |
| **Build This Plan** | A button on the planning screen that puts the machines and pipes in the world as ghosts. | Only a command does it today, and it hasn’t been tested with real BuildCraft pipes. | Small |
| **Fleet Build** | Splits one plan over several turtles, keeps them out of each other’s way, and gives a stuck turtle’s share to another. | The cavern floors run on separate scripts beside the mod. | Large |
| **Live Numbers** | Shows the real mB/t of your refinery next to the planned one. | You see which pipe or machine is slower than it should be. | Large |
| **Finish Time** | The build board shows when a plan will be done at today’s pace, and which item runs out first. | The painter and the marble set the pace right now. | Small |
| **More Machines** | The planner learns Modular Machinery, Thermal, Ender IO and IC2. | It only knows BuildCraft’s machines today, not your endgame ones. | Large |
| **Printer Block** | A powered block that builds a plan near it, fed from ME, and expensive to make. | You parked this one in the first plan. | Large |

## Not checked yet

- **The new planning screens in the real game.** I ran their code on a stand-in screen: 309 scripted checks, about 70,000 random clicks and 3,000 made-up oil plants. A build on your PC comes next.
- **0.12 and 0.13 in a game window.** Easy Place and edit mode haven’t been tried by a player either.
- **Your computer programs.** 0.13 changes `planserver`, `depot` and `board`. Updating them on your main computer would overwrite changes made there, so I’d back them up first.
