# Galacticraft (Legacy 4.0.7): questline research

Jar: `galacticraft-1.12.2-4.0.7.jar`. This is **Galacticraft Legacy**, the TeamGalacticraft community continuation (authors include ROMVoid95). Its source is the `TeamGalacticraft/Galacticraft-Legacy` master branch, where `mod_version=4.0.7`. The single jar contains **galacticraftcore + galacticraftplanets + MicdoodleCore** (`micdoodle8/mods/miccore`). The planets are the Moon, Mars, the Asteroids and **Venus** (Venus is present). Recipes ship as JSON in `assets/galacticraft{core,planets}/recipes`. The machine recipes (compressor, circuit fabricator, NASA Workbench) are registered in code (`RecipeManagerGC` etc.).
Item ids and metas below were checked against the jar's registry-name strings (javap constants of `GCItems`/`GCBlocks`/`MarsItems`/...), the JSON recipes and the 4.0.7 source. Anything not checked is marked "(unverified)".

## 1. Role in the pack
- Galacticraft is the "space age" chapter. It starts mid-game, once steel, bronze, aluminum, silicon and a steady diamond supply exist (every wafer craft costs a diamond). It runs to late game: Moon (meteoric iron) → Mars (desh) → Asteroids (titanium) → Venus (lead, solar).
- Power is internal gJ, but GC machines also accept RF/FE and IC2 EU, so they plug straight into the existing Thermal / Extreme Reactors grid.
- Dimensions: Moon -28, Mars -29, Asteroids -30, Venus -31. These match the world. Overworld space stations each get their own dynamic dimension id; the world already has 4.

## 2. Progression ladder
**T0: Earth industry (before space)**
- Ores: GC overworld copper `galacticraftcore:basic_block_core:5`, tin `:6`, aluminum `:7` and silicon `:8` (silicon meta unverified). Aluminum also comes from Thermal (`ingotAluminum`).
- Ingots: `galacticraftcore:basic_item:3` copper, `:4` tin, `:5` aluminum. Raw Silicon is `basic_item:2`.
- Aluminum Wire `galacticraftcore:aluminum_wire:0`: 3 aluminum ingots + 6 wool make 6 wire (9 in quickMode). The other metas are `:1` heavy, `:2` switchable and `:3` switchable heavy.
- Coal Generator `galacticraftcore:machine:0`: 3 copper + 4 iron + furnace + wire.
- Battery: `galacticraftcore:battery`.
- Energy Storage Module `galacticraftcore:machine_tiered:0`: 6 compressed steel + 3 batteries.
- **Circuit Fabricator** `galacticraftcore:machine2:4`: 2 aluminum ingots, lever, 2 buttons, furnace, redstone torch, 2 wire. Its recipes all use diamond + 2 silicon + redstone + X:
  - X = lapis gives 9 Blue Solar Wafers `basic_item:12`.
  - X = redstone torch gives 3 **Basic Wafers** `basic_item:13`.
  - X = repeater gives 1 **Advanced Wafer** `basic_item:14`.
- **Compressor** (burns solid fuel) `galacticraftcore:machine:12`: 6 aluminum, anvil, copper ingot, basic wafer.
- Compressor recipes. Every compressed item is `galacticraftcore:basic_item` with this meta:

| Compressed item | Meta | Recipe |
|---|---|---|
| Compressed copper | `:6` | 2 ingots |
| Compressed tin | `:7` | 2 ingots |
| Compressed aluminum | `:8` | 2 ingots |
| Compressed steel | `:9` | 2 `ingotSteel`, or coal + compressed iron + coal |
| Compressed bronze | `:10` | 2 `ingotBronze`, or compressed copper + compressed tin |
| Compressed iron | `:11` | 2 iron ingots |

- **Heavy-Duty Plate** `galacticraftcore:heavy_plating`: made in the compressor from 2 compressed steel + 2 compressed aluminum + 2 compressed bronze, giving 2 plates.
- What unlocks T1: an Advanced Wafer.

**T1: Rocketry and orbit (Overworld, Moon)**
- **NASA Workbench** `galacticraftcore:rocket_workbench`: crafting table, 4 compressed steel, 2 levers, advanced wafer, redstone torch. It is a multiblock. The Legacy-only `galacticraftcore:compact_workbench` converts 1:1 with it.
- **Electric Compressor** `galacticraftcore:machine2:0`: 4 compressed steel, anvil, compressed bronze, advanced wafer, 2 wire. There is also an upgrade recipe from the Compressor `machine:12`.
- Electric Furnace: `galacticraftcore:machine_tiered:4`.
- Rocket parts:
  - Nose Cone `galacticraftcore:nose_cone`: 3 heavy-duty plates + redstone torch.
  - Rocket Fins `galacticraftcore:rocket_fins`: 4 heavy-duty plates + 2 compressed steel.
  - Tier 1 Rocket Engine `galacticraftcore:engine:0`: 4 heavy-duty plates, flint and steel, button, any canister, Oxygen Vent.
- **Tier 1 Rocket** `galacticraftcore:rocket_t1:0..3`, where meta = number of chests (0-3). Built in the NASA bench from nose cone + 8 heavy-duty plates + 4 fins + engine. That is **31 heavy-duty plates ≈ 80 steel + 64 aluminum + 64 bronze ingots**.
- Launch Pad `galacticraftcore:landing_pad:0`: 3 compressed iron + 3 iron blocks make 9. A 3x3 of pads forms one pad.
- **Fuel Loader** `galacticraftcore:fuel_loader`: 5 compressed copper, tin canister, 2 compressed tin, basic wafer.
- **Refinery** `galacticraftcore:refinery`: 2 copper canisters, 2 stone, 2 compressed steel, furnace.
  - Turns 1 mB oil into 1 mB fuel every 2 ticks (≈10 mB/s), or every tick when fed tier-2 power. Uses 60 gJ/t (90 in hardMode). Tanks hold 24,000 mB.
- Canisters:
  - `galacticraftcore:canister:0` tin, `:1` copper.
  - Fuel: `galacticraftcore:fuel_canister_partial`, `:1` = full, `:1001` = empty.
  - Oil: `galacticraftcore:oil_canister_partial`, `:1001` = empty liquid canister.
- **Oxygen gear**:
  - Oxygen Mask `galacticraftcore:oxygen_mask`: 8 glass panes + iron helmet.
  - Oxygen Gear `galacticraftcore:oxygen_gear`: Oxygen Concentrator + 5 fluid pipes.
  - Tanks: light, medium and heavy, `galacticraftcore:oxygen_tank_{light,med,heavy}_full`. A freshly crafted tank is empty (meta 900/1800/2700).
  - Oxygen Collector `galacticraftcore:collector`.
  - Oxygen Compressor and Decompressor: `galacticraftcore:oxygen_compressor:0/:4`.
  - Oxygen Sealer `galacticraftcore:sealer`.
  - Bubble Distributor `galacticraftcore:distributor`.
  - Oxygen Detector `galacticraftcore:oxygen_detector`.
  - Air Lock Frame `galacticraftcore:air_lock_frame:0`; Air Lock Controller `:1`.
  - Shared parts: Oxygen Vent `galacticraftcore:air_vent`, Oxygen Fan `galacticraftcore:air_fan`, Oxygen Concentrator `galacticraftcore:oxygen_concentrator`.
- **Space station (Overworld orbit)**: 32 tin ingots + 16 aluminum ingots + 24 iron ingots + 1 Advanced Wafer. You pay this in the rocket's celestial-map GUI; it is not a crafting recipe. The world already has 4.
- Station parts:
  - Spin Thruster `galacticraftcore:spin_thruster`.
  - Communications Dish `galacticraftcore:dishbase`.
  - Telemetry Unit `galacticraftcore:telemetry`.
  - Display Screen `galacticraftcore:view_screen`.
  - Solar panels `galacticraftcore:solar:0` (basic) and `:4` (advanced). Each uses a Full Solar Panel `basic_item:1`, which is made from 6 Single Solar Modules `basic_item:0`.
- What unlocks T2: reach the Moon (-28).

**T2: Moon (-28)**
- Meteoric iron: Fallen Meteors `galacticraftcore:fallen_meteor` drop Raw Meteoric Iron `galacticraftcore:meteoric_iron_raw`. Smelt it to Meteoric Iron Ingot `galacticraftcore:item_basic_moon:0`. The compressor turns 1 ingot into Compressed Meteoric Iron `item_basic_moon:1`.
- Other Moon ores (all `galacticraftcore:basic_block_moon`):
  - Cheese Ore `:2` smelts to Cheese Curd. The curd's id is unverified (probably `galacticraftcore:cheese_curd`).
  - Sapphire Ore `:6` smelts to Lunar Sapphire `item_basic_moon:2`, which is currency for alien villagers.
  - Moon copper `:0` and tin `:1`.
- **Moon dungeon boss: Evolved Skeleton Boss** (`evolved_skeleton_boss`, namespace unverified). It drops the Tier 1 Dungeon Key `galacticraftcore:key`. The key opens `galacticraftcore:treasure_chest`, which holds a schematic:
  - **Tier 2 Rocket** `galacticraftcore:schematic:1`, or
  - Moon Buggy `:0`.
- Unlocks:
  - **Advanced Compressor** `galacticraftcore:machine4:0`. Legacy-only; needs compressed meteoric iron.
  - **Electric Arc Furnace** `galacticraftcore:machine_tiered:12`: 5 heavy-duty plates, electric furnace, 2 meteoric iron ingots, advanced wafer. Doubles ore output.
  - Energy Storage Cluster `machine_tiered:8`: 4 storage modules + advanced wafer.
  - Tier 1 Booster `galacticraftcore:engine:1`: 4 compressed meteoric iron, full fuel canister, 2 heavy-duty plates, vent, yellow wool.
  - Sensor Glasses and Lens.
  - Air Lock Controller.
  - Spin Thruster: needs a meteoric iron ingot.
- **Tier 2 Rocket** `galacticraftplanets:rocket_t2:0..3`. Recipe (unverified): nose cone + 8 Heavy-Duty Plate T2 `galacticraftplanets:item_basic_mars:3` + 4 fins + engine + 2 boosters. T2 plate = heavy-duty plate + compressed meteoric iron in the compressor (unverified).

**T3: Mars (-29)**
- Desh Ore `galacticraftplanets:mars:2` (meta unverified) drops Unrefined Desh `galacticraftplanets:item_basic_mars:0`. That smelts to **Desh Ingot** `item_basic_mars:2`. One ingot compresses to Compressed Desh `item_basic_mars:5`. Related items:
  - Desh Stick `:1`.
  - Desh Block `galacticraftplanets:mars:8`.
  - Desh tools and armor (`desh_pick`, ...).
  - Sticky Desh Pickaxe `desh_pick_slime`: the only tool that harvests Creeper Eggs.
- Slimeling Egg `galacticraftplanets:slimeling_egg` hatches into a pet. Its inventory bag is `item_basic_mars:4`.
- **Mars dungeon boss: Evolved Creeper Boss** (`creeper_boss`). It drops the Tier 2 key `galacticraftplanets:key`, which opens `galacticraftplanets:treasure_t2`. Possible schematics:
  - **Tier 3 Rocket** `galacticraftplanets:schematic:0`
  - **Cargo Rocket** `:1`
  - **Astro Miner** `:2`
- Machines:
  - Terraformer `galacticraftplanets:mars_machine:0`
  - Cryogenic Chamber `:4`
  - **Launch Controller** `:8` (frequency module + advanced wafer + desh)
  - **Gas Liquefier** `galacticraftplanets:mars_machine_t2:0`
  - **Methane Synthesizer** `:4`
  - **Water Electrolyzer** `:8`

  All three of the last group need the Fluid Manipulator `item_basic_mars:6` (4 meteoric iron, 2 fans, 2 slimeballs, advanced wafer). Liquid methane is an alternative rocket fuel.
- Heavy-Duty Plate T3 `galacticraftplanets:item_basic_asteroids:5` = T2 plate + compressed desh (unverified).
- **Tier 3 Rocket** `galacticraftplanets:rocket_t3`: heavy nose cone `galacticraftplanets:heavy_nose_cone` + 8 T3 plates + 4 Heavy Rocket Fins `item_basic_asteroids:2` + Heavy Rocket Engine `item_basic_asteroids:1` + boosters (unverified). Reaches -30 and -31.

**T4: Asteroids (-30)**
- Cold protection: Thermal Padding `galacticraftplanets:thermal_padding:0..3`, made from Thermal Cloth `item_basic_asteroids:7` (4 wool + redstone).
- Ores (`galacticraftplanets:asteroids_block`): Ilmenite `:4` gives titanium (plus iron); aluminum `:3`; iron `:5`. Titanium items:
  - Titanium Ingot `item_basic_asteroids:0`
  - Compressed Titanium `:6`
  - Titanium Dust `:9`
  - Shards `:3` / `:4`
  - Titanium Block `asteroids_block:7`
- Astro Miner `galacticraftplanets:astro_miner`, built in the NASA bench with schematic `:2` (recipe unverified). It needs:
  - **Orion Drive** `galacticraftplanets:orion_drive`: Beam Core + 8 different ore *blocks*: diamond, lapis, gold, redstone, coal, **cheese, desh, ilmenite**. Silk touch is needed in 3 dimensions.
  - Astro Miner Base `galacticraftplanets:miner_base`: 4 come from 4 compressed desh, chest, 2 Beam Cores and 1 Energy Storage Module. The base is a 2x2x2, so it takes 8.
- Energy beams and transport:
  - Beam Core `item_basic_asteroids:8`
  - Energy Beam Receiver `galacticraftplanets:beam_receiver` and Reflector `beam_reflector`
  - Short Range Telepad `telepad_short`
  - Grapple `grapple`
  - Atmospheric Valve `atmospheric_valve`
- Liquid canisters: LOX, LN2 and LAr (`canister_partial_lox` / `_ln2`, ...).

**T5: Venus (-31)**
- Isothermal armor `galacticraftplanets:thermal_padding_t2:0..3`, from Isothermal Fabric `basic_item_venus:3` (2 thermal cloth + desh ingot).
- Shield Controller `basic_item_venus:0` protects armor from acid corrosion. Its source is unverified.
- Ores (`galacticraftplanets:venus`, metas unverified except aluminum `:6`): galena gives **Lead Ingot** `basic_item_venus:1`; Lead Block is `venus:12`. Solar ore gives Solar Dust `:4`, which leads to Thin Solar Wafer `:6`, then Solar Array Panel `:5`. There are also quartz, silicon, copper and tin ores, and volcanic rock and pumice.
- **Venus boss: Spider Queen** (`spider_queen`). It drops the Tier 3 key `galacticraftplanets:key_t3`, which opens `galacticraftplanets:treasure_t3`. Loot is unverified: probably the Volcanic Pickaxe `volcanic_pickaxe` and/or the Radioisotope Core `basic_item_venus:2`.
- Machines:
  - **Geothermal Generator** `galacticraftplanets:geothermal_generator`: must sit on a Venus Vapor Spout `spout`. Recipe: coal generator + atmospheric valve + lead + 4 compressed bronze.
  - **Solar Array Controller** `solar_array_controller` + **Solar Array Module** `solar_array_module`. Best on space stations.
  - Laser Turret `laser_turret`.
  - **Atomic Battery** `galacticraftplanets:atomic_battery`: 8 lead + Radioisotope Core.
- There is no rocket tier above T3. Venus is the end of the planet ladder.

## 3. Hard / expensive items
1. **Tier 3 Rocket**: about 31 T3 plates + 8 T2 plates.
   - Totals: ≈39 heavy-duty plates (≈80 steel + 80 aluminum + 80 bronze ingots), ≈39-47 meteoric iron (including boosters) and ≈31 desh.
   - Needs automated compressors fed from Moon and Mars mining (exact recipes unverified, see Open checks).
2. **Astro Miner + base**: the Orion Drive needs silk-touched cheese, desh and ilmenite ores, plus T3 plates (unverified). The base is 8 blocks = 2 crafts (8 compressed desh, 4 beam cores, 2 storage modules).
3. **Tier 2 Rocket / Cargo Rocket**: 8+ T2 plates, so meteoric iron in bulk.
4. **Advanced Wafers in bulk**: 1 diamond + 2 silicon + redstone + repeater each. Everything from T1 up uses them.
5. **Solar Array**: needs Venus solar dust → thin wafers (fabricator) → panels → modules. Many modules are needed.
6. **Geothermal plant on Venus**: generators only work on spouts, so it needs exploration plus lead.
7. **Energy Storage Cluster** `machine_tiered:8`: 12 batteries + 28 compressed steel + advanced wafer.
8. **Rocket fuel at scale**: one refinery makes ≈36 B/h. A 64-canister depot is 64,000 mB, ≈1.8 h for one refinery.
9. **Isothermal armor set**: 8 isothermal fabric = 16 thermal cloth + 8 desh.
10. **Launch Controller + Cargo Rocket network**: frequency modules, desh, and a pad pair per route.

## 4. Cross-mod hooks
- **Steel is cheap here.** The pack's `Recipe Fixes.zs` makes a furnace smelt an iron ingot into Thermal steel `thermalfoundation:material:160`. Compressed steel is therefore 2 smelted iron. Don't treat compressed steel as a premium gate.
- **Bronze and aluminum**: Thermal `ingotBronze`/`ingotAluminum` (aluminum ore `thermalfoundation:ore:4`) work through the ore dictionary. GC also registers the `ingotAluminium` spellings.
- **Silicon**: Circuit Fabricator recipes take GC silicon and, by config `otherModsSilicon`, another ore-dict silicon such as AE2 and Ender IO `itemSilicon` (default unverified). This is a natural AE2/EnderIO → GC hook.
- **Oil.** The refinery accepts:
  - `oil`, `oilgc` and `crude_oil` (Thermal)
  - any other `oil*` fluid whose name doesn't contain "dense" or "residue", which covers BuildCraft oil.

  BuildCraft's refinery is not hooked up to GC oil; that code is commented out in 4.0.7. **The `oil` fluid name is shared with BuildCraft** and whichever mod registers first owns it. GC logs "Galacticraft oil is not default" if it lost.
- **Fuel.** The Fuel Loader accepts:
  - `fuel` / `fuelgc`
  - BuildCraft `fuel_light` and other `fuel*` names, except dense, heavy, mixed or gaseous
  - any fluid whose name contains "rocket" and "fuel", which covers **EnderIO Rocket Fuel**
  - **Thermal `refined_fuel`**

  So BuildCraft, Thermal and EnderIO fuels can all launch rockets, and the GC refinery is optional. Canonical step for the questline: GC Refinery (or BuildCraft light fuel), delivered in GC fuel canisters, because those are item-countable.
- **Power**: GC machines accept RF/FE and IC2 EU directly. GC wires can also feed other mods' machines. Conversion ratios are unverified.
- **IC2 / AE2 compat**: GC adds `galacticraftcore:ic2compat` items (crushed and purified aluminum, aluminum dust, tiny titanium dust). With IC2 Classic loaded, whether GC's IC2 recipes register is unverified.
  - AE2 grinder: GC aluminum ores → aluminum dust.
  - AE2 grinder: ilmenite `asteroids_block:4` → titanium dust + AE2 iron dust.
  - Sealable ME Cable: `galacticraftcore:enclosed` (ME meta).
  - Sealable BuildCraft pipe variants exist if BuildCraft Transport is loaded.
- **Outputs other mods can use**:
  - lead (Venus, `ingotLead`, for Thermal/IC2)
  - aluminum, silicon, quartz
  - titanium, desh and meteoric iron (only GC uses these natively; good CraftTweaker gate materials)
  - rocket fuel
  - space-station solar power
- **Overlaps**: compressing exists only in GC (plates are ore-dict `compressedX`, not `plateX`, so IC2/Thermal plates can't substitute). The electric/arc furnaces duplicate the Thermal Induction Smelter and Redstone Furnace; keep Thermal as the canonical ore processor. GC aluminum wire duplicates Thermal ducts.

## 5. Quest ideas
| Title | Type | Requirement | Tier | Reward |
|---|---|---|---|---|
| Aluminum Age | submit | 32 `ingotAluminum` | T0 | 12 `aluminum_wire:0` |
| Silicon Valley | submit | 16 `galacticraftcore:basic_item:2` (or `itemSilicon`) | T0 | 2 diamonds |
| Fab Lab | craft | `galacticraftcore:machine2:4` | T0 | 4 redstone torches |
| First Wafers | submit | 9 `basic_item:13` + 1 `basic_item:14` | T0 | 1 diamond |
| Under Pressure | craft | `galacticraftcore:machine:12` | T0 | 16 coal |
| Electric Squeeze | craft | `galacticraftcore:machine2:0` | T1 | 1 `basic_item:14` |
| Heavy Duty | submit | 32 `galacticraftcore:heavy_plating` | T1 | 8 compressed steel |
| NASA Clearance | craft | `galacticraftcore:rocket_workbench` | T1 | parachute |
| Breathe Easy | obtain | `oxygen_mask` + `oxygen_gear` + `oxygen_tank_med_full` (any meta) | T1 | 2 `oxygen_tank_light_full` |
| Black Gold | craft | `galacticraftcore:refinery` + `fuel_loader` | T1 | 4 copper canisters |
| Fuel Up | submit | 8 `galacticraftcore:fuel_canister_partial:1` | T1 | 1 `landing_pad:0` ×9 |
| Liftoff | craft | `galacticraftcore:rocket_t1` (any meta) | T1 | emergency kit |
| Home in Orbit | checkbox | build or visit an Overworld space station (dynamic dimension id) | T1 | 4 `solar:0` |
| One Small Step | visit | dimension -28 | T2 | 16 glowstone torches |
| Say Cheese | submit | 32 cheese curd (id unverified) | T2 | cheeseburgers |
| Star Metal | submit | 64 `galacticraftcore:item_basic_moon:0` | T2 | `machine4:0` |
| Bones of the Moon | kill | Evolved Skeleton Boss | T2 | Dungeon Locator `galacticraftcore:dungeonfinder` |
| Blueprint T2 | obtain | `galacticraftcore:schematic:1` | T2 | 4 compressed meteoric iron |
| Arc Light | craft | `galacticraftcore:machine_tiered:12` | T2 | 8 advanced wafers |
| Red Planet | visit | dimension -29 | T3 | thermal cloth ×4 |
| Creeper King | kill | Evolved Creeper Boss | T3 | 1 desh block |
| Desh Hoard | submit | 128 `galacticraftplanets:item_basic_mars:2` | T3 | sticky desh pickaxe |
| Gas Works | craft | `mars_machine_t2:0` + `:4` + `:8` | T3 | 4 heavy oxygen tanks |
| Mission Control | craft | `galacticraftplanets:mars_machine:8` + cargo rocket | T3 | frequency modules |
| Into the Belt | visit | dimension -30 | T4 | thermal padding set |
| Titanium Rush | submit | 128 `galacticraftplanets:item_basic_asteroids:0` | T4 | 4 telepads |
| Venus Descent | visit | dimension -31 | T5 | Shield Controller |
| Queen's Fall | kill | Spider Queen | T5 | atomic battery |
| Geothermal | craft | 4 `galacticraftplanets:geothermal_generator` | T5 | 16 lead ingots |

**Extremely difficult endgame goals**
- **E1 Fleet Commander**: submit 4 `galacticraftplanets:rocket_t3` (any meta). Chain:
  1. Iron → steel (furnace); compress steel, aluminum and bronze.
  2. Make heavy-duty plates.
  3. Add compressed meteoric iron (Moon meteors) → T2 plates.
  4. Add compressed desh (Mars) → T3 plates.
  5. Assemble heavy fins, heavy engine and heavy nose cone in the NASA bench.

  Total ≈160 meteoric iron + 124 desh + 320 each steel/aluminum/bronze ingots.
- **E2 Wafer Foundry**: submit 256 `galacticraftcore:basic_item:14`. That is 256 diamonds + 512 silicon + 256 repeaters, so it needs an automated diamond source (e.g. Industrial Foregoing laser drill) and silicon from the AE2/EnderIO chain.
- **E3 Fuel Depot**: submit 64 full fuel canisters (64 B). Needs BuildCraft pumps/quarry oil → 4+ refineries in parallel → auto-canning in the Fuel Loader or Refinery slot.
- **E4 Orbital Power**: 64 `solar_array_module` + 4 `solar_array_controller` on a station. The chain is Venus solar dust → circuit fabricator → panels → modules.
- **E5 Mining Fleet**: 4 `astro_miner` + 32 `miner_base`. Needs Orion Drives (silk-touched space ores) and desh, plus chunk loading.

## 6. Suggested CraftTweaker gates
1. **NASA Workbench** (`galacticraftcore:rocket_workbench`, JSON recipe): replace the crafting table with a Thermal Machine Frame `thermalexpansion:frame:0` (unverified meta). Ties space to Thermal. Low risk: existing benches stay, and the compact bench converts 1:1, so remove `compact_workbench` ↔ bench conversion too.
2. **Rocket Engine** `galacticraftcore:engine:0`: replace the Oxygen Vent with a Thermal Compression Dynamo `thermalexpansion:dynamo:2` (unverified meta). A thematic "liquid-fuel engine".
3. **Downstream gates from GC metals**: require compressed desh, titanium or meteoric iron in late recipes of other mods. Examples: Extreme Reactors turbine/reactor controller, AE2 Quantum Ring, IC2/Advanced Solars ultimate panel. This makes the space chapter feed late tech. Coordinate with those helpers.
4. Keep `galacticraftcore:fluid_tank` removed.

Note: GC machine recipes (compressor, fabricator, NASA bench schematics, space station cost) are code-registered. CraftTweaker support in 4.0.7 is unverified, so gate only the crafting-grid recipes.

## 7. Pitfalls
- **Fluid Tank is disabled**: `Misc.zs` has `recipes.remove(<galacticraftcore:fluid_tank>)` plus a tooltip ("Use other tanks, this one dupes fluids."). Never require or reward it. Tanks already placed in the world still exist and can still dupe.
- **Oil/fuel name collision with BuildCraft** (see section 4). Quest fuel by GC canisters, not by fluid tasks.
- **Config changes outputs**: quickMode (wire 9 and battery 3 instead of 6 and 2), hardMode (refinery uses more power), `recipesRequireGCAdvancedMetals` (other mods' desh/titanium/lead are not accepted). Check the server's `config/galacticraft/*.conf`.
- **Schematics unlock per player** in the NASA Workbench, and the item is consumed. In multiplayer, each player needs their own drop. Moon and Mars have many dungeons, so quests should be per player.
- **Space stations are dynamic dimensions**, so a "visit dimension" task can't target "any station". Use a checkbox or submit the station materials.
- **Multiblock state isn't detectable**: launch pad 3x3, NASA bench, astro miner base 2x2x2, air lock frames, solar arrays. Use craft/obtain tasks.
- Astro Miners need chunk loading and can lag or grief in multiplayer.
- Every wafer costs a diamond, so early fabricator quests should hand out diamonds.
- Oxygen sealers on large stations are expensive to compute.
- Venus acid corrodes armor without a Shield Controller.

## Open checks
- T2/T3/cargo rocket and Astro Miner NASA recipes; T2/T3 plate and compressed titanium compressor recipes (RecipeManagerMars/Asteroids); Venus code recipes (thin wafer, shield controller).
- Config defaults: `otherModsSilicon`, `recipesRequireGCAdvancedMetals`, quick/hardMode, dimension ids; gJ↔RF/EU ratios.
- Loot: dungeon chest schematic sources, Radioisotope Core / Volcanic Pickaxe sources; the advancement list (usable as milestones).
- Ore block metas (core silicon, Mars, Venus); entity registry namespaces for the bosses.
