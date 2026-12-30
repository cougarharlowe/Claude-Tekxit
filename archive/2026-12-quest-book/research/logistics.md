# Logistics, logic, storage and utility: research notes (draft 1)

Mods: Extra Utilities 2 1.9.9 (+XU2 Patcher 1.0.2), Ender Storage 2.7.0, Wireless Redstone CBE 2.3.2.33, ProjectRed 4.9.4.120 (Base, Integration, Lighting, Mechanical, Compat), RSWires 3.0.1 (+QuackLib, MCMultiPart), CC: Tweaked 1.89.2, YABBA 1.1.2.54, Iron Chests (netherite fork) 1.0.2, Worse Barrels 1.3.0, Backpack 3.0.2, Weirding Gadget 2.1.16.
Sources: jar lang files and XU2 class files (read with javap, nothing executed), the pack's CraftTweaker scripts, the project notes (HANDOVER, known-issues). Anything marked (unverified) comes from memory.

## 1. Role in the pack
These mods are the glue: storage (barrels, chests, ender storage), item/fluid transport (XU2 transfer nodes), redstone logic and automation (ProjectRed gates and wires, CC: Tweaked computers and turtles, wireless redstone) and utility. Most of it belongs to the early and mid game. Extra Utilities 2 has its own late-game ladder: the Resonator, Grid Power, 16 machine generators feeding the Rainbow Generator, the Quantum Quarry, the Opinium Core tiers and the Kikoku. That ladder makes a good endgame sink because the whole generator set has to run at once.

## 2. Progression ladder

### Tier L0: storage and basic transport (stone/iron age)
- Iron Chests: `ironchest:iron_chest` (metas per tier, unverified) + upgrade items; the netherite fork adds a netherite tier (unverified id).
- YABBA: Item Barrel `yabba:item_barrel` (unverified), tier upgrades (iron, gold, diamond, star; unverified ids), Hammer and Painter.
- Worse Barrels, Backpack (`backpack:backpack`, unverified).
- XU2 Transfer Pipe `extrautils2:pipe`. Verified recipe: SSS/GRG/SSS, S = stone slab, G = glass, R = redstone. Transfer Node (Items) `extrautils2:grocket:0`, (Fluids) `:2`, (Energy) `:6`, Retrieval Nodes `:3`/`:4`, Transfer Filter `:1`, Pipe Filter `:5` (metas from lang, verified). Filters `extrautils2:filteritems`/`filterfluids`.
- XU2 trash cans (item/fluid/energy), Drums `extrautils2:drum:0..3` (16 / 256 / 4096 / 65536 buckets).
- Gating: iron, glass, redstone. No power.

### Tier L1: Grid Power (GP) and the Resonator
- Passive mills `extrautils2:passivegenerator:<meta>`: Solar Panel, Lunar Panel, Lava Mill, Water Mill, Wind Mill, Fire Mill, Manual Mill, Dragon Egg Mill, Creative Mill (meta order unverified). They produce GP, which XU2 consumers draw from the owner's power network. Same-type mills have diminishing returns (unverified exact curve). Rough outputs (unverified): solar/lunar 1 GP, water ~4, wind 1-3, lava ~4, fire ~8, dragon egg 500.
- Resonating Redstone Crystal (`extrautils2:ingredients`, meta unverified): the key XU2 crafting component.
- Resonator `extrautils2:resonator`. Verified recipe: RCR/IcI/III, R = redstone dust, C = coal block, c = Resonating Redstone Crystal, I = iron ingot. It converts items using GP (Resonator recipes: Lunar Reactive Dust from lapis, upgrades, Moon Stone etc., unverified list).
- Power Manager `extrautils2:powermanager`, Sun Crystal (diamond + 4 glowstone dust, shapeless, verified; charges in sunlight).
- Transfer node upgrades (`extrautils2:ingredients` Upgrade Base, Speed, Stack, Mining, Speed (Magical), Speed (Ultimate)) draw GP.
- Gating: GP from mills; diamonds; lapis.

### Tier L2: logic and computing
- ProjectRed (all modules present). Transmission wires (red alloy, insulated, bundled), Integration gates `projectred-integration:gate:<meta>`, Illumination lamps `projectred-illumination:lamp` (16 colours) and inverted lamps.
- **Correction to the mod list:** the Mechanical jar contains three modules: `projectred-expansion`, `projectred-transportation` (routed pipes) and `projectred-relocation` (frames, frame motors). So Expansion items exist. `projectred-expansion:machine2:7` is the Teleposer, whose recipe the pack removes (`claude-fixes.zs`) because it crashes a dedicated server.
- Electrotine needs the Exploration module, which is not installed, so electrotine ore does not generate. Expansion items that need electrotine may be uncraftable (unverified, see Open checks).
- RSWires: multipart redstone wires and bundled cables (MCMultiPart). They overlap with ProjectRed Transmission.
- Wireless Redstone CBE: transmitter/receiver/jammer, remote, tracker, sniffer, REP (ids unverified).
- CC: Tweaked: Computer, Advanced Computer, Turtle and Advanced Turtle (needs a tool upgrade, e.g. diamond pickaxe), Pocket Computer, Monitor and Advanced Monitor, Wireless Modem, Ender Modem, Wired Modem + Networking Cable, Disk Drive, Printer, Speaker (ids unverified). Advanced versions need gold blocks/ingots.
- Gating: gold (advanced CC), ProjectRed silicon chips, ender pearls.

### Tier L3: XU2 machines (RF)
- Machine Block (XU2 `machine_base`), then machines on `extrautils2:machine` with NBT `Type`: Crusher (`extrautils2:crusher`), Enchanter (`extrautils2:enchanter`), Furnace (`extrautils2:furnace`). Machines use RF.
- 16 machine generators (RF), same block id with NBT `Type` (lang verified): Furnace Generator (`generator`), Survival, Culinary, Magmatic (`generator_lava`), Heated Redstone (`generator_redstone`), Ender, Potion, Explosive (`generator_tnt`), Pink, Overclocked, Netherstar, Halitosis (`generator_dragonsbreath`), Frosty (`generator_ice`), Slimey, Death, Dischantment (`generator_enchant`). There is no "regen" generator in 1.9.9.
- Ender Storage: Ender Chest and Ender Tank (`enderstorage:ender_storage:0/1`), Ender Pouch (`enderstorage:ender_pouch`) (unverified recipe: blaze rods, obsidian, wool, ender pearl).
- Weirding Gadget chunk loader `weirdinggadget:weirding_gadget` (unverified).
- Ender Shards `extrautils2:endershard` (from ender pearls with the Glass Cutter, unverified), Ender Lilly, Red Orchid.
- Cursed Lasso (verified: Golden Lasso + Drop of Evil, shapeless). Chicken Wing Ring `extrautils2:chickenring:0` (verified: FIF/ICI/rIr = feather, iron ingot, Golden Lasso holding a vanilla Chicken, Resonating Redstone Crystal) and Ring of the Flying Squid `chickenring:1` (verified: bdb/sre/bdb = black dye, diamond, lasso with Squid, ender pearl, Chicken Wing Ring).
- Bag of Holding `extrautils2:bagofholding` (verified: ggg/cBc/ggg = gold ingots, chests, Magical Wood).

### Tier L4: XU2 late game
- Deep Dark: portal `extrautils2:teleporter` (Deep Dark Portal meta unverified), dimension id -11325 (already exists in the world). Dark cave world with heavy mob spawns.
- Angel Rings `extrautils2:angelring:0..5` (pack-specific, see Pitfalls).
- Quantum Quarry `extrautils2:quarry` + Quantum Quarry Actuators `extrautils2:quarryproxy` (one per side, unverified count), Biome Marker. Huge RF draw.
- Rainbow Generator `extrautils2:rainbowgenerator`: produces RF only while every machine generator type on the owner's network is running.
- Opinium Cores `extrautils2:opinium:0..8`: Pathetic, Mediocre, Passable, Decent, Good, Damn Good, Amazing, Inspiring, Perfected (names verified; recipes unverified).
- Fire Axe (verified: ii/is/ s, i = Opinium Core of the top tier (exact meta unverified), s = stick). Kikoku `extrautils2:lawsword` (recipe unverified).
- Indexer `extrautils2:indexer` + Indexer Remote: searchable view of every inventory on a pipe network (see Pitfalls on memory).

## 3. Hard and expensive items (true endgame)
1. Rainbow Generator: all 16 generator types built and fuelled at once (Netherstar needs nether stars, Halitosis needs dragon's breath, Potion needs brewed potions, Culinary needs varied food, Pink needs pink wool, and so on). Needs a Wither farm, a dragon's breath source, a potion line and a food line.
2. Opinium Core (Perfected) `extrautils2:opinium:8`: eight upgrade steps (materials unverified).
3. Fire Axe: three top-tier Opinium Cores.
4. Kikoku `extrautils2:lawsword` (unverified cost).
5. Quantum Quarry with actuators, plus the RF to run it.
6. Netherstar Generator running continuously (Wither farm).
7. Demonically Gargantuan Drum `extrautils2:drum:3` (65,536 buckets; demon metal, unverified).
8. Angel Ring variants: dungeon-loot base ring + Reliquary Withered Ribs / Bat Wings, CQR Golden Feathers, DimDoors Pink Altered Fabric.
9. YABBA star-tier barrel upgrade (nether star, unverified).
10. CC Advanced Turtle with an Ender Modem (gold blocks, diamond tool, eye of ender).
11. Ring of the Flying Squid (diamonds, chicken ring, lassoed squid).

## 4. Cross-mod hooks
- Inputs: XU2 generators burn other mods' outputs: Culinary (HarvestCraft foods), Magmatic (lava from Thermal/IF), Netherstar (Wither farm: IF/Soul Shards), Death (mob drops from IF Mob Crusher), Slimey (slime + milk), Frosty (ice/snow from Thermal Glacial Precipitator), Ender (pearls from Ender Lilly or IF), Dischantment (enchanted books from IF/Enchanting Plus).
- Angel ring recipes pull in Reliquary (`xreliquary:mob_ingredient:1` Withered Rib, `:5` Bat Wing), Natura (`natura:materials:3` Cotton), DimDoors (`dimdoors:fabric:6` Pink Altered Fabric), CQR (`cqrepoured:feather_golden`), WeaponMod (`weaponmod:knife.diamond`).
- Outputs: Quantum Quarry ores (competes with BuildCraft quarries, IF Laser Drill), XU2 RF generators (compete with Thermal dynamos), Grid Power (closed system).
- Duplicates: XU2 Crusher vs Thermal Pulverizer, IC2 Macerator, EnderIO SAG Mill, Railcraft Rock Crusher. Make the canonical ore step one of the main tech mods (Thermal Pulverizer or SAG Mill), and treat the XU2 Crusher as optional. XU2 Furnace vs Thermal Redstone Furnace and others: optional. Transport: XU2 transfer nodes vs Thermal itemducts (already used in the world) vs EnderIO conduits vs BuildCraft pipes vs ProjectRed routed pipes vs AE2. Keep Thermal for transport and AE2 for the network; XU2 nodes are a side quest. Wires: ProjectRed vs RSWires (ProjectRed canonical). Chunk loaders: Weirding Gadget vs XU2 Chunk Loading Ward vs Railcraft World Spikes.
- ProjectRed Compat bridges bundled cables to CC: Tweaked (unverified).

## 5. Quest ideas
Format: title | type | requirement | chapter | reward
1. Bigger Boxes | craft-detect | 1 `ironchest:iron_chest` (iron tier) | Logistics I | 4 iron ingots
2. Barrel Roll | craft-detect | 1 YABBA item barrel | Logistics I | barrel upgrade
3. Pipe Dream | craft-detect | 16 `extrautils2:pipe` + 1 `extrautils2:grocket:0` | Logistics I | 1 Stack Upgrade
4. Trash Talk | craft-detect | 1 trash can (any) | Logistics I | small XP
5. Here Comes the Sun | craft-detect | 4 Solar Panels (`extrautils2:passivegenerator`, solar meta) | Logistics II | Sun Crystal
6. Resonance | craft-detect | 1 `extrautils2:resonator` | Logistics II | 4 Resonating Redstone Crystals
7. Speed Freak | craft-detect | 4 transfer node Speed upgrades | Logistics II | Stack Upgrade
8. Logic Gates | craft-detect | 5 `projectred-integration:gate` (any meta) | Logic I | screwdriver
9. Let There Be Light | submit | 16 `projectred-illumination:lamp` (any colour) | Logic I | glowstone
10. Wireless | craft-detect | Wireless Transmitter + Receiver (wrcbe) | Logic II | REP
11. Hello World | craft-detect | 1 CC Computer | Logic II | floppy disk
12. Monitor Wall | submit | 6 Advanced Monitors | Logic II | gold block
13. Turtle Power | craft-detect | 1 Mining Turtle (NBT pickaxe upgrade) | Logic III | Ender Modem
14. Shared Storage | craft-detect | Ender Chest + Ender Tank | Logistics III | Ender Pouch
15. Keep It Loaded | craft-detect | 1 Weirding Gadget | Logistics III | (no reward; remind players about server load)
16. Machine Shop | craft-detect | XU2 Machine Block + Enchanter (`extrautils2:machine` NBT Type) | XU2 I | Enchanted Ingots
17. Taste the Power | craft-detect | Culinary Generator (NBT) | XU2 I | HarvestCraft food crate
18. Into the Dark | visit | dimension -11325 | XU2 II | torches + potion of night vision
19. Wings of Chicken | obtain | `extrautils2:chickenring:0` | XU2 II | feathers
20. Earn Your Wings | obtain | any `extrautils2:angelring` (base from loot) | XU2 III | Bat Wings
21. Quantum Mining | craft-detect | `extrautils2:quarry` + 6 `extrautils2:quarryproxy` | XU2 III | Biome Marker
22. Opinium I to IV | obtain | `extrautils2:opinium:0`, then `:2`, `:4` | XU2 III | XP
23. Generator Spectrum | craft-detect | all 16 XU2 generator types (NBT match each) | XU2 IV | 1 Netherstar
24. **(Extreme)** Taste the Rainbow | milestone-checkbox | Rainbow Generator built and producing (needs all 16 generators fuelled at once: Wither farm for the Netherstar Generator, Ender Dragon respawns for dragon's breath, a potion brewing line, a HarvestCraft food line, pink wool) | Endgame | title/trophy
25. **(Extreme)** Perfection | submit | 4 `extrautils2:opinium:8` (chain: each core needs the previous tier plus tier materials, eight times over, unverified) | Endgame | Kikoku
26. **(Extreme)** Fire Axe | craft-detect | 1 Fire Axe (3 Perfected Opinium Cores) | Endgame | none needed
27. **(Extreme)** Star Power | submit | 32 nether stars into the Netherstar Generator line (checkbox) or submit 16 nether stars | Endgame | YABBA star upgrade
28. **(Extreme)** Gargantuan | milestone-checkbox | a Demonically Gargantuan Drum filled with 65,536 buckets of one fluid (e.g. oil from BuildCraft refinery or Thermal fluid) | Endgame | trophy

## 6. Suggested CraftTweaker gate recipes
1. CC: Tweaked Advanced Computer: add ProjectRed silicon chips (energized silicon chip) to the recipe. Ties logic mods together. Risk: low, placed computers keep working; check silicon is craftable without Exploration.
2. Quantum Quarry: add a late-game component from another mod (e.g. Galacticraft tier 3 heavy plate or an AE2 component). Risk: low if nobody has built one yet.
3. Rainbow Generator: add a Thermal or IC2 endgame item (e.g. IC2 iridium plate). Risk: low.
4. Weirding Gadget: require a mid-game material (e.g. Thermal Signalum or a Resonating Redstone Crystal) to slow chunk-loader spam. Risk: low, existing gadgets keep working.
5. Opinium Core (Perfected): optionally add one item from each tech ladder (e.g. a Draconium-free Extreme Reactors part, or Railcraft steel) to make the final core a "pack master" item. Risk: low.

## 7. Pitfalls
- **Angel Rings:** the pack removes all six normal recipes (`Recipe Fixes.zs`). Base ring `extrautils2:angelring:0` is loot only (tooltip "You can find this in dungeons as loot!"; which loot tables include it is unverified). Variants: `:1` Feather = base + 4 feathers + 2 Natura Cotton; `:2` Butterfly = `:1` + DimDoors Pink Altered Fabric (shapeless); `:3` Demon = base + 2 Withered Ribs + 2 red wool; `:4` Golden = base + 4 CQR Golden Feathers; `:5` Bat = base + 4 Reliquary Bat Wings; any variant + WeaponMod diamond knife reverts to `:0` (the knife is consumed). The original removed recipe needed a bat and a ghast in lassos plus the Squid Ring.
- **Chicken Wing Ring:** needs a vanilla chicken in a Golden Lasso. Animania replaces vanilla animals, so the pack tooltip says to buy a vanilla egg at the HarvestCraft market.
- **ProjectRed Teleposer** recipe removed; never require `projectred-expansion:machine2:7`.
- **Placebo "Fast Shapeless Recipes" must stay false** (ProjectRed Project Bench crash).
- **YABBA dupe:** picking up any barrel or antibarrel also drops a spare empty barrel. Antibarrels have no size limit and a full one can crash clients. Chest Transporter was removed because of a barrel dupe.
- **Indexer:** it builds a snapshot of every inventory on its pipe network. On big networks it is heavy on memory and server ticks (exact cause unverified). Do not require Indexers in quests beyond a small one.
- **Chunk loaders** (Weirding Gadget, XU2 Chunk Loading Ward) keep chunks and dimensions in memory; the owner is already reducing permanent loaders.
- **Grid Power is per player/team**, and quest mods cannot read GP or "generator running" states: use checkbox quests for those. XU2 machines and generators share `extrautils2:machine` and differ only by NBT `Type`, so detection needs NBT matching. CC turtles/pocket computers carry upgrades in NBT.
- Ender Storage frequencies (and wireless redstone channels) are global: anyone can open a colour combo unless it is made personal (diamond). Griefing risk on multiplayer.
- ProjectRed frames (Relocation) can move tile entities; the old duplication bug is fixed in this version, but avoid quests built around moving machines.
- ProjectRed big routed pipe networks drop FPS; the Auto Crafting Bench does not wear down crafting tools (IC2 cutters).
- CC: Tweaked HTTP API: check its config on the server (unverified default rules).

## Open checks
- XU2 metas for `ingredients`, `passivegenerator`, `teleporter`; recipes for Transfer Nodes, Indexer, Quantum Quarry, Deep Dark Portal, Machine Block, generators, Opinium tiers, Kikoku.
- Ids for Ender Storage, WR-CBE, ProjectRed, CC: Tweaked, YABBA, Iron Chests, Weirding Gadget recipes.
- Whether electrotine (Exploration module) is obtainable elsewhere; which ProjectRed Expansion machines are craftable.
- Loot tables that actually contain the base Angel Ring.
