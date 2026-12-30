# Magic & mob-drop group: research notes (DRAFT, checks pending)

Mods: Botania r1.10-377 (the "Botania CEu" fork, github TeamDimensional/Botania-CEu), Reliquary 1.3.4 (modid `xreliquary`), Harken Scythe Resharpened 1.5.1 (`harkenscythe`), Soul Shards Respawn 1.1.2 (`soulshardsrespawn`), Hexxit Gear 2.8.0 (no jar available), Dungeon Tactics 0.16.9 (`dungeontactics`).
Verified = read from the jar (recipes JSON, lang, class constants) or from the Botania-CEu source on GitHub. Everything else is marked (unverified).

## 1. Role in the pack
Botania is the magic tech tree. Its power is mana: generating flowers make it, spreaders move it, pools store it (1,000,000 per pool). It runs from early game (Petal Apothecary, Pure Daisy) to true endgame (Terrasteel, Alfheim trades, Gaia Guardian I/II, relics, Corporea).
Reliquary, Soul Shards and Harken Scythe are mob-drop and combat mods. Reliquary turns vanilla mob drops into relics, and here it also supplies the XU2 angel ring recipes. Soul Shards gives kill-gated spawners that need no power, which suits "kill N mobs" grind goals. Harken Scythe reaps blood and soul essence for altar infusions. Hexxit Gear and Dungeon Tactics are loot, armour and weapons. In the questline, magic should be fed by the factory (fuel, lava, food, XP, TNT, mob farms) and give something back: RF from the Mana Fluxfield, ores from the Orechid, plus flight and utility.

## 2. Progression ladder
### Botania (power = mana)
- **M0 Flowers.** Mystical Flowers `botania:flower` 0-15 → Petals `botania:petal` 0-15 (unverified ids) → Petal Apothecary `botania:altar:0` (verified recipe: cobble + slab + any petal). Lexica `botania:lexicon`, Wand of the Forest `botania:twigwand` (unverified). Pure Daisy turns stone into Livingrock `botania:livingrock` and logs into Livingwood `botania:livingwood`. All special flowers are ONE id, `botania:specialflower`, and the NBT tag `type` says which flower it is (e.g. `{type:"endoflame"}`; NBT key unverified).
- **M1 Mana basics.** Mana Spreader `botania:spreader:0` (livingwood + gold + petal), Mana Pool `botania:pool:0` (5 livingrock; 1M mana), Diluted Mana Pool `botania:pool:2` (10k). Infusing items in a pool gives Manasteel `botania:manaresource:0` (iron, ~3,000 mana), Mana Pearl `:1` (ender pearl, ~6,000) and Mana Diamond `:2` (diamond, ~10,000); costs unverified. Also: Mana Tablet `botania:manatablet` (verified: 8 livingrock + pearl or diamond), Spark `botania:spark` (verified), Mana Splitter `botania:distributor`, Mana Pump `botania:pump`, Mana Void `botania:manavoid`. Pulse spreader `botania:spreader:1` = spreader + redstone.
- **Generating flowers (CEu config defaults, verified from source):** Hydroangeas 1 mana/t; Endoflame 3/t while burning (fuel burn time ×0.5, max 32000 t); Thermalily 20/t for 900 t per lava source, then a 6000 t cooldown; Munchdew 160 per leaf; Kekimurus 1800 per cake slice; Gourmaryllis food ×70 (cap 9000); Narslimmus 1200+ per slime; Spectrolus 2400 per wool; Rafflowsia 2100 per flower; Entropinnyum 6500 per TNT; Rosa Arcana 50 per player XP point / 35 per orb XP; Shulk Me Not 75,000 per trigger; Dandelifeon 60 × cell age (range 12, step every 10 t).
- **M2 Runes.** Runic Altar `botania:runealtar` (verified: 5 livingrock + mana pearl or mana diamond; livingrock is the catalyst). Runes `botania:rune:0-15` (verified order: 0 Water, 1 Fire, 2 Earth, 3 Air, 4 Spring, 5 Summer, 6 Autumn, 7 Winter, 8 Mana, 9 Lust, 10 Gluttony, 11 Greed, 12 Sloth, 13 Wrath, 14 Envy, 15 Pride). Costs (unverified): elements 5,200; seasons and Mana 8,000; sins 12,000. The altar keeps rune inputs (config `runicAltarRetainedItems`).
- **M3 Terrasteel.** Terrestrial Agglomeration Plate `botania:terraplate` (verified: 3 lapis blocks, runes of Water/Fire/Earth/Air/Mana, Manasteel block `botania:storage:0`). Manasteel + Mana Pearl + Mana Diamond dropped on the plate, then 500,000 mana (unverified), gives Terrasteel `botania:manaresource:4`; its nugget is `:18`. CEu r1.10-370 re-implemented the plate as a recipe registry (`RecipeTerrestrialAgglomeration`), and r1.10-374 fixed a plate "recipe cheese". Gear: Terra Blade `botania:terrasword`, Terra Shatterer `botania:terrapick`, Terra Truncator `botania:terraaxe`, terrasteel armour.
- **M4 Alfheim (trades, NOT a dimension).** Elven Gateway Core `botania:alfheimportal` (verified: 6 livingwood + 3 terrasteel nuggets). The frame is livingwood + glimmering livingwood, with 2 Natura Pylons `botania:pylon:1` on mana pools; activate it with the wand. Trades (ratios unverified): 2 Manasteel → Elementium `:7`, Mana Pearl → Pixie Dust `:8`, Mana Diamond → Dragonstone `:9`, Livingwood → Dreamwood `botania:dreamwood`, Managlass → Alfglass `botania:elfglass`. Unlocks: Elven Mana Spreader `botania:spreader:2` (verified: dreamwood + elementium), elementium gear, and Corporea: Corporea Spark `botania:corporeaspark:0` (verified: spark + pixie dust + Ender Air Bottle `botania:manaresource:15`), Master Corporea Spark `:1` (+ dragonstone), Corporea Index `botania:corporeaindex` (verified: 2 ender air, 4 obsidian, 2 dragonstone, corporea spark), plus Funnel, Interceptor, Retainer and Crystal Cube.
- **M5 Gaia.** 8 Gaia Pylons `botania:pylon:2` around an active Beacon (nether star, so Wither first). Right-clicking the beacon with a Terrasteel Ingot summons Gaia Guardian I (entity `botania:doppleganger`); a Gaia Spirit Ingot summons Gaia Guardian II (unverified for CEu). Drops: Gaia Spirit `botania:manaresource:5`. Gaia Spirit Ingot `:14` (recipe unverified). Gaia Mana Spreader `botania:spreader:3` (verified: elven spreader + dragonstone + Gaia Spirit). Flügel Tiara `botania:flighttiara` and relics (Dice of Fate `botania:dice`, Rings of Thor/Odin/Loki, Key of the King's Law, Eye of the Flügel, Fruit of Grisaia; `relicsEnabled` defaults to true) come later.
- **M6 Endgame automation.** Mana Fluxfield `botania:rfgenerator` (verified recipe: livingrock, 4 redstone blocks, manasteel ingot; `fluxfieldEnabled` defaults to true) turns mana into RF (1 mana = 10 RF, unverified). Also: Dandelifeon, Entropinnyum and Thermalily arrays, Crafty Crate `botania:opencrate:1` + crafting patterns, mana carts, the Rune Crafter challenge, and Corporea requests of 50,000 items.

### Reliquary 1.3.4 (draft from knowledge, ids unverified)
Mob Ingredients `xreliquary:mob_ingredient` drop from vanilla mobs. Meta 1 Withered Rib and meta 5 Bat Wing are confirmed by the pack's angel-ring script; the other metas are unverified. Mob Charm Fragments → Mob Charms → Mob Charm Belt (anti-aggro). Handgun `xreliquary:handgun` from three gun parts, plus magazines and bullets. Apothecary Mortar/Cauldron make potions. Alkahestry Tome turns redstone charge into copies of items. Altar of Light `xreliquary:alkahestry_altar`. Pedestals. Emperor's Chalice `xreliquary:emperor_chalice` (verified in the pack script: the tooltip says some recipes consume it). Relics: Rending Gale, Hero's Medallion, Midas Touchstone, Destruction Catalyst, Void Tear, Fortune Coin, Infernal Chalice, Phoenix Down, Angelic Feather.

### Soul Shards Respawn 1.1.2 (draft, unverified)
A Soul Shard `soulshardsrespawn:soul_shard` is bound to one mob type by killing it. Tiers 1-5 at 64/128/256/512/1024 kills (unverified defaults). A Soul Cage `soulshardsrespawn:soul_cage` spawns that mob without power; higher tiers spawn faster, and the top tier does not need a player nearby.

### Harken Scythe Resharpened 1.5.1 (names verified from lang; ids = lang keys)
- **H0.** Reaping scythes and glaives in wood, stone, iron, gold and diamond (e.g. `harkenscythe:iron_scythe`, `harkenscythe:diamond_glaive`) reap Bloody Essence and Ghostly (soul) Essence from mobs.
- **H1.** Essence containers: Basic Essence Keeper → Essence Keeper → Essence Vessel (`harkenscythe:essence_vessel`). Throw a Blunt Harken Blade at essence to get the Harken Athame.
- **H2.** Altar of Blood `harkenscythe:blood_altar` and Altar of Souls `harkenscythe:soul_altar`: place an item, then right-click with the athame to infuse it using nearby essence. Supporting blocks: Blood/Soul Crucible and Blood/Soul Absorber.
- **H3.** Livingmetal Ingot `harkenscythe:livingmetal_ingot` and Livingmetal Core. Biomass: Biomass Seed → germinate on the blood altar → plant in tilled Creep Blocks. Soumberglass Ingot: smelt Soul Soot. An Unpowered Totem of Undying is powered on the soul altar.
- **H4.** Livingmetal and Biomass tools and armour (self-repairing). Vampire Knife: repair the Damaged Vampire Knife, which is extremely rare Nether loot. Lady Harken Scythe (secret). Soul Reaper `harkenscythe:reaper_scythe`. Also the Dimensional Mirror, Deadtime Watch, Tome of Refreshing and ethereal trinkets.
- **Mobs:** Harbinger, Soulbearer, Titanbearer, Ectoglobin, Hemoglobin, Exospider, Spectral Human, Spectral Miner, Hothead, Skeleton Shaman.

### Hexxit Gear 2.8.0 (no jar; all unverified)
Loot-only armour sets (Tribal, Thief, Scale, Sage) with set abilities, and the Hexbiscus flower → Hexical Essence/Diamond.

### Dungeon Tactics 0.16.9 (pending jar check)

## 3. Hard / expensive items (draft)
1. Terrasteel Ingot: about 500k mana plus a manasteel ingot, mana pearl and mana diamond each. Automate the Pure Daisy, the infusion of iron, diamond and pearl, and dropping items onto the plate.
2. Gaia Spirit and Gaia Spirit Ingot: Gaia fights only; each fight costs a terrasteel or gaia ingot, and the ritual needs a beacon.
3. Gaia Mana Spreader and Flügel Tiara: gaia spirits plus elementium and dragonstone.
4. Relics (Dice of Fate): random drops from Gaia II.
5. Corporea Index network: the "Invader Girl" advancement for requesting 50,000 of one item.
6. A full set of 16 runes, with sins at 12k mana each and runes as inputs.
7. A Mana Fluxfield power plant: needs tens of thousands of mana per second.
8. Reliquary Mob Charm Belt with every charm (fragment grind), Rending Gale, Hero's Medallion.
9. A tier 5 Soul Shard (1024 kills) and Soul Cage.
10. Harken Vampire Knife, Lady Harken Scythe, full Livingmetal armour, a full Essence Vessel.

## 4-7: see final version (pending)

## Open checks
Reliquary metas and recipes; Soul Shards tiers and config; Harken altar recipe defaults; Dungeon Tactics items; Gaia II summon item; Gaia ingot recipe; Botania mana costs.
