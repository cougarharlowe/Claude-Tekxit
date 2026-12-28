# Endgame build spec (to send to the PC session)

Written 2026-12-08. Cougar's PC was offline, so these instructions have not reached the PC yet. Send both parts when the PC is back.
Design source: plan doc https://claude.ai/artifact/FZ5VAm6W5VaUCEPp2ApfYh, sections "How the endgame ties together" and "Big crafting tables and chemistry".

## Owner's words
- 2026-12-07 09:16 UTC: "Write the next chapters and prepare everything before I log on. add optional quests for all of the side mods as well. Focus on intertwining the mods as best you can to create a comprehensive endgame. brainstorm a way to do that."
- 2026-12-08 01:48 UTC: "add an item like the star bench, that is a bigger than 3x3 crafting table like ho nomi factory usses it, and add chemisty sl a cehemical mod". This is the download OK for a chemistry mod; the choice is Alchemistry.
- Standing (2026-12-02): handle test-copy work without pausing; small backups (configs and scripts), no world copies. Real server, Technic and original folders stay untouched. Never write to, reload or restart staging while anyone is online.

## Part 1: main build
0. Start-up checks
   - Staging was left running 2026-12-02. Check whether anyone is online and wait if so; if it's empty, stop it cleanly. Check the last log for a clean save.
   - Finish book-results.md for chapters 6 and 7.
   - Find the CraftTweaker handlers available for: Extended Crafting, Avaritia, Modular Machinery CE, ContentTweaker, Draconic fusion, Thermal, EnderIO.
   - Back up config\ftbquests, scripts, config\modularmachinery, config\extendedcrafting, and the test client's scripts, resources and config, to homebrew\backups\staging-before-endgame-book-<time>.
1. ContentTweaker (scripts\questline-items.zs)
   - Items: hyperalloy_ingot, quantum_circuit, living_matrix, dimensional_shard, star_fragment_power / logic / industry / fission / space / life / adventure / chaos / matter, star_core, tekxit_star (epic rarity, stack 1).
   - Fluid: stabilised_coolant.
   - Textures: original 16x16 art. Put the textures and en_us.lang under resources\contenttweaker in both staging and the test client.
2. Modular Machinery CE: move the 4 example machines aside.
   - Hyperalloy Foundry (blocks: EnderIO dark steel, Thermal hardened glass, IC2 advanced casing, a GC block): enderium + end steel + desh + manyullyn + 2 tungsten (Alchemistry) + 250 mB gelid cryotheum + 2,000 RF/t for 200 ticks -> 2 Hyperalloy.
   - Bio-Reactor (Botania livingrock bricks, livingwood planks, mana glass): terrasteel + 4 ore:pristineMatter + Southern Style Breakfast + 1 organic compound (Alchemistry) + 1,000 mB water + 1,000 RF/t for 200 ticks -> 1 Living Matrix.
   - Cryogenic Mixer (ER casing, hardened glass, IC2 reactor chamber): 1,000 mB gelid cryotheum + 2 cyanite + 1 draconium dust + 1 helium (Alchemistry) + 1,000 RF/t for 100 ticks -> 1,000 mB Stabilised Coolant.
   - Star Forge (about 7x7x7; blocks from Draconic, Avaritia, Thermal, EnderIO, IC2, GC, AE2, Extended Crafting): 9 fragments + Infinity Ingot + 16,000 mB coolant + about 1B RF -> Star Core.
3. Recipes (scripts\questline-endgame.zs)
   - Quantum Circuit: EC combination crafting. Core: AE2 engineering processor. Pedestals: 2 IC2 advanced circuits, 2 GC advanced wafers, 2 EnderIO vibrant crystals, 1 Hyperalloy, 2 germanium (Alchemistry). 500k RF.
   - Dimensional Shard x2: EC 7x7. A Hyperalloy plus one renewable item each from TF, Aether, Atum, NetherEx, DimDoors, Nether, End and Moon.
   - Star Fragments: EC combination crafting, 25M RF each.
     - Power: DE core, ludicrite, resonant cell, lapotron, draconic core, 4 Hyperalloy.
     - Logic: 64k cell, 2 entangled singularities, Z-logic, advanced computer, 4 Quantum Circuits.
     - Industry: Ultimate Singularity, resonant kit, end steel chassis, IC2 advanced casing, laser lens, quantum quarry actuator, 2 Hyperalloy.
     - Fission: blutonium block, ludicrite, nether-star uranium cell, 360k coolant cell, 4 Hyperalloy, coolant bucket.
     - Space: T3 plating, compressed desh, compressed titanium, iridium plate, astro miner, 4 Quantum Circuits.
     - Life: gaia spirit, terrasteel block, breakfast, cheese wheel, tiara or mana tablet, 4 Living Matrix.
     - Adventure: Dimensional Shard, 7 TF trophies, nether star, CQR boss drop, 4 Dimensional Shards.
     - Chaos: chaotic core, 4 neutronium, pristine Wither, pristine dragon, dragon heart.
     - Matter: oganesson core, platinum, iridium and uranium elements, 2 heavy elements, 2 Hyperalloy.
   - Infinity Catalyst on the 9x9 table, with 1 of each component added.
   - Tekxit Star on the 9x9 table: Star Core centre, 4 Infinity Ingots, 4 of each component, filled with EC ultimate or crystaltine ingots and neutronium.
   - EC singularity cost: 4,096.
4. Gates (scripts\questline-gates.zs). G1-G24 as in the doc; G12, G13, G20 and G25 go on the 5x5 table; G21, G22 and G23 on the 7x7 table.
   - G25: Alchemistry fusion chamber controller + blutonium block + AE2 engineering processor.
   - Dissolver and combiner: + Thermal machine frame. Fission chamber controller: + IC2 reactor chambers.
   - Remove the IC2 HV compact solar -> Ultimate Hybrid 1:1 conversion, if it exists.
   - Write questline-steel.zs.disabled (left off).
   - Alchemistry: remove combiner outputs for diamond, nether star, ender pearl, iridium, emerald and AE2/Avaritia items. Components, fragments, the Star Core and the Star can't be dissolved.
5. Quest book: loot crates Common, Uncommon, Rare and Epic.
   - Ch 8 Endgame Tech: 22 quests.
   - Ch 9 Integration: 31 quests, plus the 3 table quests, the Automation Interface and the Chemistry Line.
   - Ch 10 Megafactory: 27 goals, plus Periodic Table (elements 1-118), then the gate The Factory Grows.
   - Ch 11 Ascension: the Avaritia and Draconic chains, the Ultimate Singularity, 9 fragments, Star Forge, Star Core, then FINAL "The Factory Must Grow", subtitle "Craft the Tekxit Star". It announces to the server and gives an Epic crate.
   - Optional side chapters (1-3 quests per side mod):
     - A Adventure and Dimensions
     - B Combat and Dungeons
     - C Magic
     - D Farming and Food
     - E Logistics and Logic
     - F Building and Decor
     - G Resources
     - H Power Milestones
     - I Chemistry
   - Never target named pets, and never ask for more animals.
   - Full per-quest lists: see the thread's PC instructions from 2026-12-07 (same content as the doc sections).
6. Sync and test
   - Copy scripts, resources and configs to the test client.
   - Boot clean with nobody online (baseline 172 errors / 481 warnings).
   - If possible, a TestBot client check.
   - Leave staging STOPPED.
   - Write homebrew\questline\endgame-build-results.md and update book-results.md and the book copy.
   - Priority if short on room: items, machines and recipes first, then chapters 8-11, then gates, then side chapters.

## Part 2: Alchemistry download
- Get the newest 1.12.2 Alchemistry, plus A Lib, plus Forgelin only if forgelin-continuous 2.3.20.0 doesn't satisfy it. Use official pages; record hashes and licences.
- Install in staging and the test client.

## Part 3: Nomifactory mechanics (added 2026-12-08 02:30 UTC; doc section "Nomifactory mechanics: what's covered and what's added")
Cougar asked "what mechanics from nomi factory do we still need to add?". Under his standing "handle it yourself", these are added to the build. All of it goes on the test copy only.

- Micro Miners
  - CoT items micro_miner_t1..t6. Their recipes use that chapter's parts:
    - t1: heavy-duty plates + basic wafers
    - t2: desh + IC2 advanced circuits
    - t3: titanium + Integrated Circuits
    - t4: Hyperalloy + Quantum Circuits
    - t5: Dimensional Shards + Living Matrix
    - t6: Stellar Circuits + neutronium
  - MMCE "Launch Station" (GC launch pad blocks + Thermal/IC2 casings). Input: 1 miner + GC fuel (1,000 mB x tier) + RF. Output: a batch per tier:
    - t1: common ores
    - t2: yellorite, uranium and platinum ore
    - t3: iridium ore, certus, sky stone
    - t4: draconium ore, meteoric iron, desh, titanium
    - t5: the renewable dimension drops used in Dimensional Shards
    - t6: heavy Alchemistry elements + DE chaos shard fragments (if the item exists)
  - Batch sizes get tuned on the test server.
  - Quests: one per tier (t1 in Ch 7, t2-t3 in Ch 8, t4 in Ch 9, t5-t6 in Ch 11), plus Ch 10 "Mission Control": consume 256 t4 miners. Note: Ch 7 is already written, so add the t1 quest to it.
- Tiered circuits
  - CoT integrated_circuit: AE2 logic processor + IC2 advanced circuit + EnderIO pulsating crystal. Needed by the Laser Drill, Quantum Quarry and Octadic Capacitor (add to G12, G13, G14).
  - Quantum Circuit: add 2 Integrated Circuits.
  - CoT stellar_circuit: 2 Quantum Circuits + Dimensional Shard + oganesson + neutronium, EC combination. Needed by the Star Forge controller or blueprint, the 9x9 recipes and the Matter fragment.
  - Quests in Ch 8, Ch 9 and Ch 11.
- Beyond the Star: an optional chapter unlocked by the final quest. Creative items are crafted on the 9x9 table, each consuming 1 Tekxit Star:
  - Thermal creative energy cell
  - Thermal creative fluid tank
  - AE2 creative storage cell
  - Botania creative mana pool
  - DE creative capacitor
  - Use the nearest creative item if an id is missing.
  - The quest text warns that creative items remove all limits.
- Left out: quest currency/shop (FTB Quests 1.12 has none), void start, GregTech.

## Part 4: Chemistry and gases (added 2026-12-08; doc section "Chemistry and gases")
Cougar asked "How can you incorporate chemistry and all of the required gases and stuff into the mod pack". Add this under his standing "handle it yourself". Test copy only. No extra mod beyond Alchemistry (Part 2).

- Gases are fluids
  - Make them as ContentTweaker fluids with gaseous=true and a negative density, the way GregTech CE handles gases in 1.12.
  - Existing pipes, tanks and AE2 fluid cells carry them: Thermal fluiducts and EnderIO conduits included.
  - No leaks or explosions. The only lag is a few extra fluid ids.
- CoT fluids (gaseous unless marked liquid):
  - Gases: hydrogen, oxygen, nitrogen, argon, chlorine, helium, sulfur dioxide, ammonia, methane, ethylene, trichlorosilane.
  - Liquids: sodium hydroxide solution, sulfuric acid, hydrochloric acid, nitric acid, aqua regia, molten polyethylene.
  - Cryogenic liquids: liquid nitrogen, liquid hydrogen, liquid oxygen, liquid helium, cryogenic rocket fuel.
  - Reuse any fluid the pack already has (check the registry dump for hydrogen, oxygen, methane, sulfuric acid from GC, Thermal, IC2 or Alchemistry) and only make the missing ones.
- CoT items: platinum group sludge, doped wafer, polyethylene sheet, ammonium nitrate, superconducting wire.
- Six MMCE plants. Casings come from different mods so each plant needs 2-3 mods:
  1. Electrolytic Cell: water + RF -> hydrogen + oxygen; brine/salt water -> chlorine + sodium hydroxide.
  2. Air Separation Plant: RF only (air) -> nitrogen + oxygen + a little argon; rare helium as a byproduct.
  3. Distillation Tower (multi-height): oil or crude -> methane + ethylene + residue; liquid air fractions.
  4. Chemical Reactor: sulfur + oxygen -> sulfur dioxide -> sulfuric acid (with water); hydrogen + chlorine -> HCl; nitrogen + hydrogen -> ammonia; ammonia + oxygen -> nitric acid; nitric + HCl -> aqua regia; ethylene -> molten polyethylene -> sheets; silicon + HCl -> trichlorosilane; ammonia + nitric -> ammonium nitrate; silicon + trichlorosilane + Alchemistry boron or phosphorus -> doped wafer.
  5. Cryogenic Liquefier: nitrogen, hydrogen, oxygen and helium -> their liquids; liquid hydrogen + liquid oxygen -> cryogenic rocket fuel.
  6. Ore Leacher: ore + sulfuric acid -> 4x dust + platinum group sludge; sludge + aqua regia -> platinum, iridium, osmium (renewable iridium).
  - Optional Atmospheric Collector on Mars and Venus (carbon dioxide, argon, helium). Only if MMCE 2.3.2 has a dimension requirement; otherwise skip it and say so.
- Tie-ins (edit the existing recipes):
  - Integrated Circuit needs 1 doped wafer.
  - Quantum Circuit needs 2 doped wafers + 4 polyethylene sheets.
  - Stellar Circuit needs 8 superconducting wire.
  - Stabilised Coolant needs 1,000 mB liquid helium.
  - Living Matrix needs ammonium nitrate.
  - Hyperalloy uses aqua-regia iridium.
  - Micro Miners t3+ need cryogenic rocket fuel instead of GC fuel.
  - Superconducting wire: Hyperalloy + liquid helium in the Cryogenic Liquefier.
- Quests:
  - Ch 8: Electrolytic Cell, Chemical Reactor, sulfuric and hydrochloric acid, Ore Leacher, platinum refining, first doped wafer.
  - Ch 9: Air Separation, Distillation Tower, Liquefier, ammonia, nitric acid, aqua regia, polyethylene.
  - Ch 10 consumed goals: "Acid Works" 256,000 mB sulfuric acid, "Plastic Empire" 2,048 polyethylene sheets, "Cryo Reserve" 128,000 mB liquid helium.
  - Ch 11: superconducting wire and cryogenic rocket fuel.
  - Side chapter I (Chemistry): Alchemistry elements and compounds, plus one quest per gas.
- Report in endgame-build-results.md which fluids were reused and which were new, and whether the Atmospheric Collector went in.
