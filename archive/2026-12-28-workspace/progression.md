# Which progression rules apply?

[Workspace handoff](README.md) · 28 December 2026

**The 603-quest staging book and the Expert profile are separate experiments.** Both make steel important. They change some of the same files and use different Thermal frame recipes. Decide which recipe set a test targets before interpreting JEI, an old crafting pattern or a quest description.

## Quest history

| Evidence | Result |
|---|---|
| Live folder, December 28 inspection | 599 quest files with tasks. The live scripts lack `questline-tiers.zs` and `questline-steel.zs`. |
| December 24 staging review | 600 quests, 887 tasks, 800 real dependency links. The number of required quests on the path to the Star rose from 81 to 278 in this revision. **The Road to the Tekxit Star** added a 13-stage guidebook. |
| December 27 metal-tier report | 601 quests and 937 tasks. **Light Metal** adds an aluminum milestone. The review covered 1,067 task items and 37 tier recipes. It also added 38 consuming hand-ins and earlier-chapter parts to 23 endgame quests. |
| Later staging inventory and Forge startup | 603 quest files with tasks. The startup recorded 22 chapters, 603 quests, 940 tasks and 760 rewards. **Reactor Monitor** and **Refuel** account for the two further additions. |

The four extra definitions compared with the live folder have IDs `7e100800`, `7e503a00`, `7ec03300` and `7ec03400`, in the order above. Counts come from eight-hex-digit chapter filenames with a tasks field. They say nothing about a player's completions.

### Dependencies worth keeping together

- The linked book relies on Homebrew Fixes' fast FTB Quests dependency check. The December 24 review found billions of possible paths through the book. The fix checks the graph before falling back to the original loop handling. Check `ftbquests.fastDependencyCheck` on the target build before testing a linked book.
- Staging enables `recipes.steelOnlyRailcraft` and `draconic.containmentSurges`. The staged steel work removes furnace and compressed-iron shortcuts, retains the steel-ingot compressor route and admits steel plates for compressed steel. The staged Thermal frame uses steel ingots across its top corners. The offline test client's older fix jar can show stale recipes.
- Staging uses steel for early machines, invar for several upgrades, electrum for the integration table and aluminum for AE2 and packaging. Check the [tower pattern list](factory.md) before changing recipes. The old low-pressure boiler tank still asks for invar early.
- Local sources include `homebrew/questline/review-20261224.md`, `tiers-20261227.md` and the `tools/` directory beside them. Start with `book_links.py` for dependencies, `make_tiers.py` for metal substitutions and `make_guide.py` plus `book_help.py` for player-facing material. The [archived guidebook](../docs/2026-12-24%20The%20road%20to%20the%20Tekxit%20Star%20guidebook.md) predates the final additions.

## Expert test profile · December 23

Download [the self-contained Expert guide](expert-guide.html) and open it locally to use the Star cost calculator, recipe grids and searchable mod review. It preserves the December 23 prototype. Its inventory of 189 server jars and 212 client jars describes that review.

| Goal | Requirement in the Expert prototype |
|---|---|
| First Thermal frame | Railcraft granulated slag, two coke, two steel plates, two glass, a tin gear and seared bricks. Regular Thermal slag fails the tested grid. |
| First Star | 16 Mk4, four Mk6 and one Mk8 launches. Keep the 16 Survey Records together for Deep Survey before spending them. Four platinum-refining batches supply the meshes for four 5×5 Guidance Boards and one 7×7 Navigation Array. |
| Flight and forge budget per Star | 96 buckets of cryogenic fuel, 32 of stabilised coolant, 16 of liquid nitrogen and 2.368 billion RF for flights plus forge. The forge alone uses 2 billion RF over 16,000 ticks at 125,000 RF/t. Upstream production adds further cost. |
| Creative crafts | One Mk10 flight produces five relays. Each of the five crafts uses a relay, a Star and four Omnium. The first Star requires no Mk10 flight. |

The isolated 599-quest Forge test loaded 17 Modular Machinery definitions and 65 recipes. The recorded checks covered steel shortcuts, slag identity, the mission returns, recipe grids and the Star Forge registry. Both baseline and final server logs had 184 error lines. The test found no new error categories. Client graphics, quest sync, a survival playthrough and long-running multiblocks still need testing.

## Why copying the old Expert package is risky

The [file comparison](expert-server-check.csv) checks all 68 server paths in the local Expert `changes.csv` against each folder by SHA-256. The two package hashes are in [local builds](local-builds.sha256).

| State on December 28 | Live folder | Staging folder |
|---|---:|---:|
| Matches the original baseline | 36 | 11 |
| Matches the Expert payload | 0 | 1 |
| Differs from both | 1 | 25 |
| Proposed addition still absent | 31 | 31 |

The live divergence is `scripts/questline-endgame.zs`. In staging, the 25 differences cover that file, `questline-gates.zs`, `questline-items.zs` and 22 quest definitions. The staging Galacticraft core config already matches the Expert payload. Identical bytes alone cannot establish how it got there.

**Before combining versions**, compare the changed files individually on an isolated copy. Preserve the [Modular Machinery hatch fixes](../2026-12-24-modular-machinery-fix/multiblock-test-results.md). Review Star Forge port positions, active batches, existing steel stock and encoded frame and creative recipes. Verify the seven extra item IDs and the alloy helper on both sides after a full restart. Keep the matching pre-test save and packs together for rollback. The file comparison excludes world contents and says nothing about the safety of an existing save.

## Open design work

The automation goal is to make production lines pay off. A bulk copper-wire objective around 16,000 units is one example under consideration. Measure throughput first, put the relevant machines and power before the objective, and check the dependency graph for cycles. A review of current inventories, placed machines, quest progress and active crafts is still outstanding. Neither the bulk objective nor an Expert migration is a recorded deployment.
