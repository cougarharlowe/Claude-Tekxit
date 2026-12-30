# Ender IO 5.3.72 (+ EnderCore 0.5.78): questline research

Source: `enderio-1.12.2-5.3.72.jar`, unpacked and read: mcmod.info, en_us.lang, the recipe XMLs in `assets/enderio/config/recipes/`, and the enum classes (via javap, never run). The EnderCore jar is not in uploads; it is a library with no content. Ids come from the blockstate files and ModObject enums. `item_material:N` and `item_alloy_*:N` metas are enum ordinals; they match the known values (:1 Industrial Chassis, :5 Silicon, :20 Grains of Infinity).

**Modules in this one jar:** base, conduits, powertools (capacitor banks), machines, invpanel, AE2 conduits, OC conduits, RS conduits, Forestry integration and TiC integration.
- **Active in this pack:** base, conduits, powertools, machines, invpanel, ME conduits (AE2 is present).
- **Inactive (the mod they need is missing):** OC conduits, RS conduits, Forestry integration.
- **Not bundled:** Endergy and Ender Zoo. Endergy alloys, the Crystalline/Melodic/Stellar solars and the Endergy capacitors are registered but hidden, with no recipes (details in Pitfalls).

## 1. Role in the pack
Ender IO is an RF tech mod. Its own alloy chain (Alloy Smelter) feeds compact conduits, capacitor-tiered machines, soul and mob tech (Soul Binder, Powered Spawner) and Dark/End Steel gear. It runs from the early-mid game (Simple machines, first alloys, conduits) to the late game (Octadic capacitors, Vibrant solars, Enhanced machines, End Steel, Dimensional Transceiver). Its tiers are the "Simple → Industrial → Soul → Enhanced" machine chassis plus the Basic/Double-Layer/Octadic capacitors. That makes it a good spine for a mid-tier chapter between Thermal and the AE2/IC2/Galacticraft endgame.

## 2. Progression ladder
Machines take Forge Energy/RF. Capacitor "POWER" scaling (from ScalerFactory) is x1 for Basic, x3 for Double-Layer and x5 for Octadic, so the Alloy Smelter uses 30/90/150 RF/t.

**Tier 0 (no power, hand crafting)**
- **Grains of Infinity** `enderio:item_material:20` (oredict dustBedrock). They come from fire burning on bedrock (unverified; config chance). They are needed for every chassis and capacitor.
- **Conduit Binder Composite** `item_material:22`: 4 gravel + 2 clay + 2 sand gives 8. Smelt one composite for 2 **Conduit Binder** `item_material:4`.
- **Gears:** Wooden `:9`, Stone Compound `:10`, Infinity Bimetal `:11` (4 iron + 4 iron nuggets + 1 Grains of Infinity).
- **Simple Machine Chassis** `item_material:0`: 4 iron bars + 4 iron ingots (or Iron Alloy) + 1 Grains of Infinity.

**Tier 1: Simple machines** (Simple Chassis; fixed 15 RF/t use, 30 RF/t intake, 2k buffer; no capacitor slot)
- `enderio:block_simple_alloy_smelter`: 3 iron, 2 furnaces, Simple Chassis, 2 Stone gears, bucket.
- `enderio:block_simple_furnace`, `enderio:block_simple_sag_mill` (recipe unverified), `block_simple_stirling_generator` (30 RF/t), `block_simple_wired_charger`, `block_simple_crafter`.
- **Basic Capacitor** `enderio:item_basic_capacitor:0`: 4 gold nuggets + 2 Grains of Infinity + 1 copper ingot. Copper is Thermal's `thermalfoundation:material:128`; redstone is used only if no copper exists.
- **First alloys** (`enderio:item_alloy_ingot:N`; nuggets `item_alloy_nugget:N`, grinding balls `item_alloy_ball:N`, blocks `block_alloy:N`):

| Meta | Alloy | Recipe | RF |
|---|---|---|---|
| :0 | Electrical Steel | iron + coal dust + silicon, or steel + silicon | 10k |
| :1 | Energetic Alloy | gold + redstone + glowstone dust | 10k |
| :2 | Vibrant Alloy | Energetic + ender pearl | 10k |
| :3 | Redstone Alloy | redstone + silicon | 10k |
| :4 | Conductive Iron | iron + redstone | 10k |
| :5 | Pulsating Iron | iron + ender pearl | 10k |
| :6 | Dark Steel | iron + coal dust + obsidian (20k); or steel + obsidian (10.5k) | 10.5-20k |
| :7 | Soularium | gold + soul sand | 10k |
| :8 | End Steel | end stone + Dark Steel + obsidian | 20k |
| :9 | "Iron Alloy" (construction alloy) | iron + 2 of lead/copper/silver/tin/nickel/aluminium/platinum/... gives 3 | 10k |

- **Silicon** `item_material:5` is needed for Electrical Steel and Redstone Alloy. It comes from the SAG Mill (sand, unverified ratio). AE2 silicon may share the `itemSilicon` oredict (unverified).

**Tier 2: Industrial** (Industrial Machine Chassis `item_material:1` = Simple Chassis + Industrial Dye Blend `:51` in an Alloy Smelter, 3.6k RF)
- **Industrial Dye Blend** (makes 6): 2 lapis dust + 4 quartz powder + 2 Organic Green Dye + 1 Organic Black Dye. The organic dyes are Alloy Smelter products from Clippings, Twigs, coal dust and slimeballs/eggs.
- **Machines:**
  - `enderio:block_alloy_smelter`: 2 Dark Steel, 3 furnaces, Industrial Chassis, 2 Dark Bimetal Gears `:73`, cauldron.
  - `enderio:block_sag_mill`: 30 RF/t x cap (recipe unverified).
  - `block_stirling_generator`: 60 RF/t base.
  - `block_combustion_generator`: burns Vat fuels and needs coolant.
  - `block_vat`: 2 Electrical Steel, cauldron, 2 `block_tank:0`, chassis, 2 Dark Steel, furnace.
  - `block_painter`: 2 quartz, diamond, 2 Infinity gears, chassis, 3 Electrical Steel.
  - Also: `block_crafter`, `block_buffer:0/1/2`, `block_wired_charger`, `block_impulse_hopper`, `block_lava_generator` (Nethercotta), `block_niard`.
- **Double-Layer Capacitor** `item_basic_capacitor:1`: 2 Basic + 2 Energetic + coal dust.
- **Conduits** (tiers cannot connect to each other: `canDifferentTiersConnect=false`):
  - Energy Conduit `enderio:item_power_conduit:0` (Conductive Iron, makes 8): 640 RF/t.
  - Enhanced `:1` (Energetic): 5,120 RF/t. Ender `:2` (Vibrant): 20,480 RF/t.
  - Fluid `item_liquid_conduit:0` (fused glass): 50 mB/t extract, 200 mB/t max. Pressurized `:1` (fused quartz): 100/400. Ender `:2` (Vibrant + fused quartz): 200/800.
  - Item `item_item_conduit:0` (Pulsating Iron nuggets, makes 8). Redstone `item_redstone_conduit:0` (Redstone Alloy).
  - ME Conduit `item_me_conduit` (dense variant exists; recipe unverified). Data Conduit `item_data_conduit` for the Inventory Panel.
- **Travel Anchor** `enderio:block_travel_anchor`: 4 iron, 4 Conduit Binder, 1 Pulsating Crystal. Pulsating Crystal `item_material:14` = 8 Pulsating nuggets around a diamond.
- **Staff of Traveling:** `item_travel_staff` (recipe unverified).
- **Solars** (`enderio:block_solar_panel:N`; adjacent panels join):
  - `:0` Simple Photovoltaic Cell, 10 RF/t: 2 Electrical Steel, fused glass, 3 Photovoltaic Plates, 2 Grains of Infinity, Infinity gear. A Photovoltaic Plate `item_material:3` is 3 Photovoltaic Composite `:38` in the Alloy Smelter (15k RF).
  - `:1` Photovoltaic Cell, 40 RF/t: 2 Energetic, fused quartz, 3 plates, 2 Basic caps, daylight sensor.

**Tier 3: Soul** (Soul Machine Chassis `item_material:53` = Simple Chassis + Soul Attuned Dye `:52`. The dye needs Soul Powder, brown and black organic dye, and quartz powder.)
- **Soul Binder** `enderio:block_soul_binder`: 4 Soularium, Enderman Head `enderio:block_enderman_skull:0`, zombie head `minecraft:skull:4`, creeper head `skull:2`, skeleton skull `skull:0`, Soul Chassis. 500 RF/t x cap.
- **Powered Spawner** `block_powered_spawner`: 4 Electrical Steel, any skull, Soul Chassis, 2 Vibrant Crystals, Z-Logic Controller `item_material:41`. 160 RF/t base. It needs a soul-bound Broken Spawner `enderio:item_broken_spawner`.
- **Other soul machines:** `block_slice_and_splice`, `block_farm_station`.
- **Obelisks:** `block_attractor_obelisk`, `block_aversion_obelisk`, `block_inhibitor_obelisk`, `block_relocator_obelisk`, `block_weather_obelisk`.
- **XP Obelisk** `block_experience_obelisk`: Experience Rod `item_xp_transfer`, 2 Energetic, `block_tank:0`, 2 Soularium, Soul Chassis.
- **Mob-part generators:**
  - `block_zombie_generator`: Zombie Electrode `:40`, Nutrient Distillation, 80 RF/t.
  - `block_franken_zombie_generator`: Frank'N'Zombie `:42`, 120 RF/t.
  - `block_ender_generator`: Ender Resonator `:43`, 360 RF/t.
  - `block_killer_joe`: needs a Frank'N'Zombie.
- **Advanced Photovoltaic Cell** `block_solar_panel:2`, 80 RF/t: 2 Pulsating Iron, Enlightened Fused Quartz, 3 plates, 2 Double-Layer caps, daylight sensor.

**Tier 4: Vibrant / Octadic**
- **Octadic Capacitor** `item_basic_capacitor:2`: 2 Double-Layer + 2 Vibrant + 1 glowstone block.
- **Vibrant Crystal** `item_material:15`: 8 Vibrant nuggets around an emerald. **Weather Crystal** `:18`: 2 Pulsating + 2 Vibrant + 1 Ender Crystal `:16` (Ender Crystal comes from the Soul Binder, unverified).
- **Vibrant Photovoltaic Cell** `block_solar_panel:3`, 160 RF/t: 2 Vibrant, Dark Fused Quartz, 3 plates, 2 Octadic, daylight sensor.
- **Dimensional Transceiver** `enderio:block_transceiver`: 4 Electrical Steel, Ender Resonator, 2 fused quartz, Ender Crystal, Octadic.
- **Also needs Octadic:** Weather Obelisk, Enhanced Wireless Charging Antenna, Dialing Device `block_dialing_device`.
- **Telepad** `block_tele_pad`: 2 fused quartz, Vibrant, 4 Dark Steel, Travel Anchor, Basic cap.

**Tier 5: Enhanced / End Steel** (needs End access)
- **End Steel Chassis** `item_material:66`: 4 End Steel Bars `block_end_iron_bars` (6 End Steel makes 16) + 4 End Steel + Grains of Infinity.
- **Enhanced Machine Chassis** `item_material:54` = End Steel Chassis + Enhanced Dye Blend `:67` in the Alloy Smelter. The dye makes 4 from 4 Grains of Piezallity `:36`, 4 quartz powder and 1 black dye.
- **Machines:**
  - `block_enhanced_alloy_smelter`: 2 End Steel, 3 furnaces, Enhanced Chassis, 2 Vibrant gears, cauldron. 45 RF/t base, 150% efficiency, double-output chance, 2 blocks tall.
  - Also `block_enhanced_sag_mill`, `block_enhanced_vat`, `block_enhanced_combustion_generator`, `block_enhanced_wired_charger`.
- **End Steel gear** "Ender" set: `item_end_steel_helmet/chestplate/leggings/boots/sword/pickaxe/axe/bow/shield` (recipes unverified).
- **Soulless Machine Chassis** `item_material:55` = Soul Chassis + 6 Industrial Insulation + 2 Guardian Diodes `:56`. What it is used for is unverified.

## 3. Hard / expensive items (rough raw cost)
1. **Vibrant Photovoltaic Cell** `block_solar_panel:3`: 2 Octadic + 2 Vibrant + 3 PV plates + Dark Fused Quartz. Roughly 18 gold, 6 ender pearls, 16 Grains of Infinity, 8 copper and 14 glowstone dust per panel. Automate gold, Grains of Infinity and the alloy chain.
2. **Octadic Capacitor**: about 7.8 gold, 2 pearls, 8 Grains, 4 copper and a glowstone block, plus 6 Energetic-equivalents.
3. **Enhanced Machine Chassis**: about 5.5 End Steel (end stone + obsidian + Dark Steel at 20k RF each), Grains, and pulsating crystal powder.
4. **Dimensional Transceiver**: Octadic + Ender Resonator + Soul-Binder Ender Crystal.
5. **Weather Crystal**: 2 Pulsating Crystals (2 diamonds), 2 Vibrant Crystals (2 emeralds), 1 Ender Crystal (soul).
6. **Powered Spawner with a bound Broken Spawner**: Z-Logic, Vibrant Crystals, a dungeon spawner, a filled soul vial.
7. **Frank'N'Zombie / Sentient Ender**: Soul Binder products (recipes unverified).
8. **Compressed / Double Compressed Infinity Dust Block** `enderio:block_infinity:1` / `:2`: 81 / 729 Grains of Infinity (3x3 compression; also SAG-able back).
9. **End Steel armor set** and **Dark Steel gear with Empowered upgrades** (anvil + XP levels; unverified).
10. **Vibrant Capacitor Bank** `enderio:block_cap_bank:3` (recipe and capacity unverified).
11. **Inventory System Storage Extended Warehouse** `block_inventory_chest_warehouse13` (recipe unverified).

## 4. Cross-mod hooks
**Inputs from other mods**
- Copper ingot (Basic Capacitor). Thermal steel `thermalfoundation:material:160` (Electrical/Dark Steel variants).
- Tin dust (Industrial Insulation). Thermal/other metals for Iron Alloy.
- Signalum/Enderium/Lumium grinding balls `item_material:57/58/59` (Thermal alloys; unverified that they are active).
- Ender pearls, end stone (End), soul sand and quartz (Nether), skulls.

**Pack-specific**
- Recipe Fixes.zs makes a furnace turn an **iron ingot into Thermal steel**. So steel costs one smelt, and **Dark Steel = steel + obsidian (10.5k RF, no coal)**. That makes early Dark Steel very cheap.
- The Alloy Smelter's furnace mode also does this conversion.

**Outputs to other mods**
- RF generation (solars up to 160 RF/t per panel, Ender Generator, combustion), RF transport (Ender conduits 20,480 RF/t), RF storage (capacitor banks).
- Silicon, fused quartz, Liquid XP (`xpjuice`, shared with OpenBlocks), Vat fuels.
- AE2 channels through ME conduits.
- Simply Jetpacks 2 has an Ender IO jetpack line that uses EIO alloys (unverified that it is enabled in this pack).

**Overlaps (pick one canonical step)**
- **Grinders:** SAG Mill vs Thermal Pulverizer vs IC2 Macerator vs AE2 Grindstone vs Railcraft Rock Crusher. Make the **Thermal Pulverizer canonical** for ores. Use the SAG Mill only for EIO-specific outputs (silicon, crystal powders, Grains).
- **Alloys:** Alloy Smelter vs Thermal Induction Smelter. EIO alloys are made only in the Alloy Smelter, so it is canonical for them.
- **Item/fluid/power transport:** EIO conduits vs Thermal Dynamics vs BuildCraft pipes vs XU2. Use EIO conduits for compact multi-type transport.
- **Mob spawning:** Powered Spawner vs Soul Shards (soulshardsrespawn) vs Industrial Foregoing.
- **Storage:** Inventory Panel vs AE2. AE2 is canonical.
- **Power storage:** Capacitor Bank vs Thermal Energy Cell vs IC2 storage.

## 5. Quest ideas (title | type | requirement | chapter | reward)
1. Infinity Grains | obtain | `enderio:item_material:20` x8 | EIO-0 | 4 iron bars
2. The Third S Is Silent | craft-detect | `enderio:item_material:0` x1 | EIO-1 | 2 Stone gears `item_material:10`
3. Two Furnaces in One | craft-detect | `enderio:block_simple_alloy_smelter` | EIO-1 | 16 redstone
4. Binding Agent | submit | `enderio:item_material:4` x32 | EIO-1 | 8 clay
5. First Alloys | submit | `item_alloy_ingot:4` x16, `:0` x16, `:3` x16 | EIO-1 | Basic Capacitor
6. Dark Arts | submit | `enderio:item_alloy_ingot:6` x32 | EIO-2 | Dark Bimetal Gear x2
7. Industrial Grade | craft-detect | `enderio:item_material:1` x4 | EIO-2 | Industrial Dye x6
8. The Real Smelter | craft-detect | `enderio:block_alloy_smelter` + `enderio:block_sag_mill` | EIO-2 | Double-Layer Capacitor
9. Conduit Spaghetti | craft-detect | `item_power_conduit:0`, `item_item_conduit:0`, `item_liquid_conduit:0`, `item_redstone_conduit:0` x16 each | EIO-2 | 16 Conduit Binder
10. Capacitor Ladder | submit | `item_basic_capacitor:0` x4, `:1` x2, `:2` x1 | EIO-2 to EIO-4 | Grains x16
11. Pearl Economy | submit | `item_alloy_ingot:5` x16 + `item_material:14` x4 | EIO-2 | 4 ender pearls
12. Point to Point | craft-detect | `enderio:block_travel_anchor` x4 + `enderio:item_travel_staff` | EIO-2 | Pulsating Crystal
13. Souls of the Nether | submit | `item_alloy_ingot:7` x32 | EIO-3 | Soul Powder
14. Headhunter | obtain | `enderio:block_enderman_skull:0`, `minecraft:skull:0`, `:2`, `:4` | EIO-3 | The Ender sword hint
15. Soul Binder | craft-detect | `enderio:block_soul_binder` | EIO-3 | 4 Soul Vials
16. Gotta Catch 'Em | obtain | `enderio:item_soul_vial` filled (NBT entity; meta unverified) | EIO-3 | XP
17. Liquid Knowledge | craft-detect | `enderio:block_experience_obelisk` | EIO-3 | Experience Rod
18. Vibrant Life | submit | `item_alloy_ingot:2` x32 + `item_material:15` x8 | EIO-4 | Octadic Capacitor
19. Sun Worship | craft-detect | `enderio:block_solar_panel:3` x8 | EIO-4 | Vibrant Capacitor Bank
20. Wireless Logistics | craft-detect | `enderio:block_transceiver` | EIO-4 | 4 Ender Crystals
21. Steel of the End | submit | `item_alloy_ingot:8` x64 | EIO-5 | End Steel block
22. Enhanced Line | craft-detect | `block_enhanced_alloy_smelter`, `block_enhanced_sag_mill`, `block_enhanced_vat` | EIO-5 | Enhanced Chassis
23. Spawner Reborn | craft-detect | `enderio:block_powered_spawner` | EIO-5 | Z-Logic Controller

**Extreme goals (need bulk automation)**
- **X1. Infinite Patience** | submit | `enderio:block_infinity:2` x1 (729 Grains of Infinity) | Endgame. Chain: automated fire-on-bedrock farm, then vacuum collection, then 3x3 compression twice.
- **X2. Octadic Bank** | submit | `enderio:item_basic_capacitor:2` x64 | Endgame.
  - Chain: 128 Vibrant + 128 Double-Layer + 64 glowstone blocks.
  - That means about 384 Energetic (gold + redstone + glowstone dust in the Alloy Smelter), 128 ender pearls (Powered Spawner of endermen), 1,024 gold nuggets, 512 Grains of Infinity and 256 copper.
- **X3. Sun Farm Supreme** | craft-detect | `enderio:block_solar_panel:3` x64 (10,240 RF/t daytime) | Endgame. Chain: X2 x2, plus 192 PV plates and 64 Dark Fused Quartz.
- **X4. End Steel Empire** | submit | `enderio:item_material:54` x16 | Endgame.
  - Chain: about 88 End Steel, 16 Grains of Infinity and 16 Enhanced Dye.
  - End Steel needs end stone (End quarry), obsidian (lava + water generator) and Dark Steel (steel + obsidian), all in an automated Alloy Smelter line.
- **X5. Soul Factory** | submit | `enderio:item_material:44` (Sentient Ender) x8 + `:42` (Frank'N'Zombie) x16 | Endgame. Chain: Powered Spawner in capture mode producing filled vials, then an automated Soul Binder (recipes unverified).

## 6. Suggested CraftTweaker gate recipes
EIO 5 machine recipes are XML. Crafting-table recipes can be changed with normal `recipes.remove/addShaped`. Alloy Smelter/SAG/Soul Binder recipes need user XML in `config/enderio/recipes/user/` or EIO's CrT handlers (`mods.enderio.*`; unverified that they exist in 5.3.72).
1. **Octadic Capacitor:** replace the glowstone block with an AE2 Engineering Processor (`appliedenergistics2:material:24`, unverified id). This ties EIO's top capacitor to the AE2 Inscriber. Risk: low; existing caps stay.
2. **End Steel Chassis** (crafting): add a Galacticraft Heavy Duty Plate (`galacticraftcore:heavy_plating`, unverified). This puts the Enhanced tier behind the first rocket. Risk: low; placed Enhanced machines are unaffected.
3. **Dimensional Transceiver:** add a Twilight Forest boss drop (for example `twilightforest:fiery_ingot`, unverified). This ties wireless power/item transfer to TF progress. Risk: low.
4. Optional, other direction: make an AE2 ME Controller or Thermal Resonant Frame need `enderio:item_material:1` or `:54`. Risk: none for placed blocks; existing networks keep working.

## 7. Pitfalls
- **Endergy is NOT installed.** Crude Steel, Crystalline, Melodic, Stellar, Energetic Silver, Vivid and Crystalline Pink Slime (`item_alloy_endergy_*`, `block_alloy_endergy`) are registered but hidden in JEI and have no alloy recipes. The same goes for `block_solar_panel:4/5/6` (Crystalline/Melodic/Stellar Photovoltaic Cells, 960/5,760/34,560 RF/t; no recipe in machines.xml) and all Endergy capacitors. Never use them in quests.
- **Inactive modules:** OC conduits, RS conduits and Forestry integration (Species filter, apiarist upgrades) do nothing. TiC integration depends on whether TinkersAntique uses modid `tconstruct` (unverified).
- **Pack steel fix:** an iron ingot smelts into steel, so the Dark Steel and Electrical Steel steel variants are very cheap. Quest Dark Steel in volume rather than as a gate.
- **Conduit tiers don't interconnect.** An energy network needs one tier or a capacitor bank as a bridge.
- **Hard to detect with a quest:** joined solar multiblocks, capacitor-bank multiblocks, Powered Spawner mob type (Broken Spawner NBT), filled Soul Vial mob type (NBT), and loot capacitor stats (NBT). Use NBT-aware item checks or milestone checkboxes.
- **Enhanced machines are 2 blocks tall.** Their `_top` block is technical and not an item.
- **SAG dupes:** EIO ships `examples/sagmill_dupe_recipe_patches.xml`, so cross-mod ore/dust loops are possible. Audit SAG recipes against Thermal/IC2 outputs.
- **Multiplayer:** the Powered Spawner and Farming Station are heavy on entities and ticking. The Travel Staff and Telepad can bypass claim walls.

## Open checks
- SAG Mill (simple/normal/enhanced) recipes and grinding-ball stats.
- Soul Binder recipes: Frank'N'Zombie, Sentient Ender, Ender/Enticing/Prescient crystals, Broken Spawner binding, Tormented Enderman Head. Also the skull-part crafting recipes and the Soul Vial recipe/meta.
- Recipes for Dark/End Steel armor and the upgrades, capacitor banks, Inventory Panel, ME conduit and the Vat (Nutrient Distillation, Rocket Fuel). Also Ender Generator fuel.
- Loot capacitor id, Photovoltaic Composite recipe, and whether EIO's CrT handlers exist.
