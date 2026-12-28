# Tekxit 3.14 Pi · Workspace handoff

28 December 2026 · Minecraft 1.12.2 · Forge 14.23.5.2860 · [Full archive](../README.md)

**Start with the version table before building, troubleshooting or changing recipes.** The public Project Bench source is several versions behind the local build. The staging server has a newer quest book and older construction mods than the live folder. The Expert test package follows a separate progression.

| If you are working on… | Start here |
|---|---|
| Blueprints, ghosts or the planning bench | [Project Bench 0.13.0 and the December 25 patch](project-bench.md) covers the build, the two patch conflicts and remaining client checks. |
| The cavern and its materials | [Fleet and materials](fleet.md) distinguishes the lane controller from Turtle Lens jobs and explains how to verify a stopped job. |
| Steel, quest gates or the Tekxit Star | [Progression](progression.md) compares the 599 and 603 quest trees with the [Expert calculator](expert-guide.html) and [server file comparison](expert-server-check.csv). |
| A stalled craft or ore line | [Factory checks](factory.md) connects the [37 pattern slots to inspect](tower-patterns.csv) with the archived layouts and explains the fluid tests. |

## What was on disk

| Location relative to the update workspace | Project Bench | Turtle Lens | Homebrew Fixes | Quest definitions |
|---|---|---|---|---|
| `Tekxit-3.14-Pi-custom/` · live server folder | 0.11.2 | 0.6.0 | 0.5.2-steps | 599 |
| `staging-server/` · general test server | 0.11.1 | 0.3.0 | 0.5.6 | 603 |
| `homebrew/test-client/` · offline test client | 0.11.1 | 0.3.0 | 0.4.2 | Server supplies multiplayer quests |
| Separate local builds | 0.13.0 | 0.6.0 with a later 0.6.1 Lua job revision | 0.5.7 | See [progression history](progression.md) |

These are file observations. They cannot establish what a running process loaded, which scripts a turtle copied to disk, or what a player's launcher currently uses. The separate `staging-lens/` test folder has Turtle Lens 0.6.0. The two server folders above have CC:Tweaked 1.89.2, Plethora 1.2.3 and Modular Machinery CE 2.3.2.

The [SHA-256 list](local-builds.sha256) identifies nine local artifacts. Its paths start at the update workspace. All three custom jars in the live folder matched their corresponding build copies byte for byte. The staging Homebrew Fixes jar matched the local 0.5.6 build. No binaries are included here.

## Finding the right source

| Project | Public reference at the time of this pass | Local working material |
|---|---|---|
| Project Bench | [0.6.0 source](../../mods/projectbench/) plus the separate [planning-screen patch](../2026-12-project-bench-art/planning-screens/) | `homebrew/projectbench/src/mods/projectbench/` has the 0.13.0 working tree on top of local commit `9b6c149` (0.11.2). Keep the untracked checks and new Java files with the edits. |
| Turtle Lens | [0.3.0 source snapshot](../2026-12-computercraft/tekxit-cc/mods/turtlelens/) and the [0.5.0 pattern notes](../2026-12-computercraft/turtlelens-0.5.0-patterns.md) | `homebrew/turtlelens/src/mods/turtlelens/` on local branch `claude/lens-060`, tip `fb36c52`. Its sibling Project Bench directory is an older copy. |
| Homebrew Fixes | [Earlier server history](../2026-10-to-12-server-update/HANDOVER.md) | `homebrew/patch-mod/` is the 0.5.7 development tree. `homebrew/patch-mod-0.5.2-steps/` is the separate backport in the live folder. |
| Quest tools | [Book design and research](../2026-12-quest-book/) | `homebrew/questline/tools/` generates staged content. `homebrew/analysis/expert-20261223/` holds the independent test profile and its two packages. |

The two local mod checkouts share the GitHub remote but have different histories. The public baseline for this handoff is [c94ec08](https://github.com/cougarharlowe/Claude-Tekxit/tree/c94ec0819c7a1f6f65acae5e7047e419d657f1eb). Local commit IDs above are recovery clues for that PC. The archive preserves findings and references. A clone alone cannot rebuild the later local mods.

## Before resuming work on the PC

1. Read the local `HANDOVER-PC.md` for operating boundaries. Its November version list is historical. Preserve original servers, reference worlds and backups. Use an isolated copy for tests and keep a dated backup with hashes before changes.
2. Verify the selected folder and any active players first. Keep an occupied test server read-only. Live changes, launcher changes, game windows and bot sessions need specific approval. A dated note about a previous run grants no new permission.
3. Recheck saved state before treating an old task count, inventory, route or CPU blockage as current. Keep raw saves, account data, network details, logs, profiles and player identifiers local.

For the next archive pass, record which folder was checked, the exact build, what the test measured and what still needs to be verified. Link back to the previous snapshot so that changed results remain explainable.
