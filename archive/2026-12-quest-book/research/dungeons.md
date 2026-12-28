# Dungeons, bosses and combat: CQR, Battle Towers, Hyxcate, Infernal Mobs, structures, weapons

Questline research, planning only. Draft 1, written after the usage-limit stop. Sources:
- jars read: CQR 2.7.1b default configs and lang, Battle Towers, Hyxcate, Infernal Mobs
- pack CraftTweaker scripts
- world census `/mnt/user-data/uploads/analysis/census-live.json` (whole converted world)
- `HANDOVER.md`

Everything else comes from my own knowledge and is marked (unverified).

## 0. Headline findings (verified)
- **The old world has no CQR dungeons.** The world was generated on Tekxit 3 v1.2. The census has **zero** `cqrepoured` tile entities or entities in any dimension. Every CQR dungeon will be in chunks generated after the move to Pi.
- **Battle Towers are everywhere.** 717 unkilled `battletowers:golem` entities are saved in overworld chunks, plus 37 in Twilight Forest (DIM7), 3 in the End and 2 in the Deep Dark (DIM-11325). They are the most reliable boss in the old world.
- **Infernal Mobs was already in Tekxit 3.** Example: the 2021 elite zombie "Jeffrey Oh" at 293, 63, 367. Elites are a spawn-time modifier, so they appear in old chunks too. Pi's `infernalmobs.cfg` disables `MM_Regen` and `MM_Ender`; the test copy enables them.
- **Other reliable fights already in the world:**
  - 30 Elder Guardians alive in saved monuments.
  - 84 Quark pirates (pirate ships).
  - Unspawned Twilight Forest boss spawners in DIM7: Lich 21, Naga 14, Minoshroom 15, Knight Phantom 27, Ur-Ghast 5, Snow Queen 4, Alpha Yeti 9, Hydra 1.
  - The Wither and the Ender Dragon (respawnable) can be fought anywhere.
- **The angel ring is already a dungeon gate** (`Recipe Fixes.zs`):
  - All 6 `extrautils2:angelring` recipes are removed, and the tooltip says "find this in dungeons as loot".
  - Base ring `:0` is loot only.
  - `:1` = base ring + 4 feathers + 2 `natura:materials:3`.
  - `:2` = `:1` + `dimdoors:fabric:6`.
  - `:3` = base ring + 2 `xreliquary:mob_ingredient:1` + 2 red wool.
  - `:4` = base ring + 4 `cqrepoured:feather_golden`.
  - `:5` = base ring + 4 `xreliquary:mob_ingredient:5`.
  - Any variant + `weaponmod:knife.diamond` (shapeless) gives back the base ring `:0`.

## 1. Role in the pack
This is the adventure layer. It runs from the early game to the late game, beside the tech tree, and needs no power. Weapon mods (Balkon's WeaponMod, Balkon's Expansion, Asgard Shield, LegendGear) arm the player early. Infernal elites and Battle Towers are the mid-game threats. CQR dungeons and bosses are the late adventure content, and they hand out the unique drops (golden feathers, boss weapons and armour) that can feed tech gates. Hyxcate adds night events (meteors, lunar events) as optional side goals.

## 2. Progression ladder (adventure tiers; no power used)
**A0. Armed (any time)**
- WeaponMod weapons, item ids `weaponmod:<type>.<material>` (pattern from the verified `weaponmod:knife.diamond`; other types unverified):
  - melee: spear, halberd, battleaxe, warhammer, knife, flail, katana, boomerang
  - ranged: musket, blunderbuss, crossbow + bolts, blowgun + darts, flintlock, javelin
  - other: cannon, dummy
- Balkon's Expansion adds the same weapons in modded metals such as copper, bronze, steel and silver (unverified).
- Asgard Shield adds shields with parry and bash (unverified).
- Gate to A1: a diamond knife (it is needed later for the angel rings anyway).

**A1. Elites and night events**
- Infernal Mobs: Elite, Ultra and Infernal tiers with random modifiers (1UP, Blastoff, Bulwark, Ender, LifeSteal, Regen, Vengeance, ... (list unverified)). Their loot is enchanted gear from the config lists.
- Hyxcate (modid `nyx`): meteors and lunar events (Blood Moon, Harvest Moon, Star Shower, Full Moon (unverified for this fork)).
- Trumpet Skeleton and Eyes in the Darkness: nuisance mobs.
- Rebirth of the Mobs: mobs can come back after death (unverified).

**A2. Battle Towers (old world, reliable)**
- Each tower has floors with vanilla spawners and loot chests, and a dormant Golem (`battletowers:golem`) at the top. The golem fires `battletowers:golemfireball`.
- Killing the golem may trigger the tower's collapse (default unverified).
- Golem drops: diamonds and redstone (unverified).
- 717 towers are still unbeaten in saved overworld chunks.

**A3. Near CQR (new chunks only)**
These dungeons do not depend on distance from spawn. In each table row, the arrow points to the boss.

| Dungeon (default config in the jar) | Where | Weight / chance | Inhabitants → boss |
|---|---|---|---|
| ShipLarge (Galleon, Galleon_Cannons), ShipSmall (7 ships), Island (Pirate_Island) | OCEAN | 30/50, 30/35, 10/30 | PIRATE → Pirate Captain `cqrepoured:pirate_captain` |
| Airship (2 pirate airships) | WATER + RARE | 10/20 | PIRATE → Pirate Captain |
| CastleSnow (incl. Walker-Citadel-v10), RandomizedCastleSnow, OutpostSnow | SNOWY | 60/70, 20/70, 30/35 | WALKER → Abyss Walker King `cqrepoured:walker_king` |
| Taverns | plains/forest/swamp/savanna | 10/70 | TAVERNFOLK (boss slot `cqrepoured:golem`) |
| VegetatedCave | SWAMP | 40/60 | GREMLIN (no inhabitant boss) |
| Volcano (with an underground stronghold and boss room) | MOUNTAIN + RARE | 10/15 | GREMLIN |

**A4. Far CQR (distance-ring bosses)**
- Dungeons with the DEFAULT inhabitant pick their mobs by distance from world spawn (`mobTypeChangeDistance` = 1500, verified):

  | Distance from spawn (blocks) | Inhabitants → boss |
  |---|---|
  | 0-1,499 | SKELETON → Necromancer `cqrepoured:necromancer` |
  | 1,500-2,999 | ZOMBIE → Lich `cqrepoured:lich`, or MUMMY (no boss) |
  | 3,000-4,499 | ILLAGER → Exterminator Prototype `cqrepoured:exterminator` |
  | 4,500-5,999 | SPECTER (no boss) |
  | 6,000-7,499 | MINOTAUR (no boss) |
  | 7,500 and beyond | a random ring for each dungeon |

- DEFAULT dungeons:
  - Castle (8 templates, 55/70)
  - CastleFloating (5/70)
  - RandomizedCastle (30/70)
  - Outpost (30/35)
  - StrongholdLinearDesert (SANDY, 30/30)
  - StrongholdLinearSnow (SNOWY, 20/70)
- No dungeon generates within 25 chunks (400 blocks) of spawn.
- CQR mob health rises with distance (`enableHealthChangeOnDistance` = true, `distanceDivisor` = 1000; formula unverified).

**A5. Nether and special CQR bosses**
- NetherCity (grid city, 10/15): BOARMAN → Boarmage `cqrepoured:boar_mage`.
- NetherCityFloating (hanging city, 10/15): MINOTAUR.
- NetherIsland (`Nether_Dragon_Island`, 8/10): generates only after a NetherCity exists. Its boss is the Nether Dragon (unverified).
- Template-only bosses (names from the lang file): Shelob (giant spider), Giant Tortoise, Nether Dragon, Ender King, Ender Calamity, Giant Silverfish, Giant Endermite. Their ids should follow the `cqrepoured:<name>` pattern (unverified).
- The jar has no End dungeon config, so the **Ender Calamity probably never generates naturally** (unverified). Do not make it a required quest.

**What is reliably findable on this big old world**
- Explored land reaches about 6,000 blocks from spawn (quarries at 3937, 5359; oil spring at 1064, 6056). Fresh overworld chunks are therefore mostly 6,000+ blocks out, in the MINOTAUR (no boss) and random-ring zones.
- So the Necromancer, Lich and Exterminator are luck-of-the-draw. Reliable bosses are:
  - the Pirate Captain (any new ocean)
  - the Walker King (any new snowy biome)
  - the Boarmage (fresh Nether is close: 1 Nether block = 8 overworld blocks)
  - the Battle Tower Golem (717 already in the world)
  - Twilight Forest bosses (spawners still present)
  - the Wither, the Ender Dragon and Elder Guardians
- Quests should ask for "any CQR boss" and make the distance-ring bosses optional.

## 3. Hard / expensive items (adventure endgame)
- `cqrepoured:feather_golden` (4 per golden angel ring). Its loot source is still to be checked. It is finite unless it is renewable.
- `extrautils2:angelring:0`: loot only and finite. Every friend needs one: 1 found ring + 1 diamond knife per re-skin.
- CQR boss weapons and armour (Walker King, Pirate Captain, Exterminator; ids unverified). One per boss kill.
- Nether stars in bulk (Wither farm): wither skeleton skulls (fortress farm) + soul sand → summon and kill.
- Meteor materials (Hyxcate). They depend on night events and cannot be automated (unverified).
- Battle Tower clears in bulk: a 25-golem goal is feasible because 717 exist.
- Infernal-tier loot (enchanted diamond gear): random and not farmable on demand.

## 4. Cross-mod hooks
- **Ring inputs from combat:**
  - XU2 angel rings consume `cqrepoured:feather_golden`, `weaponmod:knife.diamond`, `xreliquary:mob_ingredient:1` (withered rib, from wither skeletons) and `:5` (bat wing), `natura:materials:3` and `dimdoors:fabric:6` (names unverified).
  - Combat is the only source of these, so the angel-ring chain is the natural "combat feeds tech" bridge that already exists.
- **Mob farming already built** (census): IF Mob Slaughter Factory ×2, EnderIO Powered Spawner ×1, Soul Shards cages ×2. They can farm Reliquary ingredients and vanilla drops.
  - They cannot farm bosses.
  - Whether Infernal modifiers apply to spawner mobs is unverified.
- **Three "meteor" systems; keep them apart:**

  | System | What it gives | Owning chapter |
  |---|---|---|
  | AE2 meteorites (303 sky-stone chests in the census) | inscriber presses | AE2 |
  | Galacticraft fallen meteors | meteoric iron (unverified ids) | Galacticraft |
  | Hyxcate (`nyx`) meteors | meteor materials | this combat chapter, as optional side goals |

- **Weapon overlap:** many weapon mods are in the pack: WeaponMod, Balkon's Expansion, CQR weapons, Reforged, Dungeon Tactics, Hexxit Gear, Harken Scythe, LegendGear, Redstone Arsenal, Tinkers. Use a Tinkers or Redstone Arsenal weapon as the canonical "tech weapon". Use WeaponMod only for the diamond knife (it is needed in recipes).
- **Shields:** Asgard Shield vs the vanilla shield vs CQR boss shields. Any of them can count.
- **YDM's Weaponmaster** is cosmetic only (it shows carried weapons on the body). No quests.

## 5. Quest ideas (Combat and Adventure chapter)
Format: title | type | requirement | chapter | reward

1. Sharp Start | craft-detect | `weaponmod:knife.diamond` ×1 | C1 | 16 iron ingots
2. Pick a Fighting Style | obtain (any of) | WeaponMod halberd/warhammer/flail (`weaponmod:halberd.iron` etc., unverified) | C1 | XP
3. Shield Wall | obtain | any Asgard Shield shield (id unverified) | C1 | XP
4. Doot Doot | kill | Trumpet Skeleton (`trumpetskeleton:trumpet_skeleton`, unverified) ×1 | C1 | fun reward
5. Elite Slayer | milestone-checkbox (honor) | kill 10 Infernal mobs | C1 | enchanted book
6. Night Watch | milestone-checkbox | survive a Hyxcate Blood Moon | C1 | food
7. Fallen Star | obtain | a Hyxcate meteor material (id pending) ×4 | C2 | XP
8. Storm the Tower | kill | `battletowers:golem` ×1 | C2 | diamonds
9. Tower Breaker | kill | `battletowers:golem` ×5 | C3 | Reliquary or XU2 goodies
10. Monument Raid | kill | `minecraft:elder_guardian` ×1 (30 exist) | C2 | sponge
11. Pirates Ahoy | kill | `cqrepoured:pirate_captain` ×1 | C3 | gold blocks
12. King of the Abyss | kill | `cqrepoured:walker_king` ×1 | C3 | ender pearls
13. Pigs of Fire | kill | `cqrepoured:boar_mage` ×1 | C3 | blaze rods
14. Ring Bearer | obtain | `extrautils2:angelring` (any meta) ×1 | C3 milestone | none (the ring is the prize)
15. Gilded Wings | obtain | `cqrepoured:feather_golden` ×4, then craft `extrautils2:angelring:4` | C4 | title
16. Dark Arts (optional; one of) | kill | Necromancer / Lich / Exterminator Prototype | C4 | XP
17. Wither Slayer | kill | `minecraft:wither` ×1 | C4 | beacon
18. Dragon Again | kill | `minecraft:ender_dragon` ×1 | C5 | dragon breath
19. Twilight Trophy Case | obtain | 4 different TF trophies (cross-reference: dimensions group) | C4 | XP

Extremely difficult:

20. **Star Forge** | submit | `minecraft:nether_star` ×64
    - Chain: wither skeleton farm (fortress spawns or a Powered Spawner with a soul vial) → skulls; soul sand → 64 Wither summons in a killing cage.
21. **Tower Demolition** | kill | `battletowers:golem` ×25
    - Needs a long-range expedition.
22. **Grand Admiral** | kill | `cqrepoured:pirate_captain` ×5
    - Needs new oceans (only new chunks have them).
23. **Infernal Tide** | submit 32 Infernal-only drops
    - Only if a CraftTweaker drop function or config token makes them detectable (see §6).
24. **Meteor Collector** | submit 256 Hyxcate meteor materials (id pending)
    - Needs many nights, or a meteor-finder route.

## 6. Suggested CraftTweaker gate recipes (≤5)
1. **Keep the angel-ring gate as it is.** No change is needed. Use quests to point players at it.
2. **Boss trophy in a top tech item** (optional): put one CQR boss drop (Walker King or Pirate Captain item, id pending) into one late-game recipe, for example a Galacticraft tier-3 rocket part or a Simply Jetpacks top-tier pack.
   - Why: this ties the adventure line to the tech line.
   - Risk: bosses are finite and new-chunk-only. Pick a boss that new chunks supply reliably (Pirate, Walker) and allow "any boss drop" through an oredict group.
3. **Infernal token** (optional): add an otherwise uncraftable token to `infernalmobs.cfg` Ultra/Infernal drop lists so quests can count it. Do this through the config, not CraftTweaker. Format unverified.
4. Do **not** gate anything on the Ender Calamity, Necromancer, Lich or Exterminator: they may never generate near the players.

## 7. Pitfalls
- **New chunks only.** CQR, Ruins, Oceanic Expanse shipwrecks and Hyxcate structures appear only in fresh chunks. Travel adds world size and memory (CQR cache already capped at 32).
- **Recurrent Complex:** its structure data is 702 bytes, so effectively none generated. Keep it out of quests.
- **CQR protection:**
  - Dungeon blocks cannot be broken or placed until the boss or nexus dies (`enableProtectionSystem` with `preventBlockBreaking` and `preventBlockPlacing`).
  - CQR spawners release all their mobs within 48 blocks (`spawnerActivationDistance` = 48).
  - Boss damage drops 25% per extra player (`bossDamageReductionPerPlayer` = 0.25; semantics unverified).
- **Kill tasks see only entity ids.** An Infernal elite counts the same as a plain zombie. Rebirth of the Mobs may double-count kills (unverified).
- **Do not create quests that encourage killing named mobs.** Jeffrey Oh (Infernal zombie, 293, 63, 367) and the named wolf and penguin are the owner's.
- **Loot is random.** Golden feathers and angel rings are random and finite. Do not make Gilded Wings a hard requirement for others.
- **Entity Purger is in the pack.** Check that its config does not purge CQR bosses or Battle Tower golems (unverified).
- **Battle Tower collapse** after a golem kill can damage nearby builds (unverified default).
- **Infernal Mobs:** Pi's config (Regen/Ender off) differs from the test copy (on). Decide one setting before writing quests.

## Open checks (draft 1)
- Golden feather source: which CQR chest or boss loot tables.
- CQR boss unique drops and ids.
- Which templates hold the template-only bosses.
- Whether the Wall in the North is on by default.
- Battle Tower golem drops, tower collapse default, loot config.
- Infernal Mobs default loot lists and rarity.
- Hyxcate meteor items and ids.
- Oceanic Expanse, LegendGear, Asgard Shield, Eyes in the Darkness and Trumpet Skeleton ids (no jars available).
