# F18 + F19: Thermal Dynamics covers (homebrewfixes 0.5.8, 2026-12-30)

Asked by Cougar 2026-12-30: (1) two glass covers side by side still show a seam on one side; (2) glowstone covers should give off light.
Numbering: the coordinator's brief called these F17/F18, but F17 is already the Deep Dark portal return fix (live in 0.5.2-portal), so they are **F18** and **F19**.

Built on the newest main source (0.5.7, which has F16). Source backup before the change: `homebrew\patch-mod-src-0.5.7-backup-20261230`.
Jar: `homebrew\patch-mod\build\homebrewfixes-0.5.8.jar`. Gate: Thermal Dynamics jar 2.5.6.1, whose @Mod version (what Forge reports) is `2.5.6`; the late loader logs "'thermaldynamics' 2.5.6 found, queueing its fixes".
Config `mixins.homebrewfixes.thermaldynamics.json`: "mixins": TileGridCoverLightMixin, "client": CoverEdgeCullMixin.

## F18 cover edge culling (client only), key `thermaldynamics.coverEdgeCulling`
- Cause: `CoverRenderer.renderBlockCover` adds `model.getQuads(state, face, rand)` for all six faces and never asks `shouldSideBeRendered`, so two glass covers both draw their edge strip on the shared plane.
- Fix: `@Redirect` of the getQuads call inside the six-face loop (ordinal 1; ordinal 0 is the null-face call at bytecode 102, ordinal 1 at 150, checked with javap). For the 4 edge faces it asks the cover block's own `shouldSideBeRendered` through TD's `CoverBlockAccess`. `BlockDuct.supportsVisualConnections()` is true, so a neighbouring duct shows up as its cover on the same side (or the bare duct, which does not hide anything). Glass vs glass -> hidden; solid neighbour -> hidden; nothing/other -> drawn as before. Outer/inner faces untouched.
- `shouldSideBeRendered` = `IBlockProperties.func_185894_c(IBlockAccess,BlockPos,EnumFacing)` (from deobf-1.12.2.srg). It is @SideOnly(CLIENT) and missing from the server class dump we compile against, so it is called through a MethodHandle looked up once; on any error the faces are drawn as stock.
- Other SRG names (javap): `IBakedModel.func_188616_a`, `EnumFacing.field_82609_l`, `EnumFacing.func_176740_k`, `IBlockAccess.func_175625_s`, `TileGrid.getCover(int)`, `Cover.state`.
- MixinBooter 10.7's Mixin has `captureTargetArgs` in RedirectInjector, so the handler captures renderBlockCover's arguments.
- **Not seen in a client yet.** CoverRenderer is @SideOnly(CLIENT): a server refuses to load it, so the injection could only be checked by bytecode. Cougar was playing (live server + Technic open, 4.9 GB free), so I did not start the test client. If the injection ever failed, the config is "required": false: Mixin logs a warning and the game runs without F18 (seen with the first F19 build below).

## F19 cover light (both sides), key `thermaldynamics.coverLight`
- Cause: CoFH `BlockCoreTile.getLightValue` returns `TileCore.getLightValue()`; TileGrid only looks at its duct units, never covers. Adding/removing a cover never re-checks the light.
- Fix (`TileGridCoverLightMixin` + `homebrewfixes.CoverLightQueue`): getLightValue RETURN -> max(own, brightest cover `state.func_185906_d()`), cap 15. addCover/removeCover returning true -> `updateLighting()`. handleTilePacket (client; `require = 0` because it is @SideOnly(CLIENT) and missing on a server, which made the first build fail on the server) -> `updateLighting()`. onLoad -> if a cover glows, queue a weak ref; drained at the end of the next server world tick / client tick (only if the tile is valid and its chunk loaded), never inside onLoad.
- Test (isolated 1 GB server, only TD + deps + 0.5.8 + test probe, `homebrew\coverfix-test`, logs result-seed.log / result-check.log):
  - seed run with coverLight=false: duct + glowstone cover, block light 0 (stock bug reproduced).
  - check run with the fix on: that old cover glows after load (15, 14 above); bare 0; +stone 0; +magma 3; +glowstone 15; glowstone removed 3; magma removed 0; sea lantern 15; removed 0. **PASS**. No errors besides the probe's forced CoverRenderer load.
- Needs the jar on the server AND each client (the client recomputes light on its own).
- Note: another session made a separate mod for the same thing at 03:04 today (`homebrew\coverlight`, coverlight-1.0.0.jar, installed nowhere). Do not install it together with 0.5.8; it is not needed.

## Install (test copy only)
- staging-server/mods: homebrewfixes-0.5.6.jar -> 0.5.8 (cfg kept; the two new keys are added on first start, existing values unchanged).
- homebrew/test-client/mods: homebrewfixes-0.4.2.jar -> 0.5.8 (so the test client also gets every fix since 0.4.2).
- Backup + UNDO: `homebrew\backups\coverfix-058-20261230`. Live server and Technic untouched.
- Not yet done: full staging boot (it needs the 8 GB heap; not while Cougar plays) and the visual check in the test client.

## What Cougar checks in the test client (on staging)
Two ducts side by side, glass covers on the same side: no line between them. Set `thermaldynamics.coverEdgeCulling=false` in test-client/config/homebrewfixes.cfg and restart to see the old seam. A glowstone cover lights the area. Log line to look for: `Applied fix CoverEdgeCullMixin to cofh.thermaldynamics.duct.attachments.cover.CoverRenderer`.

## Live line: 0.5.2-covers (2026-12-30 03:30 PST, Cougar: "just add the fixes onto the current servers build")
- Source homebrew\patch-mod-0.5.2-covers = live's 0.5.2-portal + F18 + F19 only (diff: TD mixins, CoverLightQueue, json, 2 plugin keys, 2 cfg keys, gate, init registration, version). Jar sha256 3779f5bb7ff863c6b760b3e65b4c55b5853cc27d8a7b12174d651629f021e107.
- Same isolated F19 test with this jar: PASS (old cover glows after load; 3/15/15 and back to 0).
- NOT yet in live mods: the running server locks the old jar. Swap with homebrew\backups\golive-covers-20261230\swap-in-covers.bat while the server is stopped (backup + UNDO there). Technic not touched (game was running).
