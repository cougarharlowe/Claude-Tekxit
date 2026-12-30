# Modular Machinery multiblock test, December 24, 2026

Tested on a throwaway server in the cloud with the real server's mods, scripts, machine blueprints and main settings (empty world). The real server, its world and the game were not touched.

| Machine | Forms, all 4 directions | Recipes that work with big enough hatches | Recipes that can start with today's hatches (Tiny and Small) | Smallest hatches for one hatch per job |
|---|---|---|---|---|
| Hyperalloy Foundry | yes | 1 of 1 | 1 | Reinforced energy in, Small fluid in, 6 item slots in |
| Electrolytic Cell | yes | 2 of 2 | 0 | Reinforced energy in, Normal fluid in, 3 Normal fluid out |
| Air Separation Plant | yes | 1 of 1 | 1 | Big energy in, 4 Normal fluid out (all the same size) |
| Distillation Tower | yes | 2 of 2 | 2 | Reinforced energy in, Normal fluid in, 4 Small fluid out (all the same size) |
| Chemical Reactor | yes | 11 of 11 | 1 | Reinforced energy in, up to 3 Reinforced fluid in, Normal fluid out, 1 item slot in and out |
| Cryogenic Liquefier | yes | 6 of 6 | 0 | Big energy in, up to 2 Normal fluid in, Normal fluid out, 1 item slot in and out |
| Ore Leacher | yes | 11 of 11 | 10 | Big energy in, Normal fluid in, 1 item slot in, 3 out |
| Cleanroom | yes | 6 of 6 | 6 | Big energy in, 2 Normal fluid in, 5 item slots in |
| Assembly Line | yes | 10 of 10 | 10 | Huge energy in, 11 item slots in |
| Launch Station (Micro Miners) | yes | 10 of 10 | 5 (tiers 1 to 5) | Ludicrous energy in, Ludicrous fluid in (tier 10), 10 item slots out |
| Bio-Reactor | yes | 1 of 1 | 0 (no recipe for the Mana Input) | Reinforced energy in, Normal fluid in, Mana Input, 4 item slots in |
| Cryogenic Mixer | yes | 1 of 1 | 0 | Reinforced energy in, 2 Normal fluid in, Normal fluid out, 2 item slots in |
| Chemical Power Plant | yes | 2 of 2 | 2, not run to the end | Ultimate energy out, 2 Normal fluid in, Normal fluid out |
| Star Forge | yes | 1 of 1 (8 min 15 s) | 1, much slower | Ludicrous energy in, Ludicrous fluid in, 11 item slots in |
| Alloy Furnace, Iron Centrifuge, Transformer (the mod's examples) | yes | no recipes | no recipes | |

Total: 68 of 68 builds form, 65 of 65 recipes give the right output, 26 of 65 cannot start with the hatches that have a crafting recipe today.
A control check passed too: every machine stops being recognised when one block is swapped for dirt.

Not finished on small hatches: the Star Forge was running when the test stopped; the two power plant recipes stopped with full energy hatches because nothing was taking the power out.

Good to know: on the Air Separation Plant and the Distillation Tower, make all fluid output hatches the same size. With mixed sizes a small output can take the big hatch and the recipe never starts.

## Proposed fix: mm-hatches.zs

35 new crafting recipes. Each size is made from the size below it with 4 ingots, 2 modularium and 2 matching parts (redstone coil, bucket or chest):
Normal = invar, Reinforced = electrum, Big = signalum, Huge = enderium, Ludicrous = hyperalloy, Ultimate or Vacuum = awakened draconium.
Mana Input = 4 manasteel, 2 livingrock, mana spreader, mana pool, machine casing.
All 35 were crafted on the test server and gave the right item.
