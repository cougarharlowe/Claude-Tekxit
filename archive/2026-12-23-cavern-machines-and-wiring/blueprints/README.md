# Wiring blueprints (Dec 25 2026, floor 2 redone Dec 30)

Dec 30: the arboretum room is the grassoline plant now, with the IC2 crop tower north of it. Floor 2 has their feeds, and the lines inside both buildings (up to y72). New layer: wire1-floor-2-items. `../crop-tower-lines/` lists the cells that differ from the version 7 plan files. Only the Energy Converters, copper cable and itemducts are new block types.

Dec 26: the arboretum room moved down to floor 2 (hatch 260,44,276; service wall x259, z275 to 277). Floors 1 and 2 were traced again. Nothing runs under the room's glass floor or through the Prism Lab roof opening. Floor 1 has no fluid plan any more.

Plan only. None of these are loaded on the server and nothing is built.
3D model with the same layers: https://claude.ai/artifact/4wE94BCpk4UpUMFGu5Lwa7
Full plan: https://claude.ai/artifact/KgzFPfam3MXP7xLMYvnFeG

## Files
- see/ (38 plans): coloured solid blocks, to look at in game. Name: wire1-<floor>-<system>. Stack as many as you like.
- build/ (36 plans, same name + "-build"): the real blocks, for building and for ordering from the ME network. turtle-lanes-build is air: the blocks to dig.
- layers.csv: every plan with corner, size, block count, rock to dig first, and how many version 7 design blocks it replaces.
- blocks.csv: total blocks.
Floors: base, spine, floor-1, floor-2, floor-3, sky-walk, floor-4, floor-5. Systems: power, me, fluid, items, controls, turtle-lanes, spare. All use fixed world positions (overworld).

## Colours in see/
Power red concrete. ME purple. Fluids cyan. Controls yellow. Turtle lanes lime. Item pipes pink. Low voltage copper cable orange. Spare column white.
Breaker = redstone block. Tunnel output = lapis block. Computer = gold block. Ender modem = iron block. Wireless Redstone receiver = redstone lamp. Ender tank = obsidian. Aqueous Accumulator = packed ice. Floor socket = stained glass in the system's colour.

## Why two sets
The Project Bench ghost draws ducts and cables without a model, so the real blocks are hard to tell apart as a hologram. Look with see/, build with build/. Never show both of the same layer at once.

## What a plan file can't hold
- ProjectRed bundled cable (2,563) and Wireless Redstone receivers (55): multipart blocks. They are only in see/ controls.
- Cable type and colour: every ME cable is saved as a plain cable block. Use the branch colour below, dense for the first stretch of each branch (tap the line in the 3D model to see which), smart after that.
- Ender tank colour codes, P2P tunnel settings, wrench settings.

## Room standard
- Service wall: floor power comes up into an energy cell (the room breaker) one block above the deck, ME riser behind the computer, room power goes along the top of the wall and down, so it can't join floor power.
- Every machine zone has a 2 x 2 floor box: power, ME beside it (x + 1), control (z + 1), fluid (x + 1, z + 1).

## ME branch colours (so branches can't join)
T1 orange, T2 magenta, T3 light blue, T4 yellow, T5 lime, T6 pink, T7 cyan, T8 purple, T9 blue, T10 green, T11 red. Spine cable white.

## Watch while building
- Longbow: shut 2 duct joints with a wrench, 250,15,341 to 250,15,340 and 250,15,341 to 250,16,341. It is the only place where room power touches floor power.
- Two torches stand in a line: 152,18,404 and 292,18,114 (Dec 23 save).
- Only the 75 spine ducts need cryo-stabilized fluxduct. Every floor stays under 25,000 RF/t, so resonant is enough there. Power numbers are estimates.
- Floor sockets and wall risers go through deck blocks that the turtles are laying now. Those decks can be finished first; the sockets are swapped in later.

## Checked
Against the Dec 23 save and the version 7 design of Dec 30: no block is used twice, no line goes through a placed block, water, lava or oil, and all 38 layers match the 3D model block for block. The decks laid since Dec 24 are not in that save.
