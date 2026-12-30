# Thermal series + Energy Converters (questline research)

Mods: Thermal Foundation 2.6.7.1 (TF), Thermal Expansion 5.5.7.1 (TE), Thermal Dynamics 2.5.6.1 (TD), Redstone Arsenal 2.6.6.1 (RA), Redstone Flux 2.1.1.1 (RF API), CoFH Core 4.6.6.1 / CoFH World 1.4.0.1, Energy Converters 1.3.7.30 (EC).
Source: jars unpacked and read (lang, content JSON, recipe JSON, `javap` of enum/recipe bytecode). "(unverified)" = from memory, not confirmed in the jar.
DRAFT 1 (written before the last checks; see "Open checks" at the end).

## 1. Role in the pack
Thermal is the pack's RF backbone and its general-purpose machine set: ore doubling (Pulverizer + Induction Smelter), the alloy ladder (Invar > Electrum > Signalum > Lumium > Enderium), RF generation (6 dynamos), storage (Energy Cells) and transport (TD ducts). It runs from the first Steam Dynamo (early) to Resonant machines, Cryo-Stabilized Fluxducts and Flux-Infused gear (late). Energy Converters is the glue: RF <-> IC2 Classic EU <-> BuildCraft MJ (and FE/Tesla). BuildCraft 8 engines/quarries are MJ-only and IC2C is EU-only, so every cross-power quest goes through EC.

## 2. Progression ladder
Tier is stored in NBT (`Level` 0-4) on machines, dynamos, devices and cells; it is NOT the metadata. Raising a placed block uses an Upgrade Kit (right-click in world). Verified ids:

**Machines `thermalexpansion:machine:<meta>`** (enum order verified): 0 Redstone Furnace, 1 Pulverizer, 2 Sawmill, 3 Induction Smelter, 4 Phytogenic Insolator, 5 Compactor, 6 Magma Crucible, 7 Fractionating Still (refinery), 8 Fluid Transposer, 9 Energetic Infuser (charger), 10 Centrifugal Separator, 11 Sequential Fabricator, 12 Alchemical Imbuer, 13 Arcane Ensorcellator (enchanter), 14 Glacial Precipitator, 15 Igneous Extruder.
Recipe (verified) ` X / YCY / IPI`: C = Machine Frame, P = Redstone Reception Coil (`thermalfoundation:material:513`), I = Copper Gear (Constantan Gear for Still, Imbuer, Ensorcellator). X/Y: Furnace redstone/bricks; Pulverizer piston/flint; Sawmill saw blade (`material:657`)/planks; Smelter Invar gear/sand; Insolator **Lumium gear**/dirt; Compactor piston/bronze ingot; Crucible hardened glass/nether brick; Still Nickel gear/glass; Transposer bucket/glass; Infuser Lead gear/Redstone Transmission Coil (`material:514`); Centrifuge compass/constantan ingot; Fabricator crafting table/tin ingot; Imbuer brewing stand/hardened glass; Ensorcellator enchanting table/lapis block; Precipitator piston/invar ingot; Extruder glass/invar ingot.

**Dynamos `thermalexpansion:dynamo:<meta>`** (verified): 0 Steam, 1 Magmatic, 2 Compression, 3 Reactant, 4 Enervation, 5 Numismatic.
**Devices `thermalexpansion:device:<meta>`** (verified): 0 Aqueous Accumulator, 1 Nullifier, 2 Thermal Mediator, 3 Arboreal Extractor, 4 Aquatic Entangler, 5 Item Allocator, 6 Fluid Allocator, 7 Lexical Transmuter, 8 Insightful Condenser, 9 Decoctive Diffuser, 10 Factorizer, 11 Creature Encaptulator, 12 Vacuumulator (13 chunk_loader has no name: disabled/WIP).
Apparatus `thermalexpansion:apparatus` 0 Terrain Smasher, 1 Acquisition Apparatus (its augments are named "WIP"). Illuminators/lamps: class present but block NOT registered in this version.
Storage blocks (registry names unverified): `thermalexpansion:cell` (Energy Cell), `:tank` (Portable Tank), `:cache`, `:strongbox`.

**Frames `thermalexpansion:frame:<meta>`** (verified): 0 Machine Frame (4 iron, 4 glass, tin gear), 64 Device Frame (4 tin, 4 glass, copper gear), 128 Energy Cell Frame (4 iron, 4 glass, lead gear), 129 Hardened Cell Frame (+4 invar), 130 Reinforced Cell Frame Empty (4 electrum, 4 hardened glass, diamond), 146 Reinforced Full, 131/147 Signalum Empty/Full (+4 signalum), 132/148 Resonant Empty/Full (+4 enderium).

**Upgrade kits `thermalfoundation:upgrade:<meta>`** (verified, recipe ` I / IGI / DID`):
| meta | item | I | G | D |
|---|---|---|---|---|
| 0 | Hardened Upgrade Kit | Invar ingot | Bronze gear | Redstone |
| 1 | Reinforced Upgrade Kit | Electrum ingot | Silver gear | Hardened Glass (`thermalfoundation:glass:3`) |
| 2 | Signalum Upgrade Kit | Signalum ingot | Electrum gear | Cryotheum dust |
| 3 | Resonant Upgrade Kit | Enderium ingot | Lumium gear | Pyrotheum dust |
33/34/35 = Reinforced/Signalum/Resonant Conversion Kits (shapeless combos of the incremental kits); 256 Creative Conversion Kit (uncraftable).

### Tier ladder (questline chapters)
- **T0 Foundation (no power).** TF ores `thermalfoundation:ore:0-8` = Copper, Tin, Silver, Lead, Aluminum, Nickel, Platinum, Iridium, Mana Infused. Materials item `thermalfoundation:material` (verified metas): ingots 128-136 (same order), alloy ingots 160 Steel, 161 Electrum, 162 Invar, 163 Bronze, 164 Constantan, 165 Signalum, 166 Lumium, 167 Enderium; dusts 64-72 / 96-103; gears 256-264 / 288-295 (+22-27 wood/stone/iron/gold/diamond/emerald); plates 320-328 / 352-359; nuggets 192-200 / 224-231. Tools: Crescent Hammer, Multimeter. Unlock: copper + tin gears, glass.
- **T1 Basic RF.** Machine Frame `frame:0`, Reception Coil `material:513`, Steam Dynamo `dynamo:0` (coal 24k RF), Redstone Furnace, Pulverizer, Sawmill, Induction Smelter (needs Invar gear: Invar from crafted dust or smelter 2 iron + 1 nickel). Energy Cell (`cell`, Level 0), Leadstone Fluxduct, Itemduct, Fluiduct. Power ~20-40 RF/t per machine (unverified). Unlock: Invar + Bronze for the Hardened kit.
- **T2 Hardened.** Hardened Upgrade Kit, Hardened Cell Frame, Magmatic Dynamo (lava 120k RF/bucket), Magma Crucible (redstone -> Destabilized Redstone fluid; glowstone -> Energized Glowstone; ender pearl -> Resonant Ender), Fluid Transposer, Hardened Glass (lead + obsidian dust in smelter, unverified). Unlock: Electrum + Hardened Glass.
- **T3 Reinforced.** Reinforced Upgrade Kit, Reinforced Cell Frame filled with Destabilized Redstone in the Transposer, Compression Dynamo + Fractionating Still (oil > Naphtha 1M RF/bucket > Refined Fuel 1.5M), Energetic Infuser, Redstone Energy Fluxduct. Signalum dust (verified TF recipe): 3 copper dust + 1 silver dust + 1 bucket Destabilized Redstone -> 4. Unlock: Signalum + first elemental (Cryotheum).
- **T4 Signalum / Elementals.** Kill Blizz/Blitz/Basalz (`thermalfoundation:blizz`/`blitz`/`basalz`) for rods (`material:2048/2050/2052`) and powders (`2049/2051/2053`). Elemental dusts (verified, each gives 2): Pyrotheum `material:1024` = 2 blaze powder + redstone + sulfur; Cryotheum `1025` = 2 blizz powder + redstone + snowball; Aerotheum `1026` = 2 blitz powder + redstone + niter; Petrotheum `1027` = 2 basalz powder + redstone + obsidian dust. Lumium dust (verified) = 3 tin + 1 silver dust + bucket Energized Glowstone -> 4. Signalum Upgrade Kit, Signalum Cell Frame, Signalum Fluxduct, Phytogenic Insolator (Lumium gear). Unlock: Enderium.
- **T5 Resonant.** Enderium dust (verified) = 3 lead + 1 platinum dust + bucket Resonant Ender -> 4. Resonant Upgrade Kit, Resonant Cell Frame, Resonant Energy Cell, Resonant/Cryo-Stabilized Fluxducts, Magmatic on Pyrotheum (2M RF/bucket), Reactant Dynamo with Elemental Catalyzer (pyrotheum dust + cryotheum fluid 400k RF), Flux-Infused tools/armor (RA).

**Dynamo fuels (verified, RF per item or per 1000 mB):** Steam: coal/charcoal 24k, coal block 240k, charcoal block 160k, coke 40k, coke block 400k. Magmatic: lava 120k, pyrotheum 2M, IC2 hot coolant 40k. Compression: creosote 40k, seed oil 80k, crude oil/tree oil/liquifacted coal 400k, grassoline 800k, naphtha 1M, refined fuel 1.5M; BuildCraft `oil` 400k, `oil_heavy` 1M, `oil_dense` 1.6M, `fuel_light` 800k, `fuel_dense` 2.4M; EnderIO hootch 300k, fire water 750k, rocket fuel 1M; IC2 biogas 50k. Enervation: redstone 64k, redstone block 640k. Reactant: sugar/wart/gunpowder/blaze powder/ghast tear + redstone or glowstone fluid 80k-200k. Numismatic: coins 30k-150k; gem mode (Lapidary Calibration augment): diamond 1.2M, Flux Crystal 1.5M.

**Augments `thermalexpansion:augment`** (names verified, metas unverified): Auxiliary Reception Coil (machine speed), Auxiliary Sieve (secondary), Nullification Chamber, Flux Anodizers / Trivection Chamber / Pyrolytic Conversion (furnace), Geode Tumbler / Tectonic Initiator (pulverizer, petrotheum), Pyro-Concentrator / Metallurgical Recovery (smelter), Monoculture Cycle / Nutrient Recovery / Sapling Infuser (insolator), Gearworking Die / Numismatic Press (compactor), Pyroconvective Loop (crucible), Reflux Column / Alchemical Retort / Biocatalytic Flue (still), Resin Funnel (sawmill), Flux Linkage Concentrator / Flux Reconstruction / Parabolic Flux Coupling (infuser), Enstabulation Apparatus (centrifuge mob drops from Morbs), Recombinant Focus (enchanter), Pyroclastic Injection / Clastic Deposition (extruder); dynamo: Auxiliary Transmission Coil, Fuel Catalyzer, Transmission Coil Ducting, Excitation Field Limiter, Boiler Conversion, Turbine Conversion, Isentropic Reservoir, Elemental Catalyzer, Lapidary Calibration, Disjunctive Extraction, Ignition Plugs, Agitative Manifold, Closed-Loop Cooling.

**Thermal Dynamics** (unverified ids): `thermaldynamics:duct_0` fluxducts (Leadstone, Hardened, Redstone Energy, Signalum, Resonant, Cryo-Stabilized = superconductor), `duct_16` fluiducts (Fluiduct, Hardened, Signalum-Plated, Super-Laminar), `duct_32` itemducts (Itemduct, Impulse, Signalum-Plated, Warp), `duct_48` Structuduct, `duct_64` Viaduct / Long-Range Viaduct. Servos/filters/retrievers as attachments.
**Redstone Arsenal** (unverified ids): Fluxed Electrum dust/ingot, Flux Crystal (`gemCrystalFlux`), Flux-Infused tools and armor (RF-powered).
**Energy Converters** (unverified ids): Energy Bridge + consumer/producer blocks for RF, FE, Tesla, MJ and EU tiers 0-4.

## 3. Hard / expensive items
1. **Resonant Energy Cell**: Resonant Cell Frame (4 enderium + Signalum frame (4 signalum) + Reinforced frame (4 electrum, 4 hardened glass, diamond, 1 bucket Destabilized Redstone)). Capacity ~50M RF (unverified).
2. **Resonant machine** (any): Machine Frame + 4 kits = 4 invar, 4 electrum, 4 signalum, 4 enderium ingots + bronze/silver/electrum/lumium gears + cryotheum + pyrotheum dust.
3. **Enderium ingot/block**: platinum is the bottleneck (rare ore; Nickel/Ferrous ore secondary). Needs ender-pearl farm + Magma Crucible for Resonant Ender.
4. **Cryo-Stabilized Fluxduct**: needs Gelid Cryotheum fill (Blizz farm > cryotheum dust > Crucible).
5. **Blazing Pyrotheum (fluid)**: blaze farm + sulfur; 2M RF/bucket Magmatic fuel.
6. **Lumium**: Energized Glowstone (glowstone farm/Nether) + tin + silver; gates the Insolator and Resonant kit.
7. **Flux-Infused armor set** (RA): fluxed electrum plates + flux crystals; RF-charged.
8. **Flux Crystal** in bulk: diamond + Destabilized Redstone (unverified); also 1.5M RF numismatic fuel.
9. **Fully augmented Resonant processing line** (Pulverizer with Tectonic Initiator using Petrotheum, Smelter with Pyro-Concentrator): elemental dusts consumed continuously.
10. **Elemental Catalyzer Reactant power plant**: needs all four elementals automated.

## 4. Cross-mod hooks
- **Power**: RF/FE is shared by EnderIO, Industrial Foregoing, XU2, AE2 (energy acceptor), Simply Jetpacks, CC, Extreme Reactors (RF output). EU (IC2 Classic, Advanced Solars, Energy Control) and MJ (BuildCraft quarries/refinery) need Energy Converters. Galacticraft takes RF/EU natively.
- **Fuels in**: BuildCraft oil + refinery fuels -> Compression Dynamo; Railcraft creosote (coke oven) -> Compression (weak, 40k); EnderIO hootch/rocket fuel; IC2 hot coolant/biogas. TF crude oil (oil sand/shale) -> Fractionating Still.
- **Ore processing overlap**: TE Pulverizer, IC2C Macerator, EnderIO SAG Mill, Railcraft Rock Crusher, TiC smeltery, AE2 grindstone. Canonical questline step: **TE Pulverizer** (dust) + **TE Induction Smelter** (alloys, Cinnabar/Rich Slag bonus). Quests should accept dusts by ore dictionary so other routes still count.
- **Alloy overlap**: Bronze/Steel also from IC2C, Railcraft blast furnace, TiC; EnderIO alloys only from EnderIO Alloy Smelter. TF registers molten Signalum/Lumium/Enderium for TiC (PluginTConstruct).
- **TE plugins present in jar** (recipes auto-added when the mod loads): AE2, EnderIO, ExU2, IC2, Natura, Quark, Chisel, TConstruct. E.g., Energetic Infuser charges AE2 certus (unverified); Smelter Manyullyn (cobalt + ardite, verified JSON).
- **Outputs others need**: invar/electrum/signalum gears (EnderIO, IF recipes use oredict gears), hardened glass, coke, sulfur/niter, rubber-free rosin/tar (Sawmill, Tapper).

## 5. Quest ideas
| # | Title | Type | Requirement | Chapter | Reward |
|---|---|---|---|---|---|
| 1 | Copper and Tin | submit | 32 `thermalfoundation:material:128` + 16 `:129` | T0 | Crescent Hammer |
| 2 | Gears of Industry | craft-detect | `material:256` x4, `material:257` x2 | T0 | 8 iron |
| 3 | First Steam | craft-detect | `thermalexpansion:dynamo:0` | T1 | 16 coke `material:802` |
| 4 | The Frame | craft-detect | `thermalexpansion:frame:0` | T1 | Reception Coil `material:513` |
| 5 | Ore Doubling | craft-detect | `thermalexpansion:machine:1` + `machine:0` | T1 | 16 copper ore |
| 6 | Induction | craft-detect | `thermalexpansion:machine:3` | T1 | 4 nickel ingots |
| 7 | Alloy Basics | submit | 32 Invar `material:162`, 32 Bronze `:163`, 16 Constantan `:164` | T1 | Hardened Upgrade Kit `upgrade:0` |
| 8 | Wired Up | obtain | 32 Leadstone Fluxduct, 16 Itemduct, 16 Fluiduct (TD ids TBC) | T1 | servos |
| 9 | Stored Flux | craft-detect | `thermalexpansion:cell` | T1 | Flux Capacitor |
| 10 | Hardened | craft-detect | `thermalfoundation:upgrade:0` | T2 | 8 electrum |
| 11 | Molten Redstone | craft-detect | `thermalexpansion:machine:6` + `machine:8` | T2 | 8 redstone blocks |
| 12 | Hardened Glass | submit | 32 `thermalfoundation:glass:3` | T2 | Reinforced kit parts |
| 13 | Reinforced Storage | craft-detect | `thermalexpansion:frame:146` | T3 | 16 signalum dust |
| 14 | Oil Baron | craft-detect | `dynamo:2` + `machine:7`; submit 8 buckets Refined Fuel | T3 | Fuel Catalyzer augment |
| 15 | RF to EU | craft-detect | EC bridge + RF consumer + EU producer | T2 | IC2 batteries |
| 16 | Quarry Power | craft-detect | EC MJ producer | T3 | BC gears |
| 17 | Cold Hunt | kill | 10 Blizz `thermalfoundation:blizz` | T4 | 4 blizz rods |
| 18 | Storm Hunt | kill | 10 Blitz | T4 | 4 blitz rods |
| 19 | Rock Hunt | kill | 10 Basalz | T4 | 4 basalz rods |
| 20 | Four Elements | submit | 16 each `material:1024/1025/1026/1027` | T4 | Elemental Catalyzer |
| 21 | Signalum Age | submit | 64 `material:165` | T4 | Signalum kit `upgrade:2` |
| 22 | Light Bringer | submit | 32 `material:166` + Insolator `machine:4` | T4 | rich fertilizer |
| 23 | Resonance | submit | 32 `material:167` | T5 | Resonant kit `upgrade:3` |
| 24 | Flux Knight | obtain | full Flux-Infused armor (RA ids TBC) | T5 | flux crystals |
| 25 | Resonant Battery | obtain | Resonant Energy Cell (`cell`, NBT Level 4) | T5 | 4 Cryo ducts |

**Extremely difficult goals**
- E1 **Enderium Empire**: submit 16 `thermalfoundation:storage_alloy:7` (144 ingots = 108 lead + 36 platinum + 36 buckets Resonant Ender = 144 ender pearls). Chain: platinum from ore processing (Smelter + Cinnabar on nickel/platinum ore) -> pulverize -> crafted dust with fluid bucket (or smelter) -> pearl farm -> Magma Crucible -> bottling. Needs automated pearl farm and fluid handling.
- E2 **Gelid Grid**: obtain 256 Cryo-Stabilized Fluxducts. Chain: Blizz farm (spawner or Morb + Centrifuge) -> blizz powder -> cryotheum dust -> Magma Crucible -> Transposer fill of empty ducts; plus signalum/electrum ducts.
- E3 **Pyrotheum Furnace**: submit 128 buckets Blazing Pyrotheum (256k blaze powder-equivalents? no: 1 dust = 250 mB, so 512 dust = 256 blaze powder + 128 redstone + 128 sulfur). Needs blaze farm + sulfur (pulverized gunpowder? / Induction Smelter slag) + Crucible array.
- E4 **Billion Flux**: energy task 1,000,000,000 RF delivered (or 8 Resonant Energy Cells full). Needs a reactor or pyrotheum/fuel dynamo farm.
- E5 **Resonant Factory**: obtain one Resonant-level Pulverizer, Smelter, Insolator, Still, Transposer and Crucible (NBT Level 4) = 24 upgrade kits.

## 6. Suggested CraftTweaker gate recipes
1. **AE2 ME Controller needs a Thermal Machine Frame or Signalum gear** (`material:293`): ties AE2 to Thermal T3/T4. Risk: low; 31 controllers already placed are untouched; new ones cost more.
2. **Energy Converters blocks need a Device Frame (`frame:64`) + Redstone Transmission Coil (`material:514`)**: makes RF<->EU/MJ bridging a Thermal T1 milestone. Risk: low; existing converters stay.
3. **Resonant Upgrade Kit needs an IC2 Iridium Plate (or Galacticraft heavy plating)**: ties Thermal endgame to IC2/GC. Risk: medium (players mid-upgrade must re-plan); no placed block breaks.
4. **Cryo-Stabilized Fluxduct needs an Extreme Reactors item** (e.g., cyanite/blutonium ingot): ties superconductors to the reactor tier. Risk: low.
5. CraftTweaker alone cannot edit TE machine recipes (ModTweaker is not installed). TE 5.5.7 reads content JSON (`content/machine/*.json`); whether it also reads a config-folder override is unverified. Crafting-table recipes (machines, kits, frames) are normal IRecipes and can be removed/replaced with `recipes.remove(<thermalexpansion:machine:1>)`.

## 7. Pitfalls
- Tier is NBT (`Level`), not meta: a Resonant Pulverizer and a Basic one are both `thermalexpansion:machine:1`. Upgrading in place produces no item, so "craft" detection of a Resonant machine fails; use "obtain item with NBT Level:4" or detect the kits.
- Placed blocks, cell charge, duct networks and RF/t cannot be detected by an item quest; use energy-task blocks or checkboxes.
- The world is already far along (Thermal ducts exist): early Thermal quests will complete at once; make them obtain/checkbox, not craft-only.
- Insolator needs a Lumium gear (mid-late), not an early machine here.
- Carry On (carryon) can pick up TE tile entities: check for dupe/void issues with strongboxes/caches on the server.
- Platinum/iridium/mithril ore generation depends on the CoFH World JSON (`world/01_thermalfoundation_ores.json`) and pack config; if platinum is off, Enderium is impossible without another source.
- Blizz/Blitz/Basalz spawning can be disabled in TF config; Morb + Centrifuge (Enstabulation Apparatus) can farm their drops without killing, so kill quests should be optional.
- Energy Converters ratio config: asymmetric ratios can create RF<->EU loops (check server config).
- Large duct networks and Vacuumulators/Item Allocators can lag a multiplayer server.

## Open checks
- TD duct metas/names, RA item ids, EC block ids and ratios, augment metas, cell capacity/tier speeds, alloy smelter/transposer recipes for signalum/lumium/enderium, pack CT scripts touching Thermal, TF ore gen defaults.
