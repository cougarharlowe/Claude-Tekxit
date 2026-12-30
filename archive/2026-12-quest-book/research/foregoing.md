# Research: Industrial Foregoing group (IF 1.12.13 + IF Patcher, Tesla Core Lib, GunpowderLib; Integration Foregoing 1.11; Simply Jetpacks 2 2.2.20.0; OpenBlocks Reopened 1.8.3.1)

DRAFT 1. IF facts below were verified from the IF jar (recipe JSONs, lang, bytecode constants). Simply Jetpacks 2, OpenBlocks and Integration Foregoing parts are from memory and marked "(unverified)". A later rewrite will replace them.

## 1. Role in the pack
- **Industrial Foregoing (IF)** is MFR-style automation. Early to mid game: latex to plastic, farms, mob farms, bio power and Black Hole storage. Late game: the **Laser Drill void-ore miner** and **3x ore processing** (Washing Factory, Fermentation Station, Fluid Sieving Machine). Machines use RF/FE and do not auto-eject or pull, so they need Transfer Addons or pipes.
- **Simply Jetpacks 2** adds jetpacks and fluxpacks in Thermal and Ender IO tiers. XU2 angel rings are loot-only in this pack (Recipe Fixes.zs), so jetpacks are the main craftable flight. That makes them a strong mid and late reward or goal.
- **OpenBlocks Reopened** is utility: elevators, tanks, XP handling (drain, shower, bottler, auto anvil and enchanter), graves, hang glider, vacuum hopper, block breaker and placer, trophies. Early to mid game.
- **Integration Foregoing** is IF compat with other mods (unverified).

World census (`census-live.json`) shows these IF tiles: tree_fluid_extractor 34, latex_processing_unit 5, ore_washer 16, ore_fermenter 16, ore_sieve 17, black_hole_tank 7, black_hole_unit 2, black_hole_controller_reworked 1, mob_slaughter_factory 2, crop_sower 1, crop_recolector 1, dye_mixer 1. There is **no laser base or laser drill yet**. OpenBlocks tiles: block_placer 8, elevator_rotating 2, trophy 1, grave 8 (spread over 3 dimensions).

## 2. Progression ladder (IF)
Frame rule (verified): every IF machine recipe has up to 3 variants. The centre item is `teslacorelib:machine_case`, `thermalexpansion:frame:0` (TE Machine Frame) or `enderio:item_material:0` (EIO Simple Machine Chassis). IF config `useOriginalFrames`, `useTEFrames` and `useEnderIOFrames` all default to true. The pack's own IF config was not checked (unverified).
Power defaults (config `machines.<name>`): energyBuffer 50,000 RF, plus energyForWork and energyRate per machine.

**IF-0, no machine case.** Tree Fluid Extractor `industrialforegoing:tree_fluid_extractor` = 6 stone + redstone + furnace + gearIron. Place it facing a log: it makes Latex and slowly eats the log. It also accepts `ic2:rubber_wood`, `techreborn:rubber_log` and `logWood`.
**IF-1, plastic.** Latex Processing Unit `industrialforegoing:latex_processing_unit` = 4 iron ingot + redstone + 2 furnace + gearIron + frame. 75 mB latex + 1000 mB water gives 1 Tiny Dry Rubber `industrialforegoing:tinydryrubber`. 9 of those craft into Dry Rubber `industrialforegoing:dryrubber`, which smelts into Plastic `industrialforegoing:plastic`. So **1 plastic = 675 mB latex + 9 B water**.
**IF-2, plastic machines.**
- Farming: Plant Sower `crop_sower`, Plant Gatherer `crop_recolector` (makes Sludge), Plant Fertilizer `crop_enrich_material_injector`, Sludge Refiner, Sewage Composter.
- Animals: Animal Feeder `animal_stock_increaser`, Animal Grower `animal_growth_increaser`, Rancher `animal_resource_harvester`, Animal Sewer `animal_byproduct_recolector`.
- Mobs: Mob Slaughter Factory `mob_slaughter_factory` makes Liquid Meat and Pink Slime fluid. Mob Crusher `mob_relocator` kills like a player and turns XP into Essence. Mob Imprisonment Tool `mob_imprisonment_tool` = 4 plastic + ghast tear. Mob Duplicator `mob_duplicator` uses Essence.
- Power: Bioreactor makes up to 1440 mB biofuel per cycle when fed 9 different items. Biofuel Generator gives 160 RF/t, 640k RF per bucket. Protein Reactor and Protein Generator give 320 RF/t, 1.28M RF per bucket; the Protein Generator recipe consumes a Biofuel Generator. Petrified Fuel Generator burns solid fuel.
- Storage: Black Hole Unit `black_hole_unit` = 3 plastic + 2 ender eye + ender pearl + 2 chest + frame, holds 2,147,483,647 items. Black Hole Tank `black_hole_tank` is the same recipe with 2 buckets and holds 2,147,483,647 mB.
- Range Addon `range_addon:0-11` = 6 tier material + 2 plastic + glass pane. Tiers in order: cobble, lapis, iron, TIER3 (Tin), TIER4 (Copper), TIER5 (Bronze), TIER6 (Silver), gold, quartz, diamond, TIER10 (Platinum), emerald. With TF present the conditional constants win (likely), so the tiers use TF metals.
**IF-3, Pink Slime.** Pour Pink Slime fluid into the world to spawn a Pink Slime mob, which drops 0-2 `industrialforegoing:pink_slime` (looting adds more). Fluid Sieving Machine `ore_sieve` = 2 plastic + pink slime + 3 iron bars + 2 gearGold + frame. **Pink Slime Ingot** `industrialforegoing:pink_slime_ingot` = 2000 mB Pink Slime fluid + 1 iron ingot, made **in the Sieve**. Laser Lens `laser_lens:0-15` = 4 pink slime + stained glass pane of the lens colour. The inverted lens uses 4 iron ingots instead.
**IF-3, ore tripling (verified).**
- Washing Factory `ore_washer` (2 pink slime ingot, 2 plastic, meat feeder, 2 conveyor, gearDiamond, frame; 8000 RF per op at 60 RF/t): 1 ore + 200 mB Liquid Meat gives 150 mB Raw Ore Meat.
- Fermentation Station `ore_fermenter` (4 iron bars, 3 logs, gearIron, frame; 1000 RF at 40 RF/t): 1 mB becomes 2 mB, so 150 mB becomes 300 mB Fermented Ore Meat. It needs a hot source below (lava, fire or magma) and a cold source on a side (ice or a cold fluid).
- Fluid Sieving Machine (2000 RF at 40 RF/t): 100 mB fermented ore meat + 1 sand gives 1 dust.
- Net result: **1 ore = 3 dusts**, at a cost of 200 mB meat and 3 sand. It works for every `oreX` that has a `dustX`.
**IF-4, endgame.**
- Laser Base `laser_base` = 2 plastic + 2 glowstone + 2 gearGold + 2 gearDiamond + frame. Laser Drill `laser_drill` = 2 plastic + white lens + 2 clear glass + glowstone + 2 gearDiamond + frame.
- Each drill sits 2 blocks from the base (one gap) and faces it. One drill op costs 3000 RF at 100 RF/t and adds 1 work. The base needs 100 work per ore (config `workNeeded`), so **about 300,000 RF per ore**. Four drills give about 1 ore every 37 s; Tesla Core Lib speed and energy upgrades make it faster.
- The ore is picked by the base's GUI **Depth** setting (0-255) and the **biome at the base**. Each matching lens adds +5 weight (`lenseChanceIncrease`); an inverted lens subtracts 5. Biome `minecraft:hell` is the Nether and `minecraft:sky` is the End.
- Black Hole Controller v2 `black_hole_controller_reworked` = 4 plastic + diamond block + 2 pink slime ingot + ender chest + frame. It links 12 BHU/BHT.
- Fortune Addon = 6 emerald + 2 plastic + pink slime ingot, then enchant it with Fortune. Energy Field Addon = 4 redstone + 4 pink slime ingot + diamond range addon. Energy Field Provider. Wither Builder `wither_builder` needs a nether star.
- **Infinity Drill** `industrialforegoing:infinity_drill` = laser drill + black hole tank + 2 pink slime ingot + 2 iron block + diamond block. Its tier comes from stored RF: Poor 0, Common 4M (3x3), Uncommon 16M, Rare 80M, Epic 480M, Legendary 3.36B. Artifact is Long.MAX, which is impossible.

**Simply Jetpacks 2 (unverified).** Thermal line: Leadstone, Hardened, Reinforced, Resonant, then Flux-Infused JetPlate (needs Redstone Arsenal). EIO line: Conductive Iron, Electrical Steel, Dark Steel, then Dark Soularium JetPlate. There are TE and EIO fluxpacks, and armor plating makes armored variants.
**OpenBlocks (ids partly verified).** `openblocks:xp_shower` is confirmed by the pack CT script. From the census: `openblocks:elevator_rotating`, `openblocks:trophy`, `openblocks:grave`, `openblocks:block_placer`. Others (unverified): `elevator`, `tank`, `xp_drain`, `xp_bottler`, `auto_anvil`, `auto_enchantment_table`, `vacuum_hopper`, `sponge`, `block_breaker`, `hang_glider`, `luggage`.

## 3. Hard/expensive items
1. Infinity Drill at Legendary (3.36B RF stored) or Epic (480M).
2. A full laser array: base, 4 drills and 16 lenses (64 pink slime). It needs about 300k RF per ore, so plan for 2k+ RF/t.
3. Pink Slime Ingots: 2000 mB pink slime each, from a Slaughter Factory mob farm plus the Sieve.
4. Black Hole Controller v2 with 12 Black Hole Units.
5. Washing Factory: it needs pink slime ingots, a diamond gear and conveyors.
6. Wither Builder: a nether star, then a Wither kill loop.
7. Fortune Addon: 6 emerald plus a Fortune III book.
8. Enchantment Applicator: 3 anvils. Enchantment Factory: 3 buckets of Essence per level-30 enchant.
9. Top jetpack tiers (unverified).

## 4. Cross-mod hooks
- Inputs: oredict gearIron, gearGold and gearDiamond (TF, BuildCraft and Tesla Core Lib make them); TE frame or EIO chassis; TF ingots for range addons; nether star.
- Fluid dictionary (verified): IF converts essence, xpjuice (OpenBlocks and EIO XP) and experience into each other.
- Laser drill ore table includes TF Cu, Sn, Ag, Pb, Al, Ni and Pt, **oreIridium (End biome only)**, **oreYellorium (Extreme Reactors)**, oreUranium, oreCobalt and oreArdite (Nether), plus vanilla ores.
- Ore multipliers overlap: TE Pulverizer (2x), IC2 Macerator (2x), EIO SAG Mill, Railcraft Rock Crusher, Tinkers smeltery and IF fluid chain (3x). Suggestion: TE Pulverizer is the canonical early step, and the IF chain is the mid or late tier because the world already has 16-17 of each machine.

## 5. Quest ideas (draft; see rewrite)
(see final version)

## 6. Suggested CraftTweaker gates (draft)
1. Remove the `teslacorelib:machine_case` recipe so IF must use a TE frame or EIO chassis. Check in JEI first that those variants exist.
2. Laser Drill: add AE2 Engineering Processor `appliedenergistics2:material:24` (unverified).
3. Infinity Drill: swap the iron blocks for Enderium blocks `thermalfoundation:storage_alloy:7` (unverified).

## 7. Pitfalls
- XP Shower must not go on a tank top or bottom (pack tooltip).
- Laser setup and base depth cannot be detected by a quest, so use a checkbox.
- Artifact drill tier is impossible.
- The Fermentation Station needs a hot block below and a cold block on a side.
- Machines do not auto-output.

## Open checks
SJ2 ids and recipes; OpenBlocks ids and recipes; Integration Foregoing content; Tesla Core Lib machine case recipe; IF Patcher fixes; pack IF config (frames, laser ore JSON).
