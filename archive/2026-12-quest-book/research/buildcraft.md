# BuildCraft 8.0.0 ("buildcraft-all") - questline research

DRAFT (pass 1, written before final checks). Jar inspected: `buildcraft-all-8.0.0.jar` (recipes JSON + javap of registry classes). Thermal Foundation jar checked for gears.
Modules in the jar (mcmod.info, verified): buildcraftlib, buildcraftcore, buildcraftbuilders, buildcraftenergy, buildcraftfactory, buildcraftsilicon, buildcrafttransport, buildcraftrobotics, buildcraftcompat (all 8.0.0). Robotics is mostly unported in the 1.12 line (robots absent; zone planner only?) (unverified).

## 1. Role in the pack
BuildCraft is the pack's first automation and power mod: MJ engines, item/fluid/kinesis pipes, pumps and tanks, early bulk mining (Mining Well, then Quarry) and the oil -> fuel refinery that powers the mid game. Silicon (Laser + Assembly Table -> chipsets, gates) is its mid/late precision tier; Builders (Architect/Builder/Filler/Library) are late utility. In this world it is already working infrastructure.

World census (`census-live.json`, tile entities, verified): overworld 5 quarries (4 finished 63x63 + 1 at 46%), 607 pipe holders, 38 redstone / 4 stirling / 17 combustion engines, 19 BC tanks, 27 heat exchangers, 4 distillers, 3 pumps, 2 auto workbenches, 82 oil springs; Nether 16 redstone engines + 4 pumps; Twilight Forest (DIM7) 19 oil springs. Railcraft steel tanks hold 907,383 mB oil, 2,304,000 mB light fuel, 2,130,561 mB dense fuel, 3,456,000 mB gaseous fuel (HANDOVER). So any "submit N buckets of fuel" quest under ~3,000 buckets is already done.

## 2. Progression ladder
Gears: the jar defines 5 BC gears (`buildcraftcore:gear_wood|gear_stone|gear_iron|gear_gold|gear_diamond`, oreDict gearWood/Stone/Iron/Gold/Diamond), but Tekxit Pi disables them (migration removed BC gear ids; 13 stone gears lost) (inferred; confirm `config/buildcraft/objects.cfg`). Every BC recipe asks for the oreDict name, so the real gears are Thermal Foundation's: `thermalfoundation:material:22` wood, `:23` stone, `:24` iron, `:25` gold, `:26` diamond (verified in TF jar).

T0 Tools: Wrench `buildcraftcore:wrench` (3 iron + gearStone). Land Mark `buildcraftcore:marker_volume` (lapis + redstone torch), Path Mark `buildcraftcore:marker_path` (cactus green + torch), List `buildcraftcore:list`, Paintbrush `buildcraftcore:paintbrush`, Guide `buildcraftlib:guide` (gearWood + 3 paper).
T1 Redstone power: Redstone Engine `buildcraftcore:engine:0` (3 planks, glass, 2 gearWood, piston). Pipes: wooden/cobblestone/stone transport pipes (ids unverified, pattern `buildcrafttransport:pipe_<mat>_item`). Kinesis caps (changelog, verified): cobble 4, stone 8, wood 16, sandstone 16, quartz 32, gold 128 MJ/t; iron = limiter 0-32, diamond = limiter 0-256 MJ/t.
T2 Solid fuel + fluids: Stirling Engine `buildcraftcore:engine:1` (3 cobble, glass, 2 gearStone, piston). Tank `buildcraftfactory:tank` (8 glass). Pump `buildcraftfactory:pump` (iron, redstone, gearIron, 2 tanks, bucket). Mining Well `buildcraftfactory:mining_well` (iron, redstone, gearIron, iron pickaxe). Flood Gate `buildcraftfactory:flood_gate`. Auto Workbench `buildcraftfactory:autoworkbench_item` (2 gearStone + crafting table). Chute `buildcraftfactory:chute`. Iron/gold/diamond/quartz/obsidian/void/clay/sandstone/lapis pipes; fluid pipes = pipe + Pipe Sealant `buildcrafttransport:waterproof`; kinesis = pipe + redstone; RF pipe = kinesis pipe + redstone (default enabled).
T3 Quarry: `buildcraftbuilders:quarry` = 3 gearIron, 2 gearGold, 2 gearDiamond, redstone, diamond pickaxe. Needs MJ (stirling/combustion). Frame `buildcraftbuilders:frame`.
T4 Oil age: oil from desert/ocean oil wells + oil springs (`buildcraftcore:spring`, meta for oil unverified). Combustion Engine `buildcraftcore:engine:2` (3 iron, glass, 2 gearIron, piston; needs water coolant). Heat Exchanger `buildcraftfactory:heat_exchange` (4 iron, 2 gearIron, 3 glass; chains start/middle/end in a line). Distiller `buildcraftfactory:distiller` (2 redstone torches, 3 tanks? -> pattern rtr/tgt = 3 tanks, gearDiamond). Fluids (unverified names): oil, oil_residue, oil_heavy, oil_dense, oil_distilled, fuel_dense, fuel_mixed_heavy, fuel_light, fuel_mixed_light, fuel_gaseous, each in cool/hot/searing heat variants. Heat exchangers heat oil (using a hot fluid such as lava) or cool products (water); distillers split a heated mixture into two lighter/heavier fractions (MJ powered). Residue bucket -> 8 Pipe Sealant; residue + 4 sand -> Water Gelifier `buildcraftfactory:water_gel_spawn`.
T5 Silicon: Laser `buildcraftsilicon:laser` (5 redstone, 2 obsidian, 2 diamond; MJ in, beams to tables). Assembly Table `buildcraftsilicon:assembly_table` (6 obsidian, diamond, redstone, gearDiamond). Chipsets `buildcraftsilicon:redstone_chipset:<meta>` (redstone/iron/gold/quartz/diamond; meta order and MJ costs unverified). Advanced Crafting Table `buildcraftsilicon:advanced_crafting_table` (6 obsidian, crafting table, chest, redstone chipset :0). Integration Table `buildcraftsilicon:integration_table` (6 obsidian, gold ingot, iron chipset :1, gearDiamond). Gates, pipe wire (16 colours), lenses/filters, facades, timer, pulsar, gate copier via assembly table (ids unverified).
T6 Builders: Blueprint `buildcraftbuilders:snapshot:2` (8 paper + lapis), Template `buildcraftbuilders:snapshot:0` (8 paper + black dye). Architect Table `buildcraftbuilders:architect` (2 black dye, land mark, 2 yellow dye, crafting table, 2 gearDiamond, blueprint). Builder `buildcraftbuilders:builder`, Filler `buildcraftbuilders:filler`, Electronic Library `buildcraftbuilders:library`, Replacer `buildcraftbuilders:replacer` (recipes in code, unverified). Filler Planner `buildcraftbuilders:filler_planner`, Single Schematic `buildcraftbuilders:schematic_single`.
Not available by default: RF Engine `buildcraftcore:engine:4` and MJ Dynamo `buildcraftenergy:mj_dynamo` (config `enableRfEngine`/`enableMjDynamo`, default off); Creative Engine `buildcraftcore:engine:3`. Power Mode default `MJ_ONLY` (1 MJ = 10 RF when converting). Pack config values unknown.

## 3. Hard/expensive items
1. Quarry: ~11 diamonds (2 diamond gears + pickaxe), gold and iron gears; plus chunk-loading cost. Bulk: n/a (one per site).
2. Architect Table + Builder: 2+ diamond gears each, blueprints; builder consumes the blocks it places.
3. Assembly Table / Laser bank: obsidian, diamonds, diamond gear; continuous MJ.
4. Diamond / Gold chipsets: assembly-table MJ per chip (cost unverified); needs laser bank + engines.
5. Gates (diamond/quartz tiers, unverified ids): chipsets + materials in assembly table.
6. Distiller: 3 BC tanks + diamond gear; refinery needs several.
7. Heat Exchanger lines: 27 in this world = 54 iron gears.
8. Gaseous Fuel at scale: pump oil -> heat to hot -> distill -> distill again; needs lava/hot fluid supply + MJ.
9. Combustion engine bank: 2 iron gears each + fuel + water coolant.
10. Integration Table / Advanced Crafting Table: chipsets + diamond gear.

## 4. Cross-mod hooks
- Gears: Thermal Foundation gears are the canonical gears (BC's are disabled). TF Compactor gear die can bulk them (unverified).
- Oil/fuel: Galacticraft also has oil/fuel (its Refinery makes rocket fuel; whether BC oil is accepted is unverified). Railcraft steel tanks store BC fluids (in use). Other burners of BC fuels (Railcraft fluid firebox, EnderIO combustion generator, Thermal compression dynamo) unverified.
- Power: MJ is isolated unless the RF Engine/MJ Dynamo or Power Mode are enabled in config; RF kinesis pipes carry RF but do not convert.
- Overlaps: pumps (BC pump vs Thermal/IF), tanks (BC tank vs Railcraft multiblock vs Thermal portable), mining (BC quarry vs IF laser drill vs MineColonies miner), item transport (BC pipes vs Thermal ducts vs EnderIO conduits vs AE2), autocrafting (auto workbench vs AE2 assembler). Canonical: BC pump for oil, BC quarry as the one mid-game bulk-ore step, Railcraft steel tanks for bulk fluid.

## 5. Quest ideas (pass-1 list; ids for pipes/gates/chipsets pending)
See final version.

## 6. Suggested CraftTweaker gate recipes
1. Combustion Engine: replace gearIron with Steel Gear `thermalfoundation:material:288`.
2. Quarry: replace centre gearIron with a Thermal Machine Frame (`thermalexpansion:frame`, id from Thermal research).

## 7. Pitfalls
- BC gears disabled; Marker Connector recipe requires `buildcraftcore:gear_wood` to exist (JSON condition, verified) so it is uncraftable here.
- Quarries chunk-load; homebrewfixes F2/F3 patch duplicate tickets and idle finished quarries. Do not reward many quarries.
- MJ cannot be read by FE/RF energy tasks; multiblock state (heat exchanger line) not detectable.

## Open checks
- Pipe/gate/wire/plug registry ids; chipset metas and MJ costs; builder/filler/library recipes; fuel values and distillation splits; oil spring meta; Pi's BC config (objects.cfg gears, power mode, RF engine).
