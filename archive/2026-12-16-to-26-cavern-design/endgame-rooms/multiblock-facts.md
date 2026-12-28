# Endgame multiblocks: exact placement facts

Read on 2026-12-25 from the pack's own mod files on Cougar's PC (read-only, nothing changed). The 17 Modular Machinery shapes are in
`../../modular-machinery-fix/multiblock-test/machines.json`.

## Draconic Evolution 2.3.28
- **Energy core, tier 8 (hard mode is ON on this server):** 13x13x13, 672 awakened draconium + 492 draconium blocks, core in the middle.
  Normal mode would need 378 + 786. When it runs, the shell goes invisible and a ball about 10 blocks across is drawn.
- **Core stabilizers:** exactly 4 in one plane, N/S/E/W (or up/down plus two sides), on the core's axis lines, 0 to 15 blocks out. Blocks in between do not matter.
  Tier 5 to 8 need the 3x3 version: 9 stabilizer blocks in a flat square facing the core, so 36 in all. For tier 8 they stand 7 to 15 blocks from the core.
- **Energy pylon:** vanilla glass directly on top (looks for the core within 18 blocks sideways and 0 to 36 up) or directly below (0 to 36 down).
- **Reactor:** each side is checked at 4 to 7 blocks from the core. The first block that is not air in that stretch must be the component, facing the core.
  4 stabilizers in one plane plus the injector on one of the two sides left. The core draws up to about 6 to 7 blocks wide.
  **Explosion radius 50 to 350 blocks** with the server's settings.
- **Fusion crafting:** injectors up to 16 blocks out along any axis, at most 1 block off the axis line, at least 2 away, facing the core.
  A full block or another injector in the line of sight blocks it. Glass and other non-full blocks do not.

## Alchemistry fission and fusion chambers
- 5x5x5 box, the whole outer surface is casing (98). Three cores stacked in the middle column. The other 24 inside cells are free.
- The controller stands outside, in front of the front face, at the bottom layer, centred. Power and items go into the controller.
- Keep one block all round free of any other chamber casing, core or controller. Anything else may touch it. 300 RF/t.

## Others
- **Combination crafting (Extended Crafting):** pedestals anywhere in the 7x7 square round the core, same height as the core.
- **Quantum Quarry (Extra Utilities 2):** an actuator on all 6 faces, each facing the quarry. Power goes into the actuators, items come out into any inventory touching an actuator's outer faces.
- **Laser drill (Industrial Foregoing):** up to 4 drills at the same height as the laser base, 2 blocks N/S/E/W (one block gap), backs to the base. 100 RF/t each.
- **Extreme Reactors limits:** reactor 32x32x48, turbine 16x16x32.
- **Modular Machinery:** the shape check only looks at listed cells, so the hollow inside may hold anything. `galacticraftcore:basic_block_core` works with any value (3 = Tin Decoration Block).
  `ic2:blockutility` 2 = Reinforced Stone, 3 = Reinforced Glass, 5 = Reinforced Clear Glass. The plain Modular Machinery controller also forms every machine.

## Quests that ask for a multiblock
Space 8: space station. Endgame Tech 9: Electrolytic Cell, Air Separation Plant, Distillation Tower, Chemical Reactor, Cleanroom, AE2 Quantum Bridge, laser drill, Quantum Quarry, Launch Station.
Integration 10: Crafting Core + 8 pedestals, fusion core + 4 injectors, energy core, Hyperalloy Foundry, Cryogenic Mixer, Bio-Reactor, Ore Leacher, Cryogenic Liquefier, Assembly Line,
combination package crafter + 4 marked pedestals, Alchemical fission and fusion. Megafactory 11: Chemical Power Plant. Ascension 12: tier 8 energy core, Draconic Reactor, Star Forge.
