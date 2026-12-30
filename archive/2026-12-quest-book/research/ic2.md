# IC2 Classic 1.5.15 + Advanced Solars 1.0.8 + IC2C Tweaker 1.0.6 + Energy Control 0.1.16

Status: DRAFT v1 (written before final verification pass). Ids marked "(verified)" come from the IC2C jar
(recipe-unlock advancements, built-in achievements, lang) or from the pack's CraftTweaker scripts (CT fails on bad ids).
Everything else is "(unverified)". See "Open checks" at the end.

## 1. Role in the pack
IC2 Classic is the pack's EU tech line: an LV -> MV -> HV -> EV/IV ladder of processing machines, generators,
storage (BatBox/MFE/MFSU/PESU), the fission reactor, UU-Matter, iridium, nano/quantum armour. It spans early game
(Generator + Macerator) to true endgame (iridium/UU/quantum/plasma). Advanced Solars adds three high-tier solars whose
recipes the pack rewrote in CT; Energy Control adds info panels/alarms for monitoring reactors and storage.
IC2C Tweaker only exists so CT can add IC2 machine recipes (pack adds AE2 quartz dusts + aluminium dust to the Macerator).

World state (census-live.json): IC2 nuclear reactor x1 + reactor chambers x6, MFSU x5, MFE x1, BatBox x3,
MV-transformer x4, IC2C "hv-solar panel-classic" x5, solar panel x2, mass fabricator x1, rotary macerator x2,
singularity compressor, centrifugal extractor, vacuum canner, compacting recycler, charged electrolyzer x1 each,
induction furnace x3, "thermalgeo generator" x10, water mill x2, geothermal x2 (Nether), 240 cables.
No Advanced Solars and no Energy Control blocks are placed yet. The players are already at IC2 HV (UU + reactor).

## 2. Progression ladder (IC2 Classic tiers: LV 32, MV 128, HV 512, EV 2048, IV 8192 EU/t)
IMPORTANT pack rule: the CT "Steel fix" removes iron -> Refined Iron smelting; iron ingot now smelts to
Thermal Steel (`thermalfoundation:material:160`) and Refined Iron `ic2:itemmisc:53` converts 1:1 to TF steel.
IC2C has a config flag `enableSteelRecipes` (default false, verified in ConfigDefaults) that makes every IC2 recipe
use `ingotSteel` instead of `ingotRefinedIron`. The pack must have it ON or IC2 would be uncraftable (inferred).

### T0 Stone/Bronze (no power)
- Treetap `ic2:itemtreetap` -> Sticky Resin `ic2:itemharz` (rubber trees `ic2:blockrubwood`) (verified)
- Iron Furnace `ic2:blockmachinelv:1`, Stone Macerator `ic2:blockmachinelv:15` (verified)
- Bronze `ic2:itemmisc:52`, copper `:50`, tin `:51` ingots (verified); bronze tools/armour.
- Unlock: steel (smelt iron) + copper -> Machine Block.

### T1 LV (32 EU/t)
- Machine Block `ic2:blockmachinelv:0` (8 steel/refined iron; uncrafts back to 8 refined iron) (verified)
- Copper Cable `ic2:itemcable:1` (insulated; `:0` uninsulated), Tin/ULC cable `:10` (verified)
- Electronic Circuit `ic2:itemmisc:451` (6 copper cable + 2 redstone + 1 steel, unverified), Rubber `ic2:itemmisc:450`
- RE-Battery `ic2:itembatre` (10k EU, unverified), BatBox `ic2:blockelectric:0` (40k EU, unverified)
- Generator `ic2:blockgenerator:0`, Geothermal `:1`, Water Mill `:2`, Solar Panel `:3`, Wind Mill `:4` (unverified meta)
- Macerator `ic2:blockmachinelv:3`, Extractor `:4`, Compressor `:5`, Electric Furnace `:2`, Canning Machine `:6`,
  Recycler `:7`, Electrolyzer `:8`, Pump `:11`, Miner `:12` (verified)
- LV-Transformer `ic2:blockelectric:8` (verified)
- Unlock: compressor + macerator -> carbon and advanced alloy.

### T2 MV (128 EU/t)
- Coal dust `ic2:itemmisc:6` -> Raw Carbon Fibre `:254` -> Raw Carbon Mesh `:255` -> Carbon Plate `:256` (compressor)
- Mixed Metal Ingot (steel+bronze+tin) -> compress -> Advanced Alloy `ic2:itemmisc:257` (verified id)
- Advanced Circuit `ic2:itemmisc:452` (circuit + redstone + glowstone + lapis, unverified pattern) (verified id)
- Advanced Machine Block `ic2:blockmachinemv:0` (machine block + carbon plates + alloy, unverified) (verified id)
- Energy Crystal `ic2:itembatcrystal` (100k EU), MFE `ic2:blockelectric:1` (600k EU, unverified), MV-Transformer `:9`
- Gold cables `ic2:itemcable:2/3/4` (verified)
- MV machines: Induction Furnace `ic2:blockmachinemv:1`, Rotary Macerator `:2`, Centrifugal Extractor `:3`,
  Singularity Compressor `:4`, Vacuum Canner `:5`, Compacting Recycler `:6`, Overclocked Pump `:12` (verified)
- Upgrades: Overclocker `ic2:ic2upgrades:0`, Transformer `:1`, Energy Storage `:2` (verified)
- Mining Drill `ic2:itemdrills:0`, Diamond Drill `:1`, Chainsaw `ic2:itemtoolchainsaw`, Nano suit
  `ic2:itemarmornanohelmet/nanochestplate/nanolegs/nanoboots` (verified)
- Advanced Solar Panel `advancedsolars:advancedsolarpanel` (pack CT recipe, below)
- Unlock: Lapotron Crystal.

### T3 HV (512 EU/t)
- Lapotron Crystal `ic2:itembatlamacrystal` (1,000,000 EU; confirmed by the CT NBT `charge:1000000`)
- MFSU `ic2:blockelectric:2` (10M EU, unverified), HV-Transformer `:10`, HV cables `ic2:itemcable:5-8`,
  Glass Fibre `:9` (verified)
- Dense Copper Plate `ic2:itemmisc:259`; Reactor Chamber `ic2:blockchambers:0`; Nuclear Reactor `ic2:blockgenerator:5`
  (1 reactor + up to 6 chambers) (verified). Uranium: ore -> compressor -> Refined Uranium `ic2:itemmisc:55`
  -> Uranium Cell `ic2:itemreactorrods:0`, Dual `:1`, Quad `:2` (quad unverified); coolant cells
  `ic2:itemheatstorage:0/1/2`, vents `ic2:itemheatvent:0-3`, exchangers `ic2:itemheatswtiches:0-3`,
  reflectors `ic2:itemreflectors:0/1`, plating `ic2:itemreactorplating:0/1` (verified)
- Mass Fabricator `ic2:blockmachinehv:1` -> UU-Matter `ic2:itemmisc:202`; scrap `ic2:itemmisc:200` from Recycler
  as amplifier (verified ids; ~1M EU per UU without scrap, unverified for IC2C)
- Teleporter `ic2:blockmachinehv:2`, Terraformer `ic2:blockmachinehv:0` + blueprints `ic2:itemtfbpbase:0-5,20-25`
- Mining Laser `ic2:itemtoolmininglaser` (verified)
- Hybrid Solar Panel `advancedsolars:hybridsolarpanel` (CT)
- Steam Reactor Chamber `ic2:blockchambers:1`, Basic Steam Turbine `ic2:blockgenerator:7` (IC2C extras, verified ids)

### T4 EV/IV (2048 / 8192 EU/t)
- EV-Transformer `ic2:blockelectric:11`, IV-Transformer `:13`, PESU `ic2:blockelectric:5` (verified ids; capacity unverified)
- PESD `ic2:itempesd`, Quantum Accumulator `ic2:quantumaccumulator` (verified ids)
- Iridium Ore `ic2:itemmisc:181` (from UU-Matter) -> Iridium Plate `ic2:itemmisc:258` (4 ore + 4 alloy + 1 diamond, unverified)
- Quantum suit `ic2:itemarmorquantumhelmet`, `itemarmorquantumchestplate` (verified), `itemarmorquantumlegs`,
  `itemarmorquantumboots`, Quantum jetplates `itemquantumarmorjetpack` (inferred from recipe names)
- Uranium Enricher (unlocked by Lapotron) -> Redstone/Blaze/EnderPearl/NetherStar/Charcoal enriched cells
  `ic2:itemreactorrods:3..16`, enriched ingots `ic2:itemmisc:57-61` (verified ids)
- Plasmafier -> Plasma Cell `ic2:itemmisc:108` (made from UU) -> Plasma Core `ic2:itemmisc:264` -> Plasma Cable
  `ic2:itemcable:16` (verified ids; recipes unverified)
- Ultimate Hybrid Solar Panel `advancedsolars:ultimatesolarpanel` (CT)

### Advanced Solars (pack CT recipes, verified from `Advanced Solar Panels.zs`)
- Advanced: 3 Reinforced Glass `ic2:blockutility:3` / Adv Alloy, Solar Panel `ic2:blockgenerator:3`, Adv Alloy /
  Adv Circuit, Advanced Machine Block `ic2:blockmachinemv`, Adv Circuit.
- Hybrid: Carbon Plate, Lapis Block, Carbon Plate / Coal Chunk `ic2:itemmisc:252`, Advanced Solar, Coal Chunk /
  FULL Lapotron, Coal Chunk, FULL Lapotron.
- Ultimate: Carbon Plate, Lapis Block, Carbon Plate / Iridium Plate, Hybrid, Iridium Plate / Adv Circuit, FULL Lapotron, Adv Circuit.
- Legacy conversion (shapeless 1:1): IC2C LV/MV/HV Solar `ic2:blockcompactedgenerator:0/1/2` -> Advanced/Hybrid/Ultimate.
  These IC2C blocks are renamed "OLD ... PLEASE CONVERT". The world has 5 HV ones (= 5 free Ultimate Hybrids).

### Energy Control (ids unverified in this draft)
- Info Panel + Extenders, Advanced Info Panel, Range Trigger, Thermal Monitor, Howler/Industrial Alarm,
  Energy/Average Counter; sensor kits -> cards (energy, reactor, liquid, generator, counter). HV-era utility.

## 3. Hard/expensive items (true endgame)
1. UU-Matter `ic2:itemmisc:202`: ~1M EU each (less with scrap). Automate: reactor/EU farm -> Mass Fabricator, Recycler on cobble for scrap.
2. Iridium Ore `ic2:itemmisc:181`: UU-only in IC2C (no worldgen, unverified) -> several UU each.
3. Iridium Plate `ic2:itemmisc:258`: 4 iridium + 4 advanced alloy + industrial diamond.
4. Quantum suit (4 pieces): nano pieces + iridium plates + lapotron crystals.
5. Ultimate Hybrid Solar: 2 iridium plates + 3 full lapotrons + hybrid chain (~4 carbon plates, 2 lapis blocks, 3 coal chunks).
6. MFSU / PESU: many lapotron crystals + advanced machine blocks.
7. Plasma Core / Plasma Cable `ic2:itemcable:16`: plasma cells from UU (Plasmafier).
8. NetherStar Enriched Uranium Cell `ic2:itemreactorrods:12/13`: needs nether stars (Wither kills).
9. Mass Fabricator, Terraformer, Teleporter, Mining Laser: HV machines with lapotron/advanced circuits.
10. Lapotron Crystal itself: lapis-heavy; Advanced Solars recipes need them FULLY charged (1M EU each).

## 4. Cross-mod hooks
- Inputs: TF steel (steel mode), TF/IC2 copper+tin+silver (oredict, UniDict), lapis/redstone/glowstone, diamonds
  (IC2C puts Industrial Diamond `ic2:itemmisc:253` into `gemDiamond`, verified -> coal-to-diamond route for every mod),
  nether stars/blaze/ender pearls for enriched uranium, uranium (`ingotUranium` oredict; may accept Extreme Reactors
  yellorium if ER registers it as ingotUranium, unverified).
- Outputs: EU. RF<->EU: Energy Converters `energyconverters:energy_producer_eu:0-4` (pack CT recipes gated by IC2
  copper cable / Machine Block / Energy Crystal / Lapotron / PESD + plasma cable) and IC2C's own Electric Flux
  Generators (EU->RF) `ic2:blockcompactedgenerator:6/7` (+ `:8` HV, unverified).
- Macerator gets pack CT recipes: certus crystal -> certus dust, quartz -> nether quartz dust, quartz ore -> 2 dust,
  fluix crystal -> fluix dust, TF aluminium ore -> 2 aluminium dust. IC2 Macerator is a valid AE2 dust step.
- Overlaps: Macerator/Rotary Macerator vs Thermal Pulverizer vs EnderIO SAG Mill vs Railcraft Rock Crusher vs IF ore
  processing (16 washers already built). Canonical: Thermal Pulverizer for pack-wide ore doubling; IC2 Macerator
  canonical only inside the IC2 chapter. Compressor is canonical for IC2 parts (carbon, alloy, uranium).
  Electric/Induction Furnace overlap Redstone Furnace. Reactor overlaps Extreme Reactors (canonical big RF);
  IC2 reactor is the EU endgame.

## 5. Quest ideas
(see v2 for final list)

## 6. Suggested CT gate recipes
(see v2)

## 7. Pitfalls
- Refined iron furnace recipe removed; steel mode inferred. Iron smelts straight to TF steel, so steel is no gate.
- Legacy IC2C compact solars convert 1:1 into Advanced Solars; if their IC2C recipes still exist this bypasses the CT recipes.
- CT solar recipes need lapotrons with NBT charge exactly 1000000 (fully charged).
- Reactor heat/output and reactor+chamber adjacency are not item-detectable; use checkboxes.
- Nukes/ITNT, Mining Laser explosive mode, Terraformer on a shared server.

## Open checks
- Exact IC2C recipes (machine block, circuits, MFSU, reactor, mass fab, iridium plate, quantum) from IC2.class.
- Advanced Solars outputs (EU/t) and ids; Energy Control registry ids.
- Pack IC2C config: enableSteelRecipes value; whether IC2C LV/MV/HV solar recipes are still active.
