# Quest mod choice for the Tekxit 3.14 Pi server (MC 1.12.2)

Status: final research pass, 2026-12-02. "Verified" means it was read from the installed jars, from the mod's own
1.12 source on GitHub (raw.githubusercontent.com), or from Nomifactory's real quest file. Anything else is marked (unverified).

## 1. Role in the pack
The pack has no quest mod. The quest mod provides the "book": tier chapters, tasks that detect or take items, kill, visit
and energy milestones, and rewards. It has to:
- run on a small offline-mode server
- keep progress per group
- let Claude write the quests as text files, which the owner can then fix in game.

It covers the whole game, from the first chapter to the endgame goals.

## 2. Comparison

| | FTB Quests 1.12.2 | BetterQuesting + Standard Expansion | Hardcore Questing Mode |
|---|---|---|---|
| Latest 1.12.2 | `FTBQuests-1202.9.0.15.jar`, CurseForge file 3156637, 2 Jan 2021, 1.0 MB (verified) | Funwayguy repo, 1.12 branch: 3.5.327 at branch head (verified); CurseForge final 3.5.329 + StandardExpansion 3.4.151 (unverified). Maintained fork "BetterQuesting Unofficial" (CleanroomMC) is 4.3.2 (verified, repo) | 1.12.2 build not checked (unverified) |
| Extra libs | FTBLib (already installed) + Item Filters (verified: `required-after:itemfilters`) | Standard Expansion jar (original BQ) | none (unverified) |
| Licence | no LICENSE file in the 1.12 repo (verified); CurseForge lists All Rights Reserved (unverified) | MIT, both original and CleanroomMC fork (verified) | (unverified) |
| Quest files | many small SNBT text files, one per quest (verified) | one large `DefaultQuests.json` template; the world keeps its own copy (unverified detail) | JSON (unverified) |
| Editor | full in-game editor, saves back to the SNBT files (verified: `writeDataFull`) | in-game editor, clunky | in-game edit mode, hardest |
| Energy tasks | RF/FE, IC2 EU, BuildCraft MJ, Botania mana through a Task Screen block (verified) | none in Standard Expansion | none |
| Automated hand-in | Task Screen and Quest Chest accept hoppers, pipes and AE2 (verified: item-handler capability) | no, manual Submit only | delivery block (unverified) |
| Teams | FTBLib teams, already loaded for YABBA | BQ parties | HQM teams |
| Verdict | **recommended** | good second choice (Nomifactory uses it) | not recommended |

### FTB Quests facts (verified from the 1.12 source and the pack's jars)

**Dependencies**
- FTB Quests declares `FTBLib.THIS_DEP + ";required-after:itemfilters;…after:ic2;after:buildcraftcore;after:botania…"` and `acceptableRemoteVersions="*"`.
- The installed FTBLib 5.4.7.2 sets `THIS_DEP = required-after:ftblib@[5.4.7.2,)`. FTBLib's legacy 1.12 branch is version 5.4.7, so 5.4.7.2 is the last 1.12.2 FTBLib. FTB Quests needs nothing newer than that.
- YABBA 1.1.2.54 needs `ftblib@[5.4.3.148,)`. **No FTBLib update is needed, so YABBA is untouched.**
- FTBLib 5.4.7.2 even has an `ftbquests:custom_icon` hook built in.
- Item Filters: its 1.12 branch is version 1.0.4, so the jar is `ItemFilters-1.0.4.x`. The exact build is unverified; it is commonly 1.0.4.2.

**Task types**

| Task id | What it checks, and the keys it saves |
|---|---|
| `item` | keys: `items`, `count`, `consume_items` (true/false/default), `ignore_damage`, `ignore_nbt` (0 match, 1 ignore, 2 contain), `only_from_crafting` |
| `fluid` | keys: `fluid`, `amount` in mB, `nbt` |
| `forge_energy` | RF/FE; keys: `value`, `max_input` |
| `kill` | `entity` (registry name), `value` |
| `dimension` | `dim` (number) |
| `location` | `location: [dim,x,y,z,w,h,d]`, `ignore_dim` |
| `stat` | `stat`, `value` |
| `advancement` | `advancement`, `criterion` |
| `checkmark` | ticked by hand |
| `xp` | experience |
| `custom` | for scripts; needs KubeJS, which is not in the pack |
| `observation` | look at a block or entity: `type`, `match`, `properties`, `timer` |
| `interaction` | in the 1.12 branch source; confirm it is in the .15 jar |
| `biome` | in the 1.12 branch source; confirm it is in the .15 jar |

Integration tasks, which are switched on by mods that are in this pack:
- `ic2_energy` (EU): IC2 Classic 1.5.15 uses modid `ic2`, and its API signatures match what FTB Quests calls. The screen joins the IC2 net as an EV-tier sink (tier 4). Should work; test it.
- `buildcraft_mj`: BuildCraft 8.0.0 has `buildcraftcore` and `MjAPI`. The value is stored in micro-MJ (1 MJ = 1,000,000).
- `botania_mana`: Botania r1.10-377.

**Rewards**
- Reward types: `item, choice, random, loot, command, custom, xp, xp_levels, advancement, toast`.
- `random` and `loot` draw from reward tables. Loot crates are reward-table items that mobs can drop (`drop_loot_crates` in `file.snbt`).
- .15 is the release that fixed command rewards (from its changelog).

**Blocks**
- Task Screen
- Progress Detector and Progress Screen
- Quest Chest, which submits items piped into it
- Loot Crate Storage and Loot Crate Opener
- Quest Barrier, which only lets a team through once a quest is done
- Reward Collector

**How items are detected**
- An inventory listener runs on every slot change. Item tasks that do not consume finish by themselves as soon as the item is in a player's inventory.
- Tasks that consume need the Submit click in the book, or a Task Screen or Quest Chest. This consume path is unverified in detail; test it on staging.
- Repeatable quests always consume. The file-wide default is `default_consume_items`, which is false.

**Commands** (`/ftbquests …`)
- `editing_mode`, `change_progress`, `import_rewards_from_chest`, `export_rewards_to_chest`, `generate_item_chapter`.
- `change_progress <type> <team|*> [hex id]`: leave out the id to mean the whole book; `*` means every team. The type values come from tab completion (reset/complete…, exact names unverified).

**Where things are saved**
- Progress is stored as FTBLib team data inside the world save (exact path unverified, under `world/data/ftb_lib/`).
- The server loads quests from `config/ftbquests/normal/`. "normal" is used because the Packmode mod is not installed.

## 3. Recommendation: FTB Quests
Why:
- It is the best in-game editor.
- Quests are one small text file each, easy for Claude to write and easy to diff.
- It has real energy tasks for all four of this pack's power systems (RF, EU, MJ, mana).
- Bulk "submit" goals can be fed by AE2 or pipes, which suits huge endgame goals.
- Its teams are already loaded.
- It needs no library change.

BetterQuesting is the fallback if the licence matters more than features, because it is MIT. It has no energy tasks and no automated hand-in.

**Jars**: the same files go on the server AND every client. Both add items and blocks, so Forge needs them on both sides.
1. `FTBQuests-1202.9.0.15.jar`: new.
2. `ItemFilters-1.0.4.x.jar`: new. Take the newest 1.12.2 file on the CurseForge "Item Filters" page.
3. `FTBLib-5.4.7.2.jar`: already installed. Keep it as is.

Not needed: FTB Utilities, KubeJS, Packmode.

**Licence note**
- Friends can download all three jars from CurseForge themselves.
- The FTB jars have no open licence file, so putting them in a zip for friends counts as redistribution. FTB has generally allowed its mods in modpacks, but that is unverified.
- Safest: send friends a download list or a CurseForge instance export instead of the raw jars.
- BetterQuesting (MIT) could go in a zip freely.

## 4. Install steps (staging first; the owner says OK before any mod change)
1. Ask the owner for OK to add 2 jars. Back up the staging server and a copy of the live world.
2. Staging: put both jars in `mods/`. Start the server, then stop it. In `logs/latest.log`, check that FTB Quests and Item Filters loaded, that the "Loading quests from …/config/ftbquests/normal" line appears, and that there are no errors.
3. Teams: in the FTBLib Forge config (`config/ftblib.cfg`, file name unverified), category `teams`, set `autocreate_mp=true`. With that, every player gets their own team on join. Keys verified: `disable_teams`, `autocreate_mp`, `autocreate_sp`, `hide_team_notification`. For shared progress, the friends instead join one team. FTBLib has team create/join/leave/invite commands (class `CmdTeam`; the `/team` name is unverified) and a Teams screen.
4. Make the golden template. Join staging with the client jars. An OP runs `/ftbquests editing_mode`, then in the book makes one chapter with one quest per needed task type (item detect, item consume, kill, dimension, location, forge_energy, ic2_energy, fluid, checkmark) and one of each reward type, including a loot crate table. Stop the server. Copy `config/ftbquests/normal/` to Claude. These files fix the exact SNBT syntax: how items, dependencies and icons are written.
5. Claude generates the chapters (see section 5). Copy them into `config/ftbquests/normal/` on staging and restart. The owner reviews in game and moves or edits quests. The editor saves straight back to the files.
6. Test on staging with 2 players in one team:
   - detect auto-completes
   - Submit takes the items
   - a Task Screen fed by an EnderIO/Thermal cable (RF) and an IC2 cable (EU)
   - a kill counter (e.g. `minecraft:zombie`)
   - a dimension visit
   - a command reward
   - a loot crate
   - `change_progress` on a test team
7. Live, after the owner's OK: stop the server and back up the world. Add the 2 jars to the server and to each friend's client. Copy `config/ftbquests/`, then start. Quest data is sent to clients when they log in (verified: `MessageSyncQuests`), so friends need only the jars.
8. Existing progress: see section 7.

## 5. How Claude authors the quest files
Layout (verified from `QuestFile.writeDataFull/readDataFull`):
```
config/ftbquests/normal/
  file.snbt                      book settings: version, default_consume_items, default_reward_team,
                                 default_autoclaim_rewards, drop_loot_crates, emergency_items, grid_scale ...
  chapters/index.snbt            ordered list of chapter hex ids (sets chapter order)
  chapters/<chapterhex>/chapter.snbt     title, icon, description, group, images, default_quest_shape
  chapters/<chapterhex>/<questhex>.snbt  one quest: tasks and rewards inside it, each with its own "uid" hex
  reward_tables/index.snbt
  reward_tables/<tablehex>.snbt
```
- Each quest's id is its file name read as hex (`Long.decode("#"+name)`). Ids must be unique across chapters, quests, tasks, rewards and tables.
- Quest keys seen in the source: `x, y, shape, size, text, description, dependencies, dependency_requirement, min_required_dependencies, optional, or_tasks, can_repeat, hide, hide_dependency_lines, hide_text_until_complete, guide_page, custom_click, min_width`. `title` and `icon` live in the base class.

Sketch of one quest. Item, dependency and icon syntax to be copied from the golden template:
```
{ title: "Pulverizer", x: 2.0d, y: 0.0d, dependencies: [ <hex of previous quest> ],
  text: ["Doubles ore. SUBMIT nothing: just hold one."],
  tasks: [ { uid: "<hex>", type: "item", items: [ { item: <thermalexpansion:machine meta 1> } ], count: 1L } ],
  rewards: [ { uid: "<hex>", type: "random", table: <hex> } ] }
```
Claude's pipeline:
1. A plan table (CSV/YAML) with one row per quest: chapter, id, x/y, title, text, deps, tasks, rewards.
2. A Python generator turns it into SNBT using the template syntax and keeps a stable id map, so re-generating never renumbers.
3. A validator checks:
   - every item id against registry dumps taken from staging
   - no duplicate ids
   - every dependency exists
   - no dependency cycles
   - brackets and quotes balance
4. Output goes to staging only.

After the owner edits in game, the saved files become the master copy. Claude re-reads them before any later batch and merges changes; it never overwrites them blindly.

Import and export: the book is plain files, so the folder can be copied, kept in git or diffed. Reward tables can be filled from a chest in game (`import_rewards_from_chest`). There is no BetterQuesting importer in 1.12.2 (unverified).

## 6. Matching the questline goals to task types

| Goal | Task |
|---|---|
| Have or obtain a machine (keep it) | `item`, consume off (auto-detect) |
| SUBMIT materials (consumed) | `item` with `consume_items: true`, via the Submit button, a Task Screen or a Quest Chest |
| Crafted it yourself | `item` + `only_from_crafting: true` (test on staging) |
| Kill a boss or mob type | `kill`, e.g. `twilightforest:naga` and the other bosses |
| Visit a dimension | `dimension` with the numeric id from this server's configs |
| Reach a place or height | `location` |
| Produce energy | `forge_energy` (RF), `ic2_energy` (EU), `buildcraft_mj`, `botania_mana`: "deliver N in total" into a Task Screen. Use `max_input` to force a high rate: it caps the amount accepted per tick, so a big total takes a long time unless it arrives at that rate. |
| Fluids (oil, fuel, steam…) | `fluid` into a Task Screen (pipe it in) |
| Advancement or stat | `advancement` (+criterion) and `stat` |
| Formed multiblock, RF/t rate, AE2 item total, "store N items" | not detectable. Use the Nomifactory trick (hold the full block list), a `checkmark`, or submit/deliver totals. |

## 7. Existing progress (2021 world, far along)
- Early and mid chapters should use mostly detect tasks. Veterans holding the machines complete them automatically on the next inventory change. To catch items they don't carry, they can pull the item out of AE2 for a second.
- For everything already done but not carried (bosses killed, dimensions visited, reactors built), an OP runs `/ftbquests change_progress complete <team> <quest or chapter hex id>`. Run it per team, after testing on staging. Leaving out the id completes the whole book; never do that on live.
- Kill and dimension tasks only count from install onward. Either complete them by OP for the bosses already killed (13 Twilight trophies), or reword them as "obtain the trophy" item tasks.
- Big submit, energy and endgame goals stay fresh for everyone.

## 8. Offline-mode teams
- Progress belongs to the FTBLib team.
- Offline UUIDs come from the player name, so a renamed player becomes a new player. Never rename accounts. Back up `world/data/` with the world.
- A shared team gives shared progress and rewards. FTB Quests' `default_reward_team` decides whether rewards go to everyone in the team.

## 9. Known issues and performance
- Use 1202.9.0.15, not older (command-reward fix).
- Items with NBT (charged IC2/EnderIO items, Tinkers tools, filled tanks) need `ignore_nbt: 1`, otherwise they never match.
- A player with no team cannot progress, so set `autocreate_mp`.
- Ore-dictionary or "any of" matching needs Item Filters filter items in the task (unverified in detail).
- Hundreds of quests are fine. The book is synced to clients on login. Detection is event-driven, so the server cost is small; Task Screens are ordinary tile entities. (Community experience; unverified.)
- Large multi-hundred-quest books are best split into about 10–15 chapters so the editor stays responsive.

## 10. Nomifactory, measured from `Nomifactory/Nomifactory` master `overrides/config/betterquesting/DefaultQuests.json` (verified, 1.56 MB)
- 774 quests in 8 quest lines, in this order:

| Quest line | Quests |
|---|---|
| Genesis | 48 |
| The Beginning | 71 |
| Early Game | 101 |
| Into The Microverse | 53 |
| Mid Game | 127 |
| Late Game | 96 |
| End Game | 107 |
| Progression (overview line) | 99 |

- Tasks: 566 retrieval tasks, **all detect (0 consume)**, and 198 checkboxes. No other task types.
- Rewards: 546 item rewards and 1 choice. Almost all are a pack currency, Omnicoins (ContentTweaker items): 303× worth 5, 201× worth 25, 40× worth 100.
- Visibility: 557 always visible, 171 hidden, 37 normal, 7 chain, 2 unlocked. No "main" flags, all AND logic, no auto-claim.
- Huge goals are multiblocks checked by holding the whole block list. For example, the Large Microverse Projector asks for 248 `chisel:diamond` + 130 `modularmachinery:blockcasing`; Fusion Reactor MK1, MK2 and MK3 each ask for 80 casings; Cryogenic Air Distillation asks for 84 casings. They are chained one after another.
- Nomi-CEu, the later CEu version, moved to the CleanroomMC "BetterQuesting Unofficial" fork, which splits the quest file into many files (unverified).

### Design rules for our book (derived from the above, adapted to the owner's "submit" wish)
1. **Few broad chapters in tier order (8–12)**, plus one "Progression" overview chapter that shows only the gate chain. Side chapters per mod (magic, farming, dungeons) never block the main line.
2. **Detect by default.** Nomifactory consumes nothing, and players keep machines. Use SUBMIT only for material sinks, and put it in the title: "SUBMIT: 64 Signalum Ingot (consumed)". Keep consume tasks to roughly 10–20% of quests, and never consume machines.
3. **Checkboxes for reading and milestones** (about 25% in Nomifactory): intro quests, "how to automate X", and honour milestones for things that can't be detected.
4. **Gate quest at the end of each tier.** The next chapter's first quest depends on it, and a matching CraftTweaker gate recipe makes the dependency real.
5. **Multiblocks = hold the full block list** (counts), as Nomifactory does for fusion, projectors and distillation. Big reactors and Railcraft tanks work the same way.
6. **Rewards are a currency or loot crates scaled by tier**, never next-tier items. The pack has no ContentTweaker, so use FTB Quests loot crates (a tier per chapter) or Thermal Foundation coins (unverified ids) as the currency.
7. **Show the road ahead, hide spoilers.** Most quests are visible; hide only the endgame (about 20%).
8. **Endgame = a chain of giant builds plus bulk deliveries.** For example: fusion-scale reactor block lists, then "deliver 1,000,000,000 RF", "deliver 100M EU", "submit 10,000 of X via Task Screen fed by AE2". Each is its own quest; the final quest needs them all (AND).
9. Keep the logic simple: AND dependencies, one main parent per quest. Use `optional: true` for side quests.

## Open checks (do on staging)
- Exact Item Filters 1.12.2 build (1.0.4.x); the CurseForge licence and "allow distribution" flags for FTB Quests, FTBLib and Item Filters.
- Whether `interaction`/`biome` are in the .15 jar; the `change_progress` type names; the exact SNBT syntax for items, deps and icons (comes from the golden template).
- That the EU Task Screen accepts IC2 Classic cables without exploding (sink tier 4 = EV); MJ from BuildCraft engines; RF from EnderIO/Thermal.
- The FTBLib config file name and the `/team` command name; the path of team progress data.
- HQM 1.12.2 version and licence (not pursued: not recommended).
