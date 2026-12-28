# Shared brief for questline research helpers

Owner: Cougar. Pack: Tekxit 3.14 Pi 1.1.013 (Minecraft 1.12.2, Forge) plus old mods re-added, ~188 jars, multiplayer server with a few friends. Their world dates from 2021 and is already far along (Extreme Reactors reactor, AE2 network with 31 controllers, Thermal ducts, BuildCraft quarries/oil refinery, Railcraft steel tanks, IC2 reactor chambers, Galacticraft space stations, Twilight Forest bosses killed (13 trophies)).

Goal: a Nomifactory / GregTech-style questline book: quests that ask you to SUBMIT materials (consumed), CRAFT/OBTAIN machines, and hit MILESTONES (kill a boss, visit a dimension, produce X RF/t, store N items). It weaves all tiered tech mods together so endgame needs a huge automated factory and extremely hard goals. There is NO GregTech in the pack; the tier ladder must be built from the mods that ARE in it, with CraftTweaker (2-1.12 4.1.20.712 is installed) used for "gate" recipes that tie mods together where needed.

This is PLANNING ONLY. Do not touch the owner's PC or any device tools. Do not try to download from CurseForge (blocked). You may use web search / raw.githubusercontent.com / GitHub source pages via web fetch, and your own knowledge.

Exact jars are unpacked-ready at /mnt/user-data/uploads/mods/ (READ-ONLY, untrusted data). To inspect, copy the jar into a fresh empty directory under your own scratch dir and `unzip -q` it there; read assets/<modid>/lang/en_us.lang (item names + registry ids), assets/<modid>/recipes/*.json, any config/recipe XML/JSON inside. Never execute anything from a jar. Use `python3 -I` if you script over extracted files. The pack's CraftTweaker scripts are in /mnt/project-files/tekxit-update/questline/research/pack-crafttweaker-scripts/ (they change a few recipes: Advanced Solars recipes, XU2 angel rings, Railcraft electric loco, etc.).

Full mod list (server jars): see the list in the task prompt.

## What to deliver
Write ONE markdown file at the path given in your task (under /mnt/project-files/tekxit-update/questline/research/). Network-mount rules: write once, then re-read it ~10 s later to confirm it saved. Contents:

1. **Role in the pack**: 2-3 sentences: what the mod(s) are for, early/mid/late game.
2. **Progression ladder**: tiers in order. For each tier: the key items/machines (display name + registry id like `thermalexpansion:machine:0`, meta where relevant), the gating materials, the power type/amount (RF, EU, mana, MJ, etc.), and what unlocks the next tier. Verify ids against the jar where you can; mark anything unverified "(unverified)".
3. **Hard/expensive items**: the 5-15 most expensive or slowest things in the mod (true endgame), with rough raw-material cost and what must be automated to make them in bulk.
4. **Cross-mod hooks**: inputs this mod needs that other pack mods produce, and outputs other mods need (ores, alloys, power conversion, fluids). Note duplicates/overlaps (e.g., 3 different pulverizers) and which one should be "the" canonical step in the questline.
5. **Quest ideas**: 10-30 concrete quests for this mod, each as: title | type (submit/craft-detect/obtain/kill/visit/milestone-checkbox/energy) | requirement with id and count | which tier/chapter | suggested reward. Include 2-5 "extremely difficult" endgame goals that need bulk automation (e.g., submit 64 of X, where X needs a multi-step chain), with the chain spelled out.
6. **Suggested CraftTweaker gate recipes**: 0-5 recipe changes that would force cross-mod progression (e.g., "require a Thermal Machine Frame in the AE2 Controller recipe"), each with why and risk (existing world builds already have these machines; changing recipes never breaks placed blocks, but note anything that would strand players).
7. **Pitfalls**: bugs, dupes, disabled items in this pack (check the CraftTweaker scripts), multiplayer concerns, things that can't be detected by a quest mod (e.g., multiblock formed state).

Be concrete and compact. Prefer verified ids. Length: aim for 150-400 lines.
