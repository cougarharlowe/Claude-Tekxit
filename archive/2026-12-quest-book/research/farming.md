# Farming, Food, Animals & Colonies (DRAFT 1, verification pass pending)

Group: Pam's HarvestCraft 1.12.2zg, Growthcraft 4.2.0, Animania 2.0.3.28 (base/extra/farm), MineColonies 0.11.841, Chococraft 3.1.415, Natura Legacy 4.5.0, Oreberries 0.5.0, Lemonskin 4.0.0.
Sources: HarvestCraft and Growthcraft jars unpacked and read (recipe JSONs, lang, class constant pools); pack CT scripts. Ids not read from a jar are marked (unverified).

## 1. Role in the pack
- HarvestCraft is the food backbone: about 80 crops (6 wild gardens), about 60 fruit trees, 8 kitchen tools, 9 unpowered utility blocks, about 1,290 recipes. Early game it is survival food; mid game it adds bees, presser, grinder and traps; late game its top-tier meals (15+ raw inputs, 4-6 crafting levels deep) are the best "automate everything" food submission targets.
- Growthcraft is slow, unpowered processing (brew kettle, ferment barrel, culture jar, cheese vat/press, churn, pancheon, bee box). It is the mid-game "process and patience" layer: biome-specific yeasts, aged cheeses, modified boozes.
- Animania supplies realistic livestock products, MineColonies is an NPC automation layer (huts levels 1-5), Chococraft gives mounts, Natura gives Nether woods and materials (the pack's angel ring uses `natura:materials:3`), Oreberries gives renewable ore nuggets from dark caves. Lemonskin only shows food/saturation tooltips; the pack has NO food-variety mechanic, so variety has to come from the quests.

## 2. Progression ladder
F0 Forager (no power)
- Gardens (wild, drop crops): `harvestcraft:aridgarden`, `frostgarden`, `tropicalgarden`, `windygarden`, `shadedgarden`, `soggygarden`.
- Kitchen tools (crafting-grid tools, returned after crafting): Pot `harvestcraft:potitem` (bricks + stick), Skillet `skilletitem`, Saucepan `saucepanitem`, Bakeware `bakewareitem` (8 bricks), Cutting Board `cuttingboarditem`, Mortar and Pestle `mortarandpestleitem`, Mixing Bowl `mixingbowlitem`, Juicer `juiceritem`.
- Fresh Water `harvestcraft:freshwateritem`: 8 per water bucket (pack CT). Fresh Milk `freshmilkitem`: 8 per milk bucket, or Juicer + almond gives 8 with no animal. Salt `harvestcraft:saltitem` = Pot + 1 fresh water.
- Oreberry bushes in dark caves give iron/gold/copper/tin/aluminium berries (ids unverified).
- Unlock for F1: iron, bricks, emeralds.

F1 Kitchen machines (no power, iron age)
- Presser `harvestcraft:presser` (6 iron + 2 pistons): juices, olive/sesame oil, honeycomb to honey, waxcomb to pressed wax, soybean to tofu/soy milk, almond to fresh milk, coconut milk.
- Grinder `harvestcraft:grinder` (iron, iron sword, repeater): raw meats to ground meats, grains/nuts to flour, peppercorn/nutmeg/cinnamon to spices, baits.
- Water Filter `harvestcraft:waterfilter` (8 iron bars + stone): woven cotton to fresh water + salt. Well `harvestcraft:well` (6 iron + 3 stone).
- Apiary `harvestcraft:apiary` (planks + 3 item frames) with Queen Bee `queenbeeitem` (= grub + royal jelly, from wild `harvestcraft:beehive`): waxcomb, honeycomb, grubs.
- Traps (meat and fish with NO animal entities): Ground Trap `harvestcraft:groundtrap` (grain/fruit/veggie bait to turkey/duck/venison etc.), Water Trap `harvestcraft:watertrap` (fish trap bait to about 30 fish species).
- Market `harvestcraft:market` (emerald): buys vanilla spawn eggs (pig, sheep, cow, chicken, horse, llama, ocelot, wolf, rabbit), saplings, seeds, bone meal, lead, name tag, queen bee. Shipping Bin `harvestcraft:shippingbin`: sells crops/fish/meat/bee goods for emeralds.
- Growthcraft basics: Fruit Press `growthcraft_cellar:fruit_press`, Brew Kettle `growthcraft_cellar:brew_kettle` (= cauldron; heat source below), Ferment Barrel `growthcraft_cellar:ferment_barrel` (6 iron + 3 planks), Culture Jar `growthcraft_cellar:culture_jar`, Barrel Tap `growthcraft_cellar:barrel_tap`, Bee Box `growthcraft_bees:beebox`, Churn `growthcraft_milk:churn`, Pancheon `growthcraft_milk:pancheon` (5 clay), Cheese Vat `growthcraft_milk:cheese_vat` (= brew kettle), Cheese Press `growthcraft_milk:cheese_press`, Cheese Cloth, Knife.

F2 Processes, livestock, colony start (mid game)
- Growthcraft fermentation: juice/wort into ferment barrel with Brewer's Yeast gives booze. Modifiers (from jar): Glowstone dust = Potent, Redstone = Extended, Ethereal Yeast = Hyper-extended (Ambrosia / Silken Nectar / Magical Mead), Bayanus Yeast + brew kettle = Fortified (Port Wine), Origin Yeast = Intoxicated. Yeasts form in Culture Jars by biome: Brewer's default, Lager in COLD, Ethereal in MAGICAL, Origin in MUSHROOM biomes.
- Growthcraft cheese: milk, pancheon (cream + skim milk), churn (butter + butter milk), cheese vat with rennet/starter culture plus a per-cheese additive (Cheddar: orange dye or pumpkin; Gouda: gray dye; Monterey: red dye; Provolone/Asiago: yellow dye; Parmesan: white dye; Emmentaler: wheat; Appenzeller: wine or cider; also Gorgonzola, Casu Marzu, Ricotta), then Cheese Press, then ageing/waxing, then Knife to slices. (Exact step order unverified.)
- Animania: breeds and products (milk per breed, cheese, eggs, wool, truffles). (ids unverified.)
- MineColonies: Supply Camp/Chest deployer, Town Hall, Builder, Citizen huts, Farmer + Field, Cook, Baker, Fisherman, Lumberjack, Miner, Warehouse + Deliveryman.
- Chococraft taming/breeding, Natura Nether woods (Nether trip).

F3 Powered automation (late)
- Crop automation through Thermal insolator, IF plant sower/gatherer, Ender IO farming station (other groups' machines); AE2 molecular assemblers autocraft HarvestCraft recipes (tools are container items).
- MineColonies level 5 huts, Smeltery/Crusher/Sifter/Composter/Florist as a resource layer.

F4 Feast factories (endgame): bulk top-tier meals, booze and cheese submissions (section 5).

## 3. Hard / expensive items
Top-tier meals (class `ItemPamTopTierFood`, give potion buffs). Crafting-tree size measured from the jar recipes:
- Timpano `harvestcraft:timpanoitem`: 19 crafts, 5 levels (dough, spaghetti and meatballs, pasta, butter, deviled egg, mayo, mustard, salt, sausage).
- Thankful Dinner `thankfuldinneritem`: 17 crafts, 13 raw inputs (turkey, mashed potatoes, sweet potato pie, cranberry jelly, corn, veggie, toast).
- Gourmet Venison Burger `gourmetvenisonburgeritem`: 17 crafts, 16 raw inputs. Gourmet Beef Burger `gourmetbeefburgeritem`: 14 crafts, 15 raw inputs.
- Southern Style Breakfast `southernstylebreakfastitem` (17 crafts), Fried Feast `friedfeastitem`, Corned Beef Breakfast `cornedbeefbreakfastitem` (16 raw inputs), Weekend Picnic `weekendpicnicitem`, Meat Feast Pizza `meatfeastpizzaitem`, Deluxe Chicken Curry `deluxechickencurryitem` (15 raw inputs), Korean Dinner `koreandinneritem`, Bento Box `bentoboxitem`, Delighted Meal `delightedmealitem` (6 levels deep).
- Netherstar on Toast `harvestcraft:netherstartoastitem`: cutting board + toast + butter + nether star.
- Miner's Stew `harvestcraft:minerstewitem`: pot + iron ingot + gold ingot + redstone + lapis + diamond + coal + flint + rotten flesh.
- Growthcraft: Ambrosia / Silken Nectar / Magical Mead (need Ethereal Yeast from a MAGICAL biome), Port Wine (Bayanus yeast), aged cheese wheels.
- MineColonies: Town Hall and all huts at level 5 (thousands of blocks requested by builders).
- Chococraft top-tier chocobo colours (multi-generation breeding; unverified).

## 4. Cross-mod hooks
- Inputs: iron/bricks/emeralds (machines, market), glowstone/redstone (booze modifiers), dyes (cheese), nether stars (Wither), diamonds/ores (Miner's Stew), machine crop/animal automation from Thermal, IF, Ender IO, AE2.
- Outputs: fresh water, salt, flour, honey (the pack adds `futuremc:honey_bottle` to `foodHoneydrop`, `listAllsugar`, `dropHoney`), beeswax (HC Hardened Leather), cotton/string, Natura woods and materials, oreberry nuggets into Thermal/Tinkers smelting, food into XU2 Culinary Generator and Botania Gourmaryllis (unverified).
- Duplicates: salt (HC salt, Growthcraft rock salt `growthcraft:salt`), milk (vanilla, HC fresh milk, Growthcraft milk fluid, Animania breed milks), cheese (HC cheese, Growthcraft cheeses, Animania wheels), honey (HC, Growthcraft, FutureMC), grapes/rice/apples (HC and Growthcraft), fish traps (HC water trap, Growthcraft fishtrap), barley/cotton/berries (HC and Natura). Canonical: HarvestCraft oredict items for meals; Growthcraft only for booze and aged cheese.

## 5. Quest ideas (draft; see final version)
## 6. CraftTweaker gates (draft; see final version)
## 7. Pitfalls (draft)
- Fresh water: the jar has `freshwateritem` x8 from `listAllwater`, a dupe loop; the pack CT removes all fresh-water recipes and re-adds water bucket to 8. Do not re-add it.
- Animania lag: the world already has about 12,700 Animania animals. No quest may require breeding or holding many animals.
- MineColonies herder huts need vanilla animals (pack tooltips point to the HarvestCraft Market eggs).
- Colony level, hut level, and multiblock state are not detectable by a quest mod; use checkboxes.

## Open checks
- Animania item ids (only the farm jar was uploaded), Chococraft/Natura/Oreberries ids, `natura:materials:3` identity, Thermal/IF compat with HarvestCraft, Growthcraft booze bottle ids.
