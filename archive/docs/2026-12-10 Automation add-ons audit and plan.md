# Tekxit automation add-ons: audit and plan

Dec 10, 2026 · Cougar  Harlowe

## Short answer

Add IC2C Extras and AgriCraft: both passed the test copy on Dec 10. Crops++ is out: it crashed the test server at start because it is built for IC2 Experimental. Forestry is worth it only if you want bees and tree breeding; Industrial Foregoing already covers most of its farming.

| Mod | Verdict | Why |
| --- | --- | --- |
| IC2C Extras 1.4.8.8 | Add | Made for IC2 Classic, maintained (Mar 2026). Tree Tapper automates sticky resin; ore washing and centrifuge add ore stages. |
| AgriCraft Refitted 2.18.0 | Add | Maintained 1.12.2 fork of AgriCraft (May 2026). Genetics, mutations, irrigation, resource plants. |
| Crops++ 0.0.1 beta | Out | 2019 beta that only says "IC2". Crashed the test server at start: it is coded for IC2 Experimental. IC2 Classic's own JSON crops do the same job. |
| Forestry CE 5.8.2.424 | Optional, second wave | Bees, tree genetics, multifarms. Big new system that overlaps Industrial Foregoing farming. |
| Gravisuit Classic 1.0.8.5 | Add | IC2 Classic endgame gear: Gravitation Chestplate, Vajra, Gravitool. |
| Mystical Agriculture 1.7.5 | Optional | Resource seeds; its library (Cucumber 1.1.3) is already in the pack. Easy to overpower an automation pack. |
| Integrated Dynamics + Tunnels | Optional | Programmable logic and transport. Overlaps AE2, ComputerCraft and ProjectRed, which you have. |
| GregTech CEu, Mekanism, NuclearCraft | Not for this world | Each brings its own ore chain, power and world gen that fight IC2 Classic, Thermal and Extreme Reactors. |

Everything goes on the test copy first (backup, boot, check errors and recipes), then the real server, your Technic game and the friends' zip together. Your message "add ic2c extras and crops++ plus agricraft" is the download OK for those three; wave 1 was tested on the test copy on Dec 10. Anything else here needs its own typed line (section Install plan).

## What the real server already has

Four of the mods on your list are already in: Industrial Foregoing, Thermal Expansion, Ender IO and Advanced Solars Classic. The real server's mod list matches the test copy since go-live on Dec 9 (about 205 jars).

| Mod | In the pack? | Version | Note |
| --- | --- | --- | --- |
| IC2 Classic | Yes | 1.5.15 | Has its own crop system: crop sticks, 39 crops, Crop Harvester, Crop Library |
| Advanced Solars Classic | Yes | 1.0.8 | The IC2 Classic solar add-on you asked about; pack recipes rewritten in CraftTweaker |
| IC2C Tweaker, Energy Control | Yes | 1.0.6, 0.1.16 | Recipe scripting, reactor and storage panels |
| Industrial Foregoing | Yes | 1.12.13-237 | Plus Integration Foregoing 1.11 and IF Patcher 2.5.0. In your world: 34 tree fluid extractors, 5 latex units, 2 mob slaughter factories, 1 plant sower, 1 plant gatherer |
| Thermal Expansion | Yes | 5.5.7.1 | Plus Foundation, Dynamics, Redstone Arsenal |
| Ender IO | Yes | 5.3.72 | All-in-one jar (machines, conduits, farming station) |
| Extended Crafting + Cucumber | Yes | 1.5.6 + 1.1.3 | Cucumber is also what Mystical Agriculture needs |
| AE2, BuildCraft, Railcraft, Extra Utilities 2, Extreme Reactors, Draconic, Modular Machinery, CC:Tweaked, ProjectRed | Yes |  | Your logistics, power and logic base |
| HarvestCraft, Natura, Growthcraft, Animania, Botania | Yes |  | Crops and food the new farming mods can hook into |
| IC2C Extras, Crops++, AgriCraft, Forestry | No |  | Asked for |
| Gravisuit Classic, GregTech Classic, Mystical Agriculture, Actually Additions, Mekanism, NuclearCraft, Integrated Dynamics, Integrated Tunnels, RFTools Control, GregTech CEu | No |  | Asked about |

Source: the test copy's mods folder, read on 2026-12-02, plus the endgame mods added Dec 2 to 8.

## Crops: IC2 Classic, Crops++ and AgriCraft compared

IC2 Classic crops and AgriCraft are two separate breeding systems with their own crop sticks, stats and machines; Crops++ is not a system, only extra plants for IC2's. Running IC2 and AgriCraft side by side is worth it because they do different jobs: IC2 gives EU-powered harvesting, AgriCraft gives genetics, irrigation and ore-making plants.

|  | IC2 Classic crops (in pack) | Crops++ (asked) | AgriCraft Refitted (asked) |
| --- | --- | --- | --- |
| What it is | Built-in crop breeding of IC2 Classic | Add-on: 50+ plants for IC2's crop sticks | Separate farming mod with its own crop sticks |
| Planting | IC2 crop sticks on farmland | Same sticks as IC2 | AgriCraft crop sticks on farmland |
| Stats | Growth, Yield, Resistance | Uses IC2's | Growth, Gain, Strength |
| New species | Crossbreed 2+ grown crops around an empty stick | Same | Mutations from fixed parent pairs, defined in plant files |
| Upkeep | Nutrients (fertilizer), hydration cells, Weed-Ex; weeds spread | Same | Water through irrigation tanks, channels and sprinklers; weeds (configurable) |
| Crops | 39, incl. vanilla crops, 6 saplings, hemp | Paper, sugar, plants from Natura, BoP, HarvestCraft | Vanilla, modded and resource plants (iron, gold, diamond and more) |
| Automation | Crop Harvester (MV, 3x3x3 up to 11x11x11 with field expansion, overclockers), Crop Library storage | IC2's harvester | Seed analyzer, seed storage, sprinklers; harvest by right-click machines (to be tested) |
| Power | EU | EU | None needed |
| Works with IC2 Classic | Yes | No: crashes at start | Separate, no conflict expected |
| Maintained | Yes | No (2019 beta) | Yes (2.18.0, May 2026) |

### IC2 Classic crops, as they work today

You plant a seed on a crop stick. Every 256 ticks (12.8 s) the crop eats nutrients and water; high stats eat more, and a starved crop dies. A grown crop spreads to empty sticks next to it with the same stats. An empty stick between two or more grown crops can crossbreed into a new species with stats near the parents' average, better or worse. High Growth lets weeds overrun neighbours; too much Weed-Ex lowers stats. The Crop Harvester runs on up to 128 EU/t (more blows it up) and the Crop Library stores seeds like a small AE system. [IC2C crops](https://github-wiki-see.page/m/TinyModularThings/IC2Classic/wiki/Crops), [Crop Harvester](https://github-wiki-see.page/m/TinyModularThings/IC2Classic/wiki/Crop-Harvester), [Crop Library](https://github-wiki-see.page/m/TinyModularThings/IC2Classic/wiki/Crop-Library)

### Crops++ and the IC2 Classic question

[Crops++](https://www.curseforge.com/minecraft/mc-mods/berries) (StreamHero, MIT) has one 1.12.2 file, a beta from July 2019, and lists only "IC2" as its requirement. Its 1.7.10 version needed CropLoadCore, the crop library of the IC2 Experimental world, and its seed plugin is the IC2 crop-breeding NEI plugin. IC2 Classic has its own crop registry and adds crops through JSON files instead. Tested on the test copy on Dec 10: it crashes the server at start, because it calls IC2 Experimental crop code that IC2 Classic does not have. No setting fixes that, so it stays out.

If it fails, the same goal (resource crops inside IC2's system) is reachable without it: IC2 Classic reads custom crops from `customCrops.json` ([JsonCrops](https://github-wiki-see.page/m/TinyModularThings/IC2Classic/wiki/JsonCrops)), and [Ic2c Crop Overrides](https://www.curseforge.com/minecraft/mc-mods/ic2c-crop-overrides) changes existing ones. I can write a crop file for iron, copper, tin, rubber and the like, balanced against your quest book.

### AgriCraft, how it plays

AgriCraft replaces luck-based crossbreeding with genetics. Each seed carries Growth, Gain and Strength; you breed two parents on crop sticks and the child can mutate into a set species. The seed analyzer shows stats, the journal records what you have found, and irrigation (tanks, channels, sprinklers) waters fields without hydration cells. Its resource plants turn farming into ore production. [AgriCraft Refitted](https://www.curseforge.com/minecraft/mc-mods/agricraft-refitted) is the maintained 1.12.2 fork (Rongmario, MIT): it packs AgriCore and AgriPlants in, so InfinityLib is no longer needed, removes a memory-heavy library, and fixes lighting and Biomes O' Plenty soil. The original stopped at 2.12.0 alpha in 2018 ([file](https://www.curseforge.com/minecraft/mc-mods/agricraft/files/2609648)).

### How they fit together

- **IC2 crops** stay your EU farm: Crop Harvester plus Crop Library, fed by the Tree Tapper and machines from IC2C Extras.
- **AgriCraft** is the ore and genetics farm: breed resource plants, water them with sprinklers, feed the output into your ore lines and AE2.
- **Crops++** is out; extra IC2 plants come from our own JSON crop file instead.

Things to watch when both are in:

- Two different items are both called Crop Sticks. If their recipes clash, one gets a CraftTweaker recipe change.
- AgriCraft can take over vanilla planting. That stays off, so HarvestCraft, the IF plant sower and the Ender IO farming station keep working as now.
- VintageFix 0.7.2 is in the pack: AgriCraft Refitted asks for VintageFix's `mixin.mod_opts.agricraft` option to be off. With it on, the test server crashed; it is now off there.
- The test-copy check found AgriCraft support in the IF plant gatherer, the Ender IO farming station and the Thermal insolator; worth confirming with one field in game.

## Forestry explained

Forestry is a whole second farming economy (multiblock farms, tree genetics, bee genetics, biofuel), not an add-on to IC2. It is worth adding only if you want bees and tree breeding as new production chains; for plain crop and wood automation, Industrial Foregoing and Ender IO already do the job in your world.

**Which Forestry:** [Forestry CE 5.8.2.424](https://modrinth.com/mod/forestry-community-edition/version/5.8.2.424?dep=1) (Nov 2024, LGPL-3.0), a maintained 1.12.2 fork. It fixes backpack and carpenter dupes and a bio generator bug that blew up IC2 machines, and adds a switch to shorten or stop butterflies.

### The four parts

- **Multifarms.** You build a farm from farm blocks, a gearbox, hatches and valves, then pick a job per side: trees, crops, mushrooms, peat, cactus, nether wart, reeds, orchard fruit. One farm covers a large area on modest power and pushes its harvest into pipes.
- **Trees.** Saplings carry genes for yield, height, fruit and growth speed. You breed better lumber trees and fruit trees (cherries, walnuts, lemons and more). Fruit goes to juice and seed oil; wood and saplings go to biomass.
- **Bees.** Queens and drones in apiaries or the big alveary make combs. A centrifuge turns combs into honey, wax, propolis and pollen, which feed Forestry's own crafting and fuels. Base Forestry bees do not make metals; ore bees come from add-ons such as Gendustry or Career Bees.
- **Fuels and machines.** Fermenter and still make biomass and ethanol; the bio generator and engines turn them into power. Squeezer, carpenter, centrifuge and thermionic fabricator handle its recipes.

### Fit with your pack

| Question | Answer |
| --- | --- |
| Can multifarms farm IC2 rubber trees? | Forestry's IC2 support was written for IC2 Experimental. On IC2 Classic, expect at best ordinary planting and chopping of rubber saplings, and no resin. Resin comes from the IC2C Extras Tree Tapper instead, and your 34 IF tree fluid extractors already make latex. To be confirmed on the test copy. |
| Do its products feed IC2, AE2 and the rest? | Yes through normal items and fluids: ethanol and biomass as fuel, wax and honey in recipes, wood and fruit into AE2 storage and autocrafting. |
| Useful bees for industry? | Only as their own chain (honey, wax, royal jelly) unless an ore-bee add-on joins later. |
| New chains beyond Industrial Foregoing? | Bees, tree genetics and biofuel are new. Crop and tree farming are not: IF's plant sower, gatherer and tree farm, and Ender IO's farming station, cover them. |
| Ender IO link | Ender IO ships a Forestry module, so its farming station and gear can use Forestry saplings and items once Forestry is present (checked on the test copy). |
| New world needed? | No. Its apatite ore and wild beehives only appear in chunks generated after it is added. Its copper and tin ore should be turned off, since Thermal and IC2 already make both. |
| Lag | Forestry leaves are block entities, so big tree farms cost server time; butterflies are entities that spawn from leaves. Plan: butterflies off, tree farms kept compact. |

Verdict: optional second wave. Add it after IC2C Extras and AgriCraft have settled, if you want bees.

## IC2 Classic add-ons

The IC2 Classic add-on scene for 1.12.2 is mostly one maintainer, trinsdar, and his mods are made to work together. IC2C Extras and Gravisuit Classic are the two to add; GregTech Classic is the big optional step.

| Add-on | Status | Version, date | Licence | What it adds | Verdict |
| --- | --- | --- | --- | --- | --- |
| [IC2C Extras](https://www.curseforge.com/minecraft/mc-mods/ic2c-extras) | Not in pack | 1.4.8.8, Mar 2026 | GPLv3 | Crushed and purified ores, Ore Washing Plant, Thermal Centrifuge, Advanced Steam Turbine, Metal Bender, Fluid Canning Machine, Fermenter, Tree Tapper, new uranium and plutonium cells, its own crops. States it will not work with IC2 Experimental. | Add |
| [Gravisuit Classic](https://www.curseforge.com/minecraft/mc-mods/gravisuit-classic) | Not in pack | 1.0.8.5, Oct 2022 | GPLv3 | Gravitation Chestplate (flight), Advanced Nano Chestplate, Advanced and Ultimate Lappack, Advanced Electric Jetpack, Gravitool, Vajra, Advanced Diamond Drill and Chainsaw | Add |
| Advanced Solars Classic | In pack | 1.0.8 |  | Advanced, Hybrid and Ultimate Hybrid solars; recipes rewritten by the pack and the quest book | Keep |
| [GregTech Classic](https://www.curseforge.com/minecraft/mc-mods/gregtech-classic) | Not in pack | 1.2.2, Nov 2025 | LGPLv3 | Old-style GregTech machines, fusion reactor, LESU storage, built for IC2 Classic "without forcing a hardcore progression" | Later, its own test |
| [Ic2c Crop Overrides](https://www.curseforge.com/minecraft/mc-mods/ic2c-crop-overrides) | Not in pack | 1.0.0, Nov 2019 | LGPLv3 | Change IC2 Classic and IC2C Extras crops by JSON | Only with our own crop file |
| IC2C Tweaker, Energy Control | In pack | 1.0.6, 0.1.16 |  | Recipe scripting, monitoring panels | Keep (Energy Control stays on 0.1.x) |

### IC2C Extras: what changes in your world

- **Resin.** The Tree Tapper collects sticky resin from rubber logs by itself, so rubber stops being a hand job.
- **Ore lines.** By default the IC2 macerator now gives crushed ore instead of dust. Washing and centrifuging it gives more output and by-products; anything that expects dust from your two rotary macerators needs that step added, or the setting switched back.
- **Reactor.** By default uranium is harder to make and gives off radiation; new fuel cells are added. Check your reactor's fuel supply after the move. Five of its small reactor and jetpack tweaks do not load in this pack; the rest works.
- **Recipes.** Machine casings now need plates, and wrenches always return machines. Recipes still go through the normal IC2 recipe system, so the pack's CraftTweaker scripts keep working. The quest book's IC2 tasks are re-checked after it loads.
- **Load order.** It has a small core mod; that is normal for it.

## Add-ons for your core mods

The add-on that most changes how much you can automate is PackagedAuto with its Extended Crafting and Avaritia add-ons: it lets AE2 autocraft Star Bench and Dire table recipes, which your quest book's endgame is built on. For Ender IO, Thermal and Industrial Foregoing there is little left to add; their own unused machines are the bigger win.

| Core mod | Add-on | What it does | Verdict |
| --- | --- | --- | --- |
| AE2 | PackagedAuto + [PackagedExCrafting](https://modrinth.com/mod/packagedexcrafting) | AE2 autocrafting for Extended Crafting tables (3x3 to 9x9 Star Bench), Ender and Flux crafters, combination crafting; output straight into the ME network (MIT) | Add, strong |
| AE2 | [PackagedAvaritia](https://modrinth.com/mod/packagedavaritia) | Same for Avaritia's Dire Crafting Table; the 1.12.2 variant matches your Avaritia 3.3 (MIT) | Add with the above |
| AE2 | AE2 Stuff | Wireless kit, crystal growth, pattern encoder | In pack |
| Ender IO | [EnderIO Continuous](https://www.curseforge.com/minecraft/mc-mods/enderio-continuous) 5.4.2 | Maintained fork of 1.12.2 Ender IO (Mar 2026, public domain): bug fixes, features ported from later versions | Later, as a swap tested on its own: your world has a lot of Ender IO |
| Ender IO | Endergy | Extra capacitors, conduit tiers and alloys | Check whether your all-in-one jar already has it |
| Thermal Expansion | Thermal Innovation, Thermal Cultivation | Powered tools (drills, saws, pumps, magnets) and watering cans | Small, optional; 1.12.2 versions to confirm at download |
| Industrial Foregoing | Integration Foregoing, IF Patcher | Mod integrations and bug fixes | In pack; nothing else worth adding |

Worth building, no download needed: Industrial Foregoing's laser drill (ores from nothing, the lens picks the ore; none built in your world yet), the Ender IO farming station with its upgrades, and Thermal's phytogenic insolator (grows crops and trees from seeds without land).

## Other automation mods

None of the big overhaul mods fit an existing Tekxit world: Nomifactory itself is built around GregTech, not IC2, so copying its mod list would replace Tekxit rather than deepen it. The Nomifactory feel comes from your quest book's gated recipes, Modular Machinery plants and the IC2 Classic add-ons.

| Mod | Needs | Verdict | Reason |
| --- | --- | --- | --- |
| [Mystical Agriculture](https://modrinth.com/mod/mystical-agriculture/version/1.7.5?dep=1) 1.7.5 (Dec 2022, MIT) | Cucumber, already in | Optional | Resource seeds for almost any material. Overlaps AgriCraft's resource plants and can short-cut ore lines; if added, the quest book gates its seed tiers. |
| Actually Additions | none | Optional, low | Phantomfaces, laser relays, farmer and breaker blocks. Its crusher and generators repeat Thermal and Ender IO. |
| Integrated Dynamics + Integrated Tunnels | Cyclops Core | Optional | Logic by variable cards and readers, plus filtered item, fluid and energy transport. You already have CC:Tweaked for programmed control, ProjectRed for redstone and AE2 for storage logic. |
| RFTools Control | RFTools, McJtyLib | Skip | Brings all of RFTools for a programmable block CC:Tweaked already covers. |
| Mekanism | none | Not for this world | A second 5x ore ladder, its own power and osmium ore. Repeats IC2C Extras' ore washing and Thermal's machines. |
| NuclearCraft | none | Not for this world | A third reactor line next to IC2 and Extreme Reactors, plus Draconic; many new ores and materials. |
| GregTech CEu | none | Not for this world | Rewrites ore generation into veins and hundreds of recipes. Built for packs made around it from the start, like Nomifactory. |
| GregTech Classic | IC2 Classic | Later | The GregTech that fits IC2 Classic (see IC2 add-ons). |
| Advanced Solars Classic | IC2 Classic | In pack |  |
| Gravisuit Classic | IC2 Classic | Add | See IC2 add-ons. |
| Ender IO, Thermal Expansion, Industrial Foregoing |  | In pack | See core add-ons. |

Versions without a link are from memory and get confirmed when the PC downloads them.

## Compatibility report

No addition needs a new world, and every recommended mod is MIT, GPL or LGPL, so all of them can go in the friends' zip. The test copy settled the two open questions on Dec 10: Crops++ crashes on IC2 Classic, and AgriCraft works with your harvesters.

| Item | Status | Detail |
| --- | --- | --- |
| IC2C Extras, Gravisuit Classic, GregTech Classic with IC2 Classic | Confirmed | Each page says it is made for IC2 Classic and not for IC2 Experimental |
| AgriCraft Refitted on 1.12.2 | Confirmed | Needs no InfinityLib; turn off VintageFix's `mixin.mod_opts.agricraft` |
| PackagedExCrafting, PackagedAvaritia | Confirmed | Need PackagedAuto; work with AE2; 1.12.2 builds exist; PackagedAvaritia for Avaritia 1.1x, your line |
| Mystical Agriculture 1.7.5 | Confirmed | Needs Cucumber, already in |
| Crops++ with IC2 Classic | Conflict | Crashes at start on the test copy: coded for IC2 Experimental |
| IC2C Extras vs your pack | Confirmed | Boots on IC2 Classic 1.5.15 at 20 TPS. Changes by default: crushed ore from macerators, casings need plates, harder uranium with radiation. Five small tweaks don't load |
| AgriCraft crops in IF plant gatherer, Ender IO farming station, Thermal insolator | Confirmed | Support found in all three by the test-copy check; confirm with one field in game |
| Two "Crop Sticks" items (IC2 and AgriCraft) | Confirmed | No clash on the test copy; JEI shows two kinds of Crop Sticks |
| Forestry multifarm and IC2 Classic rubber trees | Uncertain | Forestry's IC2 support targets IC2 Experimental; no resin expected |
| Mods made for IC2 Experimental (crop add-ons, IC2 Patcher and the like) | Conflict | Do not work with IC2 Classic |
| Mekanism, NuclearCraft, GregTech CEu | Conflict | Duplicate ore lines, power and reactors; change world generation |
| Forestry copper and tin ore | Conflict | Duplicates of Thermal and IC2 ores; turned off in its config |
| Energy Control 0.3.x | Conflict | Breaks existing cards; stays on 0.1.16 |

Performance: IC2 crop sticks and AgriCraft crop sticks are both block entities, so very large fields add server load; the first fields get measured with spark after a play session before you scale them up. AgriCraft Refitted dropped the memory-heavy Reflections library the original carried.

## Install plan

Three waves, each tested on the test copy before it touches the real server; wave 1 is already approved by your message. Adding mods is easy to undo; removing one later deletes its blocks from the world, which is why each wave gets played on the test copy first.

### Wave 1: IC2C Extras, AgriCraft, Crops++ (OK'd)

1. Back up the test copy's mods, config and scripts.
2. Download IC2C Extras 1.4.8.8, AgriCraft Refitted 2.18.0 and Crops++ 0.0.1 from CurseForge, record their checksums, and put them on the test copy and the test game.
3. Set VintageFix's `mixin.mod_opts.agricraft` off and leave AgriCraft's vanilla-planting takeover off.
4. Boot the test copy with nobody on. Check: start-up errors, CraftTweaker errors, quest book loads, IC2C Extras settings for macerators and radiation, the two Crop Sticks recipes, and whether Crops++ added any plants (it is taken out again if not).
5. You play the test copy for a while: Tree Tapper on a rubber tree, an AgriCraft field next to your IF plant gatherer, Ender IO farming station and a Thermal insolator.
6. When it's good: stop the real server, back it up, add the same jars and settings, check boot, update your Technic game, rebuild the friends' zip.

### Wave 2: Gravisuit Classic and PackagedAuto (needs your OK)

Gravisuit Classic 1.0.8.5, PackagedAuto, PackagedExCrafting and PackagedAvaritia. PackagedExCrafting needs PackagedAuto and Extended Crafting (in pack). Same test steps; then the quest book gets tasks for the new gear and an automation side quest.

### Wave 3: optional, one at a time

- Forestry CE 5.8.2.424, with butterflies off and its copper and tin ore off.
- Mystical Agriculture 1.7.5, with seed tiers gated in the quest book.
- Integrated Dynamics and Integrated Tunnels (with Cyclops Core).
- GregTech Classic 1.2.2, as its own project.

### What you type

| To do | Type |
| --- | --- |
| Wave 1 on the test copy | Done Dec 10: IC2C Extras and AgriCraft pass, Crops++ crashes |
| Wave 1 onto the real server and your game, after you've tried it | **yes, move IC2C Extras and AgriCraft to my real server, game and friends' zip** |
| Wave 2 download and test | **yes, download Gravisuit Classic and the PackagedAuto mods** |
| Forestry | **yes, add Forestry to the test copy** |

## Production chains that become possible

With waves 1 and 2, every raw source on your base can run hands-off into AE2, and AE2 can autocraft the quest book's big table recipes from it.

*Diagram: Every new farm and ore line ends in your AE2 network (production chains after wave 1 and 2 · 5 lines into AE2)*

Rubber trees · IC2 rubber wood · Tree Tapper · then Extractor · Rubber · for circuits\
Ores · mined or laser drill · Ore Washing Plant · macerator, centrifuge · Dusts, ingots · more per ore\
AgriCraft plants · bred resource crops · Sprinklers · harvest by machine · Ore items · iron, gold\
IC2 crop field · crossbred crops · Crop Harvester · into the Crop Library · Crops, seeds · food, biomass\
Mob farm · spawner or dark room · Mob Slaughter Factory · Deep Mob Learning · Drops · pearls, bones\
AE2 network · storage and · autocrafting · PackagedAuto: · Star Bench and · Dire table · recipes

1. **Rubber.** Tree Tappers on a rubber tree grove collect resin; an Extractor makes rubber; AE2 autocrafts cables and circuits. Your IF tree fluid extractors keep making latex alongside.
2. **Ores.** A laser drill or quarry feeds macerators, the Ore Washing Plant and the Thermal Centrifuge, then an induction furnace. More ingots per ore, plus by-product dusts, all into AE2.
3. **AgriCraft resources.** Bred resource plants under sprinklers, harvested by whichever machine passes the test copy, give ore items without mining.
4. **IC2 crops.** A Crop Harvester with field expansion modules and overclockers clears a large field into the Crop Library or a chest; surplus goes to the IC2C Extras Fermenter for biofuel.
5. **Mob drops.** Your two Mob Slaughter Factories at 210, 45, 289 already run; Deep Mob Learning simulates specific mobs for pearls, blaze rods and the like.
6. **Endgame.** PackagedAuto lets AE2 craft Star Bench (9x9), combination and Dire table recipes from all of the above, which is what the Tekxit Star chain needs.

With Forestry later: bees in alvearies make combs, a centrifuge turns them into honey, wax and propolis, and a still and bio generator turn biomass into power.
