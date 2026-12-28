# PC job: build the whole endgame on the test copy, boot it, check for bugs (2026-12-08)

## Owner's words, 2026-12-08 02:54 UTC (18:54 his time, Pacific)
"ok you can turn on the test copy right now and run it all and check for bugs"

This is the go-ahead to stop or start staging now and run the full build below (Parts 1-4), then test it. It replaces any instructions from 2026-12-07 that may still be queued. If some steps are already done, check what exists and carry on from there; don't redo or duplicate them.

## Ground rules
- Test copy only: Desktop\Tekxit-update\staging-server and homebrew\test-client.
- Leave untouched: the real server (Tekxit-3.14-Pi-custom), Technic (Downloads\Technic and Desktop\Games\Technic) and Desktop\Claude Tekxit.
- Before any stop, restart or write on staging, check that nobody is online. If someone is, wait.
- Keep backups small (configs, scripts, resources) and make no world copies. Cougar has his own backups.
- Don't touch Hamachi or server-ip.
- Don't put personal account details in any file or log.
- Quests never target named pets (Jeffrey Oh, the named wolf and penguin) and never ask for more animals.
- Download OK (Cougar's words, 2026-12-08 01:48 UTC: "add chemisty sl a cehemical mod"):
  - Alchemistry for 1.12.2 and A Lib.
  - Forgelin only if forgelin-continuous 2.3.20.0 doesn't satisfy it.
  - Official pages only (CurseForge, Modrinth or the author's GitHub releases). Record the hashes and licences.

## Bug check after the build
1. Boot staging with nobody online.
   - Compare errors and warnings against the 172 / 481 baseline.
   - List every new line that comes from CraftTweaker, ContentTweaker, Modular Machinery, Extended Crafting, Avaritia, Alchemistry or FTB Quests.
2. Scripts: CraftTweaker log (crafttweaker.log) has no ERROR lines from the questline scripts. Every recipe the scripts add actually exists after load.
3. Modular Machinery: every machine JSON loads, and every machine recipe loads (no "invalid recipe" or missing-ingredient lines).
4. FTB Quests:
   - Note the load summary (chapters / quests / tasks / rewards).
   - Scan every item and fluid id in the book against the registry dump (re-dump after the new mods).
   - Any missing id is a bug: fix it or swap in the nearest real item, and list each swap.
5. Recipe conflicts: run /ct conflict (or the CraftTweaker equivalent) and check that no gate recipe is shadowed by an older one.
6. If possible, do a TestBot client check: join, open the book, and confirm the custom items render with textures and names (no missing-texture squares or raw keys).
7. Fix what you find, reboot, and repeat until clean or until only harmless lines are left. Say which lines you judged harmless and why.

## End state
- Cougar asked to turn the test copy on, so leave staging RUNNING at the end, freshly booted with everything loaded, so he can join with homebrew\Play-Tekxit-test.bat. Once he's online, treat staging as read-only.
- If a bug blocks a clean boot and you can't fix it, leave staging stopped and say what blocks it.
- Write homebrew\questline\endgame-build-results.md. Update book-results.md and the book copy.
- Report back in one message:
  - what was built
  - the boot numbers
  - every bug found and how it was fixed
  - what's still open
  - whether staging is running


(Full build spec, Parts 1-4.)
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
   - End state: see "End state" at the top (this time leave staging RUNNING).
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

## Appendix: design sections from the plan doc (per-quest lists, gates, goals, components, chemistry)
(Source: claude.ai doc "Tekxit factory questline plan", rev 35. Where this appendix and Parts 1-4 differ, Parts 1-4 win.)

## Tier ladder and gate recipes

Today most mods in the pack can be started on day one, so there is no ladder to climb. Sixteen recipe changes fix that: each tier's key machine needs a part made in an earlier tier, often from a different mod. Placed machines keep working; only new copies cost more.

&#91;embedded content: quest ladder · 10 chapters, 16 gates, 6 side chapters\]

The left column is the main line, and each arrow carries the gate recipes from the table below. Side chapters open beside the chapter they point to and feed it.

| Gate | Opens | Recipe change | What it forces |
| --- | --- | --- | --- |
| G1 | Ch 3 Electric | Thermal Machine Frame also needs 1 Seared Bricks block | Tinkers smeltery before Thermal |
| G2 | Ch 3 Electric | Energy Converters need a Thermal Device Frame + Redstone Transmission Coil | RF to EU/MJ bridges after the first Thermal machines |
| G3 | Ch 4 Industrial | BuildCraft Quarry: centre iron gear becomes a Thermal Machine Frame; Combustion Engine iron gear becomes a steel gear | No quarry or oil power before Thermal |
| G4 | Ch 4 Industrial | IC2 Advanced Machine Block needs steel plates (Railcraft Rolling Machine or Thermal Compactor) | A plate line before IC2 MV |
| G5 | Ch 5 Digital | AE2 ME Controller needs a Thermal Machine Frame | AE2 after Thermal |
| G6 | Ch 5 Digital | AE2 Molecular Assembler: crafting table becomes an EnderIO Industrial Machine Chassis | Autocrafting after EnderIO's alloy line |
| G7 | Ch 6 Fission | Extreme Reactors config `requireObsidianGlass=true` (glass and fuel rods need Thermal Hardened Glass) | Induction Smelter before reactors |
| G8 | Ch 6 Fission | Turbine Controller: comparator becomes an AE2 Engineering Processor; Reactor Controller: diamond becomes a Thermal Machine Frame | Turbines after AE2 |
| G9 | Ch 7 Space | NASA Workbench: crafting table becomes a Thermal Machine Frame; Rocket Engine: oxygen vent becomes a Thermal Compression Dynamo | Space after fuel power |
| G10 | Ch 8 Endgame | EnderIO End Steel Chassis needs a Galacticraft Heavy Duty Plate | Top EnderIO tier after the first rocket |
| G11 | Ch 8 Endgame | AE2 Quantum Ring needs a Galacticraft desh or titanium plate | Quantum bridges after Mars |
| G12 | Ch 8 Endgame | Industrial Foregoing Laser Drill needs a desh plate + AE2 Engineering Processor | Endless ore after space and AE2 |
| G13 | Ch 8 Endgame | XU2 Quantum Quarry needs an Extreme Reactors blutonium block | Endless ore after a running reactor |
| G14 | Ch 8 Endgame | EnderIO Octadic Capacitor: glowstone block becomes an AE2 Engineering Processor | Best upgrades after AE2 |
| G15 | Ch 8 Endgame | Thermal Resonant Upgrade Kit needs an IC2 Iridium Plate | Thermal's top tier after IC2's |
| G16 | Ch 8 Endgame | EnderIO Dimensional Transceiver needs a Twilight Forest Fiery Ingot | Adventure feeds tech |

- All but G7 are crafting-table recipes in one new CraftTweaker script. Thermal and EnderIO machine recipes can't be changed without extra mods, so the gates stay on the grid.
- Every item id gets confirmed from a registry dump on the test server before the script is written.
- Also possible later: Cryo-Stabilized Fluxduct needs a reactor item, Infinity Drill needs Enderium blocks, blutonium made in the Induction Smelter instead of by hand.
- Steel: the pack's script turns any iron ingot into steel in a furnace, so steel can't gate anything. Making it a real tier means removing that line and re-adding IC2 refined iron. That's a separate decision with its own test, because IC2 Classic recipes use that steel.

### Ch 8 · Endgame tech (about 35)

The top tier of every tech mod, each locked behind another mod's top tier.

- Thermal: 32 enderium (consumed), Resonant upgrade kit (IC2 iridium via G15), a full Resonant Energy Cell.
- IC2: 4 iridium plates, the Quantum suit, an Ultimate Hybrid Solar.
- EnderIO: vibrant alloy, Octadic Capacitor (G14), 64 end steel (consumed), the Enhanced machine line (G10), Dimensional Transceiver (G16).
- AE2: Quantum Network Bridge (G11), first singularity, a 64k fluid cell.
- Endless ore: IF Laser Drill (G12) with lenses, XU2 Quantum Quarry (G13).
- Extreme Reactors: the first ludicrite block.
- **Gate, Infinite Resources:** Laser Drill and Quantum Quarry both feeding AE2, proved by delivering 4,096 ores into a Quest Chest (consumed).

### Ch 9 to 11 · Integration, Megafactory, Ascension

Chapter 9 brings in the new mods, the custom components and the seven supply lines. Chapter 10 holds the bulk goals below. Chapter 11 builds the Tekxit Star and ends with **The Factory Must Grow**. Details are in How the endgame ties together.

## Side chapters

Six side chapters, about 120 quests, run beside the main line and open as their mods become reachable. Each one feeds at least one main-line item, so nothing is busywork.

| Chapter | Mods | Key quests | Feeds the main line with |
| --- | --- | --- | --- |
| Adventure | Twilight Forest, Aether, Nether, End, Chocolate Quest, Battle Towers, Infernal Mobs | Twilight bosses in order (Naga to Snow Queen, using Twilight's own advancements), Wither, Ender Dragon, Battle Tower golems, pirate captain, Ring Bearer (angel ring) | Fiery ingots (G16), nether stars, carminite, Wither skulls |
| Magic | Botania, Reliquary, Soul Shards, Harken Scythe | Mana Pool, Runic Altar, Terrasteel, Alfheim portal, Gaia Guardian I and II, Mana Fluxfield, a Soul Shards blaze spawner | Mana to RF, blaze rods for ludicrite, Reliquary drops for the angel ring |
| Farming and Food | Pam's HarvestCraft, Growthcraft, MineColonies | Presser and Grinder, traps instead of animals, Growthcraft cheese and brewing, a MineColonies town hall and farmer | Food for the long builds; Feast Factory goal |
| Logistics and Logic | Iron Chests, YABBA, XU2, ProjectRed, ComputerCraft, Ender Storage | Barrels, XU2 pipes and transfer nodes, logic gates, a computer and turtle, Ender chest and tank, Weirding Gadget | Item handling every later chapter needs; XU2 Quantum Quarry |
| Resources | Ore mods, Nether ores, Industrial Foregoing, Thermal | Strike the Earth, Dust to Dust (256 dusts, consumed), Silver and Lead, Red Mercury (cinnabar for triple ore), Precious Group (platinum, iridium, mithril) | Ore processing at 2x, then 3x, then endless ore |
| Power Milestones | All power mods | Task Screens at 1 million, 10 million, 100 million and 1 billion RF, plus EU, MJ and mana tiers; max-rate versions for big plants | Proof the factory's power scales with each tier |

- A **Progression overview** page sits first in the book and shows the whole ladder with the gates marked.
- Kill quests never target named pets, and Adventure quests don't need mass mob farms.

## Endgame goals

Chapter 9 holds about two dozen goals that no one can reach by hand; each needs a dedicated automated line, and most pull from three or more mods. All items are consumed, so nothing piles up afterwards. The final quest, **The Factory Must Grow**, needs every one.

| Goal | Deliver | What it really takes |
| --- | --- | --- |
| Event Horizon | 16 AE2 singularities | 4,096,000 items condensed (about 18 hours at 64 items a second): junk generators into several Matter Condensers |
| Processor Foundry | 1,024 of each AE2 processor | 1,024 gold, 1,024 diamonds, 3,072 silicon, 3,072 redstone, fully autocrafted |
| Data Centre | 16 AE2 64k storage cells | 432 logic and 208 calculation processors, 1,728 certus |
| Ludicrous Speed | 32 ludicrite blocks | 1,024 cyanite, 576 enderium ingots, 64 blaze rods: reactor waste, Thermal alloying and a blaze farm |
| Breeder Program | 64 blutonium blocks | About 4,608 yellorium burned in a running reactor, waste ejected and autocrafted |
| 100k Club | 1.2 billion RF at up to 100,000 RF/t | About 4 ludicrite turbines on a big actively cooled reactor, plus cables that carry it |
| Enderium Empire | 16 enderium blocks | 108 lead, 36 platinum and 144 ender pearls' worth of resonant ender |
| Resonant Factory | 6 Resonant-level Thermal machines | 24 upgrade kits, each needing IC2 iridium (G15) |
| Manyullyn Monument | 64 manyullyn blocks | 576 cobalt and 576 ardite ingots from Nether mining |
| Octadic Bank | 64 Octadic Capacitors | 384 energetic alloy, 128 ender pearls, 64 AE2 processors (G14) |
| Sun Farm | 64 EnderIO vibrant solar panels | 2 Octadic Banks' worth of parts; 10,240 RF/t in daylight |
| Quantum Overlord | 16 Ultimate Hybrid Solars + a Quantum suit | Iridium plates from UU-Matter, so a Mass Fabricator on a big EU supply |
| Fleet Commander | 4 Tier 3 rockets | Steel, meteoric iron and desh plate lines, all compressed automatically |
| Wafer Foundry | 256 advanced wafers | 256 diamonds, 512 silicon, 256 repeaters, so an automated diamond source |
| Fuel Depot | 64 full fuel canisters | Oil pumped and refined in 4 or more refineries, canned automatically |
| Off-World Foundry | 1,024 desh + 1,024 titanium ingots | Mining on Mars and the asteroids, then processing |
| Ten Thousand Ingots | 10,000 mixed metal ingots | Laser drill or quarry into pulverizers and a 3x smelter line |
| Platinum Group Stockpile | 1,024 platinum, 256 iridium, 512 mithril | Nether ores or laser drill, byproduct sorting, 3x smelting |
| Steel Mill | 2,048 steel plates | A plate line fed by automated steel |
| Star Forge | 64 nether stars | 64 Wither kills: a wither skeleton farm and an automated Wither arena |
| Perfection | 4 Perfected Opinium cores, then a Fire Axe | Each XU2 opinium tier needs the one before plus that tier's materials, eight times over |
| Taste the Rainbow | XU2 Rainbow Generator running | All 16 XU2 generator types fuelled at once |
| Feast Factory | Bulk top-tier HarvestCraft meals, cheese and brews | Crop automation and AE2-autocrafted recipes with 15 or more inputs |
| Gaia's Fall | Gaia Guardian II defeated + a large mana delivery | Terrasteel automation and a beacon ritual |

Exact counts get tuned while we build, once we see how fast your factory runs.

## Making the endgame harder

You're roughly midgame, so chapters 0 to 5 mostly get credited and all the difficulty should sit in chapters 6 to 9. These eight changes do that without touching anything you've placed; they only change quest numbers and recipes, all tested on the test server first.

1. **Consumed gates from chapter 6 on.** Every gate quest from Fission onward takes its items, and each needs top parts from at least three mods.
2. **Ask for arrays, not one machine.** Your placed machines dodge the new gate recipes, so late quests ask for whole new arrays at the new cost: 16 Resonant machines instead of 6, 10 top turbines instead of 4.
3. **Raise the big numbers.** Event Horizon from 16 to 64 singularities. Data Centre from 16 to 64 cells. Ludicrous Speed from 32 to 64 blocks. Ten Thousand Ingots becomes Fifty Thousand.
4. **Pair huge totals with a rate cap.** Replace the 100k Club with 50 billion RF accepted at up to 250,000 RF/t. That's 2.8 hours flat out, so only a plant of about 10 top turbines finishes it in an evening.
5. **Close the shortcuts that skip the factory.**
   - Steel comes only from the Railcraft blast furnace or Thermal Induction Smelter again (the optional decision above, now recommended).
   - If the old IC2 compact solars can still be crafted, 512 basic panels turn into an Ultimate Hybrid with no iridium; remove that conversion.
   - The XU2 Quantum Quarry needs an AE2 singularity, not just a blutonium block (a harder G13).
6. **Expert recipes for about 20 top items**, each needing parts from three or more mods. For example: Ultimate Hybrid Solar needs an Octadic Capacitor, Resonant Energy Cell needs a Lapotron Crystal, AE2's 64k storage component needs an IC2 Energy Crystal, Cryo-Stabilized Fluxduct needs a reactor ingot.
7. **Shared components in every top recipe** (needs ContentTweaker, below). Five custom components each need three or more supply lines, and every top recipe needs them (next section). This is how Nomifactory forces everything through one line.
8. **Late rewards never shorten a goal.** From chapter 6 on, rewards are titles, cosmetics and tools, not materials.

## How the endgame ties together

The endgame is a web, not a ladder. Eight supply lines each run on the output of at least two others (the eighth, Chemistry, is in Big crafting tables and chemistry). Five custom components each need three or more lines. The Tekxit Star needs all of the components, so no single mod's factory can carry it.

**The seven supply lines** (chapter 9 has one quest per line, proved by a bulk delivery):

| Line | Built from | Runs on | Feeds |
| --- | --- | --- | --- |
| Power | Extreme Reactors and turbines, Thermal dynamos, Draconic Energy Core, Energy Converters to IC2 | Fluid (gelid cryotheum coolant), Ore (yellorium) | Every machine, the IC2 Mass Fabricator, the Star Forge |
| Ore | IF Laser Drill, XU2 Quantum Quarry, Thermal 3x smelting, IF ore washing | Power, Space (desh plates in the Laser Drill), Logic (sorting) | Every metal, all singularities |
| Fluid | BuildCraft oil, Thermal Magma Crucible, the Cryogenic Mixer | Mob (blaze and blizz drops), Ore (redstone, lead) | Reactor coolant, rocket fuel, Hyperalloy, Stabilised Coolant |
| Mob | Deep Mob Learning, Soul Shards, EnderIO Powered Spawner | Power (simulation chambers), Logic (polymer clay) | Nether stars, blaze rods, ender pearls, pristine matter |
| Logic | AE2 autocrafting, Extended Crafting combination crafting | Ore (certus, gold, diamonds), Power | Processors, Quantum Circuits, every assembly step |
| Space | Galacticraft rockets and Astro Miners | Fluid (rocket fuel), Power, Logic (wafers) | Desh, titanium, heavy plating, meteoric iron |
| Life | Botania mana, HarvestCraft and Growthcraft farms | Mob (pristine matter), Power (crop machines) | Living Matrix, Avaritia's stews, mana delivery |

**The five custom components** (made with ContentTweaker; every top recipe and every Star Fragment uses them):

| Component | Made in | Inputs | Ties together |
| --- | --- | --- | --- |
| Hyperalloy Ingot | Hyperalloy Foundry (Modular Machinery) | Enderium, end steel, desh and manyullyn ingots, 250 mB gelid cryotheum, 400k RF, makes 2 | Thermal, EnderIO, Galacticraft, Tinkers |
| Quantum Circuit | Extended Crafting combination crafting | AE2 engineering processor, 2 IC2 advanced circuits, 2 Galacticraft advanced wafers, 2 EnderIO vibrant crystals, 1 Hyperalloy, 500k RF | AE2, IC2, Galacticraft, EnderIO |
| Living Matrix | Bio-Reactor (Modular Machinery) | Terrasteel, 4 pristine matter, a Southern Style Breakfast, 1,000 mB water, 200k RF | Botania, Deep Mob Learning, HarvestCraft |
| Dimensional Shard | Extended Crafting 7x7 table | A renewable drop from each of Twilight Forest, the Aether, Atum, NetherEx, Dimensional Doors, the Nether, the End and the Moon, makes 2 | Eight dimensions |
| Stabilised Coolant (fluid) | Cryogenic Mixer (Modular Machinery) | 1,000 mB gelid cryotheum, 2 cyanite, 1 draconium dust, 100k RF | Thermal, Extreme Reactors, Draconic |

**Four megastructures** (Modular Machinery), each built from several mods' blocks so the building itself crosses mods: the Hyperalloy Foundry (EnderIO dark steel, Thermal hardened glass, IC2 casings), the Bio-Reactor (Botania livingrock and mana glass), the Cryogenic Mixer (reactor casings and hardened glass), and the Star Forge, which needs a block from each of 8 mods and about 1 billion RF to craft the Star.

**Eight more gate recipes** for the new mods, so each one comes after the tiers before it:

| Gate | Recipe change |
| --- | --- |
| G17 | Extended Crafting Crafting Core needs an AE2 engineering processor and an IC2 advanced circuit |
| G18 | Modular Machinery controller needs an AE2 engineering processor, an EnderIO industrial chassis and an IC2 advanced circuit |
| G19 | Deep Mob Learning Simulation Chamber needs an EnderIO soul chassis and an AE2 calculation processor |
| G20 | Draconic Fusion Crafting Core needs a Quantum Circuit and 2 Hyperalloy |
| G21 | Draconic Energy Core needs a Thermal Resonant energy cell and an IC2 Lapotron Crystal |
| G22 | Avaritia Extreme Crafting Table needs an Extended Crafting Elite table and 4 Hyperalloy |
| G23 | Avaritia Neutronium Compressor needs an AE2 Matter Condenser and 4 Hyperalloy |
| G24 | Extended Crafting Ultimate table needs 4 Quantum Circuits |

**New chapter layout.** The top of the book becomes four chapters:

- Ch 8 · Endgame Tech (about 22 quests): the top tier of every existing tech mod and endless ore.
- Ch 9 · Integration (about 31): the new mods, the components, the megastructures and the seven supply lines.
- Ch 10 · Megafactory (about 28): the bulk goals, scaled up as in the section above.
- Ch 11 · Ascension (about 31): Avaritia, awakened and chaotic Draconic, the Ultimate Singularity, the 8 fragments, the Star Forge and the final quest. It runs beside chapter 10, but the final quest needs both.

**Side chapters** become fully optional and grow to eight, with at least one quest for every side mod in the pack. Each says which main-line item it feeds: Adventure feeds Dimensional Shards, Magic and Farming feed the Living Matrix, Logistics feeds the Logic line, Resources feeds the Ore line.

**Still your call:** making steel a real tier again gets written but left switched off, and the Draconic reactor quest is optional and warns that it can explode.

## Big crafting tables and chemistry

**Big crafting tables.** Your pack already has the tables Nomifactory uses: Extended Crafting's Advanced (5x5), Elite (7x7) and Ultimate (9x9) tables, plus Avaritia's 9x9 Extreme Crafting Table. They went onto the test server on 2 December. The endgame now leans on them the way Nomifactory does:

| Table | Grid | Recipes moved onto it |
| --- | --- | --- |
| Advanced | 5x5 | IF Laser Drill, XU2 Quantum Quarry, Draconic Fusion Crafting Core, Alchemistry Fusion Chamber controller |
| Elite | 7x7 | Dimensional Shard, Draconic Energy Core, Avaritia Neutronium Compressor, Avaritia Extreme Crafting Table |
| Ultimate | 9x9 | Avaritia Infinity Catalyst, and the Tekxit Star itself |

Each table gets a quest in chapter 9. Extended Crafting's Automation Interface lets machines feed every table, so the big recipes can be automated too.

The Star is now made in two steps. The Star Forge turns the nine fragments, an Infinity Ingot, 16,000 mB of Stabilised Coolant and about a billion RF into a **Star Core**. Then the Tekxit Star is crafted around the Star Core on the 9x9 table, with Infinity Ingots and all five components.

**Chemistry: Alchemistry.** It breaks any item down into its chemical elements and compounds and builds new things from them, with machines up to fission and fusion chambers that make all 118 elements. Its 1.12.2 version needs two small libraries, Forgelin and A Lib, and it's GPL-licensed, so it can go in the friends' zip. It's queued for the test server with everything else.

It becomes an eighth supply line, Chemistry, which runs on the Ore and Power lines and feeds the components (first draft; exact elements get checked against the mod's item list):

- Hyperalloy also needs 2 tungsten, made in the fusion chamber.
- Quantum Circuit also needs a semiconductor such as germanium.
- Stabilised Coolant also needs helium, fused from hydrogen.
- Living Matrix also needs an organic compound.
- A ninth Star Fragment, **Matter**, is built around oganesson (element 118, the top of the fusion chain) with platinum, iridium and uranium elements and 2 Hyperalloy.
- A new Megafactory goal, **Periodic Table**: hold one of each of the 118 elements.
- Gates: the dissolver and combiner need a Thermal Machine Frame, the fission chamber needs IC2 reactor chambers, and the fusion chamber controller needs a blutonium block and an AE2 engineering processor on the 5x5 table.
- Shortcut closed: combiner recipes that would make endgame items straight from elements (diamonds, nether stars, ender pearls, iridium) are removed, and the five components can't be dissolved.

Mekanism and NuclearCraft were the other options. Mekanism's 5x ore processing would make resources too easy, and NuclearCraft would be a third reactor system, so Alchemistry fits better.

## Nomifactory mechanics: what's covered and what's added

Most of Nomifactory's core ideas are already in this plan. Three more get added now, and two are left out because they don't fit an existing world.

| Nomifactory mechanic | Here |
| --- | --- |
| Big crafting tables (Extended Crafting) | In: 5x5, 7x7 and 9x9, with key recipes moved onto them |
| Mob drops from data models (Deep Mob Learning) | In |
| Custom intermediate items | In: the five components |
| Custom multiblocks | In: four Modular Machinery megastructures |
| Harder "expert" recipes | In: 25 gate recipes |
| Chemistry | In: Alchemistry |
| Bulk delivery goals and one ultimate final craft | In: chapter 10 and the Tekxit Star |
| **Micro Miners** | **Added below** |
| **Tiered circuits** | **Added below** |
| **Creative items as the post-game prize** | **Added below** |
| Quest currency and a shop | Left out: FTB Quests for 1.12.2 has no shop, and loot crates do the same job |
| Void-world start and GregTech | Left out: your world already exists, and GregTech would replace hundreds of recipes |

**Micro Miners.** In Nomifactory, late resources come from mining probes you craft and send off, not from exploring. Here that also solves a real problem: your explored area is mined out, and yellorite, Draconium ore and Chaos islands only appear in new chunks. A Launch Station megastructure (Galacticraft launch pad blocks plus Thermal and IC2 casings) takes a Micro Miner, rocket fuel and power, and returns a batch of resources. There are six tiers, each crafted from that chapter's parts:

| Tier | Chapter | Built from | Brings back |
| --- | --- | --- | --- |
| 1 | 7 Space | Heavy-duty plates, basic wafers | Common ores (iron, copper, tin, lead) |
| 2 | 8 Endgame Tech | Desh, IC2 advanced circuits | Yellorite, uranium and platinum ore |
| 3 | 8 Endgame Tech | Titanium, Integrated Circuits | Iridium ore, certus quartz, sky stone |
| 4 | 9 Integration | Hyperalloy, Quantum Circuits | Draconium ore, meteoric iron, desh, titanium |
| 5 | 11 Ascension | Dimensional Shards, Living Matrix | The renewable dimension drops for Dimensional Shards |
| 6 | 11 Ascension | Stellar Circuits, neutronium | Heavy elements and Chaos shard fragments |

Each tier gets a quest, and chapter 10 adds **Mission Control**: send 256 tier 4 miners.

**Tiered circuits.** Nomifactory makes every machine tier need that tier's circuit. Here the ladder starts at chapter 8, so your early game stays as it is:

1. **Integrated Circuit** (chapter 8): an AE2 logic processor, an IC2 advanced circuit and an EnderIO pulsating crystal. The Laser Drill, Quantum Quarry and Octadic Capacitor need it.
2. **Quantum Circuit** (chapter 9): now also needs 2 Integrated Circuits. Every component and megastructure needs it.
3. **Stellar Circuit** (chapter 11): 2 Quantum Circuits, a Dimensional Shard, oganesson and neutronium. The Star Forge, the 9x9 recipes and the Matter fragment need it.

**Creative items as the post-game prize.** After The Factory Must Grow, an optional chapter, **Beyond the Star**, lets you craft creative items on the 9x9 table, the way Nomifactory ends with its Creative Tank. Each one uses up a Tekxit Star, so the factory has to keep running to earn more:

- Creative Thermal energy cell and fluid tank
- Creative AE2 storage cell
- Creative Botania mana pool
- Draconic creative capacitor

Creative items remove all limits, so this chapter is optional and the quest text says so.

## Chemistry and gases

Gases are handled as fluids, the same way GregTech does it in 1.12.2 and therefore Nomifactory. That means they flow through the pipes, tanks and AE2 fluid cells you already use, and no extra mod is needed besides Alchemistry. About 18 new gases and liquids are made with ContentTweaker, marked as gases so they float and render like gas. Six chemical plants are built with Modular Machinery.

Chemistry works in two layers that feed each other. Alchemistry is the element layer: it breaks items into elements and builds compounds, all as items. The plants are the process layer: gases, acids and plastics as fluids. Alchemistry supplies dopants such as boron and phosphorus, and the plants supply the acids and cryogenic liquids the endgame needs.

**The plants:**

| Plant | Takes in | Makes |
| --- | --- | --- |
| Electrolytic Cell | Water, or brine (water + salt) | Hydrogen and oxygen; from brine, chlorine and sodium hydroxide |
| Air Separation Plant | Power only | Nitrogen, oxygen and argon |
| Distillation Tower (tall, like Nomifactory's) | BuildCraft oil or gaseous fuel | Methane, ethylene, fuel, tar, and a trace of helium |
| Chemical Reactor | Up to 2 fluids and 2 items | Most recipes below |
| Cryogenic Liquefier | A gas and a lot of power | Liquid nitrogen, liquid hydrogen, liquid oxygen, liquid helium |
| Ore Leacher | Ore + sulfuric acid | 4 dusts per ore + platinum group sludge |

Galacticraft's Mars machines (water electrolyzer, gas liquefier, methane synthesizer) still work as the small early versions. If Modular Machinery can check the dimension, an Atmospheric Collector on Mars gives carbon dioxide and argon, and one on Venus gives sulfur dioxide from its acid clouds.

**The chemical tree** (first draft; amounts get tuned on the test server):

| Chemical | Made from | Used for |
| --- | --- | --- |
| Sulfuric acid | Sulfur + oxygen, then water | The Ore Leacher (4x ore), Mega goal Acid Works |
| Hydrochloric acid | Hydrogen + chlorine | Pure silicon, aqua regia |
| Ammonia | Nitrogen + hydrogen | Nitric acid, fertiliser |
| Nitric acid | Ammonia + oxygen + water | Aqua regia |
| Aqua regia | Nitric + hydrochloric acid | Platinum group refining |
| Platinum group refining | Platinum group sludge + aqua regia | Platinum, iridium and osmium dust: renewable iridium, no UU-Matter needed |
| Trichlorosilane | Galacticraft silicon + hydrochloric acid | Pure silicon, then Doped Wafers (with Alchemistry boron or phosphorus) |
| Polyethylene | Ethylene + oxygen | Polyethylene sheets for circuits and the Star Forge |
| Ammonium nitrate | Ammonia + nitric acid | Fertiliser for the Living Matrix |
| Cryogenic rocket fuel | Liquid hydrogen + liquid oxygen | Micro Miners tier 3 and up |
| Liquid helium | Helium from the Distillation Tower or Alchemistry fusion | Stabilised Coolant, superconducting wire |
| Superconducting wire | Hyperalloy wire cooled in liquid helium | The Star Forge and the Stellar Circuit |

**How it ties into the rest of the endgame:**

- Integrated Circuits need a Doped Wafer. Quantum Circuits need Doped Wafers and polyethylene. Stellar Circuits need superconducting wire.
- Stabilised Coolant needs liquid helium, and the Living Matrix needs ammonium nitrate.
- Hyperalloy uses iridium refined with aqua regia.
- Micro Miners from tier 3 up launch on cryogenic fuel.

**Where it sits in the book:**

- **Chapter 8:** the Electrolytic Cell, the Chemical Reactor, sulfuric and hydrochloric acid, the Ore Leacher, platinum group refining and Doped Wafers.
- **Chapter 9:** the Air Separation Plant, the Distillation Tower, the Cryogenic Liquefier, ammonia, nitric acid, aqua regia and polyethylene.
- **Chapter 10:** new goals: Acid Works (256,000 mB sulfuric acid), Plastic Empire (2,048 polyethylene sheets) and Cryo Reserve (128,000 mB liquid helium). The Platinum Group Stockpile now runs on aqua regia.
- **Chapter 11:** superconducting wire and cryogenic fuel for the top Micro Miners.
- The optional Chemistry side chapter keeps the Alchemistry machines and element quests.

Gases only need sealed storage in the sense of tanks and pipes; there are no leaks or explosions to manage. Six plants plus their pipes add little lag.

## The culmination: the Tekxit Star

The book ends with one item, the Tekxit Star. It is made from nine Star Fragments (Matter, the ninth, is in Big crafting tables and chemistry) plus an Avaritia Infinity Ingot, and every fragment needs top output from three or more mods. Only a factory where all the top mods run together can make it. The final quest is **The Factory Must Grow**, subtitled **Craft the Tekxit Star**, and the chapter 9 goals become the raw material for its fragments.

| Fragment | Made from (first draft) | Mods it ties together |
| --- | --- | --- |
| Power | Draconic Energy Core, ludicrite block, full Resonant Energy Cell, full Lapotron Crystal | Draconic, Extreme Reactors, Thermal, IC2 |
| Logic | AE2 64k storage cell, quantum entangled singularities, EnderIO Z-Logic Controller, advanced computer | AE2, EnderIO, ComputerCraft |
| Industry | Thermal Resonant upgrade kit, EnderIO End Steel chassis, IC2 Advanced Machine Block, Laser Drill lens | Thermal, EnderIO, IC2, Industrial Foregoing |
| Fission | Blutonium block, ludicrite block, nether-star uranium cell, gelid cryotheum | Extreme Reactors, IC2, Thermal |
| Space | Compressed desh and titanium, tier 3 heavy plating, iridium plate | Galacticraft, IC2 |
| Life | Gaia spirit, terrasteel block, a top HarvestCraft meal, a Growthcraft cheese wheel | Botania, HarvestCraft, Growthcraft |
| Adventure | All Twilight boss trophies, a nether star, Chocolate Quest boss drops, and later the castle boss's drop | Twilight Forest, vanilla, Chocolate Quest |
| Chaos | Draconic Chaotic Core, neutronium, Wither and Dragon pristine matter | Draconic, Avaritia, Deep Mob Learning |

How the pieces connect:

1. **Components (ContentTweaker): every fragment takes 4 of the five custom components, so every supply line has to run**.
2. **Fragments** are made by combination crafting in Extended Crafting, so every fragment also needs a powered pedestal ring.
3. **The Infinity Ingot** needs Avaritia's singularities, and its catalyst is rewritten to also need one of each component.
4. **The Star** is made in two steps: the Star Forge, a custom Modular Machinery megastructure drawing power from a Draconic Energy Core, makes the Star Core, and the Star is then crafted around it on the 9x9 table.

The exact recipes get written and tuned once the mods are on the test server and we can see their item lists.

