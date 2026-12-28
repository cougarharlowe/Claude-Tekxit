# Railcraft guide for your Tekxit world

Dec 13, 2026 · Cougar  Harlowe

## Overview

Your server runs **Railcraft 12.1.0-beta-8** (the community 1.12.2 line) plus **Railway Depot Worker 1.10.8**, a bug-fix companion that adds no blocks. Railcraft is the pack's steam-age layer. It gives you coke and creosote, steam boilers, steel, bulk tanks, rails, trains and chunk loaders. Its turbine and chunk loaders are already in your world: about 8 World Spikes keep your refinery and other areas loaded.

The numbers in this guide were read from the Railcraft 12.1 beta-8 source code, which matches your jar. Your pack's own Railcraft config file hasn't been read yet, so a setting that differs from the default would change them. Anything not checked against code is marked **(check in JEI)**.

| Level | What you unlock | Key blocks | Where you are |
| --- | --- | --- | --- |
| 0 Coke | Coke, charcoal, creosote with no power | Coke Oven (3x3x3) | Coke oven bricks are in the pack |
| 1 Steam | Boilers that turn fuel and water into steam | Solid or Fluid Firebox, Low or High Pressure Tanks | Start here for steam |
| 2 Steam power | Steam into RF, MJ or Charge | Steam Turbine, Steam Engines, Extreme Reactors turbine | An ER turbine should take Railcraft steam (untested) |
| 3 Steel | Steel, plates, bulk tanks | Blast Furnace, Rolling Machine, Steel Tanks | Steel tanks hold your refinery fluids |
| 4 Rail | Tracks, carts, loaders | Rails, Cargo and Tank Carts, Loaders | Open |
| 5 Trains | Locomotives, signals, routing | Steam and Electric Locomotives, Signal Boxes | Open |
| 6 Charge | Railcraft electricity, electric track | Charge wire, Batteries, Flux Transformer | Open |
| Extra | Chunk loading, tunnel boring, firestone | World Spike, Tunnel Bore, Firestone | 8 World Spikes running |

If you just want to burn your wood, read the next section first. The levels after it follow Railcraft's own order.

## Wood into fuel

The best use of your wood is **charcoal blocks**: they give turtles the most moves per item and run an Industrial Foregoing Petrified Fuel Generator at 800 RF/t. For the most RF per log, burn charcoal in a Railcraft boiler and send the steam to an Extreme Reactors turbine. Your ME holds 134,198 oak logs, 17,102 rubber logs and 51,340 oak saplings, and the farm adds about 1,000 logs an hour.

Everything below is measured in **burn time**, the ticks an item lasts in a vanilla furnace. Every solid-fuel machine in the pack starts from that number. A turtle gets one move per 20 ticks of burn time.

### What one log can become

| Route | Machine | One log becomes | Burn time | Turtle moves | Cost and speed |
| --- | --- | --- | --- | --- | --- |
| Burn it raw | none | 1 log | 300 | 15 | Wasteful |
| Craft planks | Crafting grid or AE2 autocraft | 4 planks | 1,200 | 60 | Instant, free |
| Saw planks | Thermal Sawmill | 6 planks + sawdust **(check in JEI)** | 1,800 | 90 | Uses RF |
| Smelt | Furnace or Thermal Redstone Furnace | 1 charcoal | 1,600 | 80 | About 720 logs an hour per Redstone Furnace, about 2,000 RF a log |
| Coke it | Railcraft Coke Oven | 1 charcoal + 250 mB creosote | 1,600 + creosote | 80 | No power, 90 s per log per oven |
| Pyrolyse it | Redstone Furnace + Pyrolytic Conversion augment | Charcoal + creosote **(check in JEI)** | 1,600 + creosote | 80 | Uses RF, faster than a coke oven |
| Pack it | Block of Charcoal (9 charcoal) | 1/9 block | 1,778 per log | 89 | 16,000 burn per block, 11% more than 9 loose charcoal |

Don't turn planks into sticks: 2 planks (600) become 4 sticks (400).

### Which generator gets the most out of it

| Generator | How it pays | RF from 1 charcoal | Notes |
| --- | --- | --- | --- |
| Railcraft boiler into an **Extreme Reactors turbine** | about 17 mB steam per burn tick, then 6 to 12 RF per mB | about 170,000 to 330,000 | Best on paper. Railcraft and ER share the same steam fluid, but this hasn't been tested in your world |
| **IF Petrified Fuel Generator** | RF = burn time x 75; every item lasts 1,500 ticks | 120,000 (charcoal block: 1,200,000 at 800 RF/t) | Simplest. A plank makes only 15 RF/t, so burn charcoal blocks |
| Railcraft boiler into a **Railcraft Steam Turbine** | 360 mB steam makes 900 RF | about 70,000 (big high pressure) to 89,000 (big low pressure) | Turbine tops out at 900 RF/t |
| Thermal Steam Dynamo | fixed table | 24,000 | Poor for wood |

The Petrified Fuel Generator numbers come from its code: it makes burn time / 20 RF each tick for 1,500 ticks. Keep its output drained, because a full generator can waste fuel.

### Creosote, the by-product

A coke oven gives 250 mB of creosote per log, so your 134,198 logs would make about 33,500 buckets. Uses, best first:

- **Ender IO Combustion Generator:** the jar lists creosote at 20 RF/t for 6,000 ticks, about 120,000 RF a bucket. It needs coolant. Read from the jar, not tested.
- **Railcraft Fluid Firebox:** 4,800 burn ticks a bucket (3 charcoal's worth). In this beta a fluid firebox heats up 20 times slower than a solid one, so it is a poor main boiler.
- **Thermal Compression Dynamo:** 40,000 RF a bucket. Weak.
- **Building:** a log plus a bucket of creosote crafts Creosote Wood. Wooden rail ties need a bottle of creosote and 3 wood slabs.

### Saplings and rubber logs

- **Saplings into biofuel.** The Industrial Foregoing Bioreactor takes any sapling and makes 80 mB of biofuel per item when it only holds saplings. Add 8 other bioreactor items (seeds, crops) and every item makes up to 160 mB. The Biofuel Generator makes 160 RF/t and gets about 1,120 RF per mB (from its code). So one sapling is worth about 90,000 RF alone, close to a whole log as charcoal. Your 51,340 saplings could make about 4.6 billion RF.
- **Rubber logs** work in a coke oven, but keep them for rubber (IC2 Classic extractor, IF Tree Fluid Extractor). Oak is plentiful; rubber isn't.

### What your wood is worth

- **Income:** 1,000 logs an hour as charcoal blocks in Petrified Fuel Generators is about 1,850 RF/t, around the clock. That needs 2 Redstone Furnaces for charcoal and 3 generators.
- **Stockpile:** 134,198 logs is about 18 billion RF the same way, or about 134 hours at 1,850 RF/t on top of the income.
- **Turtles:** a turtle holds 20,000 fuel. That is 25 charcoal blocks, 250 charcoal or 1,333 planks. Changing the turtle fuel program is handled in the turtle fleet thread.

## Level 0: Coke ovens, coke and creosote

A coke oven needs no power and no fuel: you put coal or wood in and get coke or charcoal plus creosote out. It is slow, so serious output needs a row of ovens.

- **Coke Oven Brick:** 4 sand in the corners, 4 bricks on the sides, a clay ball in the middle makes 2. A red version uses red sand. One oven is a hollow 3x3x3 cube of 26 bricks.
- **Tank:** 64,000 mB of creosote per oven. When it is full the oven stops, so pull creosote out with a fluid pipe or empty it into buckets.
- **Automation:** hoppers, item ducts or an ME export bus can feed it and pull products out.

| Input | Output | Creosote | Time |
| --- | --- | --- | --- |
| Coal (not charcoal) | 1 Coal Coke | 500 mB | 90 s |
| Block of Coal | 1 Block of Coal Coke | 4,500 mB | 13.5 min |
| Any log, including rubber | 1 Charcoal | 250 mB | 90 s |

**Why coke matters:** Coal Coke burns 3,200 ticks, twice as long as coal, so it is 160 turtle moves. A Block of Coal Coke burns 32,000 ticks, 1,600 moves. Coke is also the best Blast Furnace fuel. Charcoal cannot be coked.

**How many ovens for your wood?** One oven does 40 logs an hour. Your 1,000 logs an hour would need 25 ovens, while 2 Thermal Redstone Furnaces do the same job with no creosote. Build ovens only if you want the creosote.

**You can build:** a 4 to 8 oven bank fed with coal from your quarries, making coke blocks for turtles and steel, with a steel tank collecting the creosote.

## Level 1: Steam boilers

A boiler is a multiblock: a square layer of fireboxes with a stack of boiler tanks on top. Bigger boilers make more steam per item of fuel, but they take hours to heat up and burn fuel the whole time, so a big boiler only pays if it runs nonstop in a loaded chunk.

### Parts

- **Solid Fueled Firebox:** 7 nether bricks, a fire charge and a furnace. Burns anything a furnace burns. A chest or ME Interface touching it feeds it automatically.
- **Fluid Fueled Firebox:** 4 invar plates, a bucket, 2 iron bars, a fire charge and a furnace. Burns creosote, BuildCraft oil and fuels, and other liquid fuels.
- **Low Pressure Boiler Tank:** iron plate, invar plate, iron plate makes 2. Max 500 degrees.
- **High Pressure Boiler Tank:** steel plate, invar plate, steel plate makes 2. Max 1,000 degrees, twice the steam per tank.

### Shapes

The firebox layer is 1x1, 2x2 or 3x3. On top go tanks of one pressure type: 1 high on 1x1, 2 or 3 high on 2x2, and 2, 3 or 4 high on 3x3. Each tank holds 4 buckets of water. Water use is tiny, 1 mB of water per 160 mB of steam, so one Aqueous Accumulator or XU2 water source is plenty.

### Numbers (from the code, at full heat, solid fuel)

| Boiler | Tanks | Steam mB/t | Charcoal an hour | Steam per charcoal (mB) | Time to boil | Time to 90% heat |
| --- | --- | --- | --- | --- | --- | --- |
| High pressure 3x3x4 | 36 | 720 | 1,863 | 27,826 | 13 min | 3.7 h |
| High pressure 3x3x2 | 18 | 360 | 1,114 | 23,273 | 6 min | 1.9 h |
| High pressure 2x2x2 | 8 | 160 | 540 | 21,333 | 3 min | 49 min |
| High pressure 1x1 | 1 | 20 | 71 | 20,157 | 20 s | 6 min |
| Low pressure 3x3x4 | 36 | 360 | 729 | 35,556 | 13 min | 1.8 h |
| Low pressure 3x3x2 | 18 | 180 | 456 | 28,444 | 7 min | 55 min |
| Low pressure 1x1 | 1 | 10 | 30 | 23,925 | 25 s | 3 min |

Steam output rises with heat, but fuel use barely changes, so a cold boiler wastes most of its fuel. A **3x3x4 low pressure** boiler is the most fuel-efficient design and makes exactly one Railcraft turbine's worth of steam (360 mB/t). A **3x3x4 high pressure** boiler makes the most steam.

### Tricks and dangers

- **Refined Firestone** in a solid firebox heats the boiler 30 times faster. Use it to start a big boiler, then switch to charcoal.
- **Fluid fireboxes in this beta** heat up 20 times slower than solid ones (the code uses a much smaller heat step for liquid fuel). A big fluid boiler could take many hours to boil. Use solid fireboxes for wood.
- **Explosions:** if a boiler is above 300 degrees with an empty water tank and water is then added, it explodes. Never let the water run out. Put the water feed on a supply that can't fail, and if one runs dry, let it cool before refilling.
- **Chunk loading:** a boiler that unloads stops heating and slowly cools. Keep it inside a World Spike's area.

**You can build:** a 3x3x4 boiler fed by an ME Interface full of charcoal blocks, with a steel tank buffering the steam.

## Level 2: Steam into power

Steam is only useful once something turns it into power. You have three choices, and the Extreme Reactors turbine is by far the strongest.

| Machine | Steam it eats | Power out | Power per 1,000 mB steam | Best for |
| --- | --- | --- | --- | --- |
| Extreme Reactors turbine | 25 mB/t per blade, up to 2,000 mB/t | RF | about 6,000 to 12,000 RF (depends on coils and speed) | Most RF from your wood |
| Railcraft Steam Turbine | 360 mB/t | 900 RF/t, or Charge, or IC2 EU | 2,500 RF | Railcraft Charge network, simple RF |
| Railcraft Industrial Steam Engine | 40 mB/t | 8 MJ/t | about 2,000 RF worth | Driving BuildCraft quarries and pumps directly |
| Railcraft Commercial Steam Engine | 20 mB/t | 4 MJ/t | about 2,000 RF worth | Small BuildCraft jobs |
| Railcraft Hobbyist's Steam Engine | 10 mB/t from its own small boiler | 2 MJ/t | low | A first engine, burns solid fuel itself |

### Railcraft Steam Turbine

- **Housing:** 4 steel blocks, 4 steel plates and a Charge Motor make 3. The turbine is a 3x2x2 block of 12 housings, so it takes 4 crafts.
- **Rotor:** goes in the turbine's slot. It has 30,000 durability and loses 1 about every 200 ticks of running, so it lasts about 83 hours at full power.
- **Output:** 900 RF/t pushed out of every side, plus the Charge network and IC2 EU at the same time. It needs a full 360 mB of steam in its 4-bucket tank to run each tick.
- **Water back:** it returns 2 mB of water for every 360 mB of steam. A boiler needs 2.25 mB, so piping the water back covers almost all of it.

### Extreme Reactors turbine on Railcraft steam

Extreme Reactors only registers its own steam if no other mod has, so in your pack both mods use the same steam. A turbine sized for one 3x3x4 high pressure boiler (720 mB/t) needs about 29 blades. At the right speed (about 900 or 1,800 RPM) it should make roughly 4,500 to 8,500 RF/t from that boiler, against 1,800 RF/t from two Railcraft turbines. **Test this first:** pipe a little boiler steam into a turbine's fluid port and check that its GUI shows steam coming in.

### Steam engines

Railcraft's three steam engines make BuildCraft MJ, not RF. MJ runs your quarries, pumps and refinery machines with no conversion. They show a colour as they heat up; an engine that reaches red overheats and stops, so give each one somewhere to send its power.

**You can build:** a turbine hall with one Extreme Reactors turbine on a 3x3x4 high pressure boiler, or two Railcraft turbines on it if you want Charge for electric trains.

## Level 3: Steel, plates and tanks

Steel is cheap in your pack: a pack script lets a plain furnace smelt an iron ingot into Thermal steel. So the Blast Furnace is optional; build it for the look, or to turn coke into steel with no power.

- **Blast Furnace:** bricks are 4 soul sand, 4 nether brick blocks and a magma cream, making 4. The furnace is a hollow 3x4x3 tower. Fuels: Coal Coke, Block of Coal Coke, charcoal, Block of Charcoal and firestone. Iron in, steel plus Granulated Slag out. It also turns iron plates into steel plates and recycles old iron tank blocks into steel nuggets.
- **Manual Rolling Machine:** a crafting grid that presses plates, rails and rebar with no power.
- **Powered Rolling Machine:** the same, automated, using 10 Charge a tick (see Level 6).
- **Tanks:** Iron or Steel Tank Walls (4 plates per steel wall), Tank Valves to pipe in and out, and Strengthened Glass for windows. A steel tank holds twice as much per block as an iron one. Your refinery's steel tanks hold about 907,000 mB of oil plus light, dense and gaseous fuel and 4,000,000 mB of lava.
- **Water Tank Siding:** planks, bronze plates and a slimeball make 6. A water tower that fills itself from rain and feeds locomotives and boilers.

**Plates for other mods:** the pack's Electric Locomotive recipe wants Thermal steel plates and gears exactly, so make those in a Thermal Compactor, not the Rolling Machine.

**You can build:** a steel tank of creosote beside your coke ovens, or a steam buffer tank between boiler and turbines.

## Level 4: Tracks, carts and loaders

Railcraft track is built in two steps: make a plain track of some type, then craft a **Track Kit** onto it to give it a job. Rails, ties and rail beds come from the Rolling Machine.

### Track types

| Type | Made from | Use |
| --- | --- | --- |
| Strap Iron | wooden rails | Cheap early track, slow |
| Iron | standard rails on wooden ties | The normal track |
| Reinforced | reinforced rails on stone ties | Blast-proof, safe near the Tunnel Bore |
| High Speed | H.S. steel rails on stone ties | Very fast, but only for straight runs and gentle curves; carts derail on tight turns |
| Electric and H.S. Electric | adds copper electric rail | Powers electric locomotives (Level 6) |

### Track kits

The 24 kits in your jar: Activator, Booster, Buffer Stop, Control, Coupler, Detector, Disembark, Dumping, Embarking, Gated, High Speed Transition, Launcher, Throttle, Locking, Delayed, Locomotive, One Way, Priming, Routing, Whistle, Junction, Turnout, Wye and Messenger. The ones you will use most:

- **Locking:** holds a cart or train until a redstone signal releases it. The heart of every station and loader.
- **Booster and High Speed Transition:** speed up carts; the transition track is required where normal track meets high speed track.
- **Turnout and Wye:** switches, set by a Switch Lever or Motor beside them.
- **Coupler:** links or splits carts into trains.
- **Routing:** sends carts down a branch based on their ticket or destination.

### Carts

Cargo Cart, Tank Cart, Chest and Hopper Carts, Energy Carts (RF, and IC2 BatBox to MFSU), Work Cart (a crafting table on rails), World Spike Carts, maintenance carts (Track Layer, Relayer, Remover, Undercutter) and the Tunnel Bore.

### Loaders and unloaders

Item, Advanced Item, Fluid, RF and IC2 EU Loaders and Unloaders sit beside or under a Locking Track. A train stops, the loader fills it, a redstone signal sends it on. Cart and Train Dispensers place carts from an inventory.

**You can build:** a tank-cart line carrying refinery fuel or creosote to a boiler hall, with a Fluid Loader at one end and a Fluid Unloader at the other.

## Level 5: Locomotives, signals and routing

A locomotive pulls a linked train with no powered track. Signals keep two trains from sharing a section of track, and routing sends each train where its ticket says.

### Locomotives

| Locomotive | Runs on | Notes |
| --- | --- | --- |
| Steam Locomotive | solid fuel and water | Has its own small boiler. Refill water from a Water Tank Siding or Fluid Loader. Charcoal blocks work well. |
| Electric Locomotive | Charge from electric track | Pack recipe: redstone lamp, Thermal steel plate, 2 Charge Motors, a Nickel-Iron Battery, 2 Thermal steel gears and a minecart. Quiet, no refuelling. |

Right-click a locomotive to set it to Running, Idle or Shutdown, its speed and reverse. A **Locomotive** track kit can change its mode as it passes, and a **Whistle** kit blows its whistle. Link carts behind it with a Crowbar.

### Signals

- **Block Signals** come in pairs. Pair them with the **Signal Block Surveyor**; a train between them turns both red.
- **Distant Signals** repeat another signal's state further up the line.
- **Signal boxes:** Controller and Receiver (paired with the **Signal Tuner**), Capacitor (holds a signal for a time), Interlock (lets one train at a time through a junction), Sequencer, Relay and Analog. **Switch Motors** turn a Turnout from a signal.
- The **Signal Label** names signals so the GUIs are readable.

### Routing

- A **Routing Table** is a book of rules (for example: destination Mine goes left).
- A **Railway Ticket** carries a destination; put it in the locomotive. A **Golden Ticket** is the reusable master you copy tickets from.
- **Routing** track kits and the **Routing Switch Actuator** read the ticket and the table and pick the branch.

**You can build:** a two-station line between your base and a mining outpost, with Locking Tracks at each station and a block signal pair halfway.

## Level 6: Charge, chunk loading and the late toys

### Charge, Railcraft's electricity

Charge is its own power network, carried by wire and stored in batteries. 1 Charge = 4 RF.

- **Sources:** the Steam Turbine (225 Charge a tick at full steam), the **Flux Transformer** (RF in, Charge out; 4 small spools, 2 gold plates, a redstone block and a Charge Terminal make 2) and the **IC2 Charge Feeder** (EU in).
- **Storage:** Nickel-Iron, Nickel-Zinc, Zinc-Carbon and Zinc-Silver batteries.
- **Wiring:** Charge Shunting Wire on Wire Support Frames. Read a network with the **Charge Meter**.
- **Users:** electric track and Electric Locomotives, the Powered Rolling Machine (10 a tick), the Rock Crusher and the Force Track Emitter.
- **Careful:** live electric track hurts players and mobs that walk on it, and each hit drains Charge.

The easy way in is a Flux Transformer fed from your existing RF, rather than a turbine just for Charge.

### World Spikes (chunk loaders)

Standard, Personal and Passive World Spikes, plus World Spike Carts. Your world runs about 8, four of them around the refinery. They burn fuel; the default list, in hours per item:

| Fuel | Hours |
| --- | --- |
| Void dust | 16 |
| Ender pearl dust | 8 |
| Eye of Ender dust | 12 |
| Eye of Ender | 8 |
| Ender pearl | 4 |
| Obsidian dust | 2 |

Pulverising pearls doubles their time, so feed dust, not pearls. Railway Depot Worker lets fuel stack to a full stack. Every loaded chunk costs server time, so only spike what must run while you're away (boilers, refinery, farms).

### Rock Crusher

A 12-block multiblock (4 diamonds, 3 pistons, a steel block and a Charge Motor make 4 blocks). It crushes obsidian and recycles multiblock parts. For ore doubling your Pulverizers and SAG Mills are better.

### Tunnel Bore

A cart that digs a 3x3 tunnel and lays track behind it. It needs a bore head (bronze, iron, steel or diamond, which wears out), solid fuel, and ballast and track in its inventory. It breaks everything in its path, so keep it away from your base and claims.

### Firestone

Firestone ore is found in the Nether. Cut and refined, a Refined Firestone is a very long-lasting fuel and heats a boiler 30 times faster. When it cracks, throw it into Nether lava: it drinks the lava around it and becomes refined again. The 8 recharging firestones in your Nether are players' firestones doing this.

**You can build:** a Flux Transformer and a short electric line with an Electric Locomotive, powered from your main RF network.

## Railcraft in your world: known issues

| Issue | What happened | What to do |
| --- | --- | --- |
| Tank gauges became glass | The move to Pi turned 165 placed steel tank gauges and 59 gauge items into Strengthened Glass. Railcraft 12.1 did this on purpose: glass is now the tank window. | Nothing is broken and the fluids are intact. Use Strengthened Glass wherever a gauge used to go. |
| Removed items | The update dropped the old Stone Carver and 14 old brick blocks. | None needed. |
| Fluid fireboxes heat slowly | In this beta, liquid fuel heats a boiler 20 times slower than solid fuel. | Use solid fireboxes for anything you need warm soon. |
| Chunk loading | About 8 World Spikes keep areas loaded all the time, including your refinery. | Keep only the ones you need; each loaded chunk costs server time. |
| Possible memory leak | Tanks and locomotives had a network-memory leak that was fixed after 12.0.0. It isn't confirmed whether beta-8 has the fix, but no leak warnings have shown in your logs. | Nothing for now. |

**Railway Depot Worker** already fixes these beta bugs on your server: the Hopper Cart dupe, a mineshaft cart loot dupe, the RF Loader GUI crash, the Steam Turbine not forming with IC2 Classic, a crash when breaking water tanks, boiler frame-rate drops, World Spike fuel stacking, Steam Locomotive water slots and the third solid firebox slot.

**Licence:** Railcraft is all-rights-reserved, so a modified Railcraft jar can't be shared with friends. Any fix goes into your own fix mod or comes from an official update.

**Not checked yet:** your pack's Railcraft config file. If it changes the fuel or steam multipliers, the numbers in this guide scale with them.

## Things to build

These projects turn your wood pile into power, ordered from quickest to biggest.

| Project | How it works | Needs | Payoff |
| --- | --- | --- | --- |
| Charcoal block power plant | ME export bus sends logs to 2 Thermal Redstone Furnaces; charcoal goes back to ME, which autocrafts blocks; an ME Interface feeds 3 IF Petrified Fuel Generators | 2 Redstone Furnaces, 3 generators, one crafting pattern | About 1,850 RF/t from the farm's income alone |
| Turtle fuel station | Charcoal blocks stocked in the turtle dock's ME Interfaces | Charcoal from the plant above | 800 moves per block, 25 blocks fill a turtle (program change is in the turtle fleet thread) |
| Sapling biofuel | Bioreactor fed oak saplings plus 8 other crops or seeds; Biofuel Generators at 160 RF/t each | Bioreactor, a few generators, a mix of farm items | Uses up 51,340 saplings for about 4.6 billion RF |
| Steam hall | 3x3x4 high pressure boiler fed charcoal blocks from an ME Interface, steam piped to an Extreme Reactors turbine of about 29 blades, turbine water piped back | 36 high pressure tanks, 9 solid fireboxes, a turbine, a World Spike nearby | Roughly 4,500 to 8,500 RF/t; burns 1,863 charcoal an hour, so it draws down your stockpile by about 860 logs an hour beyond income |
| Coke and creosote bank | 6 coke ovens on quarry coal, coke blocks to ME, creosote to a steel tank, then to Ender IO Combustion Generators | Coal supply, coolant for the generators | Coke blocks (1,600 turtle moves each) plus about 120,000 RF per bucket of creosote |
| Tank-cart fuel line | A short rail line carrying refinery fuel or creosote by Tank Cart between Fluid Loader and Unloader | Track, a locomotive, loaders | Practice for Railcraft logistics |
| Electric railway | Flux Transformer from your RF grid into Charge wire and electric track, with an Electric Locomotive | Charge Motors, batteries, copper | A quiet train with no refuelling |

Start with the charcoal block power plant: it is cheap, uses parts you already have, and lets you test real numbers before you commit to a steam hall. If you build the steam hall, test the Extreme Reactors turbine on Railcraft steam first.

## Sources

- [Railcraft source, branch mc-1.12.2](https://github.com/Railcraft/Railcraft/tree/mc-1.12.2), commit "Beta-8" (2022-06-29), the same version as your jar: boiler, turbine, engine, coke oven, blast furnace, fuel and World Spike code.
- [Industrial Foregoing source, branch 1.12](https://github.com/InnovativeOnlineIndustries/Industrial-Foregoing/tree/1.12) and [Tesla Core Lib, branch 1.12](https://github.com/faceofcat/Tesla-Core-Lib/tree/1.12): Petrified Fuel Generator, Bioreactor and Biofuel Generator math. The pack's versions are close to these but weren't compared line by line.
- [Railway Depot Worker](https://github.com/3tusk/railwaydepotworker): its bug-fix list.
- Your pack's jars, read on your PC in earlier work: mod versions, coke oven times, Ender IO creosote value, Thermal dynamo fuel table, Extreme Reactors turbine formulas.
- Your world: the October 2026 migration and loss audit (tank gauges), the December ME stock count and the BuildCraft and refinery reviews.
