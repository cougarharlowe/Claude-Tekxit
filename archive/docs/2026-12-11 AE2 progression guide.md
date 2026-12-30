# AE2 progression guide for your Tekxit world

Dec 11, 2026 · Cougar  Harlowe

## Overview

Your server runs **AE2 Extended Life (UEL) 0.56.7** plus **AE2 Stuff 0.7.0.4**. This is the 1.12 line of AE2, so the ME Interface holds crafting patterns; there is no Pattern Provider block. AE2 progresses in eight levels, from meteorite hunting to quantum bridges and spatial storage. Your base already has a 31-block controller, drives, a crafting CPU and a working assembler setup, so you are at Level 5 and can skip ahead.

| Level | What you unlock | Main gate |
| --- | --- | --- |
| 0. Meteorites and quartz | Certus, fluix, presses | Finding a meteorite |
| 1. Inscriber and processors | Logic, calculation, engineering processors; AE power | Presses + Inscriber |
| 2. Crystal growth | Pure certus, pure fluix | Growth accelerators or Growth Chamber |
| 3. First ME network | Controller, drives, terminals, channels | 4 sky stone + 4 pure fluix per controller |
| 4. Storage cells | 1k to 64k item and fluid cells | Processors in bulk |
| 5. Autocrafting | Patterns, interfaces, assemblers, crafting CPUs | Crafting CPU + interfaces |
| 6. Logistics and wireless | Buses, P2P tunnels, wireless terminals, AE2 Stuff | Fluix pearls, dense energy cells |
| 7. Endgame | Singularities, quantum bridge, spatial storage | 256,000 items per singularity |

Item ids below are checked against the jars on your server. Numbers marked "about" are standard AE2 values not tested in this build.

## Level 0: Meteorites and quartz

This level needs no power. Its goal is to find a meteorite, which gives you sky stone and the four inscriber presses.

- **Certus Quartz Ore** and **Charged Certus Ore** generate underground. Mine them for Certus Quartz Crystals and Charged Certus.
- **Meteorite Compass**: 4 iron + 1 charged certus. It points to the nearest meteorite. Meteorites only spawn in new chunks, so explore land you haven't visited.
- **Meteorites** are made of **Sky Stone**, which can't be renewed. Every ME Controller needs 4 smelted Sky Stone Blocks, so bring plenty home.
- **Presses** sit in the chest at the meteorite's centre: Calculation, Engineering, Logic and Silicon. You need one of each; the Inscriber can copy them later (press + iron block).
- **Quartz dust**: the IC2 Classic Macerator grinds certus, nether quartz and fluix into dust (the pack adds these recipes). The hand-cranked Quartz Grindstone works before you have power.
- **Fluix Crystal**: drop charged certus, nether quartz and redstone into water together. Four fluix make a Fluix Block.

**You can build:** Meteorite Compass, Quartz Grindstone, Quartz Glass, Fluix Blocks.

## Level 1: Inscriber and processors

Processors are the core part of almost every AE2 machine. You make them in the Inscriber, so this level is about building one and powering it.

- **Inscriber**: 6 iron, 2 sticky pistons, 1 fluix. **Charger**: 5 iron, 2 fluix; it turns certus into charged certus with power.
- **Silicon**: smelt certus or nether quartz dust. Silicon from Galacticraft or EnderIO also works if it shares the silicon ore name.
- **Prints**, made with a press:

| Print | Press | Material |
| --- | --- | --- |
| Printed Silicon | Silicon | Silicon |
| Printed Logic | Logic | Gold ingot |
| Printed Engineering | Engineering | Diamond |
| Printed Calculation | Calculation | **Pure** Certus only (Level 2) |

- **Processors** = the print + redstone + printed silicon, pressed together. You get Logic, Engineering and Calculation Processors.
- **Power**: AE2 uses its own unit, AE.
  - **Energy Acceptor** (4 iron, 4 quartz glass, 1 fluix) takes RF/FE from your Extreme Reactor, Thermal or EnderIO. For IC2 EU, go through Energy Converters.
  - **Vibration Chamber** burns furnace fuel for early power.
  - **Energy Cell** (about 200k AE) and **Dense Energy Cell** (8 cells + 1 calculation processor, about 1.6M AE) store power. Your base has one Dense Energy Cell.

**You can build:** Inscriber, Charger, Energy Acceptor, Energy Cells, all three processors except Calculation.

## Level 2: Crystal growth

Pure crystals gate the rest of AE2: Pure Certus makes every Calculation Processor, and Pure Fluix makes every ME Controller. You grow them from seeds.

- **Crystal Seeds**: sand + certus, nether quartz or fluix dust makes 2 seeds.
- **The water method**: drop seeds in water and wait. A **Crystal Growth Accelerator** (4 iron, 2 fluix glass cables, 2 quartz glass, 1 fluix block) touching the water and powered speeds it up a lot. Keep the chunk loaded or the seeds stop growing.
- **The AE2 Stuff Growth Chamber** (6 accelerators + hopper + chest + fluix glass cable) is the better way. It grows seeds inside itself with no water and no item entities, using about 100 AE per tick while working. Your base already has 4 accelerators, enough for most of one chamber.

**You can build:** Calculation Processors, a seed farm, your first ME Controller.

## Level 3: First ME network

An ME network is one shared storage that every connected device can reach. The controller and channels decide how big it can grow.

- **ME Controller**: 4 Sky Stone Blocks + 4 Pure Fluix + 1 Engineering Processor. Controllers placed together form one multiblock, at most 7×7×7. A network can have only one controller structure.
- **Channels**: most devices use one channel.
  - Each face of the controller sends out 32 channels.
  - Normal cable (glass, covered, smart) carries 8. Dense cable carries 32.
  - A network with no controller ("ad-hoc") is limited to 8 devices.
  - Smart cable shows the channels in use as lit stripes, which helps you find a full cable.
- **Cables**: Quartz Fiber (6 glass + 3 quartz dust) carries power only. Glass Cable = fiber + 2 fluix. Add wool for Covered, then redstone + glowstone for Smart. Four covered make Dense.
- **ME Drive** (4 iron, 2 engineering processors, 2 fluix glass cables) holds 10 storage cells. **ME Chest** holds one and has a terminal on top.
- **Terminals**: ME Terminal to browse storage; Crafting Terminal adds a 3×3 grid; Pattern Terminal (Level 5) writes patterns.

**You can build:** a storage network with drives and terminals. Your base controller is 31 blocks, so channels are not your limit; cable layout is.

## Level 4: Storage cells

The biggest cell in this version is 64k; Extended Life adds nothing above it. Every cell is a storage component plus a housing.

- **Housing**: 2 quartz glass, 3 redstone, 3 iron.
- **Item components**, each built from the one below:

| Component | Recipe |
| --- | --- |
| 1k | 4 redstone + 4 certus + 1 logic processor |
| 4k | 3 × 1k + 1 calculation + 1 quartz glass + 4 redstone |
| 16k | 3 × 4k + 1 calculation + 1 quartz glass + 4 glowstone |
| 64k | 3 × 16k + 1 calculation + 1 quartz glass + 4 glowstone |

- **Fluid cells** use the same shape with lapis in place of the redstone or glowstone. Put them in a drive like item cells.
- **Cell Workbench**: set a cell's partition (what it accepts) and add upgrades such as the Fuzzy Card.
- **View Cell**: filters what a terminal shows. **Portable Cell**: a pocket ME chest.
- A cell holds a limited number of different item types (63 on standard AE2), so a 64k cell suits bulk items, not hundreds of different ones.

**You can build:** a drive wall of 64k cells, fluid storage for your oil and fuel. One 64k cell costs 27 logic and 13 calculation processors, so it's the first good job for autocrafting.

## Level 5: Autocrafting

Autocrafting lets you click an item in a terminal and have the network make it, including every part in between. It needs four things: patterns, an ME Interface to hold them, something to do the crafting, and a crafting CPU to plan the job.

**The parts**

- **Formation Core** (certus + fluix dust + logic processor) and **Annihilation Core** (nether quartz + fluix dust + logic processor) go into interfaces, planes and assemblers. Each recipe makes 2.
- **ME Interface**: 4 iron, 2 glass, 1 of each core. It holds up to 9 patterns, or 36 with Pattern Expansion Cards (advanced card + interface). It also comes as a flat part that goes on a cable.
- **Blank Pattern**: 2 quartz glass, 3 glowstone, 1 certus, 3 iron. Write it in a **Pattern Terminal** (crafting terminal + engineering processor). The AE2 Stuff **Pattern Encoder** does the same as a standalone block.
- **Molecular Assembler**: 4 iron, 2 quartz glass, 1 of each core, 1 crafting table. It does crafting-table recipes. Up to 5 Acceleration Cards make it faster.
- **Crafting CPU**: a solid box of Crafting Units with at least one **Crafting Storage** (1k to 64k). Storage sets how big a job can be. **Co-Processors** let it work on several steps at once. A **Crafting Monitor** shows the current job. Each CPU runs one job at a time, so build two for parallel jobs.

**Two kinds of pattern**

| Pattern | Switch in the Pattern Terminal | What does the work |
| --- | --- | --- |
| Crafting | Crafting mode on | A Molecular Assembler touching the interface |
| Processing | Crafting mode off | Any machine: the interface pushes the inputs into it, and the output must come back into the network |

This is what stalled your tank job on 9 December: a processing pattern for a crafting-table recipe waits on "Scheduled" forever.

**Setting up crafting**

1. Place an ME Interface on the network and put Molecular Assemblers against its sides; one interface can feed up to 6.
2. Put your crafting patterns in the interface.
3. In a terminal, click a craftable item, choose an amount, then Next and Start.

**Setting up processing (furnaces, pulverizers, macerators)**

1. Put an interface (block or flat part) against the machine.
2. Make the machine's output come back: an Import Bus on the machine, or pipe the output into another interface.
3. Turn on **blocking mode** on the interface when a machine must finish one batch before the next.

**When a job gets stuck**

- "Scheduled" that never moves: wrong pattern type, no assembler or machine next to the interface, or the machine is full.
- "Missing" items: a step has no pattern, or the network lacks a raw material.
- Cancel a job in the Crafting Status screen; its items go back into storage.

**You can build:** auto-crafting of processors, storage components, cables and machine parts; an ore line where the network asks a macerator or pulverizer for dust on its own.

## Autocrafting in depth

This part goes beyond the Level 5 setup: what AE2 actually does when you press Craft, and every crafting setting your version (AE2 Extended Life 0.56.7) gives you.

### What happens when you press Craft

1. **You ask for an item.** Click a craftable item that has none in stock, or middle-click (mouse wheel button) any craftable item to type an amount.
2. **AE2 builds a Crafting Plan.** Every ingredient lands in one of three columns: **Stored** (taken from storage), **To Craft** (made by another pattern; AE2 chains your patterns by itself, so a pattern for sticks and one for pickaxes is enough to make pickaxes from logs) or **Missing** (red: no stock and no pattern). You can't start a plan with anything missing.
3. **It picks a CPU.** The plan shows how many bytes the job needs. The CPU button cycles through your crafting CPUs; Automatic picks a free one that is big enough.
4. **Start.** Everything in the Stored column moves into the CPU at once, which is why items disappear from the terminal the moment you start. The CPU then hands patterns to interfaces, the interfaces push the ingredients into assemblers or machines, results come back to the CPU, and the finished item goes into storage.
5. **Cancel** from the Crafting Status screen (the button at the top right of the terminal) at any time. Everything the CPU holds goes back into storage, so cancelling never loses items.

### Crafting CPUs

- A CPU is a solid box of crafting blocks with at least one **Crafting Storage**. Any hole or odd shape and it won't form.
- **Storage size** (1k, 4k, 16k, 64k) limits how big a job can be. Big trees like a Draconic core need a lot of bytes.
- **Co-Processing Units** let the CPU push more patterns per tick. With none, it hands out one pattern at a time even if you have ten assemblers waiting.
- **One CPU runs one job.** Two CPUs means two jobs at once. Your notes say you have a 64k CPU with 7 co-processors, which is strong. Add a small second CPU (a 4k and one co-processor) so a quick order like torches doesn't wait behind a big job.
- **Naming:** rename one crafting block in an anvil before you place it and the CPU shows that name in the CPU button, handy once you have several.
- **Crafting Monitor:** put one on the CPU's face to see what it is making right now.

### The Pattern Terminal

- Patterns are written onto **Blank Patterns**. Make a pattern for Blank Patterns themselves so the network never runs out.
- **Crafting or processing:** the mode button switches between them. Crafting mode is a 3x3 grid that works out the result itself; only Molecular Assemblers can use these. Processing mode has input slots plus up to 3 output slots; any machine with an inventory can use these.
- **JEI:** open a recipe in JEI and click its **+** button to copy it into the grid. This is the fastest and least error-prone way to encode.
- **Substitutions button:** on means the pattern accepts any item that fits the recipe (any planks, any copper ingot). Your server has autocraft substitutes turned off in the AE2 config, so AE2 will use a substitute it already has in stock but won't craft one to fill the gap.
- **x2 and x3 buttons:** multiply every amount in a processing pattern, for machines that work faster on bigger batches.
- **Editing an old pattern:** put it in the encoded-pattern slot and it loads back into the grid. Change it and encode again.
- **ME Extended Processing Pattern Terminal:** a bigger processing terminal for machines with many inputs or outputs, such as Modular Machinery multiblocks.
- **Claude making patterns:** Turtle Lens 0.5.0 lets Claude encode patterns on your Pattern Terminal and AE2 Stuff Pattern Encoder. It passed testing on the test copy but isn't on your server yet; it goes on at a server stop once you say so.

### ME Interface settings that matter for crafting

- **Pattern slots:** 9 to start. **Pattern Expansion Cards** add more, up to 36.
- **Blocking Mode:** the interface won't push a new batch into a machine that still has ingredients in it. Turn it on for machines with several input slots (Alloy Smelter, Inscriber, Metal Former, Modular Machinery) so two jobs can't mix. Leave it off for Molecular Assemblers.
- **Lock Crafting** (a button on the interface): Never (default), Until redstone pulse, With redstone signal, Without redstone signal, and Until primary result returned. The last one waits for the main result of a batch to come back before sending the next one, which suits big multiblocks that can only run one batch at a time. The redstone modes let a machine say when it's ready, or let you pause a whole line with a lever.
- **Priority:** if two interfaces hold patterns for the same item, AE2 prefers the higher priority one.
- **Names:** rename an interface in an anvil and that name shows in the Interface Terminal (your dock interfaces already use this: Turtle 1 to 20).
- **Interface Terminal:** lists every interface that holds patterns, so you can add or swap patterns without walking there. Your version adds filters: show only interfaces with free slots, show invalid patterns (ones that no longer load, for example after a mod update), and highlight an interface's location in the world.
- **Interface Configuration Terminal:** edits the stocking slots of all your interfaces from one screen (there is a fluid version too).

### Molecular Assemblers

- They take crafting patterns only. A processing pattern sent to an assembler is refused and the job sits on Scheduled; that is what jammed your 10 BuildCraft tanks job.
- Each assembler crafts one pattern at a time and sends the result back into the interface touching it. They need no channel and no cable.
- **Acceleration Cards:** up to 5 per assembler, each one makes it faster.
- **Parallel crafting:** an interface pushes to every assembler touching it. One full-block interface with cable on one side and assemblers on the other 5 crafts 5 things at once. Your current build is the reverse (one assembler with 5 interfaces around it), which only crafts one thing at a time. Swapping to one pattern interface with several assemblers around it is the single biggest speed-up you can make.

## Keeping stock and triggering crafts

Patterns let you order things. These parts let the network order things by itself, or run machines only when something is needed.

### Crafting Card in an Export Bus

An export bus with a Crafting Card can order its filter item when there is none to export. Your version adds a button for how it behaves:

- **Use stocked or craft:** exports what's in storage first and orders a craft only when stock runs out. Good for feeding a machine a steady supply.
- **Craft only:** never touches stock, always crafts fresh. Use this one whenever the bus exports back into the same network (see the stock keeper below), or it would just loop items round.
- **Scheduling Mode:** with several filter items, Default works through the slots in order, Round robin takes turns, Random picks one each time.

### Crafting Card in a Level Emitter

- **Emit Redstone to craft item:** the emitter's item becomes craftable in your terminal even without a pattern. When a job needs it, the emitter turns on redstone until the job has enough. Wire it to whatever makes the item (a cobblestone generator, an Igneous Extruder, a Thermal machine) and make sure the output flows back in with an import bus or interface. The machine only runs, and only uses power, when something is actually being crafted.
- **Emit while crafting:** redstone stays on while any job is making that item. Handy for a warning lamp or to start a helper machine.
- **No card:** a plain level emitter gives redstone when an item is above or below a number you set. It's the trigger for most stock-keeping tricks.

### Keeping a set amount on hand

To always have, say, 1,000 of something ready:

1. A **Level Emitter** set to the item and "emit when levels are below" 1,000.
2. It powers an **Export Bus** with a **Crafting Card** and a **Redstone Card** set to "active with signal", in **Craft only** mode, with the item in its filter.
3. The bus faces an **ME Interface** on the same network, so whatever it exports drops straight back into storage.

When stock dips under 1,000 the bus starts ordering crafts. Once it's back up, the emitter switches off and the bus stops. Each stock keeper uses a CPU while it orders, so this is another reason for a second small CPU.

### Machines with processing patterns

- Put an ME Interface against the machine and the processing patterns in that interface. The pattern lists the inputs and what comes out.
- **The output must come back.** Set the machine to eject into the interface, put an import bus on its output side, or use an ejector or auto-output upgrade. If the output never returns, the job sits on Crafting forever with its ingredients gone (cancel gets them back only if they are still in the CPU).
- **List only guaranteed outputs.** A macerator's or pulverizer's bonus chance item should not be in the pattern, or the job waits for something that may never come. Bonus items that do come back still go into storage.
- **Several machines, one interface:** an interface spreads batches across every machine touching it, so two or three furnaces around one interface triple the speed.
- **Fluids:** your AE2 has fluid storage cells, fluid interfaces and fluid buses, but I couldn't confirm that this version puts fluids into patterns. The safe route is recipes that use buckets, cells or other items.

### Recipes bigger than 3x3: PackagedAuto

Molecular Assemblers only do normal 3x3 crafting-table recipes. Your pack has **PackagedAuto** with **PackagedExCrafting** and **PackagedAvaritia** for the big tables:

1. In the **Encoder**, write the recipe onto two **Recipe Pattern Holders**.
2. Put one holder in a **Packager** and the other in an **Unpackager**. Both connect straight to the ME network and tell AE2 about their recipes themselves, so no ME Interface is needed.
3. The Packager packs all the ingredients into one package; the Unpackager unpacks it into the crafter block next to it.
4. PackagedExCrafting adds crafter blocks for Extended Crafting's table sizes, including the 9x9 table that is your **Star Bench**, and PackagedAvaritia adds one for Avaritia's Extreme table. Check JEI for the exact block names and their recipes.

After that, AE2 plans 5x5, 7x7 and 9x9 recipes like any other, and can chain them with your normal patterns, which is how you'd automate the endgame quest parts.

## Crafting tips, tricks and fixes

### Layouts that work

- **Assembler pod:** one full-block ME Interface holding the patterns, cable on one side, Molecular Assemblers on the other five, each with Acceleration Cards. Need more speed? Build a second pod and split the patterns between them.
- **One interface per machine group:** furnaces with the smelting patterns, a macerator row with the dust patterns, and so on. Name each interface in an anvil so the Interface Terminal reads like a list of departments.
- **Keep crafting away from storage:** the CPU, pods and machine interfaces can sit anywhere on the network, so tuck them in a back room and keep the terminal area clean.
- **Channels:** each interface and each terminal uses a channel; assemblers use none. A pod costs one channel for five assemblers.

### Making it faster

1. More assemblers around each pattern interface (biggest gain).
2. Acceleration Cards in every assembler, up to 5.
3. Co-Processing Units in the CPU, so it can feed many assemblers at once.
4. More CPUs, so jobs don't queue behind each other.
5. Faster machines for processing patterns: overclockers and upgrades, or two or three machines on one interface.

### Handy tricks

- **Pattern the in-between parts once** (sticks, plates, wires, circuits, processors). AE2 chains them, so every new top-level pattern gets cheaper to add.
- **Furnace and machine recipes become craftable** with a processing pattern on a furnace or machine, for example quartz dust into silicon.
- **Order from anywhere** with a Wireless Terminal while you're out mining.
- **Watch a job:** Crafting Status shows each step; an item that stays put is the one holding things up.
- **Avoid two patterns for the same item** unless you mean it (for example planks from oak and from birch). AE2 will use whichever it prefers, which may not be the logs you wanted used up.
- **Keep blank patterns stocked** with a pattern or a stock keeper; you have about 48 right now.

### Common mistakes

- **Processing pattern in an assembler.** It gets refused and the job sits on Scheduled. Re-encode it in crafting mode.
- **Recipes that damage a tool** (IC2's Forge Hammer or Cutter). A pattern remembers the exact damage the tool had when you encoded it, so a used tool no longer matches. Use the machine recipe instead (Metal Former, macerator).
- **Items with extra data:** enchanted, charged, filled or renamed items only match a pattern if the data is identical. A half-charged battery won't count as a battery for a pattern encoded with a full one.
- **Output that never returns** from a machine (see Machines with processing patterns above).
- **Machine already full** of something else. With Blocking Mode on, the interface waits for it to empty.
- **Chance outputs listed in a processing pattern,** so the job waits for a bonus item that didn't drop.

### Troubleshooting

| What you see | Likely cause | Fix |
| --- | --- | --- |
| Job stuck on **Scheduled** | Processing pattern sent to an assembler, or no machine can take the ingredients (full, wrong side, Blocking Mode waiting, Lock Crafting holding) | Re-encode as crafting, empty the machine, check the side, check the interface's lock setting |
| Plan shows **Missing** although you have the item | The item has different data (damage, charge, enchantment), or it sits somewhere the network can't take it out of | Re-encode with a plain item, or turn substitutions on for that pattern |
| No way to craft an item | No pattern for it, or its interface has no channel | Look it up in the Interface Terminal and check the interface is online |
| Job stays on **Crafting** and nothing moves | The machine's output isn't getting back to the network | Make the machine eject into the interface, or add an import bus |
| Start button won't work or no CPU available | All CPUs are busy, or the job needs more bytes than any CPU has | Wait, cancel something, add crafting storage, or build another CPU |
| Crafting is slow | One assembler, no Acceleration Cards, few co-processors | Build an assembler pod, add cards and co-processors |
| Items vanish when you press Start | Normal: they move into the CPU | Cancel returns them to storage |
| Patterns show as invalid in the Interface Terminal | The pattern's items changed after a mod update | Re-encode those patterns |

## Level 6: Logistics and wireless

This level moves items, fluids and power around your base through AE2 instead of pipes, and lets you reach the network from anywhere.

- **Buses and planes**:
  - **Import Bus** pulls from a machine or chest into the network. **Export Bus** pushes a chosen item out.
  - **Storage Bus** makes an outside chest, barrel or tank part of the network. Your YABBA barrels and iron chests work this way.
  - **Formation Plane** places items or drops them; **Annihilation Plane** breaks blocks in front of it.
  - **Level Emitter** gives a redstone signal when an item goes above or below a number. Add a Crafting Card to keep a stock level crafted.
  - Fluid versions exist for the import bus, export bus, storage bus and interface.
- **Upgrade cards**: Capacity (more filter slots), Speed / Acceleration, Fuzzy (ignore damage), Redstone, Inverter, Crafting, and the Extended Life Sticky and Magnet cards.
- **P2P tunnels**: craft the ME tunnel (3 iron, 1 engineering processor, 3 fluix), then right-click with an item to change its type. One channel carries a whole tunnel.
  - **FE** tunnels move reactor or turbine power. **EU** tunnels move IC2 power.
  - **Fluid** tunnels move oil and fuel from your Railcraft and BuildCraft lines.
  - **Item** and **Redstone** tunnels work for remote control. **ME** tunnels carry 32 channels across your base on one cable.
- **Wireless**:
  - Fluix Pearl = ender pearl + 4 fluix + 4 fluix dust. Wireless Receiver = fluix pearl + 3 iron + quartz fiber.
  - **Wireless Access Point** (receiver + calculation processor + fluix cable) covers an area; **Wireless Booster** cards widen it.
  - Wireless terminals (plain, crafting, pattern, fluid, interface) each need a Dense Energy Cell to craft. Link them in the access point.
- **AE2 Stuff**:
  - **Wireless Connector** pair: a cable with no cable between two points, about 10 AE/t plus distance.
  - **Advanced Inscriber**: faster, hopper-fed inscriber (1,000 AE per 100-tick cycle), good for processor lines.
  - **Network Visualisation Tool**: shows your channels and cables in the world. Handy for finding full cables.

**You can build:** a base with no item pipes, fluid storage for the refinery, a wireless crafting terminal for building away from home.

## Advanced: P2P tunnels and subnetworks

You've got it right. A **subnetwork** is a small separate ME network that runs a machine chain on its own channels and touches your main network through **one** channel. P2P tunnels are the other half of the trick: one channel on a carrier cable moves a whole connection (32 channels, a fluid line, a power line) from one spot to another.

### How P2P tunnels work

- A P2P tunnel is a flat part on a cable. Every tunnel, input or output, uses **1 channel on the cable it's mounted on**.
- **Linking:** shift-right-click the input tunnel with a **Memory Card**, then right-click each output tunnel with the same card. One input can feed many outputs. Hwyla shows "Linked (Input Side) - 3 Outputs".
- **Changing the type:** right-click a tunnel with an item of the matching kind. In your version:

| Tunnel | Attune with | What it carries |
| --- | --- | --- |
| ME | Any AE2 cable | Up to 32 ME channels |
| Item | A chest or other inventory | Items pushed into the input come out of the outputs |
| Fluid | A bucket or tank | Fluids |
| Redstone | Redstone dust | A redstone signal |
| FE | A Thermal flux duct or FE energy item | RF/FE power |
| EU | An IC2 cable | IC2 EU power |
| Light | A torch or glowstone | Light level |

- The input and output can be anywhere on the carrier network, even across your base. Combine this with a quantum bridge (Level 7) to go between dimensions.

### Benefits and uses

| Benefit | Example in your base |
| --- | --- |
| **Saves channels:** one ME tunnel carries 32 channels for 1 | Feed a far wing of drives and terminals from the controller without a dense cable all the way |
| **No long pipes or cables:** anything travels inside the ME cable you already have | Send refinery fuel to generators across the base with a fluid tunnel |
| **One to many:** one input, any number of outputs | One reactor's FE output split to every machine room; one redstone lever switching 10 machines |
| **Many to one:** several inputs can share a frequency into one output | Several cobble generators feeding one condenser through item tunnels |
| **Through walls and floors:** tunnels can sit anywhere on the network | Power into a sealed reactor room without holes in it |
| **Across dimensions:** works over a quantum bridge | Send FE or fuel to a Moon base, or receive Nether quartz from a Nether laser drill |
| **Keeps networks separate:** the tunnel face is its own connection | Give a subnetwork its channels or power without merging it into main |
| **Fewer ticking pipes:** less BuildCraft and Thermal pipe means less server lag | Swap long item and fluid pipe runs for a pair of tunnels |

**Limits:** every tunnel uses 1 channel on its carrier cable, the carrier needs AE power, an ME input shares 32 channels across all its outputs, and ME tunnels can't run through other ME tunnels.

### ME tunnels: 32 channels for the price of 1

1. Put an ME P2P input on any cable that has a free channel (the "carrier"). Its back costs 1 channel there.
2. Touch the input's **front face** with a dense cable that comes from your controller. That face can take in up to **32 channels**.
3. Put the output wherever you need channels, and run cable from its front face to the devices.
4. One input carries **32 channels in total**, shared between all its outputs. Need more? Use another input from another controller face.

- You **can't pass ME tunnels through another ME tunnel**; the code blocks nesting.
- The carrier can be the main network itself or a small separate cable with no controller. Either way it needs power.

### Subnetworks: a machine chain on 1 main channel

A chain like "pulverizer → induction smelter → storage" can eat 6 to 10 channels in import and export buses. Moved to a subnetwork, it costs your main network **one channel**.

**Keep the networks apart**

- Coloured cables only connect to the same colour or to plain fluix cable, so give the subnetwork its own colour.
- A **Cable Anchor** on a cable stops other cables from joining that side.
- A full-block **ME Interface** connects on all six sides and will merge networks that touch it. Use the flat **interface part** at a boundary.
- A subnetwork with no controller is "ad-hoc" and allows **8 channel devices** in total. Add its own small controller (still only 4 sky stone) if it needs more.
- **Power:** run **Quartz Fiber** from the main network. Fiber shares power but not channels, so the subnetwork needs no energy acceptor of its own.

**The three link patterns**

| Pattern | Build | What it does |
| --- | --- | --- |
| Main sees the subnet | Main network **storage bus** facing a subnet **interface** | Items in the subnet's storage show up in your main terminal. Costs 1 main channel |
| Subnet sees main | Subnet **storage bus** facing a main **interface** | The subnet's export buses can pull from main storage, and anything its import buses take in goes into main storage. Costs 1 main channel (the interface) and 1 subnet channel |
| Autocrafting feed | Main interface with **processing patterns** facing a subnet interface or a buffer chest | The main network pushes ingredients out; the subnet's buses route them to the right machines; outputs come back through an import bus into the main interface. Costs 1 main channel |

**Example: an ore line for one main channel**

1. On the main network, place an ME Interface part with processing patterns (ore → ingot) against a buffer chest.
2. Subnetwork, own cable colour, powered by quartz fiber: an import bus on the buffer chest, export buses into the pulverizer, an import bus on the pulverizer output, export buses into the induction smelter.
3. An import bus on the smelter output sends the ingots back into a main-network interface, which finishes the crafting job.
4. Main channels used: 2 at most (the pattern interface and the return interface). The 6+ buses all live on the subnetwork.

**Other uses**

- **Fluid subnet:** fluid storage buses on your refinery tanks plus fluid export buses, joined to main by one fluid storage bus.
- **Power and fluid tunnels on the subnet carrier:** a separate cable just for FE and fluid P2P tunnels keeps those off your main channel count.
- **Interface Terminal:** shows every interface on the network it sits on, so each subnetwork can have one to manage its patterns.

## Build guide: a 32-channel P2P crafting tower under your controller

This turns the tree you started under your controller into a full 32-channel crafting tower that costs your network only **1 channel on the cable line** that runs out to it. Coordinates come from your world save of Dec 15, 9:59 PM.

### How it works in one picture

- **One tunnel = two P2P parts:** an **input** at the controller and an **output** at the tower. A tunnel can't work with a single part.
- The **input** faces a controller block. Every controller face hands out 32 channels, and the tunnel carries all 32 to the output.
- The **output** faces into the tower's dense cable trunk, which spreads those 32 channels to 32 ME Interfaces.
- Each P2P part needs **power and 1 channel** from the cable it is mounted on, and that cable must be part of your main network. So the line out to the tower carries 1 channel (the output's), and the input uses 1 more right at the controller. That is the whole cost: 2 channels, plus one controller face.

### Rules that make or break it

1. The cable the P2P parts sit on must connect to your main network. Yours didn't, which is why the tunnel never switched on.
2. Put the input on a controller face that nothing else uses.
3. The tower's cables and blocks must never touch the P2P line, the main network or another tower. If they do, the channels go round the tunnel instead of through it.
4. Use dense cable for the whole trunk. Smart and normal cable stop at 8.
5. A maximum of 32 channel-using devices in the tower: 32 interfaces and nothing else. Assemblers and cables use none.
6. No tunnel inside a tunnel: a P2P part's own channel can't come through another P2P.
7. One input can feed several outputs, but they all share the same 32. For another 32, make another tunnel with its own frequency on its own controller face.

### The layout

Side view along the trunk at x 232:

```
 y63  CONTROLLER (232,63,315)
 y62  P2P INPUT, faces up       + new smart cable at 231,62,315 (to controller 231,63,315)
 y61  P2P line
 y58  P2P line z315 -> z326 ...  P2P OUTPUT at 232,58,327, faces down
 y57                            trunk only (keep 232,57,326 and 232,57,328 empty)
 y56  floor 8
  ...
 y49  floor 1
```

Every floor, y 49 to 56, looks like this from above (north at the top):

```
          x230  x231  x232  x233  x234
 z325      .     .     A     .     .
 z326      .     A     I     A     .
 z327      A     I     D     I     A
 z328      .     A     I     A     .
 z329      .     .     A     .     .

 D = dense cable (trunk)   I = ME Interface   A = Molecular Assembler
```

- 4 interfaces per floor x 8 floors = **32 interfaces = 32 channels**.
- The 4 corner assemblers each touch 2 interfaces. The 4 outer ones each touch 1. Start with the corners (32 assemblers) and add the outer ring later (64 in total) for more crafting at once.
- Interfaces stacked on top of each other are fine: on the same network they ignore each other and only push into assemblers.

### Build steps

1. **Switch the tunnel on.** Place a smart cable at 231,62,315 (under controller block 231,63,315, beside the P2P input). The P2P parts light up and the tree joins your network. Optional: swap the dense P2P line (232,58 to 61,315 and y 58 from z 315 to 326) for smart cable so you can see its single lit channel.
2. **Clear the old loop.** Remove the fluix cable that runs from the bottom of the trunk around to the quartz fiber: 232,49 to 51,327, 232,49,328 to 329, 230 to 231,49,329, the column at x 230 z 330 from y 49 to 61, 230 to 231,61,327 to 329, 230 to 232,58,330 and 232,58,329. Then take the quartz fiber off 231,61,326 (leave that block's cable; it's part of your main power line). The tower gets its power through the tunnel now.
3. **Make the trunk dense.** Dense cable from 232,49,327 up to 232,57,327: replace the fluix at y 49 to 51 and the smart cable at y 52 to 55. The 2 at y 56 and 57 are already dense.
4. **Fill the floors.** Your 8 interfaces at y 52 and 54 are already in the right spots. Add interfaces on the other 6 floors (24 more). Move the assembler at 231,55,327 to a corner spot, because that spot is for an interface. The one at 232,54,325 is already on an outer spot.
5. **Add assemblers** to the corner spots of every floor, then the outer spots if you want more speed.
6. **Cards:** Acceleration Cards in the assemblers (up to 5 each) and Pattern Expansion Cards in the interfaces (up to 36 patterns each).
7. **Patterns:** crafting patterns only. Processing patterns belong on interfaces next to machines; in the tower they would sit on Scheduled forever.

### Check that it works

- The P2P parts are lit, and the Interface Terminal lists all the tower's interfaces.
- Right-click the P2P line with a Network Tool: it shows 1 channel in use.
- Dense cable in the trunk shows its channels lit as you add interfaces, up to 32.
- Order something whose pattern is in the tower, like your dry rubber pattern.

### Speed and the next tower

- Your CPU has 7 co-processors, so it can hand out about 8 patterns per tick. With 32 interfaces and up to 64 assemblers, more co-processors let the tower run flat out.
- **A second tower:** put a new input under a different controller block (for example 233,62,315), give it a new frequency (shift-right-click it with a Memory Card, then right-click its output), and mount its output on the same P2P line where the new tower will stand. The line then carries 2 channels, one per output.

Sources: [AE2 P2P Tunnel page (1.12-era site archive)](https://appliedenergistics.org/ae2-site-archive/P2P-Tunnel), [All The Mods AE2 P2P guide](https://allthemods.github.io/alltheguides/mods/ae2/p2p), and a read of your world save.

## Level 7: Endgame

AE2's endgame is three systems that build on each other. The **Matter Condenser** turns junk into Singularities. Two Singularities make the **Quantum Network Bridge**, which joins networks across any distance or dimension. **Spatial IO** lifts a whole box of the world into a cell and puts it back down.

### Matter Condenser and Singularities

- **Matter Condenser:** 4 iron, 4 glass, 1 fluix dust. Anything put in is destroyed and counted as power inside it.
- **The component slot** sets its capacity. Put the largest storage component you have in it (likely 64k for Singularities). Without a big enough component it can't finish a Singularity.
- **Output mode** (button in its GUI): **Matter Balls** cost 256 items each and are ammo for the Matter Cannon. **Singularities** cost **256,000 items** each.
- **Feeding it:** a cobblestone generator (Thermal Igneous Extruder) or your quarry junk, pushed in with an export bus or pipe. 256,000 items is a lot, so run several extruders or send it all the netherrack and cobble your miners dig.
- **Getting Singularities out:** an import bus or pipe on the condenser pulls them into your network.

### Quantum Entangled Singularities

- Drop **1 Singularity + 1 Ender Dust** on the ground and set off an explosion next to them (TNT works). They become a **pair** of Quantum Entangled Singularities that belong together.
- Grind an ender pearl in the inscriber, grindstone or macerator for Ender Dust.
- Each pair links exactly two Link Chambers. Make one pair per bridge, and label which two belong together.

### Quantum Network Bridge

The bridge joins two ME networks into one, with no cable in between: base to a Nether outpost, to the Moon, to a Twilight Forest farm.

1. **Craft per end:** 8 **Quantum Rings** (4 iron, 2 logic, 1 engineering, 1 energy cell, 1 dense smart cable each) and 1 **Link Chamber** (4 quartz glass + 4 fluix pearls).
2. **Build per end:** a flat 3×3 with the Link Chamber in the middle and the 8 rings around it. When it forms, the rings change look.
3. Put **one Singularity of the pair** in each Link Chamber.
4. Connect a **dense cable** to a ring at each end. The bridge carries up to **32 channels**, like a dense cable.
5. **Both ends must be chunk-loaded.** If one end unloads, the link drops until it loads again. In the Nether or on the Moon, use a chunk loader (Railcraft World Anchor or a Galacticraft Launch Controller, which also loads chunks) at the far end.
6. **Power:** the two sides become one network, so the far side can run off your base's power. The bridge itself also draws a steady amount of AE.

**Tips**

- Put an ME P2P input next to the far ring and outputs around the remote base, so one bridge serves several machine areas.
- FE, fluid and item P2P tunnels work across the bridge too, so you can send reactor power or fuel to another dimension.
- The bridge can't carry another bridge's channels (no nesting), just like ME tunnels.

### Spatial IO: moving a box of the world

Spatial IO saves everything inside a box (blocks, machines with their contents, mobs, even you) into a **Spatial Storage Cell**, and can put it back here or somewhere else.

**What it's for.** The storage dimension is only where the box waits; the point is picking up a piece of the world and setting it down somewhere else.

- **Move a finished build** with every machine, setting, item and fluid intact, instead of breaking and rebuilding hundreds of blocks.
- **Bring home what you can't pick up:** a mob spawner room, or a dungeon or structure piece.
- **Swap two layouts** in the same footprint, such as two machine setups.
- **A pocket room:** a private room you reach only by pulsing the port.
- **Instant digging:** a fresh cell leaves air behind. A second frame of air somewhere else empties the cell again. Feasible at 16³, not at 128³ (see power below).

**Power cost on your server** (config: 1,250 AE per block, exponent 1.35). At 100% efficiency a move costs 1,250 AE per block of volume. Low efficiency raises it steeply, so line the edges with pylons.

| Box | At 100% efficiency | Dense Energy Cells (1.6M AE each) |
| --- | --- | --- |
| 2³ (8 blocks) | 10,000 AE | 1 |
| 16³ (4,096 blocks) | about 5.1M AE | 4 |
| 128³ (2.1M blocks) | about 2.6 billion AE | about 1,640 |

The power is taken all at once, so it must already be stored in energy cells on the network.

**Parts**

- **Spatial IO Port:** IO Port + engineering processor + 2 fluix cables + 3 glass + 2 iron.
- **Spatial Pylons:** 4 quartz glass, 2 fluix cables, 2 fluix dust, 1 fluix. They mark the box and must be on the same network as the port.
- **Spatial Storage Cells:** 2³, 16³ or 128³. Each tier's component costs 4 of the one below plus 4 glowstone and an engineering processor. The 2³ component is 4 fluix pearls + 4 glowstone + 1 engineering processor.

**How to set it up**

1. Lay pylon lines along the **outside edges** of the box you want to save. At least three lines meeting at one corner (one along each direction) define the box; pylons along more edges raise the **efficiency** and cut the power cost.
2. The space **inside** the pylon frame is what gets moved. It must fit the cell: 2×2×2 for the smallest, up to 128×128×128.
3. Connect the pylons and the Spatial IO Port to your network, with lots of stored power (several Dense Energy Cells).
4. Open the port. It shows the **stored power**, the **power needed** and the **efficiency**. Add pylons or energy cells until it has enough.
5. Put an empty cell in the port and give it a **redstone pulse**. The box's contents go into the cell's own area in the spatial storage dimension, the box is left empty, and the cell goes to the output slot.
6. To put it back: build a frame of the **exact same size** anywhere, put the filled cell in, pulse again. The stored area and the frame's contents swap.

**Rules to know**

- **A cell locks to the size it first saved.** A 16³ cell used on a 10×5×7 box only works with 10×5×7 boxes after that.
- It's a **swap**, not a copy: whatever is in the target frame goes into the cell.
- **Riding along:** stand inside the box when you pulse and you go into the spatial dimension, a dark sealed room. Someone pulses again to bring you back. Don't take the cell out while you're inside. Dying sends you to your spawn point.
- Nothing in the stored area runs unless that area is chunk-loaded, so stored machines pause.
- Some modded machines don't like being moved. Test with a small cell before moving anything valuable.

### Quantum Link Card

Extended Life adds the **Quantum Link Card**: Singularity, advanced card and Singularity in the inscriber, so it costs 512,000 items. It's an upgrade for one item type. Check its tooltip in JEI to see which (most likely the wireless terminals).

**You can build:** a cobblestone-to-Singularity farm; a quantum bridge from your base to the Nether, Moon or Twilight Forest; a "pocket room" you can step into with a 16³ cell; a 128³ cell to move a whole build to a new spot.

## Things to build

These projects tie AE2 to other mods in your pack, roughly in the order you can reach them.

| Project | Level | What it does | Other mods |
| --- | --- | --- | --- |
| Auto ore line | 5 | Processing patterns send ore to machines; the network keeps dusts and ingots stocked | IC2 Classic Macerator, Thermal Pulverizer, EnderIO SAG Mill |
| Processor factory | 5–6 | Growth Chambers feed Advanced Inscribers; crafting patterns build processors on request | AE2 Stuff |
| 64k cell factory | 5 | One click crafts 1k → 4k → 16k → 64k components and cells | AE2 only |
| Stock keeper | 6 | Level Emitters + Crafting Cards keep 64 of each key part crafted | Any |
| Reactor power bus | 6 | FE P2P tunnels carry reactor power across the base on one cable | Extreme Reactors, Thermal |
| Refinery fluid store | 6 | Fluid cells and fluid storage buses hold oil and fuel; fluid P2P replaces long pipes | BuildCraft, Railcraft |
| Mob drop sorter | 6 | Import buses pull loot from mob farm chests into the network | Deep Mob Learning, Industrial Foregoing |
| Singularity farm | 7 | Cobble or quarry junk goes into condensers until singularities drop out | Thermal Igneous Extruder, BuildCraft quarries |
| Off-world link | 7 | A quantum bridge connects your base network to a Moon or Mars base | Galacticraft |
| Moving day | 7 | A 128³ spatial cell lifts a whole build and sets it down somewhere else | AE2 only |
