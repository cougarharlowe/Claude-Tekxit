# World resources, unification and the ore-processing ladder (cross-cutting)

Status: DRAFT v1 (written before the final verification pass). "(unverified)" = from memory, not checked in a jar or source.
Verified in jars so far: Basic Nether Ores 1.0.5.0, Netherending Ores 1.4.2 block ids, Gravel Ores and Oreberries block/item ids, the pack CraftTweaker scripts, and the live world census (`analysis/census-live.json`).

## 1. Role in the pack
Ores are the shared input of every tech mod (TE, IC2C, EnderIO, IF, Railcraft, AE2, ER, Galacticraft). Several mods add the same metals (copper/tin from TF, IC2C, GC, BNO, Railcraft, Gravel Ores, Oreberries). UniDict + InstantUnify merge them into one item per metal. The questline should use this chapter as its backbone: each tier asks for a better ore multiplier and a new ore source, and endgame asks for automated, very large ingot stockpiles.
The world already runs **16 IF Ore Washers + 16 Ore Fermenters + 17 Ore Sieves**, 5 BuildCraft quarries, 5 TE Pulverizers, 4 TE Induction Smelters, 1 EnderIO SAG Mill, 2 IC2 Rotary Macerators + 1 Macerator, 1 AE2 Grindstone and a Tinkers smeltery. There is no Laser Drill, no XU2 Quantum Quarry and no Railcraft Rock Crusher in the census. Early ore tiers are already done, so they should be quick catch-up quests.

## 2. Progression ladder

### 2a. Ore sources (where each metal comes from)
| Source | Ores / ids | Notes |
|---|---|---|
| Vanilla | `minecraft:iron_ore`, `gold_ore`, `coal_ore`, `redstone_ore`, `lapis_ore`, `diamond_ore`, `emerald_ore`, `quartz_ore` | baseline |
| Thermal Foundation via CoFH World | `thermalfoundation:ore:0..8` = copper, tin, silver, lead, aluminum, nickel, platinum, iridium, mithril ("Mana Infused") (meta order unverified); `thermalfoundation:ore_fluid:0..4` oil sand, oil shale, destabilized redstone, energized netherrack, resonant end stone (unverified) | which of platinum/iridium/mithril generate by default is unverified (they are rare or biome-limited) |
| IC2 Classic | copper, tin, uranium, maybe silver (ids unverified) | uranium is the IC2 reactor fuel |
| AE2-UEL | `appliedenergistics2:quartz_ore`, `appliedenergistics2:charged_quartz_ore`; meteorites (sky stone, 303 sky-stone chests in census) | certus is also grown with crystal seeds plus Quartz Growth Accelerators (4 in world) |
| Extreme Reactors | yellorite `bigreactors:oreyellorite`; anglesite (Nether) and benitoite (End) (ids unverified) | yellorium is often oredicted `ingotUranium` too (unverified) |
| Galacticraft 4.0.7 | Overworld `galacticraftcore:basic_block_core:5..8` copper/tin/aluminum/silicon; Moon `basic_block_moon` copper/tin/cheese/sapphire; Mars `galacticraftplanets:mars` copper/tin/desh/iron; Asteroids `asteroids_block` aluminum/ilmenite/iron; Venus galena/solar etc. (all metas unverified) | desh, titanium (ilmenite) and meteoric iron exist only off-world, so they are natural space-tier gates |
| Basic Nether Ores 1.0.5.0 (verified) | `bno:ore_nethercoal`, `ore_netheriron`, `ore_nethergold`, `ore_nethercopper`, `ore_nethertin`, `ore_netherredstone`, `ore_netherlapis`, `ore_netherdiamond`, `ore_netheremerald` | oredicted as the **plain** names (`oreIron`, `oreCopper`...), so they process like overworld ores (no nether bonus). Furnace gives 1 ingot; redstone and lapis smelt to 4. Copper/tin smelt to `bno:ingot_copper` / `bno:ingot_tin` (UniDict should replace them). Zombie pigmen within 16 blocks turn hostile when these are mined without silk touch (config default) |
| Netherending Ores 1.4.2 (block ids verified) | `netherendingores:ore_nether_vanilla`, `ore_nether_modded_1` (aluminum, copper, iridium, lead, mithril, nickel, platinum, silver, tin, certus, charged certus, osmium, uranium, yellorite, dilithium, tritanium), `ore_nether_modded_2` (zinc, ruby, sapphire, peridot, electrotine, ambrosium, gravitite, zanite, arkenium, icestone), `ore_end_vanilla/modded_1/modded_2`, `ore_other_1` | per the coordinator the server turned off the ones that duplicate BNO (vanilla 7 + copper + tin). Likely still on, where a target mod exists: **aluminum, lead, nickel, silver, platinum, iridium, mithril, uranium, yellorite, certus, charged certus** (11 candidates for the "8 unique"; check the server's `config/netherendingores.cfg`). Osmium, dilithium, tritanium, ruby/sapphire/peridot/electrotine have no source mod here (no Mekanism, no ProjectRed Exploration). Nether ores in this mod traditionally smelt or grind into **2 overworld ores** (unverified for 1.4.2 defaults) |
| Gravel Ores 1.8 (ids verified) | `gravelores:{coal,iron,gold,diamond,emerald,lapis,redstone,copper,tin,nickel,aluminum,lead,silver}_gravel_ore` (+ `extra_gravel_ore`) | falling ore blocks in gravel; oredict unverified |
| Oreberries 0.5.0 (ids verified) | `oreberries:oreberry_bush`, `oreberries:essence_berry_bush`; items `oreberries:oreberry`, `oreberries:nugget`, `oreberries:essence_berry` | iron/gold/copper/tin/aluminum berries smelt to nuggets (types unverified); essence berries give XP. Renewable but slow |
| Hyxcate 1.2.4 (modid `nyx`) | meteor materials meteorite, frezarite, kreknorite, tektite, fallen star, cyber crystal (`assets/nyx/materials`) | meteors fall at night or in star-shower events; side content, good "obtain" quests |
| Dimension ores | Atum (`atum:*_ore`, khnumite), Aether Legacy (ambrosium, zanite, gravitite), NetherEx (amethyst, rime), Railcraft (`railcraft:ore`, `ore_metal`, `ore_metal_poor`, zinc, sulfur, saltpeter, firestone) (all unverified) | optional side quests |
| Mass-mining | BuildCraft Quarry `buildcraftbuilders:quarry` (MJ; 5 in world); XU2 Quantum Quarry `extrautils2:quarry` + nodes (unverified ids; large RF; mines a generated copy of a biome); IF Laser Drill `industrialforegoing:laser_drill` + `laser_base` + 16 `laser_lens` colours (lens biases ore weights) | the Quantum Quarry and Laser Drill are the only **infinite** ore sources, so they belong in the endgame tiers |
| Botania Orechid / Orechid Ignem | stone or netherrack to random ores, paid in mana | magic-side ore source (weights unverified) |

### 2b. Processing ladder (ingots per ore block)
| Tier | Machine (id) | Yield / ore | Power | Notes |
|---|---|---|---|---|
| 1x | Vanilla furnace, TE Redstone Furnace `thermalexpansion:machine:0`, IC2 electric/induction furnace, EnderIO alloy smelter (furnace mode), XU2 furnace | 1 | fuel, RF, EU | **Pack quirk:** CraftTweaker makes `minecraft:iron_ingot` smelt into TF steel `thermalfoundation:material:160` in every furnace recipe |
| 2x | Tinkers smeltery (TinkersAntique) | 288 mB = 2 ingots (`oreToIngotRatio` 2.0, unverified for this fork) | lava/heat | first doubling with no power, early game |
| 2x | IC2C Macerator `ic2:blockmachinelv:?` / Rotary Macerator (MV) | 2 dust | EU | pack script adds TF aluminum ore → 2 dust; other TF ores (lead/nickel/platinum...) may lack recipes (unverified) |
| 2x+ | TE Pulverizer `thermalexpansion:machine:1` | 2 dust + about 10% secondary (unverified per ore) | RF | the most universal oredict coverage, so it is the **canonical doubling step** |
| 2x+ | EnderIO SAG Mill `enderio:block_sag_mill` | 2 dust plus bonus chances; grinding balls multiply main output (up to about 1.3-1.4x, unverified) | RF | with the best ball it may reach about 2.6-2.8x (unverified) |
| ~2x | Railcraft Rock Crusher (multiblock) | about 2 dust plus extras (unverified) | RF/charge | multiblock, so a quest cannot detect it is formed |
| ~1.9x | AE2 Quartz Grindstone `appliedenergistics2:grindstone` + crank | 1 dust + 90% chance of a 2nd (unverified) | manual | early certus and quartz dust |
| 2x | TE Induction Smelter `thermalexpansion:machine:3`, ore + sand | 2 ingots + small chance of rich slag (unverified %) | RF | |
| **3x** | TE Induction Smelter: ore + Cinnabar `thermalfoundation:material:866` (unverified meta), or ore + Rich Slag `:865` | 3 ingots (+ rich slag or slag byproduct) | RF | needs a cinnabar supply (redstone-ore pulverizing, unverified chance) |
| 2-3x? | IF Ore Washer → Ore Fermenter → Ore Sieve (`industrialforegoing:ore_washer`, `ore_fermenter`, `ore_sieve`) | fluid chain; the exact multiplier is unverified (see Open checks) | RF + meat fluid + more inputs | the owners already run 16 parallel lines |
| 4x-6x | Netherending nether ore → 2 overworld ores → 2x or 3x step | 4 (pulverizer) to 6 (smelter + cinnabar) per nether block (unverified) | | BNO nether ores do **not** double (verified: plain oredict, smelt 1:1) |
| infinite | IF Laser Drill (+ lenses), XU2 Quantum Quarry | unlimited ore blocks; multiply by the best step above | very large RF | endgame |

Recommended tier mapping: T0 furnace; T1 Tinkers smeltery or pulverizer (2x); T2 any second 2x crusher and automated dust-to-ingot; T3 induction smelter + cinnabar (3x) or the IF chain; T4 Netherending nether ores through the 3x line (4-6x) and laser drill; T5 Quantum Quarry or full-lens laser drill feeding a 3x factory.

## 3. Hard/expensive items (resource endgame)
1. IF Laser Drill + Laser Base + all 16 lenses (`industrialforegoing:laser_lens:0..15`): large RF, lens crafting uses glass + dyes; output is slow per drill, so many drills are needed.
2. XU2 Quantum Quarry: very high RF draw; needs a stable chunkloaded power grid (unverified exact numbers).
3. Platinum, iridium and mithril ingots (`thermalfoundation:material:134/135/136`): rare ores, so the realistic sources are Netherending nether ores, the laser drill with a matching lens, or pulverizer byproducts (nickel → platinum, platinum → iridium, unverified).
4. Enderium (`thermalfoundation:material:167`): platinum + lead + ender pearls; bulk needs platinum automation plus mob farms.
5. Charged certus and fluix in bulk: Charger/AE2 automation, or End/Nether charged ores from Netherending.
6. Desh (Mars) and titanium (asteroid ilmenite): off-world mining, so it needs Galacticraft launch infrastructure.
7. Yellorium/cyanite/blutonium for big reactors: yellorite and nether/end variants; reprocessing needs a large reactor.
8. Uranium (IC2C): IC2 reactor fuel; shares oredict with yellorium (unverified).
9. Cinnabar in bulk for the 3x line: redstone-ore pulverizing chance or other sources (unverified).
10. Meat fluid and catalysts for the IF chain: Mob Slaughter Factory output (2 in world).

## 4. Cross-mod hooks, unification and duplicates
- **UniDict 3.0.10** rewrites recipe outputs to one "owner" mod per oredict entry, in the order of its `ownerOfEveryThing` list. The default list is believed to be minecraft > substratum > ic2 > mekanism > immersiveengineering > techreborn (unverified). Under that default **IC2 Classic would win copper/tin/bronze/silver/lead** and TF would only win metals IC2C lacks. Many packs put thermalfoundation second. The server's `config/unidict/` decides; check it.
- **InstantUnify 1.1.2** converts dropped items, smelted items and inventory pickups to its own preferred-mod list. Its default order is unverified; if it differs from UniDict the two mods can disagree.
- **Quest rule:** require ore-dictionary names wherever the quest mod supports them (`ingotCopper`, `dustTin`, `oreIron`...). Where an exact item is needed, use these canonical ids (TF ids are the safest because every TF/TE machine and the pack scripts use them): ingots `thermalfoundation:material:128..136` (copper, tin, silver, lead, aluminum, nickel, platinum, iridium, mithril), alloys `:160..167` (steel, electrum, invar, bronze, constantan, signalum, lumium, enderium), dusts `:64..72` and `:0`/`:1` for iron/gold, ores `thermalfoundation:ore:0..8`; vanilla iron and gold; certus `appliedenergistics2:material:0`, charged `:1`, fluix `:7` (verified via the pack's macerator script); silicon accept `itemSilicon` (AE2, GC and EnderIO each make one).
- **Duplicate crushers:** TE Pulverizer, IC2C Macerator/Rotary, EnderIO SAG Mill, Railcraft Rock Crusher, AE2 Grindstone, XU2 Crusher and Tinkers smeltery all do the 2x step. Make the **TE Pulverizer the canonical 2x** (broadest oredict coverage, RF like most of the base) and accept "any 2x machine" as an alternative quest. Make the **TE Induction Smelter + cinnabar the canonical 3x**. The IF chain is the owners' current mass line, so give it a parallel quest.
- Power hooks: IC2 machines need EU (energyconverters bridges exist in the world); BC quarry needs MJ; everything else is RF.
- Outputs other mods need: steel (Railcraft, IC2, energyconverters), electrum/signalum/enderium (TE upgrades, Thermal Dynamics), certus/fluix (AE2), yellorium (ER), uranium (IC2 reactor), silicon (AE2/GC/EnderIO), desh/titanium (GC rockets).

## 5. Quest ideas
Format: title | type | requirement | tier | reward
1. Strike the Earth | obtain | any `oreIron` x16 (oredict) | T0 | 8 torches + 4 `ingotCopper`
2. Copper and Tin | submit | `ingotCopper` x32 + `ingotTin` x16 | T0 | 16 bronze ingots
3. Into the Nether Mines | obtain | `bno:ore_netheriron` x8 (any BNO ore) | T1 | silk-touch book (pigmen warning in text)
4. Hot Metal | craft-detect | Tinkers smeltery controller (id from tinkers report) | T1 | 1 bucket of lava
5. Ore Doubling | craft-detect | `thermalexpansion:machine:1` | T1 | Auxiliary Sieve augment
6. Pick Your Crusher | obtain (any of) | `enderio:block_sag_mill` or IC2 macerator or Rock Crusher parts | T1 | grinding balls
7. Dust to Dust | submit | 256 dust total (`dustIron`/`dustCopper`/`dustTin`) | T2 | Redstone Furnace
8. Silver and Lead | submit | `ingotSilver` x64 + `ingotLead` x64 | T2 | Thermal machine frame
9. Light Metal | submit | `ingotAluminum` x128 | T2 | GC aluminum wire
10. Sky Rock | obtain | `appliedenergistics2:charged_quartz_ore` x1 + submit `appliedenergistics2:material:0` x64 | T2 | AE2 inscriber press
11. Grindstone | craft-detect | `appliedenergistics2:grindstone` + `appliedenergistics2:crank` | T1 | 16 certus dust
12. Red Mercury | submit | `crystalCinnabar` (TF cinnabar) x32 | T3 | Pyrotheum dust x16
13. Triple Threat | craft-detect + submit | `thermalexpansion:machine:3` + submit 512 ingots made with cinnabar (trust-based) | T3 | Rich slag x64
14. Meat Wash | craft-detect | IF ore washer + fermenter + sieve (ids unverified) | T3 | Mob slaughter factory
15. Yellow Glow | submit | `ingotYellorium` x128 | T3 | ER fuel rods
16. Glowing Uranium | submit | `ingotUranium` x64 | T3 | IC2 uranium cell
17. Nether Platinum | obtain | `netherendingores:ore_nether_modded_1` platinum variant x16 | T4 | Fortune III book
18. Precious Group | submit | `ingotPlatinum` x64 + `ingotIridium` x16 + `ingotMithril` x32 | T4 | Enderium block
19. Moon Cheese | visit + obtain | Moon dimension + cheese ore (GC id) | Space | oxygen gear
20. Red Planet Metal | submit | desh ingot x64 (GC id unverified) | Space | Tier-3 rocket schematic
21. Asteroid Titanium | submit | titanium ingot x64 | Space | astro miner part
22. Falling Stars | obtain | any Hyxcate meteor material x1 | side | meteor detector
23. Berry Picking | obtain | `oreberries:essence_berry` x16 | side | XP
24. Endless Ore | craft-detect | `industrialforegoing:laser_drill` + `industrialforegoing:laser_base` | T4 | 4 lenses
25. Quantum Mining | craft-detect | `extrautils2:quarry` | T5 | biome marker

Extremely difficult (bulk automation):
26. **Ten Thousand Ingots** | submit | 10,000 mixed metal ingots (e.g. 4,096 iron + 2,048 copper + 2,048 tin + 1,024 silver + 1,024 lead + 640 nickel) | T5 | trophy. Chain: quarry or laser drill → pulverizer → induction smelter with cinnabar or rich slag → storage.
27. **Full Spectrum** | obtain + checkbox | all 16 `industrialforegoing:laser_lens` colours, then submit 2,048 laser-drill-only ores (e.g. platinum or iridium ore) | T5. Chain: 4+ laser drills on one base, lens swapping, sorting, 3x line.
28. **Platinum Group Stockpile** | submit | 1,024 `ingotPlatinum` + 256 `ingotIridium` + 512 `ingotMithril` | T5. Chain: Netherending nether ores or laser drill → pulverizer (byproducts) → 3x smelter.
29. **Off-World Foundry** | submit | 1,024 desh + 1,024 titanium ingots | T5. Chain: GC mining on Mars or asteroids (astro miner) → processing.
30. **Unified Megastore** | milestone | AE2 network holding 100,000 total metal ingots (checkbox, or submit in stacks) | T5.

## 6. Suggested CraftTweaker gate recipes
1. **Laser Drill gate:** add a Galacticraft desh or titanium plate plus a TE reinforced machine frame to `industrialforegoing:laser_drill`. Why: infinite ore should come after space. Risk: low; nobody in the world has one (census).
2. **Quantum Quarry gate:** add an AE2 controller-tier item or an ER reactor part to `extrautils2:quarry`. Risk: low; none placed.
3. **IC2C macerator coverage:** extend the pack's existing fix (`thermalfoundation:ore:4` → 2 dust) to the other TF ores (lead, nickel, platinum...) after checking in-game which are missing. Not a gate; it prevents an IC2-only dead end.
4. **Optional 3x gate:** make the induction smelter's cinnabar recipe available only after a quest-reward item (e.g. require Pyrotheum in the cinnabar source). Risk: changes a working line; only do it if the owners agree.
Do **not** change the iron→steel furnace recipe: the owners' world and the energyconverters recipes depend on cheap TF steel.

## 7. Pitfalls
- Furnace iron ingot → TF steel (pack script). Every furnace-recipe machine does this, so automated "dust → ingot" lines that loop ingots back into a furnace silently turn iron into steel.
- BNO pigmen: mining BNO ores without silk touch angers pigmen within 16 blocks (default). BNO ore dictionary names come from the en_us localised block name; that is fine on an English server.
- Netherending Ores can have exploding ores and netherfish (classes present; config unverified).
- UniDict and InstantUnify config decide which item wins; quests that use exact ids instead of oredict will reject valid player items.
- IC2C macerator lacks some TF-ore recipes.
- XU2 machines share one block id distinguished by NBT, so quest detection needs NBT matching.
- Multiblocks (Railcraft rock crusher, Tinkers smeltery size, reactors) and "machine running" states cannot be detected by a quest mod: use checkboxes or detect their outputs.
- The galacticraft fluid tank recipe is removed (dupe); unrelated to ores, but keep it out of quests.

## Open checks
- Exact TE pulverizer byproducts and induction smelter yields (sand, rich slag, cinnabar), and any pulverizer/smelter/furnace ore augments.
- IF ore chain amounts (meat per ore, raw → fermented ratio, sieve output), and laser drill default ore weights.
- EnderIO SAG ore recipes and grinding-ball multipliers.
- Tinkers `oreToIngotRatio` in TinkersAntique; Railcraft rock crusher outputs; AE2 grindstone percentage.
- UniDict default `ownerOfEveryThing` and the server's actual config; InstantUnify defaults.
- Netherending Ores defaults (which ores are enabled, smelt/grind multiplier); the 8 ores still on.
- TF default worldgen (platinum, iridium, mithril); TF material meta ids; IC2C, ER and GC ore ids.
