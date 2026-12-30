# Crafting tower 1: filled Dec 27 2026

- Done 07:46 UTC Dec 27: tower 1 holds 288 of 288 patterns, all read back correct. Exact layout: `../2026-12-27-crafting-towers/source/lay1.json`. Assemblers 234,56,327 and 230,54,327 to be put back.
- How the run worked: blanks by /replaceitem into empty turtle slots, a turtle encodes at the terminal 237,65,324, a watcher on the PC checks no CPU is busy and TPS before each visit; about 40 min for 270 patterns. Turtles can't dig machines (Turtle Lens rules noMachines), so fill a tower before its assemblers go up. The box x225-239, y42-56, z324-330 is closed to turtles for good.
- Floors 1-5 (y42-50) hang crafts until 12 assemblers stand at y43, y47, y51.
- Recipes that differ from the plan: Wood Gear = sticks in the 4 corners (diamond makes AE2's Wooden Gear); Iron Furnace = 5 iron + furnace (8-iron ring makes Quark plates); Overclocker = 4 heat vents + circuit, makes 1; MV-Transformer uses itemcable:4.
- Redo after the metal tiers go live: Machine Frame (Thermal) 233,54,327 s1; Simple Machine Chassis 232,52,328 s1; Simple Alloy Smelter 232,56,326 s8; Energy Cell Frame 231,56,327 s9; Travel Anchor 232,50,326 s6; Dynamos: Steam 232,46,328 s3, Compression 231,44,327 s3, Magmatic 233,44,327 s3, Enervation 232,42,328 s3, Reactant 232,42,326 s3. Interfaces + assemblers would need aluminium (grid still needs 347 + up to 1,039).
- Steel: furnace iron ingot -> steel works today; the Induction Smelter has no iron -> steel recipe.
