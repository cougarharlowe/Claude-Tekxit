# Extreme Reactors (+ZeroCore, Just Enough Reactors) and NVL's Force Fields: questline research

Jars inspected: `ExtremeReactors-1.12.2-0.4.5.67.jar` (modid `bigreactors`: lang, all 49 recipe JSONs, registration/Config/turbine bytecode read with javap, nothing executed) and `nvlforcefields-1.12.2.2491.1.0.jar` (modid `nvlforcefields`). ZeroCore 0.1.2.8 is a library (no items). Just Enough Reactors 1.1.3.61 is an HEI/JEI info plugin for ER (jar not uploaded; unverified). The server's `config/Extreme Reactors.cfg` was not available, so **jar defaults are assumed** (listed where they matter).

# Part A: Extreme Reactors 0.4.5.67

## A1. Role in the pack
ER is the pack's big multiblock RF generator. A passively cooled reactor (RF straight out of a power tap) is mid game; an actively cooled reactor feeding steam turbines is late game; ludicrite/enderium coils and multi-turbine farms are endgame. The owner already runs a passive reactor (336 fuel rods under 16 control rods = 16 columns x 21 rods, 450 reactor glass, RF tap + computer port, 461 spare casings in a crystal chest), so the early ER quests should be "obtain" (retro credit), and the chapter should push toward active cooling, turbines, blutonium and ludicrite.

## A2. Progression ladder
All multiblock parts show "(Legacy)" in their names (e.g. "Reactor Casing (Legacy)"). Only the Legacy tier is released in this version (`PartTier.RELEASED_TIERS = Legacy`); the "(Basic)" names in the lang file are unused. **Not in 0.4.5.67:** Cyanite Reprocessor (enum only, never registered), ridiculite/inanite/insanite (those are Extreme Reactors 2, MC 1.16+), RedNet port recipe (needs MineFactory Reloaded). Ludicrite does exist.

### Tier 0: materials (early-mid)
- Yellorite Ore `bigreactors:oreyellorite` (oredict `oreYellorite`/`oreYellorium`): overworld only (whitelist [0]), Y<=32, up to 2 clusters x 5 per chunk; no retrogen by default.
- Yellorium Ingot `bigreactors:ingotyellorium` (also oredict `ingotUranium`), Block `bigreactors:blockyellorium`, Dust `bigreactors:dustyellorium` (`dustUranium`). Default `registerYelloriteSmeltToUranium=true`: the ore smelts into the FIRST item registered as `ingotUranium`, which may be IC2 Classic uranium (unverified in this pack).
- Graphite Bar `bigreactors:ingotgraphite`: smelt coal or charcoal (both on by default); Graphite Block `bigreactors:blockgraphite` (9 bars, also a reactor moderator).
- Anglesite/Benitoite: ores `bigreactors:oreanglesite`/`orebenitoite`, items `bigreactors:mineralanglesite`/`mineralbenitoite`. They generate but have no recipes in this version (collectibles only).
- ER Steel `bigreactors:ingotsteel`/`blocksteel`/`duststeel`: only block<->ingot recipes; a unification duplicate.

### Tier 1: passive reactor (RF), mid game
Power: RF/Forge Energy out of the power tap. Size: 3x3x3 up to 32x32 (X/Z) x 48 high. Fuel rods must form full-height columns with a control rod on top; control rods only on the top face.
- Reactor Casing Core `bigreactors:reactorcasingcores` = 4 iron, 2 graphite, 2 gold, 1 redstone.
- Reactor Casing `bigreactors:reactorcasing` x4 = 4 iron + 4 graphite + 1 core (so per casing: 2 iron, 1.5 graphite, 0.5 gold).
- Reactor Glass `bigreactors:reactorglass` = 2 glass + 1 casing (vanilla glass; `requireObsidianGlass=false` by default).
- Reactor Controller `bigreactors:reactorcontroller` = 4 casing, comparator, 2 yellorium, diamond, redstone.
- Reactor Fuel Rod `bigreactors:reactorfuelrod` = 4 iron, 2 graphite, 2 glass, 1 yellorium.
- Reactor Control Rod `bigreactors:reactorcontrolrod` = 4 casing, piston, 2 graphite, redstone, yellorium.
- Reactor Access Port `bigreactors:reactoraccessport` = 4 casing, hopper, 2 iron, chest, piston (fuel in, cyanite out).
- Reactor RF Power Tap `bigreactors:reactorpowertaprf` = 4 casing, 4 redstone, redstone block. (Tesla tap `reactorpowertaptesla` needs the `tesla` mod; probably uncraftable here, unverified.)
- Moderators inside the reactor (absorption / heat efficiency / moderation / conductivity, from the jar): graphite block 0.10/0.50/2.0/2.0; diamond block 0.55/0.85/1.5/3.0; emerald block 0.55/0.85/1.5/2.5; gold block 0.52/0.80/1.45/2.0; enderium block 0.60/0.88/1.6/3.0; manyullyn block 0.68/0.88/1.75/4.5; fluids: Gelid Cryotheum `cryotheum` 0.66/0.95/**6.0**/3.0 (best), Resonant Ender `ender` 0.90/0.75/2.0/2.0, Destabilized Redstone `redstone` 0.75/0.55/1.6/2.5, Energized Glowstone `glowstone` 0.20/0.60/1.75/1.0.
- Unlocks next tier: spent fuel (cyanite) leaves through the access port.

### Tier 2: fuel cycle and control, mid game
- Cyanite Ingot `bigreactors:ingotcyanite`: reactor waste (1 mB yellorium burns to 1 mB cyanite; 1 ingot = 1000 mB, 1 block = 9000 mB), or 1 sand + 1 yellorium shapeless (`enableCyaniteFromYelloriumRecipe=true`).
- Blutonium Ingot `bigreactors:ingotblutonium` (also `ingotPlutonium`): **8 cyanite ingots in a ring, crafting table** (recipe `ingot_blutonium_temp`). Blutonium is also a fuel (burns back to cyanite). Block `bigreactors:blockblutonium`.
- Reactor Redstone Port `bigreactors:reactorredstoneport` = 4 casing, 4 redstone, gold.
- Reactor Computer Port `bigreactors:reactorcomputerport` = 4 casing, 2 gold, `computercraft:computer` (normal), `computercraft:cable:0` (cable) + `computercraft:cable:1` (wired modem). CC: Tweaked is installed, so it is craftable; Lua can read `getEnergyProducedLastTick()`, fuel, temperatures.

### Tier 3: active cooling and turbines, late game
- Reactor Coolant Port `bigreactors:reactorcoolantport` = 4 casing, hopper, 2 iron, bucket, piston. Any coolant port makes the reactor actively cooled: water in, steam out, no RF.
- Turbine Housing Core `bigreactors:turbinehousingcores` = 4 iron, 2 graphite, 2 gold, comparator; Turbine Housing `bigreactors:turbinehousing` x4 = 4 iron + 4 graphite + 1 core.
- Turbine Glass `bigreactors:turbineglass` = 2 glass + 1 housing.
- Turbine Controller `bigreactors:turbinecontroller` = 4 housing, comparator, **2 blutonium**, diamond, redstone (so turbines are gated behind the 8-cyanite -> blutonium step).
- Turbine Rotor Bearing `bigreactors:turbinebearing` = 4 housing, 2 rotor shafts, 3 diamonds.
- Turbine Rotor Shaft `bigreactors:turbinerotorshaft` = 4 iron + 1 cyanite. Rotor Blade `bigreactors:turbinerotorblade` = 1 cyanite + 2 iron.
- Turbine Fluid Port `bigreactors:turbinefluidport` = 4 housing, hopper, 2 iron, bucket, piston. Turbine RF Power Tap `bigreactors:turbinepowertaprf` = 4 housing, 4 redstone, redstone block. Turbine Computer Port `bigreactors:turbinecomputerport`.
- Turbine numbers from the jar: 25 mB/t steam per blade, max intake **2000 mB/t** (= 80 blades), 4000 mB tanks, 1,000,000 RF buffer, mass 10 per shaft/blade, max size 16x16x32. Efficiency factor 0.75 + 0.25*cos(RPM/142.94): peaks at ~900 and ~1800 RPM, capped at 50% below 500 RPM. 1 mB steam = 10 rotor energy.
- Coils (metal storage blocks in rings around the shaft, beyond the blades). Values (efficiency / bonus exponent / drag) registered by ER, filtered to blocks this pack can make:

| Coil (oredict) | eff | bonus | drag | pack source |
|---|---|---|---|---|
| blockIron | 1.0 | 1.00 | 1.0 | vanilla |
| blockGold | 2.0 | 1.00 | 1.75 | vanilla |
| blockCopper / blockCobalt | 1.2 | 1.00 | 1.2 | TF, IC2C, Railcraft / Tinkers |
| blockLead / blockArdite | 1.35 | 1.01 / 1.00 | 1.3 | TF / Tinkers |
| blockBronze / blockBrass | 1.4 | 1.00 | 1.2 | TF, IC2C, Railcraft |
| blockSteel / blockAluminum | 1.5 | 1.00 | 1.3 | TF, Railcraft, ER |
| blockInvar | 1.5 | 1.00 | 1.4 | TF |
| blockSilver | 1.7 | 1.00 | 1.5 | TF |
| blockMithril (TF Mana Infused, unverified oredict) | 2.2 | 1.00 | 1.5 | TF |
| blockElectrum | 2.5 | 1.00 | 2.0 | TF |
| blockElectrumFlux | 2.5 | 1.01 | 2.2 | Redstone Arsenal |
| blockPlatinum | 3.0 | 1.00 | 2.5 | TF |
| blockTitanium | 3.1 | 1.00 | 2.7 | Galacticraft? (unverified) |
| blockEnderium | 3.0 | 1.02 | 3.0 | TF |
| blockManyullyn | 3.5 | 1.00 | 2.5 | TinkersAntique |
| blockLudicrite | 3.5 | 1.02 | 3.5 | ER |

- Computed from the jar's formulas for one full turbine (2000 mB/t, 80 blades, 1800 RPM): output ~= 20,000 x 0.33 x eff x 20,000^(bonus-1); coil blocks needed ~= 111 / drag. Gold ~13 kRF/t (~63 blocks), electrum ~16.5k (~55), platinum ~19.8k (~44), manyullyn ~23k (~44), enderium **~24k** (~37), ludicrite **~28k** (~32). Verify in-game. (The "2000 ... at 1800 RPM" target is 2000 **mB/t** of steam, not 2000 RF/t.)

### Tier 4: ludicrite, endgame
- Ludicrite Block `bigreactors:blockludicrite`, two recipes: (a) BRB/E E/BRB = 4 blutonium + 2 blaze rods + 2 **Enderium Blocks** (`blockEnderium`, Thermal; recipe only exists when that oredict exists); (b) BPB/ENE/BPB = 4 blutonium + 2 ender pearls + 2 emerald blocks + 1 **nether star**. Ingot `bigreactors:ingotludicrite` (9 per block), dust `bigreactors:dustludicrite`.
- Best coil (~28 kRF/t per turbine), so the endgame target is "N ludicrite turbines on one huge active reactor".

## A3. Hard/expensive items
1. **Ludicrite Block** (enderium route): 32 cyanite (4 blutonium) + 18 enderium ingots + 2 blaze rods. One ludicrite turbine (32 blocks) = 1,024 cyanite + 576 enderium ingots + 64 blaze rods. Nether-star route: 1 wither per block (32 per turbine).
2. **Blutonium**: 8 cyanite each; every cyanite is ~1 yellorium burned. Needs automatic waste ejection + autocrafting.
3. **Full turbine set** (max intake): 80 blades + ~14 shafts (~94 cyanite, ~216 iron), controller (2 blutonium), bearing (3 diamonds), ~250-350 housing (2 iron, 1.5 graphite, 0.5 gold each), coils.
4. **Large reactor shell**: owner's scale is 336 fuel rods (1,344 iron, 672 graphite, 672 glass, 336 yellorium) + 450 glass (450 casings). A second, actively cooled reactor big enough for 4 turbines (8,000 mB/t steam) is similar or larger.
5. **Cryotheum fill**: interior full of Gelid Cryotheum (TE Fluid Transposer/Magma Crucible chain) for the best moderator.
6. **Enderium coil sets**: 37 enderium blocks per turbine (333 ingots).
7. **Yellorium supply**: hundreds of ingots per reactor fill; needs ore doubling (TE Pulverizer) or a lot of mining.
Bulk automation needed: yellorite ore processing, graphite smelting (charcoal farm), cyanite ejection -> 8:1 blutonium autocraft (AE2 Molecular Assembler is the obvious tool), enderium production, blaze rod farm.

## A4. Cross-mod hooks
- Inputs: iron, gold, redstone, diamond, glass, comparator, piston, hopper, chest (vanilla); coal/charcoal -> graphite; CC: Tweaked computer + cables (computer ports); Thermal Enderium blocks (ludicrite); coil metals from TF/Railcraft/IC2C/TinkersAntique/Redstone Arsenal; Gelid Cryotheum / Resonant Ender (TE) as moderators; water for active cooling (XU2/TE Aqueous Accumulator/EnderIO reservoir).
- Steam: Railcraft boilers make fluid `steam`, the same fluid ER turbines burn (ER registers `steam` only if nobody else did) - a turbine can start on Railcraft steam before an active reactor (unverified in-game).
- Output: RF/Forge Energy for Thermal, EnderIO, AE2, Industrial Foregoing, etc. EU via Energy Converters (`energyconverters:energy_producer_eu`, recipes fixed by the pack's Misc.zs); BuildCraft MJ via converters (unverified).
- Overlaps: **steel** (ER, TF `thermalfoundation:material:160`, Railcraft, IC2C refined iron -> pack script already converts to TF steel): make TF steel canonical. **Uranium**: ER yellorium and IC2C uranium may both be `ingotUranium` (`registerYelloriumAsUranium=true`), so ER recipes and the reactor may accept IC2 uranium (`autoAddUranium=true`), and UniDict might merge them (unverified, see Open checks). Canonical ore step for yellorite: TE Pulverizer (Thermal chapter).

## A5. Quest ideas (title | type | requirement | chapter | reward)
FE = Forge Energy task via an FTB Quests Task Screen (see Part C).
1. Yellow Rocks | obtain | 16x `bigreactors:oreyellorite` (or 16 ore:ingotUranium) | ER-1 Fission | 8 `bigreactors:ingotgraphite`
2. Pencil Lead | submit | 64x `bigreactors:ingotgraphite` | ER-1 | 4 gold ingots
3. The Shell | obtain | 32x `bigreactors:reactorcasing` (owner has 461: retro credit) | ER-1 | 1 diamond
4. Brains | obtain | `bigreactors:reactorcontroller` | ER-1 | XP
5. Fuel Assembly | obtain | 9x `bigreactors:reactorfuelrod` + 1x `bigreactors:reactorcontrolrod` | ER-1 | 4 yellorium
6. Taps and Ports | obtain | `bigreactors:reactoraccessport` + `bigreactors:reactorpowertaprf` | ER-1 | Extreme Wrench `bigreactors:wrench`
7. First Fission | FE | 1,000,000 RF, max 1,000 RF/t | ER-1 | loot
8. Waste Management | submit | 64x `bigreactors:ingotcyanite` | ER-2 Fuel Cycle | 2 diamonds
9. Breeding Blue | submit | 8x `bigreactors:ingotblutonium` (64 cyanite) | ER-2 | 1 `bigreactors:blockgraphite` x8
10. Watching the Core | obtain | `bigreactors:reactorcomputerport` + `bigreactors:reactorredstoneport` | ER-2 | CC advanced computer
11. Frosty Moderator | fluid | 16,000 mB `cryotheum` | ER-2 (Thermal link) | TE item
12. 10k Club | FE | 120,000,000 RF, max 10,000 RF/t (>=10 min) | Power Milestones (mid) | loot
13. Going Active | obtain | 2x `bigreactors:reactorcoolantport` | ER-3 Steam | buckets/tank
14. Full Steam | fluid | 1,000,000 mB `steam` (Railcraft or ER) | ER-3 | XP
15. Turbine Brain | obtain | `bigreactors:turbinecontroller` + `bigreactors:turbinebearing` | ER-3 | 4 blutonium
16. Eighty Blades | obtain | 80x `bigreactors:turbinerotorblade` + 12x `bigreactors:turbinerotorshaft` | ER-3 | iron blocks
17. Golden Coil | obtain | 64x `minecraft:gold_block` | ER-3 | XP
18. Turbine Plumbing | obtain | 2x `bigreactors:turbinefluidport` + `bigreactors:turbinepowertaprf` | ER-3 | -
19. 25k Club | FE | 300,000,000 RF, max 25,000 RF/t (>=10 min) | Milestones (late) | loot
20. Ludicrous | submit | 1x `bigreactors:blockludicrite` | ER-4 Ludicrous | nether star
21. Enderium Coils | obtain | 37x Thermal Enderium Block (`thermalfoundation:storage_alloy:7`, meta unverified) | ER-4 | -
22. Charged Proof | submit | 16x `ic2:itembatlamacrystal` with `{charge:1000000}` (charged from reactor power via Energy Converters) | Milestones | IC2 item
23. **[HARD] Ludicrous Speed** | obtain | 32x `bigreactors:blockludicrite` | ER-4 | title/trophy. Chain: yellorite -> TE Pulverizer -> smelt -> reactor -> access port ejects cyanite -> AE2 pattern 8 cyanite -> blutonium -> pattern with 2 TF Enderium Blocks (TE Induction Smelter/Transposer chain, Resonant Ender) + 2 blaze rods (blaze farm) -> ludicrite block. Totals 1,024 cyanite, 576 enderium ingots, 64 blaze rods.
24. **[HARD] Breeder Program** | submit | 64x `bigreactors:blockblutonium` | ER-4 | -. Chain: ~4,608 yellorium burned -> 4,608 cyanite -> 576 blutonium -> 64 blocks; needs continuous reactor + autocraft.
25. **[HARD] 100k Club** | FE | 1,200,000,000 RF, max 100,000 RF/t (>=10 min) | Milestones (endgame) | -. Needs ~4 ludicrite or 5 enderium turbines fed 8,000-10,000 mB/t steam from a big cryotheum-moderated active reactor, plus conduits that carry 100k RF/t.
26. **[HARD] Fuel Reserve** | submit | 64x `bigreactors:blockyellorium` + 64x `bigreactors:blockgraphite` | ER-4 | -. 576 yellorium = automated yellorite mining/processing; 576 graphite = charcoal farm + furnace array.

## A6. Suggested CraftTweaker / config gates
1. **Config only**: set `requireObsidianGlass=true` in `Extreme Reactors.cfg`, so reactor/turbine glass and fuel rods need `blockGlassHardened` (TF Hardened Glass: lead + obsidian in the Induction Smelter). Ties ER to Thermal. Risk: low; placed blocks unaffected.
2. Turbine Controller: replace the comparator with an AE2 Engineering Processor (`appliedenergistics2:material:24`, unverified meta). Turbines then come after AE2 basics. Risk: low.
3. Blutonium: remove `bigreactors:ingot_blutonium_temp` (8 cyanite crafting) and re-add it as a machine recipe, e.g. TE Induction Smelter 4 cyanite + 1 Pyrotheum Dust (`thermalfoundation:material:1024`, unverified) -> 1 blutonium. Risk: medium; the turbine controller and ludicrite need blutonium, so the machine route must exist before removal.
4. Reactor Controller: replace the diamond with a Thermal Machine Frame (`thermalexpansion:frame:0`, unverified). Risk: none for the existing reactor.

## A7. Pitfalls
- No quest mod in the pack: a quest mod must be added. Multiblock formed state and RF/t output cannot be read by a quest mod (see Part C).
- Keep Universal Tweaks "Mitigate Steam Reactor Crash" on (steam reactors can crash the server). ER 0.4.5.68 + ZeroCore 0.1.2.9 fix power taps not updating (optional update).
- Reactors/turbines stop when their chunks unload: on a server, quest the Weirding Gadget (in the pack) next to the reactor.
- Yellorite only generates in the overworld below Y32 and only in new chunks; the 2021 world's explored area is mostly mined.
- Creative-only parts exist (`reactorcreativecoolantport`, `turbinecreativesteamgenerator`); exclude from quests.
- Display names carry "(Legacy)"; registry ids do not.
- More than 80 blades or more than 2000 mB/t per turbine is wasted.

# Part B: NVL's Force Fields 1.0 (pending verification)
Not an MFFS port: the jar has no projector, coercion deriver, fortron or modules. Found: Field Controller `nvlforcefields:fieldcontroller`, Secure Field Controller `nvlforcefields:fieldcontrollersecure`, Field Column `nvlforcefields:fieldcolumn`, Field Door `nvlforcefields:fielddoor`, field blocks `forcefield`/`forcefieldsolid` and door fields `ffdoorfield_<colour>`/`ffdoorfield_solid_<colour>` (16 colours), help cube `ffhelpcube` (`/getnvlffhelp`), item Force Field Tuner. Recipes: 5 JSON files plus an ingredient mapping file `assets/nvlforcefields/config/mappings.ini`. Power use and costs: pending.

# Part C: verifying power milestones (pending)

# Open checks
- NVL Force Fields recipes, power, item names.
- Energy Control 0.1.16 support for reactors.
- IC2 Classic `ingotUranium`/`ingotPlutonium` oredicts and UniDict behaviour.
- Server `Extreme Reactors.cfg` values (defaults assumed).
