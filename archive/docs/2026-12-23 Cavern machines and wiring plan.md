# Cavern machines and wiring plan

Dec 23, 2026 · Cougar  Harlowe

## Summary

Every room in cavern design version 7 gets a job, and all of them hang off one service spine that drops from the ME controller and power bank under the base down through floors 2 to 5. The 25 placed library buildings need about 154 ME channels (about 200 with the design’s own halls), not the 110 the library planned for 16, so the ME side uses P2P tunnels down the spine: about 11 tunnels, each giving a floor or quarter its own 32 channels. Power needs a new plant in the cavern, because today all reactor power reaches the base through one duct link of about 9,000 RF/t.

Hidden turtle lanes reach every room and every section of the existing base. One main computer gives the orders, and each machine room has its own small computer and a colour-coded control cabinet, so any machine is one wire away from being switched.

Every line is traced block by block: about 17,300 blocks, and no two lines share one. See them in the [3D wiring model](https://claude.ai/artifact/4wE94BCpk4UpUMFGu5Lwa7), with a switch for each system and floor. The same layers exist as Project Bench plans, 37 coloured ones to look at and 35 with real blocks. None are loaded.

This is a plan only. Nothing here asks for building in the world, and the design (look, layout, doorways) stays with the thread [Design cavern floor layouts and biospheres](https://claude.ai/code/project/chan_01LqPwXvstcGtdzYRz5ue6kA?thread=cmsg_01LqPwXvstcGtdzYRz5ue6kAFKaNztxjjVLPE98RpNgZWj). Power numbers are estimates from typical machine draw, marked as such.

Five rules hold everywhere:

1. Four separate networks: power, ME, fluids and signals never share a pipe or cable.
2. Lines run hidden under the walking surface or under the deck, never across a garden or path.
3. ME carries items between buildings; inside a building, local ducts or conduits take over after the ME endpoint.
4. Bulk fluids travel by ender tank or short local pipes, never a cavern-wide pipe.
5. Reactor and generator controls never depend on ME; ME only gives stock advice.

## Backbone: one spine, a trunk per floor, a spur per room

The backbone is a 3 by 3 service spine from the base down to floor 5, a switch box where it meets each floor, a trunk that branches out along each floor’s paths, and one spur from the trunk to each room’s nearest doorway. The cavern is centred on 221, 271. Floors are stacked plates: floor 1 at y53 (radius 37), floor 2 y44 (68), floor 3 y35 (99), floor 4 y26 (130), floor 5 y17 (190), with the sky walk at y35 floating over floor 5’s outer ring.

**Spine.** Upper half: x 240 to 242, z 318 to 320, from y61 down to y34, just east of the turtle shaft landing and about 10 blocks from the ME controllers (x 229 to 235, y 61 to 67, z 313 to 319). Placed blocks sit at y62 and up over its head, so the lines enter it from the side. At y34 it steps under the floor 3 deck to z 337 to 339 and east to x 249, then drops at x 247 to 249, z 337 to 339 down to y17, landing in Longbow’s inner court between two doorways. The step keeps it clear of Violet Ray’s west wall and Longbow’s roof. Its three columns are: power (cryo-stabilized fluxduct), ME (one dense cable carrying only P2P tunnels), and one spare for a later fluid or signal line. The design thread confirmed this route; it goes into the next design version.

**Switch boxes.** Where the spine passes a floor it gets a small locked room: the P2P outputs for that floor, a power tap with an energy cell as a breaker (redstone off cuts the whole floor), and a label board. On floor 2 the spine passes the Diamond hall at 248, 314, which makes a good switch room.

**Trunks and spurs.** Each floor’s trunk follows its main paths. It is a tree, not a closed ring, because no path runs a full circle except round the stair. A spur leaves the trunk at the path that leads to a room and ends at the room’s handoff point, a service wall just inside the doorway. Inside the room the library’s own layout takes over.

**Hiding the lines.** Floors 1 to 4 and the sky walk are one block thick with open air below, and path centres are glass. So lines hang under the deck below a marble path edge, never under the glass centre: power under one edge, ME under the other, hidden in marble facades or covers. Floor 5 sits on rock, so its lines go one block under the marble edges, in the rock. Nothing crosses a garden bed, pond or tree root zone; supertree shafts carry only garden water and lamp power. Each machine room gets its line at a service wall inside the ring-side doorway: 41 rooms have a wall there already, the other 13 get a free-standing 3 by 3 marble wall (list in the design folder, services/service-walls.csv).

| Floor | Height | Switch box | Main path radius (approx.) | Rooms on it |
| --- | --- | --- | --- | --- |
| Base | y61 to 67 | Spine head beside the ME controllers | none | controller, power bank |
| Floor 1 | y53 | Spur leaves the spine at y52, north at x 240 to z 304, west to x 237 (17 blocks, clear) | 25 | Meridian |
| Floor 2 | y44 | Diamond hall, 248, 314 | 55 | Heat Harrier, arboretum room, Diamond hall |
| Floor 3 | y35 | Spine at 241, 319 | 80 | Stack Array, Prism Lab, Split Refinery, Trident Works |
| Floor 4 | y26 | Spine at 248, 338, at the foot of the step | 105 | Trillium, Violet Ray, Calyx, Horizon, Seed Vault, Fuller, Lotus, Ammonite |
| Floor 5 | y17 | Spine foot in Longbow’s inner court, 248, 338; Diamond hall 250, 297 as switch room | 90 inner, 150 outer | 10 library rooms, 4 landmarks, 13 own halls |
| Sky walk | y35 | Floor 3 rim bridges, under the walkway marble edges at y34 (wireless as backup) | 140 | Nautilus, Event Horizon, Fold Gate, Signal Crown, Night Ferry, Aurora |

## Power

The cavern needs its own power plant: a fully running cavern draws an estimated 15,000 to 25,000 RF/t, with bursts near 35,000, while today’s base can pass about 9,000 RF/t through its single reactor link. The supply figures below are from the Dec 18 to 19 trace; the server has been off since Dec 23, so they are unchecked since then.

**Supply today (last read Dec 19).**

- Extreme Reactors reactor, controller 218, 69, 284: feeds 5 resonant cells and the west machines only. Its line is not joined to the ME side: the fluxducts at 219, 220 and 224, y68, z289 were still air in the Dec 23 review.
- ME side: 10 XU2 lava generators that run dry because they share lava with the refinery, plus cell 226, 70, 336 whose east face is set to input, so it never feeds ME.
- 10 IC2 geothermals into MFSUs: EU only. The one EU to FE bridge stands at the rubber farm (265 to 267, 61, 273), away from the geothermals.
- About 444 million RF of cells in all; ME runs on two small cells.

**Cavern demand (estimates).** Ore and alloy halls (Heat Harrier, Violet Ray) about 1,000 RF/t each. Farms (Trillium, Horizon, Calyx) 1,000 to 1,500 each. Alchemistry and Deep Mob Learning 1,500 to 2,000 each. AE2 across about 200 channels 400 to 800. The four Modular Machinery megastructures 1,000 to 2,000 each while running, the Extended Crafting combination crafts 25 million RF per Star Fragment, and the Star Forge about 1 billion RF in one job.

**Plant, in stages.**

1. Fix the base first: join the reactor line (the three ducts above) and set the east face of cell 226, 70, 336 to output. Both are already waiting on Cougar.
2. Spine power column and floor breakers. The first rooms run from the base reactor, up to the 9,000 RF/t link.
3. Dynamo Reef (floor 5, north-east) becomes the cavern’s fuel power house: Thermal compression dynamos on refinery fuel from Split Refinery by ender tank, and XU2 culinary generators burning surplus food from Sunken Orchard and Horizon. It feeds the floor 5 trunk directly.
4. A reactor and turbine for bulk power. The Cooling tower garden (floor 5 east, 378, 258) is the natural home for an Extreme Reactors turbine; 660,000 mB of yellorium is already stored. Needs the design thread to say whether the tower can hold it under its garden.
5. Event Horizon (sky walk north, 256, 132) holds the Draconic Evolution energy core as the cavern battery, sized for the Star Forge’s billion RF, and later a Draconic reactor as the endgame plant.

**Cables.** Only the spine needs cryo-stabilized fluxducts, which Thermal treats as superconductors: 75 of them, and the quest Gelid Grid already asks for 256. Everything else, and the spine until the cryotheum farm runs, uses resonant fluxducts (25,000 RF/t each), because the busiest floor carries about 14,000 RF/t (estimate). EU stays inside Ion Keel: one Energy Converters RF-to-EU pair at its service wall, and the geothermals’ MFSUs can feed the base through an EU-to-RF pair.

**Painting line (before any building).** Cougar chose cobble painted as polished basalt for the basalt not yet made: 126,689 painted cells in the version 7 plans, at 6,000 RF each, about 760 million RF in all. Eight Ender IO painters with octadic capacitors draw about 1,200 RF/t and finish in about 9 hours (2 s per block each); the basalt template is not used up. Cobble comes from the black hole unit at 216, 64, 336 (about 4.7 million on Dec 23) and the painters sit by Cougar’s painter at 291, 64, 301. That line runs on base power, so the reactor link fix comes first; 1,200 RF/t fits well inside the 9,000 RF/t link. The output goes to ME, which must hold only basalt-painted cobble, because ME orders ignore the paint.

## ME network

The cavern needs about 200 channels, which 11 P2P tunnels down the spine can carry while using only 11 channels at the controller. The library’s figure of 110 counted 16 buildings at their old spots; version 7 places 25 library buildings, which by the library’s own per-building budgets need 154, plus about 46 for the design’s own halls, the megastructures and the switch rooms.

**How it is wired.**

1. A free controller face gets one dense cable to the spine head. On it sit 12 ME P2P inputs (11 used, 1 spare), each on its own frequency.
2. The spine’s ME column is one dense cable that only carries those tunnels. AE2 Extended Life needs the tunnel’s carrier cable to have a channel and the output on a dense face, and tunnels can’t be nested.
3. At each switch box a P2P output feeds a dense cable arc of 32 channels along the floor trunk, each in its own cable colour so two arcs can’t join by accident (T1 orange, T2 magenta, T3 light blue, T4 yellow, T5 lime, T6 pink, T7 cyan, T8 purple, T9 blue, T10 green, T11 red, spine white). The arcs are open at one end and never join another arc, so there are no loops.
4. Each room takes one smart cable spur of up to 8 channels off its arc. Every library building is budgeted at 8 or fewer, so one spur per room is enough.
5. No second controller anywhere in the cavern. Meridian stays a remote desk on the main grid, as the library asks.

| Tunnel | Floor or part | Rooms | Channels |
| --- | --- | --- | --: |
| T1 | Floor 1 | Meridian 5 | 5 |
| T2 | Floor 2 | Heat Harrier 8, arboretum room 6, Diamond hall switch room 2 | 16 |
| T3 | Floor 3 | Stack Array 7, Prism Lab 8, Split Refinery 4, Trident Works 6 | 25 |
| T4 | Floor 4 west | Trillium 6, Horizon 7, Seed Vault 3, Ammonite 2, Sawtooth hall 3 | 21 |
| T5 | Floor 4 east | Violet Ray 8, Calyx 7, Fuller sphere (Star Forge) 4, Lotus hall (Bio-Reactor) 4 | 23 |
| T6 | Floor 5 north-east | Sunken Orchard 6, Dynamo Reef 6, Peregrine 6, Cooling tower 3 | 21 |
| T7 | Floor 5 south-east | Atlas Loom 7, Longbow 7, Glasshouse mill 3 | 17 |
| T8 | Floor 5 south-west | Echo Vault 7, Tessera 7, Ion Keel 7 | 21 |
| T9 | Floor 5 north-west | Crucible 6, Parallax 7, Shaft hall (Hyperalloy Foundry) 4, Gas holder 2 | 19 |
| T10 | Sky walk west | Nautilus 7, Aurora 7, Fold Gate 5 | 19 |
| T11 | Sky walk east | Event Horizon 3, Signal Crown 5, Night Ferry 5 | 13 |
|  |  | Total | 200 |

Every tunnel keeps at least 7 channels free for machine plots and later rooms. The sky walk rooms float, so their arcs run under the walkways; if that run is ugly, an AE2 Stuff Wireless Connector pair per room can replace the spur (check its range in game first).

**Check before building.** Nobody has counted the channels already used on the controllers (the turtle dock alone uses 21, plus about 60 interfaces and 24 assemblers). A read-only count of a save copy on the PC would settle whether a free face exists or one has to be cleared.

## Fluids and items

Fluids move between rooms by ender tank, one colour code per fluid, and inside rooms by short Ender IO or Thermal pipes; items move between rooms only by ME. No BuildCraft pipes in new work: on the Dec 7 measurement they cost about 1.1 microseconds each per tick against 0.44 for Thermal ducts, and they carry the fluid-stops bug.

**Ender tank register.** Each code is one shared 50,000 mB tank that any number of rooms can fill or draw from (500 mB/t out per touching block).

| Fluid | From | To | Note |
| --- | --- | --- | --- |
| Lava (cavern) | Nether pumps | Crucible smeltery | Pumps give only about 20 to 22 mB/t each, so no lava-fired power in the cavern |
| Fuel | Split Refinery, base refinery | Dynamo Reef | Keeps the generators off the refinery’s own lava |
| Latex | Trillium, arboretum rubber farm | Ion Keel | IC2 rubber |
| Gelid cryotheum | Heat Harrier (Magma Crucible) | Gas holder, Shaft hall, cryo duct filling | Gates the cryo-stabilized ducts |
| Stabilised coolant | Gas holder (Cryogenic Mixer) | Fuller sphere (Star Forge) | 16,000 mB per Star Core |
| Chemistry gases | Gas holder tank farm | Prism Lab | About 18 ContentTweaker gases, one code each as needed |
| Oxygen | Aurora | Night Ferry travel kits | Galacticraft only |

**Proposed colour codes:** fuel yellow, yellow, black. Crude oil black, black, brown. Latex white, white, green. Cryotheum light blue, cyan, light blue. Coolant blue, cyan, white. Lava orange, red, orange. Oxygen white, light blue, white. Gases purple, pink and one colour per gas. The base already has three ender tanks (224,64,350; 284,63,336; 284,71,312), so check their colours first.

Water is never shipped: each room that needs it gets its own Aqueous Accumulator or a pump on a two-block pool. Garden water runs up the supertree shafts from local pools.

**Items.**

- Between rooms: ME only, through each room’s spur.
- Inside rooms: Ender IO item conduits first (the cheapest per tick in the Dec 7 measurement), Thermal itemducts where a room’s style needs visible ducts.
- Bulk overflow: Stack Array’s YABBA barrels behind four storage buses; the two Silo rows on floor 5 as cobble and ore silos.
- Remote outposts: Fold Gate is the EnderStorage hub, one colour set per outpost, never importing and exporting on the same linked chest.
- Turtles: Longbow is a second 20-bay dock; the existing dock under the base stays untouched.
- Rail: Peregrine and Parallax can share a floor 5 freight loop, but carts stall in unloaded chunks, so treat it as a show line, not a supply line.

## Room by room

Each room below has one job, its main machines, an estimated power draw, its ME channels and its fluids. Library rooms follow the library’s four zones (A to D) and ME parts; the design’s own halls get jobs that fit their look. Gardens, flower domes, pavilions and the amphitheatre stay machine-free apart from lamp power. Every room also gets a control cabinet and a turtle hatch; the channels for each are under Redstone controls.

### Floor 1 and floor 2

| Room (centre) | Job | Main machines | Power, RF/t (est.) | ME | Fluids |
| --- | --- | --- | --: | --: | --- |
| Meridian (198, 266) | Remote ME desk | Terminal; 2 storage buses on maintenance lockers; import bus on the return box; level emitter driving a ProjectRed stock lamp | 50 | 5 | none |
| Arboretum room on floor 2 (271, 276), glass floor | Use still open. Wired as a workshop that also collects the rubber farm’s output | Power tap, interface wall, crafting bench | 0 to 1,000 | 6 | latex out |
| Heat Harrier (182, 272) | Thermal ore doubling and cryotheum | 4 pulverizers, 4 induction smelters (cinnabar), 4 redstone furnaces, Magma Crucible and Fluid Transposer; dust and secondary returns kept apart | 1,000 | 8 | cryotheum out |
| Diamond hall (248, 314) | Spine switch room | P2P outputs, floor breaker cell, label board | 0 | 2 | none |

### Floor 3

| Room (centre) | Job | Main machines | Power, RF/t (est.) | ME | Fluids |
| --- | --- | --- | --: | --: | --- |
| Stack Array (174, 306) | Bulk storage | YABBA stone, metal and wood banks, each joined by a barrel connector behind one storage bus; iron chest overflow; exception box on an import bus | 50 | 7 | none |
| Prism Lab (272, 300) | Alchemistry | 4 dissolvers, 4 combiners, fusion and fission chambers; two element buffers on storage buses | 1,500 | 8 | gases in |
| Split Refinery (170, 214) | Fuel finishing | BuildCraft heat exchangers and distillers on crude from the base pumps; RF-to-MJ converter | 400 | 4 | crude in, fuel out |
| Trident Works (274, 216) | AE2 parts works | 4 AE2 Stuff advanced inscribers, 2 crystal growth chambers, charger | 600 | 6 | local water |
| Lattice tower (146, 243) | Signal relay | Ender modem and Wireless Redstone repeater | 10 | 0 | none |

### Floor 4

| Room (centre) | Job | Main machines | Power, RF/t (est.) | ME | Fluids |
| --- | --- | --- | --: | --: | --- |
| Trillium (160, 206) | Tree farm and latex | Industrial Foregoing plant sower and gatherer, 4 tree fluid extractors, sorted harvest buffer | 1,200 | 6 | latex out |
| Horizon (162, 324) | Crop farm | Two crop courts of sowers and gatherers, seed sorter, packing chest | 1,200 | 7 | local water |
| Seed Vault (196, 176) | Seed and sapling store | Storage-bus chests | 0 | 3 | none |
| Sawtooth hall (179, 274) | Overflow ore line | Phytogenic insolators and spare Thermal machines | 500 | 3 | none |
| Ammonite greenhouse (108, 258) | Greenhouse, kept for a later crop line | none yet | 0 | 2 | local water |
| Violet Ray (284, 322) | Ender IO grinding and alloys | 4 SAG mills, 4 alloy smelters, grinding ball export, capacitor bank | 1,000 | 8 | none |
| Calyx (284, 206) | Botania and HarvestCraft | Mana pools and spreaders, petal apothecary, garden beds | 100 | 7 | local water |
| Fuller sphere (333, 259) | Star Forge megastructure (about 7 by 7 by 7) | Modular Machinery controller, item, fluid and energy hatches | 1 billion per job | 4 | coolant in |
| Lotus hall (225, 385) | Bio-Reactor megastructure | Livingrock, livingwood and mana glass casing; hatches | 1,000 | 4 | local water |

### Floor 5

| Room (centre) | Job | Main machines | Power, RF/t (est.) | ME | Fluids |
| --- | --- | --- | --: | --: | --- |
| Dynamo Reef (282, 208) | Fuel power house | Compression dynamos on refinery fuel, XU2 culinary generators on surplus food | makes 4,000 to 8,000 | 6 | fuel in |
| Cooling tower garden (378, 258) | Reactor and turbine, if it fits under the garden | Extreme Reactors reactor and turbine | makes 10,000 to 20,000 | 3 | closed steam loop |
| Sunken Orchard (330, 160) | Fruit orchard | Gatherer, sapling bank, seed selection, produce cooler | 600 | 6 | local water |
| Peregrine (312, 294) | Rail yard | Unloader, loader, route desk | 200 | 6 | none |
| Glasshouse mill (384, 299) | Wood and paper mill | Thermal sawmills on logs from Trillium | 300 | 3 | none |
| Atlas Loom (334, 370) | Big crafting | Star Bench 9 by 9, combination crafting core and pedestals, Avaritia neutron collector and compressor | 5,000 during jobs | 7 | none |
| Longbow (254, 350) | Second turtle dock | 20 bays, kit buffer, fuel export, unload sorter | 100 | 7 | none |
| Diamond hall (250, 297) | Floor 5 switch room | P2P outputs, breaker cells | 0 | 0 | none |
| Diamond hall (209, 296) | Floor 5 power substation | Resonant cell bank for the inner ring | 0 | 0 | none |
| Tessera (188, 346) | Packaged crafting | PackagedAuto packager, package crafter, unpackager, rework box | 800 | 7 | none |
| Echo Vault (156, 416) | Deep Mob Learning | Simulation chambers, loot fabricators, polymer feed | 2,000 | 7 | none |
| Ion Keel (116, 306) | IC2 Classic processing | Macerators, electric furnaces, compressors, extractors; one RF-to-EU converter and transformers | 1,200 | 7 | latex in |
| Gas holder (59, 259) | Chemistry tanks and Cryogenic Mixer megastructure | Tank farm, Modular Machinery hatches | 1,000 | 2 | gases and coolant out |
| Shaft hall (59, 302) | Hyperalloy Foundry megastructure | Dark steel, hardened glass and IC2 casing; hatches | 2,000 | 4 | cryotheum in |
| Crucible (114, 158) | Tinkers’ smeltery | Smeltery, alloy tanks, casting tables and basins | 0 (lava) | 6 | lava in |
| Parallax (160, 218) | Rail freight and tank carts | Tank cart siding, unloading annex, dispatch | 200 | 7 | fuel by cart |
| Silo rows (184, 123 and 378, 224) | Cobble and ore silos | YABBA or black hole units | 0 | 0 | none |
| Other halls (Wave, Sawtooth, Glass block, Stacked modules, Green-roof) | Spare covered floor for later machine lines | Power tap only | 0 | 0 | none |
| Lattice tower (205, 435) | Signal relay | Ender modem and Wireless Redstone repeater | 10 | 0 | none |

### Sky walk

| Room (centre) | Job | Main machines | Power, RF/t (est.) | ME | Fluids |
| --- | --- | --- | --: | --: | --- |
| Nautilus (110, 344) | AE2 crafting annex | Pattern library, molecular assembler bank, 2 drives | 600 | 7 | none |
| Aurora (84, 211) | Galacticraft and Botania pods | Oxygen collectors and compressors, leaf harvest, food garden | 400 | 7 | oxygen out |
| Fold Gate (162, 402) | EnderStorage hub | Colour-coded chests, quarantine, packing bench | 0 | 5 | none |
| Event Horizon (256, 132) | Cavern battery, later the endgame plant | Draconic energy core and pylons, later a Draconic reactor | stores | 3 | none |
| Signal Crown (344, 337) | Control and frequency register | Wireless Redstone desk, ProjectRed lamp returns, dashboard monitors | 50 | 5 | none |
| Night Ferry (226, 408) | Travel hub | Dimensional Doors arrivals, Twilight Forest return lockers, travel kits | 0 | 5 | oxygen in |

## Turtle tunnels and hatches

One hidden turtle shaft and a set of lanes reach all 55 cavern stops (54 rooms plus the arboretum workshop) and every machine section of the existing base. The routes were traced block by block against the Dec 23 world save and the version 7 plans, and the longest trip from the top of the shaft is 406 blocks, about 2 minutes 45 seconds.

*Image: Map of the turtle shaft, lanes and hatches in the existing base, floors 1 to 5 and the sky walk*

The star is the shaft. Hatch numbers match the tables here and under Redstone controls.

**Shaft.** The turtles share the 3 by 3 service spine, so one marble casing hides everything. In the upper piece they go down at x 240, z 319 and up at x 240, z 318, straight out of the hallway trench at y59. At the spine’s step they pass under the service lines at y33. In the lower piece they go down at x 247, z 339 and up at x 247, z 338. Nearly all of it is open air already; only two rock blocks at y58 and the floor decks need opening.

**Room for the service lines.** The lines cross the trench at y61 and drop at x 241, z 319, x 241, z 320 and x 242, z 320. Below y57 they shift into the row z 320, x 240 to 242. In the lower piece they use x 249, z 337 to 339.

**Existing base.** The hallways already have empty trenches under their glass centres, y59 to y61, at x 224, x 240, x 284 and z 336. Turtles go out at y59 and come back at y60, and a solid cover block at y61 hides them from the glass at y62. Linking the trenches to the machine sections and the turtle dock takes about 75 blocks of digging.

**Cavern lanes.**

| Where | Lane height | How it stays hidden | Work |
| --- | --- | --- | --- |
| Floors 1 to 4 | One block under the deck: y52, y43, y34, y25 | Boxed in as marble ceiling beams, or out of sight above the library roofs. Lanes dip one block lower under paths, where the power and ME beams sit | 14 blocks of rock on floor 2. About 8,200 casing blocks with the sky walk, which can come later because turtles can fly the open route from day one |
| Floor 5 | y15, in the rock | Buried, nothing to build | About 2,650 blocks dug by turtles, before the garden ponds are filled |
| Sky walk | y34, or y33 under the walkways | A marble box under the walkway | Casing only, plus one glass block left out of Aurora’s dish at 86, 33, 250 |
| Arboretum | y43 | Under the solid strip along the room’s west wall, not under the glass floor | Two wall blocks left out at 267 and 268, 59, 294 for the base lane |

Main runs are two lanes wide, one each way, so turtles never meet head-on. Spurs to a single room are one wide and take one turtle at a time. All lanes go round the torches standing in the cavern today.

Thirty-four lane blocks that sat in a power, ME, fluid or control line have been moved. That leaves out three more glass blocks above lanes: 161,33,230; 190,24,315; 200,24,314.

**Three kinds of hatch, none with a door.** Turtles can’t pass doors or trapdoors, so the machines themselves are the lids.

1. **Computer hatch, one per room.** The deck block under the room’s control computer is left out and the computer covers the hole. A turtle below can restart that computer if it hangs.
2. **Machine hatch, wherever you want a reading.** Leave out the deck block under a machine. The turtle rises into the hole, touches the machine’s underside and reads its screen with its lens. On floors 1 to 4 any machine can have one, because the decks are one block thick with open air below. On floor 5 the turtle digs a short crawl from the lane first.
3. **Walk-in hatch, only where a turtle must handle items.** An open hole behind the service wall or behind a machine, out of sight from the doorway.

Rooms without a computer keep their deck block, and the lane simply ends below it until you want it opened.

**Hatches in the existing base.**

| No. | Section | Machine above the hatch | x, y, z | Floor blocks you lift first |
| --- | --- | --- | --- | --- |
| B1 | Refinery | BuildCraft engine row | 262, 63, 310 | 1 |
| B2 | Refinery | Compactors | 281, 63, 297 | 0 |
| B3 | Refinery | Alloy smelters | 287, 63, 297 | 0 |
| B4 | Refinery | Storage cells | 289, 64, 303 | 0 |
| B5 | Refinery | Black hole tank | 274, 63, 316 | 1 |
| B6 | Rubber farm | Crop sower | 268, 62, 281 | 0 |
| B7 | Rubber farm | Magma crucible | 279, 63, 295 | 0 |
| B8 | Rubber farm | EU to FE bridge | 266, 61, 273 | 0 |
| B9 | Extreme Reactor | Casing near the computer port | 218, 66, 287 | 0 |
| B10 | AE2 room | Controllers | 235, 61, 319 | 0 |
| B11 | AE2 room | Drives | 237, 61, 324 | 0 |
| B12 | AE2 room | Interfaces | 233, 62, 312 | 0 |
| B13 | AE2 room | Black hole controller | 216, 64, 336 | 1 |
| B14 | IC2 room | MFSU, north | 252, 64, 331 | 0 |
| B15 | IC2 room | MFSU, south | 252, 64, 341 | 0 |
| B16 | IC2 room | Mass fabricator | 247, 64, 313 | 1 |
| B17 | Ore line | Floor hatch beside the ore sieves | 207, 63, 298 | 2 |
| B18 | Turtle dock | Link to the dock’s open pocket | 234, 60, 316 | 0 |

Turtles never dig placed blocks, so you lift the marked floor blocks by hand. The lanes keep out of the rock under the pond and the IC2 reactor.

**What the turtles do.** Four turtles can visit every hatch in about 25 minutes: one for floors 1 to 3 and the base, one each for floor 4, floor 5 and the sky walk. They read screens, take pictures, clear jams and restart stuck computers. They are not the live alarm, because a reading is only as fresh as the last visit; live values come from the room computers below.

**Before the first patrol:** Turtle Lens 0.6.0, which holds the route reservations that stop jams, has been on the server since December 23. Test one lane with two turtles first.

## Computers: one main, one small one per machine room

One main computer can run every control in the base, and more computers don’t make anything faster. The plan still gives each machine room its own small computer, because the benefit is safety: a room keeps protecting its machines when the main computer stops, its cable is cut or the chunks between them unload.

|  | One computer for everything | One main plus room computers |
| --- | --- | --- |
| Speed | Same: all computers on the server share one thread and 10 ms per tick | Same |
| If the main computer stops | Every room loses its rules at once | Rooms carry on with their own rules |
| If a cable is cut or a chunk unloads | Everything past the break drops off | Only that room drops off |
| Signals | Needs Plethora redstone integrators wired to every room | 16 coloured signals on one side of each room computer |
| Wiring | Networking cable through the whole cavern | None between rooms; each has an ender modem |
| Keeping it up to date | One program | One shared program; the main computer sends updates to all |

**The set:** 38 computers.

- **1 main computer** in the existing base by the ME controllers, close to the turtle dock. It holds the screens, the stock rules, alarms, turtle patrols and the on/off orders. The bench computer at 253, 70, 322 is separate and keeps its current job.
- **36 room computers**, 5 for the sections of the existing base and 31 in the cavern. All run the same program with a short settings file per room.
- **1 remote desk** in Signal Crown that shows the same screens and can give the same orders. A pocket computer with an ender modem can do that from anywhere.

**Three rules keep this safe.** The room computer decides anything that protects a machine, and the main computer only asks. A computer that switches off drops all its signals, so machines are set to run *with* a signal and stop when it is lost. The program also clears its outputs and restarts if it hits an error, because a crashed program on a running computer would leave them on.

The base programs we already wrote (named outputs, rules with a gap so they don’t flicker, alarms, a 60 minute hold after you switch something by hand) cover the main computer. The room program is a cut-down version of them and is not written yet.

## Redstone controls for every building

The best way is one standard control cabinet per building, with the same colour meaning the same thing everywhere. Each machine group hangs on one coloured wire, so hooking up a new machine is one wire and one line in a settings file.

*Image: Side view of a control cabinet: room computer over its hatch, bundled cable, coloured wires to two machine groups, and turtles in the lane below*

**Full cabinet (36 machine rooms).** It stands at the service wall inside the doorway:

- The room computer sits over the computer hatch, with an ender modem on top.
- A ProjectRed bundled cable on its back carries 16 colours to the machines.
- An energy cell on the room’s power line is the main breaker. It only passes power while its colour is on.
- A small monitor lists the channels with On, Off and Auto. A switch you make by hand holds for 60 minutes before the rules take over again.

**Small cabinet (23 rooms with no machine line).** A Wireless Redstone receiver drives the lamps and the room’s power cell, switched from the main computer. No room computer.

**Colour code, the same in every room**

| Colour | Meaning |
| --- | --- |
| White | Room power: the breaker cell passes power while this is on |
| Black | Emergency stop button, read by the computer, which then drops every other colour |
| Red | Alarm lamp and siren |
| Lime | All-good lamp |
| Orange, magenta, light blue, yellow, pink, grey, cyan, purple, blue, brown, green, light grey | Machine groups 1 to 12, in that order |

**Hooking up a machine**

1. Place the machine and set its redstone button to run *with* a signal (see the next table).
2. Run ProjectRed insulated wire in the group’s colour from the machine to the bundled cable. One wire can touch several machines and switches them together.
3. Name the colour in the room’s settings file, for example orange = pulverizers, and add a rule if it should switch itself.
4. Test with On and Off at the cabinet, then switch the computer off. The machine must stop.
5. For a manual fallback, put a lever on the coloured wire. The lever runs that group even with the computer off.

**What each kind of machine needs**

| Machines | Setting | Checked |
| --- | --- | --- |
| Thermal Expansion machines, dynamos, energy cells | Redstone control: high signal. Works at every tier | In the mod’s code |
| Ender IO machines | Active with signal | In the mod’s code |
| Industrial Foregoing machines | Redstone on | In the mod’s code |
| BuildCraft engines | Nothing to set, they only run with a signal | In the mod’s code |
| Modular Machinery controllers | Reversed: a strong signal pauses them. Put a redstone torch directly under the controller, and let the coloured wire switch the torch off to run it | In the mod’s code |
| AE2 | A redstone card in import and export buses, or a toggle bus that cuts a whole branch | In the mod’s code |
| Extreme Reactors, Draconic flux gates and cores | No redstone needed: the room computer talks to them through a modem | In the mod’s code |
| IC2 Classic, Alchemistry, Deep Mob Learning, XU2, Extended Crafting, Avaritia, PackagedAuto, AE2 Stuff, Galacticraft, Botania, Tinkers’ | Look for a redstone button in game. If there is none, give the group its own energy cell and switch its power instead | Not yet |

### Existing base

| Hatch | Section | Groups 1 to 12, in colour order | Switches itself |
| --- | --- | --- | --- |
| B1 to B5 | Refinery | Crude pumps, BuildCraft engines, lava generators, geothermals, alloy smelters, compactors | Engines stop when the fuel tanks pass 95%, start again under 85% |
| B6 to B8 | Rubber farm | Sowers and gatherers, tree fluid extractors, latex units, pulverizers, crucibles, EU to FE bridge | Extractors stop when latex passes 90% |
| B9 | Extreme Reactor | Output breaker, coolant pump; rods and on/off go through the computer port at 213, 69, 280 | On under 50% stored power, off over 90%, off at once if the casing gets too hot |
| B10 to B13, B17 | AE2 and ore line | Washers, fermenters, sieves, inscribers, crystal accelerators | Ore line runs only while raw ore is in stock |
| B14 to B16 | IC2 room | Mass fabricator, macerators, recycler, other EU machines | Mass fabricator only over 80% in the MFSUs |

### Cavern machine rooms

| Hatch (x, y, z) | Room | Groups 1 to 12, in colour order | Switches itself |
| --- | --- | --- | --- |
| 2 (254, 53, 284) | Arboretum workshop | Plot A, plot B, plot C, plot D | By hand only |
| 3 (170, 44, 245) | Heat Harrier | Pulverizers, induction smelters, furnaces, magma crucible, fluid transposer | Runs while ore is in stock; crucible stops at 90% cryotheum |
| 4 (252, 44, 314) | Diamond hall, floor 2 switch room | Breakers for floor 1, floor 2, floor 3, floor 4, sky walk | Drops the sky walk, then floors 4 and 3, when stored power falls under 20% |
| 6 (281, 35, 300) | Prism Lab | Dissolvers, combiners, fission, fusion | Fusion only over 70% stored power |
| 7 (160, 35, 226) | Split Refinery | Crude inlet, RF to MJ converter, fuel outlet | Converter stops when the fuel ender tank passes 95%, starts under 85% |
| 8 (271, 35, 197) | Trident Works | Inscribers, growth chambers, charger | Runs while processors are under their stock target |
| 10 (328, 26, 264) | Fuller sphere, Star Forge | Forge controller (reversed), energy hatch cell, item feed | By hand only; stops if the battery runs low |
| 12 (235, 26, 377) | Lotus hall, Bio-Reactor | Reactor controller (reversed), energy hatch cell, fluid feed | Runs while its input tank is over 20% |
| 13 (158, 26, 178) | Trillium | Sower, gatherer, tree fluid extractors | Stops at the log target or 90% latex |
| 14 (320, 26, 209) | Calyx | Mana spreaders, functional flowers | By hand |
| 15 (196, 26, 318) | Horizon | Crop court A, crop court B, seed sorter | Each court stops at its crop target |
| 16 (261, 26, 296) | Violet Ray | SAG mills, alloy smelters, grinding ball export, capacitor bank | Runs while ore or alloy orders are waiting |
| 18 (176, 26, 285) | Sawtooth hall | Insolators, spare Thermal line | Runs only when Heat Harrier is full |
| 24 (371, 17, 251) | Cooling tower | Output breaker, coolant pump, steam valve; reactor and turbine through their computer ports | On under 50% stored power, off over 90%, off at once on overheat |
| 25 (72, 17, 254) | Gas holder, Cryogenic Mixer | Mixer controller (reversed), energy hatch cell, tank pumps | Stops at 90% of the product tank |
| 26 (352, 17, 344) | Atlas Loom | Combination core cell, neutron collectors, compressor, Star Bench feed | Big crafts by hand; collectors stop under 30% stored power |
| 27 (100, 17, 183) | Crucible | Casting faucets, alloy drain, lava feed | By hand; lava feed stops at 90% |
| 28 (343, 17, 180) | Sunken Orchard | Gatherer, produce cooler | Stops at the fruit target |
| 29 (153, 17, 404) | Echo Vault | Simulation chambers, loot fabricators, polymer feed | Chambers only over 50% stored power |
| 30 (142, 17, 236) | Parallax | Tank siding pump, unloading annex, dispatch signals | Pump stops when the siding tank is full |
| 31 (304, 17, 226) | Dynamo Reef | Dynamo bank A, dynamo bank B, culinary generators, fuel valve | Bank A on under 50% stored power, bank B under 30%, all off over 90% |
| 32 (84, 17, 309) | Ion Keel | Macerators, electric furnaces, compressors, extractors, RF to EU converter | Converter runs only while work is waiting |
| 33 (295, 17, 317) | Peregrine | Loader, unloader, dispatch signals | By hand |
| 34 (244, 17, 333) | Longbow | Fuel export, unload sorter, bay lamps | Fuel export stops at the charcoal reserve |
| 35 (202, 17, 315) | Tessera | Packager, package crafter, unpackager | Runs while packaged orders are waiting |
| 36 (71, 17, 299) | Shaft hall, Hyperalloy Foundry | Foundry controller (reversed), energy hatch cell, fluid feed | By hand |
| 41 (372, 17, 296) | Glasshouse mill | Sawmills, pulp line | Stops at the plank target |
| 46 (199, 17, 306) | Diamond hall, floor 5 substation | Cell bank in, cell bank out | Stops charging when the base battery is under 30% |
| 49 (260, 17, 310) | Diamond hall, floor 5 switch room | Breakers for the north, east, south and west quarters | Drops west, then south, under 20% stored power |
| 50 (264, 35, 156) | Event Horizon | Pylon input gate, output gate, later the reactor gates, all through flux gates | Charges only when every room has power; reactor gates close on a heat alarm |
| 52 (84, 35, 249) | Aurora | Oxygen collectors, compressors, leaf harvest | Stops at 90% oxygen |

The percentages are starting points to tune in play.

### Rooms with a small cabinet

Each gets one Wireless Redstone frequency equal to its hatch number, so there is nothing to look up. Turn one into a full cabinet when it gets a machine line.

| Floor | Rooms (hatch and frequency) |
| --- | --- |
| 1 | Meridian (1) |
| 3 | Stack Array (5), Lattice tower (9) |
| 4 | Ammonite greenhouse (11), Seed Vault (17), Flower domes (19, 21), Low geodesic greenhouses (20, 22) |
| 5 | Flower dome (23), Silo rows (37, 44), Lattice tower (38), Stacked modules (39, 45), Green-roof hall (40), Wave halls (42, 48), Glass block (43), Sawtooth hall (47) |
| Sky walk | Nautilus (51, also cuts its assembler bank with a toggle bus), Night Ferry (54), Fold Gate (55) |

Signal Crown (53) is the remote desk. Machine rooms also get a backup frequency, 100 plus the hatch number, that cuts the breaker from Signal Crown even if the room computer hangs.

## Ways to build in controls

Nine methods fit this pack, and the cabinets above mix the first five. Use the simplest one that does the job; a lever is a fine control.

| Method | How it works | Best for | Limits |
| --- | --- | --- | --- |
| Levers and buttons | A switch on the coloured wire | Manual fallback, emergency stop | You have to be there |
| Room computer and bundled cable | The program switches 16 colours from one side | Every machine room; rules, alarms, delays | Needs a short program and settings file |
| AE2 level emitter | Gives a signal when an item or fluid is over or under a number | Keep 1,000 plates in stock, then stop | Only sees what is in ME; uses a channel |
| Wireless Redstone | A transmitter and receiver share one of 5,000 frequencies, with no range limit inside a dimension | Small cabinets, backup breaker cuts | One signal per frequency, no numbers |
| Power breaker | An energy cell or Draconic flux gate stops the power itself | Machines with no redstone button, whole rooms or floors | Stops everything behind it, sometimes mid-job |
| Plethora redstone integrator | A block on a wired network that the main computer switches directly | Machines in the base near the main computer | Goes dead if a cable chunk unloads |
| Energy Control panels and range triggers | A trigger block gives a signal when stored energy passes a set level; thermal monitor and howler alarm for IC2 reactors | Reactor and battery rooms, as a second guard with no program | Mainly IC2 and energy blocks |
| ProjectRed logic gates | Timers, counters and latches in wire | Small fixed sequences, such as casting pulses | Hard to change later |
| Turtle at a hatch | Presses buttons on a machine’s screen or gives it redstone from below | Rare jobs, restarts, machines nobody wired | Only when a turtle is there |

**Order to build them:**

1. Main computer in the base, reading only, with screens and alarms.
2. One trial cabinet at the refinery, since it already has the engines and tanks. Run it for a few days.
3. The other four base sections.
4. Each cavern room gets its cabinet when its machines go in, breaker first and rules last.

## Chunk loading and lag

The cavern covers about 24 by 24 chunks (x 36 to 407, z 86 to 457), so machines run only where a player or a chunk loader keeps chunks loaded, and an ME cable that crosses an unloaded chunk cuts off everything beyond it. P2P tunnels don’t avoid this, because their carrier cable still runs through those chunks.

- Plan for the cavern to run while you are in it. Standing near the spine loads most of floors 1 to 4 if the server’s view distance is about 10 chunks; the outer floor 5 and sky walk rooms (about 150 blocks out) need you nearby. The view distance in server.properties is not checked yet.
- Right now about 70 temporary admin worldspikes at y150 keep almost the whole cavern loaded, so rooms would run while you’re away. They raised the tick from 8.5 to 12.1 ms, and the points below apply once you remove them.
- The four Railcraft worldspikes already sit near the spine (280, 64, 306; 280, 67, 288; 240, 68, 288; 224, 62, 336), but the AE2 core chunk (14, 19) was not loaded with nobody online in the Dec 9 test.
- If some rooms must run while you’re away, pick a short list (likely Dynamo Reef and one farm) and give each, plus every chunk its cables pass, a worldspike; an AE2 quantum network bridge can jump the gap but needs both ends loaded.
- Lag: the server used about 11 of its 50 ms per tick at your base in November. Build a floor at a time and take a spark profile after each; Ender IO conduits, no new BuildCraft pipes, one barrel connector per storage bus, and megastructures left idle between jobs keep the cost down.

## Build order and open items

Build power and the spine first, then the rooms that feed others, and the megastructures last. Every stage needs Cougar’s go-ahead in the thread before anything is placed.

1. Read-only checks on a save copy: controller channels in use and a free face, server view distance.
2. Base fixes: the three reactor ducts at y68, z289 and the output face on cell 226, 70, 336.
3. Painting line: eight Ender IO painters at 291, 64, 301 paint 126,689 cobble as polished basalt, about 9 hours and 760 million RF.
4. Spine, switch boxes, and the floor 2 and 3 arcs.
5. Turtle shaft, base trench links and the floor 5 lanes (before the garden ponds are filled), then the main computer and a trial cabinet at the refinery.
6. Power house: Split Refinery and Dynamo Reef with the fuel ender tank.
7. Ore and alloy halls: Heat Harrier, Violet Ray, Ion Keel, Trident Works.
8. Farms and food: Trillium, Horizon, Calyx, Sunken Orchard, Seed Vault.
9. Crafting: Nautilus, Tessera, Atlas Loom, Stack Array.
10. Chemistry and mobs: Prism Lab, Gas holder tanks, Echo Vault, Crucible.
11. Bulk power: Cooling tower reactor and turbine, then the Event Horizon energy core.
12. Megastructures: Shaft hall, Lotus hall, Gas holder mixer, then the Star Forge in the Fuller sphere.

**Settled with the design thread (Dec 23).** The spine route, under-deck runs below marble edges, service walls for all 54 rooms, the floor 1 spur and the sky walk runs are agreed, and go into the next design version. The three Diamond halls work as switch rooms with their outer walls and glass kept. Two things depend on Cougar:

- Cooling tower: dry rock at x 366 to 390, z 246 to 270, y7 to y15 can hold a reactor and turbine under the garden, but it is new digging.
- Fuller sphere: today it is at most 6 high inside; the design thread can open its centre to 7 by 7 (x 330 to 336, z 256 to 262, from y27) with balconies round it once the Star Forge is chosen for it.

**Open for Cougar.**

- Which rooms, if any, should keep running while you’re away (each needs chunk loaders along its cables).
- Whether the megastructure homes suit you: Star Forge in the Fuller sphere, Bio-Reactor in the Lotus hall, Hyperalloy Foundry in the Shaft hall, Cryogenic Mixer in the Gas holder.
- Whether the Cooling tower may hold a reactor under its garden, or stays a garden only.
- Whether to keep the temporary worldspikes, which let the rooms run while you’re away, or remove them as planned.
- Whether the lanes under floors 1 to 4 and the sky walk get their casing (about 8,200 blocks of marble and basalt-painted cobble) or stay open at first.
