# Railcraft 12.1.0-beta-8 + Railway Depot Worker 1.10.8 (questline research)

Sources: the pack jar (`railcraft-12.1.0-beta-8.jar`, lang + bytecode via javap), the official source at github.com/Railcraft/Railcraft (branch mc-1.12.2, HEAD commit "Beta-8", 2022-06-29, `version=12.1.0-beta-8`, so it matches the jar), the Railway Depot Worker README (github.com/3tusk/railwaydepotworker), and the pack CraftTweaker scripts. Anything not checked against jar or source is marked (unverified). The pack's Railcraft config is NOT available, so module/worldgen toggles are unknown.

## 1. Role in the pack
Railcraft is the pack's "industrial revolution" layer. It covers early to mid steel (coke oven, then blast furnace), steam power (boilers, steam turbine, Charge electricity), plates and rails (rolling machine), bulk fluid storage (iron/steel tanks), and late logistics (high-speed/electric rail, locomotives, tunnel bore, signals/routing, worldspike chunk loaders). Railway Depot Worker (RDW) adds no content. It is a mixin bugfix companion for Railcraft 1.12 (see Pitfalls).

## 2. Progression ladder
Verified registry ids (from RailcraftBlocks/RailcraftItems/RailcraftCarts enums and variant enums in the jar):
- `railcraft:ingot` meta 0 steel, 1 copper, 2 tin, 3 lead, 4 silver, 5 bronze, 6 nickel, 7 invar, 8 zinc, 9 brass. `railcraft:nugget` uses the same order.
- `railcraft:plate` meta 0 iron, 1 steel, 2 tin, 3 copper, 4 lead, 5 silver, 6 bronze, 7 gold, 8 nickel, 9 invar, 10 zinc, 11 brass.
- `railcraft:charge` 0 coil, 1 terminal, 2 small spool, 3 medium spool, 4 large spool, **5 Charge Motor**, 6 nickel electrode, 7 iron, 8 zinc, 9 carbon, 10 silver electrode.
- `railcraft:gear` 0 brass, 1 iron, 2 steel, 3 bushing, 4 bronze, 5 invar (meta = enum ordinal, unverified).
- `railcraft:rail` 0 standard, 1 advanced, 2 wooden, 3 H.S., 4 reinforced, 5 electric. `railcraft:tie` and `railcraft:railbed`: 0 wood, 1 stone.
- `railcraft:dust` 0 obsidian, 1 sulfur, 2 saltpeter, 3 charcoal, **4 slag**, 5 coal, 6 ender, 7 void. `railcraft:circuit` 0 controller, 1 receiver, 2 signal, 3 radio.
- `railcraft:equipment` 0 Manual Rolling Machine, 1 Powered Rolling Machine, 2 Feed Station, 3 Smoker.
- `railcraft:manipulator` 0 item loader, 1 item unloader, 2 adv item loader, 3 adv item unloader, 4 fluid loader, 5 fluid unloader, 6 IC2 EU loader, 7 IC2 EU unloader, 8 cart dispenser, 9 train dispenser, 10 RF loader, 11 RF unloader.
- `railcraft:worldspike` 0 admin, 1 passive, 2 personal, 3 standard. `railcraft:charge_feeder` 0 IC2 feeder, 1 admin.
- `railcraft:signal` / `railcraft:signal_dual` 0 block, 1 distant, 2 token. `railcraft:signal_box` 0 analog, 1 capacitor, 2 controller, 3 interlock, 4 receiver, 5 relay, 6 sequencer. `railcraft:actuator` 0 lever, 1 motor, 2 routing.

### Tier RC0: Coke and plates (stone/iron age)
- **Coke Oven Brick** `railcraft:coke_oven` (verified recipe: 4 sand corners, 4 bricks, clay ball center, makes 2). Red variant `railcraft:coke_oven_red` uses red sand. A 3x3x3 hollow oven needs 26 bricks (unverified).
- Products: **Coal Coke** `railcraft:fuel_coke`, **Block of Coal Coke** `railcraft:coke_block`, **creosote** fluid (`creosote`; Creosote Bottle `railcraft:fluid_bottle_creosote`), charcoal from logs. Coal gives coke + 500 mB creosote (unverified).
- **Manual Rolling Machine** `railcraft:equipment:0`: plates, rails, rebar (crafting-grid machine, no power).
- Tools: Iron Crowbar `railcraft:tool_crowbar_iron`, Iron Spike Maul `railcraft:tool_spike_maul_iron`.
- Track: Wooden Rail `railcraft:rail:2`, Wooden Tie `railcraft:tie:0` (creosote-treated, unverified), Standard Rail `railcraft:rail:0`, Track Parts `railcraft:track_parts`, `railcraft:track_kit`, `railcraft:track_outfitted`, Strap Iron Track `railcraft:track_flex_strap_iron`.
- Unlocks next: coal coke as blast furnace fuel.

### Tier RC1: Steel (Nether access needed)
- **Blast Furnace Brick** `railcraft:blast_furnace` (verified: 4 soul sand corners, 4 nether brick blocks, magma cream center, makes 4). 3x4x3 structure, 34 bricks (unverified).
- Fuel: coal coke (best), coal, charcoal (unverified). Output: **Steel Ingot** `railcraft:ingot:0` + **Granulated Slag** `railcraft:dust:4`. Verified extra blast recipes: iron plate to steel plate (`railcraft:smelt_plate`), iron tank blocks to 4 steel nuggets, low-pressure boiler tanks to 1 steel ingot.
- **Pack shortcut:** `Recipe Fixes.zs` makes a vanilla furnace smelt iron ingot into TF Steel (`thermalfoundation:material:160`) and converts IC2 refined iron into TF steel. Steel is therefore trivially cheap in this pack, and the blast furnace is optional (see section 6).
- Steel tools/armour (`railcraft:tool_pickaxe_steel`, `railcraft:armor_chestplate_steel`, ...), Steel Anvil `railcraft:anvil`, Steel Crowbar `railcraft:tool_crowbar_steel`.

### Tier RC2: Steam and storage
- **Solid Fueled Boiler Firebox** `railcraft:boiler_firebox_solid` (verified: 7 nether brick items, fire charge, furnace).
- **Fluid Fueled Boiler Firebox** `railcraft:boiler_firebox_fluid` (verified: 4 invar plates, bucket, 2 iron bars, fire charge, furnace).
- **Low Pressure Boiler Tank** `railcraft:boiler_tank_pressure_low` (verified: iron plate, invar plate, iron plate, makes 2).
- **High Pressure Boiler Tank** `railcraft:boiler_tank_pressure_high` (verified: steel plate, invar plate, steel plate, makes 2).
- Boiler sizes run from small (1x1 / 2x2 firebox) up to 3x3 fireboxes with tanks up to 4 high. High pressure gives more steam and heat (exact sizes and mB/t unverified).
- Steam engines: Hobbyist's `railcraft:engine_steam_hobby`, Commercial `railcraft:engine_steam_low`, Industrial `railcraft:engine_steam_high` (steam to RF, unverified).
- **Steam Oven** `railcraft:steam_oven` (verified: 8 steel plates + furnace, makes 4). A 2x2x2 steam-powered bulk furnace (unverified).
- **Tanks:** Iron Tank Wall/Valve `railcraft:tank_iron_wall` / `railcraft:tank_iron_valve` (iron plates). Steel Tank Wall/Valve `railcraft:tank_steel_wall` / `railcraft:tank_steel_valve` (steel plates, 4 plates per wall). Verified in source: steel tanks hold 2x per block what iron tanks hold. Gauges are now **Strengthened Glass** `railcraft:glass` (see Pitfalls). Water Tank Siding `railcraft:tank_water` (planks, bronze plates, slimeball, makes 6).
- Steam Locomotive `railcraft:locomotive_steam_solid` (water + solid fuel).

### Tier RC3: Charge (Railcraft electricity)
- **Charge Motor** `railcraft:charge:5` is the key part. It goes into the Rock Crusher, Steam Turbine and the pack's Electric Locomotive.
- **Steam Turbine Housing** `railcraft:steam_turbine` (verified: 4 steel blocks, 4 steel plates, Charge Motor center, makes 3). Needs a **Turbine Rotor** `railcraft:turbine_rotor` (from `railcraft:turbine_disk` and `railcraft:turbine_blade`). The rotor wears out (unverified rates). Steam in, Charge out.
- Feeders: **IC2 Charge Feeder Unit** `railcraft:charge_feeder:0` (EU to Charge). **Flux Transformer** `railcraft:flux_transformer` (verified: 4 small spools, 2 gold plates, redstone block, Charge Terminal, makes 2; RF to Charge, direction unverified).
- Batteries: `railcraft:battery_nickel_iron`, `railcraft:battery_nickel_zinc`, `railcraft:battery_zinc_carbon`, `railcraft:battery_zinc_silver`. Wiring: Charge Shunting Wire `railcraft:wire`, Wire Support Frame `railcraft:frame`. Tool: Charge Meter `railcraft:tool_charge_meter`.
- Charge machines: **Powered Rolling Machine** `railcraft:equipment:1`. **Rock Crusher** `railcraft:rock_crusher` (verified: 4 diamonds, 3 pistons, 1 steel block, 1 Charge Motor, makes 4; 3x2x2 = 12 blocks, unverified).
- Electric track `railcraft:track_flex_electric`, Electric Rail `railcraft:rail:5` (copper), **Electric Locomotive** `railcraft:locomotive_electric` (pack CT recipe, see Pitfalls).

### Tier RC4: High-speed network and logistics (late)
- H.S. Rail `railcraft:rail:3` (steel). Tracks: `railcraft:track_flex_high_speed`, `railcraft:track_flex_hs_electric`. Reinforced Rail `railcraft:rail:4` / `railcraft:track_flex_reinforced` (bore-proof, unverified). Stone Tie/Railbed `railcraft:tie:1` / `railcraft:railbed:1`. Rebar `railcraft:rebar`.
- **Tunnel Bore** `railcraft:bore` with heads `railcraft:borehead_iron`, `railcraft:borehead_steel`, `railcraft:borehead_diamond` (bronze head `railcraft:borehead_bronze` also exists). Maintenance carts: `railcraft:mow_track_layer`, `railcraft:mow_track_relayer`, `railcraft:mow_track_remover`, `railcraft:mow_undercutter`.
- Carts: Tank Cart `railcraft:cart_tank`, Cargo Cart `railcraft:cart_cargo`, RF cart `railcraft:cart_redstone_flux`, IC2 carts `railcraft:cart_ic2_batbox` / `cart_ic2_cesu` / `cart_ic2_mfe` / `cart_ic2_mfsu`, worldspike carts `railcraft:cart_worldspike_standard` / `cart_worldspike_personal`.
- Loaders/unloaders `railcraft:manipulator:*`. Detectors `railcraft:detector:*` (variant order unverified).
- **Signals:** `railcraft:signal`, `railcraft:signal_box`, tools `railcraft:tool_signal_tuner`, `railcraft:tool_signal_surveyor`, `railcraft:tool_signal_label`, circuits `railcraft:circuit:*`.
- **Routing:** Routing Table `railcraft:routing_table`, Railway Ticket `railcraft:routing_ticket`, Golden Ticket `railcraft:routing_ticket_gold`, Routing Switch Actuator `railcraft:actuator:2`, Routing detector (unverified meta).
- **Worldspikes (chunk loaders):** Standard `railcraft:worldspike:3`, Personal `railcraft:worldspike:2`, Passive `railcraft:worldspike:1`, Worldspike Point `railcraft:worldspike_point`. Fuel is ender pearls for standard/personal (unverified). RDW lets fuel stack to the item's max stack size.
- **Firestone / "ritual":** Firestone ore `railcraft:ore_magic` (Nether). Items: Raw `railcraft:firestone_raw`, Cut `railcraft:firestone_cut`, Cracked `railcraft:firestone_cracked`, Refined `railcraft:firestone_refined`. Block **Recharging Firestone** `railcraft:ritual` (tile `railcraft:ritual`). A cracked firestone thrown into lava becomes this block, drains nearby lava source blocks, then turns back into a refined firestone (mechanics unverified). The 8 `railcraft:ritual` tile entities in DIM-1 are players' firestones recharging in Nether lava.

## 3. Hard / expensive items (endgame)
1. Steam turbine: 12 housings = 4 crafts = 16 steel blocks (144 steel) + 16 steel plates + 4 Charge Motors, plus a rotor that wears out (unverified count). Automate: steel, plates, a turbine-blade line.
2. 3x3x4 high-pressure boiler: 9 fireboxes + 36 HP tanks (18 crafts = 36 steel plates + 18 invar plates), plus fluid fuel supply (unverified size).
3. Rock Crusher: 12 blocks = 3 crafts = 12 diamonds + 9 pistons + 3 steel blocks + 3 Charge Motors.
4. Electric Locomotive (pack recipe): 2 Charge Motors + Nickel-Iron Battery + TF steel plate + 2 TF steel gears + redstone lamp + minecart.
5. Charge Motor: copper-heavy (enum hint `blockCopper`, unverified recipe).
6. Tunnel Bore + Diamond Bore Head (unverified recipes; bore head wears).
7. High-speed electric track in bulk (steel + copper + stone ties/rebar). Thousands for a real line.
8. Steel tank farm: a 9x9-footprint steel tank is hundreds of steel tank walls at 4 steel plates each (unverified max size).
9. Steam Oven, 8 blocks: 16 steel plates + 2 furnaces.
10. Batteries: nickel-zinc and zinc-silver need zinc. Zinc may only come from Railcraft ore gen (unverified config).
11. Worldspike network: ender-pearl fuel upkeep forever (unverified rates).

## 4. Cross-mod hooks
- **Steel** (`ingotSteel`): Railcraft blast furnace, TF steel (TE Induction Smelter; vanilla furnace in this pack), IC2C refined iron converted to TF steel. UniDict/InstantUnify likely turn `railcraft:ingot:0` into TF steel on pickup (unverified preference). Use the oredict `ingotSteel` / `plateSteel` in quests.
- **Coke:** `railcraft:fuel_coke` vs TF Coal Coke (`thermalfoundation:material:802`, unverified). `Recipe Fixes.zs` mirrors `ore:blockCoke` <-> `ore:blockFuelCoke`. Creosote is shared with TE (Pyrolytic Converter, unverified).
- **Plates:** Railcraft rolling machine vs TE Compactor (TF plates `thermalfoundation:material:320+`, steel plate `:352`). The pack loco recipe demands TF steel plate/gear exactly.
- **Crushers:** Rock Crusher vs TE Pulverizer vs IC2C Macerator vs EnderIO SAG Mill vs MineColonies crusher. Use **TE Pulverizer / SAG Mill as the canonical ore doubler**. Use the Rock Crusher for obsidian (Crushed Obsidian `railcraft:generic` variant, unverified meta) and multiblock recycling.
- **Power:** EU to Charge (IC2 feeder; IC2 Classic counts as `ic2`, RDW fixes the turbine with IC2C). RF to Charge (Flux Transformer). RF and EU carts plus loaders/unloaders move power by rail.
- **Steam fluid:** Railcraft boilers make Forge fluid `steam`. Extreme Reactors turbines also run on `steam`, so a Railcraft boiler can feed a Big/Extreme turbine (unverified in-game; needs one shared `steam` registration).
- **Liquid fuels for the fluid firebox:** creosote, BuildCraft oil/fuel, lava? (unverified list). Hook: BuildCraft refinery fuel to a Railcraft boiler.
- **Nether:** blast furnace bricks need soul sand, nether bricks and magma cream. Firestone is Nether-only.
- **Other duplicate metals:** Railcraft adds copper/tin/lead/silver/nickel/bronze/invar ingots and blocks that overlap TF (unify handles them). Zinc and brass are Railcraft-only.

## 5. Quest ideas (title | type | requirement | tier | reward)
1. Bricks and Smoke | craft-detect | 26x `railcraft:coke_oven` | RC0 | 16 coal
2. Black Gold | submit | 32x `ore:fuelCoke` (`railcraft:fuel_coke`) | RC0 | Iron Crowbar
3. Sticky Business | obtain | 4x `railcraft:fluid_bottle_creosote` | RC0 | 8 wooden ties
4. Hand Press | craft | `railcraft:equipment:0` | RC0 | 16 iron ingots
5. Plated | submit | 32x `railcraft:plate:0` | RC0 | 1 TF Machine Frame?
6. First Line | craft | 64x vanilla rail or `railcraft:track_flex_strap_iron` | RC0 | 4 minecarts
7. Hellish Masonry | craft | 34x `railcraft:blast_furnace` | RC1 | 4 magma cream
8. Proof of Fire | submit | 16x `railcraft:dust:4` (slag only comes from the blast furnace, so it proves the furnace runs) | RC1 | 8 coke blocks
9. Rail Steel | submit | 64x `ore:ingotSteel` | RC1 | Steel Crowbar
10. Pressure Rising | craft | 4x `railcraft:boiler_firebox_solid` + 8x `railcraft:boiler_tank_pressure_low` | RC2 | water pump item
11. Bottled Steam | obtain | `railcraft:fluid_bottle_steam` | RC2 | -
12. Tank Farm | craft | 64x `railcraft:tank_steel_wall` + 2x `railcraft:tank_steel_valve` + 16x `railcraft:glass` | RC2 | -
13. Iron Horse | craft | `railcraft:locomotive_steam_solid` | RC2 | 64 coke
14. It's Alive | craft | 2x `railcraft:charge:5` | RC3 | copper block
15. Turbine Hall | craft | 12x `railcraft:steam_turbine` + `railcraft:turbine_rotor` | RC3 | -
16. Grid Tie | craft | `railcraft:charge_feeder:0` or `railcraft:flux_transformer` + 32x `railcraft:wire` | RC3 | Charge Meter
17. Batteries Included | craft | `railcraft:battery_nickel_iron` | RC3 | -
18. Automated Press | craft | `railcraft:equipment:1` | RC3 | -
19. Crushing It | craft | 12x `railcraft:rock_crusher` | RC3 | 16 obsidian
20. Silent Running | craft | `railcraft:locomotive_electric` | RC3 | 64 electric track
21. Need for Speed | craft | 64x `railcraft:track_flex_high_speed` | RC4 | -
22. Signalman | craft | 2x `railcraft:signal:0` + `railcraft:tool_signal_tuner` + `railcraft:tool_signal_surveyor` | RC4 | -
23. Ticket to Ride | craft | `railcraft:routing_table` + `railcraft:routing_ticket_gold` + `railcraft:actuator:2` | RC4 | -
24. Keep the Lights On | craft | `railcraft:worldspike:3`, then submit 32 ender pearls | RC4 | -
25. Mole Train | craft | `railcraft:bore` + `railcraft:borehead_diamond` | RC4 | -
26. Fire in the Hole | obtain | `railcraft:firestone_refined` | RC4 side | -

Extremely difficult goals:
- **Steel Mill**: submit 2048 `ore:plateSteel`. Chain: iron ore, then pulverizer (2x), then furnace iron ingot, then blast furnace fed by an automated coke-oven bank (coke + creosote buffered in a steel tank), then steel ingot, then Powered Rolling Machine on Charge from a turbine, then plate.
- **Transcontinental**: submit 1024 `railcraft:track_flex_hs_electric`. Needs steel H.S. rails, copper electric rails, stone ties/railbeds (rebar + stone, unverified), and a Charge grid to run it.
- **Blade Runner**: submit 256 `railcraft:turbine_blade` (steel, rolling machine, unverified recipe) to feed rotor upkeep for 4+ turbines.
- **Rolling Stock**: submit 8 `railcraft:locomotive_electric` + 32 `railcraft:cart_tank` (16 Charge Motors, 8 batteries, TF steel gears and plates from a Compactor line).
- **Industrial Boiler**: craft 36 `railcraft:boiler_tank_pressure_high` + 9 `railcraft:boiler_firebox_fluid`, and checkbox a running 3x3x4 boiler fed by BuildCraft fuel or creosote that drives 2+ turbines.

## 6. Suggested CraftTweaker gate recipes
1. **Restore steel as a real tier (highest value, medium risk):** remove the pack's `furnace.addRecipe(TF steel, iron ingot)`, so steel comes from the Railcraft Blast Furnace or TE Induction Smelter only. Risk: IC2C refined iron then has no source (its furnace recipe was removed), so re-add `furnace.addRecipe(<ic2:itemmisc:53>, <minecraft:iron_ingot>)` and keep or drop the refined iron to steel converter. Existing steel stock and builds are unaffected. Test IC2C recipe chains on a copy.
2. **Steel plate gate:** require `ore:plateSteel` (Railcraft rolling machine or TE Compactor) in a mid-tier frame from another mod (TE Hardened frame, IC2C advanced machine casing, or the AE2 Inscriber). Low risk; placed machines stay.
3. **Charge Motor gate:** use `railcraft:charge:5` in one late "motorized" recipe elsewhere, e.g. BuildCraft Quarry or EnderIO SAG Mill. Ties Railcraft electricity into automation. Low to medium risk (existing quarries remain).
4. **Optional:** the High Pressure Boiler Tank in an Extreme Reactors turbine part. Only worth it if Railcraft steam into ER turbines works.
No change is needed for the electric loco (already CT-changed).

## 7. Pitfalls
- **Multiblock state is undetectable** (coke oven, blast furnace, boiler, turbine, tank, crusher, steam oven). Use product quests: coke/creosote bottle (coke oven), slag `railcraft:dust:4` (blast furnace), steam bottle (boiler), Crushed Obsidian (rock crusher). Railcraft ships advancements `railcraft:tracks/coke_oven`, `blast_furnace`, `rock_crusher`, `manual_rolling_machine`, `powered_rolling_machine`, `high_speed_track`, `signals`, `junctions`, `firestone`, `carts/locomotive`, `carts/link_carts` (trigger conditions unverified). If the chosen quest mod supports advancement tasks, they may detect formed multiblocks.
- **Tank gauges are glass on purpose:** in 12.1 `railcraft:tank_iron_gauge` and `railcraft:tank_steel_gauge` are a `GlassReplacer` class that turns itself into Strengthened Glass `railcraft:glass` (same color). `TankDefinition` accepts `railcraft:glass` in iron and steel tanks. The 165 migrated gauges are therefore valid tank blocks if they became `railcraft:glass` (not vanilla glass). Never ask for "tank gauges" in quests.
- **Steel is cheap:** the pack furnace recipe (iron ingot to TF steel) bypasses the blast furnace. Unify mods may convert `railcraft:ingot:0`. Quest with the oredict.
- **Electric loco CT recipe** (`Recipe Fixes.zs`): redstone lamp + TF steel plate `thermalfoundation:material:352` / Charge Motor `railcraft:charge:5` + Nickel-Iron Battery `railcraft:battery_nickel_iron` + Charge Motor / TF steel gear `thermalfoundation:material:288` + minecart + TF steel gear. These are exact items, so Railcraft plates/gears do NOT fit.
- **RDW fixes** (README): the Hopper Cart dupe, a mineshaft cart loot dupe, the RF Loader/Unloader GUI crash, the Steam Turbine not forming with IC2Classic, a water-tank break crash, boiler FPS drops, worldspike fuel stacking, Steam Loco water slots, the 3rd solid firebox slot, alternative electrode recipes, the BlockPos-hash optimisation-mod incompatibility, and a beta-message config (`betaMessage` lite/original/off). The per-version list for 1.10.8 is unverified.
- **Boilers explode** if water is added to a hot dry boiler. This is a multiplayer hazard and a classic tutorial quest.
- **Chunk loading:** worldspikes and worldspike carts add server load. Cap them in a server rule or quest text. The ritual blocks in DIM-1 only progress while their chunk is loaded.
- **Tunnel bore** can grief: it breaks blocks with no claim checks (unverified).
- "Beta" Railcraft: some features are disabled or unfinished (e.g., no TC/Forestry here; `thaumcraft` API is bundled but unused).

## Open checks
- Boiler sizes/steam mB/t, turbine Charge output, rotor wear.
- Coke oven and blast furnace times and fuels. Rock crusher recipe list.
- Recipes: Charge Motor, batteries, turbine parts, bore + heads, worldspikes + fuel, H.S./electric/reinforced track, ties/railbeds, default electric loco.
- What triggers the Railcraft advancements. Ritual mechanics. Pack worldgen config (zinc/firestone).
