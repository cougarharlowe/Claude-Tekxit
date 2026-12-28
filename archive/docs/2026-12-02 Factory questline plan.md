# Tekxit factory questline plan

Dec 2, 2026 · Cougar  Harlowe

## Short answer

Add FTB Quests (2 small jars), then build a quest book of 10 main tier chapters and 6 side chapters, about 400 quests in the first pass (Nomifactory has 774). Sixteen small recipe changes chain the mods into one ladder, so each tier's key machine needs parts from the tiers before it. The book ends in bulk goals that only a fully automated factory can reach, such as 16 AE2 singularities, 32 ludicrite blocks and 1.2 billion RF delivered.

This plan comes from 17 per-mod-group reports (all in `tekxit-update/questline/research/`). Nothing has changed on your PC or server yet.

| Decision | Recommendation | Why |
| --- | --- | --- |
| Quest mod | FTB Quests + Item Filters | Uses the FTBLib you already have for YABBA; has energy, fluid and mana tasks; full in-game editor |
| Tier gate recipes | Yes, tested on the test server first | Without them most mods run side by side instead of as a ladder; recipe changes never touch placed blocks |
| Make steel a real tier again | Later, optional | The pack smelts iron straight into steel; undoing that touches IC2 Classic recipes, so it needs its own test |
| Team progress | One shared team for the server | You build one factory together; per-player is also possible |
| Credit for what you already built | Detect tasks, then an admin command completes early chapters | Your world already has a reactor, 31 ME controllers and 4 space stations |

To start building, type in the thread: **yes, add FTB Quests to the test server**

## Quest mod: FTB Quests

FTB Quests is the only 1.12.2 quest mod that can ask for energy, fluids and mana, and it takes deliveries straight from pipes or AE2. It needs FTBLib 5.4.7.2, which is already in the pack, so YABBA and everything else stay as they are.

|  | FTB Quests (recommended) | BetterQuesting (fallback) |
| --- | --- | --- |
| Jars to add | `FTBQuests-1202.9.0.15.jar` + `ItemFilters-1.0.4.x.jar` | BetterQuesting + Standard Expansion |
| Energy goals | RF, IC2 EU, BuildCraft MJ, Botania mana into a Task Screen | none |
| Automated hand-in | Task Screen and Quest Chest accept pipes, hoppers and AE2 | manual Submit button only |
| Licence | All Rights Reserved listing, so friends download the 2 jars themselves | MIT, can go in our zip |

- Both jars go on the server and every player's game. Use build 1202.9.0.15, which fixes command rewards.
- The book is plain text files under `config/ftbquests/normal/` (one file per chapter and per quest). We can generate chapters from scripts, keep them in your repo and still edit in game.
- Set `autocreate_mp=true` in the FTBLib config so every player gets a team on join. A player with no team can't progress.
- Task types we use: item (detect or consume), fluid, RF/EU/MJ/mana, kill, dimension, advancement, checkmark, XP.
- Reward types we use: items, choice of items, tiered loot crates, XP and commands.
- Server cost is small: detection is event-driven, and Task Screens are ordinary blocks.

## Design rules

The book follows the patterns that make Nomifactory work, measured from its quest file: 774 quests, 566 of them only check that you have something, and the hard parts are the big deliveries at the end.

1. **Check, don't take, by default.** Most item tasks only look in your inventory. About 10 to 20% take the items, and those say "(consumed)" in the title.
2. **One gate quest per tier.** It asks for the tier's signature machines; the next chapter unlocks from it.
3. **Multiblocks are checked by their parts.** The quest mod can't see a formed structure, so a multiblock quest asks you to hold its full block list, or uses an advancement or a tick box.
4. **Energy, fluid and bulk goals go through a Task Screen** fed by cables, pipes or AE2, so the factory has to deliver, not you.
5. **Rewards help, never skip.** Tiered loot crates and useful items, nothing from a later tier.
6. **Ore dictionary everywhere.** "Any copper ingot" counts copper from every mod.
7. **The endgame is a chain of giant builds and bulk deliveries**, and the final quest needs all of them.

**Lag rules for this world** (from the earlier performance work):

- No quest asks for more animals; the world already holds about 12,700 Animania animals.
- At most 1 or 2 quarries or chunk loaders per quest; endgame ore comes from the IF Laser Drill or XU2 Quantum Quarry.
- Kill quests use common mobs and bosses, never named pets (Jeffrey Oh, the named wolf and penguin).
- Stockpile goals are consumed, so finished quests don't leave a full Indexer behind.
- A few Task Screens at the main base, not one per quest.

## Tier ladder and gate recipes

Today most mods in the pack can be started on day one, so there is no ladder to climb. Sixteen recipe changes fix that: each tier's key machine needs a part made in an earlier tier, often from a different mod. Placed machines keep working; only new copies cost more.

*Diagram: Each tier needs parts made in the tiers before it (quest ladder · 10 chapters, 16 gates, 6 side chapters)*

Gate recipes sit on the arrows. Side chapters (dashed) open beside the chapter they point to.\
Ch 0 · Welcome · How the book works, team setup, lag rules\
Ch 1 · Stone and Smeltery · Tinkers' Construct, vanilla basics, storage\
Ch 2 · Steam and Steel · Railcraft coke oven and blast furnace, BuildCraft engines\
Ch 3 · Electric · Thermal frame, IC2 LV, EnderIO alloys, Energy Converters\
Ch 4 · Industrial · Thermal Reinforced, EnderIO chassis, IC2 MV, oil, plastic\
Ch 5 · Digital · AE2 network, processors, autocrafting\
Ch 6 · Fission · Extreme Reactors, IC2 nuclear and HV, signalum\
Ch 7 · Space · Galacticraft: Moon, Mars, asteroids, Venus\
Ch 8 · Endgame tech · Resonant, Quantum suit, quantum bridge, Laser Drill, ludicrite\
Ch 9 to 11 · Integration to Ascension · Components, supply lines, bulk goals, the Tekxit Star\
G1, G2: Tinkers and Thermal parts · G3, G4: Thermal frame, steel plates · G5, G6: Thermal frame, EnderIO chassis · G7, G8: Thermal glass, AE2 processor · G9: Thermal frame and dynamo · G10 to G16: desh, iridium, AE2, fiery · All Ch 8 gate quests\
Side chapters\
Farming and Food · Feast Factory goal at the end\
Adventure · Fiery ingots (G16), nether stars\
Resources · 2x, then 3x, then endless ore\
Logistics and Logic · Item handling, XU2 Quantum Quarry\
Magic · Mana, blaze rods, Gaia's Fall\
Power Milestones · 1M to 1B RF, plus EU, MJ, mana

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

## Main chapters

Ten chapters climb from stone tools to the megafactory, about 280 quests. Each ends in a gate quest that unlocks the next chapter. Quest counts are first-pass estimates; "(consumed)" marks tasks that take the items.

### Ch 0 · Welcome (about 6 quests)

Tick-box quests that explain the book: checked versus consumed tasks, Task Screens, team setup, loot crates and the lag rules.

### Ch 1 · Stone and Smeltery (about 25)

Tinkers' Construct, vanilla basics and storage.

- Timber: 16 logs of any kind. Then Tool Station, Part Builder and a first Tinkers pickaxe.
- Bigger Chests: an iron chest. Pack It: a backpack.
- The Smeltery: controller, drain, seared tank, faucet, casting table and basin.
- Ore Doubling: 64 iron ingots (consumed). Bronze Age: 32 bronze ingots (consumed).
- Into the Nether, Islands in the Sky (both slime saplings), Hammer Time.
- **Gate, Gearing Up:** a gear cast, 4 bronze gears and a Seared Bricks block, the part G1 adds to the Thermal frame.

### Ch 2 · Steam and Steel (about 25)

Railcraft coke oven and blast furnace, BuildCraft engines and pipes, the first Thermal dynamo.

- Bricks and Smoke: the 26 bricks of a coke oven. Black Gold: 32 coal coke (consumed).
- Proof of Fire: 16 slag, which only the blast furnace makes.
- Plated: 32 iron plates from the Railcraft hand press.
- Redstone and Stirling engines, wooden and stone pipes, a BuildCraft tank and pump.
- Copper and Tin, Gears of Industry, First Steam (Thermal Steam Dynamo).
- Pressure Rising: a low-pressure boiler. Iron Horse: a steam locomotive.
- **Gate, Industrial Revolution:** a blast furnace, a Steam Dynamo and a Stirling Engine.

### Ch 3 · Electric (about 35)

Thermal's first machines, IC2 Classic LV, EnderIO simple machines and the Energy Converters bridge.

- The Frame: a Thermal Machine Frame (needs the seared bricks from G1).
- Pulverizer and Redstone Furnace, then the Induction Smelter.
- Alloy Basics: 32 invar, 32 bronze, 16 constantan (consumed).
- Wired Up: leadstone fluxducts, itemducts and fluiducts.
- IC2: treetap and rubber, Machine Block, Macerator, Compressor, Extractor, BatBox, Generator.
- EnderIO: Grains of Infinity, Simple Alloy Smelter, binder composite, first alloys (electrical steel, energetic, conductive iron).
- RF to EU: an Energy Converters bridge with one EU and one MJ producer (gated by G2).
- **Gate, Three Currencies:** hold the converter set and tick the box once one machine runs on each of RF, EU and MJ.

### Ch 4 · Industrial (about 40)

Thermal Hardened and Reinforced, EnderIO industrial and conduits, IC2 MV, BuildCraft oil, Industrial Foregoing plastic and Railcraft Charge.

- Hardened upgrade kit, 32 Hardened Glass (consumed), Magma Crucible and Fluid Transposer.
- IC2 MV: carbon plate, advanced alloy, advanced circuit, Advanced Machine Block (steel plates via G4), Energy Crystal, MFE.
- EnderIO: Industrial Machine Chassis, Alloy Smelter and SAG Mill, conduits of all four kinds, 32 dark steel (consumed), travel anchors.
- BuildCraft: a Quarry (Thermal frame via G3), an oil pump, distillers, then 8 buckets of fuel piped into a Task Screen (consumed).
- Industrial Foregoing: latex to plastic, 64 plastic (consumed), then the washing, fermenting and sieving ore line.
- Railcraft Charge: 2 charge motors, a steam turbine, a charge feeder and wire.
- **Gate, Factory Floor:** a Thermal Reinforced upgrade kit, an EnderIO Industrial Chassis, an IC2 Advanced Machine Block and 64 plastic (consumed).

### Ch 5 · Digital (about 30)

Applied Energistics 2 from meteorites to autocrafting. Most quests here use AE2's own advancements, so your existing network counts.

- Rocks From the Sky and Meteorite Hunter, then all 4 inscriber presses.
- Fluix Alchemy: 32 fluix crystals (consumed). The Three Processors: 16 of each (consumed).
- ME Controller (Thermal frame via G5), first storage cell, 128 channels.
- Assembly Line: 8 Molecular Assemblers (EnderIO chassis via G6) and 8 interfaces.
- A Real Brain: a crafting CPU with 4 16k storages and 8 co-processors.
- AE2 Stuff: Pattern Encoder and 2 crystal growers.
- **Gate, The Network Thinks:** deliver 256 Engineering Processors into a Quest Chest (consumed), which only autocrafting makes practical.

### Ch 6 · Fission (about 30)

Extreme Reactors, IC2 nuclear and HV, Thermal's signalum and elemental mobs.

- 64 yellorium ingots, then a reactor's full parts list: controller, casings, Hardened-Glass reactor glass (G7), fuel rods, access port, power tap.
- Turbine Hall: Turbine Controller (AE2 processor via G8), rotor bearing and 80 blades.
- A Weirding Gadget beside the reactor, so it keeps running on the server.
- IC2 HV: Lapotron Crystal, MFSU, a nuclear reactor with 6 chambers, Mass Fabricator, 16 UU-Matter (consumed).
- Thermal: kill 10 each of Blizz, Blitz and Basalz, 16 of each elemental dust, 64 signalum (consumed), lumium.
- **Gate, Critical Mass:** deliver 100 million RF and 10 million EU into Task Screens.

### Ch 7 · Space (about 35)

Galacticraft from the first wafers to Venus.

- Aluminum Age, Silicon Valley, Circuit Fabricator and first wafers, Electric Compressor.
- Heavy Duty: 32 heavy-duty plates (consumed). NASA Workbench (Thermal frame via G9).
- Refinery and fuel loader, 8 full fuel canisters (consumed), Tier 1 rocket.
- Moon: 64 meteoric iron, the skeleton boss. Mars: 128 desh (consumed), the creeper boss.
- Asteroids: 128 titanium. Venus: the spider queen and geothermal generators.
- Home in Orbit: a space station (you already have 4).
- **Gate, Space Program:** a Tier 3 rocket plus 64 compressed desh and 64 compressed titanium (consumed).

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

## Mods worth adding

Six mods would give the book a true final tier, Chapter 10 · Ascension, above the megafactory. None of them is in your pack today, all have 1.12.2 builds, and together they add little server load. The final quest would move to chapter 10.

All six were added to the test server and test client on 2 December, along with FTB Quests.

| Mod | What it adds | Where it fits | Cost or risk |
| --- | --- | --- | --- |
| Extended Crafting (+ Cucumber) | Crafting tables up to 9x9, powered combination crafting, a Quantum Compressor for bulk sinks | The expert recipes and Tier Cores in chapters 8 to 10 | Light; every recipe is ours to write |
| Avaritia | Neutronium Compressor, 9x9 Extreme Crafting Table, the Infinity ingot and gear | Final goal: an Infinity ingot that needs singularities of every metal | Light; needs CodeChickenLib, already in. Infinity gear is overpowered, but only at the very end |
| Modular Machinery: Community Edition | Custom multiblocks we design, running recipes we write | Megastructures, such as a "Stellar Forge" turning huge power into nether stars | Light; the work is designing and balancing them |
| ContentTweaker (+ its Base library) | Custom items, blocks and fluids from scripts | The Tier Core chain and custom circuits | Very light |
| Draconic Evolution (+ Brandon's Core) | Draconium from the End, fusion crafting, the giant Energy Core, the Chaos Guardian boss, the Draconic reactor | A final boss and final power storage | Medium; its reactor can explode and its gear is very strong. Its ore and the Chaos island only appear in new End chunks |
| Deep Mob Learning | Data models trained by killing mobs, then mob drops made from RF in a simulation chamber | Nether stars, blaze rods and pearls for the big goals | Light, and it cuts lag because it replaces mob farms |

**Good content, optional:**

- **Immersive Engineering + Immersive Petroleum:** big visual multiblocks (arc furnace, excavator, refinery) for chapters 2 and 4. Overlaps Railcraft's coke oven and blast furnace.
- **PneumaticCraft: Repressurized:** pressure machines, drones and an assembly line for chapter 4. A second oil and plastic chain.
- **Environmental Tech:** six tiers of void ore miners with very expensive top tiers. Overlaps the Laser Drill; its library looks to be in your mod list already.
- **Game Stages + Recipe Stages:** a mod's items can't be crafted until its quest is done, so the book becomes the real progression. Items you already have keep working.
- **Blood Magic:** a second magic tree with altar tiers and rituals. It draws power from mobs or your health, so it pushes against the lag rules a little.

**Not recommended for this world:** GregTech CE (it replaces hundreds of recipes, adds its own ores and turns this into a different pack), Mekanism (5x ore processing makes resources easier, and it overlaps almost every tech mod), NuclearCraft (a third reactor system), and Lycanites Mobs or Ice and Fire (more mob lag, and dragons wreck terrain).

Every added jar is tested on the test server first, with start-up time and memory measured, since the server already runs about 190 mods. Exact versions, dependencies and licences get checked at download, and friends need the same jars. To add the six, type: **yes, add the recommended endgame mods to the test server**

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

## Your existing world

Your world is already deep into the ladder: a 336-rod reactor, 31 ME controllers, IC2 HV, 4 space stations, 13 Twilight trophies and a BuildCraft refinery. The book credits that without making you rebuild it.

1. **Checked item tasks complete on their own** when someone holds the item, and advancement tasks complete for anyone who already has the advancement (AE2, Twilight Forest, Extreme Reactors and others).
2. **Placed builds the mod can't see** (the reactor, the ME network, the stations) get credited by an admin command, `/ftbquests change_progress complete <team> <quest or chapter>`, one quest or chapter at a time. We walk through the chapters together and you say which are done.
3. **Consumed quests are never auto-completed.** You hand in from your stock if you have it, which also clears out some of the base.
4. **Gate recipes don't touch what's placed.** Only new copies of those machines cost more.
5. **Everything is tried on the test server first**, on a copy of the world, before the live server or your game changes.

## How we build it together

All building happens on the test server first. Your live server, your game and the world change only at the last step, after you type an OK.

1. **Add the mod to the test server.** You type *yes, add FTB Quests to the test server*. The PC session downloads the 2 jars, checks them, and adds them to the test server and a test copy of your game.
2. **Make a sample chapter.** One quest of each task type, made in the in-game editor, so the file format we generate matches the mod exactly.
3. **Dump the item list.** A list of every item id on the test server, so every quest and gate recipe uses real ids.
4. **Write chapters a few at a time.** A script writes the quest files and checks every id against the list. Chapters 0 to 2 come first.
5. **You play them** on the test server and tell me what to change.
6. **Add the gate recipes** as one CraftTweaker script on the test server (needs your OK, since it changes recipes).
7. **Repeat** steps 4 to 6 for the later chapters, then credit your existing progress.
8. **Go live** when you type the OK: the book and 2 jars on the live server and your game. Friends download the same 2 jars.

The quest files can also go in your GitHub repo so every change is saved; that needs your OK before the first push.

### Last side project: a Final Castle boss

The official Twilight Forest has no finished final boss in any version yet, so there is nothing to port. Fan add-ons exist (Castle Keeper, the Twilight Lord, the Adherent High Priest), but only for Minecraft 1.20.1 and 1.21.1, and most are All Rights Reserved. The plan is our own small add-on for 1.12.2, built after the questline is in:

- It swaps the placeholder Kobold that the castle's boss spawner makes for a real boss, without editing Twilight Forest itself.
- It uses GeckoLib, already in your pack, for an animated model.
- Two or three fight phases, a trophy, and a drop that the Adventure chapter's last quest asks for.
- The code is ours, so friends can have it. The Twilight Lord add-on is MIT-licensed, so we can borrow its fight design with credit.

The hardest part is the model and animations, not the code. It gets built and tested on the test server, like your fix mod.

## Open checks

These get settled on the test server during build steps 1 to 4; none of them changes the plan's shape.

- [ ] Exact Item Filters build (1.0.4.x), and whether FTB lets its jars go in a modpack zip.
- [ ] Exact quest file syntax and the `change_progress` option names (the sample chapter settles both).
- [ ] That the EU Task Screen takes IC2 Classic cables up to EV without exploding, and that MJ and RF screens take BuildCraft engines, EnderIO conduits and Thermal ducts.
- [ ] Item ids marked unverified in the reports (Thermal frame metas, AE2 Engineering Processor, Galacticraft heavy plating, IC2 Advanced Machine Block, IF Laser Drill): the item list settles them.
- [ ] Whether CraftTweaker can edit the Galacticraft NASA Workbench and Rocket Engine recipes (G9).
- [ ] Whether credited quests should hand out their rewards, or skip them so early loot doesn't flood the base.
- [ ] Twilight Forest's final castle boss isn't finished in any version yet (see the last side project), so its last quest is "reach the castle".
- [ ] Yellorite only spawns below Y 32 in new chunks; the reactor chapter may need a pointer to fresh terrain.

The 17 research reports behind this plan are in the project files under `tekxit-update/questline/research/`. The magic, farming and dimension reports are earlier drafts, so those chapters get the most checking.
