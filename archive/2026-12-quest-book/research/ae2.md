# AE2 Extended Life 0.56.7 (OJ9_PATCH) + AE2 Stuff 0.7.0.4 — questline research

## Sources and verification
- **Jars read (nothing executed):**
  - `ae2-uel-v0.56.7-OJ9_PATCH.jar`: recipes/*.json, aerecipes/*.json, advancements, en_us.lang, plus a static constant-pool and bytecode read of `MaterialType`, `PartType`, `ItemCrystalSeed`, `AEConfig` and `Registration`.
  - `ae2stuff-0.7.0.4-mc1.12.2.jar`: the BDLib `config/recipes.cfg` and `config/tuning.cfg`.
- **Id format:** `appliedenergistics2:material:<meta>` and `appliedenergistics2:part:<meta>`. Blocks and items use plain ids. Anything not marked (unverified) was checked in the jars.
- **OJ9 patch:** only one class differs from the stock 2025-03-14 build, `appeng/core/transformer/AE2ELTransformer$SafeClassWriter$Meta.class` (dated 2026-08-04).
  - That class belongs to the coremod's ASM class writer, which reads raw class bytes instead of loading classes. "OJ9" is most likely the OpenJ9 JVM (inference).
  - It is a JVM-compatibility fix. Recipes, assets and gameplay are stock UEL v0.56.7.

## 1. Role in the pack
AE2 is the digital storage, logistics and autocrafting backbone. It runs from early-mid game (meteorites, quartz, inscriber, first drive) through mid game (controller, channels, autocrafting) to late game (quantum bridge, singularities, spatial IO). AE2 Stuff (needs BDLib 1.14.4.1) adds automation helpers: Crystal Growth Chamber, Advanced Inscriber, Pattern Encoder, Wireless Connector and Network Visualiser. In a GregTech-style book, AE2 is the **automation layer**: the endgame "huge automated factory" is driven by AE2 autocrafting, and its true sinks are singularities and the 64k/QNB/spatial chains.

## 2. Progression ladder

### A0: Meteorites and quartz (no power)
- Certus Quartz Ore `appliedenergistics2:quartz_ore` and Charged Certus Ore `appliedenergistics2:charged_quartz_ore` (ids from lang tile keys) come from AE2 world gen.
- Items: Certus Quartz Crystal `material:0`, Charged Certus `material:1`, Certus Dust `material:2`, Nether Quartz Dust `material:3`.
- **Sky Stone** `appliedenergistics2:sky_stone_block` is found only in meteorites. Smelting it gives Sky Stone Block `appliedenergistics2:smooth_sky_stone_block`. It is **non-renewable**, and every ME Controller needs 4.
- Meteorite Compass `appliedenergistics2:sky_compass` = 4 iron + 1 charged certus.
- **Presses** come from the meteorite's centre chest: Calculation `material:13`, Engineering `material:14`, Logic `material:15`, Silicon `material:19` (Name `material:21`).
  - The Inscriber copies a press (press + Iron Block), so one of each is enough.
  - Meteorites only spawn in **new chunks**.
- Quartz Grindstone `appliedenergistics2:grindstone` with Wooden Crank `appliedenergistics2:crank`. Its JSON recipes are fluix crystal→fluix dust, sky stone→Sky Stone Dust `material:45`, bone and gravel.
- **Fluix Crystal** `material:7`: drop charged certus + nether quartz + redstone into water. This is code-driven; the output count of 2 is unverified. Fluix Dust is `material:8`; Fluix Block `appliedenergistics2:fluix_block` = 4 fluix.

### A1: Inscriber and processors (AE power)
- Inscriber `appliedenergistics2:inscriber` = 6 iron, 2 sticky pistons, 1 fluix.
- Charger `appliedenergistics2:charger` = 5 iron, 2 fluix.
- Silicon `material:5`: smelt certus or nether quartz dust. The silicon press accepts any `ore:itemSilicon`.
- **Prints** (press + material):

| Print | Id | Press + material |
|---|---|---|
| Printed Silicon | `material:20` | silicon press + silicon |
| Printed Logic | `material:18` | logic press + **gold ingot** |
| Printed Engineering | `material:17` | engineering press + **diamond** |
| Printed Calculation | `material:16` | calculation press + **Pure Certus `material:10` only** |

  Plain certus is NOT accepted for the calculation print, so pure certus must be grown.
- **Processors** = print + redstone + printed silicon: Logic `material:22`, Calculation `material:23`, Engineering `material:24`.
- **Power** (internal unit AE):
  - Energy Acceptor `appliedenergistics2:energy_acceptor` = 4 iron, 4 quartz glass, 1 fluix. It takes RF/FE; the 2 RF = 1 AE rate is unverified, and IC2C EU input is unverified.
  - Vibration Chamber `appliedenergistics2:vibration_chamber` burns furnace fuel.
  - Energy Cell `appliedenergistics2:energy_cell` = 4 certus, 4 fluix dust, 1 quartz glass (~200k AE, unverified).
  - Dense Energy Cell `appliedenergistics2:dense_energy_cell` = 8 energy cells + 1 calc processor (~1.6M AE, unverified).
- Quartz Glass `appliedenergistics2:quartz_glass`: 5 quartz dust + 4 glass make 4.

### A2: Crystal growth (purity gate)
- Seeds `appliedenergistics2:crystal_seed`: sand + dust makes 2.
  - Metas: certus `:0`, nether `:600`, fluix `:1200`. Growth adds 200 per stage (constants 0/200/600/1200/1800 found in `ItemCrystalSeed`).
  - Fully grown seeds become Pure Certus `material:10`, Pure Nether `material:11` or Pure Fluix `material:12`.
- Crystal Growth Accelerator `appliedenergistics2:quartz_growth_accelerator` = 4 iron, 2 fluix glass cables, 2 quartz glass, 1 Fluix Block. It is powered and must touch the water.
- **AE2 Stuff Crystal Growth Chamber** `ae2stuff:grower`:
  - Recipe: 6 Growth Accelerators + hopper + chest + fluix glass cable (`GHG/GTG/GCG`).
  - Power: 100 AE per growth cycle, cycle = 1 tick, 10,000 AE buffer.
  - It grows seeds in its own inventory with no water entities. Whether it also charges certus or makes fluix is unverified.
- **Gate:** Pure Fluix is required by the **ME Controller** and Pure Certus by **every Calculation Processor**, so crystal growth is mandatory.

### A3: First ME network
- **ME Controller** `appliedenergistics2:controller` = 4 Sky Stone Block + 4 Pure Fluix + 1 Engineering Processor.
- ME Drive `appliedenergistics2:drive` = 4 iron + 2 engineering processors + 2 fluix glass cables.
- ME Chest `appliedenergistics2:chest`.
- Terminals: ME Terminal `part:380` (formation core, annihilation core, logic processor, illuminated panel). Crafting Terminal `part:360` = terminal + workbench + calc processor.
- **Cables** (fluix/uncoloured = base + 16; colours are base + 0..15):

| Cable | Id | Recipe |
|---|---|---|
| Quartz Fiber | `part:140` | 6 glass + 3 quartz dust make 3 |
| Glass | `part:16` | quartz fiber + 2 fluix make 4 |
| Covered | `part:36` | glass cable + wool |
| Smart | `part:56` | covered + redstone + glowstone |
| Dense Covered | `part:516` | 4 covered |
| Dense Smart | `part:76` | dense covered + redstone + glowstone |

- Channels (standard AE2 numbers, unverified in this build):
  - Normal cable carries 8 channels and dense cable 32.
  - A network with no controller is ad-hoc and limited to 8 channels.
  - Each controller face supplies 32 channels.
  - The controller multiblock is at most 7×7×7, and a network may have only one controller structure.

### A4: Storage cells (UEL adds NO tier above 64k; confirmed in lang and recipes)
- Housing `material:39` = 2 quartz glass, 3 redstone, 3 iron.
- **Item components:**

| Component | Id | Recipe |
|---|---|---|
| 1k | `material:35` | 4 redstone + 4 certus + 1 logic processor |
| 4k | `material:36` | 3×1k + 1 calc + 1 quartz glass + 4 redstone |
| 16k | `material:37` | 3×4k + 1 calc + 1 quartz glass + 4 glowstone |
| 64k | `material:38` | 3×16k + 1 calc + 1 quartz glass + 4 glowstone |

- **Fluid components** `material:54/55/56/57` (1k–64k): same shape, with lapis `minecraft:dye:4` in place of the redstone/glowstone.
- Cells (component + housing, or the shaped recipe):
  - Items: `appliedenergistics2:storage_cell_1k/_4k/_16k/_64k`.
  - Fluids: `appliedenergistics2:fluid_storage_cell_1k/_4k/_16k/_64k`.
  - Others: View Cell `appliedenergistics2:view_cell`; Portable Cell `appliedenergistics2:portable_cell`; Cell Workbench `appliedenergistics2:cell_workbench`.
- Creative storage cell and creative energy cell exist but are creative-only.

### A5: Autocrafting
- Cores (each recipe makes 2):
  - Formation Core `material:43` = certus + fluix dust + logic processor.
  - Annihilation Core `material:44` = nether quartz + fluix dust + logic processor.
- Interfaces:
  - ME Interface `appliedenergistics2:interface` (part form `part:440`) = 4 iron, 2 glass, annihilation core, formation core.
  - Fluid Interface `appliedenergistics2:fluid_interface` (part form `part:441`).
- Patterns:
  - Blank Pattern `material:52` = 2 quartz glass, 3 glowstone, 1 certus, 3 iron.
  - Encoded Pattern `appliedenergistics2:encoded_pattern`.
- Terminals:
  - Pattern Terminal `part:340` = crafting terminal + engineering processor.
  - UEL Extended Processing Pattern Terminal `part:341` = 2 pattern terminals + 4 calc processors + 1 fluix cable.
  - Interface Terminal `part:480`. UEL Interface Config Terminal `part:521`. UEL Fluid Interface Config Terminal `part:522`.
- Molecular Assembler `appliedenergistics2:molecular_assembler` = 4 iron, 2 quartz glass, annihilation core, formation core, crafting table.
- **AE2 Stuff Pattern Encoder** `ae2stuff:encoder` = crafting table + illuminated panel + calc processor (shapeless). It idles at 1 AE/t.
- **Crafting CPU** (multiblock):
  - Crafting Unit `appliedenergistics2:crafting_unit` = 4 iron, 2 calc, 2 fluix glass cables, 1 logic.
  - Co-Processor `appliedenergistics2:crafting_accelerator` = unit + engineering processor.
  - Crafting Storage `appliedenergistics2:crafting_storage_1k/_4k/_16k/_64k` = unit + matching component.
  - Crafting Monitor `appliedenergistics2:crafting_monitor`.
- **Cards:**

| Card | Id | Recipe / note |
|---|---|---|
| Basic | `material:25` | 2 gold, 3 iron, redstone, calc (makes 2) |
| Advanced | `material:28` | 2 diamonds, 3 iron, redstone, calc (makes 2) |
| Redstone | `material:26` | |
| Capacity | `material:27` | |
| Fuzzy | `material:29` | |
| Acceleration | `material:30` | |
| Inverter | `material:31` | |
| Crafting | `material:53` | |
| Pattern Expansion (UEL) | `material:58` | advanced card + interface |
| Sticky (UEL) | `material:61` | basic card + slime ball. Used by item/oredict/fluid storage buses and cell handlers, for "sticky" partition routing |
| Magnet (UEL) | `material:60` | inscriber: redstone block / basic card / lapis block. Toggled on a wireless terminal |
| Quantum Link (UEL) | `material:59` | inscriber: **Singularity / Advanced Card / Singularity**. Registered as an upgrade for one device (max 1); which device is unverified, likely the wireless terminals |

### A6: Logistics and wireless
- Buses:
  - Import `part:240`, Export `part:260`, Storage `part:220`.
  - Fluid versions: `part:241`, `part:261`, `part:221`.
  - OreDict storage bus `part:222`.
- Planes:
  - Formation `part:320`, Annihilation `part:300`, Fluid Annihilation `part:302`.
  - Identity Annihilation `part:301` exists but **has no recipe**.
- Level Emitter `part:280`. IO Port `appliedenergistics2:io_port`. Advanced Inscriber (below).
- **P2P tunnels.** The crafted one is the ME tunnel; the others are attuned in-world:

| Tunnel | Id |
|---|---|
| ME (crafted: 3 iron, 1 engineering processor, 3 fluix) | `part:460` |
| Redstone | `part:461` |
| Item | `part:462` |
| Fluid | `part:463` |
| EU (IC2) | `part:465` |
| Light | `part:467` |
| FE | `part:469` |
| GTEU (no GregTech in pack) | `part:470` |

- **Wireless:**
  - Wireless Receiver `material:41` = fluix pearl + 3 iron + quartz fiber. Fluix Pearl `material:9` = ender pearl + 4 fluix + 4 fluix dust.
  - Access Point `appliedenergistics2:wireless_access_point` = receiver + calc + fluix cable. Booster `material:42`.
  - Terminals = receiver + matching terminal + **Dense Energy Cell**: `appliedenergistics2:wireless_terminal`, `wireless_crafting_terminal`, `wireless_pattern_terminal`, `wireless_fluid_terminal`, `wireless_interface_terminal`.
- **AE2 Stuff:**
  - Wireless Connector `ae2stuff:wireless` = 4 Pure Fluix, 2 engineering processors, 2 iron, 1 wireless receiver. It is a point-to-point cable replacement costing 10 AE/t base plus a distance multiplier of 1 (exact formula unverified).
  - Wireless Setup Kit `ae2stuff:wireless_kit` = engineering processor + wireless receiver + Network Tool `appliedenergistics2:network_tool` (shapeless).
  - Network Visualisation Tool `ae2stuff:visualiser` = 2 wireless receivers, 2 engineering processors, 1 illuminated panel, 3 Pure Fluix.
  - Advanced Inscriber `ae2stuff:inscriber` = 4 iron, 2 hoppers, 2 engineering processors, 1 AE2 Inscriber. It uses 1,000 AE per 100-tick cycle and has a 5,000 AE buffer.

### A7: Endgame
- **Matter Condenser** `appliedenergistics2:condenser` = 4 iron, 4 glass, 1 fluix dust.
  - Verified defaults (`AEConfig`): **Matter Ball** `material:6` costs **256**; **Singularity** `material:47` costs **256,000**.
  - A storage component in its slot sets the capacity. The capacity rule (component bytes × 8) is unverified; if it holds, a **64k component** is needed for singularities.
- **Quantum Entangled Singularity** `material:48`: drop 1 Singularity + 1 Ender Dust `material:46` and cause an explosion (lang-verified). This makes a pair (unverified count).
- **Quantum Network Bridge:** each end is 8 Quantum Rings + 1 Link Chamber with a QES inside, and both ends must be chunk-loaded.
  - Quantum Ring `appliedenergistics2:quantum_ring` = 4 iron, 2 logic, 1 engineering, 1 energy cell, 1 dense smart cable.
  - Quantum Link Chamber `appliedenergistics2:quantum_link` = 4 quartz glass + 4 fluix pearls.
- **Spatial IO:**
  - Port `appliedenergistics2:spatial_io_port` = IO port + engineering processor + 2 fluix cables + 3 glass + 2 iron.
  - Pylon `appliedenergistics2:spatial_pylon` = 4 quartz glass, 2 fluix cables, 2 fluix dust, 1 fluix.
  - Components `material:32` (2³: 4 fluix pearls + 4 glowstone + 1 engineering), `material:33` (16³: 4×2³), `material:34` (128³: 4×16³). Each step also needs 4 glowstone + 1 engineering.
  - Cells `appliedenergistics2:spatial_storage_cell_2_cubed/_16_cubed/_128_cubed`.

## 3. Hard and expensive items (true endgame)
1. **Singularity** `material:47`: 256,000 items voided per singularity, plus a condenser with a large component. Automate a cobble or trash stream (Thermal Igneous Extruder, quarry junk) into the condenser via an export bus or interface.
2. **Quantum Link Card** `material:59` (UEL): 2 singularities (512,000 items) + 1 advanced card (1 diamond each, since the recipe makes 2).
3. **QNB pair:**
   - 16 rings = 32 logic + 16 engineering processors (16 diamonds), 16 energy cells (64 certus, 64 fluix dust), 16 dense smart cables (64 fluix cables), 64 iron.
   - 2 chambers = 8 fluix pearls (8 ender pearls).
   - 1 singularity + 1 ender dust for the QES pair.
4. **64k item cell:**
   - 27 logic + 13 calc processors (13 Pure Certus, 27 gold, 40 silicon).
   - 108 certus, ~190 redstone, 16 glowstone, 15 quartz glass, 3 iron.
   - The **64k fluid cell** is the same with ~160 lapis.
5. **128³ spatial cell:**
   - 64 fluix pearls (64 ender pearls, 256 fluix, 256 fluix dust), 21 engineering processors (21 diamonds), 84 glowstone.
   - Plus pylons along the region edges (~3×128, unverified) and very large AE power for each transfer.
6. **Big crafting CPU** (e.g. 4×64k storage + 16 co-processors): 4 × (27 logic + 13 calc) + 16 engineering + 20 crafting units.
7. **ME Controller (each)**: 4 non-renewable sky stone + 4 grown Pure Fluix + 1 engineering processor.
8. **Wireless terminals**: each needs a Dense Energy Cell (8 energy cells = 32 certus + 32 fluix dust + 1 calc).
9. **Processors in bulk**: 1 printed silicon + 1 redstone + gold (logic), diamond (engineering) or Pure Certus (calc). Mass calc processors need automated seed growth (Growth Chambers) feeding Advanced Inscribers.

## 4. Cross-mod hooks
- **IC2 Classic Macerator** (pack script `IC2C Tweaker Recipe Fixes.zs`):
  - certus crystal `material:0` → certus dust `material:2`
  - `minecraft:quartz` → nether quartz dust `material:3`
  - `minecraft:quartz_ore` → 2× `material:3`
  - fluix `material:7` → fluix dust `material:8`
  - The same script also adds Thermal aluminium ore → 2 aluminium dust.
  - **Make the IC2C Macerator the canonical "quartz dust" step** (explicitly scripted by the pack). The AE2 Grindstone is the hand-cranked early alternative. Thermal Pulverizer and EnderIO SAG quartz recipes are possible duplicates (unverified; check JEI).
- **Silicon:** the AE2 furnace route uses quartz dust. Any `ore:itemSilicon` from Galacticraft or EnderIO also works in the press (unverified that they are ore-dicted).
- **Power:** the Energy Acceptor takes RF/FE from Extreme Reactors, Thermal or EnderIO. IC2C EU into the acceptor or the EU P2P `part:465` is unverified, so use Energy Converters as the canonical EU↔FE bridge.
- **P2P as the pack's universal transport:**
  - FE `part:469` for reactor or turbine power.
  - Fluid `part:463` for Railcraft or BuildCraft oil and fuel.
  - Item `part:462` and Redstone `part:461` for remote control.
- **Ender pearls** feed fluix pearls (wireless, QNB, spatial). Ender dust `material:46` is ore-dicted `dustEnder`/`dustEnderPearl`, so AE2 recipes accept other mods' ender dust. Whether that also works for the explosion recipe is unverified.
- **Diamonds** (engineering processors, advanced cards), **gold** (logic), **glowstone/lapis** (cells, patterns) and the **Matter Condenser** (universal trash sink) tie AE2 to every mining and ore-processing chapter.
- AE2 outputs: interfaces and storage buses drive Thermal, EnderIO, IC2C and BuildCraft machines; this is the autocrafting backbone of the endgame factory.

## 5. Quest ideas
- **Detect quests that don't punish the existing 31-controller network.** Use **advancement** tasks, which auto-complete for players who already have them. Verified ids:
  - `appliedenergistics2:main/root`, `charged_quartz`, `fluix`, `compass`, `presses`, `charger`, `growth_accelerator`
  - `controller`, `storage_cell`, `crafting_terminal`, `pattern_terminal`, `interface`, `crafting_cpu`
  - `p2p`, `qnb`, `spatial_ioport`, `spatial_explorer`, `ioport`, `storage_bus`, `network_tool`, `portable_cell`, `facade`, `cable_glass`
  - `network1`/`network2`/`network3`: reach 8 / 128 / 2048 channels (custom triggers).
- Otherwise use non-consuming item tasks or checkmarks. FTB Quests 1.12 runs on the pack's FTBLib.
- Never ask players to *submit* controllers or drives they have placed.

Format: Title | type | requirement | chapter | reward.

1. Rocks From the Sky | obtain | 16 `appliedenergistics2:sky_stone_block` | AE-1 | 1 Meteorite Compass
2. Meteorite Hunter | advancement | `main/compass` | AE-1 | 8 certus
3. Unknown Technology | advancement + obtain-no-consume | `main/presses` + 1 each of `material:13`, `:14`, `:15`, `:19` | AE-1 | 4 iron blocks
4. Certus Prospector | submit | 64 `material:0` | AE-1 | XP
5. Macerated Quartz | submit | 64 `material:2` + 64 `material:3` (IC2C macerator) | AE-1 | IC2 overclocker
6. Fluix Alchemy | submit | 32 `material:7` | AE-1 | 1 Inscriber
7. Pure Thoughts | obtain | 4 `material:10` + 4 `material:12` | AE-2 | 2 growth accelerators
8. Accelerator Is an Understatement | craft | 6 `appliedenergistics2:quartz_growth_accelerator` (enough for a Growth Chamber) | AE-2 | fluix block
9. The Three Processors | submit | 16 each of `material:22`, `:23`, `:24` | AE-2 | ME Drive
10. Networking Switchboard | advancement | `main/controller` (or a no-consume obtain of 1 `appliedenergistics2:controller`) | AE-3 | 16 dense smart cables
11. Better Than Chests | advancement | `main/storage_cell` | AE-3 | 4 housings `material:39`
12. Dense Lines | submit | 64 `part:76` | AE-3 | 4 `part:460`
13. Network Engineer / Admin | advancement | `main/network2` (128 ch), then `main/network3` (2048 ch; the 31-controller network probably auto-completes it) | AE-3 | XP
14. Crafting Maestro | advancement + submit | `main/pattern_terminal` + 32 `material:52` | AE-4 | 4 Pattern Expansion `material:58`
15. Assembly Line | obtain | 8 `appliedenergistics2:molecular_assembler` + 8 `appliedenergistics2:interface` | AE-4 | crafting monitor
16. A Real Brain | obtain | 4 `appliedenergistics2:crafting_storage_16k` + 8 `appliedenergistics2:crafting_accelerator` | AE-4 | 64k component
17. Encoder Bench | craft | `ae2stuff:encoder` | AE-4 | 16 blank patterns
18. Seed Factory | craft | 2 `ae2stuff:grower` | AE-4 | 64 certus seeds
19. Point to Point | advancement | `main/p2p` | AE-5 | 4 more P2P
20. FE Highway | checkmark | ≥100k RF/t through FE P2P `part:469` (not detectable) | AE-5 | dense energy cell
21. Cut the Cord | craft | `appliedenergistics2:wireless_crafting_terminal` + `appliedenergistics2:wireless_access_point` | AE-5 | 4 boosters `material:42`
22. Wires Optional | craft | 2 `ae2stuff:wireless` + `ae2stuff:wireless_kit` | AE-5 | `ae2stuff:visualiser`
23. Fluid Vault | obtain | 1 `appliedenergistics2:fluid_storage_cell_64k` | AE-5 | XP
24. Singularity | obtain | 1 `material:47` | AE-6 | Matter Condenser + 64k component
25. Quantum Tunneling | advancement + obtain | `main/qnb` + 16 `appliedenergistics2:quantum_ring` + 2 `material:48` | AE-6 | chunk loader
26. **EXTREME: Event Horizon** | submit | 16 `material:47`, which is 4,096,000 items condensed (≈18 h at 64 items/s). | AE-END | title reward
    - Chain: trash generators (Igneous Extruders, quarry junk) → import bus → export bus into several condensers fitted with 64k components → interface pulls the singularities.
27. **EXTREME: Data Centre** | submit | 16 `appliedenergistics2:storage_cell_64k` | AE-END
    - Totals: 432 logic + 208 calc processors, 1,728 certus, ~3,000 redstone, 256 glowstone.
    - Chain: Growth Chambers making Pure Certus → Advanced Inscribers (prints) → processors → autocrafted 1k→4k→16k→64k components.
28. **EXTREME: Quantum Keys** | submit | 4 `material:59` Quantum Link Cards | AE-END
    - Totals: 8 singularities (2,048,000 items) + 4 advanced cards.
    - Chain: condenser farm → inscriber pattern.
29. **EXTREME: Processor Foundry** | submit | 1,024 each of `material:22`, `:23`, `:24` | AE-END
    - Totals: 1,024 gold, 1,024 diamonds, 1,024 Pure Certus, 3,072 silicon, 3,072 redstone.
    - Chain: an autocrafted chain of ≥8 `ae2stuff:inscriber`.
30. **EXTREME: Spatial Ark** | advancement + submit | `main/spatial_explorer` + 1 `appliedenergistics2:spatial_storage_cell_128_cubed` (64 fluix pearls, 21 engineering processors) | AE-END

## 6. Suggested CraftTweaker gate recipes
Changing a recipe never breaks placed blocks; it only raises the cost of new copies.
1. **ME Controller**: replace the centre engineering processor's neighbours, or 1 Pure Fluix, with a Thermal Machine Frame (`thermalexpansion:frame`, unverified; take the id from the Thermal report).
   - Why: the network tier comes after Thermal machines.
   - Risk: the owner already has 31 controllers; only expansion costs more.
2. **Quantum Ring**: add a Galacticraft space-tier plate (id from the Galacticraft report) in place of 2 iron.
   - Why: the QNB becomes post-Moon tech.
   - Risk: existing bridges keep working.
3. **64k Storage Component** (`material:38`): add an IC2C Energy Crystal or EnderIO vibrant part (ids from those reports) in the centre slot instead of quartz glass.
   - Why: top storage gates on another mod's endgame.
   - Risk: existing cells are unaffected; autocraft patterns for 64k parts need re-encoding.
4. **Molecular Assembler**: require an EnderIO or Thermal machine chassis in place of the crafting table.
   - Why: autocrafting comes after "real" machines.
   - Risk: low.
5. Leave the **Singularity** and **Quantum Link Card** unchanged; they are already ideal bulk sinks.

## 7. Pitfalls
- **Sky stone is non-renewable.** Meteorites only spawn in new chunks, so on the 2021 world players must explore fresh terrain. Keep sky-stone submit quests small (≤64).
- **Pure crystals need growth.**
  - In-world seeds are item entities that need loaded chunks; in multiplayer, keep farms in always-loaded chunks.
  - Prefer the AE2 Stuff Growth Chamber. It draws up to 100 AE/t while working (100 AE per 1-tick cycle).
- **Not detectable by quest mods:** channel use (except the 8/128/2048 advancements), controller multiblock validity, P2P throughput, spatial region size. Use checkmarks for these.
- **QNB** needs both ends chunk-loaded and the pack has no AE2 chunk loader. Use a Railcraft World Anchor or similar (unverified).
- **Identity Annihilation Plane** `part:301` has no recipe. GTEU P2P `part:470` is useless (no GregTech).
- **Pack scripts:** the only AE2-related changes are the IC2C macerator recipes. There are no AE2 bans or dupe fixes.
- The **Magnet Card** on many wireless terminals may add item-pickup load on a small server (unverified).
- **AE2 Stuff** recipes and power live in BDLib cfg files inside the jar. A pack-level `config/ae2stuff/*.cfg` could override them; check the server's config folder.

## Open checks (remaining)
- The condenser capacity rule (bytes × 8, meaning 64k is needed for a singularity) and the number of QES made per explosion.
- Which device accepts the Quantum Link Card (registered for 1 item, max 1).
- IC2C EU acceptance by the Energy Acceptor and the EU P2P.
- RF:AE ratio and energy-cell capacities.
- Whether the AE2 Stuff Growth Chamber also charges certus or makes fluix.
- Thermal and EnderIO duplicate quartz-dust recipes.
- Exact ids for the gate parts from other mods' reports.
