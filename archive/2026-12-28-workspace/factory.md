# Factory checks · AE2, ore processing and the refinery

[Workspace handoff](README.md) · 28 December 2026

## Crafting towers

The [12-tower plan](../2026-12-27-crafting-towers/) allows 32 interfaces per tower and nine slots per interface. The [first tower](../notes/2026-12-27-crafting-tower-1.md) and [two side towers](../notes/2026-12-27-crafting-towers-2-and-3.md) had 864 pattern slots read back on December 27. The notes also recorded a stuck Sky Stone Brick order, missing assemblers and low processor stock. Check current CPU status, assembler adjacency, ingredients and power before drawing conclusions from an old order.

For channel problems, trace the main network and the two P2P carriers separately. Quartz fiber can share power while keeping the networks separate. Each tunnel end consumes a carrier channel. The input and output of a pair need the same carrier. The tower's 32 delivered channels are all allocated to interfaces. Preserve cable anchors and check for accidental joins before adding cable to the controller cube.

### Which patterns might need re-encoding?

The [slot checklist](tower-patterns.csv) maps the **staging metal changes** to the December 27 [first](../2026-12-27-crafting-towers/source/lay1.json), [west](../2026-12-27-crafting-towers/source/lay2.json) and [east](../2026-12-27-crafting-towers/source/lay3.json) layouts. Each layout contains 32 keys with nine slots. Look up the exact key in the corresponding JSON and count slots from one.

| Count | First | West | East | Total |
|---|---:|---:|---:|---:|
| Earlier notes, planned changes | 10 | 21 | 3 | 34 |
| December 28 review candidates | 10 | 23 | 4 | 37 |

The new count matches **33 distinct output names** to `questline-tiers.zs` and `questline-gates.zs`, counting every occurrence. The Thermal Machine Frame and Simple Machine Chassis each appear in all three towers. The east Heat Exchanger is labelled IC2 in [the recipe list](../2026-12-27-crafting-towers/source/t3.txt), while the invar change targets BuildCraft. It is excluded. The older notes do not enumerate every side-tower slot, so the precise reason for the difference is uncertain.

Use the CSV to inspect candidates after selecting the [target progression](progression.md). Compare the encoded inputs with the active registry, including alternative recipes. The layout names cannot prove a pattern will fail. The Expert profile has its own frame and creative recipes outside this comparison.

## Ore washing

The December 26 survey estimated 1,358 ores/hour per washer, 960 per fermenter and 1,200 per sieve with four addons each. Fermentation limits a balanced column. The recorded stock of 11,703 sand represented only 3,901 ores at three sand per ore. Recount supplies and check output capacity before expanding the [ring design](../2026-12-27-ore-line/source/).

The survey found five disconnected sieve outputs, a disabled washer input and exact-item filters that excluded some metals. Check faces after a conduit swap. Ore identity travels in fluid NBT. The Ender IO fluid filter in this pack ignores that distinction. A partial batch in a sieve can prevent the next ore entering.

### Whole-batch deposits

Homebrew Fixes F16 rounds eligible Ender fluid conduit deposits down to multiples of 50 mB for `if.ore_fluid_raw` and 100 mB for `if.ore_fluid_fermented`. The live folder's **0.5.2-steps** backport has the switch enabled. The source files `FluidSteps.java` and `EnderLiquidConduitNetworkStepMixin.java` matched the 0.5.7 development copies by SHA-256. The test runs below used **0.5.7** on staging. General staging had returned to **0.5.6** by the folder inspection.

| Local test report in `homebrew/steptest/runs/` | Inputs | Observed result |
|---|---|---|
| `hbsteptest-on2.txt` | 12 each of eight ores, with stalls | 288 dust from 96 ores. All 90 station and 257 sieve deposits met the step rule. No residual ore fluid. |
| `hbsteptest-on2-lag.txt` | 40 each of four ores | 480 dust from 160 ores. Zero bad deposits, no residual ore fluid. |
| `hbsteptest-off2.txt` | Patch disabled | All 96 ores remained queued and no raw fluid entered the line. This run cannot measure the effect of disabling the patch. |

Both enabled runs balanced fluid in and dust out. A meaningful comparison still needs a working disabled run with matching feed and stall settings. These tests do not establish a speedup or prove that the live line is clear.

## BuildCraft refinery

In the December 12 test copy the residue tank filled and fluid backed up into the line. Extra residue capacity let the heat exchangers pass fluid again. The stock and patched pipe tests both averaged 9.07 mB/t of net gas. Check the residue outlet and middle distillers before assuming pipe throughput is the limit. See `homebrew/analysis/refinery-review-20261212/REPORT.md` and the [pipe review](../docs/2026-12-12%20Lag%20review%20and%20BuildCraft%20pipe%20fix.md).

If oil appears as **Melted Raw Chocolate Mix**, BuildCraft 8.0.0's `christmas_chocolate=day_only` event changes colours and labels on December 24–26 at startup. The fluid registry name stays `oil`. Use the registry name in automation. The local investigation is `homebrew/analysis/oil-chocolate-20261226/REPORT.md`.
