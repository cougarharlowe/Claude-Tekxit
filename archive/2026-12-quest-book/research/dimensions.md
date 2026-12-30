# Dimensions & Adventure: Twilight Forest, Aether, Atum, NetherEx, Dimensional Doors, vanilla Nether/End

Sources: pack jars unpacked (loot tables, recipe JSON, advancement JSON, ore-dict bytecode) for TF 3.15.1 and Aether 1.5.4.1; Atum/NetherEx/DimDoors still being checked. Anything not read from a jar is marked (unverified). DRAFT 1 (see Open checks).

## 1. Role in the pack
These mods are the pack's exploration/combat side: almost no machines and no power. They produce finite or slow "proof of adventure" items (boss drops, trophies, dungeon loot, rare metals) that make good gate ingredients for tech tiers and good quest submissions. Twilight Forest runs early to late (9 bosses in an advancement-locked order). The Aether is early-mid (3 dungeons). Nether/NetherEx/Atum are mid-game; End, Wither and DimDoors are late. Recommended: an **Adventure chapter (A0-A5)** that runs parallel to the tech chapters, where each stage hands a gate item to the matching tech tier.

## 2. Progression ladder (no power anywhere; gating = boss/advancement)

### 2a. Twilight Forest 3.15.1 (MetallicaFan011 "Deforestation Edition" fork, modid `twilightforest`): verified
Entry: throw a diamond into a 2x2 water pool rimmed with grass/flowers to create `twilightforest:twilight_portal` (config `portalCreationItems`, default diamond (unverified for this fork)). Progression is enforced by a gamerule (config `progressionRuleDefault`). Until the player holds the previous advancement, the next area is cursed (Lich tower barrier, mosquitoes, darkness, fire swamp, cold, acid rain, thorns). The chain below is read from the jar's advancement files:

| Tier | Step (structure) | Advancement id (prereq) | Verified drops |
|---|---|---|---|
| T0 | enter TF | `twilightforest:root` | - |
| T1 | Naga (Naga Courtyard) | `twilightforest:progress_naga` | `twilightforest:naga_scale` x6-11, `twilightforest:trophy:0` |
| T2 | Lich (Lich Tower) | `progress_lich` (naga) | 1 of `twilight_scepter`/`lifedrain_scepter`/`zombie_scepter`/`shield_scepter`, ench. gold gear, ender pearls, `trophy:1` |
| T3a | Minoshroom (Labyrinth, swamp) | `progress_labyrinth` = eat `meef_stroganoff` (lich) | `meef_stroganoff` x2-5, `trophy:6`; vault: `steeleaf_ingot` x1-12, `ironwood_ingot` x1-9, `mazebreaker_pickaxe` |
| T3b | Hydra (Fire Swamp lair) | `progress_hydra` (labyrinth) | `fiery_blood` x7-10, `hydra_chop` x5-35, `trophy:2` |
| T3c | Trophy Pedestal (Dark Forest ruin) | `progress_trophy_pedestal` (place any trophy on `trophy_pedestal`) (lich) | unlocks Knight Stronghold |
| T4a | Knight Phantoms (Goblin Knight Stronghold) | `progress_knights` (pedestal) | boss chest: ench. knightmetal sword/pick/axe, `phantom_helmet`/`phantom_chestplate`, `trophy:4` |
| T4b | Ur-Ghast (Dark Tower, needs `tower_key`) | `progress_ur_ghast` (knights) | boss chest: `carminite` x1-3 (4 rolls), `fiery_tears` x1-5 (2 rolls), `trophy:3` |
| T5a | Alpha Yeti (Yeti cave, Snowy Forest) | `progress_yeti` (lich) | `alpha_fur` x6, `ice_bomb` x6. **No trophy**: `trophy:7` exists but neither loot table nor boss class drops it |
| T5b | Snow Queen (Aurora Palace, Glacier) | `progress_glacier` (yeti) | `triple_bow` or `seeker_bow`, packed ice, `trophy:5` |
| T6 | Highlands open | `progress_merge` (hydra + glacier + ur_ghast) | - |
| T7 | Troll Caves | `progress_troll` (hold `lamp_of_cinders`, troll vault rare) | `magic_beans` (Troll 2.5%) lead to the cloud castle and giant tools |
| T8 | Final Castle | `progress_thorns` (find castle) / `progress_castle` | Both are tagged "[NYI]" in the lang file. Final Boss Spawner (`boss_spawner:9`) spawns a placeholder Kobold. Use "reach the castle" as the last TF milestone |

Unique materials (all ids verified; ore names from the TFRecipes bytecode):
- Naga Scale `twilightforest:naga_scale`: boss only (plus rare hollow-hill chests).
- Steeleaf `twilightforest:steeleaf_ingot` (ingotSteeleaf): **chest-only** (labyrinth, hollow hills, stronghold rooms, dark tower). Not renewable. Block: `block_storage:2`.
- Ironwood `twilightforest:ironwood_ingot` (ingotIronwood): `liveroot` + iron ingot + gold nugget gives `ironwood_raw` (oreIronwood), which you then smelt. Liveroot comes from underground root blocks (finite). Block: `block_storage:0`.
- Fiery Ingot `twilightforest:fiery_ingot` (ingotFiery): shapeless `fiery_blood` OR `fiery_tears` + iron ingot. Supply is finite (Hydra/Ur-Ghast). Block: `block_storage:1`.
- Knightmetal `twilightforest:knightmetal_ingot` (ingotKnightmetal): 9 `armor_shard` (from Goblin Knight, Helmet Crab and Block Goblin, 0-2 each) make `armor_shard_cluster` (oreKnightmetal), which you smelt. **Farmable with mob spawners.** `knightmetal_block`, `knightmetal_ring`, `block_and_chain`.
- Carminite `twilightforest:carminite`: 4 `borer_essence` (Towerwood Borer) + 4 redstone + 1 `minecraft:ghast_tear`. **Farmable**, and it ties the Nether (ghast tears) to TF. Block: `block_storage:4`.
- Arctic Fur `twilightforest:arctic_fur` (furArctic), from Yetis and Winter Wolves. **Farmable.** Block: `block_storage:3`. Alpha Fur `alpha_fur` is boss-only.
- Trophies `twilightforest:trophy:<meta>`: 0 Naga, 1 Lich, 2 Hydra, 3 Ur-Ghast, 4 Knight Phantom, 5 Snow Queen, 6 Minoshroom, 8 Questing Ram.
- Uncrafting Table `twilightforest:uncrafting_table`: 8 crafting tables around `maze_map_focus`. The focus drops from Minotaur (2.5%) and Boggard (20%) and appears in labyrinth/stronghold rare chests. The table also turns up in hollow-hill and graveyard rare chests.
- Magic tree cores `twilightforest:magic_log_core` (Timewood Clock / Heart of Transformation / Minewood Core / Sortingwood Engine; metas 0-3 unverified). Saplings `twilight_sapling:5-8` come only from tree-cache ultrarare loot.
- Charms `charm_of_life_1/2`, `charm_of_keeping_1/2/3` (4:1 upgrades). Questing Ram (feed 16 wool colours) gives iron/gold/diamond/emerald/lapis blocks, `crumble_horn` and `trophy:8`.
- Tinkers: Tinkers' Antique keeps modid `tconstruct`, so TF's compat registers the materials fierymetal, knightmetal, nagascale, steeleaf and raven_feather. Molten fluid blocks `molten_fierymetal`, `molten_knightmetal`, `fiery_essence` exist (fluid names unverified).

### 2b. The Aether (Aether Legacy 1.5.4.1, modid `aether_legacy`): ids from item models + ore-dict bytecode
Entry: glowstone-block frame lit with water (unverified, standard behaviour). Advancement `aether_legacy:enter_aether`.
- AE1: `ambrosium_ore` gives `ambrosium_shard` (Enchanter fuel). `zanite_ore` gives `zanite_gemstone` (gemZanite) / `zanite_block`. Machines: `aether_legacy:enchanter` (lang has both "Enchanter" and "Altar"), `freezer`, `incubator`. Advancements `craft_altar`, `craft_incubator`.
- AE2: Bronze Dungeon, boss **Slider**, Bronze Key, treasure chest. `gravitite_ore` goes through the Enchanter to make `enchanted_gravitite` (blockEnchantedGravitite), then gravitite tools (adv `gravitite_tools`).
- AE3: Silver Dungeon. Valkyries drop `victory_medal`; 10 are needed to challenge the **Valkyrie Queen** (unverified). Silver Key, Valkyrie gear (adv `dethroned` (unverified mapping)).
- AE4: Gold Dungeon, **Sun Spirit**, Golden Key, Phoenix armour, `life_shard`, `iron_bubble` (adv `extinquished` (unverified mapping)). `sun_altar` controls Aether time afterwards.

### 2c. Atum 2.0.20 (modid `atum`) (unverified; being checked)
Entry: sandstone frame filled with water, activated with a Scarab. Pyramids hold Pharaohs, which drop god-themed artifacts (godforged relics).

### 2d. NetherEx 2.2.5 (modid `netherex`) (unverified; being checked)
New Nether biomes (Ruthless Sands, Fungi Forest, Torrid Wasteland, Arctic Abyss) only generate in newly generated Nether chunks. Materials: rime crystal, amethyst crystal, wither bone (Wither Skeleton). Ghast Queen boss.

### 2e. Dimensional Doors 3.2.3 (modid `dimdoors`) (unverified; being checked)
Doors into pocket dimensions; death or unstable rifts send you to Limbo. Items: World Thread, Stable Fabric, Fabric of Reality (`dimdoors:fabric:<colour>`). The pack's angel-ring script uses `dimdoors:fabric:6` (angel ring meta 1 to meta 2).

### 2f. Vanilla Nether / End
Nether: blaze rods, `minecraft:ghast_tear` (needed for carminite), wither skeleton skull `minecraft:skull:1`. The Wither drops `minecraft:nether_star` (adv `minecraft:nether/summon_wither`, `minecraft:nether/create_full_beacon`). End: Ender Dragon (`minecraft:end/kill_dragon`, `end/respawn_dragon`); `minecraft:dragon_egg` drops on the **first kill only**. Other End items: `minecraft:dragon_breath`, and from End Cities `minecraft:elytra` and `minecraft:shulker_shell` (`end/elytra`, `end/levitate`).

## 3. Hard / expensive items (TODO in final)
## 4. Cross-mod hooks (TODO in final)
## 5. Quest ideas (TODO in final)
## 6. CraftTweaker gates (TODO in final)
## 7. Pitfalls (TODO in final)
- Pack script removes `<aether_legacy:skyroot_bucket>` (meta 0 = empty bucket) from `listAllmilk`/`milkBucket`. The Aether registers the **milk-meta** stack, so the removal probably does not match (still to check).

## Open checks
- Atum/NetherEx/DimDoors ids; Aether boss/key loot tables; skyroot milk meta; DimDoors fabric recipe.
