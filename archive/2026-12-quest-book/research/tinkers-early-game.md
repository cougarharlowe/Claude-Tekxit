# Tinkers' Antique + early game (Chapters 1-2: "Stone Age", "Smeltery / Bronze Age")

Scope: Tinkers' Antique 2.13.0.209 + Mantle 1.3.3.55, Tinkers' Addons 1.0.7, Future MC 0.2.21, Chisel/CTM, vanilla progression, and convenience mods (HT's TreeChop, Carry On, Quark RotN, Backpack, Iron Chest netherite fork).
Sources: jar inspection (lang files, javap of classes, recipe JSON) = verified. Anything else comes from mod knowledge and is marked "(unverified)". Config values are the jar DEFAULTS; the server's `config/tconstruct.cfg` may differ (see Open checks).

## 1. Role in the pack

Tinkers' Antique is a maintained fork of Tinkers' Construct 2.13 that keeps modid `tconstruct` (verified, mcmod.info), so every TConstruct id and every placed block in the 2021 world is unchanged (live census: 1 smeltery controller + 179 smeltery parts, 2 tool forges, 3 casting tables, 2 basins). It is the pack's first "machine": a power-free multiblock that doubles ores (2 ingots per ore), makes the first alloys, casts ingots/plates/gears for other mods, and builds the modular tools that carry players to the Nether and to cobalt. Future MC and vanilla milestones (Nether, enchanting, End, Wither) frame Chapters 1-3; TreeChop, Carry On, Backpack, Iron Chest, Chisel and Quark give cheap convenience quests. Mostly early game, with a few endgame "monument" sinks (manyullyn/knightslime/alumite blocks, netherite).

What Antique adds over TConstruct (verified unless marked):
- Built-in common metals (config `registerAllCommonMetals`, default true): ores `tconstruct:common_ore` 0 copper / 1 tin / 2 aluminum (worldgen default on: copper 8/chunk y20-60, tin 8/chunk y0-40, aluminum 8/chunk y0-64); ingots `tconstruct:common_ingots`, nuggets `tconstruct:common_nuggets`, blocks `tconstruct:common_metal`, all 0 copper / 1 tin / 2 aluminum / 3 bronze / 4 steel.
- Alumite (TiC 1 throwback): ingot `tconstruct:ingots:6`, nugget `tconstruct:nuggets:6`, block `tconstruct:metal:7`, fluid `alumite`; alloy and tool material.
- Steel without machines (config `steelAlloy`, default true): pour Blazin' Blood on an iron ingot on a casting table (100 mB) or on an iron block (900 mB) -> `tconstruct:common_ingots:4` / `tconstruct:common_metal:4`. Blazin' Blood comes from melting live blazes in the smeltery (20 mB per damage tick, default entity-melting list).
- Obsidian alloy (config `obsidianAlloy`, default true) and a molten-clay alloy (see Tier 1).
- Extra content: blood/magma/pink slime, Coagulated Blood, Venom fluid, Bloody/Venomous/Blazin' Bones, graveyard/consecrated soil, mud bricks, brownstone, dried clay, wooden hopper, stone torch/ladder, slime channels, item/drying racks, new tools Dagger, Cutlass, Battleaxe, part Full Guard, tool materials Aluminum Brass, Alumite, Bloody Bone, Magma Slimevine/Slimeleaf, mobs Sky Slime `tconstruct:blueslime` and Squire Slime `tconstruct:purpleslime`.
- Config defaults: `addFlintRecipe` (3 gravel -> 1 flint) on, `addLeatherDryingRecipe` on, `oreToIngotRatio` 2.0, `netherOresMiningLevel` 4, slime islands 1 per 730 chunks (surface dims), Nether magma islands 1 per 100 chunks, slime pools off, `craftCastableMaterials` off (metal parts must be cast).
- Mantle is only the library (book, module loader); no quest content.

## 2. Progression ladder

### Tier 0 - Stone Age (Ch.1, no power)
- Vanilla: crafting table, wood/stone tools, `minecraft:furnace`, flint (gravel, or Antique 3 gravel -> 1 flint).
- Tinkers tables (metas unverified): Crafting Station `tconstruct:tooltables:0`, Stencil Table `:1`, Part Builder `:2`, Tool Station `:3`, Pattern Chest `:4`, Part Chest `:5`; Blank Pattern `tconstruct:pattern`; book "Materials and You" `tconstruct:book` (given on first join, `spawnWithBook` default true).
- Part-builder materials: wood, stone, flint, bone, cactus, paper, sponge, later netherrack/end stone/prismarine/blaze rod. Mining levels (TiC convention, unverified per material): Stone(0) < Iron(1) < Diamond(2) < Obsidian(3) < Cobalt(4). A flint/stone pick mines iron.
- Tools (`tconstruct:<name>`, names verified): pickaxe, shovel, hatchet, mattock, kama, broadsword, longsword, rapier, frypan, battlesign, dagger, cutlass, shortbow, arrow, shuriken.
- Convenience: TreeChop, Carry On, Backpack, Iron Chest, Chisel (see section 4/5).
- Unlocks next tier: iron + clay/sand/gravel for grout.

### Tier 1 - Smeltery Age (Ch.2, lava fuel, no RF)
- Grout `tconstruct:soil:0` (clay + sand + gravel, recipe JSON `grout.json`/`grout_simple.json`, counts unverified) -> smelt -> Seared Brick `tconstruct:materials:0` -> Seared Bricks block `tconstruct:seared:3` (seared metas: 0 stone, 1 cobble, 2 paver, 3 brick, 4 cracked, 5 fancy, 6 square, 7 road, 8 creeper, 9 triangle, 10 small, 11 tile).
- Multiblock parts (ids verified): Smeltery Controller `tconstruct:smeltery_controller`, Seared Drain `tconstruct:smeltery_io:0`, Seared Tank `tconstruct:seared_tank:0` (gauge `:1`, window `:2`), Seared Glass `tconstruct:seared_glass`, Seared Ladder `tconstruct:seared_ladder`, Faucet `tconstruct:faucet`, Casting Channel `tconstruct:channel`, Casting Table `tconstruct:casting:0`, Casting Basin `tconstruct:casting:1`.
- Fuel: lava in a seared tank that is part of the wall (other fuels unverified).
- Ore doubling: any `ore*` melts to 288 mB = 2 ingots (`oreToIngotRatio` 2.0). Also handled by prefix (amounts unverified): `oreNether*` (Basic Nether Ores / Netherending Ores), `orePoor`, `denseore`, `oreNugget`, `dust`, `nugget`, `block`, `plate`, `gear`.
- Casts (verified items): `tconstruct:cast` (tool-part casts, NBT), `tconstruct:cast_custom` ingot/nugget/gem/plate/gear (metas 0-4 by registration order, unverified), single-use `tconstruct:clay_cast` (`enableClayCasts` on). Casts are made by pouring gold (or alubrass/brass, unverified) over a part.
- Alloys (bytecode-verified ratios, mB):

| Alloy | Inputs -> output | Notes |
|---|---|---|
| Bronze | 3 copper + 1 tin -> 4 | first alloy, Ch.2 headline |
| Aluminum Brass | 3 aluminum + 1 copper -> 4 | `tconstruct:ingots:5`, cast material |
| Electrum | 1 gold + 1 silver -> 2 | |
| Brass | 2 copper + 1 zinc -> 3 | no zinc in pack: inert |
| Pig Iron | 144 iron + 40 blood + 72 clay -> 144 | `tconstruct:ingots:4`; blood: rotten flesh = 40 mB |
| Knightslime | 72 iron + 125 purple slime + 144 seared stone -> 72 | `tconstruct:ingots:3`; per ingot: 1 iron, 1 purple slimeball (250 mB), 288 mB seared stone (4 cobble) |
| Manyullyn | 2 cobalt + 2 ardite -> 2 | `tconstruct:ingots:2`; 1 cobalt + 1 ardite ingot per ingot |
| Alumite (Antique) | 144 aluminum + 144 iron + 288 obsidian -> 144 | per ingot: aluminum + iron + 1 obsidian block |
| Obsidian (Antique) | 125 water + 125 lava -> 36 | 1 obsidian block (288 mB) = 1 B lava + 1 B water |
| Clay (Antique) | 250 water + 72 seared stone + 144 liquid dirt -> 144 | |

- Other fluids (verified): blood (rotten flesh 40 mB), venom (spider eye 40), blazin' blood (blazes), calcium/"notmilk" (bone 144), emerald and diamond (gem 666 mB), glass (sand 1000), seared stone (stone/cobble 72), liquid dirt (dirt 144), green/blue/purple slime (ball 250, congealed block 1000).
- Casting extras (verified): slimy dirt `tconstruct:slime_dirt:0/1/2` = dirt + 250 mB green/blue/purple slime on a table; Bloody Bone `tconstruct:materials:20` = bone + 250 blood; Venomous Bone `:21` = bone + 250 venom; Blazin' Bone `:22` = wither bone + 250 blazin' blood; Lavawood = planks + 250 lava; clear glass, glass panes, emerald/diamond gems and blocks.
- Side multiblocks: Seared Furnace `tconstruct:seared_furnace_controller` (basin-cast: furnace + 576 mB seared stone; bulk lava-fuelled furnace), Tinker Tank `tconstruct:tinker_tank_controller` (fluid storage).
- Tool Forge `tconstruct:toolforge` (Tool Station + seared bricks + metal blocks, recipe unverified): needed for large parts (hammer head, excavator head, broad axe head, large plate, tough binding, tough tool rod, scythe head, large sword blade) -> hammer, excavator, lumberaxe, scythe, cleaver, battleaxe, longbow, crossbow (exact tool list unverified).
- Unlocks next tier: bronze/iron tools, an Obsidian-level pick (molten obsidian cast head, or Diamond modifier), Nether access.

### Tier 2 - Nether metals and slime (Ch.2 end / Ch.3 start)
- Cobalt ore `tconstruct:ore:0`, Ardite ore `tconstruct:ore:1` (Nether, 20 attempts/chunk each, default on), mining level 4 "Cobalt" (`netherOresMiningLevel`). Ingots `tconstruct:ingots:0/1`, blocks `tconstruct:metal:0/1`; Manyullyn ingot `tconstruct:ingots:2`, block `tconstruct:metal:2`.
- Slime islands: blue (Sky Slime) and purple (Squire Slime) islands in the overworld sky, magma islands on Nether lava. Live census shows Sky Slimes in the overworld (84) and Twilight Forest (52), so islands also spawn in TF. Blocks: slime dirt `tconstruct:slime_dirt` 0 green/1 blue/2 purple/3 magma; slime grass `tconstruct:slime_grass` (dirt type vanilla/green/blue/purple/magma x foliage blue/purple/orange, meta formula unverified); saplings `tconstruct:slime_sapling` (blue/purple/magma, grow only on slimy soil); slimeballs `tconstruct:edible:1` blue, `:2` purple, `:3` blood, `:4` magma, `:5` pink; congealed blocks `tconstruct:slime_congealed:0-5`; slime blocks `tconstruct:slime:0-5` (green, blue, purple, blood, magma, pink).
- Purple slime is the Knightslime gate; Knightslime block `tconstruct:metal:3`, Pig Iron block `tconstruct:metal:4`, Alubrass block `tconstruct:metal:5`.
- Modifiers worth quests (`tconstruct:materials` metas verified): Reinforcement `:14`, Silky Cloth `:15`, Silky Jewel `:16` (Silktouch), Necrotic Bone `:17` (lifesteal, wither skeletons), Moss `:18` -> Mending Moss `:19` (right-click a bookshelf, costs 10 levels), Lava Crystal `:23` (Autosmelt), Expanders `:12`/`:13` (Width++/Height++), Creative Modifier `:50` (creative only). Others by vanilla items: redstone Haste, lapis Luck, quartz Sharp, diamond, emerald, blaze powder Fiery, consecrated soil `tconstruct:soil:4` Smite, Nether star Soulbound, Ender Dragon head Endearment (+1 modifier slot), cobweb Webbed, piston Knockback, glowstone Glowing.

### Tier 3 - Hand-off to steel (Ch.3, other agents' mods)
- Steel has FOUR routes in this pack: (1) pack CT script `Recipe Fixes.zs`: furnace-smelting `minecraft:iron_ingot` gives Thermal steel `thermalfoundation:material:160` and IC2C refined iron `ic2:itemmisc:53` converts to it (verified in the script); (2) Antique blazin'-blood casting -> `tconstruct:common_ingots:4`; (3) Railcraft blast furnace; (4) Thermal Induction Smelter. Route 1 makes steel a furnace product, so steel ingots cannot be a progression gate; gate Chapter 3 on structures and machines (Railcraft coke oven/blast furnace, Thermal Machine Frame, IC2C Macerator) instead.
- Bridge items from this chapter: smeltery-cast bronze/copper/tin gears and plates (Thermal machines/dynamos, IC2C), lava supply (Thermal Magma Crucible later feeds the smeltery), cast steel.

## 3. Hard / expensive items (endgame sinks for this group)

| Item | Rough raw cost | What must be automated in bulk |
|---|---|---|
| Manyullyn block `tconstruct:metal:2` | 9 cobalt + 9 ardite ingots = 4.5 + 4.5 Nether ores at 2x | Nether ore mining (quarry/miner in the Nether), smeltery item feed, drain -> basin casting |
| Knightslime block `tconstruct:metal:3` | 9 iron, 9 purple slimeballs (2.25 B purple slime), 2.6 B seared stone (36 cobble) | purple slime source (Squire Slimes on purple islands), cobble generator into smeltery |
| Alumite block `tconstruct:metal:7` | 9 aluminum + 9 iron + 9 obsidian blocks (9 B lava + 9 B water via alloy) | lava supply (pump / Magma Crucible), aluminum ore, smeltery automation |
| Tinkers steel block `tconstruct:common_metal:4` | 1 iron block + 900 mB blazin' blood (~45 blaze damage ticks) | blaze spawner (Soul Shards) killing into the smeltery, basin casting |
| Manyullyn hammer/excavator | ~27 ingots per large tool (part costs unverified) | as manyullyn block |
| Endearment modifier | Ender Dragon head (End city ship) | End exploration (not automatable) |
| Soulbound modifier | 1 Nether star per tool | Wither kills |
| Silky Jewel / Silktouch | gold, string, emerald (recipe unverified) | none |
| Beacon of Tinkers metal | 164 blocks for a full pyramid ("Can be used as a beacon base", verified tooltip) | everything above, x164 |
| Netherite (Future MC, ids unverified) | 4 ancient debris + 4 gold per ingot | Nether quarrying for ancient debris |

## 4. Cross-mod hooks

- Duplicate ores: copper/tin/aluminum come from Thermal Foundation, Tinkers' Antique (`tconstruct:common_ore`, if worldgen on), IC2 Classic, Gravel Ores, Basic Nether Ores, Netherending Ores and Oreberries (nuggets). UniDict + Instant Unify unify them. Antique's default `orePreference` is minecraft, tconstruct, thermalfoundation, ... so smeltery casts produce TINKERS ingots first. Quests should use ore-dictionary tasks (`ingotBronze`, `ingotCopper`) or the server config should move `thermalfoundation` to the top.
- Ore doubling: smeltery 2x (no power, Ch.2) vs Thermal Pulverizer, IC2C Macerator, EnderIO SAG Mill, Railcraft Rock Crusher (2x dust + byproducts, Ch.3+). Canonical: smeltery in Ch.2; cobalt and ardite stay smeltery-only (no pulverizer handles them, unverified).
- Alloying: smeltery vs Thermal Induction Smelter vs EnderIO Alloy Smelter. Canonical: bronze in the smeltery (Ch.2), invar/electrum/constantan/signalum in the Induction Smelter (Ch.3).
- Gears and plates: the gear cast and plate cast turn any molten metal into ore-dict gears/plates (Thermal `thermalfoundation:material:288` steel gear and `:352` steel plate are used by the pack CT script; other TF metas by pattern: 256+ gears, 320+ plates, unverified). Good bridge quest: "cast a bronze gear" -> Thermal machines.
- Fuel: smeltery needs lava; Thermal Magma Crucible (cobble/netherrack -> lava) and pumps automate it. Pyrotheum as fuel: unverified.
- Entity melting (verified defaults): blaze -> blazin' blood 20, iron golem -> iron 18, villager/evoker/vindicator/illusioner -> emerald 6, zombie pigman -> gold 10, slime -> green slime 25, skeletons -> calcium 20, spider -> venom 20, snow golem -> water 100, silverfish/guardian -> seared stone, Battle Towers golem -> seared stone 100. Soul Shards spawners + smeltery = metal/emerald farms.
- Steel overlap (see Tier 3). Canonical for quests: Railcraft blast furnace as the "Steel Age" milestone; the furnace route stays as the casual path.
- Storage overlap: Iron Chests, Future MC barrel (unverified), Quark variant chests, YABBA, Worse Barrels, Backpack, Ender Storage. Canonical early storage: Iron Chest upgrades (live census: 24 diamond, 22 crystal, 5 iron, 4 copper, 1 gold chest).
- Furnace overlap: vanilla furnace, Future MC blast furnace/smoker (unverified ids), Tinkers Seared Furnace, Thermal Redstone Furnace, IC2C furnaces. Canonical Ch.1: vanilla + Future MC blast furnace.
- Future MC honey: the pack CT adds `futuremc:honey_bottle` to HarvestCraft honey/sugar ore dicts (verified script), so bees feed the food chain.

## 5. Quest ideas

| # | Title | Type | Requirement (id x count) | Ch. | Reward |
|---|---|---|---|---|---|
| 1 | Timber! | checkbox | fell a tree with TreeChop; then obtain 16 `logWood` | 1 | 8 bread |
| 2 | Knapping | obtain | 8 `minecraft:flint` | 1 | 4 torches |
| 3 | Materials and You | obtain | `tconstruct:book` | 1 | XP |
| 4 | Pattern Work | craft | `tconstruct:tooltables:1` + 8 `tconstruct:pattern` | 1 | 8 patterns |
| 5 | Part Builder | craft | `tconstruct:tooltables:2` | 1 | 16 flint |
| 6 | Tool Station | craft | `tconstruct:tooltables:3` | 1 | XP |
| 7 | First Tinker Pick | obtain | `tconstruct:pickaxe` (ignore NBT) | 1 | 8 iron ingots |
| 8 | Pick It Up | checkbox | move a filled chest with Carry On | 1 | none |
| 9 | Bigger Chests | craft | `ironchest:iron_chest:0` (unverified meta) | 1 | 2 copper ingots |
| 10 | Pack It | craft | Backpack `backpack:backpack` (id unverified) | 1 | leather |
| 11 | Chiseled | craft | `chisel:chisel_iron` (unverified) | 1 | none |
| 12 | Iron Age | submit | 32 `ingotIron` | 1 | 16 clay balls |
| 13 | Grout | submit | 32 `tconstruct:soil:0` | 2 | lava bucket |
| 14 | Seared | obtain | 64 `tconstruct:materials:0` | 2 | 4 lava buckets |
| 15 | The Smeltery | craft | `tconstruct:smeltery_controller` + `tconstruct:smeltery_io:0` + `tconstruct:seared_tank:0` | 2 | 8 seared bricks |
| 16 | Pouring | craft | `tconstruct:faucet` + `tconstruct:casting:0` + `tconstruct:casting:1` | 2 | 4 gold ingots |
| 17 | Ingot Cast | obtain | ingot cast `tconstruct:cast_custom:0` (meta unverified) | 2 | XP |
| 18 | Ore Doubling | submit | 64 `ingotIron` + checkbox "melted from ore" | 2 | 16 gold ore |
| 19 | Bronze Age | submit | 32 `ingotBronze` | 2 | Thermal tin gear |
| 20 | Gearing Up | obtain | gear cast `tconstruct:cast_custom:4` + 4 `gearBronze` | 2 -> 3 bridge | Thermal machine frame |
| 21 | Pig Iron | submit | 9 `tconstruct:ingots:4` | 2 | bacon x16 |
| 22 | Tool Forge | craft | `tconstruct:toolforge` | 2 | 4 tough rods? (XP) |
| 23 | Hammer Time | obtain | `tconstruct:hammer` | 2 | 2 Reinforcements |
| 24 | Into the Nether | visit | dimension -1 | 2 | fire resistance potions |
| 25 | Obsidian Edge | obtain | `tconstruct:pick_head` NBT Material "obsidian" (contains-NBT match) | 2 | 2 obsidian |
| 26 | Blue and Gold | submit | 16 `tconstruct:ingots:0` + 16 `tconstruct:ingots:1` | 3 | lava crystal |
| 27 | Manyullyn | obtain | 9 `tconstruct:ingots:2` | 3 | Silky Jewel |
| 28 | Islands in the Sky | obtain | `tconstruct:slime_sapling:0` + `:1` | 2 | slime boots |
| 29 | Knight of Slime | submit | 18 `tconstruct:ingots:3` | 3 | 2 Reinforcements |
| 30 | Blazing Steel | obtain | `tconstruct:common_ingots:4` (Unify may convert it, see Pitfalls) | 3 | blaze rods |
| 31 | Withered | kill | `minecraft:wither` x1 | 3-4 | Necrotic Bones |
| 32 | The End | kill | `minecraft:ender_dragon` x1 | 4 | elytra-tier reward |

Extremely difficult (endgame, bulk automation):
- E1 "Manyullyn Monument": submit 64 `tconstruct:metal:2` = 576 manyullyn = 576 cobalt + 576 ardite ingots = 288 + 288 Nether ores. Chain: Nether quarry/miner (BuildCraft/IF) -> item pipe into smeltery controller (unverified that it accepts items) -> alloy -> drain -> casting basins (with output extraction) -> storage.
- E2 "Purple Reign": submit 64 `tconstruct:metal:3` = 576 knightslime = 576 iron + 144 B purple slime (576 purple slimeballs) + 166 B seared stone (2,304 cobble). Chain: Squire Slime farm on a purple island (or spawner) -> ball -> smeltery; cobble generator -> smeltery; iron from ore processing.
- E3 "Alumite Beacon": submit 164 `tconstruct:metal:7` then checkbox "beacon on a full alumite pyramid". 1,476 alumite = 1,476 aluminum + 1,476 iron + 1,476 obsidian blocks (1,476 B lava + 1,476 B water). Chain: lava pump/Magma Crucible + water -> smeltery obsidian alloy; aluminum ore processing; basin casting.
- E4 "Blazing Foundry": submit 64 `tconstruct:common_metal:4` (57.6 B blazin' blood at 20 mB/tick). Chain: Soul Shards blaze spawner over a smeltery -> drain -> basins pre-loaded with iron blocks (needs block insertion into basins). Use only if Unify does not convert Tinkers steel blocks.
- E5 "Netherite Hoard" (if enabled): submit 16 netherite blocks (Future MC id unverified) = 576 ancient debris + 576 gold.

## 6. Suggested CraftTweaker gate recipes

1. Thermal Machine Frame (`thermalexpansion:frame:0`, unverified) also requires 1 Seared Bricks block `tconstruct:seared:3` (or a smeltery-cast `gearBronze`). Why: forces Ch.2 smeltery before Thermal. Risk: low; placed machines are untouched.
2. Railcraft coke oven / blast furnace bricks need `tconstruct:materials:0` seared bricks. Why: links the smeltery to the Railcraft "Steel Age". Risk: low (ids are Railcraft agent's to confirm).
3. IC2C Macerator gets a cast bronze plate `plateBronze`. Why: puts the alloy step before electric ore doubling. Risk: low.
4. Do NOT remove the CT iron -> steel furnace recipe: IC2C recipes depend on it (refined iron was replaced by steel). If a steel gate is wanted, gate the structures instead.
5. Optional: Tool Forge needs a Bronze block (`blockBronze`) in place of one metal-block slot. Risk: low.

## 7. Pitfalls

- Modid is `tconstruct`, not `tinkersantique`; all ids are TConstruct ids.
- Common metals: Antique registers its own copper/tin/aluminum/bronze/steel and casts them first (`orePreference`); Unify mods may convert them. Prefer ore-dict quest tasks; check `registerAllCommonMetals`, `genCopper/genTin/genAluminum` and `orePreference` in the server config.
- Steel is a furnace product (pack CT): never gate on steel ingots.
- Smeltery formed/fuelled state, alloying, and "melted from ore" are not detectable: use craft/obtain of the controller plus a checkbox.
- Tinkers tools/parts carry materials in NBT: use "ignore NBT" for generic tools, "contains NBT" for a specific material.
- Entity melting kills players standing in the smeltery (death message "tried to create molten player"); warn on shared servers.
- Live census: 3,048 `tconstruct:shuriken` entities lie in overworld chunks (+1,400 Nether, 351 TF): projectiles only despawn while their chunk is loaded (`despawnProjectile` 1200 ticks). Lag note, not a quest blocker.
- Universal Tweaks Tinkers fixes overlap Antique's own fixes (homebrew plan: turn UT's toggles off).
- Future MC: the server log shows recipes naming DISABLED Future MC items (blue ice among them), so some features are off in this pack. Verify each Future MC id in game (`/ct hand`, HEI) before using it.
- Slime islands and ancient debris generate only in new chunks; the 2021 world has explored terrain. TF also has slime islands.
- Carry On can lift multiblock parts (smeltery, Railcraft tanks, reactor casings) and possibly spawners; check its blacklist before quests reward "move things".
- Items inside backpacks are not seen by inventory-scanning quests.
- Dungeon Tactics ore clusters cannot be melted in the smeltery (known-issues doc).

## Open checks

- Tinkers' Addons content and ids (not yet inspected).
- Future MC: exact ids and which features are enabled (blast furnace, smoker, smithing table, netherite, bees, barrel).
- Iron Chest netherite fork: netherite chest recipe and metas.
- Tinkers recipe JSONs (grout counts, controller, drain, tank, tool forge) and `tooltables` metas.
- Per-material mining levels (which head materials reach "Cobalt").
- Ids for Backpack, Chisel, Carry On, TreeChop, Quark RotN (no jars in uploads).
