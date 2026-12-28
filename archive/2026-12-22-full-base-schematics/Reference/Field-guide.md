# Orbital Works | design register

32 architectural models, 5 revised deck surfaces, 128 equipment zones. Review edition.

The 16 on-pad models use the proposed world anchors below. They sit above the patterned surface. Their ground courses are part of the hull. The remaining 16 models use a neutral origin for inspection in a separate test area. Reposition these before use. The saved-world comparison found obstructions. No model is cleared for automatic printing, mining or placement. All air in the files is marked as ignored. No existing block is authorized for removal.

## Floor references

Claude’s staircase-floor outlines define the five radii. The stair volume from staircase-stairs is reserved. The current deck-v8 basalt targets set the surface limits, including Y17 below the old Y18 clearance guide. Water buffers, the service shaft, planned lighting, utility buffers and non-target patches produce intentional holes. Dark omissions and purple stairs in the map have no replacement order. The floor plans include no machine, wire, track, fluid or excavation orders. A dashed network link is a proposed connection, not an instruction to tunnel.

## ME distribution

The save contains an existing ME controller cluster at X229–235, Y61–67, Z313–319. The channels already in use, available faces and power reserve are unverified. Start from tested spare capacity on that network. Keep the existing turtle route clear. Reserve an independent dense feed for each row below, with no return connections between branches. Use insulated or color-separated runs at crossings. Keep the vertical drop in a surveyed service chase, outside the stairs. No hole is specified through a floor.

Run the branch along the marked approach to the proposed handoff, then use normal smart cable inside the building. Use local ducts or conduits after the listed ME endpoints. The pack configuration enables channels with limits of 8 and 32. Budgets count the listed endpoints only. Devices added later, including directly connected third-party machines, need a separate count. Keep ME item routing independent from power, fluid and reactor protection.

| Feed | Building numbers | Channels | Free |
|---|---|---:|---:|
| Y53 A | 28 | 5 | 27 |
| Y44 A | 09 | 8 | 24 |
| Y35 A | 17, 19, 21 | 22 | 10 |
| Y26 A | 07, 26, 30, 10 | 28 | 4 |
| Y17 A | 27, 14, 16, 25 | 27 | 5 |
| Y17 B | 31, 02, 04 | 20 | 12 |

Proposed total for the 16 deck buildings is 110 channels. This excludes all unassigned designs. Install and verify one branch at a time with a smart cable and the terminal. Use a stock limit and a return bin before adding automated inputs.

## Deck schedule

| Floor | Survey copies | Pattern | Stair apron X/Z | Targets |
|---|---|---|---|---:|
| Y53 | orbit-y53 | Cyan rings | 218 / 282 | 2,674 |
| Y44 | orbit-y44 | Orange crosshatch | 218 / 281 | 11,666 |
| Y35 | orbit-y35 | Gold freight lanes | 218 / 281 | 25,202 |
| Y26 | orbit-y26-west, orbit-y26-east | Lime garden arcs | 229 / 285 | 43,704 |
| Y17 | orbit-y17-west, orbit-y17-east | Blue diamond grid | 230 / 281 | 59,715 |

## Reading the building sheets

Load one .pbs at a time in Project Bench in a test copy. The southwest and northeast directions are determined by the world axes, north is negative Z. Hull station coordinates are zone centers, not verified machine faces. Some need a doorway, equipment clearance or a change to a decorative block. The hull sketches use colored materials for tracks, tanks, power hardware, soil and water. An actual mod machine, live fluid, cable or power connection must be designed separately. The zone CSV includes both local markers and transformed world X/Z for the 16 assigned footprints. The routes CSV contains successive floor blocks, not movement commands.

## 01  Manta | Galacticraft

Unassigned · Floating. Inspect at a new anchor in a test world only.

Survey `ow-01-manta` · 8,362 model blocks · 6 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Inbound rocket crates | -26 / -12 | Open |
| B | Circuit fabricator | -10 / -6 | Open |
| C | NASA workbench | 7 / 5 | Open |
| D | Fuel and oxygen lockers | 26 / -12 | Open |

ME interface × 1, Import bus × 2, Export bus × 1, Storage bus × 1, Terminal × 1

Land cargo in a return chest. Interface the circuit fabricator through a recipe buffer. Export empty canisters to the east locker and collect filled stock separately.

**Commissioning check**  Keep the fuel line independent from item routing. Check one expedition kit before enabling restock.

## 02  Peregrine | Railcraft

Y17 B · local origin at X283 Y18 Z295 · 0° counterclockwise. The path ends at X283 Z269 after 113 steps. The proposed entry is X283 Z270. 92 of 3447 footprint columns contain a non-air block above the deck. 563 floor positions under the footprint are omitted.

Survey `ow-02-peregrine` · 8,865 model blocks · 6 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Inbound siding | -30 / -11 | 253 / 284 |
| B | Unloader buffer | -13 / -5 | 270 / 290 |
| C | Route desk | 10 / 5 | 293 / 300 |
| D | Outbound loader | 31 / 11 | 314 / 306 |

Import bus × 2, Export bus × 1, Storage bus × 1, Terminal × 1, Level emitter × 1

Import the unloading chest and rejects separately. Feed the dispatch chest through a filtered export bus. Use a storage bus for freight held locally.

**Commissioning check**  Keep the middle track open. Stop loading when the receiving chest fills and test with one cart.

## 03  Nautilus | Applied Energistics 2

Unassigned · Floating. Inspect at a new anchor in a test world only.

Survey `ow-03-nautilus` · 9,195 model blocks · 7 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Pattern library | 0 / -26 | Open |
| B | Assembler bank | -26 / 0 | Open |
| C | Drive vault | 0 / 0 | Open |
| D | Remote terminal | 26 / 0 | Open |

ME interface × 3, Terminal × 1, Level emitter × 1, ME drive × 2

Allow three interfaces, a terminal, a stock signal and two ME drives on one branch. Keep the drive wall and crafting area physically separate.

**Commissioning check**  Reserve one channel for expansion. Confirm the drives mount before loading cells. Additional CPUs need a new channel budget.

## 04  Longbow | CC: Tweaked + Plethora

Y17 B · local origin at X232 Y18 Z361 · 0° counterclockwise. The path ends at X218 Z325 after 64 steps. The proposed entry is X218 Z326. 31 of 2299 footprint columns contain a non-air block above the deck. 325 floor positions under the footprint are omitted.

Survey `ow-04-longbow` · 6,842 model blocks · 7 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Kit buffer | -14 / 17 | 218 / 378 |
| B | Ten west docks | -14 / -12 | 218 / 349 |
| C | Ten east docks | 14 / -12 | 246 / 349 |
| D | Unload sorter | 14 / 17 | 246 / 378 |

Import bus × 2, Export bus × 2, Storage bus × 1, Terminal × 1, Level emitter × 1

Two export buses stage fuel and building blocks into separate shared chests. Local pipes feed the twenty bays. Import returns and exceptions separately.

**Commissioning check**  Keep the existing dock untouched. Test one bay and an aborted return before enabling a second lane.

## 05  Eden Lantern | Botania

Unassigned · Floating. Inspect at a new anchor in a test world only.

Survey `ow-05-eden-lantern` · 16,495 model blocks · 4 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Petal stores | -12 / 0 | Open |
| B | Apothecary bench | 0 / -11 | Open |
| C | Mana pool court | 12 / 0 | Open |
| D | Flower returns | 0 / 12 | Open |

Import bus × 1, Export bus × 1, Storage bus × 1, Terminal × 1

Use a storage bus on the petal wall and export ingredients into a manual staging chest. Import only picked-up outputs.

**Commissioning check**  Leave the garden center clear for spreaders. Keep loose ingredients away from the collection area.

## 06  Sunken Orchard | Pamâ€™s HarvestCraft

Unassigned · Inset. Inspect at a new anchor in a test world only.

Survey `ow-06-sunken-orchard` · 12,351 model blocks · 6 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Sapling bank | -24 / 0 | Open |
| B | Fruit harvest | -8 / -6 | Open |
| C | Seed selection | 9 / -6 | Open |
| D | Produce cooler | 24 / 0 | Open |

Import bus × 2, Export bus × 1, Storage bus × 1, Terminal × 1, Level emitter × 1

Split fruit and seed returns. Keep planting stock in a storage-bus chest and export reserve saplings to the west counter.

**Commissioning check**  Use a local overflow bin for excess fruit. Inspect the deck below before recessing the tree beds.

## 07  Trillium | Industrial Foregoing

Y26 A · local origin at X163 Y27 Z210 · 0° counterclockwise. The path ends at X163 Z245 after 128 steps. The proposed entry is X163 Z244. 162 of 2204 footprint columns contain a non-air block above the deck. 211 floor positions under the footprint are omitted.

Survey `ow-07-trillium` · 6,218 model blocks · 6 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Plant sower | 0 / 19 | 163 / 229 |
| B | Plant gatherer | -16 / -9 | 147 / 201 |
| C | Sorted harvest | 0 / 0 | 163 / 210 |
| D | Tree fluid extractor | 16 / -9 | 179 / 201 |

Import bus × 2, Export bus × 2, Storage bus × 1, Terminal × 1

Export saplings and seed stock separately. Import logs and food from two buffers. Move latex locally to a tank, outside the item branch.

**Commissioning check**  Set working areas to their own courts first. Keep the middle walkway outside the harvest area.

## 08  Tidal Lens | Growthcraft + Animania

Unassigned · Inset. Inspect at a new anchor in a test world only.

Survey `ow-08-tidal-lens` · 12,619 model blocks · 5 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Vineyard | -25 / -4 | Open |
| B | Press and barrels | -14 / 6 | Open |
| C | Bottling counter | 0 / 0 | Open |
| D | Feed stores | 23 / 1 | Open |

Import bus × 1, Export bus × 2, Storage bus × 1, Terminal × 1

Export bottles and feed on different filters. Import sealed produce at the crossing and expose a local ingredients chest.

**Commissioning check**  Keep the fermentation fluids in the west wing and leave an animal gate clear on the east.

## 09  Heat Harrier | Thermal Expansion

Y44 A · local origin at X188 Y45 Z279 · 90° counterclockwise. The path ends at X210 Z279 after 10 steps. The proposed entry is X209 Z279. 78 of 2421 footprint columns contain a non-air block above the deck. 307 floor positions under the footprint are omitted.

Survey `ow-09-heat-harrier` · 8,966 model blocks · 8 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Ore buffer | -26 / -12 | 176 / 305 |
| B | Pulverizer row | -6 / -12 | 176 / 285 |
| C | Furnace row | 6 / 12 | 200 / 273 |
| D | Ingot and dust split | 26 / 12 | 200 / 253 |

ME interface × 2, Import bus × 2, Export bus × 1, Storage bus × 1, Terminal × 1, Level emitter × 1

Use a dedicated interface for each processing row. Route primary dust to furnaces or the dust return. Give secondary products their own import chest. Stock fuel or flux separately.

**Commissioning check**  Lock each recipe to one destination. Test a secondary drop and a full output chest before adding parallel machines.

## 10  Violet Ray | Ender IO

Y26 A · local origin at X280 Y27 Z316 · 0° counterclockwise. The path ends at X279 Z285 after 100 steps. The proposed entry is X280 Z285. 570 of 3602 footprint columns contain a non-air block above the deck. 490 floor positions under the footprint are omitted.

Survey `ow-10-violet-ray` · 9,406 model blocks · 8 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Grinding media | -26 / -12 | 254 / 304 |
| B | SAG mill bank | -8 / -4 | 272 / 312 |
| C | Alloy smelters | 8 / -4 | 288 / 312 |
| D | Alloy returns | 26 / -12 | 306 / 304 |

ME interface × 2, Import bus × 2, Export bus × 1, Storage bus × 1, Terminal × 1, Level emitter × 1

Use one interface per process and feed grinding media through a filtered export. Keep alloy inputs in one batch chest. Return grinding byproducts independently.

**Commissioning check**  Use different conduit channels for inputs and outputs. Prove a mixed-metal recipe before enabling another.

## 11  Stillwater | BuildCraft

Unassigned · Tall bay. Inspect at a new anchor in a test world only.

Survey `ow-11-stillwater` · 12,193 model blocks · 4 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Crude tanks | -22 / -17 | Open |
| B | Heat exchange | -10 / 0 | Open |
| C | Distiller bench | 12 / 0 | Open |
| D | Fuel dispatch | 22 / 17 | Open |

Import bus × 1, Export bus × 1, Storage bus × 1, Terminal × 1

Keep bulk oil in dedicated pipes. Use ME for a container filler, empty-container export, filled-container import and local spare parts.

**Commissioning check**  Label every tank by fluid and temperature. Confirm output capacity before starting a distillation cycle.

## 12  Crucible | Tinkersâ€™ Construct

Unassigned · Inset. Inspect at a new anchor in a test world only.

Survey `ow-12-crucible` · 8,026 model blocks · 6 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Ore staging | -20 / 0 | Open |
| B | Alloy selection | 0 / -20 | Open |
| C | Casting tables | 20 / 0 | Open |
| D | Smeltery pit | 0 / 0 | Open |

Import bus × 1, Export bus × 2, Storage bus × 1, Terminal × 1, Level emitter × 1

Export ore and cast supplies to different staging chests. Import cooled products. Use local handling for molten material and keep molds in a storage chest.

**Commissioning check**  Run one metal at a time until drainage and alloy recipes are verified. Do not dig through the deck without clearance.

## 13  Helios | Extreme Reactors

Unassigned · Tall bay. Inspect at a new anchor in a test world only.

Survey `ow-13-helios` · 7,590 model blocks · 5 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | West turbine | -26 / 0 | Open |
| B | Reactor fuel port | -8 / 0 | Open |
| C | Waste port | 8 / 0 | Open |
| D | East turbine | 26 / 0 | Open |

Import bus × 1, Export bus × 1, Storage bus × 1, Terminal × 1, Level emitter × 1

Feed a capped fuel chest. Import spent material from a separate buffer. Reserve a storage bus for spares and an emitter for low stock.

**Commissioning check**  Use independent reactor controls. The ME signal is inventory advice only. Size the steam loop and turbines separately.

## 14  Ion Keel | IC2 Classic

Y17 A · local origin at X110 Y18 Z245 · 0° counterclockwise. The path ends at X147 Z245 after 187 steps. The proposed entry is X146 Z245. 40 of 2763 footprint columns contain a non-air block above the deck. 349 floor positions under the footprint are omitted.

Survey `ow-14-ion-keel` · 9,124 model blocks · 7 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Macerators | -24 / -12 | 86 / 233 |
| B | Electric furnaces | -8 / 12 | 102 / 257 |
| C | Compressors | 8 / -12 | 118 / 233 |
| D | Transformer service | 24 / 12 | 134 / 257 |

ME interface × 3, Import bus × 2, Export bus × 1, Terminal × 1

Assign one interface per processing family. Import primary output and exceptions. Supply auxiliary materials through the remaining export bus.

**Commissioning check**  Keep EU wiring separate from ME and FE. Verify transformer direction and voltage for each machine.

## 15  Event Horizon | Draconic Evolution

Unassigned · Floating. Inspect at a new anchor in a test world only.

Survey `ow-15-event-horizon` · 11,133 model blocks · 3 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Core parts | 0 / -29 | Open |
| B | West service pod | -29 / 0 | Open |
| C | East service pod | 29 / 0 | Open |
| D | Control station | 0 / 29 | Open |

Import bus × 1, Storage bus × 1, Terminal × 1

Present a storage chest for tier kits. Import returned components at the service hatch. Keep energy transfer hardware independent of the item bus.

**Commissioning check**  Verify stabilizer spacing and the full core envelope for the selected tier before finalizing the ring.

## 16  Dynamo Reef | Extra Utilities 2

Y17 A · local origin at X321 Y18 Z226 · 0° counterclockwise. The path ends at X287 Z231 after 107 steps. The proposed entry is X288 Z231. 57 of 2937 footprint columns contain a non-air block above the deck. 413 floor positions under the footprint are omitted.

Survey `ow-16-dynamo-reef` · 8,985 model blocks · 6 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Fuel sorting | -24 / 0 | 297 / 226 |
| B | Generator bank A | 0 / -24 | 321 / 202 |
| C | Generator bank B | 24 / 0 | 345 / 226 |
| D | Maintenance | 0 / 24 | 321 / 250 |

Import bus × 1, Export bus × 2, Storage bus × 1, Terminal × 1, Level emitter × 1

Split fuel feeds by generator family and use a shared byproduct import. Reserve the service chest for parts. Monitor the local fuel threshold.

**Commissioning check**  Keep generator outputs on their own power line. Do not connect the two fuel loops together.

## 17  Switchyard | Railcraft + Thermal Dynamics

Y35 A · local origin at X223 Y36 Z213 · 0° counterclockwise. The path ends at X179 Z213 after 119 steps. The proposed entry is X179 Z213. 55 of 3751 footprint columns contain a non-air block above the deck. 565 floor positions under the footprint are omitted.

Survey `ow-17-switchyard` · 10,063 model blocks · 7 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Bulk arrival | -31 / -17 | 192 / 196 |
| B | Buffer and filter | -14 / -8 | 209 / 205 |
| C | Parcel sorting | 13 / 8 | 236 / 221 |
| D | Outbound freight | 31 / 17 | 254 / 230 |

Import bus × 2, Export bus × 2, Storage bus × 1, Terminal × 1, Level emitter × 1

Use separate import lanes for bulk and parcel traffic. Two export buses fill dispatch buffers. The local overflow rack stays visible through one storage bus.

**Commissioning check**  Filter itemducts before connecting loaders. Saturate one return lane and check the second still clears.

## 18  Fold Gate | EnderStorage

Unassigned · Floating. Inspect at a new anchor in a test world only.

Survey `ow-18-fold-gate` · 6,001 model blocks · 5 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Inbound colors | -31 / -10 | Open |
| B | Quarantine | -13 / 0 | Open |
| C | Packing bench | 13 / 0 | Open |
| D | Outbound colors | 31 / 10 | Open |

Import bus × 2, Export bus × 1, Storage bus × 1, Terminal × 1

Use distinct EnderStorage color sets. Import arrivals and cleared returns, expose quarantine through a storage bus and export supplies to the outgoing buffer.

**Commissioning check**  Test two chests with a single named item. Never import from and export to the same linked inventory.

## 19  Stack Array | YABBA + Iron Chests

Y35 A · local origin at X171 Y36 Z299 · 0° counterclockwise. The path ends at X198 Z323 after 68 steps. The proposed entry is X198 Z322. 71 of 3073 footprint columns contain a non-air block above the deck. 165 floor positions under the footprint are omitted.

Survey `ow-19-stack-array` · 12,148 model blocks · 7 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Stone barrel bank | -27 / 0 | 144 / 299 |
| B | Metal bank | -9 / 0 | 162 / 299 |
| C | Wood bank | 9 / 0 | 180 / 299 |
| D | Overflow chests | 27 / 0 | 198 / 299 |

Import bus × 1, Storage bus × 4, Terminal × 1, Level emitter × 1

Dedicate four storage buses to four actual inventory endpoints. Import the exception box. Favor bulk storage over drives for matched resources.

**Commissioning check**  A row of separate barrels needs aggregation or more buses. Check access to every inventory before assigning priorities.

## 20  Signal Crown | ProjectRed + WR-CBE

Unassigned · Floating. Inspect at a new anchor in a test world only.

Survey `ow-20-signal-crown` · 6,353 model blocks · 5 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Signal cable bench | 0 / 26 | Open |
| B | Logic assembly | -23 / -13 | Open |
| C | Frequency desk | 0 / 0 | Open |
| D | Lamp returns | 23 / -13 | Open |

ME interface × 1, Import bus × 1, Export bus × 1, Storage bus × 1, Terminal × 1

Route component kits to one interface buffer. Export wire stock, expose spare gates and import completed assemblies.

**Commissioning check**  Use a frequency register. Test a lamp first and keep remote outputs isolated from active machinery.

## 21  Prism Lab | Alchemistry

Y35 A · local origin at X264 Y36 Z288 · 0° counterclockwise. The path ends at X231 Z288 after 30 steps. The proposed entry is X232 Z288. 302 of 2749 footprint columns contain a non-air block above the deck. 331 floor positions under the footprint are omitted.

Survey `ow-21-prism-lab` · 6,960 model blocks · 8 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Dissolver feed | -24 / 0 | 240 / 288 |
| B | Element storage | -10 / -20 | 254 / 268 |
| C | Combiner bench | 12 / -20 | 276 / 268 |
| D | Product return | 24 / 0 | 288 / 288 |

ME interface × 2, Import bus × 2, Storage bus × 2, Terminal × 1, Level emitter × 1

Fit separate interfaces for decomposition and recombination. Expose two element buffers to storage buses and return surplus to the second import.

**Commissioning check**  Verify the recipe in pack JEI. Test a full element output before enabling automatic decomposition.

## 22  Echo Vault | Deep Mob Learning

Unassigned · Inset. Inspect at a new anchor in a test world only.

Survey `ow-22-echo-vault` · 10,124 model blocks · 7 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Polymer feed | -20 / 6 | Open |
| B | Simulation chambers | -12 / -17 | Open |
| C | Pristine matter sort | 12 / -17 | Open |
| D | Loot fabricators | 20 / 6 | Open |

Import bus × 2, Export bus × 2, Storage bus × 1, Terminal × 1, Level emitter × 1

Export polymer and model supplies separately. Send pristine matter through a local sorter. Import ordinary byproducts and selected loot separately.

**Commissioning check**  Keep models in their chambers during normal operation. Cap outputs before connecting bulk storage.

## 23  Atlas Loom | Extended Crafting + Avaritia

Unassigned · Tall bay. Inspect at a new anchor in a test world only.

Survey `ow-23-atlas-loom` · 10,218 model blocks · 7 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Ingredient staging | -19 / 19 | Open |
| B | Package queue | -19 / -19 | Open |
| C | Crafting floor | 0 / 0 | Open |
| D | Finished output | 19 / 19 | Open |

ME interface × 2, Import bus × 1, Export bus × 1, Storage bus × 1, Terminal × 1, Level emitter × 1

Separate ordinary inputs from packaged jobs with two interface buffers. Keep one storage-bus chest for manual exceptions and import completed items.

**Commissioning check**  Check the selected recipe size and table tier. Start with a single package and disable unattended retries.

## 24  Night Ferry | Dimensional Doors + Twilight Forest

Unassigned · Floating. Inspect at a new anchor in a test world only.

Survey `ow-24-night-ferry` · 7,464 model blocks · 5 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Door arrival | -23 / 0 | Open |
| B | Return lockers | -9 / 0 | Open |
| C | Travel kits | 9 / 0 | Open |
| D | Forest arrival | 23 / 0 | Open |

Import bus × 1, Export bus × 1, Storage bus × 2, Terminal × 1

Expose two isolated locker banks and export kit supplies to the central counter. Import only the designated dump chest.

**Commissioning check**  Keep both portal approaches free. Verify destinations manually and leave active portal blocks out of the schematic.

## 25  Glasswing | Galacticraft + EnderStorage

Y17 A · local origin at X155 Y18 Z369 · 0° counterclockwise. The path ends at X180 Z337 after 142 steps. The proposed entry is X180 Z338. 58 of 3870 footprint columns contain a non-air block above the deck. 725 floor positions under the footprint are omitted.

Survey `ow-25-glasswing` · 11,204 model blocks · 7 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Inbound color chest | -25 / -13 | 130 / 356 |
| B | Ore processing buffer | -25 / 12 | 130 / 381 |
| C | Mission control | 0 / 5 | 155 / 374 |
| D | Kit assembly | 25 / 12 | 180 / 381 |

ME interface × 1, Import bus × 2, Export bus × 1, Storage bus × 1, Terminal × 1, Level emitter × 1

Import remote cargo and sorted leftovers separately. Stage kits at an interface and export empty containers. The control desk reads the reserve locker.

**Commissioning check**  Check both EnderStorage colors against existing links. Keep launch infrastructure on the surface.

## 26  Calyx | Botania + HarvestCraft

Y26 A · local origin at X273 Y27 Z204 · 0° counterclockwise. The path ends at X235 Z204 after 147 steps. The proposed entry is X235 Z204. 560 of 2615 footprint columns contain a non-air block above the deck. 237 floor positions under the footprint are omitted.

Survey `ow-26-calyx` · 7,914 model blocks · 7 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Seed library | -22 / 1 | 251 / 205 |
| B | Plant nursery | -5 / -11 | 268 / 193 |
| C | Petal station | 6 / 8 | 279 / 212 |
| D | Harvest storage | 22 / 0 | 295 / 204 |

Import bus × 1, Export bus × 2, Storage bus × 2, Terminal × 1, Level emitter × 1

Expose seeds and petals through separate storage buses. Export supplies to each working bed and import finished produce.

**Commissioning check**  Protect the center walkway from collection devices. Reserve seed stock before harvesting.

## 27  Parallax | Railcraft + BuildCraft

Y17 A · local origin at X177 Y18 Z204 · 90° counterclockwise. The path ends at X197 Z204 after 136 steps. The proposed entry is X196 Z204. 50 of 4151 footprint columns contain a non-air block above the deck. 701 floor positions under the footprint are omitted.

Survey `ow-27-parallax` · 10,686 model blocks · 7 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Inbound track | -31 / -12 | 165 / 235 |
| B | Unloading annex | -11 / -24 | 153 / 215 |
| C | Tank cart siding | 12 / 12 | 189 / 192 |
| D | Dispatch room | 30 / 23 | 200 / 174 |

Import bus × 2, Export bus × 2, Storage bus × 1, Terminal × 1, Level emitter × 1

Use imports for solid cargo and filled canisters. Export dispatch stock and empty containers. Keep transfer tanks on local fluid pipes.

**Commissioning check**  Separate freight from passenger access. Test tank capacity and the stop signal with one cart.

## 28  Meridian | AE2 + ProjectRed

Y53 A · local origin at X204 Y54 Z278 · 90° counterclockwise. The path ends at X213 Z278 after 9 steps. The proposed entry is X212 Z278. 254 of 425 footprint columns contain a non-air block above the deck. 6 floor positions under the footprint are omitted.

Survey `ow-28-meridian` · 2,029 model blocks · 5 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | West service rack | -13 / 0 | 204 / 291 |
| B | ME terminal | -4 / 0 | 204 / 282 |
| C | Signal desk | 4 / 0 | 204 / 274 |
| D | East service rack | 13 / 0 | 204 / 265 |

Import bus × 1, Storage bus × 2, Terminal × 1, Level emitter × 1

Two storage buses expose maintenance lockers. One import clears the return box and one emitter operates a stock indicator. Reserve one terminal.

**Commissioning check**  This is a remote desk. Do not join a second controller or connect back into the existing trunk at two points.

## 29  Hammerhead | Modular Machinery

Unassigned · Tall bay. Inspect at a new anchor in a test world only.

Survey `ow-29-hammerhead` · 15,799 model blocks · 8 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Prototype cell | -31 / -14 | Open |
| B | Input hatches | -8 / -14 | Open |
| C | Output hatches | 8 / -14 | Open |
| D | Service depot | 0 / 25 | Open |

ME interface × 2, Import bus × 2, Export bus × 1, Storage bus × 1, Terminal × 1, Level emitter × 1

Use one interface per machine recipe group. Stage consumables by export and return products and failed jobs to separate chests.

**Commissioning check**  Validate every hatch and the multiblock orientation against the actual recipe before sealing the service wall.

## 30  Horizon | Industrial Foregoing

Y26 A · local origin at X165 Y27 Z330 · 0° counterclockwise. The path ends at X203 Z324 after 83 steps. The proposed entry is X202 Z324. 512 of 2809 footprint columns contain a non-air block above the deck. 239 floor positions under the footprint are omitted.

Survey `ow-30-horizon` · 8,515 model blocks · 7 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | West crop court | -20 / 6 | 145 / 336 |
| B | Seed sorter | 0 / -19 | 165 / 311 |
| C | East crop court | 20 / -6 | 185 / 324 |
| D | Packing room | 0 / 20 | 165 / 350 |

Import bus × 2, Export bus × 2, Storage bus × 1, Terminal × 1, Level emitter × 1

Supply each planter with a filtered export. Import food and excess seeds separately. Use one storage bus on the shared packing chest.

**Commissioning check**  Test harvest bounds on a single row. Keep the local seed buffer above the minimum before enabling overflow.

## 31  Tessera | PackagedAuto + Extended Crafting

Y17 B · local origin at X298 Y18 Z359 · 0° counterclockwise. The path ends at X280 Z327 after 152 steps. The proposed entry is X280 Z328. 37 of 2953 footprint columns contain a non-air block above the deck. 777 floor positions under the footprint are omitted.

Survey `ow-31-tessera` · 8,226 model blocks · 7 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Pattern archive | -18 / -18 | 280 / 341 |
| B | Packager | 18 / -18 | 316 / 341 |
| C | Package crafter | 18 / 18 | 316 / 377 |
| D | Returns and rework | -18 / 18 | 280 / 377 |

ME interface × 2, Import bus × 2, Storage bus × 1, Terminal × 1, Level emitter × 1

Provide separate interface buffers for simple and packaged jobs. Send completed items and rejects to different imports. Retain an accessible rework box.

**Commissioning check**  Test with one cheap recipe. Confirm any directly networked packaging devices have their own channels before expanding.

## 32  Aurora | Galacticraft + Botania

Unassigned · Floating. Inspect at a new anchor in a test world only.

Survey `ow-32-aurora` · 17,371 model blocks · 7 of 8 channels.

| Zone | Equipment | Local X/Z | Proposed world X/Z |
|---|---|---|---|
| A | Leaf harvest | -27 / -15 | Open |
| B | Docking terminal | 0 / 0 | Open |
| C | Oxygen supplies | 27 / -15 | Open |
| D | Food garden | 0 / 31 | Open |

Import bus × 2, Export bus × 2, Storage bus × 1, Terminal × 1, Level emitter × 1

Export saplings and empty canisters to separate buffers. Import food and harvested leaves. Keep oxygen transfer in local pipes, outside the ME item branch.

**Commissioning check**  Mock up one pod and verify oxygen equipment clearance and power. The glass shell is decorative until seal testing.

## Design references

The paired bays of [Lorenncz’s Spaceport](https://www.planetminecraft.com/project/spaceport-v10/) informed Glasswing. [Grimshaw’s Eden Project biomes](https://grimshaw.global/projects/culture-and-exhibition/the-eden-project-the-biomes/) informed the linked glass roofs of Calyx. [Liège-Guillemins station](https://dev.calatrava.com/projects/guillemins-tgv-railway-station-liege.html) informed the transverse arches over Parallax. All models were generated for this cavern.

Channel planning uses the [AE2 channel guide](https://appliedenergistics.org/ae2-site-archive/Channels/index.html) and the installed pack configuration. The separate processing return in Heat Harrier follows [Team CoFH’s 1.12 pulverizer documentation](https://teamcofh.com/docs/1.12/thermal-expansion/pulverizer/).